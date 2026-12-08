<<<<<<< HEAD
﻿package app.gmaaps.profile.ai

import app.gmaaps.core.keys.IntNonKey
import app.gmaaps.core.keys.StringNonKey
import app.gmaaps.core.keys.BooleanNonKey
=======
package app.gmaaps.profile.ai

import app.gmaaps.core.keys.IntKey
import app.gmaaps.core.keys.StringKey
import app.gmaaps.core.keys.BooleanKey
>>>>>>> c93fd3b4f5f5eee308f80b64dab9835dfa2783f7
import app.gmaaps.core.keys.interfaces.Preferences
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlin.concurrent.Volatile

class AiConfigStore(
    private val preferences: Preferences
) {
    companion object {
<<<<<<< HEAD
        // Default values matching IntNonKey and StringNonKey defaults
=======
        // Default values matching IntKey and StringKey defaults
>>>>>>> c93fd3b4f5f5eee308f80b64dab9835dfa2783f7
        private const val DEFAULT_API_URL = "https://api.yourai.com/v1/analyze"
        private const val DEFAULT_AGGRESSIVENESS = "MODERATE"
    }

    @Volatile private var currentConfig: AiProfileConfig? = null

    suspend fun getConfig(): AiProfileConfig {
        return withContext(Dispatchers.IO) {
            currentConfig?.let { return@withContext it }

            val config = AiProfileConfig(
                aggressiveness = parseAggressiveness(),
<<<<<<< HEAD
                apiUrl = preferences.get(StringNonKey.AiApiUrl).takeIf { it.isNotBlank() } ?: DEFAULT_API_URL,
                apiKey = preferences.get(StringNonKey.AiApiKey),
                analysisDays = preferences.get(IntNonKey.AiAnalysisDays).takeIf { it in setOf(7, 30) } ?: 7,
                minCoveragePercent = (preferences.get(IntNonKey.AiMinCoveragePercent) / 100f).coerceIn(0.1f, 0.99f),
                spikeThreshold = preferences.get(IntNonKey.AiSpikeThreshold).coerceIn(15, 60),
                maxSpikesPerDay = preferences.get(IntNonKey.AiMaxSpikesPerDay).coerceIn(1, 5),
                spikeLookbackMinutes = preferences.get(IntNonKey.AiSpikeLookbackMinutes),
                minDataDays = preferences.get(IntNonKey.AiMinDataDays),
                updateIntervalHours = preferences.get(IntNonKey.AiUpdateIntervalHours).coerceIn(12, 72),
                allowSameDayCorrection = preferences.get(BooleanNonKey.AiAllowSameDayCorrection)
=======
                apiUrl = preferences.get(StringKey.AiApiUrl).takeIf { it.isNotBlank() } ?: DEFAULT_API_URL,
                apiKey = preferences.get(StringKey.AiApiKey),
                analysisDays = preferences.get(IntKey.AiAnalysisDays).takeIf { it in setOf(7, 30) } ?: 7,
                minCoveragePercent = (preferences.get(IntKey.AiMinCoveragePercent) / 100f).coerceIn(0.1f, 0.99f),
                spikeThreshold = preferences.get(IntKey.AiSpikeThreshold).coerceIn(15, 60),
                maxSpikesPerDay = preferences.get(IntKey.AiMaxSpikesPerDay).coerceIn(1, 5),
                spikeLookbackMinutes = preferences.get(IntKey.AiSpikeLookbackMinutes),
                minDataDays = preferences.get(IntKey.AiMinDataDays),
                updateIntervalHours = preferences.get(IntKey.AiUpdateIntervalHours).coerceIn(12, 72),
                allowSameDayCorrection = preferences.get(BooleanKey.AiAllowSameDayCorrection),
                useHoursMode = preferences.get(BooleanKey.AiUseHoursMode),
                analysisHours = preferences.get(IntKey.AiAnalysisHours).coerceIn(1, 72)
>>>>>>> c93fd3b4f5f5eee308f80b64dab9835dfa2783f7
            )
            currentConfig = config
            config
        }
    }

    suspend fun updateConfig(config: AiProfileConfig) {
        withContext(Dispatchers.IO) {
<<<<<<< HEAD
            preferences.put(StringNonKey.AiApiUrl, config.apiUrl)
            preferences.put(StringNonKey.AiAggressiveness, config.aggressiveness.name)
            preferences.put(StringNonKey.AiApiKey, config.apiKey)
            preferences.put(IntNonKey.AiAnalysisDays, config.analysisDays)
            preferences.put(IntNonKey.AiMinCoveragePercent, (config.minCoveragePercent * 100f).toInt())
            preferences.put(IntNonKey.AiSpikeLookbackMinutes, config.spikeLookbackMinutes)
            preferences.put(IntNonKey.AiMinDataDays, config.minDataDays)
            preferences.put(IntNonKey.AiSpikeThreshold, config.spikeThreshold)
            preferences.put(IntNonKey.AiMaxSpikesPerDay, config.maxSpikesPerDay)
            preferences.put(IntNonKey.AiUpdateIntervalHours, config.updateIntervalHours)
            preferences.put(BooleanNonKey.AiAllowSameDayCorrection, config.allowSameDayCorrection)
=======
            preferences.put(StringKey.AiApiUrl, config.apiUrl)
            preferences.put(StringKey.AiAggressiveness, config.aggressiveness.name)
            preferences.put(StringKey.AiApiKey, config.apiKey)
            preferences.put(IntKey.AiAnalysisDays, config.analysisDays)
            preferences.put(IntKey.AiMinCoveragePercent, (config.minCoveragePercent * 100f).toInt())
            preferences.put(IntKey.AiSpikeLookbackMinutes, config.spikeLookbackMinutes)
            preferences.put(IntKey.AiMinDataDays, config.minDataDays)
            preferences.put(IntKey.AiSpikeThreshold, config.spikeThreshold)
            preferences.put(IntKey.AiMaxSpikesPerDay, config.maxSpikesPerDay)
            preferences.put(IntKey.AiUpdateIntervalHours, config.updateIntervalHours)
            preferences.put(BooleanKey.AiAllowSameDayCorrection, config.allowSameDayCorrection)
            preferences.put(BooleanKey.AiUseHoursMode, config.useHoursMode)
>>>>>>> c93fd3b4f5f5eee308f80b64dab9835dfa2783f7

            currentConfig = AiProfileConfig(
                aggressiveness = config.aggressiveness,
                apiUrl = config.apiUrl,
                apiKey = config.apiKey,
                analysisDays = config.analysisDays,
                minCoveragePercent = config.minCoveragePercent,
                spikeThreshold = config.spikeThreshold,
                maxSpikesPerDay = config.maxSpikesPerDay,
                spikeLookbackMinutes = config.spikeLookbackMinutes,
                minDataDays = config.minDataDays,
                updateIntervalHours = config.updateIntervalHours,
<<<<<<< HEAD
                allowSameDayCorrection = config.allowSameDayCorrection
=======
                allowSameDayCorrection = config.allowSameDayCorrection,
                useHoursMode = config.useHoursMode,
                analysisHours = config.analysisHours
>>>>>>> c93fd3b4f5f5eee308f80b64dab9835dfa2783f7
            )
        }
    }

<<<<<<< HEAD
    fun setEnabled(enabled: Boolean) { preferences.put(BooleanNonKey.AiProfileEnabled, enabled) }
    fun isEnabled(): Boolean = preferences.get(BooleanNonKey.AiProfileEnabled)
=======
    fun setEnabled(enabled: Boolean) { preferences.put(BooleanKey.AiProfileEnabled, enabled) }
    fun isEnabled(): Boolean = preferences.get(BooleanKey.AiProfileEnabled)
>>>>>>> c93fd3b4f5f5eee308f80b64dab9835dfa2783f7

    suspend fun getApiUrl(): String = getConfig().apiUrl
    suspend fun getApiKey(): String = getConfig().apiKey

    fun resetCache() { currentConfig = null }

    private fun parseAggressiveness(): AiAggressiveness {
        return try {
<<<<<<< HEAD
            val value = preferences.get(StringNonKey.AiAggressiveness)
=======
            val value = preferences.get(StringKey.AiAggressiveness)
>>>>>>> c93fd3b4f5f5eee308f80b64dab9835dfa2783f7
            if (value.isNotBlank()) {
                AiAggressiveness.valueOf(value)
            } else {
                AiAggressiveness.MODERATE
            }
        } catch (e: Exception) {
            AiAggressiveness.MODERATE
        }
    }
    fun getSettingsSummary(): Map<String, String> {
        return linkedMapOf(
<<<<<<< HEAD
            "API URL" to (preferences.get(StringNonKey.AiApiUrl).takeIf { it.isNotBlank() } ?: DEFAULT_API_URL),
            "API Key" to maskApiKey(preferences.get(StringNonKey.AiApiKey)),
            "Aggressiveness" to parseAggressiveness().name.lowercase().replaceFirstChar { it.uppercase() },
            "Analysis period" to "${preferences.get(IntNonKey.AiAnalysisDays)} days",
            "Spike threshold" to "${preferences.get(IntNonKey.AiSpikeThreshold)} mg/dL",
            "Max spikes/day" to preferences.get(IntNonKey.AiMaxSpikesPerDay).toString()
,
            "Check interval" to "${preferences.get(IntNonKey.AiUpdateIntervalHours)} hours",
            "Same-day correction" to if (preferences.get(BooleanNonKey.AiAllowSameDayCorrection)) "Yes" else "No"
=======
            "API URL" to (preferences.get(StringKey.AiApiUrl).takeIf { it.isNotBlank() } ?: DEFAULT_API_URL),
            "API Key" to maskApiKey(preferences.get(StringKey.AiApiKey)),
            "Aggressiveness" to parseAggressiveness().name.lowercase().replaceFirstChar { it.uppercase() },
            "Analysis period" to "${preferences.get(IntKey.AiAnalysisDays)} days",
            "Spike threshold" to "${preferences.get(IntKey.AiSpikeThreshold)} mg/dL",
            "Max spikes/day" to preferences.get(IntKey.AiMaxSpikesPerDay).toString()
,
            "Check interval" to "${preferences.get(IntKey.AiUpdateIntervalHours)} hours",
            "Same-day correction" to if (preferences.get(BooleanKey.AiAllowSameDayCorrection)) "Yes" else "No"
>>>>>>> c93fd3b4f5f5eee308f80b64dab9835dfa2783f7
        )
    }

    private fun maskApiKey(key: String): String {
        return when {
            key.isBlank() -> "(not set)"
            key.length <= 8 -> "\u2022".repeat(key.length)
            else -> "${key.take(4)}${"\u2022".repeat(key.length - 4)}"
        }
    }

    fun isConfigValid(): Boolean {
<<<<<<< HEAD
        return preferences.get(StringNonKey.AiApiUrl).isNotBlank() &&
               preferences.get(StringNonKey.AiApiKey).isNotBlank()
=======
        return preferences.get(StringKey.AiApiUrl).isNotBlank() &&
               preferences.get(StringKey.AiApiKey).isNotBlank()
>>>>>>> c93fd3b4f5f5eee308f80b64dab9835dfa2783f7
    }

}

