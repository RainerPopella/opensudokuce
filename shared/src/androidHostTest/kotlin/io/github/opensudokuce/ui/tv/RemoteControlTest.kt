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

package io.github.opensudokuce.ui.tv

import android.content.ComponentName
import android.view.View
import android.view.ViewGroup
import android.view.ViewTreeObserver
import androidx.activity.ComponentActivity
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.platform.ClipboardManager
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.semantics.SemanticsNode
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.AndroidComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.isFocused
import androidx.compose.ui.test.isRoot
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onLast
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performKeyInput
import androidx.compose.ui.test.pressKey
import androidx.compose.ui.test.v2.runAndroidComposeUiTest
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.unit.toSize
import app.cash.sqldelight.db.SqlDriver
import com.russhwolf.settings.MapSettings
import io.github.opensudokuce.db.createTestDriver
import io.github.opensudokuce.game.SudokuBoard
import io.github.opensudokuce.game.SudokuGame
import io.github.opensudokuce.gui.settings.InputMethodMode
import io.github.opensudokuce.repository.SqlDelightSudokuRepository
import io.github.opensudokuce.settings.GameSettingsRepository
import io.github.opensudokuce.theme.SharedTheme
import io.github.opensudokuce.theme.ThemeSharing
import io.github.opensudokuce.ui.OpenSudokuApp
import io.github.opensudokuce.ui.navigation.Screen
import io.github.opensudokuce.ui.control.SudokuEditMode
import io.github.opensudokuce.ui.dialog.HintStrategiesDialog
import io.github.opensudokuce.ui.dialog.PuzzleTitleField
import io.github.opensudokuce.ui.dialog.ThemePickerDialog
import io.github.opensudokuce.ui.edit.PuzzleEditScreen
import io.github.opensudokuce.ui.game.OpenSudokuPlayScreen
import io.github.opensudokuce.ui.game.SudokuGameState
import io.github.opensudokuce.ui.settings.AboutScreen
import io.github.opensudokuce.ui.settings.LicenseDocument
import io.github.opensudokuce.ui.settings.LicenseTextScreen
import io.github.opensudokuce.ui.settings.LicensesScreen
import io.github.opensudokuce.ui.theme.OpenSudokuTheme
import io.kotest.assertions.withClue
import io.kotest.matchers.shouldBe
import io.kotest.matchers.shouldNotBe
import io.kotest.matchers.string.shouldContain
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import org.robolectric.annotation.Implementation
import org.robolectric.annotation.Implements
import org.robolectric.shadows.ShadowView

/** A TV is never in touch mode, in which buttons do not take the focus. Robolectric always is. */
@Implements(View::class)
open class ViewWithoutTouch : ShadowView() {
    @Implementation
    fun isInTouchMode(): Boolean = false
}

@Implements(ViewGroup::class)
class ViewGroupWithoutTouch : ViewWithoutTouch()

@Implements(ViewTreeObserver::class)
class WindowWithoutTouch {
    @Implementation
    @Suppress("unused", "UNUSED_PARAMETER")
    fun dispatchOnTouchModeChanged(inTouchMode: Boolean) = Unit
}

/** The app used only with the arrows, the centre key and Back, on the screen size of a TV. */
@OptIn(ExperimentalTestApi::class)
@RunWith(RobolectricTestRunner::class)
// Replaced views must not reach other test classes, and a different list of instrumented packages gives this class an environment of its own.
@Config(
    sdk = [36],
    qualifiers = "w960dp-h540dp-land-television-xhdpi-notouch",
    shadows = [ViewWithoutTouch::class, ViewGroupWithoutTouch::class, WindowWithoutTouch::class],
    instrumentedPackages = ["io.github.opensudokuce.tvtest"]
)
class RemoteControlTest {
    private val driver: SqlDriver = createTestDriver()
    private val repository = SqlDelightSudokuRepository(driver)
    private val settings = GameSettingsRepository(MapSettings()).apply {
        isShowTutorial = false
        hasSeenLongTapTutorial = true
    }
    private val clues = "530070000600195000098000060800060003400803001700020006060000280000419005000080079"

    @BeforeTest
    fun setUp() {
        val application = RuntimeEnvironment.getApplication()
        shadowOf(application.packageManager).addActivityIfNotPresent(ComponentName(application, ComponentActivity::class.java))
    }

    @AfterTest
    fun tearDown() = driver.close()

    private fun AndroidComposeUiTest<ComponentActivity>.press(key: Key) {
        onAllNodes(isRoot()).onLast().performKeyInput { pressKey(key) }
        waitForIdle()
    }

    private fun AndroidComposeUiTest<ComponentActivity>.press(keys: List<Key>) = keys.forEach { press(it) }

    private fun AndroidComposeUiTest<ComponentActivity>.back() {
        runOnUiThread { activity!!.onBackPressedDispatcher.onBackPressed() }
        waitForIdle()
    }

    private fun AndroidComposeUiTest<ComponentActivity>.waitForText(text: String) =
        waitUntil(timeoutMillis = 10_000) { onAllNodesWithText(text, substring = true).fetchSemanticsNodes().isNotEmpty() }

    /** The texts and descriptions of the focused element in the front window; null when nothing has the focus. */
    private fun AndroidComposeUiTest<ComponentActivity>.focusedText(): String? {
        val node = onAllNodes(isFocused()).fetchSemanticsNodes().lastOrNull() ?: return null
        return (node.config.getOrNull(SemanticsProperties.Text).orEmpty().map { it.text } +
            node.config.getOrNull(SemanticsProperties.ContentDescription).orEmpty()).joinToString(" ")
    }

    private fun play(
        inputMethod: InputMethodMode = InputMethodMode.CONTROL_PANEL,
        test: AndroidComposeUiTest<ComponentActivity>.(SudokuGameState, () -> Int) -> Unit
    ) = runAndroidComposeUiTest<ComponentActivity> {
        val gameState = SudokuGameState(SudokuGame(SudokuBoard.fromString(clues, false)))
        gameState.inputMethod = inputMethod
        var exits = 0
        setContent {
            CompositionLocalProvider(LocalIsTv provides true) {
                OpenSudokuTheme { OpenSudokuPlayScreen(gameState = gameState, onNavigateBack = { exits++ }) }
            }
        }
        waitForIdle()
        test(gameState) { exits }
    }

    @Test
    fun `a value is entered with the remote control and the focus returns to the board`() = play { gameState, _ ->
        gameState.selectCell(0, 1)
        press(Key.DirectionRight)
        listOf(gameState.selectedRow, gameState.selectedCol) shouldBe listOf(0, 2)
        press(Key.DirectionCenter)
        focusedText() shouldBe "1"
        press(listOf(Key.DirectionRight, Key.DirectionDown, Key.DirectionLeft))
        focusedText() shouldBe "4"
        press(Key.DirectionCenter)
        gameState.game.board.getCell(0, 2).value shouldBe 4
        press(Key.DirectionRight)
        gameState.selectedCol shouldBe 3
        press(Key.DirectionCenter)
        withClue("the keypad remembers the last button") { focusedText() shouldBe "4" }
    }

    @Test
    fun `a theme is imported with the remote control`() = runAndroidComposeUiTest<ComponentActivity> {
        val theme = SharedTheme("Sea", isDark = false, baseTheme = "latte", isEvenBoxShaded = false, colors = mapOf("Line" to -1))
        val clipboard = object : ClipboardManager {
            override fun getText() = AnnotatedString(ThemeSharing.write(theme))
            override fun setText(annotatedString: AnnotatedString) = Unit
        }
        setContent {
            CompositionLocalProvider(LocalIsTv provides true, LocalClipboardManager provides clipboard) {
                OpenSudokuApp(settingsRepository = settings, initialScreen = Screen.CustomTheme(isDark = false))
            }
        }
        waitForIdle()

        fun focusOn(text: String, key: Key) {
            repeat(12) { if (focusedText()?.contains(text) != true) press(key) }
            focusedText().orEmpty() shouldContain text
        }
        fun choose(menuItem: String) {
            repeat(12) { if (focusedText()?.contains("More options") != true) press(if (focusedText() == "Back") Key.DirectionRight else Key.DirectionUp) }
            focusedText() shouldBe "More options"
            press(Key.DirectionCenter)
            focusOn(menuItem, Key.DirectionDown)
            press(Key.DirectionCenter)
        }

        choose("Paste theme")
        onNodeWithText("Sea").assertExists()
        focusOn("Cancel", Key.DirectionDown)
        focusOn("Import", Key.DirectionRight)
        press(Key.DirectionCenter)
        settings.getSharedTheme(isDark = false, name = "Sea") shouldBe theme
    }

    @Test
    fun `the arrows lead from the edge of the board to the keypad and back`() = play { gameState, _ ->
        gameState.selectCell(4, 8)
        press(Key.DirectionRight)
        gameState.selectedCol shouldBe 8
        focusedText().isNullOrEmpty() shouldBe false
        repeat(4) { press(Key.DirectionRight) }
        val lastButton = focusedText()
        press(Key.DirectionRight)
        withClue("the focus stays at the outer edge") { focusedText() shouldBe lastButton }
        repeat(6) { press(Key.DirectionLeft) }
        withClue("the board has the focus again") { gameState.selectedCol shouldNotBe 8 }
    }

    @Test
    fun `the top bar is reached from the first row`() = play { gameState, _ ->
        gameState.selectCell(0, 0)
        press(Key.DirectionUp)
        focusedText() shouldNotBe null
        press(listOf(Key.DirectionDown, Key.DirectionDown))
        gameState.selectedRow shouldBe 1
    }

    @Test
    fun `Back leads from the keypad to the board and then out of the game`() = play { gameState, exits ->
        gameState.selectCell(0, 2)
        press(Key.DirectionCenter)
        back()
        exits() shouldBe 0
        press(Key.DirectionDown)
        gameState.selectedRow shouldBe 1
        back()
        exits() shouldBe 1
    }

    @Test
    fun `several pencil marks are entered without leaving the keypad`() = play { gameState, _ ->
        gameState.editMode = SudokuEditMode.CORNER_NOTE
        gameState.selectCell(0, 2)
        press(listOf(Key.DirectionCenter, Key.DirectionCenter, Key.DirectionRight, Key.DirectionCenter))
        val marks = gameState.game.board.getCell(0, 2).primaryMarks
        listOf(marks.hasNumber(1), marks.hasNumber(2), marks.hasNumber(3)) shouldBe listOf(true, true, false)
    }

    @Test
    fun `insert on tap puts the chosen digit into the selected cell`() = play(InputMethodMode.INSERT_ON_TAP) { gameState, _ ->
        gameState.onKeypadDigitClicked(4)
        gameState.selectCell(0, 2)
        press(Key.DirectionCenter)
        gameState.game.board.getCell(0, 2).value shouldBe 4
    }

    @Test
    fun `the pop-up dial opens and enters a value`() = play(InputMethodMode.POPUP_DIAL) { gameState, _ ->
        gameState.selectCell(0, 2)
        press(Key.DirectionCenter)
        gameState.showPopupDial shouldBe true
        focusedText() shouldBe "5"
        press(listOf(Key.DirectionLeft, Key.DirectionCenter))
        gameState.game.board.getCell(0, 2).value shouldBe 4
        gameState.showPopupDial shouldBe false
    }

    @Test
    fun `a paused game is resumed with the centre key`() = play { gameState, _ ->
        gameState.selectCell(0, 0)
        gameState.isPaused = true
        waitForIdle()
        focusedText() shouldBe "Resume"
        press(Key.DirectionCenter)
        gameState.isPaused shouldBe false
        press(Key.DirectionDown)
        gameState.selectedRow shouldBe 1
    }

    @Test
    fun `without a TV the arrows and number keys work as before and the centre key does nothing`() =
        runAndroidComposeUiTest<ComponentActivity> {
            val gameState = SudokuGameState(SudokuGame(SudokuBoard.fromString(clues, false))).apply { selectCell(4, 1) }
            var exits = 0
            setContent { OpenSudokuTheme { OpenSudokuPlayScreen(gameState = gameState, onNavigateBack = { exits++ }) } }
            waitForIdle()
            press(listOf(Key.DirectionRight, Key.DirectionDown, Key.DirectionCenter, Key.DirectionUp))
            listOf(gameState.selectedRow, gameState.selectedCol) shouldBe listOf(4, 2)
            press(Key.Four)
            gameState.game.board.getCell(4, 2).value shouldBe 4
            back()
            exits shouldBe 1
        }

    @Test
    fun `number keys work on the board and on the keypad`() = play { gameState, _ ->
        gameState.selectCell(0, 2)
        press(Key.Four)
        gameState.game.board.getCell(0, 2).value shouldBe 4
        press(listOf(Key.DirectionCenter, Key.Backspace))
        gameState.game.board.getCell(0, 2).value shouldBe 0
    }

    @Test
    fun `the editor is used with the remote control`() = runAndroidComposeUiTest<ComponentActivity> {
        setContent {
            CompositionLocalProvider(LocalIsTv provides true) {
                OpenSudokuTheme {
                    PuzzleEditScreen(puzzleId = null, availableFolders = emptyList(), onSavePuzzle = { _, _ -> }, onNavigateBack = {})
                }
            }
        }
        waitForIdle()
        press(listOf(Key.DirectionCenter, Key.DirectionRight, Key.DirectionCenter))
        focusedText() shouldBe "1"
        press(listOf(Key.DirectionCenter, Key.DirectionRight, Key.DirectionCenter))
        focusedText() shouldBe "1"
    }

    private fun AndroidComposeUiTest<ComponentActivity>.showApp() {
        setContent {
            CompositionLocalProvider(LocalIsTv provides true) { OpenSudokuApp(repository = repository, settingsRepository = settings) }
        }
        waitForIdle()
    }

    private fun addPuzzles(folderName: String, vararg titles: String) {
        val folderId = repository.insertFolder(folderName).id
        for (title in titles) {
            repository.insertPuzzle(SudokuGame(SudokuBoard.fromString(clues, false)).apply {
                this.folderId = folderId
                this.title = title
            })
        }
    }

    /** Presses [key] until the focused element contains [text]. */
    private fun AndroidComposeUiTest<ComponentActivity>.moveTo(text: String, key: Key, maxPresses: Int = 40) {
        repeat(maxPresses) {
            if (focusedText()?.contains(text) == true) return
            press(key)
        }
        withClue("'$text' was not reached") { focusedText() shouldBe text }
    }

    @Test
    fun `a puzzle is found and opened and going back returns to it`() = runAndroidComposeUiTest<ComponentActivity> {
        addPuzzles("My folder", "First", "Second", "Third")
        showApp()
        focusedText() shouldNotBe null
        moveTo("Browse", Key.DirectionDown)
        press(Key.DirectionCenter)
        waitForText("My folder")
        moveTo("My folder", Key.DirectionDown)
        press(Key.DirectionCenter)
        waitForText("Second")
        moveTo("Second", Key.DirectionDown)
        press(Key.DirectionCenter)
        waitForText("Mistakes:")
        back()
        waitForText("Third")
        waitForIdle()
        focusedText()!!.contains("Second") shouldBe true
        back()
        waitForText("My folder")
        waitForIdle()
        focusedText()!!.contains("My folder") shouldBe true
    }

    @Test
    fun `the menu of a list row is reached with the right arrow`() = runAndroidComposeUiTest<ComponentActivity> {
        addPuzzles("My folder", "First", "Second")
        showApp()
        moveTo("Browse", Key.DirectionDown)
        press(Key.DirectionCenter)
        waitForText("My folder")
        moveTo("My folder", Key.DirectionDown)
        press(Key.DirectionRight)
        focusedText() shouldBe "More options"
        press(Key.DirectionLeft)
        focusedText()!!.contains("My folder") shouldBe true
        mainClock.advanceTimeBy(10_000)
        press(listOf(Key.DirectionRight, Key.DirectionCenter))
        focusedText() shouldBe "Rename folder"
    }

    private fun AndroidComposeUiTest<ComponentActivity>.focusable() = onAllNodes(
        SemanticsMatcher("can take the focus") { it.config.contains(SemanticsProperties.Focused) && !it.config.contains(SemanticsProperties.Disabled) }
    ).fetchSemanticsNodes().filter { it.size.width > 0 && it.size.height > 0 }

    private fun SemanticsNode.isFocused() = config[SemanticsProperties.Focused]

    /** Presses [key] until the focus stops moving, each time from the end of the row on the [side]. Returns the elements jumped over. */
    private fun AndroidComposeUiTest<ComponentActivity>.skippedElements(key: Key, side: Key): List<String> {
        val skipped = mutableListOf<String>()
        repeat(150) {
            repeat(3) { press(side) }
            val previousId = focusable().first { it.isFocused() }.id
            press(key)
            val nodes = focusable()
            val current = nodes.firstOrNull { it.isFocused() } ?: return skipped + "the focus was lost"
            if (current.id == previousId) return skipped
            val previous = nodes.firstOrNull { it.id == previousId } ?: return@repeat
            val (upper, lower) = listOf(previous, current).map { Rect(it.positionInRoot, it.size.toSize()) }.sortedBy { it.top }
            nodes.filterTo(mutableListOf()) { node ->
                val bounds = Rect(node.positionInRoot, node.size.toSize())
                bounds.top >= upper.bottom - 1 && bounds.bottom <= lower.top + 1 && bounds.left < upper.right && bounds.right > upper.left
            }.mapTo(skipped) { node -> node.config.getOrNull(SemanticsProperties.Text)?.joinToString { it.text }.orEmpty().ifEmpty { "element ${node.id}" } }
        }
        return skipped
    }

    @Test
    fun `the filters of the random puzzle are reached and opened`() = runAndroidComposeUiTest<ComponentActivity> {
        showApp()
        moveTo("Play random puzzle", Key.DirectionDown, 8)
        press(Key.DirectionRight)
        focusedText() shouldBe "Change Filters"
        press(Key.DirectionCenter)
        waitForText("Select puzzle selection criteria")
    }

    @Test
    fun `no setting is skipped on the way down and back up`() = runAndroidComposeUiTest<ComponentActivity> {
        showApp()
        moveTo("Settings", Key.DirectionUp, 8)
        press(Key.DirectionCenter)
        waitForText("Theme")
        waitForIdle()
        for (side in listOf(Key.DirectionLeft, Key.DirectionRight)) {
            withClue("down, $side") { skippedElements(Key.DirectionDown, side) shouldBe emptyList() }
            withClue("the end of the list") { onAllNodesWithText("Theme").fetchSemanticsNodes().isEmpty() shouldBe true }
            withClue("up, $side") { skippedElements(Key.DirectionUp, side) shouldBe emptyList() }
        }
    }

    @Test
    fun `text in a dialog is scrolled to its end before the focus moves to the buttons`() = runAndroidComposeUiTest<ComponentActivity> {
        setContent {
            CompositionLocalProvider(LocalIsTv provides true) { OpenSudokuTheme { HintStrategiesDialog(onDismiss = {}) } }
        }
        waitForIdle()
        press(Key.DirectionDown)
        withClue("the first press scrolls") { (focusedText() in listOf("OK", "Copy")) shouldBe false }
        repeat(20) { press(Key.DirectionDown) }
        (focusedText() in listOf("OK", "Copy")) shouldBe true
    }

    @Test
    fun `a slider is changed with the side arrows and left with the vertical ones`() = runAndroidComposeUiTest<ComponentActivity> {
        var value by mutableFloatStateOf(0.5f)
        setContent {
            CompositionLocalProvider(LocalIsTv provides true) {
                OpenSudokuTheme {
                    Column {
                        TextButton(onClick = {}, modifier = Modifier.fillMaxWidth()) { Text("Above") }
                        Slider(value, { value = it }, Modifier.remoteVerticalExit())
                        TextButton(onClick = {}, modifier = Modifier.fillMaxWidth()) { Text("Below") }
                    }
                }
            }
        }
        waitForIdle()
        focusedText() shouldBe "Above"
        press(listOf(Key.DirectionDown, Key.DirectionRight))
        (value > 0.5f) shouldBe true
        val changed = value
        press(Key.DirectionDown)
        focusedText() shouldBe "Below"
        press(listOf(Key.DirectionUp, Key.DirectionUp))
        focusedText() shouldBe "Above"
        value shouldBe changed
    }

    @Test
    fun `a web address is shown instead of opened`() = runAndroidComposeUiTest<ComponentActivity> {
        setContent {
            CompositionLocalProvider(LocalIsTv provides true) { OpenSudokuTheme { AboutScreen(onNavigateBack = {}, onLicensesClicked = {}) } }
        }
        waitForIdle()
        moveTo("https", Key.DirectionDown)
        press(Key.DirectionCenter)
        onNodeWithText("Open this address", substring = true).assertExists()
        press(Key.DirectionCenter)
        onNodeWithText("Open this address", substring = true).assertDoesNotExist()
    }

    @Test
    fun `the licences are opened and read with the arrows`() = runAndroidComposeUiTest<ComponentActivity> {
        setContent {
            var document by remember { mutableStateOf<LicenseDocument?>(null) }
            CompositionLocalProvider(LocalIsTv provides true) {
                OpenSudokuTheme {
                    when (val opened = document) {
                        null -> LicensesScreen(onNavigateBack = {}, onDocumentClicked = { document = it })
                        else -> LicenseTextScreen(opened, onNavigateBack = {})
                    }
                }
            }
        }
        waitForIdle()
        moveTo("Apache", Key.DirectionDown)
        press(Key.DirectionCenter)
        waitUntil(timeoutMillis = 10_000) { onAllNodesWithText("Version 2.0", substring = true).fetchSemanticsNodes().isNotEmpty() }
        press(List(12) { Key.DirectionDown })
        onAllNodesWithText("Version 2.0, January 2004", substring = true).fetchSemanticsNodes().size shouldBe 0
    }

    @Test
    fun `the tutorial keeps the focus until it is closed`() = runAndroidComposeUiTest<ComponentActivity> {
        val gameState = SudokuGameState(SudokuGame(SudokuBoard.fromString(clues, false))).apply { selectCell(0, 0) }
        setContent {
            CompositionLocalProvider(LocalIsTv provides true) {
                OpenSudokuTheme { OpenSudokuPlayScreen(gameState = gameState, hasSeenLongTapTutorial = false) }
            }
        }
        waitForIdle()
        press(listOf(Key.DirectionUp, Key.DirectionLeft, Key.DirectionDown))
        focusedText() shouldBe "Got it"
        repeat(5) { if (focusedText() == "Got it") press(Key.DirectionCenter) }
        press(Key.DirectionDown)
        gameState.selectedRow shouldBe 1
    }

    @Test
    fun `the tutorial can be skipped with the remote control`() = runAndroidComposeUiTest<ComponentActivity> {
        val gameState = SudokuGameState(SudokuGame(SudokuBoard.fromString(clues, false))).apply { selectCell(0, 0) }
        var isSkipped = false
        setContent {
            CompositionLocalProvider(LocalIsTv provides true) {
                OpenSudokuTheme {
                    OpenSudokuPlayScreen(
                        gameState = gameState,
                        hasSeenLongTapTutorial = false,
                        showTutorial = true,
                        isTutorialStepSeen = { false },
                        onTutorialSkipped = { isSkipped = true }
                    )
                }
            }
        }
        waitForIdle()
        focusedText() shouldBe "Got it"
        press(Key.DirectionLeft)
        focusedText() shouldBe "Skip tutorial"
        press(Key.DirectionRight)
        focusedText() shouldBe "Got it"
        press(listOf(Key.DirectionLeft, Key.DirectionCenter))
        isSkipped shouldBe true
        onNodeWithText("Got it").assertDoesNotExist()
        press(Key.DirectionDown)
        withClue("the board has the focus again") { gameState.selectedRow shouldBe 1 }
    }

    @Test
    fun `the arrow leads from Hint to the first row of the keypad`() = play { gameState, _ ->
        gameState.selectCell(0, 2)
        press(listOf(Key.DirectionCenter, Key.DirectionDown, Key.DirectionDown))
        focusedText() shouldBe "7"
        repeat(3) { press(Key.DirectionUp) }
        focusedText().orEmpty().contains("Hint") shouldBe true
        press(Key.DirectionDown)
        (focusedText() in listOf("1", "2", "3")) shouldBe true
    }

    @Test
    fun `the vertical arrows leave a text field`() = runAndroidComposeUiTest<ComponentActivity> {
        setContent {
            CompositionLocalProvider(LocalIsTv provides true) {
                OpenSudokuTheme {
                    Column {
                        TextButton(onClick = {}, modifier = Modifier.fillMaxWidth()) { Text("Above") }
                        PuzzleTitleField("Name", onTitleChanged = {})
                        TextButton(onClick = {}, modifier = Modifier.fillMaxWidth()) { Text("Below") }
                    }
                }
            }
        }
        waitForIdle()
        press(listOf(Key.DirectionDown, Key.DirectionDown))
        focusedText() shouldBe "Below"
        press(listOf(Key.DirectionUp, Key.DirectionUp))
        focusedText() shouldBe "Above"
    }

    @Test
    fun `the theme dialog opens on the chosen theme and its Cancel button is visible`() = runAndroidComposeUiTest<ComponentActivity> {
        setContent {
            CompositionLocalProvider(LocalIsTv provides true) {
                OpenSudokuTheme { ThemePickerDialog(false, "high_contrast_light", onThemeSelected = {}, onDismiss = {}, settingsRepository = settings) }
            }
        }
        waitForIdle()
        focusedText().orEmpty().startsWith("High Contrast") shouldBe true
        onNodeWithText("Cancel").assertIsDisplayed()
    }

    @Test
    fun `Back on the keypad leaves a paused game`() = play { gameState, exits ->
        gameState.selectCell(0, 2)
        press(Key.DirectionCenter)
        gameState.isPaused = true
        waitForIdle()
        press(listOf(Key.DirectionRight, Key.DirectionRight, Key.DirectionRight))
        back()
        exits() shouldBe 1
    }

    @Test
    fun `a puzzle is added to the favorites with the remote control and found there`() = runAndroidComposeUiTest<ComponentActivity> {
        addPuzzles("My folder", "First")
        showApp()
        moveTo("Browse", Key.DirectionDown)
        press(Key.DirectionCenter)
        waitForText("My folder")
        moveTo("My folder", Key.DirectionDown)
        press(Key.DirectionCenter)
        waitForText("First")
        moveTo("First", Key.DirectionDown)
        press(listOf(Key.DirectionRight, Key.DirectionCenter))
        moveTo("Add to Favorites", Key.DirectionDown)
        press(Key.DirectionCenter)
        waitForIdle()
        repository.getPuzzle(1L)!!.isFavorite shouldBe true
        back()
        waitForText("Favorites")
        moveTo("Favorites", Key.DirectionUp)
        press(Key.DirectionCenter)
        waitForText("First")
        moveTo("First", Key.DirectionDown)
    }
}
