package com.example.ui.screens

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.TrendingDown
import androidx.compose.material.icons.automirrored.filled.TrendingUp
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.local.PortfolioEntity
import com.example.data.model.IndexQuote
import com.example.data.model.StockQuote
import com.example.util.formatBrl
import com.example.util.formatNumberPtBr
import com.example.util.formatPercent
import com.example.util.formatQuantity

@Composable
fun DashboardScreen(
    portfolioItems: List<PortfolioEntity>,
    stocks: List<StockQuote>,
    ibovespaIndex: IndexQuote?,
    isRefreshing: Boolean,
    lastUpdatedAt: String?,
    quoteError: String?,
    onRefreshQuotes: () -> Unit,
    onAddAssetClick: () -> Unit,
    onDeleteAsset: (Long) -> Unit,
    onSelectStockForAi: (StockQuote) -> Unit
) {
    val stockMap = remember(stocks) { stocks.associateBy { it.ticker } }
    val ownedTickers = remember(portfolioItems) { portfolioItems.map { it.ticker }.toSet() }

    val attractiveOpportunities = remember(stocks, ownedTickers) {
        stocks
            .filter { it.isLive && it.ticker !in ownedTickers && it.changePercent > 0.0 }
            .sortedByDescending { it.changePercent }
    }

    var totalInvested = 0.0
    var totalCurrentValue = 0.0
    var missingLiveCount = 0

    portfolioItems.forEach { item ->
        val quote = stockMap[item.ticker]
        val livePrice = if (quote?.isLive == true) quote.currentPrice else null
        if (livePrice == null) missingLiveCount++
        totalInvested += item.quantity * item.averagePrice
        totalCurrentValue += item.quantity * (livePrice ?: item.averagePrice)
    }

    val totalProfitLoss = totalCurrentValue - totalInvested
    val totalProfitLossPercent = if (totalInvested > 0) (totalProfitLoss / totalInvested) * 100 else 0.0

    Scaffold(
        floatingActionButton = {
            FloatingActionButton(
                onClick = onAddAssetClick,
                modifier = Modifier.testTag("fab_add_asset")
            ) {
                Icon(Icons.Default.Add, contentDescription = "Adicionar Ativo")
            }
        }
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentPadding = PaddingValues(start = 16.dp, top = 16.dp, end = 16.dp, bottom = 96.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer)
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "IBOVESPA (B3)",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer
                                )
                                val statusText = when {
                                    isRefreshing -> "Atualizando cotações..."
                                    lastUpdatedAt != null -> "Atualizado às $lastUpdatedAt • Yahoo Finance"
                                    else -> "Aguardando cotações da B3"
                                }
                                Text(
                                    text = statusText,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.78f),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            IconButton(
                                onClick = onRefreshQuotes,
                                enabled = !isRefreshing,
                                modifier = Modifier.testTag("refresh_quotes_button")
                            ) {
                                if (isRefreshing) {
                                    CircularProgressIndicator(
                                        modifier = Modifier.size(20.dp),
                                        strokeWidth = 2.dp,
                                        color = MaterialTheme.colorScheme.onPrimaryContainer
                                    )
                                } else {
                                    Icon(
                                        imageVector = Icons.Default.Refresh,
                                        contentDescription = "Atualizar cotações",
                                        tint = MaterialTheme.colorScheme.onPrimaryContainer
                                    )
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(6.dp))

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = ibovespaIndex?.let { "${formatNumberPtBr(it.points, 0)} pts" } ?: "— pts",
                                style = MaterialTheme.typography.headlineMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onPrimaryContainer,
                                maxLines = 1
                            )
                            if (ibovespaIndex != null) {
                                val positive = ibovespaIndex.changePercent >= 0
                                val accentColor = if (positive) Color(0xFF4CAF50) else Color(0xFFEF5350)
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(
                                        imageVector = if (positive) Icons.AutoMirrored.Filled.TrendingUp else Icons.AutoMirrored.Filled.TrendingDown,
                                        contentDescription = null,
                                        tint = accentColor
                                    )
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text(
                                        text = formatPercent(ibovespaIndex.changePercent),
                                        style = MaterialTheme.typography.titleMedium,
                                        color = accentColor,
                                        fontWeight = FontWeight.Bold,
                                        maxLines = 1,
                                        softWrap = false
                                    )
                                }
                            }
                        }
                    }
                }
            }

            if (quoteError != null) {
                item {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.errorContainer)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 12.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = quoteError,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onErrorContainer,
                                modifier = Modifier.weight(1f)
                            )
                            TextButton(onClick = onRefreshQuotes) {
                                Text("Tentar")
                            }
                        }
                    }
                }
            }

            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    elevation = CardDefaults.cardElevation(defaultElevation = 4.dp)
                ) {
                    Column(modifier = Modifier.padding(20.dp)) {
                        Text(
                            text = "Resumo da Carteira",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        Spacer(modifier = Modifier.height(12.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(text = "Valor Total", style = MaterialTheme.typography.bodySmall)
                                Text(
                                    text = formatBrl(totalCurrentValue),
                                    style = MaterialTheme.typography.titleLarge,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1
                                )
                            }
                            Spacer(modifier = Modifier.width(12.dp))
                            Column(horizontalAlignment = Alignment.End) {
                                Text(text = "Lucro / Prejuízo", style = MaterialTheme.typography.bodySmall)
                                val isPositive = totalProfitLoss >= 0
                                val pnlColor = if (isPositive) Color(0xFF4CAF50) else Color(0xFFEF5350)
                                Text(
                                    text = "${if (isPositive) "+" else ""}${formatBrl(totalProfitLoss)}",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = pnlColor,
                                    maxLines = 1,
                                    softWrap = false
                                )
                                Text(
                                    text = "(${formatPercent(totalProfitLossPercent)})",
                                    style = MaterialTheme.typography.bodySmall,
                                    fontWeight = FontWeight.SemiBold,
                                    color = pnlColor
                                )
                            }
                        }
                        if (missingLiveCount > 0 && portfolioItems.isNotEmpty()) {
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(
                                text = if (isRefreshing) "Buscando cotação atual de $missingLiveCount ativo(s)..."
                                else "$missingLiveCount ativo(s) sem cotação ao vivo ainda (exibindo preço médio).",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }

            if (attractiveOpportunities.isNotEmpty()) {
                item {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.tertiaryContainer)
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    Icons.Default.LocalFireDepartment,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onTertiaryContainer
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = "Alerta de Oportunidades (Ações Atrativas)",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onTertiaryContainer
                                )
                            }
                            Text(
                                text = "Ativos com cotação real em alta que você ainda não possui em carteira:",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onTertiaryContainer
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            attractiveOpportunities.take(3).forEach { opp ->
                                Surface(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable { onSelectStockForAi(opp) },
                                    color = MaterialTheme.colorScheme.surface,
                                    shape = MaterialTheme.shapes.small
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(12.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = "${opp.ticker} - ${opp.companyName}",
                                                fontWeight = FontWeight.Bold,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            Text(
                                                text = "Volatilidade est.: ${formatNumberPtBr(opp.volatility, 1)}%",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                        Spacer(modifier = Modifier.width(12.dp))
                                        Column(horizontalAlignment = Alignment.End) {
                                            Text(
                                                text = formatBrl(opp.currentPrice),
                                                fontWeight = FontWeight.Bold,
                                                maxLines = 1,
                                                softWrap = false
                                            )
                                            Text(
                                                text = formatPercent(opp.changePercent),
                                                color = Color(0xFF4CAF50),
                                                fontWeight = FontWeight.Bold,
                                                style = MaterialTheme.typography.bodySmall,
                                                maxLines = 1,
                                                softWrap = false
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            item {
                Text(
                    text = "Meus Ativos no Ibovespa",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold
                )
            }

            if (portfolioItems.isEmpty()) {
                item {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(32.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "Nenhum ativo cadastrado na carteira.\nToque no botão + para adicionar.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            } else {
                items(portfolioItems, key = { it.id }) { item ->
                    val quote = stockMap[item.ticker]
                    val hasLiveQuote = quote?.isLive == true
                    val currentPrice = if (hasLiveQuote) quote!!.currentPrice else item.averagePrice
                    val positionValue = item.quantity * currentPrice
                    val investedValue = item.quantity * item.averagePrice
                    val pnl = positionValue - investedValue
                    val pnlPct = if (investedValue > 0) (pnl / investedValue) * 100 else 0.0
                    val isPositive = pnl >= 0
                    val pnlColor = if (isPositive) Color(0xFF4CAF50) else Color(0xFFEF5350)

                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                if (quote != null) onSelectStockForAi(quote)
                            },
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(start = 16.dp, top = 14.dp, bottom = 14.dp, end = 4.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text(
                                        text = item.ticker,
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold
                                    )
                                    if (hasLiveQuote) {
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text(
                                            text = "• Ao vivo",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = Color(0xFF4CAF50)
                                        )
                                    }
                                }
                                Text(
                                    text = "${formatQuantity(item.quantity)} ações • Méd.: ${formatBrl(item.averagePrice)}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = when {
                                        hasLiveQuote -> "Atual: ${formatBrl(currentPrice)} (${formatPercent(quote!!.changePercent)})"
                                        isRefreshing -> "Atualizando cotação..."
                                        else -> "Sem cotação ao vivo"
                                    },
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            Spacer(modifier = Modifier.width(8.dp))
                            Column(horizontalAlignment = Alignment.End) {
                                Text(
                                    text = formatBrl(positionValue),
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    softWrap = false
                                )
                                if (hasLiveQuote) {
                                    Text(
                                        text = "${if (isPositive) "+" else ""}${formatBrl(pnl)}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = pnlColor,
                                        fontWeight = FontWeight.Bold,
                                        maxLines = 1,
                                        softWrap = false
                                    )
                                    Text(
                                        text = formatPercent(pnlPct),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = pnlColor,
                                        fontWeight = FontWeight.SemiBold,
                                        maxLines = 1,
                                        softWrap = false
                                    )
                                } else {
                                    Text(
                                        text = if (isRefreshing) "Calculando..." else "—",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                            IconButton(onClick = { onDeleteAsset(item.id) }) {
                                Icon(
                                    Icons.Default.Delete,
                                    contentDescription = "Excluir",
                                    tint = MaterialTheme.colorScheme.error
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
