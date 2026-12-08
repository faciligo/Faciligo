package com.faciligo.spotthetrap.domain

import java.text.Normalizer

/**
 * Les quatre sortes de piège que l'appli cherche, et rien d'autre : ce qui engage la
 * personne dans la durée, ce qui lui coûte de l'argent, ce qu'on fait de ses données, et
 * le reste de ce qui la rend responsable. L'ordre est celui de l'affichage.
 */
enum class TypePiege(val cle: String) {
    ENGAGEMENT("engagement"),
    FRAIS("frais"),
    DONNEES("donnees"),
    AUTRE("autre");

    companion object {
        /**
         * Tolérant : un modèle écrit parfois « données », « Renouvellement » ou
         * « penalties » au lieu de la clé demandée. Un type inconnu devient AUTRE plutôt que
         * de perdre le piège.
         */
        fun depuis(brut: String?): TypePiege {
            val t = Extraits.sansAccents(brut.orEmpty()).lowercase().trim()
            return entries.firstOrNull { it.cle == t } ?: when {
                listOf("engag", "renouv", "dur", "commit", "renew", "preavis", "notice").any { it in t } -> ENGAGEMENT
                listOf("frais", "penal", "annul", "fee", "cost", "prix", "price", "tarif").any { it in t } -> FRAIS
                listOf("donn", "data", "perso", "privacy", "vie priv").any { it in t } -> DONNEES
                else -> AUTRE
            }
        }
    }
}

/**
 * Un passage qui pose problème. [extrait] est recopié du document par le modèle ;
 * [retrouve] dit si l'appli l'a vraiment retrouvé dans le texte (voir [Extraits.verifier]) :
 * un extrait inventé ne doit pas passer pour une citation.
 */
data class Piege(
    val type: TypePiege,
    val extrait: String,
    val explication: String,
    val retrouve: Boolean = true,
)

/** Le résultat d'une analyse. Une liste vide est une vraie réponse : aucun piège trouvé. */
data class Analyse(val pieges: List<Piege>) {
    /** Groupés par type, dans l'ordre de [TypePiege], pour l'affichage. */
    fun parType(): Map<TypePiege, List<Piege>> =
        TypePiege.entries.associateWith { t -> pieges.filter { it.type == t } }.filterValues { it.isNotEmpty() }
}

sealed class ReponseAnalyse {
    data class Texte(val analyse: Analyse) : ReponseAnalyse()
    /** Le modèle a refusé de répondre, ou sa réponse a été bloquée. */
    object Refus : ReponseAnalyse()
}

/** Vérifier et fusionner les extraits cités par le modèle. */
object Extraits {

    /**
     * Marque chaque piège dont l'extrait n'est pas dans [texte]. Comparaison souple
     * (majuscules, espaces, apostrophes et guillemets typographiques, ponctuation au bord),
     * car le modèle recopie rarement la mise en forme à l'identique. Un extrait coupé par
     * « … » est retrouvé si chaque morceau l'est.
     */
    fun verifier(analyse: Analyse, texte: String): Analyse {
        val cible = normaliser(texte)
        return Analyse(analyse.pieges.map { it.copy(retrouve = present(it.extrait, cible)) })
    }

    /** Deux fois le même passage (souvent entre deux parties d'un long texte) : on garde le premier. */
    fun dedoublonner(pieges: List<Piege>): List<Piege> = pieges.distinctBy { normaliser(it.extrait) }

    private fun present(extrait: String, cible: String): Boolean {
        val morceaux = extrait.split("…", "...", "[…]", "(…)")
            .map { normaliser(it) }
            .filter { it.length >= 3 }
        return morceaux.isNotEmpty() && morceaux.all { it in cible }
    }

    fun normaliser(s: String): String = s
        .lowercase()
        .replace(Regex("[’‘`´]"), "'")
        .replace(Regex("[«»“”„\"]"), "")
        .replace(' ', ' ')
        .replace(Regex("\\s+"), " ")
        .trim()
        .trim { it in ".,;:!?()[]-– " }

    fun sansAccents(s: String): String =
        Normalizer.normalize(s, Normalizer.Form.NFD).replace(Regex("\\p{M}+"), "")
}
