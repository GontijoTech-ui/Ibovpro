package com.example.ui.screens

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.local.AiAnalysisEntity
import com.example.data.local.PortfolioEntity
import com.example.data.model.StockQuote
import com.example.ui.ai.AiUiState
import com.example.ui.ai.AiStrategistViewModel
import com.example.util.formatBrl
import com.example.util.formatNumberPtBr
import com.example.util.formatPercent
import com.example.util.formatQuantity
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AiStrategistScreen(
    stocks: List<StockQuote>,
    portfolioItems: List<PortfolioEntity>,
    viewModel: AiStrategistViewModel,
    initialStock: StockQuote?,
    onResolveLiveQuote: suspend (StockQuote) -> StockQuote
) {
    var selectedStock by remember { mutableStateOf(initialStock ?: stocks.firstOrNull()) }
    var expanded by remember { mutableStateOf(false) }
    val coroutineScope = rememberCoroutineScope()

    val aiState by viewModel.uiState.collectAsStateWithLifecycle()
    val savedAnalyses by viewModel.savedAnalyses.collectAsStateWithLifecycle()
    val isHistoryLoaded by viewModel.isHistoryLoaded.collectAsStateWithLifecycle()
    val todayKey = remember { viewModel.todayDateKey() }

    fun buildPortfolioContext(targetStock: StockQuote): String {
        if (portfolioItems.isEmpty()) {
            return "A carteira está vazia no momento. O usuário ainda não possui ${targetStock.ticker} nem outros ativos cadastrados."
        }

        val priceMap = stocks.associateBy { it.ticker.trim().uppercase() }
        val grouped = portfolioItems.groupBy { it.ticker.trim().uppercase() }
        var totalPortfolioValue = 0.0
        val summaryLines = mutableListOf<String>()

        grouped.forEach { (ticker, items) ->
            val totalQty = items.sumOf { it.quantity }
            val totalInvested = items.sumOf { it.quantity * it.averagePrice }
            val avgPrice = if (totalQty > 0.0) totalInvested / totalQty else 0.0
            val livePrice = if (ticker.equals(targetStock.ticker, ignoreCase = true) && targetStock.currentPrice > 0.0) {
                targetStock.currentPrice
            } else {
                priceMap[ticker]?.takeIf { it.isLive && it.currentPrice > 0.0 }?.currentPrice ?: avgPrice
            }
            val currentValue = totalQty * livePrice
            totalPortfolioValue += currentValue
            val pnlPct = if (totalInvested > 0.0) ((currentValue - totalInvested) / totalInvested) * 100.0 else 0.0
            summaryLines.add(
                "- $ticker: ${formatQuantity(totalQty)} ações | PM ${formatBrl(avgPrice)} | Valor atual aprox. ${formatBrl(currentValue)} | Resultado ${formatPercent(pnlPct)}"
            )
        }

        val targetKey = targetStock.ticker.trim().uppercase()
        val targetItems = grouped[targetKey].orEmpty()
        return buildString {
            if (targetItems.isNotEmpty()) {
                val qty = targetItems.sumOf { it.quantity }
                val invested = targetItems.sumOf { it.quantity * it.averagePrice }
                val avgPrice = if (qty > 0.0) invested / qty else 0.0
                val refPrice = if (targetStock.currentPrice > 0.0) targetStock.currentPrice else avgPrice
                val currentValue = qty * refPrice
                val pnlValue = currentValue - invested
                val pnlPct = if (invested > 0.0) (pnlValue / invested) * 100.0 else 0.0
                val weightPct = if (totalPortfolioValue > 0.0) (currentValue / totalPortfolioValue) * 100.0 else 0.0
                val dates = targetItems.map { it.purchaseDate }.filter { it.isNotBlank() }.distinct().joinToString(", ")

                appendLine("O investidor JÁ POSSUI $targetKey na carteira:")
                appendLine("- Quantidade total: ${formatQuantity(qty)} ações")
                appendLine("- Preço médio (PM): ${formatBrl(avgPrice)}")
                appendLine("- Total investido: ${formatBrl(invested)} | Valor atual: ${formatBrl(currentValue)}")
                appendLine("- Lucro/Prejuízo atual: ${formatBrl(pnlValue)} (${formatPercent(pnlPct)})")
                appendLine("- Peso estimado na carteira: ${formatNumberPtBr(weightPct, 1)}%")
                if (dates.isNotBlank()) appendLine("- Datas de compra registradas: $dates")
            } else {
                appendLine("O investidor AINDA NÃO POSSUI $targetKey na carteira (avalie como possível nova entrada e diversificação).")
            }
            appendLine("Valor total estimado da carteira: ${formatBrl(totalPortfolioValue)} (${grouped.size} ativo(s)).")
            appendLine("Resumo das posições:")
            summaryLines.forEach { appendLine(it) }
        }.trim()
    }

    fun analyzeStock(stock: StockQuote) {
        coroutineScope.launch {
            val resolved = onResolveLiveQuote(stock)
            selectedStock = resolved
            viewModel.generateStrategies(
                ticker = resolved.ticker,
                currentPrice = resolved.currentPrice,
                volatility = resolved.volatility,
                companyName = resolved.companyName,
                portfolioContext = buildPortfolioContext(resolved)
            )
        }
    }

    fun restoreOrAnalyze(stock: StockQuote) {
        val savedToday = savedAnalyses.firstOrNull {
            it.ticker.equals(stock.ticker, ignoreCase = true) && it.dateKey == todayKey
        }
        if (savedToday != null) {
            viewModel.loadSavedAnalysis(savedToday)
        } else {
            analyzeStock(stock)
        }
    }

    LaunchedEffect(initialStock?.ticker, isHistoryLoaded) {
        if (!isHistoryLoaded) return@LaunchedEffect
        val target = initialStock ?: stocks.firstOrNull() ?: return@LaunchedEffect
        if (selectedStock?.ticker != target.ticker) {
            selectedStock = target
            restoreOrAnalyze(target)
        } else if (aiState is AiUiState.Idle) {
            val savedToday = savedAnalyses.firstOrNull {
                it.ticker.equals(target.ticker, ignoreCase = true) && it.dateKey == todayKey
            }
            if (savedToday != null) {
                viewModel.loadSavedAnalysis(savedToday)
            }
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Estrategista IA de Ações (B3)") }
            )
        }
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
                ) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Text(
                            text = "Selecione o Ativo para Análise Simples",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold
                        )
                        ExposedDropdownMenuBox(
                            expanded = expanded,
                            onExpandedChange = { expanded = !expanded }
                        ) {
                            OutlinedTextField(
                                value = selectedStock?.let { "${it.ticker} - ${it.companyName}" } ?: "",
                                onValueChange = {},
                                readOnly = true,
                                label = { Text("Ativo B3") },
                                trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = expanded) },
                                modifier = Modifier
                                    .menuAnchor(ExposedDropdownMenuAnchorType.PrimaryNotEditable, enabled = true)
                                    .fillMaxWidth()
                            )
                            ExposedDropdownMenu(
                                expanded = expanded,
                                onDismissRequest = { expanded = false },
                                modifier = Modifier.heightIn(max = 280.dp)
                            ) {
                                stocks.forEach { stock ->
                                    DropdownMenuItem(
                                        text = {
                                            val suffix = if (stock.isLive) " (${formatBrl(stock.currentPrice)})" else ""
                                            Text("${stock.ticker} - ${stock.companyName}$suffix")
                                        },
                                        onClick = {
                                            selectedStock = stock
                                            expanded = false
                                            restoreOrAnalyze(stock)
                                        }
                                    )
                                }
                            }
                        }

                        selectedStock?.let { current ->
                            val matches = portfolioItems.filter {
                                it.ticker.equals(current.ticker, ignoreCase = true)
                            }
                            Surface(
                                modifier = Modifier.fillMaxWidth(),
                                color = if (matches.isNotEmpty()) {
                                    MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f)
                                } else {
                                    MaterialTheme.colorScheme.surface
                                },
                                shape = MaterialTheme.shapes.small
                            ) {
                                val text = if (matches.isNotEmpty()) {
                                    val qty = matches.sumOf { it.quantity }
                                    val invested = matches.sumOf { it.quantity * it.averagePrice }
                                    val pm = if (qty > 0.0) invested / qty else 0.0
                                    val refPrice = if (current.isLive && current.currentPrice > 0.0) current.currentPrice else pm
                                    val pnlPct = if (invested > 0.0) ((qty * refPrice - invested) / invested) * 100.0 else 0.0
                                    "Na carteira: ${formatQuantity(qty)} ações • PM ${formatBrl(pm)} • ${formatPercent(pnlPct)}"
                                } else {
                                    "Você não possui ${current.ticker} na carteira — análise avaliará como nova entrada."
                                }
                                Text(
                                    text = text,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                    style = MaterialTheme.typography.bodySmall,
                                    fontWeight = if (matches.isNotEmpty()) FontWeight.SemiBold else FontWeight.Normal,
                                    color = if (matches.isNotEmpty()) {
                                        MaterialTheme.colorScheme.onPrimaryContainer
                                    } else {
                                        MaterialTheme.colorScheme.onSurfaceVariant
                                    }
                                )
                            }
                        }

                        Button(
                            onClick = {
                                selectedStock?.let { analyzeStock(it) }
                            },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Icon(Icons.Default.AutoAwesome, contentDescription = null)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Analisar Ação (Consultoria IA)")
                        }
                    }
                }
            }

            when (val state = aiState) {
                is AiUiState.Idle -> {
                    item {
                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
                        ) {
                            Column(
                                modifier = Modifier.padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text(
                                    text = "Pronto para analisar",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = "Toque em \"Analisar Ação (Consultoria IA)\" acima para gerar 3 planos simples e salvar automaticamente no seu histórico do dia.",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
                is AiUiState.Loading -> {
                    item {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(250.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                CircularProgressIndicator()
                                Spacer(modifier = Modifier.height(16.dp))
                                Text(
                                    text = "A IA está avaliando o ativo, sua carteira atual e montando um parecer consultivo com 3 planos de compra e venda...",
                                    textAlign = TextAlign.Center
                                )
                            }
                        }
                    }
                }
                is AiUiState.Error -> {
                    item {
                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.errorContainer)
                        ) {
                            Column(
                                modifier = Modifier.padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Text(
                                    text = "Erro na Geração por IA",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = MaterialTheme.colorScheme.onErrorContainer,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = state.message,
                                    color = MaterialTheme.colorScheme.onErrorContainer
                                )
                                Button(
                                    onClick = {
                                        selectedStock?.let { analyzeStock(it) }
                                    },
                                    modifier = Modifier.testTag("retry_ai_button")
                                ) {
                                    Icon(Icons.Default.Refresh, contentDescription = null)
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text("Tentar novamente")
                                }
                            }
                        }
                    }
                }
                is AiUiState.Success -> {
                    val resp = state.data

                    item {
                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.tertiaryContainer)
                        ) {
                            Column(modifier = Modifier.padding(16.dp)) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(Icons.Default.Info, contentDescription = null, tint = MaterialTheme.colorScheme.onTertiaryContainer)
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        text = "Diagnóstico Executivo (${resp.ticker})",
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onTertiaryContainer
                                    )
                                }
                                Spacer(modifier = Modifier.height(8.dp))
                                Text(
                                    text = resp.relevantFactsSummary,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onTertiaryContainer
                                )
                                Spacer(modifier = Modifier.height(8.dp))
                                Text(
                                    text = "Volatilidade Histórica (1m): ${formatNumberPtBr(resp.volatility, 1)}% | Preço Ref.: ${formatBrl(resp.currentPrice)}",
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.onTertiaryContainer
                                )
                                state.savedLabel?.let { label ->
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Text(
                                        text = label,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onTertiaryContainer.copy(alpha = 0.85f)
                                    )
                                }
                            }
                        }
                    }

                    item {
                        Text(
                            text = "3 Planos Simples de Compra e Venda",
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold
                        )
                    }

                    items(resp.strategies) { strategy ->
                        val isDark = MaterialTheme.colorScheme.background.red < 0.5f
                        val gainBg = if (isDark) Color(0xFF1B3A23) else Color(0xFFE8F5E9)
                        val gainFg = if (isDark) Color(0xFF81C784) else Color(0xFF1B5E20)
                        val lossBg = if (isDark) Color(0xFF3E1D1F) else Color(0xFFFFEBEE)
                        val lossFg = if (isDark) Color(0xFFEF9A9A) else Color(0xFFB71C1C)

                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            elevation = CardDefaults.cardElevation(defaultElevation = 3.dp)
                        ) {
                            Column(
                                modifier = Modifier.padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Surface(
                                        color = MaterialTheme.colorScheme.primaryContainer,
                                        shape = MaterialTheme.shapes.small
                                    ) {
                                        Text(
                                            text = strategy.horizon.uppercase(),
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                            style = MaterialTheme.typography.labelMedium,
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.onPrimaryContainer
                                        )
                                    }
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Surface(
                                        color = if (strategy.riskLevel.equals("Alto", ignoreCase = true)) {
                                            MaterialTheme.colorScheme.errorContainer
                                        } else {
                                            MaterialTheme.colorScheme.secondaryContainer
                                        },
                                        shape = MaterialTheme.shapes.small
                                    ) {
                                        Text(
                                            text = "Risco: ${strategy.riskLevel}",
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.Bold,
                                            color = if (strategy.riskLevel.equals("Alto", ignoreCase = true)) {
                                                MaterialTheme.colorScheme.onErrorContainer
                                            } else {
                                                MaterialTheme.colorScheme.onSecondaryContainer
                                            }
                                        )
                                    }
                                }

                                Text(
                                    text = strategy.strategyName,
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold
                                )

                                HorizontalDivider()

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    Column(
                                        modifier = Modifier.weight(1f),
                                        verticalArrangement = Arrangement.spacedBy(2.dp)
                                    ) {
                                        Text(
                                            text = "Ação / Preço Ref.",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                        Text(
                                            text = "${strategy.optionType} • ${formatBrl(strategy.strikePrice)}",
                                            style = MaterialTheme.typography.bodyMedium,
                                            fontWeight = FontWeight.SemiBold
                                        )
                                    }
                                    Column(
                                        modifier = Modifier.weight(1f),
                                        horizontalAlignment = Alignment.End,
                                        verticalArrangement = Arrangement.spacedBy(2.dp)
                                    ) {
                                        Text(
                                            text = "Prazo Estimado",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                        Text(
                                            text = strategy.expiration,
                                            style = MaterialTheme.typography.bodyMedium,
                                            fontWeight = FontWeight.SemiBold,
                                            textAlign = TextAlign.End
                                        )
                                    }
                                }

                                Surface(
                                    modifier = Modifier.fillMaxWidth(),
                                    color = MaterialTheme.colorScheme.surfaceVariant,
                                    shape = MaterialTheme.shapes.small
                                ) {
                                    Column(
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                        verticalArrangement = Arrangement.spacedBy(2.dp)
                                    ) {
                                        Text(
                                            text = "Stop / Lote sugerido",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                        Text(
                                            text = strategy.estimatedCostOrCredit,
                                            style = MaterialTheme.typography.bodyMedium,
                                            fontWeight = FontWeight.SemiBold,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }

                                Column(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Surface(
                                        modifier = Modifier.fillMaxWidth(),
                                        color = gainBg,
                                        shape = MaterialTheme.shapes.small
                                    ) {
                                        Text(
                                            text = "Objetivo de Lucro: ${strategy.maxGain}",
                                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                            style = MaterialTheme.typography.bodySmall,
                                            color = gainFg,
                                            fontWeight = FontWeight.SemiBold
                                        )
                                    }
                                    Surface(
                                        modifier = Modifier.fillMaxWidth(),
                                        color = lossBg,
                                        shape = MaterialTheme.shapes.small
                                    ) {
                                        Text(
                                            text = "Risco / Limite de Perda: ${strategy.maxLoss}",
                                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                            style = MaterialTheme.typography.bodySmall,
                                            color = lossFg,
                                            fontWeight = FontWeight.SemiBold
                                        )
                                    }
                                }

                                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Text(
                                        text = "Parecer do Consultor:",
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(
                                        text = strategy.educationalRationale,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }
                }
            }

            if (savedAnalyses.isNotEmpty()) {
                item {
                    HorizontalDivider(modifier = Modifier.padding(top = 4.dp))
                }
                item {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.History,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary
                        )
                        Text(
                            text = "Análises Salvas (${savedAnalyses.size})",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }

                items(savedAnalyses, key = { it.id }) { item ->
                    SavedAnalysisRow(
                        entity = item,
                        subtitle = viewModel.formatSavedLabel(item),
                        onOpen = {
                            selectedStock = stocks.firstOrNull {
                                it.ticker.equals(item.ticker, ignoreCase = true)
                            } ?: StockQuote(
                                ticker = item.ticker,
                                companyName = item.companyName,
                                currentPrice = item.currentPrice,
                                changePercent = 0.0,
                                changeValue = 0.0,
                                high = item.currentPrice,
                                low = item.currentPrice,
                                volume = "—",
                                volatility = item.volatility,
                                sector = "B3"
                            )
                            viewModel.loadSavedAnalysis(item)
                        },
                        onDelete = { viewModel.deleteSavedAnalysis(item.id) }
                    )
                }
            }
        }
    }
}

@Composable
private fun SavedAnalysisRow(
    entity: AiAnalysisEntity,
    subtitle: String,
    onOpen: () -> Unit,
    onDelete: () -> Unit
) {
    Card(
        onClick = onOpen,
        modifier = Modifier
            .fillMaxWidth()
            .testTag("saved_analysis_card_${entity.id}"),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 14.dp, end = 4.dp, top = 10.dp, bottom = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Text(
                    text = "${entity.ticker} • ${entity.companyName}",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "$subtitle • Ref.: ${formatBrl(entity.currentPrice)}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            IconButton(
                onClick = onDelete,
                modifier = Modifier.testTag("delete_saved_analysis_${entity.id}")
            ) {
                Icon(
                    imageVector = Icons.Default.Delete,
                    contentDescription = "Excluir análise salva de ${entity.ticker}",
                    tint = MaterialTheme.colorScheme.error
                )
            }
        }
    }
}
