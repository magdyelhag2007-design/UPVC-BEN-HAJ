package com.example.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.core.MoneyFormat
import com.example.core.TimeBucketStat
import com.example.ui.theme.BorderLight
import com.example.ui.theme.EmeraldPrimary
import com.example.ui.theme.GoldAccent
import com.example.ui.theme.InkSecondary
import com.example.ui.theme.LossRed
import kotlin.math.abs

@Composable
fun SalesProfitBarChart(
    buckets: List<TimeBucketStat>,
    modifier: Modifier = Modifier
) {
    if (buckets.isEmpty()) {
        Box(
            modifier = modifier
                .fillMaxWidth()
                .height(170.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = "لا توجد بيانات مبيعات أو أرباح في هذه الفترة لعرض الرسم البياني",
                style = MaterialTheme.typography.bodyMedium,
                color = InkSecondary,
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(horizontal = 16.dp)
            )
        }
        return
    }

    val displayBuckets = buckets.takeLast(7)
    val maxMagnitude = displayBuckets
        .flatMap { listOf(it.sales, abs(it.netProfit)) }
        .maxOrNull()
        ?.coerceAtLeast(1.0) ?: 1.0

    Column(modifier = modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            ChartLegendItem(color = EmeraldPrimary, label = "المبيعات")
            ChartLegendItem(color = GoldAccent, label = "صافي الربح")
            ChartLegendItem(color = LossRed, label = "خسارة")
        }
        Spacer(modifier = Modifier.height(14.dp))
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(165.dp)
        ) {
            val chartTop = 10f
            val chartBottom = size.height - 10f
            val usableHeight = (chartBottom - chartTop).coerceAtLeast(10f)

            val dash = PathEffect.dashPathEffect(floatArrayOf(8f, 8f), 0f)
            for (i in 0..3) {
                val y = chartTop + (usableHeight * i / 3f)
                drawLine(
                    color = BorderLight,
                    start = Offset(0f, y),
                    end = Offset(size.width, y),
                    strokeWidth = 1.5f,
                    pathEffect = if (i == 3) null else dash
                )
            }

            val groupWidth = size.width / displayBuckets.size
            val barWidth = (groupWidth * 0.24f).coerceIn(10f, 34f)
            val gap = (barWidth * 0.28f).coerceAtLeast(4f)

            displayBuckets.forEachIndexed { idx, bucket ->
                val centerX = groupWidth * idx + groupWidth / 2f

                val salesH = ((bucket.sales / maxMagnitude).toFloat() * usableHeight).coerceAtLeast(4f)
                val salesTop = chartBottom - salesH
                drawRoundRect(
                    color = EmeraldPrimary,
                    topLeft = Offset(centerX + gap / 2f, salesTop),
                    size = Size(barWidth, salesH),
                    cornerRadius = CornerRadius(8f, 8f)
                )

                val profitColor = if (bucket.netProfit >= 0) GoldAccent else LossRed
                val profitH = ((abs(bucket.netProfit) / maxMagnitude).toFloat() * usableHeight).coerceAtLeast(4f)
                val profitTop = chartBottom - profitH
                drawRoundRect(
                    color = profitColor,
                    topLeft = Offset(centerX - barWidth - gap / 2f, profitTop),
                    size = Size(barWidth, profitH),
                    cornerRadius = CornerRadius(8f, 8f)
                )
            }
        }
        Spacer(modifier = Modifier.height(6.dp))
        Row(modifier = Modifier.fillMaxWidth()) {
            displayBuckets.forEach { bucket ->
                Column(
                    modifier = Modifier.weight(1f),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = bucket.label,
                        style = MaterialTheme.typography.labelSmall,
                        color = InkSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = MoneyFormat.formatNumber(bucket.sales),
                        style = MaterialTheme.typography.labelSmall,
                        color = EmeraldPrimary,
                        maxLines = 1
                    )
                }
            }
        }
    }
}

@Composable
private fun ChartLegendItem(color: Color, label: String) {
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
            style = MaterialTheme.typography.labelMedium,
            color = InkSecondary
        )
    }
}
