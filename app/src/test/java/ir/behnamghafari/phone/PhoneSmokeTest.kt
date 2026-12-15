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
    @Test fun normalizesIranianInternationalPrefixes() {
        assertEquals("09123456789", PhoneNumberMatcher.normalize("+98 912 345 6789"))
        assertEquals("09123456789", PhoneNumberMatcher.normalize("0098-912-345-6789"))
    }
    @Test fun matchesContactByLocalizedPhoneDigits() {
        assertTrue(PhoneNumberMatcher.matches("علی", "09123456789", "۰۹۱۲"))
    }
}