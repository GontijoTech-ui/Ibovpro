package com.example.ui.screens

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CloudDownload
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.model.StockQuote
import com.example.util.formatBrl
import com.example.util.formatNumberPtBr
import com.example.util.formatPercent

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MarketScreen(
    stocks: List<StockQuote>,
    isRefreshing: Boolean,
    lastUpdatedAt: String?,
    onRefreshQuotes: () -> Unit,
    onLookupTicker: (String, (StockQuote?) -> Unit) -> Unit,
    onSelectStockForAi: (StockQuote) -> Unit
) {
    var searchQuery by remember { mutableStateOf("") }
    var isSearchingLive by remember { mutableStateOf(false) }
    var lookupFeedback by remember { mutableStateOf<String?>(null) }

    val filteredStocks = remember(stocks, searchQuery) {
        val q = searchQuery.trim()
        if (q.isBlank()) stocks
        else stocks.filter {
            it.ticker.contains(q, ignoreCase = true) ||
                it.companyName.contains(q, ignoreCase = true) ||
                it.sector.contains(q, ignoreCase = true)
        }
    }

    val normalizedQueryTicker = searchQuery.trim().uppercase()
    val canLookupCustom = normalizedQueryTicker.length >= 4 &&
        normalizedQueryTicker.all { it.isLetterOrDigit() } &&
        stocks.none { it.ticker.equals(normalizedQueryTicker, ignoreCase = true) && it.isLive }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text("Cotações & Mercado B3")
                        if (lastUpdatedAt != null) {
                            Text(
                                text = "Atualizado às $lastUpdatedAt",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                },
                actions = {
                    IconButton(
                        onClick = onRefreshQuotes,
                        enabled = !isRefreshing,
                        modifier = Modifier.testTag("market_refresh_button")
                    ) {
                        if (isRefreshing) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(20.dp),
                                strokeWidth = 2.dp
                            )
                        } else {
                            Icon(Icons.Default.Refresh, contentDescription = "Atualizar cotações")
                        }
                    }
                }
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            OutlinedTextField(
                value = searchQuery,
                onValueChange = {
                    searchQuery = it
                    lookupFeedback = null
                },
                singleLine = true,
                label = { Text("Buscar ativo (ex: POMO4, Vale, HGLG11)") },
                leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                modifier = Modifier.fillMaxWidth()
            )

            if (canLookupCustom) {
                OutlinedButton(
                    onClick = {
                        isSearchingLive = true
                        lookupFeedback = null
                        onLookupTicker(normalizedQueryTicker) { fetched ->
                            isSearchingLive = false
                            lookupFeedback = if (fetched != null) {
                                "Cotação real carregada: ${fetched.ticker} (${formatBrl(fetched.currentPrice)})"
                            } else {
                                "Não encontramos cotação ao vivo para $normalizedQueryTicker."
                            }
                        }
                    },
                    enabled = !isSearchingLive,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    if (isSearchingLive) {
                        CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                    } else {
                        Icon(Icons.Default.CloudDownload, contentDescription = null)
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Buscar cotação real de $normalizedQueryTicker na B3")
                }
            }

            if (lookupFeedback != null) {
                Text(
                    text = lookupFeedback!!,
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.primary
                )
            }

            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                verticalArrangement = Arrangement.spacedBy(8.dp),
                contentPadding = PaddingValues(bottom = 16.dp)
            ) {
                items(filteredStocks, key = { it.ticker }) { stock ->
                    val isPositive = stock.changePercent >= 0
                    val changeColor = if (isPositive) Color(0xFF4CAF50) else Color(0xFFEF5350)
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                if (!stock.isLive) {
                                    onLookupTicker(stock.ticker) { fetched ->
                                        onSelectStockForAi(fetched ?: stock)
                                    }
                                } else {
                                    onSelectStockForAi(stock)
                                }
                            },
                        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(16.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text(
                                        text = stock.ticker,
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Surface(
                                        color = MaterialTheme.colorScheme.secondaryContainer,
                                        shape = MaterialTheme.shapes.small
                                    ) {
                                        Text(
                                            text = stock.sector,
                                            style = MaterialTheme.typography.labelSmall,
                                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                            color = MaterialTheme.colorScheme.onSecondaryContainer,
                                            maxLines = 1
                                        )
                                    }
                                }
                                Text(
                                    text = stock.companyName,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = if (stock.isLive) {
                                        "Vol. est.: ${formatNumberPtBr(stock.volatility, 1)}% • Giro: ${stock.volume}"
                                    } else {
                                        "Toque para buscar cotação atual e análise IA"
                                    },
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.outline,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            Spacer(modifier = Modifier.width(12.dp))
                            Column(horizontalAlignment = Alignment.End) {
                                if (stock.isLive) {
                                    Text(
                                        text = formatBrl(stock.currentPrice),
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold,
                                        maxLines = 1,
                                        softWrap = false
                                    )
                                    Text(
                                        text = formatPercent(stock.changePercent),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = changeColor,
                                        fontWeight = FontWeight.Bold,
                                        maxLines = 1,
                                        softWrap = false
                                    )
                                } else {
                                    Text(
                                        text = "—",
                                        style = MaterialTheme.typography.titleMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Text(
                                    text = if (stock.isLive) "Analisar com IA" else "Buscar cotação",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.primary,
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
