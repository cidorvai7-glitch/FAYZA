package com.fayza.assistant.utils

import android.content.Context
import android.content.SharedPreferences
import android.util.Base64
import java.util.Locale

// ─── Context Extensions ───────────────────────────────────────────────────────

/**
 * Returns the app's dedicated SharedPreferences instance.
 */
fun Context.prefs(): SharedPreferences =
    getSharedPreferences(Constants.PREFS_NAME, Context.MODE_PRIVATE)

// ─── String Extensions ────────────────────────────────────────────────────────

/**
 * Converts each word's first character to uppercase.
 * e.g. "hello world" → "Hello World"
 */
fun String.toTitleCase(): String =
    split(" ").joinToString(" ") { word ->
        word.replaceFirstChar { ch ->
            if (ch.isLowerCase()) ch.titlecase(Locale.getDefault()) else ch.toString()
        }
    }

/**
 * Returns true if this string contains any of the provided substrings (case-insensitive).
 */
fun String.containsAny(vararg strings: String): Boolean {
    val lower = this.lowercase(Locale.getDefault())
    return strings.any { lower.contains(it.lowercase(Locale.getDefault())) }
}

// ─── ByteArray Extensions ─────────────────────────────────────────────────────

/**
 * Encodes a ByteArray to a Base64 string (no wrapping).
 */
fun ByteArray.toBase64(): String =
    Base64.encodeToString(this, Base64.NO_WRAP)

// ─── Long Extensions ──────────────────────────────────────────────────────────

/**
 * Converts a Unix-epoch millisecond timestamp to a human-readable "HH:mm:ss" string.
 */
fun Long.toTimeString(): String {
    val totalSeconds = this / 1000L
    val hours = totalSeconds / 3600
    val minutes = (totalSeconds % 3600) / 60
    val seconds = totalSeconds % 60
    return String.format(Locale.getDefault(), "%02d:%02d:%02d", hours, minutes, seconds)
}
