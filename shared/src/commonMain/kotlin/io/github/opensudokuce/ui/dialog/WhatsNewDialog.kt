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

package io.github.opensudokuce.ui.dialog

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import io.github.opensudokuce.ui.common.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.opensudokuce.OpenSudokuVersion
import io.github.opensudokuce.ui.common.EmojiSizedIcon
import io.github.opensudokuce.ui.common.IconLabel
import io.github.opensudokuce.ui.control.SudokuIcons
import opensudoku.shared.generated.resources.Res
import opensudoku.shared.generated.resources.changes_in_v1_0_0
import opensudoku.shared.generated.resources.changes_in_v1_0_1
import opensudoku.shared.generated.resources.changes_in_v1_1_0
import opensudoku.shared.generated.resources.changes_in_v1_2_0
import opensudoku.shared.generated.resources.changes_in_v1_3_0
import opensudoku.shared.generated.resources.changes_in_v1_4_0
import opensudoku.shared.generated.resources.changes_in_v1_5_0
import opensudoku.shared.generated.resources.changes_in_v1_5_1
import opensudoku.shared.generated.resources.changes_in_v1_6_0
import opensudoku.shared.generated.resources.full_change_log
import opensudoku.shared.generated.resources.new_badge
import opensudoku.shared.generated.resources.ok
import opensudoku.shared.generated.resources.readme_md_url
import opensudoku.shared.generated.resources.view_full_changelog_online
import opensudoku.shared.generated.resources.whats_new
import org.jetbrains.compose.resources.stringResource
import io.github.opensudokuce.ui.theme.LocalSudokuColors
import io.github.opensudokuce.ui.theme.getContrastingContentColor
import io.github.opensudokuce.ui.common.verticalScrollWithIndicator
import io.github.opensudokuce.ui.tv.remoteReadable

@Composable
fun WhatsNewDialog(
    onDismiss: () -> Unit
) {
    val colors = LocalSudokuColors.current
    val uriHandler = LocalUriHandler.current
    val changelogUrl = stringResource(Res.string.readme_md_url)

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = colors.background,
        title = {
            // The version goes to its own line when it does not fit beside the title.
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp),
                itemVerticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    EmojiSizedIcon(SudokuIcons.News, null, colors.uiText, 22.sp)
                    Text(
                        text = stringResource(Res.string.whats_new),
                        fontSize = 20.sp,
                        fontWeight = FontWeight.Bold,
                        color = colors.uiText
                    )
                }
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(6.dp))
                        .background(colors.activeModeBackground.copy(alpha = 0.15f))
                        .padding(horizontal = 6.dp, vertical = 2.dp)
                ) {
                    Text(
                        text = "v${OpenSudokuVersion.displayName}",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        color = colors.activeModeBackground
                    )
                }
            }
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 420.dp)
                    .verticalScrollWithIndicator()
            ) {
                ReleaseNotesSection(
                    version = "1.6.0",
                    isLatest = true,
                    changes = stringResource(Res.string.changes_in_v1_6_0)
                )

                Spacer(modifier = Modifier.height(16.dp))

                ReleaseNotesSection(
                    version = "1.5.1",
                    isLatest = false,
                    changes = stringResource(Res.string.changes_in_v1_5_1)
                )

                Spacer(modifier = Modifier.height(16.dp))

                ReleaseNotesSection(
                    version = "1.5.0",
                    isLatest = false,
                    changes = stringResource(Res.string.changes_in_v1_5_0)
                )

                Spacer(modifier = Modifier.height(16.dp))

                ReleaseNotesSection(
                    version = "1.4.0",
                    isLatest = false,
                    changes = stringResource(Res.string.changes_in_v1_4_0)
                )

                Spacer(modifier = Modifier.height(16.dp))

                ReleaseNotesSection(
                    version = "1.3.0",
                    isLatest = false,
                    changes = stringResource(Res.string.changes_in_v1_3_0)
                )

                Spacer(modifier = Modifier.height(16.dp))

                ReleaseNotesSection(
                    version = "1.2.0",
                    isLatest = false,
                    changes = stringResource(Res.string.changes_in_v1_2_0)
                )

                Spacer(modifier = Modifier.height(16.dp))

                ReleaseNotesSection(
                    version = "1.1.0",
                    isLatest = false,
                    changes = stringResource(Res.string.changes_in_v1_1_0)
                )

                Spacer(modifier = Modifier.height(16.dp))

                ReleaseNotesSection(
                    version = "1.0.1",
                    isLatest = false,
                    changes = stringResource(Res.string.changes_in_v1_0_1)
                )

                Spacer(modifier = Modifier.height(16.dp))

                ReleaseNotesSection(
                    version = "1.0.0",
                    isLatest = false,
                    changes = stringResource(Res.string.changes_in_v1_0_0)
                )

                Spacer(modifier = Modifier.height(20.dp))

                Text(
                    text = stringResource(Res.string.full_change_log),
                    fontSize = 12.sp,
                    color = colors.keypadButtonContent.copy(alpha = 0.7f),
                    lineHeight = 16.sp
                )

                Spacer(modifier = Modifier.height(6.dp))

                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .background(colors.keypadButtonBackground)
                        .clickable {
                            uriHandler.openUri(changelogUrl)
                        }
                        .padding(horizontal = 12.dp, vertical = 8.dp)
                ) {
                    IconLabel(
                        icon = SudokuIcons.Globe,
                        text = stringResource(Res.string.view_full_changelog_online),
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = colors.activeModeBackground
                    )
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text(
                    text = stringResource(Res.string.ok),
                    fontWeight = FontWeight.Bold,
                    color = colors.activeModeBackground
                )
            }
        }
    )
}

@Composable
private fun ReleaseNotesSection(
    version: String,
    isLatest: Boolean,
    changes: String
) {
    val colors = LocalSudokuColors.current
    val changeLines = changes
        .lineSequence()
        .map { it.trim().removePrefix("- ").removePrefix("• ") }
        .filter { it.isNotEmpty() }

    Column(modifier = Modifier.fillMaxWidth().remoteReadable()) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Text(
                text = version,
                fontSize = 15.sp,
                fontWeight = FontWeight.Bold,
                color = if (isLatest) colors.activeModeBackground else colors.uiText
            )
            if (isLatest) {
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(4.dp))
                        .background(colors.activeModeBackground)
                        .padding(horizontal = 5.dp, vertical = 1.dp)
                ) {
                    Text(
                        text = stringResource(Res.string.new_badge),
                        fontSize = 9.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = getContrastingContentColor(colors.activeModeBackground)
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(6.dp))

        changeLines.forEach { change ->
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 2.dp),
                verticalAlignment = Alignment.Top
            ) {
                Text(
                    text = "•",
                    fontSize = 13.sp,
                    color = colors.keypadButtonContent.copy(alpha = 0.6f),
                    modifier = Modifier.width(14.dp)
                )
                Text(
                    text = change,
                    fontSize = 13.sp,
                    color = colors.keypadButtonContent,
                    lineHeight = 18.sp
                )
            }
        }
    }
}
