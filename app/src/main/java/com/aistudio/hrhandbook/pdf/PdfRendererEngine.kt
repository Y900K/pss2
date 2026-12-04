package com.aistudio.hrhandbook.pdf

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.pdf.PdfRenderer
import android.os.ParcelFileDescriptor
import android.util.LruCache
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancelChildren
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream

/**
 * Thread-safe two-tier PDF rendering engine backed by Android's [PdfRenderer].
 *
 * - Copies `assets/HR_Payroll_Labour_Law_Handbook.pdf` once to [Context.getFilesDir].
 * - Serializes all [PdfRenderer.openPage] calls via [renderMutex] on a single-threaded
 *   [Dispatchers.IO] dispatcher and always closes each page with `.use {}`.
 * - Always fills every target [Bitmap] with [Color.WHITE] before calling `page.render`
 *   so dark and AMOLED color-inversion filters render cleanly without transparent artifacts.
 * - Tier 1: 1.5x screen-fit [LruCache] bounded to <= 1/8 of JVM max heap.
 * - Tier 2: on-demand 2.5x active zoomed page rendering.
 */
class PdfRendererEngine(
  private val context: Context,
) {
  companion object {
    const val ASSET_PDF_NAME = "HR_Payroll_Labour_Law_Handbook.pdf"
    const val TOTAL_HANDBOOK_PAGES = 30
    const val SCREEN_FIT_SCALE = 1.5f
    const val ZOOM_SCALE = 2.5f
  }

  @OptIn(ExperimentalCoroutinesApi::class)
  private val pdfDispatcher: CoroutineDispatcher = Dispatchers.IO.limitedParallelism(1)
  private val renderMutex = Mutex()
  private val prefetchScope = CoroutineScope(SupervisorJob() + pdfDispatcher)

  private var fileDescriptor: ParcelFileDescriptor? = null
  private var pdfRenderer: PdfRenderer? = null
  private var cachedPageCount: Int = TOTAL_HANDBOOK_PAGES
  private var isClosed: Boolean = false
  private var activeZoomBitmap: Bitmap? = null

  private val maxCacheKb: Int = ((Runtime.getRuntime().maxMemory() / 1024L) / 8L)
    .toInt()
    .coerceAtLeast(16 * 1024)

  private val pageCache = object : LruCache<Int, Bitmap>(maxCacheKb) {
    override fun sizeOf(key: Int, value: Bitmap): Int {
      return (value.allocationByteCount / 1024).coerceAtLeast(1)
    }
  }

  /**
   * Returns the cached 1.5x screen-fit [Bitmap] for [pageIndex] if already rendered.
   */
  fun getCachedPage(pageIndex: Int): Bitmap? {
    val bmp = pageCache.get(pageIndex)
    return if (bmp != null && !bmp.isRecycled) bmp else null
  }

  /**
   * Returns the total page count of the loaded PDF (30 for the handbook).
   */
  suspend fun getPageCount(): Int = withContext(pdfDispatcher) {
    renderMutex.withLock {
      val renderer = ensureRendererLocked()
      cachedPageCount = renderer.pageCount
      cachedPageCount
    }
  }

  /**
   * Renders (or returns from the 1.5x [LruCache]) the screen-fit [Bitmap] for [pageIndex].
   */
  suspend fun renderScreenFitPage(
    pageIndex: Int,
    viewportWidthPx: Int = 1080,
  ): Bitmap = withContext(pdfDispatcher) {
    getCachedPage(pageIndex)?.let { return@withContext it }

    renderMutex.withLock {
      if (isClosed) return@withLock getCachedPage(pageIndex) ?: Bitmap.createBitmap(1, 1, Bitmap.Config.ARGB_8888)
      getCachedPage(pageIndex)?.let { return@withLock it }
      val renderer = ensureRendererLocked()
      require(pageIndex in 0 until renderer.pageCount) {
        "Invalid pageIndex=$pageIndex (pageCount=${renderer.pageCount})"
      }

      renderer.openPage(pageIndex).use { page ->
        val clampedViewport = viewportWidthPx.coerceIn(720, 1272)
        val targetWidth = maxOf(
          (page.width * SCREEN_FIT_SCALE).toInt(),
          (clampedViewport * 1.15f).toInt(),
        ).coerceAtMost(1440)
        val aspect = page.height.toFloat() / page.width.toFloat().coerceAtLeast(1f)
        val targetHeight = (targetWidth * aspect).toInt().coerceAtLeast(1)

        val bitmap = Bitmap.createBitmap(targetWidth, targetHeight, Bitmap.Config.ARGB_8888)
        Canvas(bitmap).drawColor(Color.WHITE)
        page.render(bitmap, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
        pageCache.put(pageIndex, bitmap)
        bitmap
      }
    }
  }

  /**
   * Renders an on-demand high-resolution zoomed [Bitmap] (default 2.5x) for [pageIndex].
   * Not placed in the 1.5x [LruCache] to preserve memory headroom on 144Hz scroll.
   */
  suspend fun renderZoomedPage(
    pageIndex: Int,
    scale: Float = ZOOM_SCALE,
    viewportWidthPx: Int = 1080,
  ): Bitmap = withContext(pdfDispatcher) {
    renderMutex.withLock {
      if (isClosed) return@withLock Bitmap.createBitmap(1, 1, Bitmap.Config.ARGB_8888)
      val renderer = ensureRendererLocked()
      require(pageIndex in 0 until renderer.pageCount) {
        "Invalid pageIndex=$pageIndex (pageCount=${renderer.pageCount})"
      }

      renderer.openPage(pageIndex).use { page ->
        val normalizedScale = scale.coerceIn(1.5f, 4.0f)
        val clampedViewport = viewportWidthPx.coerceIn(720, 1272)
        val targetWidth = maxOf(
          (page.width * normalizedScale).toInt(),
          (clampedViewport * (normalizedScale / SCREEN_FIT_SCALE)).toInt(),
        ).coerceAtMost(2600)
        val aspect = page.height.toFloat() / page.width.toFloat().coerceAtLeast(1f)
        val targetHeight = (targetWidth * aspect).toInt().coerceAtLeast(1)

        val prevZoom = activeZoomBitmap
        if (prevZoom != null && !prevZoom.isRecycled) {
          prevZoom.recycle()
        }
        val bitmap = Bitmap.createBitmap(targetWidth, targetHeight, Bitmap.Config.ARGB_8888)
        Canvas(bitmap).drawColor(Color.WHITE)
        page.render(bitmap, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
        activeZoomBitmap = bitmap
        bitmap
      }
    }
  }

  /**
   * Asynchronously pre-fetches adjacent pages (`currentPage - 1` and `currentPage + 1`)
   * into the Tier-1 [LruCache].
   */
  fun prefetchAdjacent(
    currentPage: Int,
    viewportWidthPx: Int = 1080,
  ) {
    val candidates = listOf(currentPage + 1, currentPage - 1)
      .filter { it in 0 until cachedPageCount }
    for (pageIdx in candidates) {
      if (getCachedPage(pageIdx) == null) {
        prefetchScope.launch {
          runCatching { renderScreenFitPage(pageIdx, viewportWidthPx) }
        }
      }
    }
  }

  /**
   * Clears the Tier-1 page cache.
   */
  fun clearCache() {
    pageCache.evictAll()
  }

  /**
   * Releases the [PdfRenderer], [ParcelFileDescriptor], and cached bitmaps.
   */
  fun close() {
    isClosed = true
    prefetchScope.coroutineContext.cancelChildren()
    pageCache.evictAll()
    activeZoomBitmap?.let { bmp -> if (!bmp.isRecycled) bmp.recycle() }
    activeZoomBitmap = null
    runCatching { pdfRenderer?.close() }
    runCatching { fileDescriptor?.close() }
    pdfRenderer = null
    fileDescriptor = null
  }

  private fun ensureRendererLocked(): PdfRenderer {
    pdfRenderer?.let { return it }
    val pdfFile = ensurePdfCopiedToFilesDir()
    val pfd = ParcelFileDescriptor.open(pdfFile, ParcelFileDescriptor.MODE_READ_ONLY)
    val renderer = PdfRenderer(pfd)
    fileDescriptor = pfd
    pdfRenderer = renderer
    cachedPageCount = renderer.pageCount
    return renderer
  }

  private fun ensurePdfCopiedToFilesDir(): File {
    val outFile = File(context.filesDir, ASSET_PDF_NAME)
    if (outFile.exists() && outFile.length() > 0L) {
      return outFile
    }
    val tempFile = File(context.filesDir, "$ASSET_PDF_NAME.tmp")
    context.assets.open(ASSET_PDF_NAME).use { input ->
      FileOutputStream(tempFile).use { output ->
        input.copyTo(output)
        output.fd.sync()
      }
    }
    if (!tempFile.renameTo(outFile)) {
      tempFile.copyTo(outFile, overwrite = true)
      tempFile.delete()
    }
    return outFile
  }
}
