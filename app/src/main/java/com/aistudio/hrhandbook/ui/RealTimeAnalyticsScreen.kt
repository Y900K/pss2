package com.aistudio.hrhandbook.ui

import androidx.compose.foundation.Canvas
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.aistudio.hrhandbook.data.ExamTrack
import com.aistudio.hrhandbook.data.HandbookPart
import com.aistudio.hrhandbook.data.HandbookTocAndSearchIndex
import com.aistudio.hrhandbook.data.MockHistoryPoint
import com.aistudio.hrhandbook.data.ReaderPreferencesState
import com.aistudio.hrhandbook.intel.DailyPsuIntelPrompt
import java.time.LocalDate
import kotlin.math.roundToInt

/**
 * Full-screen Real-Time Charts, Score Trend Graphs, Multi-Exam Blueprint Comparison
 * & Live Target Countdown Analytics Studio.
 */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun RealTimeAnalyticsScreen(
  state: ReaderPreferencesState,
  palette: ReaderThemePalette,
  onOpenSidebar: () -> Unit,
  onExamTrackChange: (ExamTrack) -> Unit,
  onLogMockAttempt: (label: String, examCode: String, score: Float, maxScore: Float, wrongCount: Int, totalAttempted: Int) -> Unit,
) {
  var showLogDialog by remember { mutableStateOf(false) }
  val countdowns = remember { DailyPsuIntelPrompt.computeTargetCountdowns(LocalDate.now()) }
  val filteredHistory = remember(state.mockHistory, state.selectedExamTrack) {
    if (state.selectedExamTrack == ExamTrack.ALL) {
      state.mockHistory
    } else {
      state.mockHistory.filter { it.examCode == state.selectedExamTrack.name }
    }
  }

  val avgPct = remember(filteredHistory) {
    if (filteredHistory.isEmpty()) 0 else {
      filteredHistory.map { ((it.score / it.maxScore) * 100f).coerceIn(0f, 100f) }.average().roundToInt()
    }
  }
  val avgNegLoss = remember(filteredHistory) {
    if (filteredHistory.isEmpty()) 0f else filteredHistory.map { it.negativeLoss }.average().toFloat()
  }

  Surface(
    color = palette.background,
    contentColor = palette.onSurface,
    modifier = Modifier
      .fillMaxSize()
      .statusBarsPadding()
      .navigationBarsPadding(),
  ) {
    Column(modifier = Modifier.fillMaxSize()) {
      TopAppBar(
        windowInsets = WindowInsets(0, 0, 0, 0),
        colors = TopAppBarDefaults.topAppBarColors(
          containerColor = palette.surface,
          titleContentColor = palette.onSurface,
        ),
        navigationIcon = {
          IconButton(onClick = onOpenSidebar) {
            Icon(Icons.Default.Menu, contentDescription = "Open Sidebar")
          }
        },
        title = {
          Text(
            text = "Real-Time Analytics & Graphs",
            fontSize = 18.sp,
            fontWeight = FontWeight.Bold,
            maxLines = 1,
            softWrap = false,
            overflow = TextOverflow.Ellipsis,
          )
        },
        actions = {
          TextButton(onClick = { showLogDialog = true }) {
            Icon(Icons.Default.Add, contentDescription = null, tint = palette.accent)
            Spacer(Modifier.width(4.dp))
            Text("Log Mock", maxLines = 1, softWrap = false, color = palette.accent)
          }
        },
      )

      LazyColumn(
        verticalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier
          .fillMaxSize()
          .padding(horizontal = 16.dp, vertical = 12.dp),
      ) {
        // Multi-Exam Selector Strip
        item {
          FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            ExamTrack.entries.forEach { track ->
              FilterChip(
                selected = state.selectedExamTrack == track,
                onClick = { onExamTrackChange(track) },
                label = { Text(track.shortLabel, fontSize = 11.sp, maxLines = 1, softWrap = false) },
              )
            }
          }
        }

        // Top 3 Equal-Height KPI Tiles
        item {
          Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.fillMaxWidth().height(IntrinsicSize.Min),
          ) {
            AnalyticsKpiCard(
              label = "Pages Read",
              value = "${state.readPagesCount}/30",
              palette = palette,
              modifier = Modifier.weight(1f).fillMaxHeight(),
            )
            AnalyticsKpiCard(
              label = "Avg Score %",
              value = if (filteredHistory.isEmpty()) "${state.quizAccuracyPercent}%" else "$avgPct%",
              palette = palette,
              modifier = Modifier.weight(1f).fillMaxHeight(),
            )
            AnalyticsKpiCard(
              label = "Avg Neg Loss",
              value = String.format("-%.2f", avgNegLoss),
              palette = palette,
              modifier = Modifier.weight(1f).fillMaxHeight(),
            )
          }
        }

        // 1. Live Canvas Score Trend Line Graph
        item {
          Surface(
            shape = RoundedCornerShape(16.dp),
            color = palette.surface,
            tonalElevation = 1.dp,
            modifier = Modifier.fillMaxWidth(),
          ) {
            Column(modifier = Modifier.padding(14.dp)) {
              Row(
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth(),
              ) {
                Text(
                  text = "Live CBT Score Trend (${filteredHistory.size} runs)",
                  fontSize = 14.sp,
                  fontWeight = FontWeight.Bold,
                  modifier = Modifier.weight(1f),
                  maxLines = 1,
                  overflow = TextOverflow.Ellipsis,
                )
                Spacer(Modifier.width(8.dp))
                Text(
                  text = state.selectedExamTrack.shortLabel,
                  fontSize = 11.sp,
                  color = palette.accent,
                  maxLines = 1,
                  softWrap = false,
                )
              }
              Spacer(Modifier.height(10.dp))
              ScoreTrendLineCanvas(points = filteredHistory, palette = palette)
              Spacer(Modifier.height(6.dp))
              Text(
                text = if (filteredHistory.isEmpty()) {
                  "Complete a Practice Quiz or tap '+ Log Mock' to plot real-time score trends."
                } else {
                  val last = filteredHistory.last()
                  "Latest: ${last.label} (${last.score}/${last.maxScore} · ${last.accuracyPct}%)"
                },
                fontSize = 11.sp,
                color = palette.onSurfaceMuted,
              )
            }
          }
        }

        // 2. Real-Time Handbook Part A-E Coverage Bar Graph
        item {
          Surface(
            shape = RoundedCornerShape(16.dp),
            color = palette.surface,
            tonalElevation = 1.dp,
            modifier = Modifier.fillMaxWidth(),
          ) {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.padding(14.dp)) {
              Text("Handbook Coverage by Part (A–E)", fontSize = 14.sp, fontWeight = FontWeight.Bold)
              HandbookPart.entries.forEach { part ->
                val partPages = HandbookTocAndSearchIndex.pages.filter { it.part == part }
                val readInPart = partPages.count { (it.pageNumber - 1) in state.readPages }
                val ratio = if (partPages.isEmpty()) 0f else readInPart.toFloat() / partPages.size
                PartProgressBarRow(
                  label = "Part ${part.code} · ${part.title}",
                  fraction = ratio,
                  countLabel = "$readInPart/${partPages.size}p",
                  palette = palette,
                )
              }
            }
          }
        }

        // 3. Multi-Exam Blueprint Comparison Graph (All Exams)
        item {
          Surface(
            shape = RoundedCornerShape(16.dp),
            color = palette.surface,
            tonalElevation = 1.dp,
            modifier = Modifier.fillMaxWidth(),
          ) {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.padding(14.dp)) {
              Text("All PSU HR Exam Blueprints (HR vs General)", fontSize = 14.sp, fontWeight = FontWeight.Bold)
              ExamBlueprintBar("BHEL ET/ST (240Q · -0.25)", 120f / 240f, "50% HR · 50% Gen", palette)
              ExamBlueprintBar("CWC AM/JE (200Q · -0.25)", 65f / 200f, "33% Prof · 67% Apt", palette)
              ExamBlueprintBar("CONCOR MT (100Q · -0.25)", 50f / 100f, "50% HR · 50% Apt", palette)
              ExamBlueprintBar("Coal India MT (200Q · 0 Neg)", 100f / 200f, "50% HR · 50% Gen", palette)
              ExamBlueprintBar("AAI JE HR (120Q · 0 Neg)", 60f / 120f, "50% HR · 50% Gen", palette)
            }
          }
        }

        // 4. Live Target Exam Countdowns
        items(countdowns, key = { "${it.organization}_${it.role}" }) { item ->
          Surface(
            shape = RoundedCornerShape(12.dp),
            color = palette.surfaceVariant,
            modifier = Modifier.fillMaxWidth(),
          ) {
            Column(modifier = Modifier.padding(12.dp)) {
              Row(
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth(),
              ) {
                Text(
                  text = "${item.organization} — ${item.role}",
                  fontSize = 13.sp,
                  fontWeight = FontWeight.SemiBold,
                  modifier = Modifier.weight(1f),
                  maxLines = 1,
                  overflow = TextOverflow.Ellipsis,
                )
                Spacer(Modifier.width(8.dp))
                Text(
                  text = item.statusLabel,
                  fontSize = 11.sp,
                  fontWeight = FontWeight.Bold,
                  color = palette.accent,
                  maxLines = 1,
                  softWrap = false,
                )
              }
              Text(item.milestone, fontSize = 11.sp, color = palette.onSurfaceMuted)
            }
          }
        }
      }
    }
  }

  if (showLogDialog) {
    LogMockDialog(
      defaultTrack = state.selectedExamTrack,
      onDismiss = { showLogDialog = false },
      onSave = { label, track, score, maxScore, wrong, total ->
        onLogMockAttempt(label, track.name, score, maxScore, wrong, total)
        showLogDialog = false
      },
    )
  }
}

@Composable
private fun AnalyticsKpiCard(
  label: String,
  value: String,
  palette: ReaderThemePalette,
  modifier: Modifier = Modifier,
) {
  Surface(shape = RoundedCornerShape(14.dp), color = palette.surfaceVariant, modifier = modifier) {
    Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.SpaceBetween) {
      Text(label, fontSize = 11.sp, color = palette.onSurfaceMuted, maxLines = 1, softWrap = false, overflow = TextOverflow.Ellipsis)
      Spacer(Modifier.height(4.dp))
      Text(value, fontSize = 17.sp, fontWeight = FontWeight.Bold, color = palette.accent, maxLines = 1, softWrap = false)
    }
  }
}

@Composable
private fun ScoreTrendLineCanvas(points: List<MockHistoryPoint>, palette: ReaderThemePalette) {
  val lineColor = palette.accent
  val gridColor = palette.divider
  Canvas(
    modifier = Modifier
      .fillMaxWidth()
      .height(145.dp),
  ) {
    val w = size.width
    val h = size.height
    val padX = 16f
    val padY = 14f
    val chartW = (w - padX * 2).coerceAtLeast(1f)
    val chartH = (h - padY * 2).coerceAtLeast(1f)

    // 25%, 50%, 75%, 100% horizontal gridlines
    listOf(0f, 0.25f, 0.5f, 0.75f, 1f).forEach { frac ->
      val y = padY + chartH * (1f - frac)
      drawLine(gridColor, Offset(padX, y), Offset(w - padX, y), strokeWidth = 1.5f)
    }

    if (points.isEmpty()) return@Canvas

    val normalized = points.map { ((it.score / it.maxScore) * 100f).coerceIn(0f, 100f) / 100f }
    val stepX = if (normalized.size == 1) 0f else chartW / (normalized.size - 1)
    val path = Path()
    val coords = normalized.mapIndexed { idx, pct ->
      val x = if (normalized.size == 1) padX + chartW / 2f else padX + idx * stepX
      val y = padY + chartH * (1f - pct)
      Offset(x, y)
    }
    coords.forEachIndexed { idx, pt ->
      if (idx == 0) path.moveTo(pt.x, pt.y) else path.lineTo(pt.x, pt.y)
    }
    if (coords.size >= 2) {
      drawPath(path, color = lineColor, style = Stroke(width = 5f, cap = StrokeCap.Round))
    }
    coords.forEach { pt ->
      drawCircle(color = lineColor, radius = 9f, center = pt)
      drawCircle(color = Color.White, radius = 4f, center = pt)
    }
  }
}

@Composable
private fun PartProgressBarRow(
  label: String,
  fraction: Float,
  countLabel: String,
  palette: ReaderThemePalette,
) {
  Column {
    Row(
      horizontalArrangement = Arrangement.SpaceBetween,
      modifier = Modifier.fillMaxWidth(),
    ) {
      Text(label, fontSize = 12.sp, fontWeight = FontWeight.Medium, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
      Spacer(Modifier.width(8.dp))
      Text(countLabel, fontSize = 11.sp, color = palette.accent, maxLines = 1, softWrap = false)
    }
    Spacer(Modifier.height(4.dp))
    val barColor = palette.accent
    val trackColor = palette.surfaceVariant
    Canvas(modifier = Modifier.fillMaxWidth().height(10.dp)) {
      drawRect(color = trackColor, size = size)
      drawRect(color = barColor, size = Size(size.width * fraction.coerceIn(0f, 1f), size.height))
    }
  }
}

@Composable
private fun ExamBlueprintBar(
  title: String,
  hrFraction: Float,
  splitLabel: String,
  palette: ReaderThemePalette,
) {
  Column {
    Row(horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
      Text(title, fontSize = 12.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
      Spacer(Modifier.width(6.dp))
      Text(splitLabel, fontSize = 11.sp, color = palette.onSurfaceMuted, maxLines = 1, softWrap = false)
    }
    Spacer(Modifier.height(3.dp))
    val hrColor = palette.accent
    val genColor = palette.accentContainer
    Canvas(modifier = Modifier.fillMaxWidth().height(9.dp)) {
      drawRect(color = genColor, size = size)
      drawRect(color = hrColor, size = Size(size.width * hrFraction.coerceIn(0f, 1f), size.height))
    }
  }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun LogMockDialog(
  defaultTrack: ExamTrack,
  onDismiss: () -> Unit,
  onSave: (label: String, track: ExamTrack, score: Float, maxScore: Float, wrongCount: Int, totalAttempted: Int) -> Unit,
) {
  var track by remember { mutableStateOf(if (defaultTrack == ExamTrack.ALL) ExamTrack.BHEL else defaultTrack) }
  var label by remember { mutableStateOf("${track.shortLabel} Mock") }
  var scoreStr by remember { mutableStateOf("") }
  var wrongStr by remember { mutableStateOf("0") }
  var attemptedStr by remember { mutableStateOf(track.totalQuestions.toString()) }

  AlertDialog(
    onDismissRequest = onDismiss,
    title = { Text("Log CBT Mock Score") },
    text = {
      Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
          ExamTrack.entries.filter { it != ExamTrack.ALL }.forEach { t ->
            FilterChip(
              selected = track == t,
              onClick = {
                track = t
                label = "${t.shortLabel} Mock"
                attemptedStr = t.totalQuestions.toString()
              },
              label = { Text(t.shortLabel, maxLines = 1, softWrap = false) },
            )
          }
        }
        OutlinedTextField(value = label, onValueChange = { label = it }, label = { Text("Mock Label") }, singleLine = true)
        OutlinedTextField(value = scoreStr, onValueChange = { scoreStr = it }, label = { Text("Net Score (out of ${track.totalQuestions})") }, singleLine = true)
        OutlinedTextField(value = wrongStr, onValueChange = { wrongStr = it }, label = { Text("Wrong Answers") }, singleLine = true)
        OutlinedTextField(value = attemptedStr, onValueChange = { attemptedStr = it }, label = { Text("Total Attempted") }, singleLine = true)
      }
    },
    confirmButton = {
      Button(
        onClick = {
          val score = scoreStr.toFloatOrNull() ?: 0f
          val wrong = wrongStr.toIntOrNull() ?: 0
          val attempted = attemptedStr.toIntOrNull() ?: track.totalQuestions
          onSave(label, track, score, track.totalQuestions.toFloat(), wrong, attempted)
        },
      ) { Text("Save") }
    },
    dismissButton = {
      OutlinedButton(onClick = onDismiss) { Text("Cancel") }
    },
  )
}
