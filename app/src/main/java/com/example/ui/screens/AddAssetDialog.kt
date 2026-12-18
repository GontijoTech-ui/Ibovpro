package com.example.ui.screens

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.model.StockQuote

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddAssetDialog(
    stocks: List<StockQuote>,
    onDismiss: () -> Unit,
    onConfirm: (ticker: String, companyName: String, qty: Double, avgPrice: Double, date: String) -> Unit
) {
    var selectedStock by remember { mutableStateOf(stocks.firstOrNull()) }
    var expanded by remember { mutableStateOf(false) }
    var quantityText by remember { mutableStateOf("100") }
    var priceText by remember { mutableStateOf(selectedStock?.currentPrice?.toString() ?: "30.00") }
    var dateText by remember { mutableStateOf("18/12/2026") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Adicionar Ativo à Carteira") },
        text = {
            Column(modifier = Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                ExposedDropdownMenuBox(
                    expanded = expanded,
                    onExpandedChange = { expanded = !expanded }
                ) {
                    OutlinedTextField(
                        value = selectedStock?.ticker ?: "",
                        onValueChange = {},
                        readOnly = true,
                        label = { Text("Ativo (B3)") },
                        trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = expanded) },
                        modifier = Modifier.menuAnchor().fillMaxWidth()
                    )
                    ExposedDropdownMenu(
                        expanded = expanded,
                        onDismissRequest = { expanded = false }
                    ) {
                        stocks.forEach { stock ->
                            DropdownMenuItem(
                                text = { Text("${stock.ticker} - ${stock.companyName} (R$ ${stock.currentPrice})") },
                                onClick = {
                                    selectedStock = stock
                                    priceText = stock.currentPrice.toString()
                                    expanded = false
                                }
                            )
                        }
                    }
                }

                OutlinedTextField(
                    value = quantityText,
                    onValueChange = { quantityText = it },
                    label = { Text("Quantidade de Ações") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.fillMaxWidth()
                )

                OutlinedTextField(
                    value = priceText,
                    onValueChange = { priceText = it },
                    label = { Text("Preço Médio de Compra (R$)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    modifier = Modifier.fillMaxWidth()
                )

                OutlinedTextField(
                    value = dateText,
                    onValueChange = { dateText = it },
                    label = { Text("Data de Aquisição") },
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val qty = quantityText.toDoubleOrNull() ?: 0.0
                    val avg = priceText.toDoubleOrNull() ?: 0.0
                    if (selectedStock != null && qty > 0 && avg > 0) {
                        onConfirm(selectedStock!!.ticker, selectedStock!!.companyName, qty, avg, dateText)
                    }
                },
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
