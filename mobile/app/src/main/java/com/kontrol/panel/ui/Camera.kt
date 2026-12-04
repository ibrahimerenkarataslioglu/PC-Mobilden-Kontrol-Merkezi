package com.kontrol.panel.ui

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.graphics.ImageFormat
import android.graphics.Rect
import android.graphics.SurfaceTexture
import android.graphics.YuvImage
import android.hardware.camera2.CameraCharacteristics
import android.hardware.camera2.CameraManager
import android.util.Size
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.camera.core.CameraSelector
import androidx.camera.core.ImageAnalysis
import androidx.camera.core.ImageProxy
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Cameraswitch
import androidx.compose.material.icons.rounded.FlashOff
import androidx.compose.material.icons.rounded.FlashOn
import androidx.compose.material.icons.rounded.Videocam
import androidx.compose.material.icons.rounded.VideocamOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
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
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import com.kontrol.panel.core.Connection
import com.kontrol.panel.ui.components.GlassCard
import com.kontrol.panel.ui.components.Pill
import com.kontrol.panel.ui.components.SectionTitle
import com.kontrol.panel.ui.theme.Accent
import com.kontrol.panel.ui.theme.Bad
import com.kontrol.panel.ui.theme.Bg
import com.kontrol.panel.ui.theme.Good
import com.kontrol.panel.ui.theme.Surface2
import com.kontrol.panel.ui.theme.TextPrimary
import com.kontrol.panel.ui.theme.TextSecondary
import com.kontrol.panel.ui.theme.Warn
import com.kontrol.panel.ui.theme.onColor
import kotlinx.coroutines.suspendCancellableCoroutine
import java.io.ByteArrayOutputStream
import java.nio.ByteBuffer
import java.util.concurrent.Executors
import java.util.concurrent.atomic.AtomicLong
import kotlin.coroutines.resume

/** Yayın çözünürlükleri: kalite arttıkça bant genişliği de artar. */
private enum class CamRes(val label: String, val w: Int, val h: Int, val quality: Int) {
    R360("360p", 640, 360, 55),
    R480("480p", 640, 480, 60),
    R720("720p", 1280, 720, 65);
}

private const val TARGET_FPS = 15

/**
 * Kamera sekmesi: telefon kamerasını PC'nin webcam'i olarak yayınlar.
 *
 * Akış: ImageAnalysis (YUV) -> JPEG -> WebSocket binary frame -> PC önizleme + OBS sanal kamera
 */
@Composable
fun CameraScreen() {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current

    var hasPermission by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) ==
                PackageManager.PERMISSION_GRANTED
        )
    }
    var lensFront by remember { mutableStateOf(false) }
    var streaming by remember { mutableStateOf(false) }
    var res by remember { mutableStateOf(CamRes.R480) }
    var torchOn by remember { mutableStateOf(false) }
    var camera by remember { mutableStateOf<androidx.camera.core.Camera?>(null) }
    var provider by remember { mutableStateOf<ProcessCameraProvider?>(null) }

    val conn by Connection.state.collectAsState()
    val video by Connection.videoStatus.collectAsState()
    val connected = conn.mode == com.kontrol.panel.core.ConnMode.USB ||
        conn.mode == com.kontrol.panel.core.ConnMode.LAN

    val executor = remember { Executors.newSingleThreadExecutor() }
    val previewView = remember {
        PreviewView(context).apply {
            scaleType = PreviewView.ScaleType.FILL_CENTER
            implementationMode = PreviewView.ImplementationMode.COMPATIBLE
        }
    }
    val lastSent = remember { AtomicLong(0L) }

    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted -> hasPermission = granted }

    // ---------------------------------------------------------- kamera bağla
    LaunchedEffect(hasPermission, lensFront, streaming, res) {
        if (!hasPermission) return@LaunchedEffect
        val p = awaitProvider(context) ?: return@LaunchedEffect
        provider = p
        p.unbindAll()

        val previewBuilder = Preview.Builder()
        val analysisTarget: Size
        val legacy = isLegacyCamera(context, lensFront)
        if (legacy) {
            // Aktif diziyi aşmayan boyut zorunlu: aksi halde RequestThread çöküyor.
            val safe = legacySafeSizes(context, lensFront)
                ?: SafeSizes(Size(480, 368), Size(480, 368))
            previewBuilder.setTargetResolution(safe.preview)
            analysisTarget = safe.analysis
        } else {
            analysisTarget = Size(res.w, res.h)
        }
        val preview = previewBuilder.build().also {
            it.setSurfaceProvider(previewView.surfaceProvider)
        }
        val selector = CameraSelector.Builder()
            .requireLensFacing(if (lensFront) CameraSelector.LENS_FACING_FRONT else CameraSelector.LENS_FACING_BACK)
            .build()

        val cases = mutableListOf<androidx.camera.core.UseCase>(preview)
        if (streaming) {
            val analysis = ImageAnalysis.Builder()
                .setBackpressureStrategy(ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST)
                .setTargetResolution(analysisTarget)
                .build()
            analysis.setAnalyzer(executor) { proxy ->
                handleFrame(proxy, res.quality, lastSent)
            }
            cases.add(analysis)
        }
        if (legacy && lensFront) {
            // Android 6 (LEGACY) ön kamera: oturumda JPEG yüzeyi yoksa framework
            // en-boy oranı eşleşmeyen en büyük önizlemeyi (720x480) seçiyor ve bu
            // boyut aktif diziyi aşınca RequestThread "previewSize must not be
            // taller than activeArray" ile çöküyor ("uygulama durdu").
            // 672x448 (3:2) JPEG yüzeyi ekleyince framework, oranı eşleşen ve
            // aktif dizi içinde kalan 480x320 önizlemeyi seçer.
            cases.add(
                androidx.camera.core.ImageCapture.Builder()
                    .setCustomOrderedResolutions(listOf(Size(672, 448)))
                    .build()
            )
        }

        camera = try {
            p.bindToLifecycle(lifecycleOwner, selector, *cases.toTypedArray())
        } catch (e: Exception) {
            null
        }
        if (torchOn) runCatching { camera?.cameraControl?.enableTorch(true) }
    }

    // Ekran kapatılınca yayını durdur
    DisposableEffect(Unit) {
        onDispose {
            streaming = false
            runCatching { Connection.stopVideo() }
            runCatching { provider?.unbindAll() }
            executor.shutdown()
        }
    }

    // Bağlantı kopunca yerel yayın durumunu sıfırla (PC'ye zaten kare gitmiyor)
    LaunchedEffect(connected) {
        if (!connected && streaming) streaming = false
    }

    Column(
        Modifier
            .fillMaxSize()
            .padding(horizontal = 12.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        // ---------------------------------------------------------- başlık
        Row(
            Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            SectionTitle("Telefon Kamerası")
            if (video.active) {
                Pill("PC'de açık", Good)
            } else if (streaming) {
                Pill("gönderiliyor", Warn)
            } else {
                Pill("kapalı", TextSecondary)
            }
        }

        // ------------------------------------------------- PC durumu kartı
        GlassCard(Modifier.fillMaxWidth()) {
            if (video.active) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        Modifier
                            .size(9.dp)
                            .background(Good, CircleShape)
                    )
                    Spacer(Modifier.width(9.dp))
                    Column(Modifier.weight(1f)) {
                        Text(
                            "PC'de kamera penceresi açık",
                            style = MaterialTheme.typography.labelLarge,
                            color = Good, fontWeight = FontWeight.SemiBold
                        )
                        Spacer(Modifier.height(2.dp))
                        Text(
                            buildString {
                                append(if (video.fps > 0) "%.0f fps".format(video.fps) else "— fps")
                                if (video.size.isNotEmpty()) append("  ·  ").append(video.size)
                                if (video.virtual.isNotEmpty()) {
                                    append("  ·  sanal webcam: ").append(video.virtual)
                                }
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = TextSecondary
                        )
                    }
                }
                if (video.error.isNotEmpty()) {
                    Spacer(Modifier.height(6.dp))
                    Text(video.error, style = MaterialTheme.typography.labelSmall, color = Warn)
                }
            } else {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        Modifier
                            .size(9.dp)
                            .background(TextSecondary, CircleShape)
                    )
                    Spacer(Modifier.width(9.dp))
                    Column(Modifier.weight(1f)) {
                        Text(
                            "Kamera kapalı",
                            style = MaterialTheme.typography.labelLarge,
                            color = TextPrimary
                        )
                        Spacer(Modifier.height(2.dp))
                        Text(
                            if (connected) "Yayınla'ya bas — PC'de önizleme + sanal webcam açılır"
                            else "Önce PC'ye bağlan (USB kablo / aynı Wi-Fi)",
                            style = MaterialTheme.typography.labelSmall,
                            color = TextSecondary
                        )
                    }
                }
            }
        }

        // ------------------------------------------------------- önizleme
        Box(
            Modifier
                .fillMaxWidth()
                .weight(1f)
                .clip(RoundedCornerShape(18.dp))
                .border(1.dp, com.kontrol.panel.ui.theme.Stroke, RoundedCornerShape(18.dp))
                .background(Bg)
        ) {
            if (hasPermission) {
                AndroidView(factory = { previewView }, modifier = Modifier.fillMaxSize())
            } else {
                Column(
                    Modifier.fillMaxSize().padding(20.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    Icon(
                        Icons.Rounded.Videocam, null,
                        tint = TextSecondary, modifier = Modifier.size(40.dp)
                    )
                    Spacer(Modifier.height(10.dp))
                    Text(
                        "Kamera izni gerekli",
                        color = TextPrimary, style = MaterialTheme.typography.titleMedium
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        "Telefon kamerasını PC webcam'i olarak kullanmak için izin ver",
                        color = TextSecondary, style = MaterialTheme.typography.bodyMedium
                    )
                    Spacer(Modifier.height(12.dp))
                    Button(onClick = { permissionLauncher.launch(Manifest.permission.CAMERA) }) {
                        Text("İzin ver")
                    }
                }
            }

            // canlı rozeti
            if (streaming && hasPermission) {
                Row(
                    Modifier
                        .align(Alignment.TopStart)
                        .padding(10.dp)
                        .clip(RoundedCornerShape(50))
                        .background(Color(0xCC0B1018))
                        .border(1.dp, Bad.copy(alpha = 0.6f), RoundedCornerShape(50))
                        .padding(horizontal = 9.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        Modifier
                            .size(7.dp)
                            .background(Bad, CircleShape)
                    )
                    Spacer(Modifier.width(6.dp))
                    Text("YAYINDA", color = Bad, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                }
            }

            // çözünürlük etiketi
            if (hasPermission) {
                Text(
                    res.label,
                    color = TextSecondary,
                    fontSize = 10.sp,
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(10.dp)
                        .clip(RoundedCornerShape(50))
                        .background(Color(0xAA0B1018))
                        .padding(horizontal = 8.dp, vertical = 4.dp)
                )
            }
        }

        // ------------------------------------------- kalite + kamera çevir
        Row(
            Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            CamRes.entries.forEach { r ->
                val selected = r == res
                OutlinedButton(
                    onClick = { res = r },
                    modifier = Modifier.weight(1f).height(34.dp),
                    shape = RoundedCornerShape(10.dp),
                    contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 4.dp),
                    colors = ButtonDefaults.outlinedButtonColors(
                        contentColor = if (selected) Accent else TextSecondary
                    ),
                    border = androidx.compose.foundation.BorderStroke(
                        1.dp, if (selected) Accent else com.kontrol.panel.ui.theme.Stroke
                    )
                ) {
                    Text(r.label, fontSize = 12.sp, fontWeight = FontWeight.Medium)
                }
            }

            // fener (sadece arka kamera + flash varsa)
            if (!lensFront && camera?.cameraInfo?.hasFlashUnit() == true) {
                IconButton(
                    onClick = {
                        torchOn = !torchOn
                        runCatching { camera?.cameraControl?.enableTorch(torchOn) }
                    },
                    modifier = Modifier
                        .size(34.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(if (torchOn) Warn.copy(alpha = 0.18f) else Surface2),
                    colors = IconButtonDefaults.iconButtonColors(
                        contentColor = if (torchOn) Warn else TextSecondary
                    )
                ) {
                    Icon(
                        if (torchOn) Icons.Rounded.FlashOn else Icons.Rounded.FlashOff,
                        contentDescription = "Fener",
                        modifier = Modifier.size(18.dp)
                    )
                }
            }

            // kamera çevir
            IconButton(
                onClick = { lensFront = !lensFront; torchOn = false },
                modifier = Modifier
                    .size(34.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(Surface2),
                colors = IconButtonDefaults.iconButtonColors(contentColor = TextPrimary)
            ) {
                Icon(
                    Icons.Rounded.Cameraswitch, contentDescription = "Kamerayı çevir",
                    modifier = Modifier.size(18.dp)
                )
            }
        }

        // ---------------------------------------------------- yayın düğmesi
        Button(
            onClick = {
                if (streaming) {
                    streaming = false
                    Connection.stopVideo()
                } else {
                    Connection.startVideo(TARGET_FPS)
                    streaming = true
                }
            },
            enabled = hasPermission && (connected || streaming),
            modifier = Modifier
                .fillMaxWidth()
                .height(48.dp),
            shape = RoundedCornerShape(14.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = if (streaming) Bad else Accent,
                contentColor = if (streaming) Color.White else Accent.onColor(),
                disabledContainerColor = Surface2,
                disabledContentColor = TextSecondary
            )
        ) {
            Icon(
                if (streaming) Icons.Rounded.VideocamOff else Icons.Rounded.Videocam,
                contentDescription = null,
                modifier = Modifier.size(19.dp)
            )
            Spacer(Modifier.width(8.dp))
            Text(
                when {
                    !hasPermission -> "İzin gerekli"
                    !connected && !streaming -> "PC'ye bağlı değil"
                    streaming -> "Yayını durdur"
                    else -> "PC'de yayınla"
                },
                fontWeight = FontWeight.SemiBold,
                style = MaterialTheme.typography.labelLarge
            )
        }

        if (streaming && connected) {
            Text(
                "Kareler PC'ye gönderiliyor · PC'de önizleme penceresi ve " +
                    "OBS Virtual Camera (kuruluysa) açılır",
                style = MaterialTheme.typography.labelSmall,
                color = TextSecondary,
                modifier = Modifier.fillMaxWidth(),
                textAlign = androidx.compose.ui.text.style.TextAlign.Center
            )
        }
    }
}

/** Kamera sağlayıcısını asenkron bekler. */
private suspend fun awaitProvider(context: Context): ProcessCameraProvider? =
    suspendCancellableCoroutine { cont ->
        val future = ProcessCameraProvider.getInstance(context)
        future.addListener(
            { runCatching { cont.resume(future.get()) }.getOrElse { cont.resume(null) } },
            ContextCompat.getMainExecutor(context)
        )
    }

/**
 * Verilen yöndeki kameranın LEGACY (eski camera2 arka ucu) seviyesinde olup
 * olmadığını söyler. LEGACY cihazlarda hedef çözünürlük vermek bilinen bir
 * çökme nedenidir: preview boyutu aktif diziyi aşar (RequestThread crash).
 */
private fun isLegacyCamera(context: Context, lensFront: Boolean): Boolean = try {
    val cm = context.getSystemService(Context.CAMERA_SERVICE) as CameraManager
    val facing = if (lensFront) CameraCharacteristics.LENS_FACING_FRONT
        else CameraCharacteristics.LENS_FACING_BACK
    val id = cm.cameraIdList.firstOrNull { cid ->
        cm.getCameraCharacteristics(cid)
            .get(CameraCharacteristics.LENS_FACING) == facing
    } ?: return false
    cm.getCameraCharacteristics(id)
        .get(CameraCharacteristics.INFO_SUPPORTED_HARDWARE_LEVEL) ==
        CameraCharacteristics.INFO_SUPPORTED_HARDWARE_LEVEL_LEGACY
} catch (e: Exception) {
    false
}

/**
 * LEGACY donanım seviyesinde aktif diziyi aşmayan, güvenli kamera boyutları.
 *
 * Bu cihazlarda CameraX'in varsayılan seçimi (önizleme + analiz) kimi zaman
 * kameranın aktif dizisini aşar ve framework, "previewSize must not be taller
 * than activeArray" hatasıyla RequestThread'i çökertir — ön kamera geçişinde
 * "uygulama durdu" olarak görülüyordu. Hem düz hem 90° döndürülmüş (dikey)
 * akışta aşmamak için her iki boyut da aktif dizinin kısa kenarına sınırlanır.
 */
private data class SafeSizes(val preview: Size, val analysis: Size)

private fun legacySafeSizes(context: Context, lensFront: Boolean): SafeSizes? {
    return try {
        val cm = context.getSystemService(Context.CAMERA_SERVICE) as CameraManager
        val facing = if (lensFront) CameraCharacteristics.LENS_FACING_FRONT
            else CameraCharacteristics.LENS_FACING_BACK
        val id = cm.cameraIdList.firstOrNull { cid ->
            cm.getCameraCharacteristics(cid)
                .get(CameraCharacteristics.LENS_FACING) == facing
        } ?: return null
        val chars = cm.getCameraCharacteristics(id)
        if (chars.get(CameraCharacteristics.INFO_SUPPORTED_HARDWARE_LEVEL) !=
            CameraCharacteristics.INFO_SUPPORTED_HARDWARE_LEVEL_LEGACY
        ) return null

        // Aktif dizi bilinmiyorsa muhafazakâr 480 sınırı kullanılır.
        val array = chars.get(CameraCharacteristics.SENSOR_INFO_ACTIVE_ARRAY_SIZE)
        val limit = if (array != null) minOf(array.width(), array.height()) else 480

        val map = chars.get(CameraCharacteristics.SCALER_STREAM_CONFIGURATION_MAP)
        fun pick(sizes: Array<Size>?): Size? = sizes?.asList()
            ?.filter { it.width in 1..limit && it.height in 1..limit }
            ?.maxByOrNull { it.width.toLong() * it.height.toLong() }

        val preview = pick(map?.getOutputSizes(SurfaceTexture::class.java))
            ?: pick(map?.getOutputSizes(ImageFormat.YUV_420_888))
            ?: return null
        val analysis = pick(map?.getOutputSizes(ImageFormat.YUV_420_888)) ?: preview
        SafeSizes(preview, analysis)
    } catch (e: Exception) {
        null
    }
}

/**
 * YUV_420_888 karesini JPEG'e çevirir ve PC'ye gönderir.
 * Hızlı gönderim için en az 1/TARGET_FPS saniyede bir kare yollar.
 */
private fun handleFrame(proxy: ImageProxy, quality: Int, lastSent: AtomicLong) {
    try {
        val now = System.currentTimeMillis()
        if (now - lastSent.get() < 1000L / TARGET_FPS) return
        val jpeg = proxy.toJpeg(quality) ?: return
        lastSent.set(now)
        Connection.sendFrame(jpeg)
    } catch (_: Exception) {
        // tek kare hatası akışı bozmasın
    } finally {
        proxy.close()
    }
}

private fun ImageProxy.toJpeg(quality: Int): ByteArray? {
    if (format != ImageFormat.YUV_420_888) return null
    val nv21 = yuv420ToNv21() ?: return null
    val yuv = YuvImage(nv21, ImageFormat.NV21, width, height, null)
    val out = ByteArrayOutputStream()
    return if (yuv.compressToJpeg(Rect(0, 0, width, height), quality, out)) out.toByteArray() else null
}

/** Planar YUV -> NV21 (satır/adım boylamaları dikkate alınarak). */
private fun ImageProxy.yuv420ToNv21(): ByteArray? {
    val w = width
    val h = height
    if (w <= 0 || h <= 0 || planes.size < 3) return null
    val ySize = w * h
    val out = ByteArray(ySize * 3 / 2)

    // --- Y (luma)
    val yp = planes[0]
    val yBuf = yp.buffer
    val yRow = yp.rowStride
    val yPix = yp.pixelStride
    var pos = 0
    if (yPix == 1) {
        val dup: ByteBuffer = yBuf.duplicate()
        for (row in 0 until h) {
            val start = row * yRow
            if (start + w > dup.capacity()) return null
            dup.position(start)
            dup.get(out, pos, w)
            pos += w
        }
    } else {
        for (row in 0 until h) {
            val base = row * yRow
            for (col in 0 until w) {
                val i = base + col * yPix
                if (i >= yBuf.capacity()) return null
                out[pos++] = yBuf.get(i)
            }
        }
    }

    // --- V + U (chroma) -> NV21 = Y + [V,U]×
    val vp = planes[2]
    val up = planes[1]
    val vBuf = vp.buffer
    val uBuf = up.buffer
    val vRow = vp.rowStride
    val uRow = up.rowStride
    val vPix = vp.pixelStride
    val uPix = up.pixelStride
    val cw = w / 2
    val ch = h / 2
    var i = ySize
    for (row in 0 until ch) {
        val vb = row * vRow
        val ub = row * uRow
        for (col in 0 until cw) {
            val vi = vb + col * vPix
            val ui = ub + col * uPix
            if (vi >= vBuf.capacity() || ui >= uBuf.capacity()) return null
            out[i++] = vBuf.get(vi)
            out[i++] = uBuf.get(ui)
        }
    }
    return out
}
