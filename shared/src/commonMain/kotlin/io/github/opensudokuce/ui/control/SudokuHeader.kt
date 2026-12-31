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

package io.github.opensudokuce.ui.control

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.SubcomposeLayout
import androidx.compose.ui.layout.layoutId
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.constrainHeight
import androidx.compose.ui.unit.offset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.opensudokuce.ui.common.IconLabel
import io.github.opensudokuce.ui.common.fittingScale
import io.github.opensudokuce.ui.common.scaled
import io.github.opensudokuce.ui.common.smallestTextScale
import opensudoku.shared.generated.resources.navigate_back
import opensudoku.shared.generated.resources.pause
import opensudoku.shared.generated.resources.resume
import org.jetbrains.compose.resources.stringResource
import io.github.opensudokuce.ui.common.EmojiSizedIcon
import opensudoku.shared.generated.resources.Res
import opensudoku.shared.generated.resources.solver_used
import opensudoku.shared.generated.resources.mistakes_counter
import opensudoku.shared.generated.resources.hints_counter
import opensudoku.shared.generated.resources.paused_status
import opensudoku.shared.generated.resources.redo
import opensudoku.shared.generated.resources.settings
import opensudoku.shared.generated.resources.undo
import opensudoku.shared.generated.resources.sudoku_title
import io.github.opensudokuce.ui.theme.LocalSudokuColors

private val VERTICAL_PADDING = 2.dp

/** With a header up to [heightForFullBoard] high the board has its full size. The title is left out when it would take more. */
@Composable
fun SudokuHeader(
    title: String? = null,
    elapsedSeconds: Long = 0L,
    mistakesCount: Int? = null,
    hintsCount: Int? = null,
    isPaused: Boolean = false,
    isSolverUsed: Boolean = false,
    showTime: Boolean = true,
    showMistakes: Boolean = true,
    canUndo: Boolean = false,
    onUndoClicked: (() -> Unit)? = null,
    canRedo: Boolean = false,
    onRedoClicked: (() -> Unit)? = null,
    modifier: Modifier = Modifier,
    heightForFullBoard: Dp = Dp.Infinity,
    onNavigateBack: (() -> Unit)? = null,
    onSettingsClicked: (() -> Unit)? = null,
    actions: @Composable (() -> Unit)? = null,
    onPauseToggleClicked: () -> Unit = {}
) {
    val colors = LocalSudokuColors.current
    val displayTitle = title ?: stringResource(Res.string.sudoku_title)
    val counters = if (showMistakes) {
        val mistakes = mistakesCount ?: 0
        listOf(
            buildAnnotatedString {
                withStyle(SpanStyle(color = if (mistakes > 0) colors.textInvalid else colors.uiTextSecondary)) {
                    append(stringResource(Res.string.mistakes_counter, mistakes))
                }
            },
            AnnotatedString(stringResource(Res.string.hints_counter, hintsCount ?: 0))
        )
    } else {
        emptyList()
    }

    HeaderLayout(
        title = displayTitle,
        titleStyle = LocalTextStyle.current.merge(fontSize = 18.sp, fontWeight = FontWeight.Bold, color = colors.uiText),
        counters = counters,
        counterSeparator = AnnotatedString("  •", SpanStyle(color = colors.uiTextSecondary.copy(alpha = 0.7f))),
        counterStyle = LocalTextStyle.current.merge(fontSize = 11.sp, fontWeight = FontWeight.Medium, color = colors.uiTextSecondary),
        heightForFullBoard = heightForFullBoard - VERTICAL_PADDING * 2,
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 4.dp, vertical = VERTICAL_PADDING)
    ) {
        if (onNavigateBack != null) {
            Box(
                modifier = Modifier
                    .layoutId(HeaderPart.BACK)
                    .clip(RoundedCornerShape(8.dp))
                    .clickable { onNavigateBack() }
                    .padding(horizontal = 8.dp, vertical = 6.dp),
                contentAlignment = Alignment.Center
            ) {
                EmojiSizedIcon(SudokuIcons.Back, stringResource(Res.string.navigate_back), colors.keypadButtonContent, 18.sp)
            }
        }

        Row(
            modifier = Modifier.layoutId(HeaderPart.CONTROLS),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            // a long text in the first control must not push the buttons after it off the screen
            if (isSolverUsed) {
                Box(
                    modifier = Modifier
                        .weight(1f, fill = false)
                        .clip(RoundedCornerShape(8.dp))
                        .background(colors.keypadButtonBackground)
                        .padding(horizontal = 10.dp, vertical = 6.dp),
                    contentAlignment = Alignment.Center
                ) {
                    IconLabel(
                        icon = SudokuIcons.Bolt,
                        text = stringResource(Res.string.solver_used),
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = colors.keypadButtonContent
                    )
                }
            } else if (showTime) {
                Box(
                    modifier = Modifier
                        .weight(1f, fill = false)
                        .clip(RoundedCornerShape(8.dp))
                        .background(colors.keypadButtonBackground)
                        .clickable { onPauseToggleClicked() }
                        .padding(horizontal = 10.dp, vertical = 6.dp),
                    contentAlignment = Alignment.Center
                ) {
                    val minutes = elapsedSeconds / 60
                    val seconds = elapsedSeconds % 60
                    val timeText = if (minutes >= 60) {
                        val hours = minutes / 60
                        val remMinutes = minutes % 60
                        "${hours}:${remMinutes.toString().padStart(2, '0')}:${seconds.toString().padStart(2, '0')}"
                    } else {
                        "${minutes.toString().padStart(2, '0')}:${seconds.toString().padStart(2, '0')}"
                    }

                    IconLabel(
                        icon = if (isPaused) SudokuIcons.Pause else SudokuIcons.Timer,
                        text = if (isPaused) stringResource(Res.string.paused_status) else timeText,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = colors.keypadButtonContent
                    )
                }
            } else {
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .background(colors.keypadButtonBackground)
                        .clickable { onPauseToggleClicked() }
                        .padding(horizontal = 8.dp, vertical = 6.dp),
                    contentAlignment = Alignment.Center
                ) {
                    EmojiSizedIcon(
                        icon = if (isPaused) SudokuIcons.Play else SudokuIcons.Pause,
                        contentDescription = stringResource(if (isPaused) Res.string.resume else Res.string.pause),
                        tint = colors.keypadButtonContent,
                        fontSize = 13.sp
                    )
                }
            }

            if (onUndoClicked != null) {
                HistoryButton(SudokuIcons.Undo, stringResource(Res.string.undo), canUndo, onUndoClicked)
            }
            if (onRedoClicked != null) {
                HistoryButton(SudokuIcons.Redo, stringResource(Res.string.redo), canRedo, onRedoClicked)
            }

            actions?.invoke()

            if (actions == null && onSettingsClicked != null) {
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .clickable { onSettingsClicked() }
                        .padding(horizontal = 6.dp, vertical = 6.dp),
                    contentAlignment = Alignment.Center
                ) {
                    EmojiSizedIcon(SudokuIcons.Settings, stringResource(Res.string.settings), colors.keypadButtonContent, 16.sp)
                }
            }
        }
    }
}

private const val COUNTER_SCALE_STEP = 0.05f

private enum class HeaderPart { BACK, CONTROLS }

/**
 * Where the title and the counters go, measured from the end of the back button. [rowHeight] is the height of the line with the controls.
 * [title] is null when the title is not shown.
 */
private class HeaderArrangement(
    val height: Int, val rowHeight: Int, val title: IntOffset?, val counters: List<IntOffset>, val areCountersInOneLine: Boolean
)

/** Title and counters in one line beside the controls, or null if they do not fit there. */
private fun arrangeInOneLine(title: IntSize, counters: List<IntSize>, controlsHeight: Int, besideWidth: Int, gap: Int): HeaderArrangement? {
    if (title.width + gap + counters.sumOf { it.width + gap } > besideWidth) return null
    val height = maxOf(controlsHeight, title.height, counters.maxOfOrNull { it.height } ?: 0)
    var x = title.width + 2 * gap
    val places = counters.map { counter -> IntOffset(x, (height - counter.height) / 2).also { x += counter.width + gap } }
    return HeaderArrangement(height, height, IntOffset(0, (height - title.height) / 2), places, areCountersInOneLine = true)
}

/**
 * The title with the counters below it, in one line or in two. A title that is wider than [besideWidth] goes below the controls, with
 * the counters in the same line if there is space. Counters wider than [besideWidth] go below the controls too.
 * [counters] have their sizes in one line, with the separators, [stackedCounters] their sizes in two lines, without them.
 */
private fun arrangeInLines(
    title: IntSize?, counters: List<IntSize>, stackedCounters: List<IntSize>, controlsHeight: Int, besideWidth: Int, wholeWidth: Int,
    gap: Int
): HeaderArrangement {
    val isTitleBeside = title == null || title.width <= besideWidth
    val titleHeight = title?.height ?: 0
    val areBeside = isTitleBeside && stackedCounters.all { it.width <= besideWidth }
    val countersWidth = counters.sumOf { it.width } + gap * (counters.size - 1)
    val inOneLine = countersWidth <= if (areBeside) besideWidth else wholeWidth
    val countersHeight = if (inOneLine) counters.maxOfOrNull { it.height } ?: 0 else counters.sumOf { it.height }
    val isTitleInCounterLine = title != null && !isTitleBeside && counters.isNotEmpty() && inOneLine &&
        title.width + 2 * gap + countersWidth <= wholeWidth

    val besideHeight = (if (isTitleBeside) titleHeight else 0) + if (areBeside) countersHeight else 0
    val rowHeight = maxOf(besideHeight, controlsHeight)
    val belowHeight = when {
        isTitleInCounterLine -> maxOf(titleHeight, countersHeight)
        else -> (if (isTitleBeside) 0 else titleHeight) + if (areBeside) 0 else countersHeight
    }
    val titleTop = when {
        isTitleBeside -> (rowHeight - besideHeight) / 2
        isTitleInCounterLine -> rowHeight + (belowHeight - titleHeight) / 2
        else -> rowHeight
    }
    var x = if (isTitleInCounterLine) title.width + 2 * gap else 0
    var y = when {
        isTitleInCounterLine -> rowHeight + (belowHeight - countersHeight) / 2
        isTitleBeside && !areBeside -> rowHeight
        else -> titleTop + titleHeight
    }
    val places = counters.map { counter ->
        IntOffset(x, y).also { if (inOneLine) x += counter.width + gap else y += counter.height }
    }
    return HeaderArrangement(rowHeight + belowHeight, rowHeight, title?.let { IntOffset(0, titleTop) }, places, inOneLine)
}

/**
 * The title and the counters at the start, the controls at the end. [counterSeparator] follows each counter but the last one when
 * they are in one line.
 *
 * The title is shown only when the header stays within [heightForFullBoard] or is not higher than its controls. Without it the counters
 * take its place, and when they are still too high there, their font shrinks, but never below its size with the ordinary system font.
 */
@Composable
private fun HeaderLayout(
    title: String,
    titleStyle: TextStyle,
    counters: List<AnnotatedString>,
    counterSeparator: AnnotatedString,
    counterStyle: TextStyle,
    heightForFullBoard: Dp,
    modifier: Modifier,
    content: @Composable () -> Unit
) {
    val textMeasurer = rememberTextMeasurer()
    val countersInOneLine = counters.mapIndexed { index, counter -> if (index < counters.lastIndex) counter + counterSeparator else counter }
    SubcomposeLayout(modifier) { constraints ->
        val parts = subcompose("content", content)
        val gap = 6.dp.roundToPx()
        val whole = constraints.copy(minWidth = 0, minHeight = 0)
        val back = parts.find { it.layoutId == HeaderPart.BACK }?.measure(whole)
        val start = if (back == null) 0 else back.width + gap
        val afterBack = whole.offset(horizontal = -start)
        val controls = parts.first { it.layoutId == HeaderPart.CONTROLS }.measure(afterBack)
        val besideWidth = afterBack.offset(horizontal = -controls.width - 12.dp.roundToPx()).maxWidth
        val controlsHeight = maxOf(controls.height, back?.height ?: 0)
        val allowedHeight = maxOf(controlsHeight, if (heightForFullBoard == Dp.Infinity) Int.MAX_VALUE else heightForFullBoard.roundToPx())

        fun sizes(texts: List<AnnotatedString>, scale: Float) = texts.map {
            textMeasurer.measure(it, counterStyle.scaled(scale), maxLines = 1, softWrap = false, density = this).size
        }

        fun titleScale(width: Int) = textMeasurer.fittingScale(title, titleStyle, width, this, maxLines = 1)
        val scaleBeside = titleScale(besideWidth)
        val shownTitleStyle = titleStyle.scaled(scaleBeside ?: titleScale(afterBack.maxWidth) ?: smallestTextScale(fontScale))
        val titleWidth = if (scaleBeside != null) besideWidth else afterBack.maxWidth
        var counterScale = 1f
        var arrangement: HeaderArrangement? = null
        if (title.isNotBlank() && titleWidth > 0) {
            val titleSize = textMeasurer.measure(
                title, shownTitleStyle, TextOverflow.Ellipsis, maxLines = 1, constraints = Constraints(maxWidth = titleWidth), density = this
            ).size
            val lineSizes = sizes(countersInOneLine, 1f)
            arrangement = arrangeInLines(titleSize, lineSizes, sizes(counters, 1f), controlsHeight, besideWidth, afterBack.maxWidth, gap)
                .takeIf { it.height <= allowedHeight }
                ?: arrangeInOneLine(titleSize, lineSizes, controlsHeight, besideWidth, gap)?.takeIf { it.height <= allowedHeight }
        }
        val shown = arrangement ?: run {
            val scales = generateSequence(1f) { it - COUNTER_SCALE_STEP }.takeWhile { it > 1f / fontScale } + (1f / fontScale).coerceAtMost(1f)
            fun arranged(scale: Float) = arrangeInLines(
                null, sizes(countersInOneLine, scale), sizes(counters, scale), controlsHeight, besideWidth, afterBack.maxWidth, gap
            )
            counterScale = scales.firstOrNull { arranged(it).height <= allowedHeight } ?: scales.last()
            arranged(counterScale)
        }

        val titleText = shown.title?.let {
            subcompose("title") {
                Text(text = title, style = shownTitleStyle, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }.single().measure(Constraints(maxWidth = titleWidth))
        }
        val counterTexts = subcompose("counters") {
            val texts = if (shown.areCountersInOneLine) countersInOneLine else counters
            for (counter in texts) Text(text = counter, style = counterStyle.scaled(counterScale), maxLines = 1, softWrap = false)
        }.map { it.measure(afterBack) }

        val width = if (constraints.hasBoundedWidth) constraints.maxWidth else start + (titleText?.width ?: 0) + controls.width
        layout(width, constraints.constrainHeight(shown.height)) {
            back?.placeRelative(0, (shown.rowHeight - back.height) / 2)
            controls.placeRelative(width - controls.width, (shown.rowHeight - controls.height) / 2)
            shown.title?.let { titleText?.placeRelative(start + it.x, it.y) }
            counterTexts.forEachIndexed { index, text -> text.placeRelative(start + shown.counters[index].x, shown.counters[index].y) }
        }
    }
}

@Composable
private fun HistoryButton(icon: ImageVector, description: String, isEnabled: Boolean, onClick: () -> Unit) {
    val colors = LocalSudokuColors.current
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(8.dp))
            .background(if (isEnabled) colors.keypadButtonBackground else colors.keypadButtonBackground.copy(alpha = 0.4f))
            .clickable(enabled = isEnabled) { onClick() }
            .padding(horizontal = 8.dp, vertical = 6.dp),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = description,
            tint = if (isEnabled) colors.keypadButtonContent else colors.keypadButtonContent.copy(alpha = 0.3f),
            modifier = Modifier.size(18.dp)
        )
    }
}
