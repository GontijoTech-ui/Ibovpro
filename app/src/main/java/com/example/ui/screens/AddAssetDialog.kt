package com.example.ui.screens

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.model.StockQuote
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private fun parseBrDecimal(text: String): Double? {
    val normalized = text.trim().replace(",", ".")
    return normalized.toDoubleOrNull()
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddAssetDialog(
    stocks: List<StockQuote>,
    onDismiss: () -> Unit,
    onConfirm: (ticker: String, companyName: String, qty: Double, avgPrice: Double, date: String) -> Unit
) {
    val todayFormatted = remember {
        SimpleDateFormat("dd/MM/yyyy", Locale.forLanguageTag("pt-BR")).format(Date())
    }

    var searchQuery by remember { mutableStateOf("") }
    var selectedStock by remember { mutableStateOf<StockQuote?>(null) }
    var customCompanyName by remember { mutableStateOf("") }
    var expanded by remember { mutableStateOf(false) }
    var quantityText by remember { mutableStateOf("100") }
    var priceText by remember { mutableStateOf("") }
    var dateText by remember { mutableStateOf(todayFormatted) }

    val filteredStocks by remember(stocks, searchQuery) {
        derivedStateOf {
            val q = searchQuery.trim()
            if (q.isBlank()) {
                stocks
            } else {
                stocks.filter {
                    it.ticker.contains(q, ignoreCase = true) ||
                        it.companyName.contains(q, ignoreCase = true) ||
                        it.sector.contains(q, ignoreCase = true)
                }
            }
        }
    }

    val exactMatch = remember(stocks, searchQuery) {
        val q = searchQuery.trim()
        stocks.firstOrNull { it.ticker.equals(q, ignoreCase = true) }
    }

    val normalizedTicker = remember(selectedStock, searchQuery) {
        (selectedStock?.ticker ?: exactMatch?.ticker ?: searchQuery.trim()).uppercase(Locale.ROOT)
    }

    val isCustomAsset = remember(selectedStock, exactMatch, normalizedTicker) {
        selectedStock == null && exactMatch == null && normalizedTicker.length >= 4
    }

    val parsedQty = parseBrDecimal(quantityText) ?: 0.0
    val parsedPrice = parseBrDecimal(priceText) ?: 0.0
    val canSubmit = normalizedTicker.isNotBlank() && parsedQty > 0.0 && parsedPrice > 0.0

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Adicionar Ativo à Carteira") },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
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
                            if (selectedStock != null && priceText.isBlank()) {
                                priceText = String.format(Locale.US, "%.2f", selectedStock!!.currentPrice)
                            }
                            expanded = true
                        },
                        singleLine = true,
                        label = { Text("Pesquisar ativo ou código B3") },
                        placeholder = { Text("Ex: PETR4, Banco, HGLG11") },
                        leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                        trailingIcon = {
                            if (searchQuery.isNotEmpty()) {
                                IconButton(
                                    onClick = {
                                        searchQuery = ""
                                        selectedStock = null
                                        customCompanyName = ""
                                        expanded = true
                                    }
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Close,
                                        contentDescription = "Limpar pesquisa"
                                    )
                                }
                            } else {
                                ExposedDropdownMenuDefaults.TrailingIcon(expanded = expanded)
                            }
                        },
                        modifier = Modifier
                            .menuAnchor(ExposedDropdownMenuAnchorType.PrimaryEditable, enabled = true)
                            .fillMaxWidth()
                            .testTag("asset_search_input")
                    )

                    ExposedDropdownMenu(
                        expanded = expanded,
                        onDismissRequest = { expanded = false },
                        modifier = Modifier.heightIn(max = 260.dp)
                    ) {
                        val visibleMatches = filteredStocks.take(15)
                        visibleMatches.forEach { stock ->
                            DropdownMenuItem(
                                text = {
                                    Column {
                                        Text(
                                            text = "${stock.ticker} - ${stock.companyName}",
                                            fontWeight = FontWeight.SemiBold,
                                            style = MaterialTheme.typography.bodyMedium
                                        )
                                        Text(
                                            text = "${stock.sector} • Ref.: R$ %.2f".format(stock.currentPrice),
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                },
                                onClick = {
                                    selectedStock = stock
                                    searchQuery = stock.ticker
                                    customCompanyName = ""
                                    priceText = String.format(Locale.US, "%.2f", stock.currentPrice)
                                    expanded = false
                                }
                            )
                        }

                        if (filteredStocks.size > visibleMatches.size) {
                            DropdownMenuItem(
                                text = {
                                    Text(
                                        text = "Mostrando ${visibleMatches.size} de ${filteredStocks.size} ativos. Continue digitando para filtrar.",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                },
                                onClick = {},
                                enabled = false
                            )
                        }

                        if (isCustomAsset) {
                            HorizontalDivider()
                            DropdownMenuItem(
                                leadingIcon = { Icon(Icons.Default.Add, contentDescription = null) },
                                text = {
                                    Text(
                                        text = "Usar \"$normalizedTicker\" como ativo personalizado",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                },
                                onClick = {
                                    selectedStock = null
                                    searchQuery = normalizedTicker
                                    expanded = false
                                }
                            )
                        } else if (filteredStocks.isEmpty()) {
                            DropdownMenuItem(
                                text = {
                                    Text(
                                        text = "Nenhum ativo encontrado. Digite o código B3 (ex: HGLG11) para adicionar.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                },
                                onClick = {},
                                enabled = false
                            )
                        }
                    }
                }

                if (selectedStock != null || exactMatch != null) {
                    val info = selectedStock ?: exactMatch!!
                    Text(
                        text = "${info.companyName} • Ref. atual: R$ %.2f".format(info.currentPrice),
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.primary
                    )
                } else if (isCustomAsset) {
                    OutlinedTextField(
                        value = customCompanyName,
                        onValueChange = { customCompanyName = it },
                        singleLine = true,
                        label = { Text("Nome da empresa / fundo (opcional)") },
                        placeholder = { Text("Ex: CSHG Logística FII") },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("custom_asset_name_input")
                    )
                }

                OutlinedTextField(
                    value = quantityText,
                    onValueChange = { quantityText = it },
                    singleLine = true,
                    label = { Text("Quantidade") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("asset_quantity_input")
                )

                OutlinedTextField(
                    value = priceText,
                    onValueChange = { priceText = it },
                    singleLine = true,
                    label = { Text("Preço Médio de Compra (R$)") },
                    placeholder = { Text("Ex: 38,50") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("asset_price_input")
                )

                OutlinedTextField(
                    value = dateText,
                    onValueChange = { dateText = it },
                    singleLine = true,
                    label = { Text("Data de Aquisição") },
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val match = selectedStock ?: exactMatch
                    val finalTicker = match?.ticker ?: normalizedTicker
                    val finalName = match?.companyName
                        ?: customCompanyName.trim().ifBlank { finalTicker }
                    if (canSubmit) {
                        onConfirm(finalTicker, finalName, parsedQty, parsedPrice, dateText.trim())
                    }
                },
                enabled = canSubmit,
                modifier = Modifier.testTag("confirm_add_asset_button")
            ) {
                Text("Adicionar")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancelar")
            }
        }
    )
}
