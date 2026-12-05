package com.aistudio.hrhandbook.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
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
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.filled.Analytics
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.BookmarkBorder
import androidx.compose.material.icons.filled.ChatBubbleOutline
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Key
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material.icons.filled.Quiz
import androidx.compose.material.icons.filled.Radar
import androidx.compose.material.icons.filled.School
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Button
import androidx.compose.material3.DrawerState
import androidx.compose.material3.DrawerValue
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ModalDrawerSheet
import androidx.compose.material3.ModalNavigationDrawer
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberDrawerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.aistudio.hrhandbook.data.HandbookTocAndSearchIndex
import com.aistudio.hrhandbook.data.ReaderPreferencesState
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

enum class AppDestination(val label: String) {
  HOME_COMMAND("Command Center"),
  PDF_READER("PDF Handbook (30p)"),
  DAILY_INTEL("Daily PSU Intel"),
  SYLLABUS_3D("3D Syllabus & 240Q"),
  PRACTICE_ARENA("Practice & Cards"),
  ANALYTICS_CHARTS("Analytics & Graphs"),
  AI_SETTINGS("AI Keys & Settings"),
}

private enum class SidebarTab(val label: String) {
  TOC("TOC & Search"),
  NOTES("Bookmarks"),
}

@Composable
fun HiddenSidebarScaffold(
  state: ReaderPreferencesState,
  activeDestination: AppDestination,
  currentPageIndex: Int,
  totalPages: Int,
  isZoomed: Boolean,
  pillRevealTick: Int,
  palette: ReaderThemePalette,
  drawerState: DrawerState = rememberDrawerState(initialValue = DrawerValue.Closed),
  onSelectDestination: (AppDestination) -> Unit,
  onJumpToPage: (Int) -> Unit,
  onToggleBookmark: (Int) -> Unit,
  onSavePageNote: (Int, String) -> Unit,
  onOpenVisualConcept: () -> Unit,
  onOpenChatbot: () -> Unit,
  content: @Composable () -> Unit,
) {
  val scope = rememberCoroutineScope()
  val section = remember(currentPageIndex) {
    HandbookTocAndSearchIndex.sectionForPageIndex(currentPageIndex)
  }

  var showPill by remember { mutableStateOf(true) }
  LaunchedEffect(pillRevealTick, currentPageIndex, drawerState.isOpen, activeDestination) {
    showPill = true
    if (!drawerState.isOpen && activeDestination == AppDestination.PDF_READER) {
      delay(3500L)
      showPill = false
    }
  }

  ModalNavigationDrawer(
    drawerState = drawerState,
    gesturesEnabled = !(activeDestination == AppDestination.PDF_READER && isZoomed),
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
          activeDestination = activeDestination,
          currentPageIndex = currentPageIndex,
          palette = palette,
          onSelectDestination = { dest ->
            onSelectDestination(dest)
            scope.launch { drawerState.close() }
          },
          onJumpToPage = { pageIdx ->
            onSelectDestination(AppDestination.PDF_READER)
            onJumpToPage(pageIdx)
            scope.launch { drawerState.close() }
          },
          onToggleBookmark = onToggleBookmark,
          onSavePageNote = onSavePageNote,
        )
      }
    },
  ) {
    Box(modifier = Modifier.fillMaxSize()) {
      content()

      // Left-edge 96px exclusion strip for Curved-Edge AMOLED glass across all workspaces
      Box(
        modifier = Modifier
          .fillMaxHeight()
          .width(32.dp)
          .align(Alignment.CenterStart)
          .systemGestureExclusion { layoutCoords ->
            Rect(0f, 0f, 96f, layoutCoords.size.height.toFloat())
          },
      )

      // Auto-fading translucent floating pill on PDF Reader (ZERO permanent bottom bar)
      if (activeDestination == AppDestination.PDF_READER) {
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
}

@Composable
private fun SidebarContent(
  state: ReaderPreferencesState,
  activeDestination: AppDestination,
  currentPageIndex: Int,
  palette: ReaderThemePalette,
  onSelectDestination: (AppDestination) -> Unit,
  onJumpToPage: (Int) -> Unit,
  onToggleBookmark: (Int) -> Unit,
  onSavePageNote: (Int, String) -> Unit,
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
      text = "${state.selectedExamTrack.shortLabel} · Curved-Edge AMOLED",
      fontSize = 11.sp,
      color = palette.onSurfaceMuted,
      maxLines = 1,
      softWrap = false,
      overflow = TextOverflow.Ellipsis,
    )

    Spacer(Modifier.height(10.dp))

    // App-Wide Full-Screen Workspace Switcher (not tied to PDF)
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
      SidebarWorkspaceButton(
        label = "Command Center Home",
        icon = Icons.Default.Home,
        selected = activeDestination == AppDestination.HOME_COMMAND,
        palette = palette,
        onClick = { onSelectDestination(AppDestination.HOME_COMMAND) },
        modifier = Modifier.fillMaxWidth().height(42.dp),
      )
      Row(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        modifier = Modifier.fillMaxWidth().height(IntrinsicSize.Min),
      ) {
        SidebarWorkspaceButton(
          label = "PDF Reader",
          icon = Icons.AutoMirrored.Filled.MenuBook,
          selected = activeDestination == AppDestination.PDF_READER,
          palette = palette,
          onClick = { onSelectDestination(AppDestination.PDF_READER) },
          modifier = Modifier.weight(1f).fillMaxHeight(),
        )
        SidebarWorkspaceButton(
          label = "PSU Intel",
          icon = Icons.Default.Radar,
          selected = activeDestination == AppDestination.DAILY_INTEL,
          palette = palette,
          onClick = { onSelectDestination(AppDestination.DAILY_INTEL) },
          modifier = Modifier.weight(1f).fillMaxHeight(),
        )
      }
      Row(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        modifier = Modifier.fillMaxWidth().height(IntrinsicSize.Min),
      ) {
        SidebarWorkspaceButton(
          label = "Quiz & Cards",
          icon = Icons.Default.Quiz,
          selected = activeDestination == AppDestination.PRACTICE_ARENA,
          palette = palette,
          onClick = { onSelectDestination(AppDestination.PRACTICE_ARENA) },
          modifier = Modifier.weight(1f).fillMaxHeight(),
        )
        SidebarWorkspaceButton(
          label = "Analytics",
          icon = Icons.Default.Analytics,
          selected = activeDestination == AppDestination.ANALYTICS_CHARTS,
          palette = palette,
          onClick = { onSelectDestination(AppDestination.ANALYTICS_CHARTS) },
          modifier = Modifier.weight(1f).fillMaxHeight(),
        )
      }
      Row(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        modifier = Modifier.fillMaxWidth().height(IntrinsicSize.Min),
      ) {
        SidebarWorkspaceButton(
          label = "3D Syllabus",
          icon = Icons.Default.School,
          selected = activeDestination == AppDestination.SYLLABUS_3D,
          palette = palette,
          onClick = { onSelectDestination(AppDestination.SYLLABUS_3D) },
          modifier = Modifier.weight(1f).fillMaxHeight(),
        )
        SidebarWorkspaceButton(
          label = "AI & Settings",
          icon = Icons.Default.Key,
          selected = activeDestination == AppDestination.AI_SETTINGS,
          palette = palette,
          onClick = { onSelectDestination(AppDestination.AI_SETTINGS) },
          modifier = Modifier.weight(1f).fillMaxHeight(),
        )
      }
    }

    Spacer(Modifier.height(10.dp))

    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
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
          textStyle = TextStyle(color = palette.onSurface, fontSize = 13.sp),
          colors = readerOutlinedTextFieldColors(palette),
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
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                  )
                  Text(
                    text = "${sec.part.code} · pp.${sec.startPage}–${sec.endPage}",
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
              textStyle = TextStyle(color = palette.onSurface, fontSize = 13.sp),
              colors = readerOutlinedTextFieldColors(palette),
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
    }
  }
}

@Composable
private fun SidebarWorkspaceButton(
  label: String,
  icon: ImageVector,
  selected: Boolean,
  palette: ReaderThemePalette,
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
) {
  Surface(
    shape = RoundedCornerShape(10.dp),
    color = if (selected) palette.accentContainer else palette.surfaceVariant,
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
        tint = if (selected) palette.onAccentContainer else palette.accent,
        modifier = Modifier.height(16.dp).width(16.dp),
      )
      Text(
        text = label,
        fontSize = 12.sp,
        fontWeight = FontWeight.SemiBold,
        color = if (selected) palette.onAccentContainer else palette.onSurface,
        maxLines = 1,
        softWrap = false,
        overflow = TextOverflow.Ellipsis,
      )
    }
  }
}
