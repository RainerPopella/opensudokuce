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

package io.github.opensudokuce.game.io

import io.github.opensudokuce.game.FolderInfo
import io.github.opensudokuce.game.SudokuBoard
import io.github.opensudokuce.game.SudokuGame
import io.github.opensudokuce.game.currentTimeMillis
import io.github.opensudokuce.game.suid.SuidGenerator3F
import io.github.opensudokuce.game.rating.ratingStrategiesDeserialize
import io.github.opensudokuce.game.rating.ratingStrategiesSerialize

data class ParsedPuzzle(
    val folderName: String? = null,
    val originalValues: String,
    private var _board: SudokuBoard? = null,
    val created: Long = currentTimeMillis(),
    val state: Int = SudokuGame.GAME_STATE_NOT_STARTED,
    val time: Long = 0L,
    val mistakeCounter: Int? = null,
    val hintUsage: Int? = null,
    val lastPlayed: Long = 0L,
    val cellsData: String? = null,
    val commandStack: String? = null,
    val userNote: String = "",
    val ratingLevel: Int = 0,
    val ratingValue: Int = 0,
    val suid: String? = null,
    val solution: String? = null,
    val ratingStrategies: String? = null,
    val ratingVersion: Int = 0
) {
    val board: SudokuBoard
        get() {
            var b = _board
            if (b == null) {
                b = if (!cellsData.isNullOrEmpty()) {
                    try {
                        SudokuBoard.deserialize(cellsData, false).first
                    } catch (_: Exception) {
                        SudokuBoard.fromString(originalValues, false)
                    }
                } else {
                    SudokuBoard.fromString(originalValues, false)
                }
                _board = b
            }
            return b
        }

    constructor(
        board: SudokuBoard,
        folderName: String? = null,
        created: Long = currentTimeMillis(),
        state: Int = SudokuGame.GAME_STATE_NOT_STARTED,
        time: Long = 0L,
        mistakeCounter: Int? = null,
        hintUsage: Int? = null,
        lastPlayed: Long = 0L,
        cellsData: String? = null,
        commandStack: String? = null,
        userNote: String = "",
        ratingLevel: Int = 0,
        ratingValue: Int = 0,
        suid: String? = null,
        solution: String? = null,
        ratingStrategies: String? = null,
        ratingVersion: Int = 0
    ) : this(
        folderName = folderName,
        originalValues = board.originalValues,
        _board = board,
        created = created,
        state = state,
        time = time,
        mistakeCounter = mistakeCounter,
        hintUsage = hintUsage,
        lastPlayed = lastPlayed,
        cellsData = cellsData ?: board.serialize(),
        commandStack = commandStack,
        userNote = userNote,
        ratingLevel = ratingLevel,
        ratingValue = ratingValue,
        suid = suid,
        solution = solution,
        ratingStrategies = ratingStrategies,
        ratingVersion = ratingVersion
    )

    fun toSudokuGame(targetFolderId: Long): SudokuGame {
        val cd = cellsData ?: board.serialize()
        val dataVer = SudokuBoard.getDataVersion(cd).let { if (it < 0) SudokuBoard.DATA_VERSION_5 else it }
        return SudokuGame(
            boardProvider = { board to dataVer },
            serializedCommandStack = commandStack,
            rawCellsData = cd,
            rawOriginalValues = originalValues
        ).apply {
            this.folderId = targetFolderId
            this.created = this@ParsedPuzzle.created
            this.state = this@ParsedPuzzle.state
            this.playingDuration = this@ParsedPuzzle.time
            this.mistakeCounter = this@ParsedPuzzle.mistakeCounter
            this.hintUsage = this@ParsedPuzzle.hintUsage
            this.lastPlayed = this@ParsedPuzzle.lastPlayed
            this.userNote = this@ParsedPuzzle.userNote
            this.ratingLevel = this@ParsedPuzzle.ratingLevel
            this.ratingValue = this@ParsedPuzzle.ratingValue
            this.ratingVersion = this@ParsedPuzzle.ratingVersion
            this@ParsedPuzzle.ratingStrategies?.let { this.ratingStrategies = ratingStrategiesDeserialize(it) }
            this.suid = this@ParsedPuzzle.suid
            this.solution = this@ParsedPuzzle.solution
        }
    }
}

object SudokuImportExport {

    private val dataTagRegex = Regex("""(?s)<data\s*>(.*?)</data\s*>""")

    /** How much text is looked at to tell XML from plain text / SDM input. */
    private const val FORMAT_DETECTION_WINDOW = 64 * 1024

    /**
     * Parses puzzles from input text.
     * Supports:
     * - OpenSudoku XML (v1, v2, v3 or single game elements)
     * - SUID: encoded format
     * - SDM / 81-character puzzle strings (one or multiple lines)
     */
    fun parse(text: String): List<ParsedPuzzle> {
        val trimmed = text.trim()
        if (trimmed.isEmpty()) return emptyList()
        return StringChunkReader(trimmed).use { reader -> parseSequence(reader).toList() }
    }

    /**
     * Parses puzzles lazily from [reader], in the same formats as [parse], holding only a small window of the
     * input in memory. The sequence can be iterated once, while [reader] is open.
     */
    fun parseSequence(reader: TextChunkReader): Sequence<ParsedPuzzle> = sequence {
        val head = StringBuilder()
        while (head.length < FORMAT_DETECTION_WINDOW) {
            head.append(reader.next() ?: break)
        }
        val isXml = head.contains("<opensudoku") || head.contains("<game")
        val cursor = TextCursor(reader, head)
        if (isXml) yieldXmlPuzzles(cursor) else yieldPlainTextPuzzles(cursor)
    }

    /** A read position in streamed text; text before [pos] is dropped from time to time to bound memory. */
    private class TextCursor(private val reader: TextChunkReader, val buf: StringBuilder) {
        var pos = 0
        private var isEnd = false

        private fun fill(): Boolean {
            if (isEnd) return false
            val chunk = reader.next()
            if (chunk == null) {
                isEnd = true
                return false
            }
            buf.append(chunk)
            return true
        }

        /** Drops consumed text. Indices into [buf] taken before this call are no longer valid. */
        fun compact() {
            if (pos >= FORMAT_DETECTION_WINDOW) {
                buf.deleteRange(0, pos)
                pos = 0
            }
        }

        /** Index of [target] at or after [from], reading more input as needed; -1 when the input ends first. */
        fun find(target: String, from: Int): Int {
            var searchFrom = from
            while (true) {
                val index = buf.indexOf(target, searchFrom)
                if (index >= 0) return index
                searchFrom = maxOf(from, buf.length - target.length + 1)
                if (!fill()) return -1
            }
        }

        /** Index of the next '\n' or '\r' at or after [from], reading more input as needed; -1 at the end. */
        fun findLineEnd(from: Int): Int {
            var searchFrom = from
            while (true) {
                for (i in searchFrom until buf.length) {
                    val ch = buf[i]
                    if (ch == '\n' || ch == '\r') return i
                }
                searchFrom = buf.length
                if (!fill()) return -1
            }
        }
    }

    private suspend fun SequenceScope<ParsedPuzzle>.yieldPlainTextPuzzles(cursor: TextCursor) {
        val lineParser = PlainTextLineParser()
        while (true) {
            cursor.compact()
            val end = cursor.findLineEnd(cursor.pos)
            val line = if (end >= 0) {
                cursor.buf.substring(cursor.pos, end)
            } else {
                if (cursor.pos >= cursor.buf.length) return
                cursor.buf.substring(cursor.pos)
            }
            lineParser.parseLine(line)?.let { yield(it) }
            if (end < 0) return
            cursor.pos = end + 1
        }
    }

    /**
     * Streams `<game>` elements. Games inside `<folder>` take that folder's name; games outside of folders
     * (standalone games or legacy OpenSudoku v1 XML) take the document's leading `<name>` and `<created>`.
     */
    private suspend fun SequenceScope<ParsedPuzzle>.yieldXmlPuzzles(cursor: TextCursor) {
        var inFolder = false
        var folderName: String? = null
        var isLegacyNameRead = false
        var legacyName: String? = null
        var isLegacyCreatedRead = false
        var legacyCreated: Long? = null

        while (true) {
            cursor.compact()
            val lt = cursor.find("<", cursor.pos)
            if (lt < 0) return
            val gt = cursor.find(">", lt + 1)
            if (gt < 0) return
            val tag = cursor.buf.substring(lt + 1, gt)
            cursor.pos = gt + 1

            when {
                isStartTag(tag, "game") -> {
                    val isSelfClosing = tag.endsWith("/")
                    val attributesRaw = if (isSelfClosing) tag.substring(5, tag.length - 1) else tag.substring(5)
                    var childContent = ""
                    if (!isSelfClosing) {
                        val end = cursor.find("</game>", cursor.pos)
                        if (end < 0) return
                        childContent = cursor.buf.substring(cursor.pos, end)
                        cursor.pos = end + "</game>".length
                    }
                    val parsed = if (inFolder) {
                        parseGameElement(attributesRaw, childContent, folderName, null)
                    } else {
                        parseGameElement(attributesRaw, childContent, legacyName, legacyCreated)
                    }
                    if (parsed != null) yield(parsed)
                }

                isStartTag(tag, "folder") -> {
                    inFolder = true
                    folderName = parseAttributes(tag.substring(7))["name"]
                }

                tag.trim() == "/folder" -> {
                    inFolder = false
                    folderName = null
                }

                !isLegacyNameRead && tag.trim() == "name" -> {
                    val end = cursor.find("</name", cursor.pos)
                    if (end < 0) return
                    isLegacyNameRead = true
                    legacyName = unescapeXml(cursor.buf.substring(cursor.pos, end).trim()).ifBlank { null }
                    cursor.pos = end
                }

                !isLegacyCreatedRead && tag.trim() == "created" -> {
                    val end = cursor.find("</created", cursor.pos)
                    if (end < 0) return
                    isLegacyCreatedRead = true
                    legacyCreated = parseCreatedTimestamp(cursor.buf.substring(cursor.pos, end).trim())
                    cursor.pos = end
                }
            }
        }
    }

    /** True for a start tag `<name attr...>`; the name must be followed by whitespace. */
    private fun isStartTag(tag: String, name: String): Boolean =
        tag.length > name.length && tag.startsWith(name) && tag[name.length].isWhitespace()

    private fun parseGameElement(
        attributesRaw: String,
        childContentRaw: String,
        folderName: String?,
        defaultCreated: Long?
    ): ParsedPuzzle? {
        val gameAttrs = parseAttributes(attributesRaw).toMutableMap()
        val childContent = childContentRaw.trim()
        if (childContent.isNotEmpty() && !gameAttrs.containsKey("cells_data") && !gameAttrs.containsKey("data")) {
            val dataTagMatch = dataTagRegex.find(childContent)
            val extractedData = dataTagMatch?.groupValues?.get(1)?.trim() ?: childContent
            if (extractedData.isNotBlank()) {
                gameAttrs["data"] = unescapeXml(extractedData)
            }
        }
        return createParsedPuzzleFromAttributes(gameAttrs, folderName, defaultCreated)
    }

    /**
     * Reads `name="value"` / `name='value'` attributes (whitespace allowed around `=`), skipping anything else.
     * Hand-written rather than a regex: it runs for every game of an import, and regex matching is slow on iOS.
     */
    internal fun parseAttributes(raw: String): Map<String, String> {
        val map = mutableMapOf<String, String>()
        var i = 0
        val length = raw.length
        while (i < length) {
            if (!isAttributeNameChar(raw[i])) {
                i++
                continue
            }
            val nameStart = i
            while (i < length && isAttributeNameChar(raw[i])) i++
            val nameEnd = i
            var j = i
            while (j < length && raw[j].isWhitespace()) j++
            if (j >= length || raw[j] != '=') continue
            j++
            while (j < length && raw[j].isWhitespace()) j++
            if (j >= length) break
            val quote = raw[j]
            if (quote != '"' && quote != '\'') {
                i = j
                continue
            }
            val valueEnd = raw.indexOf(quote, j + 1)
            if (valueEnd < 0) {
                // Unterminated value: nothing after it can be read reliably.
                break
            }
            map[raw.substring(nameStart, nameEnd)] = unescapeXml(raw.substring(j + 1, valueEnd))
            i = valueEnd + 1
        }
        return map
    }

    private fun isAttributeNameChar(ch: Char): Boolean =
        ch in 'a'..'z' || ch in 'A'..'Z' || ch in '0'..'9' || ch == '_' || ch == ':' || ch == '-'

    /** Decodes the named and numeric (`&#10;`, `&#x0A;`) XML entities in one pass; unknown entities are kept as they are. */
    private fun unescapeXml(str: String): String {
        var amp = str.indexOf('&')
        if (amp < 0) return str
        val sb = StringBuilder(str.length)
        var copied = 0
        while (amp >= 0) {
            val semicolon = str.indexOf(';', amp + 1)
            if (semicolon < 0) break
            val decoded = decodeXmlEntity(str.substring(amp + 1, semicolon))
            if (decoded != null) {
                sb.append(str, copied, amp).append(decoded)
                copied = semicolon + 1
                amp = str.indexOf('&', copied)
            } else {
                amp = str.indexOf('&', amp + 1)
            }
        }
        sb.append(str, copied, str.length)
        return sb.toString()
    }

    private fun decodeXmlEntity(name: String): String? = when (name) {
        "quot" -> "\""
        "apos" -> "'"
        "lt" -> "<"
        "gt" -> ">"
        "amp" -> "&"
        else -> {
            val codePoint = when {
                name.length > 2 && name[0] == '#' && (name[1] == 'x' || name[1] == 'X') -> name.substring(2).toIntOrNull(16)
                name.length > 1 && name[0] == '#' && name.substring(1).all { it in '0'..'9' } -> name.substring(1).toIntOrNull()
                else -> null
            }
            when {
                codePoint == null || codePoint < 0 || codePoint > 0x10FFFF -> null
                codePoint < 0x10000 -> codePoint.toChar().toString()
                else -> {
                    val offset = codePoint - 0x10000
                    charArrayOf((0xD800 + (offset shr 10)).toChar(), (0xDC00 + (offset and 0x3FF)).toChar()).concatToString()
                }
            }
        }
    }

    private val isoDateRegex = Regex("""^(\d{4})-(\d{2})-(\d{2})""")

    fun parseCreatedTimestamp(raw: String): Long? {
        val clean = raw.trim()
        if (clean.isEmpty()) return null

        clean.toLongOrNull()?.let { num ->
            return if (num < 10_000_000_000L) num * 1000L else num
        }

        val match = isoDateRegex.find(clean)
        if (match != null) {
            val year = match.groupValues[1].toIntOrNull() ?: return null
            val month = match.groupValues[2].toIntOrNull() ?: return null
            val day = match.groupValues[3].toIntOrNull() ?: return null
            return epochMillisFromDate(year, month, day)
        }

        return null
    }

    private fun epochMillisFromDate(year: Int, month: Int, day: Int): Long {
        var y = year
        var m = month
        if (m <= 2) {
            y -= 1
            m += 12
        }
        val era = y / 400
        val yoe = y - era * 400
        val doy = (153 * (m - 3) + 2) / 5 + day - 1
        val doe = yoe * 365 + yoe / 4 - yoe / 100 + doy
        val days = era * 146097L + doe - 719468L
        return days * 86400_000L
    }

    private fun createParsedPuzzleFromAttributes(
        attrs: Map<String, String>,
        folderName: String?,
        defaultCreated: Long? = null
    ): ParsedPuzzle? {
        val cellsData = attrs["cells_data"] ?: attrs["data"] ?: return null
        val resolvedFolderName = folderName?.ifBlank { null }
            ?: attrs["folder"]?.ifBlank { null }
            ?: attrs["folder_name"]?.ifBlank { null }
            ?: attrs["category"]?.ifBlank { null }
        val originalValues = attrs["original_values"]
        val orig = if (!originalValues.isNullOrBlank() && originalValues.length >= 81) {
            originalValues
        } else {
            originalValuesFromCellsData(cellsData) ?: try {
                val (deserializedBoard, _) = SudokuBoard.deserialize(cellsData, false)
                deserializedBoard.originalValues
            } catch (_: Exception) {
                try {
                    SudokuBoard.fromString(cellsData, false).originalValues
                } catch (_: Exception) {
                    return null
                }
            }
        }

        val createdAttr = attrs["created"]?.let { parseCreatedTimestamp(it) }
            ?: defaultCreated
            ?: currentTimeMillis()

        return ParsedPuzzle(
            folderName = resolvedFolderName,
            originalValues = orig,
            created = createdAttr,
            state = attrs["state"]?.toIntOrNull() ?: SudokuGame.GAME_STATE_NOT_STARTED,
            time = attrs["time"]?.toLongOrNull() ?: 0L,
            mistakeCounter = attrs["mistake_counter"]?.toIntOrNull(),
            hintUsage = attrs["hint_usage"]?.toIntOrNull(),
            lastPlayed = attrs["last_played"]?.toLongOrNull() ?: 0L,
            cellsData = cellsData,
            commandStack = attrs["command_stack"],
            userNote = attrs["user_note"] ?: attrs["note"] ?: "",
            ratingLevel = attrs["rating_level"]?.toIntOrNull() ?: 0,
            ratingValue = attrs["rating_value"]?.toIntOrNull() ?: 0,
            suid = attrs["suid"],
            solution = attrs["solution"],
            ratingStrategies = attrs["rating_strategies"],
            ratingVersion = attrs["rating_version"]?.toIntOrNull() ?: 0
        )
    }

    /**
     * Reads the starting clues straight from plain 81-digit, version 4 or version 5 cell data (the formats the app exports), without
     * building a [SudokuBoard]: large imports parse every game once to count it and once to import it.
     * Gives the same result as `SudokuBoard.deserialize(cellsData, false).first.originalValues`, or null for
     * any other format or anything unexpected, so the caller can fall back to the full deserialization.
     */
    internal fun originalValuesFromCellsData(cellsData: String): String? {
        if (cellsData.length == 81) {
            // Plain clues, `0` or `.` for an empty cell: how untouched puzzles are exported.
            val clues = StringBuilder(81)
            for (ch in cellsData) {
                clues.append(
                    when (ch) {
                        in '0'..'9' -> ch
                        '.' -> '0'
                        else -> return null
                    }
                )
            }
            return clues.toString()
        }
        val header = "version: "
        if (!cellsData.startsWith(header)) return null
        val headerEnd = cellsData.indexOf('\n')
        if (headerEnd < 0) return null
        val fieldsPerCell = when (cellsData.substring(header.length, headerEnd).trim()) {
            "4" -> 4 // value|primary marks|secondary marks|editable|
            "5" -> 5 // value|primary marks|secondary marks|color|editable|
            else -> return null
        }
        val result = StringBuilder(81)
        var pos = headerEnd + 1
        repeat(81) {
            val value = cellsData.getOrNull(pos) ?: return null
            if (value !in '0'..'9' || cellsData.getOrNull(pos + 1) != '|') return null
            pos += 2
            repeat(fieldsPerCell - 2) {
                val end = cellsData.indexOf('|', pos)
                if (end < 0) return null
                for (i in pos until end) if (cellsData[i] == '\n') return null
                pos = end + 1
            }
            val editable = cellsData.getOrNull(pos) ?: return null
            if (editable != '0' && editable != '1') return null
            pos++
            if (pos < cellsData.length) {
                if (cellsData[pos] != '|') return null
                pos++
            }
            result.append(if (editable == '1') '0' else value)
        }
        // Anything after the 81st cell is ignored by the full deserialization only when it is on a later line.
        if (pos < cellsData.length && cellsData[pos] != '\n') return null
        return result.toString()
    }

    internal fun parseSuid(encoded: String): ParsedPuzzle? {
        return try {
            val plainData = SuidGenerator3F().decode(encoded)
            if (plainData.length != 81) return null
            val (board, _) = SudokuBoard.deserialize(plainData, false)
            ParsedPuzzle(board = board, suid = encoded)
        } catch (_: Exception) {
            null
        }
    }

    private val whitespaceRegex = Regex("""\s+""")

    private fun isValid81(str: String): Boolean {
        if (str.length != 81) return false
        for (i in 0 until 81) {
            val c = str[i]
            if (c !in '0'..'9' && c != '.') return false
        }
        return true
    }

    private fun findContiguous81(str: String): String? {
        var count = 0
        var start = -1
        for (i in str.indices) {
            val c = str[i]
            if (c in '0'..'9' || c == '.') {
                if (count == 0) start = i
                count++
                if (count == 81) {
                    return str.substring(start, start + 81)
                }
            } else {
                count = 0
                start = -1
            }
        }
        return null
    }

    /** Parses plain text / SDM input line by line, numbering the puzzles found across all lines. */
    private class PlainTextLineParser {
        private var lineIndex = 0

        fun parseLine(line: String): ParsedPuzzle? {
            val clean = line.trim()
            if (clean.isEmpty()) return null

            if (clean.startsWith("SUID:", ignoreCase = true)) {
                val encoded = clean.substring(5).trim()
                val decoded = parseSuid(encoded)
                if (decoded != null) {
                    lineIndex++
                    return decoded
                }
            }

            if (clean.length in 20..40 && clean.all { it.isLetterOrDigit() }) {
                val decoded = parseSuid(clean)
                if (decoded != null) {
                    lineIndex++
                    return decoded
                }
            }

            if (clean.length < 81) return null

            // 1. Direct 81-char SDM check (fast path)
            if (clean.length == 81 && isValid81(clean)) {
                lineIndex++
                return ParsedPuzzle(
                    originalValues = clean.replace('.', '0'),
                    userNote = "#$lineIndex"
                )
            }

            // 2. Whitespace-separated tokens (SEPB: "<hash> <81-digits> <rating>", or SDM with index)
            val tokens = clean.split(whitespaceRegex)
            var puzzleStr: String? = null
            var note: String? = null
            var ratingVal = 0

            for (i in tokens.indices) {
                val token = tokens[i]
                if (token.length == 81 && isValid81(token)) {
                    puzzleStr = token.replace('.', '0')
                    if (i > 0) {
                        note = "#${tokens[0]}"
                    }
                    if (i + 1 < tokens.size) {
                        val ratingFloat = tokens[i + 1].toFloatOrNull()
                        if (ratingFloat != null) {
                            ratingVal = (ratingFloat * 10).toInt()
                        }
                    }
                    break
                }
            }

            if (puzzleStr != null) {
                lineIndex++
                return ParsedPuzzle(
                    originalValues = puzzleStr,
                    userNote = note ?: "#$lineIndex",
                    ratingValue = ratingVal
                )
            }

            // 3. Fallback: search for 81 contiguous puzzle characters
            val extracted = findContiguous81(clean) ?: return null
            lineIndex++
            return ParsedPuzzle(
                originalValues = extracted.replace('.', '0'),
                userNote = "#$lineIndex"
            )
        }
    }

    /**
     * Exports a single puzzle into OpenSudoku v3 XML format.
     */
    fun exportToXml(folderName: String, game: SudokuGame): String {
        return exportToXml(folderName, listOf(game))
    }

    /**
     * Exports a list of puzzles into OpenSudoku v3 XML format.
     */
    fun exportToXml(folderName: String, games: List<SudokuGame>): String {
        return buildString(256 + games.size * 950) {
            exportToXmlTo(folderName, games, this)
        }
    }

    /**
     * Streams a list of puzzles into OpenSudoku v3 XML format directly to [out].
     */
    fun exportToXmlTo(folderName: String, games: Iterable<SudokuGame>, out: Appendable) {
        out.appendLine("""<?xml version="1.0" encoding="utf-8"?>""")
        out.appendLine("""<opensudoku version="3">""")
        out.append("""  <folder name="""")
        appendXmlEscaped(out, folderName)
        out.append("""" created="""").append(currentTimeMillis().toString()).appendLine("""">""")
        for (game in games) {
            appendGameXml(out, game)
        }
        out.appendLine("""  </folder>""")
        out.appendLine("""</opensudoku>""")
    }

    /**
     * Exports all folders and puzzles into a single OpenSudoku v3 XML backup document.
     */
    fun exportAllToXml(foldersWithGames: Iterable<Pair<FolderInfo, Iterable<SudokuGame>>>): String {
        return buildString {
            exportAllToXmlTo(foldersWithGames, this)
        }
    }

    fun exportAllToXml(foldersWithGames: Sequence<Pair<FolderInfo, Iterable<SudokuGame>>>): String {
        return exportAllToXml(foldersWithGames.asIterable())
    }

    /**
     * Streams all folders and puzzles into a single OpenSudoku v3 XML backup document directly to [out].
     */
    fun exportAllToXmlTo(foldersWithGames: Iterable<Pair<FolderInfo, Iterable<SudokuGame>>>, out: Appendable) {
        out.appendLine("""<?xml version="1.0" encoding="utf-8"?>""")
        out.appendLine("""<opensudoku version="3">""")
        for ((folder, games) in foldersWithGames) {
            out.append("""  <folder name="""")
            appendXmlEscaped(out, folder.name)
            out.append("""" created="""").append(folder.created.toString()).appendLine("""">""")
            for (game in games) {
                appendGameXml(out, game)
            }
            out.appendLine("""  </folder>""")
        }
        out.appendLine("""</opensudoku>""")
    }

    fun exportAllToXmlTo(foldersWithGames: Sequence<Pair<FolderInfo, Iterable<SudokuGame>>>, out: Appendable) {
        exportAllToXmlTo(foldersWithGames.asIterable(), out)
    }

    private fun appendGameXml(out: Appendable, game: SudokuGame) {
        out.append("""    <game created="""").append(game.created.toString())
            .append("""" state="""").append(game.state.toString())
            .append("""" time="""").append(game.playingDuration.toString())
            .append("""" mistake_counter="""").append((game.mistakeCounter ?: 0).toString())
            .append("""" hint_usage="""").append((game.hintUsage ?: 0).toString())
            .append("""" last_played="""").append(game.lastPlayed.toString())
            .append("""" cells_data="""")
        val cellsData = game.serializeBoardForExport()
        val commandStack = game.serializeCommandStackForExport()
        val clues = game.cluesIfUntouched(cellsData, commandStack)
        if (clues != null) {
            out.append(clues).append("""" command_stack="""")
        } else {
            appendXmlEscaped(out, cellsData)
            out.append("""" command_stack="""")
            appendXmlEscaped(out, commandStack)
        }
        out.append("""" user_note="""")
        appendXmlEscaped(out, game.userNote)
        out.append("""" rating_version="""").append(game.ratingVersion.toString())
            .append("""" rating_level="""").append(game.ratingLevel.toString())
            .append("""" rating_value="""").append(game.ratingValue.toString())
            .append("""" rating_strategies="""").append(ratingStrategiesSerialize(game.ratingStrategies))
            .appendLine("""" />""")
    }

    /**
     * Exports puzzles to SDM format (one 81-character puzzle per line).
     */
    fun exportToSdm(games: List<SudokuGame>): String {
        return games.joinToString("\n") { it.getOriginalValuesForExport() }
    }

    /**
     * Exports a single puzzle to an 81-character string.
     */
    fun exportSinglePuzzle(game: SudokuGame): String {
        return game.getOriginalValuesForExport()
    }

    private fun appendXmlEscaped(out: Appendable, str: String) {
        for (i in 0 until str.length) {
            when (val ch = str[i]) {
                '&' -> out.append("&amp;")
                '<' -> out.append("&lt;")
                '>' -> out.append("&gt;")
                '"' -> out.append("&quot;")
                '\'' -> out.append("&apos;")
                '\n' -> out.append("&#10;")
                '\r' -> out.append("&#13;")
                else -> out.append(ch)
            }
        }
    }

    /**
     * Checks if any parsed puzzle has an explicit folder name.
     * Only .opensudoku XML format with <folder> elements defines folder names.
     */
    fun hasExplicitFolderNames(puzzles: List<ParsedPuzzle>): Boolean {
        return puzzles.any { !it.folderName.isNullOrBlank() }
    }

    /**
     * Extracts a user-friendly suggested folder name from a file name.
     * E.g. "hard.txt" -> "Hard", "sudoku17.sdm" -> "Sudoku17".
     */
    fun suggestFolderNameFromFileName(fileName: String?): String {
        val base = fileName?.substringBeforeLast('.').orEmpty().trim()
        return if (base.isNotBlank()) {
            base.replaceFirstChar { if (it.isLowerCase()) it.titlecase() else it.toString() }
        } else {
            "Imported"
        }
    }

    /**
     * Computes a unique folder name if the suggested name already exists.
     * E.g. "Hard" -> "Hard 2" if "Hard" exists, "Hard 3" if "Hard 2" exists.
     */
    fun suggestUniqueFolderName(baseName: String, existingFolderNames: Collection<String>): String {
        val rawClean = baseName.trim().ifEmpty { "Imported" }
        val clean = rawClean.replaceFirstChar { if (it.isLowerCase()) it.titlecase() else it.toString() }
        if (existingFolderNames.none { it.equals(clean, ignoreCase = true) }) {
            return clean
        }
        var counter = 2
        while (existingFolderNames.any { it.equals("$clean $counter", ignoreCase = true) }) {
            counter++
        }
        return "$clean $counter"
    }
}
