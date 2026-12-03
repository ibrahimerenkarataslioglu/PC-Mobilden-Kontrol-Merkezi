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
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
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

/**
 * Yogun cam kart: 16dp yari cap, 13dp ic bosluk,
 * istege bagli yumusak dikey gradyan (Surface1 -> Surface2).
 */
@Composable
fun GlassCard(
    modifier: Modifier = Modifier,
    gradient: Boolean = false,
    content: @Composable androidx.compose.foundation.layout.ColumnScope.() -> Unit
) {
    val shape = RoundedCornerShape(16.dp)
    Surface(
        modifier = modifier,
        shape = shape,
        color = if (gradient) Color.Transparent else Surface1,
        border = androidx.compose.foundation.BorderStroke(1.dp, StrokeColor)
    ) {
        Box(
            Modifier
                .then(
                    if (gradient) Modifier
                        .clip(shape)
                        .background(Brush.verticalGradient(listOf(Surface1, Surface2.copy(alpha = 0.85f))))
                    else Modifier
                )
                .padding(13.dp)
        ) {
            Column { content() }
        }
    }
}

/** Kucuk etiket basligi: vurgu noktasi + ince harf araligi. */
@Composable
fun SectionTitle(title: String, trailing: @Composable (() -> Unit)? = null) {
    Row(
        Modifier.fillMaxWidth().padding(top = 2.dp, bottom = 1.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(5.dp).background(Accent, CircleShape))
            Spacer(Modifier.width(7.dp))
            Text(
                title,
                style = MaterialTheme.typography.labelLarge,
                color = TextSecondary
            )
        }
        trailing?.invoke()
    }
}

/** Yuzde cubugu: ince iz + gradyanli aktif track. */
@Composable
fun Meter(value: Float, color: Color = Accent, height: Dp = 5.dp) {
    val v by animateFloatAsState((value.coerceIn(0f, 100f)) / 100f, tween(500), label = "meter")
    val fill = remember(color) {
        Brush.horizontalGradient(listOf(color.copy(alpha = 0.65f), color))
    }
    // DrawScope lambda composable olmadığı için tema rengi önceden okunur
    val trackColor = StrokeColor
    Canvas(
        Modifier
            .fillMaxWidth()
            .height(height)
            .clip(RoundedCornerShape(50))
    ) {
        val r = CornerRadius(size.height / 2f)
        drawRoundRect(color = trackColor, cornerRadius = r)
        val w = size.width * v
        if (w > 0f) {
            drawRoundRect(brush = fill, cornerRadius = r, size = Size(w, size.height))
        }
    }
}

/** Istatistik kutusu (etiket, deger, bar) - sikı satırduzeyi. */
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
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(9.dp)
        ) {
            if (icon.isNotEmpty()) {
                Box(
                    Modifier
                        .size(30.dp)
                        .background(color.copy(alpha = 0.14f), RoundedCornerShape(8.dp)),
                    contentAlignment = Alignment.Center
                ) { Text(icon, fontSize = 14.sp) }
            }
            Column(Modifier.weight(1f)) {
                Text(
                    label,
                    style = MaterialTheme.typography.labelSmall,
                    color = TextSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Row(verticalAlignment = Alignment.Bottom) {
                    Text(
                        value,
                        style = MaterialTheme.typography.titleLarge,
                        color = TextPrimary,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (sub.isNotEmpty()) {
                        Spacer(Modifier.width(4.dp))
                        Text(
                            sub,
                            style = MaterialTheme.typography.labelSmall,
                            color = TextSecondary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }
        if (progress != null) {
            Spacer(Modifier.height(7.dp))
            Meter(progress, color)
        }
    }
}

/** Halka gosterge (FPS, sicaklik vs.). */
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
    // DrawScope lambda composable olmadığı için tema rengi önceden okunur
    val trackColor = StrokeColor
    Box(Modifier.size(size), contentAlignment = Alignment.Center) {
        Canvas(Modifier.fillMaxSize()) {
            val w = 9.dp.toPx()
            drawArc(
                color = trackColor,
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
                    fontSize = 26.sp, fontWeight = FontWeight.Bold, color = TextPrimary
                )
                if (unit.isNotEmpty()) {
                    Text(
                        unit,
                        fontSize = 11.sp,
                        color = TextSecondary,
                        modifier = Modifier.padding(bottom = 4.dp)
                    )
                }
            }
            Text(
                label,
                style = MaterialTheme.typography.labelSmall,
                color = TextSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            if (sub.isNotEmpty()) {
                Text(
                    sub,
                    style = MaterialTheme.typography.labelSmall,
                    color = color,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

/** Durum rozeti (baglanti vs.). */
@Composable
fun Pill(text: String, color: Color) {
    Row(
        Modifier
            .clip(RoundedCornerShape(50))
            .background(color.copy(alpha = 0.13f))
            .border(1.dp, color.copy(alpha = 0.4f), RoundedCornerShape(50))
            .padding(horizontal = 8.dp, vertical = 3.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(Modifier.size(5.dp).clip(CircleShape).background(color))
        Spacer(Modifier.width(5.dp))
        Text(text, style = MaterialTheme.typography.labelSmall, color = color, maxLines = 1)
    }
}

@Composable
fun tempColor(t: Float?): Color = when {
    t == null -> TextSecondary
    t >= 85f -> Bad
    t >= 70f -> Warn
    else -> Good
}

@Composable
fun loadColor(p: Float): Color = when {
    p >= 90f -> Bad
    p >= 70f -> Warn
    else -> Good
}

/** Ortak bos durum metni. */
@Composable
fun EmptyHint(text: String) {
    Box(
        Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 14.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text,
            color = TextSecondary,
            style = MaterialTheme.typography.bodyMedium,
            textAlign = TextAlign.Center
        )
    }
}
