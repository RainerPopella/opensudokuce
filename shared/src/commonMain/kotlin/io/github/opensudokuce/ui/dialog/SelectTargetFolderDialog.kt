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
import io.github.opensudokuce.ui.common.verticalScrollWithIndicator
import io.github.opensudokuce.ui.common.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import opensudoku.shared.generated.resources.Res
import opensudoku.shared.generated.resources.cancel
import opensudoku.shared.generated.resources.folder_already_exists
import opensudoku.shared.generated.resources.folder_name
import opensudoku.shared.generated.resources.import_puzzles_count
import opensudoku.shared.generated.resources.import_puzzles_from_file
import opensudoku.shared.generated.resources.select_target_folder
import opensudoku.shared.generated.resources.target_folder_defined_in_file
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource
import io.github.opensudokuce.game.FolderInfo
import io.github.opensudokuce.game.io.SudokuImportExport
import io.github.opensudokuce.gui.settings.ImportStrategy
import io.github.opensudokuce.ui.theme.LocalSudokuColors
import io.github.opensudokuce.ui.theme.getContrastingContentColor
import io.github.opensudokuce.ui.tv.remoteTextField
import opensudoku.shared.generated.resources.create_new_folder_option
import opensudoku.shared.generated.resources.target_folder
import opensudoku.shared.generated.resources.folder_number
import opensudoku.shared.generated.resources.new_folder
import opensudoku.shared.generated.resources.import_button_count

private const val CREATE_NEW_FOLDER_ID = -1L
private const val FOLDER_DEFINED_IN_FILE_ID = -2L

@Composable
fun SelectTargetFolderDialog(
    folders: List<FolderInfo>,
    fileName: String?,
    puzzleCount: Int,
    hasFolderNames: Boolean = false,
    currentStrategy: ImportStrategy = ImportStrategy.NO_DUPLICATES,
    onDismiss: () -> Unit,
    onConfirm: (targetFolderId: Long?, newFolderName: String?, folderDisplayName: String, strategy: ImportStrategy) -> Unit
) {
    val colors = LocalSudokuColors.current
    val folderDefinedInFileLabel = stringResource(Res.string.target_folder_defined_in_file)

    var selectedStrategy by remember(currentStrategy) { mutableStateOf(currentStrategy) }

    val defaultSuggestedName = remember(fileName) {
        SudokuImportExport.suggestFolderNameFromFileName(fileName)
    }

    val matchingFolder = remember(folders, defaultSuggestedName) {
        folders.firstOrNull { it.name.equals(defaultSuggestedName, ignoreCase = true) }
    }

    val existingFolderNames = remember(folders) { folders.map { it.name } }

    val suggestedUniqueNewName = remember(folders, defaultSuggestedName) {
        SudokuImportExport.suggestUniqueFolderName(defaultSuggestedName, existingFolderNames)
    }

    var selectedFolderId by remember(folders, matchingFolder, hasFolderNames) {
        val initialId = if (hasFolderNames) {
            FOLDER_DEFINED_IN_FILE_ID
        } else {
            matchingFolder?.id ?: folders.firstOrNull()?.id ?: CREATE_NEW_FOLDER_ID
        }
        mutableStateOf(initialId)
    }

    var newFolderName by remember(suggestedUniqueNewName) {
        mutableStateOf(suggestedUniqueNewName)
    }

    var showFolderDropdown by remember { mutableStateOf(false) }

    val isFolderDefinedInFile = selectedFolderId == FOLDER_DEFINED_IN_FILE_ID
    val isCreatingNewFolder = selectedFolderId == CREATE_NEW_FOLDER_ID
    val trimmedNewName = newFolderName.trim()
    val isDuplicateName = isCreatingNewFolder && folders.any { it.name.equals(trimmedNewName, ignoreCase = true) }
    val isNewNameBlank = isCreatingNewFolder && trimmedNewName.isEmpty()

    val canConfirm = when {
        isFolderDefinedInFile -> true
        isCreatingNewFolder -> !isNewNameBlank && !isDuplicateName
        else -> folders.any { it.id == selectedFolderId }
    }

    val selectedFolder = folders.firstOrNull { it.id == selectedFolderId }
    val selectedFolderName = when {
        isFolderDefinedInFile -> stringResource(Res.string.target_folder_defined_in_file)
        isCreatingNewFolder -> if (trimmedNewName.isNotEmpty()) trimmedNewName else stringResource(Res.string.new_folder)
        else -> selectedFolder?.name ?: stringResource(Res.string.folder_number, selectedFolderId)
    }

    val titleText = stringResource(Res.string.select_target_folder)
    val cancelText = stringResource(Res.string.cancel)
    val folderNameLabel = stringResource(Res.string.folder_name)
    val folderAlreadyExistsText = stringResource(Res.string.folder_already_exists)

    val subtitleText = if (!fileName.isNullOrBlank()) {
        pluralStringResource(Res.plurals.import_puzzles_from_file, puzzleCount, puzzleCount, fileName)
    } else {
        pluralStringResource(Res.plurals.import_puzzles_count, puzzleCount, puzzleCount)
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(titleText, fontWeight = FontWeight.Bold)
        },
        text = {
            Column(modifier = Modifier.fillMaxWidth().verticalScrollWithIndicator()) {
                Text(
                    text = subtitleText,
                    fontSize = 13.sp,
                    color = colors.keypadButtonContent.copy(alpha = 0.8f)
                )

                Spacer(modifier = Modifier.height(14.dp))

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
                                else -> selectedFolderName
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
                        label = { Text(folderNameLabel) },
                        singleLine = true,
                        isError = isDuplicateName,
                        modifier = Modifier.fillMaxWidth().remoteTextField()
                    )
                    if (isDuplicateName) {
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = folderAlreadyExistsText,
                            fontSize = 11.sp,
                            color = colors.textInvalid
                        )
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                ImportStrategySelector(
                    selectedStrategy = selectedStrategy,
                    onStrategySelected = { selectedStrategy = it },
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (canConfirm) {
                        if (isFolderDefinedInFile) {
                            onConfirm(null, null, folderDefinedInFileLabel, selectedStrategy)
                        } else if (isCreatingNewFolder) {
                            onConfirm(null, trimmedNewName, trimmedNewName, selectedStrategy)
                        } else {
                            onConfirm(selectedFolderId, null, selectedFolderName, selectedStrategy)
                        }
                    }
                },
                enabled = canConfirm,
                colors = ButtonDefaults.buttonColors(
                    containerColor = colors.activeModeBackground,
                    contentColor = getContrastingContentColor(colors.activeModeBackground)
                )
            ) {
                Text(stringResource(Res.string.import_button_count, puzzleCount))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(cancelText)
            }
        }
    )
}
