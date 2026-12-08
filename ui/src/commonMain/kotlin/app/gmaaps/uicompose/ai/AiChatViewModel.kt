package app.gmaaps.ui.compose.ai

import androidx.compose.runtime.Stable
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import app.gmaaps.core.interfaces.db.PersistenceLayer
import app.gmaaps.core.interfaces.plugin.PluginBase
import app.gmaaps.profile.ai.*
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.ContributesIntoMap
import dev.zacsweers.metro.Inject
import dev.zacsweers.metro.binding
import dev.zacsweers.metrox.viewmodel.ViewModelKey
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

sealed interface AiChatUiState {
    data object Idle : AiChatUiState
    data object CheckingConnection : AiChatUiState
    data class ConnectionResult(val connected: Boolean, val message: String, val apiUrl: String? = null) : AiChatUiState
    data class AnalysisResult(
        val success: Boolean, val message: String, val daysAnalyzed: Int? = null,
        val avgGlucose: Double? = null, val tirPercent: Float? = null, val tbrPercent: Float? = null,
        val cvPercent: Float? = null, val recommendationsCount: Int = 0,
        val isfChangePercent: Float? = null, val basalChangePercent: Float? = null,
        val confidence: Float? = null, val analysisTimestamp: Long = System.currentTimeMillis()
    ) : AiChatUiState
    data class Recommendation(val isfChangePercent: Float, val basalChangePercent: Float, val confidence: Float, val reason: String, val daysSuppressed: Int? = null) : AiChatUiState
    data class UserAction(val applied: Boolean, val message: String, val daysSuppressed: Int? = null) : AiChatUiState
    data class TimerInfo(val nextAnalysisInHours: Double, val isSuppressed: Boolean, val suppressionExpiresAt: Long?, val lastAnalysisTime: Long?) : AiChatUiState
}

@ContributesIntoMap(AppScope::class, binding = binding<ViewModel>())
@Stable @Inject @ViewModelKey
class AiChatViewModel(
    private val configStore: AiConfigStore,
    private val aiApiClient: AiApiClient,
    private val pluginBase: PluginBase
) : ViewModel() {

    @Suppress("UNCHECKED_CAST")
    private val persistence = (pluginBase as? AiPluginPersistenceHolder)?.persistence
    private val _uiState = MutableStateFlow<AiChatUiState>(AiChatUiState.Idle)
    var lastSuccessfulConnectionUrl: String? = null
    val uiState: StateFlow<AiChatUiState> = _uiState.asStateFlow()
    private var cachedConfig: AiProfileConfig? = null
    private var lastManualAnalysisTime: Long? = null
    private var timerJob: kotlinx.coroutines.Job? = null

    init { viewModelScope.launch { loadInitialInfo() }; startTimerUpdate() }
    override fun onCleared() { super.onCleared(); timerJob?.cancel() }

    private fun startTimerUpdate() {
        timerJob = viewModelScope.launch { 
            while (true) { 
                updateTimerInfo(); 
                kotlinx.coroutines.delay(60_000L) 
            } 
        }
    }

    private fun updateTimerInfo() {
        val config = cachedConfig ?: run { 
            viewModelScope.launch { try { cachedConfig = configStore.getConfig() } catch (_: Exception) {} }
            AiProfileConfig.defaultConfig() 
        }
        
        var activeSupps: List<AiSuppressionManager.SuppressedRecommendation> = emptyList()
        try {
            val pluginObj = pluginBase!!
            val f = pluginObj::class.java.getDeclaredField("suppressionManager")
            f.isAccessible = true
            val mgr = f.get(pluginObj) as? app.gmaaps.profile.ai.AiSuppressionManager
            activeSupps = mgr?.getActiveSuppressions()?.filter { it.isActive(System.currentTimeMillis()) } ?: emptyList()
        } catch (_: Exception) {}

        if (activeSupps.isNotEmpty()) {
            val expiresAt = activeSupps.first().expiresAtMillis()
            _uiState.value = AiChatUiState.TimerInfo((expiresAt - System.currentTimeMillis()).toDouble()/3_600_000.0, true, expiresAt, lastManualAnalysisTime)
        } else if (lastManualAnalysisTime != null) {
            val hrsSince = (System.currentTimeMillis()-lastManualAnalysisTime!!.toDouble())/3_600_000.0
            _uiState.value = AiChatUiState.TimerInfo(config.updateIntervalHours.toDouble() - hrsSince, false, null, lastManualAnalysisTime)
        } else { 
            val hoursUntilNext = config.updateIntervalHours.toDouble()
            _uiState.value = AiChatUiState.TimerInfo(hoursUntilNext, false, null, null)
        }
    }

    fun testConnection() { 
        viewModelScope.launch { 
            try { 
                cachedConfig = configStore.getConfig() 
                val c = cachedConfig ?: AiProfileConfig.defaultConfig()
                if (c.apiUrl.isNotBlank()) {
                    testConnectionInternal(c)
                } else {
                    _uiState.value = AiChatUiState.TimerInfo(c.updateIntervalHours.toDouble(), false, null, lastManualAnalysisTime)
                } 
            } catch (_: Exception) {} 
        } 
    }
    
    private suspend fun loadInitialInfo() { 
        try { 
            cachedConfig = configStore.getConfig() 
            val c = cachedConfig ?: AiProfileConfig.defaultConfig()
            if (c.apiUrl.isNotBlank()) {
                testConnectionInternal(c)
            } else {
                _uiState.value = AiChatUiState.TimerInfo(c.updateIntervalHours.toDouble(), false, null, lastManualAnalysisTime)
            }
        } catch (_: Exception) {} 
    }

    fun forceAnalyze() {
        viewModelScope.launch {
            lastManualAnalysisTime = System.currentTimeMillis()
            try {
                val config = cachedConfig ?: run { 
                    cachedConfig = configStore.getConfig()
                    cachedConfig ?: AiProfileConfig.defaultConfig()
                }
                
                val pers = persistence
                if (pers == null) {
                    _uiState.value = AiChatUiState.AnalysisResult(false, "Persistence not available", null)
                    return@launch
                }

                val aggregator = DataAggregator(pers)
                val agg = aggregator.collectAnalysisData(config)
                val anom = OutlierDetector(pers).detectAnomalies(config)
                
                if (config.apiUrl.isNotBlank() && config.apiKey.isNotBlank()) {
                    _uiState.value = AiChatUiState.CheckingConnection
                    try {
                        val rec = aiApiClient.generateRecommendation(config, agg, anom)
                        if (rec != null && !rec.isNoChange()) {
                            _uiState.value = AiChatUiState.AnalysisResult(true, "AI: izmeneniya", config.analysisDays, agg.avgGlucose, agg.tirPercent.toFloat(), agg.tbrPercent.toFloat(), agg.cvPercent.toFloat(), 1, rec.isfShiftPercent, rec.basalShiftPercent, rec.confidence)
                            _uiState.value = AiChatUiState.Recommendation(rec.isfShiftPercent, rec.basalShiftPercent, rec.confidence, "AI: ")
                        } else { 
                            _uiState.value = AiChatUiState.AnalysisResult(true, "AI: v norme", config.analysisDays, agg.avgGlucose, agg.tirPercent.toFloat(), agg.tbrPercent.toFloat(), agg.cvPercent.toFloat()) 
                        }
                    } catch (e: Exception) { _uiState.value = AiChatUiState.AnalysisResult(false, "AI error: ${e.message}", null) }
                } else {
                    try {
                        val rec = aiApiClient.generateRecommendation(config, agg, anom)
                        if (rec != null && !rec.isNoChange()) {
                            _uiState.value = AiChatUiState.AnalysisResult(true, "AI: izmeneniya", config.analysisDays, agg.avgGlucose, agg.tirPercent.toFloat(), agg.tbrPercent.toFloat(), agg.cvPercent.toFloat(), 1, rec.isfShiftPercent, rec.basalShiftPercent, rec.confidence)
                            _uiState.value = AiChatUiState.Recommendation(rec.isfShiftPercent, rec.basalShiftPercent, rec.confidence, "AI: ")
                        } else { 
                            _uiState.value = AiChatUiState.AnalysisResult(true, "AI: v norme", config.analysisDays, agg.avgGlucose, agg.tirPercent.toFloat(), agg.tbrPercent.toFloat(), agg.cvPercent.toFloat()) 
                        }
                    } catch (e: Exception) { _uiState.value = AiChatUiState.AnalysisResult(false, "Local error: ${e.message}", null) }
                }

                val hRec = LocalHeuristicFallback().analyze(agg, anom, config)
                if (hRec != null && !hRec.isNoChange()) {
                    _uiState.value = AiChatUiState.AnalysisResult(true, "Lok: izmeneniya", config.analysisDays, agg.avgGlucose, agg.tirPercent.toFloat(), agg.tbrPercent.toFloat(), agg.cvPercent.toFloat(), 1, hRec.isfShiftPercent, hRec.basalShiftPercent, hRec.confidence ?: 0.85f)
                    _uiState.value = AiChatUiState.Recommendation(hRec.isfShiftPercent, hRec.basalShiftPercent, hRec.confidence ?: 0.85f, "Lok: ")
                } else {
                    _uiState.value = AiChatUiState.AnalysisResult(true, "Lok: v norme", config.analysisDays, agg.avgGlucose, agg.tirPercent.toFloat(), agg.tbrPercent.toFloat(), agg.cvPercent.toFloat())
                }
            } catch (e: Exception) { _uiState.value = AiChatUiState.AnalysisResult(false, "Analyze error", null) }
        }
    }

    fun applyRecommendation(suppressDays: Int) {
        val cur = _uiState.value as? AiChatUiState.AnalysisResult ?: return
        if (cur.isfChangePercent == null && cur.basalChangePercent == null) return
        viewModelScope.launch { 
            try { 
                (pluginBase as? app.gmaaps.profile.ai.AiProfilePlugin)?.applyAndSuppress(cur.isfChangePercent ?: 0f, cur.basalChangePercent ?: 0f, suppressDays)
                _uiState.value = AiChatUiState.UserAction(true, "Applied - ${suppressDays}d", suppressDays) 
            } catch (e: Exception) { _uiState.value = AiChatUiState.UserAction(false, "Apply err: ${e.message}") } 
        }
    }

    fun rejectRecommendation() {
        val cur = _uiState.value as? AiChatUiState.AnalysisResult ?: return
        viewModelScope.launch { 
            try { 
                (pluginBase as? app.gmaaps.profile.ai.AiProfilePlugin)?.applyAndSuppress(cur.isfChangePercent ?: 0f, cur.basalChangePercent ?: 0f, 7)
                _uiState.value = AiChatUiState.UserAction(false, "Rejected - 7d", 7) 
            } catch (e: Exception) { _uiState.value = AiChatUiState.UserAction(false, "Reject err: ${e.message}") } 
        }
    }

    fun resetToDefaults() { 
        viewModelScope.launch { 
            try { 
                configStore.resetCache()
                cachedConfig = null
                lastManualAnalysisTime = null
                _uiState.value = AiChatUiState.AnalysisResult(true, "Reset OK", null)
                val c = try { configStore.getConfig().also { cachedConfig = it } } catch (_: Exception) { AiProfileConfig.defaultConfig() }
                if (c.apiUrl.isNotBlank()) testConnectionInternal(c) 
                else _uiState.value = AiChatUiState.TimerInfo(c.updateIntervalHours.toDouble(), false, null, null)
            } catch (e: Exception) { _uiState.value = AiChatUiState.AnalysisResult(false, "Reset err", null) } 
        } 
    }

    fun switchActiveProfile() { 
        viewModelScope.launch { 
            try { 
                val cur = cachedConfig?.activeProfile ?: "Default"
                val next = when (cur) {
                    "Default" -> "Basal-Heavy"
                    "Basal-Heavy" -> "ISF-Sensitive"
                    else -> "Default"
                }
                (cachedConfig ?: AiProfileConfig.defaultConfig()).let { configStore.updateConfig(it.copy(activeProfile = next)) }
                cachedConfig = null
                _uiState.value = AiChatUiState.AnalysisResult(true, "Switch: $next") 
            } catch (e: Exception) { _uiState.value = AiChatUiState.UserAction(false, "Switch err") } 
        } 
    }

    fun toggleProfileAutoApprove(enabled: Boolean) { 
        viewModelScope.launch { try { (cachedConfig ?: AiProfileConfig.defaultConfig()).let { configStore.updateConfig(it.copy(profileAutoApprove = enabled)) } } catch (_: Exception) {} } 
    }
    
    fun updateProfileSwitchInterval(minutes: Int) { 
        viewModelScope.launch { try { (cachedConfig ?: AiProfileConfig.defaultConfig()).let { configStore.updateConfig(it.copy(profileSwitchIntervalMinutes = minutes)) } } catch (_: Exception) {} } 
    }

    private fun testConnectionInternal(config: AiProfileConfig) {
        viewModelScope.launch { 
            _uiState.value = AiChatUiState.CheckingConnection
            val r = aiApiClient.testConnection(config)
            _uiState.value = when (r) {
                is TestResult.Success -> {
                    lastSuccessfulConnectionUrl = config.apiUrl
                    AiChatUiState.ConnectionResult(true, "Connected", config.apiUrl)
                }
                is TestResult.Failure -> 
                    AiChatUiState.ConnectionResult(false, "${r.errorMessage} - local", config.apiUrl)
                else -> 
                    AiChatUiState.ConnectionResult(false, "Test failed")
            }
        }
    }
}