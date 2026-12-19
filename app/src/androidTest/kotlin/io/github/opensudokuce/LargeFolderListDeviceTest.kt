/*
 * This file is part of Open Sudoku - an open-source Sudoku game.
 * Copyright (C) 2026 by Open Sudoku authors.
 *
 * This program is free software: you can redistribute it and/or modify it under the terms of the GNU General Public License as published by the
 * Free Software Foundation, either version 3 of the License, or (at your option) any later version.
 *
 * This program is distributed in the hope that it will be useful, but WITHOUT ANY WARRANTY; without even the implied warranty of MERCHANTABILITY or
 * FITNESS FOR A PARTICULAR PURPOSE.  See the GNU General Public License for more details.
 *
 * You should have received a copy of the GNU General Public License along with this program.  If not, see <https://www.gnu.org/licenses/>.
 */

package io.github.opensudokuce

import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.util.Log
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assume.assumeTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import io.github.opensudokuce.db.AndroidDatabaseDriverFactory
import io.github.opensudokuce.db.OpenSudokuDatabase
import io.github.opensudokuce.db.addPuzzleListIndexIfMissing
import io.github.opensudokuce.gui.settings.PuzzleSortOption
import io.github.opensudokuce.repository.SqlDelightSudokuRepository
import kotlin.system.measureTimeMillis

/**
 * Lists a folder of 120,000 puzzles in a database created by version 4 and logs the timings (tag LargeFolderList).
 * Skipped unless the instrumentation argument `stress` is `true`. Uses its own database name.
 */
@RunWith(AndroidJUnit4::class)
class LargeFolderListDeviceTest {
    private val context: Context = InstrumentationRegistry.getInstrumentation().targetContext
    private val dbName = "large-folder-list-test"

    @Before
    fun setUp() {
        assumeTrue(InstrumentationRegistry.getArguments().getString("stress") == "true")
        context.deleteDatabase(dbName)
        createVersion4Database()
    }

    @After
    fun tearDown() {
        context.deleteDatabase(dbName)
    }

    @Test
    fun listsLargeFolderOfAnOlderDatabase() {
        repeat(2) { start ->
            val factory = AndroidDatabaseDriverFactory(context, dbName)
            val driver = factory.createDriver()
            try {
                val repository = SqlDelightSudokuRepository(OpenSudokuDatabase(driver))
                timed("start $start: open the database") { repository.getFolderList() }
                timed("start $start: add the list index") { addPuzzleListIndexIfMissing(driver) }
                timed("start $start: first folder list with counts") {
                    assertEquals(PUZZLE_COUNT, repository.getFolderList(withCounts = true).single().puzzleCount)
                }
                for (option in PuzzleSortOption.entries) {
                    for (offset in listOf(0, 10_000)) {
                        timed("start $start: $option, 100 rows from $offset") {
                            assertEquals(100, repository.getPuzzlesForFolder(1L, sortOption = option, limit = 100, offset = offset).size)
                        }
                    }
                }
            } finally {
                driver.close()
            }
        }
    }

    private fun timed(label: String, block: () -> Unit) {
        Log.i("LargeFolderList", "$label: ${measureTimeMillis(block)} ms")
    }

    private fun createVersion4Database() {
        val db = SQLiteDatabase.openOrCreateDatabase(context.getDatabasePath(dbName).apply { parentFile?.mkdirs() }, null)
        db.use {
            it.execSQL("CREATE TABLE folder (_id INTEGER PRIMARY KEY AUTOINCREMENT, created INTEGER, name TEXT NOT NULL UNIQUE);")
            it.execSQL(
                "CREATE TABLE puzzles (_id INTEGER PRIMARY KEY AUTOINCREMENT, folder_id INTEGER, created INTEGER, state INTEGER, " +
                    "time INTEGER, mistake_counter INTEGER, hint_usage INTEGER, last_played INTEGER, original_values TEXT NOT NULL, " +
                    "cells_data TEXT, command_stack TEXT, user_note TEXT);"
            )
            it.execSQL("INSERT INTO folder (_id, created, name) VALUES (1, 1, 'Large');")
            // Every 60th puzzle is played and has a 50 KB history.
            it.execSQL(
                "WITH RECURSIVE n(i) AS (SELECT 1 UNION ALL SELECT i + 1 FROM n WHERE i < $PUZZLE_COUNT) " +
                    "INSERT INTO puzzles SELECT i, 1, 1700000000000 + i / 500, CASE WHEN i % 120 = 0 THEN 2 WHEN i % 60 = 0 THEN 0 ELSE 1 END, " +
                    "CASE WHEN i % 60 = 0 THEN i ELSE 0 END, i % 3, i % 2, CASE WHEN i % 60 = 0 THEN 1700000000000 + i * 7919 % 1000003 ELSE 0 END, " +
                    "substr(hex(randomblob(41)), 1, 81), hex(randomblob(CASE WHEN i % 60 = 0 THEN 700 ELSE 60 END)), " +
                    "CASE WHEN i % 60 = 0 THEN hex(randomblob(25000)) ELSE '' END, '' FROM n;"
            )
            it.version = 19
        }
    }

    private companion object {
        const val PUZZLE_COUNT = 120_000
    }
}
