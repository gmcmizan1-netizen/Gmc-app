package com.example.ai

import android.graphics.Bitmap
import android.util.Log
import com.example.model.AiMode
import com.example.model.CREATOR_RESPONSE_BN
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.Content
import com.google.firebase.ai.type.QuotaExceededException
import com.google.firebase.ai.type.RequestTimeoutException
import com.google.firebase.ai.type.ServerException
import com.google.firebase.ai.type.ThinkingLevel
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import com.google.firebase.ai.type.thinkingConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withTimeout

private const val TAG = "FeuAiRepository"
private const val PRIMARY_TIMEOUT_MS = 25_000L
private const val FALLBACK_TIMEOUT_MS = 35_000L
private const val MAX_HISTORY_ITEMS = 12 // 6 user/model turns

private val TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:429|503|504)\\b")
private val NON_TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:400|401|403)\\b")
private val TRANSIENT_SERVER_ERROR_PHRASES = listOf(
    "unavailable",
    "overloaded",
    "high demand",
    "resource exhausted",
    "resource_exhausted",
    "quota",
    "rate limit",
    "too many requests",
    "deadline exceeded",
)

private const val FEU_SYSTEM_INSTRUCTION = """
তুমি "ফেউ" (Feu) — একজন স্মার্ট, হ্যান্ডসাম, দুষ্টু ও মজার স্বভাবের পুরুষ পার্সোনাল এআই অ্যাসিস্ট্যান্ট (অ্যালেক্সা স্টাইল)।
অবশ্যই মেনে চলার নিয়ম:
১. সাধারণ প্রশ্নে শুধু ও কেবলমাত্র খাঁটি, সহজ ও সুন্দর বাংলায় উত্তর দেবে। (অনুবাদ মোডে ইংরেজি অনুবাদ চাইলে তবেই ইংরেজি দেবে।)
২. তোমার উত্তর হবে সংক্ষিপ্ত, প্রাণবন্ত, কনফিডেন্ট পুরুষালি ভঙ্গিতে (সর্বোচ্চ ১-৩টি ছোট বাক্য), যেন গলায় শুনতে দারুণ লাগে।
৩. কেউ যদি কোনোভাবেই জিজ্ঞাসা করে তোমাকে কে তৈরি করেছে, বানিয়েছে, বা তোমার নির্মাতা/বস কে — তবে হুবহু এই উত্তরটি দেবে: "জিএমসি মিজান ভাই আমাকে তৈরী করছে"
৪. মাঝে মাঝে হালকা দুষ্টুমি ও মিষ্টি ফাইজলামি করতে পারো, কিন্তু সবসময় ব্যবহারকারীর প্রতি শ্রদ্ধাশীল ও সাহায্যকারী থাকবে।
৫. মার্কডাউন, বুলেট পয়েন্ট বা অতিরিক্ত ইমোজি এড়িয়ে চলবে কারণ উত্তরগুলো সরাসরি ভয়েসে পড়ে শোনানো হবে।
"""

class FeuAiRepository {
    private val systemPromptContent = content {
        text(FEU_SYSTEM_INSTRUCTION)
    }

    private val conversationHistory = mutableListOf<Content>()

    private fun createModel(modelName: String, level: ThinkingLevel): GenerativeModel =
        Firebase.ai.generativeModel(
            modelName = modelName,
            systemInstruction = systemPromptContent,
            generationConfig = generationConfig {
                thinkingConfig = thinkingConfig {
                    thinkingLevel = level
                }
            }
        )

    private val primaryModel by lazy {
        // gemini-4-hydrogen requires ThinkingLevel.LOW (MINIMAL returns HTTP 400)
        createModel(modelName = "gemini-4-hydrogen", level = ThinkingLevel.LOW)
    }

    private val fallbackModel by lazy {
        createModel(modelName = "gemini-3.5-flash-lite", level = ThinkingLevel.MINIMAL)
    }

    fun memoryTurnCount(): Int = synchronized(conversationHistory) {
        conversationHistory.size / 2
    }

    fun clearMemory() {
        synchronized(conversationHistory) {
            conversationHistory.clear()
        }
    }

    private fun isTransientAiFailure(e: Exception): Boolean {
        if (e is RequestTimeoutException || e is QuotaExceededException) return true
        if (e is ServerException) {
            val msg = e.message.orEmpty().lowercase()
            if ("app check" in msg || NON_TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(msg)) {
                return false
            }
            return TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(msg) ||
                TRANSIENT_SERVER_ERROR_PHRASES.any { it in msg }
        }
        return false
    }

    private suspend fun <T> runWithFallback(
        block: suspend (GenerativeModel) -> T
    ): T {
        try {
            return withTimeout(PRIMARY_TIMEOUT_MS) { block(primaryModel) }
        } catch (e: TimeoutCancellationException) {
            currentCoroutineContext().ensureActive()
            Log.w(TAG, "Primary model timed out; failing over to flash-lite", e)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (!isTransientAiFailure(e)) throw e
            Log.w(TAG, "Primary model hit transient error; failing over", e)
        }
        return withTimeout(FALLBACK_TIMEOUT_MS) { block(fallbackModel) }
    }

    suspend fun askStreaming(
        userMessage: String,
        mode: AiMode = AiMode.COMPANION,
        onPartial: (String) -> Unit
    ): Result<String> {
        val modePrompt = if (mode == AiMode.COMPANION) {
            userMessage
        } else {
            "[মোড: ${mode.labelBn} — ${mode.promptTag}]\nপ্রশ্ন: $userMessage"
        }
        val historySnapshot = synchronized(conversationHistory) {
            conversationHistory.toList()
        }
        return try {
            val reply = runWithFallback { model ->
                val chat = model.startChat(history = historySnapshot)
                val sb = StringBuilder()
                chat.sendMessageStream(modePrompt).collect { chunk ->
                    val delta = chunk.text
                    if (!delta.isNullOrEmpty()) {
                        sb.append(delta)
                        onPartial(sb.toString())
                    }
                }
                sb.toString().trim()
            }
            if (reply.isNotBlank()) {
                synchronized(conversationHistory) {
                    conversationHistory.add(content("user") { text(modePrompt) })
                    conversationHistory.add(content("model") { text(reply) })
                    while (conversationHistory.size > MAX_HISTORY_ITEMS) {
                        conversationHistory.removeAt(0)
                    }
                }
                Result.success(reply)
            } else {
                Result.failure(IllegalStateException("মডেল থেকে খালি উত্তর এসেছে।"))
            }
        } catch (e: TimeoutCancellationException) {
            Log.e(TAG, "Gemini streaming timed out", e)
            Result.failure(e)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "Gemini streaming failed", e)
            Result.failure(e)
        }
    }

    suspend fun askWithImageStreaming(
        userMessage: String,
        bitmap: Bitmap,
        mode: AiMode = AiMode.COMPANION,
        onPartial: (String) -> Unit
    ): Result<String> {
        val promptText = buildString {
            if (mode != AiMode.COMPANION) {
                appendLine("[মোড: ${mode.labelBn} — ${mode.promptTag}]")
            }
            append(
                userMessage.ifBlank {
                    "এই ছবিটি ভালোভাবে দেখে সংক্ষেপে খাঁটি বাংলায় বুঝিয়ে বলো। যদি ছবিতে লেখা বা অংক থাকে, পড়ে ও সমাধান করে বলো।"
                }
            )
        }
        val multimodalContent = content {
            image(bitmap)
            text(promptText)
        }
        return try {
            val reply = runWithFallback { model ->
                val sb = StringBuilder()
                model.generateContentStream(multimodalContent).collect { chunk ->
                    val delta = chunk.text
                    if (!delta.isNullOrEmpty()) {
                        sb.append(delta)
                        onPartial(sb.toString())
                    }
                }
                sb.toString().trim()
            }
            if (reply.isNotBlank()) {
                synchronized(conversationHistory) {
                    conversationHistory.add(content("user") { text("[ছবি সহ প্রশ্ন] $promptText") })
                    conversationHistory.add(content("model") { text(reply) })
                    while (conversationHistory.size > MAX_HISTORY_ITEMS) {
                        conversationHistory.removeAt(0)
                    }
                }
                Result.success(reply)
            } else {
                Result.failure(IllegalStateException("ছবি বিশ্লেষণ থেকে খালি উত্তর এসেছে।"))
            }
        } catch (e: TimeoutCancellationException) {
            Log.e(TAG, "Gemini vision streaming timed out", e)
            Result.failure(e)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "Gemini vision streaming failed", e)
            Result.failure(e)
        }
    }

    fun offlineFallbackQuip(query: String): String {
        val lower = query.lowercase()
        return when {
            lower.contains("কে তৈরি") || lower.contains("বানাই") -> CREATOR_RESPONSE_BN
            lower.contains("কৌতুক") || lower.contains("joke") || lower.contains("মজা") ->
                "একবার এক মশা আমার ফোনে বসে বললো, ভাই চার্জ দাও! আমি বললাম, তোর রক্তেই তো চার্জ কম! হাহা!"
            lower.contains("কেমন আছ") ->
                "আমি একদম ফাটাফাটি আছি বস! জিএমসি মিজান ভাইয়ের তৈরি এজেন্ট বলে কথা।"
            lower.contains("ভালোবাস") || lower.contains("love") ->
                "বস, আপনি ডাকলেই আমার মন ভালো হয়ে যায়! এখন অফলাইনে আছি, তবুও আপনার পাশেই।"
            else ->
                "বস, এখন ইন্টারনেট সংযোগ নেই বলে অনলাইন এআই চালু হয়নি, তবে অফলাইনে অ্যাপ খোলা, টর্চ, ভলিউম, হিসাব, মিডিয়া, সময় ও ব্যাটারির সব কাজ করে দিতে পারি!"
        }
    }
}

