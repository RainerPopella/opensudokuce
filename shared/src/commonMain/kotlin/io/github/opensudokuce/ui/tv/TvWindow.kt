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

import androidx.compose.foundation.background
import androidx.compose.foundation.focusGroup
import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.focus.FocusDirection
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.unit.dp

/** Whether the app runs on a TV and is used with a remote control. Everything in this package does nothing when it is false. */
val LocalIsTv = staticCompositionLocalOf { false }

/** Space at the edges of the screen that some TVs cut off. */
internal val TV_SIDE_MARGIN = 48.dp
internal val TV_VERTICAL_MARGIN = 27.dp

/** How long a request for the focus is repeated while its target is not ready, e.g. a list that is still loading. */
private const val MAX_FOCUS_ATTEMPTS = 120

/** How many frames the parts of a screen have to take the focus before the first button of the screen gets it. */
private const val FRAMES_BEFORE_ANY_TARGET = 5

/**
 * What the shown screen tells the TV window: its parts that want the focus when nothing has it, where the one added last goes first, and how to
 * fill the margins.
 */
internal class TvWindowState {
    private val requesters = mutableListOf<FocusRequester>()

    fun add(requester: FocusRequester) {
        requesters.add(requester)
    }

    fun remove(requester: FocusRequester) {
        requesters.remove(requester)
    }

    /** Grows each time something that covered the screen is gone, so the focus has to return to what was under it. */
    var uncoveredCount by mutableIntStateOf(0)

    /** Drawn over the margins while something dims the screen. */
    var marginColor by mutableStateOf(Color.Transparent)

    fun requestFocus(): Boolean = requesters.lastOrNull()?.requestFocus(FocusDirection.Enter) == true
}

private val LocalTvWindowState = staticCompositionLocalOf<TvWindowState?> { null }

/**
 * The window of the app on a TV: keeps [content] away from the edges, marks the focused element and makes sure that something always has the
 * focus. Web addresses are shown instead of opened, because TVs have no browser.
 */
@Composable
internal fun TvWindow(background: Color, content: @Composable () -> Unit) {
    if (!LocalIsTv.current) {
        content()
        return
    }
    val targets = remember { TvWindowState() }
    val anyTarget = remember { FocusRequester() }
    var hasFocus by remember { mutableStateOf(false) }
    var shownAddress by remember { mutableStateOf<String?>(null) }
    val uriHandler = remember { AddressUriHandler { shownAddress = it } }

    LaunchedEffect(hasFocus) {
        if (hasFocus) return@LaunchedEffect
        repeat(MAX_FOCUS_ATTEMPTS) { attempt ->
            withFrameNanos { }
            if (targets.requestFocus()) return@LaunchedEffect
            if (attempt >= FRAMES_BEFORE_ANY_TARGET && anyTarget.requestFocus(FocusDirection.Enter)) return@LaunchedEffect
        }
    }
    LaunchedEffect(targets.uncoveredCount) {
        if (targets.uncoveredCount == 0) return@LaunchedEffect
        repeat(MAX_FOCUS_ATTEMPTS) {
            withFrameNanos { }
            if (targets.requestFocus()) return@LaunchedEffect
        }
    }
    CompositionLocalProvider(LocalTvWindowState provides targets, LocalUriHandler provides uriHandler) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(background)
                .drawBehind { drawTvMargins(targets.marginColor) }
                .padding(horizontal = TV_SIDE_MARGIN, vertical = TV_VERTICAL_MARGIN)
                .onFocusChanged { hasFocus = it.hasFocus }
                .focusRequester(anyTarget)
                .focusFrame()
        ) {
            content()
        }
        shownAddress?.let { address -> WebAddressDialog(address, onDismiss = { shownAddress = null }) }
    }
}

/**
 * The content of a dialog or menu on a TV: marks the focused element, takes the focus at once and stays inside the visible area.
 * A menu passes [isShown], because its modifier exists also while it is closed.
 */
@Composable
internal fun Modifier.remoteWindow(isShown: Boolean = true): Modifier {
    if (!LocalIsTv.current) return this
    val requester = remember { FocusRequester() }
    var hasFocus by remember { mutableStateOf(false) }
    LaunchedEffect(hasFocus, isShown) {
        if (isShown && !hasFocus) requester.requestFocusWhenReady()
    }
    val windowHeight = with(LocalDensity.current) { LocalWindowInfo.current.containerSize.height.toDp() }
    return heightIn(max = (windowHeight - TV_VERTICAL_MARGIN * 2).coerceAtLeast(0.dp))
        .onFocusChanged { hasFocus = it.hasFocus }
        .focusRequester(requester)
        .focusFrame(isInside = true)
}

/** The part of a screen or dialog that has the focus when it opens, and gets it again when the focused element disappears. */
@Composable
internal fun Modifier.remoteInitialFocus(): Modifier {
    if (!LocalIsTv.current) return this
    val requester = remember { FocusRequester() }
    RemoteInitialFocus(requester)
    return focusRequester(requester).focusGroup()
}

@Composable
internal fun RemoteInitialFocus(requester: FocusRequester) {
    val targets = LocalTvWindowState.current
    DisposableEffect(requester, targets) {
        targets?.add(requester)
        onDispose { targets?.remove(requester) }
    }
    LaunchedEffect(requester) { requester.requestFocusWhenReady() }
}

private suspend fun FocusRequester.requestFocusWhenReady() {
    repeat(MAX_FOCUS_ATTEMPTS) {
        withFrameNanos { }
        if (requestFocus(FocusDirection.Enter)) return
    }
}

/** Text that can be focused with a remote control, so it can be scrolled into view. */
@Composable
internal fun Modifier.remoteReadable(): Modifier = if (LocalIsTv.current) focusable() else this

/** Keeps a clickable background out of the way of the buttons on it. Put it before the `clickable`. */
@Composable
internal fun Modifier.notFocusableByRemote(): Modifier = if (LocalIsTv.current) focusProperties { canFocus = false } else this

/**
 * For something drawn over the screen that has the focus: when it is gone, gives the focus back to the screen. Android would choose the first
 * button in the top bar.
 */
@Composable
internal fun ReturnRemoteFocusWhenGone() {
    val targets = LocalTvWindowState.current ?: return
    DisposableEffect(targets) {
        onDispose { targets.uncoveredCount++ }
    }
}

/** Keeps the focus inside an element that covers the rest of the screen. */
@Composable
internal fun Modifier.remoteFocusTrap(): Modifier =
    if (LocalIsTv.current) focusProperties { onExit = { cancelFocusChange() } }.focusGroup() else this

/** Continues the [color] that dims the screen over the margins of the TV window, where the content does not reach. */
@Composable
internal fun DimTvMargins(color: Color) {
    val targets = LocalTvWindowState.current ?: return
    DisposableEffect(targets, color) {
        targets.marginColor = color
        onDispose { targets.marginColor = Color.Transparent }
    }
}

private fun DrawScope.drawTvMargins(color: Color) {
    val side = TV_SIDE_MARGIN.toPx()
    val vertical = TV_VERTICAL_MARGIN.toPx()
    val contentHeight = size.height - vertical * 2
    drawRect(color, Offset.Zero, Size(size.width, vertical))
    drawRect(color, Offset(0f, size.height - vertical), Size(size.width, vertical))
    drawRect(color, Offset(0f, vertical), Size(side, contentHeight))
    drawRect(color, Offset(size.width - side, vertical), Size(side, contentHeight))
}
