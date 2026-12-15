package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Apps
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.LockOpen
import androidx.compose.material.icons.filled.OpenInNew
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.model.AppResourceUsage
import com.example.data.model.AppSortOption
import com.example.data.model.TimeWindow
import com.example.ui.components.LtrMetricText
import com.example.ui.components.MetricKeyValueRow
import com.example.ui.components.SegmentedBreakdownBar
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
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AppsAnalyzerScreen(
    uiState: SystemMonitorUiState,
    onBack: () -> Unit,
    onRequestUsageAccess: () -> Unit,
    onSelectTimeWindow: (TimeWindow) -> Unit,
    onSelectSortOption: (AppSortOption) -> Unit,
    onSearchQueryChange: (String) -> Unit,
    onRefresh: () -> Unit,
    onSelectApp: (AppResourceUsage?) -> Unit,
    onOpenAppSettings: (String) -> Unit,
    getAppIcon: (String) -> ImageBitmap?,
    modifier: Modifier = Modifier
) {
    BackHandler(onBack = onBack)

    val selectedApp = uiState.selectedApp
    if (selectedApp != null) {
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ModalBottomSheet(
            onDismissRequest = { onSelectApp(null) },
            sheetState = sheetState,
            containerColor = ObsidianSurface,
            contentColor = MaterialTheme.colorScheme.onSurface
        ) {
            AppResourceDetailSheetContent(
                app = selectedApp,
                icon = remember(selectedApp.packageName) { getAppIcon(selectedApp.packageName) },
                onOpenAppSettings = { onOpenAppSettings(selectedApp.packageName) }
            )
        }
    }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Header + Refresh
        item(key = "apps_header") {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = stringResource(R.string.apps_header_title),
                        style = MaterialTheme.typography.headlineMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "${uiState.filteredApps.size} نرم‌افزار آنالیز شده",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                IconButton(
                    onClick = onRefresh,
                    modifier = Modifier.testTag("apps_refresh_button")
                ) {
                    Icon(
                        imageVector = Icons.Filled.Refresh,
                        contentDescription = stringResource(R.string.cd_refresh),
                        tint = ElectricCyan
                    )
                }
            }
        }

        // Usage Access Banner if not granted
        if (!uiState.permissions.hasUsageStatsPermission) {
            item(key = "usage_permission_banner") {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = MaterialTheme.shapes.medium,
                    color = AmberEnergy.copy(alpha = 0.10f),
                    border = BorderStroke(1.dp, AmberEnergy.copy(alpha = 0.4f))
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.LockOpen,
                                contentDescription = null,
                                tint = AmberEnergy
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = stringResource(R.string.usage_access_inactive_title),
                                    style = MaterialTheme.typography.titleSmall,
                                    color = AmberEnergy
                                )
                                Text(
                                    text = stringResource(R.string.usage_access_inactive_desc),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                        Button(
                            onClick = onRequestUsageAccess,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("apps_usage_permission_button"),
                            shape = MaterialTheme.shapes.small,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = AmberEnergy,
                                contentColor = ObsidianCanvas
                            )
                        ) {
                            Text(
                                text = stringResource(R.string.usage_access_button),
                                style = MaterialTheme.typography.labelLarge
                            )
                        }
                    }
                }
            }
        }

        // Time Window Selector + Search Bar
        item(key = "apps_controls") {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    val windows = listOf(
                        TimeWindow.LAST_24H to stringResource(R.string.range_24h),
                        TimeWindow.LAST_7D to stringResource(R.string.range_7d),
                        TimeWindow.LAST_30D to stringResource(R.string.range_30d)
                    )
                    windows.forEach { (window, label) ->
                        val selected = uiState.selectedTimeWindow == window
                        Surface(
                            modifier = Modifier
                                .weight(1f)
                                .height(42.dp)
                                .clip(MaterialTheme.shapes.small)
                                .clickable { onSelectTimeWindow(window) }
                                .testTag("time_window_${window.name}"),
                            shape = MaterialTheme.shapes.small,
                            color = if (selected) ElectricCyan.copy(alpha = 0.18f) else ObsidianSurface,
                            border = BorderStroke(
                                1.dp,
                                if (selected) ElectricCyan else ObsidianBorder.copy(alpha = 0.6f)
                            )
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Text(
                                    text = label,
                                    style = MaterialTheme.typography.labelLarge,
                                    color = if (selected) ElectricCyan else MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }

                OutlinedTextField(
                    value = uiState.searchQuery,
                    onValueChange = onSearchQueryChange,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("apps_search_input"),
                    placeholder = {
                        Text(
                            text = stringResource(R.string.apps_search_hint),
                            style = MaterialTheme.typography.bodyMedium
                        )
                    },
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Filled.Search,
                            contentDescription = stringResource(R.string.cd_search),
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    },
                    trailingIcon = {
                        if (uiState.searchQuery.isNotEmpty()) {
                            IconButton(onClick = { onSearchQueryChange("") }) {
                                Icon(
                                    imageVector = Icons.Filled.Close,
                                    contentDescription = stringResource(R.string.cd_clear_search)
                                )
                            }
                        }
                    },
                    singleLine = true,
                    shape = MaterialTheme.shapes.small,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = ElectricCyan,
                        unfocusedBorderColor = ObsidianBorder,
                        focusedContainerColor = ObsidianSurface,
                        unfocusedContainerColor = ObsidianSurface
                    )
                )

                val sortOptions = listOf(
                    AppSortOption.IMPACT to stringResource(R.string.sort_impact),
                    AppSortOption.NETWORK to stringResource(R.string.sort_network),
                    AppSortOption.STORAGE to stringResource(R.string.sort_storage),
                    AppSortOption.SCREEN_TIME to stringResource(R.string.sort_screen),
                    AppSortOption.BATTERY to stringResource(R.string.sort_battery)
                )

                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(sortOptions) { (option, label) ->
                        FilterChip(
                            selected = uiState.selectedSortOption == option,
                            onClick = { onSelectSortOption(option) },
                            label = {
                                Text(
                                    text = label,
                                    style = MaterialTheme.typography.labelMedium
                                )
                            },
                            modifier = Modifier.testTag("sort_chip_${option.name}"),
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = ElectricCyan.copy(alpha = 0.2f),
                                selectedLabelColor = ElectricCyan
                            )
                        )
                    }
                }
            }
        }

        // Aggregate Summary Strip
        item(key = "apps_summary_strip") {
            val totalNet = uiState.filteredApps.sumOf { it.totalNetworkBytes }
            val totalStorage = uiState.filteredApps.sumOf { it.totalStorageBytes }
            val totalScreenMs = uiState.filteredApps.sumOf { it.foregroundTimeMs }

            TelemetryCard(contentPadding = 12.dp) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceEvenly
                ) {
                    SummaryMiniStat(
                        label = stringResource(R.string.sort_network),
                        value = FormatUtils.formatBytes(totalNet),
                        color = EmeraldMint,
                        isLtr = true
                    )
                    SummaryMiniStat(
                        label = stringResource(R.string.sort_storage),
                        value = FormatUtils.formatBytes(totalStorage),
                        color = IndigoStorage,
                        isLtr = true
                    )
                    SummaryMiniStat(
                        label = stringResource(R.string.sort_screen),
                        value = FormatUtils.formatDurationPersian(totalScreenMs),
                        color = ElectricCyan,
                        isLtr = false
                    )
                }
            }
        }

        // App list content
        if (uiState.isAnalyzingApps && uiState.filteredApps.isEmpty()) {
            item(key = "apps_loading") {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 48.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    CircularProgressIndicator(color = ElectricCyan)
                    Text(
                        text = stringResource(R.string.apps_loading),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        } else if (uiState.filteredApps.isEmpty()) {
            item(key = "apps_empty") {
                TelemetryCard(modifier = Modifier.fillMaxWidth()) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Apps,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(40.dp)
                        )
                        Text(
                            text = stringResource(R.string.apps_empty_title),
                            style = MaterialTheme.typography.titleMedium
                        )
                        Text(
                            text = stringResource(R.string.apps_empty_desc),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        } else {
            itemsIndexed(
                items = uiState.filteredApps,
                key = { _, app -> app.packageName }
            ) { index, app ->
                AppResourceListItem(
                    rank = index + 1,
                    app = app,
                    icon = remember(app.packageName) { getAppIcon(app.packageName) },
                    onClick = { onSelectApp(app) }
                )
            }
        }

        item { Spacer(modifier = Modifier.height(8.dp)) }
    }
}

@Composable
private fun SummaryMiniStat(
    label: String,
    value: String,
    color: Color,
    isLtr: Boolean
) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(modifier = Modifier.height(3.dp))
        if (isLtr) {
            LtrMetricText(
                text = value,
                style = TelemetryNumberSmall,
                color = color
            )
        } else {
            Text(
                text = value,
                style = MaterialTheme.typography.labelLarge,
                color = color,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun AppResourceListItem(
    rank: Int,
    app: AppResourceUsage,
    icon: ImageBitmap?,
    onClick: () -> Unit
) {
    val scoreColor = when {
        app.resourceScore >= 70f -> CoralAlert
        app.resourceScore >= 35f -> AmberEnergy
        else -> ElectricCyan
    }

    TelemetryCard(
        modifier = Modifier
            .fillMaxWidth()
            .clip(MaterialTheme.shapes.medium)
            .clickable(onClick = onClick)
            .testTag("app_item_${app.packageName}"),
        contentPadding = 14.dp
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            if (icon != null) {
                Image(
                    bitmap = icon,
                    contentDescription = app.appName,
                    modifier = Modifier
                        .size(44.dp)
                        .clip(RoundedCornerShape(12.dp))
                )
            } else {
                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(ObsidianSurfaceElevated),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Filled.Apps,
                        contentDescription = null,
                        tint = ElectricCyan
                    )
                }
            }

            Column(modifier = Modifier.weight(1f)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = app.appName,
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false)
                    )
                    LtrMetricText(
                        text = "#$rank",
                        style = TelemetryNumberSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Text(
                    text = app.packageName,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Column(horizontalAlignment = Alignment.End) {
                LtrMetricText(
                    text = "${app.resourceScore.toInt()}",
                    style = TelemetryNumberMedium,
                    color = scoreColor
                )
                Text(
                    text = "امتیاز",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        LinearProgressIndicator(
            progress = { (app.resourceScore / 100f).coerceIn(0.02f, 1f) },
            modifier = Modifier
                .fillMaxWidth()
                .height(5.dp)
                .clip(RoundedCornerShape(999.dp)),
            color = scoreColor,
            trackColor = ObsidianBorder.copy(alpha = 0.45f)
        )

        Spacer(modifier = Modifier.height(10.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            AppMetricChip(
                label = "اینترنت",
                value = FormatUtils.formatBytes(app.totalNetworkBytes),
                color = EmeraldMint,
                isLtr = true
            )
            AppMetricChip(
                label = "حافظه",
                value = FormatUtils.formatBytes(app.totalStorageBytes),
                color = IndigoStorage,
                isLtr = true
            )
            AppMetricChip(
                label = "انرژی",
                value = String.format(Locale.US, "%.1f%%", app.estimatedBatteryImpactPercent),
                color = AmberEnergy,
                isLtr = true
            )
        }
    }
}

@Composable
private fun AppMetricChip(
    label: String,
    value: String,
    color: Color,
    isLtr: Boolean
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(5.dp)
    ) {
        Box(
            modifier = Modifier
                .size(6.dp)
                .clip(CircleShape)
                .background(color)
        )
        Text(
            text = "$label:",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        if (isLtr) {
            LtrMetricText(
                text = value,
                style = TelemetryNumberSmall,
                color = MaterialTheme.colorScheme.onSurface
            )
        } else {
            Text(
                text = value,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurface
            )
        }
    }
}

@Composable
private fun AppResourceDetailSheetContent(
    app: AppResourceUsage,
    icon: ImageBitmap?,
    onOpenAppSettings: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp)
            .padding(bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Header
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            if (icon != null) {
                Image(
                    bitmap = icon,
                    contentDescription = app.appName,
                    modifier = Modifier
                        .size(54.dp)
                        .clip(RoundedCornerShape(14.dp))
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = app.appName,
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = app.packageName,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.height(4.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    StatusPillBadge(label = "v${app.versionName}", color = ElectricCyan)
                    StatusPillBadge(label = "UID ${app.uid}", color = IndigoStorage)
                }
            }
        }

        HorizontalDivider(color = ObsidianBorder.copy(alpha = 0.5f))

        // Storage breakdown
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(
                text = stringResource(R.string.detail_storage_breakdown),
                style = MaterialTheme.typography.titleSmall,
                color = IndigoStorage
            )
            SegmentedBreakdownBar(
                segments = listOf(
                    app.appBytes.toFloat() to IndigoStorage,
                    app.dataBytes.toFloat() to ElectricCyan,
                    app.cacheBytes.toFloat() to AmberEnergy
                )
            )
            MetricKeyValueRow(
                label = stringResource(R.string.detail_app_binary),
                value = FormatUtils.formatBytes(app.appBytes),
                valueColor = IndigoStorage
            )
            MetricKeyValueRow(
                label = stringResource(R.string.detail_app_data),
                value = FormatUtils.formatBytes(app.dataBytes),
                valueColor = ElectricCyan
            )
            MetricKeyValueRow(
                label = stringResource(R.string.detail_app_cache),
                value = FormatUtils.formatBytes(app.cacheBytes),
                valueColor = AmberEnergy
            )
        }

        HorizontalDivider(color = ObsidianBorder.copy(alpha = 0.5f))

        // Network breakdown
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(
                text = stringResource(R.string.detail_network_breakdown),
                style = MaterialTheme.typography.titleSmall,
                color = EmeraldMint
            )
            SegmentedBreakdownBar(
                segments = listOf(
                    (app.wifiRxBytes + app.wifiTxBytes).toFloat() to EmeraldMint,
                    (app.mobileRxBytes + app.mobileTxBytes).toFloat() to CoralAlert
                )
            )
            MetricKeyValueRow(
                label = stringResource(R.string.label_download),
                value = FormatUtils.formatBytes(app.totalRxBytes),
                valueColor = EmeraldMint
            )
            MetricKeyValueRow(
                label = stringResource(R.string.label_upload),
                value = FormatUtils.formatBytes(app.totalTxBytes),
                valueColor = AmberEnergy
            )
            MetricKeyValueRow(
                label = stringResource(R.string.label_wifi_total),
                value = FormatUtils.formatBytes(app.wifiRxBytes + app.wifiTxBytes)
            )
            MetricKeyValueRow(
                label = stringResource(R.string.label_mobile_total),
                value = FormatUtils.formatBytes(app.mobileRxBytes + app.mobileTxBytes)
            )
        }

        HorizontalDivider(color = ObsidianBorder.copy(alpha = 0.5f))

        // Activity & Energy
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(
                text = stringResource(R.string.detail_usage_section),
                style = MaterialTheme.typography.titleSmall,
                color = AmberEnergy
            )
            MetricKeyValueRow(
                label = stringResource(R.string.detail_screen_time),
                value = FormatUtils.formatDurationPersian(app.foregroundTimeMs),
                isNumericLtr = false
            )
            MetricKeyValueRow(
                label = stringResource(R.string.detail_last_used),
                value = FormatUtils.formatLastUsedPersian(app.lastTimeUsedMs),
                isNumericLtr = false
            )
            MetricKeyValueRow(
                label = stringResource(R.string.detail_battery_impact),
                value = String.format(Locale.US, "%.1f%%", app.estimatedBatteryImpactPercent),
                valueColor = AmberEnergy
            )
            Text(
                text = stringResource(R.string.detail_impact_note),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        Button(
            onClick = onOpenAppSettings,
            modifier = Modifier
                .fillMaxWidth()
                .height(48.dp)
                .testTag("detail_open_settings_button"),
            shape = MaterialTheme.shapes.small,
            colors = ButtonDefaults.buttonColors(
                containerColor = ElectricCyan,
                contentColor = ObsidianCanvas
            )
        ) {
            Icon(
                imageVector = Icons.Filled.OpenInNew,
                contentDescription = null,
                modifier = Modifier.size(18.dp)
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = stringResource(R.string.detail_open_settings),
                style = MaterialTheme.typography.labelLarge
            )
        }
    }
}
