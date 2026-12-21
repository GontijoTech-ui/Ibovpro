package com.example.ui.portfolio

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.local.AppDatabase
import com.example.data.local.PortfolioEntity
import com.example.data.local.PriceAlertEntity
import com.example.data.model.IndexQuote
import com.example.data.model.StockQuote
import com.example.data.repository.IbovRepository
import kotlinx.coroutines.async
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class PortfolioViewModel(application: Application) : AndroidViewModel(application) {
    private val db = AppDatabase.getDatabase(application)
    private val repository = IbovRepository(db.portfolioDao(), db.priceAlertDao())
    private val catalog = repository.getIbovespaCatalog()
    private val catalogMap = catalog.associateBy { it.ticker }

    val portfolioItems: StateFlow<List<PortfolioEntity>> = repository.portfolioFlow
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )

    val alertsItems: StateFlow<List<PriceAlertEntity>> = repository.alertsFlow
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )

    private val _liveQuotes = MutableStateFlow<Map<String, StockQuote>>(emptyMap())
    private val _ibovespaIndex = MutableStateFlow<IndexQuote?>(null)
    val ibovespaIndex: StateFlow<IndexQuote?> = _ibovespaIndex.asStateFlow()

    private val _isRefreshingQuotes = MutableStateFlow(false)
    val isRefreshingQuotes: StateFlow<Boolean> = _isRefreshingQuotes.asStateFlow()

    private val _lastUpdatedAt = MutableStateFlow<String?>(null)
    val lastUpdatedAt: StateFlow<String?> = _lastUpdatedAt.asStateFlow()

    private val _quoteError = MutableStateFlow<String?>(null)
    val quoteError: StateFlow<String?> = _quoteError.asStateFlow()

    val ibovStocks: StateFlow<List<StockQuote>> = combine(_liveQuotes, portfolioItems) { liveMap, portfolio ->
        val allTickers = LinkedHashMap<String, StockQuote>()
        catalog.forEach { base ->
            allTickers[base.ticker] = liveMap[base.ticker] ?: base
        }
        // Include any custom portfolio tickers not in the default catalog
        portfolio.forEach { item ->
            val key = item.ticker.trim().uppercase(Locale.ROOT)
            if (key !in allTickers) {
                allTickers[key] = liveMap[key] ?: StockQuote(
                    ticker = key,
                    companyName = item.companyName,
                    currentPrice = 0.0,
                    changePercent = 0.0,
                    changeValue = 0.0,
                    high = 0.0,
                    low = 0.0,
                    volume = "—",
                    volatility = 0.0,
                    sector = "Personalizado",
                    isLive = false
                )
            }
        }
        // Include any extra live quotes searched manually
        liveMap.forEach { (ticker, quote) ->
            if (ticker !in allTickers) {
                allTickers[ticker] = quote
            }
        }
        allTickers.values.sortedWith(compareByDescending<StockQuote> { it.isLive }.thenBy { it.ticker })
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = catalog
    )

    init {
        refreshLiveQuotes()
        // Automatically fetch live prices whenever a new ticker appears in the portfolio
        viewModelScope.launch {
            portfolioItems
                .map { list -> list.map { it.ticker.trim().uppercase(Locale.ROOT) }.toSet() }
                .distinctUntilChanged()
                .collect { tickers ->
                    val missing = tickers.filter { it !in _liveQuotes.value }
                    if (missing.isNotEmpty()) {
                        fetchSpecificTickers(missing)
                    }
                }
        }
    }

    fun refreshLiveQuotes() {
        if (_isRefreshingQuotes.value) return
        viewModelScope.launch {
            _isRefreshingQuotes.value = true
            _quoteError.value = null
            try {
                val portfolioMap = portfolioItems.value.associateBy { it.ticker.trim().uppercase(Locale.ROOT) }
                val targetTickers = LinkedHashSet<String>()
                targetTickers.addAll(portfolioMap.keys)
                targetTickers.addAll(repository.coreLiveTickers)

                val targets = targetTickers.map { ticker ->
                    catalogMap[ticker] ?: StockQuote(
                        ticker = ticker,
                        companyName = portfolioMap[ticker]?.companyName ?: ticker,
                        currentPrice = 0.0,
                        changePercent = 0.0,
                        changeValue = 0.0,
                        high = 0.0,
                        low = 0.0,
                        volume = "—",
                        volatility = 0.0,
                        sector = "B3"
                    )
                }

                val indexDeferred = async { repository.fetchIbovespaIndex() }
                val quotesDeferred = async { repository.fetchQuotesBatch(targets) }

                val liveIndex = indexDeferred.await()
                val fetchedMap = quotesDeferred.await()

                if (liveIndex != null) {
                    _ibovespaIndex.value = liveIndex
                }
                if (fetchedMap.isNotEmpty()) {
                    _liveQuotes.update { it + fetchedMap }
                    _lastUpdatedAt.value = SimpleDateFormat("HH:mm", Locale.forLanguageTag("pt-BR")).format(Date())
                }
                if (liveIndex == null && fetchedMap.isEmpty()) {
                    _quoteError.value = "Não foi possível obter cotações atualizadas agora. Verifique sua conexão e tente novamente."
                }
            } catch (e: Exception) {
                _quoteError.value = "Erro ao atualizar cotações: ${e.localizedMessage ?: "falha de rede"}"
            } finally {
                _isRefreshingQuotes.value = false
            }
        }
    }

    private fun fetchSpecificTickers(tickers: List<String>) {
        viewModelScope.launch {
            val portfolioMap = portfolioItems.value.associateBy { it.ticker.trim().uppercase(Locale.ROOT) }
            val targets = tickers.map { ticker ->
                val clean = ticker.trim().uppercase(Locale.ROOT)
                catalogMap[clean] ?: StockQuote(
                    ticker = clean,
                    companyName = portfolioMap[clean]?.companyName ?: clean,
                    currentPrice = 0.0,
                    changePercent = 0.0,
                    changeValue = 0.0,
                    high = 0.0,
                    low = 0.0,
                    volume = "—",
                    volatility = 0.0,
                    sector = "B3"
                )
            }
            val fetched = repository.fetchQuotesBatch(targets)
            if (fetched.isNotEmpty()) {
                _liveQuotes.update { it + fetched }
                _lastUpdatedAt.value = SimpleDateFormat("HH:mm", Locale.forLanguageTag("pt-BR")).format(Date())
            }
        }
    }

    fun lookupLiveQuote(ticker: String, onResult: (StockQuote?) -> Unit) {
        val clean = ticker.trim().uppercase(Locale.ROOT).removeSuffix(".SA")
        if (clean.length < 4) {
            onResult(null)
            return
        }
        viewModelScope.launch {
            val existing = _liveQuotes.value[clean]
            if (existing != null) {
                onResult(existing)
                return@launch
            }
            val catalogEntry = catalogMap[clean]
            val fetched = repository.fetchLiveQuote(
                ticker = clean,
                fallbackName = catalogEntry?.companyName.orEmpty(),
                fallbackSector = catalogEntry?.sector ?: "B3"
            )
            if (fetched != null) {
                _liveQuotes.update { it + (clean to fetched) }
                _lastUpdatedAt.value = SimpleDateFormat("HH:mm", Locale.forLanguageTag("pt-BR")).format(Date())
            }
            onResult(fetched)
        }
    }

    suspend fun resolveLiveQuoteForAi(stock: StockQuote): StockQuote {
        val clean = stock.ticker.trim().uppercase(Locale.ROOT)
        val fresh = if (stock.isLive) stock else {
            val fetched = repository.fetchLiveQuote(
                ticker = clean,
                fallbackName = stock.companyName,
                fallbackSector = stock.sector
            )
            if (fetched != null) {
                _liveQuotes.update { it + (clean to fetched) }
                fetched
            } else {
                stock
            }
        }
        val realizedVol = repository.fetchRealizedVolatility(clean)
        return if (realizedVol != null) fresh.copy(volatility = realizedVol) else fresh
    }

    fun getNewsForTicker(ticker: String) = repository.getMarketNews(ticker)

    fun addAsset(ticker: String, companyName: String, quantity: Double, averagePrice: Double, purchaseDate: String) {
        val cleanTicker = ticker.trim().uppercase(Locale.ROOT)
        viewModelScope.launch {
            repository.addAsset(
                PortfolioEntity(
                    ticker = cleanTicker,
                    companyName = companyName,
                    quantity = quantity,
                    averagePrice = averagePrice,
                    purchaseDate = purchaseDate
                )
            )
            fetchSpecificTickers(listOf(cleanTicker))
        }
    }

    fun deleteAsset(id: Long) {
        viewModelScope.launch {
            repository.deleteAsset(id)
        }
    }

    fun addAlert(ticker: String, targetPrice: Double, condition: String) {
        val cleanTicker = ticker.trim().uppercase(Locale.ROOT)
        viewModelScope.launch {
            repository.addAlert(
                PriceAlertEntity(
                    ticker = cleanTicker,
                    targetPrice = targetPrice,
                    condition = condition
                )
            )
            fetchSpecificTickers(listOf(cleanTicker))
        }
    }

    fun deleteAlert(id: Long) {
        viewModelScope.launch {
            repository.deleteAlert(id)
        }
    }

    fun toggleAlertStatus(id: Long, currentStatus: Boolean) {
        viewModelScope.launch {
            repository.updateAlertStatus(id, !currentStatus)
        }
    }
}
