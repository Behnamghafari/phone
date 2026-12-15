package ir.behnamghafari.phone

import org.junit.Assert.assertEquals
import org.junit.Test

class PhoneSmokeTest {
    @Test
    fun appIdIsStable() {
        assertEquals("ir.behnamghafari.phone", BuildConfig.APPLICATION_ID)
    }
}
