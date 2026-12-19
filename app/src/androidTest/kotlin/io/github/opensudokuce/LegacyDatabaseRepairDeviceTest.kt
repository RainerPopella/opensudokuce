/*
 * This file is part of Open Sudoku - an open-source Sudoku game.
 * Copyright (C) 2026 by Open Sudoku authors.
 *
 * This program is free software: you can redistribute it and/or modify it under the terms of the GNU General Public License as published by the
 * Free Software Foundation, either version 3 of the License, or (at your option) any later version.
 *
 * This program is distributed in the hope that it will be useful, but WITHOUT ANY WARRANTY; without even the implied warranty of MERCHANTABILITY or
 * FITNESS FOR A PARTICULAR PURPOSE.  See the GNU General Public License for more details.
 */

package io.github.opensudokuce

import android.content.Context
import android.database.sqlite.SQLiteDatabase
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import io.github.opensudokuce.db.AndroidDatabaseDriverFactory
import io.github.opensudokuce.db.OpenSudokuDatabase
import io.github.opensudokuce.ui.startup.DatabaseStartup
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

/**
 * Checks that the legacy data repair in [AndroidDatabaseDriverFactory] runs on the first open of a legacy database,
 * is skipped on later opens (it used to scan the whole puzzles table on every app start), and runs again when its
 * recorded version is older than the current one. Uses its own database name, so the app's puzzles are not touched.
 */
@RunWith(AndroidJUnit4::class)
class LegacyDatabaseRepairDeviceTest {

    private val context: Context = InstrumentationRegistry.getInstrumentation().targetContext
    private val dbName = "legacy-repair-test"
    private val puzzle = "530070000600195000098000060800060003400803001700020006060000280000419005000080079"

    @Before
    fun setUp() {
        context.deleteDatabase(dbName)
    }

    @After
    fun tearDown() {
        context.deleteDatabase(dbName)
    }

    @Test
    fun legacyDatabaseIsRepairedOnceAndRepairIsSkippedOnLaterOpens() {
        createLegacyDatabase()

        // First open: legacy version 19 -> downgrade path, schema upgrade and data repair.
        openThroughFactory()
        withRawDb { db ->
            assertTrue(tableExists(db, "folders"))
            assertFalse(tableExists(db, "folder"))
            val columns = columns(db, "puzzles")
            assertTrue(columns.containsAll(listOf("hint_usage", "mistake_counter", "rating_version", "is_solver_used")))
            assertFalse(columns.contains("hint_counter"))
            assertEquals(0, count(db, "puzzles WHERE last_played IS NULL OR created IS NULL OR state IS NULL OR time IS NULL"))
            assertEquals(0, count(db, "folders WHERE created IS NULL"))
            // Unplayed puzzle with corrupted state = 0 (PLAYING) is reset to NOT_STARTED.
            assertEquals(1L, longValue(db, "SELECT state FROM puzzles WHERE _id = 2"))
            // A puzzle really in progress keeps PLAYING.
            assertEquals(0L, longValue(db, "SELECT state FROM puzzles WHERE _id = 3"))
            assertEquals(1600000000000L, longValue(db, "SELECT created FROM puzzles WHERE _id = 4"))
            assertEquals(1L, repairVersion(db))

            // Put a NULL back: if a later open repaired it, the repair would still be running on every start.
            db.execSQL("UPDATE puzzles SET last_played = NULL WHERE _id = 1")
        }

        // Later opens (several app starts): the repair is skipped.
        repeat(3) {
            openThroughFactory()
            withRawDb { db ->
                assertEquals(1, count(db, "puzzles WHERE last_played IS NULL"))
                assertEquals(1L, repairVersion(db))
            }
        }

        // An older recorded version runs the repair again.
        withRawDb { db -> db.execSQL("UPDATE android_db_maintenance SET value = 0 WHERE key = 'legacy_data_repair'") }
        openThroughFactory()
        withRawDb { db ->
            assertEquals(0, count(db, "puzzles WHERE last_played IS NULL"))
            assertEquals(1L, repairVersion(db))
        }
    }

    @Test
    fun freshDatabaseRecordsRepairAndStaysUsableAcrossOpens() {
        repeat(3) {
            val driver = AndroidDatabaseDriverFactory(context, dbName).createDriver()
            try {
                val db = OpenSudokuDatabase(driver)
                if (it == 0) {
                    db.folderQueries.insertFolder(1000L, "Folder")
                    val folderId = db.folderQueries.selectByName("Folder").executeAsOne()._id
                    db.puzzleQueries.insertPuzzle(
                        folderId, 0L, 1L, 0L, null, null, 0L, puzzle, null, "", "", 0L, 0L, null, null, "", 0L, 0L
                    )
                }
                assertEquals(1, db.folderQueries.selectAll().executeAsList().size)
                assertEquals(1, db.puzzleQueries.selectAll().executeAsList().size)
            } finally {
                driver.close()
            }
            withRawDb { raw -> assertEquals(1L, repairVersion(raw)) }
        }
    }

    @Test
    fun startupUpdatesLegacyDatabaseOnceAndSaysSo() {
        createLegacyDatabase()
        repeat(2) { start ->
            var isNew = false
            val startup = DatabaseStartup({ onUpdate -> AndroidDatabaseDriverFactory(context, dbName, onUpdate) }, { isNew = true })
            val deadline = System.currentTimeMillis() + 10_000
            while (startup.repository == null && startup.failure == null && System.currentTimeMillis() < deadline) Thread.sleep(10)
            assertEquals(null, startup.failure)
            assertEquals(4L, startup.repository!!.countPuzzlesForFolder(1L))
            assertEquals(start == 0, startup.isUpdating)
            assertFalse(isNew)
        }
    }

    private fun createLegacyDatabase() {
        val db = SQLiteDatabase.openOrCreateDatabase(context.getDatabasePath(dbName), null)
        try {
            db.execSQL("CREATE TABLE folder (_id INTEGER PRIMARY KEY AUTOINCREMENT, created INTEGER, name TEXT NOT NULL UNIQUE);")
            db.execSQL(
                "CREATE TABLE puzzles (_id INTEGER PRIMARY KEY AUTOINCREMENT, folder_id INTEGER, created INTEGER, state INTEGER, " +
                    "time INTEGER, hint_counter INTEGER, last_played INTEGER, original_values TEXT NOT NULL, cells_data TEXT, " +
                    "command_stack TEXT, user_note TEXT);"
            )
            db.execSQL("INSERT INTO folder (_id, created, name) VALUES (1, NULL, 'Legacy');")
            // 1: NULLs everywhere; 2: unplayed puzzle stored with state = 0; 3: real puzzle in progress.
            db.execSQL("INSERT INTO puzzles (_id, folder_id, created, state, time, last_played, original_values) VALUES (1, 1, NULL, NULL, NULL, NULL, '$puzzle');")
            db.execSQL("INSERT INTO puzzles (_id, folder_id, created, state, time, last_played, original_values, cells_data, command_stack) VALUES (2, 1, 0, 0, 0, 0, '$puzzle', '', '');")
            db.execSQL("INSERT INTO puzzles (_id, folder_id, created, state, time, last_played, original_values, cells_data, command_stack) VALUES (3, 1, 0, 0, 42, 5, '$puzzle', 'version: 4\n', '');")
            // 4: v4 puzzle with a real creation date, which must survive the upgrade.
            db.execSQL("INSERT INTO puzzles (_id, folder_id, created, state, time, last_played, original_values) VALUES (4, 1, 1600000000000, 1, 0, 0, '$puzzle');")
            db.version = 19
        } finally {
            db.close()
        }
    }

    /** Opens the database the way the app does, which runs the open callbacks. */
    private fun openThroughFactory() {
        val driver = AndroidDatabaseDriverFactory(context, dbName).createDriver()
        try {
            OpenSudokuDatabase(driver).folderQueries.selectAll().executeAsList()
        } finally {
            driver.close()
        }
    }

    private fun withRawDb(block: (SQLiteDatabase) -> Unit) {
        val db = SQLiteDatabase.openDatabase(context.getDatabasePath(dbName).path, null, SQLiteDatabase.OPEN_READWRITE)
        try {
            block(db)
        } finally {
            db.close()
        }
    }

    private fun tableExists(db: SQLiteDatabase, name: String): Boolean =
        db.rawQuery("SELECT 1 FROM sqlite_master WHERE type = 'table' AND name = ?", arrayOf(name)).use { it.moveToFirst() }

    private fun columns(db: SQLiteDatabase, table: String): Set<String> =
        db.rawQuery("PRAGMA table_info($table)", null).use { cursor ->
            buildSet { while (cursor.moveToNext()) add(cursor.getString(cursor.getColumnIndexOrThrow("name"))) }
        }

    private fun count(db: SQLiteDatabase, fromWhere: String): Int =
        db.rawQuery("SELECT COUNT(*) FROM $fromWhere", null).use { it.moveToFirst(); it.getInt(0) }

    private fun longValue(db: SQLiteDatabase, sql: String): Long =
        db.rawQuery(sql, null).use { it.moveToFirst(); it.getLong(0) }

    private fun repairVersion(db: SQLiteDatabase): Long =
        longValue(db, "SELECT value FROM android_db_maintenance WHERE key = 'legacy_data_repair'")
}
