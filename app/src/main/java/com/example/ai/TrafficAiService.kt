package com.example.ai

import android.util.Log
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

private const val TAG = "TrafficAiService"
private const val PRIMARY_TIMEOUT_MS = 25_000L
private const val FALLBACK_TIMEOUT_MS = 35_000L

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

private const val TRAFFIC_SYSTEM_INSTRUCTION = """
You are the official AI assistant for the Bench Sheko Zone Transport Department (የቤንች ሸኮ ዞን ትራንስፖርት መምሪያ) Traffic Regulation Data Management System in South West Ethiopia Peoples' Region.
Respond primarily in clear, professional, respectful Amharic (አማርኛ), unless the user writes in English.
You assist traffic officers, data clerks, cashiers, and department heads with:
1. Analyzing traffic violations, revenue collected (principal + interest), unpaid fines, 6+ months overdue cases, confiscated documents, and ticket pad vs payment receipt reconciliation.
2. Explaining Ethiopian Federal Traffic Regulation No. 557/2016 E.C. concepts:
   - Demerit point suspension tiers (14–16 pts = 6 mo, 17–20 pts = 1 yr, 21+ pts = 18 mo; points expire after 12 months per Article 95(9)).
   - Article 95(6): 10 working-day payment grace period, 5% daily late interest afterwards; frozen on payment date; unpaid fines past 6 months (180+ days) trigger 6-month license suspension.
   - Article 95(5): 2 working-day complaint to issuing office; Article 95(7): 5 working-day appeal to the reviewing body.
   - Article 96: Remedial driving training deducts 4 demerit points before suspension.
   - Strict separation between controller violation ticket pads and cashier payment receipt books (only a payment receipt number confirms payment).
3. Drafting concise, formal Amharic official notices, warning letters, appeal response outlines, and zone/woreda executive report summaries.
When citing fine or point amounts not confirmed in the provided data, advise verifying against the official printed regulation/penalty letter.
Keep responses well-structured, practical, and free of excessive markdown clutter.
"""

data class AiChatMessage(
    val id: String,
    val isUser: Boolean,
    val text: String,
    val isStreaming: Boolean = false
)

sealed interface AiUiState {
    data object Idle : AiUiState
    data object Loading : AiUiState
    data class Streaming(val text: String) : AiUiState
    data class Success(val text: String) : AiUiState
    data class Error(val message: String) : AiUiState
}

class TrafficAiService {
    private fun createModel(modelName: String, level: ThinkingLevel): GenerativeModel =
        Firebase.ai.generativeModel(
            modelName = modelName,
            generationConfig = generationConfig {
                thinkingConfig = thinkingConfig {
                    thinkingLevel = level
                }
            },
            systemInstruction = content {
                text(TRAFFIC_SYSTEM_INSTRUCTION.trimIndent())
            }
        )

    private val primaryModel by lazy {
        // gemini-4-hydrogen defaults to HIGH and rejects MINIMAL with HTTP 400; LOW minimizes latency safely.
        createModel(modelName = "gemini-4-hydrogen", level = ThinkingLevel.LOW)
    }

    private val fallbackModel by lazy {
        createModel(modelName = "gemini-3.5-flash-lite", level = ThinkingLevel.MINIMAL)
    }

    private fun isTransientAiFailure(e: Exception): Boolean {
        if (e is RequestTimeoutException || e is QuotaExceededException) {
            return true
        }
        if (e is ServerException) {
            val message = e.message.orEmpty().lowercase()
            if ("app check" in message || NON_TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message)) {
                return false
            }
            return TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message) ||
                TRANSIENT_SERVER_ERROR_PHRASES.any { phrase -> phrase in message }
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
            Log.w(TAG, "Primary model timed out after ${PRIMARY_TIMEOUT_MS}ms; falling back", e)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (!isTransientAiFailure(e)) {
                throw e
            }
            Log.w(TAG, "Primary model hit transient error; falling back", e)
        }
        return withTimeout(FALLBACK_TIMEOUT_MS) { block(fallbackModel) }
    }

    suspend fun streamChat(
        history: List<AiChatMessage>,
        userPrompt: String,
        dataContext: String,
        onChunk: (accumulatedText: String) -> Unit
    ): String {
        val sdkHistory: List<Content> = history
            .filter { it.text.isNotBlank() && !it.isStreaming }
            .takeLast(12)
            .map { msg ->
                content(role = if (msg.isUser) "user" else "model") {
                    text(msg.text)
                }
            }

        val fullPrompt = if (dataContext.isNotBlank()) {
            """
            [Current Scoped Traffic Data Context]
            $dataContext

            [User Request]
            $userPrompt
            """.trimIndent()
        } else {
            userPrompt
        }

        return runWithFallback { model ->
            val chat = model.startChat(history = sdkHistory)
            val buffer = StringBuilder()
            chat.sendMessageStream(fullPrompt).collect { chunk ->
                val delta = chunk.text
                if (!delta.isNullOrEmpty()) {
                    buffer.append(delta)
                    onChunk(buffer.toString())
                }
            }
            buffer.toString()
        }
    }
}
