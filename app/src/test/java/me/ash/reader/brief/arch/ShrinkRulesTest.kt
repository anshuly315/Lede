package me.ash.reader.brief.arch

import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Lede (owner, 25 Dec: "do properly for the code so that the app isnt too large"). The release build removes code
 * nobody calls. A class that is only found by its name while the app runs looks unused to it, so it must be named in
 * proguard-rules.pro. A debug build does not shrink and would never show the fault: this test does.
 */
class ShrinkRulesTest {
    private val app: File = listOf(File("."), File("app")).first { File(it, "proguard-rules.pro").isFile }
    private val rules = File(app, "proguard-rules.pro").readLines().map { it.trim() }.filter { it.startsWith("-keep") }
    private val root = File(app, "src/main/java/me/ash/reader")
    private val sources = root.walkTopDown().filter { it.extension == "kt" }
        .associate { it.relativeTo(root).invariantSeparatorsPath to it.readText() }

    @Test fun theAppsOwnCodeIsNotKeptWhole() {
        assertFalse("this one line made the app 8 MB of code larger", rules.any { it.contains("me.ash.reader.** {") })
    }

    /** Files that read or write JSON by field names. A new one: keep its classes in proguard-rules.pro, then add it here. */
    @Test fun everyFileUsingGsonIsKnown() {
        assertEquals(
            listOf(
                "brief/backup/BackupService.kt", // a plain map: nothing to keep
                "domain/data/DiffMapHolder.kt",
                "domain/model/account/security/SecurityKey.kt",
                "infrastructure/net/NetworkDataSource.kt",
                "infrastructure/rss/provider/ProviderAPI.kt",
                "infrastructure/rss/provider/greader/GoogleReaderDTO.kt",
                "ui/ext/DataStoreExt.kt", // a plain map: nothing to keep
            ),
            sources.filter { (_, text) -> "gson" in text.lines().filter { it.startsWith("import ") }.joinToString("\n").lowercase() }.keys.sorted(),
        )
    }

    @Test fun whatIsReadByNameIsKept() {
        for (name in listOf(
            "me.ash.reader.infrastructure.rss.provider.fever.FeverDTO$*",
            "me.ash.reader.infrastructure.rss.provider.greader.GoogleReaderDTO$*",
            "* extends me.ash.reader.domain.model.account.security.SecurityKey",
            "me.ash.reader.domain.data.Diff",
            "me.ash.reader.infrastructure.net.LatestRelease",
            "me.ash.reader.infrastructure.net.AssetsItem",
            "* implements androidx.navigation3.runtime.NavKey",
        )) assertTrue(name, rules.any { it == "-keep class $name { *; }" })
    }

    /** Widgets are found by their class: one shared class would make every widget show the same thing. */
    @Test fun eachWidgetStaysItsOwnClass() {
        assertTrue(sources.values.any { ": GlanceAppWidget()" in it })
        assertTrue(rules.any { it == "-keep class * extends androidx.glance.appwidget.GlanceAppWidget" })
    }

    /** The names above are really there: a class moved or renamed would leave its rule keeping nothing. */
    @Test fun theKeptNamesExist() {
        for (rule in rules.filter { "me.ash.reader." in it && "R\$font" !in it }) {
            val path = Regex("""me\.ash\.reader\.([\w.]+)""").find(rule)!!.groupValues[1]
            val simple = path.substringAfterLast('.')
            val folder = path.substringBeforeLast('.').replace('.', '/')
            assertTrue(rule, sources.any { (file, text) ->
                file.substringBeforeLast('/') == folder && Regex("""\b(class|object|interface) $simple\b""").containsMatchIn(text)
            })
        }
    }

    @Test fun nothingLooksUpAClassOrAResourceByName() {
        val byName = Regex("""Class\.forName\(|\.loadClass\(|\.getIdentifier\(|ServiceLoader\.load""")
        assertEquals(emptyList<String>(), sources.filter { (_, text) -> byName.containsMatchIn(text) }.keys.sorted())
    }
}
