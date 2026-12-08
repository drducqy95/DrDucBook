package io.legado.app.help.vbook.handler

import android.content.ContentValues
import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper
import org.json.JSONArray
import org.json.JSONObject

/**
 * Host handler for VBook LocalDatabase API.
 * Provides isolated SQLite-backed key-value storage per extension source and book.
 */
class VbookDatabaseHandler(
    context: Context,
    private val sourceId: String
) {
    private val dbHelper = DatabaseHelper(context, sourceId)

    private class DatabaseHelper(context: Context, sourceId: String) : SQLiteOpenHelper(
        context,
        "vbook_${sourceId.replace(Regex("[^a-zA-Z0-9_]"), "_")}.db",
        null,
        1
    ) {
        override fun onCreate(db: SQLiteDatabase) {
            db.execSQL(
                """
                CREATE TABLE IF NOT EXISTS records (
                    book_id TEXT NOT NULL,
                    table_name TEXT NOT NULL,
                    item_key TEXT NOT NULL,
                    item_value TEXT,
                    updated_at INTEGER,
                    PRIMARY KEY (book_id, table_name, item_key)
                )
                """.trimIndent()
            )
            db.execSQL(
                "CREATE INDEX IF NOT EXISTS idx_vbook_lookup ON records (book_id, table_name)"
            )
        }

        override fun onUpgrade(db: SQLiteDatabase, oldVersion: Int, newVersion: Int) {
            db.execSQL("DROP TABLE IF EXISTS records")
            onCreate(db)
        }
    }

    fun upsert(bookId: String, table: String, key: String, value: String): Boolean {
        return try {
            val db = dbHelper.writableDatabase
            val values = ContentValues().apply {
                put("book_id", bookId)
                put("table_name", table)
                put("item_key", key)
                put("item_value", value)
                put("updated_at", System.currentTimeMillis())
            }
            db.insertWithOnConflict("records", null, values, SQLiteDatabase.CONFLICT_REPLACE) >= 0
        } catch (e: Exception) {
            false
        }
    }

    fun upsertAll(bookId: String, table: String, itemsJson: String): Boolean {
        return try {
            val db = dbHelper.writableDatabase
            db.beginTransaction()
            try {
                if (itemsJson.trim().startsWith("[")) {
                    val arr = JSONArray(itemsJson)
                    for (i in 0 until arr.length()) {
                        val obj = arr.optJSONObject(i) ?: continue
                        val k = obj.optString("key", "")
                        val v = obj.optString("value", "")
                        if (k.isNotEmpty()) {
                            val values = ContentValues().apply {
                                put("book_id", bookId)
                                put("table_name", table)
                                put("item_key", k)
                                put("item_value", v)
                                put("updated_at", System.currentTimeMillis())
                            }
                            db.insertWithOnConflict("records", null, values, SQLiteDatabase.CONFLICT_REPLACE)
                        }
                    }
                } else if (itemsJson.trim().startsWith("{")) {
                    val obj = JSONObject(itemsJson)
                    val keys = obj.keys()
                    while (keys.hasNext()) {
                        val k = keys.next()
                        val v = obj.optString(k, "")
                        val values = ContentValues().apply {
                            put("book_id", bookId)
                            put("table_name", table)
                            put("item_key", k)
                            put("item_value", v)
                            put("updated_at", System.currentTimeMillis())
                        }
                        db.insertWithOnConflict("records", null, values, SQLiteDatabase.CONFLICT_REPLACE)
                    }
                }
                db.setTransactionSuccessful()
                true
            } finally {
                db.endTransaction()
            }
        } catch (e: Exception) {
            false
        }
    }

    fun get(bookId: String, table: String, key: String): String? {
        return try {
            val db = dbHelper.readableDatabase
            db.query(
                "records",
                arrayOf("item_value"),
                "book_id = ? AND table_name = ? AND item_key = ?",
                arrayOf(bookId, table, key),
                null,
                null,
                null
            ).use { cursor ->
                if (cursor.moveToFirst()) {
                    cursor.getString(0)
                } else {
                    null
                }
            }
        } catch (e: Exception) {
            null
        }
    }

    fun delete(bookId: String, table: String, key: String): Boolean {
        return try {
            val db = dbHelper.writableDatabase
            db.delete(
                "records",
                "book_id = ? AND table_name = ? AND item_key = ?",
                arrayOf(bookId, table, key)
            ) >= 0
        } catch (e: Exception) {
            false
        }
    }

    fun clear(bookId: String, table: String): Boolean {
        return try {
            val db = dbHelper.writableDatabase
            db.delete(
                "records",
                "book_id = ? AND table_name = ?",
                arrayOf(bookId, table)
            ) >= 0
        } catch (e: Exception) {
            false
        }
    }

    fun count(bookId: String, table: String, query: String = ""): Int {
        return try {
            val db = dbHelper.readableDatabase
            val sql = if (query.isEmpty()) {
                "SELECT COUNT(*) FROM records WHERE book_id = ? AND table_name = ?"
            } else {
                "SELECT COUNT(*) FROM records WHERE book_id = ? AND table_name = ? AND (item_key LIKE ? OR item_value LIKE ?)"
            }
            val args = if (query.isEmpty()) {
                arrayOf(bookId, table)
            } else {
                arrayOf(bookId, table, "%$query%", "%$query%")
            }
            db.rawQuery(sql, args).use { cursor ->
                if (cursor.moveToFirst()) cursor.getInt(0) else 0
            }
        } catch (e: Exception) {
            0
        }
    }

    fun list(bookId: String, table: String, offset: Int, limit: Int): String {
        return queryInternal(bookId, table, query = "", offset = offset, limit = limit)
    }

    fun search(bookId: String, table: String, query: String, offset: Int, limit: Int): String {
        return queryInternal(bookId, table, query = query, offset = offset, limit = limit)
    }

    private fun queryInternal(bookId: String, table: String, query: String, offset: Int, limit: Int): String {
        return try {
            val db = dbHelper.readableDatabase
            val selection = if (query.isEmpty()) {
                "book_id = ? AND table_name = ?"
            } else {
                "book_id = ? AND table_name = ? AND (item_key LIKE ? OR item_value LIKE ?)"
            }
            val selectionArgs = if (query.isEmpty()) {
                arrayOf(bookId, table)
            } else {
                arrayOf(bookId, table, "%$query%", "%$query%")
            }
            val limitStr = if (limit > 0) {
                if (offset > 0) "$offset, $limit" else "$limit"
            } else {
                null
            }

            db.query(
                "records",
                arrayOf("item_key", "item_value"),
                selection,
                selectionArgs,
                null,
                null,
                "updated_at DESC",
                limitStr
            ).use { cursor ->
                val result = JSONArray()
                while (cursor.moveToNext()) {
                    val item = JSONObject().apply {
                        put("key", cursor.getString(0))
                        put("value", cursor.getString(1))
                    }
                    result.put(item)
                }
                result.toString()
            }
        } catch (e: Exception) {
            "[]"
        }
    }

    fun close() {
        runCatching { dbHelper.close() }
    }
}
