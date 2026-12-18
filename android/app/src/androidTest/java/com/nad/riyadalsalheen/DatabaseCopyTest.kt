package com.nad.riyadalsalheen

import android.database.sqlite.SQLiteDatabase
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

/**
 * The book's database: the app copies it out of the APK on first start, and again when the copy
 * on the phone is not the version it ships (how every content update reaches users).
 */
@RunWith(AndroidJUnit4::class)
class DatabaseCopyTest : AppTest() {

    private val file = context.getDatabasePath("riyad_salheen.db")

    private fun <T> open(flags: Int, block: (SQLiteDatabase) -> T): T =
        SQLiteDatabase.openDatabase(file.path, null, flags).let { db -> try { block(db) } finally { db.close() } }

    private fun hasTable(name: String) = open(SQLiteDatabase.OPEN_READONLY) { db ->
        db.rawQuery("SELECT 1 FROM sqlite_master WHERE type = 'table' AND name = ?", arrayOf(name)).use { it.moveToFirst() }
    }

    @Test
    fun firstStart_copiesTheBook() {
        seed()
        file.delete()
        launchAt(5).close()
        assertTrue("$file exists", file.exists())
        open(SQLiteDatabase.OPEN_READONLY) { db ->
            assertEquals("the version the app ships", 1, db.version)
            assertTrue("hadiths", db.rawQuery("SELECT count(*) FROM hadiths", null).use { it.moveToFirst(); it.getInt(0) } > 0)
        }
    }

    @Test
    fun anOlderCopy_isReplaced() {
        seed()
        launchAt(1).close()
        open(SQLiteDatabase.OPEN_READWRITE) { db ->   // mark the copy, and make it look older
            db.execSQL("CREATE TABLE left_from_before (x)")
            db.version = 0
        }
        launchAt(5).close()
        assertFalse("the old copy is gone", hasTable("left_from_before"))
        assertEquals(1, open(SQLiteDatabase.OPEN_READONLY) { it.version })
    }
}
