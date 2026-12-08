package app.gmaaps.profile.ai

import kotlin.math.abs

class LocalHeuristicFallback {

    fun analyze(
        analysisResult: AnalysisResult,
        anomalies: app.gmaaps.profile.ai.OutlierDetector.AnomalyResult,
        config: AiProfileConfig
    ): ProfileRecommendation? {
        if (analysisResult.cgmCoveragePercent < config.minCoveragePercent) return null
        
        if (isStableProfile(analysisResult)) {
            return ProfileRecommendation.noChange("Local heuristic: profile is within target range")
        }

        val recommendation = when {
            analysisResult.tbrPercent > 20 -> generateIsfReduction(analysisResult, config)
            
            analysisResult.tirPercent < 70 && analysisResult.cvPercent > 40 -> 
                generateBasalAdjustment(analysisResult, anomalies, config)
            
            analysisResult.tarPercent > 25 -> generateIsfIncrease(analysisResult, config)
            
            else -> ProfileRecommendation.noChange("Local heuristic: no significant deviation detected")
        }

        return if (ProfileRecommendation.isValid(recommendation, config)) recommendation else null
    }

    private fun isStableProfile(data: AnalysisResult): Boolean {
        return data.tirPercent >= 80.0 && 
               data.cvPercent < 35.0 && 
               data.tbrPercent < 5.0
    }

    private fun generateIsfReduction(
        data: AnalysisResult,
        config: AiProfileConfig
    ): ProfileRecommendation {
        val tbrSeverity = (data.tbrPercent - 20.0) / 100.0
        val maxShift = config.aggressiveness.maxIsfShiftPercent().toDouble()
        val isfShift = (-tbrSeverity * maxShift).coerceIn(-maxShift, 0.0)
        
        return ProfileRecommendation(
            isfShiftPercent = isfShift.toFloat(),
            basalShiftPercent = 0f,
            confidence = ((1 - tbrSeverity) * .85).coerceIn(.4, .85).toFloat(),
            reason = "Local heuristic: TBR % is high, suggesting ISF may be too aggressive"
        )
    }

    private fun generateIsfIncrease(
        data: AnalysisResult,
        config: AiProfileConfig
    ): ProfileRecommendation {
        val tarSeverity = (data.tarPercent - 25.0) / 100.0
        val maxShift = config.aggressiveness.maxIsfShiftPercent().toDouble()
        val isfShift = (tarSeverity * maxShift).coerceIn(0.0, maxShift)

        return ProfileRecommendation(
            isfShiftPercent = isfShift.toFloat(),
            basalShiftPercent = 0f,
            confidence = ((1 - tarSeverity) * .80).coerceIn(.35, .80).toFloat(),
            reason = "Local heuristic: TAR % is elevated, ISF could be increased"
        )
    }

    private fun generateBasalAdjustment(
        data: AnalysisResult,
        anomalies: app.gmaaps.profile.ai.OutlierDetector.AnomalyResult,
        config: AiProfileConfig
    ): ProfileRecommendation {
        val hasManyAnomalies = anomalies.totalSpikesCount > config.maxSpikesPerDay
        
        return if (hasManyAnomalies) {
            ProfileRecommendation(
                isfShiftPercent = 0f,
                basalShiftPercent = -config.aggressiveness.maxBasalShiftPercent() * .5f,
                confidence = 0.70f,
                reason = "Local heuristic:  spikes detected with high variance, reducing basal"
            )
        } else {
            val isfShift = if (data.avgGlucose > 140.0) {
                config.aggressiveness.maxIsfShiftPercent() * .3f
            } else {
                -config.aggressiveness.maxIsfShiftPercent() * .3f
            }
            
            ProfileRecommendation(
                isfShiftPercent = isfShift,
                basalShiftPercent = 0f,
                confidence = 0.65f,
                reason = "Local heuristic: CV % indicates variability, adjusting ISF slightly"
            )
        }
    }

    companion object {
        fun instance(): LocalHeuristicFallback = LocalHeuristicFallback()
    }
}
