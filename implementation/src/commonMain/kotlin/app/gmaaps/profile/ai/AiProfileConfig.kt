package app.gmaaps.profile.ai

import kotlinx.serialization.Serializable

/**
 * Aggressiveness preset that limits how far the AI may shift profile parameters.
 */
enum class AiAggressiveness {
    CALM,
    MODERATE,
    AGGRESSIVE;

    fun maxIsfShiftPercent(): Float = when (this) {
        CALM -> 0.05f
        MODERATE -> 0.15f
        AGGRESSIVE -> 0.25f
    }

    fun maxBasalShiftPercent(): Float = when (this) {
        CALM -> 0.05f
        MODERATE -> 0.10f
        AGGRESSIVE -> 0.20f
    }

    fun minConfidenceThreshold(): Float = when (this) {
        CALM -> 0.90f
        MODERATE -> 0.75f
        AGGRESSIVE -> 0.60f
    }

    fun maxSpikesWithoutCarbs(): Int = when (this) {
        CALM -> 1
        MODERATE -> 2
        AGGRESSIVE -> 4
    }
}

@Serializable
data class AiProfileConfig(
    val aggressiveness: AiAggressiveness = AiAggressiveness.MODERATE,
    val apiUrl: String = "https://api.yourai.com/v1/analyze",
    val apiKey: String = "",
    val analysisDays: Int = 7,
    val minCoveragePercent: Float = 0.8f,
    val spikeThreshold: Int = 30,
    val maxSpikesPerDay: Int = 2,
    val spikeLookbackMinutes: Int = 90,
    val minDataDays: Int = 3,
    val updateIntervalHours: Int = 24,
    val allowSameDayCorrection: Boolean = false,
    val useHoursMode: Boolean = false,
    val analysisHours: Int = 24,
    val autoSwitchProfiles: Boolean = false,
    val profileAutoApprove: Boolean = true,
    val profileSwitchIntervalMinutes: Int = 60,
    val activeProfile: String = "Default",
) {
    companion object {
        fun defaultConfig(): AiProfileConfig = AiProfileConfig()

        fun fromJson(json: String): AiProfileConfig {
            return try {
                kotlinx.serialization.json.Json.decodeFromString(serializer(), json)
            } catch (e: Exception) {
                defaultConfig()
            }
        }

        fun toJson(config: AiProfileConfig): String = 
            kotlinx.serialization.json.Json.encodeToString(serializer(), config)
    }
}


<<<<<<< HEAD
=======


>>>>>>> c93fd3b4f5f5eee308f80b64dab9835dfa2783f7
