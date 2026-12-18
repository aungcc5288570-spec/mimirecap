package com.example.data

import android.content.SharedPreferences

/**
 * Type-safe SharedPreferences readers that guard against corrupted XML entries or legacy
 * schema type mismatches (e.g., an Int or String stored where a Boolean/Float is expected),
 * preventing startup `ClassCastException` crashes.
 */
internal fun SharedPreferences.safeBoolean(key: String, default: Boolean): Boolean {
    return runCatching { getBoolean(key, default) }.getOrElse { err ->
        if (err is ClassCastException) {
            runCatching { edit().remove(key).apply() }
        }
        default
    }
}

internal fun SharedPreferences.safeInt(key: String, default: Int): Int {
    return runCatching { getInt(key, default) }.getOrElse { err ->
        if (err is ClassCastException) {
            runCatching { edit().remove(key).apply() }
        }
        default
    }
}

internal fun SharedPreferences.safeLong(key: String, default: Long): Long {
    return runCatching { getLong(key, default) }.getOrElse { err ->
        if (err is ClassCastException) {
            runCatching { edit().remove(key).apply() }
        }
        default
    }
}

internal fun SharedPreferences.safeFloat(key: String, default: Float): Float {
    return runCatching {
        val raw = getFloat(key, default)
        if (raw.isFinite()) raw else default
    }.getOrElse { err ->
        if (err is ClassCastException) {
            runCatching { edit().remove(key).apply() }
        }
        default
    }
}

internal fun SharedPreferences.safeString(key: String, default: String? = null): String? {
    return runCatching { getString(key, default) }.getOrElse { err ->
        if (err is ClassCastException) {
            runCatching { edit().remove(key).apply() }
        }
        default
    }
}

internal fun SharedPreferences.safeStringSet(key: String, default: Set<String> = emptySet()): Set<String> {
    return runCatching { getStringSet(key, default).orEmpty() }.getOrElse { err ->
        if (err is ClassCastException) {
            runCatching { edit().remove(key).apply() }
        }
        default
    }
}
