package com.kontrol.panel.core

import java.net.DatagramPacket
import java.net.DatagramSocket
import java.net.Inet4Address
import java.net.InetAddress
import java.net.NetworkInterface

/**
 * Wake-on-LAN: kapalı bilgisayarı açmak için sihirli paket gönderir.
 * (PC'de BIOS + ağ kartında "Wake on LAN" açık olmalı.)
 */
object WakeOnLan {

    /** "AA:BB:CC:DD:EE:FF" -> baytlar */
    private fun macBytes(mac: String): ByteArray? {
        val clean = mac.trim().replace("-", ":").replace(".", ":")
            .replace(":", "").lowercase()
        if (clean.length != 12 || clean.any { it !in "0123456789abcdef" }) return null
        val out = ByteArray(6)
        for (i in 0 until 6) {
            out[i] = clean.substring(i * 2, i * 2 + 2).toInt(16).toByte()
        }
        return out
    }

    /**
     * @param mac     Hedef MAC (örn. AA:BB:CC:DD:EE:FF)
     * @param address Yayın adresi; boş bırakılırsa tüm alt ağ gönderilir
     * @return paket gönderilirse true
     */
    fun send(mac: String, address: String = "", port: Int = 9): Boolean {
        val mb = macBytes(mac) ?: return false
        // Standart sihirli paket: 6 x FF + MAC'ın 16 tekrarı
        val payload = ByteArray(6 + 6 * 16)
        repeat(6) { payload[it] = 0xFF.toByte() }
        for (i in 0 until 16) mb.copyInto(payload, 6 + i * 6)

        return try {
            val targets = ArrayList<InetAddress>(3)
            if (address.isNotBlank()) {
                runCatching { targets.add(InetAddress.getByName(address)) }
            }
            runCatching { targets.add(InetAddress.getByName("255.255.255.255")) }
            // alt ağ broadcast'leri (Wi-Fi yönlendiriciler bazen 255.255.255.255'i yutar)
            runCatching {
                val interfaces = NetworkInterface.getNetworkInterfaces().toList()
                for (nif in interfaces) {
                    if (!nif.isUp || nif.isLoopback) continue
                    for (addr in nif.interfaceAddresses) {
                        val broadcast = addr.broadcast ?: continue
                        if (addr.address is Inet4Address) targets.add(broadcast)
                    }
                }
            }

            var sent = false
            val socket = DatagramSocket().apply { broadcast = true }
            try {
                for (t in targets) {
                    val p = DatagramPacket(payload, payload.size, t, port)
                    runCatching { socket.send(p); sent = true }
                }
            } finally {
                socket.close()
            }
            sent
        } catch (e: Exception) {
            false
        }
    }

    fun isValid(mac: String): Boolean = macBytes(mac) != null
}
