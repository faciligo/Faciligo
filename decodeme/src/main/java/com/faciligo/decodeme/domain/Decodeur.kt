package com.faciligo.decodeme.domain

import com.faciligo.commun.ia.Avancement

/**
 * Ce que sait faire un moteur de décodage (Gemini ; un faux dans les tests).
 * [DecodeUseCase] ne connaît que ce contrat : il ne sait pas comment le moteur marche.
 */
interface Decodeur {
    /**
     * [progression] : appelée régulièrement pendant le décodage, qui peut être long.
     */
    suspend fun decoder(texteDocument: String, progression: (Avancement) -> Unit = {}): ReponseDecodage
}
