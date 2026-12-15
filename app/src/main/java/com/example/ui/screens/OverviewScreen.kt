package com.example.ui.screens

import android.os.Build
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.BatteryChargingFull
import androidx.compose.material.icons.filled.BatteryStd
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.Memory
import androidx.compose.material.icons.filled.NetworkCheck
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Storage
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material.icons.outlined.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.model.AppResourceUsage
import com.example.ui.components.LiveOscilloscopeChart
import com.example.ui.components.LtrMetricText
import com.example.ui.components.RadialArcGauge
import com.example.ui.components.StatusPillBadge
import com.example.ui.components.TelemetryCard
import com.example.ui.theme.AmberEnergy
import com.example.ui.theme.CoralAlert
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.EmeraldMint
import com.example.ui.theme.IndigoStorage
import com.example.ui.theme.ObsidianBorder
import com.example.ui.theme.ObsidianCanvas
import com.example.ui.theme.ObsidianSurface
import com.example.ui.theme.ObsidianSurfaceElevated
import com.example.ui.theme.TelemetryNumberMedium
import com.example.ui.theme.TelemetryNumberSmall
import com.example.util.FormatUtils
import com.example.viewmodel.SystemMonitorUiState

@Composable
fun OverviewScreen(
    uiState: SystemMonitorUiState,
    onRequestBatteryBypass: () -> Unit,
    onNavigateToApps: () -> Unit,
    onNavigateToResources: () -> Unit,
    onNavigateToGuardian: () -> Unit,
    onSelectApp: (AppResourceUsage) -> Unit,
    getAppIcon: (String) -> ImageBitmap?,
    modifier: Modifier = Modifier
) {
    val snapshot = uiState.snapshot
    var selectedChartTab by remember { mutableIntStateOf(0) }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // 1. Hero System Telemetry Banner
        item(key = "hero_banner") {
            HeroSystemBannerCard(
                uiState = uiState,
                onNavigateToGuardian = onNavigateToGuardian
            )
        }

        // 2. Battery Optimization Bypass Banner (Prominent action if not yet bypassed)
        item(key = "bypass_banner") {
            BatteryBypassQuickCard(
                isIgnored = uiState.permissions.isBatteryOptimizationIgnored,
                onBypassClick = onRequestBatteryBypass,
                onOpenGuardian = onNavigateToGuardian
            )
        }

        // 3. Adaptive 2x2 (or 4-column on wide screens) Precision Resource Grid
        item(key = "telemetry_grid") {
            BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
                val isWide = maxWidth >= 600.dp
                if (isWide) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        RamTelemetryTile(
                            uiState = uiState,
                            onClick = onNavigateToResources,
                            modifier = Modifier.weight(1f)
                        )
                        BatteryTelemetryTile(
                            uiState = uiState,
                            onClick = onNavigateToResources,
                            modifier = Modifier.weight(1f)
                        )
                        NetworkTelemetryTile(
                            uiState = uiState,
                            onClick = onNavigateToResources,
                            modifier = Modifier.weight(1f)
                        )
                        StorageTelemetryTile(
                            uiState = uiState,
                            onClick = onNavigateToResources,
                            modifier = Modifier.weight(1f)
                        )
                    }
                } else {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            RamTelemetryTile(
                                uiState = uiState,
                                onClick = onNavigateToResources,
                                modifier = Modifier.weight(1f)
                            )
                            BatteryTelemetryTile(
                                uiState = uiState,
                                onClick = onNavigateToResources,
                                modifier = Modifier.weight(1f)
                            )
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            NetworkTelemetryTile(
                                uiState = uiState,
                                onClick = onNavigateToResources,
                                modifier = Modifier.weight(1f)
                            )
                            StorageTelemetryTile(
                                uiState = uiState,
                                onClick = onNavigateToResources,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }
            }
        }

        // 4. Live Multi-Stream Oscilloscope Card
        item(key = "live_oscilloscope") {
            TelemetryCard(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            text = stringResource(R.string.chart_title),
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        val liveReadout = when (selectedChartTab) {
                            0 -> "رم مصرفی: ${(snapshot.ram.usedPercent * 100).toInt()}%"
                            1 -> "↓ ${FormatUtils.formatSpeed(snapshot.network.downloadBytesPerSec)}  •  ↑ ${FormatUtils.formatSpeed(snapshot.network.uploadBytesPerSec)}"
                            else -> "دمای فعلی: ${FormatUtils.formatTemperature(snapshot.battery.temperatureCelsius)}"
                        }
                        LtrMetricText(
                            text = liveReadout,
                            style = TelemetryNumberSmall,
                            color = when (selectedChartTab) {
                                0 -> ElectricCyan
                                1 -> EmeraldMint
                                else -> AmberEnergy
                            }
                        )
                    }
                    StatusPillBadge(
                        label = stringResource(R.string.live_telemetry_badge),
                        color = ElectricCyan,
                        pulsing = true
                    )
                }

                Spacer(modifier = Modifier.height(10.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    val tabs = listOf(
                        stringResource(R.string.chart_tab_ram),
                        stringResource(R.string.chart_tab_net),
                        stringResource(R.string.chart_tab_battery)
                    )
                    tabs.forEachIndexed { index, label ->
                        FilterChip(
                            selected = selectedChartTab == index,
                            onClick = { selectedChartTab = index },
                            label = {
                                Text(
                                    text = label,
                                    style = MaterialTheme.typography.labelMedium
                                )
                            },
                            modifier = Modifier.testTag("chart_tab_$index"),
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = ElectricCyan.copy(alpha = 0.18f),
                                selectedLabelColor = ElectricCyan
                            )
                        )
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                val history = uiState.history
                when (selectedChartTab) {
                    0 -> LiveOscilloscopeChart(
                        primarySeries = history.map { it.ramPercent },
                        primaryColor = ElectricCyan,
                        fixedMaxValue = 100f,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(136.dp)
                    )
                    1 -> LiveOscilloscopeChart(
                        primarySeries = history.map { it.downloadKbps },
                        primaryColor = EmeraldMint,
                        secondarySeries = history.map { it.uploadKbps },
                        secondaryColor = AmberEnergy,
                        fixedMaxValue = null,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(136.dp)
                    )
                    else -> LiveOscilloscopeChart(
                        primarySeries = history.map { it.batteryTempC },
                        primaryColor = AmberEnergy,
                        fixedMaxValue = 55f,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(136.dp)
                    )
                }
            }
        }

        // 5. Top 3 Resource Consumers Preview
        item(key = "top_consumers") {
            TelemetryCard(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = stringResource(R.string.apps_top_consumers),
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    TextButton(
                        onClick = onNavigateToApps,
                        modifier = Modifier.testTag("overview_see_all_apps_button")
                    ) {
                        Text(
                            text = stringResource(R.string.apps_see_all),
                            style = MaterialTheme.typography.labelLarge
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))

                val topApps = uiState.allApps.take(3)
                if (topApps.isEmpty()) {
                    Text(
                        text = stringResource(R.string.apps_loading),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(vertical = 12.dp)
                    )
                } else {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        topApps.forEachIndexed { idx, app ->
                            TopConsumerMiniRow(
                                rank = idx + 1,
                                app = app,
                                icon = remember(app.packageName) { getAppIcon(app.packageName) },
                                onClick = { onSelectApp(app) }
                            )
                        }
                    }
                }
            }
        }

        item { Spacer(modifier = Modifier.height(8.dp)) }
    }
}

@Composable
private fun HeroSystemBannerCard(
    uiState: SystemMonitorUiState,
    onNavigateToGuardian: () -> Unit
) {
    val snapshot = uiState.snapshot
    val healthScore = snapshot.healthScore
    val (statusText, statusColor) = when {
        healthScore >= 80 -> stringResource(R.string.status_optimal) to EmeraldMint
        healthScore >= 55 -> stringResource(R.string.status_moderate) to AmberEnergy
        else -> stringResource(R.string.status_heavy) to CoralAlert
    }

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clip(MaterialTheme.shapes.large),
        shape = MaterialTheme.shapes.large,
        color = ObsidianSurface,
        border = BorderStroke(1.dp, ElectricCyan.copy(alpha = 0.25f))
    ) {
        Box(modifier = Modifier.fillMaxWidth()) {
            // Generated obsidian telemetry backdrop
            Image(
                painter = painterResource(id = R.drawable.img_telemetry_banner_1797335455913),
                contentDescription = stringResource(R.string.cd_hero_banner),
                contentScale = ContentScale.Crop,
                modifier = Modifier.matchParentSize(),
                alpha = 0.42f
            )

            // Scrim for crystal-clear Persian text legibility
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .background(
                        Brush.horizontalGradient(
                            colors = listOf(
                                ObsidianCanvas.copy(alpha = 0.65f),
                                ObsidianSurface.copy(alpha = 0.88f),
                                ObsidianSurface.copy(alpha = 0.94f)
                            )
                        )
                    )
            )

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(18.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        StatusPillBadge(
                            label = statusText,
                            color = statusColor,
                            pulsing = true
                        )
                    }

                    Text(
                        text = stringResource(R.string.system_health_title),
                        style = MaterialTheme.typography.headlineMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )

                    Text(
                        text = "${Build.MANUFACTURER} ${Build.MODEL} • ${snapshot.cpu.coreCount} هسته",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )

                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.clickable(onClick = onNavigateToGuardian)
                    ) {
                        StatusPillBadge(
                            label = if (uiState.permissions.isBatteryOptimizationIgnored) {
                                stringResource(R.string.bypass_badge_active)
                            } else {
                                stringResource(R.string.bypass_badge_inactive)
                            },
                            color = if (uiState.permissions.isBatteryOptimizationIgnored) EmeraldMint else CoralAlert
                        )
                        StatusPillBadge(
                            label = if (uiState.permissions.hasUsageStatsPermission) {
                                stringResource(R.string.usage_badge_active)
                            } else {
                                stringResource(R.string.usage_badge_inactive)
                            },
                            color = if (uiState.permissions.hasUsageStatsPermission) ElectricCyan else AmberEnergy
                        )
                    }
                }

                Spacer(modifier = Modifier.width(12.dp))

                RadialArcGauge(
                    progress = healthScore / 100f,
                    accentColor = statusColor,
                    centerValue = "$healthScore",
                    centerSubtitle = "از ۱۰۰",
                    strokeWidth = 9.dp,
                    modifier = Modifier.size(102.dp)
                )
            }
        }
    }
}

@Composable
private fun BatteryBypassQuickCard(
    isIgnored: Boolean,
    onBypassClick: () -> Unit,
    onOpenGuardian: () -> Unit
) {
    if (isIgnored) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .clickable(onClick = onOpenGuardian)
                .testTag("overview_bypass_active_card"),
            shape = MaterialTheme.shapes.medium,
            color = EmeraldMint.copy(alpha = 0.10f),
            border = BorderStroke(1.dp, EmeraldMint.copy(alpha = 0.35f))
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(38.dp)
                        .clip(CircleShape)
                        .background(EmeraldMint.copy(alpha = 0.18f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Filled.VerifiedUser,
                        contentDescription = null,
                        tint = EmeraldMint,
                        modifier = Modifier.size(20.dp)
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = stringResource(R.string.bypass_active_title),
                        style = MaterialTheme.typography.titleSmall,
                        color = EmeraldMint
                    )
                    Text(
                        text = stringResource(R.string.bypass_active_desc),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 2
                    )
                }
            }
        }
    } else {
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = MaterialTheme.shapes.medium,
            color = CoralAlert.copy(alpha = 0.10f),
            border = BorderStroke(1.dp, CoralAlert.copy(alpha = 0.40f))
        ) {
            Column(
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(CircleShape)
                            .background(CoralAlert.copy(alpha = 0.2f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.WarningAmber,
                            contentDescription = null,
                            tint = CoralAlert,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = stringResource(R.string.bypass_inactive_title),
                            style = MaterialTheme.typography.titleSmall,
                            color = CoralAlert
                        )
                        Text(
                            text = stringResource(R.string.bypass_inactive_desc),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                Button(
                    onClick = onBypassClick,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("overview_bypass_button"),
                    shape = MaterialTheme.shapes.small,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = CoralAlert,
                        contentColor = Color.White
                    )
                ) {
                    Icon(
                        imageVector = Icons.Filled.Shield,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = stringResource(R.string.bypass_action_button),
                        style = MaterialTheme.typography.labelLarge
                    )
                }
            }
        }
    }
}

@Composable
private fun RamTelemetryTile(
    uiState: SystemMonitorUiState,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val ram = uiState.snapshot.ram
    val pct = (ram.usedPercent * 100).toInt()
    val accent = if (pct > 82) CoralAlert else ElectricCyan

    TelemetryCard(
        modifier = modifier
            .clip(MaterialTheme.shapes.medium)
            .clickable(onClick = onClick)
            .testTag("tile_ram"),
        contentPadding = 14.dp
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = stringResource(R.string.metric_ram),
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Icon(
                imageVector = Icons.Filled.Memory,
                contentDescription = null,
                tint = accent,
                modifier = Modifier.size(18.dp)
            )
        }
        Spacer(modifier = Modifier.height(10.dp))
        LtrMetricText(
            text = "$pct%",
            style = TelemetryNumberMedium,
            color = accent
        )
        Spacer(modifier = Modifier.height(6.dp))
        LinearProgressIndicator(
            progress = { ram.usedPercent },
            modifier = Modifier
                .fillMaxWidth()
                .height(6.dp)
                .clip(RoundedCornerShape(999.dp)),
            color = accent,
            trackColor = ObsidianBorder.copy(alpha = 0.5f)
        )
        Spacer(modifier = Modifier.height(8.dp))
        LtrMetricText(
            text = "${FormatUtils.formatBytes(ram.usedBytes)} / ${FormatUtils.formatBytes(ram.totalBytes)}",
            style = TelemetryNumberSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
private fun BatteryTelemetryTile(
    uiState: SystemMonitorUiState,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val battery = uiState.snapshot.battery
    val accent = when {
        battery.temperatureCelsius >= 41f -> CoralAlert
        battery.isCharging -> EmeraldMint
        battery.levelPercent <= 20 -> CoralAlert
        else -> AmberEnergy
    }

    TelemetryCard(
        modifier = modifier
            .clip(MaterialTheme.shapes.medium)
            .clickable(onClick = onClick)
            .testTag("tile_battery"),
        contentPadding = 14.dp
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = stringResource(R.string.metric_battery),
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Icon(
                imageVector = if (battery.isCharging) Icons.Filled.BatteryChargingFull else Icons.Filled.BatteryStd,
                contentDescription = null,
                tint = accent,
                modifier = Modifier.size(18.dp)
            )
        }
        Spacer(modifier = Modifier.height(10.dp))
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            LtrMetricText(
                text = "${battery.levelPercent}%",
                style = TelemetryNumberMedium,
                color = accent
            )
            if (battery.isCharging) {
                Icon(
                    imageVector = Icons.Filled.Bolt,
                    contentDescription = null,
                    tint = EmeraldMint,
                    modifier = Modifier.size(16.dp)
                )
            }
        }
        Spacer(modifier = Modifier.height(6.dp))
        LinearProgressIndicator(
            progress = { battery.levelPercent / 100f },
            modifier = Modifier
                .fillMaxWidth()
                .height(6.dp)
                .clip(RoundedCornerShape(999.dp)),
            color = accent,
            trackColor = ObsidianBorder.copy(alpha = 0.5f)
        )
        Spacer(modifier = Modifier.height(8.dp))
        LtrMetricText(
            text = "${FormatUtils.formatTemperature(battery.temperatureCelsius)}  •  ${FormatUtils.formatVoltage(battery.voltageMv)}",
            style = TelemetryNumberSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
private fun NetworkTelemetryTile(
    uiState: SystemMonitorUiState,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val net = uiState.snapshot.network
    val accent = if (net.isConnected) EmeraldMint else CoralAlert

    TelemetryCard(
        modifier = modifier
            .clip(MaterialTheme.shapes.medium)
            .clickable(onClick = onClick)
            .testTag("tile_network"),
        contentPadding = 14.dp
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = stringResource(R.string.metric_network),
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Icon(
                imageVector = Icons.Filled.NetworkCheck,
                contentDescription = null,
                tint = accent,
                modifier = Modifier.size(18.dp)
            )
        }
        Spacer(modifier = Modifier.height(8.dp))
        Text(
            text = net.connectionTypeLabel,
            style = MaterialTheme.typography.titleMedium,
            color = accent,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Spacer(modifier = Modifier.height(6.dp))
        LtrMetricText(
            text = "↓ ${FormatUtils.formatSpeed(net.downloadBytesPerSec)}",
            style = TelemetryNumberSmall,
            color = EmeraldMint
        )
        Spacer(modifier = Modifier.height(2.dp))
        LtrMetricText(
            text = "↑ ${FormatUtils.formatSpeed(net.uploadBytesPerSec)}",
            style = TelemetryNumberSmall,
            color = AmberEnergy
        )
    }
}

@Composable
private fun StorageTelemetryTile(
    uiState: SystemMonitorUiState,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val storage = uiState.snapshot.storage
    val pct = (storage.usedPercent * 100).toInt()
    val accent = if (pct > 88) CoralAlert else IndigoStorage

    TelemetryCard(
        modifier = modifier
            .clip(MaterialTheme.shapes.medium)
            .clickable(onClick = onClick)
            .testTag("tile_storage"),
        contentPadding = 14.dp
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = stringResource(R.string.metric_storage),
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Icon(
                imageVector = Icons.Filled.Storage,
                contentDescription = null,
                tint = accent,
                modifier = Modifier.size(18.dp)
            )
        }
        Spacer(modifier = Modifier.height(10.dp))
        LtrMetricText(
            text = "$pct%",
            style = TelemetryNumberMedium,
            color = accent
        )
        Spacer(modifier = Modifier.height(6.dp))
        LinearProgressIndicator(
            progress = { storage.usedPercent },
            modifier = Modifier
                .fillMaxWidth()
                .height(6.dp)
                .clip(RoundedCornerShape(999.dp)),
            color = accent,
            trackColor = ObsidianBorder.copy(alpha = 0.5f)
        )
        Spacer(modifier = Modifier.height(8.dp))
        LtrMetricText(
            text = "${FormatUtils.formatBytes(storage.availableBytes)} آزاد",
            style = TelemetryNumberSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
private fun TopConsumerMiniRow(
    rank: Int,
    app: AppResourceUsage,
    icon: ImageBitmap?,
    onClick: () -> Unit
) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clip(MaterialTheme.shapes.small)
            .clickable(onClick = onClick)
            .testTag("top_consumer_row_${app.packageName}"),
        shape = MaterialTheme.shapes.small,
        color = ObsidianSurfaceElevated,
        border = BorderStroke(1.dp, ObsidianBorder.copy(alpha = 0.45f))
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(24.dp)
                    .clip(CircleShape)
                    .background(ElectricCyan.copy(alpha = 0.14f)),
                contentAlignment = Alignment.Center
            ) {
                LtrMetricText(
                    text = "$rank",
                    style = TelemetryNumberSmall,
                    color = ElectricCyan
                )
            }

            if (icon != null) {
                Image(
                    bitmap = icon,
                    contentDescription = app.appName,
                    modifier = Modifier
                        .size(36.dp)
                        .clip(RoundedCornerShape(10.dp))
                )
            } else {
                Box(
                    modifier = Modifier
                        .size(36.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(ObsidianBorder)
                )
            }

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = app.appName,
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    LtrMetricText(
                        text = FormatUtils.formatBytes(app.totalNetworkBytes),
                        style = TelemetryNumberSmall,
                        color = EmeraldMint
                    )
                    LtrMetricText(
                        text = FormatUtils.formatBytes(app.totalStorageBytes),
                        style = TelemetryNumberSmall,
                        color = IndigoStorage
                    )
                }
            }

            LtrMetricText(
                text = "${app.resourceScore.toInt()}",
                style = TelemetryNumberMedium,
                color = if (app.resourceScore >= 65f) CoralAlert else ElectricCyan
            )
        }
    }
}
