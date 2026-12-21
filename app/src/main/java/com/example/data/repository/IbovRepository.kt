package com.example.data.repository

import com.example.data.local.PortfolioDao
import com.example.data.local.PortfolioEntity
import com.example.data.local.PriceAlertDao
import com.example.data.local.PriceAlertEntity
import com.example.data.model.IndexQuote
import com.example.data.model.MarketNews
import com.example.data.model.StockQuote
import com.example.data.remote.LiveQuoteService
import kotlinx.coroutines.flow.Flow

class IbovRepository(
    private val portfolioDao: PortfolioDao,
    private val priceAlertDao: PriceAlertDao,
    private val liveQuoteService: LiveQuoteService = LiveQuoteService()
) {
    val portfolioFlow: Flow<List<PortfolioEntity>> = portfolioDao.getAllPortfolio()
    val alertsFlow: Flow<List<PriceAlertEntity>> = priceAlertDao.getAllAlerts()

    suspend fun addAsset(asset: PortfolioEntity) = portfolioDao.insertAsset(asset)
    suspend fun deleteAsset(id: Long) = portfolioDao.deleteAsset(id)

    suspend fun addAlert(alert: PriceAlertEntity) = priceAlertDao.insertAlert(alert)
    suspend fun deleteAlert(id: Long) = priceAlertDao.deleteAlert(id)
    suspend fun updateAlertStatus(id: Long, isActive: Boolean) = priceAlertDao.updateAlertStatus(id, isActive)

    suspend fun fetchIbovespaIndex(): IndexQuote? = liveQuoteService.fetchIbovespaIndex()

    suspend fun fetchLiveQuote(
        ticker: String,
        fallbackName: String = "",
        fallbackSector: String = "B3"
    ): StockQuote? = liveQuoteService.fetchStockQuote(ticker, fallbackName, fallbackSector)

    suspend fun fetchQuotesBatch(targets: List<StockQuote>): Map<String, StockQuote> =
        liveQuoteService.fetchQuotesBatch(targets)

    suspend fun fetchRealizedVolatility(ticker: String): Double? =
        liveQuoteService.fetchRealizedVolatility(ticker)

    val coreLiveTickers: Set<String> = setOf(
        "PETR4", "VALE3", "ITUB4", "BBDC4", "BBAS3",
        "WEGE3", "ABEV3", "MGLU3", "RENT3", "SUZB3",
        "B3SA3", "EMBR3", "BRAV3", "PRIO3", "ELET3",
        "SBSP3", "BPAC11", "JBSS3", "RADL3", "GGBR4",
        "POMO4", "BOVA11"
    )

    private fun catalogItem(ticker: String, companyName: String, sector: String): StockQuote {
        return StockQuote(
            ticker = ticker,
            companyName = companyName,
            currentPrice = 0.0,
            changePercent = 0.0,
            changeValue = 0.0,
            high = 0.0,
            low = 0.0,
            volume = "—",
            volatility = 0.0,
            sector = sector,
            isLive = false,
            lastUpdatedTime = ""
        )
    }

    fun getIbovespaCatalog(): List<StockQuote> {
        return listOf(
            // Petróleo, Gás e Biocombustíveis
            catalogItem("PETR4", "Petrobras PN", "Energia"),
            catalogItem("PETR3", "Petrobras ON", "Energia"),
            catalogItem("PRIO3", "PRIO ON", "Energia"),
            catalogItem("RECV3", "PetroReconcavo ON", "Energia"),
            catalogItem("BRAV3", "Brava Energia ON", "Energia"),
            catalogItem("VBBR3", "Vibra Energia ON", "Energia"),
            catalogItem("UGPA3", "Ultrapar ON", "Energia"),
            catalogItem("CSAN3", "Cosan ON", "Energia"),
            catalogItem("RAIZ4", "Raízen PN", "Energia"),
            // Mineração, Siderurgia e Materiais Básicos
            catalogItem("VALE3", "Vale ON", "Mineração"),
            catalogItem("CMIN3", "CSN Mineração ON", "Mineração"),
            catalogItem("GGBR4", "Gerdau PN", "Siderurgia"),
            catalogItem("GOAU4", "Metalúrgica Gerdau PN", "Siderurgia"),
            catalogItem("CSNA3", "CSN ON", "Siderurgia"),
            catalogItem("USIM5", "Usiminas PNA", "Siderurgia"),
            catalogItem("SUZB3", "Suzano ON", "Papel e Celulose"),
            catalogItem("KLBN11", "Klabin Units", "Papel e Celulose"),
            catalogItem("DXCO3", "Dexco ON", "Materiais Básicos"),
            catalogItem("BRKM5", "Braskem PNA", "Químicos"),
            // Financeiro e Seguros
            catalogItem("ITUB4", "Itaú Unibanco PN", "Financeiro"),
            catalogItem("ITSA4", "Itaúsa PN", "Financeiro"),
            catalogItem("BBDC4", "Bradesco PN", "Financeiro"),
            catalogItem("BBDC3", "Bradesco ON", "Financeiro"),
            catalogItem("BBAS3", "Banco do Brasil ON", "Financeiro"),
            catalogItem("SANB11", "Santander Brasil Units", "Financeiro"),
            catalogItem("BPAC11", "BTG Pactual Units", "Financeiro"),
            catalogItem("B3SA3", "B3 ON", "Financeiro"),
            catalogItem("BBSE3", "BB Seguridade ON", "Seguros"),
            catalogItem("CXSE3", "Caixa Seguridade ON", "Seguros"),
            catalogItem("PSSA3", "Porto Seguro ON", "Seguros"),
            catalogItem("IRBR3", "IRB Re ON", "Seguros"),
            // Energia Elétrica e Saneamento
            catalogItem("ELET3", "Eletrobras ON", "Elétricas"),
            catalogItem("ELET6", "Eletrobras PNB", "Elétricas"),
            catalogItem("EQTL3", "Equatorial Energia ON", "Elétricas"),
            catalogItem("CPLE6", "Copel PNB", "Elétricas"),
            catalogItem("CMIG4", "Cemig PN", "Elétricas"),
            catalogItem("EGIE3", "Engie Brasil ON", "Elétricas"),
            catalogItem("TAEE11", "Taesa Units", "Elétricas"),
            catalogItem("ENGI11", "Energisa Units", "Elétricas"),
            catalogItem("CPFE3", "CPFL Energia ON", "Elétricas"),
            catalogItem("AURE3", "Auren Energia ON", "Elétricas"),
            catalogItem("ENEV3", "Eneva ON", "Elétricas"),
            catalogItem("SBSP3", "Sabesp ON", "Saneamento"),
            catalogItem("CSMG3", "Copasa ON", "Saneamento"),
            catalogItem("SAPR11", "Sanepar Units", "Saneamento"),
            // Bens Industriais e Transporte
            catalogItem("WEGE3", "WEG ON", "Bens Industriais"),
            catalogItem("EMBR3", "Embraer ON", "Bens Industriais"),
            catalogItem("POMO4", "Marcopolo PN", "Bens Industriais"),
            catalogItem("RAIL3", "Rumo ON", "Logística"),
            catalogItem("CCRO3", "CCR ON", "Logística"),
            catalogItem("AZUL4", "Azul PN", "Aviação"),
            // Consumo, Varejo e Aluguel de Veículos
            catalogItem("ABEV3", "Ambev ON", "Consumo Não Cíclico"),
            catalogItem("MGLU3", "Magazine Luiza ON", "Consumo Cíclico"),
            catalogItem("RENT3", "Localiza ON", "Consumo Cíclico"),
            catalogItem("LREN3", "Lojas Renner ON", "Consumo Cíclico"),
            catalogItem("AZZA3", "Azzas 2154 ON", "Consumo Cíclico"),
            catalogItem("ALPA4", "Alpargatas PN", "Consumo Cíclico"),
            catalogItem("VIVA3", "Vivara ON", "Consumo Cíclico"),
            catalogItem("BHIA3", "Casas Bahia ON", "Consumo Cíclico"),
            catalogItem("ASAI3", "Assaí ON", "Varejo Alimentar"),
            catalogItem("CRFB3", "Carrefour Brasil ON", "Varejo Alimentar"),
            catalogItem("PCAR3", "GPA ON", "Varejo Alimentar"),
            catalogItem("NTCO3", "Natura ON", "Consumo Não Cíclico"),
            // Agro e Alimentos
            catalogItem("JBSS3", "JBS ON", "Alimentos"),
            catalogItem("BRFS3", "BRF ON", "Alimentos"),
            catalogItem("MRFG3", "Marfrig ON", "Alimentos"),
            catalogItem("BEEF3", "Minerva ON", "Alimentos"),
            catalogItem("SMTO3", "São Martinho ON", "Agro"),
            catalogItem("SLCE3", "SLC Agrícola ON", "Agro"),
            // Saúde
            catalogItem("RADL3", "Raia Drogasil ON", "Saúde"),
            catalogItem("RDOR3", "Rede D'Or ON", "Saúde"),
            catalogItem("HAPV3", "Hapvida ON", "Saúde"),
            catalogItem("FLRY3", "Fleury ON", "Saúde"),
            catalogItem("HYPE3", "Hypera ON", "Saúde"),
            // Tecnologia e Telecomunicações
            catalogItem("TOTS3", "TOTVS ON", "Tecnologia"),
            catalogItem("LWSA3", "LWSA ON", "Tecnologia"),
            catalogItem("VIVT3", "Telefônica Brasil ON", "Telecom"),
            catalogItem("TIMS3", "TIM ON", "Telecom"),
            // Construção Civil e Shoppings
            catalogItem("CYRE3", "Cyrela ON", "Construção"),
            catalogItem("MRVE3", "MRV ON", "Construção"),
            catalogItem("EZTC3", "EZTEC ON", "Construção"),
            catalogItem("MULT3", "Multiplan ON", "Shoppings"),
            catalogItem("IGTI11", "Iguatemi Units", "Shoppings"),
            catalogItem("ALOS3", "Allos ON", "Shoppings"),
            // ETFs e Índices B3 Populares
            catalogItem("BOVA11", "iShares Ibovespa ETF", "ETF"),
            catalogItem("SMAL11", "iShares Small Cap ETF", "ETF"),
            catalogItem("IVVB11", "iShares S&P 500 ETF", "ETF"),
            catalogItem("DIVO11", "It Now IDIV ETF", "ETF")
        ).sortedBy { it.ticker }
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
