package me.ash.reader.brief.feeds.add

import me.ash.reader.R

/** Lede: the fixed photo of each topic tile (CC0 / public domain, credits in docs/photo-credits.md); null: colour and icon only. */
object TopicPhotos {
    private val photos = mapOf(
        "world" to R.drawable.topic_world,
        "medicine" to R.drawable.topic_medicine,
        "science" to R.drawable.topic_science,
        "tech" to R.drawable.topic_tech,
        "focus" to R.drawable.topic_focus,
        "health" to R.drawable.topic_health,
        "money" to R.drawable.topic_money,
        "planet" to R.drawable.topic_planet,
        "books" to R.drawable.topic_books,
        "arts" to R.drawable.topic_arts,
        "longreads" to R.drawable.topic_longreads,
        "museums" to R.drawable.topic_museums,
        "sport" to R.drawable.topic_sport,
        "food" to R.drawable.topic_food,
        "local" to R.drawable.topic_local,
        "politics" to R.drawable.topic_politics,
        "marketing" to R.drawable.topic_marketing,
        "ai" to R.drawable.topic_ai,
        "security" to R.drawable.topic_security,
        "space" to R.drawable.topic_space,
        "photography" to R.drawable.topic_photography,
        "movies" to R.drawable.topic_movies,
        "comics" to R.drawable.topic_comics,
        "opinion" to R.drawable.topic_opinion,
        "crypto" to R.drawable.topic_crypto,
        "programming" to R.drawable.topic_programming,
        "travel" to R.drawable.topic_travel,
        "fitness" to R.drawable.topic_fitness,
        "fashion" to R.drawable.topic_fashion,
        "home" to R.drawable.topic_home,
        "uplifting" to R.drawable.topic_uplifting,
        "languages" to R.drawable.topic_languages,
        "startups" to R.drawable.topic_startups,
        "music" to R.drawable.topic_music,
        "gaming" to R.drawable.topic_gaming,
        "outdoors" to R.drawable.topic_outdoors,
    )

    fun of(c: FeedCatalogue.Category): Int? = photos[c.id]
}
