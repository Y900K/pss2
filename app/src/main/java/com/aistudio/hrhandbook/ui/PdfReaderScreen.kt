package com.aistudio.hrhandbook.ui

import android.graphics.Bitmap
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.calculatePan
import androidx.compose.foundation.gestures.calculateZoom
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.aistudio.hrhandbook.data.HandbookTocAndSearchIndex
import com.aistudio.hrhandbook.data.ReaderThemeMode
import com.aistudio.hrhandbook.data.ScrollMode
import com.aistudio.hrhandbook.pdf.PdfRendererEngine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.launch

/**
 * 144Hz-ready PDF Reader supporting Continuous LazyColumn and Single-Page HorizontalPager.
 * Supports 2-finger pinch-zoom (1x-4x) and double-tap 2.2x zoom without stealing 1-finger scroll at 1x,
 * plus curved-edge horizontal safe gutters for Curved-Edge AMOLED displays.
 */
@Composable
fun PdfReaderScreen(
  pdfEngine: PdfRendererEngine,
  totalPages: Int,
  currentPage: Int,
  jumpRequestToken: Int,
  themeMode: ReaderThemeMode,
  scrollMode: ScrollMode,
  safeGutterDp: Int,
  onCurrentPageChanged: (Int) -> Unit,
  onZoomStateChanged: (Boolean) -> Unit,
  onReaderTap: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val palette = ReaderThemeFilters.paletteFor(themeMode)
  val colorFilter = remember(themeMode) { ReaderThemeFilters.colorFilterFor(themeMode) }

  var zoom by remember { mutableFloatStateOf(1f) }
  var pan by remember { mutableStateOf(Offset.Zero) }
  val isZoomed = zoom > 1.03f

  LaunchedEffect(isZoomed) {
    onZoomStateChanged(isZoomed)
  }

  // Reset zoom when switching scroll mode or jumping to a page
  LaunchedEffect(scrollMode, jumpRequestToken) {
    zoom = 1f
    pan = Offset.Zero
  }

  BoxWithConstraints(
    modifier = modifier
      .fillMaxSize()
      .background(palette.background)
      .clipToBounds(),
  ) {
    val density = LocalDensity.current
    val viewportWidthPx = with(density) { maxWidth.roundToPx().coerceAtLeast(720) }
    val maxPanX = with(density) { (maxWidth.toPx() * (zoom - 1f) * 0.5f).coerceAtLeast(0f) }
    val maxPanY = with(density) { (maxHeight.toPx() * (zoom - 1f) * 0.5f).coerceAtLeast(0f) }

    val gestureModifier = Modifier
      .pointerInput(Unit) {
        detectTapGestures(
          onTap = { onReaderTap() },
          onDoubleTap = {
            if (zoom > 1.15f) {
              zoom = 1f
              pan = Offset.Zero
            } else {
              zoom = 2.2f
            }
          },
        )
      }
      .pointerInput(isZoomed, maxPanX, maxPanY) {
        awaitEachGesture {
          awaitFirstDown(requireUnconsumed = false)
          do {
            val event = awaitPointerEvent()
            val pointerCount = event.changes.count { it.pressed }
            if (pointerCount >= 2) {
              val zoomChange = event.calculateZoom()
              val panChange = event.calculatePan()
              val nextZoom = (zoom * zoomChange).coerceIn(1f, 4f)
              zoom = nextZoom
              if (nextZoom > 1.03f) {
                pan = Offset(
                  x = (pan.x + panChange.x).coerceIn(-maxPanX, maxPanX),
                  y = (pan.y + panChange.y).coerceIn(-maxPanY, maxPanY),
                )
              } else {
                pan = Offset.Zero
              }
              event.changes.forEach { it.consume() }
            } else if (zoom > 1.03f && pointerCount == 1) {
              val panChange = event.calculatePan()
              if (panChange != Offset.Zero) {
                pan = Offset(
                  x = (pan.x + panChange.x).coerceIn(-maxPanX, maxPanX),
                  y = (pan.y + panChange.y).coerceIn(-maxPanY, maxPanY),
                )
                event.changes.forEach { it.consume() }
              }
            }
          } while (event.changes.any { it.pressed })
        }
      }

    Box(
      modifier = Modifier
        .fillMaxSize()
        .then(gestureModifier)
        .graphicsLayer {
          scaleX = zoom
          scaleY = zoom
          translationX = pan.x
          translationY = pan.y
        },
    ) {
      if (scrollMode == ScrollMode.CONTINUOUS) {
        ContinuousPdfList(
          pdfEngine = pdfEngine,
          totalPages = totalPages,
          currentPage = currentPage,
          jumpRequestToken = jumpRequestToken,
          safeGutterDp = safeGutterDp,
          viewportWidthPx = viewportWidthPx,
          activeZoom = zoom,
          palette = palette,
          colorFilter = colorFilter,
          userScrollEnabled = !isZoomed,
          onCurrentPageChanged = onCurrentPageChanged,
        )
      } else {
        SinglePagePdfPager(
          pdfEngine = pdfEngine,
          totalPages = totalPages,
          currentPage = currentPage,
          jumpRequestToken = jumpRequestToken,
          safeGutterDp = safeGutterDp,
          viewportWidthPx = viewportWidthPx,
          activeZoom = zoom,
          palette = palette,
          colorFilter = colorFilter,
          userScrollEnabled = !isZoomed,
          onCurrentPageChanged = onCurrentPageChanged,
        )
      }
    }
  }
}

@Composable
private fun ContinuousPdfList(
  pdfEngine: PdfRendererEngine,
  totalPages: Int,
  currentPage: Int,
  jumpRequestToken: Int,
  safeGutterDp: Int,
  viewportWidthPx: Int,
  activeZoom: Float,
  palette: ReaderThemePalette,
  colorFilter: androidx.compose.ui.graphics.ColorFilter,
  userScrollEnabled: Boolean,
  onCurrentPageChanged: (Int) -> Unit,
) {
  val listState: LazyListState = rememberLazyListState(
    initialFirstVisibleItemIndex = currentPage.coerceIn(0, (totalPages - 1).coerceAtLeast(0)),
  )

  LaunchedEffect(jumpRequestToken) {
    if (jumpRequestToken > 0) {
      val target = currentPage.coerceIn(0, (totalPages - 1).coerceAtLeast(0))
      listState.scrollToItem(target)
    }
  }

  LaunchedEffect(listState) {
    snapshotFlow {
      val layoutInfo = listState.layoutInfo
      val visible = layoutInfo.visibleItemsInfo
      if (visible.isEmpty()) {
        listState.firstVisibleItemIndex
      } else {
        val viewportCenter = (layoutInfo.viewportStartOffset + layoutInfo.viewportEndOffset) / 2
        visible.minByOrNull { item ->
          val itemCenter = item.offset + item.size / 2
          kotlin.math.abs(itemCenter - viewportCenter)
        }?.index ?: listState.firstVisibleItemIndex
      }
    }
      .distinctUntilChanged()
      .collect { visibleIndex ->
        val bounded = visibleIndex.coerceIn(0, (totalPages - 1).coerceAtLeast(0))
        onCurrentPageChanged(bounded)
        pdfEngine.prefetchAdjacent(bounded, viewportWidthPx)
      }
  }

  LazyColumn(
    state = listState,
    userScrollEnabled = userScrollEnabled,
    contentPadding = PaddingValues(
      start = safeGutterDp.dp,
      end = safeGutterDp.dp,
      top = 72.dp,
      bottom = 56.dp,
    ),
    verticalArrangement = Arrangement.spacedBy(12.dp),
    modifier = Modifier.fillMaxSize(),
  ) {
    items(
      count = totalPages,
      key = { it },
    ) { pageIndex ->
      PdfPageCard(
        pdfEngine = pdfEngine,
        pageIndex = pageIndex,
        totalPages = totalPages,
        viewportWidthPx = viewportWidthPx,
        isHighResZoomed = activeZoom > 1.45f && pageIndex == currentPage,
        palette = palette,
        colorFilter = colorFilter,
      )
    }
  }
}

@Composable
private fun SinglePagePdfPager(
  pdfEngine: PdfRendererEngine,
  totalPages: Int,
  currentPage: Int,
  jumpRequestToken: Int,
  safeGutterDp: Int,
  viewportWidthPx: Int,
  activeZoom: Float,
  palette: ReaderThemePalette,
  colorFilter: androidx.compose.ui.graphics.ColorFilter,
  userScrollEnabled: Boolean,
  onCurrentPageChanged: (Int) -> Unit,
) {
  val pagerState = rememberPagerState(
    initialPage = currentPage.coerceIn(0, (totalPages - 1).coerceAtLeast(0)),
    pageCount = { totalPages },
  )
  val scope = rememberCoroutineScope()

  LaunchedEffect(jumpRequestToken) {
    if (jumpRequestToken > 0) {
      val target = currentPage.coerceIn(0, (totalPages - 1).coerceAtLeast(0))
      scope.launch { pagerState.scrollToPage(target) }
    }
  }

  LaunchedEffect(pagerState) {
    snapshotFlow { pagerState.currentPage }
      .distinctUntilChanged()
      .collect { page ->
        onCurrentPageChanged(page)
        pdfEngine.prefetchAdjacent(page, viewportWidthPx)
      }
  }

  HorizontalPager(
    state = pagerState,
    userScrollEnabled = userScrollEnabled,
    contentPadding = PaddingValues(horizontal = safeGutterDp.dp, vertical = 68.dp),
    pageSpacing = 12.dp,
    modifier = Modifier.fillMaxSize(),
  ) { pageIndex ->
    Box(
      modifier = Modifier.fillMaxSize(),
      contentAlignment = Alignment.Center,
    ) {
      PdfPageCard(
        pdfEngine = pdfEngine,
        pageIndex = pageIndex,
        totalPages = totalPages,
        viewportWidthPx = viewportWidthPx,
        isHighResZoomed = activeZoom > 1.45f && pageIndex == currentPage,
        palette = palette,
        colorFilter = colorFilter,
      )
    }
  }
}

@Composable
private fun PdfPageCard(
  pdfEngine: PdfRendererEngine,
  pageIndex: Int,
  totalPages: Int,
  viewportWidthPx: Int,
  isHighResZoomed: Boolean,
  palette: ReaderThemePalette,
  colorFilter: androidx.compose.ui.graphics.ColorFilter,
) {
  var bitmap by remember(pageIndex) { mutableStateOf<Bitmap?>(pdfEngine.getCachedPage(pageIndex)) }

  LaunchedEffect(pageIndex, viewportWidthPx) {
    if (bitmap == null) {
      bitmap = pdfEngine.renderScreenFitPage(pageIndex, viewportWidthPx)
    }
  }

  LaunchedEffect(isHighResZoomed, pageIndex, viewportWidthPx) {
    if (isHighResZoomed) {
      bitmap = pdfEngine.renderZoomedPage(pageIndex, scale = 2.5f, viewportWidthPx = viewportWidthPx)
    }
  }

  val section = remember(pageIndex) { HandbookTocAndSearchIndex.sectionForPageIndex(pageIndex) }

  Surface(
    shape = RoundedCornerShape(10.dp),
    color = palette.surface,
    tonalElevation = if (palette.isDark) 0.dp else 2.dp,
    shadowElevation = if (palette.isDark) 0.dp else 2.dp,
    modifier = Modifier.fillMaxWidth(),
  ) {
    Box(
      modifier = Modifier
        .fillMaxWidth()
        .clip(RoundedCornerShape(10.dp)),
    ) {
      val rendered = bitmap
      if (rendered != null) {
        val ratio = (rendered.width.toFloat() / rendered.height.toFloat()).coerceIn(0.55f, 1.8f)
        Image(
          bitmap = rendered.asImageBitmap(),
          contentDescription = "Page ${pageIndex + 1} of $totalPages",
          contentScale = ContentScale.FillWidth,
          colorFilter = colorFilter,
          modifier = Modifier
            .fillMaxWidth()
            .aspectRatio(ratio),
        )
      } else {
        Box(
          modifier = Modifier
            .fillMaxWidth()
            .aspectRatio(0.707f)
            .background(palette.surfaceVariant),
          contentAlignment = Alignment.Center,
        ) {
          CircularProgressIndicator(color = palette.accent)
        }
      }

      // Subtle corner page badge
      Surface(
        shape = RoundedCornerShape(999.dp),
        color = palette.pillBackground,
        modifier = Modifier
          .align(Alignment.BottomEnd)
          .padding(8.dp),
      ) {
        Text(
          text = "${section?.code ?: "Roadmap"} · p.${pageIndex + 1}/$totalPages",
          fontSize = 10.sp,
          fontWeight = FontWeight.Medium,
          color = palette.onSurfaceMuted,
          maxLines = 1,
          softWrap = false,
          overflow = TextOverflow.Ellipsis,
          modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
        )
      }
    }
  }
}
