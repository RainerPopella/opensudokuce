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

package io.github.opensudokuce.ui.theme

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.compositeOver
import opensudoku.shared.generated.resources.Res
import opensudoku.shared.generated.resources.clue_value_text
import opensudoku.shared.generated.resources.editable_cell_value_text
import opensudoku.shared.generated.resources.error_value_text
import opensudoku.shared.generated.resources.even_box_clue_text
import opensudoku.shared.generated.resources.even_box_pencil_marks_text
import opensudoku.shared.generated.resources.even_box_value_text
import opensudoku.shared.generated.resources.highlighted_pencil_marks_text
import opensudoku.shared.generated.resources.highlighted_value_text
import opensudoku.shared.generated.resources.pencil_marks_text_2
import opensudoku.shared.generated.resources.secondary_pencil_marks_text
import opensudoku.shared.generated.resources.touched_pencil_marks_text
import opensudoku.shared.generated.resources.touched_value_text
import org.jetbrains.compose.resources.StringResource

/** The lowest contrast ratio at which text on the board is considered readable. */
const val MIN_TEXT_CONTRAST = 3.0f

/**
 * A text color of a custom theme and the background it is read on.
 */
enum class ContrastCheck(
    val title: StringResource,
    val textSuffix: String,
    private val backgroundSuffix: String,
    private val text: (SudokuColorScheme) -> Color,
    private val background: (SudokuColorScheme) -> Color,
    val isEvenBox: Boolean = false
) {
    VALUE(Res.string.editable_cell_value_text, "ValueText", "Background", { it.textValue }, { it.cellBackground }),
    PENCIL_MARKS(Res.string.pencil_marks_text_2, "MarksText", "Background", { it.textMark }, { it.cellBackground }),
    SECONDARY_PENCIL_MARKS(
        Res.string.secondary_pencil_marks_text, "SecondaryMarksText", "Background",
        { it.textSecondaryMark }, { it.cellBackground }
    ),
    CLUE(Res.string.clue_value_text, "GivenValueText", "GivenValueBackground", { it.textGivenValue }, { it.cellGivenBackground }),
    HIGHLIGHTED_VALUE(
        Res.string.highlighted_value_text, "HighlightedText", "HighlightedBackground",
        { it.textHighlighted }, { it.cellHighlightedBackground }
    ),
    HIGHLIGHTED_PENCIL_MARKS(
        Res.string.highlighted_pencil_marks_text, "HighlightedMarksText", "HighlightedMarksBackground",
        { it.textMarkHighlighted }, { it.pencilMarksBackground }
    ),
    TOUCHED_VALUE(
        Res.string.touched_value_text, "TouchedText", "TouchedBackground",
        { it.textTouched }, { it.cellTouchedBackground }
    ),
    TOUCHED_PENCIL_MARKS(
        Res.string.touched_pencil_marks_text, "TouchedMarksText", "TouchedBackground",
        { it.textMarkTouched }, { it.cellTouchedBackground }
    ),
    ERROR(Res.string.error_value_text, "TextError", "BackgroundError", { it.textInvalid }, { it.cellInvalidBackground }),
    EVEN_BOX_VALUE(
        Res.string.even_box_value_text, "EvenText", "EvenBackground",
        { it.textEvenBoxValue }, { it.cellEvenBoxBackground }, isEvenBox = true
    ),
    EVEN_BOX_PENCIL_MARKS(
        Res.string.even_box_pencil_marks_text, "EvenMarksText", "EvenBackground",
        { it.textEvenBoxMark }, { it.cellEvenBoxBackground }, isEvenBox = true
    ),
    EVEN_BOX_CLUE(
        Res.string.even_box_clue_text, "EvenGivenValueText", "EvenGivenValueBackground",
        { it.textEvenBoxGivenValue }, { it.cellEvenBoxGivenBackground }, isEvenBox = true
    );

    /** Backgrounds the editor lets the user make partly transparent, so the cell background shows through. */
    private val hasTranslucentBackground: Boolean
        get() = backgroundSuffix == "HighlightedMarksBackground" || backgroundSuffix == "TouchedBackground"

    /** The color seen behind the text: the background may be partly transparent. */
    private fun visibleBackground(scheme: SudokuColorScheme): Color = background(scheme).compositeOver(scheme.cellBackground)

    fun isLow(scheme: SudokuColorScheme): Boolean =
        calculateContrastRatio(text(scheme), visibleBackground(scheme)) < MIN_TEXT_CONTRAST

    /** Black or white, whichever is easier to read on the background. */
    fun readableTextColor(scheme: SudokuColorScheme): Color {
        val background = visibleBackground(scheme)
        return listOf(Color.Black, Color.White).maxBy { calculateContrastRatio(it, background) }
    }

    /** True when the custom theme color stored under [suffix] changes the result of this check. */
    fun dependsOn(suffix: String): Boolean =
        suffix == textSuffix || suffix == backgroundSuffix || (hasTranslucentBackground && suffix == "Background")
}

/** Text colors that are hard to read. Even box colors count only while alternating boxes are shaded. */
fun SudokuColorScheme.lowContrastChecks(): List<ContrastCheck> =
    ContrastCheck.entries.filter { (isEvenBoxShaded || !it.isEvenBox) && it.isLow(this) }
