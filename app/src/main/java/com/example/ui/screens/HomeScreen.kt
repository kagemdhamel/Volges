package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccessibilityNew
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.DoNotDisturbOn
import androidx.compose.material.icons.rounded.Layers
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.Swipe
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.VolumeUp
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.audio.AudioSnapshot
import com.example.data.GestureSettings
import com.example.service.PermissionStatus
import com.example.ui.components.QuickAudioCard
import com.example.ui.components.SectionHeader
import com.example.ui.theme.StatusGreen
import com.example.ui.theme.StatusGreenContainer

@Composable
fun HomeScreen(
    settings: GestureSettings,
    audioSnapshot: AudioSnapshot,
    permissions: PermissionStatus,
    isAccessibilityRunning: Boolean,
    isOverlayServiceRunning: Boolean,
    onOpenSystemVolumePanel: () -> Unit,
    onSetVolume: (Int, Int) -> Unit,
    onSetRingerMode: (Int) -> Unit,
    onOpenAccessibilitySettings: () -> Unit,
    onOpenOverlaySettings: () -> Unit,
    onRequestNotificationPermission: () -> Unit,
    onOpenDndSettings: () -> Unit,
    onToggleOverlayFallback: (Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    val fullActive = (isAccessibilityRunning || permissions.accessibilityEnabled) && settings.masterEnabled
    val fallbackActive = !fullActive && isOverlayServiceRunning && settings.masterEnabled

    Box(modifier = modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 600.dp),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item {
                HeroStatusCard(
                    fullActive = fullActive,
                    fallbackActive = fallbackActive,
                    settings = settings,
                    onOpenSystemVolumePanel = onOpenSystemVolumePanel
                )
            }

            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    HighlightPill(
                        icon = Icons.Rounded.Swipe,
                        label = "${settings.edgeHeightPercent}% Atas Saja",
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.weight(1f)
                    )
                    HighlightPill(
                        icon = Icons.Rounded.Lock,
                        label = if (settings.enableOnLockScreen && fullActive) "Lock Screen Siap" else "Lock Screen",
                        tint = if (settings.enableOnLockScreen && fullActive) StatusGreen else MaterialTheme.colorScheme.tertiary,
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            item {
                SectionHeader(
                    title = "Izin & Aktivasi Layanan",
                    subtitle = "Aktifkan Layanan Aksesibilitas agar gesture membuka panel volume sistem termasuk di Lock Screen"
                )
            }

            item {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    PermissionCard(
                        icon = Icons.Rounded.AccessibilityNew,
                        title = "Layanan Aksesibilitas (Disarankan)",
                        desc = "Mendukung Lock Screen & status bar geser. Hemat daya, tidak membaca teks layar.",
                        granted = fullActive || permissions.accessibilityEnabled,
                        primaryLabel = if (permissions.accessibilityEnabled) "Kelola" else "Aktifkan",
                        onClick = onOpenAccessibilitySettings,
                        testTag = "perm_accessibility_button",
                        recommended = true
                    )

                    PermissionCard(
                        icon = Icons.Rounded.Layers,
                        title = "Mode Overlay Standar (Alternatif)",
                        desc = if (permissions.overlayGranted) {
                            if (isOverlayServiceRunning) "Aktif — tidak muncul di Lock Screen demi aturan Android."
                            else "Izin siap. Ketuk untuk jalankan overlay tanpa Aksesibilitas."
                        } else {
                            "Opsional jika tidak memakai Aksesibilitas (tidak aktif di Lock Screen)."
                        },
                        granted = isOverlayServiceRunning,
                        primaryLabel = when {
                            !permissions.overlayGranted -> "Izinkan"
                            isOverlayServiceRunning -> "Matikan"
                            else -> "Jalankan"
                        },
                        onClick = {
                            if (!permissions.overlayGranted) {
                                onOpenOverlaySettings()
                            } else {
                                onToggleOverlayFallback(!isOverlayServiceRunning)
                            }
                        },
                        testTag = "perm_overlay_button"
                    )

                    if (!permissions.notificationsGranted) {
                        PermissionCard(
                            icon = Icons.Rounded.Notifications,
                            title = "Notifikasi Layanan",
                            desc = "Supaya kontrol cepat panel volume selalu tersedia di layar notifikasi.",
                            granted = false,
                            primaryLabel = "Izinkan",
                            onClick = onRequestNotificationPermission,
                            testTag = "perm_notifications_button"
                        )
                    }

                    PermissionCard(
                        icon = Icons.Rounded.DoNotDisturbOn,
                        title = "Akses Jangan Ganggu (Opsional)",
                        desc = "Memungkinkan tombol Hening (Silent) penuh selain mode Getar & Normal.",
                        granted = permissions.dndPolicyGranted,
                        primaryLabel = if (permissions.dndPolicyGranted) "Aktif" else "Atur",
                        onClick = onOpenDndSettings,
                        testTag = "perm_dnd_button"
                    )
                }
            }

            item {
                SectionHeader(
                    title = "Kontrol Suara Langsung",
                    subtitle = "Atur suara cepat atau alihkan mode dering dari dalam aplikasi"
                )
            }

            item {
                QuickAudioCard(
                    snapshot = audioSnapshot,
                    onSetVolume = onSetVolume,
                    onSetRingerMode = onSetRingerMode
                )
            }

            item {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    shape = MaterialTheme.shapes.medium
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        verticalAlignment = Alignment.Top
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Tune,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.padding(top = 2.dp).size(20.dp)
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Column {
                            Text(
                                text = "Tip: Tile Quick Settings \"Panel Volume\"",
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = "Tarik panel Quick Settings lalu tambahkan tombol Panel Volume sebagai jalan pintas ringan untuk memanggil panel volume bawaan Android.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }

            item {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    shape = MaterialTheme.shapes.medium
                ) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Text(
                            text = "Volges · Kagemdhamel Vibecode",
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "Volges Volume Gesture aplikasi ini berguna untuk kamu yang mengalami kerusakan pada tombol fisik volume pada Android kamu. Aplikasi ini gratis dan semoga bermanfaat.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            item { Spacer(modifier = Modifier.height(12.dp)) }
        }
    }
}

@Composable
private fun HeroStatusCard(
    fullActive: Boolean,
    fallbackActive: Boolean,
    settings: GestureSettings,
    onOpenSystemVolumePanel: () -> Unit
) {
    val statusDotColor = when {
        fullActive -> StatusGreen
        fallbackActive -> MaterialTheme.colorScheme.tertiary
        else -> MaterialTheme.colorScheme.error
    }
    val statusLabel = when {
        fullActive -> "Aktif Penuh · Lock Screen"
        fallbackActive -> "Aktif · Mode Overlay"
        else -> "Siap Diaktifkan"
    }
    val statusDesc = when {
        fullActive -> "Geser ${settings.edgeHeightPercent}% tepi atas ${settings.edgeSide.label.lowercase()} atau status bar untuk membuka panel volume sistem. Navigasi gesture bawah 100% aman."
        fallbackActive -> "Gesture aktif di atas aplikasi. Aktifkan Aksesibilitas agar ikut berjalan di Lock Screen."
        else -> "Langsung memakai panel volume bawaan Android agar lebih ringan dan hemat baterai."
    }

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(26.dp))
            .background(Color(0xFF0F171D))
    ) {
        Image(
            painter = painterResource(id = R.drawable.hero_soundwave_1798519587598),
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = Modifier.matchParentSize()
        )
        Box(
            modifier = Modifier
                .matchParentSize()
                .background(
                    Brush.horizontalGradient(
                        0f to Color(0xEC0C141A),
                        0.68f to Color(0xCC0C141A),
                        1f to Color(0x660C141A)
                    )
                )
        )

        Column(modifier = Modifier.padding(18.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(10.dp)
                        .clip(CircleShape)
                        .background(statusDotColor)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = statusLabel,
                    style = MaterialTheme.typography.labelLarge,
                    color = statusDotColor
                )
            }

            Spacer(modifier = Modifier.height(10.dp))
            Text(
                text = "Volges",
                style = MaterialTheme.typography.headlineMedium,
                color = Color(0xFFF2F7FA),
                fontWeight = FontWeight.Bold
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = statusDesc,
                style = MaterialTheme.typography.bodyMedium,
                color = Color(0xFFB5C7D4)
            )

            Spacer(modifier = Modifier.height(16.dp))
            Button(
                onClick = onOpenSystemVolumePanel,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("hero_system_panel_button"),
                colors = ButtonDefaults.buttonColors(
                    containerColor = Color(0xFF00D1B2),
                    contentColor = Color(0xFF002821)
                ),
                shape = RoundedCornerShape(14.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.VolumeUp,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text("Buka Panel Volume Sistem", style = MaterialTheme.typography.labelLarge)
            }
        }
    }
}

@Composable
private fun HighlightPill(
    icon: ImageVector,
    label: String,
    tint: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        color = MaterialTheme.colorScheme.surfaceContainer,
        shape = RoundedCornerShape(14.dp),
        border = BorderStroke(1.dp, tint.copy(alpha = 0.25f))
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = tint,
                modifier = Modifier.size(16.dp)
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1
            )
        }
    }
}

@Composable
private fun PermissionCard(
    icon: ImageVector,
    title: String,
    desc: String,
    granted: Boolean,
    primaryLabel: String,
    onClick: () -> Unit,
    testTag: String,
    recommended: Boolean = false
) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clip(MaterialTheme.shapes.medium)
            .clickable(onClick = onClick)
            .testTag(testTag),
        color = MaterialTheme.colorScheme.surfaceContainer,
        shape = MaterialTheme.shapes.medium,
        border = if (recommended && !granted) {
            BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.45f))
        } else null
    ) {
        Row(
            modifier = Modifier.padding(14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(42.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(
                        if (granted) StatusGreenContainer
                        else MaterialTheme.colorScheme.surfaceContainerHigh
                    ),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = if (granted) Icons.Rounded.CheckCircle else icon,
                    contentDescription = null,
                    tint = if (granted) StatusGreen else MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(22.dp)
                )
            }
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = desc,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Spacer(modifier = Modifier.width(8.dp))
            Surface(
                color = if (granted) StatusGreenContainer else MaterialTheme.colorScheme.primaryContainer,
                shape = RoundedCornerShape(12.dp)
            ) {
                Text(
                    text = primaryLabel,
                    style = MaterialTheme.typography.labelLarge,
                    color = if (granted) StatusGreen else MaterialTheme.colorScheme.onPrimaryContainer,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                )
            }
        }
    }
}
