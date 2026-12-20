package io.legado.app.data

import androidx.sqlite.db.SupportSQLiteDatabase
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File
import java.lang.reflect.Proxy

class DatabaseMigrationIntegrityTest {

    private fun appDatabaseSource(): String {
        var dir: File? = File(System.getProperty("user.dir") ?: ".").absoluteFile
        while (dir != null) {
            val candidate = File(dir, "app/src/main/java/io/legado/app/data/AppDatabase.kt")
            if (candidate.isFile) return candidate.readText()
            dir = dir.parentFile
        }
        error("Could not locate AppDatabase.kt from user.dir=${System.getProperty("user.dir")}")
    }

    @Test
    fun migrationRegistryHasNoDuplicatesAndTargetsCurrentSchemaVersion() {
        val source = appDatabaseSource()
        val versionMatch = Regex("""version\s*=\s*(\d+)""").find(source)
        val schemaVersion = versionMatch?.groupValues?.get(1)?.toInt()
            ?: error("Could not read @Database version from AppDatabase.kt")
        assertEquals("Expected P206 Room schema v116", 116, schemaVersion)
        assertFalse(
            "Duplicate AutoMigration(82 -> 83) must stay removed",
            Regex("""AutoMigration\(\s*from\s*=\s*82\s*,\s*to\s*=\s*83\s*\)""").containsMatchIn(source),
        )

        val migrations = DatabaseMigrations.migrations
        val seen = mutableSetOf<Pair<Int, Int>>()
        val duplicates = mutableListOf<Pair<Int, Int>>()
        migrations.forEach { m ->
            val key = m.startVersion to m.endVersion
            if (!seen.add(key)) {
                duplicates += key
            }
        }
        assertTrue("Duplicate manual migrations detected: $duplicates", duplicates.isEmpty())
        assertTrue("Must contain 82->83 manual migration", (82 to 83) in seen)
        assertTrue("Must contain 114->115 migration", (114 to 115) in seen)
        assertTrue("Must contain 115->116 migration", (115 to 116) in seen)
        assertEquals(schemaVersion, migrations.maxOf { it.endVersion })
    }

    @Test
    fun migration114To115ExecutesExpectedOneTimeCleanupUpdates() {
        val migration = DatabaseMigrations.migrations.first {
            it.startVersion == 114 && it.endVersion == 115
        }
        val sqlLog = mutableListOf<String>()
        val fakeDb = Proxy.newProxyInstance(
            SupportSQLiteDatabase::class.java.classLoader,
            arrayOf(SupportSQLiteDatabase::class.java),
        ) { _, method, args ->
            if (method.name == "execSQL" && args != null && args.isNotEmpty()) {
                sqlLog += args[0].toString().trim().lowercase()
            }
            when (method.returnType) {
                Boolean::class.javaPrimitiveType -> false
                Int::class.javaPrimitiveType -> 0
                Long::class.javaPrimitiveType -> 0L
                else -> null
            }
        } as SupportSQLiteDatabase

        migration.migrate(fakeDb)

        assertEquals(4, sqlLog.size)
        assertTrue(sqlLog.any { it.contains("update book_sources set loginui = null") })
        assertTrue(sqlLog.any { it.contains("update rsssources set loginui = null") })
        assertTrue(sqlLog.any { it.contains("update httptts set loginui = null") })
        assertTrue(sqlLog.any { it.contains("update httptts set concurrentrate = '0'") })
    }

    @Test
    fun migration115To116CreatesGameSaveSlotsTableAndIndex() {
        val migration = DatabaseMigrations.migrations.first {
            it.startVersion == 115 && it.endVersion == 116
        }
        val sqlLog = mutableListOf<String>()
        val fakeDb = Proxy.newProxyInstance(
            SupportSQLiteDatabase::class.java.classLoader,
            arrayOf(SupportSQLiteDatabase::class.java),
        ) { _, method, args ->
            if (method.name == "execSQL" && args != null && args.isNotEmpty()) {
                sqlLog += args[0].toString().trim().lowercase()
            }
            when (method.returnType) {
                Boolean::class.javaPrimitiveType -> false
                Int::class.javaPrimitiveType -> 0
                Long::class.javaPrimitiveType -> 0L
                else -> null
            }
        } as SupportSQLiteDatabase

        migration.migrate(fakeDb)

        assertTrue(sqlLog.any { it.contains("create table if not exists `game_save_slots`") })
        assertTrue(sqlLog.any { it.contains("index_game_save_slots_updatedat") })
    }
}
