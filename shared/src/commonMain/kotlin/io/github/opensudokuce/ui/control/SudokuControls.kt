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

package io.github.opensudokuce.ui.control

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.opensudokuce.ui.theme.LocalSudokuColors
import opensudoku.shared.generated.resources.Res
import org.jetbrains.compose.resources.stringResource
import opensudoku.shared.generated.resources.hint

/** [id] is persisted (last used keypad edit mode), so it must stay stable. */
enum class SudokuEditMode(val id: Int) {
    VALUE(0),
    CORNER_NOTE(1),
    CENTER_NOTE(2),
    COLOR(3);

    companion object {
        fun fromId(id: Int): SudokuEditMode = entries.firstOrNull { it.id == id } ?: VALUE
    }
}

@Composable
fun SudokuControls(
    modifier: Modifier = Modifier,
    buttonHeight: Dp = 38.dp,
    onHintClicked: () -> Unit = {}
) {
    val colors = LocalSudokuColors.current

    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 6.dp, vertical = 2.dp),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically
    ) {
        // Hint button
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(buttonHeight)
                .clip(RoundedCornerShape(8.dp))
                .background(colors.keypadButtonBackground)
                .clickable(onClick = onHintClicked),
            contentAlignment = Alignment.Center
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center
            ) {
                Text(text = "💡", fontSize = if (buttonHeight >= 42.dp) 16.sp else 15.sp)
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = stringResource(Res.string.hint),
                    fontSize = if (buttonHeight >= 42.dp) 15.sp else 13.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = colors.keypadButtonContent
                )
            }
        }
    }
}

/** Tall hint button shown to the left of the keypad in portrait. */
@Composable
fun SudokuVerticalHintButton(
    width: Dp,
    height: Dp,
    modifier: Modifier = Modifier,
    onHintClicked: () -> Unit = {}
) {
    val colors = LocalSudokuColors.current
    Box(
        modifier = modifier
            .width(width)
            .height(height)
            .clip(RoundedCornerShape(8.dp))
            .background(colors.keypadButtonBackground)
            .clickable(onClick = onHintClicked),
        contentAlignment = Alignment.Center
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(text = "💡", fontSize = if (width >= 42.dp) 20.sp * keypadContentScale(width) else 16.sp)
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = stringResource(Res.string.hint),
                fontSize = if (width >= 50.dp) 14.sp * keypadContentScale(width) else 12.sp,
                fontWeight = FontWeight.SemiBold,
                color = colors.keypadButtonContent,
                maxLines = 1,
                softWrap = false
            )
        }
    }
}
