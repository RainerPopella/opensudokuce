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

package io.github.opensudokuce.ui

import io.github.opensudokuce.BuildKind
import io.github.opensudokuce.ui.common.puzzleTitle
import io.github.opensudokuce.game.io.json.PuzzleSharing
import opensudoku.shared.generated.resources.puzzle_not_playable_yet
import opensudoku.shared.generated.resources.puzzle_not_playable_yet_description
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import io.github.opensudokuce.maintenance.IdleMaintenanceRunner
import io.github.opensudokuce.maintenance.UserActivityTracker
import io.github.opensudokuce.platform.rememberIsPowerSaveMode
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import io.github.opensudokuce.ui.common.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.foundation.rememberScrollState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.opensudokuce.backup.BackupContent
import io.github.opensudokuce.backup.UnreadableBackupException
import io.github.opensudokuce.game.FolderInfo
import io.github.opensudokuce.game.SudokuBoard
import io.github.opensudokuce.game.SudokuGame
import io.github.opensudokuce.game.VirtualFolder
import io.github.opensudokuce.game.getTimestamp
import io.github.opensudokuce.game.isDecember
import io.github.opensudokuce.ui.common.LocalizedUiMessage
import io.github.opensudokuce.ui.common.title
import io.github.opensudokuce.gui.settings.DigitCountMode
import io.github.opensudokuce.gui.settings.ImportStrategy
import io.github.opensudokuce.gui.settings.InputMethodMode
import io.github.opensudokuce.gui.settings.TapSafetyZone
import io.github.opensudokuce.gui.settings.TapSafetyZoneMode
import io.github.opensudokuce.gui.settings.MistakeDelay
import io.github.opensudokuce.gui.settings.TouchHighlight
import io.github.opensudokuce.gui.settings.WrongValueHighlightMode
import io.github.opensudokuce.game.io.SudokuImportExport
import io.github.opensudokuce.gui.settings.FolderSortOption
import io.github.opensudokuce.gui.settings.PuzzleListItem
import io.github.opensudokuce.gui.settings.PuzzleSortOption
import io.github.opensudokuce.gui.settings.PuzzleStatusFilter
import io.github.opensudokuce.repository.SudokuRepository
import io.github.opensudokuce.settings.GameSettingsRepository
import io.github.opensudokuce.settings.THEME_AMOLED
import io.github.opensudokuce.settings.THEME_OPENSUDOKU
import io.github.opensudokuce.settings.UI_MODE_DARK
import io.github.opensudokuce.settings.UI_MODE_LIGHT
import io.github.opensudokuce.settings.UI_MODE_SYSTEM
import androidx.compose.runtime.rememberCoroutineScope
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import io.github.opensudokuce.game.io.ImportFile
import io.github.opensudokuce.game.io.PuzzleImportSource
import io.github.opensudokuce.game.io.UnreadableImportFileException
import io.github.opensudokuce.ui.dialog.FolderRatingProgress
import io.github.opensudokuce.ui.dialog.ImportProgressDialog
import io.github.opensudokuce.ui.dialog.ImportProgressState
import io.github.opensudokuce.ui.dialog.ImportPuzzlesDialog
import io.github.opensudokuce.ui.dialog.importErrorMessage
import io.github.opensudokuce.ui.dialog.RandomPuzzleDialog
import io.github.opensudokuce.ui.dialog.SelectTargetFolderDialog
import io.github.opensudokuce.ui.edit.PuzzleEditScreen
import io.github.opensudokuce.ui.edit.PuzzleEditSession
import io.github.opensudokuce.ui.folder.FolderListScreen
import io.github.opensudokuce.ui.control.SudokuEditMode
import io.github.opensudokuce.ui.game.OpenSudokuPlayScreen
import io.github.opensudokuce.ui.game.SudokuGameState
import io.github.opensudokuce.game.nextstep.DefaultStringResolver
import io.github.opensudokuce.game.nextstep.StrategyIds
import io.github.opensudokuce.game.nextstep.StrategyLevelIds
import io.github.opensudokuce.game.rating.PuzzleRating
import io.github.opensudokuce.game.rating.RatingResultState
import io.github.opensudokuce.ui.navigation.NavigationController
import io.github.opensudokuce.ui.navigation.Screen
import io.github.opensudokuce.ui.navigation.rememberNavigationController
import io.github.opensudokuce.OpenSudokuVersion
import io.github.opensudokuce.ui.dialog.AboutDialog
import io.github.opensudokuce.ui.dialog.HintStrategiesDialog
import io.github.opensudokuce.ui.dialog.SaveLogsDialog
import io.github.opensudokuce.platform.BackHandler
import io.github.opensudokuce.platform.KeepScreenOn
import io.github.opensudokuce.platform.cleanFileName
import io.github.opensudokuce.platform.rememberShareService
import io.github.opensudokuce.ui.dialog.WhatsNewDialog
import io.github.opensudokuce.ui.puzzle.PuzzleListScreen
import io.github.opensudokuce.ui.puzzle.PuzzleListQuery
import io.github.opensudokuce.ui.puzzle.PuzzleListSession
import io.github.opensudokuce.ui.settings.AboutScreen
import io.github.opensudokuce.ui.settings.LicenseTextScreen
import io.github.opensudokuce.ui.settings.LicensesScreen
import io.github.opensudokuce.ui.settings.SettingsScreen
import io.github.opensudokuce.settings.SHARED_THEME_COLORS
import io.github.opensudokuce.theme.SharedTheme
import io.github.opensudokuce.theme.ThemeSharing
import io.github.opensudokuce.theme.UnreadableThemeException
import io.github.opensudokuce.ui.theme.ContrastCheck
import io.github.opensudokuce.ui.theme.CustomThemeScreen
import io.github.opensudokuce.ui.theme.ImportThemeDialog
import io.github.opensudokuce.ui.theme.LowContrastDialog
import io.github.opensudokuce.ui.theme.themeErrorMessage
import io.github.opensudokuce.ui.theme.LocalSudokuColors
import io.github.opensudokuce.ui.theme.LowContrastNotice
import io.github.opensudokuce.ui.theme.OpenSudokuTheme
import io.github.opensudokuce.ui.title.TitleScreen
import opensudoku.shared.generated.resources.Res
import opensudoku.shared.generated.resources.challenge
import opensudoku.shared.generated.resources.playing_random_puzzle_toast
import opensudoku.shared.generated.resources.puzzle_number_title
import opensudoku.shared.generated.resources.xmas_challenge
import opensudoku.shared.generated.resources.puzzle_generic_title
import opensudoku.shared.generated.resources.sudoku
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource
import opensudoku.shared.generated.resources.change_filters
import opensudoku.shared.generated.resources.could_not_find_any_puzzle_matching_your_random_criteria_would_you_like_to_adjust_your_filters
import opensudoku.shared.generated.resources.dismiss
import opensudoku.shared.generated.resources.exporting_puzzles
import opensudoku.shared.generated.resources.error
import opensudoku.shared.generated.resources.ok
import opensudoku.shared.generated.resources.no_puzzles_in_file
import opensudoku.shared.generated.resources.unknown_export_error
import opensudoku.shared.generated.resources.no_matching_puzzle
import opensudoku.shared.generated.resources.preparing_export_file_please_wait

private const val DEFAULT_PUZZLE = "052006000160900004049803620400000800083201590001000002097305240200009056000100970"

/** Whether the app is shown dark: the user's choice, else [darkTheme] or the system setting. */
@Composable
internal fun isAppInDarkTheme(settingsRepository: GameSettingsRepository?, darkTheme: Boolean = false): Boolean {
    val systemDark = isSystemInDarkTheme()
    return when (settingsRepository?.uiMode ?: UI_MODE_SYSTEM) {
        UI_MODE_DARK -> true
        UI_MODE_LIGHT -> false
        else -> darkTheme || systemDark
    }
}

internal fun themeVariantFor(isDark: Boolean, settingsRepository: GameSettingsRepository?): String = if (isDark) {
    settingsRepository?.darkTheme ?: THEME_AMOLED
} else {
    settingsRepository?.theme ?: THEME_OPENSUDOKU
}

/**
 * Top-level root application Composable for OpenSudoku across all platforms.
 * Coordinates multi-screen navigation, database operations, and theme settings.
 */
@Composable
fun OpenSudokuApp(
    repository: SudokuRepository? = null,
    settingsRepository: GameSettingsRepository? = null,
    modifier: Modifier = Modifier,
    initialScreen: Screen = Screen.Title,
    darkTheme: Boolean = false,
    onScanPuzzle: ((folderId: Long, onScanned: (String) -> Unit) -> Unit)? = null,
    externalFile: ImportFile? = null,
    onExternalFileImported: (() -> Unit)? = null,
    isDebugBuild: Boolean = false
) {
    val resolvedInitialScreen = remember(initialScreen, settingsRepository?.isShowPuzzleListOnStartup) {
        if (initialScreen == Screen.Title && settingsRepository?.isShowPuzzleListOnStartup == true) {
            Screen.FolderList
        } else {
            initialScreen
        }
    }
    val navController = rememberNavigationController(resolvedInitialScreen)
    val coroutineScope = rememberCoroutineScope()
    val clipboardManager = LocalClipboardManager.current
    var refreshTrigger by remember { mutableStateOf(0) }
    val allFolders by produceState<List<FolderInfo>>(initialValue = emptyList(), repository, refreshTrigger) {
        value = repository?.getFolderList() ?: emptyList()
    }
    var settingsVersion by remember { mutableStateOf(0) }
    var showImportDialog by remember { mutableStateOf(false) }
    var importTargetFolderId by remember { mutableStateOf<Long?>(null) }
    var importProgressState by remember { mutableStateOf<ImportProgressState?>(null) }
    var isImportCancelled by remember { mutableStateOf(false) }
    var isExporting by remember { mutableStateOf(false) }
    var folderRatingProgress by remember { mutableStateOf<FolderRatingProgress?>(null) }
    var isRatingCancelled by remember { mutableStateOf(false) }
    // Failed export or import: the message resource and the error details.
    var operationError by remember { mutableStateOf<Pair<StringResource, String>?>(null) }
    var pendingExternalImport by remember { mutableStateOf<Pair<PuzzleImportSource, String?>?>(null) }
    var pendingTheme by remember { mutableStateOf<SharedTheme?>(null) }
    // Hard to read colors of a theme that was just imported, and whether it is the dark one.
    var importedLowContrast by remember { mutableStateOf<Pair<Boolean, List<ContrastCheck>>?>(null) }
    var showRandomFilterDialog by remember { mutableStateOf(false) }
    var showNoRandomPuzzleDialog by remember { mutableStateOf(false) }
        var showNotPlayableDialog by remember { mutableStateOf(false) }
    var showWhatsNewDialog by remember { mutableStateOf(false) }
    var showAboutDialog by remember { mutableStateOf(false) }
    var showHintStrategiesDialog by remember { mutableStateOf(false) }
    var showSaveLogsDialog by remember { mutableStateOf(false) }
    var activePlayGameState by remember { mutableStateOf<SudokuGameState?>(null) }
    var activePlayPuzzleId by remember { mutableStateOf<Long?>(null) }
    // A random puzzle that was just chosen: the play screen tells which folder it is from.
    var announcedPuzzleId by remember { mutableStateOf<Long?>(null) }
    var activeEditSession by remember { mutableStateOf<Pair<Screen.Edit, PuzzleEditSession>?>(null) }
    var openedFolderId by remember { mutableStateOf<Long?>(null) }
    var activeListSession by remember { mutableStateOf<PuzzleListSession?>(null) }

    LaunchedEffect(navController.backStack.toList()) {
        if (navController.backStack.none { it is Screen.Play }) {
            activePlayGameState = null
            activePlayPuzzleId = null
        }
        if (navController.backStack.none { it is Screen.Edit }) {
            activeEditSession = null
        }
        if (navController.backStack.none { it is Screen.PuzzleList }) {
            activeListSession = null
        }
    }

    // Asks before importing the theme that [read] gives, or tells why it cannot be read.
    fun offerTheme(read: () -> SharedTheme) {
        try {
            pendingTheme = read()
        } catch (e: Exception) {
            operationError = themeErrorMessage(e) to ""
        }
    }

    // Handle externally provided puzzle files (e.g. from system URL / AirDrop / Send intent)
    // The file is only scanned for its puzzle count here; its puzzles are streamed again during the import.
    LaunchedEffect(externalFile) {
        val file = externalFile ?: return@LaunchedEffect
        val isTheme = withContext(Dispatchers.Default) { runCatching { ThemeSharing.isTheme(file) }.getOrDefault(false) }
        if (isTheme) {
            offerTheme { ThemeSharing.read(file, SHARED_THEME_COLORS) }
            file.delete()
            onExternalFileImported?.invoke()
            return@LaunchedEffect
        }
        val source = withContext(Dispatchers.Default) {
            try {
                repository?.openImportFile(file)
            } catch (e: Exception) {
                operationError = importErrorMessage(e) to ""
                null
            }
        }
        if (source != null && source.puzzleCount > 0) {
            pendingExternalImport = Pair(source, file.fileName)
        } else {
            if (source != null) operationError = Res.string.no_puzzles_in_file to ""
            file.delete()
        }
        onExternalFileImported?.invoke()
    }

    // Show What's New on the first start after an update
    LaunchedEffect(Unit) {
        if (settingsRepository?.recordVersion(OpenSudokuVersion.VERSION_NAME) == true) {
            showWhatsNewDialog = true
        }
    }

    // Reactively resolve theme mode and active palette
    settingsVersion // read to trigger recomposition when settings change
    val isDark = isAppInDarkTheme(settingsRepository, darkTheme)
    val themeVariant = themeVariantFor(isDark, settingsRepository)

    val canNavigateBack = navController.backStack.size > 1
    BackHandler(enabled = canNavigateBack) {
        val current = navController.currentScreen
        if (current is Screen.FolderList) {
            if (!navController.popBackStack()) {
                navController.navigateTo(Screen.Title)
            }
        } else {
            navController.popBackStack()
            refreshTrigger++
        }
    }

    OpenSudokuTheme(
        darkTheme = isDark,
        themeVariant = themeVariant,
        settingsRepository = settingsRepository,
        settingsVersion = settingsVersion
    ) {
        val shareService = rememberShareService()
        val activityTracker = remember { UserActivityTracker() }
        val isPowerSaveMode = rememberIsPowerSaveMode()

        LaunchedEffect(repository) {
            val repo = repository ?: return@LaunchedEffect
            val tasks = repo.createMaintenanceTasks {
                activePlayPuzzleId ?: activeEditSession?.first?.puzzleId
            }
            if (tasks.isEmpty()) return@LaunchedEffect
            val runner = IdleMaintenanceRunner(
                tasks = tasks,
                activity = activityTracker,
                isBusy = {
                    isExporting ||
                        folderRatingProgress != null ||
                        (importProgressState != null && importProgressState?.isComplete != true) ||
                        isPowerSaveMode()
                },
            )
            withContext(Dispatchers.Default) {
                runner.run()
            }
        }

        // Runs an export in the background. Any failure is reported in a dialog: an uncaught
        // exception in this coroutine would otherwise terminate the app.
        fun runExport(block: suspend () -> Unit) {
            isExporting = true
            coroutineScope.launch(Dispatchers.Default) {
                try {
                    block()
                } catch (e: CancellationException) {
                    throw e
                } catch (e: Throwable) {
                    withContext(Dispatchers.Main) {
                        operationError = Res.string.unknown_export_error to e.message.orEmpty()
                    }
                } finally {
                    withContext(NonCancellable + Dispatchers.Main) {
                        isExporting = false
                    }
                }
            }
        }

        // Rates the [count] puzzles of a folder that have no current rating, in the background and showing progress.
        fun rateFolder(folderId: Long, count: Int) {
            if (repository == null || folderRatingProgress != null) return
            isRatingCancelled = false
            folderRatingProgress = FolderRatingProgress(done = 0, total = count)
            coroutineScope.launch(Dispatchers.Default) {
                try {
                    repository.rateFolder(
                        folderId = folderId,
                        onProgress = { done -> folderRatingProgress = FolderRatingProgress(done, maxOf(count, done)) },
                        isCancelled = { isRatingCancelled || !isActive }
                    )
                } catch (e: CancellationException) {
                    throw e
                } catch (e: Throwable) {
                    withContext(Dispatchers.Main) { operationError = Res.string.error to e.message.orEmpty() }
                } finally {
                    withContext(NonCancellable + Dispatchers.Main) {
                        folderRatingProgress = null
                        refreshTrigger++
                    }
                }
            }
        }

        // Neither the play screen nor the editor can show the other puzzles.
        fun openIfPlayable(screen: Screen, puzzleId: Long) {
            if (repository?.getPuzzle(puzzleId)?.isPlayable == false) showNotPlayableDialog = true else navController.navigateTo(screen)
        }

        fun exportBackup(content: BackupContent, fileName: String) = runExport {
            if (repository != null) {
                shareService.shareBinaryFile(fileName) { path -> repository.exportBackup(path, content, OpenSudokuVersion.VERSION_NAME) }
            }
        }

        // Imports [source] in the background, showing progress. Puzzles are streamed into the database in
        // chunks; a failure is reported in a dialog instead of terminating the app.
        fun runImport(
            source: PuzzleImportSource,
            targetFolderId: Long?,
            newFolderName: String?,
            folderDisplayName: String,
            strategy: ImportStrategy
        ) {
            isImportCancelled = false
            importProgressState = ImportProgressState(
                targetFolderName = folderDisplayName,
                total = source.puzzleCount,
                current = 0,
                importedCount = 0,
                duplicatesCount = 0,
                updatedCount = 0,
                strategy = strategy,
                isComplete = false,
                isCancelled = false
            )

            coroutineScope.launch(Dispatchers.Default) {
                try {
                    val result = repository?.importPuzzles(
                        source = source,
                        targetFolderId = targetFolderId ?: 0L,
                        targetFolderName = newFolderName,
                        importStrategy = strategy,
                        onProgress = { current, _, imported, duplicates ->
                            importProgressState = importProgressState?.copy(
                                current = current,
                                importedCount = imported,
                                duplicatesCount = duplicates
                            )
                        },
                        isCancelled = { isImportCancelled }
                    )

                    if (result != null) {
                        importProgressState = importProgressState?.copy(
                            current = result.totalProcessed,
                            importedCount = result.importedCount,
                            duplicatesCount = result.duplicatesCount,
                            updatedCount = result.updatedCount,
                            isComplete = true,
                            isCancelled = result.isCancelled,
                            singleFolder = result.affectedFolderIds.singleOrNull()?.let { repository.getFolderInfo(it) }
                        )
                    } else {
                        importProgressState = importProgressState?.copy(
                            isComplete = true,
                            isCancelled = isImportCancelled
                        )
                    }
                } catch (e: CancellationException) {
                    throw e
                } catch (e: Throwable) {
                    withContext(Dispatchers.Main) {
                        importProgressState = null
                        val isExplained = e is UnreadableBackupException || e is UnreadableImportFileException
                        operationError = importErrorMessage(e) to if (isExplained) "" else e.message.orEmpty()
                    }
                } finally {
                    source.dispose()
                    refreshTrigger++
                }
            }
        }

        Box(modifier = Modifier.fillMaxSize().trackUserInput(activityTracker)) {
            when (val screen = navController.currentScreen) {
            is Screen.Title -> {
                val lastPuzzleId = settingsRepository?.lastGamePuzzleId ?: 0L
                val lastPuzzle = if (lastPuzzleId > 0L) repository?.getPuzzle(lastPuzzleId) else null
                val hasResumePuzzle = lastPuzzle != null && lastPuzzle.state != SudokuGame.GAME_STATE_COMPLETED

                val challengeText = stringResource(Res.string.xmas_challenge)
                val challengeFolderName = stringResource(Res.string.challenge)
                val isChallengeShown = remember(repository, refreshTrigger) {
                    repository != null && isDecember() && !repository.isDecemberChallengeSolved()
                }

                TitleScreen(
                    hasResumePuzzle = hasResumePuzzle,
                    resumePuzzleTitle = if (hasResumePuzzle) puzzleTitle(lastPuzzle) else null,
                    buildKind = BuildKind.of(isDebugBuild),
                    onContinueClicked = {
                        val puzzleId = if (lastPuzzleId > 0L) lastPuzzleId else 1L
                        val folder = lastPuzzle?.let { repository?.getFolderInfo(it.folderId) }
                        if (folder != null) {
                            // Going back from the game leads to the list with this puzzle.
                            navController.navigateTo(Screen.PuzzleList(folder.id, folder.name), Screen.Play(puzzleId))
                        } else {
                            navController.navigateTo(Screen.Play(puzzleId))
                        }
                    },
                    onRandomClicked = {
                        val unsolved = settingsRepository?.randomOnlyUnsolved ?: true
                        val withMistakes = settingsRepository?.randomOnlyWithMistakes ?: false
                        val withHints = settingsRepository?.randomOnlyWithHints ?: false
                        val randomId = repository?.getRandomPuzzleId(
                            unsolved = unsolved,
                            withMistakes = withMistakes,
                            withHints = withHints
                        )
                        if (randomId != null) {
                            announcedPuzzleId = randomId
                            navController.navigateTo(Screen.Play(randomId))
                        } else {
                            showNoRandomPuzzleDialog = true
                        }
                    },
                    onRandomFilterClicked = {
                        showRandomFilterDialog = true
                    },
                    onFoldersClicked = {
                        navController.navigateTo(Screen.FolderList)
                    },
                    onSettingsClicked = {
                        navController.navigateTo(Screen.Settings)
                    },
                    onAboutClicked = {
                        showAboutDialog = true
                    },
                    onWhatsNewClicked = {
                        showWhatsNewDialog = true
                    },
                    onSaveLogsClicked = {
                        showSaveLogsDialog = true
                    },
                    onHintStrategiesClicked = {
                        showHintStrategiesDialog = true
                    },
                    onChallengeClicked = if (repository == null || !isChallengeShown) null else {
                        { navController.navigateTo(Screen.Play(repository.findOrAddDecemberChallenge(challengeFolderName, challengeText))) }
                    },
                    modifier = modifier
                )
            }

            is Screen.FolderList -> {
                var isLoadingFolders by remember(repository, refreshTrigger) { mutableStateOf(true) }
                val (virtualFolders, folders) = produceState(emptyList<FolderInfo>() to emptyList<FolderInfo>(), repository, refreshTrigger) {
                    if (repository == null) {
                        isLoadingFolders = true
                        return@produceState
                    }
                    isLoadingFolders = true
                    value = withContext(Dispatchers.Default) {
                        repository.getVirtualFolders() to repository.getFolderList(withCounts = true)
                    }
                    isLoadingFolders = false
                }.value

                FolderListScreen(
                    folders = folders,
                    virtualFolders = virtualFolders,
                    isLoading = isLoadingFolders || repository == null,
                    initialSortOption = settingsRepository?.folderSortOption ?: FolderSortOption.NAME_ASC,
                    onSortOptionChanged = { option ->
                        settingsRepository?.folderSortOption = option
                    },
                    openedFolderId = openedFolderId,
                    onFolderClicked = { folderId, folderName ->
                        openedFolderId = folderId
                        navController.navigateTo(Screen.PuzzleList(folderId, folderName))
                    },
                    onAddFolder = { name ->
                        repository?.insertFolder(name)
                        refreshTrigger++
                    },
                    onRenameFolder = { folderId, newName ->
                        repository?.renameFolder(folderId, newName)
                        refreshTrigger++
                    },
                    onDeleteFolder = { folderId ->
                        repository?.deleteFolder(folderId)
                        refreshTrigger++
                    },
                    onResetFolder = { folderId ->
                        repository?.resetAllPuzzles(folderId)
                        refreshTrigger++
                    },
                    onExportFolder = { folderId, folderName ->
                        exportBackup(folderContent(folderId), backupFileName(folderName))
                    },
                    onExportAllFolders = {
                        exportBackup(BackupContent.AllFolders, backupFileName("all-folders"))
                    },
                    onImportPuzzles = { folderId ->
                        importTargetFolderId = folderId
                        showImportDialog = true
                    },
                    onNavigateBack = {
                        if (!navController.popBackStack()) {
                            navController.navigateTo(Screen.Title)
                        }
                    },
                    onSettingsClicked = {
                        navController.navigateTo(Screen.Settings)
                    },
                    onWhatsNewClicked = {
                        showWhatsNewDialog = true
                    },
                    onAboutClicked = {
                        showAboutDialog = true
                    },
                    modifier = modifier
                )
            }

            is Screen.PuzzleList -> {
                // All its puzzles have the same status, so the status filter saved for the other lists is neither used nor changed there.
                val isInProgressList = screen.folderId == VirtualFolder.IN_PROGRESS.id
                var statusFilter by remember(screen.folderId, settingsRepository) {
                    mutableStateOf(settingsRepository?.puzzleStatusFilter?.takeIf { !isInProgressList } ?: PuzzleStatusFilter.ALL)
                }
                var filterWithMistakes by remember(screen.folderId, settingsRepository) {
                    mutableStateOf(settingsRepository?.isShowWithMistakes ?: false)
                }
                var filterWithHints by remember(screen.folderId, settingsRepository) {
                    mutableStateOf(settingsRepository?.isShowWithHints ?: false)
                }
                var sortOption by remember(screen.folderId, settingsRepository) {
                    mutableStateOf(
                        if (isInProgressList) settingsRepository?.inProgressSortOption ?: PuzzleSortOption.LAST_PLAYED_DESC
                        else settingsRepository?.puzzleSortOption ?: PuzzleSortOption.CREATED_DESC
                    )
                }

                var visibleItems by remember(settingsRepository, settingsVersion) {
                    mutableStateOf(settingsRepository?.visiblePuzzleListItems ?: PuzzleListItem.entries.toSet())
                }

                val listSession = remember(screen.folderId) {
                    activeListSession?.takeIf { it.folderId == screen.folderId } ?: PuzzleListSession(screen.folderId)
                }
                SideEffect { activeListSession = listSession }

                // Puzzles that were not started have no mistakes or hints, so those filters are off for them.
                val canHaveProgress = statusFilter != PuzzleStatusFilter.NOT_STARTED
                val listQuery = PuzzleListQuery(
                    statusFilter = statusFilter,
                    withMistakes = filterWithMistakes && canHaveProgress,
                    withHints = filterWithHints && canHaveProgress,
                    sortOption = sortOption,
                    titleQuery = listSession.titleQuery,
                    authorFilter = listSession.authorFilter,
                    strategyFilter = listSession.strategyFilter,
                    levelFilter = listSession.levelFilter
                )
                LaunchedEffect(listSession, repository, refreshTrigger, listQuery) {
                    if (repository != null) listSession.load(repository, listQuery)
                }
                LaunchedEffect(listSession, repository, refreshTrigger) {
                    if (repository != null) listSession.loadFolderInfo(repository)
                }

                // A virtual folder is named in the current language of the app.
                val listName = listSession.virtualFolder?.let { stringResource(it.title) } ?: screen.folderName
                PuzzleListScreen(
                    folderName = listName,
                    puzzles = listSession.puzzles,
                    virtualFolder = listSession.virtualFolder,
                    folderNames = listSession.folderNames,
                    folderInfo = listSession.folderInfo,
                    totalPuzzleCount = listSession.totalCount,
                    isLoading = listSession.isLoading || repository == null,
                    hasMorePuzzles = listSession.puzzles.size < listSession.totalCount,
                    onLoadMore = { if (repository != null) listSession.loadMore(coroutineScope, repository) },
                    listState = listSession.listState,
                    openedPuzzleId = listSession.openedPuzzleId,
                    initialSortOption = sortOption,
                    onSortOptionChanged = { option ->
                        sortOption = option
                        if (isInProgressList) settingsRepository?.inProgressSortOption = option else settingsRepository?.puzzleSortOption = option
                    },
                    initialStatusFilter = statusFilter,
                    onStatusFilterChanged = { filter ->
                        statusFilter = filter
                        if (!isInProgressList) settingsRepository?.puzzleStatusFilter = filter
                    },
                    initialTitleQuery = listSession.titleQuery,
                    onTitleQueryChanged = { listSession.titleQuery = it },
                    initialAuthorFilter = listSession.authorFilter,
                    onAuthorFilterChanged = { listSession.authorFilter = it },
                    initialFilterWithMistakes = filterWithMistakes,
                    onFilterWithMistakesChanged = { withMistakes ->
                        filterWithMistakes = withMistakes
                        settingsRepository?.isShowWithMistakes = withMistakes
                    },
                    initialFilterWithHints = filterWithHints,
                    onFilterWithHintsChanged = { withHints ->
                        filterWithHints = withHints
                        settingsRepository?.isShowWithHints = withHints
                    },
                    strategyFilter = listSession.strategyFilter,
                    onStrategyFilterChanged = { listSession.strategyFilter = it },
                    levelFilter = listSession.levelFilter,
                    onLevelFilterChanged = { listSession.levelFilter = it },
                    onGetFolderRatingDetails = repository?.let {
                        { withContext(Dispatchers.Default) { it.getFolderRatingDetails(screen.folderId) } }
                    },
                    folderRatingProgress = folderRatingProgress,
                    onRateFolder = { count -> rateFolder(screen.folderId, count) },
                    onCancelRating = { isRatingCancelled = true },
                    visibleItems = visibleItems,
                    onItemVisibilityChanged = { item, isVisible ->
                        visibleItems = if (isVisible) visibleItems + item else visibleItems - item
                        settingsRepository?.setPuzzleListItemVisible(item, isVisible)
                    },
                    onPuzzleClicked = { puzzleId ->
                        listSession.openedPuzzleId = puzzleId
                        openIfPlayable(Screen.Play(puzzleId), puzzleId)
                    },
                    onCreatePuzzle = {
                        navController.navigateTo(Screen.Edit(puzzleId = null, folderId = screen.folderId))
                    },
                    onEditPuzzle = { puzzleId ->
                        openIfPlayable(Screen.Edit(puzzleId = puzzleId, folderId = screen.folderId.takeIf { listSession.virtualFolder == null }), puzzleId)
                    },
                    onResetPuzzle = { puzzleId, isTimeKept ->
                        repository?.resetPuzzle(puzzleId, isTimeKept)
                        settingsRepository?.clearLastHintState(puzzleId)
                        refreshTrigger++
                    },
                    onDeletePuzzle = { puzzleId ->
                        repository?.deletePuzzle(puzzleId)
                        settingsRepository?.clearLastHintState(puzzleId)
                        refreshTrigger++
                    },
                    onExportFolder = {
                        exportBackup(folderContent(screen.folderId), backupFileName(listName))
                    },
                    onExportPuzzle = { game ->
                        exportBackup(BackupContent.Puzzle(game.id), backupFileName(listSession.folderNames[game.folderId] ?: listName, game.id))
                    },
                    onImportPuzzles = {
                        importTargetFolderId = screen.folderId
                        showImportDialog = true
                    },
                    onCopyPuzzle = { game ->
                        val sdm = SudokuImportExport.exportSinglePuzzle(game)
                        clipboardManager.setText(AnnotatedString(sdm))
                    },
                    onUpdatePuzzleRating = { puzzleId, level, value, strategies ->
                        repository?.updatePuzzleRating(puzzleId, StrategyIds.RATING_VERSION, level, value, strategies)
                        refreshTrigger++
                    },
                    onUpdatePuzzleSuid = { puzzleId, suid ->
                        repository?.updatePuzzleSuid(puzzleId, suid)
                    },
                    onFavoriteChanged = { puzzleId, isFavorite ->
                        repository?.updateFavorite(puzzleId, isFavorite)
                        refreshTrigger++
                    },
                    onUpdateTitle = { puzzleId, title ->
                        repository?.updateTitle(puzzleId, title)
                        refreshTrigger++
                    },
                    onUpdateUserNote = { puzzleId, note ->
                        repository?.updateUserNote(puzzleId, note)
                        refreshTrigger++
                    },
                    onResetFolder = {
                        repository?.resetAllPuzzles(screen.folderId)
                        refreshTrigger++
                    },
                    findFolderWithPuzzle = { puzzle -> repository?.findFolderNameOfPuzzle(puzzle) },
                    onSharePuzzleJson = { game -> shareService.shareFile(PuzzleSharing.fileName(game), PuzzleSharing.toJson(game)) },
                    onImportParsedPuzzles = { list, asCopies ->
                        coroutineScope.launch(Dispatchers.Default) {
                            if (asCopies) {
                                // The user chose to add the puzzles even though some already exist.
                                repository?.insertCopies(screen.folderId, list)
                            } else repository?.batchInsertPuzzles(
                                targetFolderId = screen.folderId,
                                puzzles = list,
                                importStrategy = settingsRepository?.importStrategy ?: ImportStrategy.NO_DUPLICATES
                            )
                            refreshTrigger++
                        }
                    },
                    onScanPuzzle = onScanPuzzle?.takeIf { settingsRepository?.isScanPuzzleEnabled == true }?.let { scanner ->
                        {
                            scanner(screen.folderId) { scanned ->
                                navController.navigateTo(
                                    Screen.Edit(
                                        puzzleId = null,
                                        folderId = screen.folderId,
                                        initialValues = scanned
                                    )
                                )
                            }
                        }
                    },
                    onNavigateBack = {
                        navController.popBackStack()
                        refreshTrigger++
                    },
                    onSettingsClicked = {
                        navController.navigateTo(Screen.Settings)
                    },
                    modifier = modifier
                )
            }

            is Screen.Play -> {
                PlayScreenContainer(
                    puzzleId = screen.puzzleId,
                    repository = repository,
                    settingsRepository = settingsRepository,
                    settingsVersion = settingsVersion,
                    activeGameState = activePlayGameState,
                    activePuzzleId = activePlayPuzzleId,
                    onGameStateCreated = { newState, pId ->
                        activePlayGameState = newState
                        activePlayPuzzleId = pId
                    },
                    onNavigateBack = {
                        activePlayGameState = null
                        activePlayPuzzleId = null
                        navController.popBackStack()
                        refreshTrigger++
                    },
                    onSettingsClicked = {
                        navController.navigateTo(Screen.Settings)
                    },
                    onSettingsChanged = { settingsVersion++ },
                    onExportPuzzle = { game, folderName ->
                        exportBackup(BackupContent.Puzzle(game.id), backupFileName(folderName, game.id))
                    },
                    onSharePuzzleJson = { game -> shareService.shareFile(PuzzleSharing.fileName(game), PuzzleSharing.toJson(game)) },
                    isFolderAnnounced = announcedPuzzleId == screen.puzzleId,
                    onFolderAnnounced = { announcedPuzzleId = null },
                    isCustomTheme = themeVariant == (if (isDark) "custom_dark" else "custom_light"),
                    isCoveredByWindow = isExporting || operationError != null || pendingExternalImport != null || pendingTheme != null ||
                        importProgressState != null,
                    modifier = modifier
                )
            }

            is Screen.Edit -> {
                val availableFolders by produceState<List<FolderInfo>>(initialValue = emptyList(), repository, refreshTrigger) {
                    value = repository?.getFolderList() ?: emptyList()
                }

                val initialGame = remember(screen.puzzleId, screen.initialValues, repository) {
                    if (screen.puzzleId != null) {
                        repository?.getPuzzle(screen.puzzleId, isEditMode = true)
                    } else if (!screen.initialValues.isNullOrEmpty()) {
                        val (board, _) = SudokuBoard.deserialize(screen.initialValues, true)
                        SudokuGame(board).apply {
                            if (screen.folderId != null) folderId = screen.folderId
                        }
                    } else {
                        null
                    }
                }

                val editSession = remember(screen) {
                    activeEditSession?.takeIf { it.first == screen }?.second ?: PuzzleEditSession()
                }
                SideEffect { activeEditSession = screen to editSession }

                PuzzleEditScreen(
                    puzzleId = screen.puzzleId,
                    initialFolderId = screen.folderId,
                    availableFolders = availableFolders,
                    initialGame = initialGame,
                    onSavePuzzle = { game, folderId ->
                        game.folderId = folderId
                        if (screen.puzzleId == null) {
                            repository?.insertPuzzle(game)
                        } else {
                            repository?.updatePuzzle(game)
                            repository?.updateDefinition(screen.puzzleId, game.definitionData)
                        }
                        refreshTrigger++
                    },
                    onNavigateBack = {
                        navController.popBackStack()
                        refreshTrigger++
                    },
                    onSettingsClicked = {
                        navController.navigateTo(Screen.Settings)
                    },
                    findFolderWithPuzzle = { clues -> repository?.findFolderNameOfPuzzle(clues, exceptPuzzleId = screen.puzzleId) },
                    editSession = editSession,
                    modifier = modifier
                )
            }

            is Screen.Settings -> {
                SettingsScreen(
                    settingsRepository = settingsRepository,
                    onNavigateBack = {
                        navController.popBackStack()
                    },
                    onSettingsChanged = {
                        settingsVersion++
                    },
                    onNavigateToCustomTheme = { isDarkTheme ->
                        navController.navigateTo(Screen.CustomTheme(isDarkTheme))
                    },
                    isScanPuzzleAvailable = onScanPuzzle != null,
                    modifier = modifier
                )
            }

            is Screen.CustomTheme -> {
                CustomThemeScreen(
                    isDark = screen.isDark,
                    settingsRepository = settingsRepository,
                    onNavigateBack = {
                        navController.popBackStack()
                    },
                    onSettingsChanged = {
                        settingsVersion++
                    },
                    onExportTheme = { name ->
                        settingsRepository?.getSharedTheme(screen.isDark, name)?.let { theme ->
                            try {
                                shareService.shareFile(ThemeSharing.fileName(theme), ThemeSharing.write(theme))
                            } catch (e: Exception) {
                                operationError = Res.string.unknown_export_error to e.message.orEmpty()
                            }
                        }
                    },
                    onImportThemeFile = { file ->
                        offerTheme { ThemeSharing.read(file ?: throw UnreadableThemeException(), SHARED_THEME_COLORS) }
                        file?.delete()
                    },
                    onImportThemeText = { text -> offerTheme { ThemeSharing.read(text, SHARED_THEME_COLORS) } },
                    settingsVersion = settingsVersion,
                    modifier = modifier
                )
            }

            is Screen.About -> {
                AboutScreen(
                    onNavigateBack = {
                        navController.popBackStack()
                    },
                    onLicensesClicked = { navController.navigateTo(Screen.Licenses) },
                    modifier = modifier
                )
            }

            is Screen.Licenses -> {
                LicensesScreen(
                    onNavigateBack = { navController.popBackStack() },
                    onDocumentClicked = { navController.navigateTo(Screen.LicenseText(it)) },
                    modifier = modifier
                )
            }

            is Screen.LicenseText -> {
                LicenseTextScreen(
                    document = screen.document,
                    onNavigateBack = { navController.popBackStack() },
                    modifier = modifier
                )
            }
        }

        pendingExternalImport?.let { pending ->
            val source = pending.first
            val fileName = pending.second
            SelectTargetFolderDialog(
                folders = allFolders,
                fileName = fileName,
                puzzleCount = source.puzzleCount,
                hasFolderNames = source.hasFolderNames,
                currentStrategy = settingsRepository?.importStrategy ?: ImportStrategy.NO_DUPLICATES,
                onDismiss = {
                    pendingExternalImport = null
                    source.dispose()
                },
                onConfirm = { targetFolderId, newFolderName, folderDisplayName, selectedStrategy ->
                    pendingExternalImport = null
                    runImport(source, targetFolderId, newFolderName, folderDisplayName, selectedStrategy)
                }
            )
        }

        pendingTheme?.let { theme ->
            ImportThemeDialog(
                theme = theme,
                onImport = {
                    pendingTheme = null
                    if (settingsRepository != null) {
                        settingsRepository.importTheme(theme)
                        settingsVersion++
                        importedLowContrast = (theme.isDark to settingsRepository.getLowContrastChecks(theme.isDark)).takeIf { it.second.isNotEmpty() }
                        val editor = Screen.CustomTheme(theme.isDark)
                        if (navController.currentScreen != editor) {
                            if (navController.currentScreen is Screen.CustomTheme) navController.popBackStack()
                            navController.navigateTo(editor)
                        }
                    }
                },
                onDismiss = { pendingTheme = null }
            )
        }

        importedLowContrast?.let { (isDarkTheme, checks) ->
            val answer = {
                settingsRepository?.markLowContrastNoticeSeen(isDarkTheme)
                importedLowContrast = null
            }
            LowContrastDialog(
                checks = checks,
                onFix = {
                    settingsRepository?.fixLowContrast(isDarkTheme, checks)
                    settingsVersion++
                    answer()
                },
                onKeep = answer
            )
        }

        if (showImportDialog) {
            ImportPuzzlesDialog(
                folders = allFolders,
                initialFolderId = importTargetFolderId,
                currentStrategy = settingsRepository?.importStrategy ?: ImportStrategy.NO_DUPLICATES,
                onDismiss = { showImportDialog = false },
                openFile = { file -> repository?.openImportFile(file) },
                onImport = { targetFolderId, newFolderName, folderDisplayName, source, selectedStrategy ->
                    showImportDialog = false
                    runImport(source, targetFolderId, newFolderName, folderDisplayName, selectedStrategy)
                }
            )
        }

        importProgressState?.let { state ->
            val singleFolder = state.singleFolder
            val isFolderOpen = (navController.currentScreen as? Screen.PuzzleList)?.folderId == singleFolder?.id
            ImportProgressDialog(
                state = state,
                onCancel = {
                    isImportCancelled = true
                },
                onDone = {
                    importProgressState = null
                },
                onOpenFolder = if (singleFolder == null || isFolderOpen) null else {
                    {
                        importProgressState = null
                        navController.navigateTo(Screen.PuzzleList(singleFolder.id, singleFolder.name))
                    }
                }
            )
        }

        if (showRandomFilterDialog) {
            RandomPuzzleDialog(
                initialUnsolved = settingsRepository?.randomOnlyUnsolved ?: true,
                initialWithMistakes = settingsRepository?.randomOnlyWithMistakes ?: false,
                initialWithHints = settingsRepository?.randomOnlyWithHints ?: false,
                onDismiss = { showRandomFilterDialog = false },
                onConfirm = { unsolved, withMistakes, withHints ->
                    settingsRepository?.randomOnlyUnsolved = unsolved
                    settingsRepository?.randomOnlyWithMistakes = withMistakes
                    settingsRepository?.randomOnlyWithHints = withHints
                    showRandomFilterDialog = false

                    val randomId = repository?.getRandomPuzzleId(
                        unsolved = unsolved,
                        withMistakes = withMistakes,
                        withHints = withHints
                    )
                    if (randomId != null) {
                        announcedPuzzleId = randomId
                        navController.navigateTo(Screen.Play(randomId))
                    } else {
                        showNoRandomPuzzleDialog = true
                    }
                }
            )
        }

        if (showNotPlayableDialog) {
            AlertDialog(
                onDismissRequest = { showNotPlayableDialog = false },
                title = { Text(stringResource(Res.string.puzzle_not_playable_yet)) },
                text = { Text(stringResource(Res.string.puzzle_not_playable_yet_description)) },
                confirmButton = {
                    TextButton(onClick = { showNotPlayableDialog = false }) {
                        Text(stringResource(Res.string.ok))
                    }
                }
            )
        }

        if (showNoRandomPuzzleDialog) {
            AlertDialog(
                onDismissRequest = { showNoRandomPuzzleDialog = false },
                title = { Text(stringResource(Res.string.no_matching_puzzle)) },
                text = {
                    Text(stringResource(Res.string.could_not_find_any_puzzle_matching_your_random_criteria_would_you_like_to_adjust_your_filters))
                },
                confirmButton = {
                    TextButton(
                        onClick = {
                            showNoRandomPuzzleDialog = false
                            showRandomFilterDialog = true
                        }
                    ) {
                        Text(stringResource(Res.string.change_filters))
                    }
                },
                dismissButton = {
                    TextButton(onClick = { showNoRandomPuzzleDialog = false }) {
                        Text(stringResource(Res.string.dismiss))
                    }
                }
            )
        }

        if (showWhatsNewDialog) {
            WhatsNewDialog(onDismiss = { showWhatsNewDialog = false })
        }

        if (showAboutDialog) {
            // The licenses are opened from this window, which is shown again after going back from them.
            val aboutScrollState = rememberScrollState()
            val isReadingLicenses = navController.backStack.any { it is Screen.Licenses }
            if (!isReadingLicenses) {
                AboutDialog(
                    onDismiss = { showAboutDialog = false },
                    onLicensesClicked = { navController.navigateTo(Screen.Licenses) },
                    scrollState = aboutScrollState
                )
            }
        }

        if (showHintStrategiesDialog) {
            HintStrategiesDialog(onDismiss = { showHintStrategiesDialog = false })
        }

        if (showSaveLogsDialog) {
            SaveLogsDialog(
                repository = repository,
                settingsRepository = settingsRepository,
                onDismiss = { showSaveLogsDialog = false }
            )
        }

        operationError?.let { (messageResource, details) ->
            AlertDialog(
                onDismissRequest = { operationError = null },
                title = { Text(stringResource(Res.string.error)) },
                text = {
                    val baseText = stringResource(messageResource)
                    Text(if (details.isBlank()) baseText else "$baseText\n\n$details")
                },
                confirmButton = {
                    TextButton(onClick = { operationError = null }) {
                        Text(stringResource(Res.string.ok))
                    }
                }
            )
        }

        if (isExporting) {
            val colors = LocalSudokuColors.current
            AlertDialog(
                onDismissRequest = {},
                title = {
                    Text(
                        text = stringResource(Res.string.exporting_puzzles),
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
                            text = stringResource(Res.string.preparing_export_file_please_wait),
                            fontSize = 14.sp,
                            color = colors.uiText
                        )
                    }
                },
                confirmButton = {},
                containerColor = colors.surface
            )
        }
        }
    }
}

private fun folderContent(folderId: Long): BackupContent = VirtualFolder.of(folderId)?.let { BackupContent.Virtual(it) } ?: BackupContent.Folder(folderId)

/** Name of an exported file. [puzzleId] is given if it holds only that puzzle. */
private fun backupFileName(folderName: String, puzzleId: Long? = null): String {
    val cleanName = cleanFileName(folderName).ifEmpty { if (puzzleId == null) "folder" else "puzzle" }
    val puzzlePart = if (puzzleId == null) "" else "-puzzle-$puzzleId"
    return "$cleanName$puzzlePart-${getTimestamp()}.opensudokuce"
}

/**
 * When reopening the puzzle played last, restores its keypad edit mode and armed digit
 * ("Insert on tap" / "Pop-up on cell tap"). Any other puzzle starts in value mode with no digit armed.
 * Must run before [GameSettingsRepository.lastGamePuzzleId] is updated, which resets the saved state.
 */
private fun restoreKeypadState(gameState: SudokuGameState, puzzleId: Long, settingsRepository: GameSettingsRepository?) {
    if (settingsRepository == null || settingsRepository.lastGamePuzzleId != puzzleId) return
    val editMode = SudokuEditMode.fromId(settingsRepository.lastGameKeyboardEditMode)
    gameState.editMode = when {
        // Fall back if the saved mode has since been turned off in Settings
        editMode == SudokuEditMode.COLOR && !settingsRepository.isBackgroundColorEnabled -> SudokuEditMode.VALUE
        editMode == SudokuEditMode.CENTER_NOTE &&
            settingsRepository.doubleMarksMode == io.github.opensudokuce.gui.settings.DoubleMarksMode.SINGLE -> SudokuEditMode.CORNER_NOTE
        else -> editMode
    }
    val digit = settingsRepository.lastGameKeyboardSelectedNumber
    if (digit in 1..9 &&
        (gameState.inputMethod == InputMethodMode.INSERT_ON_TAP || gameState.inputMethod == InputMethodMode.POPUP_DIAL)
    ) {
        gameState.selectedKeypadDigit = digit
    }
}

/**
 * Selects the cell that was selected when the puzzle played last was left, or the cell of the last move.
 * Must run before [GameSettingsRepository.lastGamePuzzleId] is updated, which resets the saved state.
 */
internal fun restoreSelectedCell(gameState: SudokuGameState, puzzleId: Long, settingsRepository: GameSettingsRepository?) {
    if (settingsRepository == null || gameState.isViewingSolved) return
    val row = settingsRepository.lastGameSelectedRow
    val column = settingsRepository.lastGameSelectedColumn
    if (settingsRepository.lastGamePuzzleId == puzzleId && row in 0..8 && column in 0..8) {
        gameState.selectCell(row, column)
    } else {
        gameState.game.lastCommandCell?.let { gameState.selectCell(it.rowIndex, it.columnIndex) }
    }
}

@Composable
private fun PlayScreenContainer(
    puzzleId: Long,
    repository: SudokuRepository?,
    settingsRepository: GameSettingsRepository?,
    settingsVersion: Int = 0,
    activeGameState: SudokuGameState? = null,
    activePuzzleId: Long? = null,
    onGameStateCreated: ((SudokuGameState, Long) -> Unit)? = null,
    onNavigateBack: () -> Unit,
    onSettingsClicked: () -> Unit,
    onSettingsChanged: () -> Unit,
    onExportPuzzle: (game: SudokuGame, folderName: String) -> Unit,
    onSharePuzzleJson: (SudokuGame) -> Unit,
    isFolderAnnounced: Boolean,
    onFolderAnnounced: () -> Unit,
    isCustomTheme: Boolean,
    isCoveredByWindow: Boolean,
    modifier: Modifier = Modifier
) {
    @Suppress("UNUSED_EXPRESSION")
    settingsVersion // read to trigger recomposition when settings change
    val localizedPuzzleTitle = if (puzzleId > 0) {
        stringResource(Res.string.puzzle_number_title, puzzleId)
    } else {
        stringResource(Res.string.puzzle_generic_title)
    }
    val defaultFolderName = stringResource(Res.string.sudoku)
    val gameState = remember(puzzleId, repository, localizedPuzzleTitle) {
        if (activeGameState != null && activePuzzleId == puzzleId) {
            activeGameState
        } else {
            val game = repository?.getPuzzle(puzzleId, isEditMode = false) ?: run {
                val (board, _) = SudokuBoard.deserialize(DEFAULT_PUZZLE, false)
                SudokuGame(board)
            }
            if (game.id > 0 && game.solution == null) {
                val count = game.board.solutionCount
                if (count == 1) {
                    val sol = game.board.serializeSolution()
                    game.solution = sol
                    repository?.updatePuzzleSolution(game.id, sol)
                } else if (count == 0) {
                    game.solution = "none"
                    repository?.updatePuzzleSolution(game.id, "none")
                }
            }
            val folder = repository?.getFolderInfo(game.folderId)
            val folderName = folder?.name ?: ""
            val initialInputMethod = settingsRepository?.activeInputMethod ?: InputMethodMode.CONTROL_PANEL
            val initialHighlightWrongValues = settingsRepository?.highlightWrongValues ?: WrongValueHighlightMode.INDIRECT
            game.isCheckDirectErrors = initialHighlightWrongValues != WrongValueHighlightMode.OFF
            game.isCheckIndirectErrors = initialHighlightWrongValues == WrongValueHighlightMode.INDIRECT
            game.mistakeDelay = (settingsRepository?.mistakeDelay ?: MistakeDelay.OFF).duration
            game.isRemoveMarksOnEntry = settingsRepository?.isRemoveMarksOnInput ?: true
            val persistedHintLevel = settingsRepository?.getLastHintLevel(game.id)
            val persistedHintSignature = settingsRepository?.getLastHintSignature(game.id)
            val persistedHintSnapshot = settingsRepository?.getLastHintBoardSnapshot(game.id)
            val initialSameValueHighlightMode = settingsRepository?.sameValueHighlightMode ?: io.github.opensudokuce.gui.settings.SameValueHighlightMode.NUMBERS_AND_MARK_VALUES
            val newState = SudokuGameState(
                game = game,
                title = localizedPuzzleTitle,
                folderName = folderName,
                initialInputMethod = initialInputMethod,
                initialHighlightWrongValues = initialHighlightWrongValues,
                initialSameValueHighlightMode = initialSameValueHighlightMode,
                initialHintLevel = persistedHintLevel,
                initialHintSignature = persistedHintSignature,
                initialHintBoardSnapshot = persistedHintSnapshot
            ).apply {
                restoreKeypadState(this, puzzleId, settingsRepository)
                restoreSelectedCell(this, puzzleId, settingsRepository)
                onStateChanged = {
                    repository?.updatePuzzle(game)
                }
                onInputMethodChanged = { method ->
                    settingsRepository?.activeInputMethod = method
                }
                onHintStateChanged = { level, signature, snapshot ->
                    settingsRepository?.setLastHintState(game.id, level, signature, snapshot)
                }
                onHintStateCleared = {
                    settingsRepository?.clearLastHintState(game.id)
                }
            }
            onGameStateCreated?.invoke(newState, puzzleId)
            newState
        }
    }

    // Ensure state change callback is bound to current repository
    gameState.onStateChanged = {
        repository?.updatePuzzle(gameState.game)
    }
    gameState.onInputMethodChanged = { method ->
        settingsRepository?.activeInputMethod = method
    }
    gameState.onHintStateChanged = { level, signature, snapshot ->
        settingsRepository?.setLastHintState(gameState.game.id, level, signature, snapshot)
    }
    gameState.onHintStateCleared = {
        settingsRepository?.clearLastHintState(gameState.game.id)
    }

    // Update rating for the puzzle if it is missing or computed with an outdated rating engine version
    LaunchedEffect(gameState.game.id, repository) {
        val game = gameState.game
        if (game.id > 0 && (game.ratingLevel < 1 || game.ratingVersion < StrategyIds.RATING_VERSION)) {
            withContext(Dispatchers.Default) {
                val (boardCopy, _) = SudokuBoard.deserialize(game.board.originalValues, false)
                val testGame = SudokuGame(boardCopy)
                val puzzleRating = PuzzleRating(testGame, DefaultStringResolver)
                val state = puzzleRating.startRatingOriginal()
                if (state == RatingResultState.RATING_FINISHED) {
                    game.ratingVersion = StrategyIds.RATING_VERSION
                    game.ratingLevel = puzzleRating.getRatingLevel()
                    game.ratingValue = puzzleRating.getRatingValue()
                    game.ratingStrategies = puzzleRating.getStrategyUsedMap()
                    repository?.updatePuzzleRating(
                        game.id,
                        StrategyIds.RATING_VERSION,
                        game.ratingLevel,
                        game.ratingValue,
                        game.ratingStrategies
                    )
                    gameState.boardVersion++
                } else if (state == RatingResultState.RATING_INCOMPLETE) {
                    game.ratingVersion = StrategyIds.RATING_VERSION
                    game.ratingLevel = StrategyLevelIds.MASTER.getStrategyLevelId()
                    game.ratingValue = 999
                    game.ratingStrategies = puzzleRating.getStrategyUsedMap()
                    repository?.updatePuzzleRating(
                        game.id,
                        StrategyIds.RATING_VERSION,
                        game.ratingLevel,
                        game.ratingValue,
                        game.ratingStrategies
                    )
                    gameState.boardVersion++
                }
            }
        }
    }

    // Synchronize input method if changed in settings
    LaunchedEffect(settingsVersion) {
        val currentSettingInputMethod = settingsRepository?.activeInputMethod ?: InputMethodMode.CONTROL_PANEL
        val enabledMethods = settingsRepository?.getEnabledInputMethods() ?: InputMethodMode.entries
        val targetMethod = if (enabledMethods.contains(currentSettingInputMethod)) {
            currentSettingInputMethod
        } else {
            enabledMethods.firstOrNull() ?: InputMethodMode.CONTROL_PANEL
        }
        if (gameState.inputMethod != targetMethod || !enabledMethods.contains(gameState.inputMethod)) {
            gameState.inputMethod = targetMethod
            gameState.selectedKeypadDigit = 0
            if (targetMethod == InputMethodMode.POPUP_DIAL) {
                val cell = gameState.selectedCell
                val isModifiable = cell != null && (cell.isEditable || gameState.game.board.isEditMode)
                if (isModifiable && cell.value != 0 && (gameState.editMode == SudokuEditMode.CORNER_NOTE || gameState.editMode == SudokuEditMode.CENTER_NOTE)) {
                    gameState.editMode = SudokuEditMode.VALUE
                }
            }
        }
    }

    // Synchronize wrong values highlight mode if changed in settings
    val highlightWrongValues = settingsRepository?.highlightWrongValues ?: WrongValueHighlightMode.INDIRECT
    if (gameState.highlightWrongValues != highlightWrongValues) {
        gameState.highlightWrongValues = highlightWrongValues
    }
    LaunchedEffect(highlightWrongValues) {
        gameState.game.isCheckDirectErrors = highlightWrongValues != WrongValueHighlightMode.OFF
        gameState.game.isCheckIndirectErrors = highlightWrongValues == WrongValueHighlightMode.INDIRECT
    }

    val mistakeDelay = settingsRepository?.mistakeDelay ?: MistakeDelay.OFF
    LaunchedEffect(gameState, mistakeDelay) {
        gameState.game.mistakeDelay = mistakeDelay.duration
    }

    // Apply "remove pencil marks on number entry" when it changes in settings
    val removeMarksOnInput = settingsRepository?.isRemoveMarksOnInput ?: true
    LaunchedEffect(gameState, removeMarksOnInput) {
        gameState.game.isRemoveMarksOnEntry = removeMarksOnInput
    }

    val tapSafetyZone = settingsRepository?.tapSafetyZone ?: TapSafetyZone.OFF
    val tapSafetyZoneMode = settingsRepository?.tapSafetyZoneMode ?: TapSafetyZoneMode.DEAD_ZONE
    LaunchedEffect(gameState, tapSafetyZone, tapSafetyZoneMode) {
        gameState.tapSafetyZone = tapSafetyZone
        gameState.tapSafetyZoneMode = tapSafetyZoneMode
    }

    val isClashingDigitRejected = settingsRepository?.isClashingDigitRejected ?: false
    LaunchedEffect(gameState, isClashingDigitRejected) {
        gameState.isClashingDigitRejected = isClashingDigitRejected
    }

    // Persist input method changes
    LaunchedEffect(gameState.inputMethod) {
        settingsRepository?.activeInputMethod = gameState.inputMethod
    }

    // Persist the keypad edit mode and armed digit, restored when this puzzle is opened again
    LaunchedEffect(gameState.editMode) {
        settingsRepository?.lastGameKeyboardEditMode = gameState.editMode.id
    }
    LaunchedEffect(gameState.selectedKeypadDigit) {
        settingsRepository?.lastGameKeyboardSelectedNumber = gameState.selectedKeypadDigit
    }

    // Persist the selected cell, restored when this puzzle is opened again
    LaunchedEffect(gameState.selectedRow, gameState.selectedCol) {
        settingsRepository?.lastGameSelectedRow = gameState.selectedRow
        settingsRepository?.lastGameSelectedColumn = gameState.selectedCol
    }

    // Persist as last played
    remember(puzzleId) {
        settingsRepository?.lastGamePuzzleId = puzzleId
    }

    // Pause timer and save puzzle state when navigating away (e.g. to Settings)
    DisposableEffect(gameState) {
        onDispose {
            gameState.pause()
            repository?.updatePuzzle(gameState.game)
        }
    }

    // Keep screen awake while actively playing a puzzle
    val keepScreenOnSetting = settingsRepository?.keepScreenOn ?: true
    val isKeepScreenOn = keepScreenOnSetting && !gameState.isPaused && !gameState.isCompleted
    KeepScreenOn(enabled = isKeepScreenOn)

    val showTime = settingsRepository?.isShowTime ?: true
    val showMistakes = settingsRepository?.isShowMistakeCounter ?: true
    val digitCountMode = settingsRepository?.digitCountMode ?: DigitCountMode.OFF
    val bellEnabled = settingsRepository?.bellEnabled ?: false
    val isHapticEnabled = settingsRepository?.isHapticFeedbackEnabled ?: true
    val screenBorderSize = settingsRepository?.screenBorderSize ?: 0
    val defaultHintLevel = settingsRepository?.defaultHintLevel ?: io.github.opensudokuce.game.nextstep.HintLevels.LEVEL1
    val isCellColoringEnabled = settingsRepository?.isBackgroundColorEnabled ?: true
    val highlightCompletedValues = settingsRepository?.isHighlightCompletedValues ?: true
    val selectedFont = settingsRepository?.selectedFont ?: "123456789"
    val doubleMarksMode = settingsRepository?.doubleMarksMode ?: io.github.opensudokuce.gui.settings.DoubleMarksMode.SINGLE
    val sameValueHighlightMode = settingsRepository?.sameValueHighlightMode ?: io.github.opensudokuce.gui.settings.SameValueHighlightMode.NUMBERS_AND_MARK_VALUES
    gameState.sameValueHighlightMode = sameValueHighlightMode
    val highlightInvalidPencilMarks = settingsRepository?.isValidatePencilMarks ?: false
    val touchHighlight = settingsRepository?.touchHighlight ?: TouchHighlight.ROW_COLUMN
    val isTouchHighlightKept = settingsRepository?.isTouchHighlightKept ?: false
    val enabledInputMethods = settingsRepository?.getEnabledInputMethods() ?: io.github.opensudokuce.gui.settings.InputMethodMode.entries
    val showHints = settingsRepository?.isShowHints ?: true
    var isLowContrastNoticeOpen by remember { mutableStateOf(false) }

    OpenSudokuPlayScreen(
        gameState = gameState,
        showTime = showTime,
        showMistakes = showMistakes,
        digitCountMode = digitCountMode,
        bellEnabled = bellEnabled,
        isHapticFeedbackEnabled = isHapticEnabled,
        screenBorderSize = screenBorderSize,
        defaultHintLevel = defaultHintLevel,
        isCellColoringEnabled = isCellColoringEnabled,
        highlightCompletedValues = highlightCompletedValues,
        selectedFont = selectedFont,
        doubleMarksMode = doubleMarksMode,
        sameValueHighlightMode = sameValueHighlightMode,
        sameValueHighlightStyle = settingsRepository?.sameValueHighlightStyle ?: io.github.opensudokuce.gui.settings.SameValueHighlightMode.NUMBERS_AND_MARK_VALUES,
        highlightInvalidPencilMarks = highlightInvalidPencilMarks,
        highlightWrongValues = highlightWrongValues,
        showHints = showHints,
        enabledInputMethods = enabledInputMethods,
        touchHighlight = touchHighlight,
        isTouchHighlightKept = isTouchHighlightKept,
        isClockStopped = isLowContrastNoticeOpen || isCoveredByWindow,
        openingMessage = if (isFolderAnnounced) {
            LocalizedUiMessage(
                Res.string.playing_random_puzzle_toast,
                listOf(gameState.folderName.ifEmpty { defaultFolderName }),
                durationMillis = 4000L
            )
        } else {
            null
        },
        onOpeningMessageShown = onFolderAnnounced,
        keypadHighlightingEnabled = settingsRepository?.isKeypadHighlightingEnabled ?: true,
        hasSeenLongTapTutorial = settingsRepository?.hasSeenLongTapTutorial ?: true,
        onLongTapTutorialSeen = {
            settingsRepository?.hasSeenLongTapTutorial = true
        },
        showTutorial = settingsRepository?.isShowTutorial ?: false,
        isTutorialStepSeen = { step -> settingsRepository?.isTutorialStepSeen(step) ?: true },
        onTutorialStepSeen = { step -> settingsRepository?.markTutorialStepSeen(step) },
        onTutorialSkipped = { settingsRepository?.isShowTutorial = false },
        onNavigateBack = {
            // Save state on exit
            repository?.updatePuzzle(gameState.game)
            onNavigateBack()
        },
        onSettingsClicked = onSettingsClicked,
        onToggleBell = { newBell ->
            settingsRepository?.bellEnabled = newBell
        },
        onInputMethodChanged = { newMethod ->
            settingsRepository?.activeInputMethod = newMethod
        },
        onExportPuzzle = { game ->
            // Files are written from the database, so the latest moves must be there.
            repository?.updatePuzzle(game)
            onExportPuzzle(game, gameState.folderName.ifEmpty { defaultFolderName })
        },
        onSharePuzzleJson = onSharePuzzleJson,
        onFavoriteChanged = { game -> repository?.updateFavorite(game.id, game.isFavorite) },
        modifier = modifier
    )

    LowContrastNotice(
        settingsRepository = settingsRepository,
        isCustomTheme = isCustomTheme,
        settingsVersion = settingsVersion,
        onSettingsChanged = onSettingsChanged,
        onOpenChanged = { isLowContrastNoticeOpen = it }
    )
}
