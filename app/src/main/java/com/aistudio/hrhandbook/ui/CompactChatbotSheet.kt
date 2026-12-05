package com.aistudio.hrhandbook.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.material.icons.filled.AddComment
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.History
import androidx.compose.material3.AssistChip
import androidx.compose.material3.AssistChipDefaults
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.aistudio.hrhandbook.ai.AiGeneratedMcq
import com.aistudio.hrhandbook.ai.AiProvider
import com.aistudio.hrhandbook.ai.AiStreamEvent
import com.aistudio.hrhandbook.ai.DeepResearchMode
import com.aistudio.hrhandbook.ai.RealtimeAiStreamClient
import com.aistudio.hrhandbook.data.ChatSavedMessage
import com.aistudio.hrhandbook.data.ChatSessionRecord
import com.aistudio.hrhandbook.data.ExamTrack
import com.aistudio.hrhandbook.data.HandbookQuizAndFlashcards
import com.aistudio.hrhandbook.data.HandbookTocAndSearchIndex
import kotlinx.coroutines.launch
import java.time.LocalDate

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
  selectedExamTrack: ExamTrack,
  palette: ReaderThemePalette,
  aiClient: RealtimeAiStreamClient,
  primaryApiKey: String,
  secondaryApiKey: String,
  savedSessions: List<ChatSessionRecord>,
  seenQuestionIds: Set<String>,
  onSaveChatSession: (ChatSessionRecord) -> Unit,
  onDeleteChatSession: (Long) -> Unit,
  onRecordAiQuizAttempt: (label: String, examCode: String, score: Float, maxScore: Float, accuracyPct: Int, negativeLoss: Float, correct: Int, total: Int, questionIds: Set<String>) -> Unit,
  onOpenSettings: () -> Unit,
  onDismiss: () -> Unit,
) {
  val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
  val scope = rememberCoroutineScope()
  val listState = rememberLazyListState()
  val section = remember(activePageIndex) {
    HandbookTocAndSearchIndex.sectionForPageIndex(activePageIndex)
  }

  fun initialGreeting(): ChatBubbleMessage = ChatBubbleMessage(
    id = 1L,
    isUser = false,
    text = "Grounded on p.${activePageIndex + 1} (${section?.code ?: "Roadmap"}: ${section?.title ?: "Master Roadmap & Overview"}). Ask for concise <=200-word explanations, Nov 2026 rules, or tap AI Quiz (5 Qs).",
    metaLabel = when {
      primaryApiKey.isNotBlank() -> "Primary Cloud AI Ready"
      secondaryApiKey.isNotBlank() -> "Fallback Cloud AI Ready"
      else -> "Offline Mode (No Key)"
    },
  )

  var currentSessionId by remember {
    mutableLongStateOf(savedSessions.firstOrNull()?.id ?: System.currentTimeMillis())
  }
  val messages = remember {
    mutableStateListOf<ChatBubbleMessage>().apply {
      val latest = savedSessions.firstOrNull()
      if (latest != null && latest.messages.isNotEmpty()) {
        addAll(latest.messages.map { ChatBubbleMessage(it.id, it.isUser, it.text, it.metaLabel) })
      } else {
        add(initialGreeting())
      }
    }
  }
  var input by remember { mutableStateOf("") }
  var isStreaming by remember { mutableStateOf(false) }
  var showHistoryPanel by remember { mutableStateOf(false) }
  var researchMode by remember { mutableStateOf(DeepResearchMode.CONCISE) }

  var aiQuizMcqs by remember { mutableStateOf<List<AiGeneratedMcq>>(emptyList()) }
  var aiQuizBusy by remember { mutableStateOf(false) }
  val aiQuizAnswers = remember { mutableStateMapOf<String, Int>() }
  var aiQuizSubmitted by remember { mutableStateOf(false) }

  fun persistCurrentSession() {
    if (messages.count { it.isUser } == 0) return
    val title = messages.firstOrNull { it.isUser }?.text?.take(36) ?: "p.${activePageIndex + 1} Chat"
    onSaveChatSession(
      ChatSessionRecord(
        id = currentSessionId,
        title = title,
        pageNumber = activePageIndex + 1,
        updatedAtIso = LocalDate.now().toString(),
        messages = messages.map { ChatSavedMessage(it.id, it.isUser, it.text, it.metaLabel) },
      ),
    )
  }

  fun startNewChat() {
    persistCurrentSession()
    currentSessionId = System.currentTimeMillis()
    messages.clear()
    messages.add(initialGreeting())
    aiQuizMcqs = emptyList()
    aiQuizAnswers.clear()
    aiQuizSubmitted = false
    showHistoryPanel = false
  }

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
        researchMode = researchMode,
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
            persistCurrentSession()
          }

          is AiStreamEvent.Error -> {
            val idx = messages.indexOfFirst { it.id == botMsgId }
            if (idx >= 0) {
              messages[idx] = messages[idx].copy(
                text = event.message,
                metaLabel = "Cloud Error / Offline Fallback",
              )
            }
            isStreaming = false
            persistCurrentSession()
          }
        }
      }
      isStreaming = false
    }
  }

  ModalBottomSheet(
    onDismissRequest = {
      persistCurrentSession()
      onDismiss()
    },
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
              CompactBadge(
                when {
                  primaryApiKey.isNotBlank() -> "Primary AI"
                  secondaryApiKey.isNotBlank() -> "Fallback AI"
                  else -> "Offline"
                },
                palette,
              )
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
          IconButton(onClick = { startNewChat() }) {
            Icon(Icons.Default.AddComment, contentDescription = "New Chat")
          }
          IconButton(onClick = { showHistoryPanel = !showHistoryPanel }) {
            Icon(Icons.Default.History, contentDescription = "Saved Chats")
          }
          if (primaryApiKey.isBlank() && secondaryApiKey.isBlank()) {
            AssistChip(
              onClick = {
                onDismiss()
                onOpenSettings()
              },
              label = {
                Text(
                  text = "Add Key",
                  maxLines = 1,
                  softWrap = false,
                  overflow = TextOverflow.Ellipsis,
                )
              },
            )
          }
          IconButton(onClick = {
            persistCurrentSession()
            onDismiss()
          }) {
            Icon(Icons.Default.Close, contentDescription = "Close")
          }
        },
      )

      if (showHistoryPanel) {
        Surface(
          shape = RoundedCornerShape(12.dp),
          color = palette.surfaceVariant.copy(alpha = 0.65f),
          modifier = Modifier.fillMaxWidth().padding(bottom = 6.dp),
        ) {
          Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Row(
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.CenterVertically,
              modifier = Modifier.fillMaxWidth(),
            ) {
              Text("Saved Chats (${savedSessions.size})", fontSize = 12.sp, fontWeight = FontWeight.Bold)
              OutlinedButton(onClick = { startNewChat() }) {
                Text("New Chat", fontSize = 11.sp, maxLines = 1, softWrap = false)
              }
            }
            if (savedSessions.isEmpty()) {
              Text("No saved chats yet — send a message to auto-save.", fontSize = 11.sp, color = palette.onSurfaceMuted)
            } else {
              savedSessions.take(5).forEach { sess ->
                Row(
                  verticalAlignment = Alignment.CenterVertically,
                  horizontalArrangement = Arrangement.SpaceBetween,
                  modifier = Modifier
                    .fillMaxWidth()
                    .clickable {
                      currentSessionId = sess.id
                      messages.clear()
                      messages.addAll(sess.messages.map { ChatBubbleMessage(it.id, it.isUser, it.text, it.metaLabel) })
                      showHistoryPanel = false
                    }
                    .padding(vertical = 3.dp),
                ) {
                  Text(
                    text = "${sess.title} (p.${sess.pageNumber})",
                    fontSize = 11.5.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                  )
                  IconButton(onClick = { onDeleteChatSession(sess.id) }, modifier = Modifier.size(26.dp)) {
                    Icon(Icons.Default.DeleteOutline, contentDescription = "Delete chat", modifier = Modifier.size(16.dp))
                  }
                }
              }
            }
          }
        }
      }

      Spacer(Modifier.height(6.dp))

      FlowRow(
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
        modifier = Modifier.fillMaxWidth(),
      ) {
        val prompts = listOf(
          "Summarize this page",
          "BHEL ET (HR) trap here",
          "Latest Nov 2026 rule",
        )
        AssistChip(
          onClick = {
            researchMode = if (researchMode == DeepResearchMode.CONCISE) {
              DeepResearchMode.DEEP_RESEARCH
            } else {
              DeepResearchMode.CONCISE
            }
          },
          colors = AssistChipDefaults.assistChipColors(
            containerColor = if (researchMode == DeepResearchMode.DEEP_RESEARCH) palette.accentContainer else palette.surfaceVariant,
            labelColor = if (researchMode == DeepResearchMode.DEEP_RESEARCH) palette.onAccentContainer else palette.onSurface,
          ),
          label = {
            Text(
              text = researchMode.label,
              fontSize = 12.sp,
              maxLines = 1,
              softWrap = false,
              overflow = TextOverflow.Ellipsis,
            )
          },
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
        AssistChip(
          enabled = !aiQuizBusy,
          onClick = {
            scope.launch {
              aiQuizBusy = true
              aiQuizSubmitted = false
              aiQuizAnswers.clear()
              val seenTexts = HandbookQuizAndFlashcards.mcqs
                .filter { it.id in seenQuestionIds }
                .map { it.question }
                .toSet()
              val result = aiClient.generateAiQuizMcqs(
                activePageIndex = activePageIndex,
                examTrackLabel = selectedExamTrack.label,
                primaryApiKey = primaryApiKey,
                secondaryApiKey = secondaryApiKey,
                excludeQuestions = seenTexts,
              )
              aiQuizMcqs = result.getOrElse {
                val unseenPool = HandbookQuizAndFlashcards.mcqs.filter { it.id !in seenQuestionIds }
                  .ifEmpty { HandbookQuizAndFlashcards.mcqs }
                unseenPool.shuffled().take(5).map { m ->
                  AiGeneratedMcq(m.id, m.question, m.options, m.correctIndex, m.explanation)
                }
              }
              aiQuizBusy = false
            }
          },
          colors = AssistChipDefaults.assistChipColors(
            containerColor = palette.accentContainer,
            labelColor = palette.onAccentContainer,
          ),
          label = {
            Text(
              text = if (aiQuizBusy) "Generating Quiz…" else "AI Quiz (5 Qs)",
              fontSize = 12.sp,
              maxLines = 1,
              softWrap = false,
              overflow = TextOverflow.Ellipsis,
            )
          },
        )
      }

      Spacer(Modifier.height(8.dp))

      LazyColumn(
        state = listState,
        verticalArrangement = Arrangement.spacedBy(8.dp),
        modifier = Modifier
          .fillMaxWidth()
          .height(270.dp),
      ) {
        if (aiQuizMcqs.isNotEmpty()) {
          item {
            Surface(
              shape = RoundedCornerShape(12.dp),
              color = palette.accentContainer.copy(alpha = 0.45f),
              modifier = Modifier.fillMaxWidth(),
            ) {
              Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Row(
                  horizontalArrangement = Arrangement.SpaceBetween,
                  verticalAlignment = Alignment.CenterVertically,
                  modifier = Modifier.fillMaxWidth(),
                ) {
                  Text("AI Quiz (${aiQuizMcqs.size} Qs · Auto-Logs Analytics)", fontSize = 12.5.sp, fontWeight = FontWeight.Bold)
                  IconButton(onClick = { aiQuizMcqs = emptyList() }, modifier = Modifier.size(24.dp)) {
                    Icon(Icons.Default.Close, contentDescription = "Close Quiz", modifier = Modifier.size(16.dp))
                  }
                }
                aiQuizMcqs.forEachIndexed { idx, q ->
                  val chosen = aiQuizAnswers[q.id]
                  Text("${idx + 1}. ${q.question}", fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                  q.options.forEachIndexed { optIdx, optText ->
                    val isSelected = chosen == optIdx
                    val isCorrect = aiQuizSubmitted && optIdx == q.correctIndex
                    val isWrong = aiQuizSubmitted && isSelected && !isCorrect
                    Surface(
                      shape = RoundedCornerShape(8.dp),
                      color = when {
                        isCorrect -> palette.correctContainer
                        isWrong -> palette.wrongContainer
                        isSelected -> palette.accent.copy(alpha = 0.22f)
                        else -> palette.surface
                      },
                      modifier = Modifier
                        .fillMaxWidth()
                        .clickable(enabled = !aiQuizSubmitted) { aiQuizAnswers[q.id] = optIdx },
                    ) {
                      val suffix = when {
                        isCorrect -> "  ✓ Correct"
                        isWrong -> "  ✗ Your Choice"
                        else -> ""
                      }
                      Text(
                        text = "$optText$suffix",
                        fontSize = 11.5.sp,
                        color = when {
                          isCorrect -> palette.onCorrectContainer
                          isWrong -> palette.onWrongContainer
                          else -> palette.onSurface
                        },
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp),
                      )
                    }
                  }
                  if (aiQuizSubmitted) {
                    FormattedAiText(text = q.explanation, fontSize = 11.sp, lineHeight = 15.sp, color = palette.accent)
                  }
                }
                val attempted = aiQuizAnswers.size
                val correct = aiQuizMcqs.count { aiQuizAnswers[it.id] == it.correctIndex }
                val wrong = attempted - correct
                val neg = if (selectedExamTrack == ExamTrack.NTPC_CIL_AAI) 0f else wrong * 0.25f
                val net = (correct - neg).coerceAtLeast(0f)
                if (aiQuizSubmitted) {
                  Text(
                    text = "Saved to Analytics: $net / ${aiQuizMcqs.size} ($correct/$attempted correct)",
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    color = palette.accent,
                  )
                } else {
                  Button(
                    enabled = attempted > 0,
                    onClick = {
                      aiQuizSubmitted = true
                      val acc = ((correct * 100f) / attempted).toInt().coerceIn(0, 100)
                      onRecordAiQuizAttempt(
                        "AI Quiz p.${activePageIndex + 1}",
                        selectedExamTrack.name,
                        net,
                        aiQuizMcqs.size.toFloat(),
                        acc,
                        neg,
                        correct,
                        attempted,
                        aiQuizMcqs.map { it.id }.toSet(),
                      )
                    },
                    modifier = Modifier.fillMaxWidth(),
                  ) {
                    Text("Grade & Save to Analytics ($attempted/${aiQuizMcqs.size})", maxLines = 1, softWrap = false)
                  }
                }
              }
            }
          }
        }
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
                FormattedAiText(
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
          textStyle = TextStyle(color = palette.onSurface, fontSize = 14.sp),
          colors = readerOutlinedTextFieldColors(palette),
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
