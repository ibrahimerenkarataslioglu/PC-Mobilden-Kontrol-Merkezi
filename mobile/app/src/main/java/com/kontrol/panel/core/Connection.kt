package com.kontrol.panel.core

import android.content.Context
import android.util.Log
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import okhttp3.OkHttpClient
import okio.ByteString.Companion.toByteString
import okhttp3.Request
import okhttp3.Response
import okhttp3.WebSocket
import okhttp3.WebSocketListener
import org.json.JSONObject
import java.net.DatagramPacket
import java.net.DatagramSocket
import java.net.InetSocketAddress
import java.util.concurrent.CountDownLatch
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicBoolean

/**
 * PC ile bağlantı: önce USB (adb reverse -> localhost:5070) denenir,
 * bulunamazsa UDP beacon ile LAN IP taranır. Her ikisi de otomatiktir.
 */
object Connection {
    private const val TAG = "KontrolConn"
    private const val PORT = 5070
    private const val BEACON = 5071

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val started = AtomicBoolean(false)

    private val client: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(3, TimeUnit.SECONDS)
        .readTimeout(0, TimeUnit.SECONDS)      // uzun yaşam
        .writeTimeout(5, TimeUnit.SECONDS)
        .pingInterval(15, TimeUnit.SECONDS)
        .retryOnConnectionFailure(true)
        .build()

    private var ws: WebSocket? = null

    val state = MutableStateFlow(ConnState())
    val stats = MutableStateFlow(Stats())
    val info = MutableStateFlow(PcInfo())
    val apps = MutableStateFlow<List<PcApp>>(emptyList())
    val result = MutableStateFlow<ActionResult?>(null)
    val serverIp = MutableStateFlow<String?>(null)
    val manualIp = MutableStateFlow<String?>(null)
    val statsFresh = MutableStateFlow(false)

    private var reconnectDelay = 1500L

    // ------------------------------------------------------------------ start
    fun start(context: Context) {
        if (!started.compareAndSet(false, true)) return
        appContext = context.applicationContext
        loadManualIp()
        scope.launch { discoverLoop() }
        scope.launch { connectLoop() }
    }

    private var appContext: Context? = null

    fun reconnect() {
        val s = ws
        ws = null
        s?.close(1000, "yeniden")
        reconnectDelay = 300L
    }

    fun setManualIp(ip: String?) {
        manualIp.value = ip?.trim()?.ifEmpty { null }
        appContext?.getSharedPreferences("kpnl", Context.MODE_PRIVATE)
            ?.edit()?.putString("ip", manualIp.value)?.apply()
        reconnect()
    }

    private fun loadManualIp() {
        manualIp.value = appContext?.getSharedPreferences("kpnl", Context.MODE_PRIVATE)
            ?.getString("ip", null)?.ifEmpty { null }
    }

    // ---------------------------------------------------------- UDP keşif
    private fun discoverLoop() {
        while (true) {
            var socket: DatagramSocket? = null
            try {
                val s = DatagramSocket(null).apply {
                    reuseAddress = true
                    bind(InetSocketAddress(BEACON))
                    soTimeout = 2000
                }
                socket = s
                val buf = ByteArray(2048)
                while (true) {
                    val packet = DatagramPacket(buf, buf.size)
                    try {
                        s.receive(packet)
                    } catch (_: java.net.SocketTimeoutException) {
                        continue
                    }
                    val msg = String(buf, 0, packet.length, Charsets.UTF_8)
                    val o = JSONObject(msg)
                    if (o.optString("proto") == "pc-kontrol-paneli") {
                        val ip = o.optString("ip")
                        if (ip.isNotEmpty() && ip != serverIp.value) {
                            serverIp.value = ip
                            Log.i(TAG, "beacon: PC bulundu -> $ip")
                        }
                    }
                }
            } catch (e: Exception) {
                Log.d(TAG, "beacon: ${e.message}")
                runCatching { Thread.sleep(1500L) }
            } finally {
                runCatching { socket?.close() }
            }
        }
    }

    // ------------------------------------------------------- bağlanma döngüsü
    private fun candidates(): List<Pair<String, ConnMode>> {
        val list = ArrayList<Pair<String, ConnMode>>(3)
        // 1) USB kablosu (adb reverse) - en hızlısı
        list.add("ws://127.0.0.1:$PORT/" to ConnMode.USB)
        // 2) Beacon ile bulunan LAN IP
        serverIp.value?.let { list.add("ws://$it:$PORT/" to ConnMode.LAN) }
        // 3) Elle girilen IP
        manualIp.value?.let { ip ->
            if (ip != serverIp.value) list.add("ws://$ip:$PORT/" to ConnMode.LAN)
        }
        return list
    }

    private fun connectLoop() {
        while (true) {
            val tries = candidates()
            var ok = false
            state.value = ConnState(ConnMode.CONNECTING, "", "PC aranıyor…")
            for ((url, mode) in tries) {
                if (tryConnect(url, mode)) { ok = true; break }
            }
            if (!ok) {
                state.value = ConnState(
                    ConnMode.OFFLINE, "",
                    "PC bulunamadı – kabloyu takın ya da aynı ağda olun"
                )
                statsFresh.value = false
            }
            val wait = reconnectDelay
            reconnectDelay = (reconnectDelay * 2).coerceAtMost(10_000L)
            var i = 0L
            while (i < wait) {
                if (ws != null) break
                Thread.sleep(200); i += 200
            }
            if (ws != null) {
                reconnectDelay = 1500L
                // bağlantı açık kaldığı sürece bekle
                while (ws != null) Thread.sleep(300)
            }
        }
    }

    private fun tryConnect(url: String, mode: ConnMode): Boolean {
        val opened = CountDownLatch(1)
        val failed = AtomicBoolean(false)
        val req = Request.Builder().url(url).build()
        val listener = object : WebSocketListener() {
            override fun onOpen(webSocket: WebSocket, response: Response) {
                ws = webSocket
                state.value = ConnState(mode, url.removePrefix("ws://").removeSuffix("/"), "bağlı")
                reconnectDelay = 1500L
                // PC'de açık bir kamera penceresi varsa hemen telefona yansısın
                requestVideoStatus()
                opened.countDown()
            }

            override fun onMessage(webSocket: WebSocket, text: String) {
                handleMessage(text)
            }

            override fun onClosing(webSocket: WebSocket, code: Int, reason: String) {
                webSocket.close(1000, null)
            }

            override fun onClosed(webSocket: WebSocket, code: Int, reason: String) {
                if (ws === webSocket) ws = null
                statsFresh.value = false
                videoStatus.value = VideoStatus()
                opened.countDown()
            }

            override fun onFailure(webSocket: WebSocket, t: Throwable, response: Response?) {
                failed.set(true)
                if (ws === webSocket) ws = null
                videoStatus.value = VideoStatus()
                opened.countDown()
            }
        }
        val socket = client.newWebSocket(req, listener)
        val success = try {
            opened.await(4, TimeUnit.SECONDS) && !failed.get() && ws != null
        } catch (e: Exception) {
            false
        }
        if (!success) {
            runCatching { socket.cancel() }
            if (state.value.mode != ConnMode.OFFLINE) {
                state.value = ConnState(ConnMode.CONNECTING, url, "deneniyor…")
            }
        }
        return success
    }

    // ------------------------------------------------------------ mesajlar
    private fun handleMessage(text: String) {
        try {
            val o = JSONObject(text)
            when (o.optString("type")) {
                "stats" -> {
                    stats.value = Stats.fromJson(o)
                    statsFresh.value = true
                }
                "info" -> {
                    info.value = PcInfo.fromJson(o)
                }
                "apps" -> {
                    val arr = o.optJSONArray("list")
                    val list = ArrayList<PcApp>()
                    if (arr != null) {
                        for (i in 0 until arr.length()) {
                            val it = arr.getJSONObject(i)
                            list.add(PcApp(it.optString("name"), it.optString("path")))
                        }
                    }
                    apps.value = list
                }
                "result" -> {
                    result.value = ActionResult(
                        action = o.optString("action"),
                        ok = o.optBoolean("ok"),
                        info = o.optString("info", ""),
                        value = if (o.has("value") && !o.isNull("value")) o.optInt("value") else null,
                        muted = o.optBoolean("muted", false)
                    )
                    if (o.optString("action") == "volume_get" && o.optBoolean("ok")) {
                        localVolume.value = o.optInt("value")
                        localMuted.value = o.optBoolean("muted")
                    }
                    if (o.optString("action") == "brightness_get" && o.optBoolean("ok")) {
                        localBrightness.value = o.optInt("value")
                    }
                }
                "video_status" -> {
                    // PC'nin kamerası hakkında bilgi (açık mı, fps, sanal webcam var mı)
                    videoStatus.value = VideoStatus(
                        active = o.optBoolean("active"),
                        fps = o.optDouble("fps", 0.0).toFloat(),
                        size = o.optString("size", ""),
                        virtual = o.optString("virtual", ""),
                        error = o.optString("error", "")
                    )
                }
            }
        } catch (e: Exception) {
            Log.d(TAG, "mesaj hatası: ${e.message}")
        }
    }

    /** Kayan değerler (sliders) için yerel aynalar. */
    val localBrightness = MutableStateFlow<Int?>(null)
    val localVolume = MutableStateFlow<Int?>(null)
    val localMuted = MutableStateFlow(false)

    // ------------------------------------------------------------- gönderim
    fun send(action: String, extra: Pair<String, Any?>? = null) {
        val o = JSONObject().put("action", action)
        if (extra != null) o.put(extra.first, extra.second)
        sendRaw(o)
    }

    fun sendRaw(o: JSONObject) {
        val s = ws
        if (s == null) {
            result.value = ActionResult(o.optString("action"), false, "PC'ye bağlı değil")
            return
        }
        s.send(o.toString())
    }

    fun requestBrightness() = send("brightness_get")
    fun requestVolume() = send("volume_get")
    fun requestApps(refresh: Boolean = false) =
        sendRaw(JSONObject().put("action", "apps").put("refresh", refresh))
    fun requestInfo() = send("info")

    // --------------------------------------------------------- kamera (webcam)
    /** PC'nin kamera penceresi durumu (video_status mesajından gelir). */
    val videoStatus = MutableStateFlow(VideoStatus())

    /** Telefon kamerası karesini (JPEG) PC'ye binary frame olarak gönderir. */
    fun sendFrame(jpeg: ByteArray): Boolean {
        val s = ws ?: return false
        return try {
            s.send(jpeg.toByteString())
        } catch (e: Exception) {
            Log.d(TAG, "kare gönderilemedi: ${e.message}")
            false
        }
    }

    fun startVideo(fps: Int = 15) = sendRaw(
        JSONObject().put("action", "video_start").put("fps", fps)
    )

    fun stopVideo() = send("video_stop")
    fun requestVideoStatus() = send("video_status")

    fun setBrightness(v: Int) {
        localBrightness.value = v
        sendRaw(JSONObject().put("action", "brightness").put("value", v))
    }

    fun setVolume(v: Int) {
        localVolume.value = v
        sendRaw(JSONObject().put("action", "volume").put("value", v))
    }

    fun toggleMute() {
        send("mute")
        requestVolume()
    }

    fun isConnected(): Boolean = ws != null
}
