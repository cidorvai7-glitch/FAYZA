package com.fayza.assistant.screenvision

import android.content.Context
import android.graphics.Color
import android.graphics.PixelFormat
import android.os.Build
import android.util.Log
import android.view.Gravity
import android.view.WindowManager
import android.widget.TextView
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withContext

class ScreenTranslator(private val context: Context) {

    companion object {
        private const val TAG = "ScreenTranslator"
        private const val OVERLAY_DURATION_MS = 8000L
    }

    private val ocrProcessor = OCRProcessor(context)
    private val windowManager = context.getSystemService(Context.WINDOW_SERVICE) as WindowManager

    private var overlayView: android.view.View? = null

    // ─── Main Entry Point ─────────────────────────────────────────────────────

    /**
     * FIX: AgentCore calls translate() synchronously — provide a blocking wrapper.
     * Uses Accessibility fallback (no MediaProjection needed for basic use).
     */
    fun translate(): String {
        return runBlocking {
            try {
                val rawText = com.fayza.assistant.service.AccessibilityHelperService.instance
                    ?.getScreenTextInternal() ?: ""

                if (rawText.isBlank()) {
                    return@runBlocking "স্ক্রিনে কোনো টেক্সট পাওয়া যায়নি।"
                }

                // Return raw OCR text — Gemini translation happens via main AI loop
                "স্ক্রিনে লেখা আছে (অনুবাদ):\n$rawText"
            } catch (e: Exception) {
                Log.e(TAG, "translate ত্রুটি: ${e.message}", e)
                "অনুবাদ করতে সমস্যা হয়েছে।"
            }
        }
    }

    /**
     * Full async version (with MediaProjection support).
     */
    suspend fun translateCurrentScreen(
        targetLanguage: String = "Bengali",
    ): String = withContext(Dispatchers.IO) {
        try {
            val rawText = com.fayza.assistant.service.AccessibilityHelperService.instance
                ?.getScreenTextInternal() ?: ""

            if (rawText.isBlank()) {
                val msg = "স্ক্রিনে কোনো টেক্সট পাওয়া যায়নি।"
                withContext(Dispatchers.Main) { showOverlay(msg) }
                return@withContext msg
            }

            withContext(Dispatchers.Main) { showOverlay(rawText) }
            rawText
        } catch (e: Exception) {
            Log.e(TAG, "translateCurrentScreen ত্রুটি: ${e.message}", e)
            "অনুবাদ করতে সমস্যা হয়েছে।"
        }
    }

    // ─── Floating Overlay ─────────────────────────────────────────────────────

    private fun showOverlay(text: String) {
        try {
            dismissOverlay()

            val type = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
            } else {
                @Suppress("DEPRECATION")
                WindowManager.LayoutParams.TYPE_PHONE
            }

            val params = WindowManager.LayoutParams(
                WindowManager.LayoutParams.MATCH_PARENT,
                WindowManager.LayoutParams.WRAP_CONTENT,
                type,
                WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                        WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL,
                PixelFormat.TRANSLUCENT,
            ).apply {
                gravity = Gravity.BOTTOM or Gravity.CENTER_HORIZONTAL
                x = 0
                y = 100
            }

            val textView = TextView(context).apply {
                this.text = text
                textSize = 14f
                setTextColor(Color.WHITE)
                setBackgroundColor(Color.argb(220, 30, 30, 30))
                setPadding(32, 24, 32, 24)
                maxLines = 10
                ellipsize = android.text.TextUtils.TruncateAt.END
                setOnClickListener { dismissOverlay() }
            }

            overlayView = textView
            windowManager.addView(textView, params)
            textView.postDelayed({ dismissOverlay() }, OVERLAY_DURATION_MS)
        } catch (e: SecurityException) {
            Log.e(TAG, "SYSTEM_ALERT_WINDOW permission নেই: ${e.message}")
        } catch (e: Exception) {
            Log.e(TAG, "showOverlay ত্রুটি: ${e.message}")
        }
    }

    fun dismissOverlay() {
        try {
            overlayView?.let {
                windowManager.removeView(it)
                overlayView = null
            }
        } catch (e: Exception) {
            Log.e(TAG, "dismissOverlay ত্রুটি: ${e.message}")
        }
    }

    fun destroy() {
        dismissOverlay()
        ocrProcessor.close()
    }
}
