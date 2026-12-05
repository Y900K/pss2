package com.aistudio.hrhandbook.intel

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import androidx.work.Constraints
import androidx.work.CoroutineWorker
import androidx.work.ExistingWorkPolicy
import androidx.work.NetworkType
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.aistudio.hrhandbook.R
import com.aistudio.hrhandbook.ai.RealtimeAiStreamClient
import com.aistudio.hrhandbook.data.DailyBriefing
import com.aistudio.hrhandbook.data.ReadingStateStore
import kotlinx.coroutines.flow.first
import java.time.Duration
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.format.DateTimeFormatter
import java.time.temporal.ChronoUnit
import java.util.UUID
import java.util.concurrent.TimeUnit

data class PsuTargetCountdown(
  val organization: String,
  val role: String,
  val milestone: String,
  val targetDate: LocalDate?,
  val daysRemaining: Long?,
  val statusLabel: String,
  val applicationStatus: String = "Watch",
)

/**
 * Pure prompt, countdown, and response-parsing helpers for the Daily PSU HR Intel engine.
 */
object DailyPsuIntelPrompt {
  const val NO_OPENINGS_OPENING_LINE = "No new active PSU HR openings found today."
  const val SECTION_1_HEADER = "1. 24h Scan & Exclusions"
  const val SECTION_2_HEADER = "2. Live Target Tracker"
  const val SECTION_3_HEADER = "3. Dual-Track HR Concept Checkpoint"

  val EXIM_MT_DATE: LocalDate = LocalDate.of(2026, 12, 11)
  val BHEL_PHASE1_DATE: LocalDate = LocalDate.of(2026, 12, 28)
  val BHEL_PHASE2_DATE: LocalDate = LocalDate.of(2027, 1, 27)

  fun computeTargetCountdowns(today: LocalDate = LocalDate.now()): List<PsuTargetCountdown> {
    return listOf(
      buildDatedTarget(
        organization = "India Exim Bank",
        role = "Management Trainee (HR)",
        milestone = "Target Date: 11 Dec 2026",
        targetDate = EXIM_MT_DATE,
        today = today,
        applicationStatus = "TARGET",
      ),
      buildDatedTarget(
        organization = "BHEL",
        role = "ET (HR) — Applied",
        milestone = "Milestone 1: 28 Dec 2026",
        targetDate = BHEL_PHASE1_DATE,
        today = today,
        applicationStatus = "APPLIED",
      ),
      buildDatedTarget(
        organization = "BHEL",
        role = "ET & ST (HR) — Stage 2",
        milestone = "Milestone 2: 27 Jan 2027",
        targetDate = BHEL_PHASE2_DATE,
        today = today,
        applicationStatus = "APPLIED",
      ),
      PsuTargetCountdown(
        organization = "CWC (Central Warehousing Corp)",
        role = "Post-Graduate HR / AM-MT — Applied",
        milestone = "Admit Card & Exam Date Watch",
        targetDate = null,
        daysRemaining = null,
        statusLabel = "Watch CWC Careers",
        applicationStatus = "APPLIED (PG)",
      ),
      PsuTargetCountdown(
        organization = "CONCOR",
        role = "Management Trainee (P&A / HR)",
        milestone = "Exam Given · 49.25/100 · Result Watch",
        targetDate = null,
        daysRemaining = null,
        statusLabel = "Watch CONCOR Result",
        applicationStatus = "GIVEN (49.25)",
      ),
    )
  }

  private fun buildDatedTarget(
    organization: String,
    role: String,
    milestone: String,
    targetDate: LocalDate,
    today: LocalDate,
    applicationStatus: String = "Watch",
  ): PsuTargetCountdown {
    val days = ChronoUnit.DAYS.between(today, targetDate)
    val label = when {
      days > 1 -> "D-$days ($days days left)"
      days == 1L -> "D-1 (Tomorrow)"
      days == 0L -> "Today"
      else -> "Passed (${-days}d ago)"
    }
    return PsuTargetCountdown(
      organization = organization,
      role = role,
      milestone = milestone,
      targetDate = targetDate,
      daysRemaining = days,
      statusLabel = label,
      applicationStatus = applicationStatus,
    )
  }

  fun buildLiveScanPrompt(today: LocalDate = LocalDate.now()): String {
    val countdownSummary = computeTargetCountdowns(today).joinToString("\n") { target ->
      "- [${target.applicationStatus}] ${target.organization} (${target.role}): ${target.milestone} -> ${target.statusLabel}"
    }
    return """
      Today is $today. Run a live Google Search scan (last 24–48 hours) for:
      (A) Updates on the candidate's APPLIED posts: BHEL ET (HR) admit card / exam date / syllabus notices, CWC Post-Graduate HR / AM-MT shortlist or exam date, and CONCOR MT (P&A) result / cutoff updates.
      (B) New similar PG-level Indian PSU / CPSE / Development Bank HR, Personnel & Administration (P&A), and Industrial Relations recruitments (e.g., NTPC, Coal India, AAI, Exim Bank, ONGC, IOCL, GAIL, SAIL, BEL, HAL, PGCIL).

      STRICT ELIGIBILITY & EXCLUSION FILTER:
      - INCLUDE ONLY: Full-time regular Executive / Management Trainee / Officer HR openings for MBA(HR)/PG-HR requiring 0 to 1.5 years experience, accepting either no external test score OR UGC NET Dec 2025 score.
      - EXCLUDE: GATE-only recruitments, UGC NET June 2026+ requirements, internships, apprentices (NAPS/NATS), fixed-term/contractual/off-roll roles, and clerical/non-executive posts.

      OUTPUT FORMAT RULES (MANDATORY):
      - If 0 qualifying new PSU HR openings are found in the last 24h, your VERY FIRST LINE must be exactly:
        $NO_OPENINGS_OPENING_LINE
      - Otherwise, start with: "Found N qualifying PSU HR opening(s) today:" followed by the opening details.
      - Then provide these exact 3 sections:

      ## $SECTION_1_HEADER
      Summarize the 24h scan and explicitly list any excluded notifications (GATE, UGC NET June 2026, apprentice, contract, clerical).

      ## $SECTION_2_HEADER
      Update status and deadlines for these priority targets (computed for $today):
      $countdownSummary

      ## $SECTION_3_HEADER
      Give 1 crisp PSU HR exam/interview checkpoint grounded in post-Nov-2026 Indian law (e.g. 4 Labour Codes effective 21 Nov 2025, PF/EPS/EDLI ₹25,000 ceiling from 17 Sep 2026, ESIC ₹21,000, Income-tax Act 2025 Form 130 / Section 392, or DPDP Rules Nov 2025).
    """.trimIndent()
  }

  fun parseBriefingFromResponse(
    rawText: String,
    isLiveGrounded: Boolean,
    today: LocalDate = LocalDate.now(),
  ): DailyBriefing {
    val cleaned = rawText.trim()
    val lines = cleaned.lines().map { it.trim() }.filter { it.isNotEmpty() }
    val firstLine = lines.firstOrNull().orEmpty()
    val isZeroOpenings = firstLine.startsWith(NO_OPENINGS_OPENING_LINE, ignoreCase = true) ||
      cleaned.contains(NO_OPENINGS_OPENING_LINE, ignoreCase = true)

    val openingLine = if (isZeroOpenings) {
      NO_OPENINGS_OPENING_LINE
    } else {
      firstLine.ifBlank { NO_OPENINGS_OPENING_LINE }
    }

    val sec1 = extractSection(cleaned, "24h Scan", "Live Target Tracker")
    val sec2 = extractSection(cleaned, "Live Target Tracker", "Dual-Track HR Concept Checkpoint")
    val sec3 = extractSection(cleaned, "Dual-Track HR Concept Checkpoint", null)

    val countRegex = Regex("""Found\s+(\d+)\s+qualifying""", RegexOption.IGNORE_CASE)
    val openingsCount = if (isZeroOpenings) {
      0
    } else {
      countRegex.find(cleaned)?.groupValues?.getOrNull(1)?.toIntOrNull() ?: 1
    }

    return DailyBriefing(
      generatedAtIso = LocalDateTime.now().format(DateTimeFormatter.ISO_LOCAL_DATE_TIME),
      openingLine = openingLine,
      scanAndExclusions = sec1.ifBlank { "No qualifying 0–1.5 yr full-time regular executive PSU HR notifications in the last 24h." },
      targetTracker = sec2.ifBlank { buildDefaultTrackerText(today) },
      conceptCheckpoint = sec3.ifBlank { buildRotatingCheckpoint(today) },
      fullMarkdown = cleaned,
      isLiveGrounded = isLiveGrounded,
      newOpeningsCount = openingsCount,
    )
  }

  fun buildOfflineFallbackBriefing(
    today: LocalDate = LocalDate.now(),
    reason: String = "Offline mode or missing Primary AI API key",
  ): DailyBriefing {
    val trackerText = buildDefaultTrackerText(today)
    val checkpoint = buildRotatingCheckpoint(today)
    val scanText = "$reason. Filter active: 0–1.5 yrs exp, full-time regular executive/trainee, " +
      "accepts no-score or UGC NET Dec 2025; excludes GATE, UGC NET June 2026, apprentices, contract & clerical."

    val fullMarkdown = buildString {
      appendLine(NO_OPENINGS_OPENING_LINE)
      appendLine()
      appendLine("## $SECTION_1_HEADER")
      appendLine(scanText)
      appendLine()
      appendLine("## $SECTION_2_HEADER")
      appendLine(trackerText)
      appendLine()
      appendLine("## $SECTION_3_HEADER")
      appendLine(checkpoint)
    }.trim()

    return DailyBriefing(
      generatedAtIso = LocalDateTime.now().format(DateTimeFormatter.ISO_LOCAL_DATE_TIME),
      openingLine = NO_OPENINGS_OPENING_LINE,
      scanAndExclusions = scanText,
      targetTracker = trackerText,
      conceptCheckpoint = checkpoint,
      fullMarkdown = fullMarkdown,
      isLiveGrounded = false,
      newOpeningsCount = 0,
    )
  }

  private fun buildDefaultTrackerText(today: LocalDate): String {
    return computeTargetCountdowns(today).joinToString("\n") { t ->
      "• ${t.organization} — ${t.role}: ${t.milestone} (${t.statusLabel})"
    }
  }

  private fun buildRotatingCheckpoint(today: LocalDate): String {
    val checkpoints = listOf(
      "PF/EPS/EDLI wage ceiling is ₹25,000 effective 17 Sep 2026 (S.O. 5109(E)); ESIC stays ₹21,000 (₹25,000 for PwD). Employer PF is 12% (EPS 8.33% + EPF 3.67%) plus 0.5% admin and 0.5% EDLI.",
      "Under the 4 Labour Codes (in force since 21 Nov 2025; central rules May 2026), allowances above 50% of total pay are added back to wages, FTC staff get gratuity after 1 year, and F&F is due within 2 working days.",
      "Under the Income-tax Act 2025 (from 1 Apr 2026), TDS on salary is Section 392, Form 130 replaces Form 16, Form 124 replaces Form 12BB, and Form 138 replaces Form 24Q.",
      "DPDP Rules (notified Nov 2025) make employers data fiduciaries with core compliance duties starting 13 May 2027 and security-breach penalties up to ₹250 crore.",
    )
    val index = (today.dayOfYear % checkpoints.size).coerceIn(0, checkpoints.lastIndex)
    return checkpoints[index]
  }

  private fun extractSection(
    fullText: String,
    startMarker: String,
    endMarker: String?,
  ): String {
    val startIdx = fullText.indexOf(startMarker, ignoreCase = true)
    if (startIdx < 0) return ""
    val afterHeader = fullText.indexOf('\n', startIdx).let { if (it < 0) startIdx + startMarker.length else it + 1 }
    val endIdx = if (endMarker != null) {
      fullText.indexOf(endMarker, afterHeader, ignoreCase = true).let { if (it < 0) fullText.length else it }
    } else {
      fullText.length
    }
    return fullText.substring(afterHeader, endIdx).trim().trimEnd('#').trim()
  }
}

/**
 * Self-rescheduling 08:00 AM WorkManager worker for the Daily PSU HR Intel scan.
 */
class DailyPsuIntelWorker(
  appContext: Context,
  params: WorkerParameters,
) : CoroutineWorker(appContext, params) {

  companion object {
    const val UNIQUE_SCHEDULE_WORK = "daily_psu_intel_scan"
    const val UNIQUE_IMMEDIATE_WORK = "daily_psu_intel_now"
    const val NOTIFICATION_CHANNEL_ID = "psu_intel_daily_channel"
    const val NOTIFICATION_ID = 20261102
    const val EXTRA_OPEN_PSU_INTEL = "open_psu_intel"

    /**
     * Schedules the next 08:00 AM (or user-configured [hour]:[minute]) [OneTimeWorkRequest].
     */
    fun scheduleNext(
      context: Context,
      hour: Int = 8,
      minute: Int = 0,
    ) {
      val now = LocalDateTime.now()
      var target = LocalDateTime.of(now.toLocalDate(), LocalTime.of(hour.coerceIn(0, 23), minute.coerceIn(0, 59)))
      if (!target.isAfter(now)) {
        target = target.plusDays(1)
      }
      val delayMinutes = Duration.between(now, target).toMinutes().coerceAtLeast(1L)

      val constraints = Constraints.Builder()
        .setRequiredNetworkType(NetworkType.CONNECTED)
        .build()

      val request = OneTimeWorkRequestBuilder<DailyPsuIntelWorker>()
        .setInitialDelay(delayMinutes, TimeUnit.MINUTES)
        .setConstraints(constraints)
        .build()

      WorkManager.getInstance(context).enqueueUniqueWork(
        UNIQUE_SCHEDULE_WORK,
        ExistingWorkPolicy.REPLACE,
        request,
      )
    }

    /**
     * Cancels the scheduled daily PSU intel scan.
     */
    fun cancelSchedule(context: Context) {
      WorkManager.getInstance(context).cancelUniqueWork(UNIQUE_SCHEDULE_WORK)
    }

    /**
     * Enqueues an immediate one-time PSU intel scan and returns its WorkRequest [UUID].
     */
    fun runNow(context: Context): UUID {
      val request = OneTimeWorkRequestBuilder<DailyPsuIntelWorker>().build()
      WorkManager.getInstance(context).enqueueUniqueWork(
        UNIQUE_IMMEDIATE_WORK,
        ExistingWorkPolicy.REPLACE,
        request,
      )
      return request.id
    }
  }

  override suspend fun doWork(): Result {
    val store = ReadingStateStore(applicationContext)
    val prefs = store.state.first()
    val primaryKey = store.getPrimaryAiApiKey()
    val today = LocalDate.now()

    var shouldRetry = false
    val briefing = if (primaryKey.isNotBlank()) {
      val prompt = DailyPsuIntelPrompt.buildLiveScanPrompt(today)
      val aiClient = RealtimeAiStreamClient()
      aiClient.generateGroundedContent(
        primaryApiKey = primaryKey,
        prompt = prompt,
        useSearchGrounding = true,
      ).fold(
        onSuccess = { raw ->
          DailyPsuIntelPrompt.parseBriefingFromResponse(
            rawText = raw,
            isLiveGrounded = true,
            today = today,
          )
        },
        onFailure = { err ->
          if (runAttemptCount < 3) {
            shouldRetry = true
            null
          } else {
            val cachedLive = prefs.savedBriefing?.takeIf { it.isLiveGrounded }
            cachedLive ?: DailyPsuIntelPrompt.buildOfflineFallbackBriefing(
              today = today,
              reason = "Live scan fallback (${err.message ?: "network error"})",
            )
          }
        },
      )
    } else {
      DailyPsuIntelPrompt.buildOfflineFallbackBriefing(
        today = today,
        reason = "Offline scan (add Primary AI key in Live AI Settings for live web search)",
      )
    }

    if (shouldRetry || briefing == null) {
      return Result.retry()
    }

    store.saveDailyBriefing(briefing)
    postIntelNotification(briefing)

    if (prefs.morningEnabled) {
      scheduleNext(applicationContext, prefs.morningHour, prefs.morningMinute)
    }

    return Result.success()
  }

  private fun postIntelNotification(briefing: DailyBriefing) {
    ensureNotificationChannel()

    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
      val granted = ContextCompat.checkSelfPermission(
        applicationContext,
        Manifest.permission.POST_NOTIFICATIONS,
      ) == PackageManager.PERMISSION_GRANTED
      if (!granted) return
    }

    val launchIntent = applicationContext.packageManager
      .getLaunchIntentForPackage(applicationContext.packageName)
      ?.apply {
        flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
        putExtra(EXTRA_OPEN_PSU_INTEL, true)
      }

    val pendingIntent = if (launchIntent != null) {
      PendingIntent.getActivity(
        applicationContext,
        NOTIFICATION_ID,
        launchIntent,
        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
      )
    } else {
      null
    }

    val hasAppliedAlert = briefing.targetTracker.contains("admit", ignoreCase = true) ||
      briefing.targetTracker.contains("result", ignoreCase = true) ||
      briefing.targetTracker.contains("shortlist", ignoreCase = true)
    val title = when {
      briefing.newOpeningsCount > 0 -> "PSU HR Match: ${briefing.newOpeningsCount} New Opening(s)"
      hasAppliedAlert -> "Applied Post Alert (BHEL / CWC / CONCOR)"
      else -> "Daily PSU HR Intel (08:00 AM)"
    }

    val notification = NotificationCompat.Builder(applicationContext, NOTIFICATION_CHANNEL_ID)
      .setSmallIcon(R.mipmap.ic_launcher)
      .setContentTitle(title)
      .setContentText(briefing.openingLine)
      .setStyle(NotificationCompat.BigTextStyle().bigText("${briefing.openingLine}\n${briefing.targetTracker}"))
      .setPriority(
        if (briefing.newOpeningsCount > 0 || hasAppliedAlert) {
          NotificationCompat.PRIORITY_HIGH
        } else {
          NotificationCompat.PRIORITY_DEFAULT
        },
      )
      .setAutoCancel(true)
      .apply {
        if (pendingIntent != null) setContentIntent(pendingIntent)
      }
      .build()

    NotificationManagerCompat.from(applicationContext).notify(NOTIFICATION_ID, notification)
  }

  private fun ensureNotificationChannel() {
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
      val manager = applicationContext.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
        ?: return
      val existing = manager.getNotificationChannel(NOTIFICATION_CHANNEL_ID)
      if (existing == null) {
        val channel = NotificationChannel(
          NOTIFICATION_CHANNEL_ID,
          "Daily PSU HR Intel",
          NotificationManager.IMPORTANCE_DEFAULT,
        ).apply {
          description = "08:00 AM PSU HR & Labour Law briefing notifications"
        }
        manager.createNotificationChannel(channel)
      }
    }
  }
}
