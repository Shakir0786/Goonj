package com.example.firebase

import android.util.Log
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.QuotaExceededException
import com.google.firebase.ai.type.RequestTimeoutException
import com.google.firebase.ai.type.Schema
import com.google.firebase.ai.type.ServerException
import com.google.firebase.ai.type.ThinkingLevel
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import com.google.firebase.ai.type.thinkingConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout
import org.json.JSONObject
import java.io.File

private const val TAG = "ModerationService"
private const val PRIMARY_TIMEOUT_MS = 25_000L
private const val FALLBACK_TIMEOUT_MS = 35_000L
private const val MAX_INLINE_AUDIO_BYTES = 20L * 1024L * 1024L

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

data class ModerationVerdict(
    val allowed: Boolean,
    val severity: String,
    val category: String,
    val reasonHi: String,
    val flaggedExcerpt: String,
)

sealed interface ModerationResult {
    data class Approved(val verdict: ModerationVerdict) : ModerationResult
    data class Blocked(val verdict: ModerationVerdict) : ModerationResult
    data class Error(val message: String) : ModerationResult
}

/**
 * Gemini multimodal moderation service powered by Firebase AI Logic.
 * Scans both text fields (title, caption, coupon text) and recorded audio (.m4a)
 * for profanity, abuse, hate speech, harassment, and threats in Hindi, English, and Hinglish.
 */
class ModerationService {

    private val moderationSchema = Schema.obj(
        properties = mapOf(
            "allowed" to Schema.boolean(
                description = "True if the audio and text are safe for a local community app; false if abusive, profane, hateful, threatening, or harassing."
            ),
            "severity" to Schema.enumeration(
                values = listOf("LOW", "MEDIUM", "HIGH"),
                description = "Risk severity level of the content."
            ),
            "category" to Schema.enumeration(
                values = listOf("SAFE", "PROFANITY", "HARASSMENT", "HATE_SPEECH", "THREAT", "SEXUAL_EXPLICIT", "SPAM"),
                description = "Primary moderation classification."
            ),
            "reasonHi" to Schema.string(
                description = "Short, clear explanation in natural Hindi (Devanagari script) describing why the content was approved or blocked."
            ),
            "flaggedExcerpt" to Schema.string(
                description = "Short non-explicit summary or redacted excerpt of the offending phrase; empty string if SAFE."
            ),
        )
    )

    private val systemPrompt = content {
        text(
            """
            You are Goonj's automated community safety moderator for a location-locked voice note app in India.
            Inspect ALL provided text AND audio carefully in Hindi, English, and Hinglish (Roman Hindi).
            Block content containing:
            - Profanity, slurs, or abusive swearing (gali-galauj)
            - Harassment, bullying, or targeted insults
            - Hate speech or communal/caste/gender slurs
            - Violence threats or dangerous instructions
            - Sexually explicit content
            Allow friendly neighborhood chatter, music, traffic alerts, cafe offers, jokes without abuse, and harmless silence or ambient tones.
            Respond ONLY with valid JSON matching the schema. Always write reasonHi in polite, clear Hindi.
            """.trimIndent()
        )
    }

    private fun buildConfig(level: ThinkingLevel) = generationConfig {
        responseMimeType = "application/json"
        responseSchema = moderationSchema
        maxOutputTokens = 4096
        thinkingConfig = thinkingConfig {
            thinkingLevel = level
        }
    }

    private val primaryModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-4-hydrogen",
            generationConfig = buildConfig(ThinkingLevel.LOW),
            systemInstruction = systemPrompt,
        )
    }

    private val fallbackModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-3.5-flash-lite",
            generationConfig = buildConfig(ThinkingLevel.MINIMAL),
            systemInstruction = systemPrompt,
        )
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
        block: suspend (GenerativeModel) -> T,
    ): T {
        try {
            return withTimeout(PRIMARY_TIMEOUT_MS) { block(primaryModel) }
        } catch (e: TimeoutCancellationException) {
            currentCoroutineContext().ensureActive()
            Log.w(TAG, "Primary moderation model timed out; falling back", e)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (!isTransientAiFailure(e)) throw e
            Log.w(TAG, "Primary moderation model hit transient error; falling back", e)
        }
        return withTimeout(FALLBACK_TIMEOUT_MS) { block(fallbackModel) }
    }

    suspend fun moderateSubmission(
        contentTypeLabel: String,
        title: String,
        extraText: String,
        audioFilePath: String?,
        isSynthFallback: Boolean,
    ): ModerationResult {
        return try {
            val audioBytes = withContext(Dispatchers.IO) {
                if (audioFilePath.isNullOrBlank() || isSynthFallback) {
                    null
                } else {
                    val file = File(audioFilePath)
                    if (file.exists() && file.length() in 1L..MAX_INLINE_AUDIO_BYTES) {
                        file.readBytes()
                    } else {
                        null
                    }
                }
            }

            val prompt = content {
                text(
                    buildString {
                        appendLine("Content type: $contentTypeLabel")
                        appendLine("Title: $title")
                        if (extraText.isNotBlank()) {
                            appendLine("Additional text: $extraText")
                        }
                        if (audioBytes != null) {
                            appendLine("Also analyze the attached recorded audio note for any spoken abuse, slurs, profanity, or threats in Hindi/English/Hinglish.")
                        } else {
                            appendLine("No raw microphone recording attached (text-only or studio synth note). Moderate the text fields.")
                        }
                    }
                )
                if (audioBytes != null) {
                    inlineData(audioBytes, "audio/mp4")
                }
            }

            val jsonString = runWithFallback { model ->
                val buffer = StringBuilder()
                model.generateContentStream(prompt).collect { chunk ->
                    buffer.append(chunk.text.orEmpty())
                }
                buffer.toString()
            }

            if (jsonString.isBlank()) {
                return ModerationResult.Error("AI मॉडरेशन से खाली उत्तर मिला। कृपया फिर प्रयास करें।")
            }

            val json = JSONObject(jsonString)
            val allowed = json.optBoolean("allowed", true)
            val severity = json.optString("severity", if (allowed) "LOW" else "HIGH")
                .takeIf { it in listOf("LOW", "MEDIUM", "HIGH") } ?: if (allowed) "LOW" else "HIGH"
            val category = json.optString("category", if (allowed) "SAFE" else "PROFANITY")
                .ifBlank { if (allowed) "SAFE" else "PROFANITY" }
            val reasonHi = json.optString(
                "reasonHi",
                if (allowed) "कंटेंट सुरक्षित पाया गया।" else "अभद्र या अनुचित भाषा मिलने के कारण इसे ब्लॉक किया गया।"
            ).take(280)
            val flaggedExcerpt = json.optString("flaggedExcerpt", "").take(180)

            val verdict = ModerationVerdict(
                allowed = allowed,
                severity = severity,
                category = category,
                reasonHi = reasonHi,
                flaggedExcerpt = flaggedExcerpt,
            )
            if (allowed) {
                ModerationResult.Approved(verdict)
            } else {
                ModerationResult.Blocked(verdict)
            }
        } catch (e: TimeoutCancellationException) {
            Log.e(TAG, "Moderation timed out after fallback attempt", e)
            ModerationResult.Error("AI मॉडरेशन में समय समाप्त हो गया। कृपया नेटवर्क जांच कर दोबारा कोशिश करें।")
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "Moderation inference failed", e)
            ModerationResult.Error(
                e.localizedMessage ?: "AI मॉडरेशन अभी उपलब्ध नहीं है। कृपया थोड़ी देर में प्रयास करें।"
            )
        }
    }
}
