package com.ghostlog.app

import android.content.ContentValues
import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper

/** One captured message. dir = "in" (received) or "out" (you sent). */
data class Entry(
    val id: Long,
    val dir: String,
    val pkg: String,
    val app: String,
    val chat: String,
    val content: String,
    val postedAt: Long,
    val removedAt: Long,
    val quick: Boolean
)

class Db(ctx: Context) : SQLiteOpenHelper(ctx, "ghostlog.db", null, 2) {

    override fun onCreate(db: SQLiteDatabase) {
        db.execSQL(
            """CREATE TABLE logs(
                id INTEGER PRIMARY KEY AUTOINCREMENT,
                dir TEXT DEFAULT 'in', nkey TEXT, pkg TEXT, app TEXT, chat TEXT, content TEXT,
                postedAt INTEGER, removedAt INTEGER DEFAULT 0)"""
        )
        db.execSQL("CREATE INDEX idx_posted ON logs(postedAt)")
    }

    override fun onUpgrade(db: SQLiteDatabase, old: Int, new: Int) {
        db.execSQL("DROP TABLE IF EXISTS logs"); onCreate(db)
    }

    fun insert(dir: String, nkey: String, pkg: String, app: String, chat: String, content: String, at: Long): Long {
        val v = ContentValues().apply {
            put("dir", dir); put("nkey", nkey); put("pkg", pkg); put("app", app)
            put("chat", chat); put("content", content); put("postedAt", at)
        }
        return writableDatabase.insert("logs", null, v)
    }

    /** Skip logging the exact same text in the same chat within `withinMs` (debounce). */
    fun isDuplicate(dir: String, pkg: String, chat: String, content: String, withinMs: Long): Boolean {
        val c = readableDatabase.rawQuery(
            "SELECT postedAt FROM logs WHERE dir=? AND pkg=? AND chat=? AND content=? ORDER BY id DESC LIMIT 1",
            arrayOf(dir, pkg, chat, content)
        )
        c.use { return it.moveToNext() && System.currentTimeMillis() - it.getLong(0) < withinMs }
    }

    fun markRemoved(nkey: String, at: Long) {
        writableDatabase.execSQL(
            "UPDATE logs SET removedAt=? WHERE id=(SELECT id FROM logs WHERE nkey=? AND removedAt=0 AND dir='in' ORDER BY id DESC LIMIT 1)",
            arrayOf(at, nkey)
        )
    }

    /** filter: "all" | "out" | "in" */
    fun recent(filter: String = "all", limit: Int = 800): List<Entry> {
        val where = when (filter) { "out" -> "WHERE dir='out'"; "in" -> "WHERE dir='in'"; else -> "" }
        val c = readableDatabase.rawQuery(
            "SELECT id,dir,pkg,app,chat,content,postedAt,removedAt FROM logs $where ORDER BY id DESC LIMIT $limit", null
        )
        val out = ArrayList<Entry>()
        c.use {
            while (it.moveToNext()) {
                val posted = it.getLong(6); val removed = it.getLong(7)
                out.add(Entry(it.getLong(0), it.getString(1), it.getString(2), it.getString(3),
                    it.getString(4), it.getString(5), posted, removed, removed > 0 && removed - posted < 8000))
            }
        }
        return out
    }

    fun clear() { writableDatabase.execSQL("DELETE FROM logs") }
}
