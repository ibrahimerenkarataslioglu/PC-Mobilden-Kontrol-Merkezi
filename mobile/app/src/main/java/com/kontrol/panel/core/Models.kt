package com.kontrol.panel.core

import org.json.JSONObject

/** PC'den gelen anlık telemetri. */
data class Stats(
    val cpu: Float = 0f,
    val cpuClock: Float = 0f,
    val cpuTemp: Float? = null,
    val gpu: Float? = null,
    val gpuTemp: Float? = null,
    val gpuMem: Float? = null,
    val gpuName: String = "",
    val ram: Float = 0f,
    val ramUsed: Float = 0f,
    val ramTotal: Float = 0f,
    val disk: Float = 0f,
    val diskFree: Float = 0f,
    val diskTotal: Float = 0f,
    val netDown: Float = 0f,
    val netUp: Float = 0f,
    val fps: Int? = null,
    val fpsSource: String? = null,
    val uptime: Long = 0,
    val procs: Int = 0,
    val battery: Float? = null,
    val charging: Boolean? = null,
    val ts: Long = 0L
) {
    companion object {
        fun fromJson(o: JSONObject): Stats = Stats(
            cpu = o.optDouble("cpu", 0.0).toFloat(),
            cpuClock = o.optDouble("cpuClock", 0.0).toFloat(),
            cpuTemp = o.opt("cpuTemp")?.let { runCatching { o.getDouble("cpuTemp").toFloat() }.getOrNull() },
            gpu = o.opt("gpu")?.let { runCatching { o.getDouble("gpu").toFloat() }.getOrNull() },
            gpuTemp = o.opt("gpuTemp")?.let { runCatching { o.getDouble("gpuTemp").toFloat() }.getOrNull() },
            gpuMem = o.opt("gpuMem")?.let { runCatching { o.getDouble("gpuMem").toFloat() }.getOrNull() },
            gpuName = o.optString("gpuName", ""),
            ram = o.optDouble("ram", 0.0).toFloat(),
            ramUsed = o.optDouble("ramUsed", 0.0).toFloat(),
            ramTotal = o.optDouble("ramTotal", 0.0).toFloat(),
            disk = o.optDouble("disk", 0.0).toFloat(),
            diskFree = o.optDouble("diskFree", 0.0).toFloat(),
            diskTotal = o.optDouble("diskTotal", 0.0).toFloat(),
            netDown = o.optDouble("netDown", 0.0).toFloat(),
            netUp = o.optDouble("netUp", 0.0).toFloat(),
            fps = o.opt("fps")?.let { runCatching { o.getInt("fps") }.getOrNull() },
            fpsSource = o.optString("fpsSource", "").ifEmpty { null },
            uptime = o.optLong("uptime", 0L),
            procs = o.optInt("procs", 0),
            battery = o.opt("battery")?.let { runCatching { o.getDouble("battery").toFloat() }.getOrNull() },
            charging = if (o.has("charging") && !o.isNull("charging")) o.getBoolean("charging") else null,
            ts = o.optLong("ts", 0L)
        )
    }
}

/** PC hakkında genel bilgiler (bağlantı ekranında gösterilir). */
data class PcInfo(
    val version: String = "",
    val host: String = "",
    val admin: Boolean = false,
    val fpsSource: String? = null,
    val adbStatus: String = "",
    val adbPath: String? = null,
    val devices: List<String> = emptyList(),
    val ip: String = "",
    val mac: String = "",
    val brightness: Int? = null,
    val volume: Int? = null,
    val muted: Boolean = false
) {
    companion object {
        fun fromJson(o: JSONObject): PcInfo {
            val bridge = o.optJSONObject("bridge")
            return PcInfo(
                version = o.optString("version", ""),
                host = o.optString("host", ""),
                admin = o.optBoolean("admin", false),
                fpsSource = o.optString("fpsSource", "").ifEmpty { null },
                adbStatus = bridge?.optString("adb", "") ?: "",
                adbPath = bridge?.optString("adbPath", "")?.ifEmpty { null },
                devices = bridge?.optJSONArray("devices")?.let { arr ->
                    (0 until arr.length()).map { arr.getString(it) }
                } ?: emptyList(),
                ip = bridge?.optString("ip", "") ?: "",
                mac = o.optString("mac", ""),
                brightness = if (o.has("brightness") && !o.isNull("brightness")) o.getInt("brightness") else null,
                volume = if (o.has("volume") && !o.isNull("volume")) o.getInt("volume") else null,
                muted = o.optBoolean("muted", false)
            )
        }
    }
}

data class PcApp(val name: String, val path: String)

/** Sunucudan gelen sonuç mesajı. */
data class ActionResult(
    val action: String,
    val ok: Boolean,
    val info: String = "",
    val value: Int? = null,
    val muted: Boolean = false
)

enum class ConnMode { OFFLINE, CONNECTING, USB, LAN }

data class ConnState(
    val mode: ConnMode = ConnMode.CONNECTING,
    val server: String = "",
    val message: String = "aranıyor…"
)

/** PC'nin kamera (webcam) penceresi durumu — video_status mesajından gelir. */
data class VideoStatus(
    val active: Boolean = false,
    val fps: Float = 0f,
    val size: String = "",
    val virtual: String = "",
    val error: String = ""
)
