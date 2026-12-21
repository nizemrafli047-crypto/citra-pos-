package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Backspace
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.StoreProfile
import com.example.ui.components.LogoBadge
import com.example.ui.components.racingTextFieldColors
import com.example.ui.theme.RacingBg
import com.example.ui.theme.RacingBorder
import com.example.ui.theme.RacingCard
import com.example.ui.theme.RacingCard2
import com.example.ui.theme.RacingCyan
import com.example.ui.theme.RacingGreen
import com.example.ui.theme.RacingMuted
import com.example.ui.theme.RacingOrange
import com.example.ui.theme.RacingOrangeLight
import com.example.ui.theme.RacingRed
import com.example.ui.theme.RacingText

@Composable
fun PinLoginScreen(
    store: StoreProfile,
    googleEmail: String,
    defaultUsername: String,
    errorMessage: String?,
    onLogin: (username: String, pin: String) -> Unit,
    onClearError: () -> Unit,
    onSignOutGoogle: () -> Unit
) {
    var username by remember(defaultUsername) { mutableStateOf(defaultUsername.ifBlank { "admin" }) }
    var pin by remember { mutableStateOf("") }

    LaunchedEffect(errorMessage) {
        if (!errorMessage.isNullOrBlank()) {
            pin = ""
        }
    }

    fun pushDigit(d: String) {
        onClearError()
        if (pin.length < 6) {
            val next = pin + d
            pin = next
            if (next.length == 6) {
                onLogin(username, next)
            }
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    listOf(RacingBg, Color(0xFF101727), RacingBg)
                )
            )
            .safeDrawingPadding()
            .verticalScroll(rememberScrollState())
            .padding(20.dp),
        contentAlignment = Alignment.Center
    ) {
        Surface(
            modifier = Modifier.widthIn(max = 390.dp).fillMaxWidth(),
            color = RacingCard,
            shape = RoundedCornerShape(24.dp),
            border = BorderStroke(1.dp, RacingBorder)
        ) {
            Column(
                modifier = Modifier.padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                LogoBadge(logoDataUrl = store.logo, size = 60.dp)
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        store.name.uppercase(),
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.Black,
                        color = RacingOrangeLight
                    )
                    Text(
                        "Masukkan PIN Kasir / Admin",
                        style = MaterialTheme.typography.bodySmall,
                        color = RacingMuted
                    )
                }

                // Synced Google account pill
                Surface(
                    color = RacingGreen.copy(alpha = 0.12f),
                    shape = RoundedCornerShape(999.dp),
                    border = BorderStroke(1.dp, RacingGreen.copy(alpha = 0.35f))
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(Icons.Rounded.CheckCircle, contentDescription = null, tint = RacingGreen, modifier = Modifier.size(14.dp))
                        Text(googleEmail.ifBlank { "Akun Google terhubung" }, style = MaterialTheme.typography.labelSmall, color = RacingGreen, maxLines = 1)
                    }
                }

                OutlinedTextField(
                    value = username,
                    onValueChange = { username = it; onClearError() },
                    label = { Text("Username") },
                    leadingIcon = { Icon(Icons.Rounded.Person, contentDescription = null, tint = RacingCyan) },
                    singleLine = true,
                    colors = racingTextFieldColors(),
                    modifier = Modifier.fillMaxWidth().testTag("pin_username_input")
                )

                // Quick user switch pills
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf("admin" to "Admin", "kasir" to "Kasir").forEach { (u, label) ->
                        Surface(
                            onClick = { username = u; onClearError() },
                            color = if (username.equals(u, true)) RacingOrange.copy(alpha = 0.22f) else RacingCard2,
                            shape = RoundedCornerShape(999.dp),
                            border = BorderStroke(1.dp, if (username.equals(u, true)) RacingOrange else RacingBorder)
                        ) {
                            Text(
                                label,
                                modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                                color = if (username.equals(u, true)) RacingOrangeLight else RacingMuted,
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }

                // 6 PIN Dots
                Row(
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.padding(vertical = 4.dp)
                ) {
                    repeat(6) { idx ->
                        val filled = idx < pin.length
                        Box(
                            modifier = Modifier
                                .size(16.dp)
                                .clip(CircleShape)
                                .background(if (filled) RacingOrange else RacingCard2)
                                .border(
                                    1.5.dp,
                                    if (filled) RacingOrangeLight else RacingBorder,
                                    CircleShape
                                )
                        )
                    }
                }

                if (!errorMessage.isNullOrBlank()) {
                    Text(
                        errorMessage,
                        color = RacingRed,
                        style = MaterialTheme.typography.bodySmall,
                        fontWeight = FontWeight.Bold,
                        textAlign = TextAlign.Center
                    )
                }

                // Tactile 3x4 PIN Pad
                val keys = listOf(
                    listOf("1", "2", "3"),
                    listOf("4", "5", "6"),
                    listOf("7", "8", "9"),
                    listOf("C", "0", "⌫")
                )
                Column(verticalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                    keys.forEach { row ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            row.forEach { key ->
                                Surface(
                                    onClick = {
                                        when (key) {
                                            "C" -> { pin = ""; onClearError() }
                                            "⌫" -> if (pin.isNotEmpty()) pin = pin.dropLast(1)
                                            else -> pushDigit(key)
                                        }
                                    },
                                    color = if (key == "C" || key == "⌫") RacingCard2 else RacingBorder.copy(alpha = 0.35f),
                                    shape = RoundedCornerShape(14.dp),
                                    border = BorderStroke(1.dp, RacingBorder),
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(56.dp)
                                        .testTag("pin_key_$key")
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        if (key == "⌫") {
                                            Icon(Icons.AutoMirrored.Rounded.Backspace, contentDescription = "Hapus digit", tint = RacingMuted)
                                        } else {
                                            Text(
                                                text = key,
                                                fontSize = 22.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = if (key == "C") RacingRed else RacingText
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = "Default: admin / 123456  •  kasir / 111111",
                    style = MaterialTheme.typography.labelSmall,
                    color = RacingMuted,
                    textAlign = TextAlign.Center
                )
                TextButton(
                    onClick = onSignOutGoogle,
                    modifier = Modifier.testTag("google_sign_out_from_pin")
                ) {
                    Icon(Icons.AutoMirrored.Rounded.Logout, contentDescription = null, tint = RacingMuted, modifier = Modifier.size(16.dp))
                    Text("  Ganti Akun Google", color = RacingMuted, style = MaterialTheme.typography.labelMedium)
                }
            }
        }
    }
}
