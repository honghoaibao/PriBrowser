package io.github.honghoaibao.pribrowser.data

import android.content.ContentValues
import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper

data class PageEntry(val url: String, val title: String)

/** History and bookmarks. Every method does disk I/O: call off the main thread. */
class BrowserDatabase(context: Context) :
    SQLiteOpenHelper(context.applicationContext, "browser.db", null, 1) {

    enum class Table(val tableName: String) { HISTORY("history"), BOOKMARKS("bookmarks") }

    override fun onCreate(db: SQLiteDatabase) {
        Table.entries.forEach {
            db.execSQL(
                "CREATE TABLE ${it.tableName} " +
                    "(url TEXT PRIMARY KEY, title TEXT NOT NULL, updated_at INTEGER NOT NULL)",
            )
            db.execSQL("CREATE INDEX ${it.tableName}_updated ON ${it.tableName}(updated_at)")
        }
    }

    override fun onUpgrade(db: SQLiteDatabase, oldVersion: Int, newVersion: Int) = Unit

    fun put(table: Table, entry: PageEntry) {
        val values = ContentValues().apply {
            put("url", entry.url)
            put("title", entry.title)
            put("updated_at", System.currentTimeMillis())
        }
        writableDatabase.insertWithOnConflict(table.tableName, null, values, SQLiteDatabase.CONFLICT_REPLACE)
    }

    fun updateTitle(url: String, title: String) {
        val values = ContentValues().apply { put("title", title) }
        writableDatabase.update(Table.HISTORY.tableName, values, "url = ?", arrayOf(url))
    }

    fun list(table: Table, limit: Int = 500): List<PageEntry> =
        readableDatabase.query(
            table.tableName,
            arrayOf("url", "title"),
            null,
            null,
            null,
            null,
            "updated_at DESC",
            limit.toString(),
        ).use { cursor ->
            buildList {
                while (cursor.moveToNext()) add(PageEntry(cursor.getString(0), cursor.getString(1)))
            }
        }

    /** Visited or bookmarked pages whose address or title contains [text], newest first. */
    fun search(text: String, limit: Int): List<PageEntry> {
        val escaped = text.replace("\\", "\\\\").replace("%", "\\%").replace("_", "\\_")
        val pattern = "%$escaped%"
        val sql = "SELECT url, title, MAX(updated_at) AS latest FROM " +
            "(SELECT * FROM ${Table.BOOKMARKS.tableName} UNION ALL SELECT * FROM ${Table.HISTORY.tableName}) " +
            "WHERE url LIKE ? ESCAPE '\\' OR title LIKE ? ESCAPE '\\' " +
            "GROUP BY url ORDER BY latest DESC LIMIT $limit"
        return readableDatabase.rawQuery(sql, arrayOf(pattern, pattern)).use { cursor ->
            buildList {
                while (cursor.moveToNext()) add(PageEntry(cursor.getString(0), cursor.getString(1)))
            }
        }
    }

    fun remove(table: Table, url: String) {
        writableDatabase.delete(table.tableName, "url = ?", arrayOf(url))
    }

    fun clear(table: Table) {
        writableDatabase.delete(table.tableName, null, null)
    }
}
