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

package io.github.opensudokuce.ui.board

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.changedToUp
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import io.github.opensudokuce.game.Cell
import io.github.opensudokuce.game.HintHighlight
import io.github.opensudokuce.game.SudokuBoard
import io.github.opensudokuce.gui.settings.DoubleMarksMode
import io.github.opensudokuce.gui.settings.SameValueHighlightMode
import io.github.opensudokuce.gui.settings.TouchHighlight
import io.github.opensudokuce.gui.settings.WrongValueHighlightMode
import io.github.opensudokuce.ui.theme.LocalSudokuColors
import io.github.opensudokuce.ui.theme.SudokuColorScheme

import io.github.opensudokuce.settings.GameSettingsRepository
import io.github.opensudokuce.settings.LocalGameSettingsRepository

fun getCellTintColor(
    colorIndex: Int,
    isDark: Boolean,
    settingsRepository: GameSettingsRepository? = null
): Color? {
    if (colorIndex !in 1..9) return null
    val defaultColor = if (isDark) {
        when (colorIndex) {
            1 -> Color(0xFF4A1C1C)
            2 -> Color(0xFF4A2F1C)
            3 -> Color(0xFF423D15)
            4 -> Color(0xFF1D3D20)
            5 -> Color(0xFF193B3E)
            6 -> Color(0xFF1A314A)
            7 -> Color(0xFF1F2648)
            8 -> Color(0xFF381B46)
            9 -> Color(0xFF451932)
            else -> null
        }
    } else {
        when (colorIndex) {
            1 -> Color(0xFFFFCDD2)
            2 -> Color(0xFFFFE0B2)
            3 -> Color(0xFFFFF9C4)
            4 -> Color(0xFFC8E6C9)
            5 -> Color(0xFFB2EBF2)
            6 -> Color(0xFFBBDEFB)
            7 -> Color(0xFFC5CAE9)
            8 -> Color(0xFFE1BEE7)
            9 -> Color(0xFFF8BBD0)
            else -> null
        }
    } ?: return null

    return if (settingsRepository != null) {
        settingsRepository.getCustomCellColor(colorIndex, isDark, defaultColor)
    } else {
        defaultColor
    }
}

fun formatSudokuDigit(digit: Int, font: String): String {
    return if (font.length == 9 && digit in 1..9) {
        font[digit - 1].toString()
    } else {
        "$digit"
    }
}

@Composable
fun SudokuBoardCanvas(
    board: SudokuBoard,
    boardVersion: Int = 0,
    selectedRow: Int = -1,
    selectedCol: Int = -1,
    touchedRow: Int = -1,
    touchedCol: Int = -1,
    highlightedValue: Int = 0,
    highlightWrongValues: WrongValueHighlightMode = WrongValueHighlightMode.INDIRECT,
    touchHighlight: TouchHighlight = TouchHighlight.ROW_COLUMN,
    isTouchHighlightKept: Boolean = false,
    sameValueHighlightMode: SameValueHighlightMode = SameValueHighlightMode.NUMBERS_AND_MARK_VALUES,
    doubleMarksMode: DoubleMarksMode = DoubleMarksMode.SINGLE,
    selectedFont: String = "123456789",
    highlightInvalidPencilMarks: Boolean = false,
    isEvenBoxColoringEnabled: Boolean = true,
    isBackgroundColorEnabled: Boolean = true,
    /** Cell colors to use instead of those of the current theme, by number. */
    cellColors: Map<Int, Color>? = null,
    blinkingDigit: Int = 0,
    isStrategyHighlightActive: Boolean = false,
    activeHintCandidates: Map<Pair<Int, Int>, Set<Int>> = emptyMap(),
    activeHintChainLinks: List<Pair<Int, Int>> = emptyList(),
    activeHintErrorCells: List<Pair<Int, Int>> = emptyList(),
    modifier: Modifier = Modifier,
    onCellClicked: (row: Int, col: Int) -> Unit = { _, _ -> },
    /** When set, receives taps instead of [onCellClicked], with the position inside the cell (fractions 0..1). */
    onCellTapped: ((row: Int, col: Int, xInCell: Float, yInCell: Float) -> Unit)? = null
) {
    val settingsRepo = LocalGameSettingsRepository.current
    @Suppress("UNUSED_EXPRESSION")
    boardVersion // Read to trigger recomposition when board changes

    val colors = LocalSudokuColors.current
    val textMeasurer = rememberTextMeasurer()
    val symbolCenter = rememberSymbolCenter(textMeasurer, selectedFont)
    val density = LocalDensity.current

    val thinLineWidth = with(density) { 1.dp.toPx() }
    val sectorLineWidth = with(density) { 2.5.dp.toPx() }
    val selectionBorderWidth = with(density) { 3.dp.toPx() }

    val effectiveHighlightedValue = if (isStrategyHighlightActive) 0 else highlightedValue
    val effectiveHighlightWrongValues = if (isStrategyHighlightActive) WrongValueHighlightMode.OFF else highlightWrongValues
    val effectiveIsBackgroundColorEnabled = if (isStrategyHighlightActive) false else isBackgroundColorEnabled
    val effectiveHighlightInvalidPencilMarks = if (isStrategyHighlightActive) false else highlightInvalidPencilMarks
    val effectiveBlinkingDigit = if (isStrategyHighlightActive) 0 else blinkingDigit

    var activeTouchedRow by remember { mutableStateOf(-1) }
    var activeTouchedCol by remember { mutableStateOf(-1) }
    // The cell touched last, or the selected one if the selection has moved since then, e.g. with the keyboard or undo.
    val lastTouchedCell = remember(board, selectedRow, selectedCol) { mutableStateOf(selectedRow to selectedCol) }
    val currentLastTouchedCell by rememberUpdatedState(lastTouchedCell)
    val (effectiveTouchedRow, effectiveTouchedCol) = when {
        isStrategyHighlightActive -> -1 to -1
        touchedRow >= 0 && touchedCol >= 0 -> touchedRow to touchedCol
        activeTouchedRow >= 0 -> activeTouchedRow to activeTouchedCol
        isTouchHighlightKept -> lastTouchedCell.value
        else -> -1 to -1
    }

    BoxWithConstraints(
        modifier = modifier,
        contentAlignment = Alignment.Center
    ) {
        val boardSize = if (maxHeight == Dp.Infinity || maxHeight.value <= 0f) {
            maxWidth
        } else if (maxWidth == Dp.Infinity || maxWidth.value <= 0f) {
            maxHeight
        } else {
            minOf(maxWidth, maxHeight)
        }

        Canvas(
            modifier = Modifier
                .size(boardSize)
                .pointerInput(board) {
                    awaitEachGesture {
                        val down = awaitFirstDown()
                        val cellWidth = size.width / 9f
                        val cellHeight = size.height / 9f
                        // No cell is touched while the finger is outside the board, unless a tap only slipped over its edge.
                        fun updateTouchedCell(position: Offset) {
                            val isInside = position.x >= 0f && position.x < size.width && position.y >= 0f && position.y < size.height
                            val isTouching = isInside || (position - down.position).getDistance() <= viewConfiguration.touchSlop
                            activeTouchedRow = if (isTouching) (position.y / cellHeight).toInt().coerceIn(0, 8) else -1
                            activeTouchedCol = if (isTouching) (position.x / cellWidth).toInt().coerceIn(0, 8) else -1
                        }
                        updateTouchedCell(down.position)
                        var lastPosition = down.position

                        var isClick = true
                        while (true) {
                            val event = awaitPointerEvent()
                            val change = event.changes.firstOrNull() ?: break
                            lastPosition = change.position
                            if (change.changedToUp()) {
                                updateTouchedCell(change.position)
                                break
                            }
                            if (change.isConsumed) {
                                isClick = false
                                break
                            }
                            updateTouchedCell(change.position)
                        }
                        val finalRow = activeTouchedRow
                        val finalCol = activeTouchedCol
                        activeTouchedRow = -1
                        activeTouchedCol = -1
                        if (isClick && finalRow in 0..8 && finalCol in 0..8) {
                            currentLastTouchedCell.value = finalRow to finalCol
                            val tapped = onCellTapped
                            if (tapped != null) {
                                val xInCell = (lastPosition.x / cellWidth - finalCol).coerceIn(0f, 1f)
                                val yInCell = (lastPosition.y / cellHeight - finalRow).coerceIn(0f, 1f)
                                tapped(finalRow, finalCol, xInCell, yInCell)
                            } else {
                                onCellClicked(finalRow, finalCol)
                            }
                        }
                    }
                }
        ) {
            @Suppress("UNUSED_EXPRESSION")
            boardVersion // Read inside Canvas DrawScope to invalidate cached draw

            val cellWidth = size.width / 9f
            val cellHeight = size.height / 9f
            // Text sizes in pixels: they depend only on the cell, never on the font size chosen in the system.
            val mainTextSize = cellHeight * 0.72f
            val markTextSize = cellHeight * 0.22f
            val primaryMarkMaxTextSize = markTextSize * 1.6f
            val primaryMarkWidth = if (doubleMarksMode == DoubleMarksMode.SINGLE) 0f else (1..9).maxOf { digit ->
                textMeasurer.measure(
                    text = formatSudokuDigit(digit, selectedFont),
                    style = TextStyle(fontSize = primaryMarkMaxTextSize.toSp(), fontWeight = FontWeight.Bold)
                ).size.width
            }.toFloat()

        // 1. Draw cell backgrounds
        for (row in 0..8) {
            for (col in 0..8) {
                val cell = board.getCell(row, col)
                val cellLeft = col * cellWidth
                val cellTop = row * cellHeight
                val boxNumber = (row / 3) + (col / 3) + 1

                val isHintError = activeHintErrorCells.contains(row to col)
                val isInvalid = shouldHighlightAsInvalid(cell, board, effectiveHighlightWrongValues)
                val isTouched = touchHighlight.includes(row, col, effectiveTouchedRow, effectiveTouchedCol)
                val isSameValue = shouldHighlightSameValue(cell, effectiveHighlightedValue, sameValueHighlightMode)
                val isSameMark = shouldHighlightSameMark(cell, effectiveHighlightedValue, sameValueHighlightMode, doubleMarksMode)

                val cellTint = if (effectiveIsBackgroundColorEnabled) {
                    cellColors?.get(cell.color) ?: getCellTintColor(cell.color, colors.isDark, settingsRepo)
                } else null
                val cellColors = resolveCellColors(
                    colors = colors,
                    isError = isHintError || isInvalid,
                    hintHighlight = cell.hintHighlight,
                    isTouched = isTouched,
                    isSameValue = isSameValue,
                    isSameMark = isSameMark,
                    cellTint = cellTint,
                    isEvenBox = isEvenBoxColoringEnabled && colors.isEvenBoxShaded && (boxNumber % 2 == 0),
                    isGiven = !cell.isEditable
                )

                drawRect(
                    color = cellColors.background,
                    topLeft = Offset(cellLeft, cellTop),
                    size = Size(cellWidth, cellHeight)
                )

                // Draw the selection frame before cell content so pencil marks remain legible over it.
                val isStartingCellOfChain = activeHintChainLinks.isNotEmpty() &&
                        row == activeHintChainLinks.first().first && col == activeHintChainLinks.first().second
                val shouldDrawSelectionBorder = if (isStrategyHighlightActive) {
                    isStartingCellOfChain
                } else {
                    row == selectedRow && col == selectedCol
                }

                if (shouldDrawSelectionBorder) {
                    drawRect(
                        color = colors.cellSelectedBorder,
                        topLeft = Offset(
                            cellLeft + selectionBorderWidth / 2f,
                            cellTop + selectionBorderWidth / 2f
                        ),
                        size = Size(
                            cellWidth - selectionBorderWidth,
                            cellHeight - selectionBorderWidth
                        ),
                        style = Stroke(width = selectionBorderWidth)
                    )
                }

                // Draw cell value
                if (cell.value != 0 && (effectiveBlinkingDigit == 0 || cell.value != effectiveBlinkingDigit)) {
                    val fontWeight = if (!cell.isEditable) FontWeight.SemiBold else FontWeight.Normal

                    val textLayout = textMeasurer.measure(
                        text = formatSudokuDigit(cell.value, selectedFont),
                        style = TextStyle(
                            fontSize = mainTextSize.toSp(),
                            color = cellColors.valueText,
                            fontWeight = fontWeight
                        )
                    )

                    drawText(
                        textLayoutResult = textLayout,
                        topLeft = symbolCenter.topLeft(textLayout, Offset(cellLeft + cellWidth / 2f, cellTop + cellHeight / 2f), this)
                    )
                } else {
                    // Draw cell pencil marks
                    drawCellMarks(
                        board = board,
                        cell = cell,
                        cellLeft = cellLeft,
                        cellTop = cellTop,
                        cellWidth = cellWidth,
                        cellHeight = cellHeight,
                        highlightedValue = effectiveHighlightedValue,
                        sameValueHighlightMode = sameValueHighlightMode,
                        doubleMarksMode = doubleMarksMode,
                        selectedFont = selectedFont,
                        highlightInvalidPencilMarks = effectiveHighlightInvalidPencilMarks,
                        candidateMarks = activeHintCandidates[row to col],
                        isStrategyHighlightActive = isStrategyHighlightActive,
                        markTextSize = markTextSize,
                        primaryMarkMaxTextSize = primaryMarkMaxTextSize,
                        primaryMarkWidth = primaryMarkWidth,
                        colors = colors,
                        markTextColor = cellColors.markText,
                        secondaryMarkTextColor = cellColors.secondaryMarkText,
                        textMeasurer = textMeasurer,
                        symbolCenter = symbolCenter
                    )
                }
            }
        }

        // 2. Draw 9x9 thin grid lines
        for (i in 0..9) {
            val pos = i * cellWidth
            drawLine(
                color = colors.gridLine,
                start = Offset(pos, 0f),
                end = Offset(pos, size.height),
                strokeWidth = thinLineWidth
            )
            drawLine(
                color = colors.gridLine,
                start = Offset(0f, pos),
                end = Offset(size.width, pos),
                strokeWidth = thinLineWidth
            )
        }

        // 3. Draw 3x3 thick sector lines
        for (i in 0..3) {
            val pos = i * (cellWidth * 3)
            drawLine(
                color = colors.sectorLine,
                start = Offset(pos, 0f),
                end = Offset(pos, size.height),
                strokeWidth = sectorLineWidth
            )
            drawLine(
                color = colors.sectorLine,
                start = Offset(0f, pos),
                end = Offset(size.width, pos),
                strokeWidth = sectorLineWidth
            )
        }

        // 4. Draw strategy chain arrows
        if (activeHintChainLinks.size >= 2) {
            val arrowColor = Color(0xFFFF9800).copy(alpha = 0.60f)
            val arrowStrokeWidth = with(density) { 2.5.dp.toPx() }
            val headSize = with(density) { 9.dp.toPx() }
            val headAngle = 30.0 * kotlin.math.PI / 180.0
            val startOffset = minOf(cellWidth, cellHeight) * 0.28f
            val endOffset = minOf(cellWidth, cellHeight) * 0.32f
            val laneOffsetDistance = maxOf(minOf(cellWidth, cellHeight) * 0.13f, headSize * 0.55f)

            val segments = calculateChainArrowSegments(activeHintChainLinks)
            val segmentLanes = calculateChainArrowLanes(segments)

            for (seg in segments) {
                val startX = (seg.c1 + 0.5f) * cellWidth
                val startY = (seg.r1 + 0.5f) * cellHeight
                val endX = (seg.c2 + 0.5f) * cellWidth
                val endY = (seg.r2 + 0.5f) * cellHeight

                val dx = endX - startX
                val dy = endY - startY
                val distance = kotlin.math.hypot(dx.toDouble(), dy.toDouble()).toFloat()
                if (distance < 1f) continue

                val angle = kotlin.math.atan2(dy.toDouble(), dx.toDouble())

                val lane = segmentLanes[seg.index] ?: 0
                val shiftX: Float
                val shiftY: Float
                if (lane != 0) {
                    val (nx, ny) = getCanonicalLaneNormal(seg.dr, seg.dc, cellWidth, cellHeight)
                    shiftX = lane * laneOffsetDistance * nx
                    shiftY = lane * laneOffsetDistance * ny
                } else {
                    shiftX = 0f
                    shiftY = 0f
                }

                val sX = startX + shiftX
                val sY = startY + shiftY
                val eX = endX + shiftX
                val eY = endY + shiftY

                val arrowStartX: Float
                val arrowStartY: Float
                val arrowEndX: Float
                val arrowEndY: Float

                if (distance > startOffset + endOffset) {
                    arrowStartX = sX + (dx / distance) * startOffset
                    arrowStartY = sY + (dy / distance) * startOffset
                    arrowEndX = eX - (dx / distance) * endOffset
                    arrowEndY = eY - (dy / distance) * endOffset
                } else {
                    arrowStartX = sX
                    arrowStartY = sY
                    arrowEndX = eX
                    arrowEndY = eY
                }

                // Draw shaft
                drawLine(
                    color = arrowColor,
                    start = Offset(arrowStartX, arrowStartY),
                    end = Offset(arrowEndX, arrowEndY),
                    strokeWidth = arrowStrokeWidth,
                    cap = StrokeCap.Round
                )

                // Draw arrowhead
                val p1X = arrowEndX - headSize * kotlin.math.cos(angle - headAngle).toFloat()
                val p1Y = arrowEndY - headSize * kotlin.math.sin(angle - headAngle).toFloat()
                val p2X = arrowEndX - headSize * kotlin.math.cos(angle + headAngle).toFloat()
                val p2Y = arrowEndY - headSize * kotlin.math.sin(angle + headAngle).toFloat()

                val arrowHeadPath = Path().apply {
                    moveTo(arrowEndX, arrowEndY)
                    lineTo(p1X, p1Y)
                    lineTo(p2X, p2Y)
                    close()
                }
                drawPath(path = arrowHeadPath, color = arrowColor)
            }
        }
    }
}
}



fun shouldHighlightAsInvalid(
    cell: Cell,
    board: SudokuBoard,
    highlightWrongValues: WrongValueHighlightMode
): Boolean {
    // In the puzzle editor every value is a clue being entered, so clues are checked too.
    if (cell.value == 0 || (!cell.isEditable && !board.isEditMode) || cell in board.unsettledCells) return false
    return when (highlightWrongValues) {
        WrongValueHighlightMode.OFF -> false
        WrongValueHighlightMode.DIRECT -> board.hasVisibleConflict(cell, cell.value)
        WrongValueHighlightMode.INDIRECT -> {
            board.solutionCount
            !cell.isCorrect
        }
    }
}

private fun shouldHighlightSameValue(
    cell: Cell,
    highlightedValue: Int,
    sameValueHighlightMode: SameValueHighlightMode
): Boolean {
    if (highlightedValue == 0 || cell.value == 0) return false
    return when (sameValueHighlightMode) {
        SameValueHighlightMode.NUMBERS,
        SameValueHighlightMode.NUMBERS_AND_MARK_VALUES,
        SameValueHighlightMode.NUMBERS_AND_MARK_CELLS -> cell.value == highlightedValue
        else -> false
    }
}

private fun shouldHighlightSameMark(
    cell: Cell,
    highlightedValue: Int,
    sameValueHighlightMode: SameValueHighlightMode,
    doubleMarksMode: DoubleMarksMode
): Boolean {
    if (highlightedValue == 0 || cell.value != 0) return false
    if (sameValueHighlightMode != SameValueHighlightMode.NUMBERS_AND_MARK_CELLS) return false
    return cell.primaryMarks.hasNumber(highlightedValue) ||
            (doubleMarksMode != DoubleMarksMode.SINGLE && cell.secondaryMarks.hasNumber(highlightedValue))
}

internal fun getSecondaryMarkPosition(values: List<Int>, index: Int, doubleMarksMode: DoubleMarksMode): Int {
    if (doubleMarksMode == DoubleMarksMode.WITH_POSITIONAL) {
        return values[index] - 1
    }

    var atCornerIndex = index
    var remainingSize = values.size

    // top-left corner
    val corner1Count = (remainingSize + 3) / 4
    if (atCornerIndex < corner1Count) {
        return atCornerIndex
    }
    atCornerIndex -= corner1Count
    remainingSize -= corner1Count

    // top-right corner
    val corner2Count = (remainingSize + 2) / 3
    if (atCornerIndex < corner2Count) {
        return 5 - corner2Count + atCornerIndex
    }
    atCornerIndex -= corner2Count
    remainingSize -= corner2Count

    // bottom-left corner
    val corner3Count = (remainingSize + 1) / 2
    if (atCornerIndex < corner3Count) {
        return 5 + atCornerIndex
    }
    atCornerIndex -= corner3Count
    remainingSize -= corner3Count

    // bottom-right corner
    val corner4Count = remainingSize
    return 9 - corner4Count + atCornerIndex
}

/** Widest part of the cell that a row of primary marks may take. */
private const val PRIMARY_MARKS_MAX_ROW_WIDTH = 0.96f

/** Distance between neighbouring marks, as a part of the digit width. Digits have empty space on both sides, so they do not touch. */
private const val PRIMARY_MARK_PITCH = 0.92f

/** Font scale at which [numberOfMarks] primary marks fit side by side. [markWidth] is the width of the widest mark at full size. */
internal fun getPrimaryMarkScale(numberOfMarks: Int, markWidth: Float, cellWidth: Float): Float =
    minOf(1f, cellWidth * PRIMARY_MARKS_MAX_ROW_WIDTH / (numberOfMarks * markWidth * PRIMARY_MARK_PITCH))

internal fun getPrimaryMarkLayout(
    numberOfMarks: Int,
    index: Int,
    markWidth: Float,
    cellLeft: Float,
    cellTop: Float,
    cellWidth: Float,
    cellHeight: Float
): Pair<Offset, Float> {
    val circleRadius = minOf(cellWidth / 7f, cellHeight / 7f) * 1.3f
    val closestSpacing = markWidth * PRIMARY_MARK_PITCH * getPrimaryMarkScale(numberOfMarks, markWidth, cellWidth)
    // A few marks are spread wider than needed.
    val spacing = if (numberOfMarks < 4) maxOf(closestSpacing, cellWidth / (numberOfMarks + 2)) else closestSpacing
    val posX = cellLeft + cellWidth * 0.5f + (index - (numberOfMarks - 1) / 2f) * spacing
    return Offset(posX, cellTop + cellHeight * 0.5f) to circleRadius
}

internal fun getCellMarkXY(
    row0Cols: Int,
    row1Cols: Int,
    position: Int,
    cellLeft: Float,
    cellTop: Float,
    cellWidth: Float,
    cellHeight: Float,
    edgeRowInset: Float = 0f,
    topEdgeRowInset: Float = edgeRowInset,
    horizontalEdgeInset: Float = 0f
): Offset {
    var markCol = position
    var markRow = 0
    var numberOfCols = row0Cols
    if (markCol >= numberOfCols) {
        markCol -= row0Cols
        markRow = 1
        numberOfCols = row1Cols
    }
    if (markCol >= numberOfCols) {
        markCol -= row1Cols
        markRow = 2
        numberOfCols = 9 - row0Cols - row1Cols
    }

    val safeNumberOfCols = maxOf(1, numberOfCols)
    val markSpaceWidth = cellWidth / safeNumberOfCols.toFloat()
    val markSpaceHeight = cellHeight / 3f
    val posX = cellLeft + (markCol + 0.5f) * markSpaceWidth + when {
        markCol == 0 -> horizontalEdgeInset
        markCol == safeNumberOfCols - 1 -> -horizontalEdgeInset
        else -> 0f
    }
    val posY = cellTop + (markRow + 0.5f) * markSpaceHeight + when (markRow) {
        0 -> topEdgeRowInset
        2 -> -edgeRowInset
        else -> 0f
    }
    return Offset(posX, posY)
}

internal data class CellColors(
    val background: Color,
    val valueText: Color,
    val markText: Color,
    val secondaryMarkText: Color
)

/**
 * Chooses the colors of one board cell. Errors and hints come first, then the touched row and column,
 * then same-value highlighting, then the user's cell color. A partly transparent touched color is blended with the
 * color the cell would have otherwise.
 *
 * Secondary pencil marks have their own color only on an ordinary background. On any other one, and in even boxes with
 * their own marks color, they look like the primary ones, because a softer shade would be hard to read there.
 */
internal fun resolveCellColors(
    colors: SudokuColorScheme,
    isError: Boolean = false,
    hintHighlight: HintHighlight = HintHighlight.NONE,
    isTouched: Boolean = false,
    isSameValue: Boolean = false,
    isSameMark: Boolean = false,
    cellTint: Color? = null,
    isEvenBox: Boolean = false,
    isGiven: Boolean = false
): CellColors {
    val ordinaryBackground = when {
        isEvenBox && isGiven -> colors.cellEvenBoxGivenBackground
        isEvenBox -> colors.cellEvenBoxBackground
        isGiven -> colors.cellGivenBackground
        else -> colors.cellBackground
    }
    val ordinaryValueText = when {
        isEvenBox && isGiven -> colors.textEvenBoxGivenValue
        isEvenBox -> colors.textEvenBoxValue
        isGiven -> colors.textGivenValue
        else -> colors.textValue
    }
    val untouchedBackground = when {
        isSameValue -> colors.cellHighlightedBackground
        isSameMark -> colors.pencilMarksBackground
        cellTint != null -> cellTint
        else -> ordinaryBackground
    }
    val markText = when {
        isTouched -> colors.textMarkTouched
        isEvenBox -> colors.textEvenBoxMark
        else -> colors.textMark
    }
    val isOrdinaryBackground = !isError && hintHighlight == HintHighlight.NONE && !isTouched && !isSameValue && !isSameMark && cellTint == null
    return CellColors(
        background = when {
            isError -> colors.cellInvalidBackground
            hintHighlight == HintHighlight.TARGET -> colors.cellSelectedBorder.copy(alpha = 0.35f)
            hintHighlight == HintHighlight.CAUSE -> colors.cellTouchedBackground.compositeOver(ordinaryBackground)
            hintHighlight == HintHighlight.REGION -> colors.cellHighlightedBackground
            isTouched -> colors.cellTouchedBackground.compositeOver(untouchedBackground)
            else -> untouchedBackground
        },
        valueText = when {
            isError -> colors.textInvalid
            isTouched -> colors.textTouched
            isSameValue -> colors.textHighlighted
            else -> ordinaryValueText
        },
        markText = markText,
        secondaryMarkText = if (isOrdinaryBackground && markText == colors.textMark) colors.textSecondaryMark else markText
    )
}

private fun androidx.compose.ui.graphics.drawscope.DrawScope.drawCellMarks(
    board: SudokuBoard,
    cell: Cell,
    cellLeft: Float,
    cellTop: Float,
    cellWidth: Float,
    cellHeight: Float,
    highlightedValue: Int,
    sameValueHighlightMode: SameValueHighlightMode,
    doubleMarksMode: DoubleMarksMode,
    selectedFont: String,
    highlightInvalidPencilMarks: Boolean,
    candidateMarks: Set<Int>?,
    isStrategyHighlightActive: Boolean,
    markTextSize: Float,
    primaryMarkMaxTextSize: Float,
    primaryMarkWidth: Float,
    colors: SudokuColorScheme,
    markTextColor: Color,
    secondaryMarkTextColor: Color,
    textMeasurer: androidx.compose.ui.text.TextMeasurer,
    symbolCenter: SymbolCenter
) {
    val candidateHighlightColor = Color(0xFFFF9800)
    val candidateMarkTextColor = Color.Black

    if (doubleMarksMode == DoubleMarksMode.SINGLE) {
        // Single marks mode: positional 3x3 across all 3 rows
        val primaryValues = cell.primaryMarks.marksValues
        if (primaryValues.isEmpty()) return

        for (value in primaryValues) {
            val position = value - 1
            val offset = getCellMarkXY(
                3,
                3,
                position,
                cellLeft,
                cellTop,
                cellWidth,
                cellHeight,
                edgeRowInset = cellHeight * 0.04f,
                topEdgeRowInset = cellHeight * 0.035f
            )

            val isCandidate = candidateMarks?.contains(value) == true
            val isHighlighted = !isStrategyHighlightActive && value == highlightedValue &&
                    (sameValueHighlightMode == SameValueHighlightMode.NUMBERS_AND_MARK_VALUES ||
                            sameValueHighlightMode == SameValueHighlightMode.NUMBERS_AND_MARK_CELLS)
            val isInvalid = !isStrategyHighlightActive && highlightInvalidPencilMarks && board.hasVisibleConflict(cell, value)

            val circleRadius = minOf(cellWidth / 7f, cellHeight / 7f) * 1.3f
            if (isCandidate) {
                drawCircle(
                    color = candidateHighlightColor,
                    radius = circleRadius,
                    center = offset
                )
            } else if (isHighlighted) {
                drawCircle(
                    color = colors.pencilMarksBackground,
                    radius = circleRadius,
                    center = offset
                )
            }
            if (isInvalid) {
                drawCircle(
                    color = colors.textInvalid.copy(alpha = 0.2f),
                    radius = circleRadius,
                    center = offset
                )
            }

            val textColor = when {
                isCandidate -> candidateMarkTextColor
                isInvalid -> colors.textInvalid
                isHighlighted -> colors.textMarkHighlighted
                else -> markTextColor
            }

            val layout = textMeasurer.measure(
                text = formatSudokuDigit(value, selectedFont),
                style = TextStyle(
                    fontSize = (markTextSize * 1.6f).toSp(),
                    color = textColor,
                    fontWeight = if (isCandidate || isHighlighted) FontWeight.Bold else FontWeight.Normal
                )
            )

            drawText(
                textLayoutResult = layout,
                topLeft = symbolCenter.topLeft(layout, offset, this)
            )
        }
    } else {
        // Double marks (Secondary Pencil Marks enabled):
        // 1) Primary marks: drawn in middle row (row 1), centered
        val primaryValues = cell.primaryMarks.marksValues
        if (primaryValues.isNotEmpty()) {
            val numberOfCols = primaryValues.size
            val primaryTextSize = primaryMarkMaxTextSize * getPrimaryMarkScale(numberOfCols, primaryMarkWidth, cellWidth)

            val markLayouts = primaryValues.indices.map { index ->
                getPrimaryMarkLayout(
                    numberOfMarks = numberOfCols,
                    index = index,
                    markWidth = primaryMarkWidth,
                    cellLeft = cellLeft,
                    cellTop = cellTop,
                    cellWidth = cellWidth,
                    cellHeight = cellHeight
                )
            }

            // Draw background circles first so they stay behind all pencil marks
            primaryValues.forEachIndexed { index, value ->
                val (offset, circleRadius) = markLayouts[index]

                val isCandidate = candidateMarks?.contains(value) == true
                val isHighlighted = !isStrategyHighlightActive && value == highlightedValue &&
                        (sameValueHighlightMode == SameValueHighlightMode.NUMBERS_AND_MARK_VALUES ||
                                sameValueHighlightMode == SameValueHighlightMode.NUMBERS_AND_MARK_CELLS)
                val isInvalid = !isStrategyHighlightActive && highlightInvalidPencilMarks && board.hasVisibleConflict(cell, value)

                if (isCandidate) {
                    drawCircle(
                        color = candidateHighlightColor,
                        radius = circleRadius,
                        center = offset
                    )
                } else if (isHighlighted) {
                    drawCircle(
                        color = colors.pencilMarksBackground,
                        radius = circleRadius,
                        center = offset
                    )
                }
                if (isInvalid) {
                    drawCircle(
                        color = colors.textInvalid.copy(alpha = 0.2f),
                        radius = circleRadius,
                        center = offset
                    )
                }
            }

            // Draw digits on top of the background circles
            primaryValues.forEachIndexed { index, value ->
                val (offset, _) = markLayouts[index]

                val isCandidate = candidateMarks?.contains(value) == true
                val isHighlighted = !isStrategyHighlightActive && value == highlightedValue &&
                        (sameValueHighlightMode == SameValueHighlightMode.NUMBERS_AND_MARK_VALUES ||
                                sameValueHighlightMode == SameValueHighlightMode.NUMBERS_AND_MARK_CELLS)
                val isInvalid = !isStrategyHighlightActive && highlightInvalidPencilMarks && board.hasVisibleConflict(cell, value)

                val textColor = when {
                    isCandidate -> candidateMarkTextColor
                    isInvalid -> colors.textInvalid
                    isHighlighted -> colors.textMarkHighlighted
                    else -> markTextColor
                }

                val layout = textMeasurer.measure(
                    text = formatSudokuDigit(value, selectedFont),
                    style = TextStyle(
                        fontSize = primaryTextSize.toSp(),
                        color = textColor,
                        fontWeight = FontWeight.Bold
                    )
                )

                drawText(
                    textLayoutResult = layout,
                    topLeft = symbolCenter.topLeft(layout, offset, this)
                )
            }
        }

        // 2) Secondary marks: drawn in 1st row (5 cols) and 3rd row (4 cols)
        val secondaryValues = cell.secondaryMarks.marksValues
        if (secondaryValues.isNotEmpty()) {
            val secondaryTextSize = markTextSize * 1.45f
            val circleRadius = minOf(cellWidth / 10f, cellHeight / 7f) * 1.5f

            secondaryValues.forEachIndexed { index, value ->
                val position = getSecondaryMarkPosition(secondaryValues, index, doubleMarksMode)
                val offset = getCellMarkXY(
                    5,
                    0,
                    position,
                    cellLeft,
                    cellTop,
                    cellWidth,
                    cellHeight,
                    edgeRowInset = cellHeight * 0.04f,
                    horizontalEdgeInset = cellWidth * 0.04f
                )

                val isHighlighted = !isStrategyHighlightActive && value == highlightedValue &&
                        (sameValueHighlightMode == SameValueHighlightMode.NUMBERS_AND_MARK_VALUES ||
                                sameValueHighlightMode == SameValueHighlightMode.NUMBERS_AND_MARK_CELLS)
                val isInvalid = !isStrategyHighlightActive && highlightInvalidPencilMarks && board.hasVisibleConflict(cell, value)

                if (isHighlighted) {
                    drawCircle(
                        color = colors.pencilMarksBackground,
                        radius = circleRadius,
                        center = offset
                    )
                }
                if (isInvalid) {
                    drawCircle(
                        color = colors.textInvalid.copy(alpha = 0.2f),
                        radius = circleRadius,
                        center = offset
                    )
                }

                val textColor = when {
                    isInvalid -> colors.textInvalid
                    isHighlighted -> colors.textMarkHighlighted
                    else -> secondaryMarkTextColor
                }

                val layout = textMeasurer.measure(
                    text = formatSudokuDigit(value, selectedFont),
                    style = TextStyle(
                        fontSize = secondaryTextSize.toSp(),
                        color = textColor,
                        fontWeight = FontWeight.Normal
                    )
                )

                drawText(
                    textLayoutResult = layout,
                    topLeft = symbolCenter.topLeft(layout, offset, this)
                )
            }
        }
    }
}

internal data class ChainArrowSegment(
    val index: Int,
    val r1: Int,
    val c1: Int,
    val r2: Int,
    val c2: Int,
    val dr: Int,
    val dc: Int,
    val k: Int,
    val a: Int,
    val b: Int,
    val dir: Int
)

internal fun gcdChain(a: Int, b: Int): Int {
    var x = if (a < 0) -a else a
    var y = if (b < 0) -b else b
    while (y != 0) {
        val t = x % y
        x = y
        y = t
    }
    return if (x == 0) 1 else x
}

internal fun calculateChainArrowSegments(chainLinks: List<Pair<Int, Int>>): List<ChainArrowSegment> {
    val segments = mutableListOf<ChainArrowSegment>()
    for (i in 0 until chainLinks.size - 1) {
        val (r1, c1) = chainLinks[i]
        val (r2, c2) = chainLinks[i + 1]
        val deltaR = r2 - r1
        val deltaC = c2 - c1
        if (deltaR == 0 && deltaC == 0) continue

        val g = gcdChain(deltaR, deltaC)
        var dr = deltaR / g
        var dc = deltaC / g
        if (dc < 0 || (dc == 0 && dr < 0)) {
            dr = -dr
            dc = -dc
        }
        val k = dr * c1 - dc * r1
        val t1 = if (dc != 0) c1 else r1
        val t2 = if (dc != 0) c2 else r2
        val a = minOf(t1, t2)
        val b = maxOf(t1, t2)
        val dir = if (t2 >= t1) 1 else -1

        segments.add(ChainArrowSegment(i, r1, c1, r2, c2, dr, dc, k, a, b, dir))
    }
    return segments
}

internal fun getCanonicalLaneNormal(
    dr: Int,
    dc: Int,
    cellWidth: Float,
    cellHeight: Float
): Pair<Float, Float> {
    val vx = dc * cellWidth
    val vy = dr * cellHeight
    val len = kotlin.math.hypot(vx.toDouble(), vy.toDouble()).toFloat()
    if (len < 1e-4f) return 0f to 0f
    var nx = -vy / len
    var ny = vx / len

    if (kotlin.math.abs(vy) > kotlin.math.abs(vx)) {
        // Vertical or vertical-leaning: normal points LEFT (nx < 0)
        if (nx > 0f) {
            nx = -nx
            ny = -ny
        }
    } else {
        // Horizontal or horizontal-leaning: normal points UPPER (ny < 0)
        if (ny > 0f) {
            nx = -nx
            ny = -ny
        }
    }
    return nx to ny
}

internal fun calculateChainArrowLanes(segments: List<ChainArrowSegment>): Map<Int, Int> {
    val segmentLanes = mutableMapOf<Int, Int>()
    val lineGroups = segments.groupBy { Triple(it.dr, it.dc, it.k) }

    for ((_, lineSegments) in lineGroups) {
        if (lineSegments.size <= 1) {
            for (seg in lineSegments) {
                segmentLanes[seg.index] = 0
            }
            continue
        }

        val sortedSegments = lineSegments.sortedBy { it.index }

        val overlapMap = sortedSegments.associate { seg ->
            seg.index to sortedSegments.filter { other ->
                other.index != seg.index && maxOf(seg.a, other.a) < minOf(seg.b, other.b)
            }.map { it.index }
        }

        for (seg in sortedSegments) {
            val overlappingIndices = overlapMap[seg.index] ?: emptyList()
            if (overlappingIndices.isEmpty()) {
                segmentLanes[seg.index] = 0
                continue
            }

            val overlappingPredecessors = overlappingIndices.filter { it < seg.index }
            val overlappingSuccessors = overlappingIndices.filter { it > seg.index }

            val chosenLane = if (overlappingPredecessors.isEmpty()) {
                // Earliest in the chain among overlapping peers: assign positive lane (left / upper)
                1
            } else {
                // Has overlapping predecessor(s): assign a lane strictly lower (further right / lower)
                val minPredLane = overlappingPredecessors.mapNotNull { segmentLanes[it] }.minOrNull() ?: 1
                if (minPredLane == 1 && overlappingSuccessors.isEmpty()) {
                    // Exactly 2 overlapping segments: use -1 for symmetric +1 / -1 separation
                    -1
                } else {
                    minPredLane - 1
                }
            }

            segmentLanes[seg.index] = chosenLane
        }
    }
    return segmentLanes
}
