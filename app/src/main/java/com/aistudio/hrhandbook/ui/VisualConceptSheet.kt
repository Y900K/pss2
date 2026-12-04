package com.aistudio.hrhandbook.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.aistudio.hrhandbook.data.HandbookTocAndSearchIndex

/**
 * Low-text-burden native Compose Canvas visualizations for Sections 01–16.
 * Uses 100% Nov–Dec 2026 current figures (ZERO outdated pre-Nov-2026 numbers).
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun VisualConceptSheet(
  initialSectionNumber: Int,
  palette: ReaderThemePalette,
  onJumpToPage: (Int) -> Unit,
  onDismiss: () -> Unit,
) {
  val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
  var selectedSection by remember(initialSectionNumber) {
    mutableIntStateOf(initialSectionNumber.coerceIn(1, 16))
  }
  var zoomScale by remember { mutableFloatStateOf(1.0f) }
  val tocSection = remember(selectedSection) {
    HandbookTocAndSearchIndex.sections.firstOrNull { it.sectionNumber == selectedSection }
      ?: HandbookTocAndSearchIndex.sections.first()
  }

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
              text = "${tocSection.code}: ${tocSection.title}",
              fontSize = 16.sp,
              fontWeight = FontWeight.SemiBold,
              maxLines = 1,
              softWrap = false,
              overflow = TextOverflow.Ellipsis,
            )
            Text(
              text = "Part ${tocSection.part.code} · pp. ${tocSection.startPage}–${tocSection.endPage}",
              fontSize = 11.sp,
              color = palette.onSurfaceMuted,
              maxLines = 1,
              softWrap = false,
              overflow = TextOverflow.Ellipsis,
            )
          }
        },
        navigationIcon = {
          Icon(
            imageVector = Icons.Default.GraphicEq,
            contentDescription = null,
            tint = palette.accent,
            modifier = Modifier.padding(start = 8.dp),
          )
        },
        actions = {
          TextZoomBar(
            zoomScale = zoomScale,
            onZoomChange = { zoomScale = it },
            palette = palette,
          )
          IconButton(onClick = onDismiss) {
            Icon(Icons.Default.Close, contentDescription = "Close")
          }
        },
      )

      LazyRow(
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        modifier = Modifier.fillMaxWidth(),
      ) {
        items(HandbookTocAndSearchIndex.sections, key = { it.sectionNumber }) { sec ->
          FilterChip(
            selected = sec.sectionNumber == selectedSection,
            onClick = { selectedSection = sec.sectionNumber },
            label = {
              Text(
                text = sec.code,
                fontSize = 12.sp,
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Ellipsis,
              )
            },
          )
        }
      }

      Spacer(Modifier.height(10.dp))

      LazyColumn(
        verticalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier
          .fillMaxWidth()
          .height(430.dp)
          .padding(bottom = 18.dp),
      ) {
        item {
          PinchZoomDiagramBox(modifier = Modifier.fillMaxWidth()) {
            Box(
              modifier = Modifier
                .fillMaxWidth()
                .graphicsLayer {
                  scaleX = zoomScale
                  scaleY = zoomScale
                },
            ) {
              SectionVisualContent(
                sectionNumber = selectedSection,
                palette = palette,
                onJumpToPage = {
                  onJumpToPage(tocSection.startPageIndex)
                  onDismiss()
                },
              )
            }
          }
        }
      }
    }
  }
}

@Composable
private fun SectionVisualContent(
  sectionNumber: Int,
  palette: ReaderThemePalette,
  onJumpToPage: () -> Unit,
) {
  when (sectionNumber) {
    1 -> NineStageLifecycleVisual(palette)
    2 -> RecruitmentFunnelVisual(palette)
    3 -> OffRollCtcWaterfallVisual(palette)
    4 -> FnfBridgeVisual(palette)
    5 -> PfVsEsicBarsVisual(palette)
    6 -> TaxLadder2026Visual(palette)
    7 -> InteractiveNineBoxGrid(palette)
    8 -> SeventyTwentyTenDonut(palette)
    9 -> DisputeEscalationLadder(palette)
    10 -> LabourCodesTimelineVisual(palette)
    11, 12 -> FormulaPillsVisual(palette)
    13, 14 -> SmartAndConflictVisual(palette)
    else -> FlipQaTilesVisual(palette)
  }

  Spacer(Modifier.height(10.dp))

  Surface(
    shape = RoundedCornerShape(10.dp),
    color = palette.accentContainer,
    onClick = onJumpToPage,
    modifier = Modifier.fillMaxWidth(),
  ) {
    Text(
      text = "Open Section in PDF",
      color = palette.onAccentContainer,
      fontSize = 13.sp,
      fontWeight = FontWeight.SemiBold,
      maxLines = 1,
      softWrap = false,
      overflow = TextOverflow.Ellipsis,
      modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
    )
  }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun NineStageLifecycleVisual(palette: ReaderThemePalette) {
  val stages = listOf(
    "1. Attract", "2. Recruit", "3. Select",
    "4. Onboard", "5. Develop", "6. Perform",
    "7. Reward", "8. Retain", "9. Exit",
  )
  VisualCard("9-Stage Employee Lifecycle", "Core HR flow from entry to exit", palette) {
    FlowRow(
      horizontalArrangement = Arrangement.spacedBy(8.dp),
      verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
      stages.forEachIndexed { idx, label ->
        Surface(
          shape = RoundedCornerShape(10.dp),
          color = if (idx % 2 == 0) palette.accentContainer else palette.surfaceVariant,
        ) {
          Text(
            text = label,
            fontSize = 12.sp,
            fontWeight = FontWeight.Medium,
            color = if (idx % 2 == 0) palette.onAccentContainer else palette.onSurface,
            maxLines = 1,
            softWrap = false,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
          )
        }
      }
    }
  }
}

@Composable
private fun RecruitmentFunnelVisual(palette: ReaderThemePalette) {
  val steps = listOf(
    Triple("Applications", 400, 1.0f),
    Triple("Screened", 120, 0.68f),
    Triple("Interviewed", 28, 0.38f),
    Triple("Offers Made", 10, 0.22f),
    Triple("Joined", 8, 0.16f),
  )
  VisualCard("400 -> 8 Hiring Funnel", "2.0% end-to-end yield benchmark", palette) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
      steps.forEach { (label, count, ratio) ->
        Row(
          verticalAlignment = Alignment.CenterVertically,
          modifier = Modifier.fillMaxWidth(),
        ) {
          Text(
            text = label,
            fontSize = 12.sp,
            color = palette.onSurface,
            maxLines = 1,
            softWrap = false,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.width(96.dp),
          )
          Box(modifier = Modifier.weight(1f).height(20.dp)) {
            Canvas(modifier = Modifier.fillMaxWidth().height(20.dp)) {
              drawRoundRect(
                color = palette.accent.copy(alpha = 0.25f + ratio * 0.65f),
                size = Size(size.width * ratio, size.height),
                cornerRadius = androidx.compose.ui.geometry.CornerRadius(10f, 10f),
              )
            }
          }
          Spacer(Modifier.width(8.dp))
          Text(
            text = count.toString(),
            fontSize = 12.sp,
            fontWeight = FontWeight.Bold,
            color = palette.accent,
            maxLines = 1,
            softWrap = false,
          )
        }
      }
    }
  }
}

@Composable
private fun OffRollCtcWaterfallVisual(palette: ReaderThemePalette) {
  val bars = listOf(
    Triple("Base Gross", "₹26,000.00", 0.84f),
    Triple("Employer PF (13%)", "₹1,950.00", 0.22f),
    Triple("Employer ESIC", "₹845.00", 0.12f),
    Triple("Bonus + Gratuity", "₹2,216.20", 0.24f),
    Triple("Total CTC", "₹31,011.20", 1.0f),
  )
  VisualCard("Off-Roll ₹26k -> ₹31,011.20 Waterfall", "50% Wages Rule compliant CTC stack", palette) {
    BarStackRows(bars, palette)
  }
}

@Composable
private fun FnfBridgeVisual(palette: ReaderThemePalette) {
  val bars = listOf(
    Triple("Earned Salary", "₹24,500", 0.40f),
    Triple("Leave Encashment", "₹18,265", 0.30f),
    Triple("Gratuity / Bonus", "₹22,000", 0.36f),
    Triple("Statutory Deductions", "-₹4,000", 0.14f),
    Triple("Net F&F Payout", "₹60,765", 1.0f),
  )
  VisualCard("F&F ₹60,765 Settlement Bridge", "2-working-day Labour Code timeline", palette) {
    BarStackRows(bars, palette)
  }
}

@Composable
private fun PfVsEsicBarsVisual(palette: ReaderThemePalette) {
  val bars = listOf(
    Triple("PF Wage Ceiling", "₹25,000 / mo", 1.0f),
    Triple("ESIC Wage Ceiling", "₹21,000 / mo", 0.84f),
    Triple("EPF Employee + ER", "12% + 12%", 0.56f),
    Triple("ESIC EE + ER", "0.75% + 3.25%", 0.32f),
  )
  VisualCard("PF ₹25,000 vs ESIC ₹21,000", "Nov 2026 statutory ceilings", palette) {
    BarStackRows(bars, palette)
  }
}

@Composable
private fun TaxLadder2026Visual(palette: ReaderThemePalette) {
  val slabs = listOf(
    "₹0 – ₹4L: Nil (New Regime)" to 0.15f,
    "₹4L – ₹8L: 5% Slab" to 0.30f,
    "₹8L – ₹12L: 10% (87A Rebate <=₹12L)" to 0.45f,
    "₹12L – ₹16L: 15% Slab" to 0.62f,
    "₹16L – ₹20L: 20% | ₹20–24L: 25% | >₹24L: 30%" to 0.95f,
  )
  VisualCard("FY 2026-27 Tax Ladder & Form 130", "Income-tax Act 2025 · ₹75k Std Ded", palette) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
      slabs.forEach { (text, ratio) ->
        Column {
          Text(
            text = text,
            fontSize = 12.sp,
            fontWeight = FontWeight.Medium,
            color = palette.onSurface,
            maxLines = 1,
            softWrap = false,
            overflow = TextOverflow.Ellipsis,
          )
          Spacer(Modifier.height(3.dp))
          Canvas(modifier = Modifier.fillMaxWidth().height(10.dp)) {
            drawRoundRect(
              color = palette.surfaceVariant,
              size = size,
              cornerRadius = androidx.compose.ui.geometry.CornerRadius(6f, 6f),
            )
            drawRoundRect(
              color = palette.accent,
              size = Size(size.width * ratio, size.height),
              cornerRadius = androidx.compose.ui.geometry.CornerRadius(6f, 6f),
            )
          }
        }
      }
    }
  }
}

@Composable
private fun InteractiveNineBoxGrid(palette: ReaderThemePalette) {
  val cells = listOf(
    "Enigma" to "High Pot · Low Perf",
    "Growth" to "High Pot · Med Perf",
    "Star" to "High Pot · High Perf",
    "Dilemma" to "Med Pot · Low Perf",
    "Core" to "Med Pot · Med Perf",
    "High Impact" to "Med Pot · High Perf",
    "Risk" to "Low Pot · Low Perf",
    "Effective" to "Low Pot · Med Perf",
    "Trusted Pro" to "Low Pot · High Perf",
  )
  var selectedIdx by remember { mutableIntStateOf(2) }

  VisualCard("Interactive 9-Box Talent Grid", "Tap any cell for succession action", palette) {
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
      for (row in 0..2) {
        Row(
          horizontalArrangement = Arrangement.spacedBy(6.dp),
          modifier = Modifier.fillMaxWidth().height(IntrinsicSize.Min),
        ) {
          for (col in 0..2) {
            val idx = row * 3 + col
            val selected = idx == selectedIdx
            Surface(
              shape = RoundedCornerShape(8.dp),
              color = if (selected) palette.accentContainer else palette.surfaceVariant,
              modifier = Modifier
                .weight(1f)
                .fillMaxHeight()
                .clickable { selectedIdx = idx },
            ) {
              Text(
                text = cells[idx].first,
                fontSize = 11.sp,
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                color = if (selected) palette.onAccentContainer else palette.onSurface,
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.padding(horizontal = 6.dp, vertical = 10.dp),
              )
            }
          }
        }
      }
      Text(
        text = "Selected: ${cells[selectedIdx].first} — ${cells[selectedIdx].second}",
        fontSize = 12.sp,
        fontWeight = FontWeight.SemiBold,
        color = palette.accent,
      )
    }
  }
}

@Composable
private fun SeventyTwentyTenDonut(palette: ReaderThemePalette) {
  val c70 = palette.accent
  val c20 = Color(0xFF10B981)
  val c10 = Color(0xFFF59E0B)
  VisualCard("70-20-10 L&D Model", "Experiential · Social · Formal", palette) {
    Row(
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(16.dp),
      modifier = Modifier.fillMaxWidth(),
    ) {
      Canvas(modifier = Modifier.size(110.dp)) {
        val stroke = Stroke(width = 24f, cap = StrokeCap.Butt)
        drawArc(c70, startAngle = -90f, sweepAngle = 252f, useCenter = false, style = stroke)
        drawArc(c20, startAngle = 162f, sweepAngle = 72f, useCenter = false, style = stroke)
        drawArc(c10, startAngle = 234f, sweepAngle = 36f, useCenter = false, style = stroke)
      }
      Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text("70% On-the-Job Stretch", fontSize = 12.sp, color = palette.onSurface, fontWeight = FontWeight.SemiBold)
        Text("20% Coaching & Mentoring", fontSize = 12.sp, color = palette.onSurface)
        Text("10% Formal Courses", fontSize = 12.sp, color = palette.onSurface)
      }
    }
  }
}

@Composable
private fun DisputeEscalationLadder(palette: ReaderThemePalette) {
  val rungs = listOf(
    "4. Industrial Tribunal (Binding Award)",
    "3. Conciliation Officer (14-Day Window)",
    "2. Grievance Redressal Committee",
    "1. Works Committee (Shop-Floor)",
  )
  VisualCard("IR Dispute Escalation Ladder", "Industrial Relations Code 2020", palette) {
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
      rungs.forEachIndexed { idx, rung ->
        Surface(
          shape = RoundedCornerShape(8.dp),
          color = if (idx == 0) palette.accentContainer else palette.surfaceVariant,
          modifier = Modifier.fillMaxWidth(),
        ) {
          Text(
            text = rung,
            fontSize = 12.sp,
            fontWeight = FontWeight.Medium,
            color = if (idx == 0) palette.onAccentContainer else palette.onSurface,
            maxLines = 1,
            softWrap = false,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
          )
        }
      }
    }
  }
}

@Composable
private fun LabourCodesTimelineVisual(palette: ReaderThemePalette) {
  val milestones = listOf(
    "21 Nov 2025: S.O. 5109(E) Enforced",
    "Apr 2026: IT Act 2025 & Form 130 Live",
    "Nov 2026: 50% Wages + PF ₹25k Active",
    "2027: Full Digital Compliance Audits",
  )
  VisualCard("2025–2027 Labour & Tax Timeline", "4 Labour Codes fully in force", palette) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
      milestones.forEach { item ->
        Row(verticalAlignment = Alignment.CenterVertically) {
          Canvas(modifier = Modifier.size(10.dp)) {
            drawCircle(color = palette.accent, center = Offset(size.width / 2f, size.height / 2f))
          }
          Spacer(Modifier.width(10.dp))
          Text(
            text = item,
            fontSize = 12.sp,
            fontWeight = FontWeight.Medium,
            color = palette.onSurface,
          )
        }
      }
    }
  }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun FormulaPillsVisual(palette: ReaderThemePalette) {
  val formulas = listOf(
    "Attrition %", "Absenteeism %", "Cost per Hire", "Time to Fill",
    "Offer Acceptance", "90-Day Turnover", "Yield Ratio", "Training ROI",
    "Compa-Ratio", "Range Penetration", "Gratuity (15/26)", "Bonus 8.33%–20%",
    "Leave Encashment", "Overtime (2x)", "EPF 12%+12%", "ESIC 0.75%+3.25%",
    "Revenue / FTE", "HR-to-Employee", "eNPS Score", "Span of Control",
    "Internal Mobility", "Regrettable Loss", "Pay Equity Ratio",
  )
  VisualCard("23 Essential HR Formulas", "Quick-scan exam & payroll ratios", palette) {
    FlowRow(
      horizontalArrangement = Arrangement.spacedBy(6.dp),
      verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
      formulas.forEach { f ->
        CompactBadge(f, palette)
      }
    }
  }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun SmartAndConflictVisual(palette: ReaderThemePalette) {
  VisualCard("SMART & Thomas-Kilmann Styles", "Achievable + Accommodating verified", palette) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
      FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        listOf("Specific", "Measurable", "Achievable", "Relevant", "Time-bound").forEach {
          CompactBadge(it, palette)
        }
      }
      FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        listOf("Competing", "Collaborating", "Compromising", "Avoiding", "Accommodating").forEach {
          CompactBadge(it, palette)
        }
      }
    }
  }
}

@Composable
private fun FlipQaTilesVisual(palette: ReaderThemePalette) {
  val qa = listOf(
    "Labour Codes Status?" to "In force since 21 Nov 2025 (S.O. 5109(E)).",
    "PF Wage Ceiling?" to "₹25,000/month.",
    "ESIC Wage Ceiling?" to "₹21,000/month.",
    "TDS Certificate?" to "Form 130 (replaces Form 16).",
    "87A Rebate Limit?" to "Zero tax up to ₹12L income.",
    "F&F Timeline?" to "Within 2 working days.",
    "Gratuity Formula?" to "(Last Wage x 15 x Years) / 26.",
    "Standard Deduction?" to "₹75,000 under New Regime.",
    "50% Wages Rule?" to "Allowances >50% added to Wages.",
    "SMART 'A' & 'R'?" to "Achievable & Relevant.",
    "5th Conflict Style?" to "Accommodating (low assert, high coop).",
    "Standing Orders?" to "300+ workers under IR Code.",
  )
  var flippedIndex by remember { mutableIntStateOf(-1) }
  VisualCard("12 Rapid Q&A Flip-Tiles", "Tap any tile to reveal answer", palette) {
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
      qa.chunked(2).forEachIndexed { rowIdx, pair ->
        Row(
          horizontalArrangement = Arrangement.spacedBy(8.dp),
          modifier = Modifier.fillMaxWidth().height(IntrinsicSize.Min),
        ) {
          pair.forEachIndexed { colIdx, (q, a) ->
            val idx = rowIdx * 2 + colIdx
            val flipped = flippedIndex == idx
            Surface(
              shape = RoundedCornerShape(10.dp),
              color = if (flipped) palette.accentContainer else palette.surfaceVariant,
              modifier = Modifier
                .weight(1f)
                .fillMaxHeight()
                .clickable { flippedIndex = if (flipped) -1 else idx },
            ) {
              Text(
                text = if (flipped) a else q,
                fontSize = 11.sp,
                fontWeight = if (flipped) FontWeight.Medium else FontWeight.SemiBold,
                color = if (flipped) palette.onAccentContainer else palette.onSurface,
                modifier = Modifier.padding(10.dp),
              )
            }
          }
        }
      }
    }
  }
}

@Composable
private fun BarStackRows(
  bars: List<Triple<String, String, Float>>,
  palette: ReaderThemePalette,
) {
  Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
    bars.forEach { (label, value, ratio) ->
      Column {
        Row(
          horizontalArrangement = Arrangement.SpaceBetween,
          modifier = Modifier.fillMaxWidth(),
        ) {
          Text(
            text = label,
            fontSize = 12.sp,
            color = palette.onSurface,
            maxLines = 1,
            softWrap = false,
            overflow = TextOverflow.Ellipsis,
          )
          Text(
            text = value,
            fontSize = 12.sp,
            fontWeight = FontWeight.Bold,
            color = palette.accent,
            maxLines = 1,
            softWrap = false,
          )
        }
        Spacer(Modifier.height(3.dp))
        Canvas(modifier = Modifier.fillMaxWidth().height(10.dp)) {
          drawRoundRect(
            color = palette.surfaceVariant,
            size = size,
            cornerRadius = androidx.compose.ui.geometry.CornerRadius(6f, 6f),
          )
          drawRoundRect(
            color = palette.accent,
            size = Size(size.width * ratio.coerceIn(0.05f, 1f), size.height),
            cornerRadius = androidx.compose.ui.geometry.CornerRadius(6f, 6f),
          )
        }
      }
    }
  }
}

@Composable
private fun VisualCard(
  title: String,
  subtitle: String,
  palette: ReaderThemePalette,
  content: @Composable () -> Unit,
) {
  Surface(
    shape = RoundedCornerShape(14.dp),
    color = palette.surfaceVariant.copy(alpha = 0.45f),
    modifier = Modifier.fillMaxWidth(),
  ) {
    Column(modifier = Modifier.padding(14.dp)) {
      Text(
        text = title,
        fontSize = 14.sp,
        fontWeight = FontWeight.Bold,
        color = palette.onSurface,
      )
      Text(
        text = subtitle,
        fontSize = 11.sp,
        color = palette.onSurfaceMuted,
      )
      Spacer(Modifier.height(10.dp))
      content()
    }
  }
}
