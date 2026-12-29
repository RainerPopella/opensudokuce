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

package io.github.opensudokuce.ui.folder

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.ui.graphics.vector.ImageVector
import io.github.opensudokuce.ui.common.EmojiSizedIcon
import io.github.opensudokuce.ui.common.IconLabel
import io.github.opensudokuce.ui.common.draggableScrollIndicator
import io.github.opensudokuce.ui.common.listContentPadding
import io.github.opensudokuce.ui.common.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import io.github.opensudokuce.ui.common.DropdownMenu
import io.github.opensudokuce.ui.common.MenuItemLabel
import io.github.opensudokuce.ui.common.DropdownMenuItem
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import opensudoku.shared.generated.resources.Res
import opensudoku.shared.generated.resources.homepage
import opensudoku.shared.generated.resources.about
import opensudoku.shared.generated.resources.add_folder
import opensudoku.shared.generated.resources.browse_puzzles
import opensudoku.shared.generated.resources.cancel
import opensudoku.shared.generated.resources.delete_folder
import opensudoku.shared.generated.resources.delete_folder_confirm_detailed
import opensudoku.shared.generated.resources.export_all_folders
import opensudoku.shared.generated.resources.export_folder
import opensudoku.shared.generated.resources.import_puzzles
import opensudoku.shared.generated.resources.import_title
import opensudoku.shared.generated.resources.more_options
import opensudoku.shared.generated.resources.rename_folder
import opensudoku.shared.generated.resources.sort
import org.jetbrains.compose.resources.pluralStringResource
import opensudoku.shared.generated.resources.reset_all_puzzles
import opensudoku.shared.generated.resources.settings
import opensudoku.shared.generated.resources.solved
import opensudoku.shared.generated.resources.sort_folders_by_folder_date
import opensudoku.shared.generated.resources.sort_folders_by_name
import opensudoku.shared.generated.resources.whats_new
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource
import io.github.opensudokuce.game.FolderInfo
import io.github.opensudokuce.game.VirtualFolder
import io.github.opensudokuce.gui.settings.FolderSortField
import io.github.opensudokuce.gui.settings.FolderSortOption
import io.github.opensudokuce.ui.common.OpenSudokuTopBar
import io.github.opensudokuce.ui.common.SortDirectionMenuItems
import io.github.opensudokuce.ui.common.SortMenuItem
import io.github.opensudokuce.ui.common.icon
import io.github.opensudokuce.ui.common.title
import io.github.opensudokuce.ui.control.SudokuIcons
import io.github.opensudokuce.ui.theme.LocalSudokuColors
import io.github.opensudokuce.ui.theme.getContrastingContentColor
import io.github.opensudokuce.ui.tv.rememberRemoteRow
import io.github.opensudokuce.ui.tv.remoteInitialFocus
import io.github.opensudokuce.ui.tv.remoteRow
import io.github.opensudokuce.ui.tv.remoteRowButton
import io.github.opensudokuce.ui.tv.remoteTextField
import opensudoku.shared.generated.resources.classic_archives_and_advanced_solving_techniques
import opensudoku.shared.generated.resources.community_puzzle_sources
import opensudoku.shared.generated.resources.download_puzzles_or_generate_custom_boards
import opensudoku.shared.generated.resources.e_g_expert
import opensudoku.shared.generated.resources.enter_a_name_for_this_puzzle_collection
import opensudoku.shared.generated.resources.loading_folders
import opensudoku.shared.generated.resources.no_puzzle_folders_available
import opensudoku.shared.generated.resources.opensudoku_official_website
import opensudoku.shared.generated.resources.sudocue_daily_practice_collections
import opensudoku.shared.generated.resources.sudoku_exchange_puzzle_bank_2
import opensudoku.shared.generated.resources.thousands_of_rated_puzzles_easy_to_evil
import opensudoku.shared.generated.resources.total_puzzles
import opensudoku.shared.generated.resources.enter_new_folder_name
import opensudoku.shared.generated.resources.folder_already_exists
import opensudoku.shared.generated.resources.folder_progress_count
import opensudoku.shared.generated.resources.puzzles_in_progress_count
import opensudoku.shared.generated.resources.reset_folder_puzzles_confirmation
import opensudoku.shared.generated.resources.sort_folders_order_added

@Composable
fun FolderListScreen(
    folders: List<FolderInfo>,
    /** Listed before the folders, whatever their order. */
    virtualFolders: List<FolderInfo> = emptyList(),
    isLoading: Boolean = false,
    initialSortOption: FolderSortOption = FolderSortOption.NAME_ASC,
    onSortOptionChanged: (FolderSortOption) -> Unit = {},
    onFolderClicked: (Long, String) -> Unit,
    /** The folder opened last from this list. On a TV it has the focus after going back. */
    openedFolderId: Long? = null,
    onAddFolder: (String) -> Unit = {},
    onRenameFolder: (Long, String) -> Unit = { _, _ -> },
    onDeleteFolder: (Long) -> Unit = {},
    onResetFolder: (Long) -> Unit = {},
    onExportFolder: (Long, String) -> Unit = { _, _ -> },
    onExportAllFolders: (() -> Unit)? = null,
    onImportPuzzles: (Long?) -> Unit = {},
    onNavigateBack: () -> Unit,
    onSettingsClicked: () -> Unit,
    onWhatsNewClicked: (() -> Unit)? = null,
    onAboutClicked: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val colors = LocalSudokuColors.current
    var sortOption by remember(initialSortOption) { mutableStateOf(initialSortOption) }
    var showSortMenu by remember { mutableStateOf(false) }
    var showOptionsMenu by remember { mutableStateOf(false) }

    // Dialog states
    var showAddDialog by remember { mutableStateOf(false) }
    var renamingFolder by remember { mutableStateOf<FolderInfo?>(null) }
    var deletingFolder by remember { mutableStateOf<FolderInfo?>(null) }
    var resettingFolder by remember { mutableStateOf<FolderInfo?>(null) }

    val sortedFolders = remember(folders, sortOption) {
        when (sortOption) {
            FolderSortOption.NAME_ASC -> folders.sortedBy { it.name.lowercase() }
            FolderSortOption.NAME_DESC -> folders.sortedByDescending { it.name.lowercase() }
            FolderSortOption.PROGRESS_ASC -> folders.sortedBy { it.solvedShare }
            FolderSortOption.PROGRESS_DESC -> folders.sortedByDescending { it.solvedShare }
            FolderSortOption.PUZZLES_COUNT_ASC -> folders.sortedBy { it.puzzleCount }
            FolderSortOption.PUZZLES_COUNT_DESC -> folders.sortedByDescending { it.puzzleCount }
            FolderSortOption.DATE_CREATED_DESC -> folders.sortedByDescending { it.created }
            FolderSortOption.DATE_CREATED_ASC -> folders.sortedBy { it.created }
            FolderSortOption.ID_ASC -> folders.sortedBy { it.id }
            FolderSortOption.ID_DESC -> folders.sortedByDescending { it.id }
        }
    }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = colors.background,
        topBar = {
            OpenSudokuTopBar(
                title = stringResource(Res.string.browse_puzzles),
                onNavigateBack = onNavigateBack,
                actions = {
                    // Sort Button with dropdown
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
                        fun changeSort(option: FolderSortOption) {
                            sortOption = option
                            onSortOptionChanged(option)
                        }
                        DropdownMenu(
                            expanded = showSortMenu,
                            onDismissRequest = { showSortMenu = false }
                        ) {
                            FolderSortField.entries.forEach { field ->
                                SortMenuItem(
                                    text = stringResource(field.label),
                                    isSelected = sortOption.field == field,
                                    onClick = { changeSort(FolderSortOption.of(field, sortOption.isAscending)) }
                                )
                            }
                            SortDirectionMenuItems(sortOption.isAscending) { changeSort(FolderSortOption.of(sortOption.field, it)) }
                        }
                    }

                    // Add Folder Button
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .clickable { showAddDialog = true }
                            .padding(horizontal = 8.dp, vertical = 6.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        EmojiSizedIcon(SudokuIcons.Add, stringResource(Res.string.add_folder), colors.activeModeBackground, 20.sp)
                    }

                    // Import Button
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .clickable { onImportPuzzles(null) }
                            .padding(horizontal = 8.dp, vertical = 6.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        EmojiSizedIcon(SudokuIcons.Import, stringResource(Res.string.import_puzzles), colors.keypadButtonContent, 16.sp)
                    }

                    // 3-dots Options Menu (matching Android FolderListActivity)
                    Box {
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .clickable { showOptionsMenu = true }
                                .padding(horizontal = 8.dp, vertical = 6.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            EmojiSizedIcon(SudokuIcons.More, stringResource(Res.string.more_options), colors.keypadButtonContent, 20.sp)
                        }

                        DropdownMenu(
                            expanded = showOptionsMenu,
                            onDismissRequest = { showOptionsMenu = false },
                            maxHeight = 280.dp
                        ) {
                            if (onAboutClicked != null) {
                                DropdownMenuItem(
                                    text = { MenuItemLabel(SudokuIcons.Info, stringResource(Res.string.about)) },
                                    onClick = {
                                        showOptionsMenu = false
                                        onAboutClicked()
                                    }
                                )
                            }
                            if (onWhatsNewClicked != null) {
                                DropdownMenuItem(
                                    text = { MenuItemLabel(SudokuIcons.News, stringResource(Res.string.whats_new)) },
                                    onClick = {
                                        showOptionsMenu = false
                                        onWhatsNewClicked()
                                    }
                                )
                            }
                            if (onExportAllFolders != null) {
                                DropdownMenuItem(
                                    text = { MenuItemLabel(SudokuIcons.Export, stringResource(Res.string.export_all_folders)) },
                                    onClick = {
                                        showOptionsMenu = false
                                        onExportAllFolders()
                                    }
                                )
                            }
                            DropdownMenuItem(
                                text = { MenuItemLabel(SudokuIcons.Settings, stringResource(Res.string.settings)) },
                                onClick = {
                                    showOptionsMenu = false
                                    onSettingsClicked()
                                }
                            )
                        }
                    }
                }
            )
        }
    ) { paddingValues ->
        if (isLoading) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(paddingValues),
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
                        text = stringResource(Res.string.loading_folders),
                        fontSize = 14.sp,
                        color = colors.keypadButtonContent.copy(alpha = 0.7f)
                    )
                }
            }
        } else if (sortedFolders.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(paddingValues),
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = stringResource(Res.string.no_puzzle_folders_available),
                        color = colors.keypadButtonContent.copy(alpha = 0.6f),
                        fontSize = 16.sp
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .background(colors.activeModeBackground)
                            .clickable { showAddDialog = true }
                            .padding(horizontal = 16.dp, vertical = 8.dp)
                    ) {
                        Text(
                            text = stringResource(Res.string.add_folder),
                            color = getContrastingContentColor(colors.activeModeBackground),
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 14.sp
                        )
                    }
                }
            }
        } else {
            val listState = rememberLazyListState()
            LazyColumn(
                state = listState,
                modifier = Modifier
                    .fillMaxSize()
                    .padding(paddingValues)
                    .draggableScrollIndicator(listState, colors.uiTextSecondary, colors.activeModeBackground)
                    .remoteInitialFocus(),
                contentPadding = listContentPadding(),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                items(virtualFolders, key = { it.id }) { folder ->
                    val name = folder.virtualFolder?.let { stringResource(it.title) } ?: folder.name
                    FolderCard(
                        folder = folder,
                        modifier = if (folder.id == openedFolderId) Modifier.remoteInitialFocus() else Modifier,
                        onClick = { onFolderClicked(folder.id, name) },
                        onExport = { onExportFolder(folder.id, name) }
                    )
                }

                items(sortedFolders, key = { it.id }) { folder ->
                    FolderCard(
                        folder = folder,
                        modifier = if (folder.id == openedFolderId) Modifier.remoteInitialFocus() else Modifier,
                        onClick = { onFolderClicked(folder.id, folder.name) },
                        onRename = { renamingFolder = folder },
                        onReset = { resettingFolder = folder },
                        onDelete = { deletingFolder = folder },
                        onExport = { onExportFolder(folder.id, folder.name) },
                        onImport = { onImportPuzzles(folder.id) }
                    )
                }

                item {
                    Spacer(modifier = Modifier.height(8.dp))
                    IconLabel(
                        icon = SudokuIcons.Globe,
                        text = stringResource(Res.string.community_puzzle_sources),
                        fontWeight = FontWeight.Bold,
                        fontSize = 15.sp,
                        color = colors.activeModeBackground,
                        modifier = Modifier.padding(horizontal = 4.dp, vertical = 4.dp)
                    )
                }

                item {
                    val uriHandler = LocalUriHandler.current
                    val homepage = stringResource(Res.string.homepage)
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        CommunitySourceCard(
                            icon = SudokuIcons.Globe,
                            title = stringResource(Res.string.opensudoku_official_website),
                            subtitle = stringResource(Res.string.download_puzzles_or_generate_custom_boards),
                            onClick = {
                                try {
                                    uriHandler.openUri(homepage)
                                } catch (_: Exception) {}
                            }
                        )

                        CommunitySourceCard(
                            icon = SudokuIcons.Archive,
                            title = stringResource(Res.string.sudoku_exchange_puzzle_bank_2),
                            subtitle = stringResource(Res.string.thousands_of_rated_puzzles_easy_to_evil),
                            onClick = {
                                try {
                                    uriHandler.openUri("https://github.com/grantm/sudoku-exchange-puzzle-bank")
                                } catch (_: Exception) {}
                            }
                        )

                        CommunitySourceCard(
                            icon = SudokuIcons.PuzzlePiece,
                            title = stringResource(Res.string.sudocue_daily_practice_collections),
                            subtitle = stringResource(Res.string.classic_archives_and_advanced_solving_techniques),
                            onClick = {
                                try {
                                    uriHandler.openUri("https://www.sudocue.net/download.php")
                                } catch (_: Exception) {}
                            }
                        )
                    }
                }
            }
        }
    }

    // --- DIALOGS ---

    // Add Folder Dialog
    if (showAddDialog) {
        var folderNameInput by remember { mutableStateOf("") }
        val isNameTaken = folders.any { it.name.equals(folderNameInput.trim(), ignoreCase = true) }
        AlertDialog(
            onDismissRequest = { showAddDialog = false },
            title = { Text(stringResource(Res.string.add_folder)) },
            text = {
                Column {
                    Text(stringResource(Res.string.enter_a_name_for_this_puzzle_collection))
                    Spacer(modifier = Modifier.height(8.dp))
                    OutlinedTextField(
                        value = folderNameInput,
                        onValueChange = { folderNameInput = it },
                        singleLine = true,
                        placeholder = { Text(stringResource(Res.string.e_g_expert)) },
                        isError = isNameTaken,
                        supportingText = folderNameError(isNameTaken),
                        modifier = Modifier.fillMaxWidth().remoteTextField()
                    )
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        val trimmed = folderNameInput.trim()
                        if (trimmed.isNotEmpty()) {
                            onAddFolder(trimmed)
                            showAddDialog = false
                        }
                    },
                    enabled = folderNameInput.isNotBlank() && !isNameTaken
                ) {
                    Text(stringResource(Res.string.add_folder))
                }
            },
            dismissButton = {
                TextButton(onClick = { showAddDialog = false }) {
                    Text(stringResource(Res.string.cancel))
                }
            }
        )
    }

    // Rename Folder Dialog
    renamingFolder?.let { folder ->
        var renameInput by remember(folder) { mutableStateOf(folder.name) }
        val isNameTaken = folders.any { it.id != folder.id && it.name.equals(renameInput.trim(), ignoreCase = true) }
        AlertDialog(
            onDismissRequest = { renamingFolder = null },
            title = { Text(stringResource(Res.string.rename_folder)) },
            text = {
                Column {
                    Text(stringResource(Res.string.enter_new_folder_name, folder.name))
                    Spacer(modifier = Modifier.height(8.dp))
                    OutlinedTextField(
                        value = renameInput,
                        onValueChange = { renameInput = it },
                        singleLine = true,
                        isError = isNameTaken,
                        supportingText = folderNameError(isNameTaken),
                        modifier = Modifier.fillMaxWidth().remoteTextField()
                    )
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        val trimmed = renameInput.trim()
                        if (trimmed.isNotEmpty()) {
                            onRenameFolder(folder.id, trimmed)
                            renamingFolder = null
                        }
                    },
                    enabled = renameInput.isNotBlank() && renameInput.trim() != folder.name && !isNameTaken
                ) {
                    Text(stringResource(Res.string.rename_folder))
                }
            },
            dismissButton = {
                TextButton(onClick = { renamingFolder = null }) {
                    Text(stringResource(Res.string.cancel))
                }
            }
        )
    }

    // Reset Confirmation Dialog
    resettingFolder?.let { folder ->
        AlertDialog(
            onDismissRequest = { resettingFolder = null },
            title = { Text(stringResource(Res.string.reset_all_puzzles)) },
            text = {
                Text(stringResource(Res.string.reset_folder_puzzles_confirmation, folder.name))
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        onResetFolder(folder.id)
                        resettingFolder = null
                    }
                ) {
                    Text(stringResource(Res.string.reset_all_puzzles), color = Color(0xFFD32F2F))
                }
            },
            dismissButton = {
                TextButton(onClick = { resettingFolder = null }) {
                    Text(stringResource(Res.string.cancel))
                }
            }
        )
    }

    // Delete Confirmation Dialog
    deletingFolder?.let { folder ->
        AlertDialog(
            onDismissRequest = { deletingFolder = null },
            title = { Text(stringResource(Res.string.delete_folder)) },
            text = {
                Text(pluralStringResource(Res.plurals.delete_folder_confirm_detailed, folder.puzzleCount, folder.name, folder.puzzleCount))
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        onDeleteFolder(folder.id)
                        deletingFolder = null
                    }
                ) {
                    Text(stringResource(Res.string.delete_folder), color = Color(0xFFD32F2F))
                }
            },
            dismissButton = {
                TextButton(onClick = { deletingFolder = null }) {
                    Text(stringResource(Res.string.cancel))
                }
            }
        )
    }
}

/**
 * The solved puzzles and, after a bullet, those in progress: in one line when it is wide enough, otherwise below each other without the bullet.
 */
@Composable
private fun FolderCounts(modifier: Modifier = Modifier, content: @Composable () -> Unit) {
    Layout(content = content, modifier = modifier) { measurables, constraints ->
        val parts = measurables.map { it.measure(constraints.copy(minWidth = 0, minHeight = 0)) }
        val gap = 8.dp.roundToPx()
        val lineWidth = parts.sumOf { it.width } + gap * (parts.size - 1)
        // A part that is as wide as the space may have more lines, so the width it needs in one line decides.
        val neededWidth = measurables.sumOf { it.maxIntrinsicWidth(constraints.maxHeight) } + gap * (parts.size - 1)
        if (neededWidth <= constraints.maxWidth) {
            val height = parts.maxOf { it.height }
            layout(lineWidth, height) {
                var x = 0
                for (part in parts) {
                    part.placeRelative(x, (height - part.height) / 2)
                    x += part.width + gap
                }
            }
        } else {
            val lines = listOf(parts.first(), parts.last()).distinct()
            layout(lines.maxOf { it.width }, lines.sumOf { it.height }) {
                var y = 0
                for (line in lines) {
                    line.placeRelative(0, y)
                    y += line.height
                }
            }
        }
    }
}

@Composable
private fun FolderCard(
    folder: FolderInfo,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
    onRename: () -> Unit = {},
    onReset: () -> Unit = {},
    onDelete: () -> Unit = {},
    onExport: () -> Unit = {},
    onImport: () -> Unit = {}
) {
    val colors = LocalSudokuColors.current
    var showMenu by remember { mutableStateOf(false) }
    val remoteRow = rememberRemoteRow()

    // The puzzles of a virtual folder are in other folders, so it offers nothing that would change them all.
    val virtualFolder = folder.virtualFolder
    // None of its puzzles is solved, so the share of solved ones says nothing.
    val isSolvedShown = virtualFolder != VirtualFolder.IN_PROGRESS
    val total = folder.puzzleCount
    val solved = folder.solvedCount
    val playing = folder.playingCount
    val progress = if (total > 0) solved.toFloat() / total.toFloat() else 0f
    val percentText = "${(progress * 100).toInt()}%"

    Box(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(colors.keypadButtonBackground)
            .remoteRow(remoteRow)
            .clickable(onClick = onClick)
            .padding(16.dp)
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    if (virtualFolder != null) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            EmojiSizedIcon(virtualFolder.icon, null, colors.activeModeBackground, 18.sp)
                            Text(
                                text = stringResource(virtualFolder.title),
                                fontSize = 18.sp,
                                fontWeight = FontWeight.Bold,
                                color = colors.uiText
                            )
                        }
                    } else {
                        Text(
                            text = folder.name,
                            fontSize = 18.sp,
                            fontWeight = FontWeight.Bold,
                            color = colors.uiText
                        )
                    }

                    FolderCounts(modifier = Modifier.padding(top = 2.dp)) {
                        if (isSolvedShown) {
                            Text(
                                text = stringResource(Res.string.folder_progress_count, solved, total, percentText),
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = colors.activeModeBackground
                            )
                        }

                        if (playing > 0) {
                            val countColor = colors.keypadButtonContent.copy(alpha = 0.7f)
                            val countText = pluralStringResource(Res.plurals.puzzles_in_progress_count, playing, playing)
                            if (isSolvedShown) {
                                Text(text = "•", fontSize = 12.sp, color = countColor)
                                IconLabel(icon = SudokuIcons.Timer, text = countText, fontSize = 12.sp, color = countColor)
                            } else {
                                // The same icon is already beside the title.
                                Text(text = countText, fontSize = 12.sp, color = countColor)
                            }
                        }
                    }
                }

                // Card overflow menu
                Box {
                    Box(
                        modifier = Modifier
                            .size(36.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .remoteRowButton(remoteRow)
                            .clickable { showMenu = true },
                        contentAlignment = Alignment.Center
                    ) {
                        EmojiSizedIcon(SudokuIcons.More, stringResource(Res.string.more_options), colors.keypadButtonContent.copy(alpha = 0.7f), 20.sp)
                    }

                    DropdownMenu(
                        expanded = showMenu,
                        onDismissRequest = { showMenu = false },
                        maxHeight = 280.dp
                    ) {
                        if (virtualFolder == null) {
                            DropdownMenuItem(
                                text = { MenuItemLabel(SudokuIcons.Pencil, stringResource(Res.string.rename_folder)) },
                                onClick = {
                                    showMenu = false
                                    onRename()
                                }
                            )
                        }
                        DropdownMenuItem(
                            text = { MenuItemLabel(SudokuIcons.Export, stringResource(Res.string.export_folder)) },
                            onClick = {
                                showMenu = false
                                onExport()
                            }
                        )
                        if (virtualFolder == null) {
                            DropdownMenuItem(
                                text = { MenuItemLabel(SudokuIcons.Import, stringResource(Res.string.import_title)) },
                                onClick = {
                                    showMenu = false
                                    onImport()
                                }
                            )
                            DropdownMenuItem(
                                text = { MenuItemLabel(SudokuIcons.Restart, stringResource(Res.string.reset_all_puzzles), color = Color(0xFFD32F2F)) },
                                onClick = {
                                    showMenu = false
                                    onReset()
                                }
                            )
                            DropdownMenuItem(
                                text = { MenuItemLabel(SudokuIcons.Delete, stringResource(Res.string.delete_folder), color = Color(0xFFD32F2F)) },
                                onClick = {
                                    showMenu = false
                                    onDelete()
                                }
                            )
                        }
                    }
                }
            }

            if (isSolvedShown) {
                Spacer(modifier = Modifier.height(12.dp))

                LinearProgressIndicator(
                    progress = { progress },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(6.dp)
                        .clip(RoundedCornerShape(3.dp)),
                    color = colors.activeModeBackground,
                    trackColor = colors.background
                )
            }
        }
    }
}

@Composable
private fun CommunitySourceCard(
    icon: ImageVector,
    title: String,
    subtitle: String,
    onClick: () -> Unit
) {
    val colors = LocalSudokuColors.current
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(colors.keypadButtonBackground)
            .clickable(onClick = onClick)
            .padding(14.dp)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.weight(1f)
            ) {
                EmojiSizedIcon(icon, null, colors.uiText, 24.sp)
                Spacer(modifier = Modifier.width(12.dp))
                Column {
                    Text(
                        text = title,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 14.sp,
                        color = colors.uiText
                    )
                    Text(
                        text = subtitle,
                        fontSize = 12.sp,
                        color = colors.uiTextSecondary
                    )
                }
            }
            EmojiSizedIcon(SudokuIcons.OpenLink, null, colors.activeModeBackground, 16.sp, Modifier.padding(start = 8.dp))
        }
    }
}

private val FolderInfo.solvedShare: Float
    get() = if (puzzleCount > 0) solvedCount.toFloat() / puzzleCount else 0f

private val FolderSortField.label: StringResource
    get() = when (this) {
        FolderSortField.ORDER_ADDED -> Res.string.sort_folders_order_added
        FolderSortField.NAME -> Res.string.sort_folders_by_name
        FolderSortField.SOLVED -> Res.string.solved
        FolderSortField.PUZZLE_COUNT -> Res.string.total_puzzles
        FolderSortField.DATE -> Res.string.sort_folders_by_folder_date
    }

/** The message under a folder name field when another folder already has the name. */
private fun folderNameError(isNameTaken: Boolean): (@Composable () -> Unit)? =
    if (isNameTaken) {
        { Text(stringResource(Res.string.folder_already_exists)) }
    } else {
        null
    }
