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

package io.github.opensudokuce.ui.theme

import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.platform.ClipboardManager
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.runComposeUiTest
import androidx.compose.ui.text.AnnotatedString
import com.russhwolf.settings.MapSettings
import io.github.opensudokuce.game.io.ImportFile
import io.github.opensudokuce.settings.GameSettingsRepository
import io.github.opensudokuce.settings.THEME_CUSTOM_DARK
import io.github.opensudokuce.settings.THEME_CUSTOM_LIGHT
import io.github.opensudokuce.settings.THEME_OPENSUDOKU
import io.github.opensudokuce.theme.SharedTheme
import io.github.opensudokuce.theme.ThemeSharing
import io.github.opensudokuce.ui.OpenSudokuApp
import io.github.opensudokuce.ui.navigation.Screen
import io.kotest.matchers.shouldBe
import kotlinx.cinterop.BetaInteropApi
import kotlinx.cinterop.ExperimentalForeignApi
import platform.Foundation.NSString
import platform.Foundation.NSTemporaryDirectory
import platform.Foundation.NSUTF8StringEncoding
import platform.Foundation.create
import platform.Foundation.dataUsingEncoding
import platform.Foundation.writeToFile
import kotlin.test.Test

@OptIn(ExperimentalTestApi::class)
class ThemeImportTest {
    private val settings = GameSettingsRepository(MapSettings())
    private var externalFile by mutableStateOf<ImportFile?>(null)

    private val clipboard = object : ClipboardManager {
        var content = ""
        override fun getText() = AnnotatedString(content)
        override fun setText(annotatedString: AnnotatedString) {
            content = annotatedString.text
        }
    }

    private fun theme(isDark: Boolean, vararg colors: Pair<String, Long>, baseTheme: String = if (isDark) "ruby" else "latte") =
        ThemeSharing.write(SharedTheme("Sea", isDark, baseTheme, isEvenBoxShaded = false, colors = colors.associate { it.first to it.second.toInt() }))

    private fun ComposeUiTest.showApp(screen: Screen) {
        setContent {
            CompositionLocalProvider(LocalClipboardManager provides clipboard) {
                OpenSudokuApp(
                    settingsRepository = settings,
                    initialScreen = screen,
                    externalFile = externalFile,
                    onExternalFileImported = { externalFile = null }
                )
            }
        }
    }

    private fun ComposeUiTest.paste(text: String) {
        clipboard.content = text
        onNodeWithContentDescription("More options").performClick()
        onNodeWithText("Paste theme").performClick()
        waitForIdle()
    }

    @OptIn(ExperimentalForeignApi::class, BetaInteropApi::class)
    private fun ComposeUiTest.openFromOutside(text: String) {
        val path = NSTemporaryDirectory() + "theme-import-test.json"
        NSString.create(string = text).dataUsingEncoding(NSUTF8StringEncoding)!!.writeToFile(path, atomically = true)
        externalFile = ImportFile(path, "theme.json", text.length.toLong())
        waitUntil(timeoutMillis = 10_000) { externalFile == null }
        waitForIdle()
    }

    @Test
    fun `pasted theme is previewed and after the import shown in the editor at once`() = runComposeUiTest {
        showApp(Screen.CustomTheme(isDark = false))
        paste(theme(isDark = false, "Background" to 0xFFABCDEF, "ValueText" to 0xFF000000, "MarksText" to 0xFF000000))
        onNodeWithText("Sea").assertExists()
        val preview = onNodeWithTag(THEME_PREVIEW_TAG).captureToImage().toPixelMap()
        val hasNewColor = (0 until preview.width).any { x -> (0 until preview.height).any { y -> preview[x, y] == Color(0xFFABCDEF) } }
        hasNewColor shouldBe true
        settings.theme shouldBe THEME_OPENSUDOKU

        onNodeWithText("Import").performClick()
        waitForIdle()
        settings.theme shouldBe THEME_CUSTOM_LIGHT
        settings.getCustomColorScheme(isDark = false).cellBackground shouldBe Color(0xFFABCDEF)
        onNodeWithText("Caramel Latte").assertExists()
        onNodeWithText("Low Contrast").assertDoesNotExist()
    }

    @Test
    fun `cancelled import changes nothing`() = runComposeUiTest {
        showApp(Screen.CustomTheme(isDark = false))
        val before = settings.getCustomColorScheme(isDark = false)
        paste(theme(isDark = false, "Background" to 0xFFABCDEF))
        onNodeWithText("Cancel").performClick()
        waitForIdle()
        settings.getCustomColorScheme(isDark = false) shouldBe before
        settings.theme shouldBe THEME_OPENSUDOKU
    }

    @Test
    fun `dark theme pasted in the light editor opens the dark one`() = runComposeUiTest {
        showApp(Screen.CustomTheme(isDark = false))
        paste(theme(isDark = true, baseTheme = "from_the_future"))
        onNodeWithText("The base theme of this file is not available", substring = true).assertExists()
        onNodeWithText("Import").performClick()
        waitForIdle()
        settings.darkTheme shouldBe THEME_CUSTOM_DARK
        settings.theme shouldBe THEME_OPENSUDOKU
        onNodeWithText("AMOLED", substring = true).assertExists()
    }

    @Test
    fun `hard to read colors are kept until the user has them fixed`() = runComposeUiTest {
        showApp(Screen.CustomTheme(isDark = false))
        paste(theme(isDark = false, "Background" to 0xFFFFFFFF, "ValueText" to 0xFFFFFFFF))
        onNodeWithText("Import").performClick()
        waitForIdle()
        settings.getCustomColorScheme(isDark = false).textValue shouldBe Color.White

        onAllNodesWithText("Fix Automatically").fetchSemanticsNodes().size shouldBe 2
        onAllNodesWithText("Fix Automatically")[1].performClick()
        waitForIdle()
        settings.getCustomColorScheme(isDark = false).textValue shouldBe Color.Black
        settings.isLowContrastNoticeSeen(isDark = false) shouldBe true
        onNodeWithText("Fix Automatically").assertDoesNotExist()
    }

    @Test
    fun `texts that are not a usable theme are refused with a message`() = runComposeUiTest {
        showApp(Screen.CustomTheme(isDark = false))
        for (text in listOf("", "530070000", theme(isDark = false).dropLast(4))) {
            paste(text)
            onNodeWithText("This is not a color theme", substring = true).assertExists()
            onNodeWithText("OK").performClick()
            waitForIdle()
        }
        paste(theme(isDark = false).replace("\"version\": 1", "\"version\": 2"))
        onNodeWithText("newer version", substring = true).assertExists()
        settings.theme shouldBe THEME_OPENSUDOKU
    }

    @Test
    fun `theme file opened from outside is imported from any screen`() = runComposeUiTest {
        showApp(Screen.Title)
        openFromOutside(theme(isDark = true, "Line" to 0xFF123456))
        onNodeWithText("Import").performClick()
        waitForIdle()
        settings.getCustomColorScheme(isDark = true).gridLine shouldBe Color(0xFF123456)
        onNodeWithText("Ruby").assertExists()
    }

    @Test
    fun `damaged theme file opened from outside is reported as a theme`() = runComposeUiTest {
        showApp(Screen.Title)
        openFromOutside(theme(isDark = true).dropLast(4))
        onNodeWithText("This is not a color theme", substring = true).assertExists()
    }
}
