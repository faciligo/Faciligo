package com.faciligo.commun.document

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Color
import android.graphics.pdf.PdfRenderer
import android.net.Uri
import android.provider.OpenableColumns
import com.faciligo.commun.ocr.LecteurPhoto
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Lit un document choisi dans le téléphone (PDF, image, Word, texte), SUR le téléphone :
 * le fichier n'est jamais envoyé. Seul le texte lu arrive dans le champ, où la personne
 * peut le vérifier avant de lancer l'analyse.
 *
 * PDF : chaque page est dessinée en image puis lue comme une photo. Ça marche aussi bien
 * pour un PDF « scanné » que pour un PDF de texte, sans bibliothèque PDF à embarquer.
 */
class LecteurDocument(private val context: Context, private val lecteurPhoto: LecteurPhoto) {

    /** [pagesLues] < [pagesTotal] : le PDF était trop long, la fin n'a pas été lue. */
    data class Lu(val texte: String, val pagesLues: Int = 1, val pagesTotal: Int = 1)

    class FormatNonGere(val nom: String) : Exception("format non géré : $nom")

    suspend fun lire(uri: Uri): Lu {
        val nom = nomFichier(uri)
        val type = context.contentResolver.getType(uri).orEmpty()
        return when {
            type == "application/pdf" || nom.endsWith(".pdf", true) -> lirePdf(uri)
            type.startsWith("image/") -> Lu(lecteurPhoto.lire(uri))
            type == DOCX || nom.endsWith(".docx", true) -> withContext(Dispatchers.IO) {
                Lu(ouvrir(uri) { TexteWord.extraire(it) })
            }
            type.startsWith("text/") || nom.endsWith(".txt", true) -> withContext(Dispatchers.IO) {
                Lu(ouvrir(uri) { it.readBytes().toString(Charsets.UTF_8) })
            }
            else -> throw FormatNonGere(nom.ifBlank { type })
        }.also { if (it.texte.isBlank()) throw LecteurPhoto.AucunTexte() }
    }

    private suspend fun lirePdf(uri: Uri): Lu {
        val descripteur = withContext(Dispatchers.IO) { context.contentResolver.openFileDescriptor(uri, "r") }
            ?: throw FormatNonGere("pdf")
        // Un PDF protégé par mot de passe fait échouer PdfRenderer (SecurityException) :
        // l'écran le traite comme un document illisible.
        return PdfRenderer(descripteur).use { pdf ->
            val total = pdf.pageCount
            val aLire = minOf(total, PAGES_MAX)
            val pages = mutableListOf<String>()
            for (i in 0 until aLire) {
                val image = withContext(Dispatchers.IO) {
                    pdf.openPage(i).use { page ->
                        // Environ 200 points par pouce : assez net pour la lecture, sans
                        // exploser la mémoire sur une grande page.
                        val echelle = minOf(LARGEUR_MAX.toFloat() / page.width, 200f / 72f)
                        val bitmap = Bitmap.createBitmap(
                            (page.width * echelle).toInt(), (page.height * echelle).toInt(), Bitmap.Config.ARGB_8888,
                        )
                        // Fond blanc : sinon le fond est transparent et la lecture échoue.
                        bitmap.eraseColor(Color.WHITE)
                        page.render(bitmap, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
                        bitmap
                    }
                }
                try {
                    pages += lecteurPhoto.lire(image)
                } catch (_: LecteurPhoto.AucunTexte) {
                    // Page blanche ou simple image : on passe à la suivante.
                } finally {
                    image.recycle()
                }
            }
            Lu(pages.joinToString("\n\n"), aLire, total)
        }
    }

    private fun <T> ouvrir(uri: Uri, lire: (java.io.InputStream) -> T): T =
        (context.contentResolver.openInputStream(uri) ?: throw FormatNonGere("illisible")).use(lire)

    private fun nomFichier(uri: Uri): String = try {
        context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { c ->
            if (c.moveToFirst()) c.getString(0).orEmpty() else ""
        }.orEmpty()
    } catch (_: Exception) {
        uri.lastPathSegment.orEmpty()
    }

    companion object {
        const val DOCX = "application/vnd.openxmlformats-officedocument.wordprocessingml.document"

        /** Types proposés dans le sélecteur de fichiers. */
        val TYPES = arrayOf("application/pdf", "image/*", "text/plain", DOCX)

        /** 20 pages ≈ la longueur maximale acceptée par l'analyse (AnalyseUseCase.LONGUEUR_MAX). */
        const val PAGES_MAX = 20
        private const val LARGEUR_MAX = 2000
    }
}
