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

import android.content.ComponentName
import androidx.activity.ComponentActivity
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.AndroidComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.v2.runAndroidComposeUiTest
import androidx.core.view.WindowCompat
import com.russhwolf.settings.MapSettings
import io.github.opensudokuce.settings.GameSettingsRepository
import io.kotest.matchers.shouldBe
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import kotlin.test.BeforeTest
import kotlin.test.Test

/** Icons of the system bars while a custom theme of the other kind than the app theme is edited. */
@OptIn(ExperimentalTestApi::class)
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class SystemBarsInThemeEditorTest {
    private val repository = GameSettingsRepository(MapSettings())
    private var isAppDark by mutableStateOf(false)
    private var isEditorShown by mutableStateOf(false)
    private var isEditedThemeDark = false

    @BeforeTest
    fun registerActivity() {
        val application = RuntimeEnvironment.getApplication()
        shadowOf(application.packageManager).addActivityIfNotPresent(ComponentName(application, ComponentActivity::class.java))
    }

    private fun AndroidComposeUiTest<ComponentActivity>.showApp() = setContent {
        OpenSudokuTheme(darkTheme = isAppDark, settingsRepository = repository) {
            if (isEditorShown) {
                CustomThemeScreen(
                    isDark = isEditedThemeDark,
                    settingsRepository = repository,
                    onNavigateBack = {},
                    onSettingsChanged = {},
                    onExportTheme = {},
                    onImportThemeFile = {},
                    onImportThemeText = {}
                )
            }
        }
    }

    private fun AndroidComposeUiTest<ComponentActivity>.hasDarkIcons(): Boolean {
        waitForIdle()
        val window = activity!!.window
        val controller = WindowCompat.getInsetsController(window, window.decorView)
        controller.isAppearanceLightNavigationBars shouldBe controller.isAppearanceLightStatusBars
        return controller.isAppearanceLightStatusBars
    }

    private fun checkEditorOfOtherKind(isAppDark: Boolean) = runAndroidComposeUiTest<ComponentActivity> {
        this@SystemBarsInThemeEditorTest.isAppDark = isAppDark
        isEditedThemeDark = !isAppDark
        showApp()
        hasDarkIcons() shouldBe !isAppDark

        isEditorShown = true
        hasDarkIcons() shouldBe isAppDark

        isEditorShown = false
        hasDarkIcons() shouldBe !isAppDark
    }

    @Test
    fun `dark theme edited in a light app has light icons`() = checkEditorOfOtherKind(isAppDark = false)

    @Test
    fun `light theme edited in a dark app has dark icons`() = checkEditorOfOtherKind(isAppDark = true)

    @Test
    fun `icons keep following the edited theme when the app theme changes`() = runAndroidComposeUiTest<ComponentActivity> {
        isEditedThemeDark = true
        isEditorShown = true
        showApp()
        hasDarkIcons() shouldBe false
        isAppDark = true
        hasDarkIcons() shouldBe false
        isAppDark = false
        hasDarkIcons() shouldBe false
    }
}
