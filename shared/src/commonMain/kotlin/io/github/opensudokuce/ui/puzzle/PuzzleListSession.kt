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

package io.github.opensudokuce.ui.puzzle

import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import io.github.opensudokuce.game.FolderInfo
import io.github.opensudokuce.game.SudokuGame
import io.github.opensudokuce.game.VirtualFolder
import io.github.opensudokuce.game.definition.PuzzleDefinitionCodec
import io.github.opensudokuce.game.nextstep.StrategyIds
import io.github.opensudokuce.game.nextstep.StrategyLevelIds
import io.github.opensudokuce.gui.settings.PuzzleSortOption
import io.github.opensudokuce.gui.settings.PuzzleStatusFilter
import io.github.opensudokuce.repository.SudokuRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/** What the puzzle list shows: its filters and order. */
data class PuzzleListQuery(
    val statusFilter: PuzzleStatusFilter,
    val withMistakes: Boolean,
    val withHints: Boolean,
    val sortOption: PuzzleSortOption,
    val titleQuery: String = "",
    val authorFilter: String = "",
    val strategyFilter: StrategyIds? = null,
    val levelFilter: StrategyLevelIds? = null
)

/**
 * The loaded rows and scroll position of the opened folder, which can be a virtual one. Kept while the folder is on the back stack,
 * so the list is where the user left it after a puzzle, the editor or Settings.
 */
class PuzzleListSession(val folderId: Long) {
    val virtualFolder: VirtualFolder? = VirtualFolder.of(folderId)
    /** All rows of the list; those not loaded yet are null. */
    var puzzles by mutableStateOf<List<SudokuGame?>>(emptyList())
        private set
    var isLoading by mutableStateOf(true)
        private set
    var folderInfo by mutableStateOf<FolderInfo?>(null)
        private set
    /** The names of all folders by ID. Loaded only for a virtual folder. */
    var folderNames by mutableStateOf<Map<Long, String>>(emptyMap())
        private set
    var listState by mutableStateOf(LazyListState())
        private set

    /** The search texts for the title and the author. They stay while one of the found puzzles is played. */
    var titleQuery by mutableStateOf("")
    var authorFilter by mutableStateOf("")

    /** Shows only the puzzles that need this strategy. It stays while one of them is played. */
    var strategyFilter by mutableStateOf<StrategyIds?>(null)

    /** Shows only the puzzles rated with this level. It stays while one of them is played. */
    var levelFilter by mutableStateOf<StrategyLevelIds?>(null)

    /** The puzzle opened last from this list. */
    var openedPuzzleId: Long? = null

    private var loadedQuery: PuzzleListQuery? = null
    private var loadRowsJob: Job? = null
    private var neededRows = 0..<PAGE_SIZE

    /** Loads the rows in view again. The same query keeps the position; another one starts from the top. */
    suspend fun load(repository: SudokuRepository, query: PuzzleListQuery) {
        if (query != loadedQuery) {
            loadedQuery = null
            isLoading = true
            puzzles = emptyList()
            listState = LazyListState()
            neededRows = 0..<PAGE_SIZE
        }
        val rowsInView = neededRows
        val trimmedTitle = query.titleQuery.trim()
        val trimmedAuthor = query.authorFilter.trim()
        val rows = withContext(Dispatchers.Default) {
            if (trimmedTitle.isEmpty() && trimmedAuthor.isEmpty()) {
                val count = repository.countPuzzlesForFolder(
                    folderId, query.statusFilter, query.withMistakes, query.withHints, query.strategyFilter, query.levelFilter
                ).toInt()
                val empty = PagedPuzzles(count, PAGE_SIZE, emptyMap())
                empty.pagesOf(rowsInView).fold(empty) { loaded, page ->
                    loaded.withPage(page, repository.loadRows(query, PAGE_SIZE, page * PAGE_SIZE), KEPT_DISTANCE)
                }
            } else {
                fun isFound(game: SudokuGame): Boolean {
                    val matchesTitle = trimmedTitle.isEmpty() || game.title?.contains(trimmedTitle, ignoreCase = true) == true
                    val matchesAuthor = trimmedAuthor.isEmpty() ||
                        game.definitionData?.let { data ->
                            PuzzleDefinitionCodec.decode(data).metadata.authors.any { it.name.contains(trimmedAuthor, ignoreCase = true) }
                        } == true
                    return matchesTitle && matchesAuthor
                }
                // Read in parts, because the rows of all folders together may not fit in memory.
                val found = mutableListOf<SudokuGame>()
                var offset = 0
                do {
                    ensureActive()
                    val part = repository.loadRows(query, SEARCH_PART_SIZE, offset)
                    part.filterTo(found, ::isFound)
                    offset += part.size
                } while (part.size == SEARCH_PART_SIZE)
                found
            }
        }
        // A page read before the change must not join the new rows.
        loadRowsJob?.cancel()
        puzzles = rows
        loadedQuery = query
        isLoading = false
    }

    suspend fun loadFolderInfo(repository: SudokuRepository) {
        if (virtualFolder != null) {
            folderNames = withContext(Dispatchers.Default) { repository.getFolderList().associate { it.id to it.name } }
        }
        folderInfo = withContext(Dispatchers.Default) { repository.getFolderInfoWithCounts(folderId) }
    }

    /**
     * Loads the pages with [rows] that are missing. Called on the main thread whenever other rows come into view: pages that were passed
     * while another one was read are left out.
     */
    fun loadRows(scope: CoroutineScope, repository: SudokuRepository, rows: IntRange) {
        neededRows = rows
        val query = loadedQuery ?: return
        if (loadRowsJob?.isActive == true || missingPage() == null) return
        loadRowsJob = scope.launch {
            while (true) {
                val page = missingPage() ?: break
                val loaded = withContext(Dispatchers.Default) { repository.loadRows(query, PAGE_SIZE, page * PAGE_SIZE) }
                puzzles = (puzzles as? PagedPuzzles ?: break).withPage(page, loaded, KEPT_DISTANCE)
            }
        }
    }

    private fun missingPage(): Int? = (puzzles as? PagedPuzzles)?.let { paged -> paged.pagesOf(neededRows).firstOrNull { it !in paged.loadedPages } }

    private fun SudokuRepository.loadRows(query: PuzzleListQuery, limit: Int, offset: Int): List<SudokuGame> = getPuzzlesForFolder(
        folderId = folderId,
        statusFilter = query.statusFilter,
        withMistakes = query.withMistakes,
        withHints = query.withHints,
        strategyFilter = query.strategyFilter,
        levelFilter = query.levelFilter,
        sortOption = query.sortOption,
        limit = limit,
        offset = offset
    )

    companion object {
        const val PAGE_SIZE = 100

        /** Pages this far from the last one read stay in memory. */
        private const val KEPT_DISTANCE = 5
        private const val SEARCH_PART_SIZE = 5_000
    }
}
