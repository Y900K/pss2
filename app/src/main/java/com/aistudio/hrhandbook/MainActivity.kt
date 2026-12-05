package com.aistudio.hrhandbook

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.DrawerValue
import androidx.compose.material3.rememberDrawerState
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.core.content.ContextCompat
import androidx.lifecycle.lifecycleScope
import androidx.work.WorkInfo
import androidx.work.WorkManager
import com.aistudio.hrhandbook.ai.RealtimeAiStreamClient
import com.aistudio.hrhandbook.data.HandbookTocAndSearchIndex
import com.aistudio.hrhandbook.data.ReaderPreferencesState
import com.aistudio.hrhandbook.data.ReadingStateStore
import com.aistudio.hrhandbook.intel.DailyPsuIntelWorker
import com.aistudio.hrhandbook.pdf.PdfRendererEngine
import com.aistudio.hrhandbook.ui.AiAndSettingsScreen
import com.aistudio.hrhandbook.ui.AppDestination
import com.aistudio.hrhandbook.ui.BhelCoreSyllabusScreen
import com.aistudio.hrhandbook.ui.CommandCenterScreen
import com.aistudio.hrhandbook.ui.CompactChatbotSheet
import com.aistudio.hrhandbook.ui.DailyPsuIntelScreen
import com.aistudio.hrhandbook.ui.FlashcardsAndQuizScreen
import com.aistudio.hrhandbook.ui.HiddenSidebarScaffold
import com.aistudio.hrhandbook.ui.PdfReaderScreen
import com.aistudio.hrhandbook.ui.ReaderMaterialTheme
import com.aistudio.hrhandbook.ui.ReaderThemeFilters
import com.aistudio.hrhandbook.ui.RealTimeAnalyticsScreen
import com.aistudio.hrhandbook.ui.VisualConceptSheet
import com.aistudio.hrhandbook.ui.WarmDimmerOverlay
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import java.util.UUID

class MainActivity : ComponentActivity() {

  private lateinit var pdfEngine: PdfRendererEngine
  private lateinit var stateStore: ReadingStateStore
  private val aiClient = RealtimeAiStreamClient()

  private var openIntelFromNotification by mutableStateOf(false)

  private val notificationPermissionLauncher = registerForActivityResult(
    ActivityResultContracts.RequestPermission(),
  ) { _ -> }

  override fun onCreate(savedInstanceState: Bundle?) {
    super.onCreate(savedInstanceState)
    enableEdgeToEdge()

    pdfEngine = PdfRendererEngine(applicationContext)
    stateStore = ReadingStateStore(applicationContext)
    openIntelFromNotification = intent?.getBooleanExtra(
      DailyPsuIntelWorker.EXTRA_OPEN_PSU_INTEL,
      false,
    ) == true

    requestPostNotificationsIfNeeded()

    setContent {
      val state by stateStore.state.collectAsState(initial = ReaderPreferencesState())
      val palette = ReaderThemeFilters.paletteFor(state.themeMode)
      val scope = rememberCoroutineScope()
      val drawerState = rememberDrawerState(initialValue = DrawerValue.Closed)

      var activeDestination by rememberSaveable { mutableStateOf(AppDestination.HOME_COMMAND) }
      var hasAppliedLaunchPref by rememberSaveable { mutableStateOf(false) }
      var totalPages by remember { mutableIntStateOf(HandbookTocAndSearchIndex.TOTAL_PAGES) }
      var activePageIndex by remember { mutableIntStateOf(0) }
      var hasRestoredInitialPage by rememberSaveable { mutableStateOf(false) }
      var jumpRequestToken by remember { mutableIntStateOf(0) }
      var isZoomed by remember { mutableStateOf(false) }
      var pillRevealTick by remember { mutableIntStateOf(0) }

      var primaryKey by remember { mutableStateOf("") }
      var secondaryKey by remember { mutableStateOf("") }

      var showVisualSheet by remember { mutableStateOf(false) }
      var showChatSheet by remember { mutableStateOf(false) }
      var isScanningIntel by remember { mutableStateOf(false) }
      var activeScanWorkId by remember { mutableStateOf<UUID?>(null) }

      LaunchedEffect(Unit) {
        totalPages = pdfEngine.getPageCount().coerceAtLeast(1)
        primaryKey = stateStore.getPrimaryAiApiKey()
        secondaryKey = stateStore.getSecondaryAiApiKey()
        val initialPrefs = stateStore.state.first()
        if (!hasRestoredInitialPage) {
          activePageIndex = initialPrefs.lastPage.coerceIn(0, (totalPages - 1).coerceAtLeast(0))
          hasRestoredInitialPage = true
        }
        if (!hasAppliedLaunchPref) {
          if (initialPrefs.launchStraightToPdf && !openIntelFromNotification) {
            activeDestination = AppDestination.PDF_READER
          }
          hasAppliedLaunchPref = true
        }
      }

      LaunchedEffect(activeScanWorkId) {
        val workId = activeScanWorkId ?: return@LaunchedEffect
        WorkManager.getInstance(applicationContext)
          .getWorkInfoByIdFlow(workId)
          .collect { info ->
            if (info != null && info.state.isFinished) {
              isScanningIntel = false
              activeScanWorkId = null
            }
          }
      }

      LaunchedEffect(isScanningIntel) {
        if (isScanningIntel) {
          delay(45_000L)
          isScanningIntel = false
        }
      }

      LaunchedEffect(openIntelFromNotification) {
        if (openIntelFromNotification) {
          activeDestination = AppDestination.DAILY_INTEL
          openIntelFromNotification = false
        }
      }

      LaunchedEffect(state.morningEnabled, state.morningHour, state.morningMinute) {
        if (state.morningEnabled) {
          DailyPsuIntelWorker.scheduleNext(applicationContext, state.morningHour, state.morningMinute)
        } else {
          DailyPsuIntelWorker.cancelSchedule(applicationContext)
        }
      }

      BackHandler(enabled = drawerState.isOpen || activeDestination != AppDestination.HOME_COMMAND) {
        if (drawerState.isOpen) {
          scope.launch { drawerState.close() }
        } else {
          activeDestination = AppDestination.HOME_COMMAND
        }
      }

      ReaderMaterialTheme(mode = state.themeMode) {
        Box(modifier = Modifier.fillMaxSize()) {
          HiddenSidebarScaffold(
            state = state,
            activeDestination = activeDestination,
            currentPageIndex = activePageIndex,
            totalPages = totalPages,
            isZoomed = isZoomed,
            pillRevealTick = pillRevealTick,
            palette = palette,
            drawerState = drawerState,
            onSelectDestination = { dest -> activeDestination = dest },
            onJumpToPage = { pageIdx ->
              activeDestination = AppDestination.PDF_READER
              activePageIndex = pageIdx.coerceIn(0, (totalPages - 1).coerceAtLeast(0))
              jumpRequestToken++
              scope.launch { stateStore.setLastPage(activePageIndex) }
            },
            onToggleBookmark = { pageIdx -> scope.launch { stateStore.toggleBookmark(pageIdx) } },
            onSavePageNote = { pageIdx, note -> scope.launch { stateStore.setPageNote(pageIdx, note) } },
            onOpenVisualConcept = { showVisualSheet = true },
            onOpenChatbot = { showChatSheet = true },
          ) {
            when (activeDestination) {
              AppDestination.HOME_COMMAND -> {
                CommandCenterScreen(
                  state = state,
                  activePageIndex = activePageIndex,
                  totalPages = totalPages,
                  palette = palette,
                  onOpenSidebar = { scope.launch { drawerState.open() } },
                  onContinueReading = { pageIdx ->
                    activeDestination = AppDestination.PDF_READER
                    activePageIndex = pageIdx.coerceIn(0, (totalPages - 1).coerceAtLeast(0))
                    jumpRequestToken++
                  },
                  onOpenVisuals = { showVisualSheet = true },
                  onOpenChatbot = { showChatSheet = true },
                  onNavigate = { dest -> activeDestination = dest },
                  onExamTrackChange = { track -> scope.launch { stateStore.setSelectedExamTrack(track) } },
                )
              }

              AppDestination.PDF_READER -> {
                PdfReaderScreen(
                  pdfEngine = pdfEngine,
                  totalPages = totalPages,
                  currentPage = activePageIndex,
                  jumpRequestToken = jumpRequestToken,
                  themeMode = state.themeMode,
                  scrollMode = state.scrollMode,
                  safeGutterDp = state.safeGutterDp,
                  onCurrentPageChanged = { visiblePage ->
                    activePageIndex = visiblePage
                    scope.launch {
                      stateStore.setLastPage(visiblePage)
                      stateStore.markPageRead(visiblePage)
                    }
                  },
                  onZoomStateChanged = { zoomed -> isZoomed = zoomed },
                  onReaderTap = { pillRevealTick++ },
                )
              }

              AppDestination.DAILY_INTEL -> {
                DailyPsuIntelScreen(
                  briefing = state.savedBriefing,
                  morningEnabled = state.morningEnabled,
                  morningHour = state.morningHour,
                  morningMinute = state.morningMinute,
                  isScanning = isScanningIntel,
                  palette = palette,
                  onOpenSidebar = { scope.launch { drawerState.open() } },
                  onRunScanNow = {
                    isScanningIntel = true
                    activeScanWorkId = DailyPsuIntelWorker.runNow(applicationContext)
                  },
                  onToggleMorningSchedule = { enabled ->
                    scope.launch {
                      stateStore.setMorningSchedule(enabled, state.morningHour, state.morningMinute)
                    }
                  },
                )
              }

              AppDestination.SYLLABUS_3D -> {
                BhelCoreSyllabusScreen(
                  palette = palette,
                  aiClient = aiClient,
                  primaryApiKey = primaryKey,
                  secondaryApiKey = secondaryKey,
                  onOpenSidebar = { scope.launch { drawerState.open() } },
                  onRecordQuizResult = { correct, total ->
                    scope.launch {
                      val acc = if (total <= 0) 0 else ((correct * 100.0) / total).toInt()
                      val wrong = (total - correct).coerceAtLeast(0)
                      val negLoss = wrong * 0.25f
                      stateStore.recordMockAttempt(
                        label = "Core HR 3D Check",
                        examCode = state.selectedExamTrack.name,
                        score = (correct - negLoss).coerceAtLeast(0f),
                        maxScore = total.toFloat(),
                        accuracyPct = acc,
                        negativeLoss = negLoss,
                        correctCount = correct,
                        answeredCount = total,
                      )
                    }
                  },
                  onJumpToPage = { pageIdx ->
                    activeDestination = AppDestination.PDF_READER
                    activePageIndex = pageIdx
                    jumpRequestToken++
                  },
                )
              }

              AppDestination.PRACTICE_ARENA -> {
                val sec = HandbookTocAndSearchIndex.sectionForPageIndex(activePageIndex)?.sectionNumber ?: 1
                FlashcardsAndQuizScreen(
                  activeSectionNumber = sec,
                  selectedExamTrack = state.selectedExamTrack,
                  seenQuestionIds = state.seenQuestionIds,
                  palette = palette,
                  aiClient = aiClient,
                  primaryApiKey = primaryKey,
                  secondaryApiKey = secondaryKey,
                  onOpenSidebar = { scope.launch { drawerState.open() } },
                  onRecordMockAttempt = { label, examCode, score, maxScore, acc, negLoss, correct, total ->
                    scope.launch {
                      stateStore.recordMockAttempt(
                        label = label,
                        examCode = examCode,
                        score = score,
                        maxScore = maxScore,
                        accuracyPct = acc,
                        negativeLoss = negLoss,
                        correctCount = correct,
                        answeredCount = total,
                      )
                    }
                  },
                  onMarkQuestionsSeen = { ids ->
                    scope.launch { stateStore.markQuestionsSeen(ids) }
                  },
                  onResetSeenQuestions = {
                    scope.launch { stateStore.resetSeenQuestions() }
                  },
                  onJumpToPage = { pageIdx ->
                    activeDestination = AppDestination.PDF_READER
                    activePageIndex = pageIdx
                    jumpRequestToken++
                  },
                )
              }

              AppDestination.ANALYTICS_CHARTS -> {
                RealTimeAnalyticsScreen(
                  state = state,
                  palette = palette,
                  aiClient = aiClient,
                  primaryApiKey = primaryKey,
                  secondaryApiKey = secondaryKey,
                  onOpenSidebar = { scope.launch { drawerState.open() } },
                  onExamTrackChange = { track -> scope.launch { stateStore.setSelectedExamTrack(track) } },
                  onLogMockAttempt = { label, examCode, score, maxScore, wrong, total ->
                    scope.launch {
                      val correct = (total - wrong).coerceAtLeast(0)
                      val acc = if (total <= 0) 0 else ((correct * 100.0) / total).toInt()
                      val negLoss = if (examCode == "NTPC_CIL_AAI") 0f else wrong * 0.25f
                      stateStore.recordMockAttempt(
                        label = label,
                        examCode = examCode,
                        score = score,
                        maxScore = maxScore,
                        accuracyPct = acc,
                        negativeLoss = negLoss,
                        correctCount = correct,
                        answeredCount = total,
                      )
                    }
                  },
                )
              }

              AppDestination.AI_SETTINGS -> {
                AiAndSettingsScreen(
                  state = state,
                  palette = palette,
                  initialPrimaryKey = primaryKey,
                  initialSecondaryKey = secondaryKey,
                  onOpenSidebar = { scope.launch { drawerState.open() } },
                  onVerifyPrimaryKey = { key -> aiClient.verifyPrimaryKey(key) },
                  onVerifySecondaryKey = { key -> aiClient.verifySecondaryKey(key) },
                  onSavePrimaryKey = { key ->
                    primaryKey = key.trim()
                    scope.launch { stateStore.savePrimaryAiApiKey(primaryKey) }
                  },
                  onSaveSecondaryKey = { key ->
                    secondaryKey = key.trim()
                    scope.launch { stateStore.saveSecondaryAiApiKey(secondaryKey) }
                  },
                  onThemeChange = { mode -> scope.launch { stateStore.setThemeMode(mode) } },
                  onDimmerChange = { level -> scope.launch { stateStore.setWarmDimmer(level) } },
                  onGutterChange = { dp -> scope.launch { stateStore.setSafeGutterDp(dp) } },
                  onScrollModeChange = { mode -> scope.launch { stateStore.setScrollMode(mode) } },
                  onExamTrackChange = { track -> scope.launch { stateStore.setSelectedExamTrack(track) } },
                  onToggleLaunchToPdf = { enabled ->
                    scope.launch { stateStore.setLaunchStraightToPdf(enabled) }
                  },
                  onToggleMorningSchedule = { enabled ->
                    scope.launch {
                      stateStore.setMorningSchedule(enabled, state.morningHour, state.morningMinute)
                    }
                  },
                  onExportBackup = { stateStore.exportProgressBackupJson() },
                  onImportBackup = { json -> stateStore.importProgressBackupJson(json) },
                )
              }
            }
          }

          WarmDimmerOverlay(dimmerLevel = state.warmDimmer)

          if (showVisualSheet) {
            val sec = HandbookTocAndSearchIndex.sectionForPageIndex(activePageIndex)?.sectionNumber ?: 1
            VisualConceptSheet(
              initialSectionNumber = sec,
              palette = palette,
              onJumpToPage = { pageIdx ->
                activeDestination = AppDestination.PDF_READER
                activePageIndex = pageIdx
                jumpRequestToken++
              },
              onDismiss = { showVisualSheet = false },
            )
          }

          if (showChatSheet) {
            CompactChatbotSheet(
              activePageIndex = activePageIndex,
              selectedExamTrack = state.selectedExamTrack,
              palette = palette,
              aiClient = aiClient,
              primaryApiKey = primaryKey,
              secondaryApiKey = secondaryKey,
              savedSessions = state.chatSessions,
              seenQuestionIds = state.seenQuestionIds,
              onSaveChatSession = { session ->
                scope.launch { stateStore.saveChatSession(session) }
              },
              onDeleteChatSession = { sessionId ->
                scope.launch { stateStore.deleteChatSession(sessionId) }
              },
              onRecordAiQuizAttempt = { label, examCode, score, maxScore, acc, negLoss, correct, total, questionIds ->
                scope.launch {
                  stateStore.markQuestionsSeen(questionIds)
                  stateStore.recordMockAttempt(
                    label = label,
                    examCode = examCode,
                    score = score,
                    maxScore = maxScore,
                    accuracyPct = acc,
                    negativeLoss = negLoss,
                    correctCount = correct,
                    answeredCount = total,
                  )
                }
              },
              onOpenSettings = {
                showChatSheet = false
                activeDestination = AppDestination.AI_SETTINGS
              },
              onDismiss = { showChatSheet = false },
            )
          }
        }
      }
    }
  }

  override fun onNewIntent(intent: Intent) {
    super.onNewIntent(intent)
    setIntent(intent)
    if (intent.getBooleanExtra(DailyPsuIntelWorker.EXTRA_OPEN_PSU_INTEL, false)) {
      openIntelFromNotification = true
    }
  }

  override fun onDestroy() {
    lifecycleScope.launch { pdfEngine.close() }
    super.onDestroy()
  }

  private fun requestPostNotificationsIfNeeded() {
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
      val granted = ContextCompat.checkSelfPermission(
        this,
        Manifest.permission.POST_NOTIFICATIONS,
      ) == PackageManager.PERMISSION_GRANTED
      if (!granted) {
        notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
      }
    }
  }
}
