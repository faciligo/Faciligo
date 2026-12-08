package com.faciligo.decodeme.data.prefs

import android.content.Context
import androidx.security.crypto.EncryptedSharedPreferences
import androidx.security.crypto.MasterKeys
import java.util.Locale

/**
 * Chiffrées : même si rien d'ultra-sensible n'y est stocké aujourd'hui, un document
 * administratif collé puis oublié ne doit pas traîner en clair sur le téléphone.
 */
class Prefs(context: Context) {

    private val masterKeyAlias = MasterKeys.getOrCreate(MasterKeys.AES256_GCM_SPEC)
    private val prefs = EncryptedSharedPreferences.create(
        "decodeme_prefs",
        masterKeyAlias,
        context,
        EncryptedSharedPreferences.PrefKeyEncryptionScheme.AES256_SIV,
        EncryptedSharedPreferences.PrefValueEncryptionScheme.AES256_GCM,
    )

    var derniereLangueTexte: String
        get() = prefs.getString(TEXTE_BROUILLON, "").orEmpty()
        set(v) = prefs.edit().putString(TEXTE_BROUILLON, v).apply()

    /**
     * Vrai quand la personne a accepté, une fois, que le texte (données personnelles
     * masquées) parte chez Google Gemini pour être expliqué.
     */
    var accordEnvoi: Boolean
        get() = prefs.getBoolean(ACCORD_ENVOI, false)
        set(v) = prefs.edit().putBoolean(ACCORD_ENVOI, v).apply()

    /** Efface les réglages de l'ancienne IA du téléphone (état du téléchargement, vitesses). */
    fun oublierAncienneIa() {
        val e = prefs.edit()
        ANCIENNES_CLES.forEach { e.remove(it) }
        e.apply()
    }

    /** Étiquette BCP-47 de la langue des fiches ; vide = langue du téléphone. */
    var langue: String
        get() = prefs.getString(LANGUE, "").orEmpty()
        set(v) = prefs.edit().putString(LANGUE, v).apply()

    /**
     * Langue dans laquelle la fiche est rédigée. Indépendante de la langue du document :
     * un expatrié reçoit un courrier en français et veut la fiche dans sa langue.
     * Si la langue du téléphone n'est pas dans la liste, on retombe sur l'anglais.
     */
    val localeSortie: Locale
        get() {
            if (langue.isNotBlank()) return Locale.forLanguageTag(langue)
            val systeme = Locale.getDefault()
            return if (systeme.language in LANGUES) systeme else Locale.ENGLISH
        }

    companion object {
        /**
         * Langues dans lesquelles la fiche peut être rédigée, plus large que celles de
         * l'interface. Choix guidé par les communautés qui lisent du courrier administratif
         * français sans maîtriser la langue. Gemini les écrit toutes ; à relire quand même
         * langue par langue.
         */
        val LANGUES = listOf("fr", "en", "es", "pt", "ar", "it", "de", "ro", "tr", "ru")

        private const val TEXTE_BROUILLON = "texte_brouillon"
        private const val LANGUE = "langue"
        private const val ACCORD_ENVOI = "accord_envoi_gemini"
        private val ANCIENNES_CLES = listOf(
            "local_impossible", "telechargement_modele", "modele_termine", "moteur_connu",
            "cal_ms_par_jeton", "cal_caracteres_par_seconde", "cal_caracteres_sortie", "cal_chargement_ms",
        )
    }
}
