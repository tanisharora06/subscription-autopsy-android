package com.subautopsy.data

import com.subautopsy.engine.Txn
import java.time.LocalDate

/**
 * A realistic 11-month statement so the app is useful the moment it opens.
 * Deliberately includes: a free trial that converts (ChatGPT), a price hike
 * (Netflix), overlapping services (two video, two music), a quarterly charge
 * (Cult.fit), and one-off "noise" the detector should ignore.
 */
object SampleData {

    fun transactions(): List<Txn> {
        val start = LocalDate.now().minusMonths(11).withDayOfMonth(5)
        val list = mutableListOf<Txn>()

        addMonthly(list, start, 11, "NETFLIX.COM MUMBAI") { i -> if (i < 7) 499.0 else 649.0 }
        addMonthly(list, start.plusDays(2), 11, "SPOTIFY P1A2B3 STOCKHOLM") { 119.0 }
        addMonthly(list, start.plusDays(3), 11, "JIOSAAVN PRO MUMBAI") { 99.0 }
        addMonthly(list, start.plusDays(1), 11, "DISNEY HOTSTAR IN") { 299.0 }
        addMonthly(list, start.plusDays(6), 11, "ADOBE *CREATIVECLOUD") { 1675.0 }
        addMonthly(list, start.plusDays(8), 11, "AUDIBLE*RT4 AMAZON") { 199.0 }
        addMonthly(list, start.plusDays(10), 11, "GOLDS GYM AUTOPAY") { 2000.0 }
        addEveryNDays(list, start.plusDays(4), 91, 4, "CULT.FIT BANGALORE") { 3999.0 }

        // ChatGPT: ₹1 trial then monthly billing
        val trialStart = start.plusMonths(3)
        list += Txn(trialStart, "OPENAI CHATGPT TRIAL", 1.0)
        for (i in 1..8) list += Txn(trialStart.plusMonths(i.toLong()), "OPENAI *CHATGPT SUBSCR", 1650.0)

        // One annual charge — only one occurrence, so it is (correctly) not flagged as recurring
        list += Txn(start.plusMonths(2), "TIMES PRIME ANNUAL", 1199.0)

        // One-off noise the detector must ignore
        list += Txn(start.plusDays(12), "BIGBASKET GROCERIES", 2480.0)
        list += Txn(start.plusDays(40), "INDIAN OIL FUEL", 3000.0)
        list += Txn(start.plusDays(55), "ZARA RETAIL DLF", 4599.0)
        list += Txn(start.plusDays(70), "UBER TRIP", 320.0)
        list += Txn(start.plusDays(95), "APOLLO PHARMACY", 760.0)
        list += Txn(start.plusDays(130), "BIGBASKET GROCERIES", 1980.0)
        list += Txn(start.plusDays(160), "INDIGO FLIGHT", 8200.0)

        return list.sortedBy { it.date }
    }

    private inline fun addMonthly(
        list: MutableList<Txn>, start: LocalDate, n: Int, desc: String, amount: (Int) -> Double
    ) {
        for (i in 0 until n) list += Txn(start.plusMonths(i.toLong()), desc, amount(i))
    }

    private inline fun addEveryNDays(
        list: MutableList<Txn>, start: LocalDate, days: Int, n: Int, desc: String, amount: (Int) -> Double
    ) {
        for (i in 0 until n) list += Txn(start.plusDays(days.toLong() * i), desc, amount(i))
    }
}
