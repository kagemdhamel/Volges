package com.example.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.PowerSettingsNew
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material.icons.rounded.Restore
import androidx.compose.material.icons.rounded.ScreenRotation
import androidx.compose.material.icons.rounded.Swipe
import androidx.compose.material.icons.rounded.SwipeLeft
import androidx.compose.material.icons.rounded.Vibration
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.data.EdgeSide
import com.example.data.EdgeSwipeAction
import com.example.data.GestureSettings
import com.example.data.ScrubTargetStream
import com.example.data.StatusBarAction
import com.example.ui.components.PhoneZoneVisualizer
import com.example.ui.components.SectionHeader
import com.example.ui.components.SegmentedOptionRow
import com.example.ui.components.SettingSliderRow
import com.example.ui.components.SettingSwitchRow
import kotlin.math.roundToInt

@Composable
fun GestureScreen(
    settings: GestureSettings,
    onUpdate: ((GestureSettings) -> GestureSettings) -> Unit,
    onResetDefaults: () -> Unit,
    modifier: Modifier = Modifier
) {
    Box(modifier = modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 600.dp),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                PhoneZoneVisualizer(settings = settings)
            }

            item {
                SettingSwitchRow(
                    icon = Icons.Rounded.PowerSettingsNew,
                    title = "Aktifkan Semua Gesture Volume",
                    subtitle = "Saklar utama untuk area swipe tepi atas & status bar",
                    checked = settings.masterEnabled,
                    onCheckedChange = { checked -> onUpdate { it.copy(masterEnabled = checked) } },
                    testTag = "switch_master_enabled"
                )
            }

            item {
                SectionHeader(
                    title = "Gesture Tepi Atas (Bebas Bentrok)",
                    subtitle = "Memanggil panel volume bawaan Android. 70% bagian bawah tetap milik gesture kembali"
                )
            }

            item {
                SettingSwitchRow(
                    icon = Icons.Rounded.Swipe,
                    title = "Swipe Tepi Atas",
                    subtitle = "Aktifkan zona sentuh tipis di sisi atas layar",
                    checked = settings.edgeEnabled,
                    enabled = settings.masterEnabled,
                    onCheckedChange = { checked -> onUpdate { it.copy(edgeEnabled = checked) } },
                    testTag = "switch_edge_enabled"
                )
            }

            item {
                SegmentedOptionRow(
                    options = listOf(
                        EdgeSide.LEFT to "Kiri",
                        EdgeSide.RIGHT to "Kanan",
                        EdgeSide.BOTH to "Kiri & Kanan"
                    ),
                    selected = settings.edgeSide,
                    onSelect = { side -> onUpdate { it.copy(edgeSide = side) } },
                    testTagPrefix = "edge_side"
                )
            }

            item {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    SettingSliderRow(
                        title = "Tinggi Area Swipe Atas",
                        subtitle = "Dibatasi maksimal 35% agar navigasi kembali bawah aman",
                        valueLabel = "${settings.edgeHeightPercent}%",
                        value = settings.edgeHeightPercent.toFloat(),
                        valueRange = 15f..35f,
                        steps = 19,
                        onValueChange = { v -> onUpdate { it.copy(edgeHeightPercent = v.roundToInt()) } },
                        testTag = "slider_edge_height"
                    )
                    SettingSliderRow(
                        title = "Lebar Area Sentuh Tepi",
                        subtitle = "Semakin besar semakin mudah digeser, tetap tipis",
                        valueLabel = "${settings.edgeWidthDp} dp",
                        value = settings.edgeWidthDp.toFloat(),
                        valueRange = 12f..30f,
                        steps = 17,
                        onValueChange = { v -> onUpdate { it.copy(edgeWidthDp = v.roundToInt()) } },
                        testTag = "slider_edge_width"
                    )
                    SettingSliderRow(
                        title = "Jarak dari Atas Layar",
                        subtitle = "Hindari sudut melengkung / ikon status bar",
                        valueLabel = "${settings.edgeTopOffsetDp} dp",
                        value = settings.edgeTopOffsetDp.toFloat(),
                        valueRange = 16f..110f,
                        onValueChange = { v -> onUpdate { it.copy(edgeTopOffsetDp = v.roundToInt()) } },
                        testTag = "slider_edge_offset"
                    )
                    SettingSliderRow(
                        title = "Transparansi Garis Indikator",
                        subtitle = "Geser ke 0% jika ingin benar-benar tidak terlihat",
                        valueLabel = "${(settings.edgeIndicatorAlpha * 100).roundToInt()}%",
                        value = settings.edgeIndicatorAlpha,
                        valueRange = 0f..1f,
                        onValueChange = { v -> onUpdate { it.copy(edgeIndicatorAlpha = v) } },
                        testTag = "slider_indicator_alpha"
                    )
                }
            }

            item {
                SegmentedOptionRow(
                    options = listOf(
                        EdgeSwipeAction.OPEN_PANEL to "Panel Sistem",
                        EdgeSwipeAction.DIRECT_SCRUB to "Atur Langsung"
                    ),
                    selected = settings.edgeSwipeAction,
                    onSelect = { act -> onUpdate { it.copy(edgeSwipeAction = act) } },
                    testTagPrefix = "edge_action"
                )
            }

            item {
                Spacer(modifier = Modifier.height(4.dp))
                SectionHeader(
                    title = "Gesture Alternatif Status Bar",
                    subtitle = "Geser kiri (kurangi) atau kanan (tambah) suara langsung di baris jam/baterai paling atas"
                )
            }

            item {
                SettingSwitchRow(
                    icon = Icons.Rounded.SwipeLeft,
                    title = "Geser Status Bar ↔",
                    subtitle = "Paling nyaman & nol bentrok dengan navigasi gesture",
                    checked = settings.statusBarEnabled,
                    enabled = settings.masterEnabled,
                    onCheckedChange = { checked -> onUpdate { it.copy(statusBarEnabled = checked) } },
                    testTag = "switch_statusbar_enabled"
                )
            }

            item {
                SegmentedOptionRow(
                    options = listOf(
                        StatusBarAction.SCRUB_VOLUME to "Atur Suara",
                        StatusBarAction.OPEN_PANEL to "Panel Sistem"
                    ),
                    selected = settings.statusBarAction,
                    onSelect = { act -> onUpdate { it.copy(statusBarAction = act) } },
                    testTagPrefix = "statusbar_action"
                )
            }

            item {
                SegmentedOptionRow(
                    options = listOf(
                        ScrubTargetStream.MEDIA to "Media",
                        ScrubTargetStream.RING to "Dering",
                        ScrubTargetStream.AUTO to "Otomatis"
                    ),
                    selected = settings.statusBarTargetStream,
                    onSelect = { stream -> onUpdate { it.copy(statusBarTargetStream = stream) } },
                    testTagPrefix = "scrub_stream"
                )
            }

            item {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    SettingSliderRow(
                        title = "Sensitivitas Geser Status Bar",
                        valueLabel = "${String.format("%.1f", settings.statusBarSensitivity)}x",
                        value = settings.statusBarSensitivity,
                        valueRange = 0.5f..2.0f,
                        onValueChange = { v -> onUpdate { it.copy(statusBarSensitivity = v) } },
                        testTag = "slider_statusbar_sens"
                    )
                    SettingSwitchRow(
                        icon = Icons.Rounded.Visibility,
                        title = "Tampilkan Panel Sistem Saat Geser",
                        subtitle = "Munculkan slider volume bawaan Android ketika menggeser volume",
                        checked = settings.statusBarShowSystemUi,
                        enabled = settings.statusBarEnabled,
                        onCheckedChange = { checked -> onUpdate { it.copy(statusBarShowSystemUi = checked) } },
                        testTag = "switch_statusbar_system_ui"
                    )
                    SettingSwitchRow(
                        icon = Icons.Rounded.NotificationsActive,
                        title = "Teruskan Tarikan ke Bawah",
                        subtitle = "Tetap bisa membuka panel notifikasi saat menarik lurus ke bawah di status bar",
                        checked = settings.statusBarPullDownNotifications,
                        enabled = settings.statusBarEnabled,
                        onCheckedChange = { checked -> onUpdate { it.copy(statusBarPullDownNotifications = checked) } },
                        testTag = "switch_statusbar_notif_forward"
                    )
                }
            }

            item {
                Spacer(modifier = Modifier.height(4.dp))
                SectionHeader(
                    title = "Lock Screen & Perilaku",
                    subtitle = "Kontrol kapan gesture aktif agar tetap aman saat layar terkunci atau bermain game"
                )
            }

            item {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    SettingSwitchRow(
                        icon = Icons.Rounded.Lock,
                        title = "Aktif di Lock Screen",
                        subtitle = "Membutuhkan Layanan Aksesibilitas agar gesture jalan di atas layar kunci",
                        checked = settings.enableOnLockScreen,
                        onCheckedChange = { checked -> onUpdate { it.copy(enableOnLockScreen = checked) } },
                        testTag = "switch_lockscreen_enabled"
                    )
                    SettingSwitchRow(
                        icon = Icons.Rounded.ScreenRotation,
                        title = "Nonaktif Saat Layar Mendatar",
                        subtitle = "Mencegah salah sentuh saat menonton video penuh atau bermain game",
                        checked = settings.disableInLandscape,
                        onCheckedChange = { checked -> onUpdate { it.copy(disableInLandscape = checked) } },
                        testTag = "switch_disable_landscape"
                    )
                    SettingSwitchRow(
                        icon = Icons.Rounded.Vibration,
                        title = "Umpan Balik Getar Halus",
                        subtitle = "Bergetar lembut tiap perubahan level volume atau saat panel muncul",
                        checked = settings.hapticFeedback,
                        onCheckedChange = { checked -> onUpdate { it.copy(hapticFeedback = checked) } },
                        testTag = "switch_haptic"
                    )
                    SettingSwitchRow(
                        icon = Icons.Rounded.RestartAlt,
                        title = "Otomatis Jalan Setelah Restart",
                        subtitle = "Mulai ulang mode overlay cadangan saat HP dinyalakan kembali",
                        checked = settings.startOnBoot,
                        onCheckedChange = { checked -> onUpdate { it.copy(startOnBoot = checked) } },
                        testTag = "switch_boot_start"
                    )
                }
            }

            item {
                OutlinedButton(
                    onClick = onResetDefaults,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("reset_defaults_button"),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Restore,
                        contentDescription = null
                    )
                    Text(
                        text = "  Kembalikan Pengaturan Bawaan",
                        style = MaterialTheme.typography.labelLarge
                    )
                }
            }

            item { Spacer(modifier = Modifier.height(14.dp)) }
        }
    }
}
