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
import io.github.opensudokuce.game.io.UnreadableImportFileException
import kotlinx.cinterop.CPointer
import kotlinx.cinterop.ExperimentalForeignApi
import kotlinx.cinterop.IntVar
import kotlinx.cinterop.addressOf
import kotlinx.cinterop.alloc
import kotlinx.cinterop.convert
import kotlinx.cinterop.memScoped
import kotlinx.cinterop.ptr
import kotlinx.cinterop.usePinned
import kotlinx.cinterop.value
import platform.Foundation.NSFileManager
import platform.Foundation.NSFileSize
import platform.Foundation.NSNumber
import platform.Foundation.NSTemporaryDirectory
import platform.Foundation.NSURL
import platform.posix.FILE
import platform.posix.fclose
import platform.posix.fopen
import platform.posix.fread
import platform.posix.remove
import platform.zlib.Z_OK
import platform.zlib.gzFile
import platform.zlib.gzclose
import platform.zlib.gzerror
import platform.zlib.gzopen
import platform.zlib.gzread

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

@OptIn(ExperimentalForeignApi::class)
private class GzipByteSource(private val file: gzFile) : ByteSource {
    override fun read(buffer: ByteArray, offset: Int, length: Int): Int {
        if (length == 0) return 0
        val count = buffer.usePinned { pinned -> gzread(file, pinned.addressOf(offset), length.convert()) }
        if (count > 0) return count
        // A file that ends too early also gives 0, and only the error tells it from a complete one.
        if (count < 0 || errorCode() != Z_OK) throw UnreadableImportFileException()
        return -1
    }

    private fun errorCode(): Int = memScoped {
        val code = alloc<IntVar>()
        gzerror(file, code.ptr)
        code.value
    }

    override fun close() {
        gzclose(file)
    }
}

@OptIn(ExperimentalForeignApi::class)
actual fun openGzipFileForReading(path: String): ByteSource {
    val file = gzopen(path, "rb") ?: throw IllegalStateException("Cannot open file: $path")
    return GzipByteSource(file)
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
