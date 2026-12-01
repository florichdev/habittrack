package ru.florichdev.habits.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import java.time.LocalDate
import java.time.format.DateTimeFormatter

sealed interface ReleaseBlock {
    data class Heading(val text: String, val level: Int) : ReleaseBlock
    data class Bullet(val text: String) : ReleaseBlock
    data class Paragraph(val text: String) : ReleaseBlock
}

/**
 * Formats ISO dates (e.g. "2026-12-01" or "2026-12-01T08:09:33Z") into CIS dd.MM.yyyy format ("01.12.2026").
 */
fun formatCisReleaseDate(raw: String): String {
    val isoDay = raw.trim().take(10)
    if (isoDay.length < 10) return raw.trim()
    return runCatching {
        LocalDate.parse(isoDay).format(DateTimeFormatter.ofPattern("dd.MM.yyyy"))
    }.getOrDefault(isoDay)
}

/**
 * Pure Markdown block parser stripping raw `#`, `-`, `*` markers into structured blocks.
 */
fun parseReleaseMarkdown(raw: String): List<ReleaseBlock> {
    val blocks = mutableListOf<ReleaseBlock>()
    raw.lines().forEach { original ->
        val line = original.trim()
        if (line.isEmpty() || line == "---" || line == "***") return@forEach

        when {
            line.startsWith("###") -> {
                val clean = line.trimStart('#').trim()
                if (clean.isNotEmpty()) blocks += ReleaseBlock.Heading(clean, 3)
            }
            line.startsWith("##") -> {
                val clean = line.trimStart('#').trim()
                if (clean.isNotEmpty()) blocks += ReleaseBlock.Heading(clean, 2)
            }
            line.startsWith("#") -> {
                val clean = line.trimStart('#').trim()
                if (clean.isNotEmpty()) blocks += ReleaseBlock.Heading(clean, 1)
            }
            line.startsWith("- ") || line.startsWith("* ") || line.startsWith("• ") -> {
                val clean = line.drop(2).trim()
                if (clean.isNotEmpty()) blocks += ReleaseBlock.Bullet(clean)
            }
            else -> {
                blocks += ReleaseBlock.Paragraph(line)
            }
        }
    }
    return blocks
}

private fun parseInlineMarkdown(
    text: String,
    codeBg: Color,
    codeColor: Color
): AnnotatedString = buildAnnotatedString {
    var i = 0
    while (i < text.length) {
        when {
            text.startsWith("**", i) -> {
                val end = text.indexOf("**", i + 2)
                if (end > i + 2) {
                    withStyle(SpanStyle(fontWeight = FontWeight.Bold)) {
                        append(text.substring(i + 2, end))
                    }
                    i = end + 2
                } else {
                    append(text[i])
                    i++
                }
            }
            text[i] == '`' -> {
                val end = text.indexOf('`', i + 1)
                if (end > i + 1) {
                    withStyle(
                        SpanStyle(
                            fontFamily = FontFamily.Monospace,
                            fontWeight = FontWeight.SemiBold,
                            background = codeBg,
                            color = codeColor
                        )
                    ) {
                        append(" ${text.substring(i + 1, end)} ")
                    }
                    i = end + 1
                } else {
                    append(text[i])
                    i++
                }
            }
            else -> {
                append(text[i])
                i++
            }
        }
    }
}

@Composable
fun FormattedReleaseNotes(
    markdown: String,
    modifier: Modifier = Modifier
) {
    val blocks = parseReleaseMarkdown(markdown)
    val codeBg = MaterialTheme.colorScheme.surfaceContainerHighest.copy(alpha = 0.7f)
    val codeColor = MaterialTheme.colorScheme.primary

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        blocks.forEachIndexed { index, block ->
            when (block) {
                is ReleaseBlock.Heading -> {
                    if (index > 0) Spacer(Modifier.height(4.dp))
                    Text(
                        text = parseInlineMarkdown(block.text, codeBg, codeColor),
                        style = if (block.level <= 2) MaterialTheme.typography.titleMedium else MaterialTheme.typography.titleSmall,
                        color = if (block.level <= 2) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.primary,
                        fontWeight = FontWeight.Bold
                    )
                }
                is ReleaseBlock.Bullet -> {
                    Row(modifier = Modifier.fillMaxWidth().padding(start = 2.dp)) {
                        Text(
                            text = "•",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.primary,
                            fontWeight = FontWeight.ExtraBold
                        )
                        Spacer(Modifier.width(7.dp))
                        Text(
                            text = parseInlineMarkdown(block.text, codeBg, codeColor),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
                is ReleaseBlock.Paragraph -> {
                    Text(
                        text = parseInlineMarkdown(block.text, codeBg, codeColor),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}

