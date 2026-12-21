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
            // Petróleo, Gás e Biocombustíveis
            StockQuote("PETR4", "Petrobras PN", 38.50, 1.45, 0.55, 38.90, 37.80, "R$ 2,4B", 28.5, "Energia"),
            StockQuote("PETR3", "Petrobras ON", 41.20, 1.23, 0.50, 41.65, 40.50, "R$ 720M", 27.8, "Energia"),
            StockQuote("PRIO3", "PRIO ON", 44.80, 1.82, 0.80, 45.30, 43.90, "R$ 610M", 36.4, "Energia"),
            StockQuote("RECV3", "PetroReconcavo ON", 19.40, -0.51, -0.10, 19.75, 19.15, "R$ 130M", 34.2, "Energia"),
            StockQuote("BRAV3", "Brava Energia ON", 21.30, 2.40, 0.50, 21.60, 20.70, "R$ 220M", 44.1, "Energia"),
            StockQuote("VBBR3", "Vibra Energia ON", 22.90, 0.66, 0.15, 23.15, 22.60, "R$ 190M", 24.5, "Energia"),
            StockQuote("UGPA3", "Ultrapar ON", 23.40, 0.86, 0.20, 23.65, 23.05, "R$ 210M", 25.3, "Energia"),
            StockQuote("CSAN3", "Cosan ON", 12.15, -1.22, -0.15, 12.40, 12.00, "R$ 240M", 38.9, "Energia"),
            StockQuote("RAIZ4", "Raízen PN", 2.95, -0.67, -0.02, 3.02, 2.90, "R$ 95M", 46.0, "Energia"),
            // Mineração, Siderurgia e Materiais Básicos
            StockQuote("VALE3", "Vale ON", 62.20, -0.85, -0.53, 63.10, 61.80, "R$ 1,8B", 31.2, "Mineração"),
            StockQuote("CMIN3", "CSN Mineração ON", 5.85, 1.04, 0.06, 5.95, 5.75, "R$ 110M", 33.7, "Mineração"),
            StockQuote("GGBR4", "Gerdau PN", 19.60, 1.29, 0.25, 19.85, 19.20, "R$ 280M", 29.4, "Siderurgia"),
            StockQuote("GOAU4", "Metalúrgica Gerdau PN", 10.90, 0.93, 0.10, 11.05, 10.75, "R$ 140M", 28.6, "Siderurgia"),
            StockQuote("CSNA3", "CSN ON", 11.75, -1.67, -0.20, 12.05, 11.60, "R$ 230M", 43.2, "Siderurgia"),
            StockQuote("USIM5", "Usiminas PNA", 6.40, -0.78, -0.05, 6.55, 6.32, "R$ 160M", 42.5, "Siderurgia"),
            StockQuote("SUZB3", "Suzano ON", 54.60, 1.11, 0.60, 55.20, 53.90, "R$ 380M", 26.3, "Papel e Celulose"),
            StockQuote("KLBN11", "Klabin Units", 21.85, 0.69, 0.15, 22.10, 21.60, "R$ 220M", 22.8, "Papel e Celulose"),
            StockQuote("DXCO3", "Dexco ON", 7.80, 1.56, 0.12, 7.92, 7.65, "R$ 65M", 36.1, "Materiais Básicos"),
            StockQuote("BRKM5", "Braskem PNA", 17.20, -2.27, -0.40, 17.80, 16.95, "R$ 125M", 51.4, "Químicos"),
            // Financeiro e Seguros
            StockQuote("ITUB4", "Itaú Unibanco PN", 34.10, 0.74, 0.25, 34.30, 33.70, "R$ 1,2B", 19.4, "Financeiro"),
            StockQuote("ITSA4", "Itaúsa PN", 10.65, 0.57, 0.06, 10.75, 10.52, "R$ 390M", 18.7, "Financeiro"),
            StockQuote("BBDC4", "Bradesco PN", 14.80, 0.34, 0.05, 14.95, 14.60, "R$ 850M", 22.1, "Financeiro"),
            StockQuote("BBDC3", "Bradesco ON", 13.10, 0.23, 0.03, 13.25, 12.95, "R$ 210M", 21.8, "Financeiro"),
            StockQuote("BBAS3", "Banco do Brasil ON", 27.90, 1.09, 0.30, 28.15, 27.45, "R$ 920M", 20.6, "Financeiro"),
            StockQuote("SANB11", "Santander Brasil Units", 28.45, 0.53, 0.15, 28.70, 28.15, "R$ 160M", 21.5, "Financeiro"),
            StockQuote("BPAC11", "BTG Pactual Units", 36.20, 1.69, 0.60, 36.60, 35.40, "R$ 440M", 26.8, "Financeiro"),
            StockQuote("B3SA3", "B3 ON", 11.20, 0.18, 0.02, 11.35, 11.10, "R$ 290M", 21.0, "Financeiro"),
            StockQuote("BBSE3", "BB Seguridade ON", 35.40, 0.85, 0.30, 35.65, 34.95, "R$ 240M", 16.9, "Seguros"),
            StockQuote("CXSE3", "Caixa Seguridade ON", 15.10, 1.00, 0.15, 15.25, 14.88, "R$ 120M", 18.2, "Seguros"),
            StockQuote("PSSA3", "Porto Seguro ON", 33.80, 0.60, 0.20, 34.10, 33.40, "R$ 105M", 20.3, "Seguros"),
            StockQuote("IRBR3", "IRB Re ON", 42.50, 2.16, 0.90, 43.10, 41.20, "R$ 115M", 49.5, "Seguros"),
            // Energia Elétrica e Saneamento
            StockQuote("ELET3", "Eletrobras ON", 39.70, 1.02, 0.40, 40.15, 39.10, "R$ 480M", 24.9, "Elétricas"),
            StockQuote("ELET6", "Eletrobras PNB", 43.10, 0.94, 0.40, 43.50, 42.50, "R$ 210M", 24.1, "Elétricas"),
            StockQuote("EQTL3", "Equatorial Energia ON", 32.80, 0.77, 0.25, 33.10, 32.35, "R$ 310M", 20.4, "Elétricas"),
            StockQuote("CPLE6", "Copel PNB", 10.15, 0.99, 0.10, 10.25, 10.00, "R$ 175M", 19.8, "Elétricas"),
            StockQuote("CMIG4", "Cemig PN", 11.45, 0.44, 0.05, 11.58, 11.30, "R$ 220M", 21.3, "Elétricas"),
            StockQuote("EGIE3", "Engie Brasil ON", 42.30, 0.48, 0.20, 42.60, 41.90, "R$ 115M", 16.5, "Elétricas"),
            StockQuote("TAEE11", "Taesa Units", 34.90, 0.29, 0.10, 35.15, 34.65, "R$ 95M", 15.8, "Elétricas"),
            StockQuote("ENGI11", "Energisa Units", 46.20, 0.65, 0.30, 46.60, 45.70, "R$ 135M", 19.2, "Elétricas"),
            StockQuote("CPFE3", "CPFL Energia ON", 33.60, 0.30, 0.10, 33.90, 33.30, "R$ 85M", 17.4, "Elétricas"),
            StockQuote("AURE3", "Auren Energia ON", 10.80, -0.46, -0.05, 10.95, 10.70, "R$ 75M", 27.6, "Elétricas"),
            StockQuote("ENEV3", "Eneva ON", 13.40, 1.52, 0.20, 13.60, 13.15, "R$ 145M", 28.9, "Elétricas"),
            StockQuote("SBSP3", "Sabesp ON", 88.40, 1.38, 1.20, 89.20, 86.90, "R$ 510M", 25.1, "Saneamento"),
            StockQuote("CSMG3", "Copasa ON", 22.10, 0.91, 0.20, 22.35, 21.80, "R$ 70M", 22.4, "Saneamento"),
            StockQuote("SAPR11", "Sanepar Units", 28.60, 0.70, 0.20, 28.90, 28.25, "R$ 80M", 21.7, "Saneamento"),
            // Bens Industriais e Transporte
            StockQuote("WEGE3", "WEG ON", 41.30, 2.15, 0.87, 41.70, 40.20, "R$ 620M", 24.8, "Bens Industriais"),
            StockQuote("EMBR3", "Embraer ON", 52.40, 2.75, 1.40, 53.10, 50.80, "R$ 540M", 35.6, "Bens Industriais"),
            StockQuote("POMO4", "Marcopolo PN", 7.65, 1.86, 0.14, 7.78, 7.48, "R$ 95M", 33.4, "Bens Industriais"),
            StockQuote("RAIL3", "Rumo ON", 21.70, 0.46, 0.10, 21.95, 21.45, "R$ 260M", 26.2, "Logística"),
            StockQuote("CCRO3", "CCR ON", 12.85, -0.39, -0.05, 13.00, 12.75, "R$ 155M", 23.5, "Logística"),
            StockQuote("AZUL4", "Azul PN", 5.20, -2.80, -0.15, 5.45, 5.10, "R$ 140M", 72.3, "Aviação"),
            // Consumo, Varejo e Aluguel de Veículos
            StockQuote("ABEV3", "Ambev ON", 12.40, -0.40, -0.05, 12.60, 12.35, "R$ 490M", 17.5, "Consumo Não Cíclico"),
            StockQuote("MGLU3", "Magazine Luiza ON", 2.15, 4.37, 0.09, 2.20, 2.05, "R$ 310M", 65.4, "Consumo Cíclico"),
            StockQuote("RENT3", "Localiza ON", 48.90, -1.21, -0.60, 49.80, 48.50, "R$ 410M", 27.9, "Consumo Cíclico"),
            StockQuote("LREN3", "Lojas Renner ON", 16.40, 1.86, 0.30, 16.65, 16.00, "R$ 290M", 36.8, "Consumo Cíclico"),
            StockQuote("AZZA3", "Azzas 2154 ON", 44.10, 1.38, 0.60, 44.65, 43.30, "R$ 180M", 38.2, "Consumo Cíclico"),
            StockQuote("ALPA4", "Alpargatas PN", 8.15, -0.61, -0.05, 8.30, 8.05, "R$ 55M", 44.7, "Consumo Cíclico"),
            StockQuote("VIVA3", "Vivara ON", 24.30, 1.67, 0.40, 24.65, 23.75, "R$ 110M", 35.9, "Consumo Cíclico"),
            StockQuote("BHIA3", "Casas Bahia ON", 4.45, 2.30, 0.10, 4.60, 4.30, "R$ 135M", 78.5, "Consumo Cíclico"),
            StockQuote("ASAI3", "Assaí ON", 8.95, 0.56, 0.05, 9.10, 8.80, "R$ 195M", 39.4, "Varejo Alimentar"),
            StockQuote("CRFB3", "Carrefour Brasil ON", 8.20, -0.61, -0.05, 8.35, 8.10, "R$ 145M", 37.1, "Varejo Alimentar"),
            StockQuote("PCAR3", "GPA ON", 3.10, 1.31, 0.04, 3.18, 3.02, "R$ 65M", 58.6, "Varejo Alimentar"),
            StockQuote("NTCO3", "Natura ON", 14.55, 0.69, 0.10, 14.80, 14.35, "R$ 170M", 41.2, "Consumo Não Cíclico"),
            // Agro e Alimentos
            StockQuote("JBSS3", "JBS ON", 36.80, 1.38, 0.50, 37.20, 36.10, "R$ 420M", 31.8, "Alimentos"),
            StockQuote("BRFS3", "BRF ON", 24.90, 1.63, 0.40, 25.25, 24.35, "R$ 260M", 34.5, "Alimentos"),
            StockQuote("MRFG3", "Marfrig ON", 16.20, 1.25, 0.20, 16.45, 15.90, "R$ 170M", 37.4, "Alimentos"),
            StockQuote("BEEF3", "Minerva ON", 6.35, -0.78, -0.05, 6.50, 6.25, "R$ 115M", 41.9, "Alimentos"),
            StockQuote("SMTO3", "São Martinho ON", 27.40, 0.74, 0.20, 27.70, 27.05, "R$ 75M", 27.2, "Agro"),
            StockQuote("SLCE3", "SLC Agrícola ON", 18.60, 0.54, 0.10, 18.85, 18.35, "R$ 95M", 28.4, "Agro"),
            // Saúde
            StockQuote("RADL3", "Raia Drogasil ON", 25.10, 0.80, 0.20, 25.40, 24.80, "R$ 230M", 24.2, "Saúde"),
            StockQuote("RDOR3", "Rede D'Or ON", 29.75, 1.19, 0.35, 30.10, 29.25, "R$ 260M", 31.5, "Saúde"),
            StockQuote("HAPV3", "Hapvida ON", 3.45, -1.43, -0.05, 3.56, 3.40, "R$ 220M", 54.3, "Saúde"),
            StockQuote("FLRY3", "Fleury ON", 15.30, 0.66, 0.10, 15.50, 15.10, "R$ 85M", 26.8, "Saúde"),
            StockQuote("HYPE3", "Hypera ON", 26.90, 0.37, 0.10, 27.25, 26.60, "R$ 135M", 29.1, "Saúde"),
            // Tecnologia e Telecomunicações
            StockQuote("TOTS3", "TOTVS ON", 31.60, 1.28, 0.40, 32.00, 31.05, "R$ 190M", 28.7, "Tecnologia"),
            StockQuote("LWSA3", "LWSA ON", 4.30, 1.18, 0.05, 4.40, 4.20, "R$ 45M", 52.1, "Tecnologia"),
            StockQuote("VIVT3", "Telefônica Brasil ON", 52.80, 0.57, 0.30, 53.20, 52.30, "R$ 210M", 17.8, "Telecom"),
            StockQuote("TIMS3", "TIM ON", 16.95, 0.89, 0.15, 17.15, 16.70, "R$ 175M", 20.1, "Telecom"),
            // Construção Civil e Shoppings
            StockQuote("CYRE3", "Cyrela ON", 23.80, 1.71, 0.40, 24.15, 23.30, "R$ 180M", 34.9, "Construção"),
            StockQuote("MRVE3", "MRV ON", 7.10, 1.43, 0.10, 7.25, 6.95, "R$ 125M", 46.8, "Construção"),
            StockQuote("EZTC3", "EZTEC ON", 14.20, 0.71, 0.10, 14.40, 13.95, "R$ 60M", 35.6, "Construção"),
            StockQuote("MULT3", "Multiplan ON", 26.30, 0.77, 0.20, 26.60, 25.95, "R$ 145M", 23.4, "Shoppings"),
            StockQuote("IGTI11", "Iguatemi Units", 22.40, 0.90, 0.20, 22.65, 22.05, "R$ 85M", 25.0, "Shoppings"),
            StockQuote("ALOS3", "Allos ON", 21.60, 0.47, 0.10, 21.85, 21.35, "R$ 135M", 24.6, "Shoppings"),
            // ETFs e Índices B3 Populares
            StockQuote("BOVA11", "iShares Ibovespa ETF", 125.40, 0.84, 1.04, 126.10, 124.20, "R$ 980M", 18.5, "ETF"),
            StockQuote("SMAL11", "iShares Small Cap ETF", 104.20, 1.17, 1.20, 105.00, 102.80, "R$ 260M", 24.9, "ETF"),
            StockQuote("IVVB11", "iShares S&P 500 ETF", 348.50, 0.58, 2.00, 350.00, 345.80, "R$ 320M", 16.2, "ETF"),
            StockQuote("DIVO11", "It Now IDIV ETF", 91.30, 0.66, 0.60, 91.80, 90.50, "R$ 95M", 15.7, "ETF")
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
