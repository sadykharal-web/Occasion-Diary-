package com.example.ui.screens

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.BarChart
import androidx.compose.material.icons.rounded.Close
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
import com.example.data.DueAccountSummary
import com.example.data.DueTransaction
import com.example.data.DueTransactionType
import com.example.data.DuesOverallSummary
import com.example.ui.components.formatNeondraAmount
import com.example.ui.theme.AppLanguage
import com.example.ui.theme.InBadgeFgDark
import com.example.ui.theme.InBadgeFgLight
import com.example.ui.theme.JakartaSansFamily
import com.example.ui.theme.LocalAppDarkTheme
import com.example.ui.theme.LocalAppLanguage
import com.example.ui.theme.OutBadgeFgDark
import com.example.ui.theme.OutBadgeFgLight
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import kotlin.math.abs

private data class DuesMonthlyBucket(
    val label: String,
    val totalGave: Long,
    val totalGot: Long
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DuesAnalyticsBottomSheet(
    overallSummary: DuesOverallSummary,
    accountSummaries: List<DueAccountSummary>,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
        containerColor = MaterialTheme.colorScheme.surface
    ) {
        DuesAnalyticsSheetContent(
            overallSummary = overallSummary,
            accountSummaries = accountSummaries,
            onDismiss = onDismiss
        )
    }
}

@Composable
private fun DuesAnalyticsSheetContent(
    overallSummary: DuesOverallSummary,
    accountSummaries: List<DueAccountSummary>,
    onDismiss: () -> Unit
) {
    val isDark = LocalAppDarkTheme.current
    val lang = LocalAppLanguage.current
    val getColor = if (isDark) InBadgeFgDark else InBadgeFgLight
    val giveColor = if (isDark) OutBadgeFgDark else OutBadgeFgLight

    val allTransactions = remember(accountSummaries) {
        accountSummaries.flatMap { it.transactions }
    }
    val monthlyBuckets = remember(allTransactions) {
        buildDuesMonthlyBuckets(allTransactions)
    }
    val topAccounts = remember(accountSummaries) {
        accountSummaries
            .filter { it.netBalance != 0L }
            .sortedByDescending { abs(it.netBalance) }
            .take(5)
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp)
            .padding(bottom = 28.dp)
            .testTag("dues_analytics_sheet_content"),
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
                        text = if (lang == AppLanguage.URDU) "ڈیوز کھاتہ چارٹس" else "Dues Khata Analytics",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = if (lang == AppLanguage.URDU) {
                            "${overallSummary.accountsCount} کھاتے • ${overallSummary.transactionsCount} اینٹریاں"
                        } else {
                            "${overallSummary.accountsCount} Accounts • ${overallSummary.transactionsCount} Entries"
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            IconButton(onClick = onDismiss) {
                Icon(Icons.Rounded.Close, contentDescription = if (lang == AppLanguage.URDU) "بند کریں" else "Close analytics")
            }
        }

        if (allTransactions.isEmpty()) {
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
                        text = if (lang == AppLanguage.URDU) {
                            "چارٹس دیکھنے کے لیے کم از کم ایک لین دین درج کریں"
                        } else {
                            "Add at least one Dues entry to view charts"
                        },
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        } else {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                DuesKpiTile(
                    label = if (lang == AppLanguage.URDU) "لینا ہے" else "You'll Get",
                    value = formatNeondraAmount(overallSummary.totalToGet),
                    color = getColor,
                    modifier = Modifier.weight(1f)
                )
                DuesKpiTile(
                    label = if (lang == AppLanguage.URDU) "دینا ہے" else "You'll Give",
                    value = formatNeondraAmount(overallSummary.totalToGive),
                    color = giveColor,
                    modifier = Modifier.weight(1f)
                )
                DuesKpiTile(
                    label = if (lang == AppLanguage.URDU) "خالص" else "Net",
                    value = buildString {
                        if (overallSummary.netBalance > 0L) append("+")
                        else if (overallSummary.netBalance < 0L) append("-")
                        append(formatNeondraAmount(abs(overallSummary.netBalance)))
                    },
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.weight(1f)
                )
            }

            // Receivable vs Payable Donut Chart
            val totalPending = (overallSummary.totalToGet + overallSummary.totalToGive).coerceAtLeast(1L)
            val getCount = accountSummaries.count { it.netBalance > 0L }
            val giveCount = accountSummaries.count { it.netBalance < 0L }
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
                        text = if (lang == AppLanguage.URDU) "لینے اور دینے کا تناسب" else "Receivable vs Payable Split",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        Box(
                            modifier = Modifier.size(120.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Canvas(modifier = Modifier.fillMaxSize()) {
                                val strokePx = 18.dp.toPx()
                                val getSweep = (overallSummary.totalToGet.toFloat() / totalPending.toFloat()) * 360f
                                val giveSweep = (overallSummary.totalToGive.toFloat() / totalPending.toFloat()) * 360f
                                val inset = strokePx / 2f
                                val arcSize = Size(size.width - strokePx, size.height - strokePx)
                                if (overallSummary.totalToGet + overallSummary.totalToGive == 0L) {
                                    drawArc(
                                        color = Color.Gray.copy(alpha = 0.35f),
                                        startAngle = 0f,
                                        sweepAngle = 360f,
                                        useCenter = false,
                                        topLeft = Offset(inset, inset),
                                        size = arcSize,
                                        style = Stroke(width = strokePx, cap = StrokeCap.Butt)
                                    )
                                } else {
                                    var angle = -90f
                                    if (getSweep > 0f) {
                                        drawArc(
                                            color = getColor,
                                            startAngle = angle,
                                            sweepAngle = getSweep,
                                            useCenter = false,
                                            topLeft = Offset(inset, inset),
                                            size = arcSize,
                                            style = Stroke(width = strokePx, cap = StrokeCap.Butt)
                                        )
                                        angle += getSweep
                                    }
                                    if (giveSweep > 0f) {
                                        drawArc(
                                            color = giveColor,
                                            startAngle = angle,
                                            sweepAngle = giveSweep,
                                            useCenter = false,
                                            topLeft = Offset(inset, inset),
                                            size = arcSize,
                                            style = Stroke(width = strokePx, cap = StrokeCap.Butt)
                                        )
                                    }
                                }
                            }
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Text(
                                    text = "${overallSummary.settledCount}/${overallSummary.accountsCount}",
                                    fontFamily = JakartaSansFamily,
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = if (lang == AppLanguage.URDU) "برابر" else "Settled",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }

                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            val getPct = if (overallSummary.totalToGet + overallSummary.totalToGive > 0L) {
                                ((overallSummary.totalToGet * 100L) / totalPending).toInt()
                            } else 0
                            val givePct = if (overallSummary.totalToGet + overallSummary.totalToGive > 0L) {
                                (100 - getPct).coerceAtLeast(0)
                            } else 0
                            DuesLegendRow(
                                color = getColor,
                                label = if (lang == AppLanguage.URDU) "لینا ہے ($getCount کھاتے)" else "To Get ($getCount acc)",
                                amount = "${formatNeondraAmount(overallSummary.totalToGet)} ($getPct%)"
                            )
                            DuesLegendRow(
                                color = giveColor,
                                label = if (lang == AppLanguage.URDU) "دینا ہے ($giveCount کھاتے)" else "To Give ($giveCount acc)",
                                amount = "${formatNeondraAmount(overallSummary.totalToGive)} ($givePct%)"
                            )
                        }
                    }
                }
            }

            // Monthly Gave vs Got Bar Chart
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
                            text = if (lang == AppLanguage.URDU) "ماہانہ لین دین (دیا بمقابلہ لیا)" else "Monthly Gave vs Got",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            DuesLegendDot(color = getColor, label = if (lang == AppLanguage.URDU) "دیا" else "Gave")
                            DuesLegendDot(color = giveColor, label = if (lang == AppLanguage.URDU) "لیا" else "Got")
                        }
                    }

                    val gridColor = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f)
                    val maxVal = (monthlyBuckets.maxOfOrNull { maxOf(it.totalGave, it.totalGot) } ?: 1L).coerceAtLeast(1L)

                    Canvas(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(155.dp)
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
                            val gaveHeight = ((bucket.totalGave.toFloat() / maxVal.toFloat()) * (size.height - 6.dp.toPx()))
                                .coerceAtLeast(if (bucket.totalGave > 0L) 4.dp.toPx() else 0f)
                            val gotHeight = ((bucket.totalGot.toFloat() / maxVal.toFloat()) * (size.height - 6.dp.toPx()))
                                .coerceAtLeast(if (bucket.totalGot > 0L) 4.dp.toPx() else 0f)

                            if (gaveHeight > 0f) {
                                drawRoundRect(
                                    color = getColor,
                                    topLeft = Offset(centerX - barWidth - gap / 2f, size.height - gaveHeight),
                                    size = Size(barWidth, gaveHeight),
                                    cornerRadius = CornerRadius(6.dp.toPx(), 6.dp.toPx())
                                )
                            }
                            if (gotHeight > 0f) {
                                drawRoundRect(
                                    color = giveColor,
                                    topLeft = Offset(centerX + gap / 2f, size.height - gotHeight),
                                    size = Size(barWidth, gotHeight),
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

            // Top Pending Accounts
            if (topAccounts.isNotEmpty()) {
                val maxAbs = topAccounts.maxOf { abs(it.netBalance) }.coerceAtLeast(1L)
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
                            text = if (lang == AppLanguage.URDU) "سب سے زیادہ بقایا کھاتے" else "Top Pending Accounts",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold
                        )
                        topAccounts.forEach { accSummary ->
                            val isToGet = accSummary.netBalance > 0L
                            val barColor = if (isToGet) getColor else giveColor
                            val ratio = (abs(accSummary.netBalance).toFloat() / maxAbs.toFloat()).coerceIn(0.05f, 1f)
                            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = accSummary.account.name,
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontWeight = FontWeight.SemiBold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f)
                                    )
                                    Text(
                                        text = "${if (isToGet) "+" else "-"}${formatNeondraAmount(abs(accSummary.netBalance))}",
                                        fontFamily = JakartaSansFamily,
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = barColor
                                    )
                                }
                                LinearProgressIndicator(
                                    progress = { ratio },
                                    color = barColor,
                                    trackColor = MaterialTheme.colorScheme.surface,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(7.dp)
                                        .clip(RoundedCornerShape(4.dp))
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
private fun DuesKpiTile(
    label: String,
    value: String,
    color: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = color.copy(alpha = 0.12f),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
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
                fontFamily = JakartaSansFamily,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.ExtraBold,
                color = color,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun DuesLegendRow(
    color: Color,
    label: String,
    amount: String
) {
    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(10.dp)
                    .clip(CircleShape)
                    .background(color)
            )
            Text(
                text = label,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        Text(
            text = amount,
            fontFamily = JakartaSansFamily,
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.Bold,
            color = color
        )
    }
}

@Composable
private fun DuesLegendDot(color: Color, label: String) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(5.dp)
    ) {
        Box(
            modifier = Modifier
                .size(10.dp)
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

private fun buildDuesMonthlyBuckets(transactions: List<DueTransaction>): List<DuesMonthlyBucket> {
    val monthKeyFmt = SimpleDateFormat("yyyy-MM", Locale.ENGLISH)
    val monthLabelFmt = SimpleDateFormat("MMM", Locale.ENGLISH)

    val cal = Calendar.getInstance()
    cal.set(Calendar.DAY_OF_MONTH, 1)
    cal.set(Calendar.HOUR_OF_DAY, 0)
    cal.set(Calendar.MINUTE, 0)
    cal.set(Calendar.SECOND, 0)
    cal.set(Calendar.MILLISECOND, 0)

    val monthKeys = mutableListOf<Pair<String, String>>()
    val tempCal = cal.clone() as Calendar
    tempCal.add(Calendar.MONTH, -5)
    repeat(6) {
        val d = tempCal.time
        monthKeys.add(monthKeyFmt.format(d) to monthLabelFmt.format(d))
        tempCal.add(Calendar.MONTH, 1)
    }

    val grouped = transactions.groupBy { monthKeyFmt.format(Date(it.dateMillis)) }
    return monthKeys.map { (key, label) ->
        val items = grouped[key].orEmpty()
        DuesMonthlyBucket(
            label = label,
            totalGave = items.filter { it.type == DueTransactionType.YOU_GAVE }.sumOf { it.amount },
            totalGot = items.filter { it.type == DueTransactionType.YOU_GOT }.sumOf { it.amount }
        )
    }
}
