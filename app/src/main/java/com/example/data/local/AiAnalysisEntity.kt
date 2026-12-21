package com.example.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "ai_analyses")
data class AiAnalysisEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val ticker: String,
    val companyName: String,
    val dateKey: String,
    val timeLabel: String,
    val createdAtMillis: Long,
    val currentPrice: Double,
    val volatility: Double,
    val relevantFactsSummary: String,
    val strategiesJson: String
)
