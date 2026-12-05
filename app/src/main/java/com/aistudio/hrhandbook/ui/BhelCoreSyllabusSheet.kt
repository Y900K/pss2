package com.aistudio.hrhandbook.ui

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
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
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material.icons.filled.School
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.aistudio.hrhandbook.ai.RealtimeAiStreamClient
import com.aistudio.hrhandbook.data.BhelCompleteSyllabusCatalog
import com.aistudio.hrhandbook.data.BhelCoreModule
import com.aistudio.hrhandbook.data.GeneralSectionTrack
import com.aistudio.hrhandbook.data.HandbookQuizAndFlashcards
import com.aistudio.hrhandbook.data.HandbookTocAndSearchIndex
import com.aistudio.hrhandbook.data.NegativeMarkingMode
import com.aistudio.hrhandbook.data.NonHrStudyCatalog
import com.aistudio.hrhandbook.data.SyllabusComparisonTable
import com.aistudio.hrhandbook.data.Visual3DLayer
import com.aistudio.hrhandbook.data.Visual3DStyle
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun BhelCoreSyllabusScreen(
  palette: ReaderThemePalette,
  aiClient: RealtimeAiStreamClient,
  primaryApiKey: String,
  secondaryApiKey: String,
  onOpenSidebar: () -> Unit,
  onRecordQuizResult: (correct: Int, total: Int) -> Unit,
  onJumpToPage: (Int) -> Unit,
) {
  var activeTab by remember { mutableIntStateOf(0) } // 0 = Core HR (120Q), 1 = General (120Q)
  var selectedModuleIdx by remember { mutableIntStateOf(0) }
  var textScale by remember { mutableFloatStateOf(1.0f) }
  val modules = BhelCompleteSyllabusCatalog.coreModules
  val currentModule = modules[selectedModuleIdx.coerceIn(0, modules.lastIndex)]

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
              text = "3D Core HR",
              fontSize = 17.sp,
              fontWeight = FontWeight.Bold,
              maxLines = 1,
              softWrap = false,
              overflow = TextOverflow.Ellipsis,
            )
            FlowRow(
              horizontalArrangement = Arrangement.spacedBy(6.dp),
              verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
              CompactBadge("Core HR Topics I–IX", palette)
              CompactBadge("General 120Q", palette)
              CompactBadge("3D Visuals", palette)
            }
          }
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
            selected = activeTab == 0,
            onClick = { activeTab = 0 },
            label = { Text("Core HR I–IX", maxLines = 1, softWrap = false, overflow = TextOverflow.Ellipsis) },
          )
        }
        item {
          FilterChip(
            selected = activeTab == 1,
            onClick = { activeTab = 1 },
            label = { Text("General 120Q", maxLines = 1, softWrap = false, overflow = TextOverflow.Ellipsis) },
          )
        }
        item {
          FilterChip(
            selected = activeTab == 2,
            onClick = { activeTab = 2 },
            label = { Text("3D Material (All)", maxLines = 1, softWrap = false, overflow = TextOverflow.Ellipsis) },
          )
        }
      }

      Spacer(Modifier.height(8.dp))

      if (activeTab == 0) {
        LazyRow(
          horizontalArrangement = Arrangement.spacedBy(6.dp),
          modifier = Modifier.fillMaxWidth(),
        ) {
          items(modules.size) { idx ->
            val mod = modules[idx]
            FilterChip(
              selected = idx == selectedModuleIdx,
              onClick = { selectedModuleIdx = idx },
              label = {
                Text(
                  text = mod.topicCode,
                  fontSize = 12.sp,
                  maxLines = 1,
                  softWrap = false,
                  overflow = TextOverflow.Ellipsis,
                )
              },
            )
          }
        }

        Spacer(Modifier.height(8.dp))

        CoreModuleContent(
          module = currentModule,
          textScale = textScale,
          palette = palette,
          onRecordQuizResult = onRecordQuizResult,
          onJumpToPage = { pageNumber ->
            onJumpToPage((pageNumber - 1).coerceAtLeast(0))
          },
          modifier = Modifier.weight(1f).fillMaxWidth(),
        )
      } else if (activeTab == 1) {
        GeneralSectionBlueprintContent(
          tracks = BhelCompleteSyllabusCatalog.generalSectionTracks,
          palette = palette,
          modifier = Modifier.weight(1f).fillMaxWidth(),
        )
      } else {
        Expanded3DReadingMaterialContent(
          textScale = textScale,
          palette = palette,
          aiClient = aiClient,
          primaryApiKey = primaryApiKey,
          secondaryApiKey = secondaryApiKey,
          onJumpToPage = { pageNumber ->
            onJumpToPage((pageNumber - 1).coerceAtLeast(0))
          },
          modifier = Modifier.weight(1f).fillMaxWidth(),
        )
      }
    }
  }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun CoreModuleContent(
  module: BhelCoreModule,
  textScale: Float,
  palette: ReaderThemePalette,
  onRecordQuizResult: (correct: Int, total: Int) -> Unit,
  onJumpToPage: (Int) -> Unit,
  modifier: Modifier = Modifier,
) {
  val accentColor = Color(module.accentHex)
  val selectedAnswers = remember(module.id) { mutableStateMapOf<String, Int>() }
  var submitted by remember(module.id) { mutableStateOf(false) }

  LazyColumn(
    verticalArrangement = Arrangement.spacedBy(12.dp),
    modifier = modifier.padding(bottom = 18.dp),
  ) {
    // 3D Beveled Gradient Module Header
    item(key = "${module.id}_header") {
      Box(
        modifier = Modifier
          .fillMaxWidth()
          .graphicsLayer {
            rotationX = 4f
            cameraDistance = 14f * density
            shadowElevation = 10f
          }
          .background(
            brush = Brush.linearGradient(
              colors = listOf(
                accentColor.copy(alpha = 0.24f),
                palette.surfaceVariant,
              ),
            ),
            shape = RoundedCornerShape(16.dp),
          )
          .padding(14.dp),
      ) {
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
          FlowRow(
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
          ) {
            CompactBadge(module.topicCode, palette)
            CompactBadge("PDF p.${module.relatedPdfPage}", palette)
            CompactBadge(module.visual3D.style.name.replace('_', ' '), palette)
          }
          Text(
            text = module.title,
            fontSize = (16f * textScale).sp,
            fontWeight = FontWeight.Bold,
            color = palette.onSurface,
          )
          Text(
            text = module.subtitle,
            fontSize = (12f * textScale).sp,
            color = palette.onSurfaceMuted,
          )
          OutlinedButton(
            onClick = { onJumpToPage(module.relatedPdfPage) },
          ) {
            Text(
              text = "Open Handbook p.${module.relatedPdfPage}",
              maxLines = 1,
              softWrap = false,
              overflow = TextOverflow.Ellipsis,
            )
          }
        }
      }
    }

    // 3D Interactive Visualization
    item(key = "${module.id}_3d") {
      Interactive3DVisualCard(layer = module.visual3D, palette = palette)
    }

    // Subtopics & Key Facts
    item(key = "${module.id}_subtopics") {
      Surface(
        shape = RoundedCornerShape(14.dp),
        color = palette.surfaceVariant.copy(alpha = 0.55f),
        modifier = Modifier.fillMaxWidth(),
      ) {
        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
          Text("Syllabus Subtopics", fontSize = 13.sp, fontWeight = FontWeight.Bold, color = accentColor)
          FlowRow(
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
          ) {
            module.subtopics.forEach { sub -> CompactBadge(sub, palette) }
          }
          Text("High-Yield Facts", fontSize = (13f * textScale).sp, fontWeight = FontWeight.Bold, color = palette.onSurface)
          module.keyFacts.forEach { fact ->
            Text("• $fact", fontSize = (12f * textScale).sp, lineHeight = (17f * textScale).sp, color = palette.onSurface)
          }
        }
      }
    }

    // Comparison Table
    item(key = "${module.id}_table") {
      ComparisonTableCard(table = module.comparisonTable, accentColor = accentColor, palette = palette)
    }

    // Interactive -0.25 Practice MCQs
    item(key = "${module.id}_quiz") {
      Surface(
        shape = RoundedCornerShape(14.dp),
        color = palette.surfaceVariant.copy(alpha = 0.5f),
        modifier = Modifier.fillMaxWidth(),
      ) {
        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
          Text(
            text = "${module.topicCode} Practice MCQs (-0.25 Negative)",
            fontSize = 13.sp,
            fontWeight = FontWeight.Bold,
            color = palette.accent,
          )
          module.mcqs.forEachIndexed { idx, q ->
            val chosen = selectedAnswers[q.id]
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
              Text(
                text = "${idx + 1}. ${q.question}",
                fontSize = (12f * textScale).sp,
                fontWeight = FontWeight.SemiBold,
                color = palette.onSurface,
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
                    isSelected -> accentColor.copy(alpha = 0.22f)
                    else -> palette.surface
                  },
                  modifier = Modifier
                    .fillMaxWidth()
                    .clickable(enabled = !submitted) { selectedAnswers[q.id] = optIdx },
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
              if (submitted) {
                Text(
                  text = q.explanation,
                  fontSize = 11.sp,
                  color = palette.accent,
                )
              }
            }
          }
          if (submitted) {
            val summary = HandbookQuizAndFlashcards.scoreQuiz(
              module.mcqs,
              selectedAnswers,
              NegativeMarkingMode.PSU_QUARTER,
            )
            Text(
              text = "Module Score: ${summary.netScore} / ${summary.maxScore} (${summary.correct}/${summary.attempted})",
              fontSize = 12.sp,
              fontWeight = FontWeight.Bold,
              color = palette.accent,
            )
            OutlinedButton(
              onClick = {
                selectedAnswers.clear()
                submitted = false
              },
              modifier = Modifier.fillMaxWidth(),
            ) {
              Text("Retry MCQs", maxLines = 1, softWrap = false, overflow = TextOverflow.Ellipsis)
            }
          } else {
            Button(
              onClick = {
                val summary = HandbookQuizAndFlashcards.scoreQuiz(
                  module.mcqs,
                  selectedAnswers,
                  NegativeMarkingMode.PSU_QUARTER,
                )
                submitted = true
                if (summary.attempted > 0) {
                  onRecordQuizResult(summary.correct, summary.attempted)
                }
              },
              modifier = Modifier.fillMaxWidth(),
            ) {
              Text("Grade (-0.25 Mode)", maxLines = 1, softWrap = false, overflow = TextOverflow.Ellipsis)
            }
          }
        }
      }
    }
  }
}


@Composable
private fun Interactive3DVisualCard(
  layer: Visual3DLayer,
  palette: ReaderThemePalette,
) {
  var selectedNodeIdx by remember(layer.title) { mutableIntStateOf(0) }
  var orbitX by remember(layer.title) { mutableFloatStateOf(12f) }
  var orbitY by remember(layer.title) { mutableFloatStateOf(-6f) }
  val nodes = layer.nodes
  val selectedNode = nodes.getOrNull(selectedNodeIdx)

  Surface(
    shape = RoundedCornerShape(16.dp),
    color = palette.surfaceVariant.copy(alpha = 0.6f),
    modifier = Modifier.fillMaxWidth(),
  ) {
    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
      Row(
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier.fillMaxWidth(),
      ) {
        Text(
          text = layer.title,
          fontSize = 14.sp,
          fontWeight = FontWeight.Bold,
          color = palette.onSurface,
          modifier = Modifier.weight(1f),
        )
        Surface(
          shape = RoundedCornerShape(999.dp),
          color = palette.surface,
          modifier = Modifier.clickable {
            orbitX = 12f
            orbitY = -6f
          },
        ) {
          Text(
            text = if (orbitX == 12f && orbitY == -6f) "Drag 3D" else "Reset 3D",
            fontSize = 10.sp,
            fontWeight = FontWeight.SemiBold,
            color = palette.accent,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
          )
        }
      }
      Text(layer.subtitle, fontSize = 11.sp, color = palette.onSurfaceMuted)

      // Interactive 3D Touch-Orbit + Pinch-to-Zoom Canvas Stage
      PinchZoomDiagramBox(modifier = Modifier.fillMaxWidth()) {
        Box(
          modifier = Modifier
            .fillMaxWidth()
            .height(148.dp)
            .pointerInput(layer.title) {
              detectDragGestures { change, dragAmount ->
                change.consume()
                orbitY = (orbitY + dragAmount.x * 0.16f).coerceIn(-24f, 24f)
                orbitX = (orbitX - dragAmount.y * 0.16f).coerceIn(-18f, 24f)
              }
            }
            .graphicsLayer {
              rotationX = orbitX
              rotationY = orbitY
              cameraDistance = 11f * density
            },
        ) {
          Canvas(modifier = Modifier.fillMaxWidth().height(148.dp)) {
          val count = nodes.size.coerceAtLeast(1)
          val slotW = size.width / count
          nodes.forEachIndexed { idx, node ->
            val baseColor = Color(node.accentHex)
            val isSelected = idx == selectedNodeIdx
            val ratio = when (layer.style) {
              Visual3DStyle.LAYERED_PYRAMID -> 0.45f + (idx.toFloat() / count) * 0.45f
              Visual3DStyle.STEPPED_BRIDGE -> 0.38f + ((count - idx).toFloat() / count) * 0.52f
              else -> if (isSelected) 0.88f else 0.64f
            }
            val barW = (slotW * 0.62f).coerceAtMost(84f)
            val barH = size.height * ratio * 0.78f
            val left = idx * slotW + (slotW - barW) / 2f
            val top = size.height - barH - 12f
            val depth = if (isSelected) 14f else 9f

            // 3D top face
            val topPath = Path().apply {
              moveTo(left, top)
              lineTo(left + depth, top - depth)
              lineTo(left + barW + depth, top - depth)
              lineTo(left + barW, top)
              close()
            }
            drawPath(topPath, color = baseColor.copy(alpha = if (isSelected) 0.95f else 0.7f))

            // 3D right side face
            val sidePath = Path().apply {
              moveTo(left + barW, top)
              lineTo(left + barW + depth, top - depth)
              lineTo(left + barW + depth, top + barH - depth)
              lineTo(left + barW, top + barH)
              close()
            }
            drawPath(sidePath, color = baseColor.copy(alpha = 0.45f))

            // Front face
            drawRect(
              color = baseColor.copy(alpha = if (isSelected) 0.88f else 0.58f),
              topLeft = Offset(left, top),
              size = Size(barW, barH),
            )
          }
        }
      }
      }

      // Tap-to-inspect 3D Node Pills
      Row(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        modifier = Modifier.fillMaxWidth().height(IntrinsicSize.Min),
      ) {
        nodes.forEachIndexed { idx, node ->
          val isSelected = idx == selectedNodeIdx
          val tilt by animateFloatAsState(targetValue = if (isSelected) -6f else 0f, label = "tilt")
          val nodeColor = Color(node.accentHex)
          Surface(
            shape = RoundedCornerShape(10.dp),
            color = if (isSelected) nodeColor.copy(alpha = 0.24f) else palette.surface,
            modifier = Modifier
              .weight(1f)
              .fillMaxHeight()
              .graphicsLayer {
                rotationY = tilt
                cameraDistance = 10f * density
              }
              .clickable { selectedNodeIdx = idx },
          ) {
            Column(modifier = Modifier.padding(8.dp)) {
              Text(
                text = node.label,
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                color = palette.onSurface,
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Ellipsis,
              )
              Text(
                text = node.metric,
                fontSize = 10.sp,
                color = nodeColor,
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Ellipsis,
              )
            }
          }
        }
      }

      selectedNode?.let { node ->
        Surface(
          shape = RoundedCornerShape(10.dp),
          color = Color(node.accentHex).copy(alpha = 0.14f),
          modifier = Modifier.fillMaxWidth(),
        ) {
          Text(
            text = "${node.label} (${node.metric}): ${node.detail}",
            fontSize = 12.sp,
            fontWeight = FontWeight.Medium,
            color = palette.onSurface,
            modifier = Modifier.padding(10.dp),
          )
        }
      }
    }
  }
}


@Composable
private fun ComparisonTableCard(
  table: SyllabusComparisonTable,
  accentColor: Color,
  palette: ReaderThemePalette,
) {
  Surface(
    shape = RoundedCornerShape(14.dp),
    color = palette.surfaceVariant.copy(alpha = 0.5f),
    modifier = Modifier.fillMaxWidth(),
  ) {
    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
      Text(table.title, fontSize = 13.sp, fontWeight = FontWeight.Bold, color = accentColor)
      Row(
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        modifier = Modifier.fillMaxWidth(),
      ) {
        table.headers.forEach { header ->
          Text(
            text = header,
            fontSize = 11.sp,
            fontWeight = FontWeight.Bold,
            color = palette.onSurfaceMuted,
            maxLines = 1,
            softWrap = false,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f),
          )
        }
      }
      table.rows.forEach { row ->
        Surface(
          shape = RoundedCornerShape(8.dp),
          color = palette.surface,
          modifier = Modifier.fillMaxWidth(),
        ) {
          Row(
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
          ) {
            row.forEach { cell ->
              Text(
                text = cell,
                fontSize = 11.sp,
                color = palette.onSurface,
                modifier = Modifier.weight(1f),
              )
            }
          }
        }
      }
    }
  }
}


@Composable
private fun GeneralSectionBlueprintContent(
  tracks: List<GeneralSectionTrack>,
  palette: ReaderThemePalette,
  modifier: Modifier = Modifier,
) {
  LazyColumn(
    verticalArrangement = Arrangement.spacedBy(10.dp),
    modifier = modifier.padding(bottom = 18.dp),
  ) {
    items(tracks.size) { idx ->
      val track = tracks[idx]
      val trackColor = Color(track.accentHex)
      Surface(
        shape = RoundedCornerShape(14.dp),
        color = palette.surfaceVariant.copy(alpha = 0.6f),
        modifier = Modifier
          .fillMaxWidth()
          .graphicsLayer {
            rotationX = 3f
            cameraDistance = 12f * density
          },
      ) {
        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
          Row(
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.fillMaxWidth(),
          ) {
            Text(
              text = track.title,
              fontSize = 14.sp,
              fontWeight = FontWeight.Bold,
              color = trackColor,
              maxLines = 1,
              softWrap = false,
              overflow = TextOverflow.Ellipsis,
            )
            CompactBadge("${track.totalQuestions}Q", palette)
          }
          track.breakdown.forEach { item ->
            Row(
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.CenterVertically,
              modifier = Modifier.fillMaxWidth(),
            ) {
              Column(modifier = Modifier.weight(1f)) {
                Text(
                  text = item.name,
                  fontSize = 12.sp,
                  fontWeight = FontWeight.SemiBold,
                  color = palette.onSurface,
                )
                Text(
                  text = item.focusTip,
                  fontSize = 11.sp,
                  color = palette.onSurfaceMuted,
                )
              }
              Spacer(Modifier.width(8.dp))
              CompactBadge("${item.questionCount}Q", palette)
            }
          }
        }
      }
    }
  }
}

private data class Study3DCardItem(
  val id: String,
  val category: String,
  val title: String,
  val foundation: String,
  val methodOrDetails: String,
  val workedExample: String?,
  val examTrap: String?,
  val pdfPage: Int?,
)

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun Expanded3DReadingMaterialContent(
  textScale: Float,
  palette: ReaderThemePalette,
  aiClient: RealtimeAiStreamClient,
  primaryApiKey: String,
  secondaryApiKey: String,
  onJumpToPage: (Int) -> Unit,
  modifier: Modifier = Modifier,
) {
  val scope = rememberCoroutineScope()
  val aiNotes = remember { mutableStateMapOf<String, String>() }
  val expandedIds = remember { mutableStateMapOf<String, Boolean>() }
  var loadingId by remember { mutableStateOf<String?>(null) }

  val cards = remember {
    NonHrStudyCatalog.chapters.map { ch ->
      Study3DCardItem(
        id = ch.id,
        category = "${ch.subject} · ${ch.examWeight}",
        title = ch.title,
        foundation = ch.conceptFoundation,
        methodOrDetails = ch.solvingMethod,
        workedExample = ch.workedExample,
        examTrap = ch.examTrap,
        pdfPage = null,
      )
    } + HandbookTocAndSearchIndex.sections.map { sec ->
      Study3DCardItem(
        id = "sec_${sec.sectionNumber}",
        category = sec.part.code,
        title = "${sec.code}: ${sec.title}",
        foundation = "${sec.subtitle} (pp.${sec.startPage}–${sec.endPage})",
        methodOrDetails = HandbookTocAndSearchIndex.getPageContextForAi(sec.startPageIndex),
        workedExample = null,
        examTrap = null,
        pdfPage = sec.startPage,
      )
    }
  }

  LazyColumn(
    verticalArrangement = Arrangement.spacedBy(10.dp),
    modifier = modifier.padding(bottom = 18.dp),
  ) {
    items(cards.size) { idx ->
      val card = cards[idx]
      val isExpanded = expandedIds[card.id] ?: (idx < 2)
      Surface(
        shape = RoundedCornerShape(15.dp),
        color = palette.surfaceVariant.copy(alpha = 0.62f),
        tonalElevation = 2.dp,
        modifier = Modifier
          .fillMaxWidth()
          .clickable { expandedIds[card.id] = !isExpanded }
          .graphicsLayer {
            rotationX = 3f
            cameraDistance = 12f * density
          },
      ) {
        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
          Row(
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.fillMaxWidth(),
          ) {
            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.weight(1f)) {
              CompactBadge(card.category, palette)
              card.pdfPage?.let { CompactBadge("p.$it", palette) }
            }
            CompactBadge(if (isExpanded) "Hide" else "Read", palette)
          }
          Text(
            text = card.title,
            fontSize = (13.5f * textScale).sp,
            fontWeight = FontWeight.Bold,
            color = palette.onSurface,
          )
          Text(
            text = card.foundation,
            fontSize = (12f * textScale).sp,
            lineHeight = (17f * textScale).sp,
            color = palette.onSurface,
          )
          if (isExpanded) {
            Surface(
              shape = RoundedCornerShape(10.dp),
              color = palette.surface,
              modifier = Modifier.fillMaxWidth(),
            ) {
              Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                  text = card.methodOrDetails,
                  fontSize = (11.8f * textScale).sp,
                  lineHeight = (17f * textScale).sp,
                  color = palette.onSurface,
                )
                card.workedExample?.let { ex ->
                  Text(
                    text = ex,
                    fontSize = (11.8f * textScale).sp,
                    fontWeight = FontWeight.SemiBold,
                    color = palette.accent,
                  )
                }
                card.examTrap?.let { trap ->
                  Text(
                    text = trap,
                    fontSize = (11.5f * textScale).sp,
                    color = palette.onWrongContainer,
                  )
                }
              }
            }
          }
          val aiSummary = aiNotes[card.id]
          if (aiSummary != null) {
            Surface(
              shape = RoundedCornerShape(10.dp),
              color = palette.accentContainer.copy(alpha = 0.55f),
              modifier = Modifier.fillMaxWidth(),
            ) {
              FormattedAiText(
                text = aiSummary,
                fontSize = (11.8f * textScale).sp,
                lineHeight = (17f * textScale).sp,
                color = palette.onSurface,
                modifier = Modifier.padding(10.dp),
              )
            }
          }
          FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            card.pdfPage?.let { p ->
              OutlinedButton(onClick = { onJumpToPage(p) }) {
                Text("Open p.$p", fontSize = 11.sp, maxLines = 1, softWrap = false)
              }
            }
            OutlinedButton(
              enabled = loadingId != card.id,
              onClick = {
                scope.launch {
                  loadingId = card.id
                  aiNotes[card.id] = aiClient.explainMcqWithAi(
                    question = "Give high-yield BHEL ET (HR) & CWC/CONCOR revision notes + 2 exam traps for: ${card.title}",
                    correctOption = card.foundation,
                    chosenOption = null,
                    examTrackLabel = "BHEL ET (HR) & PSU CBT",
                    primaryApiKey = primaryApiKey,
                    secondaryApiKey = secondaryApiKey,
                  ).getOrElse { it.message ?: "Add API key in AI & Settings for AI Deep Dive." }
                  loadingId = null
                }
              },
            ) {
              Text(
                text = if (loadingId == card.id) "Researching…" else "AI Deep Dive",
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
}
