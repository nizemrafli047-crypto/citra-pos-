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
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.FilterChip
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
import androidx.compose.ui.window.Dialog
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.Receivable
import com.example.ui.PosViewModel
import com.example.ui.WaShareState
import com.example.ui.components.EmptyState
import com.example.ui.components.MoneyOutlinedField
import com.example.ui.components.RacingButton
import com.example.ui.components.RacingOutlineButton
import com.example.ui.components.StatCard
import com.example.ui.components.StatusBadge
import com.example.ui.components.racingTextFieldColors
import com.example.ui.theme.RacingAmber
import com.example.ui.theme.RacingBorder
import com.example.ui.theme.RacingCard
import com.example.ui.theme.RacingGreen
import com.example.ui.theme.RacingMuted
import com.example.ui.theme.RacingRed
import com.example.ui.theme.RacingText
import com.example.ui.theme.WhatsAppGreen
import com.example.util.ExcelUtil
import com.example.util.ShareAndPrintUtil
import com.example.util.fmtD
import com.example.util.fmtRp
import com.example.util.fmtRpShort
import com.example.util.nowIso
import com.example.util.uid

@Composable
fun ReceivablesScreen(viewModel: PosViewModel) {
    val context = LocalContext.current
    val receivables by viewModel.receivables.collectAsStateWithLifecycle()
    val customers by viewModel.customers.collectAsStateWithLifecycle()
    val store by viewModel.store.collectAsStateWithLifecycle()

    var filter by remember { mutableStateOf("unpaid") } // all, unpaid, paid
    var showAdd by remember { mutableStateOf(false) }

    val unpaidTotal = receivables.filter { !it.paid }.sumOf { it.amount }
    val paidTotal = receivables.filter { it.paid }.sumOf { it.amount }
    val filtered = remember(receivables, filter) {
        when (filter) {
            "unpaid" -> receivables.filter { !it.paid }
            "paid" -> receivables.filter { it.paid }
            else -> receivables
        }
    }

    Column(modifier = Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            StatCard("Belum Lunas", fmtRpShort(unpaidTotal), RacingAmber, modifier = Modifier.weight(1f))
            StatCard("Sudah Lunas", fmtRpShort(paidTotal), RacingGreen, modifier = Modifier.weight(1f))
        }
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
            listOf("unpaid" to "Belum", "paid" to "Lunas", "all" to "Semua").forEach { (k, lbl) ->
                FilterChip(selected = filter == k, onClick = { filter = k }, label = { Text(lbl) })
            }
            RacingOutlineButton("CSV", onClick = {
                ShareAndPrintUtil.shareFileBytes(context, "piutang_citra_abadi.csv", "text/csv", ExcelUtil.receivablesCsv(filtered).toByteArray(Charsets.UTF_8))
            }, icon = { Icon(Icons.Rounded.Download, contentDescription = null, modifier = Modifier.size(16.dp)) })
            RacingButton("Tambah", onClick = { showAdd = true }, icon = { Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(16.dp)) })
        }

        if (filtered.isEmpty()) {
            EmptyState("📋", "Tidak ada catatan piutang", "Semua pembayaran pelanggan lancar.")
        } else {
            LazyColumn(modifier = Modifier.weight(1f), contentPadding = PaddingValues(bottom = 24.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                items(filtered, key = { it.id }) { r ->
                    val custPhone = customers.find { it.name.equals(r.customerName, true) }?.phone.orEmpty()
                    Surface(color = RacingCard, shape = RoundedCornerShape(14.dp), border = BorderStroke(1.dp, RacingBorder)) {
                        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(r.customerName, style = MaterialTheme.typography.titleSmall, color = RacingText, fontWeight = FontWeight.Bold)
                                    Text("${fmtD(r.datetimeIso)} • Ref ${r.txId.ifBlank { "-" }}", style = MaterialTheme.typography.labelSmall, color = RacingMuted)
                                    if (r.note.isNotBlank()) Text(r.note, style = MaterialTheme.typography.labelSmall, color = RacingMuted)
                                }
                                Column(horizontalAlignment = Alignment.End) {
                                    Text(fmtRp(r.amount), style = MaterialTheme.typography.titleSmall, color = if (r.paid) RacingGreen else RacingAmber, fontWeight = FontWeight.ExtraBold)
                                    StatusBadge(if (r.paid) "LUNAS" else "BELUM", if (r.paid) RacingGreen else RacingAmber)
                                }
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                                if (!r.paid) {
                                    RacingButton("Tandai Lunas", onClick = { viewModel.markReceivablePaid(r) }, containerColor = RacingGreen, contentColor = androidx.compose.ui.graphics.Color.Black, icon = { Icon(Icons.Rounded.CheckCircle, contentDescription = null, modifier = Modifier.size(15.dp)) })
                                    RacingOutlineButton("Tagih WA", onClick = {
                                        viewModel.openWaShare(WaShareState("Tagih Piutang ${r.customerName}", ShareAndPrintUtil.waReceivableReminderMsg(store, r), custPhone))
                                    }, borderColor = WhatsAppGreen, contentColor = WhatsAppGreen, icon = { Icon(Icons.Rounded.Share, contentDescription = null, modifier = Modifier.size(15.dp)) })
                                }
                                IconButton(onClick = { viewModel.deleteReceivableWithUndo(r) }) {
                                    Icon(Icons.Rounded.Delete, contentDescription = "Hapus Piutang", tint = RacingRed, modifier = Modifier.size(18.dp))
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showAdd) {
        var custName by remember { mutableStateOf("") }
        var amount by remember { mutableLongStateOf(0L) }
        var note by remember { mutableStateOf("") }
        Dialog(onDismissRequest = { showAdd = false }) {
            Surface(color = RacingCard, shape = RoundedCornerShape(18.dp), border = BorderStroke(1.dp, RacingBorder)) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Tambah Catatan Piutang", style = MaterialTheme.typography.titleMedium, color = RacingText, fontWeight = FontWeight.Bold)
                    OutlinedTextField(custName, { custName = it }, label = { Text("Nama Pelanggan *") }, singleLine = true, colors = racingTextFieldColors(), modifier = Modifier.fillMaxWidth())
                    MoneyOutlinedField(amount, { amount = it }, "Nominal Piutang *", Modifier.fillMaxWidth())
                    OutlinedTextField(note, { note = it }, label = { Text("Catatan") }, singleLine = true, colors = racingTextFieldColors(), modifier = Modifier.fillMaxWidth())
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        RacingOutlineButton("Batal", onClick = { showAdd = false }, modifier = Modifier.weight(1f))
                        RacingButton("Simpan", onClick = {
                            if (custName.isNotBlank() && amount > 0L) {
                                viewModel.saveReceivable(Receivable(uid("R"), custName.trim(), amount, "", nowIso(), false, null, note.trim()), true)
                                showAdd = false
                            }
                        }, modifier = Modifier.weight(1f))
                    }
                }
            }
        }
    }
}
