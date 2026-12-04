package com.pereiranord.ilhadinamica.data

import android.content.ContentValues
import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper

data class HistoryEntry(
    val id: Long,
    val pkg: String,
    val app: String,
    val title: String,
    val text: String,
    val at: Long,
)

/**
 * Notification history. A local SQLite file in the app's private storage: it is never sent anywhere,
 * is excluded from backups, and is deleted when the user turns the history off or uninstalls the app.
 */
class HistoryDb private constructor(context: Context) : SQLiteOpenHelper(context, "history.db", null, 1) {

    override fun onCreate(db: SQLiteDatabase) {
        db.execSQL("CREATE TABLE h (id INTEGER PRIMARY KEY AUTOINCREMENT, pkg TEXT NOT NULL, app TEXT NOT NULL, title TEXT NOT NULL, text TEXT NOT NULL, at INTEGER NOT NULL)")
        db.execSQL("CREATE INDEX h_at ON h(at)")
        db.execSQL("CREATE INDEX h_pkg ON h(pkg)")
    }

    override fun onUpgrade(db: SQLiteDatabase, oldVersion: Int, newVersion: Int) = Unit

    private var lastPrune = 0L

    fun add(pkg: String, app: String, title: String, text: String, at: Long) {
        val db = writableDatabase
        // the same notification is often re-posted while it updates; keep one row for it
        db.rawQuery("SELECT id FROM h WHERE pkg=? AND title=? AND text=? AND at>? LIMIT 1", arrayOf(pkg, title, text, (at - 60_000).toString())).use {
            if (it.moveToFirst()) return
        }
        db.insert("h", null, ContentValues().apply {
            put("pkg", pkg); put("app", app); put("title", title); put("text", text); put("at", at)
        })
        if (at - lastPrune > 3_600_000) { lastPrune = at; prune() }
    }

    fun prune() {
        val days = Settings.historyDays.get().coerceAtLeast(1)
        writableDatabase.delete("h", "at < ?", arrayOf((System.currentTimeMillis() - days * 86_400_000L).toString()))
    }

    fun query(search: String, pkg: String?, limit: Int = 600): List<HistoryEntry> {
        val where = mutableListOf<String>()
        val args = mutableListOf<String>()
        if (search.isNotBlank()) {
            where += "(title LIKE ? OR text LIKE ? OR app LIKE ?)"
            val s = "%${search.trim()}%"
            args += listOf(s, s, s)
        }
        if (pkg != null) { where += "pkg = ?"; args += pkg }
        val sql = "SELECT id,pkg,app,title,text,at FROM h" + (if (where.isEmpty()) "" else " WHERE " + where.joinToString(" AND ")) + " ORDER BY at DESC LIMIT $limit"
        return readableDatabase.rawQuery(sql, args.toTypedArray()).use { c ->
            buildList { while (c.moveToNext()) add(HistoryEntry(c.getLong(0), c.getString(1), c.getString(2), c.getString(3), c.getString(4), c.getLong(5))) }
        }
    }

    fun apps(): List<Pair<String, String>> = readableDatabase.rawQuery("SELECT pkg, app, COUNT(*) c FROM h GROUP BY pkg ORDER BY c DESC", null).use { c ->
        buildList { while (c.moveToNext()) add(c.getString(0) to c.getString(1)) }
    }

    fun delete(id: Long) { writableDatabase.delete("h", "id=?", arrayOf(id.toString())) }
    fun clear() { writableDatabase.delete("h", null, null) }

    companion object {
        @Volatile private var inst: HistoryDb? = null
        fun get(context: Context): HistoryDb = inst ?: synchronized(this) { inst ?: HistoryDb(context.applicationContext).also { inst = it } }
    }
}
