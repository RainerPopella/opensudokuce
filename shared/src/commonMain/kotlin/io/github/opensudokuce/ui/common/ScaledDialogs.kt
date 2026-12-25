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

package io.github.opensudokuce.ui.common

import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.AlertDialogDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.isSpecified
import androidx.compose.material3.AlertDialog as MaterialAlertDialog
import androidx.compose.material3.BasicAlertDialog as MaterialBasicAlertDialog
import androidx.compose.material3.DropdownMenu as MaterialDropdownMenu
import androidx.compose.material3.DropdownMenuItem as MaterialDropdownMenuItem
import io.github.opensudokuce.ui.theme.LocalSudokuColors
import io.github.opensudokuce.ui.tv.remoteWindow

/** Material dialog with its content enlarged in large windows. Use it instead of the Material one. */
@Composable
internal fun AlertDialog(
    onDismissRequest: () -> Unit,
    confirmButton: @Composable () -> Unit,
    modifier: Modifier = Modifier,
    dismissButton: @Composable (() -> Unit)? = null,
    icon: @Composable (() -> Unit)? = null,
    title: @Composable (() -> Unit)? = null,
    text: @Composable (() -> Unit)? = null,
    containerColor: Color = AlertDialogDefaults.containerColor
) {
    MaterialAlertDialog(
        onDismissRequest = onDismissRequest,
        confirmButton = { ScaledContent(confirmButton) },
        modifier = modifier.remoteWindow(),
        dismissButton = dismissButton?.let { { ScaledContent(it) } },
        icon = icon?.let { { ScaledContent(it) } },
        title = title?.let { { ScaledContent(it) } },
        text = text?.let { { ScaledContent(it) } },
        containerColor = containerColor
    )
}

/** Empty Material dialog with its content enlarged in large windows. Use it instead of the Material one. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun BasicAlertDialog(onDismissRequest: () -> Unit, content: @Composable () -> Unit) {
    MaterialBasicAlertDialog(onDismissRequest = onDismissRequest, modifier = Modifier.remoteWindow()) { ScaledContent(content) }
}

/** Material menu with its items enlarged in large windows and a scroll bar when they do not fit. Use it instead of the Material one, with the height limit in [maxHeight]. */
@Composable
internal fun DropdownMenu(
    expanded: Boolean,
    onDismissRequest: () -> Unit,
    modifier: Modifier = Modifier,
    maxHeight: Dp = Dp.Unspecified,
    content: @Composable ColumnScope.() -> Unit
) {
    // In pixels, because the menu may have another density than its caller.
    val maxHeightPx = if (maxHeight.isSpecified) with(LocalDensity.current) { maxHeight.roundToPx() } else null
    val scrollState = rememberScrollState()
    MaterialDropdownMenu(
        expanded = expanded,
        onDismissRequest = onDismissRequest,
        modifier = (if (maxHeightPx != null) modifier.maxHeightPx(maxHeightPx) else modifier)
            .remoteWindow(isShown = expanded)
            .verticalScrollIndicator(scrollState, LocalSudokuColors.current.uiTextSecondary, isInside = true),
        scrollState = scrollState
    ) {
        ScaledContent { content() }
    }
}

/**
 * Material menu item that keeps a space above and below a text of several lines. Items of one line have the ordinary height.
 * Use it instead of the Material one.
 */
@Composable
internal fun DropdownMenuItem(
    text: @Composable () -> Unit,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    trailingIcon: @Composable (() -> Unit)? = null,
    enabled: Boolean = true
) = MaterialDropdownMenuItem(
    text = text,
    onClick = onClick,
    modifier = modifier,
    trailingIcon = trailingIcon,
    enabled = enabled,
    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp)
)

private fun Modifier.maxHeightPx(limit: Int): Modifier = layout { measurable, constraints ->
    val maxHeight = minOf(limit, constraints.maxHeight).coerceAtLeast(constraints.minHeight)
    val placeable = measurable.measure(constraints.copy(maxHeight = maxHeight))
    layout(placeable.width, placeable.height) { placeable.place(0, 0) }
}
