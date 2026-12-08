package com.faciligo.commun

import com.faciligo.commun.document.TexteWord
import org.junit.Assert.assertEquals
import org.junit.Test
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream

class TexteWordTest {

    private val xml = """<?xml version="1.0"?><w:document><w:body>""" +
        """<w:p><w:r><w:t>Article 1 &amp; 2</w:t></w:r></w:p>""" +
        """<w:p><w:r><w:t xml:space="preserve">Durée :</w:t><w:tab/><w:t>24 mois</w:t></w:r></w:p>""" +
        """<w:p><w:r><w:t>Frais</w:t><w:br/><w:t>50&#160;€ &#x2014; &quot;fixes&quot;</w:t></w:r></w:p>""" +
        """</w:body></w:document>"""

    @Test
    fun `garde les paragraphes et decode les entites`() {
        assertEquals("Article 1 & 2\nDurée : 24 mois\nFrais\n50 € — \"fixes\"", TexteWord.depuisXml(xml))
    }

    @Test
    fun `lit le texte dans un vrai fichier docx`() {
        val zip = ByteArrayOutputStream().also { sortie ->
            ZipOutputStream(sortie).use { z ->
                z.putNextEntry(ZipEntry("[Content_Types].xml")); z.write("<x/>".toByteArray()); z.closeEntry()
                z.putNextEntry(ZipEntry("word/document.xml")); z.write(xml.toByteArray()); z.closeEntry()
            }
        }.toByteArray()
        assertEquals("Article 1 & 2", TexteWord.extraire(ByteArrayInputStream(zip)).lines().first())
    }

    @Test(expected = TexteWord.PasUnDocx::class)
    fun `un zip qui n'est pas un docx est signale`() {
        val zip = ByteArrayOutputStream().also { sortie ->
            ZipOutputStream(sortie).use { z -> z.putNextEntry(ZipEntry("autre.txt")); z.write(1); z.closeEntry() }
        }.toByteArray()
        TexteWord.extraire(ByteArrayInputStream(zip))
    }
}
