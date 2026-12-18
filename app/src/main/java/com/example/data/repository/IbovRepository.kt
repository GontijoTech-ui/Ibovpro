package com.example.data.repository

import com.example.data.local.PortfolioDao
import com.example.data.local.PortfolioEntity
import com.example.data.local.PriceAlertDao
import com.example.data.local.PriceAlertEntity
import com.example.data.model.MarketNews
import com.example.data.model.StockQuote
import kotlinx.coroutines.flow.Flow

class IbovRepository(
    private val portfolioDao: PortfolioDao,
    private val priceAlertDao: PriceAlertDao
) {
    val portfolioFlow: Flow<List<PortfolioEntity>> = portfolioDao.getAllPortfolio()
    val alertsFlow: Flow<List<PriceAlertEntity>> = priceAlertDao.getAllAlerts()

    suspend fun addAsset(asset: PortfolioEntity) = portfolioDao.insertAsset(asset)
    suspend fun deleteAsset(id: Long) = portfolioDao.deleteAsset(id)

    suspend fun addAlert(alert: PriceAlertEntity) = priceAlertDao.insertAlert(alert)
    suspend fun deleteAlert(id: Long) = priceAlertDao.deleteAlert(id)
    suspend fun updateAlertStatus(id: Long, isActive: Boolean) = priceAlertDao.updateAlertStatus(id, isActive)

    fun getIbovespaStocks(): List<StockQuote> {
        return listOf(
            StockQuote("PETR4", "Petrobras PN", 38.50, 1.45, 0.55, 38.90, 37.80, "R$ 2.4B", 28.5, "Energia"),
            StockQuote("VALE3", "Vale ON", 62.20, -0.85, -0.53, 63.10, 61.80, "R$ 1.8B", 31.2, "Mineração"),
            StockQuote("ITUB4", "Itaú Unibanco PN", 34.10, 0.74, 0.25, 34.30, 33.70, "R$ 1.2B", 19.4, "Financeiro"),
            StockQuote("BBDC4", "Bradesco PN", 14.80, 0.34, 0.05, 14.95, 14.60, "R$ 850M", 22.1, "Financeiro"),
            StockQuote("WEGE3", "Weg ON", 41.30, 2.15, 0.87, 41.70, 40.20, "R$ 620M", 24.8, "Bens Industriais"),
            StockQuote("ABEV3", "Ambev ON", 12.40, -0.40, -0.05, 12.60, 12.35, "R$ 490M", 17.5, "Consumo Não Cíclico"),
            StockQuote("MGLU3", "Magazine Luiza ON", 2.15, 4.37, 0.09, 2.20, 2.05, "R$ 310M", 65.4, "Consumo Cíclico"),
            StockQuote("RENT3", "Localiza ON", 48.90, -1.21, -0.60, 49.80, 48.50, "R$ 410M", 27.9, "Consumo Cíclico"),
            StockQuote("SUZB3", "Suzano ON", 54.60, 1.11, 0.60, 55.20, 53.90, "R$ 380M", 26.3, "Papel e Celulose"),
            StockQuote("B3SA3", "B3 ON", 11.20, 0.18, 0.02, 11.35, 11.10, "R$ 290M", 21.0, "Financeiro")
        )
    }

    fun getMarketNews(ticker: String): List<MarketNews> {
        return listOf(
            MarketNews(
                id = "1",
                ticker = ticker,
                title = "Fato Relevante: Análise de Desempenho Trimestral e Projeções de Mercado",
                summary = "Empresa divulga relatório operacional mostrando forte geração de caixa e resiliência frente à volatilidade macroeconômica atual.",
                source = "CVM / RI Oficial",
                timeAgo = "Há 2 horas",
                sentiment = "POSITIVE"
            ),
            MarketNews(
                id = "2",
                ticker = ticker,
                title = "Sondagem de Mercado: Fluxo de Investidores Estrangeiros na B3",
                summary = "Analistas apontam rotação de capital setorial com foco em ativos de alta liquidez do Ibovespa devido a expectativas de juros.",
                source = "Broadcast / Agência Estado",
                timeAgo = "Há 5 horas",
                sentiment = "NEUTRAL"
            ),
            MarketNews(
                id = "3",
                ticker = ticker,
                title = "Volatilidade Implícita e Demanda por Proteção (Hedge)",
                summary = "Mercado de derivativos registra aumento na procura por opções de venda (Puts) OTM, refletindo cautela de curto prazo.",
                source = "B3 Derivativos",
                timeAgo = "Há 1 dia",
                sentiment = "NEUTRAL"
            )
        )
    }
}
