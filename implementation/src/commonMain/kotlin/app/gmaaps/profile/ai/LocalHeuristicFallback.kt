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
            return ProfileRecommendation.noChange("Локальный анализ. Профиль в целевом диапазоне")
        }

        val recommendation = when {
            analysisResult.tbrPercent > 20 -> generateIsfReduction(analysisResult, config)
            
            analysisResult.tirPercent < 70 && analysisResult.cvPercent > 40 -> 
                generateBasalAdjustment(analysisResult, anomalies, config)
            
            analysisResult.tarPercent > 25 -> generateIsfIncrease(analysisResult, config)
            
            else -> ProfileRecommendation.noChange("Локальный анализ не выявил значимых отклонений")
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
            reason = "Локальный анализ. Большая доля времени ниже диапазона (TBR). Возможно, коррекция по ФЧИ слишком сильная"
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
            reason = "Локальный анализ. Повышена доля времени выше диапазона (TAR). Возможно увеличение ФЧИ"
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
                reason = "Локальный анализ. Выявлены скачки с большим разбросом. Предложено снизить базальную скорость"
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
                reason = "Локальный анализ. Коэффициент вариации (CV) указывает на изменчивость глюкозы. Предложена небольшая коррекция ФЧИ"
            )
        }
    }

    companion object {
        fun instance(): LocalHeuristicFallback = LocalHeuristicFallback()
    }
}
