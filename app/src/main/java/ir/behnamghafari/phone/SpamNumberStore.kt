package ir.behnamghafari.phone

import android.content.Context

/**
 * Device-local reports only. A number is never labeled as spam from an unverified
 * third-party lookup; the user explicitly adds or removes each report.
 */
object SpamNumberStore {
    private const val PREFS = "phone_local"
    private const val KEY = "reported_spam_numbers"

    fun read(context: Context): Set<String> =
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .getStringSet(KEY, emptySet()).orEmpty()
            .map(PhoneNumberMatcher::normalize)
            .filter(String::isNotBlank)
            .toSet()

    fun toggle(context: Context, normalizedNumber: String): Set<String> {
        val updated = read(context).toMutableSet()
        if (!updated.add(PhoneNumberMatcher.normalize(normalizedNumber))) {
            updated.remove(PhoneNumberMatcher.normalize(normalizedNumber))
        }
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit()
            .putStringSet(KEY, updated).apply()
        return updated
    }

    fun isReported(context: Context, number: String): Boolean {
        val normalized = PhoneNumberMatcher.normalize(number)
        return normalized.isNotBlank() && normalized in read(context)
    }
}
