package com.fayza.assistant.ai

/**
 * ConversationMemory — AI-এর সাথে চলমান কথোপকথনের শেষ 20টি turn in-memory রাখে।
 * এটি Gemini API-তে পাঠানো conversation history তৈরিতে ব্যবহার হয়।
 *
 * Thread-safe: সব access synchronized block-এ।
 */
object ConversationMemory {

    private const val MAX_TURNS = 20
    private const val ROLE_USER = "user"
    private const val ROLE_ASSISTANT = "assistant"

    // Pair<role, text> — role হয় "user" অথবা "assistant"
    private val history = ArrayDeque<Pair<String, String>>()
    private val lock = Any()

    // ─── Public API ───────────────────────────────────────────────────────────

    /**
     * ব্যবহারকারীর বার্তা history-তে যোগ করে।
     * @param text ব্যবহারকারীর ইনপুট টেক্সট
     */
    fun addUser(text: String) {
        add(ROLE_USER, text.trim())
    }

    /**
     * AI-এর জবাব history-তে যোগ করে।
     * @param text AI-এর response টেক্সট
     */
    fun addAssistant(text: String) {
        add(ROLE_ASSISTANT, text.trim())
    }

    /**
     * সমস্ত conversation history return করে।
     * @return List of (role, text) pairs, পুরনো থেকে নতুন ক্রমে
     */
    fun getHistory(): List<Pair<String, String>> {
        synchronized(lock) {
            return history.toList()
        }
    }

    /**
     * শুধু user messages return করে।
     */
    fun getUserMessages(): List<String> {
        synchronized(lock) {
            return history.filter { it.first == ROLE_USER }.map { it.second }
        }
    }

    /**
     * শুধু assistant messages return করে।
     */
    fun getAssistantMessages(): List<String> {
        synchronized(lock) {
            return history.filter { it.first == ROLE_ASSISTANT }.map { it.second }
        }
    }

    /**
     * Gemini API format-এ history return করে।
     * @return List of Map, প্রতিটি Map-এ "role" এবং "content" key আছে
     */
    fun getHistoryForGemini(): List<Map<String, String>> {
        synchronized(lock) {
            return history.map { (role, text) ->
                mapOf("role" to role, "content" to text)
            }
        }
    }

    /**
     * সর্বশেষ N টি turn return করে।
     * @param n কতটি turn চাই
     */
    fun getLastNTurns(n: Int): List<Pair<String, String>> {
        synchronized(lock) {
            return history.takeLast(n.coerceAtLeast(1))
        }
    }

    /**
     * সমস্ত কথোপকথনের ইতিহাস মুছে দেয়।
     */
    fun clear() {
        synchronized(lock) {
            history.clear()
        }
    }

    /**
     * এখন পর্যন্ত কতটি message আছে (user + assistant মিলিয়ে)।
     * @return message count (turn নয়, individual message)
     */
    fun getTurnCount(): Int {
        synchronized(lock) {
            return history.size
        }
    }

    /**
     * History খালি কিনা জানায়।
     */
    fun isEmpty(): Boolean {
        synchronized(lock) {
            return history.isEmpty()
        }
    }

    /**
     * সর্বশেষ assistant response টি return করে, না থাকলে null।
     */
    fun getLastAssistantMessage(): String? {
        synchronized(lock) {
            return history.lastOrNull { it.first == ROLE_ASSISTANT }?.second
        }
    }

    /**
     * সর্বশেষ user message টি return করে, না থাকলে null।
     */
    fun getLastUserMessage(): String? {
        synchronized(lock) {
            return history.lastOrNull { it.first == ROLE_USER }?.second
        }
    }

    // ─── Private Helpers ──────────────────────────────────────────────────────

    private fun add(role: String, text: String) {
        if (text.isBlank()) return
        synchronized(lock) {
            // MAX_TURNS পূর্ণ হলে সবচেয়ে পুরনো message সরাই
            while (history.size >= MAX_TURNS) {
                history.removeFirst()
            }
            history.addLast(Pair(role, text))
        }
    }
}
