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

package io.github.opensudokuce.ui.settings

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.opensudokuce.ui.common.OpenSudokuTopBar
import io.github.opensudokuce.ui.common.listContentPadding
import io.github.opensudokuce.ui.common.verticalScrollIndicator
import io.github.opensudokuce.ui.theme.LocalSudokuColors
import io.github.opensudokuce.ui.tv.remoteInitialFocus
import io.github.opensudokuce.ui.tv.remoteReadable
import io.github.opensudokuce.ui.tv.remoteScroll
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import opensudoku.shared.generated.resources.Res
import opensudoku.shared.generated.resources.licenses
import opensudoku.shared.generated.resources.third_party_components
import org.jetbrains.compose.resources.stringResource

/** The licence of the app and those of the components it contains, one button for each text. */
@Composable
fun LicensesScreen(
    onNavigateBack: () -> Unit,
    onDocumentClicked: (LicenseDocument) -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = LocalSudokuColors.current
    val listState = rememberLazyListState()

    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = colors.background,
        topBar = { OpenSudokuTopBar(title = stringResource(Res.string.licenses), onNavigateBack = onNavigateBack) }
    ) { paddingValues ->
        LazyColumn(
            state = listState,
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
                .verticalScrollIndicator(listState, colors.uiTextSecondary, isInside = true)
                .remoteInitialFocus(),
            contentPadding = listContentPadding(),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            items(LicenseDocument.entries, key = { it.name }) { document ->
                Text(
                    text = titleOf(document),
                    fontSize = 15.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = colors.keypadButtonContent,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(colors.keypadButtonBackground)
                        .clickable { onDocumentClicked(document) }
                        .padding(16.dp)
                )
            }
        }
    }
}

/** The full text of one licence, in English like the original. */
@Composable
fun LicenseTextScreen(
    document: LicenseDocument,
    onNavigateBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = LocalSudokuColors.current
    val listState = rememberLazyListState()
    val paragraphs by produceState(emptyList<String>(), document) {
        value = withContext(Dispatchers.Default) { document.readParagraphs() }
    }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = colors.background,
        topBar = { OpenSudokuTopBar(title = titleOf(document), onNavigateBack = onNavigateBack) }
    ) { paddingValues ->
        LazyColumn(
            state = listState,
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
                .verticalScrollIndicator(listState, colors.uiTextSecondary, isInside = true)
                .remoteInitialFocus()
                .remoteScroll(listState),
            contentPadding = listContentPadding(),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            items(paragraphs) { paragraph ->
                Text(
                    text = paragraph,
                    fontSize = 13.sp,
                    color = colors.uiText,
                    // English also in right-to-left languages.
                    textAlign = TextAlign.Left,
                    style = LocalTextStyle.current.copy(textDirection = TextDirection.Ltr),
                    modifier = Modifier.fillMaxWidth().remoteReadable()
                )
            }
        }
    }
}

@Composable
private fun titleOf(document: LicenseDocument): String = document.title ?: stringResource(Res.string.third_party_components)
