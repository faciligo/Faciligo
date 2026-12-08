package com.faciligo.decodeme

import com.faciligo.decodeme.domain.Fiche
import org.junit.Assert.assertEquals
import org.junit.Test

class FicheTest {

    private fun fiche(resume: String, vararg points: String) = Fiche(resume, points.toList(), "Rien.", null, null)

    @Test
    fun `les points qui repetent le resume sont retires (cas reel v0_41)`() {
        val f = fiche(
            "The lease agreement is for a duration of 3 years, starting from December 1, 2012.",
            "The lease agreement is for a duration of 3 years.",
            "The lease agreement is for a duration of 3 years, starting from December 1, 2012.",
            "The lease agreement is for a duration of 3 years, starting from December 1, 2012.",
        ).sansRepetitions()
        assertEquals(emptyList<String>(), f.pointsCles)
    }

    @Test
    fun `les points differents sont gardes dans l'ordre`() {
        val f = fiche("Tu dois payer 312 €.", "Tu as jusqu'au 15 novembre.", "Sinon, on le prend sur tes aides.").sansRepetitions()
        assertEquals(listOf("Tu as jusqu'au 15 novembre.", "Sinon, on le prend sur tes aides."), f.pointsCles)
    }

    @Test
    fun `un doublon entre deux points ne reste qu'une fois, ponctuation et casse ignorees`() {
        val f = fiche("Résumé.", "Le loyer est de 650 €.", "le loyer est de 650 € !").sansRepetitions()
        assertEquals(listOf("Le loyer est de 650 €."), f.pointsCles)
    }
}
