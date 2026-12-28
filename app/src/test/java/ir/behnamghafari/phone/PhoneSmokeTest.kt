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
    @Test fun searchesContactsByNameWithoutCaseSensitivity() {
        val contact = PhoneContact(id = 1, name = "Alice Smith", number = "09123456789")
        assertTrue(ContactSearch.matches(contact, "alice"))
        assertTrue(ContactSearch.matches(contact, "SMITH"))
    }

    @Test fun searchesContactsAcrossLocalizedPhoneDigits() {
        val contact = PhoneContact(id = 2, name = "علی رضایی", number = "09123456789")
        assertTrue(ContactSearch.matches(contact, "۰۹۱۲"))
        assertTrue(ContactSearch.matches(contact, "+98 912"))
    }

    @Test fun allSearchTermsMustMatchAcrossContactFields() {
        val contact = PhoneContact(
            id = 3, name = "علی رضایی", number = "09123456789",
            company = "OpenAI", emails = listOf("ali@example.com")
        )
        assertTrue(ContactSearch.matches(contact, "علی OpenAI"))
        assertTrue(ContactSearch.matches(contact, "رضایی example"))
        assertEquals(false, ContactSearch.matches(contact, "علی Microsoft"))
    }

    @Test fun searchesContactsByEmailAndCompany() {
        val contact = PhoneContact(
            id = 4,
            name = "مریم احمدی",
            number = "09120000000",
            emails = listOf("maryam@example.com"),
            company = "Example Studio"
        )
        assertTrue(ContactSearch.matches(contact, "maryam@example.com"))
        assertTrue(ContactSearch.matches(contact, "example studio"))
    }


    @Test fun normalizesPersianAndArabicDigitsForDiscoveryPhoneSearch() {
        assertEquals("09123456789", PhoneDiscoveryQuery.normalizePhone("۰۹۱۲٣۴۵۶۷۸۹"))
    }

    @Test fun normalizesIranianInternationalPhoneForDiscovery() {
        assertEquals("09123456789", PhoneDiscoveryQuery.normalizePhone("+98 912 345 6789"))
        assertEquals("09123456789", PhoneDiscoveryQuery.normalizePhone("0098-912-345-6789"))
    }

    @Test fun discoveryPhoneValidationRejectsShortOrOverlongValues() {
        assertEquals(false, PhoneDiscoveryQuery.isValidPhone("12345"))
        assertEquals(true, PhoneDiscoveryQuery.isValidPhone("09123456789"))
        assertEquals(false, PhoneDiscoveryQuery.isValidPhone("1234567890123456"))
    }
}
