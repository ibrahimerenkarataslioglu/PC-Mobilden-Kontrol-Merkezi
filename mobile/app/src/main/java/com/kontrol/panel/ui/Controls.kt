package com.kontrol.panel.ui

import android.content.Context
import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material.icons.rounded.Link
import androidx.compose.material.icons.rounded.VolumeUp
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kontrol.panel.core.ConnMode
import com.kontrol.panel.core.Connection
import com.kontrol.panel.core.WakeOnLan
import com.kontrol.panel.ui.components.GlassCard
import com.kontrol.panel.ui.components.Pill
import com.kontrol.panel.ui.components.SectionTitle
import com.kontrol.panel.ui.theme.Accent
import com.kontrol.panel.ui.theme.Accent2
import com.kontrol.panel.ui.theme.Bad
import com.kontrol.panel.ui.theme.Good
import com.kontrol.panel.ui.theme.Stroke
import com.kontrol.panel.ui.theme.Surface1
import com.kontrol.panel.ui.theme.TextPrimary
import com.kontrol.panel.ui.theme.TextSecondary
import com.kontrol.panel.ui.theme.Warn
import com.kontrol.panel.ui.theme.onColor

private data class PowerAction(
    val key: String,
    val title: String,
    val icon: String,
    val color: Color,
    val confirm: String
)

// Tema renkleri CompositionLocal'den geldiği için composable erişimle okunur.
private val POWERS: List<PowerAction> @Composable get() = listOf(
    PowerAction("shutdown", "Kapat", "⏻", Bad, "Bilgisayar 3 saniye içinde kapatılacak. Emin misin?"),
    PowerAction("restart", "Yeniden Başlat", "⟳", Accent2, "Bilgisayar yeniden başlatılacak. Emin misin?"),
    PowerAction("sleep", "Uyku", "🌙", Accent, "Bilgisayar uyku moduna alınacak."),
    PowerAction("hibernate", "Hazırda Beklet", "💤", Accent, "Bilgisayar diske yazıp kapanacak."),
    PowerAction("lock", "Kilit", "🔒", Good, "Oturum kilitlenecek."),
    PowerAction("monitoroff", "Ekranı Kapat", "🖥", Accent, "Monitör kapatılacak (PC çalışmaya devam eder)."),
    PowerAction("logoff", "Oturumu Kapat", "⇥", Bad, "Kullanıcı oturumu kapatılacak."),
    PowerAction("cancel", "İptal", "✕", Warn, "Bekleyen kapatma/restart komutu iptal edilir."),
    PowerAction("wol", "Bilgisayarı Aç", "🔌", Good, ""),
)

@Composable
fun ControlsScreen() {
    val context = LocalContext.current
    val info by Connection.info.collectAsState()
    val apps by Connection.apps.collectAsState()
    val bright by Connection.localBrightness.collectAsState()
    val volume by Connection.localVolume.collectAsState()
    val muted by Connection.localMuted.collectAsState()
    val conn by Connection.state.collectAsState()

    var pending by remember { mutableStateOf<PowerAction?>(null) }
    var query by remember { mutableStateOf("") }
    var target by remember { mutableStateOf("") }
    var clipboardText by remember { mutableStateOf("") }

    // Slider'lar sürükleme sırasında yalnızca yerelde güncellenir;
    // bırakınca tek mesaj gider (trafiği ve PC'de PowerShell çağrısını azaltır)
    var briLocal by remember { mutableStateOf(bright ?: 50) }
    var volLocal by remember { mutableStateOf(volume ?: 50) }
    LaunchedEffect(bright) { bright?.let { briLocal = it } }
    LaunchedEffect(volume) { volume?.let { volLocal = it } }

    // ses / parlaklık ilk değerlerini iste
    LaunchedEffect(conn.mode) {
        if (conn.mode.name != "OFFLINE") {
            Connection.requestVolume()
            Connection.requestBrightness()
            Connection.requestApps()
        }
    }

    val filtered = remember(apps, query) {
        if (query.isBlank()) apps else apps.filter {
            it.name.contains(query, ignoreCase = true)
        }.take(80)
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = androidx.compose.foundation.layout.PaddingValues(
            start = 12.dp, end = 12.dp, top = 10.dp, bottom = 96.dp
        ),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        // -------------------------------------------------------- güç
        item {
            SectionTitle("Güç Kontrolü")
            Spacer(Modifier.height(4.dp))
            Column(verticalArrangement = Arrangement.spacedBy(7.dp)) {
                POWERS.chunked(2).forEach { row ->
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                        row.forEach { a ->
                            Box(Modifier.weight(1f)) {
                                if (a.key == "wol") {
                                    PowerButton(a) { wakePc(context) }
                                } else {
                                    PowerButton(a) { pending = a }
                                }
                            }
                        }
                        if (row.size == 1) Spacer(Modifier.weight(1f))
                    }
                }
            }
        }

        // ---------------------------------------------------- parlaklık
        item {
            SectionTitle("Parlaklık & Ses")
            Spacer(Modifier.height(4.dp))
            GlassCard(Modifier.fillMaxWidth()) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("☀️", fontSize = 16.sp)
                    Spacer(Modifier.width(8.dp))
                    Text(
                        "Parlaklık",
                        style = MaterialTheme.typography.titleMedium,
                        color = TextPrimary
                    )
                    Spacer(Modifier.weight(1f))
                    Text(
                        if (bright == null) "—" else "$briLocal%",
                        style = MaterialTheme.typography.titleMedium,
                        color = Accent, fontWeight = FontWeight.Bold
                    )
                }
                if (bright == null) {
                    Spacer(Modifier.height(4.dp))
                    Text(
                        "Parlaklık PC'de yönetici izniyle çalışır (start_admin.bat).",
                        style = MaterialTheme.typography.labelSmall, color = TextSecondary
                    )
                } else {
                    Spacer(Modifier.height(2.dp))
                    Slider(
                        value = briLocal.toFloat(),
                        onValueChange = { briLocal = it.toInt() },
                        onValueChangeFinished = { Connection.setBrightness(briLocal) },
                        valueRange = 1f..100f,
                        colors = SliderDefaults.colors(
                            thumbColor = Accent,
                            activeTrackColor = Accent,
                            inactiveTrackColor = Stroke
                        )
                    )
                }

                Spacer(Modifier.height(10.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Rounded.VolumeUp, null, tint = Accent2)
                    Spacer(Modifier.width(8.dp))
                    Text(
                        "Ses",
                        style = MaterialTheme.typography.titleMedium, color = TextPrimary
                    )
                    Spacer(Modifier.weight(1f))
                    if (muted) Pill("sessiz", Bad) else Spacer(Modifier.width(1.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(
                        if (volume == null) "—" else "$volLocal%",
                        style = MaterialTheme.typography.titleMedium,
                        color = Accent2, fontWeight = FontWeight.Bold
                    )
                }
                Slider(
                    value = volLocal.toFloat(),
                    onValueChange = { volLocal = it.toInt() },
                    onValueChangeFinished = { Connection.setVolume(volLocal) },
                    valueRange = 0f..100f,
                    colors = SliderDefaults.colors(
                        thumbColor = Accent2,
                        activeTrackColor = Accent2,
                        inactiveTrackColor = Stroke
                    )
                )
                Row(
                    Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    MiniBtn("⏮") { Connection.send("media", "key" to "prev") }
                    MiniBtn(if (muted) "🔇" else "🔊") { Connection.toggleMute() }
                    MiniBtn("⏯") { Connection.send("media", "key" to "play") }
                    MiniBtn("⏭") { Connection.send("media", "key" to "next") }
                    Spacer(Modifier.weight(1f))
                    Text(
                        "ses % +/− tuşları da çalışır".uppercase(),
                        style = MaterialTheme.typography.labelSmall, color = TextSecondary
                    )
                }
            }
        }

        // ------------------------------------------------------- PC'de aç
        item {
            SectionTitle("PC'de Aç")
            Spacer(Modifier.height(4.dp))
            GlassCard(Modifier.fillMaxWidth()) {
                OutlinedTextField(
                    value = target,
                    onValueChange = { target = it },
                    placeholder = { Text("https://…  veya  C:\\klasör", color = TextSecondary) },
                    singleLine = true,
                    leadingIcon = { Icon(Icons.Rounded.Link, null, tint = Accent) },
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp),
                    colors = fieldColors()
                )
                Spacer(Modifier.height(4.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Button(
                        onClick = {
                            Connection.send("open", "target" to target)
                            Toast.makeText(context, "Gönderildi", Toast.LENGTH_SHORT).show()
                        },
                        enabled = target.isNotBlank() && conn.mode.name != "OFFLINE",
                        shape = RoundedCornerShape(12.dp),
                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = Accent)
                    ) { Text("PC'de aç") }
                    OutlinedTextField(
                        value = clipboardText,
                        onValueChange = { clipboardText = it },
                        placeholder = { Text("panoya kopyalanacak metin", color = TextSecondary) },
                        singleLine = true,
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(12.dp),
                        colors = fieldColors()
                    )
                    Button(
                        onClick = {
                            Connection.send("clipboard", "text" to clipboardText)
                            clipboardText = ""
                        },
                        enabled = clipboardText.isNotBlank() && conn.mode.name != "OFFLINE",
                        shape = RoundedCornerShape(12.dp),
                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = Accent2)
                    ) { Text("Kopyala") }
                }
            }
        }

        // ------------------------------------------------------- uygulamalar
        item {
            SectionTitle("PC Uygulamaları", trailing = {
                TextButton(onClick = { Connection.requestApps(refresh = true) }) {
                    Text("Yenile", color = Accent, style = MaterialTheme.typography.labelLarge)
                }
            })
            Spacer(Modifier.height(4.dp))
            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                placeholder = { Text("Uygulama ara…", color = TextSecondary) },
                singleLine = true,
                leadingIcon = { Icon(Icons.Rounded.Apps, null, tint = Accent) },
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp),
                colors = fieldColors()
            )
        }

        if (filtered.isEmpty()) {
            item {
                GlassCard(Modifier.fillMaxWidth()) {
                    Text(
                        if (apps.isEmpty())
                            "Uygulama listesi alınıyor… (PC bağlantısını kontrol et)"
                        else "Eşleşen uygulama yok.",
                        color = TextSecondary, style = MaterialTheme.typography.bodyMedium
                    )
                }
            }
        } else {
            items(filtered.size, key = { filtered[it].path }) { i ->
                val app = filtered[i]
                GlassCard(Modifier.fillMaxWidth()) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .clickable {
                                Connection.send("launch", "target" to app.path)
                                Toast.makeText(context, "${app.name} başlatıldı", Toast.LENGTH_SHORT).show()
                            }
                            .padding(vertical = 2.dp)
                    ) {
                        Column(Modifier.weight(1f)) {
                            Text(
                                app.name,
                                color = TextPrimary,
                                style = MaterialTheme.typography.bodyLarge
                            )
                            Text(
                                app.path.takeLast(58),
                                color = TextSecondary,
                                style = MaterialTheme.typography.labelSmall,
                                maxLines = 1
                            )
                        }
                        Text("▶", color = Accent, fontSize = 12.sp)
                    }
                }
            }
        }
    }

    // ------------------------------------------------------- onay diyaloğu
    pending?.let { a ->
        AlertDialog(
            onDismissRequest = { pending = null },
            containerColor = Surface1,
            title = { Text(a.title, color = TextPrimary) },
            text = { Text(a.confirm, color = TextSecondary) },
            confirmButton = {
                Button(
                    onClick = {
                        Connection.send(a.key)
                        pending = null
                        Toast.makeText(context, "${a.title} gönderildi", Toast.LENGTH_SHORT).show()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = a.color)
                ) { Text("Evet, gönder", color = a.color.onColor()) }
            },
            dismissButton = {
                TextButton(onClick = { pending = null }) { Text("Vazgeç", color = TextSecondary) }
            }
        )
    }
}

@Composable
private fun fieldColors() = OutlinedTextFieldDefaults.colors(
    focusedContainerColor = Color.Transparent,
    unfocusedContainerColor = Color.Transparent,
    disabledContainerColor = Color.Transparent,
    focusedBorderColor = Accent,
    unfocusedBorderColor = Stroke,
    focusedTextColor = TextPrimary,
    unfocusedTextColor = TextPrimary,
    cursorColor = Accent,
    focusedLeadingIconColor = Accent,
    unfocusedLeadingIconColor = TextSecondary
)

/** Kapalı bilgisayarı açmak için Wake-on-LAN sihirli paketi gönderir. */
private fun wakePc(context: Context) {
    val prefs = context.getSharedPreferences("kpnl", Context.MODE_PRIVATE)
    val savedMac = prefs.getString("mac", null)?.takeIf { it.isNotBlank() }
    val mac = savedMac ?: Connection.info.value.mac
    if (!WakeOnLan.isValid(mac)) {
        Toast.makeText(
            context,
            "MAC adresi yok — Ayarlar sekmesinden gir (PC açıkken otomatik gelir)",
            Toast.LENGTH_LONG
        ).show()
        return
    }
    val target = prefs.getString("wol_ip", null) ?: ""
    val ok = WakeOnLan.send(mac, target)
    Toast.makeText(
        context,
        if (ok) "Açma paketi gönderildi · $mac" else "Paket gönderilemedi",
        Toast.LENGTH_SHORT
    ).show()
}

@Composable
private fun PowerButton(a: PowerAction, onClick: () -> Unit) {
    Row(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(Surface1)
            .border(1.dp, a.color.copy(alpha = 0.35f), RoundedCornerShape(12.dp))
            .clickable(onClick = onClick)
            .padding(vertical = 10.dp),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(a.icon, fontSize = 16.sp, color = a.color)
        Spacer(Modifier.width(8.dp))
        Text(a.title, color = TextPrimary, style = MaterialTheme.typography.labelLarge)
    }
}

@Composable
private fun MiniBtn(icon: String, onClick: () -> Unit) {
    Box(
        Modifier
            .size(38.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(Surface1)
            .border(1.dp, Stroke, RoundedCornerShape(12.dp))
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) { Text(icon, fontSize = 15.sp) }
}
