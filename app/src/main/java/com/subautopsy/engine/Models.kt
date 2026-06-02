package com.subautopsy.engine

import java.time.LocalDate

/** A single charge parsed from a statement. */
data class Txn(
    val date: LocalDate,
    val description: String,
    val amount: Double
)

/** Billing cadence with how many times it occurs per year. */
enum class Cadence(val label: String, val perYear: Double) {
    WEEKLY("Weekly", 52.0),
    BIWEEKLY("Every 2 weeks", 26.0),
    MONTHLY("Monthly", 12.0),
    QUARTERLY("Quarterly", 4.0),
    SEMIANNUAL("Every 6 months", 2.0),
    ANNUAL("Yearly", 1.0),
    IRREGULAR("Irregular", 0.0)
}

data class PriceChange(
    val fromAmount: Double,
    val toAmount: Double,
    val changedOn: LocalDate
) {
    val pctIncrease: Double
        get() = if (fromAmount > 0) (toAmount - fromAmount) / fromAmount * 100.0 else 0.0
}

data class Subscription(
    val merchant: String,
    val category: String,
    val cadence: Cadence,
    val typicalAmount: Double,
    val charges: List<Txn>,
    val trialConverted: Boolean,
    val trialEndDate: LocalDate?,
    val priceChange: PriceChange?,
    val confidence: Double
) {
    val annualCost: Double get() = typicalAmount * cadence.perYear
    val monthlyCost: Double get() = annualCost / 12.0
    val lastCharge: LocalDate get() = charges.maxOf { it.date }
    val firstCharge: LocalDate get() = charges.minOf { it.date }
}

data class CategoryOverlap(
    val category: String,
    val merchants: List<String>,
    val annualCost: Double
)

data class AutopsyReport(
    val subscriptions: List<Subscription>,
    val totalAnnual: Double,
    val totalMonthly: Double,
    val trialsConverted: List<Subscription>,
    val priceIncreases: List<Subscription>,
    val overlaps: List<CategoryOverlap>
)
