package com.aistudio.hrhandbook.ui

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Analytics
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material.icons.filled.Quiz
import androidx.compose.material.icons.filled.SystemUpdate
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.aistudio.hrhandbook.BuildConfig
import com.aistudio.hrhandbook.data.ConcorPastPaperCatalog
import com.aistudio.hrhandbook.data.ExamTrack
import com.aistudio.hrhandbook.data.HandbookQuizAndFlashcards
import com.aistudio.hrhandbook.data.HandbookTocAndSearchIndex
import com.aistudio.hrhandbook.data.NegativeMarkingMode
import com.aistudio.hrhandbook.data.ReaderPreferencesState
import com.aistudio.hrhandbook.intel.DailyPsuIntelPrompt
import com.aistudio.hrhandbook.intel.GitHubReleaseUpdater
import com.aistudio.hrhandbook.intel.ReleaseUpdateInfo
import kotlinx.coroutines.launch
import java.time.LocalDate

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun FlashcardsAndQuizScreen(
  activeSectionNumber: Int,
  selectedExamTrack: ExamTrack,
  palette: ReaderThemePalette,
  onOpenSidebar: () -> Unit,
  onRecordMockAttempt: (label: String, examCode: String, score: Float, maxScore: Float, accuracyPct: Int, negativeLoss: Float, correct: Int, total: Int) -> Unit,
  onJumpToPage: (Int) -> Unit,
) {
  var tab by remember { mutableIntStateOf(0) } // 0 = Flashcards, 1 = Practice Quiz, 2 = CONCOR Past Key
  var filterSectionOnly by remember { mutableStateOf(false) }
  var textScale by remember { mutableFloatStateOf(1.0f) }
  var cardIdx by remember { mutableIntStateOf(0) }
  var cardFlipped by remember { mutableStateOf(false) }

  var markingMode by remember(selectedExamTrack) {
    mutableStateOf(
      if (selectedExamTrack == ExamTrack.NTPC_CIL_AAI) {
        NegativeMarkingMode.ZERO_NEGATIVE
      } else {
        NegativeMarkingMode.PSU_QUARTER
      },
    )
  }
  val selectedAnswers = remember { mutableStateMapOf<String, Int>() }
  var quizSubmitted by remember { mutableStateOf(false) }

  val cards = remember(filterSectionOnly, activeSectionNumber) {
    val list = HandbookQuizAndFlashcards.flashcardsForSection(
      if (filterSectionOnly) activeSectionNumber else null,
    )
    list.ifEmpty { HandbookQuizAndFlashcards.flashcards }
  }
  val mcqs = remember(filterSectionOnly, activeSectionNumber) {
    val list = HandbookQuizAndFlashcards.mcqsForSection(
      if (filterSectionOnly) activeSectionNumber else null,
    )
    list.ifEmpty { HandbookQuizAndFlashcards.mcqs }
  }

  Surface(
    color = palette.background,
    contentColor = palette.onSurface,
    modifier = Modifier
      .fillMaxSize()
      .statusBarsPadding()
      .navigationBarsPadding(),
  ) {
    Column(
      modifier = Modifier
        .fillMaxSize()
        .padding(horizontal = 16.dp),
    ) {
      TopAppBar(
        windowInsets = WindowInsets(0, 0, 0, 0),
        colors = TopAppBarDefaults.topAppBarColors(
          containerColor = palette.surface,
          titleContentColor = palette.onSurface,
        ),
        title = {
          Text(
            text = "Practice & Flashcards (${selectedExamTrack.shortLabel})",
            fontSize = 17.sp,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1,
            softWrap = false,
            overflow = TextOverflow.Ellipsis,
          )
        },
        navigationIcon = {
          IconButton(onClick = onOpenSidebar) {
            Icon(Icons.Default.Menu, contentDescription = "Open Sidebar")
          }
        },
        actions = {
          TextZoomBar(
            zoomScale = textScale,
            onZoomChange = { textScale = it },
            palette = palette,
            modifier = Modifier.padding(end = 6.dp),
          )
        },
      )

      FlowRow(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
      ) {
        FilterChip(
          selected = tab == 0,
          onClick = { tab = 0 },
          label = { Text("Flashcards", maxLines = 1, softWrap = false, overflow = TextOverflow.Ellipsis) },
        )
        FilterChip(
          selected = tab == 1,
          onClick = { tab = 1 },
          label = { Text("Practice Quiz", maxLines = 1, softWrap = false, overflow = TextOverflow.Ellipsis) },
        )
        FilterChip(
          selected = tab == 2,
          onClick = { tab = 2 },
          label = { Text("CONCOR Key (49.25)", maxLines = 1, softWrap = false, overflow = TextOverflow.Ellipsis) },
        )
        if (tab != 2) {
          FilterChip(
            selected = filterSectionOnly,
            onClick = {
              filterSectionOnly = !filterSectionOnly
              cardIdx = 0
              cardFlipped = false
            },
            label = { Text("Sec $activeSectionNumber Only", maxLines = 1, softWrap = false, overflow = TextOverflow.Ellipsis) },
          )
        }
      }

      Spacer(Modifier.height(10.dp))

      if (tab == 0) {
        val current = cards[cardIdx.coerceIn(0, cards.lastIndex)]
        Surface(
          shape = RoundedCornerShape(14.dp),
          color = if (cardFlipped) palette.accentContainer else palette.surfaceVariant,
          modifier = Modifier
            .fillMaxWidth()
            .height(210.dp)
            .clickable { cardFlipped = !cardFlipped },
        ) {
          Column(
            verticalArrangement = Arrangement.SpaceBetween,
            modifier = Modifier.padding(16.dp),
          ) {
            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
              CompactBadge(current.sectionCode, palette)
              CompactBadge("p.${current.pageNumber}", palette)
              CompactBadge(if (cardFlipped) "Answer" else "Tap to flip", palette)
            }
            Text(
              text = if (cardFlipped) current.back else current.front,
              fontSize = (15f * textScale).sp,
              fontWeight = FontWeight.SemiBold,
              color = if (cardFlipped) palette.onAccentContainer else palette.onSurface,
            )
            Text(
              text = "Card ${cardIdx + 1} / ${cards.size}",
              fontSize = (11f * textScale).sp,
              color = palette.onSurfaceMuted,
            )
          }
        }
        Spacer(Modifier.height(10.dp))
        Row(
          horizontalArrangement = Arrangement.spacedBy(8.dp),
          modifier = Modifier.fillMaxWidth().height(IntrinsicSize.Min).padding(bottom = 18.dp),
        ) {
          OutlinedButton(
            onClick = {
              cardIdx = if (cardIdx > 0) cardIdx - 1 else cards.lastIndex
              cardFlipped = false
            },
            modifier = Modifier.weight(1f).fillMaxHeight(),
          ) {
            Text("Prev", maxLines = 1, softWrap = false, overflow = TextOverflow.Ellipsis)
          }
          OutlinedButton(
            onClick = {
              onJumpToPage((current.pageNumber - 1).coerceAtLeast(0))
            },
            modifier = Modifier.weight(1f).fillMaxHeight(),
          ) {
            Text("Open p.${current.pageNumber}", maxLines = 1, softWrap = false, overflow = TextOverflow.Ellipsis)
          }
          Button(
            onClick = {
              cardIdx = (cardIdx + 1) % cards.size
              cardFlipped = false
            },
            modifier = Modifier.weight(1f).fillMaxHeight(),
          ) {
            Text("Next", maxLines = 1, softWrap = false, overflow = TextOverflow.Ellipsis)
          }
        }
      } else if (tab == 1) {
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
          NegativeMarkingMode.entries.forEach { mode ->
            FilterChip(
              selected = markingMode == mode,
              onClick = { markingMode = mode },
              label = { Text(mode.label, maxLines = 1, softWrap = false, overflow = TextOverflow.Ellipsis) },
            )
          }
        }
        Spacer(Modifier.height(8.dp))
        LazyColumn(
          verticalArrangement = Arrangement.spacedBy(10.dp),
          modifier = Modifier
            .weight(1f)
            .fillMaxWidth()
            .padding(bottom = 16.dp),
        ) {
          items(mcqs.size) { idx ->
            val q = mcqs[idx]
            val chosen = selectedAnswers[q.id]
            Surface(
              shape = RoundedCornerShape(12.dp),
              color = palette.surfaceVariant.copy(alpha = 0.55f),
              modifier = Modifier.fillMaxWidth(),
            ) {
              Column(modifier = Modifier.padding(12.dp)) {
                Text(
                  text = "${idx + 1}. ${q.question}",
                  fontSize = (13f * textScale).sp,
                  fontWeight = FontWeight.SemiBold,
                  color = palette.onSurface,
                )
                Spacer(Modifier.height(6.dp))
                q.options.forEachIndexed { optIdx, optText ->
                  val isSelected = chosen == optIdx
                  val isCorrect = quizSubmitted && optIdx == q.correctIndex
                  Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = when {
                      isCorrect -> palette.accentContainer
                      isSelected -> palette.accent.copy(alpha = 0.2f)
                      else -> palette.surface
                    },
                    modifier = Modifier
                      .fillMaxWidth()
                      .padding(vertical = 2.dp)
                      .clickable(enabled = !quizSubmitted) { selectedAnswers[q.id] = optIdx },
                  ) {
                    Text(
                      text = optText,
                      fontSize = (12f * textScale).sp,
                      color = palette.onSurface,
                      modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                    )
                  }
                }
                if (quizSubmitted) {
                  Spacer(Modifier.height(4.dp))
                  Text(
                    text = "p.${q.pageNumber}: ${q.explanation}",
                    fontSize = (11f * textScale).sp,
                    color = palette.accent,
                  )
                }
              }
            }
          }
          item {
            if (quizSubmitted) {
              val summary = HandbookQuizAndFlashcards.scoreQuiz(mcqs, selectedAnswers, markingMode)
              Surface(
                shape = RoundedCornerShape(12.dp),
                color = palette.accentContainer,
                modifier = Modifier.fillMaxWidth(),
              ) {
                Text(
                  text = "Score: ${summary.netScore} / ${summary.maxScore} · ${summary.correct}/${summary.attempted} correct (${summary.accuracyPercent}%)",
                  fontSize = 13.sp,
                  fontWeight = FontWeight.Bold,
                  color = palette.onAccentContainer,
                  modifier = Modifier.padding(12.dp),
                )
              }
              Spacer(Modifier.height(6.dp))
              OutlinedButton(
                onClick = {
                  selectedAnswers.clear()
                  quizSubmitted = false
                },
                modifier = Modifier.fillMaxWidth(),
              ) {
                Text("Reset Quiz", maxLines = 1, softWrap = false, overflow = TextOverflow.Ellipsis)
              }
            } else {
              Button(
                onClick = {
                  val summary = HandbookQuizAndFlashcards.scoreQuiz(mcqs, selectedAnswers, markingMode)
                  quizSubmitted = true
                  if (summary.attempted > 0) {
                    val negLoss = if (markingMode == NegativeMarkingMode.PSU_QUARTER) summary.wrong * 0.25f else 0f
                    onRecordMockAttempt(
                      if (filterSectionOnly) "Sec $activeSectionNumber Drill" else "${selectedExamTrack.shortLabel} Quiz",
                      selectedExamTrack.name,
                      summary.netScore.toFloat(),
                      summary.maxScore.toFloat(),
                      summary.accuracyPercent,
                      negLoss,
                      summary.correct,
                      summary.attempted,
                    )
                  }
                },
                modifier = Modifier.fillMaxWidth(),
              ) {
                Text("Submit & Grade (${markingMode.label})", maxLines = 1, softWrap = false, overflow = TextOverflow.Ellipsis)
              }
            }
          }
        }
      } else {
        ConcorPastPaperReviewContent(
          textScale = textScale,
          selectedExamTrack = selectedExamTrack,
          palette = palette,
          onRecordMockAttempt = onRecordMockAttempt,
          modifier = Modifier.weight(1f),
        )
      }
    }
  }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ConcorPastPaperReviewContent(
  textScale: Float,
  selectedExamTrack: ExamTrack,
  palette: ReaderThemePalette,
  onRecordMockAttempt: (label: String, examCode: String, score: Float, maxScore: Float, accuracyPct: Int, negativeLoss: Float, correct: Int, total: Int) -> Unit,
  modifier: Modifier = Modifier,
) {
  var reattemptMode by remember { mutableStateOf(false) }
  var recoverySubmitted by remember { mutableStateOf(false) }
  var baselineLogged by remember { mutableStateOf(false) }
  val recoveryAnswers = remember { mutableStateMapOf<Int, Int>() }
  val items = ConcorPastPaperCatalog.mistakeRecoveryItems

  LazyColumn(
    verticalArrangement = Arrangement.spacedBy(10.dp),
    modifier = modifier
      .fillMaxWidth()
      .padding(bottom = 16.dp),
  ) {
    item {
      Surface(
        shape = RoundedCornerShape(14.dp),
        color = palette.accentContainer,
        modifier = Modifier.fillMaxWidth(),
      ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
          Text(
            text = ConcorPastPaperCatalog.EXAM_TITLE,
            fontSize = (14f * textScale).sp,
            fontWeight = FontWeight.Bold,
            color = palette.onAccentContainer,
          )
          Text(
            text = "Net Score: ${ConcorPastPaperCatalog.NET_SCORE} / 100 · 56 Correct · 27 Wrong (-6.75) · 17 Skipped",
            fontSize = (12f * textScale).sp,
            fontWeight = FontWeight.SemiBold,
            color = palette.onAccentContainer,
          )
          FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
          ) {
            FilterChip(
              selected = !reattemptMode,
              onClick = { reattemptMode = false },
              label = { Text("Answer-Key Review (${items.size})", maxLines = 1, softWrap = false, overflow = TextOverflow.Ellipsis) },
            )
            FilterChip(
              selected = reattemptMode,
              onClick = { reattemptMode = true },
              label = { Text("Re-Attempt Weak Qs (-0.25)", maxLines = 1, softWrap = false, overflow = TextOverflow.Ellipsis) },
            )
            OutlinedButton(
              enabled = !baselineLogged,
              onClick = {
                baselineLogged = true
                onRecordMockAttempt(
                  "CONCOR Past Paper",
                  ExamTrack.CONCOR_PA.name,
                  ConcorPastPaperCatalog.NET_SCORE,
                  100f,
                  67,
                  ConcorPastPaperCatalog.TOTAL_NEGATIVE_LOSS,
                  ConcorPastPaperCatalog.TOTAL_CORRECT,
                  ConcorPastPaperCatalog.TOTAL_ATTEMPTED,
                )
              },
            ) {
              Text(
                text = if (baselineLogged) "Baseline Logged" else "Log 49.25 to Chart",
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Ellipsis,
              )
            }
          }
        }
      }
    }

    item {
      Surface(
        shape = RoundedCornerShape(12.dp),
        color = palette.surfaceVariant.copy(alpha = 0.55f),
        modifier = Modifier.fillMaxWidth(),
      ) {
        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
          Text(
            text = "Section-Wise Breakdown (CONCOR MT P&A)",
            fontSize = (13f * textScale).sp,
            fontWeight = FontWeight.Bold,
            color = palette.onSurface,
          )
          ConcorPastPaperCatalog.sectionStats.forEach { stat ->
            Row(
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.CenterVertically,
              modifier = Modifier.fillMaxWidth(),
            ) {
              Text(
                text = "${stat.sectionName} (${stat.correct}C/${stat.wrong}W/${stat.skipped}S)",
                fontSize = (11.5f * textScale).sp,
                color = palette.onSurface,
                modifier = Modifier.weight(1f),
              )
              Text(
                text = "${stat.netScore}/${stat.totalQs}",
                fontSize = (11.5f * textScale).sp,
                fontWeight = FontWeight.Bold,
                color = palette.accent,
              )
            }
          }
        }
      }
    }

    item {
      Surface(
        shape = RoundedCornerShape(12.dp),
        color = palette.surfaceVariant.copy(alpha = 0.4f),
        modifier = Modifier.fillMaxWidth(),
      ) {
        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
          Text(
            text = "High-Yield Improvement Playbook (CONCOR & BHEL)",
            fontSize = (13f * textScale).sp,
            fontWeight = FontWeight.Bold,
            color = palette.onSurface,
          )
          ConcorPastPaperCatalog.keyImprovementTips.forEach { tip ->
            Text(
              text = "• $tip",
              fontSize = (11.5f * textScale).sp,
              color = palette.onSurface,
            )
          }
        }
      }
    }

    items(items.size) { idx ->
      val item = items[idx]
      val reattemptChosen = recoveryAnswers[item.qNumber]
      Surface(
        shape = RoundedCornerShape(12.dp),
        color = palette.surfaceVariant.copy(alpha = 0.55f),
        modifier = Modifier.fillMaxWidth(),
      ) {
        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) {
          FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            CompactBadge("Q.${item.qNumber}", palette)
            CompactBadge(item.section, palette)
            CompactBadge(item.examRelevance, palette)
            CompactBadge(if (item.userChosenIndex == null) "Skipped" else "Missed", palette)
          }
          Text(
            text = item.question,
            fontSize = (13f * textScale).sp,
            fontWeight = FontWeight.SemiBold,
            color = palette.onSurface,
          )
          item.options.forEachIndexed { optIdx, optText ->
            val bgColor = if (!reattemptMode) {
              when {
                optIdx == item.correctIndex -> palette.accentContainer
                optIdx == item.userChosenIndex -> Color(0xFFD93025).copy(alpha = 0.16f)
                else -> palette.surface
              }
            } else {
              when {
                recoverySubmitted && optIdx == item.correctIndex -> palette.accentContainer
                recoverySubmitted && reattemptChosen == optIdx && optIdx != item.correctIndex ->
                  Color(0xFFD93025).copy(alpha = 0.16f)
                reattemptChosen == optIdx -> palette.accent.copy(alpha = 0.2f)
                else -> palette.surface
              }
            }
            val suffix = if (!reattemptMode) {
              when {
                optIdx == item.correctIndex -> "  ✓ Correct"
                optIdx == item.userChosenIndex -> "  ✗ Your Choice"
                else -> ""
              }
            } else {
              ""
            }
            Surface(
              shape = RoundedCornerShape(8.dp),
              color = bgColor,
              modifier = Modifier
                .fillMaxWidth()
                .clickable(enabled = reattemptMode && !recoverySubmitted) {
                  recoveryAnswers[item.qNumber] = optIdx
                },
            ) {
              Text(
                text = "${optIdx + 1}. $optText$suffix",
                fontSize = (12f * textScale).sp,
                color = palette.onSurface,
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
              )
            }
          }
          if (!reattemptMode || recoverySubmitted) {
            Text(
              text = item.explanation,
              fontSize = (11.5f * textScale).sp,
              color = palette.accent,
            )
          }
        }
      }
    }

    if (reattemptMode) {
      item {
        val attempted = recoveryAnswers.size
        val correct = items.count { recoveryAnswers[it.qNumber] == it.correctIndex }
        val wrong = attempted - correct
        val negLoss = wrong * 0.25f
        val netScore = correct - negLoss
        if (recoverySubmitted) {
          Surface(
            shape = RoundedCornerShape(12.dp),
            color = palette.accentContainer,
            modifier = Modifier.fillMaxWidth(),
          ) {
            Text(
              text = "Recovery Score: $netScore / ${items.size} · $correct/$attempted correct (-$negLoss neg)",
              fontSize = (13f * textScale).sp,
              fontWeight = FontWeight.Bold,
              color = palette.onAccentContainer,
              modifier = Modifier.padding(12.dp),
            )
          }
          Spacer(Modifier.height(6.dp))
          OutlinedButton(
            onClick = {
              recoveryAnswers.clear()
              recoverySubmitted = false
            },
            modifier = Modifier.fillMaxWidth(),
          ) {
            Text("Reset Weak-Q Drill", maxLines = 1, softWrap = false, overflow = TextOverflow.Ellipsis)
          }
        } else {
          Button(
            onClick = {
              recoverySubmitted = true
              if (attempted > 0) {
                val accuracy = ((correct * 100f) / attempted).toInt().coerceIn(0, 100)
                onRecordMockAttempt(
                  "CONCOR+BHEL Recovery",
                  selectedExamTrack.name,
                  netScore,
                  items.size.toFloat(),
                  accuracy,
                  negLoss,
                  correct,
                  attempted,
                )
              }
            },
            modifier = Modifier.fillMaxWidth(),
          ) {
            Text("Submit Recovery Drill ($attempted/${items.size})", maxLines = 1, softWrap = false, overflow = TextOverflow.Ellipsis)
          }
        }
      }
    }
  }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun StudyAnalyticsSheet(
  state: ReaderPreferencesState,
  palette: ReaderThemePalette,
  onDismiss: () -> Unit,
) {
  val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
  val countdowns = remember { DailyPsuIntelPrompt.computeTargetCountdowns(LocalDate.now()) }
  val progress = state.readPagesCount / HandbookTocAndSearchIndex.TOTAL_PAGES.toFloat()

  ModalBottomSheet(
    onDismissRequest = onDismiss,
    sheetState = sheetState,
    containerColor = palette.surface,
    contentColor = palette.onSurface,
    contentWindowInsets = { WindowInsets(0, 0, 0, 0) },
  ) {
    Column(
      modifier = Modifier
        .fillMaxWidth()
        .padding(horizontal = 16.dp, vertical = 4.dp),
    ) {
      TopAppBar(
        windowInsets = WindowInsets(0, 0, 0, 0),
        colors = TopAppBarDefaults.topAppBarColors(
          containerColor = palette.surface,
          titleContentColor = palette.onSurface,
        ),
        title = {
          Text(
            text = "Study Analytics & Exam Targets",
            fontSize = 17.sp,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1,
            softWrap = false,
            overflow = TextOverflow.Ellipsis,
          )
        },
        navigationIcon = {
          Icon(
            imageVector = Icons.Default.Analytics,
            contentDescription = null,
            tint = palette.accent,
            modifier = Modifier.padding(start = 8.dp),
          )
        },
        actions = {
          IconButton(onClick = onDismiss) {
            Icon(Icons.Default.Close, contentDescription = "Close")
          }
        },
      )

      Row(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        modifier = Modifier.fillMaxWidth().height(IntrinsicSize.Min),
      ) {
        KpiCard("Pages Read", "${state.readPagesCount}/30", palette, Modifier.weight(1f).fillMaxHeight())
        KpiCard("Quiz Accuracy", "${state.quizAccuracyPercent}%", palette, Modifier.weight(1f).fillMaxHeight())
        KpiCard("Streak", "${state.studyStreakDays}d", palette, Modifier.weight(1f).fillMaxHeight())
      }

      Spacer(Modifier.height(10.dp))
      LinearProgressIndicator(
        progress = { progress.coerceIn(0f, 1f) },
        modifier = Modifier.fillMaxWidth(),
      )
      Spacer(Modifier.height(12.dp))

      LazyColumn(
        verticalArrangement = Arrangement.spacedBy(8.dp),
        modifier = Modifier
          .fillMaxWidth()
          .height(260.dp)
          .padding(bottom = 18.dp),
      ) {
        items(countdowns.size) { idx ->
          val target = countdowns[idx]
          Surface(
            shape = RoundedCornerShape(10.dp),
            color = palette.surfaceVariant,
            modifier = Modifier.fillMaxWidth(),
          ) {
            Row(
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.CenterVertically,
              modifier = Modifier.padding(10.dp),
            ) {
              Column(modifier = Modifier.weight(1f)) {
                Text(
                  text = "${target.organization} · ${target.role}",
                  fontSize = 12.sp,
                  fontWeight = FontWeight.SemiBold,
                  maxLines = 1,
                  softWrap = false,
                  overflow = TextOverflow.Ellipsis,
                )
                Text(
                  text = target.milestone,
                  fontSize = 11.sp,
                  color = palette.onSurfaceMuted,
                  maxLines = 1,
                  softWrap = false,
                  overflow = TextOverflow.Ellipsis,
                )
              }
              CompactBadge(target.statusLabel, palette)
            }
          }
        }
      } else {
        ConcorPastPaperReviewContent(
          textScale = textScale,
          selectedExamTrack = selectedExamTrack,
          palette = palette,
          onRecordMockAttempt = onRecordMockAttempt,
          modifier = Modifier.weight(1f),
        )
      }
    }
  }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ConcorPastPaperReviewContent(
  textScale: Float,
  selectedExamTrack: ExamTrack,
  palette: ReaderThemePalette,
  onRecordMockAttempt: (label: String, examCode: String, score: Float, maxScore: Float, accuracyPct: Int, negativeLoss: Float, correct: Int, total: Int) -> Unit,
  modifier: Modifier = Modifier,
) {
  var reattemptMode by remember { mutableStateOf(false) }
  var recoverySubmitted by remember { mutableStateOf(false) }
  var baselineLogged by remember { mutableStateOf(false) }
  val recoveryAnswers = remember { mutableStateMapOf<Int, Int>() }
  val items = ConcorPastPaperCatalog.mistakeRecoveryItems

  LazyColumn(
    verticalArrangement = Arrangement.spacedBy(10.dp),
    modifier = modifier
      .fillMaxWidth()
      .padding(bottom = 16.dp),
  ) {
    item {
      Surface(
        shape = RoundedCornerShape(14.dp),
        color = palette.accentContainer,
        modifier = Modifier.fillMaxWidth(),
      ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
          Text(
            text = ConcorPastPaperCatalog.EXAM_TITLE,
            fontSize = (14f * textScale).sp,
            fontWeight = FontWeight.Bold,
            color = palette.onAccentContainer,
          )
          Text(
            text = "Net Score: ${ConcorPastPaperCatalog.NET_SCORE} / 100 · 56 Correct · 27 Wrong (-6.75) · 17 Skipped",
            fontSize = (12f * textScale).sp,
            fontWeight = FontWeight.SemiBold,
            color = palette.onAccentContainer,
          )
          FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
          ) {
            FilterChip(
              selected = !reattemptMode,
              onClick = { reattemptMode = false },
              label = { Text("Answer-Key Review (${items.size})", maxLines = 1, softWrap = false, overflow = TextOverflow.Ellipsis) },
            )
            FilterChip(
              selected = reattemptMode,
              onClick = { reattemptMode = true },
              label = { Text("Re-Attempt Weak Qs (-0.25)", maxLines = 1, softWrap = false, overflow = TextOverflow.Ellipsis) },
            )
            OutlinedButton(
              enabled = !baselineLogged,
              onClick = {
                baselineLogged = true
                onRecordMockAttempt(
                  "CONCOR Past Paper",
                  ExamTrack.CONCOR_PA.name,
                  ConcorPastPaperCatalog.NET_SCORE,
                  100f,
                  67,
                  ConcorPastPaperCatalog.TOTAL_NEGATIVE_LOSS,
                  ConcorPastPaperCatalog.TOTAL_CORRECT,
                  ConcorPastPaperCatalog.TOTAL_ATTEMPTED,
                )
              },
            ) {
              Text(
                text = if (baselineLogged) "Baseline Logged" else "Log 49.25 to Chart",
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Ellipsis,
              )
            }
          }
        }
      }
    }

    item {
      Surface(
        shape = RoundedCornerShape(12.dp),
        color = palette.surfaceVariant.copy(alpha = 0.55f),
        modifier = Modifier.fillMaxWidth(),
      ) {
        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
          Text(
            text = "Section-Wise Breakdown (CONCOR MT P&A)",
            fontSize = (13f * textScale).sp,
            fontWeight = FontWeight.Bold,
            color = palette.onSurface,
          )
          ConcorPastPaperCatalog.sectionStats.forEach { stat ->
            Row(
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.CenterVertically,
              modifier = Modifier.fillMaxWidth(),
            ) {
              Text(
                text = "${stat.sectionName} (${stat.correct}C/${stat.wrong}W/${stat.skipped}S)",
                fontSize = (11.5f * textScale).sp,
                color = palette.onSurface,
                modifier = Modifier.weight(1f),
              )
              Text(
                text = "${stat.netScore}/${stat.totalQs}",
                fontSize = (11.5f * textScale).sp,
                fontWeight = FontWeight.Bold,
                color = palette.accent,
              )
            }
          }
        }
      }
    }

    item {
      Surface(
        shape = RoundedCornerShape(12.dp),
        color = palette.surfaceVariant.copy(alpha = 0.4f),
        modifier = Modifier.fillMaxWidth(),
      ) {
        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
          Text(
            text = "High-Yield Improvement Playbook (CONCOR & BHEL)",
            fontSize = (13f * textScale).sp,
            fontWeight = FontWeight.Bold,
            color = palette.onSurface,
          )
          ConcorPastPaperCatalog.keyImprovementTips.forEach { tip ->
            Text(
              text = "• $tip",
              fontSize = (11.5f * textScale).sp,
              color = palette.onSurface,
            )
          }
        }
      }
    }

    items(items.size) { idx ->
      val item = items[idx]
      val reattemptChosen = recoveryAnswers[item.qNumber]
      Surface(
        shape = RoundedCornerShape(12.dp),
        color = palette.surfaceVariant.copy(alpha = 0.55f),
        modifier = Modifier.fillMaxWidth(),
      ) {
        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) {
          FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            CompactBadge("Q.${item.qNumber}", palette)
            CompactBadge(item.section, palette)
            CompactBadge(item.examRelevance, palette)
            CompactBadge(if (item.userChosenIndex == null) "Skipped" else "Missed", palette)
          }
          Text(
            text = item.question,
            fontSize = (13f * textScale).sp,
            fontWeight = FontWeight.SemiBold,
            color = palette.onSurface,
          )
          item.options.forEachIndexed { optIdx, optText ->
            val bgColor = if (!reattemptMode) {
              when {
                optIdx == item.correctIndex -> palette.accentContainer
                optIdx == item.userChosenIndex -> Color(0xFFD93025).copy(alpha = 0.16f)
                else -> palette.surface
              }
            } else {
              when {
                recoverySubmitted && optIdx == item.correctIndex -> palette.accentContainer
                recoverySubmitted && reattemptChosen == optIdx && optIdx != item.correctIndex ->
                  Color(0xFFD93025).copy(alpha = 0.16f)
                reattemptChosen == optIdx -> palette.accent.copy(alpha = 0.2f)
                else -> palette.surface
              }
            }
            val suffix = if (!reattemptMode) {
              when {
                optIdx == item.correctIndex -> "  ✓ Correct"
                optIdx == item.userChosenIndex -> "  ✗ Your Choice"
                else -> ""
              }
            } else {
              ""
            }
            Surface(
              shape = RoundedCornerShape(8.dp),
              color = bgColor,
              modifier = Modifier
                .fillMaxWidth()
                .clickable(enabled = reattemptMode && !recoverySubmitted) {
                  recoveryAnswers[item.qNumber] = optIdx
                },
            ) {
              Text(
                text = "${optIdx + 1}. $optText$suffix",
                fontSize = (12f * textScale).sp,
                color = palette.onSurface,
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
              )
            }
          }
          if (!reattemptMode || recoverySubmitted) {
            Text(
              text = item.explanation,
              fontSize = (11.5f * textScale).sp,
              color = palette.accent,
            )
          }
        }
      }
    }

    if (reattemptMode) {
      item {
        val attempted = recoveryAnswers.size
        val correct = items.count { recoveryAnswers[it.qNumber] == it.correctIndex }
        val wrong = attempted - correct
        val negLoss = wrong * 0.25f
        val netScore = correct - negLoss
        if (recoverySubmitted) {
          Surface(
            shape = RoundedCornerShape(12.dp),
            color = palette.accentContainer,
            modifier = Modifier.fillMaxWidth(),
          ) {
            Text(
              text = "Recovery Score: $netScore / ${items.size} · $correct/$attempted correct (-$negLoss neg)",
              fontSize = (13f * textScale).sp,
              fontWeight = FontWeight.Bold,
              color = palette.onAccentContainer,
              modifier = Modifier.padding(12.dp),
            )
          }
          Spacer(Modifier.height(6.dp))
          OutlinedButton(
            onClick = {
              recoveryAnswers.clear()
              recoverySubmitted = false
            },
            modifier = Modifier.fillMaxWidth(),
          ) {
            Text("Reset Weak-Q Drill", maxLines = 1, softWrap = false, overflow = TextOverflow.Ellipsis)
          }
        } else {
          Button(
            onClick = {
              recoverySubmitted = true
              if (attempted > 0) {
                val accuracy = ((correct * 100f) / attempted).toInt().coerceIn(0, 100)
                onRecordMockAttempt(
                  "CONCOR+BHEL Recovery",
                  selectedExamTrack.name,
                  netScore,
                  items.size.toFloat(),
                  accuracy,
                  negLoss,
                  correct,
                  attempted,
                )
              }
            },
            modifier = Modifier.fillMaxWidth(),
          ) {
            Text("Submit Recovery Drill ($attempted/${items.size})", maxLines = 1, softWrap = false, overflow = TextOverflow.Ellipsis)
          }
        }
      }
    }
  }
}

@Composable
private fun KpiCard(
  label: String,
  value: String,
  palette: ReaderThemePalette,
  modifier: Modifier = Modifier,
) {
  Surface(
    shape = RoundedCornerShape(12.dp),
    color = palette.surfaceVariant,
    modifier = modifier,
  ) {
    Column(modifier = Modifier.padding(10.dp)) {
      Text(
        text = label,
        fontSize = 11.sp,
        color = palette.onSurfaceMuted,
        maxLines = 1,
        softWrap = false,
        overflow = TextOverflow.Ellipsis,
      )
      Spacer(Modifier.height(4.dp))
      Text(
        text = value,
        fontSize = 17.sp,
        fontWeight = FontWeight.Bold,
        color = palette.accent,
        maxLines = 1,
        softWrap = false,
        overflow = TextOverflow.Ellipsis,
      )
    }
  }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun GitHubUpdatesSheet(
  totalPages: Int,
  hasPrimaryKey: Boolean,
  hasSecondaryKey: Boolean,
  palette: ReaderThemePalette,
  onDismiss: () -> Unit,
) {
  val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
  val context = LocalContext.current
  val scope = rememberCoroutineScope()
  val updater = remember { GitHubReleaseUpdater() }

  var isChecking by remember { mutableStateOf(false) }
  var updateInfo by remember { mutableStateOf<ReleaseUpdateInfo?>(null) }
  var errorText by remember { mutableStateOf<String?>(null) }

  ModalBottomSheet(
    onDismissRequest = onDismiss,
    sheetState = sheetState,
    containerColor = palette.surface,
    contentColor = palette.onSurface,
    contentWindowInsets = { WindowInsets(0, 0, 0, 0) },
  ) {
    Column(
      modifier = Modifier
        .fillMaxWidth()
        .padding(horizontal = 16.dp, vertical = 8.dp),
    ) {
      TopAppBar(
        windowInsets = WindowInsets(0, 0, 0, 0),
        colors = TopAppBarDefaults.topAppBarColors(
          containerColor = palette.surface,
          titleContentColor = palette.onSurface,
        ),
        title = {
          Text(
            text = "GitHub Updates & Diagnostics",
            fontSize = 17.sp,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1,
            softWrap = false,
            overflow = TextOverflow.Ellipsis,
          )
        },
        navigationIcon = {
          Icon(
            imageVector = Icons.Default.SystemUpdate,
            contentDescription = null,
            tint = palette.accent,
            modifier = Modifier.padding(start = 8.dp),
          )
        },
        actions = {
          IconButton(onClick = onDismiss) {
            Icon(Icons.Default.Close, contentDescription = "Close")
          }
        },
      )

      Surface(
        shape = RoundedCornerShape(12.dp),
        color = palette.surfaceVariant,
        modifier = Modifier.fillMaxWidth(),
      ) {
        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
          Text("App Version: ${BuildConfig.VERSION_NAME}", fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
          Text("PDF Engine: $totalPages pages indexed (Nov 2026)", fontSize = 12.sp)
          Text("Primary AI: ${if (hasPrimaryKey) "Configured" else "Not set"} · Fallback AI: ${if (hasSecondaryKey) "Configured" else "Not set"}", fontSize = 12.sp)
          Text("Update Repo: ${GitHubReleaseUpdater.REPO_OWNER}/${GitHubReleaseUpdater.REPO_NAME} (${GitHubReleaseUpdater.RELEASE_TAG})", fontSize = 12.sp, color = palette.onSurfaceMuted)
        }
      }

      Spacer(Modifier.height(10.dp))

      Button(
        onClick = {
          isChecking = true
          errorText = null
          scope.launch {
            updater.checkLatestRelease(BuildConfig.VERSION_NAME)
              .onSuccess { updateInfo = it }
              .onFailure { errorText = it.message ?: "Failed to check GitHub release." }
            isChecking = false
          }
        },
        enabled = !isChecking,
        modifier = Modifier.fillMaxWidth(),
      ) {
        Text(
          text = if (isChecking) "Checking Y900K/pss2…" else "Check Free GitHub APK Update",
          maxLines = 1,
          softWrap = false,
          overflow = TextOverflow.Ellipsis,
        )
      }

      updateInfo?.let { info ->
        Spacer(Modifier.height(10.dp))
        Surface(
          shape = RoundedCornerShape(12.dp),
          color = palette.accentContainer,
          modifier = Modifier.fillMaxWidth(),
        ) {
          Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text("${info.releaseName} (${info.tagName})", fontSize = 13.sp, fontWeight = FontWeight.Bold, color = palette.onAccentContainer)
            Text("APK: ${info.apkName} (${info.apkSizeBytes / 1024} KB)", fontSize = 12.sp, color = palette.onAccentContainer)
            if (info.releaseNotes.isNotBlank()) {
              Text(info.releaseNotes.take(220), fontSize = 11.sp, color = palette.onAccentContainer)
            }
            OutlinedButton(
              onClick = {
                val url = info.apkDownloadUrl.ifBlank { GitHubReleaseUpdater.RELEASE_PAGE_URL }
                context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
              },
            ) {
              Text("Download APK", maxLines = 1, softWrap = false, overflow = TextOverflow.Ellipsis)
            }
          }
        }
      }

      errorText?.let { err ->
        Spacer(Modifier.height(8.dp))
        Text(text = err, fontSize = 12.sp, color = palette.accent)
      }

      Spacer(Modifier.height(18.dp))
    }
  }
}
