package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.ui.PosViewModel
import com.example.ui.components.EmptyState
import com.example.ui.components.RacingOutlineButton
import com.example.ui.components.StatCard
import com.example.ui.components.StatusBadge
import com.example.ui.theme.RacingBorder
import com.example.ui.theme.RacingCard
import com.example.ui.theme.RacingCyan
import com.example.ui.theme.RacingGreen
import com.example.ui.theme.RacingMuted
import com.example.ui.theme.RacingOrange
import com.example.ui.theme.RacingRed
import com.example.ui.theme.RacingText
import com.example.util.ExcelUtil
import com.example.util.ShareAndPrintUtil
import com.example.util.fmtDT
import com.example.util.fmtRp
import com.example.util.fmtRpShort

@Composable
fun StockInScreen(viewModel: PosViewModel) {
    val context = LocalContext.current
    val stockIn by viewModel.stockIn.collectAsStateWithLifecycle()
    var statusFilter by remember { mutableStateOf("all") }

    val filtered = remember(stockIn, statusFilter) {
        if (statusFilter == "all") stockIn else stockIn.filter { it.status == statusFilter }
    }
    val totalSpend = filtered.sumOf { it.buyPrice * it.qty }
    val totalQty = filtered.sumOf { it.qty }

    Column(modifier = Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            StatCard("Total Kulakan", fmtRpShort(totalSpend), RacingOrange, modifier = Modifier.weight(1f))
            StatCard("Total Qty Masuk", "$totalQty pcs", RacingCyan, modifier = Modifier.weight(1f))
        }
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
            listOf("all" to "Semua", "naik" to "Naik", "turun" to "Turun", "baru" to "Baru").forEach { (k, lbl) ->
                FilterChip(selected = statusFilter == k, onClick = { statusFilter = k }, label = { Text(lbl) })
            }
            RacingOutlineButton("CSV", onClick = {
                ShareAndPrintUtil.shareFileBytes(context, "barang_masuk_citra_abadi.csv", "text/csv", ExcelUtil.stockInCsv(filtered).toByteArray(Charsets.UTF_8))
            }, icon = { Icon(Icons.Rounded.Download, contentDescription = null, modifier = Modifier.size(16.dp)) })
        }

        if (filtered.isEmpty()) {
            EmptyState("📥", "Belum ada riwayat barang masuk", "Catat barang masuk dari halaman Data Produk atau Stok Kritis.")
        } else {
            LazyColumn(modifier = Modifier.weight(1f), contentPadding = PaddingValues(bottom = 24.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                items(filtered, key = { it.id }) { m ->
                    val sCol = when (m.status) {
                        "naik" -> RacingRed
                        "turun" -> RacingGreen
                        "baru" -> RacingCyan
                        else -> RacingMuted
                    }
                    Surface(color = RacingCard, shape = RoundedCornerShape(14.dp), border = BorderStroke(1.dp, RacingBorder)) {
                        Row(modifier = Modifier.fillMaxWidth().padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                                    Text(m.name, style = MaterialTheme.typography.titleSmall, color = RacingText, fontWeight = FontWeight.Bold)
                                    StatusBadge(m.status.uppercase(), sCol)
                                }
                                Text("${fmtDT(m.datetimeIso)} • ${m.supplier.ifBlank { "-" }}", style = MaterialTheme.typography.labelSmall, color = RacingMuted)
                                Text("+${m.qty} pcs • Beli ${fmtRp(m.buyPrice)}${if (m.prevBuyPrice > 0L && m.prevBuyPrice != m.buyPrice) " (lama ${fmtRp(m.prevBuyPrice)})" else ""}", style = MaterialTheme.typography.bodySmall, color = RacingOrange)
                            }
                            IconButton(onClick = { viewModel.deleteStockInWithUndo(m) }) {
                                Icon(Icons.Rounded.Delete, contentDescription = "Hapus Catatan", tint = RacingRed, modifier = Modifier.size(18.dp))
                            }
                        }
                    }
                }
            }
        }
    }
}
