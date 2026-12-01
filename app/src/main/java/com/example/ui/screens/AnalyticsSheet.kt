package com.example.ui.screens

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import com.example.ui.icons.rounded.BarChart
import androidx.compose.material.icons.rounded.Close
import com.example.ui.icons.rounded.PictureAsPdf
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.ActivityDirection
import com.example.data.ActivityRecord
import com.example.data.DropdownCatalog
import com.example.ui.components.adaptiveCategoryColor
import com.example.ui.components.formatNeondraAmount
import com.example.ui.theme.AppLanguage
import com.example.ui.theme.InBadgeFgDark
import com.example.ui.theme.InBadgeFgLight
import com.example.ui.theme.JakartaSansFamily
import com.example.ui.theme.LocalAppDarkTheme
import com.example.ui.theme.LocalAppLanguage
import com.example.ui.theme.LocalAppStrings
import com.example.ui.theme.NotoArabicFamily
import com.example.ui.theme.OutBadgeFgDark
import com.example.ui.theme.OutBadgeFgLight
import com.example.ui.theme.localizedEventTypeLabel
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

private data class MonthlyChartBucket(
    val label: String,
    val totalIn: Long,
    val totalOut: Long
)

private data class CategorySlice(
    val name: String,
    val amount: Long,
    val count: Int,
    val color: Color
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AnalyticsBottomSheet(
    activities: List<ActivityRecord>,
    familiesCount: Int,
    catalog: DropdownCatalog,
    onExportPdfReport: () -> Unit,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
        containerColor = MaterialTheme.colorScheme.surface
    ) {
        AnalyticsSheetContent(
            activities = activities,
            familiesCount = familiesCount,
            catalog = catalog,
            onExportPdfReport = onExportPdfReport,
            onDismiss = onDismiss
        )
    }
}

@Composable
private fun AnalyticsSheetContent(
    activities: List<ActivityRecord>,
    familiesCount: Int,
    catalog: DropdownCatalog,
    onExportPdfReport: () -> Unit,
    onDismiss: () -> Unit
) {
    val isDark = LocalAppDarkTheme.current
    val lang = LocalAppLanguage.current
    val strings = LocalAppStrings.current
    val inColor = if (isDark) InBadgeFgDark else InBadgeFgLight
    val outColor = if (isDark) OutBadgeFgDark else OutBadgeFgLight

    val totalIn = remember(activities) {
        activities.filter { it.parsedDirection == ActivityDirection.IN }.sumOf { it.totalAmount }
    }
    val totalOut = remember(activities) {
        activities.filter { it.parsedDirection == ActivityDirection.OUT }.sumOf { it.totalAmount }
    }
    val net = totalIn - totalOut

    val monthlyBuckets = remember(activities) {
        buildMonthlyBuckets(activities)
    }

    val categorySlices = remember(activities, catalog, isDark) {
        buildCategorySlices(activities, catalog, isDark)
    }

    val topFamilies = remember(activities) {
        activities.groupBy {
            if (it.familyId.isNotBlank()) "FN ${it.familyId} • ${it.name}" else it.name
        }.map { (label, list) ->
            val famIn = list.filter { it.parsedDirection == ActivityDirection.IN }.sumOf { it.totalAmount }
            val famOut = list.filter { it.parsedDirection == ActivityDirection.OUT }.sumOf { it.totalAmount }
            Triple(label, famIn, famOut)
        }.sortedByDescending { it.second + it.third }.take(5)
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp)
            .padding(bottom = 28.dp)
            .testTag("analytics_sheet_content"),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.weight(1f)
            ) {
                Icon(
                    imageVector = Icons.Rounded.BarChart,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary
                )
                Column {
                    Text(
                        text = lang.pick("Analytics & Charts", "تجزیہ اور چارٹس", "विश्लेषण और चार्ट्स"),
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "${activities.size} ${strings.entriesLabel} • $familiesCount ${strings.familiesLabel}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            IconButton(onClick = onDismiss) {
                Icon(Icons.Rounded.Close, contentDescription = "Close analytics")
            }
        }

        if (activities.isEmpty()) {
            Card(
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)
                ),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(28.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.BarChart,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(44.dp)
                    )
                    Text(
                        text = lang.pick(
                            "Add entries to see monthly and category charts",
                            "چارٹس دیکھنے کے لیے کم از کم ایک اینٹری شامل کریں",
                            "मासिक और श्रेणी चार्ट देखने के लिए कम से कम एक एंट्री जोड़ें"
                        ),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        } else {
            // KPI Row
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                AnalyticsKpiTile(
                    label = strings.totalInLabel,
                    value = formatNeondraAmount(totalIn),
                    color = inColor,
                    modifier = Modifier.weight(1f)
                )
                AnalyticsKpiTile(
                    label = strings.totalOutLabel,
                    value = formatNeondraAmount(totalOut),
                    color = outColor,
                    modifier = Modifier.weight(1f)
                )
                AnalyticsKpiTile(
                    label = strings.netLabel,
                    value = "${if (net >= 0) "+" else ""}${formatNeondraAmount(net)}",
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.weight(1f)
                )
            }

            // Monthly In vs Out Bar Chart
            Card(
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)
                ),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = lang.pick("Monthly In vs Out", "ماہانہ آمدن بمقابلہ خرچ", "मासिक आवक बनाम जावक"),
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            ChartLegendDot(color = inColor, label = strings.inShortLabel)
                            ChartLegendDot(color = outColor, label = strings.outShortLabel)
                        }
                    }

                    val gridColor = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f)
                    val maxVal = (monthlyBuckets.maxOfOrNull { maxOf(it.totalIn, it.totalOut) } ?: 1L).coerceAtLeast(1L)

                    Canvas(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(160.dp)
                            .padding(top = 6.dp)
                    ) {
                        val bucketCount = monthlyBuckets.size.coerceAtLeast(1)
                        val groupWidth = size.width / bucketCount
                        val barWidth = (groupWidth * 0.28f).coerceIn(8.dp.toPx(), 24.dp.toPx())
                        val gap = 4.dp.toPx()

                        for (i in 0..3) {
                            val y = size.height * (i / 3f)
                            drawLine(
                                color = gridColor,
                                start = Offset(0f, y),
                                end = Offset(size.width, y),
                                strokeWidth = 1.dp.toPx()
                            )
                        }

                        monthlyBuckets.forEachIndexed { index, bucket ->
                            val centerX = groupWidth * index + groupWidth / 2f
                            val inHeight = ((bucket.totalIn.toFloat() / maxVal.toFloat()) * (size.height - 6.dp.toPx()))
                                .coerceAtLeast(if (bucket.totalIn > 0L) 4.dp.toPx() else 0f)
                            val outHeight = ((bucket.totalOut.toFloat() / maxVal.toFloat()) * (size.height - 6.dp.toPx()))
                                .coerceAtLeast(if (bucket.totalOut > 0L) 4.dp.toPx() else 0f)

                            if (inHeight > 0f) {
                                drawRoundRect(
                                    color = inColor,
                                    topLeft = Offset(centerX - barWidth - gap / 2f, size.height - inHeight),
                                    size = Size(barWidth, inHeight),
                                    cornerRadius = CornerRadius(6.dp.toPx(), 6.dp.toPx())
                                )
                            }
                            if (outHeight > 0f) {
                                drawRoundRect(
                                    color = outColor,
                                    topLeft = Offset(centerX + gap / 2f, size.height - outHeight),
                                    size = Size(barWidth, outHeight),
                                    cornerRadius = CornerRadius(6.dp.toPx(), 6.dp.toPx())
                                )
                            }
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceAround
                    ) {
                        monthlyBuckets.forEach { bucket ->
                            Text(
                                text = bucket.label,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }

            // Category Breakdown Donut Chart
            if (categorySlices.isNotEmpty()) {
                val grandCatTotal = categorySlices.sumOf { it.amount }.coerceAtLeast(1L)
                Card(
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)
                    ),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Text(
                            text = lang.pick("Breakdown by Event Type", "ایونٹ کی اقسام کے لحاظ سے حساب", "इवेंट श्रेणियों के अनुसार विवरण"),
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(16.dp)
                        ) {
                            Box(
                                modifier = Modifier.size(116.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Canvas(modifier = Modifier.fillMaxSize()) {
                                    val strokeWidth = 18.dp.toPx()
                                    val arcDiameter = minOf(size.width, size.height) - strokeWidth
                                    val topLeft = Offset(
                                        (size.width - arcDiameter) / 2f,
                                        (size.height - arcDiameter) / 2f
                                    )
                                    var startAngle = -90f
                                    categorySlices.forEach { slice ->
                                        val sweep = (slice.amount.toFloat() / grandCatTotal.toFloat()) * 360f
                                        if (sweep > 0f) {
                                            drawArc(
                                                color = slice.color,
                                                startAngle = startAngle,
                                                sweepAngle = (sweep - 2f).coerceAtLeast(1f),
                                                useCenter = false,
                                                topLeft = topLeft,
                                                size = Size(arcDiameter, arcDiameter),
                                                style = Stroke(width = strokeWidth, cap = StrokeCap.Butt)
                                            )
                                            startAngle += sweep
                                        }
                                    }
                                }
                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                    Text(
                                        text = "${activities.size}",
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold,
                                        fontFamily = JakartaSansFamily
                                    )
                                    Text(
                                        text = strings.entriesLabel,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }

                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                categorySlices.forEach { slice ->
                                    val pct = ((slice.amount * 100) / grandCatTotal).toInt()
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                                            modifier = Modifier.weight(1f)
                                        ) {
                                            Box(
                                                modifier = Modifier
                                                    .size(10.dp)
                                                    .clip(CircleShape)
                                                    .background(slice.color)
                                            )
                                            Text(
                                                text = localizedEventTypeLabel(slice.name, lang),
                                                style = MaterialTheme.typography.labelMedium,
                                                fontFamily = if (lang == AppLanguage.URDU) NotoArabicFamily else null,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                        Text(
                                            text = "$pct% • ${formatNeondraAmount(slice.amount)}",
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.SemiBold,
                                            fontFamily = JakartaSansFamily
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Top Families volume
            if (topFamilies.isNotEmpty()) {
                val maxFamVolume = topFamilies.maxOf { it.second + it.third }.coerceAtLeast(1L)
                Card(
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)
                    ),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text(
                            text = lang.pick("Top Active Families", "نمایاں خاندان (لین دین کے لحاظ سے)", "प्रमुख सक्रिय परिवार"),
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold
                        )
                        topFamilies.forEach { (famLabel, famIn, famOut) ->
                            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(
                                        text = famLabel,
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.SemiBold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f)
                                    )
                                    Text(
                                        text = "+${formatNeondraAmount(famIn)} / -${formatNeondraAmount(famOut)}",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontFamily = JakartaSansFamily
                                    )
                                }
                                LinearProgressIndicator(
                                    progress = { ((famIn + famOut).toFloat() / maxFamVolume.toFloat()).coerceIn(0.05f, 1f) },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(6.dp)
                                        .clip(RoundedCornerShape(50))
                                )
                            }
                        }
                    }
                }
            }

            Button(
                onClick = onExportPdfReport,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("analytics_export_pdf_button")
            ) {
                Icon(Icons.Rounded.PictureAsPdf, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text(strings.exportPdfReport, fontWeight = FontWeight.Bold)
            }
        }
    }
}

@Composable
private fun AnalyticsKpiTile(
    label: String,
    value: String,
    color: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = color.copy(alpha = 0.12f),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = value,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                fontFamily = JakartaSansFamily,
                color = color,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun ChartLegendDot(color: Color, label: String) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Box(
            modifier = Modifier
                .size(8.dp)
                .clip(CircleShape)
                .background(color)
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

private fun buildMonthlyBuckets(activities: List<ActivityRecord>): List<MonthlyChartBucket> {
    val monthFmt = SimpleDateFormat("MMM", Locale.ENGLISH)
    val keyFmt = SimpleDateFormat("yyyy-MM", Locale.ENGLISH)

    val cal = Calendar.getInstance()
    val months = mutableListOf<Pair<String, String>>()
    cal.add(Calendar.MONTH, -5)
    repeat(6) {
        val date = cal.time
        months.add(keyFmt.format(date) to monthFmt.format(date))
        cal.add(Calendar.MONTH, 1)
    }

    val grouped = activities.groupBy { keyFmt.format(Date(it.eventDateMillis)) }
    return months.map { (key, label) ->
        val list = grouped[key].orEmpty()
        MonthlyChartBucket(
            label = label,
            totalIn = list.filter { it.parsedDirection == ActivityDirection.IN }.sumOf { it.totalAmount },
            totalOut = list.filter { it.parsedDirection == ActivityDirection.OUT }.sumOf { it.totalAmount }
        )
    }
}

private fun buildCategorySlices(
    activities: List<ActivityRecord>,
    catalog: DropdownCatalog,
    isDark: Boolean
): List<CategorySlice> {
    val grouped = activities.groupBy { it.eventType.trim().ifBlank { "Other" } }
        .map { (type, list) ->
            val sum = list.sumOf { it.totalAmount }.coerceAtLeast(list.size.toLong())
            val (rawColor, _) = catalog.resolveCategoryVisual(type)
            CategorySlice(
                name = type,
                amount = sum,
                count = list.size,
                color = adaptiveCategoryColor(rawColor, isDark)
            )
        }
        .sortedByDescending { it.amount }

    if (grouped.size <= 5) return grouped
    val top = grouped.take(4)
    val rest = grouped.drop(4)
    return top + CategorySlice(
        name = "Other",
        amount = rest.sumOf { it.amount },
        count = rest.sumOf { it.count },
        color = Color(0xFF78909C)
    )
}
