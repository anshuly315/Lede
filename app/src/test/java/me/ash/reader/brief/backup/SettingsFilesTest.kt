package me.ash.reader.brief.backup

import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Lede (audit, 24 Dec, ARCH-01): the app's sources are read for every settings file they open, and each must be
 * named in [SettingsFiles]. Someone who adds a settings file gets a failing test until they say whether it holds
 * a secret and whether it belongs in a backup.
 */
class SettingsFilesTest {
    private val sources: List<File> =
        listOf(File("src/main/java"), File("app/src/main/java")).first { it.isDirectory }.walkTopDown().filter { it.extension == "kt" }.toList()

    /** These go through the list itself; LookResetTest checks that LookReset's own three lists are exactly the look files. */
    private val loops = setOf("LedeSettingsBackup.kt", "SettingsFiles.kt", "LookReset.kt")

    /** Every name given to ledePrefs (or, in two old places, getSharedPreferences): written out, or a constant of the same file, or `Owner.CONSTANT`. */
    private fun namesInSources(): Map<String, String> {
        val texts = sources.associateWith { it.readText() }
        val constant = Regex("""const val (\w+)\s*=\s*"([^"]+)"""")
        val owner = Regex("""(?:object|class)\s+(\w+)""")
        val everywhere = HashMap<String, String>()
        texts.values.forEach { text ->
            val owners = owner.findAll(text).map { it.groupValues[1] }.toList()
            constant.findAll(text).forEach { c -> owners.forEach { everywhere[it + "." + c.groupValues[1]] = c.groupValues[2] } }
        }
        val found = HashMap<String, String>()
        val unknown = ArrayList<String>()
        texts.forEach { (file, text) ->
            val here = constant.findAll(text).associate { it.groupValues[1] to it.groupValues[2] }
            Regex("""(?:getSharedPreferences|\.ledePrefs)\(\s*(?:"([^"]+)"|([\w.]+))""").findAll(text).forEach { m ->
                val name = m.groupValues[1].ifEmpty { here[m.groupValues[2]] ?: everywhere[m.groupValues[2]] ?: "" }
                if (name.isNotEmpty()) found[name] = file.name
                else if (file.name !in loops) unknown += file.name + ": " + m.groupValues[2]
            }
        }
        assertEquals("settings files whose name this test could not work out", emptyList<String>(), unknown)
        return found
    }

    @Test fun everySettingsFileTheAppOpens_isInTheList() {
        val missing = namesInSources().filterKeys { it !in SettingsFiles.all }
        assertEquals("add these to SettingsFiles (secret, inBackup or thisPhoneOnly)", emptyMap<String, String>(), missing)
    }

    @Test fun theListNamesNoFileThatIsGone_andNoFileTwice() {
        val used = namesInSources().keys
        assertEquals("in SettingsFiles but opened nowhere", emptyList<String>(), SettingsFiles.all.filter { it !in used })
        assertEquals(SettingsFiles.all.size, SettingsFiles.all.toSet().size)
    }

    @Test fun settingsFilesAreOpenedOneWay() {
        // The backup loops over the list itself; the player service and the first activity are inherited code.
        val allowed = setOf("SettingsFiles.kt", "LedeSettingsBackup.kt", "PlayerService.kt", "MainActivity.kt")
        val direct = sources.filter { "getSharedPreferences(" in it.readText() }.map { it.name }.filter { it !in allowed }
        assertEquals("open settings files with context.ledePrefs(name)", emptyList<String>(), direct)
    }

    @Test fun aSecretsFile_isNeverInLedesOwnBackup() {
        assertTrue(SettingsFiles.secret.none { it in SettingsFiles.inBackup })
        assertEquals(7, SettingsFiles.secret.size)
    }

    @Test fun theLooks_areBackedUpFiles_withoutWhatIsNotALook() {
        org.junit.Assert.assertTrue(SettingsFiles.inBackup.containsAll(SettingsFiles.looks))
        org.junit.Assert.assertEquals(28, SettingsFiles.looks.size)
        listOf("brief_player", "lede_ai_actions", "lede_gestures", "read_aloud", "translate", "lede_pronunciation", "lede_switches")
            .forEach { org.junit.Assert.assertFalse(it, it in SettingsFiles.looks) }
        listOf("brief_style", "brief_look", "brief_glass", "lede_top_card", "lede_opening", "lede_article_buttons")
            .forEach { org.junit.Assert.assertTrue(it, it in SettingsFiles.looks) }
    }
}
