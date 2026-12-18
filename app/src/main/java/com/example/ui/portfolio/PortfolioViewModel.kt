package com.example.ui.portfolio

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.local.AppDatabase
import com.example.data.local.PortfolioEntity
import com.example.data.local.PriceAlertEntity
import com.example.data.model.StockQuote
import com.example.data.repository.IbovRepository
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class PortfolioViewModel(application: Application) : AndroidViewModel(application) {
    private val db = AppDatabase.getDatabase(application)
    private val repository = IbovRepository(db.portfolioDao(), db.priceAlertDao())

    val portfolioItems: StateFlow<List<PortfolioEntity>> = repository.portfolioFlow
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )

    val alertsItems: StateFlow<List<PriceAlertEntity>> = repository.alertsFlow
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )

    val ibovStocks: List<StockQuote> = repository.getIbovespaStocks()

    fun getNewsForTicker(ticker: String) = repository.getMarketNews(ticker)

    fun addAsset(ticker: String, companyName: String, quantity: Double, averagePrice: Double, purchaseDate: String) {
        viewModelScope.launch {
            repository.addAsset(
                PortfolioEntity(
                    ticker = ticker,
                    companyName = companyName,
                    quantity = quantity,
                    averagePrice = averagePrice,
                    purchaseDate = purchaseDate
                )
            )
        }
    }

    fun deleteAsset(id: Long) {
        viewModelScope.launch {
            repository.deleteAsset(id)
        }
    }

    fun addAlert(ticker: String, targetPrice: Double, condition: String) {
        viewModelScope.launch {
            repository.addAlert(
                PriceAlertEntity(
                    ticker = ticker,
                    targetPrice = targetPrice,
                    condition = condition
                )
            )
        }
    }

    fun deleteAlert(id: Long) {
        viewModelScope.launch {
            repository.deleteAlert(id)
        }
    }

    fun toggleAlertStatus(id: Long, currentStatus: Boolean) {
        viewModelScope.launch {
            repository.updateAlertStatus(id, !currentStatus)
        }
    }
}
