package com.example.ui

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ShowChart
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.data.model.StockQuote
import com.example.ui.ai.AiStrategistViewModel
import com.example.ui.portfolio.PortfolioViewModel
import com.example.ui.screens.*
import androidx.lifecycle.compose.collectAsStateWithLifecycle

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MainApp(
    portfolioViewModel: PortfolioViewModel = viewModel(),
    aiStrategistViewModel: AiStrategistViewModel = viewModel()
) {
    var selectedTab by remember { mutableIntStateOf(0) }
    var showAddAssetDialog by remember { mutableStateOf(false) }
    var selectedStockForAi by remember { mutableStateOf<StockQuote?>(null) }

    val portfolioItems by portfolioViewModel.portfolioItems.collectAsStateWithLifecycle()
    val alertsItems by portfolioViewModel.alertsItems.collectAsStateWithLifecycle()
    val stocks = portfolioViewModel.ibovStocks

    Scaffold(
        modifier = Modifier.fillMaxSize(),
        bottomBar = {
            NavigationBar {
                NavigationBarItem(
                    selected = selectedTab == 0,
                    onClick = { selectedTab = 0 },
                    icon = { Icon(Icons.Default.Home, contentDescription = "Início") },
                    label = { Text("Início") }
                )
                NavigationBarItem(
                    selected = selectedTab == 1,
                    onClick = { selectedTab = 1 },
                    icon = { Icon(Icons.AutoMirrored.Filled.ShowChart, contentDescription = "Mercado") },
                    label = { Text("Mercado") }
                )
                NavigationBarItem(
                    selected = selectedTab == 2,
                    onClick = { selectedTab = 2 },
                    icon = { Icon(Icons.Default.AutoAwesome, contentDescription = "IA Opções") },
                    label = { Text("Estrategista IA") }
                )
                NavigationBarItem(
                    selected = selectedTab == 3,
                    onClick = { selectedTab = 3 },
                    icon = { Icon(Icons.Default.Notifications, contentDescription = "Alertas") },
                    label = { Text("Alertas") }
                )
            }
        }
    ) { innerPadding ->
        androidx.compose.foundation.layout.Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            when (selectedTab) {
                0 -> DashboardScreen(
                    portfolioItems = portfolioItems,
                    stocks = stocks,
                    onAddAssetClick = { showAddAssetDialog = true },
                    onDeleteAsset = { portfolioViewModel.deleteAsset(it) },
                    onSelectStockForAi = { stock ->
                        selectedStockForAi = stock
                        selectedTab = 2
                    }
                )
                1 -> MarketScreen(
                    stocks = stocks,
                    onSelectStockForAi = { stock ->
                        selectedStockForAi = stock
                        selectedTab = 2
                    }
                )
                2 -> AiStrategistScreen(
                    stocks = stocks,
                    viewModel = aiStrategistViewModel,
                    initialStock = selectedStockForAi ?: stocks.firstOrNull()
                )
                3 -> AlertsScreen(
                    alerts = alertsItems,
                    stocks = stocks,
                    onAddAlert = { ticker, price, cond ->
                        portfolioViewModel.addAlert(ticker, price, cond)
                    },
                    onDeleteAlert = { portfolioViewModel.deleteAlert(it) },
                    onToggleAlert = { id, status ->
                        portfolioViewModel.toggleAlertStatus(id, status)
                    }
                )
            }
        }

        if (showAddAssetDialog) {
            AddAssetDialog(
                stocks = stocks,
                onDismiss = { showAddAssetDialog = false },
                onConfirm = { ticker, companyName, qty, avgPrice, date ->
                    portfolioViewModel.addAsset(ticker, companyName, qty, avgPrice, date)
                    showAddAssetDialog = false
                }
            )
        }
    }
}
