package ir.behnamghafari.phone

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class PhoneSmokeTest {
    @Test fun appIdIsStable() {
        assertEquals("ir.behnamghafari.phone", BuildConfig.APPLICATION_ID)
    }
    @Test fun normalizesPersianAndArabicDigits() {
        assertEquals("09123456789", PhoneNumberMatcher.normalize("۰۹۱۲٣۴۵۶۷۸۹"))
    }
    @Test fun matchesContactByLocalizedPhoneDigits() {
        assertTrue(PhoneNumberMatcher.matches("علی", "09123456789", "۰۹۱۲"))
    }
}