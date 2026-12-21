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
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Inventory2
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import com.example.data.Customer
import com.example.data.Supplier
import com.example.ui.PosViewModel
import com.example.ui.WaShareState
import com.example.ui.components.EmptyState
import com.example.ui.components.ProductThumbnail
import com.example.ui.components.RacingButton
import com.example.ui.components.RacingOutlineButton
import com.example.ui.components.StatCard
import com.example.ui.components.StatusBadge
import com.example.ui.components.racingTextFieldColors
import com.example.ui.theme.RacingAmber
import com.example.ui.theme.RacingBorder
import com.example.ui.theme.RacingCard
import com.example.ui.theme.RacingCyan
import com.example.ui.theme.RacingMuted
import com.example.ui.theme.RacingOrange
import com.example.ui.theme.RacingRed
import com.example.ui.theme.RacingText
import com.example.ui.theme.WhatsAppGreen
import com.example.util.ExcelUtil
import com.example.util.ShareAndPrintUtil
import com.example.util.fmtRp
import com.example.util.fmtRpShort
import com.example.util.uid

@Composable
fun CustomersScreen(viewModel: PosViewModel) {
    val context = LocalContext.current
    val customers by viewModel.customers.collectAsStateWithLifecycle()
    var editing by remember { mutableStateOf<Customer?>(null) }
    var showForm by remember { mutableStateOf(false) }

    Column(modifier = Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            RacingButton("Tambah Pelanggan", onClick = { editing = null; showForm = true }, icon = { Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(16.dp)) }, modifier = Modifier.weight(1f))
            RacingOutlineButton("CSV", onClick = {
                ShareAndPrintUtil.shareFileBytes(context, "pelanggan_citra_abadi.csv", "text/csv", ExcelUtil.customersCsv(customers).toByteArray(Charsets.UTF_8))
            }, icon = { Icon(Icons.Rounded.Download, contentDescription = null, modifier = Modifier.size(16.dp)) })
        }
        if (customers.isEmpty()) {
            EmptyState("👤", "Belum ada pelanggan", "Pelanggan juga otomatis tercatat saat transaksi kredit.")
        } else {
            LazyColumn(modifier = Modifier.weight(1f), contentPadding = PaddingValues(bottom = 24.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                items(customers, key = { it.id }) { c ->
                    Surface(color = RacingCard, shape = RoundedCornerShape(14.dp), border = BorderStroke(1.dp, RacingBorder)) {
                        Row(modifier = Modifier.fillMaxWidth().padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Text(c.name, style = MaterialTheme.typography.titleSmall, color = RacingText, fontWeight = FontWeight.Bold)
                                Text("ID: ${c.nip.ifBlank { "-" }} • WA: ${c.phone.ifBlank { "-" }}", style = MaterialTheme.typography.labelSmall, color = RacingCyan)
                                if (c.rek.isNotBlank()) Text("Rek: ${c.rek}", style = MaterialTheme.typography.labelSmall, color = RacingMuted)
                            }
                            IconButton(onClick = { editing = c; showForm = true }) { Icon(Icons.Rounded.Edit, contentDescription = "Edit", tint = RacingOrange, modifier = Modifier.size(18.dp)) }
                            IconButton(onClick = { viewModel.deleteCustomer(c) }) { Icon(Icons.Rounded.Delete, contentDescription = "Hapus", tint = RacingRed, modifier = Modifier.size(18.dp)) }
                        }
                    }
                }
            }
        }
    }

    if (showForm) {
        val init = editing
        var name by remember { mutableStateOf(init?.name.orEmpty()) }
        var nip by remember { mutableStateOf(init?.nip.orEmpty()) }
        var phone by remember { mutableStateOf(init?.phone.orEmpty()) }
        var rek by remember { mutableStateOf(init?.rek.orEmpty()) }
        Dialog(onDismissRequest = { showForm = false }) {
            Surface(color = RacingCard, shape = RoundedCornerShape(18.dp), border = BorderStroke(1.dp, RacingBorder)) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(if (init == null) "Tambah Pelanggan" else "Edit Pelanggan", style = MaterialTheme.typography.titleMedium, color = RacingText, fontWeight = FontWeight.Bold)
                    OutlinedTextField(name, { name = it }, label = { Text("Nama *") }, singleLine = true, colors = racingTextFieldColors(), modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(nip, { nip = it }, label = { Text("NIP / ID") }, singleLine = true, colors = racingTextFieldColors(), modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(phone, { phone = it }, label = { Text("No HP / WA") }, singleLine = true, colors = racingTextFieldColors(), modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(rek, { rek = it }, label = { Text("No Rekening") }, singleLine = true, colors = racingTextFieldColors(), modifier = Modifier.fillMaxWidth())
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        RacingOutlineButton("Batal", onClick = { showForm = false }, modifier = Modifier.weight(1f))
                        RacingButton("Simpan", onClick = {
                            if (name.isNotBlank()) {
                                viewModel.saveCustomer(Customer(init?.id ?: uid("C"), name.trim(), nip.trim(), phone.trim(), rek.trim()), init == null)
                                showForm = false
                            }
                        }, modifier = Modifier.weight(1f))
                    }
                }
            }
        }
    }
}

@Composable
fun SuppliersScreen(viewModel: PosViewModel) {
    val context = LocalContext.current
    val suppliers by viewModel.suppliers.collectAsStateWithLifecycle()
    var editing by remember { mutableStateOf<Supplier?>(null) }
    var showForm by remember { mutableStateOf(false) }

    Column(modifier = Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            RacingButton("Tambah Suplayer", onClick = { editing = null; showForm = true }, icon = { Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(16.dp)) }, modifier = Modifier.weight(1f))
            RacingOutlineButton("CSV", onClick = {
                ShareAndPrintUtil.shareFileBytes(context, "suplayer_citra_abadi.csv", "text/csv", ExcelUtil.suppliersCsv(suppliers).toByteArray(Charsets.UTF_8))
            }, icon = { Icon(Icons.Rounded.Download, contentDescription = null, modifier = Modifier.size(16.dp)) })
        }
        if (suppliers.isEmpty()) {
            EmptyState("🏭", "Belum ada suplayer", "Tambahkan daftar pemasok barang toko Anda.")
        } else {
            LazyColumn(modifier = Modifier.weight(1f), contentPadding = PaddingValues(bottom = 24.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                items(suppliers, key = { it.id }) { s ->
                    Surface(color = RacingCard, shape = RoundedCornerShape(14.dp), border = BorderStroke(1.dp, RacingBorder)) {
                        Row(modifier = Modifier.fillMaxWidth().padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Text(s.name, style = MaterialTheme.typography.titleSmall, color = RacingText, fontWeight = FontWeight.Bold)
                                Text("Telp: ${s.phone.ifBlank { "-" }} • ${s.address.ifBlank { "-" }}", style = MaterialTheme.typography.labelSmall, color = RacingCyan)
                                if (s.note.isNotBlank()) Text(s.note, style = MaterialTheme.typography.labelSmall, color = RacingMuted)
                            }
                            IconButton(onClick = { editing = s; showForm = true }) { Icon(Icons.Rounded.Edit, contentDescription = "Edit", tint = RacingOrange, modifier = Modifier.size(18.dp)) }
                            IconButton(onClick = { viewModel.deleteSupplier(s) }) { Icon(Icons.Rounded.Delete, contentDescription = "Hapus", tint = RacingRed, modifier = Modifier.size(18.dp)) }
                        }
                    }
                }
            }
        }
    }

    if (showForm) {
        val init = editing
        var name by remember { mutableStateOf(init?.name.orEmpty()) }
        var phone by remember { mutableStateOf(init?.phone.orEmpty()) }
        var address by remember { mutableStateOf(init?.address.orEmpty()) }
        var note by remember { mutableStateOf(init?.note.orEmpty()) }
        Dialog(onDismissRequest = { showForm = false }) {
            Surface(color = RacingCard, shape = RoundedCornerShape(18.dp), border = BorderStroke(1.dp, RacingBorder)) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(if (init == null) "Tambah Suplayer" else "Edit Suplayer", style = MaterialTheme.typography.titleMedium, color = RacingText, fontWeight = FontWeight.Bold)
                    OutlinedTextField(name, { name = it }, label = { Text("Nama *") }, singleLine = true, colors = racingTextFieldColors(), modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(phone, { phone = it }, label = { Text("No Telepon / WA") }, singleLine = true, colors = racingTextFieldColors(), modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(address, { address = it }, label = { Text("Alamat") }, singleLine = true, colors = racingTextFieldColors(), modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(note, { note = it }, label = { Text("Catatan") }, singleLine = true, colors = racingTextFieldColors(), modifier = Modifier.fillMaxWidth())
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        RacingOutlineButton("Batal", onClick = { showForm = false }, modifier = Modifier.weight(1f))
                        RacingButton("Simpan", onClick = {
                            if (name.isNotBlank()) {
                                viewModel.saveSupplier(Supplier(init?.id ?: uid("SUP"), name.trim(), phone.trim(), address.trim(), note.trim()), init == null)
                                showForm = false
                            }
                        }, modifier = Modifier.weight(1f))
                    }
                }
            }
        }
    }
}

@Composable
fun CriticalStockScreen(viewModel: PosViewModel) {
    val products by viewModel.products.collectAsStateWithLifecycle()
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val store by viewModel.store.collectAsStateWithLifecycle()
    val threshold = settings.criticalThreshold

    val critical = remember(products, threshold) {
        products.filter { it.stock <= threshold }.sortedBy { it.stock }
    }
    val estKulakan = critical.sumOf { p ->
        val need = (threshold * 2 - p.stock).coerceAtLeast(1L)
        need * p.buyPrice
    }

    Column(modifier = Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            StatCard("Item Kritis (≤$threshold)", "${critical.size}", RacingRed, modifier = Modifier.weight(1f))
            StatCard("Est. Kulakan", fmtRpShort(estKulakan), RacingAmber, modifier = Modifier.weight(1f))
        }
        RacingButton(
            text = "Kirim Daftar Kulakan via WhatsApp",
            onClick = {
                viewModel.openWaShare(
                    WaShareState(
                        title = "Daftar Kulakan Stok Kritis",
                        message = ShareAndPrintUtil.waKulakanMsg(store, critical, threshold)
                    )
                )
            },
            enabled = critical.isNotEmpty(),
            containerColor = WhatsAppGreen,
            contentColor = androidx.compose.ui.graphics.Color.Black,
            icon = { Icon(Icons.Rounded.Share, contentDescription = null, modifier = Modifier.size(16.dp)) },
            modifier = Modifier.fillMaxWidth()
        )
        if (critical.isEmpty()) {
            EmptyState("✅", "Stok aman!", "Tidak ada produk di bawah batas kritis (≤$threshold).")
        } else {
            LazyColumn(modifier = Modifier.weight(1f), contentPadding = PaddingValues(bottom = 24.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                items(critical, key = { it.id }) { p ->
                    val need = (threshold * 2 - p.stock).coerceAtLeast(1L)
                    Surface(color = RacingCard, shape = RoundedCornerShape(14.dp), border = BorderStroke(1.dp, if (p.stock <= 0L) RacingRed else RacingAmber)) {
                        Row(modifier = Modifier.fillMaxWidth().padding(10.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            ProductThumbnail(p.name, p.cat, p.image, Modifier.size(52.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(p.name, style = MaterialTheme.typography.titleSmall, color = RacingText, fontWeight = FontWeight.Bold)
                                Text("Saran pesan: $need pcs • Est. ${fmtRp(need * p.buyPrice)}", style = MaterialTheme.typography.labelSmall, color = RacingCyan)
                                StatusBadge(if (p.stock <= 0L) "HABIS" else "Sisa ${p.stock}", if (p.stock <= 0L) RacingRed else RacingAmber)
                            }
                            RacingOutlineButton("Masuk", onClick = { viewModel.openStockInModal(p) }, icon = { Icon(Icons.Rounded.Inventory2, contentDescription = null, modifier = Modifier.size(15.dp)) })
                        }
                    }
                }
            }
        }
    }
}
