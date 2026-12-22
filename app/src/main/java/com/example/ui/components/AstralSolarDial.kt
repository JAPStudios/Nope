package com.example.ui.components

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.AstralCalculator
import com.example.ui.theme.CelestialCyan
import com.example.ui.theme.CosmicBorder
import com.example.ui.theme.CosmicSurfaceVariant
import com.example.ui.theme.DeepNight
import com.example.ui.theme.SolarAmber
import com.example.ui.theme.SolarGold
import com.example.ui.theme.SolarGoldLight
import com.example.ui.theme.SolarHorizon
import com.example.ui.theme.StarlightIndigo
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import java.util.Locale
import kotlin.math.cos
import kotlin.math.sin

@Composable
fun AstralSolarDial(
    astralTime: AstralCalculator.AstralTime,
    solarPosition: AstralCalculator.SolarPosition,
    milestones: AstralCalculator.SolarMilestones,
    modifier: Modifier = Modifier
) {
    val infiniteTransition = rememberInfiniteTransition(label = "solar_corona")
    val pulseGlow by infiniteTransition.animateFloat(
        initialValue = 0.88f,
        targetValue = 1.16f,
        animationSpec = infiniteRepeatable(
            animation = tween(2400, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "pulse"
    )

    Box(
        modifier = modifier
            .fillMaxWidth()
            .widthIn(max = 360.dp)
            .aspectRatio(1f)
            .testTag("astral_solar_dial"),
        contentAlignment = Alignment.Center
    ) {
        Canvas(
            modifier = Modifier
                .fillMaxSize()
                .padding(12.dp)
        ) {
            val center = Offset(size.width / 2f, size.height / 2f)
            val radius = (size.minDimension / 2f) - 24.dp.toPx()
            val trackStroke = 14.dp.toPx()
            val dayMillis = AstralCalculator.FULL_SOLAR_DAY_MILLIS.toFloat()

            // Outer celestial reference ring
            drawCircle(
                color = CosmicBorder.copy(alpha = 0.25f),
                radius = radius + 16.dp.toPx(),
                center = center,
                style = Stroke(width = 1.dp.toPx())
            )

            // Base track
            drawCircle(
                color = CosmicSurfaceVariant,
                radius = radius,
                center = center,
                style = Stroke(width = trackStroke)
            )

            // Astronomical night arc (from sunset end through midnight to next sunrise)
            val dayFraction = ((milestones.sunsetEndMillis - milestones.sunriseStartMillis).toFloat() / dayMillis)
                .coerceIn(0.15f, 0.85f)
            val daySweep = dayFraction * 360f
            val nightStartAngle = 180f + daySweep
            val nightSweep = 360f - daySweep

            drawArc(
                brush = Brush.sweepGradient(
                    0.0f to CosmicBorder.copy(alpha = 0.55f),
                    0.5f to StarlightIndigo.copy(alpha = 0.28f),
                    1.0f to DeepNight,
                    center = center
                ),
                startAngle = nightStartAngle,
                sweepAngle = nightSweep,
                useCenter = false,
                topLeft = Offset(center.x - radius, center.y - radius),
                size = Size(radius * 2f, radius * 2f),
                style = Stroke(width = trackStroke - 4.dp.toPx(), cap = StrokeCap.Butt)
            )

            // Main daylight arc starting at 180° (Left Horizon = 00:00:00 Sunrise)
            drawArc(
                brush = Brush.linearGradient(
                    colors = listOf(SolarHorizon, SolarGold, SolarGoldLight, SolarGold, SolarHorizon),
                    start = Offset(center.x - radius, center.y),
                    end = Offset(center.x + radius, center.y)
                ),
                startAngle = 180f,
                sweepAngle = daySweep,
                useCenter = false,
                topLeft = Offset(center.x - radius, center.y - radius),
                size = Size(radius * 2f, radius * 2f),
                style = Stroke(width = trackStroke, cap = StrokeCap.Round)
            )

            // Morning Golden Hour accent band
            val morningGoldenSweep = ((milestones.morningGoldenHourEnd - milestones.sunriseStartMillis).toFloat() / dayMillis)
                .coerceIn(0.01f, 0.2f) * 360f
            drawArc(
                color = SolarAmber,
                startAngle = 180f,
                sweepAngle = morningGoldenSweep,
                useCenter = false,
                topLeft = Offset(center.x - radius, center.y - radius),
                size = Size(radius * 2f, radius * 2f),
                style = Stroke(width = trackStroke + 3.dp.toPx(), cap = StrokeCap.Round)
            )

            // Evening Golden Hour accent band
            val eveningGoldenOffset = ((milestones.eveningGoldenHourStart - milestones.sunriseStartMillis).toFloat() / dayMillis)
                .coerceIn(0.1f, 0.85f) * 360f
            val eveningGoldenSweep = ((milestones.sunsetEndMillis - milestones.eveningGoldenHourStart).toFloat() / dayMillis)
                .coerceIn(0.01f, 0.2f) * 360f
            drawArc(
                color = SolarAmber,
                startAngle = 180f + eveningGoldenOffset,
                sweepAngle = eveningGoldenSweep,
                useCenter = false,
                topLeft = Offset(center.x - radius, center.y - radius),
                size = Size(radius * 2f, radius * 2f),
                style = Stroke(width = trackStroke + 3.dp.toPx(), cap = StrokeCap.Round)
            )

            // Horizon axis line (00:00 Sunrise <-> Sunset)
            drawLine(
                color = SolarHorizon.copy(alpha = 0.45f),
                start = Offset(center.x - radius - 16.dp.toPx(), center.y),
                end = Offset(center.x + radius + 16.dp.toPx(), center.y),
                strokeWidth = 1.5.dp.toPx(),
                pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 8f))
            )

            // 24-hour Astral graduation ticks
            for (h in 0 until 24) {
                val angleRad = Math.toRadians((180f + (h / 24f) * 360f).toDouble())
                val isMajor = h % 6 == 0
                val isMid = h % 3 == 0
                val tickLength = when {
                    isMajor -> 14.dp.toPx()
                    isMid -> 9.dp.toPx()
                    else -> 5.dp.toPx()
                }
                val outerR = radius - trackStroke / 2f - 4.dp.toPx()
                val innerR = outerR - tickLength
                drawLine(
                    color = when {
                        isMajor -> SolarGoldLight
                        isMid -> TextSecondary.copy(alpha = 0.6f)
                        else -> TextMuted.copy(alpha = 0.35f)
                    },
                    start = Offset(
                        (center.x + innerR * cos(angleRad)).toFloat(),
                        (center.y + innerR * sin(angleRad)).toFloat()
                    ),
                    end = Offset(
                        (center.x + outerR * cos(angleRad)).toFloat(),
                        (center.y + outerR * sin(angleRad)).toFloat()
                    ),
                    strokeWidth = if (isMajor) 2.5.dp.toPx() else 1.dp.toPx(),
                    cap = StrokeCap.Round
                )
            }

            // Solar Noon zenith marker
            val noonFraction = ((milestones.solarNoonMillis - milestones.sunriseStartMillis).toFloat() / dayMillis)
                .coerceIn(0.05f, 0.95f)
            val noonRad = Math.toRadians((180f + noonFraction * 360f).toDouble())
            val noonMarker = Offset(
                (center.x + (radius + 16.dp.toPx()) * cos(noonRad)).toFloat(),
                (center.y + (radius + 16.dp.toPx()) * sin(noonRad)).toFloat()
            )
            drawCircle(color = SolarGoldLight, radius = 3.5.dp.toPx(), center = noonMarker)

            // Astronomical Night start marker
            val nightFraction = ((milestones.nightStartMillis - milestones.sunriseStartMillis).toFloat() / dayMillis)
                .coerceIn(0.15f, 0.98f)
            val nightRad = Math.toRadians((180f + nightFraction * 360f).toDouble())
            val nightMarker = Offset(
                (center.x + (radius + 16.dp.toPx()) * cos(nightRad)).toFloat(),
                (center.y + (radius + 16.dp.toPx()) * sin(nightRad)).toFloat()
            )
            drawCircle(color = CelestialCyan, radius = 3.dp.toPx(), center = nightMarker)

            // Live solar orb moving clockwise from 00:00 Sunrise
            val sunRad = Math.toRadians((180f + astralTime.progressPercentOfDay * 360f).toDouble())
            val sunPos = Offset(
                (center.x + radius * cos(sunRad)).toFloat(),
                (center.y + radius * sin(sunRad)).toFloat()
            )

            val orbColor = if (solarPosition.isDaytime) SolarGold else CelestialCyan
            val orbCore = if (solarPosition.isDaytime) SolarAmber else StarlightIndigo

            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        orbColor.copy(alpha = 0.55f * pulseGlow),
                        orbCore.copy(alpha = 0.16f),
                        Color.Transparent
                    ),
                    center = sunPos,
                    radius = 30.dp.toPx() * pulseGlow
                ),
                radius = 30.dp.toPx() * pulseGlow,
                center = sunPos
            )
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(Color.White, orbColor, orbCore),
                    center = sunPos,
                    radius = 11.dp.toPx()
                ),
                radius = 11.dp.toPx(),
                center = sunPos
            )
            drawCircle(color = Color.White, radius = 4.dp.toPx(), center = sunPos)
        }

        // Center Observatory Readout
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
            modifier = Modifier.padding(horizontal = 36.dp)
        ) {
            Text(
                text = astralTime.currentPhaseName.uppercase(Locale.US),
                style = MaterialTheme.typography.labelSmall.copy(
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 1.4.sp
                ),
                color = if (solarPosition.isDaytime) SolarGoldLight else CelestialCyan
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = String.format(
                    Locale.US,
                    "%02d:%02d:%02d",
                    astralTime.hours,
                    astralTime.minutes,
                    astralTime.seconds
                ),
                style = MaterialTheme.typography.displayLarge.copy(
                    fontSize = 40.sp,
                    lineHeight = 44.sp
                ),
                color = TextPrimary,
                maxLines = 1
            )
            Text(
                text = String.format(
                    Locale.US,
                    ".%03d ms  ·  %03d µs",
                    astralTime.milliseconds,
                    astralTime.microseconds
                ),
                style = MaterialTheme.typography.labelMedium,
                color = CelestialCyan
            )
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = "ALT ${String.format(Locale.US, "%.1f°", solarPosition.elevationDeg)}  ·  AZ ${String.format(Locale.US, "%.0f°", solarPosition.azimuthDeg)} ${solarPosition.compassCardinal}",
                style = MaterialTheme.typography.labelSmall,
                color = TextSecondary
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = "00:00:00 = SUNRISE",
                style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp, letterSpacing = 1.sp),
                color = TextMuted
            )
        }
    }
}
