package com.aistudio.hrhandbook.intel

import com.aistudio.hrhandbook.BuildConfig
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONObject
import java.io.File
import java.io.FileOutputStream
import java.util.concurrent.TimeUnit

data class ReleaseUpdateInfo(
  val tagName: String,
  val releaseName: String,
  val apkName: String,
  val apkDownloadUrl: String,
  val apkSizeBytes: Long,
  val publishedAt: String,
  val releaseNotes: String,
  val isNewerAvailable: Boolean,
)

/**
 * Checks the `Y900K/pss2` GitHub `latest-apk` release for free OTA APK updates.
 */
class GitHubReleaseUpdater(
  private val httpClient: OkHttpClient = OkHttpClient.Builder()
    .connectTimeout(15, TimeUnit.SECONDS)
    .readTimeout(20, TimeUnit.SECONDS)
    .build(),
) {
  companion object {
    const val REPO_OWNER = "Y900K"
    const val REPO_NAME = "pss2"
    const val RELEASE_TAG = "latest-apk"
    const val RELEASE_API_URL =
      "https://api.github.com/repos/$REPO_OWNER/$REPO_NAME/releases/tags/$RELEASE_TAG"
    const val RELEASE_PAGE_URL =
      "https://github.com/$REPO_OWNER/$REPO_NAME/releases/tag/$RELEASE_TAG"

    /**
     * Parses a GitHub Releases API JSON payload for `Y900K/pss2` (`latest-apk`).
     */
    fun parseReleaseJson(
      rawJson: String,
      currentVersionName: String = BuildConfig.VERSION_NAME,
    ): ReleaseUpdateInfo {
      val root = JSONObject(rawJson)
      val tagName = root.optString("tag_name", RELEASE_TAG)
      val releaseName = root.optString("name", "HR Handbook 2026 ($tagName)")
      val publishedAt = root.optString("published_at", "")
      val body = root.optString("body", "")

      val assets = root.optJSONArray("assets")
      var apkName = ""
      var apkUrl = RELEASE_PAGE_URL
      var apkSize = 0L
      if (assets != null) {
        for (i in 0 until assets.length()) {
          val asset = assets.optJSONObject(i) ?: continue
          val name = asset.optString("name")
          if (name.endsWith(".apk", ignoreCase = true)) {
            apkName = name
            apkUrl = asset.optString("browser_download_url", RELEASE_PAGE_URL)
            apkSize = asset.optLong("size", 0L)
            break
          }
        }
      }

      val isNewer = isRemoteVersionNewer(
        remoteText = "$releaseName $apkName",
        currentVersionName = currentVersionName,
      )

      return ReleaseUpdateInfo(
        tagName = tagName,
        releaseName = releaseName,
        apkName = apkName,
        apkDownloadUrl = apkUrl,
        apkSizeBytes = apkSize,
        publishedAt = publishedAt,
        releaseNotes = body,
        isNewerAvailable = isNewer,
      )
    }

    internal fun isRemoteVersionNewer(
      remoteText: String,
      currentVersionName: String,
    ): Boolean {
      val versionRegex = Regex("""(?:^|[^0-9.])(\d+)\.(\d+)(?:\.(\d+))?\b""")
      val currentMatch = versionRegex.find(currentVersionName) ?: return false
      val curTuple = listOf(
        currentMatch.groupValues[1].toIntOrNull() ?: 0,
        currentMatch.groupValues[2].toIntOrNull() ?: 0,
        currentMatch.groupValues[3].toIntOrNull() ?: 0,
      )

      val remoteMatches = versionRegex.findAll(remoteText).map { m ->
        listOf(
          m.groupValues[1].toIntOrNull() ?: 0,
          m.groupValues[2].toIntOrNull() ?: 0,
          m.groupValues[3].toIntOrNull() ?: 0,
        )
      }.toList()

      return remoteMatches.any { remote ->
        for (i in 0..2) {
          if (remote[i] > curTuple[i]) return@any true
          if (remote[i] < curTuple[i]) return@any false
        }
        false
      }
    }
  }

  suspend fun checkLatestRelease(
    currentVersionName: String = BuildConfig.VERSION_NAME,
  ): Result<ReleaseUpdateInfo> = withContext(Dispatchers.IO) {
    runCatching {
      val request = Request.Builder()
        .url(RELEASE_API_URL)
        .addHeader("Accept", "application/vnd.github+json")
        .addHeader("User-Agent", "HRHandbookReader/${BuildConfig.VERSION_NAME}")
        .build()

      httpClient.newCall(request).execute().use { response ->
        val raw = response.body?.string().orEmpty()
        if (!response.isSuccessful) {
          error("GitHub API HTTP ${response.code}")
        }
        parseReleaseJson(raw, currentVersionName)
      }
    }
  }

  /**
   * Streams the release APK directly to [targetFile] so Android can perform an in-place
   * update without losing DataStore analytics, keys, or study progress.
   */
  suspend fun downloadApkToFile(
    downloadUrl: String,
    targetFile: File,
    onProgress: (Int) -> Unit = {},
  ): Result<File> = withContext(Dispatchers.IO) {
    runCatching {
      targetFile.parentFile?.mkdirs()
      val request = Request.Builder()
        .url(downloadUrl)
        .addHeader("User-Agent", "HRHandbookReader/${BuildConfig.VERSION_NAME}")
        .build()

      httpClient.newCall(request).execute().use { response ->
        if (!response.isSuccessful) {
          error("APK download failed: HTTP ${response.code}")
        }
        val body = response.body ?: error("Empty APK response body")
        val total = body.contentLength()
        val tempFile = File(targetFile.parentFile, "${targetFile.name}.part")
        body.byteStream().use { input ->
          FileOutputStream(tempFile).use { output ->
            val buf = ByteArray(16 * 1024)
            var downloaded = 0L
            var lastPct = -1
            while (true) {
              val read = input.read(buf)
              if (read <= 0) break
              output.write(buf, 0, read)
              downloaded += read
              if (total > 0L) {
                val pct = ((downloaded * 100L) / total).toInt().coerceIn(0, 100)
                if (pct != lastPct) {
                  lastPct = pct
                  onProgress(pct)
                }
              }
            }
          }
        }
        if (targetFile.exists()) targetFile.delete()
        if (!tempFile.renameTo(targetFile)) {
          tempFile.copyTo(targetFile, overwrite = true)
          tempFile.delete()
        }
        onProgress(100)
        targetFile
      }
    }
  }
}
