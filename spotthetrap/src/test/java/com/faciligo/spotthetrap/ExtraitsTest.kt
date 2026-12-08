package com.faciligo.spotthetrap

import com.faciligo.spotthetrap.domain.Analyse
import com.faciligo.spotthetrap.domain.Extraits
import com.faciligo.spotthetrap.domain.Piege
import com.faciligo.spotthetrap.domain.TypePiege
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ExtraitsTest {

    private val contrat = "Article 4 – Durée. L’abonnement est souscrit pour 24 mois.\nIl est ensuite renouvelé automatiquement par périodes d'un an."

    private fun retrouve(extrait: String) =
        Extraits.verifier(Analyse(listOf(Piege(TypePiege.ENGAGEMENT, extrait, "x"))), contrat).pieges[0].retrouve

    @Test
    fun `retrouve un extrait malgre majuscules, espaces et apostrophes differentes`() {
        assertTrue(retrouve("l'abonnement est souscrit pour 24 MOIS."))
        assertTrue(retrouve("« renouvelé automatiquement »"))
        assertTrue(retrouve("périodes d’un an"))
    }

    @Test
    fun `retrouve un extrait coupe par des points de suspension`() {
        assertTrue(retrouve("souscrit pour 24 mois … renouvelé automatiquement"))
    }

    @Test
    fun `ne retrouve pas un extrait invente ou modifie`() {
        assertFalse(retrouve("souscrit pour 12 mois"))
        assertFalse(retrouve(""))
    }

    @Test
    fun `dedoublonne le meme passage vu dans deux parties`() {
        val p = listOf(
            Piege(TypePiege.FRAIS, "Frais de 50 €.", "a"),
            Piege(TypePiege.FRAIS, "frais de 50 €", "b"),
            Piege(TypePiege.AUTRE, "autre chose", "c"),
        )
        assertEquals(listOf("a", "c"), Extraits.dedoublonner(p).map { it.explication })
    }

    @Test
    fun `groupe par type dans l'ordre d'affichage`() {
        val a = Analyse(
            listOf(
                Piege(TypePiege.DONNEES, "d", "d"),
                Piege(TypePiege.ENGAGEMENT, "e", "e"),
                Piege(TypePiege.DONNEES, "d2", "d2"),
            )
        )
        assertEquals(listOf(TypePiege.ENGAGEMENT, TypePiege.DONNEES), a.parType().keys.toList())
        assertEquals(2, a.parType()[TypePiege.DONNEES]!!.size)
    }
}
