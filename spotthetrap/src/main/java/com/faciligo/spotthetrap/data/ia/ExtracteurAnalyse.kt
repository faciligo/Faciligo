package com.faciligo.spotthetrap.data.ia

import com.faciligo.spotthetrap.domain.Analyse
import com.faciligo.spotthetrap.domain.Piege
import com.faciligo.spotthetrap.domain.TypePiege
import org.json.JSONArray
import org.json.JSONObject
import org.json.JSONTokener

/**
 * Lit la liste des pièges dans le JSON rendu par Gemini. Le format est imposé
 * (responseSchema), mais on garde la lecture tolérante héritée des modèles locaux : une
 * réponse coupée par la limite de jetons garde ses pièges complets. Testable en JVM pur.
 */
object ExtracteurAnalyse {

    private val REFLEXION = Regex("(?is)<think>.*?(</think>|$)")
    private val CHAINE = """"(?:[^"\\]|\\.)*""""
    private val LISTE_VIDE = Regex(""""pieges"\s*:\s*\[\s*]""", RegexOption.IGNORE_CASE)

    /**
     * Renvoie :
     * - (analyse, null) : lecture normale ;
     * - (analyse, raison) : JSON cassé ou coupé, pièges complets récupérés un par un ;
     * - (null, raison) : rien d'utilisable.
     */
    fun extraire(texteBrut: String): Pair<Analyse?, String?> {
        val propre = texteBrut.replace(REFLEXION, "").trim()
        val fin = propre.lastIndexOf('}')
        val debuts = propre.indices.filter { propre[it] == '{' && it < fin }

        // Essai depuis chaque « { » : Gemma a déjà rendu `{"{"resume"…` dans DecodeMe.
        var premiereErreur: String? = if (debuts.isEmpty()) "aucun bloc { … } trouvé" else null
        for (debut in debuts) {
            val lu = lireAnalyse(propre.substring(debut, fin + 1))
            if (lu.first != null) return lu
            if (premiereErreur == null) premiereErreur = lu.second
        }

        // Dernier recours : chaque piège complet est un petit objet { … } sans accolade dedans.
        // Ça rattrape aussi une réponse coupée par la limite de jetons : on garde ce qui est entier.
        val recuperes = Regex("""\{[^{}]*\}""").findAll(propre).mapNotNull { lirePiegeCasse(it.value) }.toList()
        if (recuperes.isNotEmpty()) return Analyse(recuperes) to "JSON réparé (${premiereErreur})"
        if (LISTE_VIDE.containsMatchIn(propre)) return Analyse(emptyList()) to null
        return null to premiereErreur
    }

    private fun lireAnalyse(json: String): Pair<Analyse?, String?> = try {
        val obj = minuscules(JSONObject(json))
        val liste = obj.opt("pieges") as? JSONArray
        if (liste == null) {
            null to "pas de liste « pieges »"
        } else {
            val pieges = (0 until liste.length()).mapNotNull { i ->
                (liste.opt(i) as? JSONObject)?.let { lirePiege(minuscules(it)) }
            }
            Analyse(pieges) to null
        }
    } catch (e: Exception) {
        null to "JSON illisible : ${e.message}"
    }

    private fun lirePiege(obj: JSONObject): Piege? {
        val explication = texte(obj, "explication")
        if (explication.none { it.isLetter() }) return null
        return Piege(TypePiege.depuis(texte(obj, "type")), texte(obj, "extrait"), explication)
    }

    /** Un objet { … } isolé dans un JSON cassé : lu tel quel, sinon champ par champ. */
    private fun lirePiegeCasse(bloc: String): Piege? {
        try {
            return lirePiege(minuscules(JSONObject(bloc)))
        } catch (_: Exception) {
        }
        val explication = valeurChamp(bloc, "explication") ?: return null
        if (explication.none { it.isLetter() }) return null
        return Piege(TypePiege.depuis(valeurChamp(bloc, "type")), valeurChamp(bloc, "extrait").orEmpty(), explication)
    }

    /** Le modèle a déjà écrit « Action » pour « action » dans DecodeMe : clés en minuscules. */
    private fun minuscules(brut: JSONObject): JSONObject =
        JSONObject().apply { brut.keys().forEach { put(it.lowercase(), brut.get(it)) } }

    // isNull() d'abord : sur Android, optString() d'un champ JSON null rend le texte "null".
    private fun texte(obj: JSONObject, nom: String): String =
        if (obj.isNull(nom)) "" else obj.optString(nom).trim()

    private fun valeurChamp(texte: String, nom: String): String? {
        val m = Regex(""""$nom"\s*:\s*($CHAINE|null)""", RegexOption.IGNORE_CASE).find(texte) ?: return null
        val brut = m.groupValues[1]
        if (brut == "null") return null
        return try {
            (JSONTokener(brut).nextValue() as? String)?.trim()?.ifBlank { null }
        } catch (_: Exception) {
            null
        }
    }
}
