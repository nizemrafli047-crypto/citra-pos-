package com.example.ui.screens

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CloudDone
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.QrCodeScanner
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material.icons.rounded.Sync
import androidx.compose.material.icons.rounded.TableChart
import androidx.compose.material.icons.rounded.UploadFile
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import com.example.data.StaffUser
import com.example.ui.PosViewModel
import com.example.ui.components.LogoBadge
import com.example.ui.components.RacingButton
import com.example.ui.components.RacingOutlineButton
import com.example.ui.components.StatCard
import com.example.ui.components.StatusBadge
import com.example.ui.components.SyncPill
import com.example.ui.components.racingTextFieldColors
import com.example.ui.theme.RacingAmber
import com.example.ui.theme.RacingBorder
import com.example.ui.theme.RacingCard
import com.example.ui.theme.RacingCard2
import com.example.ui.theme.RacingCyan
import com.example.ui.theme.RacingGreen
import com.example.ui.theme.RacingMuted
import com.example.ui.theme.RacingOrange
import com.example.ui.theme.RacingRed
import com.example.ui.theme.RacingText
import com.example.util.ShareAndPrintUtil
import com.example.util.compressUriToDataUrl
import com.example.util.fmtDMillis
import com.example.util.sha256
import com.example.util.uid
import java.nio.charset.StandardCharsets

@Composable
fun SettingsScreen(
    viewModel: PosViewModel,
    onSignOutGoogle: () -> Unit
) {
    val context = LocalContext.current
    val store by viewModel.store.collectAsStateWithLifecycle()
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val staff by viewModel.staff.collectAsStateWithLifecycle()
    val syncStatus by viewModel.syncStatus.collectAsStateWithLifecycle()
    val lastSync by viewModel.lastSyncMillis.collectAsStateWithLifecycle()

    var sName by remember(store.name) { mutableStateOf(store.name) }
    var sAddr by remember(store.address) { mutableStateOf(store.address) }
    var sPhone by remember(store.phone) { mutableStateOf(store.phone) }
    var sFooter by remember(store.footer) { mutableStateOf(store.footer) }
    var sLogo by remember(store.logo) { mutableStateOf(store.logo) }

    var taxText by remember(settings.taxRate) { mutableStateOf(settings.taxRate.toString()) }
    var critText by remember(settings.criticalThreshold) { mutableStateOf(settings.criticalThreshold.toString()) }
    var showAddStaff by remember { mutableStateOf(false) }
    var showPinDialog by remember { mutableStateOf(false) }
    var resetStep by remember { mutableStateOf(0) }

    val logoPicker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) {
            compressUriToDataUrl(context, uri, 256, 70)?.let { sLogo = it }
        }
    }

    val importJsonLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            val json = context.contentResolver.openInputStream(uri)?.use { String(it.readBytes(), StandardCharsets.UTF_8) }
            if (!json.isNullOrBlank()) viewModel.importBackupJson(json)
        }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(bottom = 32.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Cloud Sync Card
        item {
            Surface(color = RacingCard, shape = RoundedCornerShape(16.dp), border = BorderStroke(1.dp, RacingGreen.copy(alpha = 0.4f))) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Icon(Icons.Rounded.CloudDone, contentDescription = null, tint = RacingGreen)
                            Text("Sinkronisasi Cloud & Akun", style = MaterialTheme.typography.titleSmall, color = RacingText, fontWeight = FontWeight.Bold)
                        }
                        SyncPill(syncStatus, { viewModel.forceSync() })
                    }
                    Text("Akun Google: ${viewModel.googleEmail}", style = MaterialTheme.typography.bodySmall, color = RacingCyan)
                    Text(
                        if (lastSync > 0L) "Sinkron terakhir: ${fmtDMillis(lastSync)}" else "Cache lokal aktif (otomatis sinkron saat online).",
                        style = MaterialTheme.typography.labelSmall,
                        color = RacingMuted
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        RacingOutlineButton("Sinkron Sekarang", onClick = { viewModel.forceSync() }, icon = { Icon(Icons.Rounded.Sync, contentDescription = null, modifier = Modifier.size(16.dp)) }, modifier = Modifier.weight(1f))
                        RacingOutlineButton("Keluar Google", onClick = onSignOutGoogle, borderColor = RacingRed, contentColor = RacingRed, icon = { Icon(Icons.AutoMirrored.Rounded.Logout, contentDescription = null, modifier = Modifier.size(16.dp)) }, modifier = Modifier.weight(1f))
                    }
                }
            }
        }

        // Store Profile
        item {
            Surface(color = RacingCard, shape = RoundedCornerShape(16.dp), border = BorderStroke(1.dp, RacingBorder)) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Profil Toko", style = MaterialTheme.typography.titleSmall, color = RacingText, fontWeight = FontWeight.Bold)
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        LogoBadge(sLogo, 58.dp)
                        RacingOutlineButton("Pilih Logo", onClick = { logoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) }, icon = { Icon(Icons.Rounded.PhotoLibrary, contentDescription = null, modifier = Modifier.size(16.dp)) })
                    }
                    OutlinedTextField(sName, { sName = it }, label = { Text("Nama Toko") }, singleLine = true, colors = racingTextFieldColors(), modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(sAddr, { sAddr = it }, label = { Text("Alamat") }, singleLine = true, colors = racingTextFieldColors(), modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(sPhone, { sPhone = it }, label = { Text("No WA / Telepon") }, singleLine = true, colors = racingTextFieldColors(), modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(sFooter, { sFooter = it }, label = { Text("Footer Struk") }, singleLine = true, colors = racingTextFieldColors(), modifier = Modifier.fillMaxWidth())
                    RacingButton("Simpan Profil Toko", onClick = {
                        viewModel.saveStoreProfile(store.copy(name = sName.trim(), address = sAddr.trim(), phone = sPhone.trim(), footer = sFooter.trim(), logo = sLogo))
                    }, icon = { Icon(Icons.Rounded.Save, contentDescription = null, modifier = Modifier.size(16.dp)) }, modifier = Modifier.fillMaxWidth())
                }
            }
        }

        // POS Feature Toggles
        item {
            Surface(color = RacingCard, shape = RoundedCornerShape(16.dp), border = BorderStroke(1.dp, RacingBorder)) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("Fitur Kasir & Struk", style = MaterialTheme.typography.titleSmall, color = RacingText, fontWeight = FontWeight.Bold)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(taxText, { taxText = it }, label = { Text("PPN (%)") }, singleLine = true, colors = racingTextFieldColors(), modifier = Modifier.weight(1f))
                        OutlinedTextField(critText, { critText = it.filter { c -> c.isDigit() } }, label = { Text("Batas Stok Kritis") }, singleLine = true, colors = racingTextFieldColors(), modifier = Modifier.weight(1f))
                    }
                    Row(modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf("r58" to "58mm", "r80" to "80mm", "rA5" to "A5", "rA4" to "A4", "rF4" to "F4").forEach { (f, lbl) ->
                            FilterChip(selected = settings.printFormat == f, onClick = { viewModel.saveAppSettings(settings.copy(printFormat = f)) }, label = { Text(lbl) })
                        }
                    }
                    ToggleRow("Aktifkan Diskon", settings.discountEnabled) { viewModel.saveAppSettings(settings.copy(discountEnabled = it)) }
                    ToggleRow("Aktifkan Kredit / Bon", settings.creditEnabled) { viewModel.saveAppSettings(settings.copy(creditEnabled = it)) }
                    ToggleRow("Aktifkan Harga Grosir", settings.wholesaleEnabled) { viewModel.saveAppSettings(settings.copy(wholesaleEnabled = it)) }
                    ToggleRow("Cetak Otomatis", settings.autoPrint) { viewModel.saveAppSettings(settings.copy(autoPrint = it)) }
                    ToggleRow("Suara Beep Scan", settings.beep) { viewModel.saveAppSettings(settings.copy(beep = it)) }
                    ToggleRow("Arsip Laporan Bulanan Otomatis", settings.autoMonthlyReport) { viewModel.saveAppSettings(settings.copy(autoMonthlyReport = it)) }
                    RacingButton("Simpan PPN & Batas Kritis", onClick = {
                        viewModel.saveAppSettings(
                            settings.copy(
                                taxRate = (taxText.toDoubleOrNull() ?: 0.0).coerceIn(0.0, 100.0),
                                criticalThreshold = (critText.toLongOrNull() ?: 5L).coerceAtLeast(0L)
                            )
                        )
                    }, modifier = Modifier.fillMaxWidth())
                }
            }
        }

        // Staff CRUD & PIN
        item {
            Surface(color = RacingCard, shape = RoundedCornerShape(16.dp), border = BorderStroke(1.dp, RacingBorder)) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text("Akun Kasir / Admin", style = MaterialTheme.typography.titleSmall, color = RacingText, fontWeight = FontWeight.Bold)
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            RacingOutlineButton("Ubah PIN", onClick = { showPinDialog = true })
                            RacingButton("Tambah", onClick = { showAddStaff = true }, icon = { Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(16.dp)) })
                        }
                    }
                    staff.forEach { u ->
                        Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("${u.name} (@${u.username})", color = RacingText, style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Bold)
                                StatusBadge(u.role.uppercase(), if (u.role == "admin") RacingOrange else RacingCyan)
                            }
                            IconButton(onClick = { viewModel.deleteStaff(u) }) {
                                Icon(Icons.Rounded.Delete, contentDescription = "Hapus Akun", tint = RacingRed, modifier = Modifier.size(18.dp))
                            }
                        }
                    }
                }
            }
        }

        // Backup & Reset
        item {
            Surface(color = RacingCard, shape = RoundedCornerShape(16.dp), border = BorderStroke(1.dp, RacingBorder)) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Backup & Reset Data", style = MaterialTheme.typography.titleSmall, color = RacingText, fontWeight = FontWeight.Bold)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        RacingOutlineButton("Export JSON", onClick = {
                            val json = viewModel.buildBackupJson()
                            ShareAndPrintUtil.shareFileBytes(context, "backup_citra_abadi.json", "application/json", json.toByteArray(Charsets.UTF_8))
                        }, icon = { Icon(Icons.Rounded.Download, contentDescription = null, modifier = Modifier.size(16.dp)) }, modifier = Modifier.weight(1f))
                        RacingOutlineButton("Import JSON", onClick = {
                            importJsonLauncher.launch(arrayOf("application/json", "*/*"))
                        }, icon = { Icon(Icons.Rounded.UploadFile, contentDescription = null, modifier = Modifier.size(16.dp)) }, modifier = Modifier.weight(1f))
                    }
                    RacingOutlineButton(
                        "Reset Data ke Default Citra Abadi",
                        onClick = { resetStep = 1 },
                        borderColor = RacingRed,
                        contentColor = RacingRed,
                        icon = { Icon(Icons.Rounded.RestartAlt, contentDescription = null, modifier = Modifier.size(16.dp)) },
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        }
    }

    if (showAddStaff) {
        var uName by remember { mutableStateOf("") }
        var dName by remember { mutableStateOf("") }
        var pin by remember { mutableStateOf("") }
        var role by remember { mutableStateOf("kasir") }
        Dialog(onDismissRequest = { showAddStaff = false }) {
            Surface(color = RacingCard, shape = RoundedCornerShape(18.dp), border = BorderStroke(1.dp, RacingBorder)) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Tambah Akun Staff", style = MaterialTheme.typography.titleMedium, color = RacingText, fontWeight = FontWeight.Bold)
                    OutlinedTextField(uName, { uName = it }, label = { Text("Username *") }, singleLine = true, colors = racingTextFieldColors(), modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(dName, { dName = it }, label = { Text("Nama Lengkap *") }, singleLine = true, colors = racingTextFieldColors(), modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(pin, { if (it.length <= 6) pin = it.filter { c -> c.isDigit() } }, label = { Text("PIN 6 Angka *") }, singleLine = true, colors = racingTextFieldColors(), modifier = Modifier.fillMaxWidth())
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilterChip(selected = role == "kasir", onClick = { role = "kasir" }, label = { Text("Kasir") })
                        FilterChip(selected = role == "admin", onClick = { role = "admin" }, label = { Text("Admin") })
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        RacingOutlineButton("Batal", onClick = { showAddStaff = false }, modifier = Modifier.weight(1f))
                        RacingButton("Simpan", onClick = {
                            if (uName.isNotBlank() && dName.isNotBlank() && pin.length == 6) {
                                viewModel.saveStaff(StaffUser(uid("staff"), uName.trim().lowercase(), dName.trim(), sha256(pin), role), true)
                                showAddStaff = false
                            }
                        }, modifier = Modifier.weight(1f))
                    }
                }
            }
        }
    }

    if (showPinDialog) {
        var oldPin by remember { mutableStateOf("") }
        var newPin by remember { mutableStateOf("") }
        Dialog(onDismissRequest = { showPinDialog = false }) {
            Surface(color = RacingCard, shape = RoundedCornerShape(18.dp), border = BorderStroke(1.dp, RacingBorder)) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Ubah PIN Akun Aktif", style = MaterialTheme.typography.titleMedium, color = RacingText, fontWeight = FontWeight.Bold)
                    OutlinedTextField(oldPin, { if (it.length <= 6) oldPin = it.filter { c -> c.isDigit() } }, label = { Text("PIN Lama") }, singleLine = true, colors = racingTextFieldColors(), modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(newPin, { if (it.length <= 6) newPin = it.filter { c -> c.isDigit() } }, label = { Text("PIN Baru (6 angka)") }, singleLine = true, colors = racingTextFieldColors(), modifier = Modifier.fillMaxWidth())
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        RacingOutlineButton("Batal", onClick = { showPinDialog = false }, modifier = Modifier.weight(1f))
                        RacingButton("Perbarui", onClick = {
                            viewModel.changeCurrentPin(oldPin, newPin) { ok -> if (ok) showPinDialog = false }
                        }, modifier = Modifier.weight(1f))
                    }
                }
            }
        }
    }

    if (resetStep == 1) {
        AlertDialog(
            onDismissRequest = { resetStep = 0 },
            title = { Text("Reset Semua Data?") },
            text = { Text("Semua produk, transaksi, pelanggan, dan laporan di cloud akan dikembalikan ke data awal Citra Abadi.") },
            confirmButton = { TextButton(onClick = { resetStep = 2 }) { Text("Lanjutkan", color = RacingAmber) } },
            dismissButton = { TextButton(onClick = { resetStep = 0 }) { Text("Batal") } }
        )
    } else if (resetStep == 2) {
        AlertDialog(
            onDismissRequest = { resetStep = 0 },
            title = { Text("Konfirmasi Terakhir") },
            text = { Text("Tindakan ini tidak dapat dibatalkan. Pastikan Anda sudah Export Backup JSON jika diperlukan.") },
            confirmButton = { TextButton(onClick = { resetStep = 0; viewModel.resetAllData() }) { Text("YA, RESET", color = RacingRed, fontWeight = FontWeight.Bold) } },
            dismissButton = { TextButton(onClick = { resetStep = 0 }) { Text("Batal") } }
        )
    }
}

@Composable
private fun ToggleRow(label: String, checked: Boolean, onCheckedChange: (Boolean) -> Unit) {
    Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
        Text(label, style = MaterialTheme.typography.bodySmall, color = RacingText)
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}

@Composable
fun SetupScreen(viewModel: PosViewModel) {
    val isOnline by viewModel.isOnline.collectAsStateWithLifecycle()
    val syncStatus by viewModel.syncStatus.collectAsStateWithLifecycle()
    val products by viewModel.products.collectAsStateWithLifecycle()
    val transactions by viewModel.transactions.collectAsStateWithLifecycle()
    val syncLogs by viewModel.syncLogs.collectAsStateWithLifecycle()

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                StatCard("Status Jaringan", if (isOnline) "ONLINE" else "OFFLINE", if (isOnline) RacingGreen else RacingAmber, modifier = Modifier.weight(1f))
                StatCard("Data Lokal+Cloud", "${products.size} brg / ${transactions.size} trx", RacingCyan, modifier = Modifier.weight(1f))
            }
        }

        item {
            Surface(color = RacingCard, shape = RoundedCornerShape(16.dp), border = BorderStroke(1.dp, RacingBorder)) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text("🚀 Akses Multi-Perangkat & Pantau Jarak Jauh", style = MaterialTheme.typography.titleSmall, color = RacingOrange, fontWeight = FontWeight.Bold)
                        SyncPill(syncStatus, { viewModel.forceSync() })
                    }
                    Text("1. Data otomatis tersimpan offline di perangkat ini (Persistent Cache), sehingga kasir tetap lancar tanpa internet.", style = MaterialTheme.typography.bodySmall, color = RacingText)
                    Text("2. Saat terhubung internet, semua transaksi, stok, dan piutang langsung tersinkron otomatis ke database Cloud aman milik akun Google Anda.", style = MaterialTheme.typography.bodySmall, color = RacingText)
                    Text("3. Untuk pantau dari HP lain, Tablet, atau Laptop/PC: buka aplikasi Citra Abadi dan masuk dengan akun Google yang sama (${viewModel.googleEmail}). Semua data langsung tampil real-time!", style = MaterialTheme.typography.bodySmall, color = RacingCyan)
                    Text("4. Untuk rekap Excel di Laptop/PC: gunakan tombol Export Excel (.xlsx) atau CSV di bawah ini lalu buka langsung dengan Microsoft Excel / Google Sheets.", style = MaterialTheme.typography.bodySmall, color = RacingMuted)
                }
            }
        }

        item {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                RacingButton("Import/Export Excel", onClick = { viewModel.setShowExcelImport(true) }, icon = { Icon(Icons.Rounded.TableChart, contentDescription = null, modifier = Modifier.size(16.dp)) }, modifier = Modifier.weight(1f))
                RacingOutlineButton("Tes Kamera Scan", onClick = { viewModel.openScanner() }, icon = { Icon(Icons.Rounded.QrCodeScanner, contentDescription = null, modifier = Modifier.size(16.dp)) }, modifier = Modifier.weight(1f))
            }
        }

        item {
            Surface(color = RacingCard2, shape = RoundedCornerShape(14.dp), border = BorderStroke(1.dp, RacingBorder)) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text("Log Sinkronisasi Real-Time", style = MaterialTheme.typography.labelMedium, color = RacingCyan, fontWeight = FontWeight.Bold)
                    HorizontalDivider(color = RacingBorder, modifier = Modifier.padding(vertical = 4.dp))
                    if (syncLogs.isEmpty()) {
                        Text("Menunggu aktivitas sinkronisasi...", style = MaterialTheme.typography.labelSmall, color = RacingMuted)
                    } else {
                        syncLogs.take(20).forEach { line ->
                            Text(line, style = MaterialTheme.typography.labelSmall, color = RacingMuted)
                        }
                    }
                }
            }
        }
    }
}
