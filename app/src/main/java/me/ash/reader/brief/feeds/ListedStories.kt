package me.ash.reader.brief.feeds

import java.util.Date
import kotlin.math.abs
import me.ash.reader.domain.model.article.Article

/** What is needed of a story on the phone to know it again when its feed lists it. */
data class KnownStory(val link: String, val title: String, val date: Date, val updateAt: Date?)

/**
 * Lede (audit, 26 Dec, F01): one reading of a feed, and which of its [entries] are new.
 *
 * They were told apart by their address alone, but about half of the popular podcasts give their episodes no address, or
 * the show's page to every one: after the day such a show was followed no episode ever came, and after a clean-up of
 * old stories nothing at all. Where an address isn't an entry's own, its headline and day tell.
 *
 * An entry without a day of its own (the feed gave none, or one in the future) carries the moment it came: `date` is `updateAt`.
 */
class ListedStories(private val entries: List<Article>) {
    /**
     * The addresses here that don't say which story it is: none at all, or one that several entries share. Two entries of a
     * long feed with one address are the same story, listed again after a change; that stays as it was.
     */
    val notOwn: Set<String> = entries.groupingBy { it.link }.eachCount()
        .filter { (link, n) -> link.isBlank() || n >= 3 || n * 2 >= entries.size && (n > 1 || entries.size == 1) }.keys

    private val loose = entries.filter { it.link in notOwn }

    /** Whether the days tell those entries apart: not when there is only one, or when all carry the moment the feed was asked for. */
    private val daysTell = loose.size > 1 && loose.any { !justCame(it) }

    /** Every note a clean-up may have made of the stories listed here, for [me.ash.reader.brief.media.ArchivedLinks.tidy] to keep. */
    val notes: List<String> get() = entries.flatMap { listOf(it.link, dated(it.link, it.date), titled(it.link, it.title)) }

    /** The entries without those the clean-up took away before: [noted] is what it noted ([notes]), [before] the day up to which it clears. */
    fun without(noted: Set<String>, before: Date?): List<Article> = entries.filterNot { e ->
        val old = before != null && e.date < before // what the clean-up would take away again
        when {
            e.link !in notOwn -> e.link in noted || dated(e.link, e.date) in noted || titled(e.link, e.title) in noted
            dated(e.link, e.date) in noted -> true
            // Its headline was noted: the same story when it is as old as that (a day can move a little between two
            // readings), or when it has no day. A new episode under an old headline ("The morning news") comes.
            titled(e.link, e.title) in noted -> old || if (daysTell) undated(e.date, e.updateAt) else justCame(e)
            // Noted by its address alone (no other story on the phone had it then, or it was noted before 26 Dec): what
            // is that old stays away. An older episode a show adds later doesn't come then.
            else -> old && e.link in noted
        }
    }

    /** Those of [wanted] (some or all of the entries) that aren't among [kept], the feed's stories on the phone with the same addresses. */
    fun fresh(wanted: List<Article>, kept: List<KnownStory>): List<Article> {
        val links = kept.mapTo(HashSet()) { it.link }
        val keptTitles = kept.groupBy { titled(it.link, it.title) }
        val keptDays = kept.groupingBy { it.link to it.date.time }.eachCount()
        val titles = loose.groupingBy { titled(it.link, it.title) }.eachCount()
        val days = loose.groupingBy { it.link to it.date.time }.eachCount()
        val taken = HashSet<Any>()

        fun isNew(e: Article): Boolean {
            val title = titled(e.link, e.title)
            val same = keptTitles[title].orEmpty()
            val hasDay = daysTell && !undated(e.date, e.updateAt)
            if (!taken.add(if (hasDay) title to e.date.time else title)) return false // the same entry twice in this list
            if (!hasDay) return when {
                same.isNotEmpty() -> false
                // The only entry of its feed, under an address known already: news when its day is newer (an hourly
                // bulletin), else the same story with another headline.
                loose.size == 1 && e.link.isNotBlank() && e.link in links -> !undated(e.date, e.updateAt) && kept.all { it.date < e.date }
                else -> true
            }
            val known =
                if (titles.getValue(title) > 1) same.any { it.date == e.date || undated(it.date, it.updateAt) && near(it.date, e.date) } // the feed itself tells them apart by day
                else same.any { near(it.date, e.date) }
            // The one entry of that very moment, under another headline: the publisher changed it.
            val renamed = (e.link to e.date.time).let { days[it] == 1 && keptDays[it] == 1 }
            return !known && !renamed
        }
        return wanted.filter { if (it.link in notOwn) isNew(it) else it.link !in links }
    }

    companion object {
        /**
         * What the clean-up notes of a [story] it takes away, so that the feed doesn't bring it back. [shared]: other stories
         * of its feed have its address too; then its day is noted, not the address, which would keep the others away as well.
         */
        fun notes(story: Article, shared: Boolean): List<String> = (shared || story.link.isBlank()).let { loose ->
            listOfNotNull(
                if (loose) dated(story.link, story.date) else story.link,
                titled(story.link, story.title).takeIf { loose || justCame(story) },
            )
        }

        private fun titled(link: String, title: String) = link + "\n" + title
        private fun dated(link: String, date: Date) = link + "\n@" + date.time
        private fun undated(date: Date, came: Date?) = date == came
        private fun justCame(e: Article) = e.updateAt?.let { it.time - e.date.time < 10 * MINUTE } ?: false

        /** A day that moved by less is the same story's: some feeds count "3 hours ago" back from now each time. */
        private fun near(a: Date, b: Date) = abs(a.time - b.time) < 20 * 60 * MINUTE
        private const val MINUTE = 60_000L
    }
}
