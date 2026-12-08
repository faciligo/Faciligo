package com.faciligo.decodeme

import com.faciligo.decodeme.data.ia.ExtracteurFiche
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Les sorties réelles d'un petit modèle sans décodage contraint : JSON propre, mais aussi
 * enrobé de Markdown, précédé de bavardage, tronqué par la limite de jetons… Le banc
 * d'essai ne doit jamais planter là-dessus, seulement dire ce qui n'a pas marché.
 */
class ExtracteurFicheTest {

    private val jsonComplet = """
        {"resume": "On te doit 200 €.", "points_cles": ["Point 1", "Point 2"],
         "action": "Rien à faire.", "echeance": "15/03/2026", "montant": "200 €"}
    """.trimIndent()

    @Test
    fun `lit un JSON propre`() {
        val (fiche, erreur) = ExtracteurFiche.extraire(jsonComplet)
        assertNull(erreur)
        assertNotNull(fiche)
        assertEquals("On te doit 200 €.", fiche!!.resume)
        assertEquals(2, fiche.pointsCles.size)
        assertEquals("15/03/2026", fiche.echeance)
        assertEquals("200 €", fiche.montant)
    }

    @Test
    fun `lit un JSON enrobe de balises Markdown`() {
        val (fiche, erreur) = ExtracteurFiche.extraire("```json\n$jsonComplet\n```")
        assertNull(erreur)
        assertEquals("On te doit 200 €.", fiche!!.resume)
    }

    @Test
    fun `lit un JSON precede de bavardage`() {
        val (fiche, _) = ExtracteurFiche.extraire("Voici la fiche demandée :\n$jsonComplet\nJ'espère que ça aide !")
        assertEquals("Rien à faire.", fiche!!.action)
    }

    @Test
    fun `retire un bloc de reflexion avant le JSON`() {
        val (fiche, _) = ExtracteurFiche.extraire("<think>je réfléchis {pas du JSON}</think>$jsonComplet")
        assertEquals("On te doit 200 €.", fiche!!.resume)
    }

    @Test
    fun `un champ JSON null devient une vraie absence, pas le texte null`() {
        val (fiche, _) = ExtracteurFiche.extraire(
            """{"resume": "Info.", "points_cles": [], "action": "Rien.", "echeance": null, "montant": null}"""
        )
        assertNull(fiche!!.echeance)
        assertNull(fiche.montant)
    }

    @Test
    fun `ecarte un nombre glisse parmi les points et garde 3 points au plus`() {
        // Sortie réelle de Gemma 4 E2B (banc d'essai v0.16), à la ligne près.
        val (fiche, _) = ExtracteurFiche.extraire(
            """{"resume": "Contrat.", "points_cles": [3, "Loyer 350 €.", "Dure 3 ans.", "Préavis 3 mois."]
            , "action": "Rien.", "echeance": null, "montant": "350 €"}"""
        )
        assertEquals(listOf("Loyer 350 €.", "Dure 3 ans.", "Préavis 3 mois."), fiche!!.pointsCles)
    }

    @Test
    fun `garde 3 points au plus meme quand ils sont tous valides`() {
        val (fiche, _) = ExtracteurFiche.extraire(
            """{"resume": "R.", "points_cles": ["A", "B", "C", "D"], "action": "x"}"""
        )
        assertEquals(listOf("A", "B", "C"), fiche!!.pointsCles)
    }

    @Test
    fun `le schema impose a Gemini exige les trois champs toujours presents`() {
        // Un schéma mal formé ferait refuser chaque appel par Gemini (erreur 400).
        val schema = com.faciligo.decodeme.data.gemini.GeminiDecoder.schema()
        val requis = schema.getJSONArray("required")
        assertEquals(
            setOf("resume", "points_cles", "action"),
            (0 until requis.length()).map { requis.getString(it) }.toSet(),
        )
        assertEquals(3, schema.getJSONObject("properties").getJSONObject("points_cles").getInt("maxItems"))
    }

    @Test
    fun `lit un JSON precede d un prefixe parasite`() {
        // Sortie réelle de Gemma 4 E2B (banc d'essai v0.19), format imposé mais pas appliqué.
        val (fiche, erreur) = ExtracteurFiche.extraire(
            """{"{"resume":"Contrat de location.","points_cles":["Dure 3 ans."],""" +
                """"action":"Lire le contrat.","echeance":null,"montant":"350 €"}"""
        )
        assertNull(erreur)
        assertEquals("Contrat de location.", fiche!!.resume)
        assertEquals("350 €", fiche.montant)
    }

    @Test
    fun `recupere une fiche dont la liste n'est pas fermee`() {
        // Sortie réelle de Gemma 4 E2B dans la v0.21 : préfixe `{"{`, crochet de la liste
        // oublié, clé suivante écrite « Action ». Le contenu est intact.
        val (fiche, remarque) = ExtracteurFiche.extraire(
            """{"{"resume":"Le texte demande de bien faire comme David et Ézéchias.",""" +
                """"points_cles":["Il faut apprendre de David et Ézéchias.",""" +
                """"Action":"Penser à changer ses erreurs.","echeance":null,"montant":null}"""
        )
        assertEquals("Le texte demande de bien faire comme David et Ézéchias.", fiche!!.resume)
        assertEquals(listOf("Il faut apprendre de David et Ézéchias."), fiche.pointsCles)
        assertEquals("Penser à changer ses erreurs.", fiche.action)
        assertNull(fiche.echeance)
        assertNull(fiche.montant)
        assertNotNull("la réparation doit rester visible dans le journal", remarque)
    }

    @Test
    fun `recupere les champs malgre un guillemet ouvrant manquant`() {
        // Sortie réelle de la v0.18 : le 2e point clé n'a pas son guillemet ouvrant.
        val (fiche, _) = ExtracteurFiche.extraire(
            """{"resume": "Delta vous paie une somme d'argent.", "points_cles": ["Vous avez droit à de l'argent.",""" +
                """ Delta vous demande vos coordonnées bancaires.", "La somme est de 600 euros."],""" +
                """ "action": "Envoyez les informations demandées.", "echeance": null, "montant": "600 EUR"}"""
        )
        assertEquals("Delta vous paie une somme d'argent.", fiche!!.resume)
        assertEquals("Envoyez les informations demandées.", fiche.action)
        assertEquals("600 EUR", fiche.montant)
        // Les guillemets décalés ne doivent pas produire de faux point clé comme « , ».
        assertTrue(fiche.pointsCles.all { p -> p.any { it.isLetter() } })
        assertEquals("Vous avez droit à de l'argent.", fiche.pointsCles.first())
    }

    @Test
    fun `lit une cle en majuscule dans un JSON valide`() {
        val (fiche, _) = ExtracteurFiche.extraire("""{"resume": "R.", "points_cles": [], "Action": "Payer."}""")
        assertEquals("Payer.", fiche!!.action)
    }

    // --- Échecs : doivent être signalés, jamais faire planter ---

    @Test
    fun `signale l absence de JSON sans planter`() {
        val (fiche, erreur) = ExtracteurFiche.extraire("Je ne peux pas analyser ce document.")
        assertNull(fiche)
        assertNotNull(erreur)
    }

    @Test
    fun `signale un JSON tronque par la limite de jetons sans planter`() {
        val (fiche, erreur) = ExtracteurFiche.extraire("""{"resume": "On te doit""")
        assertNull(fiche)
        assertNotNull(erreur)
    }

    @Test
    fun `refuse une fiche sans resume`() {
        val (fiche, erreur) = ExtracteurFiche.extraire("""{"resume": "", "points_cles": [], "action": "x"}""")
        assertNull(fiche)
        assertNotNull(erreur)
    }
}
