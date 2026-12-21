package com.example.util

import java.text.NumberFormat
import java.util.Locale
import kotlin.math.abs

private val PT_BR: Locale = Locale.forLanguageTag("pt-BR")

fun formatBrl(value: Double): String {
    return NumberFormat.getCurrencyInstance(PT_BR).format(value)
}

fun formatNumberPtBr(value: Double, decimals: Int = 0): String {
    val nf = NumberFormat.getNumberInstance(PT_BR).apply {
        minimumFractionDigits = decimals
        maximumFractionDigits = decimals
    }
    return nf.format(value)
}

fun formatQuantity(qty: Double): String {
    return if (qty % 1.0 == 0.0) {
        formatNumberPtBr(qty, 0)
    } else {
        NumberFormat.getNumberInstance(PT_BR).apply {
            minimumFractionDigits = 1
            maximumFractionDigits = 4
        }.format(qty)
    }
}

fun formatPercent(value: Double, includePlusSign: Boolean = true): String {
    val prefix = when {
        value > 0 && includePlusSign -> "+"
        else -> ""
    }
    return "$prefix${formatNumberPtBr(value, 2)}%"
}

fun formatVolumeBrl(volumeShares: Long, price: Double): String {
    val volumeFinancial = abs(volumeShares.toDouble() * price)
    return when {
        volumeFinancial >= 1_000_000_000.0 -> "R$ ${formatNumberPtBr(volumeFinancial / 1_000_000_000.0, 2)}B"
        volumeFinancial >= 1_000_000.0 -> "R$ ${formatNumberPtBr(volumeFinancial / 1_000_000.0, 1)}M"
        volumeFinancial >= 1_000.0 -> "R$ ${formatNumberPtBr(volumeFinancial / 1_000.0, 0)}K"
        volumeShares > 0L -> "${formatNumberPtBr(volumeShares.toDouble(), 0)} ações"
        else -> "—"
    }
}
