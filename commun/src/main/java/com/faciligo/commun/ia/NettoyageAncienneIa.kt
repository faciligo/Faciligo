package com.faciligo.commun.ia

import android.app.DownloadManager
import android.content.Context
import java.io.File

/**
 * Libère la place de l'ancienne IA sur le téléphone (762 Mo, avant elle 2 Go), devenue
 * inutile depuis le passage à Gemini (DecodeMe v0.43 / SpotTheTrap v0.8). Fait une seule
 * fois par installation : ensuite, il n'y a plus rien à effacer.
 */
object NettoyageAncienneIa {

    private const val FICHIER_PREFS = "nettoyage_ia"
    private const val FAIT = "fait_v1"
    private val DOSSIERS = listOf("modele_qwen", "modele_banc_essai")
    /** Morceau du nom du fichier téléchargé autrefois, pour retrouver un téléchargement oublié. */
    private const val MOT_URL = "Qwen2.5-1.5B-Instruct"

    fun nettoyerUneFois(context: Context, journaliser: (String) -> Unit) {
        val prefs = context.getSharedPreferences(FICHIER_PREFS, Context.MODE_PRIVATE)
        if (prefs.getBoolean(FAIT, false)) return
        try {
            annulerTelechargements(context)
            val racines = listOfNotNull(context.getExternalFilesDir(null), context.filesDir)
            for (racine in racines) for (nom in DOSSIERS) {
                val dossier = File(racine, nom)
                if (dossier.exists() && dossier.deleteRecursively()) journaliser("ancienne IA effacée : $nom")
            }
            File(context.cacheDir, "litertlm").deleteRecursively()
        } catch (t: Throwable) {
            // Jamais bloquant : au pire, la place n'est pas rendue.
            journaliser("nettoyage ancienne IA : ${t.javaClass.simpleName} ${t.message}")
        }
        prefs.edit().putBoolean(FAIT, true).apply()
    }

    /** Un téléchargement du modèle encore en cours le recréerait juste après l'effacement. */
    private fun annulerTelechargements(context: Context) {
        val dm = context.getSystemService(Context.DOWNLOAD_SERVICE) as? DownloadManager ?: return
        val ids = mutableListOf<Long>()
        dm.query(DownloadManager.Query())?.use { c ->
            while (c.moveToNext()) {
                val uri = c.getString(c.getColumnIndexOrThrow(DownloadManager.COLUMN_URI)).orEmpty()
                if (MOT_URL in uri) ids += c.getLong(c.getColumnIndexOrThrow(DownloadManager.COLUMN_ID))
            }
        }
        if (ids.isNotEmpty()) dm.remove(*ids.toLongArray())
    }
}
