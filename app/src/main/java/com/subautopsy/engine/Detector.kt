package com.subautopsy.engine

import java.time.temporal.ChronoUnit
import kotlin.math.sqrt

/**
 * The heart of the app. Given a flat list of transactions it finds recurring
 * charges, classifies their cadence, flags free-trials that converted to paid,
 * detects price increases, and surfaces overlapping services in the same category.
 *
 * Logic validated against synthetic statements before being ported here.
 */
object Detector {

    private const val MIN_CONFIDENCE = 0.35

    fun analyze(transactions: List<Txn>): AutopsyReport {
        val groups = transactions.groupBy { MerchantNormalizer.normalize(it.description) }
        val subs = mutableListOf<Subscription>()

        for ((merchant, raw) in groups) {
            val txns = raw.sortedBy { it.date }
            if (txns.size < 2) continue   // need at least two charges to establish recurrence

            val gaps = txns.zipWithNext { a, b -> ChronoUnit.DAYS.between(a.date, b.date).toInt() }
                .filter { it > 0 }
            if (gaps.isEmpty()) continue

            val cadence = cadenceFor(median(gaps.map { it.toDouble() }))
            if (cadence == Cadence.IRREGULAR) continue

            val confidence = regularityConfidence(gaps, txns.size)
            if (confidence < MIN_CONFIDENCE) continue

            val amounts = txns.map { it.amount }
            val steady = amounts.filter { it > 1.0 }.ifEmpty { amounts }
            val typical = median(steady.takeLast(3))

            // Trial -> paid: a near-zero/tiny first charge followed by real recurring charges.
            val first = txns.first().amount
            val restMedian = median(txns.drop(1).map { it.amount })
            val trialConverted =
                (first <= 1.0 || (restMedian > 0 && first < 0.5 * restMedian)) &&
                    txns.size >= 2 && restMedian > 1.0
            val trialEnd = if (trialConverted) txns[1].date else null

            subs += Subscription(
                merchant = merchant,
                category = Categories.of(merchant),
                cadence = cadence,
                typicalAmount = typical,
                charges = txns,
                trialConverted = trialConverted,
                trialEndDate = trialEnd,
                priceChange = detectPriceChange(txns),
                confidence = confidence
            )
        }

        subs.sortByDescending { it.annualCost }

        val totalAnnual = subs.sumOf { it.annualCost }
        val overlaps = subs.groupBy { it.category }
            .filter { (cat, list) -> list.size >= 2 && cat != "Other" }
            .map { (cat, list) -> CategoryOverlap(cat, list.map { it.merchant }, list.sumOf { it.annualCost }) }
            .sortedByDescending { it.annualCost }

        return AutopsyReport(
            subscriptions = subs,
            totalAnnual = totalAnnual,
            totalMonthly = totalAnnual / 12.0,
            trialsConverted = subs.filter { it.trialConverted },
            priceIncreases = subs.filter { it.priceChange != null },
            overlaps = overlaps
        )
    }

    private fun cadenceFor(days: Double): Cadence = when {
        days in 5.0..9.0 -> Cadence.WEEKLY
        days in 12.0..16.0 -> Cadence.BIWEEKLY
        days in 26.0..35.0 -> Cadence.MONTHLY
        days in 82.0..98.0 -> Cadence.QUARTERLY
        days in 170.0..195.0 -> Cadence.SEMIANNUAL
        days in 350.0..385.0 -> Cadence.ANNUAL
        else -> Cadence.IRREGULAR
    }

    private fun regularityConfidence(gaps: List<Int>, count: Int): Double {
        if (gaps.isEmpty()) return 0.0
        val m = gaps.average()
        if (m <= 0) return 0.0
        val variance = gaps.map { (it - m) * (it - m) }.average()
        val cv = sqrt(variance) / m
        val regularity = (1.0 - cv).coerceIn(0.0, 1.0)
        val countBoost = (count - 1).coerceAtMost(5) / 5.0
        return 0.6 * regularity + 0.4 * countBoost
    }

    private fun detectPriceChange(txns: List<Txn>): PriceChange? {
        val steady = txns.filter { it.amount > 1.0 }
        if (steady.size < 2) return null
        val firstAmt = steady.first().amount
        val lastAmt = steady.last().amount
        if (lastAmt > firstAmt * 1.05) {
            val jump = steady.firstOrNull { it.amount > firstAmt * 1.05 } ?: steady.last()
            return PriceChange(firstAmt, lastAmt, jump.date)
        }
        return null
    }

    private fun median(values: List<Double>): Double {
        if (values.isEmpty()) return 0.0
        val sorted = values.sorted()
        val n = sorted.size
        return if (n % 2 == 1) sorted[n / 2] else (sorted[n / 2 - 1] + sorted[n / 2]) / 2.0
    }
}
