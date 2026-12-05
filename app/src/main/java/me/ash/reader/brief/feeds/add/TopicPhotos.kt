package me.ash.reader.brief.feeds.add

import me.ash.reader.R

/** Lede: the fixed photo of each Explore topics tile (CC0 / public domain, credits in docs/photo-credits.md); null: colour and icon only. */
object TopicPhotos {
    private val photos = mapOf(
        "world" to R.drawable.topic_world,
        "medicine" to R.drawable.topic_medicine,
        "science" to R.drawable.topic_science,
        "tech" to R.drawable.topic_tech,
        "museums" to R.drawable.topic_museums,
        "languages" to R.drawable.topic_languages,
    )

    fun of(c: FeedCatalogue.Category): Int? = photos[c.id]
}

/** Lede (owner, 6 Dec): each topic's Fluent 3D emoji (microsoft/fluentui-emoji, MIT). */
object TopicEmoji {
    private val icons = mapOf(
        "ai" to R.drawable.emoji3d_ai,
        "arts" to R.drawable.emoji3d_arts,
        "books" to R.drawable.emoji3d_books,
        "comics" to R.drawable.emoji3d_comics,
        "crypto" to R.drawable.emoji3d_crypto,
        "fashion" to R.drawable.emoji3d_fashion,
        "fitness" to R.drawable.emoji3d_fitness,
        "focus" to R.drawable.emoji3d_focus,
        "food" to R.drawable.emoji3d_food,
        "gaming" to R.drawable.emoji3d_gaming,
        "health" to R.drawable.emoji3d_health,
        "home" to R.drawable.emoji3d_home,
        "humor" to R.drawable.emoji3d_humor,
        "languages" to R.drawable.emoji3d_languages,
        "local" to R.drawable.emoji3d_local,
        "longreads" to R.drawable.emoji3d_longreads,
        "marketing" to R.drawable.emoji3d_marketing,
        "medicine" to R.drawable.emoji3d_medicine,
        "money" to R.drawable.emoji3d_money,
        "movies" to R.drawable.emoji3d_movies,
        "museums" to R.drawable.emoji3d_museums,
        "music" to R.drawable.emoji3d_music,
        "opinion" to R.drawable.emoji3d_opinion,
        "outdoors" to R.drawable.emoji3d_outdoors,
        "photography" to R.drawable.emoji3d_photography,
        "planet" to R.drawable.emoji3d_planet,
        "politics" to R.drawable.emoji3d_politics,
        "programming" to R.drawable.emoji3d_programming,
        "science" to R.drawable.emoji3d_science,
        "security" to R.drawable.emoji3d_security,
        "space" to R.drawable.emoji3d_space,
        "sport" to R.drawable.emoji3d_sport,
        "startups" to R.drawable.emoji3d_startups,
        "tech" to R.drawable.emoji3d_tech,
        "travel" to R.drawable.emoji3d_travel,
        "uplifting" to R.drawable.emoji3d_uplifting,
        "world" to R.drawable.emoji3d_world,
    )

    fun of(c: FeedCatalogue.Category): Int = icons[c.id] ?: R.drawable.emoji3d_world
}
