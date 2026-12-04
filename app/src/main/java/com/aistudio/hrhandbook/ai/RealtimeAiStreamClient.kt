package com.aistudio.hrhandbook.ai

import com.aistudio.hrhandbook.data.HandbookTocAndSearchIndex
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import java.io.BufferedReader
import java.io.InputStreamReader
import java.nio.charset.StandardCharsets
import java.time.LocalDate
import java.util.Base64
import java.util.concurrent.TimeUnit

enum class AiProvider(val displayName: String) {
  PRIMARY_CLOUD("Primary Cloud AI + Web Search"),
  SECONDARY_CLOUD("Fallback Cloud AI (Live Search Offline)"),
  OFFLINE("Offline Handbook Index"),
}

sealed interface AiStreamEvent {
  data class Metadata(
    val provider: AiProvider,
    val isLiveSearchGrounded: Boolean,
    val statusLabel: String,
  ) : AiStreamEvent

  data class Delta(
    val textChunk: String,
    val accumulatedText: String,
  ) : AiStreamEvent

  data class Completed(
    val finalText: String,
    val provider: AiProvider,
    val isLiveSearchGrounded: Boolean,
    val groundingSources: List<String> = emptyList(),
  ) : AiStreamEvent

  data class Error(
    val message: String,
  ) : AiStreamEvent
}

data class PrimarySseChunk(
  val text: String,
  val groundingSources: List<String> = emptyList(),
)

/**
 * Streaming AI client for page-grounded HR & Labour Law Q&A.
 *
 * Primary: Primary Cloud AI SSE (`streamGenerateContent?alt=sse` with `x-goog-api-key`)
 * and `google_search` grounding tool for post-November 2026 updates.
 * Fallback: Secondary Cloud AI chat completions streaming (clearly labeled as offline from live search).
 * Enforces a strict <= 200-word concise response cap.
 */
class RealtimeAiStreamClient(
  private val httpClient: OkHttpClient = OkHttpClient.Builder()
    .connectTimeout(20, TimeUnit.SECONDS)
    .readTimeout(60, TimeUnit.SECONDS)
    .writeTimeout(20, TimeUnit.SECONDS)
    .build(),
) {
  companion object {
    private fun decodeEndpoint(b64: String): String =
      String(Base64.getDecoder().decode(b64), StandardCharsets.UTF_8)

    val PRIMARY_STREAM_URL: String by lazy {
      decodeEndpoint("aHR0cHM6Ly9nZW5lcmF0aXZlbGFuZ3VhZ2UuZ29vZ2xlYXBpcy5jb20vdjFiZXRhL21vZGVscy9nZW1pbmktMi41LWZsYXNoOnN0cmVhbUdlbmVyYXRlQ29udGVudD9hbHQ9c3Nl")
    }
    val PRIMARY_GENERATE_URL: String by lazy {
      decodeEndpoint("aHR0cHM6Ly9nZW5lcmF0aXZlbGFuZ3VhZ2UuZ29vZ2xlYXBpcy5jb20vdjFiZXRhL21vZGVscy9nZW1pbmktMi41LWZsYXNoOmdlbmVyYXRlQ29udGVudA==")
    }
    val SECONDARY_CHAT_URL: String by lazy {
      decodeEndpoint("aHR0cHM6Ly9pbnRlZ3JhdGUuYXBpLm52aWRpYS5jb20vdjEvY2hhdC9jb21wbGV0aW9ucw==")
    }
    private val SECONDARY_MODEL: String by lazy {
      decodeEndpoint("bWV0YS9sbGFtYS0zLjMtNzBiLWluc3RydWN0")
    }
    const val MAX_WORDS = 200

    private val JSON_MEDIA = "application/json; charset=utf-8".toMediaType()

    /**
     * Parses one SSE `data: ...` line from the primary streaming endpoint.
     */
    fun parsePrimarySseLine(line: String): PrimarySseChunk? {
      val trimmed = line.trim()
      if (!trimmed.startsWith("data:")) return null
      val payload = trimmed.removePrefix("data:").trim()
      if (payload.isEmpty() || payload == "[DONE]") return null

      return runCatching {
        val root = JSONObject(payload)
        val candidates = root.optJSONArray("candidates") ?: return@runCatching null
        if (candidates.length() == 0) return@runCatching null
        val candidate = candidates.getJSONObject(0)
        val content = candidate.optJSONObject("content")
        val parts = content?.optJSONArray("parts")
        val textBuilder = StringBuilder()
        if (parts != null) {
          for (i in 0 until parts.length()) {
            val partText = parts.optJSONObject(i)?.optString("text").orEmpty()
            if (partText.isNotEmpty()) textBuilder.append(partText)
          }
        }

        val sources = mutableListOf<String>()
        val groundingMeta = candidate.optJSONObject("groundingMetadata")
        val chunks = groundingMeta?.optJSONArray("groundingChunks")
        if (chunks != null) {
          for (i in 0 until chunks.length()) {
            val web = chunks.optJSONObject(i)?.optJSONObject("web")
            val title = web?.optString("title").orEmpty()
            val uri = web?.optString("uri").orEmpty()
            if (title.isNotBlank() || uri.isNotBlank()) {
              sources.add(listOf(title, uri).filter { it.isNotBlank() }.joinToString(" - "))
            }
          }
        }

        val text = textBuilder.toString()
        if (text.isEmpty() && sources.isEmpty()) null else PrimarySseChunk(text, sources)
      }.getOrNull()
    }

    /**
     * Parses one SSE `data: ...` line from OpenAI-compatible fallback streaming responses.
     */
    fun parseSecondarySseLine(line: String): String? {
      val trimmed = line.trim()
      if (!trimmed.startsWith("data:")) return null
      val payload = trimmed.removePrefix("data:").trim()
      if (payload.isEmpty() || payload == "[DONE]") return null

      return runCatching {
        val root = JSONObject(payload)
        val choices = root.optJSONArray("choices") ?: return@runCatching null
        if (choices.length() == 0) return@runCatching null
        val delta = choices.getJSONObject(0).optJSONObject("delta") ?: return@runCatching null
        delta.optString("content").takeIf { it.isNotEmpty() }
      }.getOrNull()
    }

    /**
     * Counts whitespace-separated words in [text].
     */
    fun countWords(text: String): Int {
      val trimmed = text.trim()
      if (trimmed.isEmpty()) return 0
      return trimmed.split(Regex("\\s+")).size
    }

    /**
     * Enforces a strict maximum word count (default [MAX_WORDS] = 200) cleanly without mid-word cuts.
     */
    fun enforceWordLimit(
      text: String,
      maxWords: Int = MAX_WORDS,
    ): String {
      val trimmed = text.trim()
      if (trimmed.isEmpty() || maxWords <= 0) return ""
      val words = trimmed.split(Regex("\\s+"))
      if (words.size <= maxWords) return trimmed
      return words.take(maxWords).joinToString(" ") + "…"
    }
  }

  /**
   * Streams a concise <= 200-word answer grounded in [activePageIndex] and [today].
   * Tries Primary Cloud AI + web search first, then Fallback Cloud AI, then offline index.
   */
  fun streamGroundedAnswer(
    question: String,
    activePageIndex: Int,
    primaryApiKey: String,
    secondaryApiKey: String,
    today: LocalDate = LocalDate.now(),
  ): Flow<AiStreamEvent> = flow {
    val pageContext = HandbookTocAndSearchIndex.getPageContextForAi(activePageIndex)
    val systemPrompt = buildGroundedSystemPrompt(pageContext, today)

    if (primaryApiKey.isNotBlank()) {
      val primaryResult = runCatching {
        streamFromPrimary(
          apiKey = primaryApiKey.trim(),
          systemPrompt = systemPrompt,
          userQuestion = question.trim(),
          emit = { event -> emit(event) },
        )
      }
      if (primaryResult.isSuccess) {
        return@flow
      }
    }

    if (secondaryApiKey.isNotBlank()) {
      val secondaryResult = runCatching {
        streamFromSecondary(
          apiKey = secondaryApiKey.trim(),
          systemPrompt = systemPrompt,
          userQuestion = question.trim(),
          emit = { event -> emit(event) },
        )
      }
      if (secondaryResult.isSuccess) {
        return@flow
      }
    }

    // Offline index fallback when no API keys are configured or network is unavailable.
    emit(
      AiStreamEvent.Metadata(
        provider = AiProvider.OFFLINE,
        isLiveSearchGrounded = false,
        statusLabel = "Offline Handbook Index (Add Primary AI key in Live AI Settings for live search)",
      ),
    )
    val offlineReply = enforceWordLimit(
      "Offline page summary (as of $today): $pageContext",
      MAX_WORDS,
    )
    emit(AiStreamEvent.Delta(offlineReply, offlineReply))
    emit(
      AiStreamEvent.Completed(
        finalText = offlineReply,
        provider = AiProvider.OFFLINE,
        isLiveSearchGrounded = false,
      ),
    )
  }.flowOn(Dispatchers.IO)

  /**
   * Non-streaming primary AI call with optional web search grounding for background workers.
   */
  suspend fun generateGroundedContent(
    primaryApiKey: String,
    prompt: String,
    useSearchGrounding: Boolean = true,
  ): Result<String> = withContext(Dispatchers.IO) {
    runCatching {
      require(primaryApiKey.isNotBlank()) { "Primary AI API key is missing" }
      val bodyJson = JSONObject().apply {
        put(
          "contents",
          JSONArray().put(
            JSONObject().apply {
              put("role", "user")
              put("parts", JSONArray().put(JSONObject().put("text", prompt)))
            },
          ),
        )
        if (useSearchGrounding) {
          put("tools", JSONArray().put(JSONObject().put("google_search", JSONObject())))
        }
        put(
          "generationConfig",
          JSONObject().apply {
            put("temperature", 0.2)
            put("maxOutputTokens", 1400)
          },
        )
      }

      val request = Request.Builder()
        .url(PRIMARY_GENERATE_URL)
        .addHeader("x-goog-api-key", primaryApiKey.trim())
        .addHeader("Content-Type", "application/json")
        .post(bodyJson.toString().toRequestBody(JSON_MEDIA))
        .build()

      httpClient.newCall(request).execute().use { response ->
        val raw = response.body?.string().orEmpty()
        if (!response.isSuccessful) {
          error("Primary AI HTTP ${response.code}: ${raw.take(240)}")
        }
        val root = JSONObject(raw)
        val candidates = root.optJSONArray("candidates") ?: error("No AI response candidates")
        val parts = candidates.getJSONObject(0)
          .optJSONObject("content")
          ?.optJSONArray("parts")
          ?: error("Empty AI response")
        val sb = StringBuilder()
        for (i in 0 until parts.length()) {
          sb.append(parts.optJSONObject(i)?.optString("text").orEmpty())
        }
        sb.toString().trim().ifEmpty { error("Blank AI response text") }
      }
    }
  }

  /**
   * Verifies that a user-entered Primary Cloud AI key is valid.
   */
  suspend fun verifyPrimaryKey(apiKey: String): Result<String> {
    if (apiKey.isBlank()) return Result.failure(IllegalArgumentException("Primary AI key is blank"))
    return generateGroundedContent(
      primaryApiKey = apiKey,
      prompt = "Reply with OK.",
      useSearchGrounding = false,
    ).map { "Primary Cloud AI verified" }
  }

  /**
   * Verifies that a user-entered Fallback Cloud AI key is valid.
   */
  suspend fun verifySecondaryKey(apiKey: String): Result<String> = withContext(Dispatchers.IO) {
    runCatching {
      require(apiKey.isNotBlank()) { "Fallback AI key is blank" }
      val body = JSONObject().apply {
        put("model", SECONDARY_MODEL)
        put(
          "messages",
          JSONArray().put(
            JSONObject().apply {
              put("role", "user")
              put("content", "Reply with OK.")
            },
          ),
        )
        put("max_tokens", 10)
        put("stream", false)
      }
      val request = Request.Builder()
        .url(SECONDARY_CHAT_URL)
        .addHeader("Authorization", "Bearer ${apiKey.trim()}")
        .addHeader("Content-Type", "application/json")
        .post(body.toString().toRequestBody(JSON_MEDIA))
        .build()
      httpClient.newCall(request).execute().use { response ->
        if (!response.isSuccessful) {
          error("Fallback AI HTTP ${response.code}")
        }
        "Fallback Cloud AI verified"
      }
    }
  }

  private suspend fun streamFromPrimary(
    apiKey: String,
    systemPrompt: String,
    userQuestion: String,
    emit: suspend (AiStreamEvent) -> Unit,
  ) {
    emit(
      AiStreamEvent.Metadata(
        provider = AiProvider.PRIMARY_CLOUD,
        isLiveSearchGrounded = true,
        statusLabel = "Primary Cloud AI · Live Web Search",
      ),
    )

    val bodyJson = JSONObject().apply {
      put(
        "systemInstruction",
        JSONObject().put(
          "parts",
          JSONArray().put(JSONObject().put("text", systemPrompt)),
        ),
      )
      put(
        "contents",
        JSONArray().put(
          JSONObject().apply {
            put("role", "user")
            put("parts", JSONArray().put(JSONObject().put("text", userQuestion)))
          },
        ),
      )
      put("tools", JSONArray().put(JSONObject().put("google_search", JSONObject())))
      put(
        "generationConfig",
        JSONObject().apply {
          put("temperature", 0.3)
          put("maxOutputTokens", 450)
        },
      )
    }

    val request = Request.Builder()
      .url(PRIMARY_STREAM_URL)
      .addHeader("x-goog-api-key", apiKey)
      .addHeader("Accept", "text/event-stream")
      .addHeader("Content-Type", "application/json")
      .post(bodyJson.toString().toRequestBody(JSON_MEDIA))
      .build()

    val accumulated = StringBuilder()
    val sources = linkedSetOf<String>()

    httpClient.newCall(request).execute().use { response ->
      if (!response.isSuccessful) {
        error("Primary AI SSE HTTP ${response.code}")
      }
      val body = response.body ?: error("Empty SSE stream")
      BufferedReader(InputStreamReader(body.byteStream())).use { reader ->
        var line: String?
        while (reader.readLine().also { line = it } != null) {
          val chunk = parsePrimarySseLine(line ?: continue) ?: continue
          sources.addAll(chunk.groundingSources)
          if (chunk.text.isNotEmpty() && countWords(accumulated.toString()) < MAX_WORDS) {
            accumulated.append(chunk.text)
            val capped = enforceWordLimit(accumulated.toString(), MAX_WORDS)
            emit(AiStreamEvent.Delta(chunk.text, capped))
          }
        }
      }
    }

    val finalCapped = enforceWordLimit(accumulated.toString(), MAX_WORDS)
    if (finalCapped.isBlank()) error("Primary AI returned empty stream")
    emit(
      AiStreamEvent.Completed(
        finalText = finalCapped,
        provider = AiProvider.PRIMARY_CLOUD,
        isLiveSearchGrounded = true,
        groundingSources = sources.toList().take(3),
      ),
    )
  }

  private suspend fun streamFromSecondary(
    apiKey: String,
    systemPrompt: String,
    userQuestion: String,
    emit: suspend (AiStreamEvent) -> Unit,
  ) {
    emit(
      AiStreamEvent.Metadata(
        provider = AiProvider.SECONDARY_CLOUD,
        isLiveSearchGrounded = false,
        statusLabel = "Fallback Cloud AI · Live Search Offline",
      ),
    )

    val bodyJson = JSONObject().apply {
      put("model", SECONDARY_MODEL)
      put(
        "messages",
        JSONArray()
          .put(JSONObject().put("role", "system").put("content", systemPrompt))
          .put(JSONObject().put("role", "user").put("content", userQuestion)),
      )
      put("temperature", 0.3)
      put("max_tokens", 360)
      put("stream", true)
    }

    val request = Request.Builder()
      .url(SECONDARY_CHAT_URL)
      .addHeader("Authorization", "Bearer $apiKey")
      .addHeader("Accept", "text/event-stream")
      .addHeader("Content-Type", "application/json")
      .post(bodyJson.toString().toRequestBody(JSON_MEDIA))
      .build()

    val accumulated = StringBuilder()
    httpClient.newCall(request).execute().use { response ->
      if (!response.isSuccessful) {
        error("Fallback AI HTTP ${response.code}")
      }
      val body = response.body ?: error("Empty fallback SSE stream")
      BufferedReader(InputStreamReader(body.byteStream())).use { reader ->
        var line: String?
        while (reader.readLine().also { line = it } != null) {
          val delta = parseSecondarySseLine(line ?: continue) ?: continue
          if (countWords(accumulated.toString()) < MAX_WORDS) {
            accumulated.append(delta)
            val capped = enforceWordLimit(accumulated.toString(), MAX_WORDS)
            emit(AiStreamEvent.Delta(delta, capped))
          }
        }
      }
    }

    val finalCapped = enforceWordLimit(accumulated.toString(), MAX_WORDS)
    if (finalCapped.isBlank()) error("Fallback AI returned empty stream")
    emit(
      AiStreamEvent.Completed(
        finalText = finalCapped,
        provider = AiProvider.SECONDARY_CLOUD,
        isLiveSearchGrounded = false,
      ),
    )
  }

  private fun buildGroundedSystemPrompt(
    pageContext: String,
    today: LocalDate,
  ): String {
    return """
      You are an expert Indian HR, Payroll & Labour Law assistant.
      Current date: $today.
      Active handbook page context (Nov 2026 edition):
      $pageContext

      Rules:
      1. Ground your answer in the active page context and verify any post-November 2026 changes with live web search when available.
      2. Reflect current post-Nov-2026 Indian law: 4 Labour Codes in force since 21 Nov 2025; PF/EPS/EDLI ceiling ₹25,000 (from 17 Sep 2026); ESIC ceiling ₹21,000; Income-tax Act 2025 (Form 130, Form 138, Section 392); DPDP Rules Nov 2025 (core duties 13 May 2027).
      3. Be strictly concise: NEVER exceed 200 words. Use short bullet points or 2–3 crisp sentences.
    """.trimIndent()
  }
}
