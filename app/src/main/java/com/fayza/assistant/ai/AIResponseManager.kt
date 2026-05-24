package com.fayza.assistant.ai

/**
 * AIResponseManager — Gemini/AI থেকে আসা raw response clean ও format করে।
 * Markdown syntax, extra spaces, এবং অপ্রয়োজনীয় characters সরিয়ে
 * TTS ও UI-এর জন্য উপযুক্ত বাংলা টেক্সট return করে।
 */
object AIResponseManager {

    // ─── Public API ───────────────────────────────────────────────────────────

    /**
     * AI response থেকে সব ধরনের clutter সরিয়ে clean টেক্সট return করে।
     * @param text raw AI response
     * @return পরিষ্কার, TTS-ready টেক্সট
     */
    fun clean(text: String): String {
        if (text.isBlank()) return ""

        return text
            .removeCodeBlocks()       // ```code``` ব্লক সরাও
            .removeMarkdownHeaders()  // ## Header সরাও
            .removeMarkdownBold()     // **bold** → plain text
            .removeMarkdownItalic()   // *italic* বা _italic_ → plain text
            .removeMarkdownLinks()    // [text](url) → text শুধু রাখো
            .removeHtmlTags()         // <br>, <b> ইত্যাদি সরাও
            .removeExcessiveSymbols() // ~~~, ----, ==== ইত্যাদি সরাও
            .removeEmoji()            // emoji সরাও (TTS-এ বিরক্তিকর)
            .normalizeWhitespace()    // একাধিক space/newline → একটি
            .trim()
    }

    /**
     * Response টি TTS-এর জন্য বাংলায় আরও উপযুক্ত করে তোলে।
     * সংখ্যা ও punctuation TTS-friendly করে।
     */
    fun cleanForTTS(text: String): String {
        return clean(text)
            .replace(".", "। ")
            .replace(":", " — ")
            .replace("|", " অথবা ")
            .normalizeWhitespace()
            .trim()
    }

    /**
     * Gemini Function Call result থেকে display টেক্সট তৈরি করে।
     * tool result এবং AI final response একসাথে format করে।
     * @param toolResult  tool থেকে পাওয়া result (বাংলায়)
     * @param aiResponse  AI-এর final spoken response
     */
    fun buildDisplayText(toolResult: String, aiResponse: String): String {
        val cleanTool = clean(toolResult)
        val cleanAI = clean(aiResponse)

        return when {
            cleanAI.isNotBlank() -> cleanAI
            cleanTool.isNotBlank() -> cleanTool
            else -> "কাজটি সম্পন্ন হয়েছে।"
        }
    }

    /**
     * দীর্ঘ response কে TTS চালানোর জন্য ছোট ছোট chunk-এ ভাগ করে।
     * প্রতিটি chunk সর্বোচ্চ [maxChars] character।
     */
    fun splitForTTS(text: String, maxChars: Int = 200): List<String> {
        val cleaned = clean(text)
        if (cleaned.length <= maxChars) return listOf(cleaned)

        val chunks = mutableListOf<String>()
        // বাক্যের শেষে (।, ?, !) split করার চেষ্টা করি
        val sentences = cleaned.split(Regex("(?<=[।?!])\\s+"))
        val current = StringBuilder()

        for (sentence in sentences) {
            if (current.length + sentence.length > maxChars && current.isNotEmpty()) {
                chunks.add(current.toString().trim())
                current.clear()
            }
            current.append(sentence).append(" ")
        }
        if (current.isNotBlank()) chunks.add(current.toString().trim())
        return chunks
    }

    // ─── Private String Extensions ────────────────────────────────────────────

    /** ``` code block ``` সরায় */
    private fun String.removeCodeBlocks(): String =
        replace(Regex("```[\\s\\S]*?```"), "")
            .replace(Regex("`[^`]*`"), "") // inline code

    /** # ## ### Headers সরায় */
    private fun String.removeMarkdownHeaders(): String =
        replace(Regex("^#{1,6}\\s+", RegexOption.MULTILINE), "")

    /** **bold** এবং __bold__ থেকে marker সরায় */
    private fun String.removeMarkdownBold(): String =
        replace(Regex("\\*\\*(.+?)\\*\\*"), "$1")
            .replace(Regex("__(.+?)__"), "$1")

    /** *italic* এবং _italic_ থেকে marker সরায় */
    private fun String.removeMarkdownItalic(): String =
        replace(Regex("(?<!\\*)\\*(?!\\*)(.+?)(?<!\\*)\\*(?!\\*)"), "$1")
            .replace(Regex("(?<!_)_(?!_)(.+?)(?<!_)_(?!_)"), "$1")

    /** [link text](url) → শুধু link text রাখে */
    private fun String.removeMarkdownLinks(): String =
        replace(Regex("\\[([^\\[\\]]+)\\]\\([^)]*\\)"), "$1")

    /** <br>, <b>, </b> ইত্যাদি HTML tags সরায় */
    private fun String.removeHtmlTags(): String =
        replace(Regex("<[^>]+>"), "")

    /** ~~~, ----, ==== ইত্যাদি decorative lines সরায় */
    private fun String.removeExcessiveSymbols(): String =
        replace(Regex("[-~=_]{3,}"), "")
            .replace(Regex("[•●►▶▸◆◇○●■□]+\\s*"), "") // bullet symbols
            .replace(Regex("[═══]+"), "")

    /** Unicode emoji range সরায় (TTS এ অর্থহীন) */
    private fun String.removeEmoji(): String =
        replace(Regex("[\\uD83C-\\uDBFF\\uDC00-\\uDFFF]+"), "")
            .replace(Regex("[\\u2600-\\u27BF]"), "") // misc symbols
            .replace(Regex("[\\uFE00-\\uFEFF]"), "") // variation selectors

    /** একাধিক space বা newline কে একটিতে পরিণত করে */
    private fun String.normalizeWhitespace(): String =
        replace(Regex("[ \\t]+"), " ")           // multiple spaces → one
            .replace(Regex("\\n{3,}"), "\n\n")   // 3+ newlines → 2
            .trim()
}
