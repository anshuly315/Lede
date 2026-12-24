package me.ash.reader.brief.data

import android.content.Context
import android.database.sqlite.SQLiteDatabase
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.google.gson.JsonObject
import com.google.gson.JsonParser
import java.io.File
import me.ash.reader.brief.media.ArticleMediaDatabase
import me.ash.reader.infrastructure.db.AndroidDatabase
import me.ash.reader.infrastructure.db.allMigrations
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * Lede (audit, 24 Dec, DATA-01): an update must open the database an older version left behind.
 *
 * Each test builds a database file exactly as Room made it at an old version (from the schema files Room exports
 * to app/schemas), then opens it with today's code. Room runs the migrations and checks the result against what
 * today's code expects; a missing or wrong migration fails the test here instead of on someone's phone.
 * When a database version goes up, its new schema file is picked up by itself.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], application = android.app.Application::class)
class DatabaseMigrationTest {
    private val context: Context get() = ApplicationProvider.getApplicationContext()

    private fun schemaDir(db: String): File = listOf(File("schemas/$db"), File("app/schemas/$db")).first { it.isDirectory }

    private fun versions(db: String): List<Int> = schemaDir(db).listFiles().orEmpty().mapNotNull { it.nameWithoutExtension.toIntOrNull() }.sorted()

    private fun schema(db: String, version: Int): JsonObject =
        JsonParser.parseString(File(schemaDir(db), "$version.json").readText()).asJsonObject.getAsJsonObject("database")

    /** Writes [name] to disk as Room made it at [version]; [fill] puts one row in every table. */
    private fun createAt(name: String, db: String, version: Int, fill: Boolean = false): List<String> {
        context.deleteDatabase(name)
        val file = context.getDatabasePath(name).apply { parentFile?.mkdirs() }
        val tables = mutableListOf<String>()
        val sql = SQLiteDatabase.openOrCreateDatabase(file, null)
        try {
            val s = schema(db, version)
            s.getAsJsonArray("entities").forEach { e ->
                val entity = e.asJsonObject
                val table = entity.get("tableName").asString
                tables += table
                sql.execSQL(entity.get("createSql").asString.replace("\${TABLE_NAME}", table))
                entity.getAsJsonArray("indices")?.forEach {
                    sql.execSQL(it.asJsonObject.get("createSql").asString.replace("\${TABLE_NAME}", table))
                }
                if (fill) {
                    val fields = entity.getAsJsonArray("fields").map { it.asJsonObject }
                    val columns = fields.joinToString(",") { "`" + it.get("columnName").asString + "`" }
                    val values = fields.joinToString(",") {
                        when (it.get("affinity").asString) {
                            "INTEGER" -> "1"
                            "REAL" -> "1.5"
                            else -> "'kept'"
                        }
                    }
                    sql.execSQL("INSERT INTO `$table` ($columns) VALUES ($values)")
                }
            }
            s.getAsJsonArray("views")?.forEach {
                val view = it.asJsonObject
                sql.execSQL(view.get("createSql").asString.replace("\${VIEW_NAME}", view.get("viewName").asString))
            }
            s.getAsJsonArray("setupQueries").forEach { sql.execSQL(it.asString) }
            sql.version = version
        } finally {
            sql.close()
        }
        return tables
    }

    @Test fun mainDatabase_opensFromEveryOlderVersion() {
        val all = versions(MAIN)
        assertTrue("schema files are there", all.size >= 2)
        val current = all.last()
        for (from in all.dropLast(1)) {
            createAt("ReaderMigrationTest", MAIN, from)
            val db = Room.databaseBuilder(context, AndroidDatabase::class.java, "ReaderMigrationTest")
                .addMigrations(*allMigrations)
                .allowMainThreadQueries()
                .build()
            try {
                assertEquals("from version $from", current, db.openHelper.writableDatabase.version)
            } finally {
                db.close()
            }
        }
    }

    /** Opened without the "wipe it" fallback the app uses, so a missing migration fails rather than hides. */
    @Test fun mediaDatabase_keepsItsRowsFromEveryOlderVersion() {
        val all = versions(MEDIA)
        val current = all.last()
        for (from in all.dropLast(1)) {
            val tables = createAt("MediaMigrationTest", MEDIA, from, fill = true)
            val db = Room.databaseBuilder(context, ArticleMediaDatabase::class.java, "MediaMigrationTest").allowMainThreadQueries().build()
            try {
                val open = db.openHelper.writableDatabase
                assertEquals("from version $from", current, open.version)
                tables.forEach { table ->
                    open.query("SELECT COUNT(*) FROM `$table`").use { c ->
                        c.moveToFirst()
                        assertEquals("rows kept in $table from version $from", 1, c.getInt(0))
                    }
                }
            } finally {
                db.close()
            }
        }
    }

    private companion object {
        const val MAIN = "me.ash.reader.infrastructure.db.AndroidDatabase"
        const val MEDIA = "me.ash.reader.brief.media.ArticleMediaDatabase"
    }
}
