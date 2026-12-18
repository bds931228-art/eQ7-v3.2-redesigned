package com.chery.eq7cockpit

import android.annotation.SuppressLint
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

object CockpitPalette {
    val BgDark = Color(0xFF060D15)
    val BgMid = Color(0xFF0B1A2A)
    val GlassTop = Color(0xCC122638)
    val GlassBottom = Color(0xCC0A1623)
    val GlassBorder = Color(0x5529CFFF)
    val GlassBorderSoft = Color(0x337EC8E3)
    val Cyan = Color(0xFF1ED6FF)
    val CyanSoft = Color(0x331ED6FF)
    val Emerald = Color(0xFF22E58B)
    val EmeraldSoft = Color(0x3322E58B)
    val Amber = Color(0xFFFFB74D)
    val Red = Color(0xFFFF4D4F)
    val TextPrimary = Color(0xFFF2F9FF)
    val TextMuted = Color(0xFF8EAAC0)
    val LightBg = Color(0xFFEAF1F7)
    val LightGlassTop = Color(0xF0FFFFFF)
    val LightGlassBottom = Color(0xE0F2F7FC)
    val LightBorder = Color(0x330B5F7A)
    val LightText = Color(0xFF0F2130)
    val LightMuted = Color(0xFF536D82)
}

@Immutable
data class CockpitThemeColors(
    val isDark: Boolean,
    val bgTop: Color,
    val bgBottom: Color,
    val glassTop: Color,
    val glassBottom: Color,
    val border: Color,
    val borderSoft: Color,
    val text: Color,
    val muted: Color,
    val cyan: Color,
    val emerald: Color,
    val amber: Color,
    val red: Color
) {
    companion object {
        fun of(dark: Boolean) = if (dark) CockpitThemeColors(
            isDark = true,
            bgTop = CockpitPalette.BgMid,
            bgBottom = CockpitPalette.BgDark,
            glassTop = CockpitPalette.GlassTop,
            glassBottom = CockpitPalette.GlassBottom,
            border = CockpitPalette.GlassBorder,
            borderSoft = CockpitPalette.GlassBorderSoft,
            text = CockpitPalette.TextPrimary,
            muted = CockpitPalette.TextMuted,
            cyan = CockpitPalette.Cyan,
            emerald = CockpitPalette.Emerald,
            amber = CockpitPalette.Amber,
            red = CockpitPalette.Red
        ) else CockpitThemeColors(
            isDark = false,
            bgTop = CockpitPalette.LightBg,
            bgBottom = Color(0xFFD6E4F0),
            glassTop = CockpitPalette.LightGlassTop,
            glassBottom = CockpitPalette.LightGlassBottom,
            border = CockpitPalette.LightBorder,
            borderSoft = Color(0x220B5F7A),
            text = CockpitPalette.LightText,
            muted = CockpitPalette.LightMuted,
            cyan = Color(0xFF0088B8),
            emerald = Color(0xFF0E9F6E),
            amber = Color(0xFFD97706),
            red = Color(0xFFDC2626)
        )
    }
}

@Immutable
data class UiTripRecord(
    val id: String,
    val dateLabel: String,
    val routeTitle: String,
    val distanceKm: Float,
    val durationMin: Int,
    val avgSpeed: Int,
    val maxSpeed: Int,
    val efficiencyKwh: Float,
    val speedSeries: List<Float>,
    val powerSeries: List<Float>
)

@Immutable
data class UiKeyBinding(
    val id: String,
    val buttonLabelAr: String,
    val buttonLabelEn: String,
    val keyCode: Int,
    val actionId: String
)

@Immutable
data class CockpitUiState(
    val isArabic: Boolean = true,
    val themeMode: String = "dark",
    val dataSource: String = "demo",
    val isDark: Boolean = true,
    val showSplash: Boolean = true,
    val selectedTab: Int = 0,
    val speedKmh: Int = 0,
    val speedLimitKmh: Int = 80,
    val speedLimitSource: String = "OSM",
    val manualLimitKmh: Int = 80,
    val overspeedEnabled: Boolean = true,
    val overspeedToleranceKmh: Int = 5,
    val overspeedSnoozedUntilMs: Long = 0L,
    val gear: String = "P",
    val driveMode: String = "ECO",
    val socPercent: Int = 84,
    val rangeKm: Int = 412,
    val batteryTempC: Int = 28,
    val outsideTempC: Int = 24,
    val coolantTempC: Int = 34,
    val voltage12v: Float = 13.8f,
    val powerKw: Float = 14.2f,
    val sohPercent: Int = 97,
    val chargeLimitPercent: Int = 80,
    val acLeftTemp: Float = 22.0f,
    val acRightTemp: Float = 22.0f,
    val seatHeatOn: Boolean = false,
    val fanLevel: Int = 2,
    val recircOn: Boolean = true,
    val defrostFrontOn: Boolean = false,
    val defrostRearOn: Boolean = false,
    val doorsLocked: Boolean = true,
    val lightsAuto: Boolean = true,
    val wifiConnected: Boolean = true,
    val networkLabel: String = "5G",
    val clockText: String = "14:32",
    val vhalConnected: Boolean = false,
    val vhalPropertyCount: Int = 22,
    val adasPropertyCount: Int = 4,
    val probeLog: List<String> = emptyList(),
    val tiresBar: List<Float> = listOf(2.4f, 2.4f, 2.3f, 2.4f),
    val tiresTemp: List<Int> = listOf(31, 31, 30, 31),
    val adasStates: Map<String, Boolean> = mapOf(
        "LKA" to true, "ACC" to true, "BSD" to true,
        "AEB" to true, "TSR" to true, "FCW" to true
    ),
    val mediaSource: String = "Bluetooth",
    val mediaTitle: String = "طريق السفر",
    val mediaArtist: String = "موسيقى هادئة للقيادة",
    val mediaPlaying: Boolean = false,
    val mediaProgress: Float = 0.36f,
    val mediaShuffle: Boolean = false,
    val mediaRepeat: Boolean = false,
    val mediaVolume: Float = 0.65f,
    val showVoiceOverlay: Boolean = false,
    val voiceStatusText: String = "جارِ الاستماع…",
    val voiceTranscript: String = "«ابحث عن أقرب محطة شحن سريع»",
    val showInAppHud: Boolean = false,
    val hudOverlayEnabled: Boolean = false,
    val autoStartEnabled: Boolean = true,
    val voiceAlertsEnabled: Boolean = true,
    val lockWhileDriving: Boolean = false,
    val tripRecording: Boolean = false,
    val autoRecordTrips: Boolean = true,
    val currentTripDistKm: Float = 18.4f,
    val currentTripMin: Int = 22,
    val currentTripAvgSpeed: Int = 50,
    val currentTripMaxSpeed: Int = 92,
    val currentTripEff: Float = 14.2f,
    val odometerKm: Int = 14280,
    val co2SavedKg: Float = 2140f,
    val trips: List<UiTripRecord> = defaultTrips(),
    val activeTripId: String = "T1",
    val keyBindings: List<UiKeyBinding> = defaultKeyBindings(),
    val learningBindingId: String? = null,
    val cameraLens: String = "360°",
    val navQuery: String = "",
    val navTurnText: String = "بعد 300 م انعطف يميناً",
    val navStreet: String = "طريق الملك فهد",
    val navEtaMin: Int = 18,
    val navRemainingKm: Float = 14.2f,
    val showEvChargers: Boolean = true,
    val showHexDialog: Boolean = false,
    val showSpeedDialog: Boolean = false,
    val statusBanner: String? = null
)

fun defaultTrips(): List<UiTripRecord> = listOf(
    UiTripRecord(
        id = "T1", dateLabel = "اليوم • 08:15", routeTitle = "المنزل ← المكتب",
        distanceKm = 18.4f, durationMin = 24, avgSpeed = 46, maxSpeed = 88, efficiencyKwh = 13.8f,
        speedSeries = listOf(0f, 32f, 54f, 68f, 88f, 72f, 45f, 62f, 40f, 0f),
        powerSeries = listOf(5f, 24f, 18f, 34f, -14f, 20f, -18f, 15f, -8f, 0f)
    ),
    UiTripRecord(
        id = "T2", dateLabel = "أمس • 17:40", routeTitle = "المكتب ← محطة الشحن",
        distanceKm = 27.6f, durationMin = 35, avgSpeed = 52, maxSpeed = 102, efficiencyKwh = 14.9f,
        speedSeries = listOf(0f, 40f, 75f, 102f, 94f, 60f, 48f, 78f, 35f, 0f),
        powerSeries = listOf(8f, 30f, 38f, 22f, -16f, 14f, 26f, -12f, -6f, 0f)
    ),
    UiTripRecord(
        id = "T3", dateLabel = "قبل يومين • 11:05", routeTitle = "جولة وسط المدينة",
        distanceKm = 12.1f, durationMin = 21, avgSpeed = 34, maxSpeed = 64, efficiencyKwh = 12.7f,
        speedSeries = listOf(0f, 25f, 42f, 64f, 52f, 30f, 48f, 55f, 20f, 0f),
        powerSeries = listOf(4f, 18f, 12f, -10f, 16f, -14f, 20f, -16f, 6f, 0f)
    )
)

fun defaultKeyBindings(): List<UiKeyBinding> = listOf(
    UiKeyBinding("voice", "زر الصوت", "Voice Button", 231, "VOICE"),
    UiKeyBinding("next", "زر التالي", "Next Track", 87, "NEXT"),
    UiKeyBinding("mute", "زر كتم الصوت", "Mute Button", 164, "HUD"),
    UiKeyBinding("menu", "زر القائمة", "Menu Button", 82, "HOME")
)

@Composable
fun GlassCard(
    colors: CockpitThemeColors,
    modifier: Modifier = Modifier,
    cornerRadius: Dp = 18.dp,
    accentBorder: Color? = null,
    contentPadding: PaddingValues = PaddingValues(14.dp),
    onClick: (() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    val shape = RoundedCornerShape(cornerRadius)
    val base = modifier
        .clip(shape)
        .background(Brush.verticalGradient(listOf(colors.glassTop, colors.glassBottom)))
        .border(1.dp, accentBorder ?: colors.border, shape)
        .let { if (onClick != null) it.clickable { onClick() } else it }
        .padding(contentPadding)
    Column(modifier = base, content = content)
}

@Composable
fun StatusPill(
    label: String,
    accent: Color,
    colors: CockpitThemeColors,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
    onClick: (() -> Unit)? = null
) {
    val shape = RoundedCornerShape(50)
    Row(
        modifier = modifier
            .clip(shape)
            .background(accent.copy(alpha = 0.14f))
            .border(1.dp, accent.copy(alpha = 0.55f), shape)
            .let { if (onClick != null) it.clickable { onClick() } else it }
            .padding(horizontal = 12.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        if (icon != null) {
            Icon(icon, contentDescription = null, tint = accent, modifier = Modifier.size(14.dp))
        }
        Text(
            text = label,
            color = if (colors.isDark) colors.text else accent,
            fontSize = 11.sp,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1
        )
    }
}

@Composable
fun Eq7ToggleRow(
    title: String,
    subtitle: String? = null,
    checked: Boolean,
    colors: CockpitThemeColors,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 5.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
            Text(title, color = colors.text, fontSize = 13.sp, fontWeight = FontWeight.Medium)
            if (!subtitle.isNullOrBlank()) {
                Text(subtitle, color = colors.muted, fontSize = 11.sp)
            }
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = Color.White,
                checkedTrackColor = colors.cyan,
                uncheckedThumbColor = colors.muted,
                uncheckedTrackColor = colors.borderSoft
            )
        )
    }
}

@Composable
fun MetallicCheryMark(modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val chrome = Brush.linearGradient(
            listOf(Color(0xFFFFFFFF), Color(0xFF9CB4C9), Color(0xFFE7F2FA), Color(0xFF566B7D)),
            start = Offset.Zero,
            end = Offset(w, h)
        )
        drawOval(
            brush = chrome,
            topLeft = Offset(w * 0.06f, h * 0.14f),
            size = Size(w * 0.88f, h * 0.72f),
            style = Stroke(width = h * 0.11f)
        )
        val path = Path().apply {
            moveTo(w * 0.50f, h * 0.24f)
            lineTo(w * 0.28f, h * 0.76f)
            moveTo(w * 0.50f, h * 0.24f)
            lineTo(w * 0.72f, h * 0.76f)
            moveTo(w * 0.36f, h * 0.56f)
            lineTo(w * 0.64f, h * 0.56f)
        }
        drawPath(path, brush = chrome, style = Stroke(width = h * 0.10f, cap = StrokeCap.Round))
    }
}

@Composable
fun CockpitSpeedLimitSign(
    limit: Int,
    modifier: Modifier = Modifier,
    sizeDp: Dp = 46.dp,
    onClick: (() -> Unit)? = null
) {
    Box(
        modifier = modifier
            .size(sizeDp)
            .clip(CircleShape)
            .background(Color.White)
            .border(5.dp, Color(0xFFE53935), CircleShape)
            .let { if (onClick != null) it.clickable { onClick() } else it },
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = limit.toString(),
            color = Color(0xFF101418),
            fontSize = (sizeDp.value * 0.34f).sp,
            fontWeight = FontWeight.ExtraBold
        )
    }
}

@Composable
fun CircularBatteryGauge(
    socPercent: Int,
    rangeText: String,
    colors: CockpitThemeColors,
    modifier: Modifier = Modifier,
    sizeDp: Dp = 128.dp
) {
    val clamped = socPercent.coerceIn(0, 100)
    Box(modifier = modifier.size(sizeDp), contentAlignment = Alignment.Center) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val stroke = size.minDimension * 0.095f
            val inset = stroke / 2f + 4f
            val arcSize = Size(size.width - inset * 2, size.height - inset * 2)
            drawArc(
                color = colors.borderSoft,
                startAngle = 135f,
                sweepAngle = 270f,
                useCenter = false,
                topLeft = Offset(inset, inset),
                size = arcSize,
                style = Stroke(stroke, cap = StrokeCap.Round)
            )
            drawArc(
                brush = Brush.sweepGradient(listOf(colors.emerald, colors.cyan, colors.emerald)),
                startAngle = 135f,
                sweepAngle = 270f * (clamped / 100f),
                useCenter = false,
                topLeft = Offset(inset, inset),
                size = arcSize,
                style = Stroke(stroke, cap = StrokeCap.Round)
            )
        }
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                text = "$clamped%",
                color = colors.text,
                fontSize = (sizeDp.value * 0.21f).sp,
                fontWeight = FontWeight.ExtraBold
            )
            Text(
                text = rangeText,
                color = colors.muted,
                fontSize = (sizeDp.value * 0.085f).sp,
                textAlign = TextAlign.Center
            )
        }
    }
}

@Composable
fun GearSelectorColumn(
    activeGear: String,
    colors: CockpitThemeColors,
    onSelect: (String) -> Unit
) {
    val gears = listOf("P", "R", "N", "D")
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
        gears.forEach { g ->
            val selected = activeGear.equals(g, ignoreCase = true)
            val tint = if (selected) colors.cyan else colors.muted
            Box(
                modifier = Modifier
                    .size(width = 34.dp, height = 34.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .background(if (selected) colors.cyan.copy(alpha = 0.2f) else Color.Transparent)
                    .border(
                        width = if (selected) 1.5.dp else 1.dp,
                        color = if (selected) colors.cyan else colors.borderSoft,
                        shape = RoundedCornerShape(8.dp)
                    )
                    .clickable { onSelect(g) },
                contentAlignment = Alignment.Center
            ) {
                Text(g, color = tint, fontWeight = FontWeight.ExtraBold, fontSize = 14.sp)
            }
        }
    }
}

@Composable
fun SmoothAreaLineChart(
    values: List<Float>,
    lineColor: Color,
    secondaryValues: List<Float>? = null,
    secondaryColor: Color = Color(0xFF22E58B),
    colors: CockpitThemeColors,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier) {
        if (values.size < 2) return@Canvas
        val all = if (secondaryValues != null) values + secondaryValues else values
        val minV = all.minOrNull() ?: 0f
        val maxV = (all.maxOrNull() ?: 1f).coerceAtLeast(minV + 1f)
        val span = maxV - minV

        for (i in 0..3) {
            val y = size.height * (i / 3f)
            drawLine(colors.borderSoft, Offset(0f, y), Offset(size.width, y), strokeWidth = 1f)
        }

        fun drawSeries(series: List<Float>, strokeColor: Color, fillArea: Boolean) {
            val stepX = size.width / (series.size - 1).coerceAtLeast(1)
            val pts = series.mapIndexed { idx, v ->
                Offset(idx * stepX, size.height - ((v - minV) / span) * (size.height * 0.88f) - size.height * 0.06f)
            }
            val path = Path().apply {
                moveTo(pts.first().x, pts.first().y)
                for (i in 1 until pts.size) {
                    val prev = pts[i - 1]
                    val curr = pts[i]
                    val midX = (prev.x + curr.x) / 2f
                    cubicTo(midX, prev.y, midX, curr.y, curr.x, curr.y)
                }
            }
            if (fillArea) {
                val fill = Path().apply {
                    addPath(path)
                    lineTo(size.width, size.height)
                    lineTo(0f, size.height)
                    close()
                }
                drawPath(
                    fill,
                    Brush.verticalGradient(listOf(strokeColor.copy(alpha = 0.35f), Color.Transparent))
                )
            }
            drawPath(path, strokeColor, style = Stroke(width = 3.5f, cap = StrokeCap.Round))
        }

        drawSeries(values, lineColor, fillArea = true)
        if (!secondaryValues.isNullOrEmpty() && secondaryValues.size >= 2) {
            drawSeries(secondaryValues, secondaryColor, fillArea = false)
        }
    }
}

@Composable
fun EnergyDonutChart(
    segments: List<Pair<Float, Color>>,
    modifier: Modifier = Modifier
) {
    val total = segments.sumOf { it.first.toDouble() }.toFloat().coerceAtLeast(1f)
    Canvas(modifier = modifier) {
        val stroke = size.minDimension * 0.2f
        val inset = stroke / 2f + 2f
        val arcSize = Size(size.width - inset * 2, size.height - inset * 2)
        var start = -90f
        segments.forEach { (value, color) ->
            val sweep = 360f * (value / total)
            drawArc(
                color = color,
                startAngle = start,
                sweepAngle = (sweep - 3f).coerceAtLeast(1f),
                useCenter = false,
                topLeft = Offset(inset, inset),
                size = arcSize,
                style = Stroke(stroke, cap = StrokeCap.Butt)
            )
            start += sweep
        }
    }
}

@Composable
fun WeeklyBarChart(
    bars: List<Pair<String, Float>>,
    colors: CockpitThemeColors,
    modifier: Modifier = Modifier
) {
    val maxV = (bars.maxOfOrNull { it.second } ?: 1f).coerceAtLeast(1f)
    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(8.dp)) {
        bars.forEach { (day, value) ->
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                Text(day, color = colors.muted, fontSize = 11.sp, modifier = Modifier.width(44.dp))
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height(10.dp)
                        .clip(RoundedCornerShape(6.dp))
                        .background(colors.borderSoft)
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxHeight()
                            .fillMaxWidth((value / maxV).coerceIn(0.05f, 1f))
                            .clip(RoundedCornerShape(6.dp))
                            .background(Brush.horizontalGradient(listOf(colors.emerald, colors.cyan)))
                    )
                }
                Text(
                    "${value.toInt()} كم",
                    color = colors.text,
                    fontSize = 10.sp,
                    textAlign = TextAlign.End,
                    modifier = Modifier.width(46.dp)
                )
            }
        }
    }
}

@Composable
fun RoadCoverArt(modifier: Modifier = Modifier) {
    Image(
        painter = painterResource(id = R.drawable.media_cover_road),
        contentDescription = "Album Cover",
        modifier = modifier.clip(RoundedCornerShape(16.dp)),
        contentScale = ContentScale.Crop
    )
}

@Composable
fun SteeringWheelGraphic(
    highlightedId: String?,
    colors: CockpitThemeColors,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier) {
        val cx = size.width / 2f
        val cy = size.height / 2f
        val r = size.minDimension * 0.40f

        drawCircle(
            brush = Brush.linearGradient(listOf(Color(0xFF475B6D), Color(0xFF1A2835), Color(0xFF3E5366))),
            radius = r,
            center = Offset(cx, cy),
            style = Stroke(width = r * 0.18f)
        )
        val spokeColor = Color(0xFF2B3D4E)
        drawLine(spokeColor, Offset(cx - r * 0.92f, cy), Offset(cx + r * 0.92f, cy), strokeWidth = r * 0.24f, cap = StrokeCap.Round)
        drawLine(spokeColor, Offset(cx, cy + r * 0.12f), Offset(cx, cy + r * 0.92f), strokeWidth = r * 0.24f, cap = StrokeCap.Round)

        val leftGlow = highlightedId == "voice" || highlightedId == "next"
        drawRoundRect(
            color = if (leftGlow) colors.cyan.copy(alpha = 0.45f) else Color(0xFF122333),
            topLeft = Offset(cx - r * 0.72f, cy - r * 0.10f),
            size = Size(r * 0.36f, r * 0.20f),
            cornerRadius = CornerRadius(12f, 12f)
        )
        drawRoundRect(
            color = if (leftGlow) colors.cyan else colors.border,
            topLeft = Offset(cx - r * 0.72f, cy - r * 0.10f),
            size = Size(r * 0.36f, r * 0.20f),
            cornerRadius = CornerRadius(12f, 12f),
            style = Stroke(2.5f)
        )

        val rightGlow = highlightedId == "mute" || highlightedId == "menu"
        drawRoundRect(
            color = if (rightGlow) colors.emerald.copy(alpha = 0.45f) else Color(0xFF122333),
            topLeft = Offset(cx + r * 0.36f, cy - r * 0.10f),
            size = Size(r * 0.36f, r * 0.20f),
            cornerRadius = CornerRadius(12f, 12f)
        )
        drawRoundRect(
            color = if (rightGlow) colors.emerald else colors.border,
            topLeft = Offset(cx + r * 0.36f, cy - r * 0.10f),
            size = Size(r * 0.36f, r * 0.20f),
            cornerRadius = CornerRadius(12f, 12f),
            style = Stroke(2.5f)
        )

        drawCircle(Color(0xFF0E1B28), radius = r * 0.30f, center = Offset(cx, cy))
        drawCircle(colors.cyan.copy(alpha = 0.7f), radius = r * 0.30f, center = Offset(cx, cy), style = Stroke(3f))
    }
}

@Composable
fun AdasRoadCanvas(
    colors: CockpitThemeColors,
    modifier: Modifier = Modifier
) {
    val measurer = rememberTextMeasurer()
    val inf = rememberInfiniteTransition(label = "radar")
    val pulse by inf.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(2200, easing = LinearEasing), RepeatMode.Restart),
        label = "pulse"
    )
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val vx = w / 2f
        val vy = h * 0.08f

        drawLine(colors.cyan.copy(alpha = 0.4f), Offset(vx - w * 0.10f, vy), Offset(w * 0.02f, h), strokeWidth = 3f)
        drawLine(colors.cyan.copy(alpha = 0.4f), Offset(vx + w * 0.10f, vy), Offset(w * 0.98f, h), strokeWidth = 3f)
        drawLine(
            colors.emerald.copy(alpha = 0.65f),
            Offset(vx - w * 0.04f, vy), Offset(w * 0.30f, h),
            strokeWidth = 2.5f,
            pathEffect = PathEffect.dashPathEffect(floatArrayOf(18f, 16f))
        )
        drawLine(
            colors.emerald.copy(alpha = 0.65f),
            Offset(vx + w * 0.04f, vy), Offset(w * 0.70f, h),
            strokeWidth = 2.5f,
            pathEffect = PathEffect.dashPathEffect(floatArrayOf(18f, 16f))
        )

        val egoCenter = Offset(vx, h * 0.72f)
        for (k in 0..2) {
            val phase = (pulse + k / 3f) % 1f
            val rr = h * (0.15f + phase * 0.50f)
            drawArc(
                color = colors.cyan.copy(alpha = (1f - phase) * 0.65f),
                startAngle = 215f,
                sweepAngle = 110f,
                useCenter = false,
                topLeft = Offset(egoCenter.x - rr, egoCenter.y - rr),
                size = Size(rr * 2, rr * 2),
                style = Stroke(width = 3f)
            )
        }

        val targetRectTopLeft = Offset(vx - 26f, h * 0.25f)
        drawRoundRect(
            color = colors.emerald.copy(alpha = 0.22f),
            topLeft = targetRectTopLeft,
            size = Size(52f, 82f),
            cornerRadius = CornerRadius(12f, 12f)
        )
        drawRoundRect(
            color = colors.emerald,
            topLeft = targetRectTopLeft,
            size = Size(52f, 82f),
            cornerRadius = CornerRadius(12f, 12f),
            style = Stroke(2.5f)
        )
        val label = measurer.measure("32 م", TextStyle(color = colors.emerald, fontSize = 11.sp, fontWeight = FontWeight.Bold))
        drawText(label, topLeft = Offset(vx - label.size.width / 2f, h * 0.16f))

        drawRoundRect(
            color = colors.cyan.copy(alpha = 0.2f),
            topLeft = Offset(w * 0.16f, h * 0.48f),
            size = Size(44f, 74f),
            cornerRadius = CornerRadius(10f, 10f)
        )
        drawRoundRect(
            color = colors.cyan,
            topLeft = Offset(w * 0.16f, h * 0.48f),
            size = Size(44f, 74f),
            cornerRadius = CornerRadius(10f, 10f),
            style = Stroke(2f)
        )
    }
}

@Composable
fun VoiceWaveformOrb(
    colors: CockpitThemeColors,
    modifier: Modifier = Modifier
) {
    val inf = rememberInfiniteTransition(label = "voice")
    val t by inf.animateFloat(
        initialValue = 0f,
        targetValue = (2f * PI).toFloat(),
        animationSpec = infiniteRepeatable(tween(2600, easing = LinearEasing), RepeatMode.Restart),
        label = "wave"
    )
    Canvas(modifier = modifier) {
        val cx = size.width / 2f
        val cy = size.height / 2f
        val r = size.minDimension * 0.34f
        drawCircle(
            Brush.radialGradient(listOf(colors.cyan.copy(alpha = 0.38f), Color.Transparent)),
            radius = r * 1.45f,
            center = Offset(cx, cy)
        )
        drawCircle(colors.cyan.copy(alpha = 0.35f), radius = r * 1.1f, center = Offset(cx, cy), style = Stroke(2f))
        drawCircle(Color(0xFF0A1D2E), radius = r, center = Offset(cx, cy))
        drawCircle(colors.cyan, radius = r, center = Offset(cx, cy), style = Stroke(3.5f))

        val count = 13
        val barSpacing = (r * 1.3f) / count
        for (i in 0 until count) {
            val x = cx - (count - 1) * barSpacing / 2f + i * barSpacing
            val env = 1f - kotlin.math.abs(i - count / 2f) / (count / 2f + 0.5f)
            val amp = (0.35f + 0.65f * kotlin.math.abs(sin(t + i * 0.6f))) * r * 0.72f * env
            drawLine(
                color = if (i % 2 == 0) colors.cyan else colors.emerald,
                start = Offset(x, cy - amp),
                end = Offset(x, cy + amp),
                strokeWidth = 6f,
                cap = StrokeCap.Round
            )
        }
    }
}

@Composable
fun AnimatedMediaWaveBar(
    playing: Boolean,
    colors: CockpitThemeColors,
    modifier: Modifier = Modifier
) {
    val inf = rememberInfiniteTransition(label = "eq")
    val phase by inf.animateFloat(
        initialValue = 0f,
        targetValue = (2f * PI).toFloat(),
        animationSpec = infiniteRepeatable(tween(1500, easing = LinearEasing), RepeatMode.Restart),
        label = "eqPhase"
    )
    Canvas(modifier = modifier) {
        val count = 32
        val gap = size.width / count
        for (i in 0 until count) {
            val hRatio = if (playing) {
                0.22f + 0.75f * kotlin.math.abs(sin(phase + i * 0.42f) * cos(i * 0.17f))
            } else {
                0.15f + 0.10f * kotlin.math.abs(sin(i * 0.7f))
            }
            val barH = size.height * hRatio
            val x = i * gap + gap / 2f
            drawLine(
                brush = Brush.verticalGradient(listOf(colors.cyan, colors.emerald)),
                start = Offset(x, (size.height - barH) / 2f),
                end = Offset(x, (size.height + barH) / 2f),
                strokeWidth = (gap * 0.45f).coerceAtLeast(3f),
                cap = StrokeCap.Round
            )
        }
    }
}

@SuppressLint("SetJavaScriptEnabled")
@Composable
fun LiveOsmMapFrame(
    isDark: Boolean,
    modifier: Modifier = Modifier
) {
    val tileUrl = if (isDark) {
        "https://{s}.basemaps.cartocdn.com/dark_all/{z}/{x}/{y}{r}.png"
    } else {
        "https://{s}.basemaps.cartocdn.com/light_all/{z}/{x}/{y}{r}.png"
    }
    val bgHex = if (isDark) "#07111C" else "#E6EFF7"
    val html = """
        <!DOCTYPE html>
        <html><head><meta name="viewport" content="width=device-width,initial-scale=1.0">
        <link rel="stylesheet" href="https://unpkg.com/leaflet@1.9.4/dist/leaflet.css"/>
        <script src="https://unpkg.com/leaflet@1.9.4/dist/leaflet.js"></script>
        <style>html,body,#m{margin:0;padding:0;width:100%;height:100%;background:$bgHex;}</style>
        </head><body><div id="m"></div>
        <script>
        var m = L.map('m',{zoomControl:false,attributionControl:false}).setView([36.3489,43.1577],13);
        L.tileLayer('$tileUrl',{maxZoom:18}).addTo(m);
        var pts=[[36.342,43.148],[36.349,43.158],[36.357,43.168],[36.364,43.175]];
        L.polyline(pts,{color:'#1ED6FF',weight:5,opacity:0.9}).addTo(m);
        L.circleMarker(pts[0],{radius:7,color:'#22E58B',fillColor:'#22E58B',fillOpacity:1}).addTo(m);
        L.circleMarker(pts[3],{radius:7,color:'#FF4D4F',fillColor:'#FF4D4F',fillOpacity:1}).addTo(m);
        </script></body></html>
    """.trimIndent()
    key(isDark) {
        AndroidView(
            modifier = modifier,
            factory = { ctx ->
                WebView(ctx).apply {
                    settings.javaScriptEnabled = true
                    settings.domStorageEnabled = true
                    webViewClient = WebViewClient()
                    loadDataWithBaseURL("https://unpkg.com/", html, "text/html", "UTF-8", null)
                }
            }
        )
    }
}
