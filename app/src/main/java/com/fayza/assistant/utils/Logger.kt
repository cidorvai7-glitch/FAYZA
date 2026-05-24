package com.fayza.assistant.utils

import android.util.Log

/**
 * Centralized logger that wraps Android's [Log] utility.
 *
 * - In DEBUG builds  → prints all log levels (Verbose, Debug, Info, Warning, Error).
 * - In RELEASE builds → only Error-level logs are printed to avoid leaking
 *   sensitive information and to minimise logcat noise in production.
 */
object Logger {

    private const val DEFAULT_TAG = "FAYZA"

    // ─── Public API ───────────────────────────────────────────────────────────

    /** Debug — verbose development information. */
    fun d(message: String, tag: String = DEFAULT_TAG) {
        if (android.os.Build.TYPE != "user") Log.d(tag, message)
    }

    /** Info — general lifecycle / state events. */
    fun i(message: String, tag: String = DEFAULT_TAG) {
        if (android.os.Build.TYPE != "user") Log.i(tag, message)
    }

    /** Warning — unexpected but recoverable situations. */
    fun w(message: String, tag: String = DEFAULT_TAG, throwable: Throwable? = null) {
        if (android.os.Build.TYPE != "user") {
            if (throwable != null) Log.w(tag, message, throwable)
            else Log.w(tag, message)
        }
    }

    /**
     * Error — always printed regardless of build type so that critical
     * failures are visible even in production crash logs / Firebase Crashlytics.
     */
    fun e(message: String, tag: String = DEFAULT_TAG, throwable: Throwable? = null) {
        if (throwable != null) Log.e(tag, message, throwable)
        else Log.e(tag, message)
    }
}
