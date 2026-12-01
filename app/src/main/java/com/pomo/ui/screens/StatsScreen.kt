package com.pomo.ui.screens

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.QueryStats
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import androidx.core.content.res.ResourcesCompat
import com.patrykandpatrick.vico.compose.axis.axisLabelComponent
import com.patrykandpatrick.vico.compose.axis.horizontal.rememberBottomAxis
import com.patrykandpatrick.vico.compose.axis.vertical.rememberStartAxis
import com.patrykandpatrick.vico.compose.chart.Chart
import com.patrykandpatrick.vico.compose.chart.line.lineChart
import com.patrykandpatrick.vico.compose.chart.line.lineSpec
import com.patrykandpatrick.vico.compose.component.shape.shader.verticalGradient
import com.patrykandpatrick.vico.core.axis.AxisItemPlacer
import com.patrykandpatrick.vico.core.axis.AxisPosition
import com.patrykandpatrick.vico.core.axis.formatter.AxisValueFormatter
import com.patrykandpatrick.vico.core.chart.values.AxisValuesOverrider
import com.patrykandpatrick.vico.core.chart.values.ChartValues
import com.patrykandpatrick.vico.core.entry.ChartEntryModelProducer
import com.patrykandpatrick.vico.core.entry.FloatEntry
import com.pomo.R
import com.pomo.crew.CrewTagAggregate
import com.pomo.db.SessionEntity
import com.pomo.stats.ChartTrend
import com.pomo.stats.HabitWindow
import com.pomo.stats.HeatCell
import com.pomo.stats.Lifetime
import com.pomo.stats.Records
import com.pomo.stats.StatsSnapshot
import com.pomo.stats.WeekShape
import com.pomo.timer.TimerState
import com.pomo.ui.components.EmptyState
import com.pomo.ui.components.HourBarChart24
import com.pomo.ui.components.SectionHeader
import com.pomo.ui.components.rhythmCaption
import com.pomo.ui.theme.PomoPeakBrush
import com.pomo.ui.theme.PomoTokens
import com.pomo.ui.theme.pomoBackdrop
import com.pomo.ui.theme.pomoChartBar
import com.pomo.ui.theme.pomoGlow
import com.pomo.ui.theme.pomoPanel
import com.pomo.ui.theme.tagPalette
import com.pomo.ui.theme.tagPaletteLight
import com.pomo.ui.theme.themed
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import kotlin.math.ceil
import kotlin.math.floor
import kotlin.math.log10
import kotlin.math.pow
import kotlin.math.roundToInt

@Composable
public fun StatsScreen(
    snapshot: StatsSnapshot,
    sessions: List<SessionEntity> = emptyList(),
    tagColorSlots: Map<String, Int> = emptyMap(),
    onExport: () -> Unit,
    onShare: () -> Unit,
) {
    StatsContent(
        snapshot = snapshot,
        sessions = sessions,
        tagColorSlots = tagColorSlots,
        emptyBody = "Finish a focus session and the stats will start to fill in here.",
        header = {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    "Statistics",
                    modifier = Modifier.weight(1f),
                    style = MaterialTheme.typography.displayMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                IconButton(onClick = onShare) {
                    Icon(
                        Icons.Outlined.Share,
                        contentDescription = "Share statistics screenshot",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                IconButton(onClick = onExport) {
                    Icon(
                        Icons.Outlined.Download,
                        contentDescription = "Export statistics",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        },
    )
}

/**
 * The stats page itself, minus whose page it is. A crew member's snapshot rebuilds into a real
 * [StatsSnapshot], so their page is this same screen under a different header — consistency by
 * construction rather than by hand-matching a second layout.
 *
 * [showTodayRange] and [rhythmSection] exist because a member shares daily totals and a bucketed
 * rhythm, never raw session times: there is no hour-by-hour "today" series to plot, and on builds
 * that predate the shared rhythm there is no rhythm to name either.
 */
@Composable
internal fun StatsContent(
    snapshot: StatsSnapshot,
    sessions: List<SessionEntity> = emptyList(),
    tagColorSlots: Map<String, Int> = emptyMap(),
    tagBreakdown: List<CrewTagAggregate>? = null,
    emptyBody: String,
    header: @Composable () -> Unit,
    rhythmTitle: String = "When you focus",
    rhythmSection: Boolean = true,
    showTodayRange: Boolean = true,
    footer: (@Composable () -> Unit)? = null,
) {
    val scroll = rememberScrollState()

    Column(
        modifier =
            Modifier
                .fillMaxSize()
                .pomoBackdrop()
                .verticalScroll(scroll)
                .padding(horizontal = 20.dp, vertical = 16.dp),
    ) {
        header()

        if (snapshot.isEmpty) {
            Spacer(Modifier.height(24.dp))
            EmptyState(
                headline = "No sessions yet",
                body = emptyBody,
                icon = Icons.Outlined.QueryStats,
                modifier = Modifier.fillMaxWidth().padding(top = 32.dp),
            )
            return@Column
        }

        Spacer(Modifier.height(12.dp))
        SectionHeader("Trend")
        Spacer(Modifier.height(14.dp))
        StatsPanel { PerDayLineChart(snapshot.chartTrend, showTodayRange = showTodayRange) }

        Spacer(Modifier.height(24.dp))
        TodayWeekStrip(snapshot.habit)

        Spacer(Modifier.height(24.dp))
        LifetimeHeroBlock(snapshot.lifetime)

        if (rhythmSection) {
            Spacer(Modifier.height(32.dp))
            SectionHeader(rhythmTitle)
            Spacer(Modifier.height(14.dp))
            StatsPanel {
                HourBarChart24(snapshot.rhythm)
                Spacer(Modifier.height(10.dp))
                Text(
                    text = rhythmCaption(snapshot.rhythm),
                    style = MaterialTheme.typography.bodyMedium,
                    color = PomoTokens.colors.onSurfaceMuted,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }

        Spacer(Modifier.height(36.dp))
        SectionHeader("Consistency")
        Spacer(Modifier.height(14.dp))
        StatsPanel {
            HabitHeatmap(snapshot.habit)
            Spacer(Modifier.height(14.dp))
            HabitFooterFacts(snapshot)
        }

        if (sessions.isNotEmpty() || tagBreakdown != null) {
            Spacer(Modifier.height(36.dp))
            SectionHeader("Tags")
            Spacer(Modifier.height(14.dp))
            StatsPanel { TagPieChart(sessions = sessions, tagColorSlots = tagColorSlots, tagBreakdown = tagBreakdown) }
        }

        Spacer(Modifier.height(36.dp))
        SectionHeader("Which days")
        Spacer(Modifier.height(14.dp))
        StatsPanel { WeekShapeStrip(snapshot.weekShape) }

        Spacer(Modifier.height(36.dp))
        SectionHeader("Records")
        Spacer(Modifier.height(12.dp))
        StatsPanel { RecordsList(snapshot.records) }

        Spacer(Modifier.height(28.dp))
        SinceFooter(snapshot.lifetime.firstDate)
        if (footer != null) {
            Spacer(Modifier.height(16.dp))
            footer()
        }
        Spacer(Modifier.height(40.dp))
    }
}

@Composable
private fun LifetimeHeroBlock(lifetime: Lifetime) {
    val hours = lifetime.focusMinutes / 60
    val mins = lifetime.focusMinutes % 60
    val hero = if (hours > 0) "${hours}h ${mins}m" else "${mins}m"

    Column {
        Text(
            text = hero,
            style = PomoTokens.type.timer.copy(fontSize = 56.sp),
            color = MaterialTheme.colorScheme.onSurface,
        )
        Spacer(Modifier.height(6.dp))
        val sub =
            buildString {
                append(lifetime.sessions)
                append(if (lifetime.sessions == 1) " block" else " blocks")
                append("  ·  ")
                append(lifetime.daysWithApp)
                append(if (lifetime.daysWithApp == 1) " day with Pomo" else " days with Pomo")
            }
        Text(
            text = sub,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
private fun HabitHeatmap(habit: HabitWindow) {
    val cell = 14.dp
    val gap = 4.dp
    // Heatmap is monochrome by design — intensity, not hue. Signal red is reserved for
    // live state and peak bars elsewhere.
    val focus = PomoTokens.colors.onSurface
    val empty = PomoTokens.colors.outline

    // Cells are in chronological order, week-by-week from a Sunday-aligned start.
    val weeks = habit.weeks
    // Intensity is relative to the user's own busiest day in this window, so the gradient
    // stays meaningful for both light and heavy users instead of saturating to solid.
    val peakMinutes = habit.cells.maxOfOrNull { it.minutes } ?: 0
    Canvas(
        modifier =
            Modifier.size(
                width = (cell + gap) * weeks + gap,
                height = (cell + gap) * 7 + gap,
            ),
    ) {
        val cellPx = cell.toPx()
        val gapPx = gap.toPx()
        habit.cells.forEachIndexed { index, c ->
            val w = index / 7
            val d = index % 7
            val color = colorFor(c.minutes, peakMinutes, focus, empty)
            val left = gapPx + w * (cellPx + gapPx)
            val top = gapPx + d * (cellPx + gapPx)
            drawRoundRect(
                color = color,
                topLeft = Offset(left, top),
                size = Size(cellPx, cellPx),
                cornerRadius = CornerRadius(3.dp.toPx()),
            )
        }
    }
    Spacer(Modifier.height(8.dp))
    HeatmapLegend(focus = focus, empty = empty)
}

private fun colorFor(
    minutes: Int,
    peakMinutes: Int,
    focus: Color,
    empty: Color,
): Color {
    // Key the empty state off focus minutes: a split-block's pre-midnight cell has
    // minutes > 0 but sessions == 0, yet still represents recorded focus.
    if (minutes == 0) return empty
    if (peakMinutes <= 0) return focus
    val frac = minutes.toFloat() / peakMinutes
    return when {
        frac <= 0.25f -> focus.copy(alpha = 0.30f)
        frac <= 0.50f -> focus.copy(alpha = 0.55f)
        frac <= 0.75f -> focus.copy(alpha = 0.80f)
        else -> focus
    }
}

@Composable
private fun HeatmapLegend(
    focus: Color,
    empty: Color,
) {
    val muted = MaterialTheme.colorScheme.onSurfaceVariant
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text(
            "less",
            style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
            color = muted,
        )
        Spacer(Modifier.width(8.dp))
        listOf(empty, focus.copy(alpha = 0.30f), focus.copy(alpha = 0.55f), focus.copy(alpha = 0.80f), focus).forEach { c ->
            Canvas(modifier = Modifier.size(10.dp)) {
                drawRoundRect(
                    color = c,
                    topLeft = Offset.Zero,
                    size = Size(size.width, size.height),
                    cornerRadius = CornerRadius(2.dp.toPx()),
                )
            }
            Spacer(Modifier.width(4.dp))
        }
        Spacer(Modifier.width(4.dp))
        Text(
            "more",
            style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
            color = muted,
        )
    }
}

@Composable
private fun HabitFooterFacts(snapshot: StatsSnapshot) {
    val muted = MaterialTheme.colorScheme.onSurfaceVariant
    val current = snapshot.habit.currentStreak
    val best = snapshot.habit.bestStreak
    val streakLine =
        buildString {
            append("current streak ")
            append(current)
            append(if (current == 1) " day" else " days")
            if (best > 0) {
                append("  ·  best ")
                append(best)
            }
        }
    val goal = snapshot.goal
    val goalLine =
        if (goal.dailyGoal > 0) {
            "goal hit ${goal.daysHit} of last ${goal.totalDays} days"
        } else {
            null
        }

    Text(streakLine, style = MaterialTheme.typography.bodyMedium, color = muted)
    if (goalLine != null) {
        Spacer(Modifier.height(4.dp))
        Text(goalLine, style = MaterialTheme.typography.bodyMedium, color = muted)
    }
}

/** Groups a Stats section on a Midnight panel; a plain full-width column in the other themes. */
@Composable
private fun StatsPanel(content: @Composable ColumnScope.() -> Unit) {
    Column(
        modifier =
            Modifier
                .fillMaxWidth()
                .pomoPanel()
                .then(if (PomoTokens.effects.panels) Modifier.padding(16.dp) else Modifier),
        content = content,
    )
}

@Composable
private fun WeekShapeStrip(week: WeekShape) {
    val signal = PomoTokens.colors.accent
    val bar = pomoChartBar(PomoTokens.colors.onSurfaceMuted)
    val empty = PomoTokens.colors.outline
    val peakBrush = PomoPeakBrush
    val labels = listOf("M", "T", "W", "T", "F", "S", "S")
    val max = (week.buckets.maxOrNull() ?: 0).coerceAtLeast(1)
    val muted = PomoTokens.colors.onSurfaceMuted

    Column(Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth().height(96.dp),
            verticalAlignment = Alignment.Bottom,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            for (i in 0 until 7) {
                val v = week.buckets[i]
                val frac = (v.toFloat() / max).coerceIn(0f, 1f)
                val isPeak = week.strongestDayIndex == i && v > 0
                Column(
                    modifier = Modifier.weight(1f),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Box(
                        modifier =
                            Modifier
                                .fillMaxWidth()
                                .height((4 + (frac * 84)).dp)
                                .then(
                                    when {
                                        v == 0 -> Modifier.background(empty)
                                        isPeak ->
                                            Modifier
                                                .pomoGlow(cornerRadius = 0.dp, color = signal, blur = 10.dp, alpha = 0.5f)
                                                .background(peakBrush)
                                        else -> Modifier.background(bar)
                                    },
                                ),
                    )
                }
            }
        }
        Spacer(Modifier.height(6.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            labels.forEachIndexed { i, l ->
                Text(
                    text = l,
                    modifier = Modifier.weight(1f),
                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.sp),
                    color = muted,
                    textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                    fontWeight = if (week.strongestDayIndex == i) FontWeight.SemiBold else FontWeight.Normal,
                )
            }
        }
        val caption = weekCaption(week)
        if (caption != null) {
            Spacer(Modifier.height(10.dp))
            Text(
                caption,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.fillMaxWidth(),
                textAlign = androidx.compose.ui.text.style.TextAlign.Center,
            )
        }
    }
}

private fun weekCaption(week: WeekShape): String? {
    val idx = week.strongestDayIndex ?: return null
    val day =
        when (idx) {
            0 -> "Mondays"
            1 -> "Tuesdays"
            2 -> "Wednesdays"
            3 -> "Thursdays"
            4 -> "Fridays"
            5 -> "Saturdays"
            else -> "Sundays"
        }
    return "$day are your strongest day"
}

@Composable
private fun RecordsList(records: Records) {
    Column {
        RecordRow(
            label = "Best day",
            value = records.bestDay?.let { formatMinutes(it.minutes) } ?: "—",
            detail = records.bestDay?.let { formatPrettyDate(it.date) },
        )
        HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.55f))
        RecordRow(
            label = "Best week",
            value = records.bestWeek?.let { formatMinutes(it.minutes) } ?: "—",
            detail = records.bestWeek?.let { "week of ${formatPrettyDate(it.weekStart)}" },
        )
        HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.55f))
        RecordRow(
            label = "Best month",
            value = records.bestMonth?.let { formatMinutes(it.minutes) } ?: "—",
            detail = records.bestMonth?.let { formatPrettyMonth(it.monthStart) },
        )
        HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.55f))
        RecordRow(
            label = "Longest streak",
            value =
                if (records.longestStreak > 0) {
                    "${records.longestStreak} day" + if (records.longestStreak == 1) "" else "s"
                } else {
                    "—"
                },
            detail = "all time",
        )
    }
}

@Composable
private fun RecordRow(
    label: String,
    value: String,
    detail: String?,
) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                label.uppercase(),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(Modifier.height(4.dp))
            Text(
                value,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface,
                fontWeight = FontWeight.SemiBold,
            )
        }
        if (detail != null) {
            Text(
                detail,
                style = MaterialTheme.typography.bodySmall,
                color = PomoTokens.colors.onSurfaceMuted,
                textAlign = TextAlign.End,
                maxLines = 1,
            )
        }
    }
}

private fun formatPrettyMonth(iso: String): String =
    try {
        val input = SimpleDateFormat("yyyy-MM-dd", Locale.US)
        val output = SimpleDateFormat("MMM yyyy", Locale.US)
        input.parse(iso)?.let { output.format(it) } ?: iso
    } catch (_: Exception) {
        iso
    }

private fun formatPrettyDate(iso: String): String =
    try {
        val input = SimpleDateFormat("yyyy-MM-dd", Locale.US)
        val output = SimpleDateFormat("MMM d", Locale.US)
        input.parse(iso)?.let { output.format(it) } ?: iso
    } catch (_: Exception) {
        iso
    }

@Composable
private fun SinceFooter(firstDate: String?) {
    if (firstDate == null) return
    val text = "since " + formatSinceDate(firstDate)
    Text(
        text = text,
        style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.sp, letterSpacing = 0.6.sp),
        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.75f),
        modifier = Modifier.fillMaxWidth(),
        textAlign = androidx.compose.ui.text.style.TextAlign.Center,
    )
}

private fun formatSinceDate(iso: String): String =
    try {
        val input = SimpleDateFormat("yyyy-MM-dd", Locale.US)
        val output = SimpleDateFormat("MMM d, yyyy", Locale.US)
        input.parse(iso)?.let { output.format(it) } ?: iso
    } catch (_: Exception) {
        iso
    }

private enum class TrendRange(val label: String) {
    Today("1D"),
    Days7("7D"),
    Days28("28D"),
    AllTime("ALL"),
}

@Composable
private fun TrendRangePills(
    ranges: List<TrendRange>,
    selected: TrendRange,
    onSelect: (TrendRange) -> Unit,
) {
    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        ranges.forEach { r ->
            val active = r == selected
            Box(
                modifier =
                    Modifier
                        .clip(RoundedCornerShape(4.dp.themed))
                        .then(if (active) Modifier.background(PomoTokens.effects.accentBrush) else Modifier)
                        .border(1.dp, if (active) PomoTokens.colors.accent else PomoTokens.colors.outline, RoundedCornerShape(4.dp.themed))
                        .clickable { onSelect(r) }
                        .padding(horizontal = 10.dp, vertical = 4.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = r.label,
                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.sp),
                    color =
                        when {
                            !active -> PomoTokens.colors.onSurfaceMuted
                            PomoTokens.effects.glow -> PomoTokens.colors.onAccent
                            else -> MaterialTheme.colorScheme.background
                        },
                )
            }
        }
    }
}

@Composable
private fun PerDayLineChart(
    trend: ChartTrend,
    showTodayRange: Boolean = true,
) {
    val ranges =
        remember(showTodayRange) {
            TrendRange.entries.filter { showTodayRange || it != TrendRange.Today }
        }
    var range by remember { mutableStateOf(TrendRange.Days7) }
    val series =
        when (range) {
            TrendRange.Today -> trend.today
            TrendRange.Days7 -> trend.week
            TrendRange.Days28 -> trend.month
            TrendRange.AllTime -> trend.allTime
        }
    val points = series.points

    val accent = PomoTokens.colors.accent
    val muted = MaterialTheme.colorScheme.onSurfaceVariant
    val modelProducer = remember { ChartEntryModelProducer() }
    var chartReady by remember(points) { mutableStateOf(false) }

    LaunchedEffect(points) {
        chartReady = false
        modelProducer.setEntries(points.mapIndexed { i, p -> FloatEntry(i.toFloat(), p.value) })
        chartReady = true
    }

    // Pills stay put even when a range has nothing to draw: losing them would strand the reader
    // on an empty chart with no way back to a range that does have data.
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
        TrendRangePills(ranges = ranges, selected = range, onSelect = { range = it })
    }
    Spacer(Modifier.height(10.dp))
    if (points.isEmpty()) return

    val areaShader = verticalGradient(arrayOf(accent.copy(alpha = 0.25f), Color.Transparent))
    val spec = lineSpec(lineColor = accent, lineThickness = 2.dp, lineBackgroundShader = areaShader)

    val labels = points.map { it.label }
    val labelFormatter =
        remember(labels) {
            object : AxisValueFormatter<AxisPosition.Horizontal.Bottom> {
                override fun formatValue(
                    value: Float,
                    chartValues: ChartValues,
                ): CharSequence = labels.getOrElse(value.toInt()) { "" }
            }
        }

    // Entry values are minutes; render the Y axis in whole hours on a "nice" scale so
    // ticks land on round numbers (0h / 2h / 4h …) instead of fractional minutes.
    val maxMinutes = points.maxOf { it.value }
    val stepHours = niceHourStep(maxMinutes / 60f)
    val steps = ceil((maxMinutes / 60f) / stepHours).toInt().coerceAtLeast(1)
    val niceMaxMinutes = (steps * stepHours * 60).toFloat()
    val tickCount = steps + 1
    val hourFormatter =
        remember {
            object : AxisValueFormatter<AxisPosition.Vertical.Start> {
                override fun formatValue(
                    value: Float,
                    chartValues: ChartValues,
                ): CharSequence = "${(value / 60f).roundToInt()}h"
            }
        }

    // Midnight sets the axis labels in Sora like the rest of the page; others keep Vico's default.
    val context = LocalContext.current
    val glows = PomoTokens.effects.glow
    val axisTypeface = remember(glows) { if (glows) ResourcesCompat.getFont(context, R.font.sora_regular) else null }
    val axisLabel = if (axisTypeface != null) axisLabelComponent(typeface = axisTypeface) else axisLabelComponent()

    if (chartReady) {
        Chart(
            modifier = Modifier.fillMaxWidth().height(160.dp),
            chart =
                lineChart(
                    lines = listOf(spec),
                    axisValuesOverrider = AxisValuesOverrider.fixed(minY = 0f, maxY = niceMaxMinutes),
                ),
            chartModelProducer = modelProducer,
            startAxis =
                rememberStartAxis(
                    label = axisLabel,
                    valueFormatter = hourFormatter,
                    itemPlacer = AxisItemPlacer.Vertical.default(maxItemCount = tickCount),
                ),
            bottomAxis = rememberBottomAxis(label = axisLabel, valueFormatter = labelFormatter),
        )
    } else {
        Spacer(Modifier.fillMaxWidth().height(160.dp))
    }

    Spacer(Modifier.height(8.dp))
    val maxVal = points.maxOfOrNull { it.value.toInt() }?.coerceAtLeast(1) ?: 1
    val rangeDesc =
        when (range) {
            TrendRange.Today -> "today by hour"
            TrendRange.Days7 -> "last 7 days"
            TrendRange.Days28 -> "last 4 weeks"
            TrendRange.AllTime -> "all time by month"
        }
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        Text(rangeDesc, style = MaterialTheme.typography.labelSmall, color = muted)
        Text("max ${formatMinutes(maxVal)}", style = MaterialTheme.typography.labelSmall, color = muted)
    }
}

/** Pick a "nice" 1-2-5 hour step targeting ~5 ticks for the trend Y axis. */
private fun niceHourStep(maxHours: Float): Int {
    if (maxHours <= 1f) return 1
    val raw = maxHours / 5f
    val mag = 10.0.pow(floor(log10(raw.toDouble()))).toFloat()
    val niceNorm =
        when {
            raw / mag <= 1f -> 1f
            raw / mag <= 2f -> 2f
            raw / mag <= 5f -> 5f
            else -> 10f
        }
    return (niceNorm * mag).roundToInt().coerceAtLeast(1)
}

private data class TagSlice(
    val tag: String,
    val count: Int,
    val minutes: Int,
    val isOther: Boolean = false,
)

private enum class TagRange(val label: String) {
    Today("Today"),
    Yesterday("Yesterday"),
    Days7("7D"),
    Days30("30D"),
    All("All"),
}

private const val MAX_VISIBLE_TAGS = 8

@Composable
private fun TagPieChart(
    sessions: List<SessionEntity>,
    tagColorSlots: Map<String, Int>,
    tagBreakdown: List<CrewTagAggregate>? = null,
) {
    var range by remember { mutableStateOf(TagRange.Days7) }

    val slices =
        remember(sessions, range, tagBreakdown) {
            tagBreakdown?.let { computeSharedTagDistribution(it, range) }
                ?: computeTagDistribution(sessions, range, nowFormatted())
        }
    val totalSessions = slices.sumOf { it.count }

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.End,
    ) {
        TagRangePills(ranges = TagRange.entries, selected = range, onSelect = { range = it })
    }
    Spacer(Modifier.height(16.dp))

    if (totalSessions == 0) {
        Text(
            text = "No tagged sessions in this range.",
            style = MaterialTheme.typography.bodyMedium,
            color = PomoTokens.colors.onSurfaceMuted,
        )
        return
    }

    Column(modifier = Modifier.fillMaxWidth()) {
        Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
            PieChartCanvas(slices = slices, total = totalSessions, tagColorSlots = tagColorSlots)
        }
        Spacer(Modifier.height(16.dp))
        TagLegend(slices = slices, tagColorSlots = tagColorSlots)
    }

    Spacer(Modifier.height(8.dp))
    val maxSlice = slices.filterNot { it.isOther }.maxByOrNull { it.count }
    val rangeLabel =
        when (range) {
            TagRange.Today -> "today"
            TagRange.Yesterday -> "yesterday"
            TagRange.Days7 -> "last 7 days"
            TagRange.Days30 -> "last 30 days"
            TagRange.All -> "all time"
        }
    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Text(
            text = "$totalSessions session${if (totalSessions == 1) "" else "s"} · $rangeLabel",
            style = MaterialTheme.typography.labelSmall,
            color = PomoTokens.colors.onSurfaceMuted,
        )
        if (maxSlice != null) {
            Text(
                text = "most: ${maxSlice.tag} (${maxSlice.count})",
                style = MaterialTheme.typography.labelSmall,
                color = PomoTokens.colors.onSurfaceMuted,
                maxLines = 2,
            )
        }
    }
}

private fun sliceColor(
    slice: TagSlice,
    tagColorSlots: Map<String, Int>,
    palette: List<Color>,
    mutedColor: Color,
): Color =
    if (slice.isOther) {
        mutedColor
    } else {
        palette[stableTagSlot(slice.tag, tagColorSlots, palette.size)]
    }

@Composable
private fun PieChartCanvas(
    slices: List<TagSlice>,
    total: Int,
    tagColorSlots: Map<String, Int>,
) {
    val palette = if (PomoTokens.colors.isDark) tagPalette else tagPaletteLight
    val mutedColor = PomoTokens.colors.onSurfaceMuted
    val separator = MaterialTheme.colorScheme.background
    Canvas(modifier = Modifier.size(130.dp)) {
        val totalF = total.toFloat()
        var startAngle = -90f
        val canvasSize = this.size
        slices.forEach { slice ->
            val sweepAngle = (slice.count / totalF) * 360f
            drawArc(
                color = sliceColor(slice, tagColorSlots, palette, mutedColor),
                startAngle = startAngle,
                sweepAngle = sweepAngle,
                useCenter = true,
                topLeft = Offset.Zero,
                size = canvasSize,
            )
            drawArc(
                color = separator,
                startAngle = startAngle,
                sweepAngle = sweepAngle,
                useCenter = true,
                style = androidx.compose.ui.graphics.drawscope.Stroke(width = 1.5.dp.toPx()),
                topLeft = Offset.Zero,
                size = canvasSize,
            )
            startAngle += sweepAngle
        }
    }
}

@Composable
private fun TagLegend(
    slices: List<TagSlice>,
    tagColorSlots: Map<String, Int>,
) {
    val palette = if (PomoTokens.colors.isDark) tagPalette else tagPaletteLight
    val mutedColor = PomoTokens.colors.onSurfaceMuted
    val sessionColumn = Modifier.width(64.dp)
    val focusColumn = Modifier.width(92.dp)
    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text("TAG", modifier = Modifier.weight(1f), style = MaterialTheme.typography.labelSmall, color = mutedColor)
            Text(
                "SESSIONS",
                modifier = sessionColumn,
                style = MaterialTheme.typography.labelSmall,
                color = mutedColor,
                textAlign = TextAlign.End,
            )
            Text(
                "FOCUS",
                modifier = focusColumn,
                style = MaterialTheme.typography.labelSmall,
                color = mutedColor,
                textAlign = TextAlign.End,
            )
        }
        slices.forEach { slice ->
            val hours = slice.minutes / 60
            val mins = slice.minutes % 60
            val timeStr = if (hours > 0) "${hours}h ${mins}m" else "${mins}m"
            Row(
                modifier = Modifier.fillMaxWidth().padding(vertical = 9.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(modifier = Modifier.weight(1f), verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier =
                            Modifier
                                .size(8.dp)
                                .clip(RoundedCornerShape(2.dp))
                                .background(sliceColor(slice, tagColorSlots, palette, mutedColor)),
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = slice.tag,
                        modifier = Modifier.weight(1f),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 2,
                    )
                }
                Text(
                    text = "${slice.count}",
                    modifier = sessionColumn,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.End,
                )
                Text(
                    text = timeStr,
                    modifier = focusColumn,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                    textAlign = TextAlign.End,
                )
            }
            if (slice != slices.last()) {
                HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.45f))
            }
        }
    }
}

@Composable
private fun TagRangePills(
    ranges: List<TagRange>,
    selected: TagRange,
    onSelect: (TagRange) -> Unit,
) {
    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        ranges.forEach { r ->
            val active = r == selected
            Box(
                modifier =
                    Modifier
                        .clip(RoundedCornerShape(4.dp.themed))
                        .then(if (active) Modifier.background(PomoTokens.effects.accentBrush) else Modifier)
                        .border(1.dp, if (active) PomoTokens.colors.accent else PomoTokens.colors.outline, RoundedCornerShape(4.dp.themed))
                        .clickable { onSelect(r) }
                        .padding(horizontal = 10.dp, vertical = 4.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = r.label,
                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.sp),
                    color =
                        when {
                            !active -> PomoTokens.colors.onSurfaceMuted
                            PomoTokens.effects.glow -> PomoTokens.colors.onAccent
                            else -> MaterialTheme.colorScheme.background
                        },
                )
            }
        }
    }
}

private fun computeTagDistribution(
    sessions: List<SessionEntity>,
    range: TagRange,
    today: String,
): List<TagSlice> {
    val filtered = filterSessionsByRange(sessions, range, today)
    val workSessions = filtered.filter { it.type == TimerState.PHASE_WORK && it.tag != null }
    val grouped = workSessions.groupBy { it.tag!! }
    val groupedSlices =
        grouped.map { (tag, group) ->
            TagSlice(tag = tag, count = group.size, minutes = (group.sumOf { it.duration } + 59) / 60)
        }.sortedWith(compareByDescending<TagSlice> { it.count }.thenBy { it.tag })
    if (groupedSlices.size <= MAX_VISIBLE_TAGS) return groupedSlices
    val visible = groupedSlices.take(MAX_VISIBLE_TAGS)
    val remainder = groupedSlices.drop(MAX_VISIBLE_TAGS)
    val remainderTags = remainder.map { it.tag }.toSet()
    val remainderSeconds = workSessions.filter { it.tag in remainderTags }.sumOf { it.duration }
    return visible +
        TagSlice(
            tag = "Other",
            count = remainder.sumOf { it.count },
            minutes = (remainderSeconds + 59) / 60,
            isOther = true,
        )
}

private fun computeSharedTagDistribution(
    aggregates: List<CrewTagAggregate>,
    range: TagRange,
): List<TagSlice> {
    val named = mutableListOf<TagSlice>()
    var other: TagSlice? = null
    aggregates.forEach { aggregate ->
        val summary =
            when (range) {
                TagRange.Today -> aggregate.today
                TagRange.Yesterday -> aggregate.yesterday
                TagRange.Days7 -> aggregate.sevenDays
                TagRange.Days30 -> aggregate.thirtyDays
                TagRange.All -> aggregate.allTime
            }
        if (summary.sessions == 0) return@forEach
        val slice =
            TagSlice(
                tag = if (aggregate.isOther) "Other" else aggregate.tag,
                count = summary.sessions,
                minutes = summary.focusMinutes,
                isOther = aggregate.isOther,
            )
        if (aggregate.isOther) other = slice else named += slice
    }
    return named.sortedWith(compareByDescending<TagSlice> { it.count }.thenBy { it.tag }) + listOfNotNull(other)
}

private fun stableTagSlot(
    tag: String,
    tagColorSlots: Map<String, Int>,
    paletteSize: Int,
): Int = Math.floorMod(tagColorSlots[tag] ?: tag.hashCode(), paletteSize)

private fun filterSessionsByRange(
    sessions: List<SessionEntity>,
    range: TagRange,
    today: String,
): List<SessionEntity> {
    val fmt = SimpleDateFormat("yyyy-MM-dd", Locale.US)
    val referenceDate =
        try {
            fmt.parse(today) ?: Date()
        } catch (_: Exception) {
            Date()
        }
    return when (range) {
        TagRange.Today -> sessions.filter { it.date == today }
        TagRange.Yesterday -> {
            val cal =
                Calendar.getInstance().apply {
                    time = referenceDate
                    add(Calendar.DAY_OF_YEAR, -1)
                }
            val yesterday = fmt.format(cal.time)
            sessions.filter { it.date == yesterday }
        }
        TagRange.Days7 -> {
            val cal =
                Calendar.getInstance().apply {
                    time = referenceDate
                    add(Calendar.DAY_OF_YEAR, -6)
                }
            val cutoff = fmt.format(cal.time)
            sessions.filter { it.date >= cutoff }
        }
        TagRange.Days30 -> {
            val cal =
                Calendar.getInstance().apply {
                    time = referenceDate
                    add(Calendar.DAY_OF_YEAR, -29)
                }
            val cutoff = fmt.format(cal.time)
            sessions.filter { it.date >= cutoff }
        }
        TagRange.All -> sessions
    }
}

private fun nowFormatted(): String = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())

private data class Kpi(val minutes: Int, val sessions: Int)

private fun computeKpis(habit: HabitWindow): Triple<Kpi, Kpi, Kpi> {
    val today = nowFormatted()
    val thisMonthPrefix = today.substring(0, 7)
    val cells: List<HeatCell> = habit.cells
    val todayCell = cells.lastOrNull { it.date == today }
    val todayKpi = Kpi(todayCell?.minutes ?: 0, todayCell?.sessions ?: 0)

    val todayIdx = cells.indexOfLast { it.date == today }
    val weekSlice =
        if (todayIdx >= 0) {
            cells.subList((todayIdx - 6).coerceAtLeast(0), todayIdx + 1)
        } else {
            cells.takeLast(7)
        }
    val weekKpi = Kpi(minutes = weekSlice.sumOf { it.minutes }, sessions = weekSlice.sumOf { it.sessions })

    val monthCells = cells.filter { it.date.startsWith(thisMonthPrefix) }
    val monthKpi = Kpi(minutes = monthCells.sumOf { it.minutes }, sessions = monthCells.sumOf { it.sessions })

    return Triple(todayKpi, weekKpi, monthKpi)
}

private fun computeWeekDelta(habit: HabitWindow): Int? {
    val today = nowFormatted()
    val cells = habit.cells
    val todayIdx = cells.indexOfLast { it.date == today }
    if (todayIdx < 13) return null
    val thisWeek = cells.subList((todayIdx - 6).coerceAtLeast(0), todayIdx + 1).sumOf { it.sessions }
    val lastWeek = cells.subList((todayIdx - 13).coerceAtLeast(0), (todayIdx - 6).coerceAtLeast(0)).sumOf { it.sessions }
    if (lastWeek == 0) return null
    return ((thisWeek - lastWeek) * 100 / lastWeek)
}

@Composable
private fun TodayWeekStrip(habit: HabitWindow) {
    val (today, week, month) = computeKpis(habit)
    val weekDelta = computeWeekDelta(habit)
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        KpiCell(label = "TODAY", kpi = today, modifier = Modifier.weight(1f))
        KpiCell(label = "THIS WEEK", kpi = week, delta = weekDelta, modifier = Modifier.weight(1f))
        KpiCell(label = "THIS MONTH", kpi = month, modifier = Modifier.weight(1f))
    }
}

@Composable
private fun KpiCell(
    label: String,
    kpi: Kpi,
    modifier: Modifier = Modifier,
    delta: Int? = null,
) {
    val hours = kpi.minutes / 60
    val mins = kpi.minutes % 60
    val value =
        when {
            kpi.minutes == 0 -> "0m"
            hours > 0 -> "${hours}h ${mins}m"
            else -> "${mins}m"
        }
    val sessionSub = "${kpi.sessions} " + if (kpi.sessions == 1) "block" else "blocks"
    Column(modifier = modifier) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp, letterSpacing = 0.18f.em),
            color = PomoTokens.colors.onSurfaceMuted,
        )
        Spacer(Modifier.height(6.dp))
        Text(
            text = value,
            style = PomoTokens.type.timer.copy(fontSize = 28.sp),
            color = MaterialTheme.colorScheme.onSurface,
        )
        Spacer(Modifier.height(2.dp))
        Text(
            text = sessionSub,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        if (delta != null) {
            val sign = if (delta >= 0) "↑" else "↓"
            val deltaColor = if (delta >= 0) PomoTokens.colors.accent else PomoTokens.colors.onSurfaceMuted
            Spacer(Modifier.height(2.dp))
            Text(
                text = "$sign ${kotlin.math.abs(delta)}% vs last wk",
                style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                color = deltaColor,
            )
        }
    }
}
