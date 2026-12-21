package com.example.data.remote

import android.util.Log
import com.example.data.model.IndexQuote
import com.example.data.model.StockQuote
import com.example.util.formatVolumeBrl
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONObject
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.concurrent.TimeUnit
import kotlin.math.ln
import kotlin.math.sqrt

private const val TAG = "LiveQuoteService"
private const val BROWSER_USER_AGENT =
    "Mozilla/5.0 (Linux; Android 14) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/126.0.0.0 Mobile Safari/537.36"
private val BRAPI_FREE_TICKERS = setOf("PETR4", "VALE3", "ITUB4", "MGLU3")

class LiveQuoteService {
    private val client: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(10, TimeUnit.SECONDS)
        .readTimeout(12, TimeUnit.SECONDS)
        .retryOnConnectionFailure(true)
        .build()

    private fun nowTimeLabel(): String {
        return SimpleDateFormat("HH:mm", Locale.forLanguageTag("pt-BR")).format(Date())
    }

    private fun toYahooSymbol(ticker: String): String {
        val clean = ticker.trim().uppercase(Locale.ROOT)
        return when {
            clean.startsWith("^") -> clean
            clean.endsWith(".SA") -> clean
            else -> "$clean.SA"
        }
    }

    private fun executeGet(url: String): String? {
        return try {
            val request = Request.Builder()
                .url(url)
                .header("User-Agent", BROWSER_USER_AGENT)
                .header("Accept", "application/json")
                .build()
            client.newCall(request).execute().use { response ->
                if (response.isSuccessful) {
                    response.body?.string()
                } else {
                    Log.w(TAG, "HTTP ${response.code} for $url")
                    null
                }
            }
        } catch (e: Exception) {
            Log.w(TAG, "Request failed for $url: ${e.message}")
            null
        }
    }

    private fun fetchYahooChartJson(yahooSymbol: String, range: String, interval: String): JSONObject? {
        val encoded = yahooSymbol.replace("^", "%5E")
        val urls = listOf(
            "https://query1.finance.yahoo.com/v8/finance/chart/$encoded?range=$range&interval=$interval",
            "https://query2.finance.yahoo.com/v8/finance/chart/$encoded?range=$range&interval=$interval"
        )
        for (url in urls) {
            val body = executeGet(url) ?: continue
            try {
                val root = JSONObject(body)
                val chart = root.optJSONObject("chart") ?: continue
                val results = chart.optJSONArray("result") ?: continue
                if (results.length() > 0) {
                    return results.getJSONObject(0)
                }
            } catch (e: Exception) {
                Log.w(TAG, "JSON parse error for $url: ${e.message}")
            }
        }
        return null
    }

    suspend fun fetchIbovespaIndex(): IndexQuote? = withContext(Dispatchers.IO) {
        val result = fetchYahooChartJson("^BVSP", range = "1d", interval = "5m") ?: return@withContext null
        val meta = result.optJSONObject("meta") ?: return@withContext null
        val points = meta.optDouble("regularMarketPrice", Double.NaN)
        if (points.isNaN() || points <= 0.0) return@withContext null

        val prevClose = meta.optDouble("chartPreviousClose", meta.optDouble("previousClose", points))
        val changePoints = points - prevClose
        val changePercent = if (prevClose > 0.0) (changePoints / prevClose) * 100.0 else 0.0

        IndexQuote(
            symbol = "^BVSP",
            name = "IBOVESPA (B3)",
            points = points,
            changePercent = changePercent,
            changePoints = changePoints,
            isLive = true,
            lastUpdatedTime = nowTimeLabel()
        )
    }

    suspend fun fetchStockQuote(
        ticker: String,
        fallbackName: String = "",
        fallbackSector: String = "B3"
    ): StockQuote? = withContext(Dispatchers.IO) {
        val cleanTicker = ticker.trim().uppercase(Locale.ROOT).removeSuffix(".SA")
        if (cleanTicker.isBlank()) return@withContext null

        // Primary: Yahoo Finance v8 (supports all B3 stocks, units, ETFs, and FIIs with .SA)
        val yahooResult = fetchYahooChartJson(toYahooSymbol(cleanTicker), range = "1d", interval = "5m")
        if (yahooResult != null) {
            val meta = yahooResult.optJSONObject("meta")
            val price = meta?.optDouble("regularMarketPrice", Double.NaN) ?: Double.NaN
            if (!price.isNaN() && price > 0.0) {
                val prevClose = meta!!.optDouble(
                    "chartPreviousClose",
                    meta.optDouble("previousClose", price)
                )
                val changeVal = price - prevClose
                val changePct = if (prevClose > 0.0) (changeVal / prevClose) * 100.0 else 0.0
                val dayHigh = meta.optDouble("regularMarketDayHigh", price).let { if (it.isNaN()) price else it }
                val dayLow = meta.optDouble("regularMarketDayLow", price).let { if (it.isNaN()) price else it }
                val volumeShares = meta.optLong("regularMarketVolume", 0L)
                val shortName = meta.optString("shortName").ifBlank { meta.optString("longName") }
                val displayName = fallbackName.ifBlank { shortName.ifBlank { cleanTicker } }

                // Estimate intraday volatility proxy from day range; AI Strategist refines via 1mo history.
                val dayRangePct = if (prevClose > 0.0) ((dayHigh - dayLow) / prevClose) * 100.0 else 0.0
                val roughAnnualVol = (dayRangePct * sqrt(252.0)).coerceIn(8.0, 120.0)

                return@withContext StockQuote(
                    ticker = cleanTicker,
                    companyName = displayName,
                    currentPrice = price,
                    changePercent = changePct,
                    changeValue = changeVal,
                    high = dayHigh,
                    low = dayLow,
                    volume = formatVolumeBrl(volumeShares, price),
                    volatility = ((roughAnnualVol * 10).toInt()) / 10.0,
                    sector = fallbackSector.ifBlank { "B3" },
                    isLive = true,
                    lastUpdatedTime = nowTimeLabel()
                )
            }
        }

        // Secondary fallback: brapi.dev free tier (supports PETR4, VALE3, ITUB4, MGLU3 without token)
        if (cleanTicker in BRAPI_FREE_TICKERS) {
            val brapiBody = executeGet("https://brapi.dev/api/quote/$cleanTicker")
            if (brapiBody != null) {
                try {
                    val results = JSONObject(brapiBody).optJSONArray("results")
                    if (results != null && results.length() > 0) {
                        val item = results.getJSONObject(0)
                        val price = item.optDouble("regularMarketPrice", Double.NaN)
                        if (!price.isNaN() && price > 0.0) {
                            val changePct = item.optDouble("regularMarketChangePercent", 0.0)
                            val changeVal = item.optDouble("regularMarketChange", 0.0)
                            val dayHigh = item.optDouble("regularMarketDayHigh", price)
                            val dayLow = item.optDouble("regularMarketDayLow", price)
                            val volumeShares = item.optLong("regularMarketVolume", 0L)
                            val name = fallbackName.ifBlank {
                                item.optString("shortName").ifBlank { item.optString("longName", cleanTicker) }
                            }
                            val dayRangePct = if (price > 0.0) ((dayHigh - dayLow) / price) * 100.0 else 0.0
                            val roughAnnualVol = (dayRangePct * sqrt(252.0)).coerceIn(8.0, 120.0)
                            return@withContext StockQuote(
                                ticker = cleanTicker,
                                companyName = name,
                                currentPrice = price,
                                changePercent = changePct,
                                changeValue = changeVal,
                                high = dayHigh,
                                low = dayLow,
                                volume = formatVolumeBrl(volumeShares, price),
                                volatility = ((roughAnnualVol * 10).toInt()) / 10.0,
                                sector = fallbackSector.ifBlank { "B3" },
                                isLive = true,
                                lastUpdatedTime = nowTimeLabel()
                            )
                        }
                    }
                } catch (e: Exception) {
                    Log.w(TAG, "brapi parse error for $cleanTicker: ${e.message}")
                }
            }
        }

        null
    }

    suspend fun fetchRealizedVolatility(ticker: String): Double? = withContext(Dispatchers.IO) {
        val cleanTicker = ticker.trim().uppercase(Locale.ROOT).removeSuffix(".SA")
        val result = fetchYahooChartJson(toYahooSymbol(cleanTicker), range = "1mo", interval = "1d")
            ?: return@withContext null
        val indicators = result.optJSONObject("indicators") ?: return@withContext null
        val quoteArray = indicators.optJSONArray("quote") ?: return@withContext null
        if (quoteArray.length() == 0) return@withContext null
        val closesJson = quoteArray.getJSONObject(0).optJSONArray("close") ?: return@withContext null

        val closes = mutableListOf<Double>()
        for (i in 0 until closesJson.length()) {
            if (!closesJson.isNull(i)) {
                val c = closesJson.optDouble(i, Double.NaN)
                if (!c.isNaN() && c > 0.0) closes.add(c)
            }
        }
        if (closes.size < 5) return@withContext null

        val logReturns = mutableListOf<Double>()
        for (i in 1 until closes.size) {
            logReturns.add(ln(closes[i] / closes[i - 1]))
        }
        val mean = logReturns.average()
        val variance = logReturns.sumOf { (it - mean) * (it - mean) } / (logReturns.size - 1)
        val annualized = sqrt(variance) * sqrt(252.0) * 100.0
        (((annualized * 10).toInt()) / 10.0).coerceIn(5.0, 200.0)
    }

    suspend fun fetchQuotesBatch(targets: List<StockQuote>): Map<String, StockQuote> = coroutineScope {
        val semaphore = Semaphore(6)
        targets.distinctBy { it.ticker.uppercase(Locale.ROOT) }.map { target ->
            async(Dispatchers.IO) {
                semaphore.withPermit {
                    val live = fetchStockQuote(
                        ticker = target.ticker,
                        fallbackName = target.companyName,
                        fallbackSector = target.sector
                    )
                    live?.let { target.ticker.uppercase(Locale.ROOT) to it }
                }
            }
        }.awaitAll().filterNotNull().toMap()
    }
}
