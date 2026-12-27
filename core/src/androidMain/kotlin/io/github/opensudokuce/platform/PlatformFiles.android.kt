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

import android.content.Context
import android.net.Uri
import io.github.opensudokuce.game.io.ImportFile
import io.github.opensudokuce.game.io.UnreadableImportFileException
import java.io.File
import java.io.FileInputStream
import java.io.IOException
import java.io.InputStream
import java.util.zip.GZIPInputStream

private class InputStreamByteSource(private val stream: InputStream) : ByteSource {
    override fun read(buffer: ByteArray, offset: Int, length: Int): Int = stream.read(buffer, offset, length)
    override fun close() = stream.close()
}

private class GzipByteSource(private val file: InputStream) : ByteSource {
    private var content: InputStream? = null

    override fun read(buffer: ByteArray, offset: Int, length: Int): Int = try {
        (content ?: GZIPInputStream(file, 64 * 1024).also { content = it }).read(buffer, offset, length)
    } catch (e: IOException) {
        throw UnreadableImportFileException(cause = e)
    }

    override fun close() = file.close()
}

actual fun openFileForReading(path: String): ByteSource = InputStreamByteSource(FileInputStream(path))

actual fun openGzipFileForReading(path: String): ByteSource = GzipByteSource(FileInputStream(path))

actual fun deleteFileQuietly(path: String) {
    try {
        File(path).delete()
    } catch (_: Exception) {
    }
}

/**
 * Copies [stream] into the app cache under [cacheName] so it can be read in several streaming passes
 * without holding the whole content in memory. A later copy with the same [cacheName] replaces it.
 */
fun copyToImportCache(context: Context, stream: InputStream, cacheName: String, fileName: String?): ImportFile {
    val dir = File(context.cacheDir, "imports").apply { mkdirs() }
    val target = File(dir, cacheName)
    stream.use { input ->
        target.outputStream().use { output -> input.copyTo(output, bufferSize = 64 * 1024) }
    }
    return ImportFile(target.absolutePath, fileName, target.length())
}

/** Copies the document at [uri] into the app cache, see [copyToImportCache]. Returns null if it cannot be read. */
fun copyUriToImportCache(context: Context, uri: Uri, cacheName: String, fileName: String?): ImportFile? {
    val stream = context.contentResolver.openInputStream(uri) ?: return null
    return copyToImportCache(context, stream, cacheName, fileName)
}
