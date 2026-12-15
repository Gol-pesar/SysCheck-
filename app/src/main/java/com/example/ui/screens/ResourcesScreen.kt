package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.BatteryChargingFull
import androidx.compose.material.icons.filled.BatteryStd
import androidx.compose.material.icons.filled.DeveloperBoard
import androidx.compose.material.icons.filled.Memory
import androidx.compose.material.icons.filled.NetworkCheck
import androidx.compose.material.icons.filled.Storage
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.ui.components.LiveOscilloscopeChart
import com.example.ui.components.LtrMetricText
import com.example.ui.components.MetricKeyValueRow
import com.example.ui.components.RadialArcGauge
import com.example.ui.components.StatusPillBadge
import com.example.ui.components.TelemetryCard
import com.example.ui.theme.AmberEnergy
import com.example.ui.theme.CoralAlert
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.EmeraldMint
import com.example.ui.theme.IndigoStorage
import com.example.ui.theme.ObsidianBorder
import com.example.ui.theme.ObsidianSurfaceElevated
import com.example.ui.theme.TelemetryNumberMedium
import com.example.ui.theme.TelemetryNumberSmall
import com.example.util.FormatUtils
import com.example.viewmodel.SystemMonitorUiState

@Composable
fun ResourcesScreen(
    uiState: SystemMonitorUiState,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler(onBack = onBack)

    var selectedSection by remember { mutableIntStateOf(0) }
    val snapshot = uiState.snapshot

    val sections = listOf(
        0 to "همه منابع",
        1 to stringResource(R.string.metric_battery),
        2 to "رم و پردازنده",
        3 to stringResource(R.string.metric_network)
    )

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item(key = "resources_header") {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "مانیتورینگ سخت‌افزار و منابع",
                    style = MaterialTheme.typography.headlineMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(sections) { (idx, title) ->
                        FilterChip(
                            selected = selectedSection == idx,
                            onClick = { selectedSection = idx },
                            label = { Text(title, style = MaterialTheme.typography.labelMedium) },
                            modifier = Modifier.testTag("resource_filter_$idx"),
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = ElectricCyan.copy(alpha = 0.2f),
                                selectedLabelColor = ElectricCyan
                            )
                        )
                    }
                }
            }
        }

        // Section 1: Battery & Power Telemetry
        if (selectedSection == 0 || selectedSection == 1) {
            item(key = "battery_deep_card") {
                val battery = snapshot.battery
                val batteryAccent = when {
                    battery.temperatureCelsius >= 41f -> CoralAlert
                    battery.isCharging -> EmeraldMint
                    battery.levelPercent <= 20 -> CoralAlert
                    else -> AmberEnergy
                }

                TelemetryCard(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = if (battery.isCharging) Icons.Filled.BatteryChargingFull else Icons.Filled.BatteryStd,
                                contentDescription = null,
                                tint = batteryAccent
                            )
                            Text(
                                text = stringResource(R.string.metric_battery),
                                style = MaterialTheme.typography.titleLarge,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                        StatusPillBadge(label = battery.statusLabel, color = batteryAccent)
                    }

                    Spacer(modifier = Modifier.height(14.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        RadialArcGauge(
                            progress = battery.levelPercent / 100f,
                            accentColor = batteryAccent,
                            centerValue = "${battery.levelPercent}%",
                            centerSubtitle = battery.pluggedLabel,
                            strokeWidth = 9.dp,
                            modifier = Modifier.size(106.dp)
                        )

                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            MetricKeyValueRow(
                                label = stringResource(R.string.label_temperature),
                                value = FormatUtils.formatTemperature(battery.temperatureCelsius),
                                valueColor = if (battery.temperatureCelsius >= 40f) CoralAlert else AmberEnergy
                            )
                            MetricKeyValueRow(
                                label = stringResource(R.string.label_voltage),
                                value = FormatUtils.formatVoltage(battery.voltageMv)
                            )
                            MetricKeyValueRow(
                                label = stringResource(R.string.label_current),
                                value = FormatUtils.formatCurrentMa(battery.currentNowMa),
                                valueColor = ElectricCyan
                            )
                            MetricKeyValueRow(
                                label = stringResource(R.string.label_capacity_now),
                                value = battery.chargeCounterMah?.let { "$it mAh" } ?: "—"
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(12.dp))
                    HorizontalDivider(color = ObsidianBorder.copy(alpha = 0.5f))
                    Spacer(modifier = Modifier.height(10.dp))

                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        MetricKeyValueRow(
                            label = stringResource(R.string.label_health),
                            value = battery.healthLabel,
                            valueColor = EmeraldMint,
                            isNumericLtr = false
                        )
                        MetricKeyValueRow(
                            label = stringResource(R.string.label_thermal),
                            value = battery.thermalStatusLabel,
                            valueColor = if (battery.thermalSeverity >= 2) CoralAlert else EmeraldMint,
                            isNumericLtr = false
                        )
                        MetricKeyValueRow(
                            label = stringResource(R.string.label_technology),
                            value = battery.technology
                        )
                        MetricKeyValueRow(
                            label = stringResource(R.string.label_power_save),
                            value = if (battery.isPowerSaveMode) "فعال" else "غیرفعال",
                            valueColor = if (battery.isPowerSaveMode) AmberEnergy else MaterialTheme.colorScheme.onSurfaceVariant,
                            isNumericLtr = false
                        )
                    }
                }
            }
        }

        // Section 2: RAM, Storage & CPU
        if (selectedSection == 0 || selectedSection == 2) {
            item(key = "ram_storage_card") {
                val ram = snapshot.ram
                val storage = snapshot.storage

                TelemetryCard(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Memory,
                            contentDescription = null,
                            tint = ElectricCyan
                        )
                        Text(
                            text = stringResource(R.string.metric_ram),
                            style = MaterialTheme.typography.titleLarge
                        )
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        RadialArcGauge(
                            progress = ram.usedPercent,
                            accentColor = if (ram.usedPercent > 0.85f) CoralAlert else ElectricCyan,
                            centerValue = "${(ram.usedPercent * 100).toInt()}%",
                            centerSubtitle = "مصرف رم",
                            strokeWidth = 8.dp,
                            modifier = Modifier.size(96.dp)
                        )
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            MetricKeyValueRow(
                                label = stringResource(R.string.label_total),
                                value = FormatUtils.formatBytes(ram.totalBytes)
                            )
                            MetricKeyValueRow(
                                label = stringResource(R.string.label_used),
                                value = FormatUtils.formatBytes(ram.usedBytes),
                                valueColor = ElectricCyan
                            )
                            MetricKeyValueRow(
                                label = stringResource(R.string.label_free),
                                value = FormatUtils.formatBytes(ram.availableBytes),
                                valueColor = EmeraldMint
                            )
                            ram.cachedBytes?.let { cached ->
                                MetricKeyValueRow(
                                    label = "حافظه کش کرنل",
                                    value = FormatUtils.formatBytes(cached)
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(14.dp))
                    HorizontalDivider(color = ObsidianBorder.copy(alpha = 0.5f))
                    Spacer(modifier = Modifier.height(14.dp))

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Storage,
                            contentDescription = null,
                            tint = IndigoStorage
                        )
                        Text(
                            text = stringResource(R.string.metric_storage),
                            style = MaterialTheme.typography.titleMedium
                        )
                    }

                    Spacer(modifier = Modifier.height(8.dp))
                    LinearProgressIndicator(
                        progress = { storage.usedPercent },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(8.dp)
                            .clip(RoundedCornerShape(999.dp)),
                        color = IndigoStorage,
                        trackColor = ObsidianBorder.copy(alpha = 0.45f)
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    MetricKeyValueRow(
                        label = stringResource(R.string.label_used),
                        value = "${FormatUtils.formatBytes(storage.usedBytes)} / ${FormatUtils.formatBytes(storage.totalBytes)}",
                        valueColor = IndigoStorage
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    MetricKeyValueRow(
                        label = stringResource(R.string.label_free),
                        value = FormatUtils.formatBytes(storage.availableBytes),
                        valueColor = EmeraldMint
                    )
                }
            }

            item(key = "cpu_card") {
                val cpu = snapshot.cpu
                TelemetryCard(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.DeveloperBoard,
                                contentDescription = null,
                                tint = ElectricCyan
                            )
                            Text(
                                text = stringResource(R.string.metric_cpu),
                                style = MaterialTheme.typography.titleLarge
                            )
                        }
                        StatusPillBadge(label = "${cpu.coreCount} هسته", color = ElectricCyan)
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    MetricKeyValueRow(
                        label = "تراشه (SoC)",
                        value = cpu.socModel.ifBlank { cpu.hardwareName }
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    MetricKeyValueRow(
                        label = stringResource(R.string.label_architecture),
                        value = cpu.primaryAbi
                    )

                    val readableCores = cpu.cores.filter { it.currentFreqKhz != null }
                    if (readableCores.isNotEmpty()) {
                        Spacer(modifier = Modifier.height(12.dp))
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            readableCores.chunked(2).forEach { pair ->
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    pair.forEach { core ->
                                        Surface(
                                            modifier = Modifier.weight(1f),
                                            shape = MaterialTheme.shapes.small,
                                            color = ObsidianSurfaceElevated,
                                            border = BorderStroke(1.dp, ObsidianBorder.copy(alpha = 0.5f))
                                        ) {
                                            Column(
                                                modifier = Modifier.padding(10.dp),
                                                verticalArrangement = Arrangement.spacedBy(5.dp)
                                            ) {
                                                Row(
                                                    modifier = Modifier.fillMaxWidth(),
                                                    horizontalArrangement = Arrangement.SpaceBetween
                                                ) {
                                                    LtrMetricText(
                                                        text = "CPU ${core.coreIndex}",
                                                        style = TelemetryNumberSmall,
                                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                                    )
                                                    LtrMetricText(
                                                        text = FormatUtils.formatFrequencyMhz(core.currentFreqKhz),
                                                        style = TelemetryNumberSmall,
                                                        color = ElectricCyan
                                                    )
                                                }
                                                LinearProgressIndicator(
                                                    progress = { core.utilizationRatio },
                                                    modifier = Modifier
                                                        .fillMaxWidth()
                                                        .height(4.dp)
                                                        .clip(RoundedCornerShape(999.dp)),
                                                    color = ElectricCyan,
                                                    trackColor = ObsidianBorder.copy(alpha = 0.4f)
                                                )
                                            }
                                        }
                                    }
                                    if (pair.size == 1) {
                                        Spacer(modifier = Modifier.weight(1f))
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // Section 3: Network & Internet Deep Telemetry
        if (selectedSection == 0 || selectedSection == 3) {
            item(key = "network_deep_card") {
                val net = snapshot.network
                TelemetryCard(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.NetworkCheck,
                                contentDescription = null,
                                tint = if (net.isConnected) EmeraldMint else CoralAlert
                            )
                            Text(
                                text = stringResource(R.string.metric_network),
                                style = MaterialTheme.typography.titleLarge
                            )
                        }
                        StatusPillBadge(
                            label = net.connectionTypeLabel,
                            color = if (net.isConnected) EmeraldMint else CoralAlert,
                            pulsing = net.isConnected
                        )
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        SpeedReadoutBox(
                            title = stringResource(R.string.label_download),
                            speed = FormatUtils.formatSpeed(net.downloadBytesPerSec),
                            accent = EmeraldMint,
                            modifier = Modifier.weight(1f)
                        )
                        SpeedReadoutBox(
                            title = stringResource(R.string.label_upload),
                            speed = FormatUtils.formatSpeed(net.uploadBytesPerSec),
                            accent = AmberEnergy,
                            modifier = Modifier.weight(1f)
                        )
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    LiveOscilloscopeChart(
                        primarySeries = uiState.history.map { it.downloadKbps },
                        primaryColor = EmeraldMint,
                        secondarySeries = uiState.history.map { it.uploadKbps },
                        secondaryColor = AmberEnergy,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(124.dp)
                    )

                    Spacer(modifier = Modifier.height(12.dp))
                    HorizontalDivider(color = ObsidianBorder.copy(alpha = 0.5f))
                    Spacer(modifier = Modifier.height(10.dp))

                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        if (net.linkDownstreamKbps > 0) {
                            MetricKeyValueRow(
                                label = stringResource(R.string.label_link_speed),
                                value = "↓ ${net.linkDownstreamKbps / 1000} / ↑ ${net.linkUpstreamKbps / 1000} Mbps",
                                valueColor = ElectricCyan
                            )
                        }
                        MetricKeyValueRow(
                            label = stringResource(R.string.label_metered),
                            value = if (net.isMetered) "حجمی (محدود)" else "نامحدود",
                            isNumericLtr = false
                        )
                        MetricKeyValueRow(
                            label = "${stringResource(R.string.label_wifi_total)} (از شروع دستگاه)",
                            value = FormatUtils.formatBytes(net.wifiRxBytesSinceBoot + net.wifiTxBytesSinceBoot),
                            valueColor = EmeraldMint
                        )
                        MetricKeyValueRow(
                            label = "${stringResource(R.string.label_mobile_total)} (از شروع دستگاه)",
                            value = FormatUtils.formatBytes(net.mobileRxBytesSinceBoot + net.mobileTxBytesSinceBoot),
                            valueColor = AmberEnergy
                        )
                    }
                }
            }
        }

        item { Spacer(modifier = Modifier.height(8.dp)) }
    }
}

@Composable
private fun SpeedReadoutBox(
    title: String,
    speed: String,
    accent: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = MaterialTheme.shapes.small,
        color = ObsidianSurfaceElevated,
        border = BorderStroke(1.dp, accent.copy(alpha = 0.35f))
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            LtrMetricText(
                text = speed,
                style = TelemetryNumberMedium,
                color = accent
            )
        }
    }
}
