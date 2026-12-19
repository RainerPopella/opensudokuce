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

package io.github.opensudokuce.db

import android.content.Context
import androidx.sqlite.db.SupportSQLiteDatabase
import app.cash.sqldelight.db.QueryResult
import app.cash.sqldelight.db.SqlDriver
import app.cash.sqldelight.db.SqlSchema
import app.cash.sqldelight.driver.android.AndroidSqliteDriver

/** [onUpdate] is called before an existing database is upgraded or repaired, which can take long. */
class AndroidDatabaseDriverFactory(
    private val context: Context,
    private val databaseName: String = "opensudoku",
    private val onUpdate: () -> Unit = {}
) : DatabaseDriverFactory {
    override fun createDriver(): SqlDriver {
        return AndroidSqliteDriver(
            schema = OpenSudokuDatabase.Schema,
            context = context,
            name = databaseName,
            callback = OpenSudokuDatabaseCallback(OpenSudokuDatabase.Schema, onUpdate)
        )
    }

    private class OpenSudokuDatabaseCallback(
        schema: SqlSchema<QueryResult.Value<Unit>>,
        private val onUpdate: () -> Unit
    ) : AndroidSqliteDriver.Callback(schema) {
        override fun onUpgrade(
            db: SupportSQLiteDatabase,
            oldVersion: Int,
            newVersion: Int
        ) {
            super.onUpgrade(db, oldVersion, newVersion)
            ensureLegacySchemaCompatibility(db, isMigration = true)
        }

        override fun onDowngrade(
            db: SupportSQLiteDatabase,
            oldVersion: Int,
            newVersion: Int
        ) {
            // When migrating from legacy OpenSudoku (which had database versions up to 19)
            // to Compose Multiplatform SQLDelight (whose schema starts at version 1),
            // Android SQLiteOpenHelper detects a version downgrade (e.g. 19 -> 1)
            // and calls onDowngrade.
            // By default, onDowngrade throws an SQLiteException.
            // Here we ensure legacy database schema compatibility and clean up any
            // null values in non-nullable columns so SQLDelight can safely interact with it.
            ensureLegacySchemaCompatibility(db, isMigration = true)
        }

        override fun onOpen(db: SupportSQLiteDatabase) {
            super.onOpen(db)
            // Also verify columns on open in case columns were added to the SQLDelight schema
            // while the schema version remained 1 across development builds.
            ensureLegacySchemaCompatibility(db, isMigration = false)
        }

        private fun ensureLegacySchemaCompatibility(
            db: SupportSQLiteDatabase,
            isMigration: Boolean
        ) {
            var schemaModified = false

            // If the database has the 'folder' table from legacy versions (< 11), rename to 'folders'
            db.query("SELECT name FROM sqlite_master WHERE type='table' AND name='folder'").use { cursor ->
                if (cursor.moveToFirst()) {
                    db.execSQL("ALTER TABLE folder RENAME TO folders;")
                    schemaModified = true
                }
            }

            // Inspect columns of 'puzzles' table to ensure all required columns are present
            val existingColumns = mutableSetOf<String>()
            db.query("PRAGMA table_info(puzzles)").use { cursor ->
                val nameIndex = cursor.getColumnIndex("name")
                if (nameIndex != -1) {
                    while (cursor.moveToNext()) {
                        existingColumns.add(cursor.getString(nameIndex).lowercase())
                    }
                }
            }

            if (existingColumns.isNotEmpty()) {
                if (!existingColumns.contains("mistake_counter")) {
                    db.execSQL("ALTER TABLE puzzles ADD COLUMN mistake_counter INTEGER DEFAULT NULL;")
                    schemaModified = true
                }
                if (!existingColumns.contains("hint_usage")) {
                    if (existingColumns.contains("hint_counter")) {
                        db.execSQL("ALTER TABLE puzzles RENAME COLUMN hint_counter TO hint_usage;")
                    } else {
                        db.execSQL("ALTER TABLE puzzles ADD COLUMN hint_usage INTEGER DEFAULT NULL;")
                    }
                    schemaModified = true
                }
                if (!existingColumns.contains("rating_level")) {
                    db.execSQL("ALTER TABLE puzzles ADD COLUMN rating_level INTEGER NOT NULL DEFAULT 0;")
                    schemaModified = true
                }
                if (!existingColumns.contains("rating_value")) {
                    db.execSQL("ALTER TABLE puzzles ADD COLUMN rating_value INTEGER NOT NULL DEFAULT 0;")
                    schemaModified = true
                }
                if (!existingColumns.contains("suid")) {
                    db.execSQL("ALTER TABLE puzzles ADD COLUMN suid TEXT;")
                    schemaModified = true
                }
                if (!existingColumns.contains("solution")) {
                    db.execSQL("ALTER TABLE puzzles ADD COLUMN solution TEXT;")
                    schemaModified = true
                }
                if (!existingColumns.contains("rating_strategies")) {
                    db.execSQL("ALTER TABLE puzzles ADD COLUMN rating_strategies TEXT;")
                    schemaModified = true
                }
                if (!existingColumns.contains("rating_version")) {
                    db.execSQL("ALTER TABLE puzzles ADD COLUMN rating_version INTEGER NOT NULL DEFAULT 0;")
                    schemaModified = true
                }
                if (!existingColumns.contains("is_solver_used")) {
                    db.execSQL("ALTER TABLE puzzles ADD COLUMN is_solver_used INTEGER NOT NULL DEFAULT 0;")
                    schemaModified = true
                }

                repairLegacyDataOnce(db)

                // Ensure indexes exist
                db.execSQL("CREATE INDEX IF NOT EXISTS puzzles_folder_id_idx ON puzzles(folder_id);")
                db.execSQL("CREATE INDEX IF NOT EXISTS puzzles_original_values_idx ON puzzles(original_values);")
            }
        }

        /**
         * In legacy OpenSudoku and the initial 5.0.0 release, NULL values in columns SQLDelight maps to non-null
         * primitives, and corrupted state = 0 (PLAYING) for unplayed puzzles, could exist. Each repair statement
         * scans the whole puzzles table, which took ~2 s per statement on the main thread (~17 s cold start) for
         * large databases, so the repair runs once per database and is recorded in [MAINTENANCE_TABLE].
         * Bump [LEGACY_DATA_REPAIR_VERSION] when adding a new repair so existing databases run it again.
         */
        private fun repairLegacyDataOnce(db: SupportSQLiteDatabase) {
            db.execSQL("CREATE TABLE IF NOT EXISTS $MAINTENANCE_TABLE (key TEXT PRIMARY KEY NOT NULL, value INTEGER NOT NULL);")
            val doneVersion = db.query(
                "SELECT value FROM $MAINTENANCE_TABLE WHERE key = ?",
                arrayOf<Any?>(LEGACY_DATA_REPAIR_KEY)
            ).use { cursor -> if (cursor.moveToFirst()) cursor.getInt(0) else 0 }
            if (doneVersion >= LEGACY_DATA_REPAIR_VERSION) return
            val hasPuzzles = db.query("SELECT 1 FROM puzzles LIMIT 1").use { it.moveToFirst() }
            if (hasPuzzles) onUpdate()

            db.beginTransaction()
            try {
                db.execSQL("UPDATE puzzles SET last_played = 0 WHERE last_played IS NULL;")
                db.execSQL("UPDATE puzzles SET created = 0 WHERE created IS NULL;")
                db.execSQL("UPDATE puzzles SET state = 1 WHERE state IS NULL;")
                db.execSQL("UPDATE puzzles SET state = 1 WHERE state = 0 AND time = 0 AND (cells_data IS NULL OR cells_data = '') AND (command_stack IS NULL OR command_stack = '');")
                db.execSQL("UPDATE puzzles SET time = 0 WHERE time IS NULL;")
                db.execSQL("UPDATE puzzles SET rating_level = 0 WHERE rating_level IS NULL;")
                db.execSQL("UPDATE puzzles SET rating_value = 0 WHERE rating_value IS NULL;")
                db.execSQL("UPDATE puzzles SET rating_version = 0 WHERE rating_version IS NULL;")
                db.execSQL("UPDATE puzzles SET is_solver_used = 0 WHERE is_solver_used IS NULL;")
                db.execSQL("UPDATE folders SET created = 0 WHERE created IS NULL;")
                db.execSQL(
                    "INSERT OR REPLACE INTO $MAINTENANCE_TABLE (key, value) VALUES (?, ?);",
                    arrayOf<Any?>(LEGACY_DATA_REPAIR_KEY, LEGACY_DATA_REPAIR_VERSION)
                )
                db.setTransactionSuccessful()
            } finally {
                db.endTransaction()
            }
        }

        private companion object {
            const val MAINTENANCE_TABLE = "android_db_maintenance"
            const val LEGACY_DATA_REPAIR_KEY = "legacy_data_repair"
            const val LEGACY_DATA_REPAIR_VERSION = 1
        }
    }
}
