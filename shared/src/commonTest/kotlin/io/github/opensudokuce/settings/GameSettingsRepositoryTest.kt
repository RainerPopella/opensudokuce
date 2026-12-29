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

package io.github.opensudokuce.settings

import io.github.opensudokuce.gui.settings.PuzzleListItem
import com.russhwolf.settings.MapSettings
import io.kotest.matchers.shouldBe
import io.github.opensudokuce.gui.settings.DigitCountMode
import io.github.opensudokuce.gui.settings.DoubleMarksMode
import io.github.opensudokuce.gui.settings.FolderSortField
import io.github.opensudokuce.gui.settings.FolderSortOption
import io.github.opensudokuce.gui.settings.ImportStrategy
import io.github.opensudokuce.gui.settings.PuzzleSortField
import io.github.opensudokuce.gui.settings.PuzzleSortOption
import io.github.opensudokuce.gui.settings.PuzzleStatusFilter
import io.github.opensudokuce.gui.settings.SameValueHighlightMode
import io.github.opensudokuce.gui.settings.MistakeDelay
import io.github.opensudokuce.gui.settings.TouchHighlight
import io.github.opensudokuce.gui.settings.WrongValueHighlightMode
import kotlin.test.BeforeTest
import kotlin.test.Test

class GameSettingsRepositoryTest {

    private lateinit var mapSettings: MapSettings
    private lateinit var repository: GameSettingsRepository

    @BeforeTest
    fun setUp() {
        mapSettings = MapSettings()
        repository = GameSettingsRepository(mapSettings)
    }

    @Test
    fun testDefaultValues() {
        repository.screenBorderSize shouldBe 0
        repository.lastGameSelectedRow shouldBe -1
        repository.lastGameSelectedColumn shouldBe -1
        repository.lastGameKeyboardSelectedNumber shouldBe 0
        repository.lastGameKeyboardEditMode shouldBe 0
        repository.lastGamePuzzleId shouldBe 0L

        repository.isValidatePencilMarks shouldBe false
        repository.bellEnabled shouldBe false
        repository.highlightWrongValues shouldBe WrongValueHighlightMode.INDIRECT
        repository.touchHighlight shouldBe TouchHighlight.ROW_COLUMN
        repository.isTouchHighlightKept shouldBe false
        repository.mistakeDelay shouldBe MistakeDelay.OFF
        repository.isClashingDigitRejected shouldBe false
        repository.isRemoveMarksOnInput shouldBe true
        repository.isShowTime shouldBe true
        repository.isShowMistakeCounter shouldBe true
        repository.isHighlightCompletedValues shouldBe true
        repository.hasSeenLongTapTutorial shouldBe false
        repository.isHighlightSimilar shouldBe true
        repository.digitCountMode shouldBe DigitCountMode.OFF
        repository.doubleMarksMode shouldBe DoubleMarksMode.SINGLE
        repository.isBackgroundColorEnabled shouldBe false
        repository.isShowHints shouldBe true
        repository.isShowPuzzleListOnStartup shouldBe false
        repository.keepScreenOn shouldBe true

        repository.isShowWithMistakes shouldBe false
        repository.isShowWithHints shouldBe false

        repository.randomOnlyUnsolved shouldBe true
        repository.randomOnlyWithMistakes shouldBe false
        repository.randomOnlyWithHints shouldBe false

        repository.uiMode shouldBe "system"
        repository.theme shouldBe "opensudoku"
        repository.darkTheme shouldBe "amoled"
        repository.selectedFont shouldBe "123456789"
        repository.sameValueHighlightMode shouldBe SameValueHighlightMode.NUMBERS_AND_MARK_VALUES
        repository.importStrategy shouldBe ImportStrategy.NO_DUPLICATES
    }

    @Test
    fun `the touch highlight follows the older on and off setting until it is chosen`() {
        mapSettings.putBoolean(HIGHLIGHT_TOUCHED_CELL, false)
        repository.touchHighlight shouldBe TouchHighlight.OFF
        mapSettings.putBoolean(HIGHLIGHT_TOUCHED_CELL, true)
        repository.touchHighlight shouldBe TouchHighlight.ROW_COLUMN

        mapSettings.putBoolean(HIGHLIGHT_TOUCHED_CELL, false)
        for (highlight in TouchHighlight.entries) {
            repository.touchHighlight = highlight
            GameSettingsRepository(mapSettings).touchHighlight shouldBe highlight
        }
        repository.isTouchHighlightKept = true
        GameSettingsRepository(mapSettings).isTouchHighlightKept shouldBe true
    }

    @Test
    fun testMutationsAndPersistence() {
        repository.bellEnabled = true
        repository.bellEnabled shouldBe true



        repository.highlightWrongValues = WrongValueHighlightMode.DIRECT
        repository.highlightWrongValues shouldBe WrongValueHighlightMode.DIRECT

        repository.doubleMarksMode = DoubleMarksMode.WITH_POSITIONAL
        repository.doubleMarksMode shouldBe DoubleMarksMode.WITH_POSITIONAL

        repository.uiMode = "dark"
        repository.uiMode shouldBe "dark"

        repository.isShowWithMistakes = true
        repository.isShowWithMistakes shouldBe true

        repository.keepScreenOn = false
        repository.keepScreenOn shouldBe false

        repository.hasSeenLongTapTutorial = true
        repository.hasSeenLongTapTutorial shouldBe true
        GameSettingsRepository(mapSettings).hasSeenLongTapTutorial shouldBe true
    }

    @Test
    fun whatsNewIsShownOnceAfterAnUpdateAndNotAfterInstalling() {
        repository.recordVersion("1.0.0") shouldBe false
        repository.recordVersion("1.0.0") shouldBe false
        repository.recordVersion("1.0.1") shouldBe true
        repository.recordVersion("1.0.1") shouldBe false
    }

    @Test
    fun testDigitCountModePersistence() {
        DigitCountMode.entries.forEach {
            repository.digitCountMode = it
            repository.digitCountMode shouldBe it
        }
    }

    @Test
    fun puzzlesInProgressHaveTheirOwnOrder() {
        repository.inProgressSortOption shouldBe PuzzleSortOption.LAST_PLAYED_DESC
        repository.inProgressSortOption = PuzzleSortOption.TITLE_ASC
        repository.inProgressSortOption shouldBe PuzzleSortOption.TITLE_ASC
        repository.puzzleSortOption shouldBe PuzzleSortOption.CREATED_DESC
    }

    @Test
    fun everyPuzzleSortFieldHasBothDirections() {
        PuzzleSortField.entries.forEach { field ->
            listOf(true, false).forEach { isAscending ->
                val option = PuzzleSortOption.of(field, isAscending)
                option.field shouldBe field
                option.isAscending shouldBe isAscending
            }
        }
    }

    @Test
    fun everyFolderSortFieldHasBothDirections() {
        FolderSortField.entries.forEach { field ->
            listOf(true, false).forEach { isAscending ->
                val option = FolderSortOption.of(field, isAscending)
                option.field shouldBe field
                option.isAscending shouldBe isAscending
            }
        }
    }

    @Test
    fun tutorialStepsAreRememberedSeparately() {
        repository.hasSeenLongTapTutorial = true
        repository.isTutorialStepSeen("welcome") shouldBe false

        repository.markTutorialStepSeen(TUTORIAL_COLOR_BUTTON_STEP)

        GameSettingsRepository(mapSettings).isTutorialStepSeen(TUTORIAL_COLOR_BUTTON_STEP) shouldBe true
        repository.isTutorialStepSeen("welcome") shouldBe false
    }

    @Test
    fun testLastGamePuzzleIdChangeResetsInputSelection() {
        repository.lastGameSelectedRow = 4
        repository.lastGameSelectedColumn = 5
        repository.lastGameKeyboardSelectedNumber = 7
        repository.lastGameKeyboardEditMode = 1

        repository.lastGamePuzzleId = 42L

        repository.lastGamePuzzleId shouldBe 42L
        repository.lastGameSelectedRow shouldBe -1
        repository.lastGameSelectedColumn shouldBe -1
        repository.lastGameKeyboardSelectedNumber shouldBe 0
        repository.lastGameKeyboardEditMode shouldBe 0
    }

    @Test
    fun testSameValueHighlightModeWhenDisabled() {
        mapSettings.putBoolean(HIGHLIGHT_SIMILAR_CELLS, false)
        repository.sameValueHighlightMode shouldBe SameValueHighlightMode.NONE

        repository.isHighlightSimilar = false
        repository.sameValueHighlightMode shouldBe SameValueHighlightMode.NONE
        repository.isHighlightSimilar shouldBe false

        repository.isHighlightSimilar = true
        repository.sameValueHighlightMode shouldBe SameValueHighlightMode.NUMBERS_AND_MARK_VALUES
        repository.isHighlightSimilar shouldBe true
    }

    @Test
    fun testListSettingsAndHighlightModeMutations() {
        repository.folderSortOption shouldBe FolderSortOption.NAME_ASC
        repository.folderSortOption = FolderSortOption.PUZZLES_COUNT_DESC
        repository.folderSortOption shouldBe FolderSortOption.PUZZLES_COUNT_DESC

        repository.puzzleSortOption shouldBe PuzzleSortOption.CREATED_DESC
        repository.puzzleSortOption = PuzzleSortOption.RATING_DESC
        repository.puzzleSortOption shouldBe PuzzleSortOption.RATING_DESC

        repository.puzzleStatusFilter shouldBe PuzzleStatusFilter.ALL
        repository.puzzleStatusFilter = PuzzleStatusFilter.PLAYING
        repository.puzzleStatusFilter shouldBe PuzzleStatusFilter.PLAYING

        repository.sameValueHighlightMode = SameValueHighlightMode.NUMBERS_AND_MARK_CELLS
        repository.sameValueHighlightMode shouldBe SameValueHighlightMode.NUMBERS_AND_MARK_CELLS

        repository.sameValueHighlightMode = SameValueHighlightMode.NONE
        repository.sameValueHighlightMode shouldBe SameValueHighlightMode.NONE
    }

    @Test
    fun testBoardHighlightingToggleKeepsHighlightStyle() {
        repository.sameValueHighlightStyle = SameValueHighlightMode.NUMBERS
        repository.sameValueHighlightStyle shouldBe SameValueHighlightMode.NUMBERS
        repository.sameValueHighlightMode shouldBe SameValueHighlightMode.NUMBERS

        repository.isHighlightSimilar = false
        repository.sameValueHighlightMode shouldBe SameValueHighlightMode.NONE
        repository.sameValueHighlightStyle shouldBe SameValueHighlightMode.NUMBERS

        repository.isHighlightSimilar = true
        repository.sameValueHighlightMode shouldBe SameValueHighlightMode.NUMBERS
    }

    @Test
    fun testClear() {
        repository.bellEnabled = true
        repository.bellEnabled shouldBe true
        repository.clear()
        repository.bellEnabled shouldBe false
    }

    @Test
    fun testImportStrategy() {
        repository.importStrategy shouldBe ImportStrategy.NO_DUPLICATES
        repository.importStrategy = ImportStrategy.CLEAN
        repository.importStrategy shouldBe ImportStrategy.CLEAN
        repository.importStrategy = ImportStrategy.SYNCHRONIZE
        repository.importStrategy shouldBe ImportStrategy.SYNCHRONIZE
        repository.importStrategy = ImportStrategy.NO_DUPLICATES
        repository.importStrategy shouldBe ImportStrategy.NO_DUPLICATES
    }

    @Test
    fun testLastHintStatePersistence() {
        val puzzleId = 123L
        repository.getLastHintLevel(puzzleId) shouldBe null
        repository.getLastHintSignature(puzzleId) shouldBe null
        repository.getLastHintBoardSnapshot(puzzleId) shouldBe null

        repository.setLastHintState(
            puzzleId = puzzleId,
            level = io.github.opensudokuce.game.nextstep.HintLevels.LEVEL3,
            signature = "001 r2c3={5}",
            boardSnapshot = "snapshot_data_123"
        )

        repository.getLastHintLevel(puzzleId) shouldBe io.github.opensudokuce.game.nextstep.HintLevels.LEVEL3
        repository.getLastHintSignature(puzzleId) shouldBe "001 r2c3={5}"
        repository.getLastHintBoardSnapshot(puzzleId) shouldBe "snapshot_data_123"

        repository.clearLastHintState(puzzleId)

        repository.getLastHintLevel(puzzleId) shouldBe null
        repository.getLastHintSignature(puzzleId) shouldBe null
        repository.getLastHintBoardSnapshot(puzzleId) shouldBe null
    }

    @Test
    fun scanPuzzleIsOffUntilEnabled() {
        val settings = com.russhwolf.settings.MapSettings()
        GameSettingsRepository(settings).isScanPuzzleEnabled shouldBe false
        GameSettingsRepository(settings).isScanPuzzleEnabled = true
        GameSettingsRepository(settings).isScanPuzzleEnabled shouldBe true
    }

    @Test
    fun newInstallationSortsFoldersByOrderAdded() {
        val repository = GameSettingsRepository(com.russhwolf.settings.MapSettings())
        repository.folderSortOption shouldBe FolderSortOption.NAME_ASC
        repository.sortFoldersByOrderAddedUnlessChosen()
        repository.folderSortOption shouldBe FolderSortOption.ID_ASC

        repository.folderSortOption = FolderSortOption.NAME_DESC
        repository.sortFoldersByOrderAddedUnlessChosen()
        repository.folderSortOption shouldBe FolderSortOption.NAME_DESC
    }

    @Test
    fun puzzleListItemsHaveDefaultsAndAreStored() {
        val settings = com.russhwolf.settings.MapSettings()
        val repository = GameSettingsRepository(settings)

        val hiddenByDefault = setOf(PuzzleListItem.THUMBNAIL, PuzzleListItem.SUID, PuzzleListItem.MISTAKES_AND_HINTS)
        repository.visiblePuzzleListItems shouldBe PuzzleListItem.entries.toSet() - hiddenByDefault

        repository.isShowTime = false
        (PuzzleListItem.PLAYING_TIME in repository.visiblePuzzleListItems) shouldBe false

        repository.setPuzzleListItemVisible(PuzzleListItem.PLAYING_TIME, true)
        repository.setPuzzleListItemVisible(PuzzleListItem.THUMBNAIL, true)
        repository.setPuzzleListItemVisible(PuzzleListItem.LAST_PLAYED, false)
        GameSettingsRepository(settings).visiblePuzzleListItems shouldBe PuzzleListItem.entries.toSet() - PuzzleListItem.SUID -
                PuzzleListItem.LAST_PLAYED - PuzzleListItem.MISTAKES_AND_HINTS
    }
}
