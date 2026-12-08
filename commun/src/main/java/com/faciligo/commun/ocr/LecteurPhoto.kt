package com.faciligo.commun.ocr

import android.content.Context
import android.graphics.Bitmap
import android.net.Uri
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.text.TextRecognition
import com.google.mlkit.vision.text.latin.TextRecognizerOptions
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException

/**
 * Lit le texte d'une photo SUR le téléphone (ML Kit, version intégrée à l'appli) :
 * la photo n'est jamais envoyée. Seul le texte lu suit le circuit habituel, anonymiseur compris.
 */
class LecteurPhoto(private val context: Context) {

    class AucunTexte : Exception("aucun texte trouvé")

    private val lecteur by lazy { TextRecognition.getClient(TextRecognizerOptions.DEFAULT_OPTIONS) }

    /** fromFilePath tient compte de l'orientation de la photo (EXIF). */
    suspend fun lire(uri: Uri): String = lire(InputImage.fromFilePath(context, uri))

    /** Une page de PDF dessinée en image (voir LecteurDocument). */
    suspend fun lire(image: Bitmap): String = lire(InputImage.fromBitmap(image, 0))

    private suspend fun lire(image: InputImage): String {
        val texte = suspendCancellableCoroutine { suite ->
            lecteur.process(image)
                .addOnSuccessListener { resultat ->
                    // Les blocs arrivent dans l'ordre de lecture ; un bloc = un paragraphe.
                    suite.resume(resultat.textBlocks.joinToString("\n\n") { it.text })
                }
                .addOnFailureListener { suite.resumeWithException(it) }
        }
        if (texte.isBlank()) throw AucunTexte()
        return texte
    }
}
