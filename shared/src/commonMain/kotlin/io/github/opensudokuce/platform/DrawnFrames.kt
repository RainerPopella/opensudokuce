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

package io.github.opensudokuce.platform

import androidx.compose.ui.node.CompositionLocalConsumerModifierNode

/**
 * Calls [onFrame] before every drawn frame of the window this node is in. Returns a function that stops it. It is needed only on TVs, so
 * it does nothing on iOS.
 */
internal expect fun CompositionLocalConsumerModifierNode.observeDrawnFrames(onFrame: () -> Unit): () -> Unit
