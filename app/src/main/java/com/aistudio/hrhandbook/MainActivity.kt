package com.aistudio.hrhandbook

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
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
import com.aistudio.hrhandbook.ui.BhelCoreSyllabusSheet
import com.aistudio.hrhandbook.ui.CompactChatbotSheet
import com.aistudio.hrhandbook.ui.DailyPsuIntelSheet
import com.aistudio.hrhandbook.ui.FlashcardsAndQuizSheet
import com.aistudio.hrhandbook.ui.GitHubUpdatesSheet
import com.aistudio.hrhandbook.ui.HiddenSidebarScaffold
import com.aistudio.hrhandbook.ui.PdfReaderScreen
import com.aistudio.hrhandbook.ui.ReaderMaterialTheme
import com.aistudio.hrhandbook.ui.ReaderThemeFilters
import com.aistudio.hrhandbook.ui.StudyAnalyticsSheet
import com.aistudio.hrhandbook.ui.VisualConceptSheet
import com.aistudio.hrhandbook.ui.WarmDimmerOverlay
import kotlinx.coroutines.launch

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

      var totalPages by remember { mutableIntStateOf(HandbookTocAndSearchIndex.TOTAL_PAGES) }
      var activePageIndex by remember { mutableIntStateOf(state.lastPage) }
      var jumpRequestToken by remember { mutableIntStateOf(0) }
      var isZoomed by remember { mutableStateOf(false) }
      var pillRevealTick by remember { mutableIntStateOf(0) }

      var primaryKey by remember { mutableStateOf("") }
      var secondaryKey by remember { mutableStateOf("") }

      var showVisualSheet by remember { mutableStateOf(false) }
      var showChatSheet by remember { mutableStateOf(false) }
      var showIntelSheet by remember { mutableStateOf(false) }
      var showQuizSheet by remember { mutableStateOf(false) }
      var showBhelSyllabusSheet by remember { mutableStateOf(false) }
      var showAnalyticsSheet by remember { mutableStateOf(false) }
      var showUpdatesSheet by remember { mutableStateOf(false) }
      var isScanningIntel by remember { mutableStateOf(false) }

      LaunchedEffect(Unit) {
        totalPages = pdfEngine.getPageCount().coerceAtLeast(1)
        primaryKey = stateStore.getPrimaryAiApiKey()
        secondaryKey = stateStore.getSecondaryAiApiKey()
      }

      LaunchedEffect(openIntelFromNotification) {
        if (openIntelFromNotification) {
          showIntelSheet = true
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

      ReaderMaterialTheme(mode = state.themeMode) {
        Box(modifier = Modifier.fillMaxSize()) {
          HiddenSidebarScaffold(
            state = state,
            currentPageIndex = activePageIndex,
            totalPages = totalPages,
            isZoomed = isZoomed,
            pillRevealTick = pillRevealTick,
            palette = palette,
            initialPrimaryKey = primaryKey,
            initialSecondaryKey = secondaryKey,
            onJumpToPage = { pageIdx ->
              activePageIndex = pageIdx.coerceIn(0, (totalPages - 1).coerceAtLeast(0))
              jumpRequestToken++
              scope.launch { stateStore.setLastPage(activePageIndex) }
            },
            onToggleBookmark = { pageIdx -> scope.launch { stateStore.toggleBookmark(pageIdx) } },
            onSavePageNote = { pageIdx, note -> scope.launch { stateStore.setPageNote(pageIdx, note) } },
            onThemeChange = { mode -> scope.launch { stateStore.setThemeMode(mode) } },
            onDimmerChange = { level -> scope.launch { stateStore.setWarmDimmer(level) } },
            onGutterChange = { dp -> scope.launch { stateStore.setSafeGutterDp(dp) } },
            onScrollModeChange = { mode -> scope.launch { stateStore.setScrollMode(mode) } },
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
            onOpenVisualConcept = { showVisualSheet = true },
            onOpenChatbot = { showChatSheet = true },
            onOpenDailyIntel = { showIntelSheet = true },
            onOpenFlashcardsQuiz = { showQuizSheet = true },
            onOpenBhelSyllabus = { showBhelSyllabusSheet = true },
            onOpenAnalytics = { showAnalyticsSheet = true },
            onOpenUpdates = { showUpdatesSheet = true },
          ) {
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

          WarmDimmerOverlay(dimmerLevel = state.warmDimmer)

          if (showVisualSheet) {
            val sec = HandbookTocAndSearchIndex.sectionForPageIndex(activePageIndex)?.sectionNumber ?: 1
            VisualConceptSheet(
              initialSectionNumber = sec,
              palette = palette,
              onJumpToPage = { pageIdx ->
                activePageIndex = pageIdx
                jumpRequestToken++
              },
              onDismiss = { showVisualSheet = false },
            )
          }

          if (showChatSheet) {
            CompactChatbotSheet(
              activePageIndex = activePageIndex,
              palette = palette,
              aiClient = aiClient,
              primaryApiKey = primaryKey,
              secondaryApiKey = secondaryKey,
              onOpenSettings = { showUpdatesSheet = false },
              onDismiss = { showChatSheet = false },
            )
          }

          if (showIntelSheet) {
            DailyPsuIntelSheet(
              briefing = state.savedBriefing,
              morningEnabled = state.morningEnabled,
              morningHour = state.morningHour,
              morningMinute = state.morningMinute,
              isScanning = isScanningIntel,
              palette = palette,
              onRunScanNow = {
                isScanningIntel = true
                val workId = DailyPsuIntelWorker.runNow(applicationContext)
                WorkManager.getInstance(applicationContext)
                  .getWorkInfoByIdLiveData(workId)
                  .observe(this@MainActivity) { info ->
                    if (info != null && info.state.isFinished) {
                      isScanningIntel = false
                    }
                    if (info?.state == WorkInfo.State.FAILED) {
                      isScanningIntel = false
                    }
                  }
              },
              onToggleMorningSchedule = { enabled ->
                scope.launch {
                  stateStore.setMorningSchedule(enabled, state.morningHour, state.morningMinute)
                }
              },
              onDismiss = { showIntelSheet = false },
            )
          }

          if (showQuizSheet) {
            val sec = HandbookTocAndSearchIndex.sectionForPageIndex(activePageIndex)?.sectionNumber ?: 1
            FlashcardsAndQuizSheet(
              activeSectionNumber = sec,
              palette = palette,
              onRecordQuizResult = { correct, total ->
                scope.launch { stateStore.recordQuizResult(correct, total) }
              },
              onJumpToPage = { pageIdx ->
                activePageIndex = pageIdx
                jumpRequestToken++
              },
              onDismiss = { showQuizSheet = false },
            )
          }

          if (showBhelSyllabusSheet) {
            BhelCoreSyllabusSheet(
              palette = palette,
              onRecordQuizResult = { correct, total ->
                scope.launch { stateStore.recordQuizResult(correct, total) }
              },
              onJumpToPage = { pageIdx ->
                activePageIndex = pageIdx
                jumpRequestToken++
              },
              onDismiss = { showBhelSyllabusSheet = false },
            )
          }

          if (showAnalyticsSheet) {
            StudyAnalyticsSheet(
              state = state,
              palette = palette,
              onDismiss = { showAnalyticsSheet = false },
            )
          }

          if (showUpdatesSheet) {
            GitHubUpdatesSheet(
              totalPages = totalPages,
              hasPrimaryKey = primaryKey.isNotBlank() || state.hasCustomPrimaryAiKey,
              hasSecondaryKey = secondaryKey.isNotBlank() || state.hasCustomSecondaryAiKey,
              palette = palette,
              onDismiss = { showUpdatesSheet = false },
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
