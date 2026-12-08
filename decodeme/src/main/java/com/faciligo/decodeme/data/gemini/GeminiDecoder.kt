package com.faciligo.decodeme.data.gemini

import com.faciligo.commun.ia.Avancement
import com.faciligo.commun.ia.ClientGemini
import com.faciligo.commun.ia.ErreurIa
import com.faciligo.commun.ia.ReponseGemini
import com.faciligo.decodeme.data.ia.ExtracteurFiche
import com.faciligo.decodeme.domain.Decodeur
import com.faciligo.decodeme.domain.ReponseDecodage
import org.json.JSONArray
import org.json.JSONObject

/**
 * Gemini présenté comme un [Decodeur] : le document entier part en un seul appel (déjà
 * anonymisé par [com.faciligo.decodeme.domain.DecodeUseCase]), la fiche revient en JSON.
 */
class GeminiDecoder(
    private val client: ClientGemini,
    /** Consigne système et rappel de langue, relus à chaque appel (changement de langue). */
    private val prompt: () -> Pair<String, String>,
    private val journaliser: (String) -> Unit = {},
) : Decodeur {

    override suspend fun decoder(texteDocument: String, progression: (Avancement) -> Unit): ReponseDecodage {
        val (systeme, rappel) = prompt()
        // Rappel de langue après le document : c'est la consigne que le modèle suit le mieux.
        val message = "Here is the text of the document to decode:\n\n«$texteDocument»\n\n$rappel"
        return when (val r = client.generer(systeme, message, schema(), MAX_JETONS, progression)) {
            ReponseGemini.Refus -> ReponseDecodage.Refus
            is ReponseGemini.Texte -> {
                val (fiche, erreur) = ExtracteurFiche.extraire(r.json)
                fiche ?: throw ErreurIa(ErreurIa.Genre.AUTRE, "fiche illisible : $erreur · «${r.json.take(200)}»")
                erreur?.let { journaliser("fiche réparée : $it") }
                ReponseDecodage.Texte(fiche)
            }
        }
    }

    companion object {
        /** Couvre la réflexion en plus du JSON, sinon la réponse revient tronquée. */
        private const val MAX_JETONS = 2048

        /**
         * Schéma imposé à Gemini : on reçoit directement les champs de la fiche. `echeance`
         * et `montant` sont nullables : beaucoup de documents n'ont ni l'un ni l'autre.
         */
        fun schema(): JSONObject = JSONObject()
            .put("type", "OBJECT")
            .put(
                "properties",
                JSONObject()
                    .put("resume", JSONObject().put("type", "STRING"))
                    .put(
                        "points_cles",
                        JSONObject()
                            .put("type", "ARRAY")
                            .put("items", JSONObject().put("type", "STRING"))
                            .put("maxItems", 3),
                    )
                    .put("action", JSONObject().put("type", "STRING"))
                    .put("echeance", JSONObject().put("type", "STRING").put("nullable", true))
                    .put("montant", JSONObject().put("type", "STRING").put("nullable", true)),
            )
            .put("required", JSONArray().put("resume").put("points_cles").put("action"))
    }
}
