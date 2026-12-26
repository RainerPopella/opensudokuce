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

package io.github.opensudokuce.ui.startup

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import io.github.opensudokuce.repository.SudokuRepository
import io.github.opensudokuce.settings.GameSettingsRepository
import io.github.opensudokuce.ui.isAppInDarkTheme
import io.github.opensudokuce.ui.theme.LocalSudokuColors
import io.github.opensudokuce.ui.theme.OpenSudokuTheme
import io.github.opensudokuce.ui.themeVariantFor
import opensudoku.shared.generated.resources.Res
import opensudoku.shared.generated.resources.updating_puzzle_database
import org.jetbrains.compose.resources.stringResource

/** Shows [content] once the database is ready, and until then a spinner. */
@Composable
fun DatabaseStartupGate(
    startup: DatabaseStartup,
    settingsRepository: GameSettingsRepository,
    content: @Composable (SudokuRepository) -> Unit
) {
    startup.failure?.let { throw it }
    val repository = startup.repository
    if (repository != null) {
        content(repository)
    } else {
        val isDark = isAppInDarkTheme(settingsRepository)
        OpenSudokuTheme(
            darkTheme = isDark,
            themeVariant = themeVariantFor(isDark, settingsRepository),
            settingsRepository = settingsRepository
        ) {
            DatabaseProgressScreen(isMigrating = startup.isMigrating)
        }
    }
}

@Composable
private fun DatabaseProgressScreen(isMigrating: Boolean) {
    val colors = LocalSudokuColors.current
    Box(modifier = Modifier.fillMaxSize().background(colors.background), contentAlignment = Alignment.Center) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            CircularProgressIndicator(color = colors.activeModeBackground)
            if (isMigrating) {
                Text(
                    text = stringResource(Res.string.updating_puzzle_database),
                    color = MaterialTheme.colorScheme.onBackground
                )
            }
        }
    }
}
