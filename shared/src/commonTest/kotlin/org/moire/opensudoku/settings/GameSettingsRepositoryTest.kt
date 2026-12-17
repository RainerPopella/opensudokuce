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

package org.moire.opensudoku.settings

import org.moire.opensudoku.gui.settings.PuzzleListItem
import com.russhwolf.settings.MapSettings
import io.kotest.matchers.shouldBe
import org.moire.opensudoku.gui.settings.DigitCountMode
import org.moire.opensudoku.gui.settings.DoubleMarksMode
import org.moire.opensudoku.gui.settings.FolderSortField
import org.moire.opensudoku.gui.settings.FolderSortOption
import org.moire.opensudoku.gui.settings.ImportStrategy
import org.moire.opensudoku.gui.settings.PuzzleSortField
import org.moire.opensudoku.gui.settings.PuzzleSortOption
import org.moire.opensudoku.gui.settings.PuzzleStatusFilter
import org.moire.opensudoku.gui.settings.SameValueHighlightMode
import org.moire.opensudoku.gui.settings.WrongValueHighlightMode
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
        repository.schemaVersion shouldBe 20240205
        repository.screenBorderSize shouldBe 0
        repository.sortType shouldBe 0
        repository.isSortAscending shouldBe false
        repository.lastGameSelectedRow shouldBe -1
        repository.lastGameSelectedColumn shouldBe -1
        repository.selectedInputMethod shouldBe -1
        repository.lastGameKeyboardSelectedNumber shouldBe 0
        repository.lastGameKeyboardEditMode shouldBe 0
        repository.lastGamePuzzleId shouldBe 0L

        repository.fillInMarksEnabled shouldBe false
        repository.isValidatePencilMarks shouldBe false
        repository.bellEnabled shouldBe false
        repository.highlightWrongValues shouldBe WrongValueHighlightMode.INDIRECT
        repository.highlightTouchedCell shouldBe true
        repository.isRemoveMarksOnInput shouldBe true
        repository.isShowTime shouldBe true
        repository.isShowMistakeCounter shouldBe true
        repository.isHighlightCompletedValues shouldBe true
        repository.hasSeenLongTapTutorial shouldBe false
        repository.isMoveCellSelectionOnPress shouldBe false
        repository.isBidirectionalSelection shouldBe true
        repository.isHighlightSimilar shouldBe true
        repository.digitCountMode shouldBe DigitCountMode.OFF
        repository.doubleMarksMode shouldBe DoubleMarksMode.SINGLE
        repository.isBackgroundColorEnabled shouldBe false
        repository.isShowHints shouldBe true
        repository.isShowPuzzleListOnStartup shouldBe false
        repository.keepScreenOn shouldBe true

        repository.isShowNotStarted shouldBe true
        repository.isShowPlaying shouldBe true
        repository.isShowCompleted shouldBe true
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
    fun testMutationsAndPersistence() {
        repository.bellEnabled = true
        repository.bellEnabled shouldBe true

        repository.isSortAscending = true
        repository.isSortAscending shouldBe true

        repository.sortType = 2
        repository.sortType shouldBe 2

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
    fun numberTotalsSwitchedOnEarlierMeansPlacedDigits() {
        mapSettings.putBoolean(SHOW_NUMBER_TOTALS, true)
        repository.digitCountMode shouldBe DigitCountMode.PLACED

        DigitCountMode.entries.forEach {
            repository.digitCountMode = it
            repository.digitCountMode shouldBe it
        }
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
    fun coloringTutorialStepDoesNotStartTheIntroForEarlierInstalls() {
        repository.hasSeenLongTapTutorial = true
        repository.isTutorialStepSeen("welcome") shouldBe true
        repository.isTutorialStepSeen(TUTORIAL_COLOR_BUTTON_STEP) shouldBe false

        repository.markTutorialStepSeen(TUTORIAL_COLOR_BUTTON_STEP)

        repository.isTutorialStepSeen(TUTORIAL_COLOR_BUTTON_STEP) shouldBe true
        repository.isTutorialStepSeen("welcome") shouldBe true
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
    fun testLegacyMarksModeOffMeansValuesOnly() {
        mapSettings.putString(HIGHLIGHT_SIMILAR_MARKS_MODE, "off")
        repository.sameValueHighlightMode shouldBe SameValueHighlightMode.NUMBERS
    }

    @Test
    fun testMigrateLegacySettings() {
        val uiModeSettings = MapSettings()
        uiModeSettings.putString("ui_mode", "dark")
        val repoUiMode = GameSettingsRepository(uiModeSettings)
        repoUiMode.uiMode shouldBe "dark"
        repoUiMode.uiMode = "light"
        uiModeSettings.getString("ui_mode", "") shouldBe "light"

        val legacySettings = MapSettings()
        legacySettings.putString("theme", "amoled")
        val repo = GameSettingsRepository(legacySettings)
        repo.darkTheme shouldBe "amoled"
        repo.uiMode shouldBe "dark"

        val paperSettings = MapSettings()
        paperSettings.putString("theme", "paper")
        val repoPaper = GameSettingsRepository(paperSettings)
        repoPaper.theme shouldBe "paper"
        repoPaper.uiMode shouldBe "light"

        val customLightSettings = MapSettings()
        customLightSettings.putString("theme", "custom_light")
        val repoCustomLight = GameSettingsRepository(customLightSettings)
        repoCustomLight.theme shouldBe "custom_light"
        repoCustomLight.uiMode shouldBe "light"

        val customDarkSettings = MapSettings()
        customDarkSettings.putString("theme", "custom_dark")
        val repoCustomDark = GameSettingsRepository(customDarkSettings)
        repoCustomDark.darkTheme shouldBe "custom_dark"
        repoCustomDark.uiMode shouldBe "dark"
    }

    @Test
    fun testMigrateLegacySortSettings() {
        val legacySettings = MapSettings()
        legacySettings.putInt(SORT_TYPE, 1)
        legacySettings.putBoolean(SORT_ORDER, true)

        val repo = GameSettingsRepository(legacySettings)

        repo.folderSortOption shouldBe FolderSortOption.DATE_CREATED_ASC
        repo.puzzleSortOption shouldBe PuzzleSortOption.TIME_ASC
        legacySettings.hasKey(SORT_TYPE) shouldBe false
        legacySettings.hasKey(SORT_ORDER) shouldBe false
    }

    @Test
    fun testMigrateLegacySortSettingsPreservesSortAndDirection() {
        val legacySettings = MapSettings()
        legacySettings.putInt(SORT_TYPE, 2)
        legacySettings.putBoolean(SORT_ORDER, true)

        val repo = GameSettingsRepository(legacySettings)

        repo.folderSortOption shouldBe FolderSortOption.ID_ASC
        repo.puzzleSortOption shouldBe PuzzleSortOption.LAST_PLAYED_ASC
    }

    @Test
    fun testLegacySortMigrationPreservesExistingV5Options() {
        val settings = MapSettings()
        settings.putInt(SORT_TYPE, 1)
        settings.putBoolean(SORT_ORDER, true)
        settings.putString(FOLDER_SORT_OPTION, FolderSortOption.NAME_DESC.name)

        val repo = GameSettingsRepository(settings)

        repo.folderSortOption shouldBe FolderSortOption.NAME_DESC
        repo.puzzleSortOption shouldBe PuzzleSortOption.TIME_ASC
        settings.hasKey(SORT_TYPE) shouldBe false
        settings.hasKey(SORT_ORDER) shouldBe false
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
            level = org.moire.opensudoku.game.nextstep.HintLevels.LEVEL3,
            signature = "001 r2c3={5}",
            boardSnapshot = "snapshot_data_123"
        )

        repository.getLastHintLevel(puzzleId) shouldBe org.moire.opensudoku.game.nextstep.HintLevels.LEVEL3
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
