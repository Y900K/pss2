package com.aistudio.hrhandbook.ui

import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.roundToInt

/**
 * Compact A- / 100% / A+ text zoom control bar for non-PDF reading, quiz, and 3D syllabus screens
 * so users can zoom text size up/down comfortably just like the PDF reader.
 */
@Composable
fun TextZoomBar(
  zoomScale: Float,
  onZoomChange: (Float) -> Unit,
  palette: ReaderThemePalette,
  modifier: Modifier = Modifier,
) {
  Row(
    horizontalArrangement = Arrangement.spacedBy(4.dp),
    verticalAlignment = Alignment.CenterVertically,
    modifier = modifier,
  ) {
    Surface(
      shape = RoundedCornerShape(8.dp),
      color = palette.surfaceVariant,
      onClick = { onZoomChange((zoomScale - 0.1f).coerceIn(0.85f, 1.45f)) },
    ) {
      Text(
        text = "A-",
        fontSize = 11.sp,
        fontWeight = FontWeight.Bold,
        color = palette.onSurface,
        maxLines = 1,
        softWrap = false,
        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
      )
    }
    Surface(
      shape = RoundedCornerShape(8.dp),
      color = palette.accentContainer,
      onClick = { onZoomChange(1.0f) },
    ) {
      Text(
        text = "${(zoomScale * 100).roundToInt()}%",
        fontSize = 11.sp,
        fontWeight = FontWeight.SemiBold,
        color = palette.onAccentContainer,
        maxLines = 1,
        softWrap = false,
        modifier = Modifier.padding(horizontal = 7.dp, vertical = 4.dp),
      )
    }
    Surface(
      shape = RoundedCornerShape(8.dp),
      color = palette.surfaceVariant,
      onClick = { onZoomChange((zoomScale + 0.1f).coerceIn(0.85f, 1.45f)) },
    ) {
      Text(
        text = "A+",
        fontSize = 11.sp,
        fontWeight = FontWeight.Bold,
        color = palette.onSurface,
        maxLines = 1,
        softWrap = false,
        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
      )
    }
  }
}

/**
 * Pinch-to-zoom wrapper for 3D diagrams and visual charts (1.0x to 2.5x) with reset tap.
 */
@Composable
fun PinchZoomDiagramBox(
  modifier: Modifier = Modifier,
  content: @Composable () -> Unit,
) {
  var scale by remember { mutableFloatStateOf(1f) }
  var offset by remember { mutableStateOf(Offset.Zero) }

  Box(
    modifier = modifier
      .pointerInput(Unit) {
        detectTransformGestures { _, pan, zoom, _ ->
          val nextScale = (scale * zoom).coerceIn(1f, 2.5f)
          scale = nextScale
          offset = if (nextScale <= 1.02f) {
            Offset.Zero
          } else {
            val maxPan = (nextScale - 1f) * 260f
            Offset(
              x = (offset.x + pan.x).coerceIn(-maxPan, maxPan),
              y = (offset.y + pan.y).coerceIn(-maxPan, maxPan),
            )
          }
        }
      }
      .graphicsLayer {
        scaleX = scale
        scaleY = scale
        translationX = offset.x
        translationY = offset.y
      },
  ) {
    content()
  }
}
