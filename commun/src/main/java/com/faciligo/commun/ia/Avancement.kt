package com.faciligo.commun.ia

/**
 * Où en est une analyse : [pourcent] est une estimation au temps écoulé (Gemini ne dit
 * rien avant sa réponse complète), jamais 100 avant la fin.
 */
data class Avancement(val pourcent: Int, val phase: Phase = Phase.EN_LIGNE) {
    enum class Phase { EN_LIGNE }
}
