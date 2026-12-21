package com.example.ui.screens

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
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
import com.example.data.model.StockQuote
import com.example.ui.ai.AiUiState
import com.example.ui.ai.AiStrategistViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AiStrategistScreen(
    stocks: List<StockQuote>,
    viewModel: AiStrategistViewModel,
    initialStock: StockQuote?
) {
    var selectedStock by remember { mutableStateOf(initialStock ?: stocks.firstOrNull()) }
    var expanded by remember { mutableStateOf(false) }

    val aiState by viewModel.uiState.collectAsStateWithLifecycle()

    LaunchedEffect(initialStock?.ticker) {
        val target = initialStock ?: stocks.firstOrNull() ?: return@LaunchedEffect
        if (selectedStock?.ticker != target.ticker) {
            selectedStock = target
            viewModel.generateStrategies(
                ticker = target.ticker,
                currentPrice = target.currentPrice,
                volatility = target.volatility,
                companyName = target.companyName
            )
        } else if (aiState is AiUiState.Idle) {
            viewModel.generateStrategies(
                ticker = target.ticker,
                currentPrice = target.currentPrice,
                volatility = target.volatility,
                companyName = target.companyName
            )
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Estrategista IA de Opções (B3)") }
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
                            text = "Selecione o Ativo para Análise Avançada",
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
                                onDismissRequest = { expanded = false }
                            ) {
                                stocks.forEach { stock ->
                                    DropdownMenuItem(
                                        text = { Text("${stock.ticker} - ${stock.companyName} (Vol: ${stock.volatility}%)") },
                                        onClick = {
                                            selectedStock = stock
                                            expanded = false
                                            viewModel.generateStrategies(
                                                stock.ticker,
                                                stock.currentPrice,
                                                stock.volatility,
                                                stock.companyName
                                            )
                                        }
                                    )
                                }
                            }
                        }

                        Button(
                            onClick = {
                                selectedStock?.let {
                                    viewModel.generateStrategies(it.ticker, it.currentPrice, it.volatility, it.companyName)
                                }
                            },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Icon(Icons.Default.AutoAwesome, contentDescription = null)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Simular Estratégias & Fatos Relevantes com IA")
                        }
                    }
                }
            }

            when (val state = aiState) {
                is AiUiState.Idle, is AiUiState.Loading -> {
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
                                    text = "A Inteligência Artificial está analisando a volatilidade, fatos relevantes e simulando 3 estratégias de opções (Calls e Puts)...",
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
                                        selectedStock?.let {
                                            viewModel.generateStrategies(
                                                it.ticker,
                                                it.currentPrice,
                                                it.volatility,
                                                it.companyName
                                            )
                                        }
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
                                        text = "Fatos Relevantes & Sondagem (${resp.ticker})",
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
                                    text = "Volatilidade Implícita Atual: ${resp.volatility}% | Preço Ref: R$ ${resp.currentPrice}",
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.onTertiaryContainer
                                )
                            }
                        }
                    }

                    item {
                        Text(
                            text = "3 Estratégias Educacionais de Opções",
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold
                        )
                    }

                    items(resp.strategies) { strategy ->
                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            elevation = CardDefaults.cardElevation(defaultElevation = 3.dp)
                        ) {
                            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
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
                                    Surface(
                                        color = if (strategy.riskLevel == "Alto") MaterialTheme.colorScheme.errorContainer else MaterialTheme.colorScheme.secondaryContainer,
                                        shape = MaterialTheme.shapes.small
                                    ) {
                                        Text(
                                            text = "Risco: ${strategy.riskLevel}",
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                }

                                Text(
                                    text = strategy.strategyName,
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold
                                )

                                HorizontalDivider()

                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                    Column {
                                        Text(text = "Tipo / Strike", style = MaterialTheme.typography.labelSmall)
                                        Text(text = "${strategy.optionType} • R$ %.2f".format(strategy.strikePrice), fontWeight = FontWeight.SemiBold)
                                    }
                                    Column {
                                        Text(text = "Vencimento", style = MaterialTheme.typography.labelSmall)
                                        Text(text = strategy.expiration, fontWeight = FontWeight.SemiBold)
                                    }
                                    Column(horizontalAlignment = Alignment.End) {
                                        Text(text = "Custo / Crédito", style = MaterialTheme.typography.labelSmall)
                                        Text(text = strategy.estimatedCostOrCredit, fontWeight = FontWeight.SemiBold)
                                    }
                                }

                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                    Text(text = "Lucro Máx: ${strategy.maxGain}", style = MaterialTheme.typography.bodySmall, color = Color(0xFF2E7D32), fontWeight = FontWeight.Bold)
                                    Text(text = "Prejuízo Máx: ${strategy.maxLoss}", style = MaterialTheme.typography.bodySmall, color = Color(0xFFC62828), fontWeight = FontWeight.Bold)
                                }

                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = "Fundamentação Educacional:",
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
    }
}
