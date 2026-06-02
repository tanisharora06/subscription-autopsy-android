package com.subautopsy.engine

/**
 * Collapses noisy statement descriptions ("NETFLIX.COM 866-579-7172 MUMBAI")
 * into clean merchant names ("Netflix") so that recurring charges group together.
 */
object MerchantNormalizer {

    // Ordered: first match wins.
    private val known = listOf(
        "netflix" to "Netflix",
        "spotify" to "Spotify",
        "primevideo" to "Amazon Prime",
        "prime video" to "Amazon Prime",
        "amazon prime" to "Amazon Prime",
        "hotstar" to "Disney+ Hotstar",
        "disney" to "Disney+ Hotstar",
        "youtube premium" to "YouTube Premium",
        "youtubepremium" to "YouTube Premium",
        "icloud" to "iCloud+",
        "apple.com/bill" to "Apple",
        "google one" to "Google One",
        "googleone" to "Google One",
        "audible" to "Audible",
        "adobe" to "Adobe",
        "office365" to "Microsoft 365",
        "microsoft" to "Microsoft 365",
        "dropbox" to "Dropbox",
        "linkedin" to "LinkedIn Premium",
        "swiggy one" to "Swiggy One",
        "swiggyone" to "Swiggy One",
        "zomato" to "Zomato Gold",
        "cult.fit" to "Cult.fit",
        "cultfit" to "Cult.fit",
        "sonyliv" to "SonyLIV",
        "zee5" to "ZEE5",
        "jiocinema" to "JioCinema",
        "jiosaavn" to "JioSaavn",
        "gaana" to "Gaana",
        "times prime" to "Times Prime",
        "notion" to "Notion",
        "chatgpt" to "ChatGPT Plus",
        "openai" to "ChatGPT Plus",
        "github" to "GitHub",
        "canva" to "Canva",
        "golds gym" to "Gym Membership",
        "gym" to "Gym Membership"
    )

    fun normalize(description: String): String {
        val lower = description.lowercase()
        for ((key, clean) in known) {
            if (lower.contains(key)) return clean
        }

        var s = description.uppercase()
        s = s.replace(
            Regex("(?i)\\b(UPI|ACH|POS|IMPS|NEFT|AUTOPAY|RECURRING|MANDATE|PAYTM|RAZORPAY|BILLDESK|BILL DESK)\\b"),
            " "
        )
        s = s.replace(Regex("(?i)(https?://)?(www\\.)?[A-Z0-9-]+\\.(COM|IN|IO|NET|ORG)(/\\S*)?"), " ")
        s = s.replace(Regex("\\d{4,}"), " ")
        s = s.replace(Regex("\\b\\d{1,2}[/-]\\d{1,2}([/-]\\d{2,4})?\\b"), " ")
        s = s.replace(Regex("[^A-Z0-9 ]"), " ")
        s = s.replace(Regex("\\s+"), " ").trim()

        val tokens = s.split(" ").filter { it.length > 1 }
        val name = tokens.take(3).joinToString(" ")
        return if (name.isBlank()) description.trim() else titleCase(name)
    }

    private fun titleCase(s: String): String =
        s.split(" ").joinToString(" ") { w ->
            if (w.isEmpty()) w else w[0].uppercase() + w.substring(1).lowercase()
        }
}
