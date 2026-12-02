package com.kontrol.panel.ui.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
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
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kontrol.panel.ui.theme.Accent
import com.kontrol.panel.ui.theme.Bad
import com.kontrol.panel.ui.theme.Good
import com.kontrol.panel.ui.theme.Surface1
import com.kontrol.panel.ui.theme.Surface2
import com.kontrol.panel.ui.theme.TextPrimary
import com.kontrol.panel.ui.theme.TextSecondary
import com.kontrol.panel.ui.theme.Warn
import com.kontrol.panel.ui.theme.Stroke as StrokeColor

/** Cam efektli yuvarlak kart. */
@Composable
fun GlassCard(
    modifier: Modifier = Modifier,
    gradient: Boolean = false,
    content: @Composable androidx.compose.foundation.layout.ColumnScope.() -> Unit
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(22.dp),
        color = if (gradient) Color.Transparent else Surface1,
        border = androidx.compose.foundation.BorderStroke(1.dp, StrokeColor)
    ) {
        if (gradient) {
            Box(
                Modifier
                    .background(
                        Brush.linearGradient(
                            listOf(Surface1, Surface2.copy(alpha = 0.85f))
                        )
                    )
                    .padding(16.dp)
            ) {
                Column { content() }
            }
        } else {
            Column(Modifier.padding(16.dp)) { content() }
        }
    }
}

/** Başlık + ince çizgi. */
@Composable
fun SectionTitle(title: String, trailing: @Composable (() -> Unit)? = null) {
    Row(
        Modifier.fillMaxWidth().padding(vertical = 4.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(6.dp).background(Accent, CircleShape))
            Spacer(Modifier.width(8.dp))
            Text(
                title,
                style = MaterialTheme.typography.titleMedium,
                color = TextPrimary
            )
        }
        trailing?.invoke()
    }
}

/** Yüzde çizgili ilerleme. */
@Composable
fun Meter(value: Float, color: Color = Accent, height: Dp = 8.dp) {
    val v by animateFloatAsState((value.coerceIn(0f, 100f)) / 100f, tween(500), label = "meter")
    LinearProgressIndicator(
        progress = { v },
        modifier = Modifier.fillMaxWidth().height(height).clip(RoundedCornerShape(50)),
        color = color,
        trackColor = StrokeColor,
        strokeCap = StrokeCap.Round
    )
}

/** İstatistik kutusu (etiket, değer, bar). */
@Composable
fun StatTile(
    label: String,
    value: String,
    sub: String = "",
    progress: Float? = null,
    color: Color = Accent,
    icon: String = ""
) {
    GlassCard(Modifier.fillMaxWidth()) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            if (icon.isNotEmpty()) {
                Box(
                    Modifier
                        .size(34.dp)
                        .background(color.copy(alpha = 0.15f), RoundedCornerShape(10.dp)),
                    contentAlignment = Alignment.Center
                ) { Text(icon, fontSize = 16.sp) }
                Spacer(Modifier.width(10.dp))
            }
            Column(Modifier.weight(1f)) {
                Text(label, style = MaterialTheme.typography.labelSmall, color = TextSecondary)
                Spacer(Modifier.height(2.dp))
                Row(verticalAlignment = Alignment.Bottom) {
                    Text(
                        value,
                        style = MaterialTheme.typography.titleLarge,
                        color = TextPrimary,
                        fontWeight = FontWeight.Bold
                    )
                    if (sub.isNotEmpty()) {
                        Spacer(Modifier.width(4.dp))
                        Text(sub, style = MaterialTheme.typography.labelSmall, color = TextSecondary)
                    }
                }
            }
        }
        if (progress != null) {
            Spacer(Modifier.height(10.dp))
            Meter(progress, color)
        }
    }
}

/** Halka gösterge (FPS, sıcaklık vs.). */
@Composable
fun RingGauge(
    value: Float,
    max: Float,
    label: String,
    unit: String,
    color: Color = Accent,
    size: Dp = 150.dp,
    sub: String = ""
) {
    val target = if (max <= 0f) 0f else (value / max).coerceIn(0f, 1f)
    val sweep by animateFloatAsState(target * 360f, tween(700), label = "ring")
    Box(Modifier.size(size), contentAlignment = Alignment.Center) {
        Canvas(Modifier.fillMaxSize()) {
            val w = 12.dp.toPx()
            drawArc(
                color = StrokeColor,
                startAngle = -90f, sweepAngle = 360f, useCenter = false,
                style = Stroke(w, cap = StrokeCap.Round)
            )
            drawArc(
                color = color,
                startAngle = -90f, sweepAngle = sweep, useCenter = false,
                style = Stroke(w, cap = StrokeCap.Round)
            )
        }
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Row(verticalAlignment = Alignment.Bottom) {
                Text(
                    value.toInt().coerceAtLeast(0).toString(),
                    fontSize = 34.sp, fontWeight = FontWeight.Bold, color = TextPrimary
                )
                Text(unit, fontSize = 13.sp, color = TextSecondary, modifier = Modifier.padding(bottom = 6.dp))
            }
            Text(label, style = MaterialTheme.typography.labelLarge, color = TextSecondary)
            if (sub.isNotEmpty()) {
                Text(sub, style = MaterialTheme.typography.labelSmall, color = color)
            }
        }
    }
}

/** Durum rozeti (bağlantı vs.). */
@Composable
fun Pill(text: String, color: Color) {
    Row(
        Modifier
            .clip(RoundedCornerShape(50))
            .background(color.copy(alpha = 0.14f))
            .border(1.dp, color.copy(alpha = 0.45f), RoundedCornerShape(50))
            .padding(horizontal = 10.dp, vertical = 5.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(Modifier.size(6.dp).clip(CircleShape).background(color))
        Spacer(Modifier.width(6.dp))
        Text(text, style = MaterialTheme.typography.labelSmall, color = color)
    }
}

fun tempColor(t: Float?): Color = when {
    t == null -> TextSecondary
    t >= 85f -> Bad
    t >= 70f -> Warn
    else -> Good
}

fun loadColor(p: Float): Color = when {
    p >= 90f -> Bad
    p >= 70f -> Warn
    else -> Good
}

/** Ortak boş durum metni. */
@Composable
fun EmptyHint(text: String) {
    Box(Modifier.fillMaxWidth().padding(24.dp), contentAlignment = Alignment.Center) {
        Text(text, color = TextSecondary, style = MaterialTheme.typography.bodyMedium)
    }
}
