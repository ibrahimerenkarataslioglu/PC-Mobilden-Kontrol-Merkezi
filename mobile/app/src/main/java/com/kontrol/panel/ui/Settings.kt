package com.kontrol.panel.ui

import android.content.Intent
import android.net.Uri
import android.provider.Settings
import android.widget.Toast
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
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
import com.kontrol.panel.ui.theme.TextPrimary
import com.kontrol.panel.ui.theme.TextSecondary
import com.kontrol.panel.ui.theme.Warn

@Composable
fun SettingsScreen() {
    val context = LocalContext.current
    val conn by Connection.state.collectAsState()
    val info by Connection.info.collectAsState()
    val serverIp by Connection.serverIp.collectAsState()
    val manualIp by Connection.manualIp.collectAsState()
    val haptics by com.kontrol.panel.core.Prefs.haptics.collectAsState()
    val keepAwake by com.kontrol.panel.core.Prefs.awake.collectAsState()

    var ipField by remember(manualIp) { mutableStateOf(manualIp ?: "") }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = androidx.compose.foundation.layout.PaddingValues(
            start = 16.dp, end = 16.dp, top = 12.dp, bottom = 96.dp
        ),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            SectionTitle("Bağlantı")
            Spacer(Modifier.height(6.dp))
            GlassCard(Modifier.fillMaxWidth(), gradient = true) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Rounded.Wifi, null, tint = Accent)
                    Spacer(Modifier.width(10.dp))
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
                    OutlinedButton(onClick = { Connection.reconnect() }) {
                        Icon(Icons.Rounded.Refresh, null, tint = Accent, modifier = Modifier.width(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Yenile", color = Accent)
                    }
                }

                Spacer(Modifier.height(10.dp))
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
                Spacer(Modifier.height(8.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    OutlinedTextField(
                        value = ipField,
                        onValueChange = { ipField = it },
                        modifier = Modifier.weight(1f),
                        singleLine = true,
                        placeholder = { Text("192.168.1.20", color = TextSecondary) },
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = Accent, unfocusedBorderColor = Stroke,
                            focusedTextColor = TextPrimary, unfocusedTextColor = TextPrimary,
                            cursorColor = Accent
                        )
                    )
                    Spacer(Modifier.width(8.dp))
                    Button(
                        onClick = { Connection.setManualIp(ipField) },
                        colors = ButtonDefaults.buttonColors(containerColor = Accent2)
                    ) { Text("Kaydet") }
                }
            }
        }

        // --------------------------------------------------------- tercihler
        item {
            SectionTitle("Tercihler")
            Spacer(Modifier.height(6.dp))
            GlassCard(Modifier.fillMaxWidth()) {
                ToggleRow(
                    title = "Titreşim geri bildirimi",
                    sub = "Butonlarda hafif titreşim",
                    checked = haptics
                ) { com.kontrol.panel.core.Prefs.setHaptics(it) }
                Spacer(Modifier.height(10.dp))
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
            Spacer(Modifier.height(6.dp))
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
                Spacer(Modifier.height(10.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(onClick = {
                        runCatching {
                            context.startActivity(Intent(Settings.ACTION_SETTINGS))
                        }
                    }) { Text("Ayarlara git", color = Accent) }
                    OutlinedButton(onClick = {
                        runCatching {
                            val i = Intent(Settings.ACTION_MANAGE_DEFAULT_APPS_SETTINGS)
                            i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                            context.startActivity(i)
                        }.onFailure {
                            Toast.makeText(context, "Ayarlar açılamadı", Toast.LENGTH_SHORT).show()
                        }
                    }) { Text("Varsayılanlar", color = Accent) }
                }
            }
        }

        // ------------------------------------------------- Wake-on-LAN
        item {
            SectionTitle("Bilgisayarı Aç (Wake-on-LAN)")
            Spacer(Modifier.height(6.dp))
            WoLCard()
        }

        // ------------------------------------------------------------- PC
        item {
            SectionTitle("Bilgisayar")
            Spacer(Modifier.height(6.dp))
            GlassCard(Modifier.fillMaxWidth()) {
                InfoRow("Bilgisayar adı", info.host.ifEmpty { "—" })
                InfoRow("Sunucu sürümü", info.version.ifEmpty { "—" })
                InfoRow("Yetki", if (info.admin) "Yönetici" else "Standart")
                InfoRow("FPS kaynağı", info.fpsSource ?: "kapat / bulunamadı")
                InfoRow("Yerel IP", info.ip.ifEmpty { serverIp ?: "—" })
                Spacer(Modifier.height(6.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(onClick = {
                        Connection.requestApps(refresh = true)
                        Connection.requestInfo()
                        Toast.makeText(context, "Yenilendi", Toast.LENGTH_SHORT).show()
                    }) { Text("Listeleri yenile", color = Accent) }
                    OutlinedButton(onClick = {
                        runCatching {
                            val i = Intent(Intent.ACTION_VIEW, Uri.parse("https://github.com"))
                            context.startActivity(i)
                        }
                    }) { Text("Yardım", color = Accent2) }
                }
            }
        }

        item {
            GlassCard(Modifier.fillMaxWidth()) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Rounded.Info, null, tint = Accent2)
                    Spacer(Modifier.width(8.dp))
                    Text(
                        "PC Kontrol Paneli v1.0 · hafif mod · yerel veri",
                        color = TextSecondary, style = MaterialTheme.typography.labelSmall
                    )
                }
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
        Spacer(Modifier.height(10.dp))
        OutlinedTextField(
            value = mac,
            onValueChange = { mac = it },
            label = { Text("MAC adresi", color = TextSecondary) },
            placeholder = { Text("AA:BB:CC:DD:EE:FF", color = TextSecondary) },
            singleLine = true,
            modifier = Modifier.fillMaxWidth(),
            colors = OutlinedTextFieldDefaults.colors(
                focusedBorderColor = Accent, unfocusedBorderColor = Stroke,
                focusedTextColor = TextPrimary, unfocusedTextColor = TextPrimary,
                cursorColor = Accent
            )
        )
        Spacer(Modifier.height(8.dp))
        OutlinedTextField(
            value = ip,
            onValueChange = { ip = it },
            label = { Text("PC'nin son IP'si (isteğe bağlı)", color = TextSecondary) },
            placeholder = { Text("192.168.1.20", color = TextSecondary) },
            singleLine = true,
            modifier = Modifier.fillMaxWidth(),
            colors = OutlinedTextFieldDefaults.colors(
                focusedBorderColor = Accent, unfocusedBorderColor = Stroke,
                focusedTextColor = TextPrimary, unfocusedTextColor = TextPrimary,
                cursorColor = Accent
            )
        )
        Spacer(Modifier.height(12.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Button(
                onClick = {
                    prefs.edit().putString("mac", mac.trim()).putString("wol_ip", ip.trim()).apply()
                    Toast.makeText(context, "Kaydedildi", Toast.LENGTH_SHORT).show()
                },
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
                colors = ButtonDefaults.buttonColors(containerColor = Good)
            ) { Text("Bilgisayarı Aç", color = Color.Black) }
        }
    }
}

@Composable
private fun InfoRow(k: String, v: String) {    Row(
        Modifier.fillMaxWidth().padding(vertical = 4.dp),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(k, color = TextSecondary, style = MaterialTheme.typography.bodyMedium)
        Text(v, color = TextPrimary, style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.SemiBold)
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
