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

package io.github.opensudokuce.ui.navigation

import androidx.compose.runtime.saveable.SaverScope
import io.github.opensudokuce.ui.settings.LicenseDocument
import io.kotest.matchers.shouldBe
import io.kotest.matchers.shouldNotBe
import kotlin.test.Test

class NavigationControllerTest {

    @Test
    fun testInitialScreen() {
        val nav = NavigationController(Screen.Title)
        nav.currentScreen shouldBe Screen.Title
    }

    @Test
    fun testNavigationStackPushAndPop() {
        val nav = NavigationController(Screen.Title)
        nav.navigateTo(Screen.FolderList)
        nav.currentScreen shouldBe Screen.FolderList

        nav.navigateTo(Screen.PuzzleList(1L, "Easy"))
        nav.currentScreen shouldBe Screen.PuzzleList(1L, "Easy")

        nav.navigateTo(Screen.Play(10L))
        nav.currentScreen shouldBe Screen.Play(10L)

        nav.popBackStack() shouldBe true
        nav.currentScreen shouldBe Screen.PuzzleList(1L, "Easy")

        nav.popBackStack() shouldBe true
        nav.currentScreen shouldBe Screen.FolderList

        nav.popBackStack() shouldBe true
        nav.currentScreen shouldBe Screen.Title

        // Cannot pop root
        nav.popBackStack() shouldBe false
        nav.currentScreen shouldBe Screen.Title
    }

    @Test
    fun testNavigateToRoot() {
        val nav = NavigationController(Screen.Title)
        nav.navigateTo(Screen.FolderList)
        nav.navigateTo(Screen.PuzzleList(2L, "Medium"))
        nav.navigateTo(Screen.Play(42L))

        nav.navigateToRoot()
        nav.currentScreen shouldBe Screen.Title
        nav.backStack.size shouldBe 1
    }

    @Test
    fun testPlayToSettingsAndBackStackPreservation() {
        val nav = NavigationController(Screen.Title)
        nav.navigateTo(Screen.PuzzleList(1L, "Easy"))
        nav.navigateTo(Screen.Play(10L))

        // On play screen
        nav.currentScreen shouldBe Screen.Play(10L)
        nav.backStack.any { it is Screen.Play } shouldBe true

        // Navigate to Settings from Play
        nav.navigateTo(Screen.Settings)
        nav.currentScreen shouldBe Screen.Settings
        nav.backStack.any { it is Screen.Play } shouldBe true

        // Navigate to CustomTheme from Settings
        nav.navigateTo(Screen.CustomTheme(isDark = false))
        nav.currentScreen shouldBe Screen.CustomTheme(isDark = false)
        nav.backStack.any { it is Screen.Play } shouldBe true

        // Back to Settings
        nav.popBackStack() shouldBe true
        nav.currentScreen shouldBe Screen.Settings
        nav.backStack.any { it is Screen.Play } shouldBe true

        // Back to Play
        nav.popBackStack() shouldBe true
        nav.currentScreen shouldBe Screen.Play(10L)
        nav.backStack.any { it is Screen.Play } shouldBe true

        // Exit Play screen back to PuzzleList
        nav.popBackStack() shouldBe true
        nav.currentScreen shouldBe Screen.PuzzleList(1L, "Easy")
        nav.backStack.none { it is Screen.Play } shouldBe true
    }

    @Test
    fun testSeveralScreensOpenedAtOnce() {
        val nav = NavigationController(Screen.Title)
        nav.navigateTo(Screen.PuzzleList(1L, "Easy"), Screen.Play(10L))
        nav.currentScreen shouldBe Screen.Play(10L)

        val saved = with(NavigationController.Saver) { SaverScope { true }.save(nav) }
        val restored = NavigationController.Saver.restore(saved!!)!!
        restored.backStack.toList() shouldBe listOf(Screen.Title, Screen.PuzzleList(1L, "Easy"), Screen.Play(10L))

        restored.popBackStack() shouldBe true
        restored.currentScreen shouldBe Screen.PuzzleList(1L, "Easy")
        restored.popBackStack() shouldBe true
        restored.currentScreen shouldBe Screen.Title
    }

    @Test
    fun testSaverRestoration() {
        val original = NavigationController(Screen.Title)
        original.navigateTo(Screen.FolderList)
        original.navigateTo(Screen.PuzzleList(3L, "Hard"))
        original.navigateTo(Screen.Play(99L))
        original.navigateTo(Screen.Settings)
        original.navigateTo(Screen.About)
        original.navigateTo(Screen.Edit(puzzleId = 12L, folderId = 3L, initialValues = "123"))
        original.navigateTo(Screen.CustomTheme(isDark = true))
        original.navigateTo(Screen.Licenses)
        original.navigateTo(Screen.LicenseText(LicenseDocument.NOTICE))

        val saver = NavigationController.Saver
        val scope = SaverScope { true }
        val saved = with(saver) { scope.save(original) }
        saved shouldBe listOf(
            listOf("Title"),
            listOf("FolderList"),
            listOf("PuzzleList", 3L, "Hard"),
            listOf("Play", 99L),
            listOf("Settings"),
            listOf("About"),
            listOf("Edit", 12L, 3L, "123"),
            listOf("CustomTheme", true),
            listOf("Licenses"),
            listOf("LicenseText", "NOTICE")
        )

        val restored = saver.restore(saved!!)
        restored shouldNotBe null
        restored!!.backStack.size shouldBe original.backStack.size
        restored.backStack shouldBe original.backStack
        restored.currentScreen shouldBe Screen.LicenseText(LicenseDocument.NOTICE)
    }
}
