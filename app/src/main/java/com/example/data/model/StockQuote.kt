package com.example.data.model

data class StockQuote(
    val ticker: String,
    val companyName: String,
    val currentPrice: Double,
    val changePercent: Double,
    val changeValue: Double,
    val high: Double,
    val low: Double,
    val volume: String,
    val volatility: Double,
    val sector: String,
    val isLive: Boolean = false,
    val lastUpdatedTime: String = ""
)

data class IndexQuote(
    val symbol: String,
    val name: String,
    val points: Double,
    val changePercent: Double,
    val changePoints: Double,
    val isLive: Boolean = true,
    val lastUpdatedTime: String = ""
)
