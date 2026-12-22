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

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusTargetModifierNode
import androidx.compose.ui.focus.Focusability
import androidx.compose.ui.focus.getFocusedRect
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.toRect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.ContentDrawScope
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.node.CompositionLocalConsumerModifierNode
import androidx.compose.ui.node.DelegatingNode
import androidx.compose.ui.node.DrawModifierNode
import androidx.compose.ui.node.ModifierNodeElement
import androidx.compose.ui.node.TraversableNode
import androidx.compose.ui.node.invalidateDraw
import androidx.compose.ui.node.requireLayoutCoordinates
import androidx.compose.ui.node.traverseDescendants
import androidx.compose.ui.platform.InspectorInfo
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import io.github.opensudokuce.platform.observeDrawnFrames
import io.github.opensudokuce.ui.theme.LocalSudokuColors
import io.github.opensudokuce.ui.theme.getContrastingContentColor

/** The outer line stands out from the background of the theme and the inner one from the outer, so one of them is visible on any color. */
internal data class FocusFrameColors(val outer: Color, val inner: Color)

internal fun focusFrameColors(background: Color): FocusFrameColors {
    val outer = getContrastingContentColor(background)
    return FocusFrameColors(outer, getContrastingContentColor(outer))
}

private val OUTER_LINE = 3.dp
private val INNER_LINE = 2.dp
private val CORNER_RADIUS = 8.dp

/**
 * A focus group that draws a frame around the focused element inside it, over everything else. [isInside] keeps the frame within the bounds
 * of the group, for windows that cut off what is drawn outside them.
 */
@Composable
internal fun Modifier.focusFrame(isInside: Boolean = false): Modifier =
    this then FocusFrameElement(focusFrameColors(LocalSudokuColors.current.background), isInside)

private data class FocusFrameElement(private val colors: FocusFrameColors, private val isInside: Boolean) : ModifierNodeElement<FocusFrameNode>() {
    override fun create() = FocusFrameNode(colors, isInside)

    override fun update(node: FocusFrameNode) {
        node.colors = colors
        node.isInside = isInside
        node.invalidateDraw()
    }

    override fun InspectorInfo.inspectableProperties() {
        name = "focusFrame"
    }
}

private class FocusFrameNode(var colors: FocusFrameColors, var isInside: Boolean) :
    DelegatingNode(), DrawModifierNode, CompositionLocalConsumerModifierNode {

    private val group = delegate(FocusTargetModifierNode(Focusability.Never))
    private var shownBounds: Rect? = null
    private var stopObserving: (() -> Unit)? = null

    override fun onAttach() {
        // The focused element also moves without any change here, for example when a list is scrolled.
        stopObserving = observeDrawnFrames {
            if (!isAttached) return@observeDrawnFrames
            val bounds = visibleFocusedBounds()
            if (bounds != shownBounds) {
                // Remembered here and not when drawing, so one change never asks for more than one frame.
                shownBounds = bounds
                invalidateDraw()
            }
        }
    }

    override fun onDetach() {
        stopObserving?.invoke()
        stopObserving = null
    }

    /** The bounds of the focused element, without the part that is scrolled out of view. */
    private fun visibleFocusedBounds(): Rect? {
        var bounds = group.getFocusedRect() ?: return null
        traverseDescendants(TextFieldKey) { field ->
            if (field is TextFieldNode && field.group.focusState.hasFocus) {
                val fieldBounds = requireLayoutCoordinates().localBoundingBoxOf(field.requireLayoutCoordinates(), clipBounds = false)
                bounds = bounds.copy(top = minOf(bounds.top, fieldBounds.top))
            }
            TraversableNode.Companion.TraverseDescendantsAction.ContinueTraversal
        }
        traverseDescendants(ScrolledAreaKey) { area ->
            if (area is ScrolledAreaNode && area.group.focusState.hasFocus) {
                bounds = bounds.intersect(requireLayoutCoordinates().localBoundingBoxOf(area.requireLayoutCoordinates(), clipBounds = false))
            }
            TraversableNode.Companion.TraverseDescendantsAction.ContinueTraversal
        }
        return bounds
    }

    override fun ContentDrawScope.draw() {
        drawContent()
        var bounds = visibleFocusedBounds() ?: return
        if (isInside) bounds = bounds.intersect(size.toRect().deflate((INNER_LINE + OUTER_LINE).toPx()))
        if (bounds.isEmpty) return
        drawFrame(bounds, INNER_LINE, 0.dp, colors.inner)
        drawFrame(bounds, OUTER_LINE, INNER_LINE, colors.outer)
    }
}

/** Draws a line of the given [width] around [bounds], [gap] away from them. */
private fun DrawScope.drawFrame(bounds: Rect, width: Dp, gap: Dp, color: Color) {
    val line = bounds.inflate((gap + width / 2).toPx())
    drawRoundRect(color, line.topLeft, line.size, CornerRadius((CORNER_RADIUS + gap).toPx()), Stroke(width.toPx()))
}
