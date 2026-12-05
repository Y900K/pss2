package com.aistudio.hrhandbook.ui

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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.filled.Analytics
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material.icons.filled.Quiz
import androidx.compose.material.icons.filled.Radar
import androidx.compose.material.icons.filled.School
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.aistudio.hrhandbook.data.ExamTrack
import com.aistudio.hrhandbook.data.HandbookQuizAndFlashcards
import com.aistudio.hrhandbook.data.HandbookTocAndSearchIndex
import com.aistudio.hrhandbook.data.ReaderPreferencesState
import com.aistudio.hrhandbook.intel.DailyPsuIntelPrompt
import java.time.LocalDate
import kotlin.math.roundToInt

/**
 * Adaptive "1-Tap Continue" Command Center Home screen connecting PDF reading,
 * live exam countdowns, 3D Syllabus, Practice/CONCOR Key, Analytics & Bookmark Review.
 */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun CommandCenterScreen(
  state: ReaderPreferencesState,
  activePageIndex: Int,
  totalPages: Int,
  palette: ReaderThemePalette,
  onOpenSidebar: () -> Unit,
  onContinueReading: (Int) -> Unit,
  onOpenVisuals: () -> Unit,
  onOpenChatbot: () -> Unit,
  onNavigate: (AppDestination) -> Unit,
  onExamTrackChange: (ExamTrack) -> Unit,
) {
  val section = remember(activePageIndex) {
    HandbookTocAndSearchIndex.sectionForPageIndex(activePageIndex)
  }
  val countdowns = remember { DailyPsuIntelPrompt.computeTargetCountdowns(LocalDate.now()) }
  val nextDated = remember(countdowns) { countdowns.firstOrNull { (it.daysRemaining ?: -1L) >= 0L } }
  val readRatio = (state.readPagesCount / HandbookTocAndSearchIndex.TOTAL_PAGES.toFloat()).coerceIn(0f, 1f)
  val totalPresetMcqs = HandbookQuizAndFlashcards.mcqs.size
  val unseenCount = (totalPresetMcqs - state.seenQuestionIds.count { id ->
    HandbookQuizAndFlashcards.mcqs.any { it.id == id }
  }).coerceAtLeast(0)

  val bookmarkedList = remember(state.bookmarks) { state.bookmarks.sorted() }
  var reviewIdx by remember { mutableIntStateOf(0) }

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
          Column {
            Text(
              text = "HR Handbook 2026",
              fontSize = 18.sp,
              fontWeight = FontWeight.Bold,
              maxLines = 1,
              softWrap = false,
              overflow = TextOverflow.Ellipsis,
            )
            Text(
              text = "${state.selectedExamTrack.shortLabel} · Command Center",
              fontSize = 11.sp,
              color = palette.onSurfaceMuted,
              maxLines = 1,
              softWrap = false,
              overflow = TextOverflow.Ellipsis,
            )
          }
        },
        actions = {
          IconButton(onClick = onOpenChatbot) {
            Icon(Icons.Default.AutoAwesome, contentDescription = "AI Tutor", tint = palette.accent)
          }
        },
      )

      LazyColumn(
        verticalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier
          .fillMaxSize()
          .padding(horizontal = 16.dp, vertical = 10.dp),
      ) {
        // 1. Hero 1-Tap Continue Reading Card (with subtle 3D depth)
        item {
          Surface(
            shape = RoundedCornerShape(18.dp),
            color = palette.accentContainer,
            tonalElevation = 3.dp,
            shadowElevation = 4.dp,
            modifier = Modifier
              .fillMaxWidth()
              .graphicsLayer {
                rotationX = 2.5f
                cameraDistance = 16f * density
              },
          ) {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.padding(16.dp)) {
              FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp),
              ) {
                CompactBadge("BHEL ET (HR): APPLIED", palette)
                CompactBadge("CWC PG: APPLIED", palette)
                CompactBadge("CONCOR: 49.25", palette)
              }
              Row(
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth(),
              ) {
                Text(
                  text = "Resume Reading · p.${activePageIndex + 1}/$totalPages",
                  fontSize = 16.sp,
                  fontWeight = FontWeight.Bold,
                  color = palette.onAccentContainer,
                  modifier = Modifier.weight(1f),
                  maxLines = 1,
                  overflow = TextOverflow.Ellipsis,
                )
                CompactBadge("${(readRatio * 100).roundToInt()}% Read", palette)
              }
              Text(
                text = "${section?.code ?: "Roadmap"}: ${section?.title ?: "Master Roadmap & Overview"}",
                fontSize = 12.5.sp,
                color = palette.onAccentContainer,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
              )
              LinearProgressIndicator(
                progress = { readRatio },
                modifier = Modifier.fillMaxWidth().height(7.dp),
              )
              Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth().height(IntrinsicSize.Min),
              ) {
                Button(
                  onClick = { onContinueReading(activePageIndex) },
                  modifier = Modifier.weight(1f).fillMaxHeight(),
                ) {
                  Text("Read", maxLines = 1, softWrap = false)
                }
                OutlinedButton(
                  onClick = onOpenVisuals,
                  modifier = Modifier.weight(1f).fillMaxHeight(),
                ) {
                  Text("Visuals", maxLines = 1, softWrap = false)
                }
                OutlinedButton(
                  onClick = onOpenChatbot,
                  modifier = Modifier.weight(1f).fillMaxHeight(),
                ) {
                  Text("AI Tutor", maxLines = 1, softWrap = false)
                }
              }
            }
          }
        }

        // 2. Exam Track Switcher + Readiness Strip
        item {
          Surface(
            shape = RoundedCornerShape(16.dp),
            color = palette.surface,
            tonalElevation = 1.dp,
            modifier = Modifier.fillMaxWidth(),
          ) {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.padding(14.dp)) {
              FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
              ) {
                ExamTrack.entries.forEach { track ->
                  FilterChip(
                    selected = state.selectedExamTrack == track,
                    onClick = { onExamTrackChange(track) },
                    label = {
                      Text(track.shortLabel, fontSize = 11.sp, maxLines = 1, softWrap = false, overflow = TextOverflow.Ellipsis)
                    },
                  )
                }
              }
              Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth().height(IntrinsicSize.Min),
              ) {
                HomeStatTile(
                  label = nextDated?.organization ?: "PSU Target",
                  value = nextDated?.statusLabel ?: "Active",
                  palette = palette,
                  modifier = Modifier.weight(1f).fillMaxHeight(),
                )
                HomeStatTile(
                  label = "Accuracy",
                  value = "${state.quizAccuracyPercent}%",
                  palette = palette,
                  modifier = Modifier.weight(1f).fillMaxHeight(),
                )
                HomeStatTile(
                  label = "Streak",
                  value = "${state.studyStreakDays}d",
                  palette = palette,
                  modifier = Modifier.weight(1f).fillMaxHeight(),
                )
              }
            }
          }
        }

        // 3. 2x2 Connected Study Grid
        item {
          Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(
              horizontalArrangement = Arrangement.spacedBy(10.dp),
              modifier = Modifier.fillMaxWidth().height(IntrinsicSize.Min),
            ) {
              HomeActionTile(
                title = "Practice & CBT",
                subtitle = "$unseenCount/$totalPresetMcqs unseen · CONCOR Key",
                icon = Icons.Default.Quiz,
                palette = palette,
                onClick = { onNavigate(AppDestination.PRACTICE_ARENA) },
                modifier = Modifier.weight(1f).fillMaxHeight(),
              )
              HomeActionTile(
                title = "3D Syllabus 240Q",
                subtitle = "Core HR I–IX · General 120Q",
                icon = Icons.Default.School,
                palette = palette,
                onClick = { onNavigate(AppDestination.SYLLABUS_3D) },
                modifier = Modifier.weight(1f).fillMaxHeight(),
              )
            }
            Row(
              horizontalArrangement = Arrangement.spacedBy(10.dp),
              modifier = Modifier.fillMaxWidth().height(IntrinsicSize.Min),
            ) {
              HomeActionTile(
                title = "Analytics & YT",
                subtitle = "${state.mockHistory.size} mocks · Forecasts",
                icon = Icons.Default.Analytics,
                palette = palette,
                onClick = { onNavigate(AppDestination.ANALYTICS_CHARTS) },
                modifier = Modifier.weight(1f).fillMaxHeight(),
              )
              HomeActionTile(
                title = "Daily PSU Intel",
                subtitle = state.savedBriefing?.openingLine?.take(32) ?: "08:00 AM Scan Ready",
                icon = Icons.Default.Radar,
                palette = palette,
                onClick = { onNavigate(AppDestination.DAILY_INTEL) },
                modifier = Modifier.weight(1f).fillMaxHeight(),
              )
            }
          }
        }

        // 4. Bookmark & Note Quick Spaced-Repetition Feed
        item {
          Surface(
            shape = RoundedCornerShape(16.dp),
            color = palette.surfaceVariant.copy(alpha = 0.55f),
            modifier = Modifier.fillMaxWidth(),
          ) {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.padding(14.dp)) {
              Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth(),
              ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                  Icon(Icons.Default.Bookmark, contentDescription = null, tint = palette.accent)
                  Spacer(Modifier.width(6.dp))
                  Text(
                    text = "Bookmark & Note Recall (${bookmarkedList.size})",
                    fontSize = 13.5.sp,
                    fontWeight = FontWeight.Bold,
                  )
                }
                if (bookmarkedList.isNotEmpty()) {
                  CompactBadge("${(reviewIdx % bookmarkedList.size) + 1}/${bookmarkedList.size}", palette)
                }
              }
              if (bookmarkedList.isEmpty()) {
                Text(
                  text = "Bookmark tricky handbook pages or save notes in the Sidebar to auto-build your 15-min daily recall deck.",
                  fontSize = 12.sp,
                  color = palette.onSurfaceMuted,
                )
              } else {
                val pageIdx = bookmarkedList[reviewIdx % bookmarkedList.size]
                val sec = HandbookTocAndSearchIndex.sectionForPageIndex(pageIdx)
                val note = state.pageNotes[pageIdx].orEmpty()
                Text(
                  text = "p.${pageIdx + 1} (${sec?.code ?: "Handbook"}: ${sec?.title ?: ""})",
                  fontSize = 12.5.sp,
                  fontWeight = FontWeight.SemiBold,
                  color = palette.accent,
                )
                if (note.isNotBlank()) {
                  Text("Note: $note", fontSize = 12.sp, color = palette.onSurface)
                } else {
                  Text(
                    text = HandbookTocAndSearchIndex.getPageContextForAi(pageIdx).take(140) + "…",
                    fontSize = 11.5.sp,
                    color = palette.onSurfaceMuted,
                  )
                }
                Row(
                  horizontalArrangement = Arrangement.spacedBy(8.dp),
                  modifier = Modifier.fillMaxWidth().height(IntrinsicSize.Min),
                ) {
                  OutlinedButton(
                    onClick = { onContinueReading(pageIdx) },
                    modifier = Modifier.weight(1f).fillMaxHeight(),
                  ) {
                    Text("Open p.${pageIdx + 1}", maxLines = 1, softWrap = false, overflow = TextOverflow.Ellipsis)
                  }
                  Button(
                    onClick = { reviewIdx++ },
                    modifier = Modifier.weight(1f).fillMaxHeight(),
                  ) {
                    Text("Next Recall", maxLines = 1, softWrap = false, overflow = TextOverflow.Ellipsis)
                  }
                }
              }
            }
          }
        }
      }
    }
  }
}

@Composable
private fun HomeStatTile(
  label: String,
  value: String,
  palette: ReaderThemePalette,
  modifier: Modifier = Modifier,
) {
  Surface(
    shape = RoundedCornerShape(12.dp),
    color = palette.surfaceVariant.copy(alpha = 0.65f),
    modifier = modifier,
  ) {
    Column(modifier = Modifier.padding(10.dp)) {
      Text(label, fontSize = 10.5.sp, color = palette.onSurfaceMuted, maxLines = 1, softWrap = false, overflow = TextOverflow.Ellipsis)
      Spacer(Modifier.height(2.dp))
      Text(value, fontSize = 14.sp, fontWeight = FontWeight.Bold, color = palette.accent, maxLines = 1, softWrap = false, overflow = TextOverflow.Ellipsis)
    }
  }
}

@Composable
private fun HomeActionTile(
  title: String,
  subtitle: String,
  icon: ImageVector,
  palette: ReaderThemePalette,
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
) {
  Surface(
    shape = RoundedCornerShape(14.dp),
    color = palette.surface,
    tonalElevation = 1.dp,
    modifier = modifier.clickable(onClick = onClick),
  ) {
    Column(verticalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.padding(12.dp)) {
      Icon(icon, contentDescription = null, tint = palette.accent)
      Text(title, fontSize = 13.5.sp, fontWeight = FontWeight.Bold, maxLines = 1, softWrap = false, overflow = TextOverflow.Ellipsis)
      Text(subtitle, fontSize = 11.sp, color = palette.onSurfaceMuted, maxLines = 2, overflow = TextOverflow.Ellipsis)
    }
  }
}
