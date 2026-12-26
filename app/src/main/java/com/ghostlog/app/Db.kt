package com.ghostlog.app

import android.content.ContentValues
import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper

/** One captured message notification. */
data class Entry(
    val id: Long,
    val pkg: String,
    val app: String,
    val chat: String,
    val content: String,
    val postedAt: Long,
    val removedAt: Long,   // 0 = still present
    val quick: Boolean      // removed within a few seconds -> likely deleted/unsent
)

/**
 * Plain SQLite store. Every message notification is logged. If the sender later
 * deletes or unsends it, the row stays here, which is the whole point.
 */
class Db(ctx: Context) : SQLiteOpenHelper(ctx, "ghostlog.db", null, 1) {

    override fun onCreate(db: SQLiteDatabase) {
        db.execSQL(
            """CREATE TABLE logs(
                id INTEGER PRIMARY KEY AUTOINCREMENT,
                nkey TEXT, pkg TEXT, app TEXT, chat TEXT, content TEXT,
                postedAt INTEGER, removedAt INTEGER DEFAULT 0)"""
        )
        db.execSQL("CREATE INDEX idx_posted ON logs(postedAt)")
    }

    override fun onUpgrade(db: SQLiteDatabase, old: Int, new: Int) {
        db.execSQL("DROP TABLE IF EXISTS logs"); onCreate(db)
    }

    fun insert(nkey: String, pkg: String, app: String, chat: String, content: String, at: Long): Long {
        val v = ContentValues().apply {
            put("nkey", nkey); put("pkg", pkg); put("app", app)
            put("chat", chat); put("content", content); put("postedAt", at)
        }
        return writableDatabase.insert("logs", null, v)
    }

    /** Mark the newest still-present row for this notification key as removed. */
    fun markRemoved(nkey: String, at: Long) {
        writableDatabase.execSQL(
            "UPDATE logs SET removedAt=? WHERE id=(SELECT id FROM logs WHERE nkey=? AND removedAt=0 ORDER BY id DESC LIMIT 1)",
            arrayOf(at, nkey)
        )
    }

    fun recent(limit: Int = 500, deletedOnly: Boolean = false): List<Entry> {
        val where = if (deletedOnly) "WHERE removedAt>0 AND removedAt-postedAt<8000" else ""
        val c = readableDatabase.rawQuery(
            "SELECT id,pkg,app,chat,content,postedAt,removedAt FROM logs $where ORDER BY id DESC LIMIT $limit", null
        )
        val out = ArrayList<Entry>()
        c.use {
            while (it.moveToNext()) {
                val posted = it.getLong(5); val removed = it.getLong(6)
                out.add(Entry(it.getLong(0), it.getString(1), it.getString(2), it.getString(3),
                    it.getString(4), posted, removed, removed > 0 && removed - posted < 8000))
            }
        }
        return out
    }

    fun clear() { writableDatabase.execSQL("DELETE FROM logs") }
}
