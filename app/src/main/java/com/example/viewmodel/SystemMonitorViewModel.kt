package com.example.viewmodel

import android.app.Application
import androidx.compose.ui.graphics.ImageBitmap
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.model.AppResourceUsage
import com.example.data.model.AppSortOption
import com.example.data.model.PermissionStatus
import com.example.data.model.SamplingRate
import com.example.data.model.SystemSnapshot
import com.example.data.model.TelemetrySamplePoint
import com.example.data.model.TimeWindow
import com.example.data.preferences.MonitorPreferencesRepository
import com.example.data.preferences.MonitorSettings
import com.example.data.system.BatteryBypassController
import com.example.data.telemetry.AppResourceAnalyzer
import com.example.data.telemetry.SystemTelemetryCollector
import com.example.service.ResourceMonitorService
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

data class SystemMonitorUiState(
    val snapshot: SystemSnapshot = SystemSnapshot(),
    val history: List<TelemetrySamplePoint> = emptyList(),
    val allApps: List<AppResourceUsage> = emptyList(),
    val filteredApps: List<AppResourceUsage> = emptyList(),
    val isAnalyzingApps: Boolean = true,
    val selectedTimeWindow: TimeWindow = TimeWindow.LAST_24H,
    val selectedSortOption: AppSortOption = AppSortOption.IMPACT,
    val searchQuery: String = "",
    val selectedApp: AppResourceUsage? = null,
    val permissions: PermissionStatus = PermissionStatus(),
    val settings: MonitorSettings = MonitorSettings(),
    val settingsLoaded: Boolean = false
)

class SystemMonitorViewModel(application: Application) : AndroidViewModel(application) {

    private val appContext = application.applicationContext
    private val telemetryCollector = SystemTelemetryCollector(appContext)
    private val appAnalyzer = AppResourceAnalyzer(appContext)
    private val preferencesRepository = MonitorPreferencesRepository(appContext)

    private val _uiState = MutableStateFlow(SystemMonitorUiState())
    val uiState: StateFlow<SystemMonitorUiState> = _uiState.asStateFlow()

    private var lastUsagePermissionState: Boolean? = null

    init {
        observePreferences()
        observeServiceStatus()
        refreshPermissions()
        refreshAppAnalysis()
    }

    private fun observePreferences() {
        viewModelScope.launch {
            preferencesRepository.settingsFlow.collectLatest { settings ->
                _uiState.update { it.copy(settings = settings, settingsLoaded = true) }
                runTelemetryLoop(settings.samplingRate.intervalMs)
            }
        }
    }

    private suspend fun runTelemetryLoop(intervalMs: Long) {
        while (viewModelScope.isActive) {
            val snapshot = withContext(Dispatchers.Default) {
                telemetryCollector.collectSnapshot()
            }
            val sample = TelemetrySamplePoint(
                timestampMs = snapshot.timestampMs,
                ramPercent = snapshot.ram.usedPercent * 100f,
                downloadKbps = snapshot.network.downloadBytesPerSec / 1024f,
                uploadKbps = snapshot.network.uploadBytesPerSec / 1024f,
                batteryTempC = snapshot.battery.temperatureCelsius
            )
            _uiState.update { current ->
                val updatedHistory = (current.history + sample).takeLast(MAX_HISTORY_POINTS)
                current.copy(
                    snapshot = snapshot,
                    history = updatedHistory
                )
            }
            delay(intervalMs)
        }
    }

    private fun observeServiceStatus() {
        viewModelScope.launch {
            ResourceMonitorService.isRunning.collect { running ->
                _uiState.update {
                    it.copy(permissions = it.permissions.copy(isMonitorServiceRunning = running))
                }
            }
        }
    }

    fun refreshPermissions() {
        val ignored = BatteryBypassController.isIgnoringBatteryOptimizations(appContext)
        val usageGranted = appAnalyzer.hasUsageStatsPermission()
        val running = ResourceMonitorService.isRunning.value

        _uiState.update {
            it.copy(
                permissions = PermissionStatus(
                    isBatteryOptimizationIgnored = ignored,
                    hasUsageStatsPermission = usageGranted,
                    isMonitorServiceRunning = running
                )
            )
        }

        if (lastUsagePermissionState != null && lastUsagePermissionState != usageGranted) {
            refreshAppAnalysis()
        }
        lastUsagePermissionState = usageGranted
    }

    fun refreshAppAnalysis() {
        val window = _uiState.value.selectedTimeWindow
        viewModelScope.launch {
            _uiState.update { it.copy(isAnalyzingApps = true) }
            val analyzed = appAnalyzer.analyzeInstalledApps(window)
            _uiState.update { state ->
                state.copy(
                    allApps = analyzed,
                    filteredApps = applyFilterAndSort(analyzed, state.searchQuery, state.selectedSortOption),
                    isAnalyzingApps = false
                )
            }
        }
    }

    fun setTimeWindow(window: TimeWindow) {
        if (_uiState.value.selectedTimeWindow == window) return
        _uiState.update { it.copy(selectedTimeWindow = window) }
        refreshAppAnalysis()
    }

    fun setSortOption(option: AppSortOption) {
        _uiState.update { state ->
            state.copy(
                selectedSortOption = option,
                filteredApps = applyFilterAndSort(state.allApps, state.searchQuery, option)
            )
        }
    }

    fun setSearchQuery(query: String) {
        _uiState.update { state ->
            state.copy(
                searchQuery = query,
                filteredApps = applyFilterAndSort(state.allApps, query, state.selectedSortOption)
            )
        }
    }

    fun selectApp(app: AppResourceUsage?) {
        _uiState.update { it.copy(selectedApp = app) }
    }

    fun setSamplingRate(rate: SamplingRate) {
        viewModelScope.launch {
            preferencesRepository.setSamplingRate(rate)
        }
    }

    fun setAutoPromptBypass(enabled: Boolean) {
        viewModelScope.launch {
            preferencesRepository.setAutoPromptBypass(enabled)
        }
    }

    fun getAppIcon(packageName: String): ImageBitmap? {
        return appAnalyzer.getAppIcon(packageName)
    }

    private fun applyFilterAndSort(
        apps: List<AppResourceUsage>,
        query: String,
        sort: AppSortOption
    ): List<AppResourceUsage> {
        val trimmed = query.trim()
        val filtered = if (trimmed.isEmpty()) {
            apps
        } else {
            apps.filter {
                it.appName.contains(trimmed, ignoreCase = true) ||
                    it.packageName.contains(trimmed, ignoreCase = true)
            }
        }
        return when (sort) {
            AppSortOption.IMPACT -> filtered.sortedByDescending { it.resourceScore }
            AppSortOption.NETWORK -> filtered.sortedByDescending { it.totalNetworkBytes }
            AppSortOption.STORAGE -> filtered.sortedByDescending { it.totalStorageBytes }
            AppSortOption.SCREEN_TIME -> filtered.sortedByDescending { it.foregroundTimeMs }
            AppSortOption.BATTERY -> filtered.sortedByDescending { it.estimatedBatteryImpactPercent }
        }
    }

    companion object {
        private const val MAX_HISTORY_POINTS = 36
    }
}
