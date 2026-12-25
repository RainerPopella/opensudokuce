/*
 * This file is part of Open Sudoku - an open-source Sudoku game.
 * Copyright (C) 2026 by Open Sudoku authors.
 *
 * This program is free software: you can redistribute it and/or modify it under the terms of the GNU General Public License as published by the
 * Free Software Foundation, either version 3 of the License, or (at your option) any later version.
 *
 * This program is distributed in the hope that it will be useful, but WITHOUT ANY WARRANTY; without even the implied warranty of MERCHANTABILITY or
 * FITNESS FOR A PARTICULAR PURPOSE.  See the GNU General Public License for more details.
 */

package io.github.opensudokuce.ui.dialog

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import io.github.opensudokuce.ui.common.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import io.github.opensudokuce.ui.common.DropdownMenu
import io.github.opensudokuce.ui.common.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.opensudokuce.ui.common.IconLabel
import io.github.opensudokuce.ui.control.SudokuIcons
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import opensudoku.shared.generated.resources.Res
import opensudoku.shared.generated.resources.folder_already_exists
import opensudoku.shared.generated.resources.folder_number
import opensudoku.shared.generated.resources.new_folder
import opensudoku.shared.generated.resources.folder_name
import opensudoku.shared.generated.resources.target_folder_defined_in_file
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource
import org.jetbrains.compose.resources.pluralStringResource
import io.github.opensudokuce.backup.UnreadableBackupException
import io.github.opensudokuce.game.FolderInfo
import io.github.opensudokuce.game.io.ImportFile
import io.github.opensudokuce.game.io.ListPuzzleImportSource
import io.github.opensudokuce.game.io.PuzzleImportSource
import io.github.opensudokuce.game.io.SudokuImportExport
import io.github.opensudokuce.gui.settings.ImportStrategy
import io.github.opensudokuce.platform.PlatformDocumentPicker
import io.github.opensudokuce.platform.rememberDocumentPicker
import io.github.opensudokuce.theme.ThemeSharing
import io.github.opensudokuce.ui.common.localizedImportStrategySummary
import io.github.opensudokuce.ui.common.localizedImportStrategyTitle
import io.github.opensudokuce.ui.common.verticalScrollWithIndicator
import io.github.opensudokuce.ui.theme.LocalSudokuColors
import io.github.opensudokuce.ui.theme.getContrastingContentColor
import io.github.opensudokuce.ui.tv.remoteTextField
import opensudoku.shared.generated.resources.analyzing_puzzles
import opensudoku.shared.generated.resources.backup_from_newer_version
import opensudoku.shared.generated.resources.cancel
import opensudoku.shared.generated.resources.change_file
import opensudoku.shared.generated.resources.create_new_folder_option
import opensudoku.shared.generated.resources.file_is_a_theme
import opensudoku.shared.generated.resources.file_is_not_a_backup
import opensudoku.shared.generated.resources.from_clipboard
import opensudoku.shared.generated.resources.from_file
import opensudoku.shared.generated.resources.import_puzzles
import opensudoku.shared.generated.resources.no_puzzles_in_file
import opensudoku.shared.generated.resources.paste
import opensudoku.shared.generated.resources.paste_puzzle_data_here
import opensudoku.shared.generated.resources.select_file
import opensudoku.shared.generated.resources.target_folder
import opensudoku.shared.generated.resources.unknown_import_error
import opensudoku.shared.generated.resources.file_size_kilobytes
import opensudoku.shared.generated.resources.file_size_label
import opensudoku.shared.generated.resources.file_size_megabytes
import opensudoku.shared.generated.resources.found_puzzles_count
import opensudoku.shared.generated.resources.import_button_count
import opensudoku.shared.generated.resources.selected_file
import opensudoku.shared.generated.resources.import_strategy_label

enum class ImportSourceTab { FROM_CLIPBOARD, FROM_FILE }

private const val CREATE_NEW_FOLDER_ID = -1L
private const val FOLDER_DEFINED_IN_FILE_ID = -2L

/** The message for a file that could not be imported. */
internal fun importErrorMessage(error: Throwable): StringResource = when {
    error !is UnreadableBackupException -> Res.string.unknown_import_error
    error.isNewer -> Res.string.backup_from_newer_version
    else -> Res.string.file_is_not_a_backup
}

@Composable
fun ImportPuzzlesDialog(
    folders: List<FolderInfo>,
    initialFolderId: Long? = null,
    currentStrategy: ImportStrategy = ImportStrategy.NO_DUPLICATES,
    onDismiss: () -> Unit,
    documentPicker: PlatformDocumentPicker = rememberDocumentPicker(),
    openFile: (ImportFile) -> PuzzleImportSource?,
    onImport: (targetFolderId: Long?, newFolderName: String?, folderDisplayName: String, puzzles: PuzzleImportSource, strategy: ImportStrategy) -> Unit
) {
    val colors = LocalSudokuColors.current
    val clipboardManager = LocalClipboardManager.current
    val folderDefinedInFileLabel = stringResource(Res.string.target_folder_defined_in_file)

    var activeTab by remember { mutableStateOf(ImportSourceTab.FROM_CLIPBOARD) }
    var selectedStrategy by remember(currentStrategy) { mutableStateOf(currentStrategy) }

    var selectedFolderId by remember(folders, initialFolderId) {
        val defaultId = initialFolderId ?: folders.firstOrNull()?.id ?: CREATE_NEW_FOLDER_ID
        mutableStateOf(defaultId)
    }

    var newFolderName by remember { mutableStateOf("") }
    var showFolderDropdown by remember { mutableStateOf(false) }

    var inputText by remember { mutableStateOf("") }
    var selectedFile by remember { mutableStateOf<ImportFile?>(null) }
    var isCopyingFile by remember { mutableStateOf(false) }

    var isScanning by remember { mutableStateOf(false) }
    var puzzleSource by remember { mutableStateOf<PuzzleImportSource?>(null) }
    var fileError by remember { mutableStateOf<StringResource?>(null) }

    // Files are scanned in a streaming pass for the count only; their puzzles are read again while importing.
    LaunchedEffect(activeTab, inputText, selectedFile) {
        val file = selectedFile
        val text = inputText.trim()
        fileError = null
        if (activeTab == ImportSourceTab.FROM_FILE && file == null || activeTab == ImportSourceTab.FROM_CLIPBOARD && text.isEmpty()) {
            puzzleSource = null
            isScanning = false
            return@LaunchedEffect
        }
        isScanning = true
        puzzleSource = withContext(Dispatchers.Default) {
            try {
                if (activeTab == ImportSourceTab.FROM_FILE && file != null) {
                    openFile(file).also {
                        if (it?.puzzleCount == 0) {
                            fileError = if (ThemeSharing.isTheme(file)) Res.string.file_is_a_theme else Res.string.no_puzzles_in_file
                        }
                    }
                } else {
                    ListPuzzleImportSource(SudokuImportExport.parse(text))
                }
            } catch (e: Exception) {
                if (activeTab == ImportSourceTab.FROM_FILE) fileError = importErrorMessage(e)
                null
            }
        }
        isScanning = false
    }

    val isParsing = isScanning || isCopyingFile
    val puzzleCount = puzzleSource?.puzzleCount ?: 0
    val hasFolderNames = activeTab == ImportSourceTab.FROM_FILE && puzzleSource?.hasFolderNames == true

    // Runs for every loaded file: picking one selects a folder by the name of the file, even if the file has its own folders.
    LaunchedEffect(puzzleSource) {
        if (hasFolderNames) {
            selectedFolderId = FOLDER_DEFINED_IN_FILE_ID
        } else if (selectedFolderId == FOLDER_DEFINED_IN_FILE_ID) {
            selectedFolderId = initialFolderId ?: folders.firstOrNull()?.id ?: CREATE_NEW_FOLDER_ID
        }
    }

    val isFolderDefinedInFile = selectedFolderId == FOLDER_DEFINED_IN_FILE_ID
    val isCreatingNewFolder = selectedFolderId == CREATE_NEW_FOLDER_ID
    val selectedFolder = folders.firstOrNull { it.id == selectedFolderId }
    val effectiveDisplayName = when {
        isFolderDefinedInFile -> stringResource(Res.string.target_folder_defined_in_file)
        isCreatingNewFolder -> if (newFolderName.isNotBlank()) newFolderName.trim() else stringResource(Res.string.new_folder)
        else -> selectedFolder?.name ?: stringResource(Res.string.folder_number, selectedFolderId)
    }

    val trimmedNewName = newFolderName.trim()
    val isDuplicateName = isCreatingNewFolder && folders.any { it.name.equals(trimmedNewName, ignoreCase = true) }
    val isNewNameBlank = isCreatingNewFolder && trimmedNewName.isEmpty()

    val isTargetFolderValid = when {
        isFolderDefinedInFile -> true
        isCreatingNewFolder -> !isNewNameBlank && !isDuplicateName
        else -> folders.any { it.id == selectedFolderId }
    }

    val canConfirm = puzzleCount > 0 && !isParsing && isTargetFolderValid

    fun pickFile() {
        documentPicker.pickDocument(onCopying = { isCopyingFile = true }) { file ->
            isCopyingFile = false
            if (file != null && file.sizeBytes > 0L) {
                selectedFile = file
                val fileName = file.fileName

                val suggestedName = SudokuImportExport.suggestFolderNameFromFileName(fileName)
                val matching = folders.firstOrNull { it.name.equals(suggestedName, ignoreCase = true) }
                val existingNames = folders.map { it.name }
                if (matching != null) {
                    selectedFolderId = matching.id
                    newFolderName = SudokuImportExport.suggestUniqueFolderName(suggestedName, existingNames)
                } else {
                    selectedFolderId = CREATE_NEW_FOLDER_ID
                    newFolderName = suggestedName
                }
            }
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(stringResource(Res.string.import_puzzles), fontWeight = FontWeight.Bold)
        },
        text = {
            Column(modifier = Modifier.fillMaxWidth().verticalScrollWithIndicator()) {
                // Top Tab Selector (From Clipboard / From File)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(8.dp))
                        .background(colors.keypadButtonBackground)
                        .padding(3.dp),
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    val isClipboard = activeTab == ImportSourceTab.FROM_CLIPBOARD
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(6.dp))
                            .background(if (isClipboard) colors.activeModeBackground else colors.keypadButtonBackground)
                            .clickable {
                                activeTab = ImportSourceTab.FROM_CLIPBOARD
                            }
                            .padding(vertical = 8.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = stringResource(Res.string.from_clipboard),
                            fontSize = 13.sp,
                            fontWeight = if (isClipboard) FontWeight.Bold else FontWeight.Normal,
                            color = if (isClipboard) getContrastingContentColor(colors.activeModeBackground) else colors.keypadButtonContent
                        )
                    }

                    val isFile = activeTab == ImportSourceTab.FROM_FILE
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(6.dp))
                            .background(if (isFile) colors.activeModeBackground else colors.keypadButtonBackground)
                            .clickable {
                                activeTab = ImportSourceTab.FROM_FILE
                                if (selectedFile == null) {
                                    pickFile()
                                }
                            }
                            .padding(vertical = 8.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = stringResource(Res.string.from_file),
                            fontSize = 13.sp,
                            fontWeight = if (isFile) FontWeight.Bold else FontWeight.Normal,
                            color = if (isFile) getContrastingContentColor(colors.activeModeBackground) else colors.keypadButtonContent
                        )
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                if (activeTab == ImportSourceTab.FROM_CLIPBOARD) {
                    // Clipboard Tab Content
                    OutlinedTextField(
                        value = inputText,
                        onValueChange = { inputText = it },
                        placeholder = { Text(stringResource(Res.string.paste_puzzle_data_here), fontSize = 13.sp) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .remoteTextField()
                            .height(110.dp),
                        maxLines = 5
                    )

                    Spacer(modifier = Modifier.height(8.dp))

                    OutlinedButton(
                        onClick = {
                            val clipText = clipboardManager.getText()?.text.orEmpty().trim()
                            if (clipText.isNotBlank()) {
                                inputText = clipText
                            }
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        IconLabel(icon = SudokuIcons.Paste, text = stringResource(Res.string.paste), fontSize = 13.sp)
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    // Target Folder Selection
                    Text(
                        text = stringResource(Res.string.target_folder),
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = colors.keypadButtonContent
                    )
                    Spacer(modifier = Modifier.height(4.dp))

                    Box(modifier = Modifier.fillMaxWidth()) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(6.dp))
                                .background(colors.keypadButtonBackground)
                                .clickable { showFolderDropdown = true }
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = when {
                                    isFolderDefinedInFile -> "<${stringResource(Res.string.target_folder_defined_in_file)}>"
                                    isCreatingNewFolder -> "<${stringResource(Res.string.create_new_folder_option)}>"
                                    else -> selectedFolder?.name ?: stringResource(Res.string.folder_number, selectedFolderId)
                                },
                                fontSize = 14.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = if (isFolderDefinedInFile || isCreatingNewFolder) colors.activeModeBackground else colors.keypadButtonContent
                            )
                            Text("▾", fontSize = 14.sp, color = colors.keypadButtonContent)
                        }

                        DropdownMenu(
                            expanded = showFolderDropdown,
                            onDismissRequest = { showFolderDropdown = false },
                            modifier = Modifier.fillMaxWidth(0.75f),
                            maxHeight = 280.dp
                        ) {
                            if (hasFolderNames) {
                                DropdownMenuItem(
                                    text = {
                                        Text(
                                            text = "<${stringResource(Res.string.target_folder_defined_in_file)}>",
                                            fontWeight = FontWeight.Bold,
                                            color = colors.activeModeBackground
                                        )
                                    },
                                    onClick = {
                                        selectedFolderId = FOLDER_DEFINED_IN_FILE_ID
                                        showFolderDropdown = false
                                    }
                                )
                            }
                            DropdownMenuItem(
                                text = {
                                    Text(
                                        text = "<${stringResource(Res.string.create_new_folder_option)}>",
                                        fontWeight = FontWeight.Bold,
                                        color = colors.activeModeBackground
                                    )
                                },
                                onClick = {
                                    selectedFolderId = CREATE_NEW_FOLDER_ID
                                    showFolderDropdown = false
                                }
                            )
                            if (folders.isNotEmpty()) {
                                HorizontalDivider(
                                    modifier = Modifier.padding(horizontal = 8.dp),
                                    color = colors.keypadButtonContent.copy(alpha = 0.12f)
                                )
                                for (folder in folders) {
                                    DropdownMenuItem(
                                        text = {
                                            Text(
                                                text = folder.name,
                                                fontWeight = if (folder.id == selectedFolderId) FontWeight.Bold else FontWeight.Normal
                                            )
                                        },
                                        onClick = {
                                            selectedFolderId = folder.id
                                            showFolderDropdown = false
                                        }
                                    )
                                }
                            }
                        }
                    }

                    if (isCreatingNewFolder) {
                        Spacer(modifier = Modifier.height(6.dp))
                        OutlinedTextField(
                            value = newFolderName,
                            onValueChange = { newFolderName = it },
                            label = { Text(stringResource(Res.string.folder_name)) },
                            singleLine = true,
                            isError = isDuplicateName,
                            modifier = Modifier.fillMaxWidth().remoteTextField()
                        )
                        if (isDuplicateName) {
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = stringResource(Res.string.folder_already_exists),
                                fontSize = 11.sp,
                                color = colors.textInvalid
                            )
                        }
                    }
                } else {
                    // File Tab Content
                    if (selectedFile != null) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(8.dp))
                                .background(colors.keypadButtonBackground)
                                .padding(12.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    IconLabel(
                                        icon = SudokuIcons.File,
                                        text = selectedFile?.fileName ?: stringResource(Res.string.selected_file),
                                        fontSize = 14.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = colors.keypadButtonContent
                                    )
                                    val sizeKb = ((selectedFile?.sizeBytes ?: 0L) / 1024).toInt()
                                    val sizeStr = if (sizeKb > 1024) {
                                        stringResource(Res.string.file_size_megabytes, sizeKb / 1024)
                                    } else {
                                        stringResource(Res.string.file_size_kilobytes, sizeKb)
                                    }
                                    Text(
                                        text = stringResource(Res.string.file_size_label, sizeStr),
                                        fontSize = 12.sp,
                                        color = colors.keypadButtonContent.copy(alpha = 0.7f)
                                    )
                                }
                                TextButton(onClick = { pickFile() }) {
                                    Text(stringResource(Res.string.change_file), color = colors.activeModeBackground, fontSize = 12.sp)
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(10.dp))

                        // Target Folder Selection for File
                        Text(
                            text = stringResource(Res.string.target_folder),
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = colors.keypadButtonContent
                        )
                        Spacer(modifier = Modifier.height(4.dp))

                        Box(modifier = Modifier.fillMaxWidth()) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(6.dp))
                                    .background(colors.keypadButtonBackground)
                                    .clickable { showFolderDropdown = true }
                                    .padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = when {
                                        isFolderDefinedInFile -> "<${stringResource(Res.string.target_folder_defined_in_file)}>"
                                        isCreatingNewFolder -> "<${stringResource(Res.string.create_new_folder_option)}>"
                                        else -> selectedFolder?.name ?: stringResource(Res.string.folder_number, selectedFolderId)
                                    },
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = if (isFolderDefinedInFile || isCreatingNewFolder) colors.activeModeBackground else colors.keypadButtonContent
                                )
                                Text("▾", fontSize = 14.sp, color = colors.keypadButtonContent)
                            }

                            DropdownMenu(
                                expanded = showFolderDropdown,
                                onDismissRequest = { showFolderDropdown = false },
                                modifier = Modifier.fillMaxWidth(0.75f),
                                maxHeight = 280.dp
                            ) {
                                if (hasFolderNames) {
                                    DropdownMenuItem(
                                        text = {
                                            Text(
                                                text = "<${stringResource(Res.string.target_folder_defined_in_file)}>",
                                                fontWeight = FontWeight.Bold,
                                                color = colors.activeModeBackground
                                            )
                                        },
                                        onClick = {
                                            selectedFolderId = FOLDER_DEFINED_IN_FILE_ID
                                            showFolderDropdown = false
                                        }
                                    )
                                }
                                DropdownMenuItem(
                                    text = {
                                        Text(
                                            text = "<${stringResource(Res.string.create_new_folder_option)}>",
                                            fontWeight = FontWeight.Bold,
                                            color = colors.activeModeBackground
                                        )
                                    },
                                    onClick = {
                                        selectedFolderId = CREATE_NEW_FOLDER_ID
                                        showFolderDropdown = false
                                    }
                                )
                                if (folders.isNotEmpty()) {
                                    HorizontalDivider(
                                        modifier = Modifier.padding(horizontal = 8.dp),
                                        color = colors.keypadButtonContent.copy(alpha = 0.12f)
                                    )
                                    for (folder in folders) {
                                        DropdownMenuItem(
                                            text = {
                                                Text(
                                                    text = folder.name,
                                                    fontWeight = if (folder.id == selectedFolderId) FontWeight.Bold else FontWeight.Normal
                                                )
                                            },
                                            onClick = {
                                                selectedFolderId = folder.id
                                                showFolderDropdown = false
                                            }
                                        )
                                    }
                                }
                            }
                        }

                        if (isCreatingNewFolder) {
                            Spacer(modifier = Modifier.height(6.dp))
                            OutlinedTextField(
                                value = newFolderName,
                                onValueChange = { newFolderName = it },
                                label = { Text(stringResource(Res.string.folder_name)) },
                                singleLine = true,
                                isError = isDuplicateName,
                                modifier = Modifier.fillMaxWidth().remoteTextField()
                            )
                            if (isDuplicateName) {
                                Spacer(modifier = Modifier.height(2.dp))
                                Text(
                                    text = stringResource(Res.string.folder_already_exists),
                                    fontSize = 11.sp,
                                    color = colors.textInvalid
                                )
                            }
                        }
                    } else {
                        OutlinedButton(
                            onClick = { pickFile() },
                            modifier = Modifier.fillMaxWidth().padding(vertical = 12.dp)
                        ) {
                            IconLabel(icon = SudokuIcons.Folder, text = stringResource(Res.string.select_file), fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
                        }
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                // Import Strategy Selector (ALWAYS present for both Clipboard and File tabs)
                ImportStrategySelector(
                    selectedStrategy = selectedStrategy,
                    onStrategySelected = { selectedStrategy = it },
                    modifier = Modifier.fillMaxWidth()
                )

                // Status indication
                if (isParsing) {
                    Spacer(modifier = Modifier.height(10.dp))
                    LinearProgressIndicator(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(4.dp),
                        color = colors.activeModeBackground,
                        trackColor = colors.keypadButtonBackground
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = stringResource(Res.string.analyzing_puzzles),
                        fontSize = 12.sp,
                        color = colors.keypadButtonContent.copy(alpha = 0.7f)
                    )
                } else if (puzzleCount > 0) {
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = pluralStringResource(
                            Res.plurals.found_puzzles_count,
                            puzzleCount,
                            puzzleCount
                        ),
                        fontWeight = FontWeight.Bold,
                        fontSize = 13.sp,
                        color = colors.activeModeBackground
                    )
                } else {
                    fileError?.let { error ->
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(text = stringResource(error), fontSize = 13.sp, color = colors.textInvalid)
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val source = puzzleSource
                    if (canConfirm && source != null) {
                        if (isFolderDefinedInFile) {
                            onImport(null, null, folderDefinedInFileLabel, source, selectedStrategy)
                        } else if (isCreatingNewFolder) {
                            onImport(null, trimmedNewName, trimmedNewName, source, selectedStrategy)
                        } else {
                            onImport(selectedFolderId, null, effectiveDisplayName, source, selectedStrategy)
                        }
                    }
                },
                enabled = canConfirm,
                colors = ButtonDefaults.buttonColors(
                    containerColor = colors.activeModeBackground,
                    contentColor = getContrastingContentColor(colors.activeModeBackground)
                )
            ) {
                Text(
                    if (isParsing) stringResource(Res.string.analyzing_puzzles)
                    else stringResource(Res.string.import_button_count, puzzleCount)
                )
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(Res.string.cancel))
            }
        }
    )
}

@Composable
fun ImportStrategySelector(
    selectedStrategy: ImportStrategy,
    onStrategySelected: (ImportStrategy) -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = LocalSudokuColors.current
    var showDropdown by remember { mutableStateOf(false) }

    Box(modifier = modifier) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(6.dp))
                .background(colors.keypadButtonBackground)
                .clickable { showDropdown = true }
                .padding(horizontal = 12.dp, vertical = 8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = stringResource(Res.string.import_strategy_label, localizedImportStrategyTitle(selectedStrategy)),
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = colors.keypadButtonContent
                )
                Text("▾", fontSize = 13.sp, color = colors.keypadButtonContent)
            }
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = localizedImportStrategySummary(selectedStrategy),
                fontSize = 11.sp,
                color = colors.keypadButtonContent.copy(alpha = 0.7f)
            )
        }

        DropdownMenu(
            expanded = showDropdown,
            onDismissRequest = { showDropdown = false },
            modifier = Modifier.fillMaxWidth(0.85f)
        ) {
            for ((index, strategy) in ImportStrategy.entries.withIndex()) {
                if (index > 0) {
                    HorizontalDivider(
                        modifier = Modifier.padding(horizontal = 8.dp),
                        color = colors.keypadButtonContent.copy(alpha = 0.12f)
                    )
                }
                DropdownMenuItem(
                    text = {
                        Column(modifier = Modifier.padding(vertical = 2.dp)) {
                            Text(
                                text = localizedImportStrategyTitle(strategy),
                                fontWeight = FontWeight.Bold,
                                fontSize = 13.sp,
                                color = if (strategy == selectedStrategy) colors.activeModeBackground else colors.keypadButtonContent
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = localizedImportStrategySummary(strategy),
                                fontSize = 11.sp,
                                color = colors.keypadButtonContent.copy(alpha = 0.7f)
                            )
                        }
                    },
                    onClick = {
                        onStrategySelected(strategy)
                        showDropdown = false
                    }
                )
            }
        }
    }
}
