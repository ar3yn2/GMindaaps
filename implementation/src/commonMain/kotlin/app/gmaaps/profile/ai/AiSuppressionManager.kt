package app.gmaaps.profile.ai

/**
 * Tracks applied recommendations and their suppression periods.
 * Once a recommendation is applied, AI won't suggest it again until the period expires.
 */
class AiSuppressionManager {

    data class SuppressedRecommendation(
        val appliedAtMillis: Long,
        val suppressDays: Int,
        val isfShiftPercent: Float,
        val basalShiftPercent: Float
    ) {
        fun expiresAtMillis(): Long = appliedAtMillis + (suppressDays * 24L * 60 * 60 * 1000)
        fun isActive(nowMillis: Long): Boolean = nowMillis < expiresAtMillis()
    }

    private val suppressedRecommendations = mutableListOf<SuppressedRecommendation>()

    /** Check if a recommendation with similar parameters is currently suppressed. */
    fun isRecommendationSuppressed(
        isfShift: Float,
        basalShift: Float,
        thresholdPercent: Float = 5f,
        nowMillis: Long = System.currentTimeMillis()
    ): Boolean {
        for (rec in suppressedRecommendations) {
            if (!rec.isActive(nowMillis)) continue
            val isfDiff = kotlin.math.abs(rec.isfShiftPercent - isfShift)
            val basalDiff = kotlin.math.abs(rec.basalShiftPercent - basalShift)
            // If similar recommendation was applied and still suppressed, skip it
            if (isfDiff / kotlin.math.max(1f, kotlin.math.abs(rec.isfShiftPercent)) < thresholdPercent / 100f &&
                basalDiff / kotlin.math.max(1f, kotlin.math.abs(rec.basalShiftPercent)) < thresholdPercent / 100f) {
                return true
            }
        }
        return false
    }

    /** Record that a recommendation was applied with suppression period. */
    fun applyRecommendation(
        isfShift: Float,
        basalShift: Float,
        suppressDays: Int,
        nowMillis: Long = System.currentTimeMillis()
    ) {
        suppressedRecommendations.add(SuppressedRecommendation(nowMillis, suppressDays, isfShift, basalShift))
        // Clean up expired entries
        suppressedRecommendations.removeAll { !it.isActive(nowMillis) }
    }

    /** Get list of active suppression periods. */
    fun getActiveSuppressions(): List<SuppressedRecommendation> {
        val now = System.currentTimeMillis()
        return suppressedRecommendations.filter { it.isActive(now) }
    }

    /** Clear all suppressions (useful for testing or reset). */
    fun clearAll() {
        suppressedRecommendations.clear()
    }
}
