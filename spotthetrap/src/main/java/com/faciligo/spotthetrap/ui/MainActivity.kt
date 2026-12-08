package com.faciligo.spotthetrap.ui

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
import androidx.lifecycle.lifecycleScope
import com.google.android.gms.ads.AdRequest
import com.faciligo.spotthetrap.App
import com.faciligo.spotthetrap.BuildConfig
import com.faciligo.spotthetrap.R
import com.faciligo.commun.document.LecteurDocument
import com.faciligo.commun.ocr.LecteurPhoto
import com.faciligo.spotthetrap.databinding.ActivityMainBinding
import com.faciligo.spotthetrap.domain.AnalyseUseCase
import com.faciligo.commun.texte.AssemblagePages
import kotlinx.coroutines.launch
import java.io.File

/** Écran d'accueil : charger un document, le prendre en photo, ou coller son texte. */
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

        binding.champTexte.setText(app.prefs.derniereLangueTexte)
        binding.btnAnalyser.setOnClickListener { lancer() }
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

    override fun onResume() {
        super.onResume()
        if (app.effacerTexteAuRetour) {
            app.effacerTexteAuRetour = false
            binding.champTexte.text?.clear()
        }
    }

    // --- Document choisi dans le téléphone (PDF, image, Word, texte) : lu ici même ---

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

    // --- Photo : l'appareil photo du téléphone la prend (pas de permission CAMERA à demander),
    // elle est lue ici même puis effacée. Chaque photo ajoute une page à la suite. ---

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
        occupe(true)
        lifecycleScope.launch {
            try {
                ajouterTexte(lecteurPhoto.lire(Uri.fromFile(fichier)))
                Toast.makeText(this@MainActivity, R.string.accueil_photo_page_ajoutee, Toast.LENGTH_LONG).show()
            } catch (e: Exception) {
                Toast.makeText(this@MainActivity, R.string.accueil_photo_rien, Toast.LENGTH_LONG).show()
            } finally {
                fichier.delete()
                occupe(false)
            }
        }
    }

    /** Pendant une lecture, les trois boutons sont bloqués : deux lectures à la fois mélangeraient les pages. */
    private fun occupe(oui: Boolean) {
        binding.btnDocument.isEnabled = !oui
        binding.btnPhoto.isEnabled = !oui
        binding.btnColler.isEnabled = !oui
        binding.btnDocument.setText(if (oui) R.string.accueil_lecture else R.string.accueil_document)
    }

    private fun collerPressePapier() {
        val presse = getSystemService(ClipboardManager::class.java)
        val texte = presse?.primaryClip?.takeIf { it.itemCount > 0 }
            ?.getItemAt(0)?.coerceToText(this)?.toString().orEmpty()
        if (texte.isBlank()) {
            Toast.makeText(this, R.string.accueil_presse_papier_vide, Toast.LENGTH_LONG).show()
            return
        }
        ajouterTexte(texte)
    }

    /** Ajouté à la suite de ce qui est déjà dans le champ : un contrat peut venir en plusieurs pages. */
    private fun ajouterTexte(texte: String) {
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
        // Refusé ici plutôt que sur l'écran de résultat : un texte énorme passé à l'écran
        // suivant peut dépasser la taille maximale qu'Android accepte et faire planter l'appli.
        val longueur = texte.trim().length
        if (longueur > AnalyseUseCase.LONGUEUR_MAX) {
            Toast.makeText(this, getString(R.string.erreur_trop_long, longueur, AnalyseUseCase.LONGUEUR_MAX), Toast.LENGTH_LONG).show()
            return
        }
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
