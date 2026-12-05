package com.aistudio.hrhandbook

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.aistudio.hrhandbook.ai.AiProvider
import com.aistudio.hrhandbook.ai.AiStreamEvent
import com.aistudio.hrhandbook.ai.QuizTopic
import com.aistudio.hrhandbook.ai.QuizTrendPattern
import com.aistudio.hrhandbook.ai.RealtimeAiStreamClient
import com.aistudio.hrhandbook.data.BhelCompleteSyllabusCatalog
import com.aistudio.hrhandbook.data.ChatSavedMessage
import com.aistudio.hrhandbook.data.ChatSessionRecord
import com.aistudio.hrhandbook.data.ConcorPastPaperCatalog
import com.aistudio.hrhandbook.data.EncryptedKeyStore
import com.aistudio.hrhandbook.data.HandbookQuizAndFlashcards
import com.aistudio.hrhandbook.data.HandbookTocAndSearchIndex
import com.aistudio.hrhandbook.data.NegativeMarkingMode
import com.aistudio.hrhandbook.data.NonHrStudyCatalog
import com.aistudio.hrhandbook.data.ReaderThemeMode
import com.aistudio.hrhandbook.data.ReadingStateStore
import com.aistudio.hrhandbook.data.ScrollMode
import com.aistudio.hrhandbook.intel.DailyPsuIntelPrompt
import com.aistudio.hrhandbook.intel.GitHubReleaseUpdater
import com.aistudio.hrhandbook.pdf.PdfRendererEngine
import com.aistudio.hrhandbook.ui.ReaderThemeFilters
import com.aistudio.hrhandbook.ui.formatAiCleanText
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.File
import java.time.LocalDate

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class HandbookReaderTests {

  @Test
  fun tocSectionsMapToValidPagesAndAll30PagesIndexed() {
    val sections = HandbookTocAndSearchIndex.sections
    assertEquals(16, sections.size)
    assertEquals((1..16).toList(), sections.map { it.sectionNumber })

    sections.forEach { sec ->
      assertTrue("Section ${sec.sectionNumber} startPage invalid", sec.startPage in 1..30)
      assertTrue("Section ${sec.sectionNumber} endPage invalid", sec.endPage in 1..30)
      assertTrue("Section ${sec.sectionNumber} range inverted", sec.startPage <= sec.endPage)
      assertEquals(sec.startPage - 1, sec.startPageIndex)
      assertEquals(sec.endPage - 1, sec.endPageIndex)
    }

    val pages = HandbookTocAndSearchIndex.pages
    assertEquals(30, pages.size)
    assertEquals((1..30).toList(), pages.map { it.pageNumber })
    pages.forEach { entry ->
      assertTrue("Page ${entry.pageNumber} summary blank", entry.summaryText.isNotBlank())
      assertTrue("Page ${entry.pageNumber} keywords empty", entry.keywords.isNotEmpty())
    }

    assertNull(HandbookTocAndSearchIndex.sectionForPage(1))
    assertEquals(1, HandbookTocAndSearchIndex.sectionForPage(2)?.sectionNumber)
    assertEquals(16, HandbookTocAndSearchIndex.sectionForPage(29)?.sectionNumber)
    assertTrue(HandbookTocAndSearchIndex.sectionPillLabel(0).contains("Roadmap"))

    val requiredQueries = listOf("Form 130", "₹25,000", "Accommodating", "S.O. 5109(E)", "₹60,765")
    requiredQueries.forEach { query ->
      val hits = HandbookTocAndSearchIndex.search(query)
      assertTrue("Expected offline search hits for '$query'", hits.isNotEmpty())
    }
  }

  @Test
  fun quizAndFlashcardsAreMappedAndScoredAccurately() {
    val flashcards = HandbookQuizAndFlashcards.flashcards
    val mcqs = HandbookQuizAndFlashcards.mcqs
    assertEquals(16, flashcards.size)
    assertEquals(16, mcqs.size)

    flashcards.forEach { card ->
      assertTrue(card.sectionNumber in 1..16)
      assertTrue(card.pageNumber in 1..30)
      assertTrue(card.front.isNotBlank() && card.back.isNotBlank())
    }
    mcqs.forEach { q ->
      assertTrue(q.sectionNumber in 1..16)
      assertTrue(q.pageNumber in 1..30)
      assertTrue(q.correctIndex in q.options.indices)
    }

    val sample = mcqs.take(4)
    val answers = mapOf(
      sample[0].id to sample[0].correctIndex,
      sample[1].id to sample[1].correctIndex,
      sample[2].id to (sample[2].correctIndex + 1) % sample[2].options.size,
    )
    val quarterNeg = HandbookQuizAndFlashcards.scoreQuiz(sample, answers, NegativeMarkingMode.PSU_QUARTER)
    assertEquals(3, quarterNeg.attempted)
    assertEquals(2, quarterNeg.correct)
    assertEquals(1, quarterNeg.wrong)
    assertEquals(1.75, quarterNeg.netScore, 0.001)
    assertEquals(66, quarterNeg.accuracyPercent)

    val zeroNeg = HandbookQuizAndFlashcards.scoreQuiz(sample, answers, NegativeMarkingMode.ZERO_NEGATIVE)
    assertEquals(2.0, zeroNeg.netScore, 0.001)
  }

  @Test
  fun realtimeAiSseParsingAnd200WordCapWork() = runTest {
    val primaryLine =
      """data: {"candidates":[{"content":{"parts":[{"text":"PF ceiling is ₹25,000."}]},"groundingMetadata":{"groundingChunks":[{"web":{"title":"EPFO Notification","uri":"https://epfindia.gov.in"}}]}}]}"""
    val parsedPrimary = RealtimeAiStreamClient.parsePrimarySseLine(primaryLine)
    assertNotNull(parsedPrimary)
    assertEquals("PF ceiling is ₹25,000.", parsedPrimary?.text)
    assertEquals(listOf("EPFO Notification - https://epfindia.gov.in"), parsedPrimary?.groundingSources)
    assertNull(RealtimeAiStreamClient.parsePrimarySseLine("data: [DONE]"))
    assertNull(RealtimeAiStreamClient.parsePrimarySseLine("event: ping"))

    val secondaryLine = """data: {"choices":[{"delta":{"content":"Section 392 covers salary TDS."}}]}"""
    assertEquals("Section 392 covers salary TDS.", RealtimeAiStreamClient.parseSecondarySseLine(secondaryLine))
    assertNull(RealtimeAiStreamClient.parseSecondarySseLine("data: [DONE]"))

    val longText = (1..260).joinToString(" ") { "word$it" }
    val capped = RealtimeAiStreamClient.enforceWordLimit(longText, RealtimeAiStreamClient.MAX_WORDS)
    assertEquals(200, RealtimeAiStreamClient.countWords(capped))
    assertTrue(capped.endsWith("…"))

    val shortText = "Short grounded answer."
    assertEquals(shortText, RealtimeAiStreamClient.enforceWordLimit(shortText))

    val client = RealtimeAiStreamClient()
    val events = client.streamGroundedAnswer(
      question = "What is the PF ceiling?",
      activePageIndex = 12,
      primaryApiKey = "",
      secondaryApiKey = "",
      today = LocalDate.of(2026, 12, 2),
    ).toList()

    val meta = events.filterIsInstance<AiStreamEvent.Metadata>().first()
    assertEquals(AiProvider.OFFLINE, meta.provider)
    assertFalse(meta.isLiveSearchGrounded)
    val completed = events.filterIsInstance<AiStreamEvent.Completed>().first()
    assertTrue(RealtimeAiStreamClient.countWords(completed.finalText) <= 200)
  }

  @Test
  fun dailyPsuIntelCountdownsAndPromptParsingWork() {
    val today = LocalDate.of(2026, 12, 2)
    val countdowns = DailyPsuIntelPrompt.computeTargetCountdowns(today)
    assertEquals(5, countdowns.size)

    val exim = countdowns[0]
    assertEquals(LocalDate.of(2026, 12, 11), exim.targetDate)
    assertEquals(9L, exim.daysRemaining)
    assertTrue(exim.statusLabel.contains("D-9"))

    val bhel1 = countdowns[1]
    assertEquals(LocalDate.of(2026, 12, 28), bhel1.targetDate)
    assertEquals(26L, bhel1.daysRemaining)

    val bhel2 = countdowns[2]
    assertEquals(LocalDate.of(2027, 1, 27), bhel2.targetDate)
    assertEquals(56L, bhel2.daysRemaining)

    val prompt = DailyPsuIntelPrompt.buildLiveScanPrompt(today)
    assertTrue(prompt.contains(DailyPsuIntelPrompt.NO_OPENINGS_OPENING_LINE))
    assertTrue(prompt.contains("UGC NET Dec 2025"))
    assertTrue(prompt.contains("UGC NET June 2026"))

    val rawResponse = """
      ${DailyPsuIntelPrompt.NO_OPENINGS_OPENING_LINE}

      ## ${DailyPsuIntelPrompt.SECTION_1_HEADER}
      Checked CPSE portals; excluded 1 apprentice notice.

      ## ${DailyPsuIntelPrompt.SECTION_2_HEADER}
      Exim Bank MT HR: D-9. BHEL ET&ST HR: D-26 / D-56.

      ## ${DailyPsuIntelPrompt.SECTION_3_HEADER}
      Form 130 replaces Form 16 under Income-tax Act 2025.
    """.trimIndent()

    val briefing = DailyPsuIntelPrompt.parseBriefingFromResponse(
      rawText = rawResponse,
      isLiveGrounded = true,
      today = today,
    )
    assertEquals(DailyPsuIntelPrompt.NO_OPENINGS_OPENING_LINE, briefing.openingLine)
    assertEquals(0, briefing.newOpeningsCount)
    assertTrue(briefing.scanAndExclusions.contains("apprentice"))
    assertTrue(briefing.targetTracker.contains("Exim Bank"))
    assertTrue(briefing.conceptCheckpoint.contains("Form 130"))
  }

  @Test
  fun githubReleaseUpdaterParsesLatestApkRelease() {
    assertEquals("Y900K", GitHubReleaseUpdater.REPO_OWNER)
    assertEquals("pss2", GitHubReleaseUpdater.REPO_NAME)
    assertEquals("latest-apk", GitHubReleaseUpdater.RELEASE_TAG)

    val sampleJson = """
      {
        "tag_name": "latest-apk",
        "name": "HR Handbook 2026 v1.0.5",
        "published_at": "2026-12-04T08:00:00Z",
        "body": "Build 1.0.5 release",
        "assets": [
          {
            "name": "HR-Handbook-2026-Universal.apk",
            "browser_download_url": "https://github.com/Y900K/pss2/releases/download/latest-apk/HR-Handbook-2026-Universal.apk",
            "size": 12345678
          }
        ]
      }
    """.trimIndent()

    val info = GitHubReleaseUpdater.parseReleaseJson(sampleJson, currentVersionName = "1.0")
    assertEquals("latest-apk", info.tagName)
    assertEquals("HR-Handbook-2026-Universal.apk", info.apkName)
    assertEquals(12345678L, info.apkSizeBytes)
    assertTrue(info.isNewerAvailable)

    val sameVersion = GitHubReleaseUpdater.parseReleaseJson(sampleJson, currentVersionName = "1.0.5")
    assertFalse(sameVersion.isNewerAvailable)
  }

  @Test
  fun colorMatrixFiltersGenerateValidMatricesForAllThemes() {
    ReaderThemeMode.entries.forEach { mode ->
      val values = ReaderThemeFilters.buildColorMatrixValues(mode)
      assertEquals(20, values.size)
      assertNotNull(ReaderThemeFilters.colorFilterFor(mode))
      assertNotNull(ReaderThemeFilters.paletteFor(mode))
    }

    val paper = ReaderThemeFilters.buildColorMatrixValues(ReaderThemeMode.PAPER)
    assertEquals(1f, paper[0], 0.001f)
    assertEquals(1f, paper[6], 0.001f)
    assertEquals(1f, paper[12], 0.001f)

    val amoled = ReaderThemeFilters.buildColorMatrixValues(ReaderThemeMode.AMOLED_BLACK)
    assertTrue(amoled[0] < 0f)
    assertTrue(amoled[4] > 0f)
  }

  @Test
  fun encryptedKeyStoreAndReadingStateStorePersistState() = runTest {
    val keyStore = EncryptedKeyStore()
    val secret = "test-api-key-2026-xyz"
    val encrypted = keyStore.encrypt(secret)
    assertTrue(encrypted.isNotBlank())
    assertNotEquals(secret, encrypted)
    assertEquals(secret, keyStore.decrypt(encrypted))
    assertEquals("", keyStore.encrypt("   "))
    assertEquals("", keyStore.decrypt(""))

    val context = ApplicationProvider.getApplicationContext<Context>()
    val store = ReadingStateStore(context)
    store.setLastPage(14)
    store.markPageRead(14)
    store.setLaunchStraightToPdf(true)
    assertTrue(store.state.first().launchStraightToPdf)
    store.setLaunchStraightToPdf(false)
    store.toggleBookmark(14)
    store.setPageNote(14, "Check ₹25,000 PF ceiling")
    store.setThemeMode(ReaderThemeMode.AMOLED_BLACK)
    store.setWarmDimmer(0.25f)
    store.setSafeGutterDp(20)
    store.setScrollMode(ScrollMode.SINGLE_PAGE)
    store.recordQuizResult(correctCount = 8, answeredCount = 10, today = LocalDate.of(2026, 12, 4))
    store.setSelectedExamTrack(com.aistudio.hrhandbook.data.ExamTrack.CWC)
    store.recordMockAttempt(
      label = "CWC Mock 1",
      examCode = com.aistudio.hrhandbook.data.ExamTrack.CWC.name,
      score = 154.5f,
      maxScore = 200f,
      accuracyPct = 82,
      negativeLoss = 4.5f,
      correctCount = 159,
      answeredCount = 177,
      today = LocalDate.of(2026, 12, 4),
    )
    store.savePrimaryAiApiKey("primary-test-key")
    store.saveSecondaryAiApiKey("secondary-test-key")

    val state = store.state.first()
    assertEquals(14, state.lastPage)
    assertTrue(14 in state.readPages)
    assertTrue(14 in state.bookmarks)
    assertEquals("Check ₹25,000 PF ceiling", state.pageNotes[14])
    assertEquals(ReaderThemeMode.AMOLED_BLACK, state.themeMode)
    assertEquals(0.25f, state.warmDimmer, 0.001f)
    assertEquals(20, state.safeGutterDp)
    assertEquals(ScrollMode.SINGLE_PAGE, state.scrollMode)
    assertEquals(com.aistudio.hrhandbook.data.ExamTrack.CWC, state.selectedExamTrack)
    assertEquals(1, state.mockHistory.size)
    assertEquals("CWC Mock 1", state.mockHistory.first().label)
    assertTrue(state.hasCustomPrimaryAiKey)
    assertTrue(state.hasCustomSecondaryAiKey)
    assertEquals("primary-test-key", store.getPrimaryAiApiKey())
    assertEquals("secondary-test-key", store.getSecondaryAiApiKey())
  }

  @Test
  fun bhelCompleteSyllabusCatalogCovers10ModulesAnd120QGeneralSection() {
    val modules = BhelCompleteSyllabusCatalog.coreModules
    assertEquals(10, modules.size)
    assertEquals(
      listOf(
        "Topic-I",
        "Topic-II",
        "Topic-III",
        "Topic-IV",
        "Topic-V",
        "Topic-VI",
        "Topic-VII",
        "Topic-VIII-A",
        "Topic-VIII-B",
        "Topic-IX",
      ),
      modules.map { it.topicCode },
    )

    modules.forEach { mod ->
      assertTrue("${mod.topicCode} relatedPdfPage invalid", mod.relatedPdfPage in 1..30)
      assertTrue("${mod.topicCode} subtopics empty", mod.subtopics.isNotEmpty())
      assertTrue("${mod.topicCode} keyFacts empty", mod.keyFacts.isNotEmpty())
      assertTrue("${mod.topicCode} visual3D nodes empty", mod.visual3D.nodes.isNotEmpty())
      assertTrue("${mod.topicCode} comparisonTable empty", mod.comparisonTable.rows.isNotEmpty())
      assertTrue("${mod.topicCode} mcqs empty", mod.mcqs.isNotEmpty())
      mod.mcqs.forEach { q ->
        assertTrue(q.correctIndex in q.options.indices)
      }
    }

    val topic4 = modules.first { it.topicCode == "Topic-IV" }
    val topic4Text = (topic4.subtopics + topic4.keyFacts).joinToString(" ")
    assertTrue(topic4Text.contains("Fatigue", ignoreCase = true))
    assertTrue(topic4Text.contains("Monotony", ignoreCase = true))

    val topic7 = modules.first { it.topicCode == "Topic-VII" }
    val topic7Text = (topic7.subtopics + topic7.keyFacts + topic7.comparisonTable.rows.flatten()).joinToString(" ")
    assertTrue(topic7Text.contains("25,000") || topic7Text.contains("25k"))
    assertTrue(topic7Text.contains("2025"))

    assertEquals(120, BhelCompleteSyllabusCatalog.CORE_HR_QUESTION_COUNT)
    assertEquals(120, BhelCompleteSyllabusCatalog.GENERAL_SECTION_QUESTION_COUNT)
    assertEquals(240, BhelCompleteSyllabusCatalog.TOTAL_EXAM_QUESTIONS)
    assertEquals(120, BhelCompleteSyllabusCatalog.totalGeneralQuestions())
    assertEquals(listOf(50, 20, 50), BhelCompleteSyllabusCatalog.generalSectionTracks.map { it.totalQuestions })
  }

  @Test
  fun zeroOutdatedContentAndZeroBrandDisclosureAudit() {
    // 1. Check in-memory Handbook index and Quiz/Flashcards for outdated figures
    val allTexts = buildList {
      HandbookTocAndSearchIndex.sections.forEach {
        add(it.title)
        add(it.subtitle)
      }
      HandbookTocAndSearchIndex.pages.forEach {
        add(it.summaryText)
        addAll(it.keywords)
      }
      HandbookQuizAndFlashcards.flashcards.forEach {
        add(it.front)
        add(it.back)
      }
      HandbookQuizAndFlashcards.mcqs.forEach {
        add(it.question)
        add(it.explanation)
      }
      BhelCompleteSyllabusCatalog.coreModules.forEach { mod ->
        add(mod.title)
        add(mod.subtitle)
        addAll(mod.subtopics)
        addAll(mod.keyFacts)
        addAll(mod.comparisonTable.rows.flatten())
        mod.mcqs.forEach { q ->
          add(q.question)
          add(q.explanation)
        }
      }
    }

    allTexts.forEach { text ->
      assertFalse("Outdated 'upcoming Labour Code' in: $text", text.contains("upcoming Labour Code", ignoreCase = true))
      assertFalse("Outdated '₹15,000' ceiling in: $text", text.contains("₹15,000"))
      if (text.contains("Form 16")) {
        assertTrue(
          "Form 16 may only appear when explaining replacement by Form 130: $text",
          text.contains("replaces Form 16", ignoreCase = true) ||
            text.contains("replaced Form 16", ignoreCase = true),
        )
      }
    }

    // 2. Check VisualConceptSheet.kt and HandbookTocAndSearchIndex.kt on disk if present
    val candidateRoots = listOf(File("."), File("..")).map { it.canonicalFile }
    val repoRoot = candidateRoots.firstOrNull { File(it, "app/src/main/java").isDirectory }
    if (repoRoot != null) {
      val visualSheet = File(repoRoot, "app/src/main/java/com/aistudio/hrhandbook/ui/VisualConceptSheet.kt")
      val tocIndex = File(repoRoot, "app/src/main/java/com/aistudio/hrhandbook/data/HandbookTocAndSearchIndex.kt")
      listOf(visualSheet, tocIndex).forEach { file ->
        assertTrue("Missing ${file.path}", file.exists())
        val content = file.readText()
        assertFalse("Outdated 'upcoming Labour Code' in ${file.name}", content.contains("upcoming Labour Code", ignoreCase = true))
        assertFalse("Outdated '₹15,000' in ${file.name}", content.contains("₹15,000"))
        assertFalse("Outdated SMART 'Reliable' in ${file.name}", content.contains("\"Reliable\""))
      }

      // 3. Brand/device/provider disclosure audit across all non-binary project files
      val forbiddenPattern = String(
        java.util.Base64.getDecoder().decode("bW90b3JvbGF8ZWRnZTcwfGVkZ2UgNzB8ZWRnZV83MHxyZWFsbWV8Z2VtaW5pfG52aWRpYQ=="),
      )
      val forbiddenRegex = Regex(forbiddenPattern, RegexOption.IGNORE_CASE)
      val sourceRoot = File(repoRoot, "app/src/main")
      sourceRoot.walkTopDown()
        .filter { it.isFile && it.extension in setOf("kt", "xml", "kts", "toml", "yml", "ps1") }
        .forEach { file ->
          val text = file.readText()
          assertFalse("Forbidden brand/provider token in ${file.name}", forbiddenRegex.containsMatchIn(text))
        }
    }
  }

  @Test
  fun concorPastPaperStatsAndRecoveryItemsAreConsistent() {
    val stats = ConcorPastPaperCatalog.sectionStats
    assertEquals(5, stats.size)
    assertEquals(ConcorPastPaperCatalog.TOTAL_QUESTIONS, stats.sumOf { it.totalQs })
    assertEquals(ConcorPastPaperCatalog.TOTAL_ATTEMPTED, stats.sumOf { it.attempted })
    assertEquals(ConcorPastPaperCatalog.TOTAL_CORRECT, stats.sumOf { it.correct })
    assertEquals(ConcorPastPaperCatalog.TOTAL_WRONG, stats.sumOf { it.wrong })
    assertEquals(ConcorPastPaperCatalog.TOTAL_SKIPPED, stats.sumOf { it.skipped })
    assertEquals(ConcorPastPaperCatalog.TOTAL_NEGATIVE_LOSS, stats.sumOf { it.negativeLoss.toDouble() }.toFloat(), 0.01f)
    assertEquals(ConcorPastPaperCatalog.NET_SCORE, stats.sumOf { it.netScore.toDouble() }.toFloat(), 0.01f)

    assertTrue(ConcorPastPaperCatalog.keyImprovementTips.isNotEmpty())
    val items = ConcorPastPaperCatalog.mistakeRecoveryItems
    assertEquals(18, items.size)
    items.forEach { item ->
      assertTrue("Empty question for Q.${item.qNumber}", item.question.isNotBlank())
      assertEquals(4, item.options.size)
      assertTrue("Invalid correctIndex for Q.${item.qNumber}", item.correctIndex in item.options.indices)
      item.userChosenIndex?.let { chosen ->
        assertTrue("Invalid userChosenIndex for Q.${item.qNumber}", chosen in item.options.indices)
        assertNotEquals("Recovery item Q.${item.qNumber} should be wrong or skipped", item.correctIndex, chosen)
      }
      assertTrue("Empty explanation for Q.${item.qNumber}", item.explanation.isNotBlank())
    }
  }

  @Test
  fun seenQuestionsChatHistoryAndBackupRoundTripWork() = runTest {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val store = ReadingStateStore(context)

    store.markQuestionsSeen(setOf("q_01", "q_02"))
    var current = store.state.first()
    assertTrue("q_01" in current.seenQuestionIds)
    assertTrue("q_02" in current.seenQuestionIds)

    val session = ChatSessionRecord(
      id = 901L,
      title = "PF ceiling 25k check",
      pageNumber = 12,
      updatedAtIso = "2026-12-04",
      messages = listOf(
        ChatSavedMessage(1L, true, "What is PF ceiling?"),
        ChatSavedMessage(2L, false, "₹25,000 from 17 Sep 2026.", "Primary Cloud AI"),
      ),
    )
    store.saveChatSession(session)
    current = store.state.first()
    assertTrue(current.chatSessions.any { it.id == 901L && it.messages.size == 2 })

    val backup = store.exportProgressBackupJson()
    store.resetSeenQuestions()
    store.deleteChatSession(901L)
    current = store.state.first()
    assertFalse("q_01" in current.seenQuestionIds)
    assertFalse(current.chatSessions.any { it.id == 901L })

    val restored = store.importProgressBackupJson(backup)
    assertTrue(restored.isSuccess)
    current = store.state.first()
    assertTrue("q_01" in current.seenQuestionIds)
    assertTrue(current.chatSessions.any { it.id == 901L })
  }

  @Test
  fun parsePrimarySseLineSkipsThoughtParts() {
    val json = """data: {"candidates":[{"content":{"parts":[{"thought":true,"text":"internal"},{"text":"Visible answer"}]}}]}"""
    val parsed = RealtimeAiStreamClient.parsePrimarySseLine(json)
    assertNotNull(parsed)
    assertEquals("Visible answer", parsed?.text)
  }

  @Test
  fun releaseVersionParserIgnoresNumbersInReleaseBody() {
    val json = """
      {
        "tag_name": "latest-apk",
        "name": "HR Handbook 2026 — Latest Direct APK (Build #12)",
        "body": "Includes AI 2.5 and 25.0k PF updates.",
        "assets": [
          {"name": "HR-Handbook-2026-Universal.apk", "browser_download_url": "https://example.com/app.apk", "size": 12345}
        ]
      }
    """.trimIndent()
    val info = GitHubReleaseUpdater.parseReleaseJson(json, currentVersionName = "1.0.12")
    assertFalse(info.isNewerAvailable)
  }

  @Test
  fun pdfRendererEngineClosesSafelyWithoutCrash() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val engine = PdfRendererEngine(context)
    engine.clearCache()
    engine.close()
    assertNull(engine.getCachedPage(0))
  }

  @Test
  fun active2026ModelsAndAppliedPsuTargetsConfigured() {
    assertTrue(RealtimeAiStreamClient.PRIMARY_STREAM_URL.contains("3.5-flash-lite"))
    assertFalse(RealtimeAiStreamClient.PRIMARY_STREAM_URL.contains("2.5-flash"))
    assertTrue(RealtimeAiStreamClient.SECONDARY_MODEL.contains("nemotron-3.5-lightning"))
    assertFalse(RealtimeAiStreamClient.SECONDARY_MODEL.contains("llama-3.3-70b"))

    val targets = DailyPsuIntelPrompt.computeTargetCountdowns(LocalDate.of(2026, 12, 5))
    val bhel = targets.first { it.organization == "BHEL" }
    val cwc = targets.first { it.organization.startsWith("CWC") }
    val concor = targets.first { it.organization == "CONCOR" }
    assertEquals("APPLIED", bhel.applicationStatus)
    assertEquals("APPLIED (PG)", cwc.applicationStatus)
    assertEquals("GIVEN (49.25)", concor.applicationStatus)
  }

  @Test
  fun topicTrendEnumsAndFriendlyBackupValidationWork() = runTest {
    assertTrue(QuizTopic.entries.containsAll(listOf(QuizTopic.GK_GS, QuizTopic.REASONING, QuizTopic.QUANT_MATH, QuizTopic.ENGLISH)))
    assertTrue(QuizTrendPattern.entries.containsAll(listOf(QuizTrendPattern.PAST_PYQ, QuizTrendPattern.PRESENT_2026, QuizTrendPattern.FUTURE_TREND, QuizTrendPattern.MIXED)))
    assertTrue(RealtimeAiStreamClient.PRIMARY_FLASH_GENERATE_URL.contains("3.5-flash"))

    val context = ApplicationProvider.getApplicationContext<Context>()
    val store = ReadingStateStore(context)
    val bad = store.importProgressBackupJson("nvapi-12345-not-json")
    assertTrue(bad.isFailure)
    assertTrue(bad.exceptionOrNull()?.message?.contains("Backup JSON") == true)
  }

  @Test
  fun formatAiCleanTextStripsMarkdownAndLatex() {
    val raw = "* * **Approximation Trap:** Use \$a+b+\\frac{ab}{100}\$ and **2-year** formula \$P(\\frac{r}{100})^2\$."
    val clean = formatAiCleanText(raw).text
    assertFalse("Should strip raw asterisks: $clean", clean.contains("*"))
    assertFalse("Should strip raw dollar signs: $clean", clean.contains("$"))
    assertFalse("Should strip raw frac: $clean", clean.contains("\\frac"))
    assertTrue("Should convert bullet: $clean", clean.startsWith("• Approximation Trap:"))
    assertTrue("Should convert fraction: $clean", clean.contains("(ab/100)"))
    assertTrue("Should convert squared: $clean", clean.contains("²"))
  }

  @Test
  fun nonHrStudyCatalogCoversAllSubjectsWithCompleteDetail() {
    val subjects = NonHrStudyCatalog.chapters.map { it.subject }.toSet()
    assertTrue(subjects.containsAll(setOf("Quant / Math", "Reasoning", "GK / GS", "English")))
    NonHrStudyCatalog.chapters.forEach { ch ->
      assertTrue(ch.conceptFoundation.isNotBlank())
      assertTrue(ch.solvingMethod.isNotBlank())
      assertTrue(ch.workedExample.isNotBlank())
      assertTrue(ch.examTrap.isNotBlank())
    }
  }
}
