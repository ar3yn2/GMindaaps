package app.gmaaps.profile.ai

import app.gmaaps.core.keys.IntKey
import app.gmaaps.core.keys.StringKey
import app.gmaaps.core.keys.BooleanKey
import app.gmaaps.core.keys.interfaces.Preferences
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlin.concurrent.Volatile

class AiConfigStore(
    private val preferences: Preferences
) {
    companion object {
        // Default values matching IntKey and StringKey defaults
        private const val DEFAULT_API_URL = "https://api.yourai.com/v1/analyze"
        private const val DEFAULT_AGGRESSIVENESS = "MODERATE"
    }

    @Volatile private var currentConfig: AiProfileConfig? = null

    suspend fun getConfig(): AiProfileConfig {
        return withContext(Dispatchers.IO) {
            currentConfig?.let { return@withContext it }

            val config = AiProfileConfig(
                aggressiveness = parseAggressiveness(),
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
            )
            currentConfig = config
            config
        }
    }

    suspend fun updateConfig(config: AiProfileConfig) {
        withContext(Dispatchers.IO) {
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
                allowSameDayCorrection = config.allowSameDayCorrection,
                useHoursMode = config.useHoursMode,
                analysisHours = config.analysisHours
            )
        }
    }

    fun setEnabled(enabled: Boolean) { preferences.put(BooleanKey.AiProfileEnabled, enabled) }
    fun isEnabled(): Boolean = preferences.get(BooleanKey.AiProfileEnabled)

    suspend fun getApiUrl(): String = getConfig().apiUrl
    suspend fun getApiKey(): String = getConfig().apiKey

    fun resetCache() { currentConfig = null }

    private fun parseAggressiveness(): AiAggressiveness {
        return try {
            val value = preferences.get(StringKey.AiAggressiveness)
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
            "API URL" to (preferences.get(StringKey.AiApiUrl).takeIf { it.isNotBlank() } ?: DEFAULT_API_URL),
            "API Key" to maskApiKey(preferences.get(StringKey.AiApiKey)),
            "Aggressiveness" to parseAggressiveness().name.lowercase().replaceFirstChar { it.uppercase() },
            "Analysis period" to "${preferences.get(IntKey.AiAnalysisDays)} days",
            "Spike threshold" to "${preferences.get(IntKey.AiSpikeThreshold)} mg/dL",
            "Max spikes/day" to preferences.get(IntKey.AiMaxSpikesPerDay).toString()
,
            "Check interval" to "${preferences.get(IntKey.AiUpdateIntervalHours)} hours",
            "Same-day correction" to if (preferences.get(BooleanKey.AiAllowSameDayCorrection)) "Yes" else "No"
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
        return preferences.get(StringKey.AiApiUrl).isNotBlank() &&
               preferences.get(StringKey.AiApiKey).isNotBlank()
    }

}

