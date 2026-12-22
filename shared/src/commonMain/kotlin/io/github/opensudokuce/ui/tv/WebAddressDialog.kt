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

package io.github.opensudokuce.ui.tv

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.UriHandler
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.opensudokuce.ui.common.AlertDialog
import io.github.opensudokuce.ui.theme.LocalSudokuColors
import opensudoku.shared.generated.resources.Res
import opensudoku.shared.generated.resources.ok
import opensudoku.shared.generated.resources.open_address_on_another_device
import org.jetbrains.compose.resources.stringResource

/** Passes web addresses to [onAddress] instead of opening them. */
internal class AddressUriHandler(private val onAddress: (String) -> Unit) : UriHandler {
    override fun openUri(uri: String) = onAddress(uri)
}

@Composable
internal fun WebAddressDialog(address: String, onDismiss: () -> Unit) {
    val colors = LocalSudokuColors.current
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = colors.background,
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(stringResource(Res.string.open_address_on_another_device), color = colors.uiText)
                Text(address, fontSize = 18.sp, fontWeight = FontWeight.Bold, color = colors.uiText)
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(Res.string.ok), color = colors.activeModeBackground)
            }
        }
    )
}
