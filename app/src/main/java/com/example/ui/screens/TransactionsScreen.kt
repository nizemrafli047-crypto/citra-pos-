package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Print
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.window.Dialog
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.PeriodFilter
import com.example.data.PosTransaction
import com.example.data.parsedItems
import com.example.ui.PosViewModel
import com.example.ui.WaShareState
import com.example.ui.components.EmptyState
import com.example.ui.components.PeriodTabBar
import com.example.ui.components.RacingButton
import com.example.ui.components.RacingOutlineButton
import com.example.ui.components.StatCard
import com.example.ui.components.StatusBadge
import com.example.ui.components.racingTextFieldColors
import com.example.ui.theme.RacingAmber
import com.example.ui.theme.RacingBorder
import com.example.ui.theme.RacingCard
import com.example.ui.theme.RacingCyan
import com.example.ui.theme.RacingGreen
import com.example.ui.theme.RacingMuted
import com.example.ui.theme.RacingOrange
import com.example.ui.theme.RacingRed
import com.example.ui.theme.RacingText
import com.example.ui.theme.WhatsAppGreen
import com.example.util.ExcelUtil
import com.example.util.ShareAndPrintUtil
import com.example.util.dateRangeFor
import com.example.util.fmtDT
import com.example.util.fmtRp
import com.example.util.fmtRpShort
import com.example.util.parseIsoMillis

@Composable
fun TransactionsScreen(viewModel: PosViewModel) {
    val context = LocalContext.current
    val transactions by viewModel.transactions.collectAsStateWithLifecycle()
    val store by viewModel.store.collectAsStateWithLifecycle()

    var period by remember { mutableStateOf(PeriodFilter.MONTH) }
    var customFrom by remember { mutableStateOf("") }
    var customTo by remember { mutableStateOf("") }
    var query by remember { mutableStateOf("") }
    var detailTx by remember { mutableStateOf<PosTransaction?>(null) }

    val range = remember(period, customFrom, customTo) { dateRangeFor(period, customFrom, customTo) }
    val filtered = remember(transactions, range, query) {
        val q = query.trim().lowercase()
        transactions.filter { tx ->
            val ms = parseIsoMillis(tx.datetimeIso)
            ms in range.first..range.second &&
                (q.isBlank() || tx.txCode.lowercase().contains(q) || tx.customerName.lowercase().contains(q) || tx.cashier.lowercase().contains(q) || tx.method.lowercase().contains(q))
        }
    }

    val omzet = filtered.sumOf { it.total }
    val hpp = filtered.sumOf { t -> t.parsedItems().sumOf { it.buyPrice * it.qty } }
    val profit = omzet - hpp
    val cashAmt = filtered.filter { it.method == "cash" }.sumOf { it.total }
    val qrisAmt = filtered.filter { it.method == "qris" }.sumOf { it.total }

    Column(modifier = Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        PeriodTabBar(period, customFrom, customTo, { period = it }, { f, t -> customFrom = f; customTo = t })

        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                placeholder = { Text("Cari no struk, kasir, pelanggan...") },
                leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null, tint = RacingOrange) },
                singleLine = true,
                colors = racingTextFieldColors(),
                modifier = Modifier.weight(1f)
            )
            RacingOutlineButton(
                text = "CSV",
                onClick = {
                    val csv = ExcelUtil.transactionsCsv(filtered)
                    ShareAndPrintUtil.shareFileBytes(context, "transaksi_citra_abadi.csv", "text/csv", csv.toByteArray(Charsets.UTF_8))
                },
                icon = { Icon(Icons.Rounded.Download, contentDescription = null, modifier = Modifier.size(16.dp)) }
            )
        }

        Row(modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            StatCard("Transaksi", "${filtered.size}", RacingCyan, modifier = Modifier.width(128.dp))
            StatCard("Omzet", fmtRpShort(omzet), RacingOrange, modifier = Modifier.width(142.dp))
            StatCard("Laba Kotor", fmtRpShort(profit), RacingGreen, modifier = Modifier.width(142.dp))
            StatCard("Tunai", fmtRpShort(cashAmt), RacingText, modifier = Modifier.width(136.dp))
            StatCard("QRIS", fmtRpShort(qrisAmt), RacingAmber, modifier = Modifier.width(136.dp))
        }

        if (filtered.isEmpty()) {
            EmptyState("📊", "Belum ada transaksi", "Ubah filter periode atau lakukan transaksi di Kasir.")
        } else {
            LazyColumn(modifier = Modifier.weight(1f), contentPadding = PaddingValues(bottom = 24.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                items(filtered, key = { it.id }) { tx ->
                    val mCol = when (tx.method) {
                        "qris" -> RacingCyan
                        "credit" -> RacingAmber
                        else -> RacingGreen
                    }
                    Surface(
                        onClick = { detailTx = tx },
                        color = RacingCard,
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(1.dp, RacingBorder),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(modifier = Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                                    Text(tx.txCode, style = MaterialTheme.typography.titleSmall, color = RacingText, fontWeight = FontWeight.Bold)
                                    StatusBadge(tx.method.uppercase(), mCol)
                                }
                                Text("${fmtDT(tx.datetimeIso)} • ${tx.cashier}${if (tx.customerName.isNotBlank()) " • ${tx.customerName}" else ""}", style = MaterialTheme.typography.labelSmall, color = RacingMuted)
                                Text("${tx.parsedItems().sumOf { it.qty }} item: ${tx.parsedItems().joinToString { it.name }}", style = MaterialTheme.typography.bodySmall, color = RacingMuted, maxLines = 1)
                            }
                            Text(fmtRp(tx.total), style = MaterialTheme.typography.titleSmall, color = RacingOrange, fontWeight = FontWeight.ExtraBold)
                        }
                    }
                }
            }
        }
    }

    detailTx?.let { tx ->
        Dialog(onDismissRequest = { detailTx = null }) {
            Surface(color = RacingCard, shape = RoundedCornerShape(18.dp), border = BorderStroke(1.dp, RacingBorder)) {
                Column(modifier = Modifier.padding(16.dp).verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Struk ${tx.txCode}", style = MaterialTheme.typography.titleMedium, color = RacingText, fontWeight = FontWeight.Bold)
                    Text("${fmtDT(tx.datetimeIso)} • Kasir: ${tx.cashier}", style = MaterialTheme.typography.labelSmall, color = RacingMuted)
                    if (tx.customerName.isNotBlank()) Text("Pelanggan: ${tx.customerName}", style = MaterialTheme.typography.bodySmall, color = RacingCyan)
                    HorizontalDivider(color = RacingBorder)
                    tx.parsedItems().forEach { li ->
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("${li.name} (${li.qty} x ${fmtRp(li.price)})", style = MaterialTheme.typography.bodySmall, color = RacingText, modifier = Modifier.weight(1f))
                            Text(fmtRp(li.price * li.qty), style = MaterialTheme.typography.bodySmall, color = RacingText)
                        }
                    }
                    HorizontalDivider(color = RacingBorder)
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("TOTAL", fontWeight = FontWeight.Bold, color = RacingText)
                        Text(fmtRp(tx.total), fontWeight = FontWeight.Black, color = RacingOrange)
                    }
                    Text("Bayar (${tx.method.uppercase()}): ${fmtRp(tx.pay)} • Kembali: ${fmtRp(tx.change)}", style = MaterialTheme.typography.labelSmall, color = RacingMuted)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        RacingOutlineButton("Cetak", onClick = { ShareAndPrintUtil.printReceipt(context, store, tx) }, icon = { Icon(Icons.Rounded.Print, contentDescription = null, modifier = Modifier.size(16.dp)) }, modifier = Modifier.weight(1f))
                        RacingOutlineButton("WA", onClick = {
                            viewModel.openWaShare(WaShareState("Struk ${tx.txCode}", ShareAndPrintUtil.waTxReceiptMsg(store, tx)))
                            detailTx = null
                        }, borderColor = WhatsAppGreen, contentColor = WhatsAppGreen, icon = { Icon(Icons.Rounded.Share, contentDescription = null, modifier = Modifier.size(16.dp)) }, modifier = Modifier.weight(1f))
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        RacingOutlineButton("Hapus", onClick = {
                            viewModel.deleteTransactionWithUndo(tx)
                            detailTx = null
                        }, borderColor = RacingRed, contentColor = RacingRed, modifier = Modifier.weight(1f))
                        RacingButton("Tutup", onClick = { detailTx = null }, modifier = Modifier.weight(1f))
                    }
                }
            }
        }
    }
}
