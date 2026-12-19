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

package io.github.opensudokuce.ui.startup

import app.cash.sqldelight.db.QueryResult
import app.cash.sqldelight.db.SqlDriver
import io.kotest.matchers.shouldBe
import kotlinx.coroutines.delay
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import io.github.opensudokuce.db.DatabaseDriverFactory
import io.github.opensudokuce.db.createTestDriver
import kotlin.test.AfterTest
import kotlin.test.Test

class DatabaseStartupTest {
    private val driver: SqlDriver = createTestDriver()
    private var newInstallations = 0

    @AfterTest
    fun tearDown() = driver.close()

    private fun start(factory: DatabaseDriverFactory = DatabaseDriverFactory { driver }): DatabaseStartup =
        DatabaseStartup({ factory }, { newInstallations++ })

    private fun DatabaseStartup.awaitEnd() = runBlocking {
        withTimeout(10_000) { while (repository == null && failure == null) delay(5) }
    }

    private fun listIndexSql(): String? = driver.executeQuery(
        null, "SELECT sql FROM sqlite_master WHERE name = 'puzzles_list_idx'",
        { cursor -> QueryResult.Value(if (cursor.next().value) cursor.getString(0) else null) }, 0
    ).value?.filterNot { it.isWhitespace() }

    @Test
    fun newInstallationIsFilledAndIsNotAnUpdate() {
        val startup = start()
        startup.awaitEnd()
        (startup.repository!!.getFolderList().isNotEmpty()) shouldBe true
        newInstallations shouldBe 1
        startup.isUpdating shouldBe false
    }

    @Test
    fun olderDatabaseGetsTheListIndexOnce() {
        start().awaitEnd()
        val sqlOfNewDatabase = listIndexSql()
        driver.execute(null, "DROP INDEX puzzles_list_idx", 0)

        val update = start()
        update.awaitEnd()
        update.isUpdating shouldBe true
        listIndexSql() shouldBe sqlOfNewDatabase

        val nextStart = start()
        nextStart.awaitEnd()
        nextStart.isUpdating shouldBe false
        newInstallations shouldBe 1
    }

    @Test
    fun slowOpeningDoesNotBlockTheCallerForLong() {
        val startup = start { runBlocking { delay(1_500) }; driver }
        startup.waitBriefly()
        startup.repository shouldBe null
        startup.awaitEnd()
        startup.failure shouldBe null
    }

    @Test
    fun failureIsReported() {
        val startup = start { error("broken") }
        startup.awaitEnd()
        startup.failure?.message shouldBe "broken"
    }
}
