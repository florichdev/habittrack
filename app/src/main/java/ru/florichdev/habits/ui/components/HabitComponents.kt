package ru.florichdev.habits.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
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
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.contentColorFor
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.takeOrElse
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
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
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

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
 * Liquid Glass modifier: adapts seamlessly from crisp solid cards (glassIntensity = 0f)
 * to luminous translucent Liquid Glass with diagonal specular sheen and refractive rim (glassIntensity = 1f).
 * Constant layout geometry at all glass levels (zero jumps when dragging the slider).
 */
@Composable
fun Modifier.liquidGlassSurface(
    shape: Shape,
    baseColor: Color = LocalSemanticColors.current.cardSurface,
    borderColorOverride: Color? = null
): Modifier {
    val tokens = LocalUiTokens.current
    val sem = LocalSemanticColors.current
    val cs = MaterialTheme.colorScheme
    val g = tokens.glassIntensity.coerceIn(0f, 1f)

    if (g <= 0.01f) {
        val rim = borderColorOverride ?: sem.subtleOutline.copy(alpha = if (tokens.isDark) 0.75f else 0.90f)
        return this
            .clip(shape)
            .background(baseColor)
            .border(width = 1.dp, color = rim, shape = shape)
    }

    val fillAlpha = if (tokens.isDark) {
        1f - (0.46f * g) // 1.0 -> 0.54 deep crystal glass
    } else {
        1f - (0.30f * g) // 1.0 -> 0.70 luminous frosted white glass
    }
    val topSheenAlpha = (if (tokens.isDark) 0.14f else 0.58f) * g
    val bottomTintAlpha = (if (tokens.isDark) 0.08f else 0.09f) * g

    val rimBrush = if (borderColorOverride != null) {
        Brush.linearGradient(listOf(borderColorOverride, borderColorOverride))
    } else if (tokens.isDark) {
        Brush.linearGradient(
            colors = listOf(
                Color.White.copy(alpha = 0.28f * g + 0.07f),
                cs.primary.copy(alpha = 0.18f * g + 0.04f),
                Color.White.copy(alpha = 0.10f * g + 0.05f)
            )
        )
    } else {
        Brush.linearGradient(
            colors = listOf(
                Color.White.copy(alpha = 0.94f * g + 0.06f),
                Color(0xFF94A3B8).copy(alpha = 0.20f),
                Color.White.copy(alpha = 0.72f * g + 0.12f)
            )
        )
    }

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
        .border(width = 1.dp, brush = rimBrush, shape = shape)
}

@Composable
fun ExpressiveCard(
    modifier: Modifier = Modifier,
    position: ExpressiveGroupPos = ExpressiveGroupPos.SINGLE,
    containerColor: Color = LocalSemanticColors.current.cardSurface,
    borderColor: Color? = null,
    borderAccent: Color? = null,
    horizontalPadding: Dp = LocalUiTokens.current.cardHorizontalPadding,
    verticalPadding: Dp = LocalUiTokens.current.cardVerticalPadding,
    horizontalAlignment: Alignment.Horizontal = Alignment.Start,
    content: @Composable ColumnScope.() -> Unit
) {
    val shape = expressiveGroupShape(position)
    val cs = MaterialTheme.colorScheme
    val resolvedContentColor = cs.contentColorFor(containerColor).takeOrElse { cs.onSurface }
    val activeBorder = borderAccent ?: borderColor
    CompositionLocalProvider(LocalContentColor provides resolvedContentColor) {
        Column(
            modifier = modifier
                .fillMaxWidth()
                .liquidGlassSurface(shape = shape, baseColor = containerColor, borderColorOverride = activeBorder)
                .padding(horizontal = horizontalPadding, vertical = verticalPadding),
            horizontalAlignment = horizontalAlignment,
            content = content
        )
    }
}

@Composable
fun LiquidPillChip(
    text: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    selectedColor: Color = MaterialTheme.colorScheme.primary,
    selectedContentColor: Color = contrastingOnColor(selectedColor),
    contentPadding: PaddingValues = PaddingValues(horizontal = 15.dp, vertical = 9.dp)
) {
    val tokens = LocalUiTokens.current
    val cs = MaterialTheme.colorScheme
    val sem = LocalSemanticColors.current
    val g = tokens.glassIntensity.coerceIn(0f, 1f)

    val bgColor = if (selected) {
        selectedColor
    } else if (tokens.isDark) {
        cs.surfaceContainerHigh.copy(alpha = 0.72f - 0.16f * g)
    } else {
        Color.White.copy(alpha = 0.88f - 0.12f * g)
    }
    val rimColor = if (selected) {
        selectedColor
    } else if (tokens.isDark) {
        Color.White.copy(alpha = 0.14f * g + 0.08f)
    } else {
        sem.subtleOutline.copy(alpha = 0.88f)
    }
    val txtColor = if (selected) selectedContentColor else cs.onSurface

    Box(
        modifier = modifier
            .clip(CircleShape)
            .background(bgColor)
            .border(width = 1.dp, color = rimColor, shape = CircleShape)
            .clickable(role = Role.Button, onClick = onClick)
            .padding(contentPadding),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelLarge,
            color = txtColor,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.SemiBold,
            maxLines = 1,
            softWrap = false,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
fun ExpressiveSectionHeader(text: String, modifier: Modifier = Modifier, centered: Boolean = false) {
    Text(
        text = text,
        style = MaterialTheme.typography.titleSmall,
        color = MaterialTheme.colorScheme.primary,
        fontWeight = FontWeight.ExtraBold,
        textAlign = if (centered) TextAlign.Center else TextAlign.Start,
        modifier = modifier
            .fillMaxWidth()
            .padding(start = 10.dp, end = 10.dp, top = 8.dp, bottom = 4.dp)
    )
}

@Composable
fun ExpressiveIconBadge(
    icon: ImageVector,
    tint: Color = MaterialTheme.colorScheme.primary,
    containerColor: Color = MaterialTheme.colorScheme.primary.copy(alpha = 0.16f),
    size: Dp = 40.dp
) {
    val t = LocalUiTokens.current
    val shape = RoundedCornerShape((t.cardRadius * 0.52f).coerceIn(10.dp, 16.dp))
    Box(
        modifier = Modifier
            .size(size)
            .clip(shape)
            .background(containerColor),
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
    modifier: Modifier = Modifier,
    size: Dp? = null,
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
        isFuture -> sem.emptyCell.copy(alpha = 0.30f)
        status == DayStatus.DONE -> accentColor
        status == DayStatus.MIN_DONE -> sem.minDone.copy(alpha = 0.22f)
        status == DayStatus.FROZEN -> sem.frozen.copy(alpha = 0.22f)
        status == DayStatus.MISSED -> sem.missed.copy(alpha = 0.18f)
        else -> if (isScheduled) sem.emptyCell.copy(alpha = 1f - tokens.glassIntensity * 0.25f)
                else sem.emptyCell.copy(alpha = 0.38f)
    }

    val borderColor = when {
        isFuture -> Color.Transparent
        status == DayStatus.DONE -> accentColor
        status == DayStatus.MIN_DONE -> sem.minDone
        status == DayStatus.FROZEN -> sem.frozen
        status == DayStatus.MISSED -> sem.missed.copy(alpha = 0.72f)
        else -> if (isToday) accentColor else Color.White.copy(alpha = if (tokens.isDark) 0.08f * tokens.glassIntensity else 0.45f * tokens.glassIntensity)
    }

    val strings = LocalStrings.current
    val statusDesc = when (status) {
        DayStatus.DONE -> strings.statusDone
        DayStatus.MIN_DONE -> strings.statusMin
        DayStatus.FROZEN -> strings.statusFrozen
        DayStatus.MISSED -> strings.statusMissed
        DayStatus.NONE -> if (isScheduled) strings.tabToday else ""
    }
    val sizeMod = if (size != null) modifier.minimumInteractiveComponentSize().size(size) else modifier.minimumInteractiveComponentSize().height(tokens.bubbleSize)
    Box(
        modifier = sizeMod
            .semantics {
                if (statusDesc.isNotEmpty()) {
                    contentDescription = if (numericText != null) "$statusDesc ($numericText)" else statusDesc
                }
            }
            .alpha(if (isFuture) 0.42f else 1f)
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
                            fontSize = (10f * tokens.scale).sp,
                            fontWeight = FontWeight.ExtraBold,
                            textAlign = TextAlign.Center,
                            maxLines = 1,
                            softWrap = false
                        )
                    } else {
                        Icon(
                            imageVector = Icons.Rounded.Check,
                            contentDescription = null,
                            tint = onAccent,
                            modifier = Modifier.size((18f * tokens.scale).dp)
                        )
                    }
                }
                DayStatus.MIN_DONE -> {
                    Text(
                        text = numericText ?: "½",
                        color = sem.minDone,
                        fontSize = (10.5f * tokens.scale).sp,
                        fontWeight = FontWeight.ExtraBold,
                        textAlign = TextAlign.Center,
                        maxLines = 1,
                        softWrap = false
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
                            maxLines = 1,
                            softWrap = false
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
    val firstMondayEpoch = firstMonday.toEpochDay()

    val gridStatuses = remember(habit, entriesByDay, pauses, firstMondayEpoch, todayEpoch, weeksCount) {
        Array(weeksCount * 7) { idx ->
            val ep = firstMondayEpoch + idx
            if (ep > todayEpoch) null
            else ScheduleEvaluator.resolveDayStatus(habit, ep, entriesByDay[ep], pauses)
        }
    }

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
                    val status = gridStatuses[w * 7 + d] ?: continue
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
                Spacer(Modifier.height(6.dp))
                Box(
                    modifier = Modifier
                        .width(22.dp)
                        .height(82.dp)
                        .clip(CircleShape)
                        .background(sem.emptyCell),
                    contentAlignment = Alignment.BottomCenter
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height((82f * ratio).dp.coerceAtLeast(if (ratio > 0f) 6.dp else 0.dp))
                            .clip(CircleShape)
                            .background(if (ratio >= 0.7f) accentColor else accentColor.copy(alpha = 0.65f))
                    )
                }
                Spacer(Modifier.height(6.dp))
                Text(
                    text = strings.weekdayShorts.getOrElse(i) { "" },
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurface,
                    textAlign = TextAlign.Center,
                    fontWeight = FontWeight.Bold,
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
    val shape = RoundedCornerShape((tokens.cardRadius * 0.80f).coerceIn(14.dp, 22.dp))
    CompositionLocalProvider(LocalContentColor provides MaterialTheme.colorScheme.onSurface) {
        Column(
            modifier = modifier
                .fillMaxHeight()
                .liquidGlassSurface(shape = shape, baseColor = sem.cardSurface)
                .padding(horizontal = 12.dp, vertical = 16.dp),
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
}

/** Crisp geometric rounded-check icon for Bottom Navigation Tab 1 (Today/Habits). */
@Composable
fun TabTodayIcon(tint: Color, selected: Boolean, modifier: Modifier = Modifier.size(24.dp)) {
    Canvas(modifier = modifier) {
        val sw = size.minDimension * if (selected) 0.11f else 0.095f
        val r = size.minDimension * 0.42f
        val cx = size.width / 2f
        val cy = size.height / 2f
        drawCircle(
            color = tint,
            radius = r,
            center = Offset(cx, cy),
            style = Stroke(width = sw)
        )
        val p = Path().apply {
            moveTo(cx - r * 0.42f, cy + r * 0.02f)
            lineTo(cx - r * 0.10f, cy + r * 0.34f)
            lineTo(cx + r * 0.46f, cy - r * 0.28f)
        }
        drawPath(
            path = p,
            color = tint,
            style = Stroke(width = sw, cap = StrokeCap.Round, join = StrokeJoin.Round)
        )
    }
}

/** Crisp 3-bar rounded chart icon for Bottom Navigation Tab 2 (Statistics). */
@Composable
fun TabStatsIcon(tint: Color, selected: Boolean, modifier: Modifier = Modifier.size(24.dp)) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val barW = w * 0.19f
        val cr = CornerRadius(barW * 0.5f, barW * 0.5f)
        val bottom = h * 0.84f
        val heights = floatArrayOf(h * 0.36f, h * 0.66f, h * 0.50f)
        val xs = floatArrayOf(w * 0.14f, w * 0.405f, w * 0.67f)
        for (i in 0..2) {
            val bh = heights[i]
            drawRoundRect(
                color = if (selected || i == 1) tint else tint.copy(alpha = 0.85f),
                topLeft = Offset(xs[i], bottom - bh),
                size = Size(barW, bh),
                cornerRadius = cr
            )
        }
    }
}

/** Crisp 6-spoke snowflake icon for Bottom Navigation Tab 3 (Vacation / Pauses). */
@Composable
fun TabVacationIcon(tint: Color, selected: Boolean, modifier: Modifier = Modifier.size(24.dp)) {
    Canvas(modifier = modifier) {
        val cx = size.width / 2f
        val cy = size.height / 2f
        val r = size.minDimension * 0.41f
        val sw = size.minDimension * if (selected) 0.105f else 0.09f
        for (k in 0..2) {
            val angle = k * (PI / 3.0)
            val dx = (cos(angle) * r).toFloat()
            val dy = (sin(angle) * r).toFloat()
            drawLine(
                color = tint,
                start = Offset(cx - dx, cy - dy),
                end = Offset(cx + dx, cy + dy),
                strokeWidth = sw,
                cap = StrokeCap.Round
            )
        }
        drawCircle(color = tint, radius = size.minDimension * 0.085f, center = Offset(cx, cy))
    }
}
