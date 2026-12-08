package com.faciligo.decodeme.ui

import com.faciligo.commun.document.LecteurDocument
import com.faciligo.commun.ui.afficherBordABord
import com.faciligo.commun.ui.defilerDansLeChamp
import com.faciligo.commun.ui.AccordEnvoi
import android.content.ActivityNotFoundException
import android.content.ClipboardManager
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.FileProvider
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import com.faciligo.commun.ocr.LecteurPhoto
import com.faciligo.commun.texte.AssemblagePages
import java.io.File
import androidx.lifecycle.lifecycleScope
import com.google.android.gms.ads.AdRequest
import com.faciligo.decodeme.App
import com.faciligo.decodeme.BuildConfig
import com.faciligo.decodeme.R
import com.faciligo.decodeme.databinding.ActivityMainBinding
import kotlinx.coroutines.launch

/** Écran d'accueil : coller le texte du document à décoder. */
class MainActivity : AppCompatActivity() {

    private lateinit var binding: ActivityMainBinding
    private val app get() = application as App
    private val lecteurPhoto by lazy { LecteurPhoto(applicationContext) }
    private val lecteurDocument by lazy { LecteurDocument(applicationContext, lecteurPhoto) }

    private companion object {
        const val CLE_PHOTO = "photo_en_cours"
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        // Avant super.onCreate : sinon l'écran de démarrage ne se retire pas correctement.
        installSplashScreen()
        super.onCreate(savedInstanceState)
        binding = ActivityMainBinding.inflate(layoutInflater)
        setContentView(binding.root)
        afficherBordABord(binding.root)
        // Seulement au vrai lancement : pas après une rotation ni au retour de l'appareil photo.
        if (savedInstanceState == null) montrerDemarrage()

        binding.champTexte.setText(app.prefs.derniereLangueTexte)
        binding.btnDecoder.setOnClickListener { lancer() }
        binding.btnEffacer.setOnClickListener { binding.champTexte.text?.clear() }
        binding.champTexte.defilerDansLeChamp()
        binding.btnDocument.setOnClickListener { choisirDocument() }
        binding.btnPhoto.setOnClickListener { ouvrirAppareilPhoto() }
        binding.btnColler.setOnClickListener { collerPressePapier() }
        photoEnCours = savedInstanceState?.getString(CLE_PHOTO)?.let(::File)
        binding.lienReglages.setOnClickListener {
            startActivity(Intent(this, SettingsActivity::class.java))
        }

        // RGPD : rien côté publicité ne s'exécute avant que le consentement soit réglé.
        app.consentement.demander(this, debug = BuildConfig.DEBUG) { pret ->
            if (pret) {
                app.initialiserPubsSiConsentement()
                binding.bannierePub.loadAd(AdRequest.Builder().build())
            }
        }
    }

    /**
     * Image de démarrage en grand pendant 3 s, puis fondu. L'écran de démarrage du système ne
     * peut pas le faire : depuis Android 12, il réduit l'image à un petit rond.
     * Posée par-dessus l'accueil, qui se prépare derrière (pub) pendant ce temps.
     */
    private fun montrerDemarrage() {
        val racine = window.decorView as android.view.ViewGroup
        val image = android.widget.ImageView(this).apply {
            setImageResource(R.drawable.demarrage_image)
            setBackgroundColor(android.graphics.Color.WHITE)
            scaleType = android.widget.ImageView.ScaleType.FIT_CENTER
            val marge = (24 * resources.displayMetrics.density).toInt()
            setPadding(marge, marge, marge, marge)
            isClickable = true // l'accueil derrière ne reçoit pas les appuis
            setOnClickListener { cacherDemarrage(this, racine) } // un appui passe l'image
        }
        racine.addView(image, android.view.ViewGroup.LayoutParams(-1, -1))
        image.postDelayed({ cacherDemarrage(image, racine) }, 3_000)
    }

    private fun cacherDemarrage(image: android.view.View, racine: android.view.ViewGroup) {
        if (image.parent == null || image.tag == "fin") return
        image.tag = "fin"
        image.animate().alpha(0f).setDuration(300).withEndAction { racine.removeView(image) }.start()
    }

    override fun onResume() {
        super.onResume()
        if (app.effacerTexteAuRetour) {
            app.effacerTexteAuRetour = false
            binding.champTexte.text?.clear()
        }
    }

    // Document choisi dans le téléphone (PDF, image, Word, texte) : lu ici même, comme une photo.
    private val ouvrirDocument = registerForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) lireDocument(uri)
    }

    private fun choisirDocument() {
        try {
            ouvrirDocument.launch(LecteurDocument.TYPES)
        } catch (e: ActivityNotFoundException) {
            Toast.makeText(this, R.string.erreur_generique, Toast.LENGTH_LONG).show()
        }
    }

    private fun lireDocument(uri: Uri) {
        occupe(true)
        lifecycleScope.launch {
            try {
                val lu = lecteurDocument.lire(uri)
                ajouterTexte(lu.texte)
                val message = if (lu.pagesLues < lu.pagesTotal) {
                    getString(R.string.accueil_document_tronque, lu.pagesLues, lu.pagesTotal)
                } else {
                    getString(R.string.accueil_document_lu)
                }
                Toast.makeText(this@MainActivity, message, Toast.LENGTH_LONG).show()
            } catch (e: LecteurDocument.FormatNonGere) {
                Toast.makeText(this@MainActivity, R.string.accueil_document_format, Toast.LENGTH_LONG).show()
            } catch (e: Exception) {
                // Aucun texte, PDF protégé, fichier abîmé : même conseil.
                app.journaliser("document illisible : ${e.javaClass.simpleName} ${e.message}")
                Toast.makeText(this@MainActivity, R.string.accueil_document_illisible, Toast.LENGTH_LONG).show()
            } finally {
                occupe(false)
            }
        }
    }

    private fun occupe(oui: Boolean) {
        binding.btnDocument.isEnabled = !oui
        binding.btnPhoto.isEnabled = !oui
        binding.btnColler.isEnabled = !oui
        binding.btnDocument.setText(if (oui) R.string.accueil_lecture else R.string.accueil_document)
    }

    private fun ajouterTexte(texte: String) {
        val apres = AssemblagePages.ajouter(binding.champTexte.text?.toString().orEmpty(), texte)
        binding.champTexte.setText(apres)
        binding.champTexte.setSelection(apres.length)
    }

    // Photo : l'appareil photo du téléphone la prend (pas de permission CAMERA à demander),
    // elle est lue ici même puis effacée. Chaque photo ajoute une page à la suite.
    private var photoEnCours: File? = null

    private val prendrePhoto = registerForActivityResult(ActivityResultContracts.TakePicture()) { ok ->
        val fichier = photoEnCours ?: return@registerForActivityResult
        photoEnCours = null
        if (ok) lirePhoto(fichier) else fichier.delete()
    }

    private fun ouvrirAppareilPhoto() {
        val dossier = File(cacheDir, "photos").apply { mkdirs() }
        val fichier = File(dossier, "page_${System.currentTimeMillis()}.jpg")
        photoEnCours = fichier
        val uri = FileProvider.getUriForFile(this, "$packageName.photos", fichier)
        try {
            prendrePhoto.launch(uri)
        } catch (e: ActivityNotFoundException) {
            photoEnCours = null
            Toast.makeText(this, R.string.erreur_generique, Toast.LENGTH_LONG).show()
        }
    }

    private fun lirePhoto(fichier: File) {
        binding.btnPhoto.isEnabled = false
        binding.btnPhoto.setText(R.string.accueil_photo_lecture)
        lifecycleScope.launch {
            try {
                val page = lecteurPhoto.lire(Uri.fromFile(fichier))
                val avant = binding.champTexte.text?.toString().orEmpty()
                val apres = AssemblagePages.ajouter(avant, page)
                binding.champTexte.setText(apres)
                binding.champTexte.setSelection(apres.length)
                Toast.makeText(this@MainActivity, R.string.accueil_photo_page_ajoutee, Toast.LENGTH_LONG).show()
            } catch (e: Exception) {
                // Aucun texte trouvé ou photo illisible : même conseil dans les deux cas.
                Toast.makeText(this@MainActivity, R.string.accueil_photo_rien, Toast.LENGTH_LONG).show()
            } finally {
                fichier.delete()
                binding.btnPhoto.isEnabled = true
                binding.btnPhoto.setText(R.string.accueil_photo)
            }
        }
    }

    private fun collerPressePapier() {
        val presse = getSystemService(ClipboardManager::class.java)
        val texte = presse?.primaryClip?.takeIf { it.itemCount > 0 }
            ?.getItemAt(0)?.coerceToText(this)?.toString().orEmpty()
        if (texte.isBlank()) {
            Toast.makeText(this, R.string.accueil_presse_papier_vide, Toast.LENGTH_LONG).show()
            return
        }
        val apres = AssemblagePages.ajouter(binding.champTexte.text?.toString().orEmpty(), texte)
        binding.champTexte.setText(apres)
        binding.champTexte.setSelection(apres.length)
    }

    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        // Android peut fermer l'appli pendant que l'appareil photo est ouvert.
        photoEnCours?.let { outState.putString(CLE_PHOTO, it.absolutePath) }
    }

    private fun lancer() {
        val texte = binding.champTexte.text?.toString().orEmpty()
        app.prefs.derniereLangueTexte = texte
        // Avant le tout premier envoi à Gemini : dire où part le texte, et laisser choisir.
        AccordEnvoi.demander(
            this,
            // Texte vide : rien ne part, l'écran suivant le dit.
            dejaDonne = app.prefs.accordEnvoi || texte.isBlank(),
            titre = R.string.accord_titre,
            message = R.string.accord_message,
            boutonAccepter = R.string.accord_accepter,
            boutonAnnuler = R.string.accord_annuler,
            accepter = { app.prefs.accordEnvoi = true },
        ) { startActivity(ResultActivity.nouvelle(this, texte)) }
    }
}
