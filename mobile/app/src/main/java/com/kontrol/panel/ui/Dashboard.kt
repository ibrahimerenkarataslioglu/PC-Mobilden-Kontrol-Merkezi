package com.kontrol.panel.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.Computer
import androidx.compose.material.icons.rounded.Memory
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.Storage
import androidx.compose.material.icons.rounded.Thermostat
import androidx.compose.material.icons.rounded.Wifi
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kontrol.panel.core.ConnMode
import com.kontrol.panel.core.Connection
import com.kontrol.panel.ui.components.GlassCard
import com.kontrol.panel.ui.components.Pill
import com.kontrol.panel.ui.components.RingGauge
import com.kontrol.panel.ui.components.SectionTitle
import com.kontrol.panel.ui.components.StatTile
import com.kontrol.panel.ui.components.loadColor
import com.kontrol.panel.ui.components.tempColor
import com.kontrol.panel.ui.theme.Accent
import com.kontrol.panel.ui.theme.Accent2
import com.kontrol.panel.ui.theme.Bg
import com.kontrol.panel.ui.theme.Good
import com.kontrol.panel.ui.theme.Surface1
import com.kontrol.panel.ui.theme.TextPrimary
import com.kontrol.panel.ui.theme.TextSecondary
import com.kontrol.panel.ui.theme.Warn

private fun fmtUptime(sec: Long): String {
    val d = sec / 86400; val h = (sec % 86400) / 3600; val m = (sec % 3600) / 60
    return when {
        d > 0 -> "${d}g ${h}sa"
        h > 0 -> "${h}sa ${m}dk"
        else -> "${m}dk"
    }
}

private fun fmtRate(kbps: Float): String =
    if (kbps >= 1024) String.format("%.1f MB/s", kbps / 1024)
    else String.format("%.0f KB/s", kbps)

@Composable
fun DashboardScreen() {
    val stats by Connection.stats.collectAsState()
    val conn by Connection.state.collectAsState()
    val fresh by Connection.statsFresh.collectAsState()
    val info by Connection.info.collectAsState()

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = androidx.compose.foundation.layout.PaddingValues(
            start = 16.dp, end = 16.dp, top = 12.dp, bottom = 96.dp
        ),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // ---------------------------------------------------------- başlık
        item {
            Box(
                Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(24.dp))
                    .background(
                        Brush.horizontalGradient(
                            listOf(Accent.copy(alpha = 0.16f), Accent2.copy(alpha = 0.14f))
                        )
                    )
                    .padding(16.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        Modifier
                            .size(44.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .background(Surface1),
                        contentAlignment = Alignment.Center
                    ) { Icon(Icons.Rounded.Computer, null, tint = Accent) }
                    Spacer(Modifier.width(12.dp))
                    Column(Modifier.weight(1f)) {
                        Text(
                            info.host.ifEmpty { "Bilgisayarım" },
                            style = MaterialTheme.typography.titleMedium,
                            color = TextPrimary, fontWeight = FontWeight.Bold
                        )
                        Spacer(Modifier.height(4.dp))
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            val (txt, col) = when (conn.mode) {
                                ConnMode.USB -> "USB kablo" to Good
                                ConnMode.LAN -> "Wi-Fi / LAN" to Accent
                                ConnMode.CONNECTING -> "aranıyor…" to Warn
                                ConnMode.OFFLINE -> "bağlı değil" to TextSecondary
                            }
                            Pill(txt, col)
                            Spacer(Modifier.width(8.dp))
                            Text(
                                if (fresh) "• canlı" else "• beklemede",
                                style = MaterialTheme.typography.labelSmall,
                                color = if (fresh) Good else TextSecondary
                            )
                        }
                    }
                    Column(horizontalAlignment = Alignment.End) {
                        Text(
                            "Açık kalma",
                            style = MaterialTheme.typography.labelSmall, color = TextSecondary
                        )
                        Text(
                            fmtUptime(stats.uptime),
                            style = MaterialTheme.typography.titleMedium,
                            color = TextPrimary, fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }

        if (conn.mode == ConnMode.OFFLINE) {
            item {
                GlassCard(Modifier.fillMaxWidth()) {
                    Text("💻 PC'ye henüz bağlanamadı", color = TextPrimary,
                        style = MaterialTheme.typography.titleMedium)
                    Spacer(Modifier.height(8.dp))
                    Text(
                        "1) PC'de 'start_admin.bat' çalıştır\n" +
                            "2) Telefonu USB kablo ile tak (otomatik eşleşir)\n" +
                            "3) Aynı Wi-Fi'daysanız eşleşme otomatik olur",
                        color = TextSecondary, style = MaterialTheme.typography.bodyMedium, lineHeight = 20.sp
                    )
                }
            }
        }

        // ------------------------------------------------------------ halkalar
        item {
            SectionTitle("Anlık")
            Spacer(Modifier.height(6.dp))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                GlassCard(Modifier.weight(1f), gradient = true) {
                    Column(
                        Modifier.fillMaxWidth(),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        RingGauge(
                            value = (stats.fps ?: 0).toFloat(),
                            max = 240f,
                            label = "FPS",
                            unit = "",
                            color = Accent,
                            size = 132.dp,
                            sub = stats.fpsSource ?: (if (fresh) "fps kapat" else "")
                        )
                    }
                }
                GlassCard(Modifier.weight(1f), gradient = true) {
                    Column(
                        Modifier.fillMaxWidth(),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        RingGauge(
                            value = stats.cpuTemp ?: 0f,
                            max = 100f,
                            label = "CPU Sıcaklık",
                            unit = "°",
                            color = tempColor(stats.cpuTemp),
                            size = 132.dp,
                            sub = if (stats.cpuTemp == null) "okunamıyor" else ""
                        )
                    }
                }
            }
        }

        item {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                GlassCard(Modifier.weight(1f)) {
                    Column(
                        Modifier.fillMaxWidth(),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        RingGauge(
                            value = stats.gpuTemp ?: 0f,
                            max = 100f,
                            label = "GPU Sıcaklık",
                            unit = "°",
                            color = tempColor(stats.gpuTemp),
                            size = 120.dp,
                            sub = if (stats.gpuTemp == null) "NVIDIA gerekli" else ""
                        )
                    }
                }
                GlassCard(Modifier.weight(1f)) {
                    Column(
                        Modifier.fillMaxWidth(),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        RingGauge(
                            value = stats.gpu ?: 0f,
                            max = 100f,
                            label = "GPU Kullanım",
                            unit = "%",
                            color = Accent2,
                            size = 120.dp,
                            sub = stats.gpuName.take(18)
                        )
                    }
                }
            }
        }

        // ------------------------------------------------------------ kutular
        item {
            SectionTitle("Kaynaklar")
            Spacer(Modifier.height(6.dp))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Box(Modifier.weight(1f)) {
                    StatTile(
                        label = "İşlemci (CPU)",
                        value = String.format("%.0f", stats.cpu),
                        sub = "%  ${String.format("%.0f", stats.cpuClock)} MHz",
                        progress = stats.cpu,
                        color = loadColor(stats.cpu),
                        icon = "🧠"
                    )
                }
                Box(Modifier.weight(1f)) {
                    StatTile(
                        label = "RAM",
                        value = String.format("%.0f", stats.ram),
                        sub = "%  ${stats.ramUsed}/${stats.ramTotal} GB",
                        progress = stats.ram,
                        color = loadColor(stats.ram),
                        icon = "🗂"
                    )
                }
            }
        }

        item {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Box(Modifier.weight(1f)) {
                    StatTile(
                        label = "Disk (C:)",
                        value = String.format("%.0f", stats.disk),
                        sub = "%  ${stats.diskFree} GB boş",
                        progress = stats.disk,
                        color = loadColor(stats.disk),
                        icon = "💾"
                    )
                }
                Box(Modifier.weight(1f)) {
                    StatTile(
                        label = "İşlem sayısı",
                        value = stats.procs.toString(),
                        sub = "aktif süreç",
                        progress = null,
                        color = Accent2,
                        icon = "⚙️"
                    )
                }
            }
        }

        item {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Box(Modifier.weight(1f)) {
                    StatTile(
                        label = "İndirme",
                        value = fmtRate(stats.netDown),
                        sub = "",
                        progress = null,
                        color = Good,
                        icon = "⬇️"
                    )
                }
                Box(Modifier.weight(1f)) {
                    StatTile(
                        label = "Gönderme",
                        value = fmtRate(stats.netUp),
                        sub = "",
                        progress = null,
                        color = Warn,
                        icon = "⬆️"
                    )
                }
            }
        }

        if (stats.gpuMem != null || stats.battery != null) {
            item {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    if (stats.gpuMem != null) {
                        Box(Modifier.weight(1f)) {
                            StatTile(
                                label = "VRAM",
                                value = String.format("%.0f", stats.gpuMem),
                                sub = "% dolu",
                                progress = stats.gpuMem,
                                color = Accent2, icon = "🎮"
                            )
                        }
                    }
                    if (stats.battery != null) {
                        Box(Modifier.weight(1f)) {
                            StatTile(
                                label = if (stats.charging == true) "Şarj oluyor" else "Batarya",
                                value = String.format("%.0f", stats.battery),
                                sub = "%",
                                progress = stats.battery,
                                color = loadColor(100 - stats.battery!!), icon = "🔋"
                            )
                        }
                    }
                }
            }
        }

        item {
            Spacer(Modifier.height(4.dp))
            GlassCard(Modifier.fillMaxWidth()) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Rounded.Bolt, null, tint = Accent, modifier = Modifier.width(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(
                        "Güncelleme: 1 sn  ·  Sunucu v${info.version.ifEmpty { "1.0" }}  ·  " +
                            if (info.admin) "yetki: yönetici" else "yetki: standart",
                        style = MaterialTheme.typography.labelSmall,
                        color = TextSecondary
                    )
                }
            }
        }
    }
}
