package ru.florichdev.habits.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import ru.florichdev.habits.domain.logic.LogicalClock
import ru.florichdev.habits.domain.logic.ScheduleEvaluator
import ru.florichdev.habits.domain.model.DayStatus
import ru.florichdev.habits.domain.model.Habit
import ru.florichdev.habits.domain.model.HabitEntry
import ru.florichdev.habits.domain.model.PausePeriod
import ru.florichdev.habits.ui.i18n.LocalStrings
import ru.florichdev.habits.ui.theme.LocalSemanticColors
import ru.florichdev.habits.ui.theme.LocalUiTokens
import ru.florichdev.habits.ui.theme.contrastingOnColor
import java.time.LocalDate
import java.util.Locale
import kotlin.math.roundToInt

fun formatNumClean(v: Double): String {
    return if (v % 1.0 == 0.0) v.toLong().toString()
    else String.format(Locale.US, "%.1f", v)
}

enum class ExpressiveGroupPos { SINGLE, TOP, MIDDLE, BOTTOM }

@Composable
fun expressiveGroupShape(pos: ExpressiveGroupPos): Shape {
    val t = LocalUiTokens.current
    val outer = t.cardRadius
    val inner = t.innerRadius
    return when (pos) {
        ExpressiveGroupPos.SINGLE -> RoundedCornerShape(outer)
        ExpressiveGroupPos.TOP -> RoundedCornerShape(topStart = outer, topEnd = outer, bottomStart = inner, bottomEnd = inner)
        ExpressiveGroupPos.MIDDLE -> RoundedCornerShape(inner)
        ExpressiveGroupPos.BOTTOM -> RoundedCornerShape(topStart = inner, topEnd = inner, bottomStart = outer, bottomEnd = outer)
    }
}

/**
 * Liquid Glass modifier: adapts smoothly from solid opaque Material 3 (glassIntensity = 0f)
 * to translucent frosted Liquid Glass with specular diagonal sheen and refractive rim (glassIntensity = 1f).
 */
@Composable
fun Modifier.liquidGlassSurface(
    shape: Shape,
    baseColor: Color = LocalSemanticColors.current.cardSurface
): Modifier {
    val tokens = LocalUiTokens.current
    val cs = MaterialTheme.colorScheme
    val g = tokens.glassIntensity.coerceIn(0f, 1f)

    if (g <= 0.01f) {
        return this
            .clip(shape)
            .background(baseColor)
    }

    val fillAlpha = 1f - (0.58f * g) // 1.0 -> 0.42 translucent crystal glass
    val topSheenAlpha = (if (tokens.isDark) 0.16f else 0.62f) * g
    val bottomTintAlpha = (if (tokens.isDark) 0.07f else 0.12f) * g
    val rimTopAlpha = (if (tokens.isDark) 0.34f else 0.85f) * g
    val rimMidAlpha = (if (tokens.isDark) 0.16f else 0.28f) * g
    val rimBotAlpha = (if (tokens.isDark) 0.12f else 0.35f) * g

    return this
        .clip(shape)
        .background(baseColor.copy(alpha = fillAlpha))
        .background(
            brush = Brush.linearGradient(
                colors = listOf(
                    Color.White.copy(alpha = topSheenAlpha),
                    Color.Transparent,
                    cs.primary.copy(alpha = bottomTintAlpha)
                )
            )
        )
        .border(
            width = 1.dp,
            brush = Brush.linearGradient(
                colors = listOf(
                    Color.White.copy(alpha = rimTopAlpha),
                    cs.primary.copy(alpha = rimMidAlpha),
                    Color.White.copy(alpha = rimBotAlpha)
                )
            ),
            shape = shape
        )
}

@Composable
fun ExpressiveCard(
    modifier: Modifier = Modifier,
    position: ExpressiveGroupPos = ExpressiveGroupPos.SINGLE,
    containerColor: Color = LocalSemanticColors.current.cardSurface,
    padding: Dp = LocalUiTokens.current.cardPadding,
    horizontalAlignment: Alignment.Horizontal = Alignment.Start,
    content: @Composable ColumnScope.() -> Unit
) {
    val shape = expressiveGroupShape(position)
    Column(
        modifier = modifier
            .fillMaxWidth()
            .liquidGlassSurface(shape = shape, baseColor = containerColor)
            .padding(padding),
        horizontalAlignment = horizontalAlignment,
        content = content
    )
}

@Composable
fun ExpressiveSectionHeader(text: String, modifier: Modifier = Modifier, centered: Boolean = false) {
    Text(
        text = text,
        style = MaterialTheme.typography.titleSmall,
        color = MaterialTheme.colorScheme.primary,
        fontWeight = FontWeight.Bold,
        textAlign = if (centered) TextAlign.Center else TextAlign.Start,
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 6.dp, vertical = 4.dp)
    )
}

@Composable
fun ExpressiveIconBadge(
    icon: ImageVector,
    tint: Color = MaterialTheme.colorScheme.onPrimaryContainer,
    containerColor: Color = MaterialTheme.colorScheme.primaryContainer,
    size: Dp = 40.dp
) {
    val t = LocalUiTokens.current
    val shape = RoundedCornerShape((t.cardRadius * 0.52f).coerceIn(10.dp, 16.dp))
    Box(
        modifier = Modifier
            .size(size)
            .liquidGlassSurface(shape = shape, baseColor = containerColor),
        contentAlignment = Alignment.Center
    ) {
        Icon(imageVector = icon, contentDescription = null, tint = tint, modifier = Modifier.size(20.dp))
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun HabitDayBubble(
    status: DayStatus,
    accentColor: Color,
    isScheduled: Boolean,
    isToday: Boolean,
    isFuture: Boolean = false,
    size: Dp = LocalUiTokens.current.bubbleSize,
    numericText: String? = null,
    onTap: () -> Unit,
    onLongTap: () -> Unit
) {
    val sem = LocalSemanticColors.current
    val tokens = LocalUiTokens.current
    val haptic = LocalHapticFeedback.current
    val shape = RoundedCornerShape(tokens.bubbleRadius)
    val onAccent = contrastingOnColor(accentColor)

    val fillColor = when {
        isFuture -> sem.emptyCell.copy(alpha = 0.28f)
        status == DayStatus.DONE -> accentColor
        status == DayStatus.MIN_DONE -> sem.minDone.copy(alpha = 0.22f)
        status == DayStatus.FROZEN -> sem.frozen.copy(alpha = 0.22f)
        status == DayStatus.MISSED -> sem.missed.copy(alpha = 0.16f)
        else -> if (isScheduled) sem.emptyCell.copy(alpha = 1f - tokens.glassIntensity * 0.35f)
                else sem.emptyCell.copy(alpha = 0.38f)
    }

    val borderColor = when {
        isFuture -> Color.Transparent
        status == DayStatus.DONE -> accentColor
        status == DayStatus.MIN_DONE -> sem.minDone
        status == DayStatus.FROZEN -> sem.frozen
        status == DayStatus.MISSED -> sem.missed.copy(alpha = 0.7f)
        else -> if (isToday) accentColor else Color.White.copy(alpha = if (tokens.isDark) 0.08f * tokens.glassIntensity else 0.35f * tokens.glassIntensity)
    }

    Box(
        modifier = Modifier
            .size(size)
            .alpha(if (isFuture) 0.48f else 1f)
            .clip(shape)
            .background(fillColor)
            .border(
                width = if (borderColor != Color.Transparent) (if (isToday && status == DayStatus.NONE) 2.dp else 1.2.dp) else 0.dp,
                color = borderColor,
                shape = shape
            )
            .combinedClickable(
                enabled = !isFuture,
                onClick = {
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    onTap()
                },
                onLongClick = {
                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                    onLongTap()
                }
            ),
        contentAlignment = Alignment.Center
    ) {
        if (!isFuture) {
            when (status) {
                DayStatus.DONE -> {
                    if (numericText != null) {
                        Text(
                            text = numericText,
                            color = onAccent,
                            fontSize = (10.5f * tokens.scale).sp,
                            fontWeight = FontWeight.ExtraBold,
                            textAlign = TextAlign.Center,
                            maxLines = 1
                        )
                    } else {
                        Icon(
                            imageVector = Icons.Rounded.Check,
                            contentDescription = null,
                            tint = onAccent,
                            modifier = Modifier.size((19f * tokens.scale).dp)
                        )
                    }
                }
                DayStatus.MIN_DONE -> {
                    Text(
                        text = numericText ?: "½",
                        color = sem.minDone,
                        fontSize = (11f * tokens.scale).sp,
                        fontWeight = FontWeight.ExtraBold,
                        textAlign = TextAlign.Center,
                        maxLines = 1
                    )
                }
                DayStatus.FROZEN -> {
                    Canvas(modifier = Modifier.size(14.dp)) {
                        val w = this.size.width * 0.22f
                        drawLine(
                            color = sem.frozen,
                            start = Offset(this.size.width * 0.32f, this.size.height * 0.2f),
                            end = Offset(this.size.width * 0.32f, this.size.height * 0.8f),
                            strokeWidth = w.coerceAtLeast(3.5f),
                            cap = StrokeCap.Round
                        )
                        drawLine(
                            color = sem.frozen,
                            start = Offset(this.size.width * 0.68f, this.size.height * 0.2f),
                            end = Offset(this.size.width * 0.68f, this.size.height * 0.8f),
                            strokeWidth = w.coerceAtLeast(3.5f),
                            cap = StrokeCap.Round
                        )
                    }
                }
                DayStatus.MISSED -> {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = null,
                        tint = sem.missed,
                        modifier = Modifier.size(16.dp)
                    )
                }
                DayStatus.NONE -> {
                    if (numericText != null) {
                        Text(
                            text = numericText,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            fontSize = (9.5f * tokens.scale).sp,
                            fontWeight = FontWeight.Medium,
                            textAlign = TextAlign.Center,
                            maxLines = 1
                        )
                    } else if (!isScheduled) {
                        Box(
                            modifier = Modifier
                                .size(4.dp)
                                .clip(CircleShape)
                                .background(MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.35f))
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun YearHeatmapView(
    habit: Habit,
    entriesByDay: Map<Long, HabitEntry>,
    pauses: List<PausePeriod>,
    today: LocalDate,
    weeksCount: Int = 36,
    modifier: Modifier = Modifier
) {
    val sem = LocalSemanticColors.current
    val accent = Color(habit.colorArgb)
    val scroll = rememberScrollState()

    LaunchedEffect(weeksCount) {
        scroll.scrollTo(scroll.maxValue)
    }

    val currentWeekMonday = LogicalClock.startOfIsoWeek(today)
    val firstMonday = currentWeekMonday.minusWeeks((weeksCount - 1).toLong())
    val todayEpoch = today.toEpochDay()

    val cellSizeDp = 11.dp
    val gapDp = 3.dp
    val totalWidth = (cellSizeDp + gapDp) * weeksCount
    val totalHeight = (cellSizeDp + gapDp) * 7

    Row(
        modifier = modifier
            .fillMaxWidth()
            .horizontalScroll(scroll),
        horizontalArrangement = Arrangement.Center
    ) {
        Canvas(modifier = Modifier.width(totalWidth).height(totalHeight)) {
            val cellPx = cellSizeDp.toPx()
            val gapPx = gapDp.toPx()
            val stepPx = cellPx + gapPx
            val corner = CornerRadius(3.5.dp.toPx(), 3.5.dp.toPx())

            for (w in 0 until weeksCount) {
                for (d in 0..6) {
                    val date = firstMonday.plusDays((w * 7 + d).toLong())
                    val ep = date.toEpochDay()
                    if (ep > todayEpoch) continue

                    val status = ScheduleEvaluator.resolveDayStatus(habit, ep, entriesByDay[ep], pauses)
                    val color = when (status) {
                        DayStatus.DONE -> accent
                        DayStatus.MIN_DONE -> sem.minDone
                        DayStatus.FROZEN -> sem.frozen.copy(alpha = 0.78f)
                        DayStatus.MISSED -> sem.missed.copy(alpha = 0.48f)
                        DayStatus.NONE -> sem.emptyCell
                    }
                    drawRoundRect(
                        color = color,
                        topLeft = Offset(w * stepPx, d * stepPx),
                        size = Size(cellPx, cellPx),
                        cornerRadius = corner
                    )
                }
            }
        }
    }
}

@Composable
fun WeekdayBarChart(
    rates: List<Float>,
    accentColor: Color,
    modifier: Modifier = Modifier
) {
    val strings = LocalStrings.current
    val sem = LocalSemanticColors.current

    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.Bottom
    ) {
        for (i in 0..6) {
            val ratio = rates.getOrElse(i) { 0f }.coerceIn(0f, 1f)
            val pct = (ratio * 100f).roundToInt()
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.weight(1f)
            ) {
                Text(
                    text = "$pct%",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    fontSize = 9.5.sp,
                    maxLines = 1,
                    softWrap = false
                )
                Spacer(Modifier.height(4.dp))
                Box(
                    modifier = Modifier
                        .width(22.dp)
                        .height(78.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(sem.emptyCell),
                    contentAlignment = Alignment.BottomCenter
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height((78f * ratio).dp.coerceAtLeast(if (ratio > 0f) 5.dp else 0.dp))
                            .clip(RoundedCornerShape(10.dp))
                            .background(if (ratio >= 0.7f) accentColor else accentColor.copy(alpha = 0.65f))
                    )
                }
                Spacer(Modifier.height(6.dp))
                Text(
                    text = strings.weekdayShorts.getOrElse(i) { "" },
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurface,
                    textAlign = TextAlign.Center,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    softWrap = false
                )
            }
        }
    }
}

@Composable
fun MetricPill(
    label: String,
    value: String,
    valueColor: Color = MaterialTheme.colorScheme.onSurface,
    modifier: Modifier = Modifier
) {
    val sem = LocalSemanticColors.current
    val tokens = LocalUiTokens.current
    val shape = RoundedCornerShape((tokens.cardRadius * 0.8f).coerceIn(14.dp, 22.dp))
    Column(
        modifier = modifier
            .fillMaxHeight()
            .liquidGlassSurface(shape = shape, baseColor = sem.cardSurface)
            .padding(horizontal = 8.dp, vertical = 14.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Text(
            text = value,
            style = MaterialTheme.typography.titleLarge,
            color = valueColor,
            fontWeight = FontWeight.ExtraBold,
            textAlign = TextAlign.Center,
            maxLines = 1,
            softWrap = false,
            overflow = TextOverflow.Ellipsis
        )
        Spacer(Modifier.height(4.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis
        )
    }
}
