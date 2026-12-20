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

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import io.github.opensudokuce.game.io.ImportFile
import kotlinx.coroutines.DelicateCoroutinesApi
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.GlobalScope
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import platform.Foundation.NSURL
import platform.UIKit.UIApplication
import platform.UIKit.UIDocumentPickerDelegateProtocol
import platform.UIKit.UIDocumentPickerViewController
import platform.UIKit.UIViewController
import platform.UIKit.UIWindow
import platform.UniformTypeIdentifiers.UTType
import platform.darwin.NSObject

private class DocumentPickerDelegate(
    private val onCopying: () -> Unit,
    private val onFilePicked: (ImportFile?) -> Unit
) : NSObject(), UIDocumentPickerDelegateProtocol {

    override fun documentPicker(controller: UIDocumentPickerViewController, didPickDocumentsAtURLs: List<*>) {
        val url = didPickDocumentsAtURLs.firstOrNull() as? NSURL ?: return
        copyFileFromUrl(url)
    }

    override fun documentPicker(controller: UIDocumentPickerViewController, didPickDocumentAtURL: NSURL) {
        copyFileFromUrl(didPickDocumentAtURL)
    }

    private fun copyFileFromUrl(url: NSURL) {
        onCopying()
        @OptIn(DelicateCoroutinesApi::class)
        GlobalScope.launch(Dispatchers.Main) {
            val file = withContext(Dispatchers.Default) {
                val hasAccess = url.startAccessingSecurityScopedResource()
                try {
                    copyUrlToImportCache(url, PICKED_IMPORT_CACHE_NAME, url.lastPathComponent)
                } finally {
                    if (hasAccess) {
                        url.stopAccessingSecurityScopedResource()
                    }
                }
            }
            onFilePicked(file)
        }
    }
}

class IosPlatformDocumentPicker : PlatformDocumentPicker {
    private var activeDelegate: DocumentPickerDelegate? = null

    override fun pickDocument(onCopying: () -> Unit, onFilePicked: (ImportFile?) -> Unit) {
        val delegate = DocumentPickerDelegate(onCopying, onFilePicked)
        activeDelegate = delegate

        val supportedTypes = buildList {
            UTType.typeWithFilenameExtension("opensudokuce")?.let { add(it) }
            UTType.typeWithFilenameExtension("opensudoku")?.let { add(it) }
            UTType.typeWithFilenameExtension("sdm")?.let { add(it) }
            UTType.typeWithFilenameExtension("xml")?.let { add(it) }
            UTType.typeWithFilenameExtension("txt")?.let { add(it) }
            UTType.typeWithFilenameExtension("json")?.let { add(it) }
        }

        val picker = UIDocumentPickerViewController(forOpeningContentTypes = supportedTypes)
        picker.delegate = delegate
        picker.allowsMultipleSelection = false

        val topController = getTopViewController()
        topController?.presentViewController(picker, animated = true, completion = null)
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
}

@Composable
actual fun rememberDocumentPicker(): PlatformDocumentPicker {
    return remember { IosPlatformDocumentPicker() }
}
