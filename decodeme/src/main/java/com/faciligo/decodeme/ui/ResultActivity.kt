package com.faciligo.decodeme.ui

import com.faciligo.commun.ui.afficherBordABord
import android.content.Context
import android.content.Intent
import android.os.Bundle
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
import com.faciligo.decodeme.App
import com.faciligo.decodeme.BuildConfig
import com.faciligo.decodeme.R
import com.faciligo.decodeme.domain.Fiche
import com.faciligo.decodeme.databinding.ActivityResultBinding
import com.faciligo.commun.ia.Avancement
import com.faciligo.decodeme.domain.Resultat
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch

/** La fiche : résumé, points clés, action, échéance, montant — à la place du document. */
class ResultActivity : AppCompatActivity() {

    private lateinit var binding: ActivityResultBinding
    private val app get() = application as App
    private var interstitiel: InterstitialAd? = null

    /** Annulé avant chaque relance : sans ça, « Réessayer » pouvait faire tourner deux
     *  décodages à la fois, la fiche affichant celui qui répond en dernier, pas
     *  forcément celui demandé en dernier. */
    private var decodageEnCours: Job? = null

    private val texteDocument: String
        get() = intent.getStringExtra(ARG_TEXTE).orEmpty()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityResultBinding.inflate(layoutInflater)
        setContentView(binding.root)
        afficherBordABord(binding.root)

        binding.btnReessayer.setOnClickListener { lancer() }
        binding.btnNouveau.setOnClickListener {
            // Nouveau courrier = champ vide. Le retour arrière, lui, garde le texte pour le corriger.
            (application as App).apply {
                prefs.derniereLangueTexte = ""
                effacerTexteAuRetour = true
            }
            fermerEtRevenir()
        }

        // Déjà réglé depuis l'accueil (seul écran avec le formulaire) : ici on ne fait
        // que vérifier l'état, sans jamais redéclencher le formulaire.
        if (app.consentement.pret(this)) chargerInterstitiel()
        lancer()
    }

    private fun lancer() {
        decodageEnCours?.cancel()
        montrerChargement()
        decodageEnCours = lifecycleScope.launch {
            afficher(app.decoder.decoder(texteDocument) { afficherAvancement(it) })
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
        binding.fiche.isVisible = false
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
                afficherFiche(r.fiche)
                binding.noteMoteur.isVisible = true
                binding.noteMoteur.text = getString(R.string.badge_en_ligne)
                afficherNoteMasquage(r.masquages)
            }
            is Resultat.Erreur -> afficherErreur(r)
        }
    }

    /**
     * Ressources dans la langue de la fiche (Prefs.localeSortie), pas celle de l'interface :
     * les deux peuvent diverger (appli en français, fiche demandée en arabe), et les
     * libellés « En résumé », « Points clés »… doivent suivre la fiche, pas les menus.
     */
    private val ressourcesFiche get() = app.contextePourLocale(app.prefs.localeSortie).resources

    /** Rendre visible ce qui n'est pas parti : sinon c'est une promesse invérifiable. */
    private fun afficherNoteMasquage(masquages: Int) {
        binding.noteMasquage.isVisible = masquages > 0
        if (masquages > 0) {
            binding.noteMasquage.text = ressourcesFiche.getQuantityString(R.plurals.note_masquage, masquages, masquages)
        }
    }

    private fun afficherFiche(f: Fiche) {
        binding.fiche.isVisible = true
        binding.btnNouveau.isVisible = true

        // Chargée ici et pas ailleurs : la pub paie l'appli, ce revenu
        // doit être tenté maintenant, sans dépendre d'un clic ultérieur qui peut ne
        // jamais arriver (la personne peut simplement fermer l'appli après avoir lu).
        // Gatée sur le consentement RGPD, réglé depuis l'accueil.
        if (app.consentement.pret(this)) {
            binding.bannierePub.isVisible = true
            binding.bannierePub.loadAd(AdRequest.Builder().build())
        }

        val libelles = ressourcesFiche
        binding.titreResume.text = libelles.getString(R.string.fiche_resume_titre)
        binding.titrePoints.text = libelles.getString(R.string.fiche_points_titre)
        binding.titreAction.text = libelles.getString(R.string.fiche_action_titre)
        binding.titreEcheance.text = libelles.getString(R.string.fiche_echeance_titre)
        binding.titreMontant.text = libelles.getString(R.string.fiche_montant_titre)

        binding.texteResume.text = f.resume
        binding.texteAction.text = f.action
        binding.texteEcheance.text = f.echeance ?: libelles.getString(R.string.fiche_pas_dechance)
        binding.texteMontant.text = f.montant ?: libelles.getString(R.string.fiche_pas_montant)

        binding.listePoints.removeAllViews()
        f.pointsCles.forEach { point ->
            val vue = TextView(this).apply {
                text = "• $point"
                textSize = 18f
                setTextColor(ContextCompat.getColor(this@ResultActivity, R.color.texte))
                setPadding(0, 0, 0, (8 * resources.displayMetrics.density).toInt())
            }
            binding.listePoints.addView(vue)
        }
    }

    private fun afficherErreur(e: Resultat.Erreur) {
        val message = getString(
            when (e.genre) {
                Resultat.Erreur.Genre.TEXTE_VIDE -> R.string.erreur_texte_vide
                Resultat.Erreur.Genre.TROP_DE_DEMANDES -> R.string.erreur_trop_de_demandes
                Resultat.Erreur.Genre.PAS_INTERNET -> R.string.erreur_pas_internet
                Resultat.Erreur.Genre.CLE_INVALIDE -> R.string.erreur_cle
                Resultat.Erreur.Genre.AUTRE -> R.string.erreur_generique
            }
        )
        binding.texteErreur.isVisible = true
        binding.texteErreur.text = message
        // Réessayer ne changerait rien à un texte vide ; toute panne en ligne peut passer.
        binding.btnReessayer.isVisible = e.genre != Resultat.Erreur.Genre.TEXTE_VIDE
        binding.btnReessayer.text = getString(R.string.bouton_reessayer)

        if (BuildConfig.DEBUG && e.detail != null) {
            binding.detailDebug.isVisible = true
            binding.detailDebug.text = "v${BuildConfig.VERSION_NAME} (${BuildConfig.VERSION_CODE})\n${e.detail}"
        }
    }

    /**
     * Chargée dès l'arrivée sur cet écran, pour être prête quand on la montre : une
     * interstitielle demandée au moment du clic mettrait un temps de chargement visible
     * avant de s'afficher.
     */
    private fun chargerInterstitiel() {
        // Inutile de la charger si elle ne sera pas montrée : économise une requête publicitaire.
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

    /**
     * Montrée en quittant la fiche plutôt qu'en arrivant : la personne a déjà vu son
     * résultat, la pub n'interrompt pas la lecture de l'information qu'elle est venue
     * chercher.
     */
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

        private const val INTERSTITIEL_UNIT_ID = "ca-app-pub-8709593314982933/6327263799"

        fun nouvelle(context: Context, texte: String) = Intent(context, ResultActivity::class.java).apply {
            putExtra(ARG_TEXTE, texte)
        }
    }
}
