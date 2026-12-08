package com.faciligo.decodeme.data.ia

import com.faciligo.decodeme.domain.Fiche
import org.json.JSONObject
import org.json.JSONTokener

/**
 * Lit la fiche dans le JSON rendu par Gemini. Le format est imposé (responseSchema), mais
 * on garde la lecture tolérante héritée des modèles locaux : une réponse coupée ou un JSON
 * cassé donnent encore une fiche plutôt qu'une erreur. Testable en JVM pur.
 */
object ExtracteurFiche {

    private val REFLEXION = Regex("(?is)<think>.*?(</think>|$)")

    /**
     * Cherche le premier bloc `{…}` dans le texte et tente de le lire comme la fiche.
     * Tolérant : le format imposé ne s'appliquait pas avec Gemma (v0.19-v0.21) ; avec Gemini
     * il devrait toujours être bon, mais on garde le filet. Renvoie :
     * - (fiche, null) : lecture normale ;
     * - (fiche, raison) : JSON cassé mais fiche récupérée champ par champ ([recuperer]) ;
     * - (null, raison) : rien d'utilisable, même pas le résumé.
     */
    fun extraire(texteBrut: String): Pair<Fiche?, String?> {
        val propre = texteBrut.replace(REFLEXION, "").trim()
        val fin = propre.lastIndexOf('}')
        val debuts = propre.indices.filter { propre[it] == '{' && it < fin }

        // Essai depuis chaque « { » successif : Gemma a déjà rendu `{"{"resume"…` (v0.19),
        // un préfixe parasite devant un JSON par ailleurs parfait. On garde la première
        // lecture qui réussit ; l'erreur rapportée est celle du tout premier essai, la
        // plus parlante pour comprendre ce qu'a produit le modèle.
        var premiereErreur: String? = if (debuts.isEmpty()) "aucun bloc { … } trouvé" else null
        for (debut in debuts) {
            val lu = lireFiche(propre.substring(debut, fin + 1))
            if (lu.first != null) return lu
            if (premiereErreur == null) premiereErreur = lu.second
        }

        // Dernier recours : JSON cassé au milieu (v0.21 : crochet de la liste oublié, clé
        // suivante écrite « Action » à la place). Le contenu est souvent intact : rejeter
        // toute la fiche pour un crochet serait une mauvaise affaire pour la personne.
        recuperer(propre)?.let { return it to "JSON réparé (${premiereErreur})" }
        return null to premiereErreur
    }

    private val CHAINE = """"(?:[^"\\]|\\.)*""""
    private val CLE_SUIVANTE = Regex(""""(resume|points_cles|action|echeance|montant)"\s*:""", RegexOption.IGNORE_CASE)

    /** Relit chaque champ séparément dans un JSON cassé. Null si même le résumé manque. */
    private fun recuperer(texte: String): Fiche? {
        val resume = valeurChamp(texte, "resume") ?: return null
        val points = Regex(""""points_cles"\s*:\s*\[""", RegexOption.IGNORE_CASE).find(texte)?.let { debut ->
            val suite = texte.substring(debut.range.last + 1)
            // La liste s'arrête au crochet fermant… ou à la clé suivante si le crochet a été oublié.
            val fin = listOfNotNull(
                suite.indexOf(']').takeIf { it >= 0 },
                CLE_SUIVANTE.find(suite)?.range?.first,
            ).minOrNull() ?: suite.length
            Regex(CHAINE).findAll(suite.substring(0, fin)).mapNotNull { decoderChaine(it.value) }.toList()
        }.orEmpty()
        return Fiche(
            resume = resume,
            pointsCles = filtrerPoints(points),
            action = valeurChamp(texte, "action").orEmpty(),
            echeance = valeurChamp(texte, "echeance"),
            montant = valeurChamp(texte, "montant"),
        )
    }

    /** Valeur texte d'un champ, clé sans tenir compte des majuscules ; null si absente ou `null`. */
    private fun valeurChamp(texte: String, nom: String): String? {
        val m = Regex(""""$nom"\s*:\s*($CHAINE|null)""", RegexOption.IGNORE_CASE).find(texte) ?: return null
        return decoderChaine(m.groupValues[1])
    }

    private fun decoderChaine(brut: String): String? {
        if (brut == "null") return null
        return try {
            (JSONTokener(brut).nextValue() as? String)?.trim()?.ifBlank { null }
        } catch (_: Exception) {
            null
        }
    }

    // Seulement les vraies phrases, et 3 au plus. Une phrase contient au moins une lettre :
    // ça écarte le nombre 3 recopié de la consigne (v0.16), et les faux morceaux comme « , »
    // que produit la réparation quand un guillemet manque (les guillemets s'apparient alors
    // de travers).
    private fun filtrerPoints(points: List<String>): List<String> =
        points.map { it.trim() }
            .filter { p -> p.any { it.isLetter() } }
            .take(3)

    private fun lireFiche(json: String): Pair<Fiche?, String?> {
        return try {
            // Clés passées en minuscules : le modèle a déjà écrit « Action » pour « action ».
            val brut = JSONObject(json)
            val obj = JSONObject().apply { brut.keys().forEach { put(it.lowercase(), brut.get(it)) } }
            val points = obj.optJSONArray("points_cles")
            val fiche = Fiche(
                resume = obj.optString("resume").trim(),
                pointsCles = filtrerPoints((0 until (points?.length() ?: 0)).mapNotNull { i -> points?.opt(i) as? String }),
                action = obj.optString("action").trim(),
                echeance = champTexteOuNull(obj, "echeance"),
                montant = champTexteOuNull(obj, "montant"),
            )
            if (fiche.resume.isBlank()) null to "champ « resume » vide" else fiche to null
        } catch (e: Exception) {
            null to "JSON illisible : ${e.message}"
        }
    }

    // Piège connu (v0.6) : org.json rend "null" (texte) et non une vraie
    // valeur null sur un champ JSON `null` si on ne teste pas isNull() d'abord.
    private fun champTexteOuNull(obj: JSONObject, nom: String): String? {
        if (obj.isNull(nom)) return null
        return obj.optString(nom).trim().ifBlank { null }
    }
}
