package com.faciligo.commun

import com.faciligo.commun.ia.EstimationEnLigne
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class EstimationEnLigneTest {

    @Test
    fun `part de zero`() {
        assertEquals(0, EstimationEnLigne.pourcent(0))
    }

    @Test
    fun `environ 60 pour cent au temps attendu`() {
        assertEquals(60, EstimationEnLigne.pourcent(6_000))
    }

    @Test
    fun `ne recule jamais`() {
        var avant = 0
        for (t in 0L..60_000L step 250) {
            val p = EstimationEnLigne.pourcent(t)
            assertTrue("recul à $t ms", p >= avant)
            avant = p
        }
    }

    @Test
    fun `n'annonce jamais la fin tant que Gemini n'a pas repondu`() {
        assertTrue(EstimationEnLigne.pourcent(10 * 60_000) <= 95)
    }
}
