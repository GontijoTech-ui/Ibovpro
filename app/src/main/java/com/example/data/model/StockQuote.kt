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
    val sector: String
)
