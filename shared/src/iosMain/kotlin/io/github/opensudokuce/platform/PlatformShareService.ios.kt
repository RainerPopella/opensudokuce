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

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.cinterop.BetaInteropApi
import kotlinx.cinterop.ExperimentalForeignApi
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

private data class IosExportTargetData(
    val fileName: String,
    val filePath: String,
    val fileSize: Long
)

private data class StashedExistingFile(
    val originalUrl: NSURL,
    val originalPath: String,
    val backupPath: String,
    val hasSecurityScope: Boolean
)

private data class IosSaveConflictData(
    val pickedUrl: NSURL,
    val pickedFileName: String,
    val folderDisplayName: String,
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
    private val onExportFileReady: (fileName: String, filePath: String, fileSize: Long) -> Unit
) : PlatformShareService {
    override fun shareText(text: String, title: String) {
        val items = listOf(text)
        dispatch_async(dispatch_get_main_queue()) {
            presentShareSheet(items, excludeSaveToFiles = false)
        }
    }

    override fun shareFile(fileName: String, content: String) {
        shareStreamedFile(fileName) { out ->
            out.append(content)
        }
    }

    override fun shareStreamedFile(fileName: String, writer: (Appendable) -> Unit) {
        val tempDir = NSTemporaryDirectory()
        val filePath = if (tempDir.endsWith("/")) "$tempDir$fileName" else "$tempDir/$fileName"
        val fileSize = writeStreamedFile(filePath, writer)
        dispatch_async(dispatch_get_main_queue()) {
            onExportFileReady(fileName, filePath, fileSize)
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
    var statusMessage by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(statusMessage) {
        if (statusMessage != null) {
            delay(2500)
            statusMessage = null
        }
    }

    if (isSavingFile) {
        val colors = LocalSudokuColors.current
        AlertDialog(
            onDismissRequest = {},
            title = {
                Text(
                    text = "Saving File",
                    fontWeight = FontWeight.Bold,
                    fontSize = 18.sp,
                    color = colors.uiText
                )
            },
            text = {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(32.dp),
                        color = colors.activeModeBackground,
                        strokeWidth = 3.dp
                    )
                    Text(
                        text = "Saving export file, please wait…",
                        fontSize = 14.sp,
                        color = colors.uiText
                    )
                }
            },
            confirmButton = {},
            containerColor = colors.surface
        )
    }

    if (statusMessage != null) {
        val msg = statusMessage!!
        val colors = LocalSudokuColors.current
        AlertDialog(
            onDismissRequest = { statusMessage = null },
            title = {
                Text(
                    text = "Export Complete",
                    fontWeight = FontWeight.Bold,
                    fontSize = 18.sp,
                    color = colors.uiText
                )
            },
            text = {
                Text(
                    text = msg,
                    fontSize = 14.sp,
                    color = colors.uiText
                )
            },
            confirmButton = {
                TextButton(onClick = { statusMessage = null }) {
                    Text(
                        text = "OK",
                        fontWeight = FontWeight.Bold,
                        color = colors.activeModeBackground
                    )
                }
            },
            containerColor = colors.surface
        )
    }

    if (saveConflictState != null) {
        val conflict = saveConflictState!!
        val colors = LocalSudokuColors.current

        AlertDialog(
            onDismissRequest = {
                saveConflictState = null
                coroutineScope.launch(Dispatchers.Default) {
                    restoreStashedFile(conflict.matchingStash)
                }
            },
            title = {
                Text(
                    text = "File already exists",
                    fontWeight = FontWeight.Bold,
                    fontSize = 18.sp,
                    color = colors.uiText
                )
            },
            text = {
                Text(
                    text = "A file named \"${conflict.pickedFileName}\" already exists in \"${conflict.folderDisplayName}\".\n\nDo you want to overwrite it or save with a sequential suffix as \"${conflict.suffixedFileName}\"?",
                    fontSize = 14.sp,
                    color = colors.uiText
                )
            },
            confirmButton = {
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    TextButton(
                        onClick = {
                            saveConflictState = null
                            isSavingFile = true
                            coroutineScope.launch(Dispatchers.Default) {
                                val success = resolveConflictWithSuffix(conflict)
                                withContext(Dispatchers.Main) {
                                    isSavingFile = false
                                    statusMessage = if (success) {
                                        "✓ Saved to ${conflict.folderDisplayName}: ${conflict.suffixedFileName}"
                                    } else {
                                        "Failed to save ${conflict.suffixedFileName}"
                                    }
                                }
                            }
                        }
                    ) {
                        Text(
                            text = "Add Suffix",
                            fontWeight = FontWeight.SemiBold,
                            color = colors.activeModeBackground
                        )
                    }
                    TextButton(
                        onClick = {
                            saveConflictState = null
                            isSavingFile = true
                            coroutineScope.launch(Dispatchers.Default) {
                                discardStashedBackup(conflict.matchingStash)
                                saveExportedFileBookmark(conflict.pickedUrl)
                                withContext(Dispatchers.Main) {
                                    isSavingFile = false
                                    statusMessage = "✓ Saved to ${conflict.folderDisplayName}: ${conflict.pickedFileName}"
                                }
                            }
                        }
                    ) {
                        Text(
                            text = "Overwrite",
                            fontWeight = FontWeight.Bold,
                            color = colors.activeModeBackground
                        )
                    }
                }
            },
            dismissButton = {
                TextButton(
                    onClick = {
                        saveConflictState = null
                        coroutineScope.launch(Dispatchers.Default) {
                            restoreStashedFile(conflict.matchingStash)
                        }
                    }
                ) {
                    Text(
                        text = "Cancel",
                        fontWeight = FontWeight.SemiBold,
                        color = colors.keypadButtonContent
                    )
                }
            },
            containerColor = colors.surface
        )
    }

    if (exportTarget != null) {
        val target = exportTarget!!
        val colors = LocalSudokuColors.current

        AlertDialog(
            onDismissRequest = { exportTarget = null },
            title = {
                Text(
                    text = "Export: ${target.fileName}",
                    fontWeight = FontWeight.Bold,
                    fontSize = 18.sp,
                    color = colors.uiText
                )
            },
            text = {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    IosExportOptionRow(
                        icon = "📁",
                        title = "Save to Files...",
                        subtitle = "Save to Downloads, On My iPhone, or iCloud",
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
                                                        val folderName = pickedUrl.URLByDeletingLastPathComponent?.lastPathComponent
                                                            ?.takeIf { it.isNotBlank() } ?: "Files"
                                                        statusMessage = "✓ Saved to $folderName: $savedName"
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

                    IosExportOptionRow(
                        icon = "📤",
                        title = "Share with Apps",
                        subtitle = "Send via AirDrop, Mail, or Messages",
                        onClick = {
                            exportTarget = null
                            val fileUrl = NSURL.fileURLWithPath(target.filePath)
                            dispatch_async(dispatch_get_main_queue()) {
                                presentShareSheet(listOf(fileUrl), excludeSaveToFiles = true)
                            }
                        }
                    )

                    if (target.fileSize <= 500_000L) {
                        IosExportOptionRow(
                            icon = "📋",
                            title = "Copy to Clipboard",
                            subtitle = "Copy puzzle content to clipboard",
                            onClick = {
                                exportTarget = null
                                coroutineScope.launch(Dispatchers.Default) {
                                    val text = readUtf8FileText(target.filePath)
                                    withContext(Dispatchers.Main) {
                                        if (text != null) {
                                            clipboardManager.setText(AnnotatedString(text))
                                            statusMessage = "✓ Copied to clipboard"
                                        } else {
                                            statusMessage = "Content too large for clipboard"
                                        }
                                    }
                                }
                            }
                        )
                    }
                }
            },
            confirmButton = {},
            dismissButton = {
                TextButton(onClick = { exportTarget = null }) {
                    Text(
                        text = "Cancel",
                        fontWeight = FontWeight.SemiBold,
                        color = colors.activeModeBackground
                    )
                }
            },
            containerColor = colors.surface
        )
    }

    return remember {
        IosPlatformShareService { fileName, filePath, fileSize ->
            exportTarget = IosExportTargetData(fileName, filePath, fileSize)
        }
    }
}

@Composable
private fun IosExportOptionRow(
    icon: String,
    title: String,
    subtitle: String,
    onClick: () -> Unit
) {
    val colors = LocalSudokuColors.current

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(8.dp))
            .clickable(onClick = onClick)
            .padding(vertical = 8.dp, horizontal = 6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = icon,
            fontSize = 20.sp
        )
        Spacer(modifier = Modifier.width(12.dp))
        Column {
            Text(
                text = title,
                fontSize = 15.sp,
                fontWeight = FontWeight.SemiBold,
                color = colors.uiText
            )
            Text(
                text = subtitle,
                fontSize = 12.sp,
                color = colors.keypadButtonContent.copy(alpha = 0.7f)
            )
        }
    }
}

@OptIn(ExperimentalForeignApi::class, BetaInteropApi::class)
private fun readUtf8FileText(filePath: String): String? {
    val data = NSData.dataWithContentsOfFile(filePath) ?: return null
    val nsString = NSString.create(data = data, encoding = NSUTF8StringEncoding) ?: return null
    return nsString.toString()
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
        if (url.lastPathComponent == fileName) {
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
        if (pickedPath != null && stash.originalPath == pickedPath) {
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
    val folderDisplayName = parentUrl?.lastPathComponent?.takeIf { it.isNotBlank() } ?: "Files"
    val fileManager = NSFileManager.defaultManager

    val suffixedFileName = buildNextSuffixedFileName(pickedFileName) { candidateName ->
        val candidatePath = parentUrl?.URLByAppendingPathComponent(candidateName)?.path
        candidatePath != null && fileManager.fileExistsAtPath(candidatePath)
    }

    return IosSaveConflictData(
        pickedUrl = pickedUrl,
        pickedFileName = pickedFileName,
        folderDisplayName = folderDisplayName,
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
