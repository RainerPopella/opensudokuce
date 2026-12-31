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
import androidx.compose.ui.layout.Placeable
import androidx.compose.ui.layout.SubcomposeLayout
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
import androidx.compose.ui.unit.DpSize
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
private val CONTROL_GAP = 6.dp

/** 48 dp is the touch target that Android recommends. */
private val BUTTON_SIDES = listOf(48.dp, 44.dp, 40.dp, 34.dp)

/** The sizes that the buttons of the header can have, from the biggest area. They are never higher than wide. */
private val BUTTON_SIZES = BUTTON_SIDES
    .flatMap { width -> BUTTON_SIDES.filter { it <= width }.map { height -> DpSize(width, height) } }
    .sortedByDescending { it.width.value * it.height.value }

/**
 * With a header up to [heightForFullBoard] high the board has its full size. The title is left out when it would take more.
 * All buttons have the same size, the biggest one for which there is space; [actions] gets it for its single [HeaderButton].
 */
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
    actions: @Composable ((buttonSize: DpSize) -> Unit)? = null,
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
            .padding(horizontal = 4.dp, vertical = VERTICAL_PADDING),
        back = onNavigateBack?.let { onClick ->
            { size -> HeaderButton(SudokuIcons.Back, stringResource(Res.string.navigate_back), size, onClick) }
        },
        status = {
            if (isSolverUsed) {
                StatusPill(SudokuIcons.Bolt, stringResource(Res.string.solver_used))
            } else if (showTime) {
                val minutes = elapsedSeconds / 60
                val seconds = elapsedSeconds % 60
                val timeText = if (minutes >= 60) {
                    val hours = minutes / 60
                    val remMinutes = minutes % 60
                    "${hours}:${remMinutes.toString().padStart(2, '0')}:${seconds.toString().padStart(2, '0')}"
                } else {
                    "${minutes.toString().padStart(2, '0')}:${seconds.toString().padStart(2, '0')}"
                }
                StatusPill(
                    icon = if (isPaused) SudokuIcons.Pause else SudokuIcons.Timer,
                    text = if (isPaused) stringResource(Res.string.paused_status) else timeText,
                    onClick = onPauseToggleClicked
                )
            }
        },
        buttons = buildList {
            if (!isSolverUsed && !showTime) add { size ->
                HeaderButton(
                    icon = if (isPaused) SudokuIcons.Play else SudokuIcons.Pause,
                    description = stringResource(if (isPaused) Res.string.resume else Res.string.pause),
                    size = size,
                    onClick = onPauseToggleClicked
                )
            }
            if (onUndoClicked != null) add { size -> HeaderButton(SudokuIcons.Undo, stringResource(Res.string.undo), size, onUndoClicked, canUndo) }
            if (onRedoClicked != null) add { size -> HeaderButton(SudokuIcons.Redo, stringResource(Res.string.redo), size, onRedoClicked, canRedo) }
            if (actions != null) {
                add(actions)
            } else if (onSettingsClicked != null) {
                add { size -> HeaderButton(SudokuIcons.Settings, stringResource(Res.string.settings), size, onSettingsClicked) }
            }
        }
    )
}

private const val COUNTER_SCALE_STEP = 0.05f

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
 * the counters at the other end of the same line if there is space. Counters wider than [besideWidth] go below the controls too.
 * What is below the controls has the [wholeWidth] of the header, which begins [start] before the end of the back button.
 * [counters] have their sizes in one line, with the separators, [stackedCounters] their sizes in two lines, without them.
 */
private fun arrangeInLines(
    title: IntSize?, counters: List<IntSize>, stackedCounters: List<IntSize>, controlsHeight: Int, besideWidth: Int, wholeWidth: Int,
    start: Int, gap: Int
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
    var x = when {
        isTitleInCounterLine -> wholeWidth - start - countersWidth
        areBeside -> 0
        else -> -start
    }
    var y = when {
        isTitleInCounterLine -> rowHeight + (belowHeight - countersHeight) / 2
        isTitleBeside && !areBeside -> rowHeight
        else -> titleTop + titleHeight
    }
    val places = counters.map { counter ->
        IntOffset(x, y).also { if (inOneLine) x += counter.width + gap else y += counter.height }
    }
    return HeaderArrangement(
        rowHeight + belowHeight, rowHeight, title?.let { IntOffset(if (isTitleBeside) 0 else -start, titleTop) }, places, inOneLine
    )
}

/**
 * The [back] button, the title and the counters at the start; the controls, which are [status] and the [buttons], at the end.
 * [counterSeparator] follows each counter but the last one when they are in one line.
 *
 * The buttons get the biggest of [BUTTON_SIZES] with which the title is shown or, if no size allows that, the counters.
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
    back: (@Composable (DpSize) -> Unit)?,
    status: @Composable () -> Unit,
    buttons: List<@Composable (DpSize) -> Unit>
) {
    val textMeasurer = rememberTextMeasurer()
    val countersInOneLine = counters.mapIndexed { index, counter -> if (index < counters.lastIndex) counter + counterSeparator else counter }
    SubcomposeLayout(modifier) { constraints ->
        val gap = CONTROL_GAP.roundToPx()
        val whole = constraints.copy(minWidth = 0, minHeight = 0)
        val statusPart = subcompose("status", status).singleOrNull()
        val statusWidth = statusPart?.maxIntrinsicWidth(Constraints.Infinity) ?: 0

        /** Where everything goes with buttons of [size]. */
        class Plan(val size: DpSize) {
            val start = if (back == null) 0 else size.width.roundToPx() + gap
            val afterBack = whole.offset(horizontal = -start)
            val buttonsWidth = buttons.size * size.width.roundToPx() + (buttons.size - 1).coerceAtLeast(0) * gap
            val statusGap = if (statusPart == null || buttons.isEmpty()) 0 else gap
            // A long text must not push the buttons after it off the screen.
            val statusMaxWidth = afterBack.offset(horizontal = -buttonsWidth - statusGap).maxWidth
            val isStatusWhole = statusWidth <= statusMaxWidth
            val controlsHeight = maxOf(size.height.roundToPx(), statusPart?.minIntrinsicHeight(minOf(statusWidth, statusMaxWidth)) ?: 0)
            val besideWidth = afterBack.offset(horizontal = -minOf(statusWidth, statusMaxWidth) - statusGap - buttonsWidth - 12.dp.roundToPx()).maxWidth
        }

        val plans = BUTTON_SIZES.map(::Plan).let { all -> all.filter { it.isStatusWhole }.ifEmpty { listOf(all.last()) } }
        val fullBoardHeight = if (heightForFullBoard == Dp.Infinity) Int.MAX_VALUE else heightForFullBoard.roundToPx()
        val allowedHeight = maxOf(plans.last().controlsHeight, fullBoardHeight)

        fun sizes(texts: List<AnnotatedString>, scale: Float) = texts.map {
            textMeasurer.measure(it, counterStyle.scaled(scale), maxLines = 1, softWrap = false, density = this).size
        }

        fun titleScale(width: Int) = textMeasurer.fittingScale(title, titleStyle, width, this, maxLines = 1)

        class ShownTitle(val style: TextStyle, val maxWidth: Int, val arrangement: HeaderArrangement)

        val ordinaryLineSizes = sizes(countersInOneLine, 1f)
        val ordinaryStackedSizes = sizes(counters, 1f)
        fun arrangeWithTitle(plan: Plan): ShownTitle? {
            val scaleBeside = titleScale(plan.besideWidth)
            val width = if (scaleBeside != null) plan.besideWidth else whole.maxWidth
            if (title.isBlank() || width <= 0) return null
            val style = titleStyle.scaled(scaleBeside ?: titleScale(width) ?: smallestTextScale(fontScale))
            val size = textMeasurer.measure(
                title, style, TextOverflow.Ellipsis, maxLines = 1, constraints = Constraints(maxWidth = width), density = this
            ).size
            val arrangement = arrangeInLines(
                size, ordinaryLineSizes, ordinaryStackedSizes, plan.controlsHeight, plan.besideWidth, whole.maxWidth, plan.start, gap
            )
                .takeIf { it.height <= allowedHeight }
                ?: arrangeInOneLine(size, ordinaryLineSizes, plan.controlsHeight, plan.besideWidth, gap)?.takeIf { it.height <= allowedHeight }
            return arrangement?.let { ShownTitle(style, width, it) }
        }

        var shownTitle: ShownTitle? = null
        var counterScale = 1f
        val titlePlan = plans.firstOrNull { plan -> arrangeWithTitle(plan)?.also { shownTitle = it } != null }
        val plan: Plan
        val shown: HeaderArrangement
        if (titlePlan != null) {
            plan = titlePlan
            shown = shownTitle!!.arrangement
        } else {
            val scales = (generateSequence(1f) { it - COUNTER_SCALE_STEP }.takeWhile { it > 1f / fontScale } + (1f / fontScale).coerceAtMost(1f)).toList()
            val lineSizes = scales.map { sizes(countersInOneLine, it) }
            val stackedSizes = scales.map { sizes(counters, it) }
            fun arranged(plan: Plan, index: Int) = arrangeInLines(
                null, lineSizes[index], stackedSizes[index], plan.controlsHeight, plan.besideWidth, whole.maxWidth, plan.start, gap
            )
            plan = plans.firstOrNull { arranged(it, scales.lastIndex).height <= allowedHeight } ?: plans.last()
            val index = scales.indices.firstOrNull { arranged(plan, it).height <= allowedHeight } ?: scales.lastIndex
            counterScale = scales[index]
            shown = arranged(plan, index)
        }

        val backButton = back?.let { content -> subcompose("back") { content(plan.size) }.single().measure(whole) }
        val statusPill = statusPart?.measure(Constraints(maxWidth = plan.statusMaxWidth, minHeight = plan.controlsHeight))
        val buttonSize = DpSize(plan.size.width, plan.controlsHeight.toDp())
        val buttonRow = subcompose("buttons") {
            Row(horizontalArrangement = Arrangement.spacedBy(CONTROL_GAP)) { for (button in buttons) button(buttonSize) }
        }.single().measure(whole)
        val titleText = shownTitle?.let {
            subcompose("title") {
                Text(text = title, style = it.style, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }.single().measure(Constraints(maxWidth = it.maxWidth))
        }
        val counterTexts = subcompose("counters") {
            val texts = if (shown.areCountersInOneLine) countersInOneLine else counters
            for (counter in texts) Text(text = counter, style = counterStyle.scaled(counterScale), maxLines = 1, softWrap = false)
        }.map { it.measure(whole) }

        val controlsWidth = (statusPill?.width ?: 0) + plan.statusGap + buttonRow.width
        val width = if (constraints.hasBoundedWidth) constraints.maxWidth else plan.start + (titleText?.width ?: 0) + controlsWidth
        layout(width, constraints.constrainHeight(shown.height)) {
            fun Placeable.placeInRow(x: Int) = placeRelative(x, (shown.rowHeight - height) / 2)
            backButton?.placeInRow(0)
            statusPill?.placeInRow(width - controlsWidth)
            buttonRow.placeInRow(width - buttonRow.width)
            shown.title?.let { titleText?.placeRelative(plan.start + it.x, it.y) }
            counterTexts.forEachIndexed { index, text -> text.placeRelative(plan.start + shown.counters[index].x, shown.counters[index].y) }
        }
    }
}

/** The time or another text about the game. It can be tapped only with [onClick]. */
@Composable
private fun StatusPill(icon: ImageVector, text: String, onClick: (() -> Unit)? = null) {
    val colors = LocalSudokuColors.current
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(8.dp))
            .background(colors.keypadButtonBackground)
            .then(if (onClick == null) Modifier else Modifier.clickable { onClick() })
            .padding(horizontal = 10.dp, vertical = 6.dp),
        contentAlignment = Alignment.Center
    ) {
        IconLabel(icon = icon, text = text, fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = colors.keypadButtonContent)
    }
}

/** A button of the header with the [size] that the header gives to all of them. */
@Composable
internal fun HeaderButton(icon: ImageVector, description: String, size: DpSize, onClick: () -> Unit, isEnabled: Boolean = true) {
    val colors = LocalSudokuColors.current
    Box(
        modifier = Modifier
            .size(size)
            .clip(RoundedCornerShape(8.dp))
            .background(if (isEnabled) colors.keypadButtonBackground else colors.keypadButtonBackground.copy(alpha = 0.4f))
            .clickable(enabled = isEnabled) { onClick() },
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = description,
            tint = if (isEnabled) colors.keypadButtonContent else colors.keypadButtonContent.copy(alpha = 0.3f),
            modifier = Modifier.size((minOf(size.width, size.height) / 2).coerceIn(18.dp, 24.dp))
        )
    }
}
