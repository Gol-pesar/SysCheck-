package com.example.ui

import androidx.compose.animation.Crossfade
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Apps
import androidx.compose.material.icons.filled.Dashboard
import androidx.compose.material.icons.filled.Memory
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.outlined.Apps
import androidx.compose.material.icons.outlined.Dashboard
import androidx.compose.material.icons.outlined.Memory
import androidx.compose.material.icons.outlined.Shield
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.R
import com.example.data.system.BatteryBypassController
import com.example.service.ResourceMonitorService
import com.example.ui.components.StatusPillBadge
import com.example.ui.screens.AppsAnalyzerScreen
import com.example.ui.screens.GuardianControlScreen
import com.example.ui.screens.OverviewScreen
import com.example.ui.screens.ResourcesScreen
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.EmeraldMint
import com.example.ui.theme.ObsidianCanvas
import com.example.ui.theme.ObsidianSurface
import com.example.viewmodel.SystemMonitorViewModel
import kotlinx.coroutines.delay

enum class MonitorTab(
    val route: String,
    val labelRes: Int,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector
) {
    OVERVIEW("overview", R.string.nav_overview, Icons.Filled.Dashboard, Icons.Outlined.Dashboard),
    APPS("apps", R.string.nav_apps, Icons.Filled.Apps, Icons.Outlined.Apps),
    RESOURCES("resources", R.string.nav_resources, Icons.Filled.Memory, Icons.Outlined.Memory),
    GUARDIAN("guardian", R.string.nav_guardian, Icons.Filled.Shield, Icons.Outlined.Shield)
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NabzeSystemApp(
    viewModel: SystemMonitorViewModel = viewModel()
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current

    var currentTab by rememberSaveable { mutableStateOf(MonitorTab.OVERVIEW) }
    var autoBypassRequestedThisSession by rememberSaveable { mutableStateOf(false) }

    // Refresh battery optimization & usage access status immediately on returning from Settings
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) {
        viewModel.refreshPermissions()
    }

    // Automatically request Android's native battery optimization bypass once on launch if enabled
    LaunchedEffect(uiState.settingsLoaded, uiState.settings.autoPromptBypass, uiState.permissions.isBatteryOptimizationIgnored) {
        if (
            uiState.settingsLoaded &&
            uiState.settings.autoPromptBypass &&
            !uiState.permissions.isBatteryOptimizationIgnored &&
            !autoBypassRequestedThisSession
        ) {
            autoBypassRequestedThisSession = true
            delay(650L)
            BatteryBypassController.requestIgnoreBatteryOptimizations(context)
        }
    }

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianCanvas)
    ) {
        val useNavRail = maxWidth >= 600.dp

        Scaffold(
            modifier = Modifier.fillMaxSize(),
            containerColor = ObsidianCanvas,
            contentWindowInsets = WindowInsets.safeDrawing,
            topBar = {
                CenterAlignedTopAppBar(
                    title = {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Text(
                                text = stringResource(R.string.app_name),
                                style = MaterialTheme.typography.titleLarge,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            if (uiState.permissions.isMonitorServiceRunning) {
                                StatusPillBadge(
                                    label = "سرویس فعال",
                                    color = EmeraldMint,
                                    pulsing = true
                                )
                            }
                        }
                    },
                    colors = TopAppBarDefaults.centerAlignedTopAppBarColors(
                        containerColor = ObsidianCanvas,
                        titleContentColor = MaterialTheme.colorScheme.onSurface
                    )
                )
            },
            bottomBar = {
                if (!useNavRail) {
                    NavigationBar(
                        containerColor = ObsidianSurface,
                        tonalElevation = 4.dp
                    ) {
                        MonitorTab.entries.forEach { tab ->
                            val selected = currentTab == tab
                            NavigationBarItem(
                                selected = selected,
                                onClick = { currentTab = tab },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                        contentDescription = stringResource(tab.labelRes),
                                        modifier = Modifier.size(22.dp)
                                    )
                                },
                                label = {
                                    Text(
                                        text = stringResource(tab.labelRes),
                                        style = MaterialTheme.typography.labelMedium
                                    )
                                },
                                modifier = Modifier.testTag("nav_tab_${tab.route}"),
                                colors = NavigationBarItemDefaults.colors(
                                    selectedIconColor = ElectricCyan,
                                    selectedTextColor = ElectricCyan,
                                    indicatorColor = ElectricCyan.copy(alpha = 0.16f),
                                    unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                    unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            )
                        }
                    }
                }
            }
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                if (useNavRail) {
                    NavigationRail(
                        containerColor = ObsidianSurface,
                        modifier = Modifier.fillMaxHeight()
                    ) {
                        MonitorTab.entries.forEach { tab ->
                            val selected = currentTab == tab
                            NavigationRailItem(
                                selected = selected,
                                onClick = { currentTab = tab },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                        contentDescription = stringResource(tab.labelRes)
                                    )
                                },
                                label = {
                                    Text(
                                        text = stringResource(tab.labelRes),
                                        style = MaterialTheme.typography.labelMedium
                                    )
                                },
                                modifier = Modifier.testTag("nav_rail_${tab.route}"),
                                colors = NavigationRailItemDefaults.colors(
                                    selectedIconColor = ElectricCyan,
                                    selectedTextColor = ElectricCyan,
                                    indicatorColor = ElectricCyan.copy(alpha = 0.16f),
                                    unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                    unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            )
                        }
                    }
                }

                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.TopCenter
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .widthIn(max = 900.dp)
                    ) {
                        Crossfade(
                            targetState = currentTab,
                            label = "monitor_tab_crossfade"
                        ) { tab ->
                            when (tab) {
                                MonitorTab.OVERVIEW -> OverviewScreen(
                                    uiState = uiState,
                                    onRequestBatteryBypass = {
                                        BatteryBypassController.requestIgnoreBatteryOptimizations(context)
                                    },
                                    onNavigateToApps = { currentTab = MonitorTab.APPS },
                                    onNavigateToResources = { currentTab = MonitorTab.RESOURCES },
                                    onNavigateToGuardian = { currentTab = MonitorTab.GUARDIAN },
                                    onSelectApp = { app ->
                                        viewModel.selectApp(app)
                                        currentTab = MonitorTab.APPS
                                    },
                                    getAppIcon = viewModel::getAppIcon
                                )

                                MonitorTab.APPS -> AppsAnalyzerScreen(
                                    uiState = uiState,
                                    onBack = { currentTab = MonitorTab.OVERVIEW },
                                    onRequestUsageAccess = {
                                        BatteryBypassController.openUsageAccessSettings(context)
                                    },
                                    onSelectTimeWindow = viewModel::setTimeWindow,
                                    onSelectSortOption = viewModel::setSortOption,
                                    onSearchQueryChange = viewModel::setSearchQuery,
                                    onRefresh = viewModel::refreshAppAnalysis,
                                    onSelectApp = viewModel::selectApp,
                                    onOpenAppSettings = { pkg ->
                                        BatteryBypassController.openAppSystemDetails(context, pkg)
                                    },
                                    getAppIcon = viewModel::getAppIcon
                                )

                                MonitorTab.RESOURCES -> ResourcesScreen(
                                    uiState = uiState,
                                    onBack = { currentTab = MonitorTab.OVERVIEW }
                                )

                                MonitorTab.GUARDIAN -> GuardianControlScreen(
                                    uiState = uiState,
                                    onBack = { currentTab = MonitorTab.OVERVIEW },
                                    onRequestBatteryBypass = {
                                        BatteryBypassController.requestIgnoreBatteryOptimizations(context)
                                    },
                                    onOpenBatteryOptimizationList = {
                                        BatteryBypassController.openBatteryOptimizationList(context)
                                    },
                                    onRequestUsageAccess = {
                                        BatteryBypassController.openUsageAccessSettings(context)
                                    },
                                    onToggleMonitorService = { start ->
                                        if (start) ResourceMonitorService.start(context)
                                        else ResourceMonitorService.stop(context)
                                    },
                                    onSelectSamplingRate = viewModel::setSamplingRate,
                                    onToggleAutoPromptBypass = viewModel::setAutoPromptBypass
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
