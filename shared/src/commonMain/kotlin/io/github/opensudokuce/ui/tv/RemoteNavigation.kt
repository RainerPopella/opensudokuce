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

import androidx.compose.foundation.gestures.ScrollableState
import androidx.compose.foundation.gestures.animateScrollBy
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusDirection
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.FocusTargetModifierNode
import androidx.compose.ui.focus.Focusability
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.getFocusedRect
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEvent
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onKeyEvent
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.node.DelegatingNode
import androidx.compose.ui.node.ModifierNodeElement
import androidx.compose.ui.node.TraversableNode
import androidx.compose.ui.node.requireLayoutCoordinates
import androidx.compose.ui.platform.InspectorInfo
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import kotlinx.coroutines.launch

internal val KeyEvent.isCenterKey: Boolean get() = key == Key.DirectionCenter || key == Key.Enter || key == Key.NumPadEnter

/** The keys that move the focus and press the focused element. */
internal val KeyEvent.isRemoteNavigation: Boolean
    get() = isCenterKey || key == Key.DirectionUp || key == Key.DirectionDown || key == Key.DirectionLeft || key == Key.DirectionRight

/** Part of the visible height that one press of an arrow scrolls. */
private const val SCROLL_STEP = 0.7f

internal object ScrolledAreaKey

/** The focus group of a scrolled area, which knows where the focused element is in the visible part. */
internal class ScrolledArea {
    var node: ScrolledAreaNode? = null

    val height: Int get() = node?.takeIf { it.isAttached }?.requireLayoutCoordinates()?.size?.height ?: 0
    val focusedBounds: Rect? get() = node?.takeIf { it.isAttached }?.group?.getFocusedRect()
}

internal class ScrolledAreaNode(var area: ScrolledArea) : DelegatingNode(), TraversableNode {
    override val traverseKey: Any get() = ScrolledAreaKey
    val group = delegate(FocusTargetModifierNode(Focusability.Never))

    override fun onAttach() {
        area.node = this
    }

    override fun onDetach() {
        area.node = null
    }
}

private data class ScrolledAreaElement(private val area: ScrolledArea) : ModifierNodeElement<ScrolledAreaNode>() {
    override fun create() = ScrolledAreaNode(area)

    override fun update(node: ScrolledAreaNode) {
        node.area.node = null
        node.area = area
        area.node = node
    }

    override fun InspectorInfo.inspectableProperties() {
        name = "scrolledArea"
    }
}

/**
 * Lets the arrow keys scroll text, which cannot be reached by moving the focus alone: a focused element that is taller than the visible
 * area is scrolled to its end first, and the focus does not leave while there is more text in that direction. Put it before the scroll modifier.
 */
@Composable
internal fun Modifier.remoteScroll(state: ScrollableState): Modifier {
    if (!LocalIsTv.current) return this
    val scope = rememberCoroutineScope()
    val area = remember { ScrolledArea() }
    fun scroll(direction: Int) {
        val step = area.height * SCROLL_STEP * direction
        scope.launch { state.animateScrollBy(step) }
    }
    return onKeyEvent { event ->
        if (event.type != KeyEventType.KeyDown) return@onKeyEvent false
        val focused = area.focusedBounds ?: return@onKeyEvent false
        when {
            event.key == Key.DirectionUp && focused.top < -1f && state.canScrollBackward -> scroll(-1)
            event.key == Key.DirectionDown && focused.bottom > area.height + 1f && state.canScrollForward -> scroll(1)
            else -> return@onKeyEvent false
        }
        true
    }
        .focusProperties {
            onExit = {
                if (requestedFocusDirection == FocusDirection.Up && state.canScrollBackward) {
                    cancelFocusChange()
                    scroll(-1)
                } else if (requestedFocusDirection == FocusDirection.Down && state.canScrollForward) {
                    cancelFocusChange()
                    scroll(1)
                }
            }
        }
        .then(ScrolledAreaElement(area))
}

internal object TextFieldKey

/** The focus group of a text field with its label, which the focus frame goes around. */
internal class TextFieldNode : DelegatingNode(), TraversableNode {
    override val traverseKey: Any get() = TextFieldKey
    val group = delegate(FocusTargetModifierNode(Focusability.Never))
}

private data object TextFieldElement : ModifierNodeElement<TextFieldNode>() {
    override fun create() = TextFieldNode()

    override fun update(node: TextFieldNode) = Unit

    override fun InspectorInfo.inspectableProperties() {
        name = "remoteTextField"
    }
}

/** For every text field: the vertical arrows leave it, and the focus frame does not cross its label. */
@Composable
internal fun Modifier.remoteTextField(): Modifier = if (LocalIsTv.current) remoteVerticalExit().then(TextFieldElement) else this

/** A clickable row with a button inside it. The arrow keys cannot find such a button by themselves. */
internal class RemoteRow {
    val row = FocusRequester()
    val button = FocusRequester()
    var isRowFocused = false
}

@Composable
internal fun rememberRemoteRow(): RemoteRow = remember { RemoteRow() }

/** Moves the focus between the row and its button. Put it before the `clickable` of the row. */
@Composable
internal fun Modifier.remoteRow(remoteRow: RemoteRow): Modifier {
    if (!LocalIsTv.current) return this
    val isRtl = LocalLayoutDirection.current == LayoutDirection.Rtl
    val toButton = if (isRtl) Key.DirectionLeft else Key.DirectionRight
    val toRow = if (isRtl) Key.DirectionRight else Key.DirectionLeft
    return onKeyEvent { event ->
        when {
            event.type != KeyEventType.KeyDown -> false
            event.key == toButton && remoteRow.isRowFocused -> remoteRow.button.requestFocus(FocusDirection.Enter)
            event.key == toRow && !remoteRow.isRowFocused -> remoteRow.row.requestFocus(FocusDirection.Enter)
            else -> false
        }
    }
        .focusRequester(remoteRow.row)
        .onFocusChanged { remoteRow.isRowFocused = it.isFocused }
}

/** Marks the button of a [remoteRow]. Put it before the `clickable` of the button. */
@Composable
internal fun Modifier.remoteRowButton(remoteRow: RemoteRow): Modifier =
    if (LocalIsTv.current) focusRequester(remoteRow.button) else this

/** Makes the vertical arrows leave an element that would use them itself, such as a slider. */
@Composable
internal fun Modifier.remoteVerticalExit(): Modifier {
    if (!LocalIsTv.current) return this
    val focusManager = LocalFocusManager.current
    return onPreviewKeyEvent { event ->
        val direction = when (event.key) {
            Key.DirectionUp -> FocusDirection.Up
            Key.DirectionDown -> FocusDirection.Down
            else -> return@onPreviewKeyEvent false
        }
        if (event.type == KeyEventType.KeyDown) focusManager.moveFocus(direction)
        true
    }
}
