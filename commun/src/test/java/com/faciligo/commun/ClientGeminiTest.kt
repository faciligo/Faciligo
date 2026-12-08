package com.faciligo.commun

import com.faciligo.commun.ia.ClientGemini
import com.faciligo.commun.ia.ErreurIa
import com.faciligo.commun.ia.ReponseGemini
import kotlinx.coroutines.runBlocking
import okhttp3.mockwebserver.MockResponse
import okhttp3.mockwebserver.MockWebServer
import org.json.JSONObject
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Before
import org.junit.Test

class ClientGeminiTest {

    private lateinit var serveur: MockWebServer

    @Before
    fun demarrer() {
        serveur = MockWebServer().apply { start() }
    }

    @After
    fun arreter() = serveur.shutdown()

    private fun client() = ClientGemini(
        apiKey = "cle-de-test",
        urlBase = serveur.url("/").toString().trimEnd('/'),
        pauseMs = 0,
    )

    private fun reponse(json: String) = MockResponse().setBody(
        JSONObject().put(
            "candidates",
            org.json.JSONArray().put(
                JSONObject().put(
                    "content",
                    JSONObject().put(
                        "parts",
                        org.json.JSONArray()
                            .put(JSONObject().put("text", "je réfléchis").put("thought", true))
                            .put(JSONObject().put("text", json)),
                    ),
                ).put("finishReason", "STOP"),
            ),
        ).toString(),
    )

    private suspend fun generer() = client().generer("système", "message", JSONObject().put("type", "OBJECT"), 512)

    @Test
    fun `envoie la cle, le modele, la consigne et le schema, et ignore la reflexion`(): Unit = runBlocking {
        serveur.enqueue(reponse("""{"a":1}"""))
        val r = generer()
        assertEquals(ReponseGemini.Texte("""{"a":1}"""), r)

        val requete = serveur.takeRequest()
        assertEquals("/v1beta/models/${ClientGemini.MODELE}:generateContent", requete.path)
        assertEquals("cle-de-test", requete.getHeader("x-goog-api-key"))
        val corps = JSONObject(requete.body.readUtf8())
        assertEquals("système", corps.getJSONObject("systemInstruction").getJSONArray("parts").getJSONObject(0).getString("text"))
        val config = corps.getJSONObject("generationConfig")
        assertEquals("application/json", config.getString("responseMimeType"))
        assertEquals("LOW", config.getJSONObject("thinkingConfig").getString("thinkingLevel"))
        assertEquals(512, config.getInt("maxOutputTokens"))
        assertTrue(config.has("responseSchema"))
    }

    @Test
    fun `reessaie une fois apres un 503`(): Unit = runBlocking {
        serveur.enqueue(MockResponse().setResponseCode(503).setBody("""{"error":{"message":"overloaded"}}"""))
        serveur.enqueue(reponse("{}"))
        assertEquals(ReponseGemini.Texte("{}"), generer())
        assertEquals(2, serveur.requestCount)
    }

    @Test
    fun `deux 429 de suite donnent TROP_DE_DEMANDES`(): Unit = runBlocking {
        repeat(2) { serveur.enqueue(MockResponse().setResponseCode(429)) }
        attendreErreur(ErreurIa.Genre.TROP_DE_DEMANDES)
        assertEquals(2, serveur.requestCount)
    }

    @Test
    fun `cle refusee sans nouvel essai`(): Unit = runBlocking {
        serveur.enqueue(MockResponse().setResponseCode(400).setBody("""{"error":{"message":"API key not valid"}}"""))
        attendreErreur(ErreurIa.Genre.CLE_INVALIDE)
        assertEquals(1, serveur.requestCount)
    }

    @Test
    fun `serveur injoignable donne PAS_INTERNET`(): Unit = runBlocking {
        serveur.shutdown()
        attendreErreur(ErreurIa.Genre.PAS_INTERNET)
    }

    @Test
    fun `reponse bloquee donne un refus`() {
        assertEquals(ReponseGemini.Refus, ClientGemini.lire("""{"promptFeedback":{"blockReason":"SAFETY"}}"""))
        assertEquals(ReponseGemini.Refus, ClientGemini.lire("""{"candidates":[{"finishReason":"SAFETY"}]}"""))
    }

    private suspend fun attendreErreur(genre: ErreurIa.Genre) {
        try {
            generer()
            fail("erreur attendue")
        } catch (e: ErreurIa) {
            assertEquals(genre, e.genre)
        }
    }
}
