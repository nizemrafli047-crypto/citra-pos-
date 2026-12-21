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
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.Settlement
import com.example.data.parsedItems
import com.example.ui.PosViewModel
import com.example.ui.components.MoneyOutlinedField
import com.example.ui.components.RacingButton
import com.example.ui.components.RacingOutlineButton
import com.example.ui.components.StatCard
import com.example.ui.components.racingTextFieldColors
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
import com.example.util.dstr
import com.example.util.fmtRp
import com.example.util.fmtRpShort
import com.example.util.nowIso
import com.example.util.parseIsoMillis
import com.example.util.uid

@Composable
fun SettlementsScreen(viewModel: PosViewModel) {
    val context = LocalContext.current
    val settlements by viewModel.settlements.collectAsStateWithLifecycle()
    val transactions by viewModel.transactions.collectAsStateWithLifecycle()
    val activeStaff by viewModel.activeStaff.collectAsStateWithLifecycle()
    val isAdmin = activeStaff?.role == "admin"

    val todayStr = remember { dstr() }
    val todayTx = remember(transactions, todayStr) {
        transactions.filter { dstr(parseIsoMillis(it.datetimeIso)) == todayStr }
    }
    val todayCashRevenue = todayTx.filter { it.method == "cash" }.sumOf { it.total }
    val todayTotalRevenue = todayTx.sumOf { it.total }
    val todayModal = todayTx.sumOf { t -> t.parsedItems().sumOf { it.buyPrice * it.qty } }

    var countedCash by remember(todayCashRevenue) { mutableLongStateOf(todayCashRevenue) }
    var deposit by remember { mutableLongStateOf(0L) }
    var opex by remember { mutableLongStateOf(0L) }
    var note by remember { mutableStateOf("") }

    val expected = todayCashRevenue
    val diff = countedCash - expected
    val remaining = countedCash - deposit - opex
    val netProfit = todayTotalRevenue - todayModal - opex

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                StatCard("Kas Sistem Hari Ini", fmtRpShort(expected), RacingCyan, modifier = Modifier.weight(1f))
                if (isAdmin) {
                    StatCard("Omzet Hari Ini", fmtRpShort(todayTotalRevenue), RacingOrange, modifier = Modifier.weight(1f))
                } else {
                    StatCard("Sisa Laci", fmtRpShort(remaining), RacingGreen, modifier = Modifier.weight(1f))
                }
            }
        }
        if (isAdmin) {
            item {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    StatCard("Modal / HPP", fmtRpShort(todayModal), RacingText, modifier = Modifier.weight(1f))
                    StatCard("Laba Bersih", fmtRpShort(netProfit), if (netProfit >= 0) RacingGreen else RacingRed, modifier = Modifier.weight(1f))
                }
            }
        }

        // Settlement form
        item {
            Surface(color = RacingCard, shape = RoundedCornerShape(16.dp), border = BorderStroke(1.dp, RacingBorder)) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Input Setoran Kas & Tutup Shift", style = MaterialTheme.typography.titleSmall, color = RacingText, fontWeight = FontWeight.Bold)
                    MoneyOutlinedField(countedCash, { countedCash = it }, "Uang Fisik di Laci", Modifier.fillMaxWidth())
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        MoneyOutlinedField(deposit, { deposit = it }, "Nominal Setor", Modifier.weight(1f))
                        MoneyOutlinedField(opex, { opex = it }, "Beban Opex", Modifier.weight(1f))
                    }
                    OutlinedTextField(note, { note = it }, label = { Text("Catatan") }, singleLine = true, colors = racingTextFieldColors(), modifier = Modifier.fillMaxWidth())
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("Selisih: ${fmtRp(diff)}", color = if (diff >= 0) RacingGreen else RacingRed, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.bodySmall)
                        Text("Sisa Laci: ${fmtRp(remaining)}", color = RacingCyan, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.bodySmall)
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        RacingOutlineButton(
                            "CSV",
                            onClick = {
                                val csv = ExcelUtil.settlementsCsv(settlements)
                                ShareAndPrintUtil.shareFileBytes(context, "setoran_citra_abadi.csv", "text/csv", csv.toByteArray(Charsets.UTF_8))
                            },
                            icon = { Icon(Icons.Rounded.Download, contentDescription = null, modifier = Modifier.size(16.dp)) },
                            modifier = Modifier.weight(0.4f)
                        )
                        RacingButton(
                            "Simpan Setoran",
                            onClick = {
                                val s = Settlement(
                                    id = uid("S"),
                                    date = todayStr,
                                    datetimeIso = nowIso(),
                                    cashier = activeStaff?.name ?: "Kasir",
                                    expectedCash = expected,
                                    countedCash = countedCash,
                                    deposit = deposit,
                                    opex = opex,
                                    difference = diff,
                                    remaining = remaining,
                                    revenue = todayTotalRevenue,
                                    modal = todayModal,
                                    netProfit = netProfit,
                                    note = note.trim()
                                )
                                viewModel.saveSettlement(s, true)
                                deposit = 0L; opex = 0L; note = ""
                            },
                            icon = { Icon(Icons.Rounded.Save, contentDescription = null, modifier = Modifier.size(16.dp)) },
                            modifier = Modifier.weight(0.6f)
                        )
                    }
                }
            }
        }

        item {
            Text("Riwayat Setoran Kas (${settlements.size})", style = MaterialTheme.typography.titleSmall, color = RacingText, fontWeight = FontWeight.Bold)
        }
        items(settlements, key = { it.id }) { s ->
            Surface(color = RacingCard, shape = RoundedCornerShape(14.dp), border = BorderStroke(1.dp, RacingBorder)) {
                Row(modifier = Modifier.fillMaxWidth().padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text("${s.date} • ${s.cashier}", style = MaterialTheme.typography.titleSmall, color = RacingText, fontWeight = FontWeight.Bold)
                        Text("Setor: ${fmtRp(s.deposit)} • Opex: ${fmtRp(s.opex)} • Selisih: ${fmtRp(s.difference)}", style = MaterialTheme.typography.labelSmall, color = if (s.difference >= 0) RacingGreen else RacingRed)
                        if (isAdmin) {
                            Text("Omzet ${fmtRpShort(s.revenue)} • Modal ${fmtRpShort(s.modal)} • Laba ${fmtRpShort(s.netProfit)}", style = MaterialTheme.typography.labelSmall, color = RacingCyan)
                        }
                        if (s.note.isNotBlank()) Text(s.note, style = MaterialTheme.typography.labelSmall, color = RacingMuted)
                    }
                    if (isAdmin) {
                        IconButton(onClick = { viewModel.deleteSettlementWithUndo(s) }) {
                            Icon(Icons.Rounded.Delete, contentDescription = "Hapus Setoran", tint = RacingRed, modifier = Modifier.size(18.dp))
                        }
                    }
                }
            }
        }
    }
}
