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

package io.github.opensudokuce.ui.puzzle

import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.layout.onSizeChanged
import io.github.opensudokuce.settings.LocalGameSettingsRepository
import io.github.opensudokuce.ui.board.SymbolCenter
import io.github.opensudokuce.ui.board.rememberSymbolCenter
import io.github.opensudokuce.ui.common.IconLabel
import io.github.opensudokuce.ui.common.MenuItemLabel
import io.github.opensudokuce.ui.common.horizontalScrollFade
import io.github.opensudokuce.ui.common.draggableScrollIndicator
import io.github.opensudokuce.ui.common.LocalWindowSizing
import io.github.opensudokuce.ui.common.READABLE_WIDTH
import io.github.opensudokuce.ui.common.listContentPadding
import io.github.opensudokuce.ui.common.puzzleNumber
import io.github.opensudokuce.ui.common.puzzleTitle
import io.github.opensudokuce.ui.dialog.EditPuzzleTitleDialog
import opensudoku.shared.generated.resources.add_puzzle
import opensudoku.shared.generated.resources.more_options
import opensudoku.shared.generated.resources.rating_updates_when_opened
import opensudoku.shared.generated.resources.sort
import opensudoku.shared.generated.resources.title_updated
import opensudoku.shared.generated.resources.share_as_json
import kotlin.math.roundToInt
import androidx.compose.ui.layout.onPlaced
import androidx.compose.ui.layout.boundsInParent
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.geometry.Rect
import androidx.compose.runtime.withFrameNanos
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import io.github.opensudokuce.ui.common.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.CircularProgressIndicator
import io.github.opensudokuce.ui.common.DropdownMenu
import io.github.opensudokuce.ui.common.EmojiSizedIcon
import io.github.opensudokuce.ui.common.DropdownMenuItem
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay
import io.github.opensudokuce.game.FolderInfo
import io.github.opensudokuce.game.FolderRatingDetails
import io.github.opensudokuce.game.SudokuGame
import io.github.opensudokuce.game.VirtualFolder
import io.github.opensudokuce.game.formatDateTime
import io.github.opensudokuce.game.io.ParsedPuzzle
import io.github.opensudokuce.game.io.SudokuImportExport
import io.github.opensudokuce.game.io.UnreadableImportFileException
import io.github.opensudokuce.ui.dialog.FolderRatingDialog
import io.github.opensudokuce.ui.dialog.FolderRatingProgress
import io.github.opensudokuce.ui.dialog.PuzzleDetailsDialog
import io.github.opensudokuce.ui.dialog.LevelFilterDialog
import io.github.opensudokuce.ui.dialog.StrategyFilterDialog
import opensudoku.shared.generated.resources.clear
import opensudoku.shared.generated.resources.filter_by_difficulty
import opensudoku.shared.generated.resources.filter_by_strategy
import opensudoku.shared.generated.resources.filter_difficulty_chip
import opensudoku.shared.generated.resources.filter_strategy_chip
import opensudoku.shared.generated.resources.folder_rating_details_title
import io.github.opensudokuce.game.nextstep.StrategyIds
import io.github.opensudokuce.game.nextstep.StrategyLevelIds
import io.github.opensudokuce.gui.settings.PuzzleListItem
import io.github.opensudokuce.gui.settings.PuzzleSortField
import io.github.opensudokuce.gui.settings.PuzzleSortOption
import io.github.opensudokuce.gui.settings.PuzzleStatusFilter
import io.github.opensudokuce.ui.common.FavoriteMenuItem
import io.github.opensudokuce.ui.common.OpenSudokuTopBar
import io.github.opensudokuce.ui.common.SortDirectionMenuItems
import io.github.opensudokuce.ui.common.SortMenuItem
import io.github.opensudokuce.ui.common.emptyText
import io.github.opensudokuce.ui.common.favoriteChangedMessage
import io.github.opensudokuce.ui.control.SudokuIcons
import io.github.opensudokuce.ui.dialog.CopyToClipboardDialog
import io.github.opensudokuce.ui.dialog.EditUserNoteDialog
import io.github.opensudokuce.ui.dialog.PuzzleRatingDialog
import io.github.opensudokuce.ui.dialog.RestartPuzzleDialog
import io.github.opensudokuce.ui.theme.LocalSudokuColors
import io.github.opensudokuce.ui.common.LocalizedUiMessage
import io.github.opensudokuce.game.nextstep.StringResolver
import io.github.opensudokuce.ui.common.rememberLocalizedSolverStringResolver
import io.github.opensudokuce.ui.common.localizedUiMessageText
import io.github.opensudokuce.ui.theme.getContrastingContentColor
import io.github.opensudokuce.ui.tv.rememberRemoteRow
import io.github.opensudokuce.ui.tv.remoteInitialFocus
import io.github.opensudokuce.ui.tv.remoteRow
import io.github.opensudokuce.ui.tv.remoteRowButton
import opensudoku.shared.generated.resources.Res
import org.jetbrains.compose.resources.StringResource
import opensudoku.shared.generated.resources.settings
import opensudoku.shared.generated.resources.favorites
import org.jetbrains.compose.resources.stringResource
import opensudoku.shared.generated.resources.cancel
import opensudoku.shared.generated.resources.copy_to_clipboard
import opensudoku.shared.generated.resources.delete
import opensudoku.shared.generated.resources.delete_puzzle_2
import opensudoku.shared.generated.resources.difficulty_rating_details
import opensudoku.shared.generated.resources.edit_note_2
import opensudoku.shared.generated.resources.edit_puzzle_2
import opensudoku.shared.generated.resources.export_folder_puzzles
import opensudoku.shared.generated.resources.export_to_file
import opensudoku.shared.generated.resources.i_puzzle_details
import opensudoku.shared.generated.resources.import_puzzles
import opensudoku.shared.generated.resources.loading_puzzles
import opensudoku.shared.generated.resources.ok
import opensudoku.shared.generated.resources.paste_puzzle
import opensudoku.shared.generated.resources.some_pasted_puzzles_already_exist
import opensudoku.shared.generated.resources.only_new_puzzles
import opensudoku.shared.generated.resources.add_copies
import opensudoku.shared.generated.resources.add_copy
import opensudoku.shared.generated.resources.filter_author_hint
import opensudoku.shared.generated.resources.search_and_filter
import opensudoku.shared.generated.resources.search_title_hint
import opensudoku.shared.generated.resources.sort_title
import opensudoku.shared.generated.resources.do_you_want_to_add_copies
import opensudoku.shared.generated.resources.do_you_want_to_add_a_copy
import opensudoku.shared.generated.resources.puzzle_already_exists
import opensudoku.shared.generated.resources.restart
import opensudoku.shared.generated.resources.reset_all
import opensudoku.shared.generated.resources.reset_all_puzzles_2
import opensudoku.shared.generated.resources.reset_folder_progress
import opensudoku.shared.generated.resources.scan_puzzle_2
import opensudoku.shared.generated.resources.with_hints_2
import opensudoku.shared.generated.resources.with_mistakes_2
import opensudoku.shared.generated.resources.all_items_count
import opensudoku.shared.generated.resources.all_puzzles_in_folder_reset
import opensudoku.shared.generated.resources.copied_to_clipboard
import opensudoku.shared.generated.resources.customize_list
import opensudoku.shared.generated.resources.last_played_at
import opensudoku.shared.generated.resources.delete_puzzle_from_folder_confirmation
import opensudoku.shared.generated.resources.delete_puzzle_number_title
import opensudoku.shared.generated.resources.mistakes_and_hints_count
import opensudoku.shared.generated.resources.no_puzzles_in_folder
import opensudoku.shared.generated.resources.no_puzzles_match_filter
import opensudoku.shared.generated.resources.clear_filters
import opensudoku.shared.generated.resources.sort_creation_date
import opensudoku.shared.generated.resources.sort_puzzle_number
import opensudoku.shared.generated.resources.sort_play_time
import opensudoku.shared.generated.resources.sort_last_played
import opensudoku.shared.generated.resources.difficulty_rating
import opensudoku.shared.generated.resources.status
import opensudoku.shared.generated.resources.not_started_items_count
import opensudoku.shared.generated.resources.note_updated
import opensudoku.shared.generated.resources.pasted_one_puzzle_from_clipboard
import opensudoku.shared.generated.resources.pasted_puzzles_from_clipboard
import opensudoku.shared.generated.resources.playing_items_count
import opensudoku.shared.generated.resources.puzzle_not_started
import opensudoku.shared.generated.resources.puzzle_playing
import opensudoku.shared.generated.resources.puzzle_playing_solver
import opensudoku.shared.generated.resources.puzzle_solved
import opensudoku.shared.generated.resources.puzzle_solved_solver
import opensudoku.shared.generated.resources.puzzle_solved_with_time
import opensudoku.shared.generated.resources.rating_level_value
import opensudoku.shared.generated.resources.reset_all_puzzles_in_folder_confirmation
import opensudoku.shared.generated.resources.solved_items_count
import opensudoku.shared.generated.resources.clipboard_empty_puzzle_hint
import opensudoku.shared.generated.resources.clipboard_unrecognized_puzzle_hint
import opensudoku.shared.generated.resources.puzzles_damaged
import opensudoku.shared.generated.resources.puzzles_in_newer_format

@Composable
fun PuzzleListScreen(
    folderName: String,
    /** All rows of the list; those not loaded yet are null. */
    puzzles: List<SudokuGame?>,
    /** Set when the list is not a stored folder. Its puzzles can then be changed only one by one, and none can be added. */
    virtualFolder: VirtualFolder? = null,
    /** The names of the stored folders by ID, for the puzzles of a virtual folder. */
    folderNames: Map<Long, String> = emptyMap(),
    folderInfo: FolderInfo? = null,
    isLoading: Boolean = false,
    /** Called with the rows in and near the view, some of which may not be loaded. */
    onRowsNeeded: (IntRange) -> Unit = {},
    listState: LazyListState = rememberLazyListState(),
    initialSortOption: PuzzleSortOption = PuzzleSortOption.CREATED_DESC,
    onSortOptionChanged: (PuzzleSortOption) -> Unit = {},
    initialStatusFilter: PuzzleStatusFilter = PuzzleStatusFilter.ALL,
    onStatusFilterChanged: (PuzzleStatusFilter) -> Unit = {},
    initialFilterWithMistakes: Boolean = false,
    onFilterWithMistakesChanged: (Boolean) -> Unit = {},
    initialFilterWithHints: Boolean = false,
    onFilterWithHintsChanged: (Boolean) -> Unit = {},
    strategyFilter: StrategyIds? = null,
    onStrategyFilterChanged: (StrategyIds?) -> Unit = {},
    levelFilter: StrategyLevelIds? = null,
    onLevelFilterChanged: (StrategyLevelIds?) -> Unit = {},
    onGetFolderRatingDetails: (suspend () -> FolderRatingDetails)? = null,
    /** Set while the puzzles of the folder are being rated. */
    folderRatingProgress: FolderRatingProgress? = null,
    onRateFolder: (count: Int) -> Unit = {},
    onCancelRating: () -> Unit = {},
    initialTitleQuery: String = "",
    onTitleQueryChanged: (String) -> Unit = {},
    initialAuthorFilter: String = "",
    onAuthorFilterChanged: (String) -> Unit = {},
    visibleItems: Set<PuzzleListItem> = PuzzleListItem.entries.toSet(),
    onItemVisibilityChanged: (PuzzleListItem, Boolean) -> Unit = { _, _ -> },
    onPuzzleClicked: (Long) -> Unit,
    /** The puzzle opened last from this list. On a TV it has the focus after going back. */
    openedPuzzleId: Long? = null,
    onCreatePuzzle: () -> Unit = {},
    onEditPuzzle: (Long) -> Unit = {},
    onResetPuzzle: (puzzleId: Long, isTimeKept: Boolean) -> Unit = { _, _ -> },
    onDeletePuzzle: (Long) -> Unit = {},
    onExportFolder: () -> Unit = {},
    onExportPuzzle: (SudokuGame) -> Unit = {},
    onImportPuzzles: () -> Unit = {},
    onCopyPuzzle: (SudokuGame) -> Unit = {},
    onUpdatePuzzleRating: ((puzzleId: Long, level: Int, value: Int, strategies: Map<StrategyIds, Int>) -> Unit)? = null,
    onUpdatePuzzleSuid: ((puzzleId: Long, suid: String) -> Unit)? = null,
    onFavoriteChanged: (puzzleId: Long, isFavorite: Boolean) -> Unit = { _, _ -> },
    onUpdateTitle: ((puzzleId: Long, title: String?) -> Unit)? = null,
    onUpdateUserNote: ((puzzleId: Long, note: String) -> Unit)? = null,
    onResetFolder: (() -> Unit)? = null,
    onImportParsedPuzzles: ((puzzles: List<ParsedPuzzle>, asCopies: Boolean) -> Unit)? = null,
    findFolderWithPuzzle: (puzzle: ParsedPuzzle) -> String? = { null },
    onSharePuzzleJson: (SudokuGame) -> Unit = {},
    onScanPuzzle: (() -> Unit)? = null,
    onNavigateBack: () -> Unit,
    onSettingsClicked: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = LocalSudokuColors.current
    val stringResolver = rememberLocalizedSolverStringResolver()
    val clipboardManager = LocalClipboardManager.current
    val emptyClipboardMessage = stringResource(Res.string.clipboard_empty_puzzle_hint)
    val unrecognizedClipboardMessage = stringResource(Res.string.clipboard_unrecognized_puzzle_hint)
    val newerFormatMessage = stringResource(Res.string.puzzles_in_newer_format)
    val damagedPuzzlesMessage = stringResource(Res.string.puzzles_damaged)

    var statusFilter by remember(initialStatusFilter) { mutableStateOf(initialStatusFilter) }
    var filterWithMistakes by remember(initialFilterWithMistakes) { mutableStateOf(initialFilterWithMistakes) }
    var filterWithHints by remember(initialFilterWithHints) { mutableStateOf(initialFilterWithHints) }
    var titleQuery by remember(initialTitleQuery) { mutableStateOf(initialTitleQuery) }
    var authorFilter by remember(initialAuthorFilter) { mutableStateOf(initialAuthorFilter) }
    var showSearchBar by remember { mutableStateOf(initialTitleQuery.isNotEmpty() || initialAuthorFilter.isNotEmpty()) }

    var sortOption by remember(initialSortOption) { mutableStateOf(initialSortOption) }
    // All puzzles of this list have the same status, so there is no choice of it.
    val isInProgressList = virtualFolder == VirtualFolder.IN_PROGRESS

    var showSortMenu by remember { mutableStateOf(false) }
    var showTopOptionsMenu by remember { mutableStateOf(false) }

    // Dialog & Feedback states
    var detailsPuzzle by remember { mutableStateOf<SudokuGame?>(null) }
    var resettingPuzzle by remember { mutableStateOf<SudokuGame?>(null) }
    var deletingPuzzle by remember { mutableStateOf<SudokuGame?>(null) }
    var ratingPuzzle by remember { mutableStateOf<SudokuGame?>(null) }
    var editingTitlePuzzle by remember { mutableStateOf<SudokuGame?>(null) }
    var editingNotePuzzle by remember { mutableStateOf<SudokuGame?>(null) }
    var copyingPuzzle by remember { mutableStateOf<SudokuGame?>(null) }
    var showCustomizeListDialog by remember { mutableStateOf(false) }
    var showResetFolderDialog by remember { mutableStateOf(false) }
    var showStrategyFilterDialog by remember { mutableStateOf(false) }
    var showLevelFilterDialog by remember { mutableStateOf(false) }
    var showFolderRatingDialog by remember { mutableStateOf(false) }
    var folderRatingDetails by remember { mutableStateOf<FolderRatingDetails?>(null) }
    var pasteAlertDialogMessage by remember { mutableStateOf<String?>(null) }
    var pendingPaste by remember { mutableStateOf<PendingPaste?>(null) }
    var bannerMessage by remember { mutableStateOf<LocalizedUiMessage?>(null) }

    // Read again after the puzzles have been rated. The old numbers stay meanwhile.
    val isRatingFolder = folderRatingProgress != null
    val areRatingsShown = showFolderRatingDialog || showStrategyFilterDialog || showLevelFilterDialog
    LaunchedEffect(areRatingsShown, isRatingFolder) {
        if (!areRatingsShown) folderRatingDetails = null else if (!isRatingFolder) folderRatingDetails = onGetFolderRatingDetails?.invoke()
    }

    fun folderNameOf(game: SudokuGame): String = if (virtualFolder == null) folderName else folderNames[game.folderId].orEmpty()

    fun pastePuzzles(puzzles: List<ParsedPuzzle>, asCopies: Boolean) {
        onImportParsedPuzzles?.invoke(puzzles, asCopies)
        bannerMessage = if (puzzles.size == 1) {
            LocalizedUiMessage(Res.string.pasted_one_puzzle_from_clipboard, prefix = "✓ ")
        } else {
            LocalizedUiMessage(Res.string.pasted_puzzles_from_clipboard, listOf(puzzles.size), prefix = "✓ ")
        }
    }

    LaunchedEffect(bannerMessage) {
        if (bannerMessage != null) {
            delay(2000L)
            bannerMessage = null
        }
    }

    // Counts for filter chips
    val totalCount = folderInfo?.puzzleCount ?: puzzles.size
    val solvedCount = folderInfo?.solvedCount ?: remember(puzzles) { puzzles.count { it?.state == SudokuGame.GAME_STATE_COMPLETED } }
    val playingCount = folderInfo?.playingCount ?: remember(puzzles) { puzzles.count { it?.state == SudokuGame.GAME_STATE_PLAYING } }
    val notStartedCount = if (folderInfo != null) (totalCount - solvedCount - playingCount) else remember(puzzles) { puzzles.count { it?.state == SudokuGame.GAME_STATE_NOT_STARTED } }

    val filterScrollState = rememberScrollState()

    // The last active filter in the row is scrolled into view when the folder opens, and when a level or strategy was chosen in a dialog.
    // This waits for the folder's counts, because they change the widths of the buttons.
    var activeFilterBounds by remember { mutableStateOf<Rect?>(null) }
    val activeFilterModifier = Modifier.onPlaced { activeFilterBounds = it.boundsInParent() }
    val rowPadding = with(LocalDensity.current) { 16.dp.toPx() }
    val areCountsLoaded = folderInfo != null
    val isRatingFiltered = levelFilter != null || strategyFilter != null
    LaunchedEffect(areCountsLoaded, levelFilter, strategyFilter) {
        val isFiltered = statusFilter != PuzzleStatusFilter.ALL || filterWithMistakes || filterWithHints || isRatingFiltered
        if (!areCountsLoaded || !isFiltered) return@LaunchedEffect
        withFrameNanos { } // lets buttons that are already shown get their new widths
        // A button grows in an animation when it becomes active, so its bounds are followed. They do not change when the user scrolls the row.
        snapshotFlow { activeFilterBounds.takeIf { filterScrollState.viewportSize > 0 } to filterScrollState.maxValue }.collect { (bounds, _) ->
            if (bounds == null) return@collect
            // The bounds do not include the row's start padding; the same space is left after the button.
            val scrollToShowEnd = bounds.right + 2 * rowPadding - filterScrollState.viewportSize
            if (scrollToShowEnd > filterScrollState.value) filterScrollState.scrollTo(scrollToShowEnd.roundToInt())
        }
    }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = colors.background,
        topBar = {
            OpenSudokuTopBar(
                title = folderName,
                onNavigateBack = onNavigateBack,
                actions = {
                    // Search & Author Filter Toggle
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .clickable { showSearchBar = !showSearchBar }
                            .padding(horizontal = 8.dp, vertical = 6.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        val isSearchActive = showSearchBar || titleQuery.isNotEmpty() || authorFilter.isNotEmpty()
                        EmojiSizedIcon(
                            SudokuIcons.Search,
                            stringResource(Res.string.search_and_filter),
                            if (isSearchActive) colors.activeModeBackground else colors.keypadButtonContent,
                            18.sp
                        )
                    }

                    Box {
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .clickable { showSortMenu = true }
                                .padding(horizontal = 8.dp, vertical = 6.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            EmojiSizedIcon(SudokuIcons.Sort, stringResource(Res.string.sort), colors.keypadButtonContent, 18.sp)
                        }

                        // The menu stays open, so the field and the direction can be set in one go.
                        fun changeSort(option: PuzzleSortOption) {
                            sortOption = option
                            onSortOptionChanged(option)
                        }
                        DropdownMenu(
                            expanded = showSortMenu,
                            onDismissRequest = { showSortMenu = false }
                        ) {
                            PuzzleSortField.entries.forEach { field ->
                                SortMenuItem(
                                    text = stringResource(field.label),
                                    isSelected = sortOption.field == field,
                                    isEnabled = field.isUsefulFor(if (isInProgressList) PuzzleStatusFilter.PLAYING else statusFilter),
                                    onClick = { changeSort(PuzzleSortOption.of(field, sortOption.isAscending)) }
                                )
                            }
                            SortDirectionMenuItems(sortOption.isAscending) { changeSort(PuzzleSortOption.of(sortOption.field, it)) }
                        }
                    }

                    if (virtualFolder == null) {
                        // New Puzzle Button
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .clickable { onCreatePuzzle() }
                                .padding(horizontal = 8.dp, vertical = 6.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            EmojiSizedIcon(SudokuIcons.Add, stringResource(Res.string.add_puzzle), colors.activeModeBackground, 20.sp)
                        }
                    }

                    // Settings Button
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .clickable { onSettingsClicked() }
                            .padding(horizontal = 8.dp, vertical = 6.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        EmojiSizedIcon(SudokuIcons.Settings, stringResource(Res.string.settings), colors.keypadButtonContent, 18.sp)
                    }

                    // Overflow Menu (Import / Export)
                    Box {
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .clickable { showTopOptionsMenu = true }
                                .padding(horizontal = 8.dp, vertical = 6.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            EmojiSizedIcon(SudokuIcons.More, stringResource(Res.string.more_options), colors.keypadButtonContent, 20.sp)
                        }

                        DropdownMenu(
                            expanded = showTopOptionsMenu,
                            onDismissRequest = { showTopOptionsMenu = false }
                        ) {
                            DropdownMenuItem(
                                text = { MenuItemLabel(SudokuIcons.Eye, stringResource(Res.string.customize_list)) },
                                onClick = {
                                    showTopOptionsMenu = false
                                    showCustomizeListDialog = true
                                }
                            )
                            if (virtualFolder == null) {
                                DropdownMenuItem(
                                    text = { MenuItemLabel(SudokuIcons.Paste, stringResource(Res.string.paste_puzzle)) },
                                    onClick = {
                                        showTopOptionsMenu = false
                                        val clipText = clipboardManager.getText()?.text.orEmpty().trim()
                                        if (clipText.isEmpty()) {
                                            pasteAlertDialogMessage = emptyClipboardMessage
                                        } else {
                                            var parseError: UnreadableImportFileException? = null
                                            val parsed = try {
                                                SudokuImportExport.parse(clipText)
                                            } catch (e: UnreadableImportFileException) {
                                                parseError = e
                                                emptyList()
                                            }
                                            if (parseError != null) {
                                                pasteAlertDialogMessage = if (parseError.isNewer) newerFormatMessage else damagedPuzzlesMessage
                                            } else if (parsed.isEmpty()) {
                                                pasteAlertDialogMessage = unrecognizedClipboardMessage
                                            } else {
                                                val existing = parsed.mapNotNull { findFolderWithPuzzle(it)?.let { folder -> it to folder } }
                                                if (existing.isEmpty()) {
                                                    pastePuzzles(parsed, false)
                                                } else {
                                                    pendingPaste = PendingPaste(parsed, existing.map { it.first }.toSet(), existing.first().second)
                                                }
                                            }
                                        }
                                    }
                                )
                            }
                            if (virtualFolder == null && onScanPuzzle != null) {
                                DropdownMenuItem(
                                    text = { MenuItemLabel(SudokuIcons.Camera, stringResource(Res.string.scan_puzzle_2)) },
                                    onClick = {
                                        showTopOptionsMenu = false
                                        onScanPuzzle()
                                    }
                                )
                            }
                            if (virtualFolder == null) {
                                DropdownMenuItem(
                                    text = { MenuItemLabel(SudokuIcons.Import, stringResource(Res.string.import_puzzles)) },
                                    onClick = {
                                        showTopOptionsMenu = false
                                        onImportPuzzles()
                                    }
                                )
                            }
                            DropdownMenuItem(
                                text = { MenuItemLabel(SudokuIcons.Export, stringResource(Res.string.export_folder_puzzles)) },
                                onClick = {
                                    showTopOptionsMenu = false
                                    onExportFolder()
                                }
                            )
                            if (onGetFolderRatingDetails != null) {
                                DropdownMenuItem(
                                    text = { MenuItemLabel(SudokuIcons.Difficulty, stringResource(Res.string.folder_rating_details_title)) },
                                    onClick = {
                                        showTopOptionsMenu = false
                                        showFolderRatingDialog = true
                                    }
                                )
                            }
                            if (virtualFolder == null) {
                                HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))
                                DropdownMenuItem(
                                    text = { MenuItemLabel(SudokuIcons.Restart, stringResource(Res.string.reset_all_puzzles_2), color = Color(0xFFD32F2F)) },
                                    onClick = {
                                        showTopOptionsMenu = false
                                        showResetFolderDialog = true
                                    }
                                )
                            }
                        }
                    }
                }
            )
        }
    ) { paddingValues ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
        ) {
            // Temporary feedback banner chip
            bannerMessage?.let { msg ->
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 4.dp, bottom = 2.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(16.dp))
                            .background(colors.activeModeBackground.copy(alpha = 0.15f))
                            .padding(horizontal = 14.dp, vertical = 5.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = localizedUiMessageText(msg),
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = colors.activeModeBackground
                        )
                    }
                }
            }

            val displayTotalCount = folderInfo?.puzzleCount ?: puzzles.size

            // Stays in place while a changed filter reloads the list
            if (!isLoading || folderInfo != null) {
                // Horizontal Filter Chips Row
                Row(
                    modifier = (if (LocalWindowSizing.current.isLarge) Modifier.align(Alignment.CenterHorizontally).widthIn(max = READABLE_WIDTH + 32.dp) else Modifier)
                        .fillMaxWidth()
                        .horizontalScrollFade(filterScrollState, colors.background)
                        .horizontalScroll(filterScrollState)
                        .padding(horizontal = 16.dp, vertical = 6.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (!isInProgressList) {
                        StatusChip(
                            label = stringResource(Res.string.all_items_count, displayTotalCount),
                            selected = statusFilter == PuzzleStatusFilter.ALL,
                            onClick = {
                                statusFilter = PuzzleStatusFilter.ALL
                                onStatusFilterChanged(PuzzleStatusFilter.ALL)
                            }
                        )
                        StatusChip(
                            label = stringResource(Res.string.not_started_items_count, notStartedCount),
                            selected = statusFilter == PuzzleStatusFilter.NOT_STARTED,
                            modifier = if (statusFilter == PuzzleStatusFilter.NOT_STARTED && !isRatingFiltered) activeFilterModifier else Modifier,
                            onClick = {
                                statusFilter = PuzzleStatusFilter.NOT_STARTED
                                onStatusFilterChanged(PuzzleStatusFilter.NOT_STARTED)
                            }
                        )
                        StatusChip(
                            label = stringResource(Res.string.playing_items_count, playingCount),
                            selected = statusFilter == PuzzleStatusFilter.PLAYING,
                            modifier = if (statusFilter == PuzzleStatusFilter.PLAYING && !filterWithMistakes && !filterWithHints && !isRatingFiltered) activeFilterModifier else Modifier,
                            onClick = {
                                statusFilter = PuzzleStatusFilter.PLAYING
                                onStatusFilterChanged(PuzzleStatusFilter.PLAYING)
                            }
                        )
                        StatusChip(
                            label = stringResource(Res.string.solved_items_count, solvedCount),
                            selected = statusFilter == PuzzleStatusFilter.SOLVED,
                            modifier = if (statusFilter == PuzzleStatusFilter.SOLVED && !filterWithMistakes && !filterWithHints && !isRatingFiltered) activeFilterModifier else Modifier,
                            onClick = {
                                statusFilter = PuzzleStatusFilter.SOLVED
                                onStatusFilterChanged(PuzzleStatusFilter.SOLVED)
                            }
                        )
                    }

                    // Independent on/off filters, combined with the status chosen above. Puzzles that were not started have no mistakes or hints.
                    val canHaveProgress = statusFilter != PuzzleStatusFilter.NOT_STARTED
                    CheckboxChip(
                        label = stringResource(Res.string.with_mistakes_2),
                        selected = filterWithMistakes,
                        enabled = canHaveProgress,
                        modifier = if (canHaveProgress && filterWithMistakes && !filterWithHints && !isRatingFiltered) activeFilterModifier else Modifier,
                        onClick = {
                            val next = !filterWithMistakes
                            filterWithMistakes = next
                            onFilterWithMistakesChanged(next)
                        }
                    )
                    CheckboxChip(
                        label = stringResource(Res.string.with_hints_2),
                        selected = filterWithHints,
                        enabled = canHaveProgress,
                        modifier = if (canHaveProgress && filterWithHints && !isRatingFiltered) activeFilterModifier else Modifier,
                        onClick = {
                            val next = !filterWithHints
                            filterWithHints = next
                            onFilterWithHintsChanged(next)
                        }
                    )

                    RatingChip(
                        label = levelFilter?.let { stringResource(Res.string.filter_difficulty_chip, it.getStrategyLevelName(stringResolver)) }
                            ?: stringResource(Res.string.filter_by_difficulty),
                        selected = levelFilter != null,
                        modifier = if (levelFilter != null && strategyFilter == null) activeFilterModifier else Modifier,
                        onClick = { showLevelFilterDialog = true },
                        onClear = { onLevelFilterChanged(null) }
                    )
                    RatingChip(
                        label = strategyFilter?.let { stringResource(Res.string.filter_strategy_chip, it.getStrategyName(stringResolver)) }
                            ?: stringResource(Res.string.filter_by_strategy),
                        selected = strategyFilter != null,
                        modifier = if (strategyFilter != null) activeFilterModifier else Modifier,
                        onClick = { showStrategyFilterDialog = true },
                        onClear = { onStrategyFilterChanged(null) }
                    )
                }

                if (showSearchBar) {
                    Row(
                        modifier = (if (LocalWindowSizing.current.isLarge) Modifier.align(Alignment.CenterHorizontally).widthIn(max = READABLE_WIDTH + 32.dp) else Modifier)
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 4.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        OutlinedTextField(
                            value = titleQuery,
                            onValueChange = {
                                titleQuery = it
                                onTitleQueryChanged(it)
                            },
                            placeholder = { Text(stringResource(Res.string.search_title_hint), maxLines = 1) },
                            singleLine = true,
                            trailingIcon = if (titleQuery.isNotEmpty()) {
                                {
                                    IconButton(onClick = {
                                        titleQuery = ""
                                        onTitleQueryChanged("")
                                    }) {
                                        EmojiSizedIcon(SudokuIcons.Close, stringResource(Res.string.clear), colors.keypadButtonContent, 14.sp)
                                    }
                                }
                            } else null,
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = authorFilter,
                            onValueChange = {
                                authorFilter = it
                                onAuthorFilterChanged(it)
                            },
                            placeholder = { Text(stringResource(Res.string.filter_author_hint), maxLines = 1) },
                            singleLine = true,
                            trailingIcon = if (authorFilter.isNotEmpty()) {
                                {
                                    IconButton(onClick = {
                                        authorFilter = ""
                                        onAuthorFilterChanged("")
                                    }) {
                                        EmojiSizedIcon(SudokuIcons.Close, stringResource(Res.string.clear), colors.keypadButtonContent, 14.sp)
                                    }
                                }
                            } else null,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }

            if (isLoading) {
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        CircularProgressIndicator(
                            color = colors.activeModeBackground
                        )
                        Text(
                            text = stringResource(Res.string.loading_puzzles),
                            fontSize = 14.sp,
                            color = colors.keypadButtonContent.copy(alpha = 0.7f)
                        )
                    }
                }
            } else if (puzzles.isEmpty()) {
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center
                ) {
                    val isFiltered = statusFilter != PuzzleStatusFilter.ALL || filterWithMistakes || filterWithHints || isRatingFiltered || titleQuery.isNotEmpty() || authorFilter.isNotEmpty()
                    val isHiddenByFilter = isFiltered && folderInfo?.puzzleCount != 0
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = stringResource(
                                if (isHiddenByFilter) Res.string.no_puzzles_match_filter else virtualFolder?.emptyText ?: Res.string.no_puzzles_in_folder
                            ),
                            color = colors.keypadButtonContent.copy(alpha = 0.6f),
                            fontSize = 15.sp,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.padding(horizontal = 24.dp)
                        )
                        if (isHiddenByFilter) {
                            TextButton(
                                onClick = {
                                    statusFilter = PuzzleStatusFilter.ALL
                                    filterWithMistakes = false
                                    filterWithHints = false
                                    titleQuery = ""
                                    authorFilter = ""
                                    onStatusFilterChanged(PuzzleStatusFilter.ALL)
                                    onFilterWithMistakesChanged(false)
                                    onFilterWithHintsChanged(false)
                                    onStrategyFilterChanged(null)
                                    onLevelFilterChanged(null)
                                    onTitleQueryChanged("")
                                    onAuthorFilterChanged("")
                                }
                            ) {
                                Text(stringResource(Res.string.clear_filters), color = colors.activeModeBackground)
                            }
                        }
                    }
                }
            } else {
                // Rows a little outside the view are loaded too, so that ordinary scrolling does not reach empty ones.
                val currentOnRowsNeeded by rememberUpdatedState(onRowsNeeded)
                LaunchedEffect(listState, puzzles) {
                    snapshotFlow {
                        listState.layoutInfo.visibleItemsInfo.let { if (it.isEmpty()) null else it.first().index - 15..it.last().index + 15 }
                    }.collect { rows -> if (rows != null) currentOnRowsNeeded(rows) }
                }

                val thumbnailSymbolCenter = if (PuzzleListItem.THUMBNAIL in visibleItems) {
                    rememberSymbolCenter(rememberTextMeasurer(), LocalGameSettingsRepository.current?.selectedFont.orEmpty())
                } else {
                    null
                }
                // Rows not loaded yet are as high as the last loaded one, so the list hardly moves when they are filled.
                val loadedRowHeight = remember(listState) { intArrayOf(0) }
                LazyColumn(
                    state = listState,
                    modifier = Modifier
                        .fillMaxSize()
                        .draggableScrollIndicator(listState, colors.uiTextSecondary, colors.activeModeBackground)
                        .remoteInitialFocus(),
                    contentPadding = listContentPadding(),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    items(
                        count = puzzles.size,
                        key = { index -> puzzles[index]?.id ?: "row $index" },
                        contentType = { index -> puzzles[index] != null }
                    ) { index ->
                        val game = puzzles[index]
                        if (game == null) {
                            val height = with(LocalDensity.current) { loadedRowHeight[0].toDp() }.coerceAtLeast(56.dp)
                            Box(Modifier.fillMaxWidth().height(height).clip(RoundedCornerShape(10.dp)).background(colors.keypadButtonBackground))
                            return@items
                        }
                        PuzzleRow(
                            game = game,
                            stringResolver = stringResolver,
                            visibleItems = visibleItems,
                            thumbnailSymbolCenter = thumbnailSymbolCenter,
                            folderName = if (virtualFolder == null) null else folderNames[game.folderId],
                            onSuidCalculated = { suid -> onUpdatePuzzleSuid?.invoke(game.id, suid) },
                            modifier = Modifier
                                .onSizeChanged { loadedRowHeight[0] = it.height }
                                .then(if (game.id == openedPuzzleId) Modifier.remoteInitialFocus() else Modifier),
                            onClick = { onPuzzleClicked(game.id) },
                            onShowDetails = { detailsPuzzle = game },
                            onEdit = { onEditPuzzle(game.id) },
                            onFavoriteChanged = { isFavorite ->
                                onFavoriteChanged(game.id, isFavorite)
                                bannerMessage = favoriteChangedMessage(isFavorite)
                            },
                            onEditNote = { editingNotePuzzle = game },
                            onExport = { onExportPuzzle(game) },
                            onShareJson = { onSharePuzzleJson(game) },
                            onCopy = { copyingPuzzle = game },
                            onRate = { ratingPuzzle = game },
                            onReset = { resettingPuzzle = game },
                            onDelete = { deletingPuzzle = game }
                        )
                    }
                }
            }
        }
    }

    // --- DIALOGS ---

    if (showCustomizeListDialog) {
        PuzzleListItemsDialog(
            visibleItems = visibleItems,
            onItemVisibilityChanged = onItemVisibilityChanged,
            onDismiss = { showCustomizeListDialog = false }
        )
    }

    // Puzzle Details Dialog
    // Hidden while a dialog opened from it is shown, and then shown again with the change.
    detailsPuzzle?.takeIf { editingTitlePuzzle == null && editingNotePuzzle == null && ratingPuzzle == null }?.let { game ->
        PuzzleDetailsDialog(
            game = game,
            folderName = folderNameOf(game),
            elapsedSeconds = game.playingDuration / 1000L,
            isActivelyPlaying = false,
            onDismiss = { detailsPuzzle = null },
            onEditTitle = { editingTitlePuzzle = game },
            onEditNote = { editingNotePuzzle = game },
            onRate = { ratingPuzzle = game }
        )
    }

    // Edit Title Dialog
    editingTitlePuzzle?.let { game ->
        EditPuzzleTitleDialog(
            initialTitle = game.title,
            onDismiss = { editingTitlePuzzle = null },
            onSave = { newTitle ->
                game.title = newTitle
                onUpdateTitle?.invoke(game.id, newTitle)
                editingTitlePuzzle = null
                bannerMessage = LocalizedUiMessage(Res.string.title_updated, prefix = "✓ ")
            }
        )
    }

    // Edit User Note Dialog
    editingNotePuzzle?.let { game ->
        EditUserNoteDialog(
            initialNote = game.userNote,
            puzzleTitle = puzzleTitle(game),
            onDismiss = { editingNotePuzzle = null },
            onSave = { newNote ->
                game.userNote = newNote
                onUpdateUserNote?.invoke(game.id, newNote)
                editingNotePuzzle = null
                bannerMessage = LocalizedUiMessage(Res.string.note_updated, prefix = "✓ ")
            }
        )
    }

    // Reset All Puzzles in Folder Confirmation Dialog
    if (showResetFolderDialog) {
        AlertDialog(
            onDismissRequest = { showResetFolderDialog = false },
            title = { Text(stringResource(Res.string.reset_folder_progress)) },
            text = {
                Text(stringResource(Res.string.reset_all_puzzles_in_folder_confirmation, folderName))
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        onResetFolder?.invoke()
                        showResetFolderDialog = false
                        bannerMessage = LocalizedUiMessage(Res.string.all_puzzles_in_folder_reset, prefix = "✓ ")
                    }
                ) {
                    Text(stringResource(Res.string.reset_all), color = Color(0xFFD32F2F))
                }
            },
            dismissButton = {
                TextButton(onClick = { showResetFolderDialog = false }) {
                    Text(stringResource(Res.string.cancel))
                }
            }
        )
    }

    // Paste Alert Dialog
    pendingPaste?.let { paste ->
        val isSingle = paste.puzzles.size == 1
        AlertDialog(
            onDismissRequest = { pendingPaste = null },
            title = {
                Text(
                    if (isSingle) {
                        stringResource(Res.string.puzzle_already_exists, paste.firstFolder)
                    } else {
                        stringResource(Res.string.some_pasted_puzzles_already_exist)
                    },
                    fontSize = 18.sp
                )
            },
            text = {
                Text(stringResource(if (isSingle) Res.string.do_you_want_to_add_a_copy else Res.string.do_you_want_to_add_copies), fontSize = 14.sp)
            },
            confirmButton = {
                Button(
                    onClick = {
                        pendingPaste = null
                        pastePuzzles(paste.puzzles, true)
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = colors.activeModeBackground,
                        contentColor = getContrastingContentColor(colors.activeModeBackground)
                    )
                ) {
                    Text(stringResource(if (isSingle) Res.string.add_copy else Res.string.add_copies))
                }
            },
            dismissButton = {
                TextButton(
                    onClick = {
                        pendingPaste = null
                        val newPuzzles = paste.puzzles.filter { it !in paste.existing }
                        if (newPuzzles.isNotEmpty()) pastePuzzles(newPuzzles, false)
                    }
                ) {
                    Text(stringResource(if (isSingle || paste.existing.size == paste.puzzles.size) Res.string.cancel else Res.string.only_new_puzzles))
                }
            }
        )
    }

    pasteAlertDialogMessage?.let { msg ->
        AlertDialog(
            onDismissRequest = { pasteAlertDialogMessage = null },
            title = { Text(stringResource(Res.string.paste_puzzle)) },
            text = { Text(msg) },
            confirmButton = {
                TextButton(onClick = { pasteAlertDialogMessage = null }) {
                    Text(stringResource(Res.string.ok))
                }
            }
        )
    }

    resettingPuzzle?.let { game ->
        RestartPuzzleDialog(
            puzzleTitle = puzzleTitle(game),
            onRestart = { isTimeKept ->
                onResetPuzzle(game.id, isTimeKept)
                resettingPuzzle = null
            },
            onDismiss = { resettingPuzzle = null }
        )
    }

    // Delete Puzzle Confirmation Dialog
    deletingPuzzle?.let { game ->
        AlertDialog(
            onDismissRequest = { deletingPuzzle = null },
            title = { Text(stringResource(Res.string.delete_puzzle_number_title, game.id)) },
            text = {
                Text(stringResource(Res.string.delete_puzzle_from_folder_confirmation, folderNameOf(game)))
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        onDeletePuzzle(game.id)
                        deletingPuzzle = null
                    }
                ) {
                    Text(stringResource(Res.string.delete), color = Color(0xFFD32F2F))
                }
            },
            dismissButton = {
                TextButton(onClick = { deletingPuzzle = null }) {
                    Text(stringResource(Res.string.cancel))
                }
            }
        )
    }

    // Puzzle Rating Dialog
    ratingPuzzle?.let { game ->
        PuzzleRatingDialog(
            game = game,
            onDismiss = { ratingPuzzle = null },
            onApplyRating = { level, value, strategies ->
                game.ratingLevel = level
                game.ratingValue = value
                game.ratingStrategies = strategies
                game.ratingVersion = StrategyIds.RATING_VERSION
                onUpdatePuzzleRating?.invoke(game.id, level, value, strategies)
                ratingPuzzle = null
            }
        )
    }

    // Copy to Clipboard Dialog
    copyingPuzzle?.let { game ->
        CopyToClipboardDialog(
            game = game,
            onDismiss = { copyingPuzzle = null },
            onCopied = { msg ->
                copyingPuzzle = null
                bannerMessage = LocalizedUiMessage(Res.string.copied_to_clipboard, prefix = "✓ ")
            },
            onUpdatePuzzleSuid = onUpdatePuzzleSuid
        )
    }

    if (showStrategyFilterDialog) {
        StrategyFilterDialog(
            selectedStrategy = strategyFilter,
            ratingDetails = folderRatingDetails,
            onStrategySelected = onStrategyFilterChanged,
            onShowRatings = {
                showStrategyFilterDialog = false
                showFolderRatingDialog = true
            },
            onDismiss = { showStrategyFilterDialog = false }
        )
    }

    if (showLevelFilterDialog) {
        LevelFilterDialog(
            selectedLevel = levelFilter,
            ratingDetails = folderRatingDetails,
            onLevelSelected = onLevelFilterChanged,
            onShowRatings = {
                showLevelFilterDialog = false
                showFolderRatingDialog = true
            },
            onDismiss = { showLevelFilterDialog = false }
        )
    }

    if (showFolderRatingDialog) {
        FolderRatingDialog(
            ratingDetails = folderRatingDetails,
            progress = folderRatingProgress,
            onStrategySelected = onStrategyFilterChanged,
            onRate = onRateFolder,
            onCancelRating = onCancelRating,
            onDismiss = { showFolderRatingDialog = false }
        )
    }
}

private val PuzzleSortField.label: StringResource
    get() = when (this) {
        PuzzleSortField.CREATED -> Res.string.sort_creation_date
        PuzzleSortField.NUMBER -> Res.string.sort_puzzle_number
        PuzzleSortField.PLAY_TIME -> Res.string.sort_play_time
        PuzzleSortField.LAST_PLAYED -> Res.string.sort_last_played
        PuzzleSortField.DIFFICULTY -> Res.string.difficulty_rating
        PuzzleSortField.STATUS -> Res.string.status
        PuzzleSortField.TITLE -> Res.string.sort_title
    }

/** Pasted puzzles waiting for the answer to the question about the [existing] ones, the first of which is in [firstFolder]. */
private class PendingPaste(val puzzles: List<ParsedPuzzle>, val existing: Set<ParsedPuzzle>, val firstFolder: String)

/** Chooses the one status to list. */
@Composable
private fun StatusChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = LocalSudokuColors.current

    FilterChip(
        selected = selected,
        onClick = onClick,
        modifier = modifier,
        label = { Text(text = label, fontSize = 12.sp) },
        colors = FilterChipDefaults.filterChipColors(
            containerColor = colors.keypadButtonBackground,
            labelColor = colors.uiText,
            selectedContainerColor = colors.activeModeBackground,
            selectedLabelColor = getContrastingContentColor(colors.activeModeBackground)
        ),
        shape = RoundedCornerShape(16.dp)
    )
}

/** Opens the choice of a strategy. When one is chosen, it can be cleared with the cross. */
@Composable
private fun RatingChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    onClear: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = LocalSudokuColors.current
    val selectedContentColor = getContrastingContentColor(colors.activeModeBackground)

    FilterChip(
        selected = selected,
        onClick = onClick,
        modifier = modifier,
        label = { Text(text = label, fontSize = 12.sp) },
        trailingIcon = if (!selected) null else {
            {
                Box(
                    modifier = Modifier.clip(RoundedCornerShape(4.dp)).clickable(onClick = onClear).padding(6.dp),
                    contentAlignment = Alignment.Center
                ) {
                    EmojiSizedIcon(SudokuIcons.Close, stringResource(Res.string.clear), selectedContentColor, 14.sp)
                }
            }
        },
        colors = FilterChipDefaults.filterChipColors(
            containerColor = colors.keypadButtonBackground,
            labelColor = colors.uiText,
            selectedContainerColor = colors.activeModeBackground,
            selectedLabelColor = selectedContentColor
        ),
        shape = RoundedCornerShape(4.dp)
    )
}

/** An independent on/off filter: only its checkbox shows that it is on. */
@Composable
private fun CheckboxChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true
) {
    val colors = LocalSudokuColors.current

    FilterChip(
        selected = selected,
        onClick = onClick,
        modifier = modifier,
        enabled = enabled,
        label = { Text(text = label, fontSize = 12.sp) },
        leadingIcon = {
            Checkbox(
                checked = selected,
                onCheckedChange = null,
                enabled = enabled,
                colors = CheckboxDefaults.colors(
                    checkedColor = colors.activeModeBackground,
                    checkmarkColor = getContrastingContentColor(colors.activeModeBackground),
                    uncheckedColor = colors.uiTextSecondary
                )
            )
        },
        colors = FilterChipDefaults.filterChipColors(
            containerColor = colors.keypadButtonBackground,
            labelColor = colors.uiText,
            selectedContainerColor = colors.keypadButtonBackground,
            selectedLabelColor = colors.uiText
        ),
        border = FilterChipDefaults.filterChipBorder(enabled = enabled, selected = false),
        shape = RoundedCornerShape(4.dp)
    )
}

@Composable
private fun PuzzleRow(
    game: SudokuGame,
    stringResolver: StringResolver,
    visibleItems: Set<PuzzleListItem>,
    /** Set when the thumbnails are shown. */
    thumbnailSymbolCenter: SymbolCenter?,
    modifier: Modifier = Modifier,
    /** Shown when the list holds puzzles of several folders. */
    folderName: String? = null,
    onSuidCalculated: (String) -> Unit = {},
    onClick: () -> Unit,
    onShowDetails: () -> Unit = {},
    onEdit: () -> Unit = {},
    onFavoriteChanged: (Boolean) -> Unit = {},
    onEditNote: () -> Unit = {},
    onExport: () -> Unit = {},
    onShareJson: () -> Unit = {},
    onCopy: () -> Unit = {},
    onRate: () -> Unit = {},
    onReset: () -> Unit,
    onDelete: () -> Unit
) {
    val colors = LocalSudokuColors.current
    var showMenu by remember { mutableStateOf(false) }
    val remoteRow = rememberRemoteRow()

    val totalSeconds = game.playingDuration / 1000L
    val minutes = totalSeconds / 60
    val seconds = totalSeconds % 60
    val timeFormatted = "${minutes.toString().padStart(2, '0')}:${seconds.toString().padStart(2, '0')}"

    val showStatus = PuzzleListItem.STATUS in visibleItems
    val showTime = PuzzleListItem.PLAYING_TIME in visibleItems
    val hasPlayingTime = game.state != SudokuGame.GAME_STATE_NOT_STARTED && !game.usedSolver()

    val (badgeText, badgeBg, badgeTextColor) = when (game.state) {
        SudokuGame.GAME_STATE_COMPLETED -> {
        val text = when {
            game.usedSolver() -> stringResource(Res.string.puzzle_solved_solver)
            !showStatus -> timeFormatted
            showTime -> "✓ " + stringResource(Res.string.puzzle_solved_with_time, timeFormatted)
            else -> "✓ " + stringResource(Res.string.puzzle_solved)
        }
        Triple(text, Color(0xFF2E7D32), Color.White)
        }
        SudokuGame.GAME_STATE_PLAYING -> {
        val text = when {
            game.usedSolver() -> stringResource(Res.string.puzzle_playing_solver)
            showTime -> timeFormatted
            else -> stringResource(Res.string.puzzle_playing)
        }
        Triple(text, colors.activeModeBackground, getContrastingContentColor(colors.activeModeBackground))
        }
        else -> {
        Triple(stringResource(Res.string.puzzle_not_started), colors.background, colors.keypadButtonContent.copy(alpha = 0.7f))
        }
    }

    val badgeIcon = when {
        game.state == SudokuGame.GAME_STATE_NOT_STARTED -> null
        game.usedSolver() -> SudokuIcons.Bolt
        if (game.state == SudokuGame.GAME_STATE_COMPLETED) !showStatus else showTime -> SudokuIcons.Timer
        else -> null
    }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .background(colors.keypadButtonBackground)
            .remoteRow(remoteRow)
            .clickable(onClick = onClick)
            .padding(start = 16.dp, end = 8.dp, top = 12.dp, bottom = 12.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (thumbnailSymbolCenter != null) {
                PuzzleThumbnail(
                    game = game,
                    symbolCenter = thumbnailSymbolCenter,
                    modifier = Modifier.padding(end = 12.dp).size(72.dp)
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    FlowRow(
                        modifier = Modifier.weight(1f),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalArrangement = Arrangement.spacedBy(2.dp),
                        itemVerticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(
                                text = puzzleTitle(game),
                                modifier = Modifier.weight(1f, fill = false),
                                fontSize = 16.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = colors.uiText
                            )
                            if (game.isFavorite) {
                                EmojiSizedIcon(SudokuIcons.StarFilled, stringResource(Res.string.favorites), colors.activeModeBackground, 14.sp)
                            }
                        }

                        // Status and time badge
                        if (showStatus || (showTime && hasPlayingTime)) {
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(6.dp))
                                    .background(badgeBg)
                                    .padding(horizontal = 10.dp, vertical = 5.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                if (badgeIcon != null) {
                                    IconLabel(badgeIcon, badgeText, fontSize = 12.sp, fontWeight = FontWeight.Bold, color = badgeTextColor)
                                } else {
                                    Text(text = badgeText, fontSize = 12.sp, fontWeight = FontWeight.Bold, color = badgeTextColor)
                                }
                            }
                        }
                    }

                    // Context overflow button
                    Box {
                        Box(
                            modifier = Modifier
                                .size(32.dp)
                                .clip(RoundedCornerShape(6.dp))
                                .remoteRowButton(remoteRow)
                                .clickable { showMenu = true },
                            contentAlignment = Alignment.Center
                        ) {
                            EmojiSizedIcon(SudokuIcons.More, stringResource(Res.string.more_options), colors.keypadButtonContent.copy(alpha = 0.7f), 18.sp)
                        }

                        DropdownMenu(
                            expanded = showMenu,
                            onDismissRequest = { showMenu = false },
                            maxHeight = 460.dp
                        ) {
                            DropdownMenuItem(
                                text = { MenuItemLabel(SudokuIcons.Info, stringResource(Res.string.i_puzzle_details)) },
                                onClick = {
                                    showMenu = false
                                    onShowDetails()
                                }
                            )
                            FavoriteMenuItem(game.isFavorite) {
                                showMenu = false
                                onFavoriteChanged(!game.isFavorite)
                            }
                            if (game.isPlayable) {
                                DropdownMenuItem(
                                    text = { MenuItemLabel(SudokuIcons.Difficulty, stringResource(Res.string.difficulty_rating_details)) },
                                    onClick = {
                                        showMenu = false
                                        onRate()
                                    }
                                )
                            }
                            DropdownMenuItem(
                                text = { MenuItemLabel(SudokuIcons.Note, stringResource(Res.string.edit_note_2)) },
                                onClick = {
                                    showMenu = false
                                    onEditNote()
                                }
                            )
                            DropdownMenuItem(
                                text = { MenuItemLabel(SudokuIcons.Pencil, stringResource(Res.string.edit_puzzle_2)) },
                                onClick = {
                                    showMenu = false
                                    onEdit()
                                }
                            )
                            DropdownMenuItem(
                                text = { MenuItemLabel(SudokuIcons.Export, stringResource(Res.string.export_to_file)) },
                                onClick = {
                                    showMenu = false
                                    onExport()
                                }
                            )
                            DropdownMenuItem(
                                text = { MenuItemLabel(SudokuIcons.Json, stringResource(Res.string.share_as_json)) },
                                onClick = {
                                    showMenu = false
                                    onShareJson()
                                }
                            )
                            DropdownMenuItem(
                                text = { MenuItemLabel(SudokuIcons.Copy, stringResource(Res.string.copy_to_clipboard)) },
                                onClick = {
                                    showMenu = false
                                    onCopy()
                                }
                            )
                            if (game.state != SudokuGame.GAME_STATE_NOT_STARTED) {
                                DropdownMenuItem(
                                    text = { MenuItemLabel(SudokuIcons.Restart, stringResource(Res.string.restart)) },
                                    onClick = {
                                        showMenu = false
                                        onReset()
                                    }
                                )
                            }
                            DropdownMenuItem(
                                text = { MenuItemLabel(SudokuIcons.Delete, stringResource(Res.string.delete_puzzle_2), color = Color(0xFFD32F2F)) },
                                onClick = {
                                    showMenu = false
                                    onDelete()
                                }
                            )
                        }
                    }
                }

                // The details use the whole width below the title and share lines where they fit
                FlowRow(
                    modifier = Modifier.padding(end = 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    if (!game.title.isNullOrBlank()) {
                        Text(text = puzzleNumber(game), fontSize = 11.sp, color = colors.keypadButtonContent.copy(alpha = 0.6f))
                    }

                    if (folderName != null) {
                        IconLabel(SudokuIcons.Folder, folderName, fontSize = 11.sp, color = colors.keypadButtonContent.copy(alpha = 0.6f))
                    }

                    if (PuzzleListItem.DIFFICULTY in visibleItems && game.ratingLevel > 0) {
                        val levelEnum = StrategyLevelIds.getStrategyLevel(game.ratingLevel)
                        val levelColor = when (levelEnum) {
                            StrategyLevelIds.BASIC -> Color(0xFF2E7D32)
                            StrategyLevelIds.INTERMEDIATE -> Color(0xFF1976D2)
                            StrategyLevelIds.ADVANCED -> Color(0xFFE65100)
                            StrategyLevelIds.MASTER -> Color(0xFF6A1B9A)
                            else -> colors.activeModeBackground
                        }
                        val isOutdated = game.ratingVersion < StrategyIds.RATING_VERSION
                        // Dimmed until the outdated rating is recalculated, which happens when the puzzle is opened.
                        val ratingColor = if (isOutdated) levelColor.copy(alpha = 0.5f) else levelColor
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            IconLabel(
                                icon = SudokuIcons.Difficulty,
                                text = stringResource(Res.string.rating_level_value, levelEnum.getStrategyLevelName(stringResolver), game.ratingValue),
                                modifier = Modifier.weight(1f, fill = false),
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Medium,
                                color = ratingColor
                            )
                            if (isOutdated) {
                                EmojiSizedIcon(SudokuIcons.Prohibited, stringResource(Res.string.rating_updates_when_opened), ratingColor, 11.sp)
                            }
                        }
                    }

                    if (PuzzleListItem.MISTAKES_AND_HINTS in visibleItems && ((game.mistakeCounter ?: 0) > 0 || (game.hintUsage ?: 0) > 0)) {
                        Text(
                            text = stringResource(
                                Res.string.mistakes_and_hints_count,
                                game.mistakeCounter ?: 0,
                                game.hintUsage ?: 0
                            ),
                            fontSize = 11.sp,
                            color = colors.keypadButtonContent.copy(alpha = 0.6f)
                        )
                    }

                    if (PuzzleListItem.LAST_PLAYED in visibleItems && game.lastPlayed > 0L) {
                        val lastPlayed = remember(game) { formatDateTime(game.lastPlayed) }
                        Text(
                            text = stringResource(Res.string.last_played_at, lastPlayed),
                            fontSize = 11.sp,
                            color = colors.keypadButtonContent.copy(alpha = 0.6f)
                        )
                    }

                    if (PuzzleListItem.NOTE in visibleItems && game.userNote.isNotBlank()) {
                        IconLabel(
                            icon = SudokuIcons.Note,
                            text = game.userNote,
                            fontSize = 11.sp,
                            color = colors.keypadButtonContent.copy(alpha = 0.85f),
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                if (PuzzleListItem.SUID in visibleItems && game.isPlayable) {
                    PuzzleSuidText(game = game, onSuidCalculated = onSuidCalculated)
                }
            }
        }
    }
}
