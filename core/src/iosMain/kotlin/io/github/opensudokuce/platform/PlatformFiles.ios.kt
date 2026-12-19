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

import io.github.opensudokuce.game.io.ImportFile
import kotlinx.cinterop.BetaInteropApi
import kotlinx.cinterop.CPointer
import kotlinx.cinterop.ExperimentalForeignApi
import kotlinx.cinterop.addressOf
import kotlinx.cinterop.autoreleasepool
import kotlinx.cinterop.convert
import kotlinx.cinterop.usePinned
import platform.Foundation.NSFileHandle
import platform.Foundation.NSFileManager
import platform.Foundation.NSFileSize
import platform.Foundation.NSNumber
import platform.Foundation.NSString
import platform.Foundation.NSTemporaryDirectory
import platform.Foundation.NSURL
import platform.Foundation.NSUTF8StringEncoding
import platform.Foundation.closeFile
import platform.Foundation.dataUsingEncoding
import platform.Foundation.fileHandleForWritingAtPath
import platform.Foundation.writeData
import platform.Foundation.writeToFile
import platform.posix.FILE
import platform.posix.fclose
import platform.posix.fopen
import platform.posix.fread
import platform.posix.remove

@OptIn(ExperimentalForeignApi::class)
private class PosixByteSource(private val file: CPointer<FILE>) : ByteSource {
    override fun read(buffer: ByteArray, offset: Int, length: Int): Int {
        if (length == 0) return 0
        val count = buffer.usePinned { pinned ->
            fread(pinned.addressOf(offset), 1.convert(), length.convert(), file)
        }.toInt()
        return if (count == 0) -1 else count
    }

    override fun close() {
        fclose(file)
    }
}

@OptIn(ExperimentalForeignApi::class)
actual fun openFileForReading(path: String): ByteSource {
    val file = fopen(path, "rb") ?: throw IllegalStateException("Cannot open file: $path")
    return PosixByteSource(file)
}

actual fun deleteFileQuietly(path: String) {
    remove(path)
}

/**
 * Copies the file at [url] into the app temporary directory under [cacheName] so it can be read in several
 * streaming passes, also after the security-scoped access to [url] ends. Returns null if the copy fails.
 */
@OptIn(ExperimentalForeignApi::class)
fun copyUrlToImportCache(url: NSURL, cacheName: String, fileName: String?): ImportFile? {
    val fileManager = NSFileManager.defaultManager
    val targetPath = NSTemporaryDirectory() + cacheName
    val targetUrl = NSURL.fileURLWithPath(targetPath)
    if (fileManager.fileExistsAtPath(targetPath)) {
        fileManager.removeItemAtURL(targetUrl, null)
    }
    if (!fileManager.copyItemAtURL(url, targetUrl, null)) return null
    val size = (fileManager.attributesOfItemAtPath(targetPath, null)?.get(NSFileSize) as? NSNumber)?.longLongValue ?: 0L
    return ImportFile(targetPath, fileName, size)
}

/** Writes text produced by [writer] to the file at [filePath] in small UTF-8 chunks. Returns the number of bytes written. */
@OptIn(ExperimentalForeignApi::class, BetaInteropApi::class)
fun writeStreamedFile(filePath: String, writer: (Appendable) -> Unit): Long {
    val fileManager = NSFileManager.defaultManager
    if (fileManager.fileExistsAtPath(filePath)) {
        fileManager.removeItemAtPath(filePath, error = null)
    }
    fileManager.createFileAtPath(filePath, contents = null, attributes = null)
    val fileHandle = NSFileHandle.fileHandleForWritingAtPath(filePath)
    if (fileHandle == null) {
        val sb = StringBuilder()
        writer(sb)
        val data = (sb.toString() as Any as NSString).dataUsingEncoding(NSUTF8StringEncoding)
        data?.writeToFile(filePath, atomically = true)
        return data?.length?.toLong() ?: 0L
    }
    var totalBytes = 0L
    try {
        val chunkBuffer = StringBuilder(65536)
        fun flushChunk() {
            if (chunkBuffer.isNotEmpty()) {
                val chunkStr = chunkBuffer.toString()
                chunkBuffer.setLength(0)
                autoreleasepool {
                    val data = (chunkStr as Any as NSString).dataUsingEncoding(NSUTF8StringEncoding)
                    if (data != null) {
                        totalBytes += data.length.toLong()
                        fileHandle.writeData(data)
                    }
                }
            }
        }
        val appendable = object : Appendable {
            override fun append(value: Char): Appendable {
                chunkBuffer.append(value)
                if (chunkBuffer.length >= 32768) {
                    flushChunk()
                }
                return this
            }

            override fun append(value: CharSequence?): Appendable {
                chunkBuffer.append(value)
                if (chunkBuffer.length >= 32768) {
                    flushChunk()
                }
                return this
            }

            override fun append(value: CharSequence?, startIndex: Int, endIndex: Int): Appendable {
                chunkBuffer.append(value, startIndex, endIndex)
                if (chunkBuffer.length >= 32768) {
                    flushChunk()
                }
                return this
            }
        }
        writer(appendable)
        flushChunk()
    } finally {
        fileHandle.closeFile()
    }
    return totalBytes
}
