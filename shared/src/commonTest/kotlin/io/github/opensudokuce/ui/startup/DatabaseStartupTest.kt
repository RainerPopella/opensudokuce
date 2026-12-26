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

    private fun start(
        folderNames: suspend () -> DefaultFolderNames = { DefaultFolderNames("Łatwe", "Średnie", "Trudne") },
        createDriver: (onMigrate: () -> Unit) -> SqlDriver = { driver }
    ): DatabaseStartup {
        val factory = object : DatabaseDriverFactory {
            override fun createDriver(onMigrate: () -> Unit) = createDriver(onMigrate)
            override fun openBackup(path: String) = error("not used")
        }
        return DatabaseStartup(factory, { newInstallations++ }, folderNames)
    }

    private fun DatabaseStartup.awaitEnd() = runBlocking {
        withTimeout(10_000) { while (repository == null && failure == null) delay(5) }
    }

    @Test
    fun newInstallationIsFilledOnce() {
        val startup = start()
        startup.awaitEnd()
        (startup.repository!!.getFolderList().isNotEmpty()) shouldBe true
        newInstallations shouldBe 1

        start().awaitEnd()
        newInstallations shouldBe 1
    }

    private fun DatabaseStartup.folderNames() = repository!!.getFolderList().sortedBy { it.id }.map { it.name }

    @Test
    fun newFoldersGetTheGivenNames() {
        val startup = start()
        startup.awaitEnd()
        startup.folderNames() shouldBe listOf("Łatwe", "Średnie", "Trudne")
    }

    @Test
    fun newFoldersGetEnglishNamesWhenTheGivenOnesCannotBeRead() {
        val startup = start(folderNames = { error("no resources") })
        startup.awaitEnd()
        startup.failure shouldBe null
        startup.folderNames() shouldBe listOf("Easy", "Medium", "Hard")
        newInstallations shouldBe 1
    }

    @Test
    fun existingFoldersKeepTheirNames() {
        start().awaitEnd()

        var namesRead = false
        val startup = start(folderNames = { namesRead = true; DefaultFolderNames("Easy", "Medium", "Hard") })
        startup.awaitEnd()
        startup.folderNames() shouldBe listOf("Łatwe", "Średnie", "Trudne")
        namesRead shouldBe false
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

    @Test
    fun isMigratingIsSetOnlyWhenMigrationRuns() {
        val normal = start()
        normal.awaitEnd()
        normal.isMigrating shouldBe false

        val migrating = start { onMigrate ->
            onMigrate()
            driver
        }
        migrating.awaitEnd()
        migrating.isMigrating shouldBe true
    }
}
