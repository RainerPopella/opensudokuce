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

package io.github.opensudokuce.ui.common

import android.content.ComponentName
import androidx.activity.ComponentActivity
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.v2.runAndroidComposeUiTest
import io.kotest.assertions.withClue
import io.kotest.matchers.shouldBe
import opensudoku.shared.generated.resources.Res
import opensudoku.shared.generated.resources.hint
import org.jetbrains.compose.resources.stringResource
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import java.util.Locale
import kotlin.test.BeforeTest
import kotlin.test.Test

/**
 * Indonesian and Hebrew have an old and a new language code, and it depends on the Android version which one is reported.
 * Here it depends on the JVM: the new one, or the old one on Java 17 to 21 with `-Djava.locale.useOldISOCodes=true` (Java 27 ignores it).
 */
@OptIn(ExperimentalTestApi::class)
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class LanguageCodesTest {
    @BeforeTest
    fun registerActivity() {
        val application = RuntimeEnvironment.getApplication()
        shadowOf(application.packageManager).addActivityIfNotPresent(ComponentName(application, ComponentActivity::class.java))
    }

    private fun hintIn(languageTag: String): String {
        RuntimeEnvironment.setQualifiers("+b+$languageTag")
        var text = ""
        runAndroidComposeUiTest<ComponentActivity> {
            setContent { text = stringResource(Res.string.hint) }
            waitForIdle()
        }
        return text
    }

    @Test
    fun `Indonesian is loaded`() {
        withClue("reported as ${Locale.forLanguageTag("id").language}") { hintIn("id") shouldBe "Petunjuk" }
    }

    @Test
    fun `Hebrew is loaded`() {
        withClue("reported as ${Locale.forLanguageTag("he").language}") { hintIn("he") shouldBe "רמז" }
    }
}
