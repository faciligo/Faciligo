package com.faciligo.commun.ia

import kotlin.math.exp
import kotlin.math.roundToInt

/**
 * Pourcentage d'attente de Gemini, estimé au temps écoulé : l'appel ne donne aucun signal
 * avant la réponse complète. Courbe qui ralentit sans jamais atteindre la fin : environ 60 %
 * au temps attendu, 80 % au double, et au plus 95 tant que la réponse n'est pas là.
 */
object EstimationEnLigne {
    const val ATTENDU_MS = 6_000.0

    fun pourcent(ecouleMs: Long, attenduMs: Double = ATTENDU_MS): Int {
        if (ecouleMs <= 0) return 0
        return (95 * (1 - exp(-ecouleMs / attenduMs))).roundToInt().coerceIn(0, 95)
    }
}
