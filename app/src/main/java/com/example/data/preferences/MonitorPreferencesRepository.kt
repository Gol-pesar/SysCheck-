package com.example.data.preferences

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.data.model.SamplingRate
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.monitorDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "nabze_system_prefs"
)

data class MonitorSettings(
    val samplingRate: SamplingRate = SamplingRate.BALANCED_2S,
    val autoPromptBypass: Boolean = true
)

class MonitorPreferencesRepository(private val context: Context) {

    private object Keys {
        val SAMPLING_RATE = stringPreferencesKey("sampling_rate")
        val AUTO_PROMPT_BYPASS = booleanPreferencesKey("auto_prompt_bypass")
    }

    val settingsFlow: Flow<MonitorSettings> = context.monitorDataStore.data.map { prefs ->
        val rateName = prefs[Keys.SAMPLING_RATE] ?: SamplingRate.BALANCED_2S.name
        val samplingRate = runCatching { SamplingRate.valueOf(rateName) }
            .getOrDefault(SamplingRate.BALANCED_2S)
        val autoPrompt = prefs[Keys.AUTO_PROMPT_BYPASS] ?: true
        MonitorSettings(
            samplingRate = samplingRate,
            autoPromptBypass = autoPrompt
        )
    }

    suspend fun setSamplingRate(rate: SamplingRate) {
        context.monitorDataStore.edit { prefs ->
            prefs[Keys.SAMPLING_RATE] = rate.name
        }
    }

    suspend fun setAutoPromptBypass(enabled: Boolean) {
        context.monitorDataStore.edit { prefs ->
            prefs[Keys.AUTO_PROMPT_BYPASS] = enabled
        }
    }
}
