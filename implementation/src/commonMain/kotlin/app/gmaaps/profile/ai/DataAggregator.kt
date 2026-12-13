package app.gmaaps.profile.ai

import app.gmaaps.core.data.model.BS
import app.gmaaps.core.data.model.CA
import app.gmaaps.core.data.model.GV
import app.gmaaps.core.interfaces.db.PersistenceLayer
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlin.math.abs
import kotlin.math.pow
import kotlin.math.sqrt

/**
<<<<<<< HEAD
 * ???????? ?????? ????????? ?????? ??? AI-??????? ???????.
 * 
 * ???????? ?????? ?? ?? (???????, bolus, carbs), ???????????? ???????:
 * - ??????? ???????, ???????, ??????????? ??????????, CV%
 * - TIR/TAR/TBR (????? ?/????/???? ?????????)
 * - ?????????? ? ????? bolus/carbs ?? ??????
 * - ????????? ???????? BG
 * 
 * ?????????? PersistenceLayer ??? ?????? ??????.
=======
 * Aggregates and summarizes pump data for the AI profile analysis module.
 * 
 * Collects raw data over a period (readings, boluses, carbs) and derives metrics:
 * - glucose statistics: mean, median, standard deviation, CV%
 * - TIR/TAR/TBR (time above/below the target range)
 * - counts of boluses and carbs per meal
 * - estimated A1C from average BG
 * 
 * PersistenceLayer is used as the data source.
>>>>>>> c93fd3b4f5f5eee308f80b64dab9835dfa2783f7
 */
class DataAggregator(
    private val persistence: PersistenceLayer
) {
    
    /**
<<<<<<< HEAD
     * ??????? ??? ??????????? ?????? ??? ??????? ???????.
     * 
     * @param config ???????????? AI (??????, ?????? ? ?.?.)
     * @return ????????? ????????? AnalysisResult
     */
    suspend fun collectAnalysisData(config: AiProfileConfig): AnalysisResult {
        return withContext(Dispatchers.IO) {
            // ?????????? ????????? ???????? ???????
=======
     * Collects raw data for the requested analysis period.
     * 
     * @param config AI settings (period, hours mode and so on)
     * @return aggregated metrics wrapped in AnalysisResult
     */
    suspend fun collectAnalysisData(config: AiProfileConfig): AnalysisResult {
        return withContext(Dispatchers.IO) {
            // Compute the analysis time window
>>>>>>> c93fd3b4f5f5eee308f80b64dab9835dfa2783f7
            val endTime = System.currentTimeMillis()
            val lookbackMs = if (config.useHoursMode)
                config.analysisHours.toLong() * 60L * 60 * 1000
            else config.analysisDays.toLong() * 24L * 60L * 60 * 1000
            val startTime = endTime - lookbackMs
            val periodMs = endTime - startTime

<<<<<<< HEAD
            // ???????? ?????? ?? ??
            val bgReadings = persistence.getBgReadingsDataFromTimeToTime(startTime, endTime, false)
                .filter { it.isValid && it.value > 20 && it.value < 600 } // ????????? ?????????
=======
            // Load raw data from the database
            val bgReadings = persistence.getBgReadingsDataFromTimeToTime(startTime, endTime, false)
                .filter { it.isValid && it.value > 20 && it.value < 600 } // sanity filter for implausible values
>>>>>>> c93fd3b4f5f5eee308f80b64dab9835dfa2783f7
            
            val boluses = persistence.getBolusesFromTimeToTime(startTime, endTime, true)
                .filter { it.isValid && it.amount > 0 }
            
            val carbs = persistence.getCarbsFromTimeToTimeExpanded(startTime, endTime, true)
                .filter { it.isValid && it.amount > 0 }

<<<<<<< HEAD
            // ???????????? ???????
=======
            // Derive all metrics from the raw data
>>>>>>> c93fd3b4f5f5eee308f80b64dab9835dfa2783f7
            calculateAnalysisResult(
                bgReadings = bgReadings,
                boluses = boluses,
                carbs = carbs,
                startTime = startTime,
                endTime = endTime,
                analysisDays = config.analysisDays,
                periodMs = periodMs,
                spikeThreshold = config.spikeThreshold.toDouble(),
                maxLookbackMinutes = config.spikeLookbackMinutes.toLong()
            )
        }
    }

    /**
<<<<<<< HEAD
     * ?????????? ??? ??????? ??????? ?? ????????? ??????.
=======
     * Pure function computing metrics from already-fetched raw data.
>>>>>>> c93fd3b4f5f5eee308f80b64dab9835dfa2783f7
     */
    private fun calculateAnalysisResult(
        bgReadings: List<GV>,
        boluses: List<BS>,
        carbs: List<CA>,
        startTime: Long,
        endTime: Long,
        analysisDays: Int,
        periodMs: Long,
        spikeThreshold: Double,
        maxLookbackMinutes: Long
    ): AnalysisResult {

        val totalBgReadingsCount = bgReadings.size
        
<<<<<<< HEAD
        // ==================== ??????? ====================
=======
        // ==================== Glucose statistics ====================
>>>>>>> c93fd3b4f5f5eee308f80b64dab9835dfa2783f7
        val glucoseValues = bgReadings.map { it.value.toDouble() }
        
        val avgGlucose = if (glucoseValues.isNotEmpty()) {
            glucoseValues.average()
        } else 0.0

        val medianGlucose = if (glucoseValues.size > 1) {
            val sorted = glucoseValues.sorted()
            val mid = sorted.size / 2
            when {
                sorted.size % 2 == 0 -> (sorted[mid - 1] + sorted[mid]) / 2.0
                else -> sorted[mid].toDouble()
            }
        } else avgGlucose

        val stdDev = if (glucoseValues.size > 1) {
            val mean = glucoseValues.average()
            val diffsSq = glucoseValues.map<Double, Double> { (it - mean).toDouble().pow(2) }; sqrt(diffsSq.sum().toDouble() / glucoseValues.size)
        } else 0.0

<<<<<<< HEAD
        // CV% � coefficient of variation (?????????? ???????????? ???????)
=======
        // CV% = coefficient of variation (relative glucose variability)
>>>>>>> c93fd3b4f5f5eee308f80b64dab9835dfa2783f7
        val cvPercent = if (avgGlucose > 0 && stdDev > 0) {
            (stdDev / avgGlucose) * 100.0
        } else 0.0

        // ==================== TIR/TAR/TBR ====================
<<<<<<< HEAD
        val tirThresholds = Pair(70, 180) // mg/dL � ??????????? ??????? ????????
        val tarCount = glucoseValues.count { it > tirThresholds.second }.toDouble()
        val tbrCount = glucoseValues.count { it < tirThresholds.first }.toDouble()

        val totalMinutes = periodMs / (60 * 1000.0) // ????? ????? ? ???????
        
        // ?????????????? ??????? ??? ?????? ?????? ~5 ?????
=======
        val tirThresholds = Pair(70, 180) // mg/dL - standard target range bounds
        val tarCount = glucoseValues.count { it > tirThresholds.second }.toDouble()
        val tbrCount = glucoseValues.count { it < tirThresholds.first }.toDouble()

        val totalMinutes = periodMs / (60 * 1000.0) // total minutes in the period
        
        // TIR is estimated assuming a ~5 minute reading cadence
>>>>>>> c93fd3b4f5f5eee308f80b64dab9835dfa2783f7
        val tirPercent = if (totalBgReadingsCount > 0 && totalMinutes > 0) {
            ((totalMinutes - tarCount * 5 - tbrCount * 5) / totalMinutes * 100).coerceIn(0.0, 100.0)
        } else 0.0

        val tbrPercent = if (totalMinutes > 0) {
            (tbrCount * 5 / totalMinutes * 100).toDouble()
        } else 0.0

        val tarPercent = if (totalMinutes > 0) {
            (tarCount * 5 / totalMinutes * 100).toDouble()
        } else 0.0

<<<<<<< HEAD
        // ==================== Bolus ? Carbs ?????????? ====================
=======
        // ==================== Bolus and carbs analysis ====================
>>>>>>> c93fd3b4f5f5eee308f80b64dab9835dfa2783f7
        val totalBoluses = boluses.size
        val totalBolusUnits = boluses.sumOf { it.amount }
        val totalCarbsGrams = carbs.sumOf { it.amount }
        
<<<<<<< HEAD
        // ??????? ????????? ?? ????? (???? ???? ?????? ? ??????? ????)
        // ???????? ?????? ????????? ? ??????? 2 ????? ????? ???
        val mealCarbs = carbs.filter { 
            val hoursSince = (System.currentTimeMillis() - it.timestamp) / (1000.0 * 60 * 60)
            hoursSince < 48 // ????????? 48 ????? � ??????? ?????? ????
=======
        // Only recent carb entries are treated as meal carbs; older entries
        // cannot be reliably attributed to a specific meal
        val mealCarbs = carbs.filter { 
            val hoursSince = (System.currentTimeMillis() - it.timestamp) / (1000.0 * 60 * 60)
            hoursSince < 48 // only the last 48 hours are used for meal stats
>>>>>>> c93fd3b4f5f5eee308f80b64dab9835dfa2783f7
        }
        val avgCarbsPerMeal = if (mealCarbs.isNotEmpty()) {
            mealCarbs.map { it.amount.toDouble() }.average()
        } else 0.0

<<<<<<< HEAD
        // ==================== ??????? BG ====================
=======
        // ==================== BG spike detection ====================
>>>>>>> c93fd3b4f5f5eee308f80b64dab9835dfa2783f7
        val spikeInfoList = SpikeInfo.detectFromReadings(
            bgReadings = bgReadings,
            boluses = boluses,
            carbs = carbs,
            spikeThreshold = spikeThreshold,
            maxLookbackMinutes = maxLookbackMinutes
        )

        val totalSpikesCount = spikeInfoList.size
        val unexplainedSpikesCount = spikeInfoList.count { !it.isExplained() }

<<<<<<< HEAD
        // ????/??? ???????
        val maxGlucose = glucoseValues.maxOrNull() ?: 0.0
        val minGlucose = glucoseValues.minOrNull() ?: 0.0

        // ==================== ???????? CGM ??????? ====================
        // ??????? ??????? ? ?????????? CGM (?????? ???? >80% ?? ????????????? ADA)
        val cgmCoveragePercent = if (totalMinutes > 0 && totalBgReadingsCount > 0) {
            val expectedReadings = totalMinutes / 5.0 // ~1 ?????? ?????? 5 ???
            ((totalBgReadingsCount / expectedReadings) * 100).coerceIn(0.0, 100.0)
        } else 0.0

        // ==================== ???????? ====================
        // ADAG formula: A1C � (avgGlucose + 46.7) / 28.7
=======
        // Max/min glucose
        val maxGlucose = glucoseValues.maxOrNull() ?: 0.0
        val minGlucose = glucoseValues.minOrNull() ?: 0.0

        // ==================== CGM data coverage ====================
        // Sensor wear and CGM coverage (coverage above 80% is the ADA target)
        val cgmCoveragePercent = if (totalMinutes > 0 && totalBgReadingsCount > 0) {
            val expectedReadings = totalMinutes / 5.0 // ~1 reading every 5 minutes
            ((totalBgReadingsCount / expectedReadings) * 100).coerceIn(0.0, 100.0)
        } else 0.0

        // ==================== Estimated A1C ====================
        // ADAG formula: A1c = (avgGlucose + 46.7) / 28.7
>>>>>>> c93fd3b4f5f5eee308f80b64dab9835dfa2783f7
        val estimatedA1c = if (avgGlucose > 0) {
            (avgGlucose + 46.7) / 28.7
        } else null

<<<<<<< HEAD
        // ==================== ????? ????????? 24? ====================
=======
        // ==================== Recent BG trend ====================
>>>>>>> c93fd3b4f5f5eee308f80b64dab9835dfa2783f7
        val recentTrend = calculateRecentTrend(bgReadings, endTime)

        return AnalysisResult(
            analysisPeriodMs = periodMs,
            analysisDays = analysisDays,
            avgGlucose = avgGlucose,
            medianGlucose = medianGlucose,
            glucoseStdDev = stdDev,
            cvPercent = cvPercent,
            tirPercent = tirPercent,
            tbrPercent = tbrPercent,
            tarPercent = tarPercent,
            totalBoluses = totalBoluses,
            totalBolusUnits = totalBolusUnits,
            totalCarbsGrams = totalCarbsGrams,
            avgCarbsPerMeal = avgCarbsPerMeal,
            unexplainedSpikesCount = unexplainedSpikesCount,
            totalSpikesCount = totalSpikesCount,
            maxGlucose = maxGlucose,
            minGlucose = minGlucose,
            cgmCoveragePercent = cgmCoveragePercent,
            totalBgReadingsCount = totalBgReadingsCount,
            estimatedA1c = estimatedA1c,
            recentTrend = recentTrend
        )
    }

    /**
<<<<<<< HEAD
     * ?????????? ??????????? ?????? ??????? ?? ????????? 24 ????.
     * 
     * ?????????? ??????? ??????? ????????? 6? ? ??????????? 6?.
=======
     * Estimates the recent glucose direction from the latest readings.
     * 
     * Compares the average of the last 6 hours with the preceding 6 hours.
>>>>>>> c93fd3b4f5f5eee308f80b64dab9835dfa2783f7
     */
    private fun calculateRecentTrend(bgReadings: List<GV>, endTime: Long): AnalysisResult.TrendDirection {
        if (bgReadings.size < 10) return AnalysisResult.TrendDirection.STABLE

        val now = System.currentTimeMillis()
        val last6h = now - 6L * 60 * 60 * 1000
        val prev6h = last6h - 6L * 60 * 60 * 1000

        val recentReadings = bgReadings.filter { it.timestamp > last6h }.map { it.value.toDouble() }
        val previousReadings = bgReadings.filter { 
            it.timestamp in (prev6h..last6h) && it.isValid 
        }.map { it.value.toDouble() }

        if (recentReadings.size < 3 || previousReadings.size < 3) return AnalysisResult.TrendDirection.STABLE

        val recentAvg = recentReadings.average()
        val previousAvg = previousReadings.average()

<<<<<<< HEAD
        // ??????? >10 mg/dL ?? 6? ????????? ???????? ???????
=======
        // A difference greater than 10 mg/dL counts as a meaningful trend
>>>>>>> c93fd3b4f5f5eee308f80b64dab9835dfa2783f7
        val diff = recentAvg - previousAvg
        return when {
            diff > 10 -> AnalysisResult.TrendDirection.UP
            diff < -10 -> AnalysisResult.TrendDirection.DOWN
            else -> AnalysisResult.TrendDirection.STABLE
        }
    }

    /**
<<<<<<< HEAD
     * ????????? ??? ?????? ??????? ? ?????????? ??????????? ??? AI-???????.
=======
     * Checks that enough data and CGM coverage exist for the AI module.
>>>>>>> c93fd3b4f5f5eee308f80b64dab9835dfa2783f7
     */
    fun isDataSufficient(
        bgReadings: List<GV>,
        analysisDays: Int,
        minCoveragePercent: Float,
        minDataDays: Int
    ): Boolean {
        val totalMinutes = if (bgReadings.isNotEmpty()) {
            (bgReadings.last().timestamp - bgReadings.first().timestamp) / (60 * 1000.0)
        } else 0.0

        return bgReadings.isNotEmpty() &&
               analysisDays >= minDataDays &&
<<<<<<< HEAD
               totalMinutes > (minDataDays * 24 * 60) // ??????? N ???? ??????
=======
               totalMinutes > (minDataDays * 24 * 60) // at least N days of data
>>>>>>> c93fd3b4f5f5eee308f80b64dab9835dfa2783f7
    }
}

