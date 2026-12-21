package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.Archive
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Print
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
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
import com.example.ui.WaShareState
import com.example.ui.components.BarChartCanvas
import com.example.ui.components.DonutChartCanvas
import com.example.ui.components.HorizontalBars
import com.example.ui.components.RacingOutlineButton
import com.example.ui.components.StatCard
import com.example.ui.theme.RacingAmber
import com.example.ui.theme.RacingBorder
import com.example.ui.theme.RacingCard
import com.example.ui.theme.RacingCyan
import com.example.ui.theme.RacingGreen
import com.example.ui.theme.RacingMuted
import com.example.ui.theme.RacingOrange
import com.example.ui.theme.RacingOrangeLight
import com.example.ui.theme.RacingRed
import com.example.ui.theme.RacingText
import com.example.ui.theme.WhatsAppGreen
import com.example.util.ExcelUtil
import com.example.util.ShareAndPrintUtil
import com.example.util.fmtRp
import com.example.util.fmtRpShort
import com.example.util.monthName
import com.example.util.mstr
import com.example.util.pctDelta
import java.util.Calendar

@Composable
fun ReportScreen(viewModel: PosViewModel) {
    val context = LocalContext.current
    val store by viewModel.store.collectAsStateWithLifecycle()
    val transactions by viewModel.transactions.collectAsStateWithLifecycle()
    val settlements by viewModel.settlements.collectAsStateWithLifecycle()
    val receivables by viewModel.receivables.collectAsStateWithLifecycle()
    val stockIn by viewModel.stockIn.collectAsStateWithLifecycle()
    val products by viewModel.products.collectAsStateWithLifecycle()
    val archivedReports by viewModel.reports.collectAsStateWithLifecycle()

    var monthOffset by remember { mutableIntStateOf(0) }
    var compareEnabled by remember { mutableStateOf(true) }

    val (fromMs, toMs, ymKey) = remember(monthOffset) {
        val cal = Calendar.getInstance().apply { add(Calendar.MONTH, monthOffset) }
        val start = (cal.clone() as Calendar).apply {
            set(Calendar.DAY_OF_MONTH, 1); set(Calendar.HOUR_OF_DAY, 0); set(Calendar.MINUTE, 0); set(Calendar.SECOND, 0); set(Calendar.MILLISECOND, 0)
        }.timeInMillis
        val end = (cal.clone() as Calendar).apply {
            set(Calendar.DAY_OF_MONTH, getActualMaximum(Calendar.DAY_OF_MONTH))
            set(Calendar.HOUR_OF_DAY, 23); set(Calendar.MINUTE, 59); set(Calendar.SECOND, 59); set(Calendar.MILLISECOND, 999)
        }.timeInMillis
        Triple(start, end, mstr(cal.timeInMillis))
    }

    val report = remember(monthOffset, transactions, settlements, receivables, stockIn, products) {
        viewModel.computeReport(fromMs, toMs, monthName(ymKey), ymKey)
    }

    val prevReport = remember(monthOffset, transactions, settlements, receivables, stockIn, products) {
        val prev = viewModel.prevRange(fromMs, toMs)
        viewModel.computeReport(prev.first, prev.second, "Sebelumnya", "prev_$ymKey")
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Month switcher + export actions
        item {
            Surface(color = RacingCard, shape = RoundedCornerShape(14.dp), border = BorderStroke(1.dp, RacingBorder)) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                        IconButton(onClick = { monthOffset-- }) {
                            Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Bulan sebelumnya", tint = RacingOrange)
                        }
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(report.label, style = MaterialTheme.typography.titleMedium, color = RacingText, fontWeight = FontWeight.Bold)
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                Text("Bandingkan bln lalu", style = MaterialTheme.typography.labelSmall, color = RacingMuted)
                                Switch(checked = compareEnabled, onCheckedChange = { compareEnabled = it })
                            }
                        }
                        IconButton(onClick = { monthOffset++ }) {
                            Icon(Icons.AutoMirrored.Rounded.ArrowForward, contentDescription = "Bulan berikutnya", tint = RacingOrange)
                        }
                    }
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        RacingOutlineButton("PDF", onClick = { ShareAndPrintUtil.printMonthlyReport(context, store, report) }, icon = { Icon(Icons.Rounded.Print, contentDescription = null, modifier = Modifier.size(15.dp)) }, modifier = Modifier.weight(1f))
                        RacingOutlineButton("CSV", onClick = {
                            val csv = ExcelUtil.reportCsv(report)
                            ShareAndPrintUtil.shareFileBytes(context, "laporan_${report.key}.csv", "text/csv", csv.toByteArray(Charsets.UTF_8))
                        }, icon = { Icon(Icons.Rounded.Download, contentDescription = null, modifier = Modifier.size(15.dp)) }, modifier = Modifier.weight(1f))
                        RacingOutlineButton("WA", onClick = {
                            viewModel.openWaShare(WaShareState("Laporan ${report.label}", ShareAndPrintUtil.waMonthlyReportMsg(store, report)))
                        }, borderColor = WhatsAppGreen, contentColor = WhatsAppGreen, icon = { Icon(Icons.Rounded.Share, contentDescription = null, modifier = Modifier.size(15.dp)) }, modifier = Modifier.weight(1f))
                        RacingOutlineButton("Arsip", onClick = { viewModel.saveReportArchive(report) }, borderColor = RacingCyan, contentColor = RacingCyan, icon = { Icon(Icons.Rounded.Archive, contentDescription = null, modifier = Modifier.size(15.dp)) }, modifier = Modifier.weight(1f))
                    }
                }
            }
        }

        // Hero KPI Grid
        item {
            val dOmzet = if (compareEnabled) pctDelta(report.omzet, prevReport.omzet) else null
            val dNet = if (compareEnabled) pctDelta(report.net, prevReport.net) else null
            val dTrx = if (compareEnabled) pctDelta(report.trx, prevReport.trx) else null
            val dGross = if (compareEnabled) pctDelta(report.gross, prevReport.gross) else null
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    StatCard("Omzet", fmtRpShort(report.omzet), RacingOrangeLight, dOmzet?.first, dOmzet?.second, Modifier.weight(1f))
                    StatCard("Laba Bersih", fmtRpShort(report.net), RacingGreen, dNet?.first, dNet?.second, Modifier.weight(1f))
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    StatCard("Laba Kotor", fmtRpShort(report.gross), RacingCyan, dGross?.first, dGross?.second, Modifier.weight(1f))
                    StatCard("HPP / Modal", fmtRpShort(report.hpp), RacingText, modifier = Modifier.weight(1f))
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    StatCard("Transaksi", "${report.trx}", RacingAmber, dTrx?.first, dTrx?.second, Modifier.weight(1f))
                    StatCard("Beban Opex", fmtRpShort(report.opex), RacingRed, modifier = Modifier.weight(1f))
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    StatCard("Nilai Stok Modal", fmtRpShort(report.stockValue), RacingCyan, modifier = Modifier.weight(1f))
                    StatCard("Nilai Stok Jual", fmtRpShort(report.stockRetail), RacingGreen, modifier = Modifier.weight(1f))
                }
            }
        }

        // Daily Omzet Bar Chart
        item {
            Surface(color = RacingCard, shape = RoundedCornerShape(14.dp), border = BorderStroke(1.dp, RacingBorder)) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Grafik Omzet Harian", style = MaterialTheme.typography.titleSmall, color = RacingText, fontWeight = FontWeight.Bold)
                    BarChartCanvas(
                        labels = report.days.map { (it["date"] as? String).orEmpty().takeLast(2) },
                        values = report.days.map { (it["omzet"] as? Number)?.toLong() ?: 0L }
                    )
                }
            }
        }

        // Payment Donut Chart
        item {
            Surface(color = RacingCard, shape = RoundedCornerShape(14.dp), border = BorderStroke(1.dp, RacingBorder)) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Metode Pembayaran", style = MaterialTheme.typography.titleSmall, color = RacingText, fontWeight = FontWeight.Bold)
                    DonutChartCanvas(
                        listOf(
                            Triple("Tunai", report.byMethod["cash"] ?: 0L, RacingGreen),
                            Triple("QRIS", report.byMethod["qris"] ?: 0L, RacingCyan),
                            Triple("Kredit", report.byMethod["credit"] ?: 0L, RacingAmber)
                        )
                    )
                }
            }
        }

        // Categories & Top Products
        item {
            Surface(color = RacingCard, shape = RoundedCornerShape(14.dp), border = BorderStroke(1.dp, RacingBorder)) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Penjualan per Kategori", style = MaterialTheme.typography.titleSmall, color = RacingText, fontWeight = FontWeight.Bold)
                    HorizontalBars(report.cats.map { (it["name"] as? String).orEmpty() to ((it["rev"] as? Number)?.toLong() ?: 0L) })
                }
            }
        }

        item {
            Surface(color = RacingCard, shape = RoundedCornerShape(14.dp), border = BorderStroke(1.dp, RacingBorder)) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Produk Terlaris", style = MaterialTheme.typography.titleSmall, color = RacingText, fontWeight = FontWeight.Bold)
                    HorizontalBars(report.top.take(8).map { "${it["name"]} (${it["qty"]}x)" to ((it["rev"] as? Number)?.toLong() ?: 0L) })
                }
            }
        }

        // Cashier & Cash/Receivables Summary
        item {
            Surface(color = RacingCard, shape = RoundedCornerShape(14.dp), border = BorderStroke(1.dp, RacingBorder)) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("Arus Kas & Piutang", style = MaterialTheme.typography.titleSmall, color = RacingText, fontWeight = FontWeight.Bold)
                    listOf(
                        "Total Setoran" to fmtRp(report.deposit),
                        "Selisih Kas" to fmtRp(report.selisih),
                        "Piutang Baru" to fmtRp(report.newCredit),
                        "Piutang Lunas" to fmtRp(report.paidCredit),
                        "Piutang Aktif" to fmtRp(report.outstanding),
                        "Total Kulakan (${report.masukCount}x)" to fmtRp(report.kulakan),
                        "Total Diskon" to fmtRp(report.disc),
                        "Total PPN" to fmtRp(report.tax)
                    ).forEach { (k, v) ->
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text(k, style = MaterialTheme.typography.bodySmall, color = RacingMuted)
                            Text(v, style = MaterialTheme.typography.bodySmall, color = RacingText, fontWeight = FontWeight.Bold)
                        }
                    }
                    if (report.byCashier.isNotEmpty()) {
                        HorizontalDivider(color = RacingBorder, modifier = Modifier.padding(vertical = 4.dp))
                        Text("Performa Kasir", style = MaterialTheme.typography.labelMedium, color = RacingCyan, fontWeight = FontWeight.Bold)
                        HorizontalBars(report.byCashier.entries.map { it.key to it.value })
                    }
                }
            }
        }

        // Saved Archives
        if (archivedReports.isNotEmpty()) {
            item {
                Surface(color = RacingCard, shape = RoundedCornerShape(14.dp), border = BorderStroke(1.dp, RacingBorder)) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("Arsip Laporan Tersimpan", style = MaterialTheme.typography.titleSmall, color = RacingText, fontWeight = FontWeight.Bold)
                        archivedReports.forEach { ar ->
                            Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(ar.label, color = RacingText, style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Bold)
                                    Text("Omzet ${fmtRpShort(ar.omzet)} • Laba ${fmtRpShort(ar.net)} • ${ar.trx} trx", color = RacingMuted, style = MaterialTheme.typography.labelSmall)
                                }
                                IconButton(onClick = { ShareAndPrintUtil.printMonthlyReport(context, store, ar) }) {
                                    Icon(Icons.Rounded.Print, contentDescription = "Cetak Arsip", tint = RacingCyan, modifier = Modifier.size(18.dp))
                                }
                                IconButton(onClick = { viewModel.deleteReportArchive(ar.id) }) {
                                    Icon(Icons.Rounded.Delete, contentDescription = "Hapus Arsip", tint = RacingRed, modifier = Modifier.size(18.dp))
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
