package com.faciligo.commun

import com.faciligo.commun.pub.FrequencePub
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class FrequencePubTest {
    private var maintenant = 1_000_000L
    private val pub = FrequencePub(intervalleMs = 180_000, horloge = { maintenant })

    @Test
    fun `la premiere pub est autorisee`() {
        assertTrue(pub.autorisee())
    }

    @Test
    fun `pas de deuxieme pub juste apres la premiere`() {
        pub.affichee()
        maintenant += 60_000
        assertFalse(pub.autorisee())
    }

    @Test
    fun `de nouveau autorisee apres l'intervalle`() {
        pub.affichee()
        maintenant += 180_000
        assertTrue(pub.autorisee())
    }

    @Test
    fun `une pub non affichee ne bloque pas la suivante`() {
        maintenant += 1_000
        assertTrue(pub.autorisee())
        assertTrue(pub.autorisee())
    }
}
