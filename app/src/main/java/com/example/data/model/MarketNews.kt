package com.example.data.model

data class MarketNews(
    val id: String,
    val ticker: String,
    val title: String,
    val summary: String,
    val source: String,
    val timeAgo: String,
    val sentiment: String
)
