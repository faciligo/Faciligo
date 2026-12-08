package com.faciligo.commun.document

import java.io.InputStream
import java.util.zip.ZipInputStream

/**
 * Texte d'un fichier Word (.docx), sans bibliothèque : un .docx est un zip, et le texte est
 * dans `word/document.xml`. On garde les paragraphes, on jette la mise en forme.
 * Les anciens .doc (format binaire d'avant 2007) ne sont pas lus.
 */
object TexteWord {

    class PasUnDocx : Exception("pas de word/document.xml dans ce fichier")

    fun extraire(flux: InputStream): String {
        ZipInputStream(flux).use { zip ->
            while (true) {
                val entree = zip.nextEntry ?: break
                if (entree.name == "word/document.xml") return depuisXml(zip.readBytes().toString(Charsets.UTF_8))
            }
        }
        throw PasUnDocx()
    }

    fun depuisXml(xml: String): String = xml
        .replace(Regex("<w:tab\\s*/>"), " ")
        .replace(Regex("<w:(br|cr)\\b[^>]*/>"), "\n")
        .replace("</w:p>", "\n")
        .replace(Regex("<[^>]+>"), "")
        .let(::entites)
        .lines()
        .map { it.trim() }
        .joinToString("\n")
        .replace(Regex("\n{3,}"), "\n\n")
        .trim()

    private fun entites(s: String): String = s
        .replace(Regex("&#x([0-9a-fA-F]+);")) { it.groupValues[1].toInt(16).let(::caractere) }
        .replace(Regex("&#(\\d+);")) { it.groupValues[1].toInt().let(::caractere) }
        .replace("&lt;", "<").replace("&gt;", ">").replace("&quot;", "\"").replace("&apos;", "'")
        .replace("&amp;", "&")

    private fun caractere(code: Int): String = String(Character.toChars(code))
}
