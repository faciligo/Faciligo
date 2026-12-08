package com.faciligo.commun.texte

/** Ajoute le texte d'une page photographiée à la suite du texte déjà dans le champ. */
object AssemblagePages {

    fun ajouter(existant: String, page: String): String {
        val propre = nettoyer(page)
        val avant = existant.trimEnd()
        return when {
            propre.isEmpty() -> existant
            avant.isEmpty() -> propre
            else -> "$avant\n\n$propre"
        }
    }

    /** Espaces en trop et lignes vides en série, fréquents à la sortie de la lecture de photo. */
    fun nettoyer(texte: String): String = texte
        .lines()
        .map { it.replace(Regex("[ \t]+"), " ").trim() }
        .joinToString("\n")
        .replace(Regex("\n{3,}"), "\n\n")
        .trim()
}
