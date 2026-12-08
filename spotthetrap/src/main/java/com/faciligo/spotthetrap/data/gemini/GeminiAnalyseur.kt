package com.faciligo.spotthetrap.data.gemini

import com.faciligo.commun.ia.Avancement
import com.faciligo.commun.ia.ClientGemini
import com.faciligo.commun.ia.ErreurIa
import com.faciligo.commun.ia.ReponseGemini
import com.faciligo.spotthetrap.data.ia.ExtracteurAnalyse
import com.faciligo.spotthetrap.domain.Analyse
import com.faciligo.spotthetrap.domain.Analyseur
import com.faciligo.spotthetrap.domain.ReponseAnalyse
import com.faciligo.spotthetrap.domain.TypePiege
import org.json.JSONArray
import org.json.JSONObject

/**
 * Gemini présenté comme un [Analyseur]. Le texte entier part en un seul appel (déjà
 * anonymisé par [com.faciligo.spotthetrap.domain.AnalyseUseCase]) : Gemini lit des CGU
 * complètes sans qu'il faille les découper.
 */
class GeminiAnalyseur(
    private val client: ClientGemini,
    /** Consigne système et rappel de langue, relus à chaque appel (changement de langue). */
    private val prompt: () -> Pair<String, String>,
    private val journaliser: (String) -> Unit = {},
) : Analyseur {

    override suspend fun analyser(texteDocument: String, progression: (Avancement) -> Unit): ReponseAnalyse {
        val (systeme, rappel) = prompt()
        // Rappel après le document : c'est la consigne que le modèle suit le mieux.
        val message = "Here is the text to check:\n\n«$texteDocument»\n\n$rappel"
        return when (val r = client.generer(systeme, message, schema(), MAX_JETONS, progression)) {
            ReponseGemini.Refus -> ReponseAnalyse.Refus
            is ReponseGemini.Texte -> {
                val (analyse, erreur) = ExtracteurAnalyse.extraire(r.json)
                analyse ?: throw ErreurIa(ErreurIa.Genre.AUTRE, "analyse illisible : $erreur · «${r.json.take(200)}»")
                erreur?.let { journaliser("analyse réparée : $it") }
                ReponseAnalyse.Texte(Analyse(analyse.pieges.take(PIEGES_MAX)))
            }
        }
    }

    companion object {
        /** Des CGU peuvent contenir une dizaine de pièges, plus la réflexion : large exprès. */
        private const val MAX_JETONS = 4096

        /** Au-delà, l'écran devient une liste qu'on ne lit plus : les plus graves passent d'abord. */
        const val PIEGES_MAX = 12

        /** Schéma imposé à Gemini : on reçoit directement la liste des pièges. */
        fun schema(): JSONObject {
            val piege = JSONObject()
                .put("type", "OBJECT")
                .put(
                    "properties",
                    JSONObject()
                        .put(
                            "type",
                            JSONObject().put("type", "STRING")
                                .put("enum", JSONArray(TypePiege.entries.map { it.cle })),
                        )
                        .put("extrait", JSONObject().put("type", "STRING"))
                        .put("explication", JSONObject().put("type", "STRING")),
                )
                .put("required", JSONArray().put("type").put("extrait").put("explication"))
            return JSONObject()
                .put("type", "OBJECT")
                .put(
                    "properties",
                    JSONObject().put(
                        "pieges",
                        JSONObject().put("type", "ARRAY").put("items", piege).put("maxItems", PIEGES_MAX),
                    ),
                )
                .put("required", JSONArray().put("pieges"))
        }
    }
}
