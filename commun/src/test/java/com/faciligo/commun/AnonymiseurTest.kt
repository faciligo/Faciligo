package com.faciligo.commun

import com.faciligo.commun.ia.Anonymiseur
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class AnonymiseurTest {

    @Test
    fun `masque un IBAN francais avec espaces`() {
        val r = Anonymiseur.anonymiser("Virement sur FR76 3000 6000 0112 3456 7890 189 svp")
        assertTrue(r.texte.contains("[IBAN]"))
        assertFalse(r.texte.contains("3000 6000"))
        assertEquals(1, r.masquages)
    }

    @Test
    fun `masque une adresse e-mail`() {
        val r = Anonymiseur.anonymiser("Écrivez à service.client@impots.gouv.fr avant la date limite")
        assertTrue(r.texte.contains("[EMAIL]"))
        assertFalse(r.texte.contains("@impots.gouv.fr"))
    }

    @Test
    fun `masque un telephone francais dans ses formats courants`() {
        listOf("01 42 68 53 00", "0142685300", "01.42.68.53.00", "+33 1 42 68 53 00").forEach { numero ->
            val r = Anonymiseur.anonymiser("Appelez le $numero pour toute question")
            assertTrue("format non masqué : $numero", r.texte.contains("[TÉLÉPHONE]"))
        }
    }

    @Test
    fun `masque un numero de securite sociale et un numero fiscal`() {
        val r = Anonymiseur.anonymiser("NIR 1 85 05 78 006 084 36 — numéro fiscal 1234567890123")
        assertEquals(2, r.masquages)
        assertFalse(r.texte.contains("084 36"))
        assertFalse(r.texte.contains("1234567890123"))
    }

    // --- L'autre moitié du contrat : ne pas abîmer ce que la fiche doit extraire ---

    @Test
    fun `ne masque pas les montants`() {
        val r = Anonymiseur.anonymiser("Vous devez 1 245,60 € et recevrez 89 € de remboursement")
        assertEquals(0, r.masquages)
        assertTrue(r.texte.contains("1 245,60 €"))
        assertTrue(r.texte.contains("89 €"))
    }

    @Test
    fun `ne masque pas les dates`() {
        val r = Anonymiseur.anonymiser("À régler avant le 15/03/2026, déclaré le 12 mai 2025")
        assertEquals(0, r.masquages)
        assertTrue(r.texte.contains("15/03/2026"))
        assertTrue(r.texte.contains("12 mai 2025"))
    }

    @Test
    fun `ne masque pas une reference de dossier alphanumerique utile a l action`() {
        val r = Anonymiseur.anonymiser("Rappelez la référence AB-2026-114 dans votre courrier")
        assertEquals(0, r.masquages)
        assertTrue(r.texte.contains("AB-2026-114"))
    }

    @Test
    fun `laisse le texte intact quand il n y a rien a masquer`() {
        val texte = "Votre demande de logement social a été enregistrée. Aucune action de votre part."
        val r = Anonymiseur.anonymiser(texte)
        assertEquals(texte, r.texte)
        assertEquals(0, r.masquages)
    }
}
