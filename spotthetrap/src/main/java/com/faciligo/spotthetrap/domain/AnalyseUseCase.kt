package com.faciligo.spotthetrap.domain

import com.faciligo.commun.ia.Anonymiseur
import com.faciligo.commun.ia.Avancement
import com.faciligo.commun.ia.ErreurIa
import java.io.IOException
import kotlin.coroutines.cancellation.CancellationException

/** Ce que l'écran affiche. */
sealed class Resultat {
    /** [masquages] : combien d'informations personnelles ont été retirées avant l'envoi. */
    data class Ok(val analyse: Analyse, val masquages: Int = 0) : Resultat()
    /** [detail] n'est affiché que dans les builds debug, pour diagnostiquer sans adb. */
    data class Erreur(val genre: Genre, val detail: String? = null) : Resultat() {
        enum class Genre { TEXTE_VIDE, TROP_LONG, TROP_DE_DEMANDES, PAS_INTERNET, CLE_INVALIDE, AUTRE }
    }
}

/**
 * Orchestration : Gemini en ligne, et rien d'autre (décidé le 12/10/2026 : fin de l'IA
 * sur le téléphone). Les données personnelles sont masquées sur le téléphone avant
 * l'envoi ([Anonymiseur]).
 */
class AnalyseUseCase(
    private val analyseur: () -> Analyseur,
) {

    suspend fun analyser(texte: String, progression: (Avancement) -> Unit = {}): Resultat {
        val nettoye = texte.trim()
        if (nettoye.isEmpty()) return Resultat.Erreur(Resultat.Erreur.Genre.TEXTE_VIDE)
        // Borne du coût d'un appel (≈ 10 000 jetons), et déjà un très long contrat.
        if (nettoye.length > LONGUEUR_MAX) return Resultat.Erreur(Resultat.Erreur.Genre.TROP_LONG)

        val anonyme = Anonymiseur.anonymiser(nettoye)
        return try {
            when (val r = analyseur().analyser(anonyme.texte, progression)) {
                is ReponseAnalyse.Texte -> {
                    // Vérifié contre le texte que le modèle a vraiment lu (anonymisé).
                    val verifiee = Extraits.verifier(Analyse(Extraits.dedoublonner(r.analyse.pieges)), anonyme.texte)
                    Resultat.Ok(verifiee, anonyme.masquages)
                }
                is ReponseAnalyse.Refus -> Resultat.Erreur(Resultat.Erreur.Genre.AUTRE, "réponse refusée par le modèle")
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: ErreurIa) {
            Resultat.Erreur(
                when (e.genre) {
                    ErreurIa.Genre.TROP_DE_DEMANDES -> Resultat.Erreur.Genre.TROP_DE_DEMANDES
                    ErreurIa.Genre.PAS_INTERNET -> Resultat.Erreur.Genre.PAS_INTERNET
                    // Clé à nous, pas à la personne : elle ne peut rien corriger.
                    ErreurIa.Genre.CLE_INVALIDE -> Resultat.Erreur.Genre.CLE_INVALIDE
                    ErreurIa.Genre.AUTRE -> Resultat.Erreur.Genre.AUTRE
                },
                e.detail ?: diagnostic(e),
            )
        } catch (e: IOException) {
            Resultat.Erreur(Resultat.Erreur.Genre.PAS_INTERNET, diagnostic(e))
        } catch (t: Throwable) {
            Resultat.Erreur(Resultat.Erreur.Genre.AUTRE, diagnostic(t))
        }
    }

    private fun diagnostic(t: Throwable): String {
        val causes = generateSequence<Throwable>(t) { e -> e.cause?.takeIf { it !== e } }
            .take(4)
            .joinToString("\n<- ") { "${it.javaClass.name}: ${it.message ?: "sans message"}" }
        val pile = t.stackTrace.take(4).joinToString("\n") { "  ${it.className}.${it.methodName}:${it.lineNumber}" }
        return "$causes\n$pile".take(700)
    }

    companion object {
        const val LONGUEUR_MAX = 40_000
    }
}
