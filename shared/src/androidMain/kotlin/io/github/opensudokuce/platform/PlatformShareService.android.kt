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

import android.app.Activity
import android.content.ActivityNotFoundException
import android.content.ClipData
import android.content.ContentUris
import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.DocumentsContract
import android.provider.MediaStore
import android.provider.OpenableColumns
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.ui.graphics.vector.ImageVector
import io.github.opensudokuce.ui.common.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.FileProvider
import io.github.opensudokuce.ui.common.EmojiSizedIcon
import io.github.opensudokuce.ui.control.SudokuIcons
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import io.github.opensudokuce.ui.theme.LocalSudokuColors
import java.io.File
import java.io.FileOutputStream

/** @property clipboardText the content, if it can be copied to the clipboard */
private data class ExportTargetData(val fileName: String, val sourceFile: File, val clipboardText: String?)

private const val MAX_CLIPBOARD_LENGTH = 500_000

private data class SaveAsConflictData(
    val target: ExportTargetData,
    val suffixedUri: Uri,
    val suffixedFileName: String,
    val baseFileName: String
)

private val TRAILING_SUFFIX_REGEX = Regex("""^(.+)\s+\(\d+\)$""")
private val BEFORE_EXTENSION_SUFFIX_REGEX = Regex("""^(.+)\s+\(\d+\)(\.[^.]+)$""")
private const val EXPORT_URIS_PREFS = "opensudoku_export_uris"

class AndroidPlatformShareService(
    private val context: Context,
    private val onExportFileReady: (fileName: String, sourceFile: File, clipboardText: String?) -> Unit
) : PlatformShareService {
    override fun shareText(text: String, title: String) {
        shareTextViaIntent(context, text, title)
    }

    override fun shareFile(fileName: String, content: String) {
        val file = exportFile(fileName)
        file.writeText(content)
        onExportFileReady(fileName, file, content.takeIf { it.length <= MAX_CLIPBOARD_LENGTH })
    }

    override fun shareBinaryFile(fileName: String, write: (path: String) -> Unit) {
        val file = exportFile(fileName)
        write(file.path)
        onExportFileReady(fileName, file, null)
    }

    private fun exportFile(fileName: String) = File(File(context.cacheDir, "shared_files").apply { mkdirs() }, fileName)
}

@Composable
actual fun rememberShareService(): PlatformShareService {
    val context = LocalContext.current
    val clipboardManager = LocalClipboardManager.current
    val coroutineScope = rememberCoroutineScope()
    var exportTarget by remember { mutableStateOf<ExportTargetData?>(null) }
    var pendingSaveAsTarget by remember { mutableStateOf<ExportTargetData?>(null) }
    var overwriteDownloadsTarget by remember { mutableStateOf<ExportTargetData?>(null) }
    var saveAsConflictState by remember { mutableStateOf<SaveAsConflictData?>(null) }
    var isSavingFile by remember { mutableStateOf(false) }

    fun performSaveToDownloads(target: ExportTargetData, overwriteExisting: Boolean) {
        isSavingFile = true
        coroutineScope.launch(Dispatchers.IO) {
            try {
                val savedFileName = saveFileToDownloads(
                    context = context,
                    fileName = target.fileName,
                    sourceFile = target.sourceFile,
                    overwriteExisting = overwriteExisting
                )
                withContext(Dispatchers.Main) {
                    isSavingFile = false
                    if (savedFileName != null) {
                        Toast.makeText(context, "✓ Saved to Downloads: $savedFileName", Toast.LENGTH_LONG).show()
                    } else {
                        Toast.makeText(context, "Failed to save to Downloads", Toast.LENGTH_SHORT).show()
                    }
                }
            } catch (_: Throwable) {
                withContext(Dispatchers.Main) {
                    isSavingFile = false
                    Toast.makeText(context, "Failed to save to Downloads", Toast.LENGTH_SHORT).show()
                }
            }
        }
    }

    fun performSaveToDocumentUri(
        uri: Uri,
        displayFileName: String,
        sourceFile: File
    ) {
        isSavingFile = true
        coroutineScope.launch(Dispatchers.IO) {
            try {
                val success = writeFileToUri(context, uri, sourceFile)
                if (success) {
                    persistExportedDocumentUri(context, displayFileName, uri)
                }
                withContext(Dispatchers.Main) {
                    isSavingFile = false
                    if (success) {
                        Toast.makeText(context, "✓ Saved: $displayFileName", Toast.LENGTH_SHORT).show()
                    } else {
                        Toast.makeText(context, "Failed to save: $displayFileName", Toast.LENGTH_SHORT).show()
                    }
                }
            } catch (e: Throwable) {
                withContext(Dispatchers.Main) {
                    isSavingFile = false
                    Toast.makeText(context, "Failed to save: ${e.message}", Toast.LENGTH_SHORT).show()
                }
            }
        }
    }

    val createDocLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("*/*")
    ) { uri: Uri? ->
        val target = pendingSaveAsTarget
        pendingSaveAsTarget = null
        if (uri != null && target != null) {
            coroutineScope.launch(Dispatchers.IO) {
                val actualDisplayName = getDocumentDisplayName(context, uri) ?: target.fileName
                val autoSuffixedBaseName = extractAutoSuffixedBaseName(
                    actualDisplayName = actualDisplayName,
                    requestedFileName = target.fileName
                )
                withContext(Dispatchers.Main) {
                    if (autoSuffixedBaseName != null) {
                        saveAsConflictState = SaveAsConflictData(
                            target = target,
                            suffixedUri = uri,
                            suffixedFileName = actualDisplayName,
                            baseFileName = autoSuffixedBaseName
                        )
                    } else {
                        performSaveToDocumentUri(
                            uri = uri,
                            displayFileName = actualDisplayName,
                            sourceFile = target.sourceFile
                        )
                    }
                }
            }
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

    if (saveAsConflictState != null) {
        val conflict = saveAsConflictState!!
        val colors = LocalSudokuColors.current

        AlertDialog(
            onDismissRequest = {
                saveAsConflictState = null
                coroutineScope.launch(Dispatchers.IO) {
                    deleteDocumentUri(context, conflict.suffixedUri)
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
                    text = "A file named \"${conflict.baseFileName}\" already exists.\n\nDo you want to overwrite it or save with a sequential suffix as \"${conflict.suffixedFileName}\"?",
                    fontSize = 14.sp,
                    color = colors.uiText
                )
            },
            confirmButton = {
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    TextButton(
                        onClick = {
                            saveAsConflictState = null
                            performSaveToDocumentUri(
                                uri = conflict.suffixedUri,
                                displayFileName = conflict.suffixedFileName,
                                sourceFile = conflict.target.sourceFile
                            )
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
                            saveAsConflictState = null
                            isSavingFile = true
                            coroutineScope.launch(Dispatchers.IO) {
                                val overwritten = overwriteExistingFromSaveAs(
                                    context = context,
                                    baseFileName = conflict.baseFileName,
                                    suffixedUri = conflict.suffixedUri,
                                    suffixedFileName = conflict.suffixedFileName,
                                    sourceFile = conflict.target.sourceFile
                                )
                                withContext(Dispatchers.Main) {
                                    isSavingFile = false
                                    if (overwritten) {
                                        Toast.makeText(
                                            context,
                                            "✓ Saved: ${conflict.baseFileName}",
                                            Toast.LENGTH_SHORT
                                        ).show()
                                    } else {
                                        Toast.makeText(
                                            context,
                                            "Failed to overwrite ${conflict.baseFileName}",
                                            Toast.LENGTH_SHORT
                                        ).show()
                                    }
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
                        saveAsConflictState = null
                        coroutineScope.launch(Dispatchers.IO) {
                            deleteDocumentUri(context, conflict.suffixedUri)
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

    if (overwriteDownloadsTarget != null) {
        val target = overwriteDownloadsTarget!!
        val colors = LocalSudokuColors.current

        AlertDialog(
            onDismissRequest = {
                overwriteDownloadsTarget = null
                exportTarget = target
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
                    text = "A file named \"${target.fileName}\" already exists in Downloads.\n\nDo you want to overwrite it or save with a sequential suffix?",
                    fontSize = 14.sp,
                    color = colors.uiText
                )
            },
            confirmButton = {
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    TextButton(
                        onClick = {
                            overwriteDownloadsTarget = null
                            performSaveToDownloads(target, overwriteExisting = false)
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
                            overwriteDownloadsTarget = null
                            performSaveToDownloads(target, overwriteExisting = true)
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
                        overwriteDownloadsTarget = null
                        exportTarget = target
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
                    ExportOptionRow(
                        icon = SudokuIcons.Disk,
                        title = "Save to Downloads",
                        subtitle = "Save directly into device Downloads folder",
                        onClick = {
                            exportTarget = null
                            coroutineScope.launch(Dispatchers.IO) {
                                val exists = downloadFileExists(context, target.fileName)
                                withContext(Dispatchers.Main) {
                                    if (exists) {
                                        overwriteDownloadsTarget = target
                                    } else {
                                        performSaveToDownloads(target, overwriteExisting = false)
                                    }
                                }
                            }
                        }
                    )

                    ExportOptionRow(
                        icon = SudokuIcons.Folder,
                        title = "Save As...",
                        subtitle = "Choose folder via system document picker",
                        onClick = {
                            pendingSaveAsTarget = target
                            exportTarget = null
                            try {
                                createDocLauncher.launch(target.fileName)
                            } catch (_: ActivityNotFoundException) {
                                pendingSaveAsTarget = null
                                coroutineScope.launch { showNoFilePickerMessage(context) }
                            }
                        }
                    )

                    ExportOptionRow(
                        icon = SudokuIcons.Export,
                        title = "Share with Apps",
                        subtitle = "Send via Mail, Drive, or Messaging",
                        onClick = {
                            exportTarget = null
                            val shareIntent = prepareShareFileIntent(context, target.fileName, target.sourceFile)
                            if (shareIntent != null) {
                                context.startActivity(shareIntent)
                            } else {
                                Toast.makeText(context, "Failed to prepare file for sharing", Toast.LENGTH_SHORT).show()
                            }
                        }
                    )

                    if (target.clipboardText != null) {
                        ExportOptionRow(
                            icon = SudokuIcons.Copy,
                            title = "Copy to Clipboard",
                            subtitle = "Copy the content to clipboard",
                            onClick = {
                                exportTarget = null
                                clipboardManager.setText(AnnotatedString(target.clipboardText))
                                Toast.makeText(context, "✓ Copied to clipboard", Toast.LENGTH_SHORT).show()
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

    return remember(context) {
        AndroidPlatformShareService(context) { fileName, sourceFile, clipboardText ->
            exportTarget = ExportTargetData(fileName, sourceFile, clipboardText)
        }
    }
}

@Composable
private fun ExportOptionRow(
    icon: ImageVector,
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
        EmojiSizedIcon(icon, null, colors.uiText, 20.sp)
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

private fun extractAutoSuffixedBaseName(
    actualDisplayName: String,
    requestedFileName: String
): String? {
    if (actualDisplayName == requestedFileName) {
        return null
    }
    TRAILING_SUFFIX_REGEX.matchEntire(actualDisplayName)?.let { match ->
        val candidate = match.groupValues[1]
        if (candidate.isNotBlank()) {
            return candidate
        }
    }
    BEFORE_EXTENSION_SUFFIX_REGEX.matchEntire(actualDisplayName)?.let { match ->
        val candidate = match.groupValues[1] + match.groupValues[2]
        if (candidate.isNotBlank()) {
            return candidate
        }
    }
    return null
}

private fun getDocumentDisplayName(context: Context, uri: Uri): String? {
    return try {
        context.contentResolver.query(
            uri,
            arrayOf(OpenableColumns.DISPLAY_NAME),
            null,
            null,
            null
        )?.use { cursor ->
            if (cursor.moveToFirst()) {
                val index = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                if (index >= 0) cursor.getString(index) else null
            } else {
                null
            }
        }
    } catch (_: Throwable) {
        null
    }
}

private fun persistExportedDocumentUri(context: Context, fileName: String, uri: Uri) {
    try {
        context.contentResolver.takePersistableUriPermission(
            uri,
            Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION
        )
    } catch (_: Throwable) {}
    try {
        context.getSharedPreferences(EXPORT_URIS_PREFS, Context.MODE_PRIVATE)
            .edit()
            .putString(fileName, uri.toString())
            .apply()
    } catch (_: Throwable) {}
}

private fun findPersistedDocumentUri(
    context: Context,
    fileName: String,
    preferredAuthority: String? = null
): Uri? {
    try {
        val prefs = context.getSharedPreferences(EXPORT_URIS_PREFS, Context.MODE_PRIVATE)
        val storedUriStr = prefs.getString(fileName, null)
        if (!storedUriStr.isNullOrBlank()) {
            val storedUri = Uri.parse(storedUriStr)
            if (getDocumentDisplayName(context, storedUri) == fileName) {
                return storedUri
            }
        }
    } catch (_: Throwable) {}

    return try {
        val permissions = context.contentResolver.persistedUriPermissions
            .filter { it.isWritePermission }
            .sortedByDescending { it.uri.authority == preferredAuthority }
        permissions.firstNotNullOfOrNull { perm ->
            if (getDocumentDisplayName(context, perm.uri) == fileName) perm.uri else null
        }
    } catch (_: Throwable) {
        null
    }
}

private fun findSiblingDocumentUri(
    context: Context,
    suffixedUri: Uri,
    suffixedFileName: String,
    baseFileName: String
): Uri? {
    return try {
        if (!DocumentsContract.isDocumentUri(context, suffixedUri)) return null
        val docId = DocumentsContract.getDocumentId(suffixedUri) ?: return null
        val baseDocId = when {
            docId.endsWith("/$suffixedFileName") ->
                docId.removeSuffix(suffixedFileName) + baseFileName
            docId.endsWith(":$suffixedFileName") ->
                docId.removeSuffix(suffixedFileName) + baseFileName
            else -> return null
        }
        DocumentsContract.buildDocumentUri(suffixedUri.authority, baseDocId)
    } catch (_: Throwable) {
        null
    }
}

private fun resolveDirectFileForBaseName(
    context: Context,
    suffixedUri: Uri,
    suffixedFileName: String,
    baseFileName: String
): File? {
    try {
        if (DocumentsContract.isDocumentUri(context, suffixedUri)) {
            val docId = DocumentsContract.getDocumentId(suffixedUri)
            if (docId != null) {
                if (docId.startsWith("raw:/")) {
                    val suffixedFile = File(docId.removePrefix("raw:"))
                    val parent = suffixedFile.parentFile
                    if (parent != null) {
                        return File(parent, baseFileName)
                    }
                } else if (docId.startsWith("primary:")) {
                    val relPath = docId.removePrefix("primary:")
                    if (relPath.endsWith(suffixedFileName)) {
                        val baseRelPath = relPath.removeSuffix(suffixedFileName) + baseFileName
                        @Suppress("DEPRECATION")
                        return File(Environment.getExternalStorageDirectory(), baseRelPath)
                    }
                }
            }
        }
    } catch (_: Throwable) {}

    return try {
        @Suppress("DEPRECATION")
        val downloadsDir = Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS)
        File(downloadsDir, baseFileName)
    } catch (_: Throwable) {
        null
    }
}

private fun writeFileToUri(context: Context, uri: Uri, sourceFile: File): Boolean {
    val modes = listOf("rwt", "wt", "w")
    for (mode in modes) {
        try {
            val pfd = context.contentResolver.openFileDescriptor(uri, mode) ?: continue
            pfd.use { descriptor ->
                FileOutputStream(descriptor.fileDescriptor).use { outStream ->
                    try {
                        outStream.channel.truncate(0)
                    } catch (_: Throwable) {}
                    sourceFile.inputStream().use { inStream ->
                        inStream.copyTo(outStream)
                    }
                    outStream.flush()
                }
            }
            return true
        } catch (_: Throwable) {
            // Try next mode
        }
    }
    return try {
        val stream = context.contentResolver.openOutputStream(uri) ?: return false
        stream.use { outStream ->
            sourceFile.inputStream().use { inStream ->
                inStream.copyTo(outStream)
            }
            outStream.flush()
        }
        true
    } catch (_: Throwable) {
        false
    }
}

private fun deleteDocumentUri(context: Context, uri: Uri): Boolean {
    try {
        if (DocumentsContract.isDocumentUri(context, uri)) {
            if (DocumentsContract.deleteDocument(context.contentResolver, uri)) {
                return true
            }
        }
    } catch (_: Throwable) {}
    return try {
        context.contentResolver.delete(uri, null, null) > 0
    } catch (_: Throwable) {
        false
    }
}

private fun overwriteExistingFromSaveAs(
    context: Context,
    baseFileName: String,
    suffixedUri: Uri,
    suffixedFileName: String,
    sourceFile: File
): Boolean {
    val persistedUri = findPersistedDocumentUri(context, baseFileName, suffixedUri.authority)
    if (persistedUri != null && persistedUri != suffixedUri) {
        if (writeFileToUri(context, persistedUri, sourceFile)) {
            deleteDocumentUri(context, suffixedUri)
            return true
        }
    }

    val siblingUri = findSiblingDocumentUri(context, suffixedUri, suffixedFileName, baseFileName)
    if (siblingUri != null && siblingUri != suffixedUri) {
        if (writeFileToUri(context, siblingUri, sourceFile)) {
            persistExportedDocumentUri(context, baseFileName, siblingUri)
            deleteDocumentUri(context, suffixedUri)
            return true
        }
    }

    val downloadUris = findExistingDownloadUris(context, baseFileName)
    if (downloadUris.isNotEmpty()) {
        for (i in 1 until downloadUris.size) {
            try {
                context.contentResolver.delete(downloadUris[i], null, null)
            } catch (_: Throwable) {}
        }
        if (writeFileToUri(context, downloadUris[0], sourceFile)) {
            deleteDocumentUri(context, suffixedUri)
            return true
        }
    }

    val directFile = resolveDirectFileForBaseName(context, suffixedUri, suffixedFileName, baseFileName)
    if (directFile != null && directFile.exists()) {
        try {
            sourceFile.copyTo(directFile, overwrite = true)
            deleteDocumentUri(context, suffixedUri)
            return true
        } catch (_: Throwable) {}
    }

    var baseDeleted = false
    if (downloadUris.isNotEmpty()) {
        baseDeleted = downloadUris.all { uri ->
            try {
                context.contentResolver.delete(uri, null, null) > 0
            } catch (_: Throwable) {
                false
            }
        }
    }
    if (!baseDeleted && directFile != null && directFile.exists()) {
        try {
            baseDeleted = directFile.delete()
        } catch (_: Throwable) {}
    }
    if (baseDeleted) {
        try {
            val renamedUri = DocumentsContract.renameDocument(
                context.contentResolver,
                suffixedUri,
                baseFileName
            )
            val targetUri = renamedUri ?: suffixedUri
            if (writeFileToUri(context, targetUri, sourceFile)) {
                persistExportedDocumentUri(context, baseFileName, targetUri)
                return true
            }
        } catch (_: Throwable) {}
    }

    return false
}

private fun findExistingDownloadUris(context: Context, fileName: String): List<Uri> {
    val uris = mutableListOf<Uri>()
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
        try {
            val projection = arrayOf(MediaStore.MediaColumns._ID)
            val selection = "${MediaStore.MediaColumns.DISPLAY_NAME} = ?"
            val selectionArgs = arrayOf(fileName)
            context.contentResolver.query(
                MediaStore.Downloads.EXTERNAL_CONTENT_URI,
                projection,
                selection,
                selectionArgs,
                null
            )?.use { cursor ->
                while (cursor.moveToNext()) {
                    val id = cursor.getLong(0)
                    uris.add(ContentUris.withAppendedId(MediaStore.Downloads.EXTERNAL_CONTENT_URI, id))
                }
            }
        } catch (_: Throwable) {
            // Ignore query errors
        }
    }
    return uris
}

private fun downloadFileExists(context: Context, fileName: String): Boolean {
    if (findExistingDownloadUris(context, fileName).isNotEmpty()) {
        return true
    }
    if (findPersistedDocumentUri(context, fileName) != null) {
        return true
    }
    return try {
        @Suppress("DEPRECATION")
        val downloadsDir = Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS)
        File(downloadsDir, fileName).exists()
    } catch (_: Throwable) {
        false
    }
}

private fun saveFileToDownloads(
    context: Context,
    fileName: String,
    sourceFile: File,
    overwriteExisting: Boolean
): String? {
    return try {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            if (overwriteExisting) {
                val persistedUri = findPersistedDocumentUri(context, fileName)
                if (persistedUri != null && writeFileToUri(context, persistedUri, sourceFile)) {
                    return fileName
                }

                val existingUris = findExistingDownloadUris(context, fileName)
                if (existingUris.isNotEmpty()) {
                    for (i in 1 until existingUris.size) {
                        try {
                            context.contentResolver.delete(existingUris[i], null, null)
                        } catch (_: Throwable) {}
                    }
                    val primaryUri = existingUris[0]
                    if (writeFileToUri(context, primaryUri, sourceFile)) {
                        return fileName
                    }
                    try {
                        context.contentResolver.delete(primaryUri, null, null)
                    } catch (_: Throwable) {}
                }
                try {
                    @Suppress("DEPRECATION")
                    val downloadsDir = Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS)
                    val existingFile = File(downloadsDir, fileName)
                    if (existingFile.exists()) {
                        existingFile.delete()
                    }
                } catch (_: Throwable) {}
            }

            val mimeType = when {
                fileName.endsWith(".xml", ignoreCase = true) -> "application/xml"
                fileName.endsWith(".txt", ignoreCase = true) -> "text/plain"
                fileName.endsWith(".json", ignoreCase = true) -> "application/json"
                else -> "application/octet-stream"
            }
            val contentValues = ContentValues().apply {
                put(MediaStore.MediaColumns.DISPLAY_NAME, fileName)
                put(MediaStore.MediaColumns.MIME_TYPE, mimeType)
                put(MediaStore.MediaColumns.RELATIVE_PATH, Environment.DIRECTORY_DOWNLOADS)
            }
            val uri = context.contentResolver.insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, contentValues)
                ?: return null
            if (!writeFileToUri(context, uri, sourceFile)) {
                return null
            }
            getDocumentDisplayName(context, uri) ?: fileName
        } else {
            @Suppress("DEPRECATION")
            val downloadsDir = Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS)
            if (!downloadsDir.exists()) {
                downloadsDir.mkdirs()
            }
            val destFile = if (overwriteExisting) {
                File(downloadsDir, fileName)
            } else {
                buildUniqueLegacyFile(downloadsDir, fileName)
            }
            sourceFile.copyTo(destFile, overwrite = true)
            destFile.name
        }
    } catch (_: Throwable) {
        null
    }
}

private fun buildUniqueLegacyFile(directory: File, fileName: String): File {
    var candidate = File(directory, fileName)
    var index = 1
    while (candidate.exists()) {
        candidate = File(directory, "$fileName ($index)")
        index++
    }
    return candidate
}

private fun prepareShareFileIntent(context: Context, fileName: String, file: File): Intent? {
    return try {
        val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
        val mimeType = when {
            fileName.endsWith(".opensudokuce") -> "application/octet-stream"
            fileName.endsWith(".json") -> "application/json"
            else -> "text/plain"
        }
        val sendIntent = Intent(Intent.ACTION_SEND).apply {
            putExtra(Intent.EXTRA_STREAM, uri)
            clipData = ClipData.newRawUri(fileName, uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            type = mimeType
        }
        Intent.createChooser(sendIntent, fileName).apply {
            if (context !is Activity) {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
        }
    } catch (_: Throwable) {
        null
    }
}

private fun shareTextViaIntent(context: Context, text: String, title: String) {
    val sendIntent = Intent(Intent.ACTION_SEND).apply {
        putExtra(Intent.EXTRA_TEXT, text)
        putExtra(Intent.EXTRA_TITLE, title)
        type = "text/plain"
    }
    val shareIntent = Intent.createChooser(sendIntent, title).apply {
        if (context !is Activity) {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
    }
    context.startActivity(shareIntent)
}
