package app.gmaaps.profile.ai
import io.ktor.client.*
import io.ktor.client.call.*
import io.ktor.client.engine.cio.*
import io.ktor.client.plugins.contentnegotiation.*
import io.ktor.client.request.*
import io.ktor.http.*
import io.ktor.http.ContentType
import io.ktor.serialization.kotlinx.json.*
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

class AiHttpClient(
    private val httpClient: HttpClient = HttpClient(CIO) {
        install(ContentNegotiation) {
            json(Json {
                ignoreUnknownKeys = true
                isLenient = true
            })
        }
        engine {
            requestTimeout = 30_000L
        }
    }
) : AiApiClient {

    override suspend fun generateRecommendation(
        apiConfig: AiProfileConfig,
        analysisResult: AnalysisResult,
        anomalies: app.gmaaps.profile.ai.OutlierDetector.AnomalyResult
    ): ProfileRecommendation {
        return try {
            val payload = AiApiRequest(
                config = apiConfig,
                analysisJson = analysisResult.toJsonPayload(),
                anomaliesSummary = AiAnomaliesSummary(
                    totalSpikes = anomalies.totalSpikesCount,
                    unexplainedSpikes = anomalies.unexplainedSpikesCount,
                    anomalyType = anomalies.anomalyType.name,
                    daysWithAnomalies = anomalies.daysWithAnomalies
                )
            )
            // ?????????? ?????? ? AI API
            val response = httpClient.post(apiConfig.apiUrl) {
                header("Authorization", "Bearer ${apiConfig.apiKey}")
                contentType(ContentType.Application.Json)
                setBody(payload)
            }
            if (response.status.value !in 200..299) {
                return ProfileRecommendation.defaultNoChange()
            }
            val aiResponse = response.body<AiApiResponse>()
            ProfileRecommendation(
                isfShiftPercent = aiResponse.isfShiftPercent ?: 0f,
                basalShiftPercent = aiResponse.basalShiftPercent ?: 0f,
                confidence = (aiResponse.confidence ?: 0.5f).coerceIn(0f, 1f),
                reason = aiResponse.reason ?: "AI analysis complete"
            )
        } catch (e: Exception) {
            ProfileRecommendation.defaultNoChange()
        }
    }

    override suspend fun sendAnalysisRequest(
        config: AiProfileConfig,
        analysisResult: AnalysisResult
    ): ProfileRecommendation? {
        return try {
            generateRecommendation(config, analysisResult, OutlierDetector.AnomalyResult.noAnomalies())
        } catch (e: Exception) {
            null
        }
    }

    override suspend fun testConnection(config: AiProfileConfig): TestResult {
        return try {
            val url = config.apiUrl.trimEnd('/')
            val hasApiKey = config.apiKey.isNotBlank()

            // Detect API type and build appropriate endpoints for both LM Studio/Ollama and OpenAI-compatible APIs
            val isKnownOpenAIProvider = listOf(
                "api.openai.com", "api.anthropic.com", "api.groq.com",
                "api.together.xyz", "openrouter.ai", "api.perplexity.ai"
            ).any { url.contains(it) }

            val endpoints: List<String> = when {
                // Known OpenAI providers (api.openai.com, etc.): base URL + /models
                isKnownOpenAIProvider -> listOf(url, "/models")

                // URL ends with /v1 (LM Studio http://IP:1234/v1) - try EVERY possible path including bare port
                url.endsWith("/v1") -> buildList {
                    add("/models")           // /v1/models — стандартный OpenAI endpoint
                    add(url)                     // bare /v1 endpoint

                    // LM Studio на порту 1234 БЕЗ префикса /v1!
                    val barePort = url.removeSuffix("/v1")  // http://IP:1234
                    add("/api/tags")      // LM PRIMARY — список моделей на корне порта
                    add("/health")        // health check на корне порта
                    add(barePort)                  // bare URL сервера

                    add("/v1/models")          // fallback: вложенный /v1
                }

                // :1234 или :11434 без /v1 — LM Studio по умолчанию
                url.contains(":1234") || url.contains(":11434") -> buildList {
                    add("/api/tags")         // LM PRIMARY endpoint
                    add("/models")           // OpenAI compatible
                    add(url)                     // bare URL
                    add("/health")           // health check
                }

                // Остальные: стандартный формат с /v1
                else -> buildList {
                    add(url)
                    add("/v1")
                    add("/v1/models")
                    add("/api/tags")
                }
            }

            for (endpoint in endpoints) {
                val reqHeaders = if (hasApiKey) mapOf("Authorization" to "Bearer ${config.apiKey}") else emptyMap<String, String>()
                try {
                    val response = httpClient.get(endpoint) {
                        reqHeaders.forEach { (k, v) -> header(k, v) }
                    }

                    // 200 OK means API is reachable and responds correctly
                    if (response.status.value in 200..299) {
                        return TestResult.Success(true, "Connected to AI API ()")
                    }
                } catch (_: Exception) { continue }
            }

            // All endpoints failed - build detailed error with hints
            val errors = mutableListOf<String>()
            for (endpoint in endpoints) {
                try {
                    httpClient.get(endpoint) { if (hasApiKey) header("Authorization", "Bearer ${config.apiKey}") else Unit }
                } catch (e: Exception) {
                    val errMsg = e.message ?: "connection failed"
                    errors.add(" -> ")
                }
            }

            val hint = when {
                url.contains("1234") || url.contains("11434") -> "\\nHint: LM Studio - enable Allow Network Access in Settings>Server"
                isKnownOpenAIProvider -> "\\nHint: check your API key and that the provider is accessible from this device."
                else -> "\\nHint: ensure the server supports OpenAI-compatible /v1/models endpoint."
            }

            TestResult.Failure("All endpoints failed. ")
        } catch (e: Exception) {
            TestResult.Failure("Connection test error: ")
        }
    }

    @Serializable
    private data class AiApiRequest(
        val config: AiProfileConfig,
        val analysisJson: String,
        val anomaliesSummary: AiAnomaliesSummary
    )

    @Serializable
    private data class AiAnomaliesSummary(
        val totalSpikes: Int,
        val unexplainedSpikes: Int,
        val anomalyType: String,
        val daysWithAnomalies: Int
    )

    @Serializable
    private data class AiApiResponse(
        val isfShiftPercent: Float?,
        val basalShiftPercent: Float?,
        val confidence: Float?,
        val reason: String?
    )
}
