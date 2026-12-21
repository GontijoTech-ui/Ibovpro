package com.example.ui.screens

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.local.PriceAlertEntity
import com.example.data.model.StockQuote

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AlertsScreen(
    alerts: List<PriceAlertEntity>,
    stocks: List<StockQuote>,
    onAddAlert: (ticker: String, price: Double, condition: String) -> Unit,
    onDeleteAlert: (Long) -> Unit,
    onToggleAlert: (Long, Boolean) -> Unit
) {
    var showDialog by remember { mutableStateOf(false) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Alertas de Variação de Preço") }
            )
        },
        floatingActionButton = {
            FloatingActionButton(
                onClick = { showDialog = true },
                modifier = Modifier.testTag("fab_add_alert")
            ) {
                Icon(Icons.Default.Add, contentDescription = "Adicionar Alerta")
            }
        }
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer)
                ) {
                    Row(
                        modifier = Modifier.padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Default.NotificationsActive, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                        Spacer(modifier = Modifier.width(12.dp))
                        Column {
                            Text(
                                text = "Notificações Push Personalizadas",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                            Text(
                                text = "Configure alertas para ser notificado quando o ativo atingir preços-alvo definidos (Alta ou Queda).",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                        }
                    }
                }
            }

            if (alerts.isEmpty()) {
                item {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(32.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "Nenhum alerta configurado.\nToque em + para criar um alerta de preço.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            } else {
                items(alerts) { alert ->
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
                                    text = alert.ticker,
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold
                                )
                                Spacer(modifier = Modifier.height(2.dp))
                                Text(
                                    text = "Condição: Preço ${if (alert.condition == "ABOVE") "Acima" else "Abaixo"} de R$ %.2f".format(alert.targetPrice),
                                    style = MaterialTheme.typography.bodyMedium
                                )
                            }
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Switch(
                                    checked = alert.isActive,
                                    onCheckedChange = { onToggleAlert(alert.id, alert.isActive) }
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                IconButton(onClick = { onDeleteAlert(alert.id) }) {
                                    Icon(Icons.Default.Delete, contentDescription = "Excluir Alerta", tint = MaterialTheme.colorScheme.error)
                                }
                            }
                        }
                    }
                }
            }
        }

        if (showDialog) {
            AddAlertDialog(
                stocks = stocks,
                onDismiss = { showDialog = false },
                onConfirm = { ticker, price, cond ->
                    onAddAlert(ticker, price, cond)
                    showDialog = false
                }
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddAlertDialog(
    stocks: List<StockQuote>,
    onDismiss: () -> Unit,
    onConfirm: (String, Double, String) -> Unit
) {
    var searchQuery by remember { mutableStateOf("") }
    var selectedStock by remember { mutableStateOf<StockQuote?>(null) }
    var expanded by remember { mutableStateOf(false) }
    var priceText by remember { mutableStateOf("") }
    var condition by remember { mutableStateOf("ABOVE") }

    val filteredStocks by remember(stocks, searchQuery) {
        derivedStateOf {
            val q = searchQuery.trim()
            if (q.isBlank()) stocks
            else stocks.filter {
                it.ticker.contains(q, ignoreCase = true) ||
                    it.companyName.contains(q, ignoreCase = true) ||
                    it.sector.contains(q, ignoreCase = true)
            }
        }
    }

    val exactMatch = remember(stocks, searchQuery) {
        val q = searchQuery.trim()
        stocks.firstOrNull { it.ticker.equals(q, ignoreCase = true) }
    }

    val normalizedTicker = (selectedStock?.ticker ?: exactMatch?.ticker ?: searchQuery.trim()).uppercase()
    val parsedPrice = priceText.trim().replace(",", ".").toDoubleOrNull() ?: 0.0
    val canSave = normalizedTicker.isNotBlank() && parsedPrice > 0.0

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Novo Alerta de Preço") },
        text = {
            Column(modifier = Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                ExposedDropdownMenuBox(
                    expanded = expanded,
                    onExpandedChange = { expanded = it }
                ) {
                    OutlinedTextField(
                        value = searchQuery,
                        onValueChange = { input ->
                            searchQuery = input
                            selectedStock = stocks.firstOrNull {
                                it.ticker.equals(input.trim(), ignoreCase = true)
                            }
                            if (selectedStock?.isLive == true && priceText.isBlank()) {
                                priceText = "%.2f".format(java.util.Locale.US, selectedStock!!.currentPrice)
                            }
                            expanded = true
                        },
                        singleLine = true,
                        label = { Text("Pesquisar ativo (B3)") },
                        placeholder = { Text("Ex: VALE3, Itaú, BOVA11") },
                        trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = expanded) },
                        modifier = Modifier
                            .menuAnchor(ExposedDropdownMenuAnchorType.PrimaryEditable, enabled = true)
                            .fillMaxWidth()
                            .testTag("alert_asset_search_input")
                    )
                    ExposedDropdownMenu(
                        expanded = expanded,
                        onDismissRequest = { expanded = false },
                        modifier = Modifier.heightIn(max = 240.dp)
                    ) {
                        val visible = filteredStocks.take(15)
                        visible.forEach { stock ->
                            DropdownMenuItem(
                                text = {
                                    val label = if (stock.isLive) {
                                        "${stock.ticker} - ${stock.companyName} (${com.example.util.formatBrl(stock.currentPrice)})"
                                    } else {
                                        "${stock.ticker} - ${stock.companyName}"
                                    }
                                    Text(label)
                                },
                                onClick = {
                                    selectedStock = stock
                                    searchQuery = stock.ticker
                                    if (stock.isLive) {
                                        priceText = "%.2f".format(java.util.Locale.US, stock.currentPrice)
                                    }
                                    expanded = false
                                }
                            )
                        }
                        if (selectedStock == null && exactMatch == null && normalizedTicker.length >= 4) {
                            HorizontalDivider()
                            DropdownMenuItem(
                                text = { Text("Usar \"$normalizedTicker\"", color = MaterialTheme.colorScheme.primary) },
                                onClick = {
                                    searchQuery = normalizedTicker
                                    expanded = false
                                }
                            )
                        }
                    }
                }

                OutlinedTextField(
                    value = priceText,
                    onValueChange = { priceText = it },
                    singleLine = true,
                    label = { Text("Preço Alvo (R$)") },
                    placeholder = { Text("Ex: 40,00") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    modifier = Modifier.fillMaxWidth()
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    FilterChip(
                        selected = condition == "ABOVE",
                        onClick = { condition = "ABOVE" },
                        label = { Text("Subir Acima de") }
                    )
                    FilterChip(
                        selected = condition == "BELOW",
                        onClick = { condition = "BELOW" },
                        label = { Text("Cair Abaixo de") }
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (canSave) {
                        onConfirm(normalizedTicker, parsedPrice, condition)
                    }
                },
                enabled = canSave
            ) {
                Text("Salvar Alerta")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancelar")
            }
        }
    )
}
