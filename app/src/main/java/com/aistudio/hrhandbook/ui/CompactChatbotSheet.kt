package com.aistudio.hrhandbook.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.AssistChip
import androidx.compose.material3.AssistChipDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.aistudio.hrhandbook.ai.AiProvider
import com.aistudio.hrhandbook.ai.AiStreamEvent
import com.aistudio.hrhandbook.ai.RealtimeAiStreamClient
import com.aistudio.hrhandbook.data.HandbookTocAndSearchIndex
import kotlinx.coroutines.launch

data class ChatBubbleMessage(
  val id: Long,
  val isUser: Boolean,
  val text: String,
  val metaLabel: String = "",
)

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun CompactChatbotSheet(
  activePageIndex: Int,
  palette: ReaderThemePalette,
  aiClient: RealtimeAiStreamClient,
  primaryApiKey: String,
  secondaryApiKey: String,
  onOpenSettings: () -> Unit,
  onDismiss: () -> Unit,
) {
  val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
  val scope = rememberCoroutineScope()
  val listState = rememberLazyListState()
  val section = remember(activePageIndex) {
    HandbookTocAndSearchIndex.sectionForPageIndex(activePageIndex)
  }

  val messages = remember {
    mutableStateListOf(
      ChatBubbleMessage(
        id = 1L,
        isUser = false,
        text = "Grounded on p.${activePageIndex + 1} (${section?.code ?: "Roadmap"}: ${section?.title ?: "Master Roadmap & Overview"}). Ask for concise <=200-word explanations, Nov 2026 updates, or PSU HR exam traps.",
        metaLabel = "Ready",
      ),
    )
  }
  var input by remember { mutableStateOf("") }
  var isStreaming by remember { mutableStateOf(false) }

  LaunchedEffect(messages.size) {
    if (messages.isNotEmpty()) {
      listState.animateScrollToItem(messages.lastIndex)
    }
  }

  fun sendQuestion(rawQuestion: String) {
    val q = rawQuestion.trim()
    if (q.isBlank() || isStreaming) return
    input = ""
    val userMsgId = System.currentTimeMillis()
    messages.add(ChatBubbleMessage(id = userMsgId, isUser = true, text = q))
    val botMsgId = userMsgId + 1
    messages.add(
      ChatBubbleMessage(
        id = botMsgId,
        isUser = false,
        text = "Thinking…",
        metaLabel = "Streaming",
      ),
    )
    isStreaming = true

    scope.launch {
      var accumulated = ""
      var meta = ""
      aiClient.streamGroundedAnswer(
        question = q,
        activePageIndex = activePageIndex,
        primaryApiKey = primaryApiKey,
        secondaryApiKey = secondaryApiKey,
      ).collect { event ->
        when (event) {
          is AiStreamEvent.Metadata -> {
            meta = when (event.provider) {
              AiProvider.PRIMARY_CLOUD -> if (event.isLiveSearchGrounded) "Primary Cloud AI + Live Search" else "Primary Cloud AI"
              AiProvider.SECONDARY_CLOUD -> "Fallback Cloud AI (Offline Search)"
              AiProvider.OFFLINE -> "Offline"
            }
            val idx = messages.indexOfFirst { it.id == botMsgId }
            if (idx >= 0) {
              messages[idx] = messages[idx].copy(metaLabel = meta)
            }
          }

          is AiStreamEvent.Delta -> {
            accumulated = event.accumulatedText
            val idx = messages.indexOfFirst { it.id == botMsgId }
            if (idx >= 0) {
              messages[idx] = messages[idx].copy(text = accumulated, metaLabel = meta)
            }
          }

          is AiStreamEvent.Completed -> {
            val idx = messages.indexOfFirst { it.id == botMsgId }
            if (idx >= 0) {
              messages[idx] = messages[idx].copy(
                text = event.finalText.ifBlank { accumulated },
                metaLabel = "$meta · <=200w",
              )
            }
            isStreaming = false
          }

          is AiStreamEvent.Error -> {
            val idx = messages.indexOfFirst { it.id == botMsgId }
            if (idx >= 0) {
              messages[idx] = messages[idx].copy(
                text = event.message,
                metaLabel = "Config needed",
              )
            }
            isStreaming = false
          }
        }
      }
      isStreaming = false
    }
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
        .imePadding()
        .padding(horizontal = 16.dp, vertical = 4.dp),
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
              text = "Handbook AI Tutor",
              fontSize = 17.sp,
              fontWeight = FontWeight.SemiBold,
              maxLines = 1,
              softWrap = false,
              overflow = TextOverflow.Ellipsis,
            )
            FlowRow(
              horizontalArrangement = Arrangement.spacedBy(6.dp),
              verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
              CompactBadge("${section?.code ?: "Roadmap"} · p.${activePageIndex + 1}", palette)
              CompactBadge("<=200 words", palette)
            }
          }
        },
        navigationIcon = {
          Icon(
            imageVector = Icons.Default.AutoAwesome,
            contentDescription = null,
            tint = palette.accent,
            modifier = Modifier.padding(start = 8.dp),
          )
        },
        actions = {
          if (primaryApiKey.isBlank() && secondaryApiKey.isBlank()) {
            AssistChip(
              onClick = {
                onDismiss()
                onOpenSettings()
              },
              label = {
                Text(
                  text = "Add API Key",
                  maxLines = 1,
                  softWrap = false,
                  overflow = TextOverflow.Ellipsis,
                )
              },
            )
          }
          IconButton(onClick = onDismiss) {
            Icon(Icons.Default.Close, contentDescription = "Close")
          }
        },
      )

      Spacer(Modifier.height(6.dp))

      FlowRow(
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
        modifier = Modifier.fillMaxWidth(),
      ) {
        val prompts = listOf(
          "Summarize this page",
          "PSU exam trap here",
          "Latest Nov 2026 rule",
        )
        prompts.forEach { prompt ->
          AssistChip(
            onClick = { sendQuestion(prompt) },
            colors = AssistChipDefaults.assistChipColors(
              containerColor = palette.surfaceVariant,
              labelColor = palette.onSurface,
            ),
            label = {
              Text(
                text = prompt,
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

      LazyColumn(
        state = listState,
        verticalArrangement = Arrangement.spacedBy(8.dp),
        modifier = Modifier
          .fillMaxWidth()
          .height(270.dp),
      ) {
        items(messages, key = { it.id }) { msg ->
          val align = if (msg.isUser) Alignment.CenterEnd else Alignment.CenterStart
          val bg = if (msg.isUser) palette.accentContainer else palette.surfaceVariant
          val fg = if (msg.isUser) palette.onAccentContainer else palette.onSurface
          Box(
            modifier = Modifier.fillMaxWidth(),
            contentAlignment = align,
          ) {
            Surface(
              shape = RoundedCornerShape(12.dp),
              color = bg,
              modifier = Modifier.fillMaxWidth(0.9f),
            ) {
              Column(modifier = Modifier.padding(10.dp)) {
                if (msg.metaLabel.isNotBlank()) {
                  Text(
                    text = msg.metaLabel,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = palette.onSurfaceMuted,
                    maxLines = 1,
                    softWrap = false,
                    overflow = TextOverflow.Ellipsis,
                  )
                  Spacer(Modifier.height(3.dp))
                }
                Text(
                  text = msg.text,
                  fontSize = 13.sp,
                  lineHeight = 18.sp,
                  color = fg,
                )
              }
            }
          }
        }
      }

      Spacer(Modifier.height(8.dp))

      Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
          .fillMaxWidth()
          .padding(bottom = 16.dp),
      ) {
        OutlinedTextField(
          value = input,
          onValueChange = { input = it },
          placeholder = { Text("Ask about p.${activePageIndex + 1}…", fontSize = 13.sp) },
          singleLine = true,
          modifier = Modifier.weight(1f),
        )
        Spacer(Modifier.width(8.dp))
        Surface(
          shape = RoundedCornerShape(12.dp),
          color = palette.accent,
          modifier = Modifier.size(48.dp),
          onClick = { sendQuestion(input) },
        ) {
          Box(contentAlignment = Alignment.Center) {
            Icon(
              imageVector = Icons.AutoMirrored.Filled.Send,
              contentDescription = "Send",
              tint = palette.surface,
            )
          }
        }
      }
    }
  }
}

@Composable
internal fun CompactBadge(
  text: String,
  palette: ReaderThemePalette,
) {
  Surface(
    shape = RoundedCornerShape(999.dp),
    color = palette.surfaceVariant,
  ) {
    Text(
      text = text,
      fontSize = 11.sp,
      fontWeight = FontWeight.Medium,
      color = palette.onSurfaceMuted,
      maxLines = 1,
      softWrap = false,
      overflow = TextOverflow.Ellipsis,
      modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
    )
  }
}
