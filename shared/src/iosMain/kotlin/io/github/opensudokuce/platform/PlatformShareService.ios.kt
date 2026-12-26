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

package io.github.opensudokuce.platform

import io.github.opensudokuce.ui.common.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import io.github.opensudokuce.ui.control.SudokuIcons
import kotlinx.cinterop.BetaInteropApi
import kotlinx.cinterop.ExperimentalForeignApi
import io.github.opensudokuce.ui.dialog.CopyFileContentRow
import io.github.opensudokuce.ui.dialog.ExportFileDialog
import io.github.opensudokuce.ui.dialog.ExportOptionRow
import io.github.opensudokuce.ui.dialog.FileExistsDialog
import io.github.opensudokuce.ui.dialog.SavingFileDialog
import opensudoku.shared.generated.resources.Res
import opensudoku.shared.generated.resources.copied_to_clipboard
import opensudoku.shared.generated.resources.export_complete
import opensudoku.shared.generated.resources.file_exists_choose_suffix_name
import opensudoku.shared.generated.resources.file_exists_in_folder
import opensudoku.shared.generated.resources.file_save_failed
import opensudoku.shared.generated.resources.file_saved
import opensudoku.shared.generated.resources.file_saved_to_folder
import opensudoku.shared.generated.resources.ok
import opensudoku.shared.generated.resources.save_to_files
import opensudoku.shared.generated.resources.save_to_files_summary
import opensudoku.shared.generated.resources.share_with_apps
import opensudoku.shared.generated.resources.share_with_apps_ios_summary
import org.jetbrains.compose.resources.getString
import org.jetbrains.compose.resources.stringResource
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import io.github.opensudokuce.ui.theme.LocalSudokuColors
import platform.Foundation.NSData
import platform.Foundation.NSDocumentDirectory
import platform.Foundation.NSFileManager
import platform.Foundation.NSHomeDirectory
import platform.Foundation.NSString
import platform.Foundation.NSTemporaryDirectory
import platform.Foundation.NSURL
import platform.Foundation.NSUTF8StringEncoding
import platform.Foundation.NSUserDefaults
import platform.Foundation.NSUserDomainMask
import platform.Foundation.create
import platform.Foundation.dataUsingEncoding
import platform.Foundation.dataWithContentsOfFile
import platform.Foundation.writeToFile
import platform.Foundation.writeToURL
import platform.UIKit.UIActivityViewController
import platform.UIKit.UIAdaptivePresentationControllerDelegateProtocol
import platform.UIKit.UIApplication
import platform.UIKit.UIDocumentPickerDelegateProtocol
import platform.UIKit.UIDocumentPickerViewController
import platform.UIKit.UIPresentationController
import platform.UIKit.UIViewController
import platform.UIKit.UIWindow
import platform.UIKit.popoverPresentationController
import platform. UIKit.presentationController
import platform.darwin.NSObject
import platform.darwin.dispatch_async
import platform.darwin.dispatch_get_main_queue

private const val BOOKMARKED_FOLDER_PREF_KEY = "opensudoku_ios_export_folder_bookmark"
private const val BOOKMARKED_FILES_PREF_KEY = "opensudoku_ios_export_file_bookmarks"

/** @property clipboardText the content, if it can be copied to the clipboard */
private data class IosExportTargetData(
    val fileName: String,
    val filePath: String,
    val clipboardText: String?
)

private const val MAX_CLIPBOARD_LENGTH = 500_000

/** Internal name of the main folder of iCloud Drive. */
private const val ICLOUD_DRIVE = "com~apple~CloudDocs"

private data class StashedExistingFile(
    val originalUrl: NSURL,
    val originalPath: String,
    val backupPath: String,
    val hasSecurityScope: Boolean
)

/** What the user is told after an export. Only a file that was saved gets the title about a finished export. */
private data class IosExportMessage(val text: String, val isFileSaved: Boolean)

private data class IosSaveConflictData(
    val pickedUrl: NSURL,
    val pickedFileName: String,
    /** Null when the folder has no name that the user knows. */
    val folderName: String?,
    val suffixedFileName: String,
    val matchingStash: StashedExistingFile
)

private class ExportDocumentPickerDelegate(
    private val onDocumentExported: (NSURL) -> Unit,
    private val onCancelled: () -> Unit
) : NSObject(), UIDocumentPickerDelegateProtocol, UIAdaptivePresentationControllerDelegateProtocol {

    private var completed = false

    override fun documentPicker(controller: UIDocumentPickerViewController, didPickDocumentsAtURLs: List<*>) {
        if (completed) return
        val url = didPickDocumentsAtURLs.firstOrNull() as? NSURL
        if (url != null) {
            completed = true
            onDocumentExported(url)
        } else {
             completed = true
            onCancelled()
        }
    }

    override fun documentPicker(controller: UIDocumentPickerViewController, didPickDocumentAtURL: NSURL) {
        if (completed) return
        completed = true
        onDocumentExported(didPickDocumentAtURL)
    }

    override fun documentPickerWasCancelled(controller: UIDocumentPickerViewController) {
        if (completed) return
        completed = true
        onCancelled()
    }

    override fun presentationControllerDidDismiss(presentationController: UIPresentationController) {
        if (completed) return
        completed = true
        onCancelled()
    }
}

private var activeExportPickerDelegate: ExportDocumentPickerDelegate? = null

class IosPlatformShareService(
    private val onExportFileReady: (fileName: String, filePath: String, clipboardText: String?) -> Unit
) : PlatformShareService {
    override fun shareText(text: String, title: String) {
        val items = listOf(text)
        dispatch_async(dispatch_get_main_queue()) {
            presentShareSheet(items, excludeSaveToFiles = false)
        }
    }

    override fun shareFile(fileName: String, content: String) {
        offer(fileName, content.takeIf { it.length <= MAX_CLIPBOARD_LENGTH }) { path -> writeTextFile(path, content) }
    }

    override fun shareBinaryFile(fileName: String, write: (path: String) -> Unit) = offer(fileName, null, write)

    private fun offer(fileName: String, clipboardText: String?, write: (path: String) -> Unit) {
        val filePath = NSTemporaryDirectory().trimEnd('/') + "/" + fileName
        write(filePath)
        dispatch_async(dispatch_get_main_queue()) {
            onExportFileReady(fileName, filePath, clipboardText)
        }
    }
}

@Composable
actual fun rememberShareService(): PlatformShareService {
    val clipboardManager = LocalClipboardManager.current
    val coroutineScope = rememberCoroutineScope()
    var exportTarget by remember { mutableStateOf<IosExportTargetData?>(null) }
    var saveConflictState by remember { mutableStateOf<IosSaveConflictData?>(null) }
    var isSavingFile by remember { mutableStateOf(false) }
    var statusMessage by remember { mutableStateOf<IosExportMessage?>(null) }

    LaunchedEffect(statusMessage) {
        if (statusMessage != null) {
            delay(2500)
            statusMessage = null
        }
    }

    if (isSavingFile) SavingFileDialog()

    if (statusMessage != null) {
        val msg = statusMessage!!
        val colors = LocalSudokuColors.current
        AlertDialog(
            onDismissRequest = { statusMessage = null },
            title = if (msg.isFileSaved) {
                {
                    Text(
                        text = stringResource(Res.string.export_complete),
                        fontWeight = FontWeight.Bold,
                        fontSize = 18.sp,
                        color = colors.uiText
                    )
                }
            } else null,
            text = {
                Text(
                    text = msg.text,
                    fontSize = 14.sp,
                    color = colors.uiText
                )
            },
            confirmButton = {
                TextButton(onClick = { statusMessage = null }) {
                    Text(
                        text = stringResource(Res.string.ok),
                        fontWeight = FontWeight.Bold,
                        color = colors.activeModeBackground
                    )
                }
            },
            containerColor = colors.surface
        )
    }

    saveConflictState?.let { conflict ->
        FileExistsDialog(
            message = if (conflict.folderName != null) {
                stringResource(Res.string.file_exists_in_folder, conflict.pickedFileName, conflict.folderName, conflict.suffixedFileName)
            } else {
                stringResource(Res.string.file_exists_choose_suffix_name, conflict.pickedFileName, conflict.suffixedFileName)
            },
            onAddSuffix = {
                saveConflictState = null
                isSavingFile = true
                coroutineScope.launch(Dispatchers.Default) {
                    val success = resolveConflictWithSuffix(conflict)
                    withContext(Dispatchers.Main) {
                        isSavingFile = false
                        statusMessage = if (success) {
                            fileSavedMessage(conflict.folderName, conflict.suffixedFileName)
                        } else {
                            IosExportMessage(getString(Res.string.file_save_failed, conflict.suffixedFileName), isFileSaved = false)
                        }
                    }
                }
            },
            onOverwrite = {
                saveConflictState = null
                isSavingFile = true
                coroutineScope.launch(Dispatchers.Default) {
                    discardStashedBackup(conflict.matchingStash)
                    saveExportedFileBookmark(conflict.pickedUrl)
                    withContext(Dispatchers.Main) {
                        isSavingFile = false
                        statusMessage = fileSavedMessage(conflict.folderName, conflict.pickedFileName)
                    }
                }
            },
            onCancel = {
                saveConflictState = null
                coroutineScope.launch(Dispatchers.Default) {
                    restoreStashedFile(conflict.matchingStash)
                }
            }
        )
    }

    exportTarget?.let { target ->
        ExportFileDialog(fileName = target.fileName, onDismiss = { exportTarget = null }) {
            ExportOptionRow(
                icon = SudokuIcons.Folder,
                title = stringResource(Res.string.save_to_files),
                subtitle = stringResource(Res.string.save_to_files_summary),
                onClick = {
                    exportTarget = null
                    coroutineScope.launch(Dispatchers.Default) {
                        val stashedFiles = stashExistingFilesForExport(target.fileName)
                        val initialDirUrl = resolveBookmarkedFolderUrl()
                        withContext(Dispatchers.Main) {
                            presentExportDocumentPicker(
                                sourceFilePath = target.filePath,
                                initialDirectoryUrl = initialDirUrl,
                                onDocumentExported = { pickedUrl ->
                                    coroutineScope.launch(Dispatchers.Default) {
                                        val conflict = processExportedDocumentResult(
                                            pickedUrl = pickedUrl,
                                            fallbackFileName = target.fileName,
                                            stashedFiles = stashedFiles
                                        )
                                        withContext(Dispatchers.Main) {
                                            if (conflict != null) {
                                                saveConflictState = conflict
                                            } else {
                                                val savedName = pickedUrl.lastPathComponent ?: target.fileName
                                                val folderPath = pickedUrl.URLByDeletingLastPathComponent?.path
                                                statusMessage = fileSavedMessage(folderPath?.let(::knownFolderName), savedName)
                                            }
                                        }
                                    }
                                },
                                onCancelled = {
                                    coroutineScope.launch(Dispatchers.Default) {
                                        stashedFiles.forEach { restoreStashedFile(it) }
                                    }
                                }
                            )
                        }
                    }
                }
            )

            ExportOptionRow(
                icon = SudokuIcons.Export,
                title = stringResource(Res.string.share_with_apps),
                subtitle = stringResource(Res.string.share_with_apps_ios_summary),
                onClick = {
                    exportTarget = null
                    val fileUrl = NSURL.fileURLWithPath(target.filePath)
                    dispatch_async(dispatch_get_main_queue()) {
                        presentShareSheet(listOf(fileUrl), excludeSaveToFiles = true)
                    }
                }
            )

            if (target.clipboardText != null) {
                CopyFileContentRow {
                    exportTarget = null
                    clipboardManager.setText(AnnotatedString(target.clipboardText))
                    coroutineScope.launch {
                        statusMessage = IosExportMessage("✓ " + getString(Res.string.copied_to_clipboard), isFileSaved = false)
                    }
                }
            }
        }
    }

    return remember {
        IosPlatformShareService { fileName, filePath, clipboardText ->
            exportTarget = IosExportTargetData(fileName, filePath, clipboardText)
        }
    }
}

private suspend fun fileSavedMessage(folderName: String?, fileName: String): IosExportMessage {
    val text = if (folderName != null) {
        getString(Res.string.file_saved_to_folder, folderName, fileName)
    } else {
        getString(Res.string.file_saved, fileName)
    }
    return IosExportMessage("✓ $text", isFileSaved = true)
}

/**
 * The name of the folder at [path], or null when the Files app shows it under another name, which the system does not tell:
 * "On My iPhone", iCloud Drive and the folders of apps.
 */
internal fun knownFolderName(path: String): String? {
    val names = path.split('/').filter { it.isNotBlank() }
    val name = names.lastOrNull() ?: return null
    val isAppFolder = name == "Documents" && names.getOrNull(names.size - 2) != ICLOUD_DRIVE &&
        names.getOrNull(names.size - 3) in setOf("Application", "Mobile Documents")
    return name.takeUnless { isAppFolder || it == "File Provider Storage" || it == ICLOUD_DRIVE }
}

@OptIn(BetaInteropApi::class)
private fun writeTextFile(filePath: String, text: String) {
    val data = NSString.create(string = text).dataUsingEncoding(NSUTF8StringEncoding)
    check(data?.writeToFile(filePath, atomically = true) == true) { "Cannot write $filePath" }
}

private fun buildNextSuffixedFileName(
    fileName: String,
    fileExists: (String) -> Boolean
): String {
    val dotIndex = fileName.lastIndexOf('.')
    val base = if (dotIndex > 0) fileName.substring(0, dotIndex) else fileName
    val ext = if (dotIndex > 0) fileName.substring(dotIndex) else ""
    var index = 1
    while (true) {
        val candidate = "$base ($index)$ext"
        if (!fileExists(candidate)) {
            return candidate
        }
        index++
    }
}

@OptIn(ExperimentalForeignApi::class)
private fun findLocalFileProviderDirectories(): List<String> {
    val dirs = mutableListOf<String>()
    try {
        val fileManager = NSFileManager.defaultManager
        val homeUrl = NSURL.fileURLWithPath(NSHomeDirectory())
        val containersUrl = homeUrl
            .URLByDeletingLastPathComponent
            ?.URLByDeletingLastPathComponent
            ?.URLByDeletingLastPathComponent
        val appGroupRootPath = containersUrl
            ?.URLByAppendingPathComponent("Shared/AppGroup")
            ?.path ?: return emptyList()

        if (!fileManager.fileExistsAtPath(appGroupRootPath)) {
            return emptyList()
        }
        val groupIds = fileManager.contentsOfDirectoryAtPath(appGroupRootPath, error = null)
            ?.mapNotNull { it as? String } ?: emptyList()

        for (groupId in groupIds) {
            val fpStoragePath = "$appGroupRootPath/$groupId/File Provider Storage"
            if (fileManager.fileExistsAtPath(fpStoragePath)) {
                dirs.add(fpStoragePath)
                val subEntries = fileManager.contentsOfDirectoryAtPath(fpStoragePath, error = null)
                    ?.mapNotNull { it as? String } ?: emptyList()
                for (sub in subEntries) {
                    if (!sub.startsWith(".")) {
                        dirs.add("$fpStoragePath/$sub")
                    }
                }
            }
        }
    } catch (_: Throwable) {
    }
    return dirs
}

/** Compares names or paths of files. URLs give them with separate accents ("i" and "´" instead of "í"), whatever they were made from. */
internal fun String?.isSameFileNameAs(other: String): Boolean = this != null && withComposedAccents() == other.withComposedAccents()

@OptIn(ExperimentalForeignApi::class)
private fun findExistingCandidateUrlsForFileName(fileName: String): List<NSURL> {
    val results = mutableListOf<NSURL>()
    val seenPaths = mutableSetOf<String>()
    val fileManager = NSFileManager.defaultManager

    fun addIfExists(url: NSURL?) {
        if (url == null) return
        val stdPath = url.URLByStandardizingPath?.path ?: url.path ?: return
        if (stdPath in seenPaths) return
        val hasAccess = url.startAccessingSecurityScopedResource()
        try {
            if (fileManager.fileExistsAtPath(stdPath)) {
                seenPaths.add(stdPath)
                results.add(url)
            }
        } finally {
            if (hasAccess) {
                url.stopAccessingSecurityScopedResource()
            }
        }
    }

    for (url in resolveBookmarkedFileUrls()) {
        if (url.lastPathComponent.isSameFileNameAs(fileName)) {
            addIfExists(url)
        }
        val sibling = url.URLByDeletingLastPathComponent?.URLByAppendingPathComponent(fileName)
        addIfExists(sibling)
    }

    resolveBookmarkedFolderUrl()?.let { folderUrl ->
        addIfExists(folderUrl.URLByAppendingPathComponent(fileName))
    }

    val docUrls = fileManager.URLsForDirectory(NSDocumentDirectory, inDomains = NSUserDomainMask)
    (docUrls.firstOrNull() as? NSURL)?.let { docDir ->
        addIfExists(docDir.URLByAppendingPathComponent(fileName))
    }

    for (dirPath in findLocalFileProviderDirectories()) {
        val candidatePath = if (dirPath.endsWith("/")) "$dirPath$fileName" else "$dirPath/$fileName"
        if (fileManager.fileExistsAtPath(candidatePath)) {
            addIfExists(NSURL.fileURLWithPath(candidatePath))
        }
    }

    return results
}

@OptIn(ExperimentalForeignApi::class)
private fun stashExistingFilesForExport(fileName: String): List<StashedExistingFile> {
    val stashed = mutableListOf<StashedExistingFile>()
    val fileManager = NSFileManager.defaultManager
    val tempDir = NSTemporaryDirectory().trimEnd('/')
    val candidates = findExistingCandidateUrlsForFileName(fileName)

    candidates.forEachIndexed { index, url ->
        val stdPath = url.URLByStandardizingPath?.path ?: url.path ?: return@forEachIndexed
        val hasAccess = url.startAccessingSecurityScopedResource()
        var keptAccess = false
        try {
            if (fileManager.fileExistsAtPath(stdPath)) {
                val backupPath = "$tempDir/.stash_${index}_$fileName"
                if (fileManager.fileExistsAtPath(backupPath)) {
                    fileManager.removeItemAtPath(backupPath, error = null)
                }
                val backupUrl = NSURL.fileURLWithPath(backupPath)
                val copied = fileManager.copyItemAtURL(url, toURL = backupUrl, error = null) ||
                    (NSData.dataWithContentsOfFile(stdPath)?.writeToFile(backupPath, atomically = true) == true)
                if (copied && fileManager.fileExistsAtPath(backupPath)) {
                    val removed = fileManager.removeItemAtURL(url, error = null)
                    if (removed && !fileManager.fileExistsAtPath(stdPath)) {
                        keptAccess = true
                        stashed.add(
                            StashedExistingFile(
                                originalUrl = url,
                                originalPath = stdPath,
                                backupPath = backupPath,
                                hasSecurityScope = hasAccess
                            )
                        )
                    } else {
                        fileManager.removeItemAtPath(backupPath, error = null)
                    }
                }
            }
        } catch (_: Throwable) {
        } finally {
            if (hasAccess && !keptAccess) {
                url.stopAccessingSecurityScopedResource()
            }
        }
    }

    return stashed
}

@OptIn(ExperimentalForeignApi::class)
private fun restoreStashedFile(stash: StashedExistingFile) {
    val fileManager = NSFileManager.defaultManager
    try {
        if (fileManager.fileExistsAtPath(stash.backupPath)) {
            if (fileManager.fileExistsAtPath(stash.originalPath)) {
                fileManager.removeItemAtURL(stash.originalUrl, error = null)
            }
            val backupUrl = NSURL.fileURLWithPath(stash.backupPath)
            val restored = fileManager.copyItemAtURL(backupUrl, toURL = stash.originalUrl, error = null)
            if (!restored) {
                NSData.dataWithContentsOfFile(stash.backupPath)?.writeToURL(stash.originalUrl, atomically = true)
            }
            fileManager.removeItemAtPath(stash.backupPath, error = null)
        }
    } catch (_: Throwable) {
    } finally {
        if (stash.hasSecurityScope) {
            stash.originalUrl.stopAccessingSecurityScopedResource()
        }
    }
}

@OptIn(ExperimentalForeignApi::class)
private fun discardStashedBackup(stash: StashedExistingFile) {
    try {
        val fileManager = NSFileManager.defaultManager
        if (fileManager.fileExistsAtPath(stash.backupPath)) {
            fileManager.removeItemAtPath(stash.backupPath, error = null)
        }
    } catch (_: Throwable) {
    } finally {
        if (stash.hasSecurityScope) {
            stash.originalUrl.stopAccessingSecurityScopedResource()
        }
    }
}

@OptIn(ExperimentalForeignApi::class)
private fun processExportedDocumentResult(
    pickedUrl: NSURL,
    fallbackFileName: String,
    stashedFiles: List<StashedExistingFile>
): IosSaveConflictData? {
    val pickedPath = pickedUrl.URLByStandardizingPath?.path ?: pickedUrl.path
    var matchingStash: StashedExistingFile? = null

    for (stash in stashedFiles) {
        if (pickedPath.isSameFileNameAs(stash.originalPath)) {
            matchingStash = stash
        } else {
            restoreStashedFile(stash)
        }
    }

    if (matchingStash == null) {
        saveExportedFileBookmark(pickedUrl)
        return null
    }

    val pickedFileName = pickedUrl.lastPathComponent ?: fallbackFileName
    val parentUrl = pickedUrl.URLByDeletingLastPathComponent
    val fileManager = NSFileManager.defaultManager

    val suffixedFileName = buildNextSuffixedFileName(pickedFileName) { candidateName ->
        val candidatePath = parentUrl?.URLByAppendingPathComponent(candidateName)?.path
        candidatePath != null && fileManager.fileExistsAtPath(candidatePath)
    }

    return IosSaveConflictData(
        pickedUrl = pickedUrl,
        pickedFileName = pickedFileName,
        folderName = parentUrl?.path?.let(::knownFolderName),
        suffixedFileName = suffixedFileName,
        matchingStash = matchingStash
    )
}

@OptIn(ExperimentalForeignApi::class)
private fun resolveConflictWithSuffix(conflict: IosSaveConflictData): Boolean {
    val fileManager = NSFileManager.defaultManager
    val parentUrl = conflict.pickedUrl.URLByDeletingLastPathComponent ?: run {
        restoreStashedFile(conflict.matchingStash)
        return false
    }
    val suffixedUrl = parentUrl.URLByAppendingPathComponent(conflict.suffixedFileName) ?: run {
        restoreStashedFile(conflict.matchingStash)
        return false
    }
    val hasPickedAccess = conflict.pickedUrl.startAccessingSecurityScopedResource()
    try {
        val suffixedPath = suffixedUrl.path
        if (suffixedPath != null && fileManager.fileExistsAtPath(suffixedPath)) {
            fileManager.removeItemAtURL(suffixedUrl, error = null)
        }
        val copied = fileManager.copyItemAtURL(conflict.pickedUrl, toURL = suffixedUrl, error = null) ||
            (conflict.pickedUrl.path?.let { NSData.dataWithContentsOfFile(it)?.writeToURL(suffixedUrl, atomically = true) } == true)
        restoreStashedFile(conflict.matchingStash)
        if (copied) {
            saveExportedFileBookmark(conflict.pickedUrl)
            saveExportedFileBookmark(suffixedUrl)
            return true
        }
        return false
    } catch (_: Throwable) {
        restoreStashedFile(conflict.matchingStash)
        return false
    } finally {
        if (hasPickedAccess) {
            conflict.pickedUrl.stopAccessingSecurityScopedResource()
        }
    }
}

@OptIn(ExperimentalForeignApi::class)
private fun saveExportedFileBookmark(fileUrl: NSURL) {
    val hasAccess = fileUrl.startAccessingSecurityScopedResource()
    try {
        val defaults = NSUserDefaults.standardUserDefaults
        val bookmarkData = fileUrl.bookmarkDataWithOptions(
            options = 0u,
            includingResourceValuesForKeys = null,
            relativeToURL = null,
            error = null
        )
        if (bookmarkData != null) {
            val existing = defaults.arrayForKey(BOOKMARKED_FILES_PREF_KEY)
                ?.mapNotNull { it as? NSData }
                ?.toMutableList() ?: mutableListOf()
            existing.add(0, bookmarkData)
            val trimmed = existing.take(25)
            defaults.setObject(trimmed, forKey = BOOKMARKED_FILES_PREF_KEY)
        }
        fileUrl.URLByDeletingLastPathComponent?.let { parentUrl ->
            val folderBookmark = parentUrl.bookmarkDataWithOptions(
                options = 0u,
                includingResourceValuesForKeys = null,
                relativeToURL = null,
                error = null
            )
            if (folderBookmark != null) {
                defaults.setObject(folderBookmark, forKey = BOOKMARKED_FOLDER_PREF_KEY)
            }
        }
    } catch (_: Throwable) {
    } finally {
        if (hasAccess) {
            fileUrl.stopAccessingSecurityScopedResource()
        }
    }
}

@OptIn(ExperimentalForeignApi::class)
private fun resolveBookmarkedFileUrls(): List<NSURL> {
    return try {
        val list = NSUserDefaults.standardUserDefaults.arrayForKey(BOOKMARKED_FILES_PREF_KEY)
            ?: return emptyList()
        list.mapNotNull { item ->
            val data = item as? NSData ?: return@mapNotNull null
            NSURL.URLByResolvingBookmarkData(
                bookmarkData = data,
                options = 0u,
                relativeToURL = null,
                bookmarkDataIsStale = null,
                error = null
            )
        }
    } catch (_: Throwable) {
        emptyList()
    }
}

@OptIn(ExperimentalForeignApi::class)
private fun resolveBookmarkedFolderUrl(): NSURL? {
    return try {
        val bookmarkData = NSUserDefaults.standardUserDefaults.dataForKey(BOOKMARKED_FOLDER_PREF_KEY)
            ?: return null
        val url = NSURL.URLByResolvingBookmarkData(
            bookmarkData = bookmarkData,
            options = 0u,
            relativeToURL = null,
            bookmarkDataIsStale = null,
            error = null
        ) ?: return null
        val hasAccess = url.startAccessingSecurityScopedResource()
        try {
            val path = url.path
            if (path != null && NSFileManager.defaultManager.fileExistsAtPath(path)) {
                url
            } else {
                null
            }
        } finally {
            if (hasAccess) {
                url.stopAccessingSecurityScopedResource()
            }
        }
    } catch (_: Throwable) {
        null
    }
}

@OptIn(ExperimentalForeignApi::class)
private fun presentExportDocumentPicker(
    sourceFilePath: String,
    initialDirectoryUrl: NSURL?,
    onDocumentExported: (NSURL) -> Unit,
    onCancelled: () -> Unit
) {
    val delegate = ExportDocumentPickerDelegate(
        onDocumentExported = { url ->
            activeExportPickerDelegate = null
            onDocumentExported(url)
        },
        onCancelled = {
            activeExportPickerDelegate = null
            onCancelled()
        }
    )
    activeExportPickerDelegate = delegate

    val sourceUrl = NSURL.fileURLWithPath(sourceFilePath)
    val picker = UIDocumentPickerViewController(forExportingURLs = listOf(sourceUrl), asCopy = true)
    picker.delegate = delegate
    picker.presentationController?.delegate = delegate
    if (initialDirectoryUrl != null) {
        picker.directoryURL = initialDirectoryUrl
    }

    val topController = getTopViewController()
    if (topController == null) {
        activeExportPickerDelegate = null
        onCancelled()
        return
    }
    picker.popoverPresentationController?.let { popover ->
        popover.sourceView = topController.view
        popover.sourceRect = topController.view.bounds
    }
    topController.presentViewController(picker, animated = true, completion = null)
}

@OptIn(ExperimentalForeignApi::class)
private fun presentShareSheet(items: List<*>, excludeSaveToFiles: Boolean) {
    val controller = UIActivityViewController(activityItems = items, applicationActivities = null)
    if (excludeSaveToFiles) {
        controller.excludedActivityTypes = listOf("com.apple.DocumentManagerUICore.SaveToFiles")
    }
    val topController = getTopViewController() ?: return
    controller.popoverPresentationController?.let { popover ->
        popover.sourceView = topController.view
        popover.sourceRect = topController.view.bounds
    }
    topController.presentViewController(controller, animated = true, completion = null)
}

private fun getTopViewController(): UIViewController? {
    val window = UIApplication.sharedApplication.windows.firstOrNull { (it as? UIWindow)?.isKeyWindow() == true } as? UIWindow
        ?: UIApplication.sharedApplication.keyWindow
    var top = window?.rootViewController
    while (top?.presentedViewController != null) {
        top = top.presentedViewController
    }
    return top
}
