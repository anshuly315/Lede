package me.ash.reader.brief.feeds.add

import me.ash.reader.R

/**
 * Lede (owner, 8 Dec): the cover of each Explore topics tile. They are drawn for Lede (tools/covers), not
 * photos, so nothing is owed to anyone; null: colour only. 23 Dec (his pick A, "lit scenes"): redrawn with
 * depth and light (tools/covers/lit, written out by tools/covers/export_lit.py).
 */
object TopicPhotos {
    private val photos = mapOf(
        "world" to R.drawable.topic_world,
        "tech" to R.drawable.topic_tech,
        "sport" to R.drawable.topic_sport,
        "movies" to R.drawable.topic_movies,
        "money" to R.drawable.topic_money,
        "health" to R.drawable.topic_health,
        "science" to R.drawable.topic_science,
        "ai" to R.drawable.topic_ai,
        "gaming" to R.drawable.topic_gaming,
        "music" to R.drawable.topic_music,
        "food" to R.drawable.topic_food,
        "travel" to R.drawable.topic_travel,
        "space" to R.drawable.topic_space,
        "books" to R.drawable.topic_books,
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
