package com.example.data.model

data class OptionsStrategyResponse(
    val ticker: String,
    val currentPrice: Double,
    val volatility: Double,
    val relevantFactsSummary: String,
    val strategies: List<StrategyItem>
)

data class StrategyItem(
    val horizon: String,
    val strategyName: String,
    val optionType: String,
    val strikePrice: Double,
    val expiration: String,
    val estimatedCostOrCredit: String,
    val maxGain: String,
    val maxLoss: String,
    val educationalRationale: String,
    val riskLevel: String
)
