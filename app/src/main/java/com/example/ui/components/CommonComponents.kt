package com.example.ui.components

import android.graphics.Bitmap
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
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
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.CloudDone
import androidx.compose.material.icons.rounded.CloudOff
import androidx.compose.material.icons.rounded.CloudSync
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.DateRangePicker
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDateRangePickerState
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.PeriodFilter
import com.example.data.SyncStatus
import com.example.ui.theme.ChartHues
import com.example.ui.theme.RacingAmber
import com.example.ui.theme.RacingBorder
import com.example.ui.theme.RacingCard
import com.example.ui.theme.RacingCard2
import com.example.ui.theme.RacingCyan
import com.example.ui.theme.RacingGreen
import com.example.ui.theme.RacingMuted
import com.example.ui.theme.RacingOrange
import com.example.ui.theme.RacingOrangeDark
import com.example.ui.theme.RacingOrangeLight
import com.example.ui.theme.RacingRed
import com.example.ui.theme.RacingText
import com.example.ui.theme.categoryColor
import com.example.util.decodeDataUrlBitmap
import com.example.util.dstr
import com.example.util.fmtRpShort
import com.example.util.formatNumberInput
import com.example.util.parseRupiah

@Composable
fun LogoBadge(
    logoDataUrl: String,
    size: Dp = 44.dp,
    modifier: Modifier = Modifier
) {
    val bmp: Bitmap? = remember(logoDataUrl) { decodeDataUrlBitmap(logoDataUrl) }
    Box(
        modifier = modifier
            .size(size)
            .clip(RoundedCornerShape(14.dp))
            .background(
                Brush.linearGradient(listOf(RacingOrange, RacingOrangeDark))
            )
            .border(1.dp, RacingOrangeLight.copy(alpha = 0.5f), RoundedCornerShape(14.dp)),
        contentAlignment = Alignment.Center
    ) {
        if (bmp != null) {
            Image(
                bitmap = bmp.asImageBitmap(),
                contentDescription = "Logo Toko",
                modifier = Modifier.fillMaxSize(),
                contentScale = ContentScale.Crop
            )
        } else {
            Icon(
                imageVector = Icons.Rounded.Bolt,
                contentDescription = "Logo Citra Abadi",
                tint = Color.White,
                modifier = Modifier.size(size * 0.58f)
            )
        }
    }
}

@Composable
fun ProductThumbnail(
    name: String,
    cat: String,
    imageDataUrl: String,
    modifier: Modifier = Modifier
) {
    val bmp = remember(imageDataUrl) { decodeDataUrlBitmap(imageDataUrl) }
    val baseColor = remember(cat) { categoryColor(cat) }
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(10.dp))
            .background(
                Brush.linearGradient(
                    listOf(
                        baseColor.copy(alpha = 0.35f),
                        RacingCard2
                    )
                )
            )
            .border(1.dp, baseColor.copy(alpha = 0.25f), RoundedCornerShape(10.dp)),
        contentAlignment = Alignment.Center
    ) {
        if (bmp != null) {
            Image(
                bitmap = bmp.asImageBitmap(),
                contentDescription = name,
                modifier = Modifier.fillMaxSize(),
                contentScale = ContentScale.Crop
            )
        } else {
            val initials = remember(name) {
                name.split(" ").filter { it.isNotBlank() }.take(2).joinToString("") { it.first().uppercase() }
                    .ifBlank { "CA" }
            }
            Text(
                text = initials,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.ExtraBold,
                color = baseColor.copy(alpha = 0.95f),
                maxLines = 1
            )
        }
    }
}

@Composable
fun StatCard(
    label: String,
    value: String,
    accent: Color = RacingOrange,
    sub: String? = null,
    subPositive: Boolean? = null,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        color = RacingCard,
        shape = RoundedCornerShape(14.dp),
        border = BorderStroke(1.dp, RacingBorder)
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Text(
                text = label.uppercase(),
                style = MaterialTheme.typography.labelSmall,
                color = RacingMuted,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = value,
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.ExtraBold,
                color = accent,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            if (!sub.isNullOrBlank()) {
                Spacer(modifier = Modifier.height(4.dp))
                val subColor = when (subPositive) {
                    true -> RacingGreen
                    false -> RacingRed
                    null -> RacingMuted
                }
                Text(
                    text = sub,
                    style = MaterialTheme.typography.labelSmall,
                    color = subColor,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
fun StatusBadge(
    text: String,
    color: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        color = color.copy(alpha = 0.16f),
        shape = RoundedCornerShape(999.dp),
        border = BorderStroke(1.dp, color.copy(alpha = 0.45f))
    ) {
        Text(
            text = text,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
            style = MaterialTheme.typography.labelSmall,
            color = color,
            fontWeight = FontWeight.Bold,
            maxLines = 1
        )
    }
}

@Composable
fun SyncPill(
    status: SyncStatus,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val (label, color, icon) = when (status) {
        SyncStatus.ONLINE_SYNCED -> Triple("Online • Sync", RacingGreen, Icons.Rounded.CloudDone)
        SyncStatus.SYNCING -> Triple("Sinkron...", RacingCyan, Icons.Rounded.CloudSync)
        SyncStatus.PENDING_SYNC -> Triple("Antre Sync", RacingAmber, Icons.Rounded.CloudSync)
        SyncStatus.OFFLINE_LOCAL -> Triple("Offline (Lokal)", RacingMuted, Icons.Rounded.CloudOff)
        SyncStatus.ERROR -> Triple("Error Sync", RacingRed, Icons.Rounded.ErrorOutline)
    }
    Surface(
        onClick = onClick,
        modifier = modifier,
        color = color.copy(alpha = 0.14f),
        shape = RoundedCornerShape(999.dp),
        border = BorderStroke(1.dp, color.copy(alpha = 0.4f))
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            Icon(icon, contentDescription = label, tint = color, modifier = Modifier.size(16.dp))
            Text(label, style = MaterialTheme.typography.labelSmall, color = color, maxLines = 1)
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PeriodTabBar(
    selected: PeriodFilter,
    customFrom: String,
    customTo: String,
    onSelect: (PeriodFilter) -> Unit,
    onCustomRange: (String, String) -> Unit,
    modifier: Modifier = Modifier
) {
    var showPicker by remember { mutableStateOf(false) }

    Row(
        modifier = modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        PeriodFilter.entries.forEach { p ->
            FilterChip(
                selected = selected == p,
                onClick = {
                    if (p == PeriodFilter.CUSTOM) {
                        showPicker = true
                    } else {
                        onSelect(p)
                    }
                },
                label = {
                    val txt = if (p == PeriodFilter.CUSTOM && customFrom.isNotBlank() && customTo.isNotBlank()) {
                        "$customFrom → $customTo"
                    } else p.label
                    Text(txt, maxLines = 1)
                },
                colors = FilterChipDefaults.filterChipColors(
                    selectedContainerColor = RacingOrange.copy(alpha = 0.22f),
                    selectedLabelColor = RacingOrangeLight,
                    containerColor = RacingCard2,
                    labelColor = RacingMuted
                ),
                border = FilterChipDefaults.filterChipBorder(
                    enabled = true,
                    selected = selected == p,
                    borderColor = RacingBorder,
                    selectedBorderColor = RacingOrange
                )
            )
        }
    }

    if (showPicker) {
        val state = rememberDateRangePickerState()
        DatePickerDialog(
            onDismissRequest = { showPicker = false },
            confirmButton = {
                TextButton(
                    onClick = {
                        val s = state.selectedStartDateMillis
                        val e = state.selectedEndDateMillis
                        if (s != null && e != null) {
                            onCustomRange(dstr(s), dstr(e))
                            onSelect(PeriodFilter.CUSTOM)
                        }
                        showPicker = false
                    }
                ) { Text("Terapkan", color = RacingOrange) }
            },
            dismissButton = {
                TextButton(onClick = { showPicker = false }) { Text("Batal", color = RacingMuted) }
            }
        ) {
            DateRangePicker(state = state, modifier = Modifier.weight(1f))
        }
    }
}

@Composable
fun MoneyOutlinedField(
    value: Long,
    onValueChange: (Long) -> Unit,
    label: String,
    modifier: Modifier = Modifier,
    enabled: Boolean = true
) {
    val text = remember(value) { if (value <= 0L) "" else formatNumberInput(value.toString()) }
    OutlinedTextField(
        value = text,
        onValueChange = { raw -> onValueChange(parseRupiah(raw)) },
        label = { Text(label) },
        prefix = { Text("Rp ", color = RacingMuted) },
        singleLine = true,
        enabled = enabled,
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
        colors = racingTextFieldColors(),
        modifier = modifier
    )
}

@Composable
fun racingTextFieldColors() = OutlinedTextFieldDefaults.colors(
    focusedBorderColor = RacingOrange,
    unfocusedBorderColor = RacingBorder,
    focusedTextColor = RacingText,
    unfocusedTextColor = RacingText,
    focusedLabelColor = RacingOrangeLight,
    unfocusedLabelColor = RacingMuted,
    cursorColor = RacingOrange,
    focusedContainerColor = RacingCard2,
    unfocusedContainerColor = RacingCard2
)

@Composable
fun RacingButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    containerColor: Color = RacingOrange,
    contentColor: Color = Color.White,
    icon: (@Composable () -> Unit)? = null
) {
    Button(
        onClick = onClick,
        enabled = enabled,
        shape = RoundedCornerShape(12.dp),
        colors = ButtonDefaults.buttonColors(
            containerColor = containerColor,
            contentColor = contentColor,
            disabledContainerColor = RacingCard2,
            disabledContentColor = RacingMuted
        ),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        modifier = modifier
    ) {
        if (icon != null) {
            icon()
            Spacer(modifier = Modifier.width(6.dp))
        }
        Text(text, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}

@Composable
fun RacingOutlineButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    borderColor: Color = RacingBorder,
    contentColor: Color = RacingText,
    icon: (@Composable () -> Unit)? = null
) {
    OutlinedButton(
        onClick = onClick,
        shape = RoundedCornerShape(12.dp),
        border = BorderStroke(1.dp, borderColor),
        colors = ButtonDefaults.outlinedButtonColors(contentColor = contentColor),
        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
        modifier = modifier
    ) {
        if (icon != null) {
            icon()
            Spacer(modifier = Modifier.width(6.dp))
        }
        Text(text, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}

@Composable
fun EmptyState(
    emoji: String,
    title: String,
    subtitle: String,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(28.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Text(emoji, fontSize = 40.sp)
        Text(title, style = MaterialTheme.typography.titleMedium, color = RacingText, textAlign = TextAlign.Center)
        Text(subtitle, style = MaterialTheme.typography.bodySmall, color = RacingMuted, textAlign = TextAlign.Center)
    }
}

@Composable
fun BarChartCanvas(
    labels: List<String>,
    values: List<Long>,
    modifier: Modifier = Modifier,
    barColor: Color = RacingOrange
) {
    val maxVal = (values.maxOrNull() ?: 1L).coerceAtLeast(1L)
    Column(modifier = modifier) {
        if (values.isEmpty()) {
            EmptyState("📉", "Belum ada data grafik", "Transaksi pada periode ini akan muncul di sini.")
        } else {
            Canvas(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(170.dp)
                    .padding(horizontal = 4.dp, vertical = 8.dp)
            ) {
                val n = values.size.coerceAtLeast(1)
                val gap = 6.dp.toPx()
                val totalGap = gap * (n - 1)
                val barW = ((size.width - totalGap) / n).coerceAtLeast(4.dp.toPx())
                // Baseline
                drawLine(
                    color = RacingBorder,
                    start = Offset(0f, size.height),
                    end = Offset(size.width, size.height),
                    strokeWidth = 1.dp.toPx()
                )
                values.forEachIndexed { idx, v ->
                    val ratio = (v.toFloat() / maxVal.toFloat()).coerceIn(0f, 1f)
                    val h = (ratio * (size.height - 8.dp.toPx())).coerceAtLeast(if (v > 0L) 4.dp.toPx() else 0f)
                    val left = idx * (barW + gap)
                    drawRoundRect(
                        brush = Brush.verticalGradient(listOf(RacingOrangeLight, barColor)),
                        topLeft = Offset(left, size.height - h),
                        size = Size(barW, h),
                        cornerRadius = CornerRadius(6.dp.toPx(), 6.dp.toPx())
                    )
                }
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(labels.firstOrNull().orEmpty(), style = MaterialTheme.typography.labelSmall, color = RacingMuted)
                Text("Puncak: ${fmtRpShort(maxVal)}", style = MaterialTheme.typography.labelSmall, color = RacingCyan)
                Text(labels.lastOrNull().orEmpty(), style = MaterialTheme.typography.labelSmall, color = RacingMuted)
            }
        }
    }
}

@Composable
fun DonutChartCanvas(
    segments: List<Triple<String, Long, Color>>,
    modifier: Modifier = Modifier
) {
    val total = segments.sumOf { it.second }.coerceAtLeast(1L)
    Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Box(modifier = Modifier.size(132.dp), contentAlignment = Alignment.Center) {
            Canvas(modifier = Modifier.fillMaxSize().padding(8.dp)) {
                val strokeW = 20.dp.toPx()
                var startAngle = -90f
                segments.forEach { (_, valAmt, color) ->
                    if (valAmt > 0L) {
                        val sweep = (valAmt.toFloat() / total.toFloat()) * 360f
                        drawArc(
                            color = color,
                            startAngle = startAngle,
                            sweepAngle = sweep.coerceAtLeast(1.5f),
                            useCenter = false,
                            style = Stroke(width = strokeW, cap = StrokeCap.Butt)
                        )
                        startAngle += sweep
                    }
                }
                if (segments.all { it.second <= 0L }) {
                    drawCircle(color = RacingBorder, style = Stroke(width = strokeW))
                }
            }
            Text(
                text = fmtRpShort(segments.sumOf { it.second }),
                style = MaterialTheme.typography.labelMedium,
                color = RacingText,
                fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Center
            )
        }
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            segments.forEach { (label, amount, color) ->
                val pct = ((amount.toDouble() / total.toDouble()) * 100.0).toInt()
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Box(modifier = Modifier.size(10.dp).clip(CircleShape).background(color))
                    Text(label, style = MaterialTheme.typography.bodySmall, color = RacingText, modifier = Modifier.weight(1f))
                    Text("$pct% • ${fmtRpShort(amount)}", style = MaterialTheme.typography.labelSmall, color = RacingMuted)
                }
            }
        }
    }
}

@Composable
fun HorizontalBars(
    items: List<Pair<String, Long>>,
    modifier: Modifier = Modifier,
    valueFormatter: (Long) -> String = { fmtRpShort(it) }
) {
    val maxVal = (items.maxOfOrNull { it.second } ?: 1L).coerceAtLeast(1L)
    Column(modifier = modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        if (items.isEmpty()) {
            Text("Belum ada data", style = MaterialTheme.typography.bodySmall, color = RacingMuted)
        } else {
            items.forEachIndexed { idx, (label, amount) ->
                val color = ChartHues[idx % ChartHues.size]
                val pct = (amount.toFloat() / maxVal.toFloat()).coerceIn(0f, 1f)
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text(label, style = MaterialTheme.typography.bodySmall, color = RacingText, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(valueFormatter(amount), style = MaterialTheme.typography.labelSmall, color = color, fontWeight = FontWeight.Bold)
                    }
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(8.dp)
                            .clip(RoundedCornerShape(99.dp))
                            .background(RacingCard2)
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth(pct)
                                .height(8.dp)
                                .clip(RoundedCornerShape(99.dp))
                                .background(color)
                        )
                    }
                }
            }
        }
    }
}
