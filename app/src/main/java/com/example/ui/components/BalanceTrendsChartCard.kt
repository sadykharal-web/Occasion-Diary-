package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ShowChart
import androidx.compose.material.icons.rounded.BarChart
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.Insights
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.ActivityDirection
import com.example.data.ActivityRecord
import com.example.ui.screens.localDayStartMillis
import com.example.ui.theme.InBadgeFgDark
import com.example.ui.theme.InBadgeFgLight
import com.example.ui.theme.LocalAppDarkTheme
import com.example.ui.theme.OutBadgeFgDark
import com.example.ui.theme.OutBadgeFgLight
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.concurrent.TimeUnit
import kotlin.math.max
import kotlin.math.roundToInt

enum class TrendTimeRange(val label: String, val days: Int?) {
    ALL("All", null),
    SIX_MONTHS("6M", 180),
    THREE_MONTHS("3M", 90),
    THIRTY_DAYS("30D", 30)
}

enum class TrendChartMode(val label: String) {
    AREA("Area"),
    BARS("Bars")
}

data class BalanceTrendPoint(
    val periodKey: String,
    val shortLabel: String,
    val fullLabel: String,
    val periodStartMillis: Long,
    val receivedIn: Long,
    val givenOut: Long,
    val netBalance: Long,
    val cumulativeNet: Long,
    val entryCount: Int
)

private enum class TrendBucketGranularity {
    DAY,
    WEEK,
    MONTH
}

fun buildBalanceTrendPoints(
    activities: List<ActivityRecord>,
    timeRange: TrendTimeRange = TrendTimeRange.ALL,
    nowMillis: Long = System.currentTimeMillis()
): List<BalanceTrendPoint> {
    val cutoffMillis = timeRange.days?.let { days ->
        localDayStartMillis(nowMillis) - TimeUnit.DAYS.toMillis(days.toLong())
    }
    val filtered = if (cutoffMillis != null) {
        activities.filter { it.eventDateMillis >= cutoffMillis }
    } else {
        activities
    }
    if (filtered.isEmpty()) return emptyList()

    val minMillis = filtered.minOf { it.eventDateMillis }
    val maxMillis = filtered.maxOf { it.eventDateMillis }
    val spanDays = TimeUnit.MILLISECONDS.toDays(max(0L, maxMillis - minMillis))

    val granularity = when {
        spanDays <= 45L -> TrendBucketGranularity.DAY
        spanDays <= 180L -> TrendBucketGranularity.WEEK
        else -> TrendBucketGranularity.MONTH
    }

    val dayShortFmt = SimpleDateFormat("dd MMM", Locale.ENGLISH)
    val dayFullFmt = SimpleDateFormat("dd MMM yyyy", Locale.ENGLISH)
    val monthShortFmt = SimpleDateFormat("MMM yy", Locale.ENGLISH)
    val monthFullFmt = SimpleDateFormat("MMMM yyyy", Locale.ENGLISH)

    data class BucketAccumulator(
        val key: String,
        val shortLabel: String,
        val fullLabel: String,
        val periodStartMillis: Long,
        var receivedIn: Long = 0L,
        var givenOut: Long = 0L,
        var entryCount: Int = 0
    )

    val buckets = linkedMapOf<String, BucketAccumulator>()
    val sortedActivities = filtered.sortedBy { it.eventDateMillis }

    sortedActivities.forEach { record ->
        val cal = Calendar.getInstance().apply {
            timeInMillis = record.eventDateMillis
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        val (bucketStart, key, shortLbl, fullLbl) = when (granularity) {
            TrendBucketGranularity.DAY -> {
                val start = cal.timeInMillis
                val d = Date(start)
                Quadruple(start, "D_$start", dayShortFmt.format(d), dayFullFmt.format(d))
            }
            TrendBucketGranularity.WEEK -> {
                cal.firstDayOfWeek = Calendar.MONDAY
                cal.set(Calendar.DAY_OF_WEEK, Calendar.MONDAY)
                val start = cal.timeInMillis
                val d = Date(start)
                Quadruple(start, "W_$start", dayShortFmt.format(d), "Week of ${dayFullFmt.format(d)}")
            }
            TrendBucketGranularity.MONTH -> {
                cal.set(Calendar.DAY_OF_MONTH, 1)
                val start = cal.timeInMillis
                val d = Date(start)
                Quadruple(start, "M_$start", monthShortFmt.format(d), monthFullFmt.format(d))
            }
        }

        val acc = buckets.getOrPut(key) {
            BucketAccumulator(
                key = key,
                shortLabel = shortLbl,
                fullLabel = fullLbl,
                periodStartMillis = bucketStart
            )
        }
        if (record.parsedDirection == ActivityDirection.IN) {
            acc.receivedIn += record.totalAmount
        } else {
            acc.givenOut += record.totalAmount
        }
        acc.entryCount += 1
    }

    var runningNet = 0L
    return buckets.values
        .sortedBy { it.periodStartMillis }
        .map { acc ->
            val periodNet = acc.receivedIn - acc.givenOut
            runningNet += periodNet
            BalanceTrendPoint(
                periodKey = acc.key,
                shortLabel = acc.shortLabel,
                fullLabel = acc.fullLabel,
                periodStartMillis = acc.periodStartMillis,
                receivedIn = acc.receivedIn,
                givenOut = acc.givenOut,
                netBalance = periodNet,
                cumulativeNet = runningNet,
                entryCount = acc.entryCount
            )
        }
}

private data class Quadruple<A, B, C, D>(
    val first: A,
    val second: B,
    val third: C,
    val fourth: D
)

private fun formatCompactAxisValue(value: Long): String {
    return when {
        value >= 1_000_000L -> {
            val m = value / 1_000_000.0
            if (m % 1.0 == 0.0) "${m.toLong()}M" else String.format(Locale.US, "%.1fM", m)
        }
        value >= 1_000L -> {
            val k = value / 1_000.0
            if (k >= 10.0 || k % 1.0 == 0.0) "${k.roundToInt()}K" else String.format(Locale.US, "%.1fK", k)
        }
        else -> value.toString()
    }
}

@Composable
fun BalanceTrendsChartCard(
    activities: List<ActivityRecord>,
    modifier: Modifier = Modifier
) {
    val isDark = LocalAppDarkTheme.current
    var isExpanded by rememberSaveable { mutableStateOf(true) }
    var timeRange by rememberSaveable { mutableStateOf(TrendTimeRange.ALL) }
    var chartMode by rememberSaveable { mutableStateOf(TrendChartMode.AREA) }

    val trendPoints = remember(activities, timeRange) {
        buildBalanceTrendPoints(activities = activities, timeRange = timeRange)
    }

    var selectedIndex by remember(trendPoints) {
        mutableIntStateOf((trendPoints.size - 1).coerceAtLeast(0))
    }

    val receivedColor = if (isDark) InBadgeFgDark else InBadgeFgLight
    val givenColor = if (isDark) OutBadgeFgDark else OutBadgeFgLight
    val netColor = MaterialTheme.colorScheme.primary
    val gridColor = MaterialTheme.colorScheme.outlineVariant.copy(alpha = if (isDark) 0.45f else 0.65f)
    val axisLabelColor = MaterialTheme.colorScheme.onSurfaceVariant

    val totalReceived = remember(trendPoints) { trendPoints.sumOf { it.receivedIn } }
    val totalGiven = remember(trendPoints) { trendPoints.sumOf { it.givenOut } }
    val periodNetTotal = totalReceived - totalGiven

    Card(
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surface
        ),
        border = BorderStroke(
            1.dp,
            MaterialTheme.colorScheme.outlineVariant.copy(alpha = if (isDark) 0.45f else 0.7f)
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.5.dp),
        modifier = modifier
            .fillMaxWidth()
            .testTag("balance_trends_chart_card")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { isExpanded = !isExpanded },
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.primaryContainer
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Insights,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier
                                .padding(8.dp)
                                .size(20.dp)
                        )
                    }
                    Column {
                        Text(
                            text = "Balance Trends",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "Gifts Given vs Received Over Time",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                IconButton(
                    onClick = { isExpanded = !isExpanded },
                    modifier = Modifier.testTag("balance_trends_expand_button")
                ) {
                    Icon(
                        imageVector = if (isExpanded) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                        contentDescription = if (isExpanded) "Collapse chart" else "Expand chart"
                    )
                }
            }

            AnimatedVisibility(visible = isExpanded) {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        TrendTimeRange.entries.forEach { range ->
                            val selected = timeRange == range
                            FilterChip(
                                selected = selected,
                                onClick = { timeRange = range },
                                label = {
                                    Text(
                                        text = range.label,
                                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                                    )
                                },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                                    selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer
                                ),
                                modifier = Modifier.testTag("trend_range_${range.name.lowercase(Locale.ENGLISH)}")
                            )
                        }

                        Spacer(modifier = Modifier.width(4.dp))

                        TrendChartMode.entries.forEach { mode ->
                            val selected = chartMode == mode
                            FilterChip(
                                selected = selected,
                                onClick = { chartMode = mode },
                                leadingIcon = {
                                    Icon(
                                        imageVector = if (mode == TrendChartMode.AREA) {
                                            Icons.AutoMirrored.Rounded.ShowChart
                                        } else {
                                            Icons.Rounded.BarChart
                                        },
                                        contentDescription = null,
                                        modifier = Modifier.size(16.dp)
                                    )
                                },
                                label = { Text(mode.label) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = MaterialTheme.colorScheme.secondaryContainer,
                                    selectedLabelColor = MaterialTheme.colorScheme.onSecondaryContainer
                                ),
                                modifier = Modifier.testTag("trend_mode_${mode.name.lowercase(Locale.ENGLISH)}")
                            )
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        TrendLegendPill(
                            label = "Received (In)",
                            amount = "Rs ${formatNeondraAmount(totalReceived)}",
                            dotColor = receivedColor,
                            modifier = Modifier.weight(1f)
                        )
                        TrendLegendPill(
                            label = "Given (Out)",
                            amount = "Rs ${formatNeondraAmount(totalGiven)}",
                            dotColor = givenColor,
                            modifier = Modifier.weight(1f)
                        )
                        TrendLegendPill(
                            label = "Net Trend",
                            amount = "${if (periodNetTotal >= 0L) "+" else "-"}Rs ${formatNeondraAmount(kotlin.math.abs(periodNetTotal))}",
                            dotColor = netColor,
                            modifier = Modifier.weight(1f)
                        )
                    }

                    if (trendPoints.isEmpty()) {
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 24.dp, horizontal = 16.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Rounded.ShowChart,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(34.dp)
                                )
                                Text(
                                    text = "No entries in this time range",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.SemiBold,
                                    textAlign = TextAlign.Center
                                )
                                Text(
                                    text = "Add gifts given (Out) or received (In) to visualize balance trends over time.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    textAlign = TextAlign.Center
                                )
                            }
                        }
                    } else {
                        val activeIdx = selectedIndex.coerceIn(0, trendPoints.lastIndex)
                        val activePoint = trendPoints[activeIdx]

                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = if (isDark) 0.45f else 0.5f),
                            border = BorderStroke(
                                1.dp,
                                MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("balance_trends_tooltip")
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = activePoint.fullLabel,
                                        style = MaterialTheme.typography.labelLarge,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(
                                        text = "${activePoint.entryCount} ${if (activePoint.entryCount == 1) "entry" else "entries"} • Tap chart to inspect",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                HorizontalDivider(
                                    color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f)
                                )
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(
                                        text = "In: Rs ${formatNeondraAmount(activePoint.receivedIn)}",
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.SemiBold,
                                        color = receivedColor
                                    )
                                    Text(
                                        text = "Out: Rs ${formatNeondraAmount(activePoint.givenOut)}",
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.SemiBold,
                                        color = givenColor
                                    )
                                    val cumSign = if (activePoint.cumulativeNet >= 0L) "+" else "-"
                                    Text(
                                        text = "Cum. Net: ${cumSign}Rs ${formatNeondraAmount(kotlin.math.abs(activePoint.cumulativeNet))}",
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = netColor
                                    )
                                }
                            }
                        }

                        BalanceTrendCanvas(
                            points = trendPoints,
                            selectedIndex = activeIdx,
                            chartMode = chartMode,
                            receivedColor = receivedColor,
                            givenColor = givenColor,
                            netColor = netColor,
                            gridColor = gridColor,
                            axisLabelColor = axisLabelColor,
                            onSelectIndex = { idx -> selectedIndex = idx },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(215.dp)
                                .testTag("balance_trends_canvas")
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun TrendLegendPill(
    label: String,
    amount: String,
    dotColor: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = dotColor.copy(alpha = 0.10f),
        border = BorderStroke(1.dp, dotColor.copy(alpha = 0.25f)),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 7.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(8.dp)
                        .clip(CircleShape)
                        .background(dotColor)
                )
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Text(
                text = amount,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.Bold,
                color = dotColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun BalanceTrendCanvas(
    points: List<BalanceTrendPoint>,
    selectedIndex: Int,
    chartMode: TrendChartMode,
    receivedColor: Color,
    givenColor: Color,
    netColor: Color,
    gridColor: Color,
    axisLabelColor: Color,
    onSelectIndex: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val textMeasurer = rememberTextMeasurer()
    val axisStyle = TextStyle(
        color = axisLabelColor,
        fontSize = 10.sp,
        fontWeight = FontWeight.Medium
    )
    val dashEffect = remember { PathEffect.dashPathEffect(floatArrayOf(10f, 8f), 0f) }

    Canvas(
        modifier = modifier.pointerInput(points, chartMode) {
            detectTapGestures { offset ->
                if (points.isEmpty()) return@detectTapGestures
                val leftPad = 42.dp.toPx()
                val rightPad = 14.dp.toPx()
                val plotWidth = (size.width - leftPad - rightPad).coerceAtLeast(1f)
                val clampedX = (offset.x - leftPad).coerceIn(0f, plotWidth)
                val idx = when {
                    points.size == 1 -> 0
                    chartMode == TrendChartMode.BARS -> {
                        val slotWidth = plotWidth / points.size
                        (clampedX / slotWidth).toInt().coerceIn(0, points.lastIndex)
                    }
                    else -> {
                        ((clampedX / plotWidth) * (points.size - 1)).roundToInt()
                            .coerceIn(0, points.lastIndex)
                    }
                }
                onSelectIndex(idx)
            }
        }
    ) {
        val leftPad = 42.dp.toPx()
        val rightPad = 14.dp.toPx()
        val topPad = 12.dp.toPx()
        val bottomPad = 26.dp.toPx()

        val plotWidth = (size.width - leftPad - rightPad).coerceAtLeast(1f)
        val plotHeight = (size.height - topPad - bottomPad).coerceAtLeast(1f)
        val bottomY = topPad + plotHeight

        val maxRaw = points.maxOf { max(it.receivedIn, it.givenOut) }.coerceAtLeast(1L)
        val maxY = (maxRaw * 1.15).toLong().coerceAtLeast(10L)

        // 4 horizontal Cartesian dashed gridlines + Y-axis labels
        val gridSteps = 3
        for (i in 0..gridSteps) {
            val fraction = i / gridSteps.toFloat()
            val y = bottomY - fraction * plotHeight
            drawLine(
                color = gridColor,
                start = Offset(leftPad, y),
                end = Offset(leftPad + plotWidth, y),
                strokeWidth = 1.dp.toPx(),
                pathEffect = if (i == 0) null else dashEffect
            )
            val tickVal = (maxY * fraction).toLong()
            val labelResult = textMeasurer.measure(formatCompactAxisValue(tickVal), style = axisStyle)
            drawText(
                textLayoutResult = labelResult,
                topLeft = Offset(
                    x = (leftPad - labelResult.size.width - 6.dp.toPx()).coerceAtLeast(0f),
                    y = y - labelResult.size.height / 2f
                )
            )
        }

        fun xForIndex(index: Int): Float {
            return if (points.size == 1) {
                leftPad + plotWidth / 2f
            } else {
                leftPad + (index.toFloat() / (points.size - 1).toFloat()) * plotWidth
            }
        }

        fun yForValue(value: Long): Float {
            val ratio = (value.toFloat() / maxY.toFloat()).coerceIn(0f, 1f)
            return bottomY - ratio * plotHeight
        }

        if (chartMode == TrendChartMode.AREA) {
            val receivedCoords = points.mapIndexed { idx, p -> Offset(xForIndex(idx), yForValue(p.receivedIn)) }
            val givenCoords = points.mapIndexed { idx, p -> Offset(xForIndex(idx), yForValue(p.givenOut)) }

            fun buildSmoothLinePath(coords: List<Offset>): Path {
                val path = Path()
                if (coords.isEmpty()) return path
                path.moveTo(coords.first().x, coords.first().y)
                for (i in 1 until coords.size) {
                    val prev = coords[i - 1]
                    val curr = coords[i]
                    val midX = (prev.x + curr.x) / 2f
                    path.cubicTo(midX, prev.y, midX, curr.y, curr.x, curr.y)
                }
                return path
            }

            fun buildAreaPath(coords: List<Offset>): Path {
                val path = Path()
                if (coords.isEmpty()) return path
                path.moveTo(coords.first().x, bottomY)
                path.lineTo(coords.first().x, coords.first().y)
                for (i in 1 until coords.size) {
                    val prev = coords[i - 1]
                    val curr = coords[i]
                    val midX = (prev.x + curr.x) / 2f
                    path.cubicTo(midX, prev.y, midX, curr.y, curr.x, curr.y)
                }
                path.lineTo(coords.last().x, bottomY)
                path.close()
                return path
            }

            if (points.size >= 2) {
                drawPath(
                    path = buildAreaPath(receivedCoords),
                    brush = Brush.verticalGradient(
                        colors = listOf(receivedColor.copy(alpha = 0.28f), receivedColor.copy(alpha = 0.02f)),
                        startY = topPad,
                        endY = bottomY
                    )
                )
                drawPath(
                    path = buildAreaPath(givenCoords),
                    brush = Brush.verticalGradient(
                        colors = listOf(givenColor.copy(alpha = 0.24f), givenColor.copy(alpha = 0.02f)),
                        startY = topPad,
                        endY = bottomY
                    )
                )
                drawPath(
                    path = buildSmoothLinePath(receivedCoords),
                    color = receivedColor,
                    style = Stroke(width = 2.6.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
                )
                drawPath(
                    path = buildSmoothLinePath(givenCoords),
                    color = givenColor,
                    style = Stroke(width = 2.6.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
                )
            }

            // Active crosshair vertical guide
            val activeX = xForIndex(selectedIndex)
            drawLine(
                color = netColor.copy(alpha = 0.55f),
                start = Offset(activeX, topPad),
                end = Offset(activeX, bottomY),
                strokeWidth = 1.4.dp.toPx(),
                pathEffect = dashEffect
            )

            // Data point nodes
            points.forEachIndexed { idx, _ ->
                val isSelected = idx == selectedIndex
                val dotRadius = if (isSelected) 5.5.dp.toPx() else 3.2.dp.toPx()
                val rPt = receivedCoords[idx]
                val gPt = givenCoords[idx]

                if (isSelected) {
                    drawCircle(color = receivedColor.copy(alpha = 0.22f), radius = 10.dp.toPx(), center = rPt)
                    drawCircle(color = givenColor.copy(alpha = 0.22f), radius = 10.dp.toPx(), center = gPt)
                }
                drawCircle(color = receivedColor, radius = dotRadius, center = rPt)
                drawCircle(color = Color.White, radius = dotRadius * 0.45f, center = rPt)

                drawCircle(color = givenColor, radius = dotRadius, center = gPt)
                drawCircle(color = Color.White, radius = dotRadius * 0.45f, center = gPt)
            }
        } else {
            val slotWidth = plotWidth / points.size.coerceAtLeast(1)
            val barWidth = (slotWidth * 0.28f).coerceIn(6.dp.toPx(), 18.dp.toPx())
            val barGap = (barWidth * 0.25f).coerceAtLeast(2.dp.toPx())
            val corner = CornerRadius(4.dp.toPx(), 4.dp.toPx())

            points.forEachIndexed { idx, pt ->
                val centerX = if (points.size == 1) {
                    leftPad + plotWidth / 2f
                } else {
                    leftPad + slotWidth * idx + slotWidth / 2f
                }
                if (idx == selectedIndex) {
                    drawRoundRect(
                        color = netColor.copy(alpha = 0.08f),
                        topLeft = Offset(centerX - barWidth - barGap, topPad),
                        size = Size((barWidth * 2f) + (barGap * 2f), plotHeight),
                        cornerRadius = CornerRadius(8.dp.toPx(), 8.dp.toPx())
                    )
                }

                val inHeight = ((pt.receivedIn.toFloat() / maxY.toFloat()).coerceIn(0f, 1f)) * plotHeight
                if (inHeight > 0f) {
                    drawRoundRect(
                        brush = Brush.verticalGradient(
                            colors = listOf(receivedColor, receivedColor.copy(alpha = 0.72f)),
                            startY = bottomY - inHeight,
                            endY = bottomY
                        ),
                        topLeft = Offset(centerX - barWidth - (barGap / 2f), bottomY - inHeight),
                        size = Size(barWidth, inHeight),
                        cornerRadius = corner
                    )
                }

                val outHeight = ((pt.givenOut.toFloat() / maxY.toFloat()).coerceIn(0f, 1f)) * plotHeight
                if (outHeight > 0f) {
                    drawRoundRect(
                        brush = Brush.verticalGradient(
                            colors = listOf(givenColor, givenColor.copy(alpha = 0.72f)),
                            startY = bottomY - outHeight,
                            endY = bottomY
                        ),
                        topLeft = Offset(centerX + (barGap / 2f), bottomY - outHeight),
                        size = Size(barWidth, outHeight),
                        cornerRadius = corner
                    )
                }
            }
        }

        // X-axis chronological labels (evenly spaced up to 5 labels)
        val maxLabels = 5
        val labelIndices = if (points.size <= maxLabels) {
            points.indices.toList()
        } else {
            (0 until maxLabels).map { step ->
                ((step.toFloat() / (maxLabels - 1)) * (points.size - 1)).roundToInt()
            }.distinct()
        }

        labelIndices.forEach { idx ->
            val x = if (chartMode == TrendChartMode.BARS && points.size > 1) {
                val slotWidth = plotWidth / points.size
                leftPad + slotWidth * idx + slotWidth / 2f
            } else {
                xForIndex(idx)
            }
            val res = textMeasurer.measure(points[idx].shortLabel, style = axisStyle)
            val clampedLabelX = (x - res.size.width / 2f).coerceIn(leftPad, size.width - res.size.width)
            drawText(
                textLayoutResult = res,
                topLeft = Offset(clampedLabelX, bottomY + 6.dp.toPx())
            )
        }
    }
}
