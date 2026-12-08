package com.faciligo.decodeme

import com.faciligo.commun.ia.Avancement
import com.faciligo.commun.ia.ErreurIa
import com.faciligo.decodeme.domain.DecodeUseCase
import com.faciligo.decodeme.domain.Decodeur
import com.faciligo.decodeme.domain.Fiche
import com.faciligo.decodeme.domain.ReponseDecodage
import com.faciligo.decodeme.domain.Resultat
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** Gemini seul : chaque panne doit donner un message clair, et rien de personnel ne part. */
class DecodeUseCaseTest {

    private val fiche = Fiche("Résumé.", listOf("Point."), "Rien.", null, null)

    /** Faux moteur qui garde le texte reçu. */
    private class Faux(val reponse: suspend () -> ReponseDecodage) : Decodeur {
        var appels = 0
        var recu = ""
        override suspend fun decoder(texteDocument: String, progression: (Avancement) -> Unit): ReponseDecodage {
            appels++
            recu = texteDocument
            return reponse()
        }
    }

    private fun useCase(faux: Decodeur) = DecodeUseCase(decodeur = { faux })

    @Test
    fun `la fiche vient de Gemini`() = runTest {
        val faux = Faux { ReponseDecodage.Texte(fiche) }
        val r = useCase(faux).decoder("Un courrier.")
        assertEquals(fiche, (r as Resultat.Ok).fiche)
        assertEquals(1, faux.appels)
    }

    @Test
    fun `un texte vide ne lance pas l'IA`() = runTest {
        val faux = Faux { ReponseDecodage.Texte(fiche) }
        val r = useCase(faux).decoder("   ")
        assertEquals(Resultat.Erreur.Genre.TEXTE_VIDE, (r as Resultat.Erreur).genre)
        assertEquals(0, faux.appels)
    }

    @Test
    fun `les donnees personnelles sont masquees avant l'envoi`() = runTest {
        val faux = Faux { ReponseDecodage.Texte(fiche) }
        val r = useCase(faux).decoder("Écrivez à jean.dupont@exemple.fr ou au 01 42 68 53 00.")
        assertFalse(faux.recu.contains("jean.dupont"))
        assertFalse(faux.recu.contains("68 53"))
        assertEquals(2, (r as Resultat.Ok).masquages)
    }

    @Test
    fun `les points repetes sont retires`() = runTest {
        val faux = Faux { ReponseDecodage.Texte(fiche.copy(pointsCles = listOf("Résumé.", "Autre chose."))) }
        val r = useCase(faux).decoder("Un courrier.")
        assertEquals(listOf("Autre chose."), (r as Resultat.Ok).fiche.pointsCles)
    }

    @Test
    fun `chaque panne de Gemini a son message`() = runTest {
        mapOf(
            ErreurIa.Genre.TROP_DE_DEMANDES to Resultat.Erreur.Genre.TROP_DE_DEMANDES,
            ErreurIa.Genre.PAS_INTERNET to Resultat.Erreur.Genre.PAS_INTERNET,
            ErreurIa.Genre.CLE_INVALIDE to Resultat.Erreur.Genre.CLE_INVALIDE,
            ErreurIa.Genre.AUTRE to Resultat.Erreur.Genre.AUTRE,
        ).forEach { (panne, attendu) ->
            val r = useCase(Faux { throw ErreurIa(panne, "détail") }).decoder("Un courrier.")
            assertEquals(attendu, (r as Resultat.Erreur).genre)
            assertEquals("détail", r.detail)
        }
    }

    @Test
    fun `un refus devient une erreur qu'on peut reessayer`() = runTest {
        val r = useCase(Faux { ReponseDecodage.Refus }).decoder("Un courrier.")
        assertEquals(Resultat.Erreur.Genre.AUTRE, (r as Resultat.Erreur).genre)
        assertTrue(r.detail!!.contains("refusée"))
    }
}
