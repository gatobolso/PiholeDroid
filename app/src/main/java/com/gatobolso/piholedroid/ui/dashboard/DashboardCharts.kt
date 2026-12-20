package com.gatobolso.piholedroid.ui.dashboard

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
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
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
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
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalLocale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.gatobolso.piholedroid.domain.model.HistoryBucket
import com.gatobolso.piholedroid.domain.model.StatBreakdownItem
import com.gatobolso.piholedroid.ui.theme.PiHoleAmber
import com.gatobolso.piholedroid.ui.theme.PiHoleGreen
import com.gatobolso.piholedroid.ui.theme.PiHoleRed
import java.text.NumberFormat
import java.text.SimpleDateFormat
import java.util.Date
import kotlin.math.max

@Composable
fun QueryHistoryChart(
    history: List<HistoryBucket>,
    modifier: Modifier = Modifier
) {
    val locale = LocalLocale.current.platformLocale
    val nf = remember(locale) { NumberFormat.getIntegerInstance(locale) }
    val timeFormatter = remember(locale) { SimpleDateFormat("HH:mm", locale) }

    val colorCached = PiHoleGreen
    val colorForwarded = Color(0xFF1E88E5)
    val colorBlocked = PiHoleRed
    val colorOther = MaterialTheme.colorScheme.outlineVariant
    val gridColor = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f)
    val highlightColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.16f)

    var selectedIndex by remember(history) { mutableStateOf<Int?>(null) }

    if (history.isEmpty()) {
        Text(
            text = "Sin datos históricos disponibles todavía",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = modifier.padding(vertical = 12.dp)
        )
        return
    }

    val maxTotal = remember(history) {
        max(1L, history.maxOfOrNull { it.total } ?: 1L)
    }

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        selectedIndex?.let { idx ->
            history.getOrNull(idx)?.let { bucket ->
                Surface(
                    color = MaterialTheme.colorScheme.surfaceContainerHigh,
                    shape = MaterialTheme.shapes.small,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 10.dp, vertical = 8.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = timeFormatter.format(Date(bucket.timestampEpochSec * 1000L)),
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.SemiBold
                        )
                        Text(
                            text = "Total: ${nf.format(bucket.total)} · Bloq: ${nf.format(bucket.blocked)} · Caché: ${nf.format(bucket.cached)} · Env: ${nf.format(bucket.forwarded)}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }

        Box(modifier = Modifier.fillMaxWidth()) {
            Canvas(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(170.dp)
                    .pointerInput(history) {
                        detectTapGestures { offset ->
                            if (history.isNotEmpty() && size.width > 0) {
                                val slotWidth = size.width.toFloat() / history.size.toFloat()
                                val tapped = (offset.x / slotWidth).toInt()
                                    .coerceIn(0, history.lastIndex)
                                selectedIndex = if (selectedIndex == tapped) null else tapped
                            }
                        }
                    }
            ) {
                val width = size.width
                val height = size.height
                val barCount = history.size
                val slotWidth = width / barCount.toFloat()
                val barWidth = max(2f, slotWidth * 0.72f)
                val xOffset = (slotWidth - barWidth) / 2f

                // Horizontal reference grid lines
                listOf(0.25f, 0.5f, 0.75f, 1f).forEach { fraction ->
                    val y = height - (height * fraction)
                    drawLine(
                        color = gridColor,
                        start = Offset(0f, y),
                        end = Offset(width, y),
                        strokeWidth = 1f
                    )
                }

                history.forEachIndexed { index, bucket ->
                    val x = index * slotWidth + xOffset
                    if (selectedIndex == index) {
                        drawRect(
                            color = highlightColor,
                            topLeft = Offset(index * slotWidth, 0f),
                            size = Size(slotWidth, height)
                        )
                    }

                    if (bucket.total > 0L) {
                        val totalHeight = (bucket.total.toFloat() / maxTotal.toFloat()) * height
                        var currentBottom = height

                        val segments = listOf(
                            bucket.cached to colorCached,
                            bucket.forwarded to colorForwarded,
                            bucket.blocked to colorBlocked
                        )
                        val accounted = bucket.cached + bucket.forwarded + bucket.blocked
                        val remaining = (bucket.total - accounted).coerceAtLeast(0L)

                        segments.forEach { (count, segColor) ->
                            if (count > 0L) {
                                val segHeight = (count.toFloat() / bucket.total.toFloat()) * totalHeight
                                drawRoundRect(
                                    color = segColor,
                                    topLeft = Offset(x, currentBottom - segHeight),
                                    size = Size(barWidth, segHeight),
                                    cornerRadius = CornerRadius(2f, 2f)
                                )
                                currentBottom -= segHeight
                            }
                        }
                        if (remaining > 0L) {
                            val segHeight = (remaining.toFloat() / bucket.total.toFloat()) * totalHeight
                            drawRect(
                                color = colorOther,
                                topLeft = Offset(x, currentBottom - segHeight),
                                size = Size(barWidth, segHeight)
                            )
                        }
                    }
                }
            }
        }

        // Time axis labels
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            val firstLabel = timeFormatter.format(Date(history.first().timestampEpochSec * 1000L))
            val midLabel = timeFormatter.format(
                Date(history[history.size / 2].timestampEpochSec * 1000L)
            )
            val lastLabel = timeFormatter.format(Date(history.last().timestampEpochSec * 1000L))

            Text(firstLabel, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text(midLabel, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text(lastLabel, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }

        // Legend
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            LegendDot(color = colorBlocked, label = "Bloqueadas")
            LegendDot(color = colorCached, label = "Cacheadas")
            LegendDot(color = colorForwarded, label = "Reenviadas")
            Spacer(modifier = Modifier.weight(1f))
            Text(
                text = "Máx ${nf.format(maxTotal)}/10m",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun LegendDot(color: Color, label: String) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(5.dp)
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

@Composable
fun BreakdownList(
    items: List<StatBreakdownItem>,
    modifier: Modifier = Modifier,
    maxVisible: Int = 8
) {
    val locale = LocalLocale.current.platformLocale
    val nf = remember(locale) { NumberFormat.getIntegerInstance(locale) }

    val palette = listOf(
        Color(0xFF1E88E5),
        PiHoleGreen,
        PiHoleAmber,
        PiHoleRed,
        Color(0xFF8E24AA),
        Color(0xFF00897B),
        Color(0xFF546E7A),
        Color(0xFFD81B60)
    )

    if (items.isEmpty()) {
        Text(
            text = "Sin datos disponibles",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = modifier.padding(vertical = 8.dp)
        )
        return
    }

    val visibleItems = items.take(maxVisible)

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        // Stacked proportion bar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(10.dp)
                .clip(RoundedCornerShape(5.dp))
                .background(MaterialTheme.colorScheme.surfaceContainerHighest)
        ) {
            visibleItems.forEachIndexed { index, item ->
                val weight = item.percentage.toFloat().coerceAtLeast(0.5f)
                Box(
                    modifier = Modifier
                        .weight(weight)
                        .height(10.dp)
                        .background(palette[index % palette.size])
                )
            }
        }

        visibleItems.forEachIndexed { index, item ->
            val barColor = palette[index % palette.size]
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(8.dp)
                                .clip(CircleShape)
                                .background(barColor)
                        )
                        Text(
                            text = item.label,
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = FontWeight.Medium
                        )
                    }
                    Text(
                        text = "${nf.format(item.count)} (${
                            String.format(locale, "%.1f", item.percentage)
                        }%)",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                LinearProgressIndicator(
                    progress = { (item.percentage / 100.0).toFloat().coerceIn(0f, 1f) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(4.dp)
                        .clip(RoundedCornerShape(2.dp)),
                    color = barColor,
                    trackColor = MaterialTheme.colorScheme.surfaceContainerHighest
                )
            }
        }
    }
}
