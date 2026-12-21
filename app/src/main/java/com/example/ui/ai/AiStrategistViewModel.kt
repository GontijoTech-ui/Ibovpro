package com.example.ui.ai

import android.app.Application
import android.util.Log
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.BuildConfig
import com.example.data.lastAppCheckInitStatus
import com.example.data.local.AiAnalysisEntity
import com.example.data.local.AppDatabase
import com.example.data.model.OptionsStrategyResponse
import com.example.data.model.StrategyItem
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.appcheck.FirebaseAppCheck
import com.google.firebase.ai.type.QuotaExceededException
import com.google.firebase.ai.type.RequestTimeoutException
import com.google.firebase.ai.type.Schema
import com.google.firebase.ai.type.ServerException
import com.google.firebase.ai.type.ThinkingLevel
import com.google.firebase.ai.type.UnknownException
import com.google.firebase.ai.type.generationConfig
import com.google.firebase.ai.type.thinkingConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withTimeout
import kotlinx.coroutines.withTimeoutOrNull
import org.json.JSONArray
import org.json.JSONObject
import java.io.IOException
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.coroutines.resume

private const val TAG = "AiStrategistViewModel"
private const val PRIMARY_TIMEOUT_MS = 25_000L
private const val FALLBACK_TIMEOUT_MS = 35_000L

private val TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:429|503|504)\\b")
private val NON_TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:400|401|403)\\b")
private val TRANSIENT_SERVER_ERROR_PHRASES = listOf(
    "unavailable", "overloaded", "high demand", "resource exhausted",
    "resource_exhausted", "quota", "rate limit", "too many requests", "deadline exceeded"
)

sealed interface AiUiState {
    data object Idle : AiUiState
    data object Loading : AiUiState
    data class Success(
        val data: OptionsStrategyResponse,
        val savedLabel: String? = null
    ) : AiUiState
    data class Error(val message: String) : AiUiState
}

class AiStrategistViewModel(application: Application) : AndroidViewModel(application) {

    private val aiAnalysisDao = AppDatabase.getDatabase(application).aiAnalysisDao()
    private val ptBrLocale = Locale.forLanguageTag("pt-BR")

    private val _isHistoryLoaded = MutableStateFlow(false)
    val isHistoryLoaded: StateFlow<Boolean> = _isHistoryLoaded.asStateFlow()

    val savedAnalyses: StateFlow<List<AiAnalysisEntity>> = aiAnalysisDao.getAllAnalyses()
        .onEach { _isHistoryLoaded.value = true }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )

    private var generationJob: Job? = null

    private val optionsSchema = Schema.obj(
        properties = mapOf(
            "ticker" to Schema.string(description = "Ticker da ação na B3"),
            "currentPrice" to Schema.double(description = "Preço atual da ação"),
            "volatility" to Schema.double(description = "Volatilidade histórica em percentual"),
            "relevantFactsSummary" to Schema.string(description = "Diagnóstico executivo estilo consultor financeiro: cenário da empresa e setor na B3, fatos relevantes recentes, leitura de risco/volatilidade e avaliação direta da posição do usuário na carteira (lucro/prejuízo, preço médio, peso e diversificação). Entre 5 e 8 frases claras e objetivas."),
            "strategies" to Schema.array(
                items = Schema.obj(
                    properties = mapOf(
                        "horizon" to Schema.string(description = "Horizonte: Curto Prazo, Médio Prazo ou Longo Prazo"),
                        "strategyName" to Schema.string(description = "Nome claro da estratégia simples à vista (ex: Realização Parcial de Lucro, Compra Gradual no Fracionário, Manutenção com Stop de Proteção)"),
                        "optionType" to Schema.string(description = "Ação recomendada: COMPRA, VENDA ou AGUARDAR"),
                        "strikePrice" to Schema.double(description = "Preço de referência ou faixa sugerida de entrada/saída em reais"),
                        "expiration" to Schema.string(description = "Prazo estimado para acompanhar a operação (ex: 1 a 5 dias, 2 a 6 semanas, 6 a 12 meses)"),
                        "estimatedCostOrCredit" to Schema.string(description = "Sugestão prática de stop loss/gain, lote fracionário ou ajuste de posição na carteira"),
                        "maxGain" to Schema.string(description = "Objetivo de retorno estimado em reais ou percentual e gatilho"),
                        "maxLoss" to Schema.string(description = "Risco estimado / limite de perda e proteção sugerida"),
                        "educationalRationale" to Schema.string(description = "Parecer elaborado estilo consultor financeiro pessoal (4 a 6 frases): explique o porquê da recomendação, impacto no preço médio e na concentração da carteira, cenário de confirmação, cenário de invalidação e o que monitorar. Sem jargões de opções ou derivativos."),
                        "riskLevel" to Schema.string(description = "Baixo, Moderado ou Alto")
                    )
                ),
                description = "Exatamente 3 planos elaborados e simples de compra e venda à vista: Curto Prazo, Médio Prazo e Longo Prazo"
            )
        )
    )

    private fun createModel(level: ThinkingLevel): GenerativeModel =
        Firebase.ai.generativeModel(
            modelName = if (level == ThinkingLevel.LOW) "gemini-4-hydrogen" else "gemini-3.5-flash-lite",
            generationConfig = generationConfig {
                responseMimeType = "application/json"
                responseSchema = optionsSchema
                maxOutputTokens = 8192
                thinkingConfig = thinkingConfig {
                    thinkingLevel = level
                }
            }
        )

    private val primaryModel by lazy { createModel(ThinkingLevel.LOW) }
    private val fallbackModel by lazy { createModel(ThinkingLevel.MINIMAL) }

    private val _uiState = MutableStateFlow<AiUiState>(AiUiState.Idle)
    val uiState: StateFlow<AiUiState> = _uiState.asStateFlow()

    fun todayDateKey(): String =
        SimpleDateFormat("yyyy-MM-dd", ptBrLocale).format(Date())

    fun formatSavedLabel(entity: AiAnalysisEntity): String {
        return if (entity.dateKey == todayDateKey()) {
            "Salva hoje às ${entity.timeLabel}"
        } else {
            val parts = entity.dateKey.split("-")
            val brDate = if (parts.size == 3) "${parts[2]}/${parts[1]}" else entity.dateKey
            "Salva em $brDate às ${entity.timeLabel}"
        }
    }

    private fun serializeStrategies(strategies: List<StrategyItem>): String {
        val array = JSONArray()
        strategies.forEach { item ->
            array.put(
                JSONObject().apply {
                    put("horizon", item.horizon)
                    put("strategyName", item.strategyName)
                    put("optionType", item.optionType)
                    put("strikePrice", item.strikePrice)
                    put("expiration", item.expiration)
                    put("estimatedCostOrCredit", item.estimatedCostOrCredit)
                    put("maxGain", item.maxGain)
                    put("maxLoss", item.maxLoss)
                    put("educationalRationale", item.educationalRationale)
                    put("riskLevel", item.riskLevel)
                }
            )
        }
        return array.toString()
    }

    private fun deserializeStrategies(jsonStr: String, fallbackPrice: Double): List<StrategyItem> {
        return try {
            val array = JSONArray(jsonStr)
            (0 until array.length()).map { i ->
                val sObj = array.getJSONObject(i)
                StrategyItem(
                    horizon = sObj.optString("horizon", "Médio Prazo"),
                    strategyName = sObj.optString("strategyName", "Plano Simples"),
                    optionType = sObj.optString("optionType", "AGUARDAR"),
                    strikePrice = sObj.optDouble("strikePrice", fallbackPrice),
                    expiration = sObj.optString("expiration", "2 a 6 semanas"),
                    estimatedCostOrCredit = sObj.optString("estimatedCostOrCredit", "Mercado fracionário"),
                    maxGain = sObj.optString("maxGain", "Acompanhar evolução"),
                    maxLoss = sObj.optString("maxLoss", "Definir stop loss"),
                    educationalRationale = sObj.optString("educationalRationale", ""),
                    riskLevel = sObj.optString("riskLevel", "Moderado")
                )
            }
        } catch (e: Exception) {
            Log.e(TAG, "Failed to deserialize saved strategies", e)
            emptyList()
        }
    }

    fun loadSavedAnalysis(entity: AiAnalysisEntity) {
        generationJob?.cancel()
        val strategies = deserializeStrategies(entity.strategiesJson, entity.currentPrice)
        if (strategies.isEmpty()) {
            _uiState.value = AiUiState.Error("Não foi possível abrir esta análise salva.")
            return
        }
        _uiState.value = AiUiState.Success(
            data = OptionsStrategyResponse(
                ticker = entity.ticker,
                currentPrice = entity.currentPrice,
                volatility = entity.volatility,
                relevantFactsSummary = entity.relevantFactsSummary,
                strategies = strategies
            ),
            savedLabel = formatSavedLabel(entity)
        )
    }

    fun deleteSavedAnalysis(id: Long) {
        viewModelScope.launch {
            aiAnalysisDao.deleteAnalysis(id)
        }
    }

    private sealed interface AppCheckProbeResult {
        data class Ready(val info: String) : AppCheckProbeResult
        data class Failed(val errorMessage: String) : AppCheckProbeResult
    }

    private suspend fun probeAppCheckTokenStatus(): AppCheckProbeResult {
        val result = withTimeoutOrNull(8_000L) {
            suspendCancellableCoroutine<AppCheckProbeResult> { cont ->
                try {
                    FirebaseAppCheck.getInstance().getAppCheckToken(false)
                        .addOnSuccessListener { token ->
                            if (cont.isActive) {
                                cont.resume(
                                    AppCheckProbeResult.Ready(
                                        "Token obtido (len=${token.token.length}, exp=${token.expireTimeMillis})"
                                    )
                                )
                            }
                        }
                        .addOnFailureListener { err ->
                            if (cont.isActive) {
                                cont.resume(AppCheckProbeResult.Failed(extractDiagnosticMessage(err)))
                            }
                        }
                } catch (err: Exception) {
                    if (cont.isActive) {
                        cont.resume(AppCheckProbeResult.Failed(extractDiagnosticMessage(err)))
                    }
                }
            }
        }
        return result ?: AppCheckProbeResult.Failed("Timeout (8s) ao obter token App Check")
    }

    private fun extractDiagnosticMessage(e: Throwable): String {
        val cause = e.cause
        val causeDetail = cause?.let { "${it.javaClass.simpleName}: ${it.message.orEmpty()}" }
        return buildString {
            append(e.localizedMessage ?: e.javaClass.simpleName)
            if (!causeDetail.isNullOrBlank() && causeDetail != e.localizedMessage) {
                append(" (")
                append(causeDetail.trim())
                append(")")
            }
        }
    }

    private fun isNonTransientMessage(message: String): Boolean {
        val lower = message.lowercase()
        return "app check" in lower ||
            "api key" in lower ||
            NON_TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(lower)
    }

    private fun isTransientAiFailure(e: Exception): Boolean {
        if (e is RequestTimeoutException || e is QuotaExceededException) return true
        if (e is ServerException) {
            val message = e.message.orEmpty().lowercase()
            if (isNonTransientMessage(message)) return false
            return TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message) ||
                TRANSIENT_SERVER_ERROR_PHRASES.any { it in message }
        }
        if (e is UnknownException) {
            val combinedMessage = "${e.message.orEmpty()} ${e.cause?.message.orEmpty()}"
            if (isNonTransientMessage(combinedMessage)) return false
            val cause = e.cause
            return cause is IOException ||
                cause is TimeoutCancellationException ||
                TRANSIENT_SERVER_ERROR_PHRASES.any { it in combinedMessage.lowercase() } ||
                TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(combinedMessage)
        }
        return false
    }

    private suspend fun requestJson(model: GenerativeModel, prompt: String): String {
        return try {
            val buffer = StringBuilder()
            model.generateContentStream(prompt).collect { chunk ->
                val delta = chunk.text
                if (!delta.isNullOrEmpty()) {
                    buffer.append(delta)
                }
            }
            buffer.toString()
        } catch (e: CancellationException) {
            throw e
        } catch (e: UnknownException) {
            currentCoroutineContext().ensureActive()
            val combinedMessage = "${e.message.orEmpty()} ${e.cause?.message.orEmpty()}"
            if (isNonTransientMessage(combinedMessage)) {
                throw e
            }
            Log.w(
                TAG,
                "Streaming failed with UnknownException (${extractDiagnosticMessage(e)}); retrying with generateContent",
                e
            )
            // Unary generateContent avoids SSE framing issues and surfaces clearer HTTP/SDK errors if backend rejects.
            model.generateContent(prompt).text.orEmpty()
        }
    }

    private suspend fun <T> runWithFallback(block: suspend (GenerativeModel) -> T): T {
        try {
            return withTimeout(PRIMARY_TIMEOUT_MS) { block(primaryModel) }
        } catch (e: TimeoutCancellationException) {
            currentCoroutineContext().ensureActive()
            Log.w(TAG, "Primary model timed out; falling back", e)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (!isTransientAiFailure(e)) throw e
            Log.w(TAG, "Primary model hit transient error (${extractDiagnosticMessage(e)}); falling back", e)
        }
        return withTimeout(FALLBACK_TIMEOUT_MS) { block(fallbackModel) }
    }

    fun generateStrategies(
        ticker: String,
        currentPrice: Double,
        volatility: Double,
        companyName: String,
        portfolioContext: String = ""
    ) {
        generationJob?.cancel()
        generationJob = viewModelScope.launch {
            _uiState.value = AiUiState.Loading
            try {
                // Single pre-flight check surfaces the very first App Check error before Firebase AI triggers a retry/cooldown.
                val appCheckStatus = probeAppCheckTokenStatus()
                if (appCheckStatus is AppCheckProbeResult.Failed) {
                    Log.e(TAG, "App Check pre-flight failed: ${appCheckStatus.errorMessage}")
                    val hint = if ("too many attempts" in appCheckStatus.errorMessage.lowercase()) {
                        "\n\nDica: o SDK do Firebase bloqueia novas tentativas temporariamente após falhas 400/403. " +
                            "Faça Forçar parada + Limpar dados no app antes de testar de novo."
                    } else {
                        ""
                    }
                    _uiState.value = AiUiState.Error(
                        "Falha na verificação de segurança (Firebase App Check).\n\n" +
                            "Erro real: ${appCheckStatus.errorMessage}\n" +
                            "Modo: debug=${BuildConfig.DEBUG} | $lastAppCheckInitStatus$hint"
                    )
                    return@launch
                }

                val portfolioBlock = if (portfolioContext.isNotBlank()) {
                    """
                    CONTEXTO REAL DA CARTEIRA DO INVESTIDOR (considere obrigatoriamente na análise):
                    $portfolioContext
                    """.trimIndent()
                } else {
                    "CONTEXTO DA CARTEIRA: O investidor ainda não informou posições abertas."
                }

                val prompt = """
                    Atue como um consultor financeiro pessoal sênior (estilo assessoria de investimentos / planejador patrimonial) analisando ações da B3 para uso pessoal.
                    O investidor faz APENAS compra e venda normal de ações à vista (lote padrão ou mercado fracionário).
                    NÃO sugira opções (Calls/Puts), strangle, travas, collar, venda a descoberto, day trade alavancado ou derivativos.

                    Ativo analisado: $ticker ($companyName)
                    Cotação atual: R$ $currentPrice
                    Volatilidade histórica (1 mês anualizada): $volatility%

                    $portfolioBlock

                    Entregue uma análise bem elaborada, clara, honesta e consultiva (sem prometer ganhos garantidos):
                    1. No campo relevantFactsSummary: faça um diagnóstico executivo (5 a 8 frases) cobrindo fundamentos/setor, fatos relevantes recentes na B3, momento de risco/volatilidade e avaliação direta de como este ativo conversa com a carteira atual do usuário (ex.: se já está no lucro/prejuízo frente ao preço médio, se há concentração excessiva ou oportunidade de diversificação).
                    2. Monte exatamente 3 planos práticos de compra e venda à vista:
                       - Curto Prazo (decisão tática para os próximos dias)
                       - Médio Prazo (acompanhamento de tendência / swing trade simples)
                       - Longo Prazo (visão patrimonial, preço médio, manutenção ou realização parcial)

                    Para cada plano, informe:
                    - Ação clara: COMPRA, VENDA ou AGUARDAR
                    - Preço de referência (entrada/saída/alvo)
                    - Prazo estimado
                    - Sugestão prática de stop loss/gain, lote fracionário ou ajuste gradual de posição
                    - Objetivo de retorno e risco máximo/proteção
                    - educationalRationale: parecer detalhado estilo consultor financeiro (4 a 6 frases) explicando o racional, o impacto direto no preço médio e peso da carteira, o que confirma o cenário, o que invalida e os próximos pontos de atenção (balanços, dividendos, juros, dólar ou commodities conforme o setor).

                    Retorne estritamente em JSON válido conforme o schema.
                """.trimIndent()

                val jsonString = runWithFallback { model ->
                    requestJson(model, prompt)
                }

                if (jsonString.isBlank()) {
                    _uiState.value = AiUiState.Error("A IA retornou uma resposta vazia. Tente novamente.")
                    return@launch
                }

                val json = JSONObject(jsonString)
                val resTicker = json.optString("ticker", ticker)
                val resPrice = json.optDouble("currentPrice", currentPrice)
                val resVol = json.optDouble("volatility", volatility)
                val summary = json.optString("relevantFactsSummary", "Resumo analisado para $ticker.")

                val strategiesArray = json.optJSONArray("strategies")
                if (strategiesArray == null || strategiesArray.length() == 0) {
                    _uiState.value = AiUiState.Error("A IA não retornou planos válidos. Tente novamente.")
                    return@launch
                }

                val strategiesList = mutableListOf<StrategyItem>()
                for (i in 0 until strategiesArray.length()) {
                    val sObj = strategiesArray.getJSONObject(i)
                    strategiesList.add(
                        StrategyItem(
                            horizon = sObj.optString("horizon", "Médio Prazo"),
                            strategyName = sObj.optString("strategyName", "Plano Simples"),
                            optionType = sObj.optString("optionType", "AGUARDAR"),
                            strikePrice = sObj.optDouble("strikePrice", currentPrice),
                            expiration = sObj.optString("expiration", "2 a 6 semanas"),
                            estimatedCostOrCredit = sObj.optString("estimatedCostOrCredit", "Mercado fracionário"),
                            maxGain = sObj.optString("maxGain", "Acompanhar evolução"),
                            maxLoss = sObj.optString("maxLoss", "Definir stop loss"),
                            educationalRationale = sObj.optString("educationalRationale", "Análise simples baseada no preço e volatilidade atuais."),
                            riskLevel = sObj.optString("riskLevel", "Moderado")
                        )
                    )
                }

                val response = OptionsStrategyResponse(
                    ticker = resTicker,
                    currentPrice = resPrice,
                    volatility = resVol,
                    relevantFactsSummary = summary,
                    strategies = strategiesList
                )

                val now = Date()
                val dateKey = SimpleDateFormat("yyyy-MM-dd", ptBrLocale).format(now)
                val timeLabel = SimpleDateFormat("HH:mm", ptBrLocale).format(now)
                val entity = AiAnalysisEntity(
                    ticker = resTicker.trim().uppercase(Locale.ROOT),
                    companyName = companyName,
                    dateKey = dateKey,
                    timeLabel = timeLabel,
                    createdAtMillis = now.time,
                    currentPrice = resPrice,
                    volatility = resVol,
                    relevantFactsSummary = summary,
                    strategiesJson = serializeStrategies(strategiesList)
                )
                aiAnalysisDao.insertAnalysis(entity)

                _uiState.value = AiUiState.Success(
                    data = response,
                    savedLabel = "Salva hoje às $timeLabel"
                )
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "AI generation timed out", e)
                _uiState.value = AiUiState.Error("Tempo limite esgotado ao gerar estratégias. Tente novamente.")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                val diagnostic = extractDiagnosticMessage(e)
                Log.e(TAG, "AI generation failed: $diagnostic", e)
                val userMessage = if ("app check" in diagnostic.lowercase()) {
                    "Falha na verificação de segurança (Firebase App Check).\n\n" +
                        "Erro servidor: $diagnostic\n" +
                        "Modo: debug=${BuildConfig.DEBUG} | $lastAppCheckInitStatus"
                } else {
                    "Falha ao consultar a IA: $diagnostic"
                }
                _uiState.value = AiUiState.Error(userMessage)
            }
        }
    }
}
