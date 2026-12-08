package com.faciligo.decodeme.domain

/** La fiche simple que l'appli affiche à la place du document administratif. */
data class Fiche(
    val resume: String,
    val pointsCles: List<String>,
    val action: String,
    val echeance: String?,
    val montant: String?,
) {
    /**
     * Retire les points clés qui ne disent rien de neuf : vides, identiques au résumé ou à
     * un autre point, ou contenus dedans. Un modèle réécrit parfois
     * trois fois la même phrase (vu en v0.41, bail de location).
     */
    fun sansRepetitions(): Fiche {
        fun norme(s: String) = s.lowercase().replace(Regex("[^\\p{L}\\p{N}]+"), " ").trim()
        fun redite(a: String, b: String) = a == b || a in b || b in a
        val dejaDits = mutableListOf(norme(resume)).filter { it.isNotEmpty() }.toMutableList()
        val gardes = pointsCles.filter { point ->
            val n = norme(point)
            if (n.isEmpty() || dejaDits.any { redite(n, it) }) false else { dejaDits += n; true }
        }
        return copy(pointsCles = gardes)
    }
}

sealed class ReponseDecodage {
    data class Texte(val fiche: Fiche) : ReponseDecodage()
    /** Le modèle a refusé de répondre. */
    object Refus : ReponseDecodage()
}
