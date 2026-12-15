package ir.behnamghafari.phone

import android.content.Context

/** Explicit user-managed block list, separate from community/spam reports. */
object BlockedNumberStore {
    private const val PREFS = "phone_blocking"
    private const val KEY = "blocked_numbers"

    fun read(context: Context): Set<String> =
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .getStringSet(KEY, emptySet()).orEmpty()
            .map(PhoneNumberMatcher::normalize)
            .filter(String::isNotBlank)
            .toSet()

    fun add(context: Context, number: String): Set<String> = update(context, number, true)
    fun remove(context: Context, number: String): Set<String> = update(context, number, false)

    fun toggle(context: Context, number: String): Set<String> {
        val normalized = PhoneNumberMatcher.normalize(number)
        if (normalized.isBlank()) return read(context)
        return update(context, normalized, normalized !in read(context))
    }

    fun isBlocked(context: Context, number: String): Boolean {
        val normalized = PhoneNumberMatcher.normalize(number)
        return normalized.isNotBlank() && normalized in read(context)
    }

    private fun update(context: Context, number: String, shouldAdd: Boolean): Set<String> {
        val normalized = PhoneNumberMatcher.normalize(number)
        if (normalized.isBlank()) return read(context)
        val updated = read(context).toMutableSet()
        if (shouldAdd) updated.add(normalized) else updated.remove(normalized)
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit()
            .putStringSet(KEY, updated).apply()
        return updated
    }
}
