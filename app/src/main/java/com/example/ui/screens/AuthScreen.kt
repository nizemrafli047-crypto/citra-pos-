package com.example.ui.screens

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccountCircle
import androidx.compose.material.icons.rounded.CloudDone
import androidx.compose.material.icons.rounded.OfflineBolt
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.ui.components.LogoBadge
import com.example.ui.components.RacingButton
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
fun AuthScreen(
    isLoading: Boolean,
    errorMessage: String?,
    onGoogleSignIn: () -> Unit
) {
    val inf = rememberInfiniteTransition(label = "glow")
    val angle by inf.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(tween(9000, easing = LinearEasing), RepeatMode.Restart),
        label = "angle"
    )

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.radialGradient(
                    listOf(RacingOrange.copy(alpha = 0.18f), RacingBg, RacingBg)
                )
            )
            .safeDrawingPadding()
            .padding(24.dp),
        contentAlignment = Alignment.Center
    ) {
        Surface(
            modifier = Modifier.widthIn(max = 420.dp).fillMaxWidth(),
            color = RacingCard,
            shape = RoundedCornerShape(24.dp),
            border = BorderStroke(1.dp, RacingBorder)
        ) {
            Column(
                modifier = Modifier.padding(28.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                Box(contentAlignment = Alignment.Center, modifier = Modifier.size(96.dp)) {
                    Box(
                        modifier = Modifier
                            .size(92.dp)
                            .rotate(angle)
                            .clip(CircleShape)
                            .background(
                                Brush.sweepGradient(
                                    listOf(RacingOrange, RacingCyan, Color.Transparent, RacingOrange)
                                )
                            )
                    )
                    Box(
                        modifier = Modifier
                            .size(84.dp)
                            .clip(CircleShape)
                            .background(RacingCard),
                        contentAlignment = Alignment.Center
                    ) {
                        LogoBadge(logoDataUrl = "", size = 62.dp)
                    }
                }

                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = "CITRA ABADI",
                        style = MaterialTheme.typography.headlineMedium,
                        fontWeight = FontWeight.Black,
                        color = RacingOrangeLight
                    )
                    Text(
                        text = "Racing POS • Offline & Cloud Sync",
                        style = MaterialTheme.typography.bodyMedium,
                        color = RacingMuted,
                        textAlign = TextAlign.Center
                    )
                }

                Surface(
                    color = RacingCard2,
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.dp, RacingBorder),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            Icon(Icons.Rounded.CloudDone, contentDescription = null, tint = RacingGreen, modifier = Modifier.size(20.dp))
                            Text("Sinkron otomatis HP, Tablet & Laptop/PC", style = MaterialTheme.typography.bodySmall, color = RacingText)
                        }
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            Icon(Icons.Rounded.OfflineBolt, contentDescription = null, tint = RacingCyan, modifier = Modifier.size(20.dp))
                            Text("Tetap lancar dipakai saat offline", style = MaterialTheme.typography.bodySmall, color = RacingText)
                        }
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            Icon(Icons.Rounded.Security, contentDescription = null, tint = RacingOrange, modifier = Modifier.size(20.dp))
                            Text("Database terenkripsi & terisolasi per akun", style = MaterialTheme.typography.bodySmall, color = RacingText)
                        }
                    }
                }

                if (!errorMessage.isNullOrBlank()) {
                    Text(
                        text = errorMessage,
                        color = RacingRed,
                        style = MaterialTheme.typography.bodySmall,
                        textAlign = TextAlign.Center
                    )
                }

                if (isLoading) {
                    CircularProgressIndicator(color = RacingOrange, modifier = Modifier.size(36.dp))
                    Text("Menghubungkan ke akun Google...", color = RacingMuted, style = MaterialTheme.typography.bodySmall)
                } else {
                    RacingButton(
                        text = "Masuk dengan Google",
                        onClick = onGoogleSignIn,
                        icon = { Icon(Icons.Rounded.AccountCircle, contentDescription = null, modifier = Modifier.size(20.dp)) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(52.dp)
                            .testTag("google_sign_in_button")
                    )
                }

                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = "Login Google mengamankan backup cloud & sinkronisasi antar perangkat toko Anda.",
                    style = MaterialTheme.typography.labelSmall,
                    color = RacingMuted,
                    textAlign = TextAlign.Center
                )
            }
        }
    }
}
