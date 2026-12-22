package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.GpsFixed
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.MyLocation
import androidx.compose.material.icons.filled.NightsStay
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material.icons.filled.WbSunny
import androidx.compose.material.icons.filled.WbTwilight
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.AstralCalculator
import com.example.data.LocationCoordinate
import com.example.data.LocationPresets
import com.example.ui.ChronometerUiState
import com.example.ui.components.AstralSolarDial
import com.example.ui.theme.AuroraGreen
import com.example.ui.theme.CelestialCyan
import com.example.ui.theme.CosmicBackground
import com.example.ui.theme.CosmicBorder
import com.example.ui.theme.CosmicSurface
import com.example.ui.theme.CosmicSurfaceVariant
import com.example.ui.theme.NebulaRose
import com.example.ui.theme.SolarAmber
import com.example.ui.theme.SolarGold
import com.example.ui.theme.SolarGoldLight
import com.example.ui.theme.SolarHorizon
import com.example.ui.theme.StarlightIndigo
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone

@Composable
fun ClockScreen(
    state: ChronometerUiState,
    onOpenHorizonDialog: () -> Unit,
    onDismissHorizonDialog: () -> Unit,
    onSelectCoordinate: (LocationCoordinate) -> Unit,
    onApplyCustomCoordinates: (Double, Double, String) -> Unit,
    onRequestGps: () -> Unit,
    onTogglePrecision: () -> Unit,
    modifier: Modifier = Modifier
) {
    val timeZone = remember(state.currentCoordinate.timeZoneId) {
        TimeZone.getTimeZone(state.currentCoordinate.timeZoneId)
    }
    val civilTimeFmt = remember(state.currentCoordinate.timeZoneId) {
        SimpleDateFormat("HH:mm:ss", Locale.getDefault()).apply { this.timeZone = timeZone }
    }
    val civilShortFmt = remember(state.currentCoordinate.timeZoneId) {
        SimpleDateFormat("HH:mm", Locale.getDefault()).apply { this.timeZone = timeZone }
    }

    val civilNow = civilTimeFmt.format(Date(state.currentMillis))
    val sunriseCivil = civilShortFmt.format(Date(state.milestones.sunriseStartMillis))
    val sunsetCivil = civilShortFmt.format(Date(state.milestones.sunsetEndMillis))

    Box(
        modifier = modifier
            .fillMaxSize()
            .drawBehind {
                // Subtle observatory horizon radiance behind the central solar dial
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            (if (state.solarPosition.isDaytime) SolarGold else StarlightIndigo)
                                .copy(alpha = 0.11f),
                            Color.Transparent
                        ),
                        center = Offset(size.width * 0.5f, size.height * 0.24f),
                        radius = size.minDimension * 0.72f
                    ),
                    radius = size.minDimension * 0.72f,
                    center = Offset(size.width * 0.5f, size.height * 0.24f)
                )
            },
        contentAlignment = Alignment.TopCenter
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 600.dp)
                .padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
            contentPadding = PaddingValues(top = 6.dp, bottom = 32.dp)
        ) {
            // Active Horizon Coordinate Pill
            item {
                Card(
                    colors = CardDefaults.cardColors(containerColor = CosmicSurface.copy(alpha = 0.92f)),
                    shape = RoundedCornerShape(18.dp),
                    border = BorderStroke(
                        1.dp,
                        if (state.currentCoordinate.isDeviceGps) AuroraGreen.copy(alpha = 0.4f) else CosmicBorder
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable(onClick = onOpenHorizonDialog)
                        .testTag("location_selector_card")
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 56.dp)
                            .padding(horizontal = 14.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(36.dp)
                                    .clip(CircleShape)
                                    .background(
                                        if (state.currentCoordinate.isDeviceGps) {
                                            AuroraGreen.copy(alpha = 0.16f)
                                        } else {
                                            SolarGold.copy(alpha = 0.14f)
                                        }
                                    ),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = if (state.currentCoordinate.isDeviceGps) {
                                        Icons.Default.GpsFixed
                                    } else {
                                        Icons.Default.LocationOn
                                    },
                                    contentDescription = stringResource(R.string.action_select_horizon),
                                    tint = if (state.currentCoordinate.isDeviceGps) AuroraGreen else SolarGold,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                            Column {
                                Text(
                                    text = state.currentCoordinate.name,
                                    style = MaterialTheme.typography.titleSmall,
                                    color = TextPrimary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = "${state.currentCoordinate.formattedCoordinates()} · ${state.currentCoordinate.region}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = TextSecondary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                        TextButton(
                            onClick = onOpenHorizonDialog,
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("change_location_button")
                        ) {
                            Text("Horizon", color = SolarGoldLight, style = MaterialTheme.typography.labelLarge)
                        }
                    }
                }
            }

            // Optional brief location notice
            state.locationNotice?.let { notice ->
                item {
                    Text(
                        text = notice,
                        style = MaterialTheme.typography.labelSmall,
                        color = AuroraGreen,
                        modifier = Modifier.padding(horizontal = 6.dp)
                    )
                }
            }

            // Hero Astronomical Dial & Live Phase Summary
            item {
                Card(
                    colors = CardDefaults.cardColors(containerColor = CosmicSurface.copy(alpha = 0.94f)),
                    shape = RoundedCornerShape(28.dp),
                    border = CardDefaults.outlinedCardBorder().copy(
                        brush = Brush.verticalGradient(
                            listOf(SolarGold.copy(alpha = 0.45f), CosmicBorder.copy(alpha = 0.6f))
                        )
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("hero_astral_clock")
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 18.dp, vertical = 20.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        AstralSolarDial(
                            astralTime = state.astralTime,
                            solarPosition = state.solarPosition,
                            milestones = state.milestones
                        )

                        Spacer(modifier = Modifier.height(10.dp))

                        Text(
                            text = state.astralTime.currentPhaseDetail,
                            style = MaterialTheme.typography.bodySmall,
                            color = TextSecondary
                        )

                        Spacer(modifier = Modifier.height(14.dp))

                        // Civil Reference & Next Phase Countdown Strip
                        Surface(
                            color = CosmicSurfaceVariant.copy(alpha = 0.72f),
                            shape = RoundedCornerShape(14.dp),
                            border = BorderStroke(1.dp, CosmicBorder.copy(alpha = 0.7f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 14.dp, vertical = 10.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Schedule,
                                        contentDescription = null,
                                        tint = TextSecondary,
                                        modifier = Modifier.size(15.dp)
                                    )
                                    Column {
                                        Text(
                                            text = "CIVIL REFERENCE",
                                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp),
                                            color = TextMuted
                                        )
                                        Text(
                                            text = civilNow,
                                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                            color = TextPrimary
                                        )
                                    }
                                }
                                Column(horizontalAlignment = Alignment.End) {
                                    Text(
                                        text = "NEXT: ${state.astralTime.nextPhaseName.uppercase(Locale.US)}",
                                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp),
                                        color = SolarGoldLight
                                    )
                                    Text(
                                        text = "in ${state.astralTime.timeUntilNextPhase}",
                                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                        color = CelestialCyan
                                    )
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(14.dp))

                        // Solar Day Progress Line
                        Column(modifier = Modifier.fillMaxWidth()) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = "00:00 ($sunriseCivil)",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = SolarHorizon
                                )
                                Text(
                                    text = "Sunset ($sunsetCivil)",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = SolarGold
                                )
                                Text(
                                    text = "24:00 Rise",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = TextMuted
                                )
                            }
                            Spacer(modifier = Modifier.height(6.dp))
                            LinearProgressIndicator(
                                progress = { state.astralTime.progressPercentOfDay },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(7.dp)
                                    .clip(RoundedCornerShape(4.dp)),
                                color = if (state.solarPosition.isDaytime) SolarGold else CelestialCyan,
                                trackColor = CosmicSurfaceVariant
                            )
                        }
                    }
                }
            }

            // Collapsible SI Sub-Second Instrumentation Drawer
            item {
                Card(
                    colors = CardDefaults.cardColors(containerColor = CosmicSurface),
                    shape = RoundedCornerShape(18.dp),
                    border = BorderStroke(1.dp, CosmicBorder),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("precision_drawer_card")
                ) {
                    Column(modifier = Modifier.fillMaxWidth()) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 52.dp)
                                .clickable(onClick = onTogglePrecision)
                                .padding(horizontal = 16.dp, vertical = 12.dp)
                                .testTag("toggle_precision_button"),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Speed,
                                    contentDescription = null,
                                    tint = CelestialCyan,
                                    modifier = Modifier.size(18.dp)
                                )
                                Column {
                                    Text(
                                        text = "Sub-Second SI Precision",
                                        style = MaterialTheme.typography.titleSmall,
                                        color = TextPrimary
                                    )
                                    Text(
                                        text = if (state.isPrecisionExpanded) {
                                            AstralCalculator.SIDEREAL_ROTATION_LABEL
                                        } else {
                                            state.subSecondMetrics.fullTimestampString
                                        },
                                        style = MaterialTheme.typography.labelSmall,
                                        color = CelestialCyan,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                            Icon(
                                imageVector = if (state.isPrecisionExpanded) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                                contentDescription = if (state.isPrecisionExpanded) "Collapse precision panel" else "Expand precision panel",
                                tint = TextSecondary
                            )
                        }

                        AnimatedVisibility(
                            visible = state.isPrecisionExpanded,
                            enter = expandVertically(),
                            exit = shrinkVertically()
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(start = 16.dp, end = 16.dp, bottom = 14.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                HorizontalDivider(color = CosmicBorder.copy(alpha = 0.7f))
                                Spacer(modifier = Modifier.height(2.dp))
                                PrecisionRow("Millisecond (10⁻³ s)", String.format(Locale.US, "%03d ms", state.subSecondMetrics.milliseconds))
                                PrecisionRow("Microsecond (10⁻⁶ s)", String.format(Locale.US, "%03d µs", state.subSecondMetrics.microseconds))
                                PrecisionRow("Nanosecond (10⁻⁹ s)", String.format(Locale.US, "%03d ns", state.subSecondMetrics.nanoseconds))
                                PrecisionRow("Picosecond (10⁻¹² s)", state.subSecondMetrics.picoseconds)
                                PrecisionRow("Femtosecond (10⁻¹⁵ s)", state.subSecondMetrics.femtoseconds)
                                PrecisionRow("Attosecond (10⁻¹⁸ s)", state.subSecondMetrics.attoseconds)
                                PrecisionRow("Zeptosecond (10⁻²¹ s)", state.subSecondMetrics.zeptoseconds)
                                PrecisionRow("Yoctosecond (10⁻²⁴ s)", state.subSecondMetrics.yoctoseconds)
                                PrecisionRow("Planck Time (5.39×10⁻⁴⁴ s)", state.subSecondMetrics.planckTime)
                            }
                        }
                    }
                }
            }

            // Astronomical Solar Milestones Timeline Header
            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 4.dp, start = 2.dp, end = 2.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Solar Horizon Milestones",
                        style = MaterialTheme.typography.titleMedium,
                        color = TextPrimary
                    )
                    Text(
                        text = "ASTRAL · CIVIL",
                        style = MaterialTheme.typography.labelSmall,
                        color = TextMuted
                    )
                }
            }

            // 8 Exact Astronomical Solar Milestones
            item {
                val m = state.milestones
                val sunrise = m.sunriseStartMillis
                val items = listOf(
                    MilestoneSpec(0, "Sunrise Starts", "Top edge of sun meets horizon", m.sunriseStartMillis, "00:00:00", SolarGold, Icons.Default.WbTwilight),
                    MilestoneSpec(1, "Sunrise Ends", "Bottom edge leaves horizon", m.sunriseEndMillis, AstralCalculator.formatRelativeAstral(m.sunriseEndMillis, sunrise), SolarGoldLight, Icons.Default.WbSunny),
                    MilestoneSpec(2, "Golden Hour Ends", "Morning soft light concludes (6°)", m.morningGoldenHourEnd, AstralCalculator.formatRelativeAstral(m.morningGoldenHourEnd, sunrise), SolarAmber, Icons.Default.WbSunny),
                    MilestoneSpec(3, "Solar Noon", "Highest celestial zenith position", m.solarNoonMillis, AstralCalculator.formatRelativeAstral(m.solarNoonMillis, sunrise), SolarGold, Icons.Default.WbSunny),
                    MilestoneSpec(4, "Golden Hour Starts", "Soft light, best for photography", m.eveningGoldenHourStart, AstralCalculator.formatRelativeAstral(m.eveningGoldenHourStart, sunrise), SolarAmber, Icons.Default.WbTwilight),
                    MilestoneSpec(5, "Sunset Starts", "Bottom edge touches horizon", m.sunsetStartMillis, AstralCalculator.formatRelativeAstral(m.sunsetStartMillis, sunrise), SolarHorizon, Icons.Default.WbTwilight),
                    MilestoneSpec(6, "Sunset Ends", "Sun disappears below horizon", m.sunsetEndMillis, AstralCalculator.formatRelativeAstral(m.sunsetEndMillis, sunrise), SolarHorizon, Icons.Default.NightsStay),
                    MilestoneSpec(7, "Night Starts", "Dark enough for astronomy (−18°)", m.nightStartMillis, AstralCalculator.formatRelativeAstral(m.nightStartMillis, sunrise), CelestialCyan, Icons.Default.NightsStay)
                )

                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    items.forEach { spec ->
                        MilestoneRow(
                            spec = spec,
                            civilTime = civilTimeFmt.format(Date(spec.epochMillis)),
                            isActive = state.astralTime.activeMilestoneIndex == spec.index
                        )
                    }
                }
            }
        }
    }

    if (state.isHorizonDialogOpen) {
        HorizonCoordinatesDialog(
            currentCoordinate = state.currentCoordinate,
            onDismiss = onDismissHorizonDialog,
            onRequestGps = onRequestGps,
            onSelectPreset = onSelectCoordinate,
            onApplyCustom = onApplyCustomCoordinates
        )
    }
}

private data class MilestoneSpec(
    val index: Int,
    val title: String,
    val detail: String,
    val epochMillis: Long,
    val astralTime: String,
    val accent: Color,
    val icon: ImageVector
)

@Composable
private fun PrecisionRow(label: String, value: String) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(8.dp))
            .background(CosmicSurfaceVariant.copy(alpha = 0.55f))
            .padding(horizontal = 10.dp, vertical = 7.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(text = label, style = MaterialTheme.typography.bodySmall, color = TextSecondary)
        Text(text = value, style = MaterialTheme.typography.labelMedium, color = CelestialCyan)
    }
}

@Composable
private fun MilestoneRow(
    spec: MilestoneSpec,
    civilTime: String,
    isActive: Boolean
) {
    Card(
        colors = CardDefaults.cardColors(
            containerColor = if (isActive) CosmicSurfaceVariant else CosmicSurface
        ),
        shape = RoundedCornerShape(14.dp),
        border = BorderStroke(
            width = if (isActive) 1.5.dp else 1.dp,
            color = if (isActive) spec.accent.copy(alpha = 0.8f) else CosmicBorder
        ),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.weight(1f)
            ) {
                Box(
                    modifier = Modifier
                        .size(34.dp)
                        .clip(CircleShape)
                        .background(spec.accent.copy(alpha = if (isActive) 0.24f else 0.12f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = spec.icon,
                        contentDescription = null,
                        tint = spec.accent,
                        modifier = Modifier.size(18.dp)
                    )
                }
                Column {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = spec.title,
                            style = MaterialTheme.typography.titleSmall,
                            color = if (isActive) TextPrimary else TextPrimary.copy(alpha = 0.92f)
                        )
                        if (isActive) {
                            Surface(
                                color = spec.accent.copy(alpha = 0.2f),
                                shape = RoundedCornerShape(6.dp)
                            ) {
                                Text(
                                    text = "NOW",
                                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 8.sp, fontWeight = FontWeight.Bold),
                                    color = spec.accent,
                                    modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp)
                                )
                            }
                        }
                    }
                    Text(
                        text = spec.detail,
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
            Column(horizontalAlignment = Alignment.End) {
                Text(
                    text = spec.astralTime,
                    style = MaterialTheme.typography.labelMedium.copy(
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold
                    ),
                    color = spec.accent
                )
                Text(
                    text = civilTime,
                    style = MaterialTheme.typography.labelSmall,
                    color = TextMuted
                )
            }
        }
    }
}

@Composable
private fun HorizonCoordinatesDialog(
    currentCoordinate: LocationCoordinate,
    onDismiss: () -> Unit,
    onRequestGps: () -> Unit,
    onSelectPreset: (LocationCoordinate) -> Unit,
    onApplyCustom: (Double, Double, String) -> Unit
) {
    var labelText by remember { mutableStateOf("") }
    var latText by remember { mutableStateOf(String.format(Locale.US, "%.4f", currentCoordinate.latitude)) }
    var lonText by remember { mutableStateOf(String.format(Locale.US, "%.4f", currentCoordinate.longitude)) }
    var validationError by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = CosmicSurface,
        title = {
            Text(
                text = stringResource(R.string.horizon_title),
                style = MaterialTheme.typography.titleLarge,
                color = TextPrimary
            )
        },
        text = {
            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 460.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                item {
                    Button(
                        onClick = onRequestGps,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = AuroraGreen,
                            contentColor = CosmicBackground
                        ),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .testTag("use_my_gps_button")
                    ) {
                        Icon(Icons.Default.MyLocation, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Sync Live Device GPS", style = MaterialTheme.typography.labelLarge)
                    }
                }

                item {
                    HorizontalDivider(color = CosmicBorder)
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "Manual Coordinates",
                        style = MaterialTheme.typography.titleSmall,
                        color = SolarGoldLight
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    OutlinedTextField(
                        value = labelText,
                        onValueChange = { labelText = it },
                        label = { Text("Horizon Label (optional)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = latText,
                            onValueChange = { latText = it; validationError = null },
                            label = { Text("Latitude") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Text),
                            singleLine = true,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("custom_lat_input")
                        )
                        OutlinedTextField(
                            value = lonText,
                            onValueChange = { lonText = it; validationError = null },
                            label = { Text("Longitude") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Text),
                            singleLine = true,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("custom_lon_input")
                        )
                    }
                    validationError?.let { err ->
                        Text(
                            text = err,
                            style = MaterialTheme.typography.labelSmall,
                            color = NebulaRose,
                            modifier = Modifier.padding(top = 4.dp)
                        )
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                    Button(
                        onClick = {
                            val lat = latText.toDoubleOrNull()
                            val lon = lonText.toDoubleOrNull()
                            if (lat == null || lat !in -89.9..89.9 || lon == null || lon !in -180.0..180.0) {
                                validationError = "Enter latitude between −89.9 and 89.9, longitude between −180 and 180."
                            } else {
                                onApplyCustom(lat, lon, labelText.trim())
                            }
                        },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = SolarGold,
                            contentColor = CosmicBackground
                        ),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .testTag("apply_custom_coords_button")
                    ) {
                        Text("Apply Coordinates", style = MaterialTheme.typography.labelLarge)
                    }
                }

                item {
                    HorizontalDivider(color = CosmicBorder)
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "Reference Observatories",
                        style = MaterialTheme.typography.titleSmall,
                        color = TextSecondary
                    )
                }

                items(LocationPresets.ALL_PRESETS.size) { idx ->
                    val preset = LocationPresets.ALL_PRESETS[idx]
                    val isSelected = !currentCoordinate.isDeviceGps && currentCoordinate.name == preset.name
                    Surface(
                        color = if (isSelected) SolarGold.copy(alpha = 0.14f) else CosmicSurfaceVariant,
                        shape = RoundedCornerShape(10.dp),
                        border = if (isSelected) BorderStroke(1.dp, SolarGold) else null,
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .clickable { onSelectPreset(preset) }
                            .testTag("preset_${preset.name.replace(" ", "_").lowercase(Locale.US)}")
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(preset.name, style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold), color = TextPrimary)
                                Text(preset.formattedCoordinates(), style = MaterialTheme.typography.labelSmall, color = TextSecondary)
                            }
                            if (isSelected) {
                                Icon(Icons.Default.Check, contentDescription = "Selected", tint = SolarGold, modifier = Modifier.size(18.dp))
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss, modifier = Modifier.heightIn(min = 48.dp)) {
                Text("Close", color = SolarGoldLight)
            }
        }
    )
}
