package com.subautopsy.engine

object Categories {
    private val map = mapOf(
        "Netflix" to "Video streaming",
        "Amazon Prime" to "Video streaming",
        "Disney+ Hotstar" to "Video streaming",
        "SonyLIV" to "Video streaming",
        "ZEE5" to "Video streaming",
        "JioCinema" to "Video streaming",
        "YouTube Premium" to "Video streaming",
        "Spotify" to "Music",
        "JioSaavn" to "Music",
        "Gaana" to "Music",
        "iCloud+" to "Cloud storage",
        "Google One" to "Cloud storage",
        "Dropbox" to "Cloud storage",
        "Apple" to "Other",
        "Audible" to "Audiobooks",
        "Adobe" to "Creative software",
        "Canva" to "Creative software",
        "Microsoft 365" to "Productivity",
        "Notion" to "Productivity",
        "LinkedIn Premium" to "Professional",
        "ChatGPT Plus" to "AI tools",
        "GitHub" to "Developer",
        "Swiggy One" to "Food delivery",
        "Zomato Gold" to "Food delivery",
        "Cult.fit" to "Fitness",
        "Gym Membership" to "Fitness",
        "Times Prime" to "Bundle"
    )

    fun of(merchant: String): String = map[merchant] ?: "Other"
}
