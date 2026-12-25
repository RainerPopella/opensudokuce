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

import androidx.compose.runtime.Composable
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.saveable.Saver
import androidx.compose.runtime.saveable.rememberSaveable
import io.github.opensudokuce.ui.settings.LicenseDocument

/**
 * Available screen destinations in OpenSudoku.
 */
sealed interface Screen {
    data object Title : Screen
    data object FolderList : Screen
    data class PuzzleList(val folderId: Long, val folderName: String) : Screen
    data class Play(val puzzleId: Long) : Screen
    data object Settings : Screen
    data object About : Screen
    data object Licenses : Screen
    data class LicenseText(val document: LicenseDocument) : Screen
    data class Edit(val puzzleId: Long? = null, val folderId: Long? = null, val initialValues: String? = null) : Screen
    data class CustomTheme(val isDark: Boolean) : Screen
}

/**
 * Simple, type-safe stack-based navigation controller for Compose Multiplatform.
 */
class NavigationController(initialScreen: Screen = Screen.Title) {
    val backStack = mutableStateListOf<Screen>(initialScreen)

    val currentScreen: Screen
        get() = backStack.lastOrNull() ?: Screen.Title

    /** Opens the last of [screens]. Going back from it leads through the others, which are not shown on the way in. */
    fun navigateTo(vararg screens: Screen) {
        backStack.addAll(screens)
    }

    fun popBackStack(): Boolean {
        if (backStack.size > 1) {
            backStack.removeAt(backStack.size - 1)
            return true
        }
        return false
    }

    fun navigateToRoot() {
        while (backStack.size > 1) {
            backStack.removeAt(backStack.size - 1)
        }
    }

    companion object {
        val Saver: Saver<NavigationController, List<List<Any?>>> = Saver(
            save = { controller ->
                controller.backStack.map { screen ->
                    when (screen) {
                        is Screen.Title -> listOf("Title")
                        is Screen.FolderList -> listOf("FolderList")
                        is Screen.PuzzleList -> listOf("PuzzleList", screen.folderId, screen.folderName)
                        is Screen.Play -> listOf("Play", screen.puzzleId)
                        is Screen.Settings -> listOf("Settings")
                        is Screen.About -> listOf("About")
                        is Screen.Licenses -> listOf("Licenses")
                        is Screen.LicenseText -> listOf("LicenseText", screen.document.name)
                        is Screen.Edit -> listOf("Edit", screen.puzzleId, screen.folderId, screen.initialValues)
                        is Screen.CustomTheme -> listOf("CustomTheme", screen.isDark)
                    }
                }
            },
            restore = { saved ->
                val controller = NavigationController()
                val restoredScreens = saved.mapNotNull { item ->
                    val type = item.firstOrNull() as? String ?: return@mapNotNull null
                    when (type) {
                        "Title" -> Screen.Title
                        "FolderList" -> Screen.FolderList
                        "PuzzleList" -> {
                            val id = (item.getOrNull(1) as? Number)?.toLong() ?: return@mapNotNull null
                            val name = item.getOrNull(2) as? String ?: ""
                            Screen.PuzzleList(id, name)
                        }
                        "Play" -> {
                            val id = (item.getOrNull(1) as? Number)?.toLong() ?: return@mapNotNull null
                            Screen.Play(id)
                        }
                        "Settings" -> Screen.Settings
                        "About" -> Screen.About
                        "Licenses" -> Screen.Licenses
                        "LicenseText" -> {
                            val document = LicenseDocument.entries.find { it.name == item.getOrNull(1) } ?: return@mapNotNull null
                            Screen.LicenseText(document)
                        }
                        "Edit" -> {
                            val pId = (item.getOrNull(1) as? Number)?.toLong()
                            val fId = (item.getOrNull(2) as? Number)?.toLong()
                            val initVal = item.getOrNull(3) as? String
                            Screen.Edit(pId, fId, initVal)
                        }
                        "CustomTheme" -> {
                            val isDark = item.getOrNull(1) as? Boolean ?: false
                            Screen.CustomTheme(isDark)
                        }
                        else -> null
                    }
                }
                if (restoredScreens.isNotEmpty()) {
                    controller.backStack.clear()
                    controller.backStack.addAll(restoredScreens)
                }
                controller
            }
        )
    }
}

@Composable
fun rememberNavigationController(initialScreen: Screen = Screen.Title): NavigationController {
    return rememberSaveable(saver = NavigationController.Saver) {
        NavigationController(initialScreen)
    }
}
