package com.aistudio.hrhandbook.ui

import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.sp

/**
 * Converts AI Markdown/LaTeX-heavy responses into clean, readable Compose [AnnotatedString]
 * with bold emphasis, Unicode math, and proper bullet points (zero raw `**`, `*`, `$`, `\frac`).
 */
fun formatAiCleanText(raw: String): AnnotatedString {
  var cleaned = raw
    .replace("\r\n", "\n")
    .replace(Regex("""\\frac\{([^}]+)\}\{([^}]+)\}"""), "($1/$2)")
    .replace(Regex("""\\sqrt\{([^}]+)\}"""), "√($1)")
    .replace("\\times", "×")
    .replace("\\div", "÷")
    .replace("\\pm", "±")
    .replace("^2", "²")
    .replace("$", "")

  val lines = cleaned.lines().map { line ->
    var l = line.trimStart()
    // Normalize markdown headings and nested bullet markers
    l = l.replace(Regex("""^#{1,4}\s*"""), "")
    l = l.replace(Regex("""^[\*\-]\s+[\*\-]\s+"""), "• ")
    l = l.replace(Regex("""^[\*\-]\s+"""), "• ")
    l
  }
  cleaned = lines.joinToString("\n")

  val boldRegex = Regex("""\*\*(.+?)\*\*""")
  return buildAnnotatedString {
    var cursor = 0
    for (match in boldRegex.findAll(cleaned)) {
      if (match.range.first > cursor) {
        append(cleaned.substring(cursor, match.range.first).replace("*", ""))
      }
      pushStyle(SpanStyle(fontWeight = FontWeight.Bold))
      append(match.groupValues[1].replace("*", ""))
      pop()
      cursor = match.range.last + 1
    }
    if (cursor < cleaned.length) {
      append(cleaned.substring(cursor).replace("*", ""))
    }
  }
}

@Composable
fun FormattedAiText(
  text: String,
  color: Color,
  fontSize: TextUnit = 13.sp,
  lineHeight: TextUnit = 18.sp,
  modifier: Modifier = Modifier,
) {
  val formatted = remember(text) { formatAiCleanText(text) }
  Text(
    text = formatted,
    color = color,
    fontSize = fontSize,
    lineHeight = lineHeight,
    modifier = modifier,
  )
}
