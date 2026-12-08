package com.faciligo.spotthetrap.ui

import com.faciligo.commun.ui.afficherBordABord
import android.content.Context
import android.content.Intent
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.Bundle
import android.widget.LinearLayout
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import androidx.core.view.isVisible
import androidx.lifecycle.lifecycleScope
import com.google.android.gms.ads.AdRequest
import com.google.android.gms.ads.FullScreenContentCallback
import com.google.android.gms.ads.LoadAdError
import com.google.android.gms.ads.interstitial.InterstitialAd
import com.google.android.gms.ads.interstitial.InterstitialAdLoadCallback
import com.faciligo.spotthetrap.App
import com.faciligo.spotthetrap.BuildConfig
import com.faciligo.spotthetrap.R
import com.faciligo.spotthetrap.databinding.ActivityResultBinding
import com.faciligo.spotthetrap.domain.Analyse
import com.faciligo.spotthetrap.domain.AnalyseUseCase
import com.faciligo.commun.ia.Avancement
import com.faciligo.spotthetrap.domain.Piege
import com.faciligo.spotthetrap.domain.Resultat
import com.faciligo.spotthetrap.domain.TypePiege
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch

/** Le résultat : un verdict, puis seulement les passages qui posent problème, groupés par sorte. */
class ResultActivity : AppCompatActivity() {

    private lateinit var binding: ActivityResultBinding
    private val app get() = application as App
    private var interstitiel: InterstitialAd? = null

    /** Annulé avant chaque relance : sans ça, « Réessayer » pouvait faire tourner deux analyses à la fois. */
    private var analyseEnCours: Job? = null

    private val texteDocument: String
        get() = intent.getStringExtra(ARG_TEXTE).orEmpty()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityResultBinding.inflate(layoutInflater)
        setContentView(binding.root)
        afficherBordABord(binding.root)

        binding.btnReessayer.setOnClickListener { lancer() }
        binding.btnNouveau.setOnClickListener {
            // Nouveau texte = champ vide. Le retour arrière, lui, garde le texte pour le corriger.
            app.prefs.derniereLangueTexte = ""
            app.effacerTexteAuRetour = true
            fermerEtRevenir()
        }

        // Déjà réglé depuis l'accueil (seul écran avec le formulaire) : ici on ne fait
        // que vérifier l'état, sans jamais redéclencher le formulaire.
        if (app.consentement.pret(this)) chargerInterstitiel()
        lancer()
    }

    private fun lancer() {
        analyseEnCours?.cancel()
        montrerChargement()
        analyseEnCours = lifecycleScope.launch {
            afficher(app.analyse.analyser(texteDocument) { afficherAvancement(it) })
        }
    }

    /** Appelée 4 fois par seconde (pourcentage estimé au temps, voir EstimationEnLigne). */
    private fun afficherAvancement(a: Avancement) {
        binding.chargement.isVisible = false
        binding.barreProgression.isVisible = true
        binding.barreProgression.setProgressCompat(a.pourcent, true)
        val phase = getString(R.string.progression_en_ligne, a.pourcent)
        // Rappelé pendant l'attente : où part le texte, et que les infos personnelles sont cachées.
        binding.texteChargement.text = "$phase\n${getString(R.string.progression_note_en_ligne)}"
    }

    private fun montrerChargement() {
        binding.chargement.isVisible = true
        binding.texteChargement.isVisible = true
        binding.texteErreur.isVisible = false
        binding.detailDebug.isVisible = false
        binding.btnReessayer.isVisible = false
        binding.resultat.isVisible = false
        binding.btnNouveau.isVisible = false
        binding.bannierePub.isVisible = false
        binding.noteMoteur.isVisible = false
        binding.noteMasquage.isVisible = false
        binding.barreProgression.isVisible = false
        binding.barreProgression.progress = 0
        binding.texteChargement.text = getString(R.string.je_decode)
    }

    private fun afficher(r: Resultat) {
        binding.chargement.isVisible = false
        binding.texteChargement.isVisible = false
        binding.barreProgression.isVisible = false

        when (r) {
            is Resultat.Ok -> {
                afficherAnalyse(r.analyse)
                binding.noteMoteur.isVisible = true
                binding.noteMoteur.text = getString(R.string.badge_en_ligne)
                afficherNoteMasquage(r.masquages)
            }
            is Resultat.Erreur -> afficherErreur(r)
        }
    }

    /**
     * Ressources dans la langue des explications (Prefs.localeSortie), pas celle de l'interface :
     * les titres (« Frais et pénalités »…) doivent suivre le résultat, pas les menus.
     */
    private val ressourcesResultat get() = app.contextePourLocale(app.prefs.localeSortie).resources

    /** Rendre visible ce qui n'est pas parti : sinon c'est une promesse invérifiable. */
    private fun afficherNoteMasquage(masquages: Int) {
        binding.noteMasquage.isVisible = masquages > 0
        if (masquages > 0) {
            binding.noteMasquage.text = ressourcesResultat.getQuantityString(R.plurals.note_masquage, masquages, masquages)
        }
    }

    private fun afficherAnalyse(a: Analyse) {
        binding.resultat.isVisible = true
        binding.btnNouveau.isVisible = true

        // Chargée ici et pas ailleurs : la pub paie l'appli, ce revenu doit
        // être tenté maintenant, sans dépendre d'un clic qui peut ne jamais arriver.
        if (app.consentement.pret(this)) {
            binding.bannierePub.isVisible = true
            binding.bannierePub.loadAd(AdRequest.Builder().build())
        }

        val res = ressourcesResultat
        val n = a.pieges.size
        binding.titreVerdict.text =
            if (n == 0) res.getString(R.string.verdict_aucun) else res.getQuantityString(R.plurals.verdict_pieges, n, n)
        binding.aideVerdict.text = res.getString(if (n == 0) R.string.verdict_aucun_aide else R.string.verdict_pieges_aide)
        (binding.titreVerdict.background.mutate() as? GradientDrawable)?.setColor(
            couleur(if (n == 0) R.color.fond_verdict_ok else R.color.fond_verdict_alerte)
        )
        binding.avertissement.text = res.getString(R.string.avertissement)

        binding.listePieges.removeAllViews()
        a.parType().forEach { (type, pieges) ->
            binding.listePieges.addView(titreType(type, res.getString(titre(type))))
            pieges.forEach { binding.listePieges.addView(carte(it, couleur(teinte(type)), res.getString(R.string.extrait_non_retrouve))) }
        }
    }

    private fun titreType(type: TypePiege, texte: String) = TextView(this).apply {
        text = texte
        textSize = 18f
        setTypeface(typeface, Typeface.BOLD)
        setTextColor(couleur(teinte(type)))
        setPadding(0, dp(24), 0, dp(8))
    }

    /**
     * Une carte par piège : le passage du contrat tel quel (pour le retrouver et le montrer),
     * puis ce qu'il veut dire. Barre de couleur à gauche = la sorte de piège.
     */
    private fun carte(p: Piege, teinte: Int, nonRetrouve: String): LinearLayout {
        val carte = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            background = ContextCompat.getDrawable(context, R.drawable.fond_piege)
            layoutParams = LinearLayout.LayoutParams(-1, -2).apply { bottomMargin = dp(10) }
        }
        val barre = android.view.View(this).apply {
            setBackgroundColor(teinte)
            layoutParams = LinearLayout.LayoutParams(dp(5), -1)
        }
        val contenu = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(14), dp(12), dp(14), dp(12))
            layoutParams = LinearLayout.LayoutParams(0, -2, 1f)
        }
        if (p.extrait.isNotBlank()) {
            contenu.addView(TextView(this).apply {
                text = "« ${p.extrait} »"
                textSize = 14f
                setTypeface(typeface, Typeface.ITALIC)
                setTextColor(couleur(R.color.texte_systeme))
                background = ContextCompat.getDrawable(context, R.drawable.fond_extrait)
                setPadding(dp(10), dp(8), dp(10), dp(8))
                setTextIsSelectable(true)
            })
        }
        contenu.addView(TextView(this).apply {
            text = p.explication
            textSize = 17f
            setTextColor(couleur(R.color.texte))
            setLineSpacing(0f, 1.2f)
            setPadding(0, if (p.extrait.isNotBlank()) dp(10) else 0, 0, 0)
        })
        // Un extrait introuvable peut être une invention du modèle : on le dit, on ne le cache pas.
        if (!p.retrouve && p.extrait.isNotBlank()) {
            contenu.addView(TextView(this).apply {
                text = "❓ $nonRetrouve"
                textSize = 13f
                setTextColor(couleur(R.color.orange))
                setPadding(0, dp(8), 0, 0)
            })
        }
        carte.addView(barre)
        carte.addView(contenu)
        return carte
    }

    private fun titre(t: TypePiege) = when (t) {
        TypePiege.ENGAGEMENT -> R.string.type_engagement
        TypePiege.FRAIS -> R.string.type_frais
        TypePiege.DONNEES -> R.string.type_donnees
        TypePiege.AUTRE -> R.string.type_autre
    }

    private fun teinte(t: TypePiege) = when (t) {
        TypePiege.ENGAGEMENT -> R.color.violet
        TypePiege.FRAIS -> R.color.rouge
        TypePiege.DONNEES -> R.color.bleu
        TypePiege.AUTRE -> R.color.orange
    }

    private fun couleur(id: Int) = ContextCompat.getColor(this, id)
    private fun dp(v: Int) = (v * resources.displayMetrics.density).toInt()

    private fun afficherErreur(e: Resultat.Erreur) {
        val message = when (e.genre) {
            Resultat.Erreur.Genre.TEXTE_VIDE -> getString(R.string.erreur_texte_vide)
            Resultat.Erreur.Genre.TROP_LONG ->
                getString(R.string.erreur_trop_long, texteDocument.trim().length, AnalyseUseCase.LONGUEUR_MAX)
            Resultat.Erreur.Genre.TROP_DE_DEMANDES -> getString(R.string.erreur_trop_de_demandes)
            Resultat.Erreur.Genre.PAS_INTERNET -> getString(R.string.erreur_pas_internet)
            Resultat.Erreur.Genre.CLE_INVALIDE -> getString(R.string.erreur_cle)
            Resultat.Erreur.Genre.AUTRE -> getString(R.string.erreur_generique)
        }
        binding.texteErreur.isVisible = true
        binding.texteErreur.text = message
        // Réessayer ne change rien à un texte vide ou trop long ; une panne en ligne peut passer.
        binding.btnReessayer.isVisible = e.genre != Resultat.Erreur.Genre.TEXTE_VIDE && e.genre != Resultat.Erreur.Genre.TROP_LONG
        binding.btnReessayer.text = getString(R.string.bouton_reessayer)

        if (BuildConfig.DEBUG && e.detail != null) {
            binding.detailDebug.isVisible = true
            binding.detailDebug.text = "v${BuildConfig.VERSION_NAME} (${BuildConfig.VERSION_CODE})\n${e.detail}"
        }
    }

    /** Chargée dès l'arrivée, pour être prête quand on la montre (sinon attente visible). */
    private fun chargerInterstitiel() {
        if (!app.frequencePub.autorisee()) return
        InterstitialAd.load(
            this,
            INTERSTITIEL_UNIT_ID,
            AdRequest.Builder().build(),
            object : InterstitialAdLoadCallback() {
                override fun onAdLoaded(ad: InterstitialAd) {
                    interstitiel = ad
                }

                override fun onAdFailedToLoad(erreur: LoadAdError) {
                    app.journaliser("interstitiel non chargé : ${erreur.message}")
                }
            },
        )
    }

    /** Montrée en quittant le résultat plutôt qu'en arrivant : elle n'interrompt pas la lecture. */
    private fun fermerEtRevenir() {
        val ad = interstitiel
        if (ad == null) {
            finish()
            return
        }
        ad.fullScreenContentCallback = object : FullScreenContentCallback() {
            override fun onAdDismissedFullScreenContent() = finish()
            override fun onAdFailedToShowFullScreenContent(erreur: com.google.android.gms.ads.AdError) = finish()
        }
        app.frequencePub.affichee()
        ad.show(this)
    }

    companion object {
        private const val ARG_TEXTE = "texte"

        private const val INTERSTITIEL_UNIT_ID = "ca-app-pub-8709593314982933/6776221900"

        fun nouvelle(context: Context, texte: String) = Intent(context, ResultActivity::class.java).apply {
            putExtra(ARG_TEXTE, texte)
        }
    }
}
