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

package io.github.opensudokuce.platform

import io.kotest.matchers.shouldBe
import kotlin.test.Test

class KnownFolderNameTest {
    private val containers = "/private/var/mobile/Containers"
    private val cloud = "/private/var/mobile/Library/Mobile Documents"

    @Test
    fun `folders that the user made keep their names`() {
        knownFolderName("$containers/Shared/AppGroup/6297E8CD/File Provider Storage/Sudoku/") shouldBe "Sudoku"
        knownFolderName("$cloud/com~apple~CloudDocs/Documents") shouldBe "Documents"
        knownFolderName("$containers/Data/Application/003ED32D/Documents/Backups") shouldBe "Backups"
    }

    @Test
    fun `internal names of the system are not shown`() {
        knownFolderName("$containers/Shared/AppGroup/6297E8CD/File Provider Storage") shouldBe null
        knownFolderName("$cloud/com~apple~CloudDocs") shouldBe null
        knownFolderName("$cloud/iCloud~com~example~app/Documents") shouldBe null
        knownFolderName("$containers/Data/Application/003ED32D/Documents") shouldBe null
        knownFolderName("/") shouldBe null
    }
}
