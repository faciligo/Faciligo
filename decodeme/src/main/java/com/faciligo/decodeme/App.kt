package com.faciligo.decodeme

import com.faciligo.commun.pub.FrequencePub
import android.app.Application
import android.content.Context
import android.content.res.Configuration
import com.google.android.gms.ads.MobileAds
import com.faciligo.commun.ia.ClientGemini
import com.faciligo.commun.ia.NettoyageAncienneIa
import com.faciligo.decodeme.data.gemini.GeminiDecoder
import com.faciligo.commun.pub.Consentement
import com.faciligo.decodeme.data.prefs.Prefs
import com.faciligo.decodeme.domain.DecodeUseCase
import java.io.PrintWriter
import java.io.StringWriter
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/** Point d'assemblage des composants (pas de framework d'injection, pour rester lisible). */
class App : Application() {

    val prefs: Prefs by lazy { Prefs(this) }

    /** Plafond de la pub plein écran, commun à tous les écrans (voir FrequencePub). */
    val frequencePub = com.faciligo.commun.pub.FrequencePub()

    /**
     * Posé par « Expliquer un autre courrier », lu une seule fois par l'accueil au retour.
     * Un simple drapeau plutôt que « texte vide dans les préférences » : au retour de
     * l'appareil photo, le texte lu n'est pas encore enregistré et ne doit pas être effacé.
     */
    var effacerTexteAuRetour = false

    val consentement: Consentement by lazy { Consentement(::journaliser) }

    private var pubsInitialisees = false

    /**
     * À appeler seulement après que [Consentement.demander] a répondu vrai : initialiser
     * le SDK avant d'avoir le consentement est exactement l'erreur qu'on corrige.
     * Idempotent : peut être appelée depuis chaque écran sans effet de bord.
     */
    fun initialiserPubsSiConsentement() {
        if (pubsInitialisees) return
        pubsInitialisees = true
        MobileAds.initialize(this) { info ->
            journaliser("ads init : ${info.adapterStatusMap.mapValues { it.value.description }}")
        }
    }

    /** Clé Gemini de DecodeMe (local.properties → BuildConfig), jamais écrite dans le code. */
    private val clientGemini: ClientGemini by lazy { ClientGemini(BuildConfig.GEMINI_API_KEY) }

    val decoder: DecodeUseCase by lazy {
        DecodeUseCase(decodeur = { GeminiDecoder(clientGemini, ::promptDecodage, ::journaliser) })
    }

    /** Prompt du décodage, relu à chaque appel : un changement de langue s'applique tout de suite. */
    fun promptDecodage(): Pair<String, String> {
        val locale = prefs.localeSortie
        // Nom anglais + endonyme (« French (français) ») : les deux ancrent mieux
        // la langue de sortie qu'un nom seul.
        val nomLangue = "${locale.getDisplayLanguage(Locale.ENGLISH)} (${locale.getDisplayLanguage(locale)})"
        val systeme = getString(R.string.prompt_systeme, nomLangue, exemplePourLangue(locale))
        val rappel = getString(R.string.prompt_langue, nomLangue)
        return systeme to rappel
    }

    /**
     * Exemple de simplification, lu dans les ressources de la langue de sortie — qui n'est
     * pas forcément celle de l'interface (un expatrié peut vouloir l'appli en français et
     * la fiche en arabe). Les langues sans exemple rédigé retombent sur l'anglais de
     * `values/`. Un modèle suit souvent la langue de l'exemple plus que la consigne
     * « écris en X » (constaté avec ExplainMe) : à surveiller.
     */
    private fun exemplePourLangue(locale: Locale): String = contextePourLocale(locale).getString(R.string.prompt_exemple)

    /**
     * Contexte dont les ressources sont dans [locale], indépendamment de la langue de
     * l'interface. Sert à la fois pour l'exemple du prompt et pour les libellés de la
     * fiche (« En résumé », « Points clés »…) : ces libellés doivent suivre la langue de
     * la fiche elle-même, pas celle des menus — un décalage repéré après le premier
     * portage multilingue, où les deux suivaient encore la langue de l'interface.
     */
    fun contextePourLocale(locale: Locale): Context {
        val config = Configuration(resources.configuration).apply { setLocale(locale) }
        return createConfigurationContext(config)
    }

    // --- Diagnostic sans adb : journal et trace du dernier plantage, relus depuis l'accueil ---

    private val diagnostic by lazy { getSharedPreferences("diagnostic", Context.MODE_PRIVATE) }

    var dernierPlantage: String?
        get() = diagnostic.getString(PLANTAGE, null)
        set(v) {
            diagnostic.edit().apply { if (v == null) remove(PLANTAGE) else putString(PLANTAGE, v) }.commit()
        }

    var journal: String
        get() = diagnostic.getString(JOURNAL, "").orEmpty()
        set(v) = diagnostic.edit().putString(JOURNAL, v).apply()

    fun journaliser(ligne: String) {
        val quand = SimpleDateFormat("HH:mm:ss.SSS", Locale.ROOT).format(Date())
        val lignes = journal.split("\n").filter { it.isNotBlank() } + "$quand · $ligne"
        journal = lignes.takeLast(80).joinToString("\n")
    }

    override fun onCreate() {
        super.onCreate()
        installerCapturePlantage()
        // Pas d'initialisation des pubs ici : elle attend le consentement RGPD,
        // demandé depuis MainActivity (voir Consentement, initialiserPubsSiConsentement).
        // Une seule fois : rend la place prise par l'ancienne IA du téléphone (762 Mo).
        NettoyageAncienneIa.nettoyerUneFois(this, ::journaliser)
        prefs.oublierAncienneIa()
    }

    private fun installerCapturePlantage() {
        val precedent = Thread.getDefaultUncaughtExceptionHandler()
        Thread.setDefaultUncaughtExceptionHandler { fil, e ->
            try {
                val quand = SimpleDateFormat("dd/MM HH:mm", Locale.ROOT).format(Date())
                val pile = StringWriter().also { e.printStackTrace(PrintWriter(it)) }.toString()
                dernierPlantage = "v${BuildConfig.VERSION_NAME} (${BuildConfig.VERSION_CODE}) · $quand · ${fil.name}\n\n$pile"
            } catch (_: Throwable) {
            }
            precedent?.uncaughtException(fil, e)
        }
    }

    private companion object {
        const val PLANTAGE = "plantage"
        const val JOURNAL = "journal"
    }
}
