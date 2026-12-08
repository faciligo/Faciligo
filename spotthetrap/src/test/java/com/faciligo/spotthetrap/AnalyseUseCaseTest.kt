package com.faciligo.spotthetrap

import com.faciligo.commun.ia.Avancement
import com.faciligo.commun.ia.ErreurIa
import com.faciligo.spotthetrap.domain.Analyse
import com.faciligo.spotthetrap.domain.AnalyseUseCase
import com.faciligo.spotthetrap.domain.Analyseur
import com.faciligo.spotthetrap.domain.Piege
import com.faciligo.spotthetrap.domain.ReponseAnalyse
import com.faciligo.spotthetrap.domain.Resultat
import com.faciligo.spotthetrap.domain.TypePiege
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** Gemini seul : chaque panne doit donner un message clair, et rien de personnel ne part. */
class AnalyseUseCaseTest {

    private val texte = "Le contrat est reconduit tacitement chaque année."
    private val analyse = Analyse(listOf(Piege(TypePiege.ENGAGEMENT, "reconduit tacitement", "Il repart tout seul.")))

    /** Faux moteur qui garde le texte reçu. */
    private class Faux(val reponse: suspend () -> ReponseAnalyse) : Analyseur {
        var appels = 0
        var recu = ""
        override suspend fun analyser(texteDocument: String, progression: (Avancement) -> Unit): ReponseAnalyse {
            appels++
            recu = texteDocument
            return reponse()
        }
    }

    private fun useCase(faux: Analyseur) = AnalyseUseCase(analyseur = { faux })

    @Test
    fun `l'analyse vient de Gemini`() = runTest {
        val faux = Faux { ReponseAnalyse.Texte(analyse) }
        val r = useCase(faux).analyser(texte)
        assertEquals(1, (r as Resultat.Ok).analyse.pieges.size)
        assertEquals(1, faux.appels)
    }

    @Test
    fun `les donnees personnelles sont masquees avant l'envoi`() = runTest {
        val faux = Faux { ReponseAnalyse.Texte(Analyse(emptyList())) }
        val r = useCase(faux).analyser("$texte Contact : marie@exemple.fr")
        assertFalse(faux.recu.contains("marie@"))
        assertEquals(1, (r as Resultat.Ok).masquages)
    }

    @Test
    fun `chaque panne de Gemini a son message`() = runTest {
        mapOf(
            ErreurIa.Genre.TROP_DE_DEMANDES to Resultat.Erreur.Genre.TROP_DE_DEMANDES,
            ErreurIa.Genre.PAS_INTERNET to Resultat.Erreur.Genre.PAS_INTERNET,
            ErreurIa.Genre.CLE_INVALIDE to Resultat.Erreur.Genre.CLE_INVALIDE,
            ErreurIa.Genre.AUTRE to Resultat.Erreur.Genre.AUTRE,
        ).forEach { (panne, attendu) ->
            val r = useCase(Faux { throw ErreurIa(panne, "détail") }).analyser(texte)
            assertEquals(attendu, (r as Resultat.Erreur).genre)
        }
    }

    @Test
    fun `un texte trop long est refuse sans appeler l IA`() = runTest {
        val faux = Faux { ReponseAnalyse.Texte(analyse) }
        val r = useCase(faux).analyser("a".repeat(AnalyseUseCase.LONGUEUR_MAX + 1))
        assertEquals(Resultat.Erreur.Genre.TROP_LONG, (r as Resultat.Erreur).genre)
        assertEquals(0, faux.appels)
    }

    @Test
    fun `un extrait invente est marque non retrouve, un vrai est retrouve`() = runTest {
        val avecInvention = Analyse(
            listOf(
                Piege(TypePiege.ENGAGEMENT, "Reconduit  tacitement", "Il repart tout seul."),
                Piege(TypePiege.FRAIS, "des frais de 50 € s'appliquent", "Inventé."),
            )
        )
        val r = useCase(Faux { ReponseAnalyse.Texte(avecInvention) }).analyser(texte)
        val pieges = (r as Resultat.Ok).analyse.pieges
        assertTrue(pieges[0].retrouve)
        assertFalse(pieges[1].retrouve)
    }

    @Test
    fun `aucun piege est un vrai resultat, pas une erreur`() = runTest {
        val r = useCase(Faux { ReponseAnalyse.Texte(Analyse(emptyList())) }).analyser(texte)
        assertTrue((r as Resultat.Ok).analyse.pieges.isEmpty())
    }
}
