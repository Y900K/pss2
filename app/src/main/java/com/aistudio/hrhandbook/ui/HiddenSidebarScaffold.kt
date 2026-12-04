package com.aistudio.hrhandbook.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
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
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.systemGestureExclusion
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Analytics
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.BookmarkBorder
import androidx.compose.material.icons.filled.ChatBubbleOutline
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.Key
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.Quiz
import androidx.compose.material.icons.filled.Radar
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.School
import androidx.compose.material.icons.filled.SystemUpdate
import androidx.compose.material3.Button
import androidx.compose.material3.DrawerValue
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ModalDrawerSheet
import androidx.compose.material3.ModalNavigationDrawer
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberDrawerState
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
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.aistudio.hrhandbook.data.HandbookTocAndSearchIndex
import com.aistudio.hrhandbook.data.ReaderPreferencesState
import com.aistudio.hrhandbook.data.ReaderThemeMode
import com.aistudio.hrhandbook.data.ScrollMode
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

private enum class SidebarTab(val label: String) {
  TOC("TOC & Search"),
  NOTES("Bookmarks"),
  DISPLAY("Display"),
  AI_KEYS("AI Keys"),
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun HiddenSidebarScaffold(
  state: ReaderPreferencesState,
  currentPageIndex: Int,
  totalPages: Int,
  isZoomed: Boolean,
  pillRevealTick: Int,
  palette: ReaderThemePalette,
  initialPrimaryKey: String,
  initialSecondaryKey: String,
  onJumpToPage: (Int) -> Unit,
  onToggleBookmark: (Int) -> Unit,
  onSavePageNote: (Int, String) -> Unit,
  onThemeChange: (ReaderThemeMode) -> Unit,
  onDimmerChange: (Float) -> Unit,
  onGutterChange: (Int) -> Unit,
  onScrollModeChange: (ScrollMode) -> Unit,
  onVerifyPrimaryKey: suspend (String) -> Result<String>,
  onVerifySecondaryKey: suspend (String) -> Result<String>,
  onSavePrimaryKey: (String) -> Unit,
  onSaveSecondaryKey: (String) -> Unit,
  onOpenVisualConcept: () -> Unit,
  onOpenChatbot: () -> Unit,
  onOpenDailyIntel: () -> Unit,
  onOpenFlashcardsQuiz: () -> Unit,
  onOpenBhelSyllabus: () -> Unit,
  onOpenAnalytics: () -> Unit,
  onOpenUpdates: () -> Unit,
  content: @Composable () -> Unit,
) {
  val drawerState = rememberDrawerState(initialValue = DrawerValue.Closed)
  val scope = rememberCoroutineScope()
  val section = remember(currentPageIndex) {
    HandbookTocAndSearchIndex.sectionForPageIndex(currentPageIndex)
  }

  var showPill by remember { mutableStateOf(true) }
  LaunchedEffect(pillRevealTick, currentPageIndex, drawerState.isOpen) {
    showPill = true
    if (!drawerState.isOpen) {
      delay(3500L)
      showPill = false
    }
  }

  ModalNavigationDrawer(
    drawerState = drawerState,
    gesturesEnabled = !isZoomed,
    drawerContent = {
      ModalDrawerSheet(
        drawerContainerColor = palette.surface,
        drawerContentColor = palette.onSurface,
        windowInsets = WindowInsets(0, 0, 0, 0),
        modifier = Modifier
          .width(332.dp)
          .fillMaxHeight()
          .statusBarsPadding()
          .navigationBarsPadding(),
      ) {
        SidebarContent(
          state = state,
          currentPageIndex = currentPageIndex,
          palette = palette,
          initialPrimaryKey = initialPrimaryKey,
          initialSecondaryKey = initialSecondaryKey,
          onJumpToPage = { pageIdx ->
            onJumpToPage(pageIdx)
            scope.launch { drawerState.close() }
          },
          onToggleBookmark = onToggleBookmark,
          onSavePageNote = onSavePageNote,
          onThemeChange = onThemeChange,
          onDimmerChange = onDimmerChange,
          onGutterChange = onGutterChange,
          onScrollModeChange = onScrollModeChange,
          onVerifyPrimaryKey = onVerifyPrimaryKey,
          onVerifySecondaryKey = onVerifySecondaryKey,
          onSavePrimaryKey = onSavePrimaryKey,
          onSaveSecondaryKey = onSaveSecondaryKey,
          onOpenDailyIntel = {
            scope.launch { drawerState.close() }
            onOpenDailyIntel()
          },
          onOpenFlashcardsQuiz = {
            scope.launch { drawerState.close() }
            onOpenFlashcardsQuiz()
          },
          onOpenBhelSyllabus = {
            scope.launch { drawerState.close() }
            onOpenBhelSyllabus()
          },
          onOpenAnalytics = {
            scope.launch { drawerState.close() }
            onOpenAnalytics()
          },
          onOpenUpdates = {
            scope.launch { drawerState.close() }
            onOpenUpdates()
          },
        )
      }
    },
  ) {
    Box(modifier = Modifier.fillMaxSize()) {
      content()

      // Left-edge 40px exclusion strip for Curved-Edge AMOLED glass
      Box(
        modifier = Modifier
          .fillMaxHeight()
          .width(20.dp)
          .align(Alignment.CenterStart)
          .systemGestureExclusion { layoutCoords ->
            Rect(0f, 0f, 40f, layoutCoords.size.height.toFloat())
          },
      )

      // Auto-fading translucent floating pill (ZERO permanent bottom bar)
      AnimatedVisibility(
        visible = showPill,
        enter = fadeIn(),
        exit = fadeOut(),
        modifier = Modifier
          .align(Alignment.TopCenter)
          .statusBarsPadding()
          .padding(top = 8.dp, start = 12.dp, end = 12.dp),
      ) {
        Surface(
          shape = RoundedCornerShape(999.dp),
          color = palette.pillBackground,
          shadowElevation = 4.dp,
        ) {
          Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp),
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
          ) {
            IconButton(
              onClick = { scope.launch { drawerState.open() } },
              modifier = Modifier.height(34.dp).width(34.dp),
            ) {
              Icon(
                imageVector = Icons.Default.Menu,
                contentDescription = "Open Sidebar",
                tint = palette.onSurface,
              )
            }
            Text(
              text = "${section?.code ?: "Roadmap"} · p.${currentPageIndex + 1}/$totalPages",
              fontSize = 12.sp,
              fontWeight = FontWeight.SemiBold,
              color = palette.onSurface,
              maxLines = 1,
              softWrap = false,
              overflow = TextOverflow.Ellipsis,
              modifier = Modifier
                .clickable { scope.launch { drawerState.open() } }
                .padding(horizontal = 4.dp),
            )
            Surface(
              shape = RoundedCornerShape(999.dp),
              color = palette.accentContainer,
              onClick = onOpenVisualConcept,
            ) {
              Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp),
              ) {
                Icon(
                  imageVector = Icons.Default.GraphicEq,
                  contentDescription = null,
                  tint = palette.onAccentContainer,
                  modifier = Modifier.height(14.dp).width(14.dp),
                )
                Spacer(Modifier.width(4.dp))
                Text(
                  text = "Visual",
                  fontSize = 11.sp,
                  fontWeight = FontWeight.SemiBold,
                  color = palette.onAccentContainer,
                  maxLines = 1,
                  softWrap = false,
                  overflow = TextOverflow.Ellipsis,
                )
              }
            }
            Surface(
              shape = RoundedCornerShape(999.dp),
              color = palette.surfaceVariant,
              onClick = onOpenChatbot,
            ) {
              Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp),
              ) {
                Icon(
                  imageVector = Icons.Default.ChatBubbleOutline,
                  contentDescription = "AI Tutor",
                  tint = palette.onSurface,
                  modifier = Modifier.height(14.dp).width(14.dp),
                )
                Spacer(Modifier.width(4.dp))
                Text(
                  text = "AI",
                  fontSize = 11.sp,
                  fontWeight = FontWeight.SemiBold,
                  color = palette.onSurface,
                  maxLines = 1,
                  softWrap = false,
                  overflow = TextOverflow.Ellipsis,
                )
              }
            }
          }
        }
      }
    }
  }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun SidebarContent(
  state: ReaderPreferencesState,
  currentPageIndex: Int,
  palette: ReaderThemePalette,
  initialPrimaryKey: String,
  initialSecondaryKey: String,
  onJumpToPage: (Int) -> Unit,
  onToggleBookmark: (Int) -> Unit,
  onSavePageNote: (Int, String) -> Unit,
  onThemeChange: (ReaderThemeMode) -> Unit,
  onDimmerChange: (Float) -> Unit,
  onGutterChange: (Int) -> Unit,
  onScrollModeChange: (ScrollMode) -> Unit,
  onVerifyPrimaryKey: suspend (String) -> Result<String>,
  onVerifySecondaryKey: suspend (String) -> Result<String>,
  onSavePrimaryKey: (String) -> Unit,
  onSaveSecondaryKey: (String) -> Unit,
  onOpenDailyIntel: () -> Unit,
  onOpenFlashcardsQuiz: () -> Unit,
  onOpenBhelSyllabus: () -> Unit,
  onOpenAnalytics: () -> Unit,
  onOpenUpdates: () -> Unit,
) {
  var selectedTab by remember { mutableStateOf(SidebarTab.TOC) }
  var searchQuery by remember { mutableStateOf("") }
  val searchResults = remember(searchQuery) { HandbookTocAndSearchIndex.search(searchQuery) }

  Column(
    modifier = Modifier
      .fillMaxSize()
      .padding(horizontal = 14.dp, vertical = 10.dp),
  ) {
    Text(
      text = "HR Handbook 2026",
      fontSize = 18.sp,
      fontWeight = FontWeight.Bold,
      color = palette.onSurface,
      maxLines = 1,
      softWrap = false,
      overflow = TextOverflow.Ellipsis,
    )
    Text(
      text = "Nov 2026 Ed · Curved-Edge AMOLED",
      fontSize = 11.sp,
      color = palette.onSurfaceMuted,
      maxLines = 1,
      softWrap = false,
      overflow = TextOverflow.Ellipsis,
    )

    Spacer(Modifier.height(10.dp))

    // Study & Intel Launchers inside Hidden Sidebar
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
      Row(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        modifier = Modifier.fillMaxWidth().height(IntrinsicSize.Min),
      ) {
        SidebarToolButton("PSU Intel", Icons.Default.Radar, palette, onOpenDailyIntel, Modifier.weight(1f).fillMaxHeight())
        SidebarToolButton("Quiz & Cards", Icons.Default.Quiz, palette, onOpenFlashcardsQuiz, Modifier.weight(1f).fillMaxHeight())
      }
      Row(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        modifier = Modifier.fillMaxWidth().height(IntrinsicSize.Min),
      ) {
        SidebarToolButton("Analytics", Icons.Default.Analytics, palette, onOpenAnalytics, Modifier.weight(1f).fillMaxHeight())
        SidebarToolButton("Updates", Icons.Default.SystemUpdate, palette, onOpenUpdates, Modifier.weight(1f).fillMaxHeight())
      }
      SidebarToolButton(
        label = "BHEL 240Q Core HR Syllabus (3D)",
        icon = Icons.Default.School,
        palette = palette,
        onClick = onOpenBhelSyllabus,
        modifier = Modifier.fillMaxWidth(),
      )
    }

    Spacer(Modifier.height(10.dp))

    FlowRow(
      horizontalArrangement = Arrangement.spacedBy(6.dp),
      verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
      SidebarTab.entries.forEach { tab ->
        FilterChip(
          selected = selectedTab == tab,
          onClick = { selectedTab = tab },
          label = {
            Text(
              text = tab.label,
              fontSize = 11.sp,
              maxLines = 1,
              softWrap = false,
              overflow = TextOverflow.Ellipsis,
            )
          },
        )
      }
    }

    HorizontalDivider(color = palette.divider, modifier = Modifier.padding(vertical = 6.dp))

    when (selectedTab) {
      SidebarTab.TOC -> {
        OutlinedTextField(
          value = searchQuery,
          onValueChange = { searchQuery = it },
          placeholder = { Text("Search 30 pages (e.g. Form 130)…", fontSize = 12.sp) },
          leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
          singleLine = true,
          modifier = Modifier.fillMaxWidth(),
        )
        Spacer(Modifier.height(8.dp))
        LazyColumn(
          verticalArrangement = Arrangement.spacedBy(6.dp),
          modifier = Modifier.fillMaxSize(),
        ) {
          if (searchQuery.isNotBlank()) {
            items(searchResults, key = { it.pageIndex }) { hit ->
              Surface(
                shape = RoundedCornerShape(10.dp),
                color = palette.surfaceVariant,
                onClick = { onJumpToPage(hit.pageIndex) },
                modifier = Modifier.fillMaxWidth(),
              ) {
                Column(modifier = Modifier.padding(10.dp)) {
                  Text(
                    text = "p.${hit.pageNumber} · Sec ${hit.sectionNumber}: ${hit.sectionTitle}",
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    softWrap = false,
                    overflow = TextOverflow.Ellipsis,
                  )
                  Text(
                    text = hit.snippet,
                    fontSize = 11.sp,
                    color = palette.onSurfaceMuted,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                  )
                }
              }
            }
          } else {
            item {
              Surface(
                shape = RoundedCornerShape(10.dp),
                color = palette.accentContainer,
                onClick = { onJumpToPage(0) },
                modifier = Modifier.fillMaxWidth(),
              ) {
                Text(
                  text = "p.1 · Master Roadmap & Overview",
                  fontSize = 12.sp,
                  fontWeight = FontWeight.SemiBold,
                  color = palette.onAccentContainer,
                  maxLines = 1,
                  softWrap = false,
                  overflow = TextOverflow.Ellipsis,
                  modifier = Modifier.padding(10.dp),
                )
              }
            }
            items(HandbookTocAndSearchIndex.sections, key = { it.sectionNumber }) { sec ->
              val isActive = currentPageIndex in sec.startPageIndex..sec.endPageIndex
              Surface(
                shape = RoundedCornerShape(10.dp),
                color = if (isActive) palette.accentContainer else palette.surfaceVariant.copy(alpha = 0.6f),
                onClick = { onJumpToPage(sec.startPageIndex) },
                modifier = Modifier.fillMaxWidth(),
              ) {
                Column(modifier = Modifier.padding(10.dp)) {
                  Text(
                    text = "${sec.code}: ${sec.title}",
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = if (isActive) palette.onAccentContainer else palette.onSurface,
                    maxLines = 1,
                    softWrap = false,
                    overflow = TextOverflow.Ellipsis,
                  )
                  Text(
                    text = "Part ${sec.part.code} · pp.${sec.startPage}–${sec.endPage}",
                    fontSize = 10.sp,
                    color = palette.onSurfaceMuted,
                    maxLines = 1,
                    softWrap = false,
                    overflow = TextOverflow.Ellipsis,
                  )
                }
              }
            }
          }
        }
      }

      SidebarTab.NOTES -> {
        val isBookmarked = state.bookmarks.contains(currentPageIndex)
        var noteDraft by remember(currentPageIndex, state.pageNotes[currentPageIndex]) {
          mutableStateOf(state.pageNotes[currentPageIndex].orEmpty())
        }
        LazyColumn(
          verticalArrangement = Arrangement.spacedBy(8.dp),
          modifier = Modifier.fillMaxSize(),
        ) {
          item {
            OutlinedButton(
              onClick = { onToggleBookmark(currentPageIndex) },
              modifier = Modifier.fillMaxWidth(),
            ) {
              Icon(
                imageVector = if (isBookmarked) Icons.Default.Bookmark else Icons.Default.BookmarkBorder,
                contentDescription = null,
              )
              Spacer(Modifier.width(6.dp))
              Text(
                text = if (isBookmarked) "Bookmarked p.${currentPageIndex + 1}" else "Bookmark p.${currentPageIndex + 1}",
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Ellipsis,
              )
            }
          }
          item {
            OutlinedTextField(
              value = noteDraft,
              onValueChange = { noteDraft = it },
              label = { Text("Note for p.${currentPageIndex + 1}") },
              minLines = 2,
              maxLines = 4,
              modifier = Modifier.fillMaxWidth(),
            )
            Spacer(Modifier.height(6.dp))
            Button(
              onClick = { onSavePageNote(currentPageIndex, noteDraft) },
              modifier = Modifier.fillMaxWidth(),
            ) {
              Text("Save Page Note", maxLines = 1, softWrap = false, overflow = TextOverflow.Ellipsis)
            }
          }
          if (state.bookmarks.isNotEmpty()) {
            item {
              Text("Saved Bookmarks", fontSize = 12.sp, fontWeight = FontWeight.Bold)
            }
            items(state.bookmarks.sorted()) { pageIdx ->
              Surface(
                shape = RoundedCornerShape(8.dp),
                color = palette.surfaceVariant,
                onClick = { onJumpToPage(pageIdx) },
                modifier = Modifier.fillMaxWidth(),
              ) {
                Text(
                  text = "Page ${pageIdx + 1} · ${HandbookTocAndSearchIndex.sectionPillLabel(pageIdx)}",
                  fontSize = 12.sp,
                  maxLines = 1,
                  softWrap = false,
                  overflow = TextOverflow.Ellipsis,
                  modifier = Modifier.padding(10.dp),
                )
              }
            }
          }
        }
      }

      SidebarTab.DISPLAY -> {
        LazyColumn(
          verticalArrangement = Arrangement.spacedBy(12.dp),
          modifier = Modifier.fillMaxSize(),
        ) {
          item {
            Row(verticalAlignment = Alignment.CenterVertically) {
              Icon(Icons.Default.Palette, contentDescription = null, tint = palette.accent)
              Spacer(Modifier.width(6.dp))
              Text("OLED Theme & Color Filter", fontSize = 13.sp, fontWeight = FontWeight.Bold)
            }
            Spacer(Modifier.height(6.dp))
            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
              ReaderThemeMode.entries.forEach { mode ->
                FilterChip(
                  selected = state.themeMode == mode,
                  onClick = { onThemeChange(mode) },
                  label = {
                    Text(
                      text = ReaderThemeFilters.paletteFor(mode).label,
                      fontSize = 11.sp,
                      maxLines = 1,
                      softWrap = false,
                      overflow = TextOverflow.Ellipsis,
                    )
                  },
                )
              }
            }
          }
          item {
            Text(
              text = "Warm PWM Dimmer: ${(state.warmDimmer * 100).roundToInt()}%",
              fontSize = 12.sp,
              fontWeight = FontWeight.SemiBold,
            )
            Slider(
              value = state.warmDimmer,
              onValueChange = onDimmerChange,
              valueRange = 0f..0.45f,
            )
          }
          item {
            Text("Curved-Edge Safe Gutter", fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
            Spacer(Modifier.height(4.dp))
            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
              listOf(8, 14, 20).forEach { dpVal ->
                FilterChip(
                  selected = state.safeGutterDp == dpVal,
                  onClick = { onGutterChange(dpVal) },
                  label = { Text("${dpVal}dp", maxLines = 1, softWrap = false) },
                )
              }
            }
          }
          item {
            Text("Reading Mode", fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
            Spacer(Modifier.height(4.dp))
            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
              FilterChip(
                selected = state.scrollMode == ScrollMode.CONTINUOUS,
                onClick = { onScrollModeChange(ScrollMode.CONTINUOUS) },
                label = { Text("Continuous", maxLines = 1, softWrap = false) },
              )
              FilterChip(
                selected = state.scrollMode == ScrollMode.SINGLE_PAGE,
                onClick = { onScrollModeChange(ScrollMode.SINGLE_PAGE) },
                label = { Text("Single-Page", maxLines = 1, softWrap = false) },
              )
            }
          }
        }
      }

      SidebarTab.AI_KEYS -> {
        var primaryInput by remember(initialPrimaryKey) { mutableStateOf(initialPrimaryKey) }
        var secondaryInput by remember(initialSecondaryKey) { mutableStateOf(initialSecondaryKey) }
        var statusMsg by remember { mutableStateOf("") }
        val scope = rememberCoroutineScope()

        LazyColumn(
          verticalArrangement = Arrangement.spacedBy(10.dp),
          modifier = Modifier.fillMaxSize(),
        ) {
          item {
            Row(verticalAlignment = Alignment.CenterVertically) {
              Icon(Icons.Default.Key, contentDescription = null, tint = palette.accent)
              Spacer(Modifier.width(6.dp))
              Text("AES-256 Encrypted Key Vault", fontSize = 13.sp, fontWeight = FontWeight.Bold)
            }
          }
          item {
            OutlinedTextField(
              value = primaryInput,
              onValueChange = { primaryInput = it },
              label = { Text("Primary Cloud AI Key") },
              visualTransformation = PasswordVisualTransformation(),
              singleLine = true,
              modifier = Modifier.fillMaxWidth(),
            )
            Spacer(Modifier.height(6.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
              OutlinedButton(
                onClick = {
                  scope.launch {
                    statusMsg = "Verifying Primary Cloud AI…"
                    onVerifyPrimaryKey(primaryInput)
                      .onSuccess { statusMsg = it }
                      .onFailure { statusMsg = it.message ?: "Primary AI verify failed" }
                  }
                },
                modifier = Modifier.weight(1f),
              ) { Text("Verify", maxLines = 1, softWrap = false) }
              Button(
                onClick = {
                  onSavePrimaryKey(primaryInput)
                  statusMsg = "Primary AI key encrypted & saved."
                },
                modifier = Modifier.weight(1f),
              ) { Text("Save", maxLines = 1, softWrap = false) }
            }
          }
          item {
            OutlinedTextField(
              value = secondaryInput,
              onValueChange = { secondaryInput = it },
              label = { Text("Fallback Cloud AI Key") },
              visualTransformation = PasswordVisualTransformation(),
              singleLine = true,
              modifier = Modifier.fillMaxWidth(),
            )
            Spacer(Modifier.height(6.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
              OutlinedButton(
                onClick = {
                  scope.launch {
                    statusMsg = "Verifying Fallback Cloud AI…"
                    onVerifySecondaryKey(secondaryInput)
                      .onSuccess { statusMsg = it }
                      .onFailure { statusMsg = it.message ?: "Fallback AI verify failed" }
                  }
                },
                modifier = Modifier.weight(1f),
              ) { Text("Verify", maxLines = 1, softWrap = false) }
              Button(
                onClick = {
                  onSaveSecondaryKey(secondaryInput)
                  statusMsg = "Fallback AI key encrypted & saved."
                },
                modifier = Modifier.weight(1f),
              ) { Text("Save", maxLines = 1, softWrap = false) }
            }
          }
          if (statusMsg.isNotBlank()) {
            item {
              Text(text = statusMsg, fontSize = 12.sp, color = palette.accent)
            }
          }
        }
      }
    }
  }
}

@Composable
private fun SidebarToolButton(
  label: String,
  icon: androidx.compose.ui.graphics.vector.ImageVector,
  palette: ReaderThemePalette,
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
) {
  Surface(
    shape = RoundedCornerShape(10.dp),
    color = palette.surfaceVariant,
    onClick = onClick,
    modifier = modifier,
  ) {
    Row(
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(6.dp),
      modifier = Modifier.padding(horizontal = 10.dp, vertical = 9.dp),
    ) {
      Icon(
        imageVector = icon,
        contentDescription = null,
        tint = palette.accent,
        modifier = Modifier.height(16.dp).width(16.dp),
      )
      Text(
        text = label,
        fontSize = 12.sp,
        fontWeight = FontWeight.SemiBold,
        color = palette.onSurface,
        maxLines = 1,
        softWrap = false,
        overflow = TextOverflow.Ellipsis,
      )
    }
  }
}
