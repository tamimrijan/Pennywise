package com.tamimrijan.pennywise.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.dp
import com.tamimrijan.pennywise.domain.CategoryBreakdown
import com.tamimrijan.pennywise.domain.DailySpendPoint
import com.tamimrijan.pennywise.domain.MoneyFormat
import com.tamimrijan.pennywise.domain.MonthComparison
import com.tamimrijan.pennywise.domain.PeriodBarPoint
import com.tamimrijan.pennywise.ui.theme.LocalStatusColors
import kotlin.math.max

@Composable
fun IncomeExpenseBarChart(
    points: List<PeriodBarPoint>,
    currencySymbol: String,
    modifier: Modifier = Modifier
) {
    val status = LocalStatusColors.current
    var selectedIdx by remember(points) {
        mutableIntStateOf(
            points.indexOfLast { it.incomeMinor > 0L || it.expenseMinor > 0L }.coerceAtLeast(0)
        )
    }
    val maxVal = remember(points) {
        max(1L, points.maxOfOrNull { max(it.incomeMinor, it.expenseMinor) } ?: 1L)
    }

    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surfaceContainer
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Income vs Expense",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    LegendDot("Income", status.positive)
                    LegendDot("Expense", status.negative)
                }
            }

            if (points.isNotEmpty() && selectedIdx in points.indices) {
                val sel = points[selectedIdx]
                Spacer(Modifier.height(8.dp))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = sel.label,
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "In ${MoneyFormat.formatCompact(sel.incomeMinor, currencySymbol)}  •  Out ${MoneyFormat.formatCompact(sel.expenseMinor, currencySymbol)}",
                        style = MaterialTheme.typography.labelMedium.copy(fontFeatureSettings = "tnum"),
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Spacer(Modifier.height(16.dp))

            val gridColor = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(148.dp),
                horizontalArrangement = Arrangement.spacedBy(4.dp),
                verticalAlignment = Alignment.Bottom
            ) {
                points.forEachIndexed { idx, pt ->
                    val isSelected = idx == selectedIdx
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(10.dp))
                            .background(
                                if (isSelected) MaterialTheme.colorScheme.surfaceContainerHigh
                                else Color.Transparent
                            )
                            .clickable { selectedIdx = idx }
                            .padding(vertical = 6.dp, horizontal = 2.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Canvas(
                            modifier = Modifier
                                .fillMaxWidth()
                                .weight(1f)
                        ) {
                            val h = size.height
                            val w = size.width
                            val barW = (w * 0.34f).coerceIn(4.dp.toPx(), 16.dp.toPx())
                            val gap = 2.dp.toPx()
                            val startX = (w - (barW * 2 + gap)) / 2f

                            drawLine(
                                color = gridColor,
                                start = Offset(0f, h),
                                end = Offset(w, h),
                                strokeWidth = 1.dp.toPx()
                            )

                            val incH = ((pt.incomeMinor.toFloat() / maxVal.toFloat()) * (h - 4.dp.toPx()))
                                .coerceAtLeast(if (pt.incomeMinor > 0L) 4.dp.toPx() else 0f)
                            val expH = ((pt.expenseMinor.toFloat() / maxVal.toFloat()) * (h - 4.dp.toPx()))
                                .coerceAtLeast(if (pt.expenseMinor > 0L) 4.dp.toPx() else 0f)

                            if (incH > 0f) {
                                drawRoundRect(
                                    color = status.positive,
                                    topLeft = Offset(startX, h - incH),
                                    size = Size(barW, incH),
                                    cornerRadius = CornerRadius(barW / 2f, barW / 2f)
                                )
                            }
                            if (expH > 0f) {
                                drawRoundRect(
                                    color = status.negative,
                                    topLeft = Offset(startX + barW + gap, h - expH),
                                    size = Size(barW, expH),
                                    cornerRadius = CornerRadius(barW / 2f, barW / 2f)
                                )
                            }
                        }
                        Spacer(Modifier.height(6.dp))
                        Text(
                            text = pt.label,
                            style = MaterialTheme.typography.labelSmall,
                            color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun CategoryDonutChart(
    breakdown: List<CategoryBreakdown>,
    totalExpenseMinor: Long,
    currencySymbol: String,
    modifier: Modifier = Modifier
) {
    val palette = LocalStatusColors.current.chartPalette
    val trackColor = MaterialTheme.colorScheme.surfaceContainerHighest

    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surfaceContainer
    ) {
        Row(
            modifier = Modifier.padding(18.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier.size(132.dp),
                contentAlignment = Alignment.Center
            ) {
                Canvas(modifier = Modifier.size(132.dp)) {
                    val stroke = 18.dp.toPx()
                    val inset = stroke / 2f
                    val arcSize = Size(size.width - stroke, size.height - stroke)
                    if (breakdown.isEmpty() || totalExpenseMinor <= 0L) {
                        drawArc(
                            color = trackColor,
                            startAngle = 0f,
                            sweepAngle = 360f,
                            useCenter = false,
                            topLeft = Offset(inset, inset),
                            size = arcSize,
                            style = Stroke(width = stroke)
                        )
                    } else {
                        var startAngle = -90f
                        breakdown.forEachIndexed { idx, item ->
                            val sweep = (item.sharePercent / 100f) * 360f
                            val gap = if (breakdown.size > 1) 2.5f else 0f
                            drawArc(
                                color = palette[idx % palette.size],
                                startAngle = startAngle + gap / 2f,
                                sweepAngle = (sweep - gap).coerceAtLeast(1f),
                                useCenter = false,
                                topLeft = Offset(inset, inset),
                                size = arcSize,
                                style = Stroke(width = stroke, cap = StrokeCap.Round)
                            )
                            startAngle += sweep
                        }
                    }
                }
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = "Spent",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = MoneyFormat.formatCompact(totalExpenseMinor, currencySymbol),
                        style = MaterialTheme.typography.titleMedium.copy(fontFeatureSettings = "tnum"),
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
            }

            Spacer(Modifier.width(18.dp))

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                if (breakdown.isEmpty()) {
                    Text(
                        text = "No expenses in this period.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                } else {
                    breakdown.take(5).forEachIndexed { idx, item ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(10.dp)
                                    .clip(CircleShape)
                                    .background(palette[idx % palette.size])
                            )
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = item.label,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.weight(1f),
                                maxLines = 1
                            )
                            Text(
                                text = "${item.sharePercent.toInt()}%",
                                style = MaterialTheme.typography.labelMedium.copy(fontFeatureSettings = "tnum"),
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun DailySpendingTrendChart(
    points: List<DailySpendPoint>,
    averageDailyMinor: Long,
    currencySymbol: String,
    modifier: Modifier = Modifier
) {
    if (points.isEmpty()) return
    val status = LocalStatusColors.current
    val maxSpend = remember(points) {
        max(1L, points.maxOfOrNull { it.expenseMinor } ?: 1L)
    }
    var selectedDay by remember(points) {
        mutableIntStateOf(
            points.maxByOrNull { it.expenseMinor }?.dayOfMonth ?: 1
        )
    }
    val selectedPoint = points.firstOrNull { it.dayOfMonth == selectedDay } ?: points.first()

    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surfaceContainer
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Daily spending trend",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = "Avg ${MoneyFormat.formatCompact(averageDailyMinor, currencySymbol)}/day",
                    style = MaterialTheme.typography.labelMedium.copy(fontFeatureSettings = "tnum"),
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            Spacer(Modifier.height(8.dp))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Day ${selectedPoint.dayOfMonth}",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = "Spent ${MoneyFormat.format(selectedPoint.expenseMinor, currencySymbol)}",
                    style = MaterialTheme.typography.labelMedium.copy(fontFeatureSettings = "tnum"),
                    color = if (selectedPoint.expenseMinor > 0L) status.negative else MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            Spacer(Modifier.height(14.dp))

            val lineColor = status.negative
            val fillColor = status.negative.copy(alpha = 0.14f)
            val gridColor = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f)
            val avgColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.55f)

            Canvas(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(128.dp)
            ) {
                val w = size.width
                val h = size.height
                val topPad = 8.dp.toPx()
                val usableH = (h - topPad - 4.dp.toPx()).coerceAtLeast(1f)
                val stepX = if (points.size > 1) w / (points.size - 1).toFloat() else w

                // Baseline
                drawLine(
                    color = gridColor,
                    start = Offset(0f, h),
                    end = Offset(w, h),
                    strokeWidth = 1.dp.toPx()
                )

                // Average reference line
                if (averageDailyMinor > 0L) {
                    val avgY = h - ((averageDailyMinor.toFloat() / maxSpend.toFloat()).coerceIn(0f, 1f) * usableH)
                    drawLine(
                        color = avgColor,
                        start = Offset(0f, avgY),
                        end = Offset(w, avgY),
                        strokeWidth = 1.dp.toPx()
                    )
                }

                val linePath = Path()
                val fillPath = Path()
                points.forEachIndexed { idx, pt ->
                    val x = idx * stepX
                    val y = h - ((pt.expenseMinor.toFloat() / maxSpend.toFloat()) * usableH)
                    if (idx == 0) {
                        linePath.moveTo(x, y)
                        fillPath.moveTo(x, h)
                        fillPath.lineTo(x, y)
                    } else {
                        linePath.lineTo(x, y)
                        fillPath.lineTo(x, y)
                    }
                    if (idx == points.lastIndex) {
                        fillPath.lineTo(x, h)
                        fillPath.close()
                    }
                }

                drawPath(path = fillPath, color = fillColor)
                drawPath(
                    path = linePath,
                    color = lineColor,
                    style = Stroke(width = 2.5.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
                )

                // Highlight selected day
                val selIdx = points.indexOfFirst { it.dayOfMonth == selectedDay }.coerceAtLeast(0)
                val selX = selIdx * stepX
                val selY = h - ((points[selIdx].expenseMinor.toFloat() / maxSpend.toFloat()) * usableH)
                drawCircle(color = lineColor, radius = 4.5.dp.toPx(), center = Offset(selX, selY))
            }

            Spacer(Modifier.height(10.dp))
            // Interactive day selector strip (key days + peak days)
            val selectableDays = remember(points) {
                val peak = points.filter { it.expenseMinor > 0L }.sortedByDescending { it.expenseMinor }.take(4).map { it.dayOfMonth }
                (listOf(1, 10, 20, points.last().dayOfMonth) + peak).distinct().sorted().take(6)
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                selectableDays.forEach { d ->
                    val active = d == selectedDay
                    Surface(
                        modifier = Modifier.weight(1f),
                        shape = CircleShape,
                        color = if (active) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceContainerHigh,
                        onClick = { selectedDay = d }
                    ) {
                        Box(
                            modifier = Modifier.padding(vertical = 5.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "D$d",
                                style = MaterialTheme.typography.labelSmall,
                                color = if (active) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun MonthComparisonCard(
    comparison: MonthComparison,
    currencySymbol: String,
    modifier: Modifier = Modifier
) {
    val status = LocalStatusColors.current
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surfaceContainer
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "vs ${comparison.previousLabel}",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
                comparison.expenseDeltaPercent?.let { pct ->
                    val up = pct > 0
                    Pill(
                        text = "${if (up) "+" else ""}$pct% spend",
                        containerColor = if (up) status.negativeContainer else status.positiveContainer,
                        contentColor = if (up) status.onNegativeContainer else status.onPositiveContainer
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Surface(
                    modifier = Modifier.weight(1f),
                    shape = MaterialTheme.shapes.medium,
                    color = MaterialTheme.colorScheme.surfaceContainerHigh
                ) {
                    Column(modifier = Modifier.padding(12.dp)) {
                        Text("Expense change", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = MoneyFormat.format(comparison.expenseDeltaMinor, currencySymbol, showSign = true),
                            style = MaterialTheme.typography.titleMedium.copy(fontFeatureSettings = "tnum"),
                            color = if (comparison.expenseDeltaMinor > 0L) status.negative else status.positive
                        )
                    }
                }
                Surface(
                    modifier = Modifier.weight(1f),
                    shape = MaterialTheme.shapes.medium,
                    color = MaterialTheme.colorScheme.surfaceContainerHigh
                ) {
                    Column(modifier = Modifier.padding(12.dp)) {
                        Text("Income change", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = MoneyFormat.format(comparison.incomeDeltaMinor, currencySymbol, showSign = true),
                            style = MaterialTheme.typography.titleMedium.copy(fontFeatureSettings = "tnum"),
                            color = if (comparison.incomeDeltaMinor >= 0L) status.positive else status.negative
                        )
                    }
                }
            }

            if (comparison.sixMonthHistory.any { it.incomeMinor > 0L || it.expenseMinor > 0L }) {
                Text(
                    text = "6-month trend",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                IncomeExpenseBarChart(
                    points = comparison.sixMonthHistory,
                    currencySymbol = currencySymbol
                )
            }
        }
    }
}

@Composable
private fun LegendDot(label: String, color: Color) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(
            modifier = Modifier
                .size(8.dp)
                .clip(CircleShape)
                .background(color)
        )
        Spacer(Modifier.width(5.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}
