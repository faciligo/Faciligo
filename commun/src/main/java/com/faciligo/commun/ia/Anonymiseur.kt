package com.faciligo.commun.ia

/**
 * Masque les identifiants personnels **sur le téléphone, avant tout envoi à Gemini**.
 * Repris tel quel de DecodeMe et SpotTheTrap d'avant la v0.41 / v0.6 (les deux copies
 * étaient identiques).
 *
 * Pourquoi : pour expliquer un texte, le modèle a besoin de ce qu'il demande — pas de qui
 * tu es. Un IBAN, un numéro de sécu ou un numéro fiscal n'apportent rien à l'analyse et sont
 * ce qu'il y a de plus sensible dans un document : autant qu'ils ne quittent jamais l'appareil.
 *
 * Ce que ça ne fait PAS, et il faut être clair là-dessus : ce sont des motifs de texte, pas
 * une compréhension du document. Un nom de personne écrit en clair, un employeur, une adresse
 * dans un format inhabituel passeront à travers. Ça réduit nettement ce qui part chez Google,
 * ça ne garantit pas que rien de personnel ne parte.
 *
 * Volontairement NON masqué :
 * - les dates et les montants : c'est précisément ce que l'appli doit extraire ;
 * - les références de dossier alphanumériques (ex. « dossier AB-2026-114 ») : souvent
 *   nécessaires à l'action à faire (« rappelle cette référence dans ta réponse »).
 */
object Anonymiseur {

    data class Resultat(val texte: String, val masquages: Int)

    fun anonymiser(texte: String): Resultat {
        var sortie = texte
        var total = 0

        for ((motif, remplacement) in MOTIFS) {
            var trouves = 0
            sortie = motif.replace(sortie) {
                trouves += 1
                remplacement
            }
            total += trouves
        }

        return Resultat(sortie, total)
    }

    /**
     * L'ordre compte : l'IBAN contient des chiffres qui seraient sinon avalés par la règle
     * des longues suites de chiffres, et l'e-mail contient parfois des chiffres aussi.
     */
    private val MOTIFS: List<Pair<Regex, String>> = listOf(
        // IBAN français : FR + 2 chiffres de contrôle + 23 caractères, espaces tolérés.
        Regex("""\bFR\d{2}(?:\s?[A-Z0-9]{4}){5}\s?[A-Z0-9]{3}\b""", RegexOption.IGNORE_CASE) to "[IBAN]",

        Regex("""\b[\w.+-]+@[\w-]+\.[\w.-]{2,}\b""") to "[EMAIL]",

        // Téléphone français : 10 chiffres à partir de 0, ou indicatif +33.
        Regex("""(?<!\d)(?:\+33|0)\s?[1-9](?:[ .\-]?\d{2}){4}(?!\d)""") to "[TÉLÉPHONE]",

        // Toute suite de 11 chiffres ou plus (séparateurs tolérés) : numéro de sécurité
        // sociale (13 ou 15), numéro fiscal (13), SIRET (14)… Un montant ou une date
        // n'atteint jamais cette longueur, donc pas de dégât collatéral sur ce que
        // l'appli doit extraire.
        Regex("""(?<!\d)\d(?:[ .]?\d){10,}(?!\d)""") to "[NUMÉRO]",
    )
}
