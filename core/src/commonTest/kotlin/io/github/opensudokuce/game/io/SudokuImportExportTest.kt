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

import io.kotest.matchers.collections.shouldHaveSize
import io.kotest.matchers.shouldBe
import io.kotest.matchers.string.shouldContain
import io.github.opensudokuce.game.CellMarks
import io.github.opensudokuce.game.SudokuBoard
import io.github.opensudokuce.game.SudokuGame
import io.github.opensudokuce.game.nextstep.StrategyIds
import io.github.opensudokuce.game.suid.SuidGenerator3F
import kotlin.test.Test

class SudokuImportExportTest {

    private val sampleSdm1 = "003020600900305001001806400008102900700000008006708200002609500800203009005010300"
    private val sampleSdm2 = "200080300060070084030500209000105408000000000402706000301007040720040060004010003"

    @Test
    fun parseSingleLineSdm() {
        val puzzles = SudokuImportExport.parse(sampleSdm1)
        puzzles shouldHaveSize 1
        puzzles[0].board.originalValues shouldBe sampleSdm1
    }

    @Test
    fun parseMultiLineSdm() {
        val sdm = "$sampleSdm1\n$sampleSdm2\n"
        val puzzles = SudokuImportExport.parse(sdm)
        puzzles shouldHaveSize 2
        puzzles[0].board.originalValues shouldBe sampleSdm1
        puzzles[1].board.originalValues shouldBe sampleSdm2
    }

    @Test
    fun parseSdmWithDots() {
        val dotSdm = sampleSdm1.replace('0', '.')
        val puzzles = SudokuImportExport.parse(dotSdm)
        puzzles shouldHaveSize 1
        puzzles[0].board.originalValues shouldBe sampleSdm1
    }

    @Test
    fun exportAndImportXml() {
        val (board, _) = SudokuBoard.deserialize(sampleSdm1, false)
        val game = SudokuGame(board).apply {
            folderId = 42L
            userNote = "Test Note & Special <Chars>"
            mistakeCounter = 3
        }

        val xml = SudokuImportExport.exportToXml("Challenging Puzzles", listOf(game))
        xml shouldContain "<opensudoku version=\"3\">"
        xml shouldContain "name=\"Challenging Puzzles\""
        xml shouldContain "user_note=\"Test Note &amp; Special &lt;Chars&gt;\""

        val parsed = SudokuImportExport.parse(xml)
        parsed shouldHaveSize 1
        parsed[0].folderName shouldBe "Challenging Puzzles"
        parsed[0].userNote shouldBe "Test Note & Special <Chars>"
        parsed[0].originalValues shouldBe sampleSdm1
        parsed[0].board.originalValues shouldBe sampleSdm1
    }

    @Test
    fun exportToSdmFormat() {
        val (board1, _) = SudokuBoard.deserialize(sampleSdm1, false)
        val (board2, _) = SudokuBoard.deserialize(sampleSdm2, false)
        val games = listOf(SudokuGame(board1), SudokuGame(board2))

        val sdm = SudokuImportExport.exportToSdm(games)
        sdm shouldBe "$sampleSdm1\n$sampleSdm2"
    }

    @Test
    fun exportSinglePuzzleTest() {
        val (board, _) = SudokuBoard.deserialize(sampleSdm1, false)
        val game = SudokuGame(board)
        SudokuImportExport.exportSinglePuzzle(game) shouldBe sampleSdm1
    }

    @Test
    fun exportSinglePuzzleToXmlTest() {
        val (board, _) = SudokuBoard.deserialize(sampleSdm1, false)
        val game = SudokuGame(board).apply {
            id = 7L
            userNote = "Single puzzle export note"
            ratingLevel = 1
            ratingValue = 15
        }
        val xml = SudokuImportExport.exportToXml("Medium Puzzles", game)
        xml shouldContain "<opensudoku version=\"3\">"
        xml shouldContain "name=\"Medium Puzzles\""
        xml shouldContain "user_note=\"Single puzzle export note\""

        val parsed = SudokuImportExport.parse(xml)
        parsed shouldHaveSize 1
        parsed[0].folderName shouldBe "Medium Puzzles"
        parsed[0].userNote shouldBe "Single puzzle export note"
        parsed[0].board.originalValues shouldBe sampleSdm1
    }

    @Test
    fun exportSinglePuzzleWithRatingToXmlTest() {
        val (board, _) = SudokuBoard.deserialize(sampleSdm1, false)
        val game = SudokuGame(board).apply {
            id = 8L
            userNote = "Rating test"
            ratingVersion = 2
            ratingLevel = 3
            ratingValue = 42
            ratingStrategies = mapOf(StrategyIds.NAKED_SINGLE to 4, StrategyIds.HIDDEN_PAIR to 1)
        }
        val xml = SudokuImportExport.exportToXml("Rated Puzzles", game)
        xml shouldContain "rating_version=\"2\""
        xml shouldContain "rating_level=\"3\""
        xml shouldContain "rating_value=\"42\""
        xml shouldContain "rating_strategies=\"S5*4S12*1\""

        val parsed = SudokuImportExport.parse(xml)
        parsed shouldHaveSize 1
        parsed[0].ratingVersion shouldBe 2
        parsed[0].ratingLevel shouldBe 3
        parsed[0].ratingValue shouldBe 42
        parsed[0].ratingStrategies shouldBe "S5*4S12*1"

        val restoredGame = parsed[0].toSudokuGame(targetFolderId = 1L)
        restoredGame.ratingVersion shouldBe 2
        restoredGame.ratingLevel shouldBe 3
        restoredGame.ratingValue shouldBe 42
        restoredGame.ratingStrategies shouldBe mapOf(StrategyIds.NAKED_SINGLE to 4, StrategyIds.HIDDEN_PAIR to 1)
    }

    @Test
    fun parseEmptyOrInvalidText() {
        SudokuImportExport.parse("") shouldHaveSize 0
        SudokuImportExport.parse("   ") shouldHaveSize 0
        SudokuImportExport.parse("short string") shouldHaveSize 0
    }

    @Test
    fun parseXmlWithEscapedQuotesAndSingleQuotes() {
        val (board, _) = SudokuBoard.deserialize(sampleSdm1, false)
        val game = SudokuGame(board).apply { userNote = "Note \"1\"" }
        val xml = SudokuImportExport.exportToXml("Folder \"Quotes\" Test", game)

        val parsed = SudokuImportExport.parse(xml)
        parsed shouldHaveSize 1
        parsed[0].folderName shouldBe "Folder \"Quotes\" Test"
        parsed[0].userNote shouldBe "Note \"1\""

        // Test single quotes and whitespace around =
        val singleQuoteXml = """
            <opensudoku version='3'>
                <folder name = 'Single Quote Folder'>
                    <game cells_data = '$sampleSdm1' user_note = 'Test note' />
                </folder>
            </opensudoku>
        """.trimIndent()
        val parsedSingle = SudokuImportExport.parse(singleQuoteXml)
        parsedSingle shouldHaveSize 1
        parsedSingle[0].folderName shouldBe "Single Quote Folder"
        parsedSingle[0].userNote shouldBe "Test note"

        // Test standalone game element with direct folder attribute
        val standaloneFolderXml = """
            <opensudoku version="3">
                <game folder="Direct Game Folder" cells_data="$sampleSdm1" />
                <game folder_name="Direct Game Folder 2" cells_data="$sampleSdm2" />
            </opensudoku>
        """.trimIndent()
        val parsedStandalone = SudokuImportExport.parse(standaloneFolderXml)
        parsedStandalone shouldHaveSize 2
        parsedStandalone[0].folderName shouldBe "Direct Game Folder"
        parsedStandalone[1].folderName shouldBe "Direct Game Folder 2"
    }

    @Test
    fun exportAllToXmlTest() {
        val (board1, _) = SudokuBoard.deserialize(sampleSdm1, false)
        val (board2, _) = SudokuBoard.deserialize(sampleSdm2, false)

        val folder1 = io.github.opensudokuce.game.FolderInfo(id = 1L, name = "Folder A", created = 1000L)
        val folder2 = io.github.opensudokuce.game.FolderInfo(id = 2L, name = "Folder B", created = 2000L)

        val game1 = SudokuGame(board1).apply { userNote = "Note 1" }
        val game2 = SudokuGame(board2).apply { userNote = "Note 2" }

        val backupXml = SudokuImportExport.exportAllToXml(
            listOf(
                folder1 to listOf(game1),
                folder2 to listOf(game2)
            )
        )

        backupXml.contains("""<folder name="Folder A"""") shouldBe true
        backupXml.contains("""<folder name="Folder B"""") shouldBe true

        // Verify roundtrip parsing
        val parsed = SudokuImportExport.parse(backupXml)
        parsed shouldHaveSize 2
        parsed[0].folderName shouldBe "Folder A"
        parsed[0].userNote shouldBe "Note 1"
        parsed[1].folderName shouldBe "Folder B"
        parsed[1].userNote shouldBe "Note 2"
    }

    @Test
    fun streamedParsingMatchesWholeTextParsing() {
        val (board1, _) = SudokuBoard.deserialize(sampleSdm1, false)
        val (board2, _) = SudokuBoard.deserialize(sampleSdm2, false)
        val xml = SudokuImportExport.exportAllToXml(
            listOf(
                io.github.opensudokuce.game.FolderInfo(id = 1L, name = "Łatwe – żółć", created = 1000L) to
                    listOf(SudokuGame(board1).apply { userNote = "Zażółć 🧩 \"gęślą\"\njaźń" }),
                io.github.opensudokuce.game.FolderInfo(id = 2L, name = "数独", created = 2000L) to
                    listOf(SudokuGame(board2).apply { userNote = "Ünïcödé" })
            )
        )
        val sdm = "$sampleSdm1\r\n\r\n12 $sampleSdm2 3.5\n"

        for (text in listOf(xml, sdm)) {
            val expected = SudokuImportExport.parse(text)
            expected.isNotEmpty() shouldBe true
            // Bytes in 5-byte reads split tags, attribute values and multi-byte UTF-8 characters across chunks.
            val bytes = text.encodeToByteArray()
            val source = object : io.github.opensudokuce.platform.ByteSource {
                var position = 0
                override fun read(buffer: ByteArray, offset: Int, length: Int): Int {
                    if (position >= bytes.size) return -1
                    val count = minOf(length, 5, bytes.size - position)
                    bytes.copyInto(buffer, offset, position, position + count)
                    position += count
                    return count
                }

                override fun close() {}
            }
            val streamed = Utf8TextChunkReader(source, bufferSize = 8).use { reader ->
                SudokuImportExport.parseSequence(reader).toList()
            }
            streamed.map { listOf(it.folderName, it.originalValues, it.userNote, it.cellsData, it.ratingValue) } shouldBe
                expected.map { listOf(it.folderName, it.originalValues, it.userNote, it.cellsData, it.ratingValue) }
        }
    }

    @Test
    fun parseSepbFormat() {
        val sepbLine = "00015097c6c3 083020090000800100029300008000098700070000060006740000300006980002005000010030540  7.2\n" +
                "0001d2888928 200050006010000090600801003007090600000703000900080002100000005060902010003060200  7.1"
        val puzzles = SudokuImportExport.parse(sepbLine)
        puzzles shouldHaveSize 2
        puzzles[0].originalValues shouldBe "083020090000800100029300008000098700070000060006740000300006980002005000010030540"
        puzzles[0].userNote shouldBe "#00015097c6c3"
        puzzles[0].ratingValue shouldBe 72
        puzzles[1].originalValues shouldBe "200050006010000090600801003007090600000703000900080002100000005060902010003060200"
        puzzles[1].userNote shouldBe "#0001d2888928"
        puzzles[1].ratingValue shouldBe 71
    }

    @Test
    fun parseSuidFormat() {
        val uniquePuzzle = "530070000600195000098000060800060003400803001700020006060000280000419005000080079"
        val board = SudokuBoard.fromString(uniquePuzzle, false)
        val suid = SuidGenerator3F().encode(board)

        // Standard SUID: prefix
        val parsed1 = SudokuImportExport.parse("SUID:$suid")
        parsed1 shouldHaveSize 1
        parsed1[0].board.originalValues shouldBe uniquePuzzle
        parsed1[0].suid shouldBe suid

        // Case-insensitive prefix and spaces
        val parsed2 = SudokuImportExport.parse("suid:  $suid  ")
        parsed2 shouldHaveSize 1
        parsed2[0].board.originalValues shouldBe uniquePuzzle
        parsed2[0].suid shouldBe suid

        // Raw base62 SUID without prefix
        val parsed3 = SudokuImportExport.parse(suid)
        parsed3 shouldHaveSize 1
        parsed3[0].board.originalValues shouldBe uniquePuzzle
        parsed3[0].suid shouldBe suid
    }

    @Test
    fun parseMultiLineWithSuid() {
        val uniquePuzzle = "530070000600195000098000060800060003400803001700020006060000280000419005000080079"
        val board = SudokuBoard.fromString(uniquePuzzle, false)
        val suid = SuidGenerator3F().encode(board)
        val multiLine = "SUID:$suid\n$sampleSdm2\n"
        val puzzles = SudokuImportExport.parse(multiLine)
        puzzles shouldHaveSize 2
        puzzles[0].board.originalValues shouldBe uniquePuzzle
        puzzles[0].suid shouldBe suid
        puzzles[1].board.originalValues shouldBe sampleSdm2
    }

    @Test
    fun hasExplicitFolderNamesDetection() {
        val withFolder = listOf(
            ParsedPuzzle(originalValues = sampleSdm1, folderName = "Hard"),
            ParsedPuzzle(originalValues = sampleSdm2, folderName = null)
        )
        SudokuImportExport.hasExplicitFolderNames(withFolder) shouldBe true

        val withoutFolder = listOf(
            ParsedPuzzle(originalValues = sampleSdm1, folderName = null),
            ParsedPuzzle(originalValues = sampleSdm2, folderName = "")
        )
        SudokuImportExport.hasExplicitFolderNames(withoutFolder) shouldBe false

        SudokuImportExport.hasExplicitFolderNames(emptyList()) shouldBe false
    }

    @Test
    fun suggestFolderNameFromFileName() {
        SudokuImportExport.suggestFolderNameFromFileName("hard.txt") shouldBe "Hard"
        SudokuImportExport.suggestFolderNameFromFileName("my_expert_puzzles.sdm") shouldBe "My_expert_puzzles"
        SudokuImportExport.suggestFolderNameFromFileName("Diabolical.opensudoku") shouldBe "Diabolical"
        SudokuImportExport.suggestFolderNameFromFileName("sudoku17") shouldBe "Sudoku17"
        SudokuImportExport.suggestFolderNameFromFileName("") shouldBe "Imported"
        SudokuImportExport.suggestFolderNameFromFileName(null) shouldBe "Imported"
    }

    @Test
    fun suggestUniqueFolderName() {
        val existing = listOf("Easy", "Medium", "Hard", "Hard 2")
        SudokuImportExport.suggestUniqueFolderName("Expert", existing) shouldBe "Expert"
        SudokuImportExport.suggestUniqueFolderName("Hard", existing) shouldBe "Hard 3"
        SudokuImportExport.suggestUniqueFolderName("hard", existing) shouldBe "Hard 3"
        SudokuImportExport.suggestUniqueFolderName("Easy", existing) shouldBe "Easy 2"
        SudokuImportExport.suggestUniqueFolderName("", existing) shouldBe "Imported"
    }

    @Test
    fun getTimestampFormatTest() {
        val timestamp = io.github.opensudokuce.game.getTimestamp()
        val regex = Regex("""^\d{4}-\d{2}-\d{2}_\d{2}-\d{2}-\d{2}$""")
        (regex.matches(timestamp)) shouldBe true
    }

    @Test
    fun parseLegacyV1XmlWithChildTags() {
        val legacyV1Xml = """
            <opensudoku>
                <name>Legacy Easy Folder</name>
                <created>2009-05-15</created>
                <game data="$sampleSdm1" note="Legacy Note 1" />
                <game data="$sampleSdm2" note="Legacy Note 2" />
            </opensudoku>
        """.trimIndent()

        val parsed = SudokuImportExport.parse(legacyV1Xml)
        parsed shouldHaveSize 2
        parsed[0].folderName shouldBe "Legacy Easy Folder"
        parsed[0].userNote shouldBe "Legacy Note 1"
        parsed[0].created shouldBe 1242345600000L
        parsed[0].originalValues shouldBe sampleSdm1

        parsed[1].folderName shouldBe "Legacy Easy Folder"
        parsed[1].userNote shouldBe "Legacy Note 2"
        parsed[1].created shouldBe 1242345600000L
        parsed[1].originalValues shouldBe sampleSdm2
    }

    @Test
    fun parseCreatedTimestampTest() {
        SudokuImportExport.parseCreatedTimestamp("2009-05-15") shouldBe 1242345600000L
        SudokuImportExport.parseCreatedTimestamp("1242345600000") shouldBe 1242345600000L
        SudokuImportExport.parseCreatedTimestamp("1242345600") shouldBe 1242345600000L
        SudokuImportExport.parseCreatedTimestamp("") shouldBe null
    }

    @Test
    fun parseOpenSudokuV2Xml() {
        val v2Xml = """
            <opensudoku version="2">
                <folder name="Medium Puzzles v2" created="1250000000000">
                    <game data="$sampleSdm1" state="1" time="120000" created="1250000001000" last_played="1250000002000" note="v2 Note 1" />
                    <game data="$sampleSdm2" state="0" time="0" created="1250000003000" last_played="0" note="v2 Note 2" />
                </folder>
            </opensudoku>
        """.trimIndent()

        val parsed = SudokuImportExport.parse(v2Xml)
        parsed shouldHaveSize 2
        parsed[0].folderName shouldBe "Medium Puzzles v2"
        parsed[0].userNote shouldBe "v2 Note 1"
        parsed[0].created shouldBe 1250000001000L
        parsed[0].lastPlayed shouldBe 1250000002000L
        parsed[0].state shouldBe 1
        parsed[0].time shouldBe 120000L
        parsed[0].originalValues shouldBe sampleSdm1

        parsed[1].folderName shouldBe "Medium Puzzles v2"
        parsed[1].userNote shouldBe "v2 Note 2"
        parsed[1].created shouldBe 1250000003000L
        parsed[1].originalValues shouldBe sampleSdm2
    }

    @Test
    fun exportAndImportSuidFormat() {
        val uniquePuzzle = "530070000600195000098000060800060003400803001700020006060000280000419005000080079"
        val (board, _) = SudokuBoard.deserialize(uniquePuzzle, false)
        val game = SudokuGame(board).apply {
            // Simulate user playing the puzzle: enter values into empty cells
            setCellValue(this.board.getCell(0, 2), 4, false)
            setCellValue(this.board.getCell(0, 3), 1, false)
            playingDuration = 120L
            userNote = "In progress note"
        }

        // Export to SUID
        val suid = SuidGenerator3F().encode(game.board)
        val exportedSuidText = "SUID:$suid"

        // Import SUID
        val parsed = SudokuImportExport.parse(exportedSuidText)
        parsed shouldHaveSize 1

        val importedPuzzle = parsed[0]
        importedPuzzle.suid shouldBe suid
        importedPuzzle.board.originalValues shouldBe uniquePuzzle

        // Verify that imported puzzle has NO user-inputted values (only initial starting clues)
        importedPuzzle.board.getCell(0, 2).value shouldBe 0
        importedPuzzle.board.getCell(0, 2).isEditable shouldBe true
        importedPuzzle.board.getCell(0, 3).value shouldBe 0
        importedPuzzle.board.getCell(0, 3).isEditable shouldBe true

        // Verify starting clue cell (0, 0) remains 5
        importedPuzzle.board.getCell(0, 0).value shouldBe 5
        importedPuzzle.board.getCell(0, 0).isEditable shouldBe false
    }

    @Test
    fun toSudokuGamePreservesCommandStackTest() {
        val (board, _) = SudokuBoard.deserialize(sampleSdm1, false)
        val game = SudokuGame(board).apply {
            folderId = 10L
            userNote = "Command stack test"
            // Perform a manual move on an editable (empty) cell
            setCellValue(this.board.getCell(0, 0), 4, true)
        }

        // Export to XML
        val xml = SudokuImportExport.exportToXml("In Progress Folder", listOf(game))
        val parsed = SudokuImportExport.parse(xml)
        parsed shouldHaveSize 1
        (parsed[0].commandStack.isNullOrEmpty()) shouldBe false

        // Convert ParsedPuzzle to SudokuGame via toSudokuGame
        val restoredGame = parsed[0].toSudokuGame(targetFolderId = 10L)
        restoredGame.hasSomethingToUndo() shouldBe true

        // Undo the move on the restored SudokuGame
        restoredGame.undo()
        restoredGame.board.getCell(0, 0).value shouldBe 0
    }

    @Test
    fun lazyGameExportKeepsCommandStackWithoutLoadingBoard() {
        val (board, _) = SudokuBoard.deserialize(sampleSdm1, false)
        val played = SudokuGame(board).apply {
            setCellValue(this.board.getCell(0, 0), 4, true)
        }
        val cellsData = played.board.serialize()
        val commandStackData = played.commandStack.serialize()

        var boardLoads = 0
        val lazyGame = SudokuGame(
            boardProvider = {
                boardLoads++
                SudokuBoard.deserialize(cellsData, false)
            },
            serializedCommandStack = commandStackData,
            rawCellsData = cellsData,
            rawOriginalValues = sampleSdm1
        )

        val xml = SudokuImportExport.exportToXml("Lazy", listOf(lazyGame))
        boardLoads shouldBe 0

        val restoredGame = SudokuImportExport.parse(xml)[0].toSudokuGame(targetFolderId = 1L)
        restoredGame.board.getCell(0, 0).value shouldBe 4
        restoredGame.hasSomethingToUndo() shouldBe true
        restoredGame.undo()
        restoredGame.board.getCell(0, 0).value shouldBe 0
    }

    @Test
    fun parseXmlWithNumericEntitiesInAttributesTest() {
        val xml = """
            <opensudoku>
                <folder name="Test Folder">
                    <game cells_data="version: 4&#10;6|0|0|0|0|0|0|1|0|0|0|1|0|0|0|1|0|0|0|1|8|0|0|0|0|0|0|1|0|0|0|1|0|0|0|1|0|0|0|1|9|0|0|0|8|0|0|0|1|0|0|0|0|0|0|1|0|0|0|1|0|0|0|1|4|0|0|0|0|0|0|1|0|0|0|1|2|0|0|0|0|0|0|1|6|0|0|0|4|0|0|0|0|0|0|1|0|0|0|1|0|0|0|1|0|0|0|1|0|0|0|1|5|0|0|0|6|0|0|0|0|0|0|1|0|0|0|1|4|0|0|0|0|0|0|1|0|0|0|1|7|0|0|0|0|0|0|1|0|0|0|1|2|0|0|0|0|0|0|1|0|0|0|1|0|0|0|1|3|0|0|0|0|0|0|1|0|0|0|1|3|0|0|0|0|0|0|1|0|0|0|1|2|0|0|0|0|0|0|1|0|0|0|1|1|0|0|0|5|0|0|0|0|0|0|1|0|0|0|1|0|0|0|1|0|0|0|1|0|0|0|1|2|0|0|0|9|0|0|0|0|0|0|1|6|0|0|0|0|0|0|1|0|0|0|1|6|0|0|0|0|0|0|1|0|0|0|1|0|0|0|1|1|0|0|0|7|0|0|0|8|0|0|0|0|0|0|1|0|0|0|1|0|0|0|1|0|0|0|1|7|0|0|0|0|0|0|1|0|0|0|1|0|0|0|1|0|0|0|1|1|0|0|0|"/>
                </folder>
            </opensudoku>
        """.trimIndent()

        val parsed = SudokuImportExport.parse(xml)
        parsed shouldHaveSize 1
        parsed[0].board.getCell(0, 0).value shouldBe 6
    }

    @Test
    fun fastOriginalValuesMatchFullDeserialization() {
        val board = SudokuBoard.deserialize(sampleSdm1, false).first
        board.getCell(0, 0).apply {
            value = 4
            primaryMarks = CellMarks.fromIntArray(arrayOf(1, 4, 9))
            secondaryMarks = CellMarks.fromIntArray(arrayOf(2, 7))
            color = 3
        }
        board.getCell(8, 8).primaryMarks = CellMarks.fromIntArray(arrayOf(5))
        val expected = SudokuBoard.deserialize(board.serialize(), false).first.originalValues
        expected shouldBe sampleSdm1

        for (version in listOf(SudokuBoard.DATA_VERSION_4, SudokuBoard.DATA_VERSION_5)) {
            val data = board.serialize(version)
            SudokuImportExport.originalValuesFromCellsData(data) shouldBe expected
            SudokuImportExport.originalValuesFromCellsData("$data\n") shouldBe expected
        }

        // Other formats and damaged data are left to the full deserialization.
        SudokuImportExport.originalValuesFromCellsData(board.serialize(SudokuBoard.DATA_VERSION_3)) shouldBe null
        SudokuImportExport.originalValuesFromCellsData(sampleSdm1.substring(1)) shouldBe null
        SudokuImportExport.originalValuesFromCellsData(sampleSdm1.replaceFirst("3", "x")) shouldBe null

        // Plain clues, as untouched puzzles are exported, with `0` or `.` for an empty cell.
        val dotted = sampleSdm1.replace("0", ".")
        SudokuImportExport.originalValuesFromCellsData(sampleSdm1) shouldBe sampleSdm1
        SudokuImportExport.originalValuesFromCellsData(dotted) shouldBe SudokuBoard.deserialize(dotted, false).first.originalValues
        val v5 = board.serialize(SudokuBoard.DATA_VERSION_5)
        SudokuImportExport.originalValuesFromCellsData(v5.substring(0, v5.length - 10)) shouldBe null
        SudokuImportExport.originalValuesFromCellsData(v5.replace("\n", "\r\n")) shouldBe expected

        val xml = """<opensudoku version="3"><folder name="F"><game cells_data="${v5.replace("\n", "&#10;")}"/></folder></opensudoku>"""
        SudokuImportExport.parse(xml).single().originalValues shouldBe expected
    }

    @Test
    fun xmlEntitiesInAttributesAreDecodedOnce() {
        val note = "a &amp;lt; b &lt;c&gt; &quot;q&quot; &apos;s&apos; line&#10;two&#x0A;three &#128512; &#x1F9E9; &unknown; & alone"
        val xml = """<opensudoku version="3"><folder name="F"><game data="$sampleSdm1" user_note="$note"/></folder></opensudoku>"""
        SudokuImportExport.parse(xml).single().userNote shouldBe
            "a &lt; b <c> \"q\" 's' line\ntwo\nthree 😀 🧩 &unknown; & alone"
    }

    @Test
    fun attributesAreParsedWithoutRegex() {
        SudokuImportExport.parseAttributes(
            """ name="Folder &quot;A&quot;" created = '1000' x:ns-attr="it's" empty="" junk noValue= other="b='c'" """
        ) shouldBe mapOf(
            "name" to "Folder \"A\"",
            "created" to "1000",
            "x:ns-attr" to "it's",
            "empty" to "",
            "other" to "b='c'"
        )
        SudokuImportExport.parseAttributes("a=\"1\" b=\"never closed") shouldBe mapOf("a" to "1")
        SudokuImportExport.parseAttributes("") shouldBe emptyMap()
    }

    private fun lazyGame(cellsData: String, commandStack: String?) = SudokuGame(
        boardProvider = { SudokuBoard.deserialize(cellsData, false) },
        serializedCommandStack = commandStack,
        rawCellsData = cellsData,
        rawOriginalValues = sampleSdm1
    )

    @Test
    fun untouchedPuzzlesAreExportedAsPlainClues() {
        val untouchedData = SudokuBoard.fromString(sampleSdm1, false).serialize()
        val loaded = SudokuGame(SudokuBoard.fromString(sampleSdm1, false))

        for (game in listOf(loaded, lazyGame(untouchedData, null), lazyGame(untouchedData, "0|"))) {
            game.created = 1_700_000_005_000L
            val xml = SudokuImportExport.exportToXml("Plain", listOf(game))
            xml shouldContain """cells_data="$sampleSdm1" command_stack="""""

            val restored = SudokuImportExport.parse(xml).single().toSudokuGame(targetFolderId = 1L)
            restored.created shouldBe 1_700_000_005_000L
            restored.board.originalValues shouldBe sampleSdm1
            restored.board.serialize() shouldBe untouchedData
            restored.hasSomethingToUndo() shouldBe false
        }
    }

    @Test
    fun puzzlesWithAnyInputKeepFullCellData() {
        val played = SudokuGame(SudokuBoard.fromString(sampleSdm1, false))
        played.setCellValue(played.board.getCell(0, 0), 4, true)

        val marked = SudokuBoard.fromString(sampleSdm1, false)
        marked.getCell(0, 0).primaryMarks = CellMarks.fromIntArray(arrayOf(4, 5))
        val secondaryMarked = SudokuBoard.fromString(sampleSdm1, false)
        secondaryMarked.getCell(0, 0).secondaryMarks = CellMarks.fromIntArray(arrayOf(4))
        val colored = SudokuBoard.fromString(sampleSdm1, false)
        colored.getCell(0, 0).color = 3
        val untouchedData = SudokuBoard.fromString(sampleSdm1, false).serialize()

        val games = listOf(
            played,
            lazyGame(marked.serialize(), null),
            lazyGame(secondaryMarked.serialize(), null),
            lazyGame(colored.serialize(), null),
            // A board back to its clues after undo keeps its history.
            lazyGame(untouchedData, played.commandStack.serialize())
        )
        for (game in games) {
            val cellsData = game.serializeBoardForExport()
            val xml = SudokuImportExport.exportToXml("Full", listOf(game))
            xml shouldContain """cells_data="${cellsData.replace("\n", "&#10;")}""""

            val restored = SudokuImportExport.parse(xml).single().toSudokuGame(targetFolderId = 1L)
            restored.board.serialize() shouldBe cellsData
        }
    }
}
