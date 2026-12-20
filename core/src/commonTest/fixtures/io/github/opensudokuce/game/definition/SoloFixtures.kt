/*
 * This file is part of Open Sudoku - an open-source Sudoku game.
 * Copyright (C) 2026 by Open Sudoku authors.
 *
 * This program is free software: you can redistribute it and/or modify it under the terms of the GNU General Public License as published by the
 * Free Software Foundation, either version 3 of the License, or (at your option) any later version.
 *
 * This program is distributed in the hope that it will be useful, but WITHOUT ANY WARRANTY; without even the implied warranty of MERCHANTABILITY or
 * FITNESS FOR A PARTICULAR PURPOSE.  See the GNU General Public License for more details.
 *
 * You should have received a copy of the GNU General Public License along with this program.  If not, see <https://www.gnu.org/licenses/>.
 */

package io.github.opensudokuce.game.definition

/**
 * Puzzles generated with "Solo" from Simon Tatham's Portable Puzzle Collection (MIT licence,
 * https://www.chiark.greenend.org.uk/~sgtatham/puzzles/), version 20261129.8291b01. Each has exactly one solution.
 */
object SoloFixtures {
    private const val SYMBOLS = "123456789ABCDEFG"

    val all: List<PuzzleFixture> = listOf(
        puzzle(
            "killer",
            "000000000000000000000000000000000000000000000000000000000000000000000000000000000",
            "AAABBBCCCAAABBBCCCAAABBBCCCDDDEEEFFFDDDEEEFFFDDDEEEFFFGGGHHHIIIGGGHHHIIIGGGHHHIII",
            "124695738698317452753842619812579346935426871467138295579284163241963587386751924",
            cages = "ABCDEFFGHABCDEIFGHJKKLMINOOJPLLMQNRSTPUUQQVRSTPWWXYVZSabbcXYZZdaefcgghideefjjhhii",
            sums = listOf(7, 11, 12, 9, 10, 16, 8, 10, 9, 15, 8, 15, 11, 9, 10, 10, 17, 11, 12, 13, 9, 10, 8, 11, 12, 16, 7, 16, 11, 10, 15, 7, 9, 15, 14, 12)
        ),
        puzzle(
            "killer, harder",
            "000000000000000000000000000000000000000000000000000000000000000000000000000000000",
            "AAABBBCCCAAABBBCCCAAABBBCCCDDDEEEFFFDDDEEEFFFDDDEEEFFFGGGHHHIIIGGGHHHIIIGGGHHHIII",
            "126834759538719246749562138673941825894257613215683974382195467951476382467328591",
            cages = "ABBBCDEEFAGHCCDIFFJGHKLLIMNJGOKPLQMNRSOTPQQUVRSWTXYUUVRZWXXYaabZZccddefbgghhiieff",
            sums = listOf(6, 16, 11, 13, 12, 19, 14, 17, 3, 13, 14, 9, 5, 13, 7, 9, 21, 13, 10, 8, 17, 7, 7, 18, 8, 22, 10, 9, 5, 13, 8, 18, 10, 10, 10)
        ),
        puzzle(
            "jigsaw",
            "070000050000000640001520000005600001000000000700008900000092100016000000080000090",
            "AAABBBBCCAABBBBCCCAADBDDCEEADDDDFCCEAGDDFFHCEGGFFFFHHEGGFFIHHHEGGGGIIHHEIIIIIIHEE",
            "178346259529781643961524738495637821347869512732158964853492176216973485684215397"
        ),
        puzzle(
            "jigsaw, harder",
            "000000000000000196007003040002010000310000079000040800080300500125000000000000000",
            "AAAAABBBCAAABBBBBCADDDDDBCCDDDEDFCCCEEEEFFFCCGEEEEFFFFGGGHHHHHFGGGHIIHHHGGIIIIIII",
            "876195432543827196297583641462719358318654279759241863984362517125936784631478925"
        ),
        puzzle(
            "diagonals",
            "000050470004100000009000308020005000003000700000400020108000200000001800062090000",
            "AAABBBCCCAAABBBCCCAAABBBCCCDDDEEEFFFDDDEEEFFFDDDEEEFFFGGGHHHIIIGGGHHHIIIGGGHHHIII",
            "816359472234178569579246318427635981683912754951487623148563297395721846762894135",
            hasDiagonals = true
        ),
        puzzle(
            "jigsaw with diagonals",
            "000000004000400000000030090060000070500010003080000020040070000000006000700000000",
            "AAAABBBBBACAABBBDECCAADDBDECCFDDDDDECCFFFFEEEGCCHHFFFEGGHHHIFEEGGHHHIIIIGGGGHIIII",
            "238597614179423568426735891365842179597618243681954327843271956954186732712369485",
            hasDiagonals = true
        ),
        puzzle(
            "jigsaw killer",
            "000000000000000000000000000000000000000000000000000000000000000000000000000000000",
            "AABBCCCCCAABBDDCCCAABBDDDDCAABEEEEDFABBGEEDDFGGGGEEFFFHGGGIEIFFHHHGIIIFFHHHHHIIII",
            "461825973352967481974531826816752349237614598745389612589246137628193754193478265",
            cages = "AABCDDEFGHBBCIJEFGHKLIIJEMMNKLOPQRRMNSSOPQQTUVVWWXXYTUZabcddYeeZabcfffghiijjjgggh",
            sums = listOf(10, 8, 17, 7, 21, 15, 4, 12, 14, 8, 8, 10, 17, 10, 13, 6, 11, 7, 10, 10, 10, 11, 8, 17, 7, 11, 10, 17, 3, 10, 10, 19, 21, 9, 10, 14)
        ),
        puzzle(
            "6×6 with diagonals, upright boxes",
            "050000003200000030040000006400000040",
            "AABBCCAABBCCAABBCCDDEEFFDDEEFFDDEEFF",
            "351624463215124536542163236451615342",
            hasDiagonals = true
        ),
        puzzle(
            "8×8, upright boxes",
            "0005600010405800000004808700000000000013035000000018050200024000",
            "AABBCCDDAABBCCDDAABBCCDDAABBCCDDEEFFGGHHEEFFGGHHEEFFGGHHEEFFGGHH",
            "4285673116435827357124868726134558647213235781646418357271324658"
        ),
        puzzle(
            "12×12, upright boxes",
            "0007A01B00C0009000000B006000000000320B1205300A000405C073B000000A000901800170300040000008640510B000A007902C50BC00000000030040000002000200B3047000",
            "AAABBBCCCDDDAAABBBCCCDDDAAABBBCCCDDDAAABBBCCCDDDEEEFFFGGGHHHEEEFFFGGGHHHEEEFFFGGGHHHEEEFFFGGGHHHIIIJJJKKKLLLIIIJJJKKKLLLIIIJJJKKKLLLIIIJJJKKKLLL",
            "2837A61B94C575934C2A8B166AC19B4758324B128536CA798465C173B92A53BA72C96184A17B3982456CC92864A513B736A417982C5BBC592861A74317465ABC3298928CB35476A1"
        ),
        puzzle(
            "16×16",
            "000E80020070610A650010090000B20C80206000000000301003050B006000D00000D0900A004F0E0800B00F54D3200000E10004270000A84D30G000F000C6B00B18000G00060DE32C0000D630005A00000GCB4AE00200F0A0460010080B000004000G00C030A00201000000000A090790520000700F00CGG0A7090040058000",
            "AAAABBBBCCCCDDDDAAAABBBBCCCCDDDDAAAABBBBCCCCDDDDAAAABBBBCCCCDDDDEEEEFFFFGGGGHHHHEEEEFFFFGGGGHHHHEEEEFFFFGGGGHHHHEEEEFFFFGGGGHHHHIIIIJJJJKKKKLLLLIIIIJJJJKKKKLLLLIIIIJJJJKKKKLLLLIIIIJJJJKKKKLLLLMMMMNNNNOOOOPPPPMMMMNNNNOOOOPPPPMMMMNNNNOOOOPPPPMMMMNNNNOOOOPPPP",
            "DF9E8C32B57461GA65741DF9G3AEB28C8G2B6A7E1FCD95341AC345GB9268E7DFB2G5D3916A8C4F7E786CBEAF54D32G91F9E156C427BGD3A84D3AG287FE91C6B55B189F2GAC467DE32CF9E8D63G175A4B37DGCB4AE95218F6AE463715D8FBGC29E48F7G5DC139AB62C1BD24E386GAF9579652A1B87DEF34CGG3A7F96C4B258E1D"
        )
    )

    /**
     * @param regions a letter per cell, the same for all cells of a region
     * @param cages a letter per cell, the same for all cells of a cage
     * @param sums of the cages, in the order of their first cells
     */
    private fun puzzle(
        name: String,
        givens: String,
        regions: String,
        solution: String,
        hasDiagonals: Boolean = false,
        cages: String = "",
        sums: List<Int> = emptyList()
    ): PuzzleFixture {
        val size = (1..PuzzleBoard.MAX_SIZE).first { it * it == givens.length }
        val diagonals = if (hasDiagonals) listOf(FlagRule(RuleType.POSITIVE_DIAGONAL), FlagRule(RuleType.NEGATIVE_DIAGONAL)) else emptyList()
        val cageCells = cages.indices.groupBy { cages[it] }.values.toList()
        require(cageCells.size == sums.size) { "Wrong number of sums in $name" }
        val killerCages = cageCells.mapIndexed { i, cells -> CellsRule(RuleType.KILLER_CAGE, cells, "${sums[i]}") }
        val definition = PuzzleDefinition(
            PuzzleBoard.create(size, size, regions = regions.map { it.code }), values(givens), rules = diagonals + killerCages
        )
        return PuzzleFixture("Solo: $name", definition, values(solution))
    }

    private fun values(digits: String): List<Int> = digits.map { SYMBOLS.indexOf(it) + 1 }
}
