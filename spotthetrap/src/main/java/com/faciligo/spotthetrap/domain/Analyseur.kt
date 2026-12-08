package com.faciligo.spotthetrap.domain

import com.faciligo.commun.ia.Avancement

/**
 * Ce que sait faire un moteur d'analyse (Gemini ; un faux dans les tests).
 * [AnalyseUseCase] ne connaît que ce contrat : il ne sait pas comment le moteur marche.
 */
interface Analyseur {
    /**
     * [progression] : appelée régulièrement pendant l'analyse, qui peut être longue.
     */
    suspend fun analyser(texteDocument: String, progression: (Avancement) -> Unit = {}): ReponseAnalyse
}
