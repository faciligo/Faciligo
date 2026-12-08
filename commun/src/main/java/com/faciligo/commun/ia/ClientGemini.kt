package com.faciligo.commun.ia

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import java.io.IOException
import java.util.concurrent.TimeUnit

/** [detail] porte le code HTTP et le message de l'API, indispensables pour diagnostiquer. */
class ErreurIa(
    val genre: Genre,
    val detail: String? = null,
    cause: Throwable? = null,
) : Exception("${genre.name}${detail?.let { " · $it" }.orEmpty()}", cause) {
    enum class Genre { CLE_INVALIDE, TROP_DE_DEMANDES, PAS_INTERNET, AUTRE }
}

/** Ce que rend Gemini : le JSON de la réponse, ou un refus (réponse bloquée, vide). */
sealed class ReponseGemini {
    data class Texte(val json: String) : ReponseGemini()
    object Refus : ReponseGemini()
}

/**
 * Appel à l'API Gemini (`generateContent`) en HTTP direct, commun à DecodeMe et SpotTheTrap
 * depuis DecodeMe v0.43 / SpotTheTrap v0.8 (fin de l'IA sur le téléphone). Réponse en JSON forcé
 * (`responseSchema`) : chaque appli lit directement ses champs.
 *
 * Un seul modèle, Flash-Lite : rapide et peu cher. Sur 429/503 (trop de monde), une seule
 * nouvelle tentative après [pauseMs], puis l'erreur remonte à l'écran.
 *
 * La clé est celle de l'appli (BuildConfig.GEMINI_API_KEY, lue dans local.properties) :
 * la personne n'a rien à fournir.
 */
class ClientGemini(
    private val apiKey: String,
    private val modele: String = MODELE,
    private val client: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(90, TimeUnit.SECONDS)
        .build(),
    private val urlBase: String = "https://generativelanguage.googleapis.com",
    private val pauseMs: Long = 2_000,
) {

    /**
     * [progression] : pourcentage estimé au temps écoulé ([EstimationEnLigne]), 4 fois par
     * seconde, dans le contexte de l'appelant (l'écran).
     */
    suspend fun generer(
        instructionSysteme: String,
        message: String,
        schema: JSONObject,
        maxJetons: Int,
        progression: (Avancement) -> Unit = {},
    ): ReponseGemini = coroutineScope {
        val debut = System.currentTimeMillis()
        val minuteur = launch {
            while (isActive) {
                progression(Avancement(EstimationEnLigne.pourcent(System.currentTimeMillis() - debut)))
                delay(250)
            }
        }
        try {
            val corps = corps(instructionSysteme, message, schema, maxJetons)
            try {
                appeler(corps)
            } catch (e: ErreurIa) {
                // Surcharge passagère : on réessaie une fois. Une clé invalide échouerait pareil.
                if (e.genre != ErreurIa.Genre.TROP_DE_DEMANDES) throw e
                delay(pauseMs)
                appeler(corps)
            }
        } finally {
            minuteur.cancel()
        }
    }

    private fun corps(systeme: String, message: String, schema: JSONObject, maxJetons: Int): String =
        JSONObject()
            .put("systemInstruction", JSONObject().put("parts", JSONArray().put(JSONObject().put("text", systeme))))
            .put(
                "contents",
                JSONArray().put(
                    JSONObject().put("role", "user").put("parts", JSONArray().put(JSONObject().put("text", message))),
                ),
            )
            .put(
                "generationConfig",
                JSONObject()
                    .put("maxOutputTokens", maxJetons)
                    // La réflexion est décomptée de maxOutputTokens sur les modèles 3.x ;
                    // LOW suffit pour ces tâches (Flash-Lite accepte minimal, low, medium, high).
                    .put("thinkingConfig", JSONObject().put("thinkingLevel", "LOW"))
                    .put("responseMimeType", "application/json")
                    .put("responseSchema", schema),
            )
            .toString()

    private suspend fun appeler(corps: String): ReponseGemini = withContext(Dispatchers.IO) {
        val requete = Request.Builder()
            .url("$urlBase/v1beta/models/$modele:generateContent")
            .header("x-goog-api-key", apiKey)
            .post(corps.toRequestBody(JSON))
            .build()
        val brut = try {
            client.newCall(requete).execute().use { reponse ->
                val texte = reponse.body?.string().orEmpty()
                if (!reponse.isSuccessful) {
                    val message = messageApi(texte)
                    throw ErreurIa(genrePour(reponse.code, message), "HTTP ${reponse.code} ($modele) · $message")
                }
                texte
            }
        } catch (e: ErreurIa) {
            throw e
        } catch (e: IOException) {
            throw ErreurIa(ErreurIa.Genre.PAS_INTERNET, e.message, e)
        }
        lire(brut)
    }

    companion object {
        /**
         * Flash-Lite stable le plus récent, d'après la liste officielle des modèles
         * (ai.google.dev/gemini-api/docs/models, relevée le 12/10/2026).
         */
        const val MODELE = "gemini-3.5-flash-lite"

        private val JSON = "application/json; charset=utf-8".toMediaType()

        private val FINS_SANS_TEXTE =
            setOf("SAFETY", "BLOCKLIST", "PROHIBITED_CONTENT", "RECITATION", "SPII", "OTHER")

        fun genrePour(code: Int, message: String): ErreurIa.Genre = when {
            code == 401 || code == 403 -> ErreurIa.Genre.CLE_INVALIDE
            code == 400 && message.contains("API key", ignoreCase = true) -> ErreurIa.Genre.CLE_INVALIDE
            // 429 : trop d'appels avec notre clé. 503 : le modèle est surchargé côté Google.
            code == 429 || code == 503 -> ErreurIa.Genre.TROP_DE_DEMANDES
            else -> ErreurIa.Genre.AUTRE
        }

        private fun messageApi(corps: String): String {
            val direct = try {
                JSONObject(corps).optJSONObject("error")?.optString("message")
            } catch (_: Exception) {
                null
            }
            return direct?.takeIf { it.isNotBlank() } ?: corps.take(300).ifBlank { "réponse vide" }
        }

        /** Texte de la réponse, sans les parts de réflexion ; public pour les tests. */
        fun lire(brut: String): ReponseGemini {
            val racine = try {
                JSONObject(brut)
            } catch (e: Exception) {
                throw ErreurIa(ErreurIa.Genre.AUTRE, "réponse illisible : ${brut.take(200)}", e)
            }
            if (racine.optJSONObject("promptFeedback")?.optString("blockReason")?.isNotEmpty() == true) {
                return ReponseGemini.Refus
            }
            val candidat = racine.optJSONArray("candidates")?.optJSONObject(0) ?: return ReponseGemini.Refus
            if (candidat.optString("finishReason") in FINS_SANS_TEXTE) return ReponseGemini.Refus
            val parts = candidat.optJSONObject("content")?.optJSONArray("parts") ?: return ReponseGemini.Refus
            val texte = buildString {
                for (i in 0 until parts.length()) {
                    val part = parts.optJSONObject(i) ?: continue
                    // Les résumés de réflexion ne sont pas la réponse.
                    if (part.optBoolean("thought")) continue
                    append(part.optString("text"))
                }
            }.trim()
            return if (texte.isEmpty()) ReponseGemini.Refus else ReponseGemini.Texte(texte)
        }
    }
}
