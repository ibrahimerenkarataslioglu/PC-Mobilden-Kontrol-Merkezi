package com.kontrol.panel.ui

import android.content.Intent
import android.net.Uri
import android.provider.Settings
import android.widget.Toast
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Wifi
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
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
import com.kontrol.panel.ui.theme.Good
import com.kontrol.panel.ui.theme.Stroke
import com.kontrol.panel.ui.theme.StrokeSoft
import com.kontrol.panel.ui.theme.Surface2
import com.kontrol.panel.ui.theme.TextPrimary
import com.kontrol.panel.ui.theme.TextSecondary
import com.kontrol.panel.ui.theme.Warn
import com.kontrol.panel.ui.theme.onColor

@Composable
fun SettingsScreen() {
    val context = LocalContext.current
    val conn by Connection.state.collectAsState()
    val info by Connection.info.collectAsState()
    val serverIp by Connection.serverIp.collectAsState()
    val manualIp by Connection.manualIp.collectAsState()
    val haptics by com.kontrol.panel.core.Prefs.haptics.collectAsState()
    val keepAwake by com.kontrol.panel.core.Prefs.awake.collectAsState()
    val themeMode by com.kontrol.panel.core.Prefs.themeMode.collectAsState()

    var ipField by remember(manualIp) { mutableStateOf(manualIp ?: "") }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = androidx.compose.foundation.layout.PaddingValues(
            start = 12.dp, end = 12.dp, top = 10.dp, bottom = 96.dp
        ),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        item {
            SectionTitle("Bağlantı")
            Spacer(Modifier.height(4.dp))
            GlassCard(Modifier.fillMaxWidth(), gradient = true) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Rounded.Wifi, null, tint = Accent)
                    Spacer(Modifier.width(8.dp))
                    Column(Modifier.weight(1f)) {
                        val (t, c) = when (conn.mode) {
                            ConnMode.USB -> "USB kablo ile bağlı" to Good
                            ConnMode.LAN -> "Wi-Fi üzerinden bağlı" to Accent
                            ConnMode.CONNECTING -> "aranıyor…" to Warn
                            ConnMode.OFFLINE -> "bağlı değil" to TextSecondary
                        }
                        Text(t, color = c, style = MaterialTheme.typography.titleMedium)
                        Text(
                            buildString {
                                if (conn.server.isNotEmpty()) append(conn.server)
                                serverIp?.let { append("  ·  PC: ").append(it) }
                            }.ifEmpty { "otomatik eşleşme bekleniyor" },
                            color = TextSecondary, style = MaterialTheme.typography.labelSmall
                        )
                    }
                    OutlinedButton(
                        onClick = { Connection.reconnect() },
                        shape = RoundedCornerShape(12.dp),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp)
                    ) {
                        Icon(Icons.Rounded.Refresh, null, tint = Accent, modifier = Modifier.size(14.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Yenile", color = Accent)
                    }
                }

                Spacer(Modifier.height(8.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Pill("adb", if (info.devices.isNotEmpty()) Good else Warn)
                    Spacer(Modifier.width(8.dp))
                    Text(
                        when {
                            info.devices.isNotEmpty() ->
                                "USB cihaz: ${info.devices.joinToString()} · ${info.adbStatus}"
                            else -> "adb: ${info.adbStatus.ifEmpty { "bekleniyor" }}"
                        },
                        color = TextSecondary, style = MaterialTheme.typography.labelSmall
                    )
                }
                if (info.devices.isNotEmpty()) {
                    Spacer(Modifier.height(4.dp))
                    Text(
                        "Kablo takılı olduğu anda otomatik eşleşme kurulur (adb reverse).",
                        color = Good, style = MaterialTheme.typography.labelSmall, lineHeight = 16.sp
                    )
                }
            }
        }

        // ------------------------------------------------------- elle IP
        item {
            GlassCard(Modifier.fillMaxWidth()) {
                Text("Sunucu adresi (elle)", color = TextPrimary,
                    style = MaterialTheme.typography.titleMedium)
                Spacer(Modifier.height(4.dp))
                Text(
                    "Otomatik bulma çalışmazsa PC'nin yerel IP'sini yaz (örn. 192.168.1.20)",
                    color = TextSecondary, style = MaterialTheme.typography.labelSmall, lineHeight = 16.sp
                )
                Spacer(Modifier.height(6.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    OutlinedTextField(
                        value = ipField,
                        onValueChange = { ipField = it },
                        modifier = Modifier.weight(1f),
                        singleLine = true,
                        placeholder = { Text("192.168.1.20", color = TextSecondary) },
                        shape = RoundedCornerShape(12.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = Accent, unfocusedBorderColor = Stroke,
                            focusedTextColor = TextPrimary, unfocusedTextColor = TextPrimary,
                            cursorColor = Accent
                        )
                    )
                    Spacer(Modifier.width(6.dp))
                    Button(
                        onClick = { Connection.setManualIp(ipField) },
                        shape = RoundedCornerShape(12.dp),
                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = Accent2)
                    ) { Text("Kaydet") }
                }
            }
        }

        // --------------------------------------------------------- tercihler
        item {
            SectionTitle("Tercihler")
            Spacer(Modifier.height(4.dp))
            GlassCard(Modifier.fillMaxWidth()) {
                Text("Tema", color = TextPrimary, style = MaterialTheme.typography.bodyLarge)
                Spacer(Modifier.height(2.dp))
                Text(
                    "Sistem modu telefonun ayarını izler",
                    color = TextSecondary, style = MaterialTheme.typography.labelSmall
                )
                Spacer(Modifier.height(8.dp))
                ThemeSegmentRow(themeMode) { com.kontrol.panel.core.Prefs.setThemeMode(it) }
                Spacer(Modifier.height(12.dp))
                Box(Modifier.fillMaxWidth().height(1.dp).background(StrokeSoft))
                Spacer(Modifier.height(10.dp))
                ToggleRow(
                    title = "Titreşim geri bildirimi",
                    sub = "Butonlarda hafif titreşim",
                    checked = haptics
                ) { com.kontrol.panel.core.Prefs.setHaptics(it) }
                Spacer(Modifier.height(8.dp))
                ToggleRow(
                    title = "Ekranı açık tut",
                    sub = "Panel açıkken telefon uyumasın",
                    checked = keepAwake
                ) { com.kontrol.panel.core.Prefs.setAwake(it) }
            }
        }

        // -------------------------------------------------- launcher ayarı
        item {
            SectionTitle("Launcher Ayarı")
            Spacer(Modifier.height(4.dp))
            GlassCard(Modifier.fillMaxWidth()) {
                Text(
                    "Bu uygulamayı telefonun ana ekranı (launcher) yapmak için:",
                    color = TextPrimary, style = MaterialTheme.typography.bodyMedium
                )
                Spacer(Modifier.height(8.dp))
                Text(
                    "1. Ayarlar → Uygulamalar → Varsayılan uygulamalar\n" +
                        "2. Ana ekran uygulaması → PC Kontrol seç",
                    color = TextSecondary, style = MaterialTheme.typography.bodyMedium, lineHeight = 20.sp
                )
                Spacer(Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    OutlinedButton(
                        onClick = {
                            runCatching {
                                context.startActivity(Intent(Settings.ACTION_SETTINGS))
                            }
                        },
                        shape = RoundedCornerShape(12.dp),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp)
                    ) { Text("Ayarlara git", color = Accent) }
                    OutlinedButton(
                        onClick = {
                            runCatching {
                                val i = Intent(Settings.ACTION_MANAGE_DEFAULT_APPS_SETTINGS)
                                i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                context.startActivity(i)
                            }.onFailure {
                                Toast.makeText(context, "Ayarlar açılamadı", Toast.LENGTH_SHORT).show()
                            }
                        },
                        shape = RoundedCornerShape(12.dp),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp)
                    ) { Text("Varsayılanlar", color = Accent) }
                }
            }
        }

        // ------------------------------------------------- Wake-on-LAN
        item {
            SectionTitle("Bilgisayarı Aç (Wake-on-LAN)")
            Spacer(Modifier.height(4.dp))
            WoLCard()
        }

        // ------------------------------------------------------------- PC
        item {
            SectionTitle("Bilgisayar")
            Spacer(Modifier.height(4.dp))
            GlassCard(Modifier.fillMaxWidth()) {
                InfoRow("Bilgisayar adı", info.host.ifEmpty { "—" })
                InfoRow("Sunucu sürümü", info.version.ifEmpty { "—" })
                InfoRow("Yetki", if (info.admin) "Yönetici" else "Standart")
                InfoRow("FPS kaynağı", info.fpsSource ?: "kapat / bulunamadı")
                InfoRow("Yerel IP", info.ip.ifEmpty { serverIp ?: "—" }, divider = false)
                Spacer(Modifier.height(4.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    OutlinedButton(
                        onClick = {
                            Connection.requestApps(refresh = true)
                            Connection.requestInfo()
                            Toast.makeText(context, "Yenilendi", Toast.LENGTH_SHORT).show()
                        },
                        shape = RoundedCornerShape(12.dp),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp)
                    ) { Text("Listeleri yenile", color = Accent) }
                    OutlinedButton(
                        onClick = {
                            runCatching {
                                val i = Intent(Intent.ACTION_VIEW, Uri.parse("https://github.com"))
                                context.startActivity(i)
                            }
                        },
                        shape = RoundedCornerShape(12.dp),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp)
                    ) { Text("Yardım", color = Accent2) }
                }
            }
        }

        item {
            Row(
                Modifier.fillMaxWidth().padding(top = 2.dp),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(Icons.Rounded.Info, null, tint = TextSecondary, modifier = Modifier.size(12.dp))
                Spacer(Modifier.width(5.dp))
                Text(
                    "PC Kontrol Paneli v1.1.1 · hafif mod · yerel veri",
                    color = TextSecondary, style = MaterialTheme.typography.labelSmall
                )
            }
        }
    }
}

/** Wake-on-LAN ayarları: MAC + isteğe bağlı IP, sihirli paket gönderir. */
@Composable
private fun WoLCard() {
    val context = LocalContext.current
    val info by Connection.info.collectAsState()
    val prefs = remember {
        context.getSharedPreferences("kpnl", android.content.Context.MODE_PRIVATE)
    }
    var mac by remember {
        mutableStateOf(prefs.getString("mac", null) ?: info.mac)
    }
    var ip by remember { mutableStateOf(prefs.getString("wol_ip", null) ?: "") }

    // PC bağlıysa ve kullanıcı elle MAC girmemişse otomatik doldur
    LaunchedEffect(info.mac) {
        if (info.mac.isNotBlank() && prefs.getString("mac", null).isNullOrBlank()) {
            mac = info.mac
        }
    }

    GlassCard(Modifier.fillMaxWidth()) {
        Text(
            "Kapalı bilgisayarı uzaktan aç",
            color = TextPrimary, style = MaterialTheme.typography.titleMedium
        )
        Spacer(Modifier.height(4.dp))
        Text(
            "PC'de BIOS ve ağ kartında “Power on by PCI/Network (Wake-on-LAN)” açık olmalı. " +
                "MAC adresi PC açıkken otomatik gelir.",
            color = TextSecondary, style = MaterialTheme.typography.labelSmall, lineHeight = 17.sp
        )
        Spacer(Modifier.height(6.dp))
        OutlinedTextField(
            value = mac,
            onValueChange = { mac = it },
            label = { Text("MAC adresi", color = TextSecondary) },
            placeholder = { Text("AA:BB:CC:DD:EE:FF", color = TextSecondary) },
            singleLine = true,
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(12.dp),
            colors = OutlinedTextFieldDefaults.colors(
                focusedBorderColor = Accent, unfocusedBorderColor = Stroke,
                focusedTextColor = TextPrimary, unfocusedTextColor = TextPrimary,
                cursorColor = Accent
            )
        )
        Spacer(Modifier.height(6.dp))
        OutlinedTextField(
            value = ip,
            onValueChange = { ip = it },
            label = { Text("PC'nin son IP'si (isteğe bağlı)", color = TextSecondary) },
            placeholder = { Text("192.168.1.20", color = TextSecondary) },
            singleLine = true,
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(12.dp),
            colors = OutlinedTextFieldDefaults.colors(
                focusedBorderColor = Accent, unfocusedBorderColor = Stroke,
                focusedTextColor = TextPrimary, unfocusedTextColor = TextPrimary,
                cursorColor = Accent
            )
        )
        Spacer(Modifier.height(8.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            Button(
                onClick = {
                    prefs.edit().putString("mac", mac.trim()).putString("wol_ip", ip.trim()).apply()
                    Toast.makeText(context, "Kaydedildi", Toast.LENGTH_SHORT).show()
                },
                shape = RoundedCornerShape(12.dp),
                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
                colors = ButtonDefaults.buttonColors(containerColor = Accent2)
            ) { Text("Kaydet") }
            Button(
                onClick = {
                    val ok = WakeOnLan.send(mac, ip)
                    Toast.makeText(
                        context,
                        if (ok) "Açma paketi gönderildi ✅" else "Geçersiz MAC adresi",
                        Toast.LENGTH_SHORT
                    ).show()
                },
                shape = RoundedCornerShape(12.dp),
                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
                colors = ButtonDefaults.buttonColors(containerColor = Good)
            ) { Text("Bilgisayarı Aç", color = Good.onColor()) }
        }
    }
}

@Composable
private fun InfoRow(k: String, v: String, divider: Boolean = true) {
    Column {
        Row(
            Modifier.fillMaxWidth().padding(vertical = 3.dp),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(k, color = TextSecondary, style = MaterialTheme.typography.bodyMedium)
            Text(v, color = TextPrimary, style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.SemiBold)
        }
        if (divider) {
            Box(Modifier.fillMaxWidth().height(1.dp).background(StrokeSoft))
        }
    }
}

/** Sistem / Açık / Koyu üçlü tema seçici segmenti. */
@Composable
private fun ThemeSegmentRow(selected: String, onSelect: (String) -> Unit) {
    val options = listOf(
        "system" to "Sistem",
        "light" to "Açık",
        "dark" to "Koyu",
    )
    Row(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(Surface2)
            .padding(4.dp),
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        options.forEach { (key, label) ->
            val active = selected == key
            Box(
                Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(9.dp))
                    .background(if (active) Accent.copy(alpha = 0.18f) else Color.Transparent)
                    .clickable { onSelect(key) }
                    .padding(vertical = 7.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    label,
                    color = if (active) Accent else TextSecondary,
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = if (active) FontWeight.SemiBold else FontWeight.Normal
                )
            }
        }
    }
}

@Composable
private fun ToggleRow(title: String, sub: String, checked: Boolean, onChange: (Boolean) -> Unit) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f)) {
            Text(title, color = TextPrimary, style = MaterialTheme.typography.bodyLarge)
            Text(sub, color = TextSecondary, style = MaterialTheme.typography.labelSmall)
        }
        Switch(
            checked = checked,
            onCheckedChange = onChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = Accent, checkedTrackColor = Accent.copy(alpha = 0.3f),
                uncheckedThumbColor = TextSecondary, uncheckedTrackColor = Stroke
            )
        )
    }
}
