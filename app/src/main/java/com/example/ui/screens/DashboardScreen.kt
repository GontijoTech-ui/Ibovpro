package com.example.ui.screens

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material.icons.filled.TrendingUp
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.local.PortfolioEntity
import com.example.data.model.StockQuote

@Composable
fun DashboardScreen(
    portfolioItems: List<PortfolioEntity>,
    stocks: List<StockQuote>,
    onAddAssetClick: () -> Unit,
    onDeleteAsset: (Long) -> Unit,
    onSelectStockForAi: (StockQuote) -> Unit
) {
    val stockMap = remember(stocks) { stocks.associateBy { it.ticker } }
    val ownedTickers = remember(portfolioItems) { portfolioItems.map { it.ticker }.toSet() }

    // Stocks NOT owned by user, sorted by momentum / attractiveness
    val attractiveOpportunities = remember(stocks, ownedTickers) {
        stocks.filter { it.ticker !in ownedTickers && it.changePercent >= 0 }
    }

    var totalInvested = 0.0
    var totalCurrentValue = 0.0

    portfolioItems.forEach { item ->
        val currentPrice = stockMap[item.ticker]?.currentPrice ?: item.averagePrice
        totalInvested += item.quantity * item.averagePrice
        totalCurrentValue += item.quantity * currentPrice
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
                .padding(innerPadding)
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer)
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Text(
                            text = "IBOVESPA (B3)",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "128.450 pts",
                                style = MaterialTheme.typography.headlineMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = Icons.Default.TrendingUp,
                                    contentDescription = null,
                                    tint = Color(0xFF2E7D32)
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(
                                    text = "+0.84%",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = Color(0xFF2E7D32),
                                    fontWeight = FontWeight.Bold
                                )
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
                            Column {
                                Text(text = "Valor Total", style = MaterialTheme.typography.bodySmall)
                                Text(
                                    text = "R$ %.2f".format(totalCurrentValue),
                                    style = MaterialTheme.typography.titleLarge,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                            Column(horizontalAlignment = Alignment.End) {
                                Text(text = "Lucro / Prejuízo", style = MaterialTheme.typography.bodySmall)
                                val isPositive = totalProfitLoss >= 0
                                Text(
                                    text = "${if (isPositive) "+" else ""}R$ %.2f (%.2f%%)".format(totalProfitLoss, totalProfitLossPercent),
                                    style = MaterialTheme.typography.bodyLarge,
                                    fontWeight = FontWeight.Bold,
                                    color = if (isPositive) Color(0xFF2E7D32) else Color(0xFFC62828)
                                )
                            }
                        }
                    }
                }
            }

            // Oportunidades / Ações Atrativas que Não Tenho
            if (attractiveOpportunities.isNotEmpty()) {
                item {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.tertiaryContainer)
                    ) {
                        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Default.LocalFireDepartment, contentDescription = null, tint = MaterialTheme.colorScheme.onTertiaryContainer)
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = "Alerta de Oportunidades (Ações Atrativas)",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onTertiaryContainer
                                )
                            }
                            Text(
                                text = "Ativos do Ibovespa que você não possui em carteira mas apresentam forte momento e volatilidade atrativa:",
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
                                        modifier = Modifier.padding(12.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Column {
                                            Text(text = "${opp.ticker} - ${opp.companyName}", fontWeight = FontWeight.Bold)
                                            Text(text = "Volatilidade: ${opp.volatility}%", style = MaterialTheme.typography.labelSmall)
                                        }
                                        Column(horizontalAlignment = Alignment.End) {
                                            Text(text = "R$ %.2f".format(opp.currentPrice), fontWeight = FontWeight.Bold)
                                            Text(text = "+%.2f%%".format(opp.changePercent), color = Color(0xFF2E7D32), fontWeight = FontWeight.Bold, style = MaterialTheme.typography.bodySmall)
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
                items(portfolioItems) { item ->
                    val quote = stockMap[item.ticker]
                    val currentPrice = quote?.currentPrice ?: item.averagePrice
                    val positionValue = item.quantity * currentPrice
                    val investedValue = item.quantity * item.averagePrice
                    val pnl = positionValue - investedValue
                    val pnlPct = if (investedValue > 0) (pnl / investedValue) * 100 else 0.0
                    val isPositive = pnl >= 0

                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(16.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = item.ticker,
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = "${item.quantity} ações • Méd.: R$ %.2f".format(item.averagePrice),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Text(
                                    text = "Atual: R$ %.2f".format(currentPrice),
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                            Column(horizontalAlignment = Alignment.End) {
                                Text(
                                    text = "R$ %.2f".format(positionValue),
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = "${if (isPositive) "+" else ""}R$ %.2f (%.2f%%)".format(pnl, pnlPct),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = if (isPositive) Color(0xFF2E7D32) else Color(0xFFC62828),
                                    fontWeight = FontWeight.Bold
                                )
                            }
                            Spacer(modifier = Modifier.width(8.dp))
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
