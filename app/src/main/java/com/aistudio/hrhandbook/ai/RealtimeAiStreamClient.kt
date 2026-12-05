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

enum class DeepResearchMode(val label: String, val maxWords: Int) {
  CONCISE("Quick <=200w", 200),
  DEEP_RESEARCH("Deep Research", 520),
}

enum class QuizTopic(val label: String, val focusHint: String) {
  CORE_HR("Core HR & OB", "HR planning, OD, Groupthink, 9-box, motivation, performance, BHEL Core I-IX"),
  LABOUR_CODES("4 Labour Codes", "21 Nov 2025 4 Labour Codes, Industrial Relations, Wage Code, OSH, Social Security"),
  PAYROLL_TAX("Payroll & Tax 2025", "PF/EPS/EDLI 25k ceiling, ESIC 21k, Gratuity, Income-tax Act 2025 Form 130/138/Sec 392"),
  GK_GS("GK / GS & PSU", "2025-26 National Affairs, Maharatna PSUs BHEL/CONCOR/CWC, Polity, Economy & Science"),
  REASONING("Reasoning", "Syllogism, Venn Diagrams, Analogies, Coding-Decoding, Seating, Data Sufficiency"),
  QUANT_MATH("Math / Quant", "Percentages, Ratios, Profit-Loss, Time-Work, Averages, Data Interpretation (DI)"),
  ENGLISH("English", "Error spotting, Idioms, Reading Inference, Para-jumbles, Vocabulary, Active-Passive"),
}

enum class QuizTrendPattern(val label: String, val instruction: String) {
  PAST_PYQ("Past PYQ", "Model on actual past CONCOR MT (P&A), BHEL ET (HR), and CWC memory-based CBT questions."),
  PRESENT_2026("Present 2026", "Focus on Nov-Dec 2026 current statutory rules, new Labour Codes, and recent PSU CBT pattern."),
  FUTURE_TREND("Future Predicted", "Predict next-cycle 2027 analytical, assertion-reason, and scenario-based PSU CBT traps."),
  MIXED("Mixed Trend", "Blend Past PYQ traps, Present 2026 rules, and Future analytical scenario questions."),
}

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

data class AiGeneratedMcq(
  val id: String,
  val question: String,
  val options: List<String>,
  val correctIndex: Int,
  val explanation: String,
)

data class WeakAreaVideoSuggestion(
  val title: String,
  val channelOrFocus: String,
  val youtubeUrl: String,
  val whyHelpful: String,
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
      decodeEndpoint("aHR0cHM6Ly9nZW5lcmF0aXZlbGFuZ3VhZ2UuZ29vZ2xlYXBpcy5jb20vdjFiZXRhL21vZGVscy9nZW1pbmktMy41LWZsYXNoLWxpdGU6c3RyZWFtR2VuZXJhdGVDb250ZW50P2FsdD1zc2U=")
    }
    val PRIMARY_GENERATE_URL: String by lazy {
      decodeEndpoint("aHR0cHM6Ly9nZW5lcmF0aXZlbGFuZ3VhZ2UuZ29vZ2xlYXBpcy5jb20vdjFiZXRhL21vZGVscy9nZW1pbmktMy41LWZsYXNoLWxpdGU6Z2VuZXJhdGVDb250ZW50")
    }
    val PRIMARY_ALT_GENERATE_URL: String by lazy {
      decodeEndpoint("aHR0cHM6Ly9nZW5lcmF0aXZlbGFuZ3VhZ2UuZ29vZ2xlYXBpcy5jb20vdjFiZXRhL21vZGVscy9nZW1pbmktMy42LWZsYXNoOmdlbmVyYXRlQ29udGVudA==")
    }
    val PRIMARY_FLASH_GENERATE_URL: String by lazy {
      decodeEndpoint("aHR0cHM6Ly9nZW5lcmF0aXZlbGFuZ3VhZ2UuZ29vZ2xlYXBpcy5jb20vdjFiZXRhL21vZGVscy9nZW1pbmktMy41LWZsYXNoOmdlbmVyYXRlQ29udGVudA==")
    }
    val SECONDARY_CHAT_URL: String by lazy {
      decodeEndpoint("aHR0cHM6Ly9pbnRlZ3JhdGUuYXBpLm52aWRpYS5jb20vdjEvY2hhdC9jb21wbGV0aW9ucw==")
    }
    val SECONDARY_MODEL: String by lazy {
      decodeEndpoint("bnZpZGlhL25lbW90cm9uLTMuNS1saWdodG5pbmctMzBiLWEzYg==")
    }
    private val SECONDARY_MODELS: List<String> by lazy {
      listOf(
        SECONDARY_MODEL,
        decodeEndpoint("bnZpZGlhL25lbW90cm9uLTMuNS1ib2x0LWU0Yg=="),
        decodeEndpoint("bWlzdHJhbGFpL21pc3RyYWwtbGFyZ2UtNC0xdC1hNTJi"),
      )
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
            val part = parts.optJSONObject(i) ?: continue
            if (part.optBoolean("thought", false)) continue
            val partText = part.optString("text").orEmpty()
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
    researchMode: DeepResearchMode = DeepResearchMode.CONCISE,
  ): Flow<AiStreamEvent> = flow {
    val pageContext = HandbookTocAndSearchIndex.getPageContextForAi(activePageIndex)
    val systemPrompt = buildGroundedSystemPrompt(pageContext, today, researchMode)
    val maxWords = researchMode.maxWords

    var primaryError: String? = null
    var secondaryError: String? = null

    if (primaryApiKey.isNotBlank()) {
      val primaryResult = runCatching {
        streamFromPrimary(
          apiKey = primaryApiKey.trim(),
          systemPrompt = systemPrompt,
          userQuestion = question.trim(),
          maxWords = maxWords,
          emit = { event -> emit(event) },
        )
      }
      if (primaryResult.isSuccess) {
        return@flow
      }
      primaryError = primaryResult.exceptionOrNull()?.message ?: "Primary failed"
    }

    if (secondaryApiKey.isNotBlank()) {
      val secondaryResult = runCatching {
        streamFromSecondary(
          apiKey = secondaryApiKey.trim(),
          systemPrompt = systemPrompt,
          userQuestion = question.trim(),
          maxWords = maxWords,
          emit = { event -> emit(event) },
        )
      }
      if (secondaryResult.isSuccess) {
        return@flow
      }
      secondaryError = secondaryResult.exceptionOrNull()?.message ?: "Fallback failed"
    }

    val offlineReply = enforceWordLimit(
      "Offline page summary (as of $today): $pageContext",
      maxWords,
    )

    if (primaryError != null || secondaryError != null) {
      val errSummary = listOfNotNull(
        primaryError?.let { "Primary: $it" },
        secondaryError?.let { "Fallback: $it" },
      ).joinToString(" | ")
      emit(
        AiStreamEvent.Error(
          "Cloud AI failed ($errSummary). Showing offline page summary:\n\n$offlineReply",
        ),
      )
      return@flow
    }

    // Offline index fallback when no API keys are configured.
    emit(
      AiStreamEvent.Metadata(
        provider = AiProvider.OFFLINE,
        isLiveSearchGrounded = false,
        statusLabel = "Offline Handbook Index (Add API key in Live AI Vault)",
      ),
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
            put("maxOutputTokens", 2000)
          },
        )
      }

      val urls = listOf(PRIMARY_GENERATE_URL, PRIMARY_FLASH_GENERATE_URL, PRIMARY_ALT_GENERATE_URL)
      var lastErr: String? = null
      for (url in urls) {
        val request = Request.Builder()
          .url(url)
          .addHeader("x-goog-api-key", primaryApiKey.trim())
          .addHeader("Content-Type", "application/json")
          .post(bodyJson.toString().toRequestBody(JSON_MEDIA))
          .build()

        httpClient.newCall(request).execute().use { response ->
          val raw = response.body?.string().orEmpty()
          if (!response.isSuccessful) {
            lastErr = "Primary AI HTTP ${response.code}: ${raw.take(240)}"
            if (response.code in listOf(404, 410)) return@use
            error(lastErr!!)
          }
          val root = JSONObject(raw)
          val candidates = root.optJSONArray("candidates") ?: error("No AI response candidates")
          val parts = candidates.getJSONObject(0)
            .optJSONObject("content")
            ?.optJSONArray("parts")
            ?: error("Empty AI response")
          val sb = StringBuilder()
          for (i in 0 until parts.length()) {
            val part = parts.optJSONObject(i) ?: continue
            if (part.optBoolean("thought", false)) continue
            sb.append(part.optString("text").orEmpty())
          }
          return@runCatching sb.toString().trim().ifEmpty { error("Blank AI response text") }
        }
      }
      error(lastErr ?: "Primary AI request failed")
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

  suspend fun explainMcqWithAi(
    question: String,
    correctOption: String,
    chosenOption: String?,
    examTrackLabel: String,
    primaryApiKey: String,
    secondaryApiKey: String,
  ): Result<String> = withContext(Dispatchers.IO) {
    runCatching {
      val prompt = """
        Explain concisely (<=120 words) for $examTrackLabel (BHEL ET HR / CWC / CONCOR prep):
        Question: $question
        Correct Answer: $correctOption
        User's Choice: ${chosenOption ?: "Skipped"}
        Give: (1) Why the correct answer holds under current Nov 2026 Indian law/HR theory, (2) Common CBT trap to avoid.
        Formatting: Use plain text and Unicode symbols (², ×, ÷, ₹, (a/b)) ONLY. Do NOT use LaTeX ($...$, \frac) or nested markdown asterisks.
      """.trimIndent()
      when {
        primaryApiKey.isNotBlank() -> {
          generateGroundedContent(primaryApiKey, prompt, useSearchGrounding = false)
            .getOrElse {
              if (secondaryApiKey.isNotBlank()) {
                callSecondaryNonStreaming(secondaryApiKey.trim(), "Be concise (<=120 words).", prompt)
              } else {
                throw it
              }
            }
        }
        secondaryApiKey.isNotBlank() -> {
          callSecondaryNonStreaming(secondaryApiKey.trim(), "Be concise (<=120 words).", prompt)
        }
        else -> error("Add an API key in AI & Settings for AI Explain.")
      }
    }
  }

  /**
   * Verifies that a user-entered Fallback Cloud AI key is valid.
   */
  suspend fun verifySecondaryKey(apiKey: String): Result<String> = withContext(Dispatchers.IO) {
    runCatching {
      require(apiKey.isNotBlank()) { "Fallback AI key is blank" }
      callSecondaryNonStreaming(apiKey.trim(), "Reply briefly.", "Reply with OK.")
      "Fallback Cloud AI verified"
    }
  }

  /**
   * Generates up to 5 non-repeating exam-grade MCQs grounded in [activePageIndex] and [examTrackLabel].
   */
  suspend fun generateAiQuizMcqs(
    activePageIndex: Int,
    examTrackLabel: String,
    primaryApiKey: String,
    secondaryApiKey: String,
    excludeQuestions: Set<String> = emptySet(),
  ): Result<List<AiGeneratedMcq>> = withContext(Dispatchers.IO) {
    runCatching {
      val pageContext = HandbookTocAndSearchIndex.getPageContextForAi(activePageIndex)
      val avoidList = excludeQuestions.toList().takeLast(12).joinToString(" | ")
      val prompt = """
        Generate exactly 5 unique, high-yield PSU HR CBT MCQs for $examTrackLabel based on:
        $pageContext
        Do NOT repeat any of these questions: $avoidList
        Use post-Nov-2026 Indian law (4 Labour Codes in force 21 Nov 2025; PF ceiling ₹25,000; ESIC ₹21,000; Income-tax Act 2025 Form 130/138/Sec 392).
        Respond ONLY with a valid JSON array of 5 objects, each with keys:
        "question" (string), "options" (array of 4 strings), "correctIndex" (int 0..3), "explanation" (short string).
      """.trimIndent()

      val rawResponse = when {
        primaryApiKey.isNotBlank() -> {
          generateGroundedContent(primaryApiKey, prompt, useSearchGrounding = false)
            .getOrElse {
              if (secondaryApiKey.isNotBlank()) {
                callSecondaryNonStreaming(secondaryApiKey.trim(), "Return valid JSON array only.", prompt)
              } else {
                throw it
              }
            }
        }
        secondaryApiKey.isNotBlank() -> {
          callSecondaryNonStreaming(secondaryApiKey.trim(), "Return valid JSON array only.", prompt)
        }
        else -> error("No AI key configured")
      }

      val start = rawResponse.indexOf('[')
      val end = rawResponse.lastIndexOf(']')
      require(start >= 0 && end > start) { "AI did not return a JSON MCQ array" }
      val arr = JSONArray(rawResponse.substring(start, end + 1))
      val out = mutableListOf<AiGeneratedMcq>()
      for (i in 0 until arr.length()) {
        val o = arr.optJSONObject(i) ?: continue
        val q = o.optString("question").trim()
        val optsArr = o.optJSONArray("options") ?: continue
        val opts = (0 until optsArr.length()).map { optsArr.optString(it).trim() }.filter { it.isNotEmpty() }
        val correctIdx = o.optInt("correctIndex", 0).coerceIn(0, (opts.size - 1).coerceAtLeast(0))
        val exp = o.optString("explanation").trim()
        if (q.isNotBlank() && opts.size >= 4) {
          out.add(
            AiGeneratedMcq(
              id = "ai_${System.currentTimeMillis()}_$i",
              question = q,
              options = opts.take(4),
              correctIndex = correctIdx,
              explanation = exp.ifBlank { "Grounded on p.${activePageIndex + 1}." },
            ),
          )
        }
      }
      require(out.isNotEmpty()) { "Parsed 0 valid AI MCQs" }
      out
    }
  }

  /**
   * Generates [questionCount] non-repeating MCQs for any [QuizTopic] (HR, GK/GS, Reasoning, Math, English)
   * following [QuizTrendPattern] (Past PYQ, Present 2026, Future Predicted, or Mixed).
   */
  suspend fun generateTopicTrendQuiz(
    topic: QuizTopic,
    trendPattern: QuizTrendPattern,
    examTrackLabel: String,
    questionCount: Int,
    primaryApiKey: String,
    secondaryApiKey: String,
    excludeQuestions: Set<String> = emptySet(),
  ): Result<List<AiGeneratedMcq>> = withContext(Dispatchers.IO) {
    runCatching {
      val safeCount = questionCount.coerceIn(3, 10)
      val avoidList = excludeQuestions.toList().takeLast(15).joinToString(" | ")
      val prompt = """
        Generate exactly $safeCount unique, non-repeating CBT MCQs for $examTrackLabel.
        Topic: ${topic.label} (${topic.focusHint})
        Trend Pattern: ${trendPattern.label} — ${trendPattern.instruction}
        Do NOT repeat any of these questions: $avoidList
        For Indian HR/Law use Nov 2026 current law (4 Labour Codes in force 21 Nov 2025; PF ceiling ₹25,000; ESIC ₹21,000; Income-tax Act 2025 Form 130/138/Sec 392).
        Respond ONLY with a valid JSON array of $safeCount objects, each with keys:
        "question" (string), "options" (array of 4 strings), "correctIndex" (int 0..3), "explanation" (concise string with rule/shortcut).
      """.trimIndent()

      val rawResponse = when {
        primaryApiKey.isNotBlank() -> {
          generateGroundedContent(primaryApiKey, prompt, useSearchGrounding = false)
            .getOrElse {
              if (secondaryApiKey.isNotBlank()) {
                callSecondaryNonStreaming(secondaryApiKey.trim(), "Return valid JSON array only.", prompt)
              } else {
                throw it
              }
            }
        }
        secondaryApiKey.isNotBlank() -> {
          callSecondaryNonStreaming(secondaryApiKey.trim(), "Return valid JSON array only.", prompt)
        }
        else -> error("No AI key configured")
      }

      val start = rawResponse.indexOf('[')
      val end = rawResponse.lastIndexOf(']')
      require(start >= 0 && end > start) { "AI did not return a JSON MCQ array" }
      val arr = JSONArray(rawResponse.substring(start, end + 1))
      val out = mutableListOf<AiGeneratedMcq>()
      for (i in 0 until arr.length()) {
        val o = arr.optJSONObject(i) ?: continue
        val q = o.optString("question").trim()
        val optsArr = o.optJSONArray("options") ?: continue
        val opts = (0 until optsArr.length()).map { optsArr.optString(it).trim() }.filter { it.isNotEmpty() }
        val correctIdx = o.optInt("correctIndex", 0).coerceIn(0, (opts.size - 1).coerceAtLeast(0))
        val exp = o.optString("explanation").trim()
        if (q.isNotBlank() && opts.size >= 4) {
          out.add(
            AiGeneratedMcq(
              id = "ai_${topic.name}_${System.currentTimeMillis()}_$i",
              question = q,
              options = opts.take(4),
              correctIndex = correctIdx,
              explanation = exp.ifBlank { "${topic.label} (${trendPattern.label})." },
            ),
          )
        }
      }
      require(out.isNotEmpty()) { "Parsed 0 valid AI MCQs" }
      out
    }
  }

  /**
   * Uses the saved Primary (live search grounded) or Fallback AI key to suggest targeted
   * YouTube study videos for a user's weak area, with safe curated search-URL fallback offline.
   */
  suspend fun suggestWeakAreaVideos(
    weakArea: String,
    examTrackLabel: String,
    primaryApiKey: String,
    secondaryApiKey: String,
  ): Result<List<WeakAreaVideoSuggestion>> = withContext(Dispatchers.IO) {
    runCatching {
      val prompt = """
        Suggest 4 focused YouTube study videos / playlists for Indian PSU HR exam prep ($examTrackLabel) on weak topic: "$weakArea".
        If live web search is available, include real youtube.com/watch or youtube.com/results?search_query=... URLs.
        Respond ONLY with a valid JSON array of 4 objects with keys:
        "title" (string), "channelOrFocus" (string), "youtubeUrl" (valid https://www.youtube.com/... URL), "whyHelpful" (1 short sentence).
      """.trimIndent()

      val rawResponse = when {
        primaryApiKey.isNotBlank() -> {
          generateGroundedContent(primaryApiKey, prompt, useSearchGrounding = true)
            .getOrElse {
              generateGroundedContent(primaryApiKey, prompt, useSearchGrounding = false)
                .getOrElse {
                  if (secondaryApiKey.isNotBlank()) {
                    callSecondaryNonStreaming(secondaryApiKey.trim(), "Return valid JSON array only.", prompt)
                  } else {
                    throw it
                  }
                }
            }
        }
        secondaryApiKey.isNotBlank() -> {
          callSecondaryNonStreaming(secondaryApiKey.trim(), "Return valid JSON array only.", prompt)
        }
        else -> error("No AI key configured")
      }

      val start = rawResponse.indexOf('[')
      val end = rawResponse.lastIndexOf(']')
      require(start >= 0 && end > start) { "AI did not return a JSON video array" }
      val arr = JSONArray(rawResponse.substring(start, end + 1))
      val out = mutableListOf<WeakAreaVideoSuggestion>()
      for (i in 0 until arr.length()) {
        val o = arr.optJSONObject(i) ?: continue
        val title = o.optString("title").trim()
        val channel = o.optString("channelOrFocus").trim().ifBlank { "YouTube Study" }
        val url = o.optString("youtubeUrl").trim().let { rawUrl ->
          if (rawUrl.startsWith("https://") && rawUrl.contains("youtube.com", ignoreCase = true)) {
            rawUrl
          } else {
            val q = java.net.URLEncoder.encode("$weakArea $examTrackLabel PSU HR", "UTF-8")
            "https://www.youtube.com/results?search_query=$q"
          }
        }
        val why = o.optString("whyHelpful").trim().ifBlank { "Targeted practice for $weakArea." }
        if (title.isNotBlank()) {
          out.add(WeakAreaVideoSuggestion(title, channel, url, why))
        }
      }
      require(out.isNotEmpty()) { "No video suggestions parsed" }
      out
    }
  }

  private suspend fun streamFromPrimary(
    apiKey: String,
    systemPrompt: String,
    userQuestion: String,
    maxWords: Int,
    emit: suspend (AiStreamEvent) -> Unit,
  ) {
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
          put("maxOutputTokens", if (maxWords > 250) 1800 else 900)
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
    var emittedMetadata = false

    val sseResult = runCatching {
      httpClient.newCall(request).execute().use { response ->
        val body = response.body
        if (!response.isSuccessful) {
          val errBody = body?.string().orEmpty().take(160)
          error("HTTP ${response.code}${if (errBody.isNotBlank()) " ($errBody)" else ""}")
        }
        requireNotNull(body) { "Empty SSE stream" }
        emit(
          AiStreamEvent.Metadata(
            provider = AiProvider.PRIMARY_CLOUD,
            isLiveSearchGrounded = true,
            statusLabel = "Primary Cloud AI · Live Web Search",
          ),
        )
        emittedMetadata = true
        BufferedReader(InputStreamReader(body.byteStream())).use { reader ->
          var line: String?
          while (reader.readLine().also { line = it } != null) {
            val chunk = parsePrimarySseLine(line ?: continue) ?: continue
            sources.addAll(chunk.groundingSources)
            if (chunk.text.isNotEmpty() && countWords(accumulated.toString()) < maxWords) {
              accumulated.append(chunk.text)
              val capped = enforceWordLimit(accumulated.toString(), maxWords)
              emit(AiStreamEvent.Delta(chunk.text, capped))
            }
          }
        }
      }
      enforceWordLimit(accumulated.toString(), maxWords).also {
        if (it.isBlank()) error("Empty SSE output")
      }
    }

    val finalText = sseResult.getOrElse {
      // Fallback to non-streaming generateContent (first with live search, then without search tool)
      val combinedPrompt = "$systemPrompt\n\nUser Question: $userQuestion"
      val nonStreamWithSearch = generateGroundedContent(apiKey, combinedPrompt, useSearchGrounding = true)
      val grounded = nonStreamWithSearch.isSuccess
      val text = nonStreamWithSearch.getOrElse {
        generateGroundedContent(apiKey, combinedPrompt, useSearchGrounding = false).getOrThrow()
      }
      val capped = enforceWordLimit(text, maxWords)
      if (!emittedMetadata) {
        emit(
          AiStreamEvent.Metadata(
            provider = AiProvider.PRIMARY_CLOUD,
            isLiveSearchGrounded = grounded,
            statusLabel = if (grounded) "Primary Cloud AI · Live Web Search" else "Primary Cloud AI",
          ),
        )
      }
      emit(AiStreamEvent.Delta(capped, capped))
      capped
    }

    emit(
      AiStreamEvent.Completed(
        finalText = finalText,
        provider = AiProvider.PRIMARY_CLOUD,
        isLiveSearchGrounded = sseResult.isSuccess,
        groundingSources = sources.toList().take(3),
      ),
    )
  }

  private suspend fun streamFromSecondary(
    apiKey: String,
    systemPrompt: String,
    userQuestion: String,
    maxWords: Int,
    emit: suspend (AiStreamEvent) -> Unit,
  ) {
    val bodyJson = JSONObject().apply {
      put("model", SECONDARY_MODEL)
      put(
        "messages",
        JSONArray()
          .put(JSONObject().put("role", "system").put("content", systemPrompt))
          .put(JSONObject().put("role", "user").put("content", userQuestion)),
      )
      put("temperature", 0.3)
      put("max_tokens", if (maxWords > 250) 1400 else 550)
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
    var emittedMetadata = false
    val sseResult = runCatching {
      httpClient.newCall(request).execute().use { response ->
        val body = response.body
        if (!response.isSuccessful) {
          val errBody = body?.string().orEmpty().take(160)
          error("HTTP ${response.code}${if (errBody.isNotBlank()) " ($errBody)" else ""}")
        }
        requireNotNull(body) { "Empty fallback SSE stream" }
        emit(
          AiStreamEvent.Metadata(
            provider = AiProvider.SECONDARY_CLOUD,
            isLiveSearchGrounded = false,
            statusLabel = "Fallback Cloud AI · Live Search Offline",
          ),
        )
        emittedMetadata = true
        BufferedReader(InputStreamReader(body.byteStream())).use { reader ->
          var line: String?
          while (reader.readLine().also { line = it } != null) {
            val delta = parseSecondarySseLine(line ?: continue) ?: continue
            if (countWords(accumulated.toString()) < maxWords) {
              accumulated.append(delta)
              val capped = enforceWordLimit(accumulated.toString(), maxWords)
              emit(AiStreamEvent.Delta(delta, capped))
            }
          }
        }
      }
      enforceWordLimit(accumulated.toString(), maxWords).also {
        if (it.isBlank()) error("Empty fallback SSE output")
      }
    }

    val finalText = sseResult.getOrElse {
      val nonStream = callSecondaryNonStreaming(apiKey, systemPrompt, userQuestion)
      val capped = enforceWordLimit(nonStream, maxWords)
      if (!emittedMetadata) {
        emit(
          AiStreamEvent.Metadata(
            provider = AiProvider.SECONDARY_CLOUD,
            isLiveSearchGrounded = false,
            statusLabel = "Fallback Cloud AI · Live Search Offline",
          ),
        )
      }
      emit(AiStreamEvent.Delta(capped, capped))
      capped
    }

    emit(
      AiStreamEvent.Completed(
        finalText = finalText,
        provider = AiProvider.SECONDARY_CLOUD,
        isLiveSearchGrounded = false,
      ),
    )
  }

  private fun callSecondaryNonStreaming(
    apiKey: String,
    systemPrompt: String,
    userQuestion: String,
  ): String {
    var lastError = "Fallback AI failed"
    for (modelId in SECONDARY_MODELS) {
      val bodyJson = JSONObject().apply {
        put("model", modelId)
        put(
          "messages",
          JSONArray()
            .put(JSONObject().put("role", "system").put("content", systemPrompt))
            .put(JSONObject().put("role", "user").put("content", userQuestion)),
        )
        put("temperature", 0.3)
        put("max_tokens", 1400)
        put("stream", false)
      }
      val request = Request.Builder()
        .url(SECONDARY_CHAT_URL)
        .addHeader("Authorization", "Bearer $apiKey")
        .addHeader("Content-Type", "application/json")
        .post(bodyJson.toString().toRequestBody(JSON_MEDIA))
        .build()
      httpClient.newCall(request).execute().use { response ->
        val raw = response.body?.string().orEmpty()
        if (!response.isSuccessful) {
          lastError = "HTTP ${response.code} (${raw.take(160)})"
          if (response.code in listOf(404, 410)) return@use
          error(lastError)
        }
        val root = JSONObject(raw)
        val choices = root.optJSONArray("choices") ?: error("No choices in fallback response")
        val msg = choices.getJSONObject(0).optJSONObject("message") ?: error("Missing message")
        return msg.optString("content").trim().ifEmpty { error("Empty fallback message") }
      }
    }
    error(lastError)
  }

  private fun buildGroundedSystemPrompt(
    pageContext: String,
    today: LocalDate,
    researchMode: DeepResearchMode = DeepResearchMode.CONCISE,
  ): String {
    val depthRule = if (researchMode == DeepResearchMode.DEEP_RESEARCH) {
      "3. DEEP RESEARCH MODE (<=520 words): Structure with (a) Core Statutory Rule & Nov 2026 Update, (b) BHEL ET (HR) & CWC/CONCOR Exam Trap, (c) Practical Formula/Comparison, (d) Verified Sources."
    } else {
      "3. Be strictly concise: NEVER exceed 200 words. Use short bullet points or 2–3 crisp sentences."
    }
    return """
      You are an expert Indian HR, Payroll & Labour Law assistant for BHEL ET (HR), CWC PG-Level HR, and CONCOR MT (P&A) prep.
      Current date: $today.
      Active handbook page context (Nov 2026 edition):
      $pageContext

      Rules:
      1. Ground your answer in the active page context and verify any post-November 2026 changes with live web search when available.
      2. Reflect current post-Nov-2026 Indian law: 4 Labour Codes in force since 21 Nov 2025; PF/EPS/EDLI ceiling ₹25,000 (from 17 Sep 2026); ESIC ceiling ₹21,000; Income-tax Act 2025 (Form 130, Form 138, Section 392); DPDP Rules Nov 2025 (core duties 13 May 2027).
      3. Formatting: Use clean plain text and Unicode math (², ×, ÷, ₹, (a/b)). NEVER output LaTeX ($...$, \frac) or nested bullet asterisks (* **).
      $depthRule
    """.trimIndent()
  }
}
