package com.faciligo.spotthetrap

import com.faciligo.spotthetrap.data.ia.ExtracteurAnalyse
import com.faciligo.spotthetrap.domain.TypePiege
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Sorties possibles d'un petit modèle sans décodage contraint : JSON propre, enrobé de
 * Markdown, précédé de bavardage, cassé ou coupé par la limite de jetons. Jamais de plantage.
 */
class ExtracteurAnalyseTest {

    private val json = """
        {"pieges":[
          {"type":"engagement","extrait":"reconduit tacitement","explication":"Le contrat repart tout seul."},
          {"type":"frais","extrait":"50 € de frais","explication":"Arrêter coûte 50 €."}
        ]}
    """.trimIndent()

    @Test
    fun `lit un JSON propre`() {
        val (analyse, erreur) = ExtracteurAnalyse.extraire(json)
        assertNull(erreur)
        assertEquals(2, analyse!!.pieges.size)
        assertEquals(TypePiege.ENGAGEMENT, analyse.pieges[0].type)
        assertEquals("50 € de frais", analyse.pieges[1].extrait)
    }

    @Test
    fun `lit un JSON enrobe de Markdown et de bavardage`() {
        val (analyse, _) = ExtracteurAnalyse.extraire("Voici :\n```json\n$json\n```\nBonne lecture !")
        assertEquals(2, analyse!!.pieges.size)
    }

    @Test
    fun `une liste vide est une vraie reponse`() {
        val (analyse, erreur) = ExtracteurAnalyse.extraire("""{"pieges":[]}""")
        assertNull(erreur)
        assertTrue(analyse!!.pieges.isEmpty())
    }

    @Test
    fun `garde les pieges complets d'une reponse coupee par la limite de jetons`() {
        val (analyse, remarque) = ExtracteurAnalyse.extraire(
            """{"pieges":[{"type":"engagement","extrait":"24 mois","explication":"Tu es bloqué 24 mois."},""" +
                """{"type":"frais","extrait":"pénalité de"""
        )
        assertEquals(1, analyse!!.pieges.size)
        assertEquals("Tu es bloqué 24 mois.", analyse.pieges[0].explication)
        assertNotNull("la réparation doit rester visible dans le journal", remarque)
    }

    @Test
    fun `type mal ecrit ou cle en majuscule`() {
        val (analyse, _) = ExtracteurAnalyse.extraire(
            """{"Pieges":[{"Type":"Données","extrait":"partenaires","Explication":"Tes infos sont partagées."},""" +
                """{"type":"renouvellement","extrait":"x","explication":"Ça repart."},""" +
                """{"type":"???","extrait":"y","explication":"Autre chose."}]}"""
        )
        assertEquals(listOf(TypePiege.DONNEES, TypePiege.ENGAGEMENT, TypePiege.AUTRE), analyse!!.pieges.map { it.type })
    }

    @Test
    fun `ecarte un piege sans explication`() {
        val (analyse, _) = ExtracteurAnalyse.extraire("""{"pieges":[{"type":"frais","extrait":"x","explication":""}]}""")
        assertTrue(analyse!!.pieges.isEmpty())
    }

    @Test
    fun `retire un bloc de reflexion`() {
        val (analyse, _) = ExtracteurAnalyse.extraire("<think>{pas ça}</think>$json")
        assertEquals(2, analyse!!.pieges.size)
    }

    @Test
    fun `signale l'absence de JSON sans planter`() {
        val (analyse, erreur) = ExtracteurAnalyse.extraire("Je ne peux pas analyser ce texte.")
        assertNull(analyse)
        assertNotNull(erreur)
    }

    @Test
    fun `le schema impose a Gemini liste les quatre types`() {
        // Un schéma mal formé ferait refuser chaque appel par Gemini (erreur 400).
        val schema = com.faciligo.spotthetrap.data.gemini.GeminiAnalyseur.schema()
        val types = schema.getJSONObject("properties").getJSONObject("pieges").getJSONObject("items")
            .getJSONObject("properties").getJSONObject("type").getJSONArray("enum")
        assertEquals(TypePiege.entries.map { it.cle }, (0 until types.length()).map { types.getString(it) })
    }
}
