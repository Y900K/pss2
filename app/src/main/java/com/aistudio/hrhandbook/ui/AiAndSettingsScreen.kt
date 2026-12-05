package com.aistudio.hrhandbook.ui

import android.content.Intent
import android.net.Uri
import androidx.core.content.FileProvider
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
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ContentPaste
import androidx.compose.material.icons.filled.Key
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.SystemUpdate
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.aistudio.hrhandbook.BuildConfig
import com.aistudio.hrhandbook.data.ExamTrack
import com.aistudio.hrhandbook.data.ReaderPreferencesState
import com.aistudio.hrhandbook.data.ReaderThemeMode
import com.aistudio.hrhandbook.data.ScrollMode
import com.aistudio.hrhandbook.intel.GitHubReleaseUpdater
import com.aistudio.hrhandbook.intel.ReleaseUpdateInfo
import kotlinx.coroutines.launch
import java.io.File
import kotlin.math.roundToInt

/**
 * Full-screen adaptive AI Key Vault, Display Studio, Exam Track & GitHub Updates workspace.
 * Replaces cramped drawer-nested inputs so pasting, saving, and verifying keys always works
 * cleanly with full IME padding and immediate visible feedback.
 */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun AiAndSettingsScreen(
  state: ReaderPreferencesState,
  palette: ReaderThemePalette,
  initialPrimaryKey: String,
  initialSecondaryKey: String,
  onOpenSidebar: () -> Unit,
  onVerifyPrimaryKey: suspend (String) -> Result<String>,
  onVerifySecondaryKey: suspend (String) -> Result<String>,
  onSavePrimaryKey: (String) -> Unit,
  onSaveSecondaryKey: (String) -> Unit,
  onThemeChange: (ReaderThemeMode) -> Unit,
  onDimmerChange: (Float) -> Unit,
  onGutterChange: (Int) -> Unit,
  onScrollModeChange: (ScrollMode) -> Unit,
  onExamTrackChange: (ExamTrack) -> Unit,
  onToggleLaunchToPdf: (Boolean) -> Unit,
  onToggleMorningSchedule: (Boolean) -> Unit,
  onExportBackup: suspend () -> String,
  onImportBackup: suspend (String) -> Result<String>,
) {
  val clipboard = LocalClipboardManager.current
  val context = LocalContext.current
  val scope = rememberCoroutineScope()

  var primaryInput by remember { mutableStateOf(initialPrimaryKey) }
  var secondaryInput by remember { mutableStateOf(initialSecondaryKey) }
  LaunchedEffect(initialPrimaryKey) {
    if (primaryInput.isBlank() && initialPrimaryKey.isNotBlank()) primaryInput = initialPrimaryKey
  }
  LaunchedEffect(initialSecondaryKey) {
    if (secondaryInput.isBlank() && initialSecondaryKey.isNotBlank()) secondaryInput = initialSecondaryKey
  }

  var showPrimaryPlain by remember { mutableStateOf(false) }
  var showSecondaryPlain by remember { mutableStateOf(false) }
  var statusMessage by remember { mutableStateOf("") }
  var statusIsError by remember { mutableStateOf(false) }
  var isBusy by remember { mutableStateOf(false) }

  var isCheckingUpdate by remember { mutableStateOf(false) }
  var isDownloadingApk by remember { mutableStateOf(false) }
  var downloadPct by remember { mutableIntStateOf(0) }
  var updateInfo by remember { mutableStateOf<ReleaseUpdateInfo?>(null) }
  var updateError by remember { mutableStateOf("") }
  var backupStatus by remember { mutableStateOf("") }
  val updater = remember { GitHubReleaseUpdater() }

  Surface(
    color = palette.background,
    contentColor = palette.onSurface,
    modifier = Modifier
      .fillMaxSize()
      .statusBarsPadding()
      .navigationBarsPadding()
      .imePadding(),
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
            text = "Live AI Vault & Settings",
            fontSize = 18.sp,
            fontWeight = FontWeight.Bold,
            maxLines = 1,
            softWrap = false,
            overflow = TextOverflow.Ellipsis,
          )
        },
      )

      Column(
        verticalArrangement = Arrangement.spacedBy(14.dp),
        modifier = Modifier
          .fillMaxSize()
          .verticalScroll(rememberScrollState())
          .padding(horizontal = 16.dp, vertical = 12.dp),
      ) {
        // 1. Live AI Key Vault Card
        Surface(
          shape = RoundedCornerShape(16.dp),
          color = palette.surface,
          tonalElevation = 1.dp,
          modifier = Modifier.fillMaxWidth(),
        ) {
          Column(
            verticalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier.padding(14.dp),
          ) {
            Row(
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.SpaceBetween,
              modifier = Modifier.fillMaxWidth(),
            ) {
              Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                Icon(Icons.Default.Key, contentDescription = null, tint = palette.accent)
                Spacer(Modifier.width(8.dp))
                Text(
                  text = "AES-256 Encrypted Key Vault",
                  fontSize = 15.sp,
                  fontWeight = FontWeight.Bold,
                  maxLines = 1,
                  softWrap = false,
                  overflow = TextOverflow.Ellipsis,
                )
              }
              Spacer(Modifier.width(8.dp))
              val hasAny = state.hasCustomPrimaryAiKey || primaryInput.isNotBlank() ||
                state.hasCustomSecondaryAiKey || secondaryInput.isNotBlank()
              Surface(
                shape = RoundedCornerShape(999.dp),
                color = if (hasAny) palette.accentContainer else palette.surfaceVariant,
              ) {
                Text(
                  text = if (hasAny) "Configured" else "Not Set",
                  fontSize = 11.sp,
                  fontWeight = FontWeight.SemiBold,
                  color = if (hasAny) palette.onAccentContainer else palette.onSurfaceMuted,
                  maxLines = 1,
                  softWrap = false,
                  modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                )
              }
            }

            if (statusMessage.isNotBlank()) {
              Surface(
                shape = RoundedCornerShape(10.dp),
                color = if (statusIsError) palette.surfaceVariant else palette.accentContainer,
                modifier = Modifier.fillMaxWidth(),
              ) {
                Text(
                  text = statusMessage,
                  fontSize = 12.sp,
                  fontWeight = FontWeight.SemiBold,
                  color = if (statusIsError) palette.onSurface else palette.onAccentContainer,
                  modifier = Modifier.padding(10.dp),
                )
              }
            }

            OutlinedTextField(
              value = primaryInput,
              onValueChange = { primaryInput = it },
              label = { Text("Primary Cloud AI Key (Live Grounded Search)") },
              placeholder = { Text("Paste Primary API key here…") },
              visualTransformation = if (showPrimaryPlain) VisualTransformation.None else PasswordVisualTransformation(),
              textStyle = TextStyle(color = palette.onSurface, fontSize = 14.sp),
              colors = readerOutlinedTextFieldColors(palette),
              trailingIcon = {
                Row {
                  IconButton(onClick = {
                    val clip = clipboard.getText()?.text?.trim().orEmpty()
                    if (clip.isNotBlank()) {
                      primaryInput = clip
                      statusIsError = false
                      statusMessage = "Pasted key from clipboard — tap Save & Verify."
                    } else {
                      statusIsError = true
                      statusMessage = "Clipboard is empty."
                    }
                  }) {
                    Icon(Icons.Default.ContentPaste, contentDescription = "Paste Primary Key")
                  }
                  IconButton(onClick = { showPrimaryPlain = !showPrimaryPlain }) {
                    Icon(
                      if (showPrimaryPlain) Icons.Default.VisibilityOff else Icons.Default.Visibility,
                      contentDescription = "Toggle visibility",
                    )
                  }
                }
              },
              singleLine = true,
              modifier = Modifier.fillMaxWidth(),
            )

            Row(
              horizontalArrangement = Arrangement.spacedBy(8.dp),
              modifier = Modifier.fillMaxWidth().height(IntrinsicSize.Min),
            ) {
              Button(
                onClick = {
                  val clean = primaryInput.trim()
                  if (clean.isBlank()) {
                    statusIsError = true
                    statusMessage = "Enter or paste a Primary Cloud AI key first."
                  } else {
                    onSavePrimaryKey(clean)
                    statusIsError = false
                    statusMessage = "Primary Cloud AI key encrypted & saved locally!"
                  }
                },
                modifier = Modifier.weight(1f).fillMaxHeight(),
              ) {
                Text("Save Key", maxLines = 1, softWrap = false, overflow = TextOverflow.Ellipsis)
              }
              OutlinedButton(
                enabled = !isBusy,
                onClick = {
                  val clean = primaryInput.trim()
                  if (clean.isBlank()) {
                    statusIsError = true
                    statusMessage = "Enter or paste a Primary Cloud AI key first."
                    return@OutlinedButton
                  }
                  onSavePrimaryKey(clean)
                  scope.launch {
                    isBusy = true
                    statusIsError = false
                    statusMessage = "Saved & testing Primary Cloud AI…"
                    onVerifyPrimaryKey(clean)
                      .onSuccess {
                        statusIsError = false
                        statusMessage = "Saved & Verified: $it"
                      }
                      .onFailure {
                        statusIsError = true
                        statusMessage = "Saved locally, verify failed: ${it.message}"
                      }
                    isBusy = false
                  }
                },
                modifier = Modifier.weight(1f).fillMaxHeight(),
              ) {
                Text("Save & Test", maxLines = 1, softWrap = false, overflow = TextOverflow.Ellipsis)
              }
            }

            OutlinedTextField(
              value = secondaryInput,
              onValueChange = { secondaryInput = it },
              label = { Text("Fallback Cloud AI Key (Optional)") },
              placeholder = { Text("Paste Fallback API key here…") },
              visualTransformation = if (showSecondaryPlain) VisualTransformation.None else PasswordVisualTransformation(),
              textStyle = TextStyle(color = palette.onSurface, fontSize = 14.sp),
              colors = readerOutlinedTextFieldColors(palette),
              trailingIcon = {
                Row {
                  IconButton(onClick = {
                    val clip = clipboard.getText()?.text?.trim().orEmpty()
                    if (clip.isNotBlank()) {
                      secondaryInput = clip
                      statusIsError = false
                      statusMessage = "Pasted Fallback key from clipboard — tap Save Key."
                    } else {
                      statusIsError = true
                      statusMessage = "Clipboard is empty."
                    }
                  }) {
                    Icon(Icons.Default.ContentPaste, contentDescription = "Paste Fallback Key")
                  }
                  IconButton(onClick = { showSecondaryPlain = !showSecondaryPlain }) {
                    Icon(
                      if (showSecondaryPlain) Icons.Default.VisibilityOff else Icons.Default.Visibility,
                      contentDescription = "Toggle visibility",
                    )
                  }
                }
              },
              singleLine = true,
              modifier = Modifier.fillMaxWidth(),
            )

            Row(
              horizontalArrangement = Arrangement.spacedBy(8.dp),
              modifier = Modifier.fillMaxWidth().height(IntrinsicSize.Min),
            ) {
              Button(
                onClick = {
                  val clean = secondaryInput.trim()
                  if (clean.isBlank()) {
                    statusIsError = true
                    statusMessage = "Enter or paste a Fallback Cloud AI key first."
                  } else {
                    onSaveSecondaryKey(clean)
                    statusIsError = false
                    statusMessage = "Fallback Cloud AI key encrypted & saved locally!"
                  }
                },
                modifier = Modifier.weight(1f).fillMaxHeight(),
              ) {
                Text("Save Fallback", maxLines = 1, softWrap = false, overflow = TextOverflow.Ellipsis)
              }
              OutlinedButton(
                enabled = !isBusy,
                onClick = {
                  val clean = secondaryInput.trim()
                  if (clean.isBlank()) {
                    statusIsError = true
                    statusMessage = "Enter or paste a Fallback Cloud AI key first."
                    return@OutlinedButton
                  }
                  onSaveSecondaryKey(clean)
                  scope.launch {
                    isBusy = true
                    statusIsError = false
                    statusMessage = "Saved & testing Fallback Cloud AI…"
                    onVerifySecondaryKey(clean)
                      .onSuccess {
                        statusIsError = false
                        statusMessage = "Saved & Verified: $it"
                      }
                      .onFailure {
                        statusIsError = true
                        statusMessage = "Saved locally, verify failed: ${it.message}"
                      }
                    isBusy = false
                  }
                },
                modifier = Modifier.weight(1f).fillMaxHeight(),
              ) {
                Text("Save & Test", maxLines = 1, softWrap = false, overflow = TextOverflow.Ellipsis)
              }
            }
          }
        }

        // 2. Target Exam Focus (All Exams Supported)
        Surface(
          shape = RoundedCornerShape(16.dp),
          color = palette.surface,
          tonalElevation = 1.dp,
          modifier = Modifier.fillMaxWidth(),
        ) {
          Column(verticalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.padding(14.dp)) {
            Text("Target Exam Profile (Multi-Exam)", fontSize = 15.sp, fontWeight = FontWeight.Bold)
            Text(
              text = state.selectedExamTrack.blueprintSummary,
              fontSize = 12.sp,
              color = palette.onSurfaceMuted,
            )
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
              ExamTrack.entries.forEach { track ->
                FilterChip(
                  selected = state.selectedExamTrack == track,
                  onClick = { onExamTrackChange(track) },
                  label = { Text(track.shortLabel, maxLines = 1, softWrap = false) },
                )
              }
            }
          }
        }

        // 3. Display Studio (OLED Eye-Care & Curved-Edge Comfort)
        Surface(
          shape = RoundedCornerShape(16.dp),
          color = palette.surface,
          tonalElevation = 1.dp,
          modifier = Modifier.fillMaxWidth(),
        ) {
          Column(verticalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.padding(14.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
              Icon(Icons.Default.Palette, contentDescription = null, tint = palette.accent)
              Spacer(Modifier.width(8.dp))
              Text("OLED Display Studio", fontSize = 15.sp, fontWeight = FontWeight.Bold)
            }
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
              ReaderThemeMode.entries.forEach { mode ->
                FilterChip(
                  selected = state.themeMode == mode,
                  onClick = { onThemeChange(mode) },
                  label = { Text(ReaderThemeFilters.paletteFor(mode).label, maxLines = 1, softWrap = false) },
                )
              }
            }
            Text("Warm PWM Dimmer: ${(state.warmDimmer * 100).roundToInt()}%", fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
            Slider(value = state.warmDimmer, onValueChange = onDimmerChange, valueRange = 0f..0.45f)
            Text("Curved-Edge Safe Gutter", fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
              listOf(8, 14, 20).forEach { dpVal ->
                FilterChip(
                  selected = state.safeGutterDp == dpVal,
                  onClick = { onGutterChange(dpVal) },
                  label = { Text("${dpVal}dp", maxLines = 1, softWrap = false) },
                )
              }
            }
            Text("PDF Scroll Mode", fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
              FilterChip(
                selected = state.scrollMode == ScrollMode.CONTINUOUS,
                onClick = { onScrollModeChange(ScrollMode.CONTINUOUS) },
                label = { Text("Continuous 144Hz", maxLines = 1, softWrap = false) },
              )
              FilterChip(
                selected = state.scrollMode == ScrollMode.SINGLE_PAGE,
                onClick = { onScrollModeChange(ScrollMode.SINGLE_PAGE) },
                label = { Text("Single-Page", maxLines = 1, softWrap = false) },
              )
            }
            Row(
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.SpaceBetween,
              modifier = Modifier.fillMaxWidth(),
            ) {
              Text("Launch Straight to PDF (Skip Home)", fontSize = 12.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
              Switch(checked = state.launchStraightToPdf, onCheckedChange = onToggleLaunchToPdf)
            }
          }
        }

        // 4. Morning Notification & Free GitHub Updates
        Surface(
          shape = RoundedCornerShape(16.dp),
          color = palette.surface,
          tonalElevation = 1.dp,
          modifier = Modifier.fillMaxWidth(),
        ) {
          Column(verticalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.padding(14.dp)) {
            Row(
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.SpaceBetween,
              modifier = Modifier.fillMaxWidth(),
            ) {
              Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                Icon(Icons.Default.NotificationsActive, contentDescription = null, tint = palette.accent)
                Spacer(Modifier.width(8.dp))
                Text("08:00 AM PSU Job Alert", fontSize = 14.sp, fontWeight = FontWeight.Bold)
              }
              Switch(checked = state.morningEnabled, onCheckedChange = onToggleMorningSchedule)
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
              Icon(Icons.Default.SystemUpdate, contentDescription = null, tint = palette.accent)
              Spacer(Modifier.width(8.dp))
              Text("App Updates · v${BuildConfig.VERSION_NAME}", fontSize = 14.sp, fontWeight = FontWeight.Bold)
            }
            Button(
              enabled = !isCheckingUpdate,
              onClick = {
                scope.launch {
                  isCheckingUpdate = true
                  updateError = ""
                  updater.checkLatestRelease(BuildConfig.VERSION_NAME)
                    .onSuccess { updateInfo = it }
                    .onFailure { updateError = it.message ?: "Update check failed" }
                  isCheckingUpdate = false
                }
              },
              modifier = Modifier.fillMaxWidth(),
            ) {
              Text(if (isCheckingUpdate) "Checking Y900K/pss2…" else "Check Free GitHub Release", maxLines = 1, softWrap = false)
            }
            if (updateError.isNotBlank()) {
              Text(updateError, fontSize = 12.sp, color = palette.onSurfaceMuted)
            }
            updateInfo?.let { info ->
              Text("${info.releaseName} (${info.tagName})", fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
              Text(
                text = "In-place update keeps analytics, API keys, chat history & notes.",
                fontSize = 11.5.sp,
                color = palette.onSurfaceMuted,
              )
              if (isDownloadingApk) {
                LinearProgressIndicator(
                  progress = { (downloadPct / 100f).coerceIn(0f, 1f) },
                  modifier = Modifier.fillMaxWidth(),
                )
                Text("Downloading APK… $downloadPct%", fontSize = 11.5.sp, color = palette.accent)
              }
              if (info.apkDownloadUrl.isNotBlank()) {
                Row(
                  horizontalArrangement = Arrangement.spacedBy(8.dp),
                  modifier = Modifier.fillMaxWidth().height(IntrinsicSize.Min),
                ) {
                  Button(
                    enabled = !isDownloadingApk,
                    onClick = {
                      scope.launch {
                        isDownloadingApk = true
                        downloadPct = 0
                        updateError = ""
                        val apkFile = File(context.cacheDir, "updates/${info.apkName.ifBlank { "HR-Handbook-Update.apk" }}")
                        updater.downloadApkToFile(
                          downloadUrl = info.apkDownloadUrl,
                          targetFile = apkFile,
                          onProgress = { pct -> downloadPct = pct },
                        ).onSuccess { downloaded ->
                          val uri = FileProvider.getUriForFile(
                            context,
                            "${context.packageName}.fileprovider",
                            downloaded,
                          )
                          val installIntent = Intent(Intent.ACTION_VIEW).apply {
                            setDataAndType(uri, "application/vnd.android.package-archive")
                            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_GRANT_READ_URI_PERMISSION)
                          }
                          runCatching { context.startActivity(installIntent) }
                            .onFailure { updateError = "Downloaded to cache, tap Browser Download if installer blocked: ${it.message}" }
                        }.onFailure { err ->
                          updateError = err.message ?: "APK download failed"
                        }
                        isDownloadingApk = false
                      }
                    },
                    modifier = Modifier.weight(1f).fillMaxHeight(),
                  ) {
                    Text("Download & Install", maxLines = 1, softWrap = false, overflow = TextOverflow.Ellipsis)
                  }
                  OutlinedButton(
                    onClick = {
                      context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(info.apkDownloadUrl)))
                    },
                    modifier = Modifier.weight(1f).fillMaxHeight(),
                  ) {
                    Text("Open in Browser", maxLines = 1, softWrap = false, overflow = TextOverflow.Ellipsis)
                  }
                }
              }
            }

            // Backup / Restore Analytics & Learning JSON
            Text("Analytics & Study Backup (JSON)", fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
            Row(
              horizontalArrangement = Arrangement.spacedBy(8.dp),
              modifier = Modifier.fillMaxWidth().height(IntrinsicSize.Min),
            ) {
              OutlinedButton(
                onClick = {
                  scope.launch {
                    val json = onExportBackup()
                    clipboard.setText(AnnotatedString(json))
                    backupStatus = "Copied full analytics, streak & chat backup JSON to clipboard!"
                  }
                },
                modifier = Modifier.weight(1f).fillMaxHeight(),
              ) {
                Text("Copy Backup", maxLines = 1, softWrap = false, overflow = TextOverflow.Ellipsis)
              }
              OutlinedButton(
                onClick = {
                  val clip = clipboard.getText()?.text.orEmpty()
                  if (clip.isBlank()) {
                    backupStatus = "Copy a backup JSON string first, then tap Restore."
                  } else {
                    scope.launch {
                      onImportBackup(clip)
                        .onSuccess { backupStatus = it }
                        .onFailure { backupStatus = "Restore failed: ${it.message}" }
                    }
                  }
                },
                modifier = Modifier.weight(1f).fillMaxHeight(),
              ) {
                Text("Restore Backup", maxLines = 1, softWrap = false, overflow = TextOverflow.Ellipsis)
              }
            }
            if (backupStatus.isNotBlank()) {
              Text(backupStatus, fontSize = 11.5.sp, color = palette.accent)
            }
          }
        }
      }
    }
  }
}
