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
import androidx.compose.foundation.lazy.LazyRow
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
import androidx.compose.runtime.LaunchedEffect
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
import com.aistudio.hrhandbook.ai.AiGeneratedMcq
import com.aistudio.hrhandbook.ai.QuizTopic
import com.aistudio.hrhandbook.ai.QuizTrendPattern
import com.aistudio.hrhandbook.ai.RealtimeAiStreamClient
import com.aistudio.hrhandbook.data.ConcorPastPaperCatalog
import com.aistudio.hrhandbook.data.ExamTrack
import com.aistudio.hrhandbook.data.HandbookQuizAndFlashcards
import com.aistudio.hrhandbook.data.HandbookTocAndSearchIndex
import com.aistudio.hrhandbook.data.NegativeMarkingMode
import com.aistudio.hrhandbook.data.ReaderPreferencesState
import com.aistudio.hrhandbook.intel.DailyPsuIntelPrompt
import com.aistudio.hrhandbook.intel.GitHubReleaseUpdater
import com.aistudio.hrhandbook.intel.ReleaseUpdateInfo
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.time.LocalDate

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun FlashcardsAndQuizScreen(
  activeSectionNumber: Int,
  selectedExamTrack: ExamTrack,
  seenQuestionIds: Set<String>,
  palette: ReaderThemePalette,
  aiClient: RealtimeAiStreamClient,
  primaryApiKey: String,
  secondaryApiKey: String,
  onOpenSidebar: () -> Unit,
  onRecordMockAttempt: (label: String, examCode: String, score: Float, maxScore: Float, accuracyPct: Int, negativeLoss: Float, correct: Int, total: Int) -> Unit,
  onMarkQuestionsSeen: (Set<String>) -> Unit,
  onResetSeenQuestions: () -> Unit,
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
  var quizRound by remember { mutableIntStateOf(0) }

  val cards = remember(filterSectionOnly, activeSectionNumber) {
    val list = HandbookQuizAndFlashcards.flashcardsForSection(
      if (filterSectionOnly) activeSectionNumber else null,
    )
    list.ifEmpty { HandbookQuizAndFlashcards.flashcards }
  }
  val allSectionMcqs = remember(filterSectionOnly, activeSectionNumber) {
    val list = HandbookQuizAndFlashcards.mcqsForSection(
      if (filterSectionOnly) activeSectionNumber else null,
    )
    list.ifEmpty { HandbookQuizAndFlashcards.mcqs }
  }
  val mcqs = remember(allSectionMcqs, seenQuestionIds, quizRound) {
    allSectionMcqs.filter { it.id !in seenQuestionIds }.shuffled()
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
            text = "Practice",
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

      LazyRow(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        modifier = Modifier.fillMaxWidth(),
      ) {
        item {
          FilterChip(
            selected = tab == 0,
            onClick = { tab = 0 },
            label = { Text("Flashcards", maxLines = 1, softWrap = false, overflow = TextOverflow.Ellipsis) },
          )
        }
        item {
          FilterChip(
            selected = tab == 1,
            onClick = { tab = 1 },
            label = { Text("Practice Quiz", maxLines = 1, softWrap = false, overflow = TextOverflow.Ellipsis) },
          )
        }
        item {
          FilterChip(
            selected = tab == 4,
            onClick = { tab = 4 },
            label = { Text("AI Practice", maxLines = 1, softWrap = false, overflow = TextOverflow.Ellipsis) },
          )
        }
        item {
          FilterChip(
            selected = tab == 2,
            onClick = { tab = 2 },
            label = { Text("CONCOR Key (49.25)", maxLines = 1, softWrap = false, overflow = TextOverflow.Ellipsis) },
          )
        }
        item {
          FilterChip(
            selected = tab == 3,
            onClick = { tab = 3 },
            label = { Text("Timed CBT", maxLines = 1, softWrap = false, overflow = TextOverflow.Ellipsis) },
          )
        }
        if (tab == 0 || tab == 1) {
          item {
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
          CompactBadge("Unseen ${mcqs.size}/${allSectionMcqs.size}", palette)
        }
        Spacer(Modifier.height(8.dp))
        if (mcqs.isEmpty()) {
          Surface(
            shape = RoundedCornerShape(14.dp),
            color = palette.accentContainer,
            modifier = Modifier.fillMaxWidth(),
          ) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
              Text(
                text = "All ${allSectionMcqs.size} questions in this pool have been attempted with zero repeats!",
                fontSize = (13.5f * textScale).sp,
                fontWeight = FontWeight.Bold,
                color = palette.onAccentContainer,
              )
              Button(
                onClick = {
                  selectedAnswers.clear()
                  quizSubmitted = false
                  quizRound++
                  onResetSeenQuestions()
                },
                modifier = Modifier.fillMaxWidth(),
              ) {
                Text("Start Fresh Shuffled Round", maxLines = 1, softWrap = false, overflow = TextOverflow.Ellipsis)
              }
            }
          }
        } else {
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
                  val isWrong = quizSubmitted && isSelected && !isCorrect
                  Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = when {
                      isCorrect -> palette.correctContainer
                      isWrong -> palette.wrongContainer
                      isSelected -> palette.accent.copy(alpha = 0.2f)
                      else -> palette.surface
                    },
                    modifier = Modifier
                      .fillMaxWidth()
                      .padding(vertical = 2.dp)
                      .clickable(enabled = !quizSubmitted) { selectedAnswers[q.id] = optIdx },
                  ) {
                    val suffix = when {
                      isCorrect -> "  ✓ Correct"
                      isWrong -> "  ✗ Your Choice"
                      else -> ""
                    }
                    Text(
                      text = "$optText$suffix",
                      fontSize = (12f * textScale).sp,
                      color = when {
                        isCorrect -> palette.onCorrectContainer
                        isWrong -> palette.onWrongContainer
                        else -> palette.onSurface
                      },
                      modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                    )
                  }
                }
                if (quizSubmitted) {
                  Spacer(Modifier.height(4.dp))
                  FormattedAiText(
                    text = "p.${q.pageNumber}: ${q.explanation}",
                    fontSize = (11f * textScale).sp,
                    lineHeight = (15f * textScale).sp,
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
                  quizRound++
                },
                modifier = Modifier.fillMaxWidth(),
              ) {
                Text("Next Unseen Set", maxLines = 1, softWrap = false, overflow = TextOverflow.Ellipsis)
              }
            } else {
              Button(
                onClick = {
                  val summary = HandbookQuizAndFlashcards.scoreQuiz(mcqs, selectedAnswers, markingMode)
                  quizSubmitted = true
                  if (summary.attempted > 0) {
                    onMarkQuestionsSeen(selectedAnswers.keys.toSet())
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
        }
      } else if (tab == 2) {
        ConcorPastPaperReviewContent(
          textScale = textScale,
          selectedExamTrack = selectedExamTrack,
          palette = palette,
          aiClient = aiClient,
          primaryApiKey = primaryApiKey,
          secondaryApiKey = secondaryApiKey,
          onRecordMockAttempt = onRecordMockAttempt,
          modifier = Modifier.weight(1f),
        )
      } else if (tab == 3) {
        TimedCbtSimulatorContent(
          textScale = textScale,
          selectedExamTrack = selectedExamTrack,
          seenQuestionIds = seenQuestionIds,
          palette = palette,
          onRecordMockAttempt = onRecordMockAttempt,
          onMarkQuestionsSeen = onMarkQuestionsSeen,
          modifier = Modifier.weight(1f),
        )
      } else {
        AiPracticeStudioContent(
          textScale = textScale,
          selectedExamTrack = selectedExamTrack,
          seenQuestionIds = seenQuestionIds,
          palette = palette,
          aiClient = aiClient,
          primaryApiKey = primaryApiKey,
          secondaryApiKey = secondaryApiKey,
          onRecordMockAttempt = onRecordMockAttempt,
          onMarkQuestionsSeen = onMarkQuestionsSeen,
          modifier = Modifier.weight(1f),
        )
      }
    }
  }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun AiPracticeStudioContent(
  textScale: Float,
  selectedExamTrack: ExamTrack,
  seenQuestionIds: Set<String>,
  palette: ReaderThemePalette,
  aiClient: RealtimeAiStreamClient,
  primaryApiKey: String,
  secondaryApiKey: String,
  onRecordMockAttempt: (label: String, examCode: String, score: Float, maxScore: Float, accuracyPct: Int, negativeLoss: Float, correct: Int, total: Int) -> Unit,
  onMarkQuestionsSeen: (Set<String>) -> Unit,
  modifier: Modifier = Modifier,
) {
  val scope = rememberCoroutineScope()
  var selectedTopic by remember { mutableStateOf(QuizTopic.CORE_HR) }
  var selectedTrend by remember { mutableStateOf(QuizTrendPattern.MIXED) }
  var questionCount by remember { mutableIntStateOf(5) }
  var isGenerating by remember { mutableStateOf(false) }
  var statusMsg by remember { mutableStateOf("") }
  var mcqs by remember { mutableStateOf<List<AiGeneratedMcq>>(emptyList()) }
  val answers = remember { mutableStateMapOf<String, Int>() }
  var submitted by remember { mutableStateOf(false) }

  LazyColumn(
    verticalArrangement = Arrangement.spacedBy(10.dp),
    modifier = modifier.fillMaxWidth().padding(bottom = 16.dp),
  ) {
    item {
      Surface(
        shape = RoundedCornerShape(14.dp),
        color = palette.accentContainer.copy(alpha = 0.45f),
        modifier = Modifier.fillMaxWidth(),
      ) {
        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
          Text(
            text = "AI Topic & Trend Quiz Studio (${selectedExamTrack.shortLabel})",
            fontSize = (14f * textScale).sp,
            fontWeight = FontWeight.Bold,
            color = palette.onSurface,
          )
          Text(
            text = "Pick Subject (HR, GK/GS, Reasoning, Math, English) & Pattern (Past / Present / Future):",
            fontSize = (11.5f * textScale).sp,
            color = palette.onSurfaceMuted,
          )
          FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            QuizTopic.entries.forEach { topic ->
              FilterChip(
                selected = selectedTopic == topic,
                onClick = { selectedTopic = topic },
                label = { Text(topic.label, fontSize = 11.sp, maxLines = 1, softWrap = false) },
              )
            }
          }
          FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            QuizTrendPattern.entries.forEach { trend ->
              FilterChip(
                selected = selectedTrend == trend,
                onClick = { selectedTrend = trend },
                label = { Text(trend.label, fontSize = 11.sp, maxLines = 1, softWrap = false) },
              )
            }
            listOf(5, 10).forEach { cnt ->
              FilterChip(
                selected = questionCount == cnt,
                onClick = { questionCount = cnt },
                label = { Text("$cnt Qs", fontSize = 11.sp, maxLines = 1, softWrap = false) },
              )
            }
          }
          Button(
            enabled = !isGenerating,
            onClick = {
              scope.launch {
                isGenerating = true
                submitted = false
                answers.clear()
                statusMsg = "Generating $questionCount non-repeating ${selectedTopic.label} (${selectedTrend.label}) MCQs…"
                val seenTexts = HandbookQuizAndFlashcards.mcqs
                  .filter { it.id in seenQuestionIds }
                  .map { it.question }
                  .toSet()
                aiClient.generateTopicTrendQuiz(
                  topic = selectedTopic,
                  trendPattern = selectedTrend,
                  examTrackLabel = selectedExamTrack.label,
                  questionCount = questionCount,
                  primaryApiKey = primaryApiKey,
                  secondaryApiKey = secondaryApiKey,
                  excludeQuestions = seenTexts,
                ).onSuccess { generated ->
                  mcqs = generated
                  statusMsg = "Generated ${generated.size} fresh ${selectedTopic.label} MCQs!"
                }.onFailure { err ->
                  val fallback = HandbookQuizAndFlashcards.mcqs.filter { it.id !in seenQuestionIds }
                    .ifEmpty { HandbookQuizAndFlashcards.mcqs }
                    .shuffled()
                    .take(questionCount)
                    .map { AiGeneratedMcq(it.id, it.question, it.options, it.correctIndex, it.explanation) }
                  mcqs = fallback
                  statusMsg = "Offline fallback (${err.message ?: "no AI key"}) — loaded ${fallback.size} unseen MCQs."
                }
                isGenerating = false
              }
            },
            modifier = Modifier.fillMaxWidth(),
          ) {
            Text(
              text = if (isGenerating) "Generating AI Quiz…" else "Generate ${selectedTopic.label} Quiz",
              maxLines = 1,
              softWrap = false,
              overflow = TextOverflow.Ellipsis,
            )
          }
          if (statusMsg.isNotBlank()) {
            Text(statusMsg, fontSize = (11.5f * textScale).sp, color = palette.accent)
          }
        }
      }
    }

    items(mcqs.size) { idx ->
      val q = mcqs[idx]
      val chosen = answers[q.id]
      Surface(
        shape = RoundedCornerShape(12.dp),
        color = palette.surfaceVariant.copy(alpha = 0.55f),
        modifier = Modifier.fillMaxWidth(),
      ) {
        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) {
          Text(
            text = "${idx + 1}. ${q.question}",
            fontSize = (13f * textScale).sp,
            fontWeight = FontWeight.SemiBold,
          )
          q.options.forEachIndexed { optIdx, optText ->
            val isSelected = chosen == optIdx
            val isCorrect = submitted && optIdx == q.correctIndex
            val isWrong = submitted && isSelected && !isCorrect
            Surface(
              shape = RoundedCornerShape(8.dp),
              color = when {
                isCorrect -> palette.correctContainer
                isWrong -> palette.wrongContainer
                isSelected -> palette.accent.copy(alpha = 0.22f)
                else -> palette.surface
              },
              modifier = Modifier
                .fillMaxWidth()
                .clickable(enabled = !submitted) { answers[q.id] = optIdx },
            ) {
              val suffix = when {
                isCorrect -> "  ✓ Correct"
                isWrong -> "  ✗ Your Choice"
                else -> ""
              }
              Text(
                text = "$optText$suffix",
                fontSize = (12f * textScale).sp,
                color = when {
                  isCorrect -> palette.onCorrectContainer
                  isWrong -> palette.onWrongContainer
                  else -> palette.onSurface
                },
                modifier = Modifier.padding(10.dp),
              )
            }
          }
          if (submitted) {
            FormattedAiText(
              text = q.explanation,
              fontSize = (11.5f * textScale).sp,
              lineHeight = (16f * textScale).sp,
              color = palette.accent,
            )
          }
        }
      }
    }

    if (mcqs.isNotEmpty()) {
      item {
        val attempted = answers.size
        val correct = mcqs.count { answers[it.id] == it.correctIndex }
        val wrong = attempted - correct
        val negLoss = if (selectedExamTrack == ExamTrack.NTPC_CIL_AAI) 0f else wrong * 0.25f
        val netScore = (correct - negLoss).coerceAtLeast(0f)
        if (submitted) {
          Surface(
            shape = RoundedCornerShape(12.dp),
            color = palette.accentContainer,
            modifier = Modifier.fillMaxWidth(),
          ) {
            Text(
              text = "Saved to Analytics: $netScore/${mcqs.size} · $correct/$attempted correct (-$negLoss neg)",
              fontSize = (13f * textScale).sp,
              fontWeight = FontWeight.Bold,
              color = palette.onAccentContainer,
              modifier = Modifier.padding(12.dp),
            )
          }
        } else {
          Button(
            enabled = attempted > 0,
            onClick = {
              submitted = true
              val acc = ((correct * 100f) / attempted).toInt().coerceIn(0, 100)
              onMarkQuestionsSeen(answers.keys.toSet())
              onRecordMockAttempt(
                "AI ${selectedTopic.label}",
                selectedExamTrack.name,
                netScore,
                mcqs.size.toFloat(),
                acc,
                negLoss,
                correct,
                attempted,
              )
            },
            modifier = Modifier.fillMaxWidth(),
          ) {
            Text("Submit & Save to Analytics ($attempted/${mcqs.size})", maxLines = 1, softWrap = false)
          }
        }
      }
    }
  }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun TimedCbtSimulatorContent(
  textScale: Float,
  selectedExamTrack: ExamTrack,
  seenQuestionIds: Set<String>,
  palette: ReaderThemePalette,
  onRecordMockAttempt: (label: String, examCode: String, score: Float, maxScore: Float, accuracyPct: Int, negativeLoss: Float, correct: Int, total: Int) -> Unit,
  onMarkQuestionsSeen: (Set<String>) -> Unit,
  modifier: Modifier = Modifier,
) {
  var durationMinutes by remember { mutableIntStateOf(10) }
  var cbtStarted by remember { mutableStateOf(false) }
  var cbtSubmitted by remember { mutableStateOf(false) }
  var secondsLeft by remember { mutableIntStateOf(10 * 60) }
  var currentIdx by remember { mutableIntStateOf(0) }
  val answers = remember { mutableStateMapOf<String, Int>() }
  val markedForReview = remember { mutableStateMapOf<String, Boolean>() }
  val questions = remember(cbtStarted, seenQuestionIds) {
    val unseen = HandbookQuizAndFlashcards.mcqs.filter { it.id !in seenQuestionIds }
    (unseen.ifEmpty { HandbookQuizAndFlashcards.mcqs }).shuffled().take(15)
  }

  LaunchedEffect(cbtStarted, cbtSubmitted) {
    while (cbtStarted && !cbtSubmitted && secondsLeft > 0) {
      delay(1000L)
      secondsLeft--
      if (secondsLeft == 0) {
        cbtSubmitted = true
      }
    }
  }

  fun submitCbt() {
    if (cbtSubmitted) return
    cbtSubmitted = true
    val mode = if (selectedExamTrack == ExamTrack.NTPC_CIL_AAI) NegativeMarkingMode.ZERO_NEGATIVE else NegativeMarkingMode.PSU_QUARTER
    val summary = HandbookQuizAndFlashcards.scoreQuiz(questions, answers, mode)
    if (summary.attempted > 0) {
      onMarkQuestionsSeen(answers.keys.toSet())
      val negLoss = if (mode == NegativeMarkingMode.PSU_QUARTER) summary.wrong * 0.25f else 0f
      onRecordMockAttempt(
        "Timed CBT (${durationMinutes}m)",
        selectedExamTrack.name,
        summary.netScore.toFloat(),
        summary.maxScore.toFloat(),
        summary.accuracyPercent,
        negLoss,
        summary.correct,
        summary.attempted,
      )
    }
  }

  LazyColumn(
    verticalArrangement = Arrangement.spacedBy(10.dp),
    modifier = modifier.fillMaxWidth().padding(bottom = 16.dp),
  ) {
    if (!cbtStarted) {
      item {
        Surface(
          shape = RoundedCornerShape(14.dp),
          color = palette.accentContainer,
          modifier = Modifier.fillMaxWidth(),
        ) {
          Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(
              text = "Timed CBT Exam Simulator (${selectedExamTrack.shortLabel})",
              fontSize = (14.5f * textScale).sp,
              fontWeight = FontWeight.Bold,
              color = palette.onAccentContainer,
            )
            Text(
              text = "${questions.size} unseen questions · Mark-for-Review palette · Auto-saves to Analytics.",
              fontSize = (12f * textScale).sp,
              color = palette.onAccentContainer,
            )
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
              listOf(10, 20, 45).forEach { mins ->
                FilterChip(
                  selected = durationMinutes == mins,
                  onClick = { durationMinutes = mins },
                  label = { Text("${mins}m Clock", maxLines = 1, softWrap = false) },
                )
              }
            }
            Button(
              onClick = {
                answers.clear()
                markedForReview.clear()
                currentIdx = 0
                cbtSubmitted = false
                secondsLeft = durationMinutes * 60
                cbtStarted = true
              },
              modifier = Modifier.fillMaxWidth(),
            ) {
              Text("Start ${durationMinutes}-Min CBT", maxLines = 1, softWrap = false)
            }
          }
        }
      }
    } else {
      item {
        val mm = secondsLeft / 60
        val ss = secondsLeft % 60
        Surface(
          shape = RoundedCornerShape(12.dp),
          color = palette.surfaceVariant,
          modifier = Modifier.fillMaxWidth(),
        ) {
          Row(
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(12.dp),
          ) {
            Text(
              text = "Time Left: %02d:%02d".format(mm, ss),
              fontSize = (14f * textScale).sp,
              fontWeight = FontWeight.Bold,
              color = palette.accent,
            )
            Text(
              text = "Answered ${answers.size}/${questions.size} · Review ${markedForReview.count { it.value }}",
              fontSize = (11.5f * textScale).sp,
              color = palette.onSurfaceMuted,
            )
          }
        }
      }
      item {
        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
          questions.forEachIndexed { idx, q ->
            val answered = answers.containsKey(q.id)
            val review = markedForReview[q.id] == true
            val label = buildString {
              append("${idx + 1}")
              if (review) append("*")
              else if (answered) append("✓")
            }
            FilterChip(
              selected = idx == currentIdx,
              onClick = { currentIdx = idx },
              label = { Text(label, fontSize = 11.sp, maxLines = 1, softWrap = false) },
            )
          }
        }
      }
      val q = questions[currentIdx.coerceIn(0, questions.lastIndex)]
      val chosen = answers[q.id]
      item {
        Surface(
          shape = RoundedCornerShape(12.dp),
          color = palette.surfaceVariant.copy(alpha = 0.55f),
          modifier = Modifier.fillMaxWidth(),
        ) {
          Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(
              text = "Q.${currentIdx + 1}/${questions.size}: ${q.question}",
              fontSize = (13.5f * textScale).sp,
              fontWeight = FontWeight.SemiBold,
            )
            q.options.forEachIndexed { optIdx, optText ->
              val isSelected = chosen == optIdx
              val isCorrect = cbtSubmitted && optIdx == q.correctIndex
              val isWrong = cbtSubmitted && isSelected && !isCorrect
              Surface(
                shape = RoundedCornerShape(8.dp),
                color = when {
                  isCorrect -> palette.correctContainer
                  isWrong -> palette.wrongContainer
                  isSelected -> palette.accent.copy(alpha = 0.22f)
                  else -> palette.surface
                },
                modifier = Modifier
                  .fillMaxWidth()
                  .clickable(enabled = !cbtSubmitted) { answers[q.id] = optIdx },
              ) {
                val suffix = when {
                  isCorrect -> "  ✓ Correct"
                  isWrong -> "  ✗ Your Choice"
                  else -> ""
                }
                Text(
                  text = "$optText$suffix",
                  fontSize = (12f * textScale).sp,
                  color = when {
                    isCorrect -> palette.onCorrectContainer
                    isWrong -> palette.onWrongContainer
                    else -> palette.onSurface
                  },
                  modifier = Modifier.padding(10.dp),
                )
              }
            }
            if (cbtSubmitted) {
              FormattedAiText(
                text = "p.${q.pageNumber}: ${q.explanation}",
                fontSize = (11.5f * textScale).sp,
                lineHeight = (16f * textScale).sp,
                color = palette.accent,
              )
            }
          }
        }
      }
      item {
        Row(
          horizontalArrangement = Arrangement.spacedBy(8.dp),
          modifier = Modifier.fillMaxWidth().height(IntrinsicSize.Min),
        ) {
          OutlinedButton(
            enabled = currentIdx > 0,
            onClick = { currentIdx-- },
            modifier = Modifier.weight(1f).fillMaxHeight(),
          ) {
            Text("Prev", maxLines = 1, softWrap = false)
          }
          OutlinedButton(
            enabled = !cbtSubmitted,
            onClick = { markedForReview[q.id] = !(markedForReview[q.id] ?: false) },
            modifier = Modifier.weight(1f).fillMaxHeight(),
          ) {
            Text(if (markedForReview[q.id] == true) "Unmark" else "Review*", maxLines = 1, softWrap = false)
          }
          Button(
            onClick = {
              if (currentIdx < questions.lastIndex) currentIdx++ else submitCbt()
            },
            modifier = Modifier.weight(1f).fillMaxHeight(),
          ) {
            Text(if (currentIdx < questions.lastIndex) "Next" else "Submit", maxLines = 1, softWrap = false)
          }
        }
      }
      if (!cbtSubmitted) {
        item {
          OutlinedButton(onClick = { submitCbt() }, modifier = Modifier.fillMaxWidth()) {
            Text("Finish & Grade CBT Now", maxLines = 1, softWrap = false)
          }
        }
      } else {
        item {
          val mode = if (selectedExamTrack == ExamTrack.NTPC_CIL_AAI) NegativeMarkingMode.ZERO_NEGATIVE else NegativeMarkingMode.PSU_QUARTER
          val summary = HandbookQuizAndFlashcards.scoreQuiz(questions, answers, mode)
          Surface(
            shape = RoundedCornerShape(12.dp),
            color = palette.accentContainer,
            modifier = Modifier.fillMaxWidth(),
          ) {
            Text(
              text = "CBT Saved: ${summary.netScore}/${summary.maxScore} · ${summary.correct}/${summary.attempted} correct (${summary.accuracyPercent}%)",
              fontSize = (13f * textScale).sp,
              fontWeight = FontWeight.Bold,
              color = palette.onAccentContainer,
              modifier = Modifier.padding(12.dp),
            )
          }
          Spacer(Modifier.height(6.dp))
          Button(onClick = { cbtStarted = false }, modifier = Modifier.fillMaxWidth()) {
            Text("New Timed CBT", maxLines = 1, softWrap = false)
          }
        }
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
  aiClient: RealtimeAiStreamClient,
  primaryApiKey: String,
  secondaryApiKey: String,
  onRecordMockAttempt: (label: String, examCode: String, score: Float, maxScore: Float, accuracyPct: Int, negativeLoss: Float, correct: Int, total: Int) -> Unit,
  modifier: Modifier = Modifier,
) {
  val scope = rememberCoroutineScope()
  var reattemptMode by remember { mutableStateOf(false) }
  var recoverySubmitted by remember { mutableStateOf(false) }
  var baselineLogged by remember { mutableStateOf(false) }
  val recoveryAnswers = remember { mutableStateMapOf<Int, Int>() }
  val aiExplanations = remember { mutableStateMapOf<Int, String>() }
  var loadingAiQ by remember { mutableStateOf<Int?>(null) }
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
                  ExamTrack.CONCOR.name,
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
            val isCorrect = if (!reattemptMode) optIdx == item.correctIndex else (recoverySubmitted && optIdx == item.correctIndex)
            val isWrong = if (!reattemptMode) optIdx == item.userChosenIndex else (recoverySubmitted && reattemptChosen == optIdx && optIdx != item.correctIndex)
            val bgColor = when {
              isCorrect -> palette.correctContainer
              isWrong -> palette.wrongContainer
              reattemptMode && reattemptChosen == optIdx -> palette.accent.copy(alpha = 0.2f)
              else -> palette.surface
            }
            val fgColor = when {
              isCorrect -> palette.onCorrectContainer
              isWrong -> palette.onWrongContainer
              else -> palette.onSurface
            }
            val suffix = when {
              isCorrect -> "  ✓ Correct"
              isWrong -> "  ✗ Your Choice"
              else -> ""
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
                color = fgColor,
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
              )
            }
          }
          if (!reattemptMode || recoverySubmitted) {
            FormattedAiText(
              text = item.explanation,
              fontSize = (11.5f * textScale).sp,
              lineHeight = (16f * textScale).sp,
              color = palette.accent,
            )
            val aiExp = aiExplanations[item.qNumber]
            if (aiExp != null) {
              FormattedAiText(
                text = "AI Coach: $aiExp",
                fontSize = (11.5f * textScale).sp,
                lineHeight = (16f * textScale).sp,
                color = palette.onSurface,
              )
            } else {
              OutlinedButton(
                enabled = loadingAiQ != item.qNumber,
                onClick = {
                  scope.launch {
                    loadingAiQ = item.qNumber
                    aiExplanations[item.qNumber] = aiClient.explainMcqWithAi(
                      question = item.question,
                      correctOption = item.options[item.correctIndex],
                      chosenOption = item.userChosenIndex?.let { item.options.getOrNull(it) },
                      examTrackLabel = selectedExamTrack.label,
                      primaryApiKey = primaryApiKey,
                      secondaryApiKey = secondaryApiKey,
                    ).getOrElse { it.message ?: "Add API key in Settings for AI Explain." }
                    loadingAiQ = null
                  }
                },
              ) {
                Text(
                  text = if (loadingAiQ == item.qNumber) "Explaining…" else "AI Explain (BHEL/CONCOR)",
                  fontSize = 11.sp,
                  maxLines = 1,
                  softWrap = false,
                )
              }
            }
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
