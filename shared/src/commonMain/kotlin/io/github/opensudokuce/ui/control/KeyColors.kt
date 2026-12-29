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
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.opensudokuce.ui.theme.LocalSudokuColors
import io.github.opensudokuce.ui.theme.SudokuColorScheme

/** Colors of a key of the keypad or the pop-up dial; [frame] is null for a key without a frame. */
internal data class KeyColors(val background: Color, val content: Color, val frame: Color?)

/**
 * A selected key has a light tint and a frame in [SudokuColorScheme.selectedKey], so that the keypad does not draw attention from the board.
 * A dimmed one keeps these signs, only paler.
 */
internal fun SudokuColorScheme.keyColors(isSelected: Boolean, isDimmed: Boolean = false): KeyColors {
    val background = if (isSelected) selectedKeyBackground else keypadBackground
    val content = if (isSelected) selectedKeyContent else keypadText
    return KeyColors(
        background = if (isDimmed) background.copy(alpha = if (isSelected) 0.6f else 0.4f) else background,
        content = if (isDimmed) content.copy(alpha = if (isSelected) 0.5f else 0.35f) else content,
        frame = selectedKey.copy(alpha = if (isDimmed) 0.5f else 1f).takeIf { isSelected }
    )
}

/** Sample keys in the colors of the theme: an ordinary digit, a selected one, a mode key and the active mode key. */
@Composable
internal fun KeypadColorsPreview(modifier: Modifier = Modifier) {
    val colors = LocalSudokuColors.current
    Row(
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .background(colors.background)
            .clearAndSetSemantics {}
            .size(width = 220.dp, height = 60.dp),
        horizontalArrangement = Arrangement.SpaceEvenly,
        verticalAlignment = Alignment.CenterVertically
    ) {
        SampleKey(isSelected = false) { Text("1", fontSize = 23.sp, fontWeight = FontWeight.SemiBold, color = it) }
        SampleKey(isSelected = true) { Text("2", fontSize = 23.sp, fontWeight = FontWeight.Bold, color = it) }
        SampleKey(isSelected = false) { Icon(SudokuIcons.PrimaryMark, contentDescription = null, tint = it, modifier = Modifier.size(24.dp)) }
        SampleKey(isSelected = true) { Icon(SudokuIcons.EnterNumber, contentDescription = null, tint = it, modifier = Modifier.size(24.dp)) }
    }
}

@Composable
private fun SampleKey(isSelected: Boolean, content: @Composable (Color) -> Unit) {
    val keyColors = LocalSudokuColors.current.keyColors(isSelected)
    val shape = RoundedCornerShape(8.dp)
    Box(
        modifier = Modifier
            .size(44.dp)
            .clip(shape)
            .background(keyColors.background)
            .then(keyColors.frame?.let { Modifier.border(2.dp, it, shape) } ?: Modifier),
        contentAlignment = Alignment.Center
    ) {
        content(keyColors.content)
    }
}
