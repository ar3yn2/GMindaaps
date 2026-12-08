# AAPS 4.0 AI Module — Documentation (Updated 2026-11-20)

## 1. ARCHITECTURE OVERVIEW

### Core Files (implementation/src/commonMain/kotlin/app/gmaaps/profile/ai/)
- AiApiClient.kt          - Interface: generateRecommendation, sendAnalysisRequest, testConnection
- AiProfileConfig.kt      - Config: aggressiveness, API URL/key, analysis params  
- DataAggregator.kt       - Collects BG/bolus/carbs from PersistenceLayer -> AnalysisResult
- OutlierDetector.kt      - Spike detection grouped by day with anomaly classification
- LocalHeuristicFallback  - Offline heuristic when no API configured (checks TBR/TIR/CV%)
- ProfileRecommendation   - Result: ISF shift%, basal shift%, confidence, reason
- AnalysisResult          - Stats: avg/median BG, CV%, TIR/TAR/TBR, A1c estimate

### HTTP Client (implementation/src/jvmSharedMain/kotlin/app/aaps/profile/ai/)
- AiHttpClient.kt         - Ktor+CIO implementation. POST to API URL with JSON payload

### UI (ui/src/commonMain/kotlin/app/gmaaps/)
- uicompose/ai/AiChatViewModel.kt  - State machine: Idle -> CheckingConnection -> ConnectionResult -> AnalysisResult -> Recommendation
- uicompose/ai/AiChatScreen.kt     - Chat UI with connection status, analysis cards, recommendation apply/reject
- ui/compose/preferences/AllPreferencesScreen.kt  - Displays AI settings via addPreferenceContent(aiSettings)
- ui/search/BuiltInSearchables.kt   - aiSettings grouping all preference keys in one screen

### DI (app/src/main/kotlin/app/gmaaps/di/metro/)
- AiProfileBindings.kt      - Metro bindings: configStore, httpClient, plugin; plugin ID=42

## 2. API CONNECTION FLOW

1. User opens AI Chat screen -> AiChatViewModel.init() calls loadInitialInfo()
2. If apiUrl is blank: shows "Using local heuristic analysis (API URL not configured)" (green)
3. If apiUrl exists: testConnectionInternal(config) runs async
4. AiHttpClient tries 3 endpoints in order: exact URL, /api/v1/models/, /api/v1
5. On success -> ConnectionResult(connected=true, message="Connected to AI API") 
6. On failure -> ConnectionResult(connected=false, message="{error} - switching to local heuristic")

## 3. ANALYSIS FLOW (forceAnalyze)

When user clicks "Analyze Now":
1. DataAggregator collects BG/bolus/carbs data from PersistenceLayer for analysisDays period
2. Computes: avg/median glucose, CV%, TIR/TAR/TBR, A1c estimate  
3. If API URL configured: AiHttpClient sends POST with JSON payload -> AI returns recommendation
4. If no API or API fails: LocalHeuristicFallback analyzes TBR>T20% -> reduce ISF, TIR<70+CV>40% -> adjust basal
5. Results displayed as AnalysisResult card + optional Recommendation card

## 4. AGGRESSIVENESS LEVELS

| Level      | Max ISF Shift | Max Basal Shift | Min Confidence | Max Spikes/Day |
|------------|---------------|-----------------|----------------|----------------|
| CALM       | 5%            | 5%              | 0.90           | 1              |
| MODERATE   | 15%           | 10%             | 0.75           | 2              |
| AGGRESSIVE | 25%           | 20%             | 0.60           | 4              |

## 5. OLED DARK MODE

Settings -> General -> OLED Dark Mode toggle
When enabled + dark mode active: surface color = Color(0xFF000000) true black for OLED displays

## 6. RECENT FIXES (2026-11-20)

Fixed: Syntax error [char]10 in testConnectionInternal, orphan code in rejectRecommendation, duplicate AiChatUiState class definition, hardcoded recommendation values (-15%, +10%) replaced with real data from AnalysisResult, when-to-if-else conversion for TestResult multiplatform compatibility
Working: API connection status display, no-recommendations message, OLED mode, AI settings single screen in preferences

## 7. BUILD OUTPUT

APK: app/build/outputs/apk/full/debug/app-full-debug.apk (225 MB)
