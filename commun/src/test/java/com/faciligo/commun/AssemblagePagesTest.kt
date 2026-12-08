package com.faciligo.commun

import com.faciligo.commun.texte.AssemblagePages
import org.junit.Assert.assertEquals
import org.junit.Test

class AssemblagePagesTest {

    @Test
    fun `premiere page dans un champ vide`() {
        assertEquals("Bonjour", AssemblagePages.ajouter("", "  Bonjour  "))
    }

    @Test
    fun `seconde page ajoutee a la suite avec une ligne vide`() {
        assertEquals("Page 1\n\nPage 2", AssemblagePages.ajouter("Page 1\n", "Page 2"))
    }

    @Test
    fun `photo sans texte ne change rien`() {
        assertEquals("Page 1", AssemblagePages.ajouter("Page 1", " \n "))
    }

    @Test
    fun `espaces et lignes vides en trop nettoyes`() {
        assertEquals("A b\n\nC", AssemblagePages.nettoyer("A   b\n\n\n\n  C  "))
    }
}
