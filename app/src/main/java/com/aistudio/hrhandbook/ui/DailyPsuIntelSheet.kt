package com.aistudio.hrhandbook.ui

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
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material.icons.filled.Radar
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.aistudio.hrhandbook.data.DailyBriefing
import com.aistudio.hrhandbook.intel.DailyPsuIntelPrompt
import java.time.LocalDate

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun DailyPsuIntelScreen(
  briefing: DailyBriefing?,
  morningEnabled: Boolean,
  morningHour: Int,
  morningMinute: Int,
  isScanning: Boolean,
  palette: ReaderThemePalette,
  onOpenSidebar: () -> Unit,
  onRunScanNow: () -> Unit,
  onToggleMorningSchedule: (Boolean) -> Unit,
) {
  val countdowns = remember { DailyPsuIntelPrompt.computeTargetCountdowns(LocalDate.now()) }
  val activeBriefing = briefing ?: remember {
    DailyPsuIntelPrompt.buildOfflineFallbackBriefing(
      today = LocalDate.now(),
      reason = "Tap 'Run Scan Now' for a live Cloud AI Search PSU HR scan",
    )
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
          Column {
            Text(
              text = "Daily PSU HR Intel",
              fontSize = 17.sp,
              fontWeight = FontWeight.SemiBold,
              maxLines = 1,
              softWrap = false,
              overflow = TextOverflow.Ellipsis,
            )
            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
              CompactBadge(
                if (activeBriefing.isLiveGrounded) "Live Grounded" else "Offline Cache",
                palette,
              )
              CompactBadge(
                String.format("%02d:%02d AM", morningHour, morningMinute),
                palette,
              )
            }
          }
        },
        navigationIcon = {
          IconButton(onClick = onOpenSidebar) {
            Icon(Icons.Default.Menu, contentDescription = "Open Sidebar")
          }
        },
        actions = {
          Icon(
            imageVector = Icons.Default.Radar,
            contentDescription = null,
            tint = palette.accent,
            modifier = Modifier.padding(end = 12.dp),
          )
        },
      )

      LazyColumn(
        verticalArrangement = Arrangement.spacedBy(10.dp),
        modifier = Modifier
          .weight(1f)
          .fillMaxWidth()
          .padding(bottom = 18.dp),
      ) {
        item {
          Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.fillMaxWidth().height(IntrinsicSize.Min),
          ) {
            Button(
              onClick = onRunScanNow,
              enabled = !isScanning,
              modifier = Modifier.weight(1f).fillMaxHeight(),
            ) {
              Icon(Icons.Default.Refresh, contentDescription = null)
              Spacer(Modifier.padding(horizontal = 4.dp))
              Text(
                text = if (isScanning) "Scanning…" else "Run Scan Now",
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Ellipsis,
              )
            }
            Surface(
              shape = RoundedCornerShape(12.dp),
              color = palette.surfaceVariant,
              modifier = Modifier.fillMaxHeight(),
            ) {
              Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
              ) {
                Text(
                  text = "08:00 AM",
                  fontSize = 12.sp,
                  fontWeight = FontWeight.Medium,
                  maxLines = 1,
                  softWrap = false,
                )
                Spacer(Modifier.padding(horizontal = 4.dp))
                Switch(
                  checked = morningEnabled,
                  onCheckedChange = onToggleMorningSchedule,
                )
              }
            }
          }
        }

        item {
          Surface(
            shape = RoundedCornerShape(12.dp),
            color = palette.accentContainer,
            modifier = Modifier.fillMaxWidth(),
          ) {
            Text(
              text = activeBriefing.openingLine,
              fontSize = 13.sp,
              fontWeight = FontWeight.SemiBold,
              color = palette.onAccentContainer,
              modifier = Modifier.padding(12.dp),
            )
          }
        }

        item {
          Text(
            text = "Live Target Countdowns",
            fontSize = 13.sp,
            fontWeight = FontWeight.Bold,
            color = palette.onSurface,
          )
        }

        item {
          Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            countdowns.forEach { target ->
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
                  Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                      CompactBadge(target.applicationStatus, palette)
                    }
                    Text(
                      text = "${target.organization} — ${target.role}",
                      fontSize = 12.sp,
                      fontWeight = FontWeight.SemiBold,
                      color = palette.onSurface,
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

        item {
          IntelSectionBlock(DailyPsuIntelPrompt.SECTION_1_HEADER, activeBriefing.scanAndExclusions, palette)
        }
        item {
          IntelSectionBlock(DailyPsuIntelPrompt.SECTION_2_HEADER, activeBriefing.targetTracker, palette)
        }
        item {
          IntelSectionBlock(DailyPsuIntelPrompt.SECTION_3_HEADER, activeBriefing.conceptCheckpoint, palette)
        }
      }
    }
  }
}

@Composable
private fun IntelSectionBlock(
  header: String,
  body: String,
  palette: ReaderThemePalette,
) {
  Surface(
    shape = RoundedCornerShape(12.dp),
    color = palette.surfaceVariant.copy(alpha = 0.6f),
    modifier = Modifier.fillMaxWidth(),
  ) {
    Column(modifier = Modifier.padding(12.dp)) {
      Text(
        text = header,
        fontSize = 13.sp,
        fontWeight = FontWeight.Bold,
        color = palette.accent,
      )
      Spacer(Modifier.height(4.dp))
      Text(
        text = body.ifBlank { "No updates recorded." },
        fontSize = 12.sp,
        lineHeight = 18.sp,
        color = palette.onSurface,
      )
    }
  }
}
