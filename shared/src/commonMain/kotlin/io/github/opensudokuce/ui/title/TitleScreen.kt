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

package io.github.opensudokuce.ui.title

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.lerp
import androidx.compose.ui.util.lerp
import io.github.opensudokuce.BuildKind
import io.github.opensudokuce.ui.common.IconGap
import io.github.opensudokuce.ui.common.IconLabel
import io.github.opensudokuce.ui.common.MenuItemLabel
import io.github.opensudokuce.ui.common.emojiSizedIconWidth
import io.github.opensudokuce.ui.common.rememberFittingScale
import io.github.opensudokuce.ui.common.verticalScrollIndicator
import io.github.opensudokuce.ui.common.LocalWindowSizing
import io.github.opensudokuce.ui.common.DropdownMenu
import io.github.opensudokuce.ui.common.EmojiSizedIcon
import io.github.opensudokuce.ui.common.DropdownMenuItem
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.opensudokuce.ui.common.OpenSudokuTopBar
import io.github.opensudokuce.ui.control.SudokuIcons
import io.github.opensudokuce.ui.theme.LocalSudokuColors
import io.github.opensudokuce.ui.theme.getContrastingContentColor
import io.github.opensudokuce.ui.tv.RemoteRow
import io.github.opensudokuce.ui.tv.rememberRemoteRow
import io.github.opensudokuce.ui.tv.remoteInitialFocus
import io.github.opensudokuce.ui.tv.remoteRow
import io.github.opensudokuce.ui.tv.remoteRowButton
import opensudoku.shared.generated.resources.Res
import opensudoku.shared.generated.resources.about
import opensudoku.shared.generated.resources.app_name
import opensudoku.shared.generated.resources.app_name_short
import opensudoku.shared.generated.resources.browse_puzzles
import opensudoku.shared.generated.resources.browse_puzzles_subtitle
import opensudoku.shared.generated.resources.change_filters
import opensudoku.shared.generated.resources.clean_open_source_sudoku
import opensudoku.shared.generated.resources.community_edition
import opensudoku.shared.generated.resources.hint_strategies_menue_item
import opensudoku.shared.generated.resources.main_banner
import opensudoku.shared.generated.resources.main_banner_letter_beta
import opensudoku.shared.generated.resources.main_banner_letter_debug
import opensudoku.shared.generated.resources.more_options
import opensudoku.shared.generated.resources.play_random_puzzle
import opensudoku.shared.generated.resources.play_random_puzzle_subtitle
import opensudoku.shared.generated.resources.resume_puzzle
import opensudoku.shared.generated.resources.resume_puzzle_subtitle
import opensudoku.shared.generated.resources.save_logs
import opensudoku.shared.generated.resources.settings
import opensudoku.shared.generated.resources.whats_new
import opensudoku.shared.generated.resources.xmas_challenge
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource

internal const val TITLE_LOGO_TAG = "titleLogo"

private const val MIN_LOGO_SCALE = 0.7f
private const val MIN_TITLE_SCALE = 0.85f
private val LOGO_GAP = 16.dp
private val MIN_LOGO_GAP = 8.dp
private val BUTTON_GAP = 36.dp
private val MIN_BUTTON_GAP = 16.dp

/** Height of the space below the top bar from which the buttons have their full size in portrait. All of them with the smallest logo fit in it. */
private val FULL_BUTTONS_HEIGHT = 580.dp

/** How much higher each row of compact buttons may get when there is space left. */
private val MAX_EXTRA_ROW_HEIGHT = 12.dp

@Composable
fun TitleScreen(
    onContinueClicked: () -> Unit,
    onRandomClicked: () -> Unit,
    onRandomFilterClicked: (() -> Unit)? = null,
    onFoldersClicked: () -> Unit,
    onSettingsClicked: () -> Unit,
    onAboutClicked: () -> Unit,
    onWhatsNewClicked: () -> Unit = {},
    onSaveLogsClicked: () -> Unit = {},
    onHintStrategiesClicked: () -> Unit = {},
    /** Opens the December challenge. Null outside December and once it is solved, when its button is hidden. */
    onChallengeClicked: (() -> Unit)? = null,
    hasResumePuzzle: Boolean = false,
    resumePuzzleTitle: String? = null,
    buildKind: BuildKind = BuildKind.PUBLIC,
    modifier: Modifier = Modifier
) {
    val colors = LocalSudokuColors.current
    var showOptionsMenu by remember { mutableStateOf(false) }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = colors.background,
        topBar = {
            OpenSudokuTopBar(
                title = stringResource(Res.string.app_name_short),
                actions = {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .background(colors.keypadButtonBackground)
                                .clickable { onSettingsClicked() }
                                .padding(horizontal = 10.dp, vertical = 6.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            EmojiSizedIcon(SudokuIcons.Settings, stringResource(Res.string.settings), colors.keypadButtonContent, 18.sp)
                        }

                        Box {
                            Box(
                                modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .background(colors.keypadButtonBackground)
                                .clickable { showOptionsMenu = true }
                                .padding(horizontal = 10.dp, vertical = 6.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            EmojiSizedIcon(SudokuIcons.More, stringResource(Res.string.more_options), colors.keypadButtonContent, 20.sp)
                        }

                        DropdownMenu(
                            expanded = showOptionsMenu,
                            onDismissRequest = { showOptionsMenu = false },
                            maxHeight = 280.dp
                        ) {
                            DropdownMenuItem(
                                text = { MenuItemLabel(SudokuIcons.Info, stringResource(Res.string.about)) },
                                onClick = {
                                    showOptionsMenu = false
                                    onAboutClicked()
                                }
                            )
                            DropdownMenuItem(
                                text = { MenuItemLabel(SudokuIcons.News, stringResource(Res.string.whats_new)) },
                                onClick = {
                                    showOptionsMenu = false
                                    onWhatsNewClicked()
                                }
                            )
                            DropdownMenuItem(
                                text = { MenuItemLabel(SudokuIcons.Hint, stringResource(Res.string.hint_strategies_menue_item)) },
                                onClick = {
                                    showOptionsMenu = false
                                    onHintStrategiesClicked()
                                }
                            )
                            DropdownMenuItem(
                                text = { MenuItemLabel(SudokuIcons.Disk, stringResource(Res.string.save_logs)) },
                                onClick = {
                                    showOptionsMenu = false
                                    onSaveLogsClicked()
                                }
                            )
                        }
                        }
                    }
                }
            )
        }
    ) { paddingValues ->
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
        ) {
            val isLandscape = maxWidth > maxHeight
            val isCompact = isLandscape && maxHeight < 480.dp
            // Larger system fonts make the buttons higher, so they need more space.
            val hasCompactButtons = maxHeight < FULL_BUTTONS_HEIGHT * LocalDensity.current.fontScale.coerceAtLeast(1f)
            val logoSize = when {
                isCompact -> 115.dp
                LocalWindowSizing.current.isLarge -> 220.dp
                else -> 165.dp
            }

            LaunchedEffect(isLandscape) {
                showOptionsMenu = false
            }

            if (isLandscape) {
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 16.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    // Left: Brand Logo & Title
                    Box(
                        modifier = Modifier
                            .weight(0.9f)
                            .fillMaxHeight(),
                        contentAlignment = Alignment.TopCenter
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxHeight()
                                .widthIn(max = 360.dp)
                                .fillMaxWidth()
                                .scrollWithBar(),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center
                        ) {
                            TitleBrandSection(isCompact = isCompact, logoSize = logoSize, buildKind = buildKind)
                        }
                    }

                    // Right: Action Buttons
                    Box(
                        modifier = Modifier
                            .weight(1.1f)
                            .fillMaxHeight(),
                        contentAlignment = Alignment.TopCenter
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxHeight()
                                .widthIn(max = 440.dp)
                                .fillMaxWidth()
                                .scrollWithBar(),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center
                        ) {
                            TitleActionButtonsSection(
                                hasResumePuzzle = hasResumePuzzle,
                                resumePuzzleTitle = resumePuzzleTitle,
                                onContinueClicked = onContinueClicked,
                                onRandomClicked = onRandomClicked,
                                onRandomFilterClicked = onRandomFilterClicked,
                                onFoldersClicked = onFoldersClicked,
                                onWhatsNewClicked = onWhatsNewClicked,
                                onAboutClicked = onAboutClicked,
                                onChallengeClicked = onChallengeClicked,
                                isCompact = isCompact,
                                modifier = Modifier.remoteInitialFocus()
                            )
                        }
                    }
                }
            } else {
                PortraitTitleLayout(
                    logoSize = logoSize,
                    hasCompactButtons = hasCompactButtons,
                    buildKind = buildKind,
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 24.dp)
                        .scrollWithBar(),
                    buttons = {
                        TitleActionButtonsSection(
                            hasResumePuzzle = hasResumePuzzle,
                            resumePuzzleTitle = resumePuzzleTitle,
                            onContinueClicked = onContinueClicked,
                            onRandomClicked = onRandomClicked,
                            onRandomFilterClicked = onRandomFilterClicked,
                            onFoldersClicked = onFoldersClicked,
                            onWhatsNewClicked = onWhatsNewClicked,
                            onAboutClicked = onAboutClicked,
                            onChallengeClicked = onChallengeClicked,
                            isCompact = hasCompactButtons,
                            modifier = if (LocalWindowSizing.current.isLarge) Modifier.widthIn(max = 460.dp) else Modifier
                        )
                    }
                )
            }
        }
    }
}

@Composable
private fun TitleBrandSection(
    isCompact: Boolean,
    logoSize: Dp,
    buildKind: BuildKind,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        TitleLogo(buildKind, modifier = Modifier.size(logoSize))

        Spacer(modifier = Modifier.height(if (isCompact) 8.dp else 16.dp))

        TitleTexts(isCompact = isCompact)
    }
}

/** The logo with the same sign as the app icon: "9" for a public release, "B" for a beta and "D" for a debug build. */
@Composable
private fun TitleLogo(buildKind: BuildKind, modifier: Modifier = Modifier) {
    // The banner itself shows "9". The other pictures have the same size and cover only the middle of it.
    val letter = when (buildKind) {
        BuildKind.PUBLIC -> null
        BuildKind.BETA -> Res.drawable.main_banner_letter_beta
        BuildKind.DEBUG -> Res.drawable.main_banner_letter_debug
    }
    Box(modifier = modifier.testTag(TITLE_LOGO_TAG)) {
        Image(painterResource(Res.drawable.main_banner), contentDescription = null, modifier = Modifier.fillMaxSize())
        if (letter != null) {
            Image(painterResource(letter), contentDescription = null, modifier = Modifier.fillMaxSize())
        }
    }
}

@Composable
private fun TitleTexts(isCompact: Boolean) {
    val colors = LocalSudokuColors.current

    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            text = stringResource(Res.string.app_name),
            fontSize = if (isCompact) 24.sp else 30.sp,
            fontWeight = FontWeight.Bold,
            color = colors.uiText,
            textAlign = TextAlign.Center
        )

        Text(
            text = stringResource(Res.string.community_edition),
            fontSize = if (isCompact) 14.sp else 18.sp,
            fontWeight = FontWeight.SemiBold,
            color = colors.uiText,
            textAlign = TextAlign.Center
        )

        Spacer(modifier = Modifier.height(if (isCompact) 2.dp else 0.dp))

        Text(
            text = stringResource(Res.string.clean_open_source_sudoku),
            fontSize = if (isCompact) 12.sp else 14.sp,
            color = colors.uiTextSecondary,
            textAlign = TextAlign.Center
        )
    }
}

/**
 * The logo with the titles above the [buttons]. When they do not fit in the height of the window, the logo, titles and gaps get smaller,
 * but only as far as needed and down to [MIN_LOGO_SCALE] and [MIN_TITLE_SCALE]; below that the screen has to be scrolled.
 * With [hasCompactButtons] they always have the smallest size, and the space left makes the buttons higher.
 * It reads the height of the window from the minimum height, which the scroll modifier passes on.
 */
@Composable
private fun PortraitTitleLayout(
    logoSize: Dp,
    hasCompactButtons: Boolean,
    buildKind: BuildKind,
    modifier: Modifier = Modifier,
    buttons: @Composable () -> Unit
) {
    Layout(
        contents = listOf({ TitleLogo(buildKind) }, { TitleTexts(isCompact = false) }, buttons),
        modifier = modifier
    ) { (logoMeasurables, titleMeasurables, buttonMeasurables), constraints ->
        val content = constraints.copy(minWidth = 0, minHeight = 0)
        val titles = titleMeasurables.single().measure(content)

        fun brandHeight(logo: Float, titleScale: Float, logoGap: Dp, buttonGap: Dp) =
            logoSize.toPx() * logo + titles.height * titleScale + (logoGap + buttonGap).toPx()

        val fullHeight = brandHeight(1f, 1f, LOGO_GAP, BUTTON_GAP)
        val smallHeight = brandHeight(MIN_LOGO_SCALE, MIN_TITLE_SCALE, MIN_LOGO_GAP, MIN_BUTTON_GAP)
        val buttonSpace = if (hasCompactButtons) (constraints.minHeight - smallHeight).toInt().coerceAtLeast(0) else 0
        val buttonArea = buttonMeasurables.single().measure(content.copy(minHeight = buttonSpace))
        val space = constraints.minHeight - buttonArea.height
        // 1 for the full size, 0 for the smallest one
        val fraction = if (hasCompactButtons) 0f else ((space - smallHeight) / (fullHeight - smallHeight)).coerceIn(0f, 1f)

        val logoSide = (logoSize.toPx() * lerp(MIN_LOGO_SCALE, 1f, fraction)).toInt()
        val logo = logoMeasurables.single().measure(Constraints.fixed(logoSide, logoSide))
        val titleScale = lerp(MIN_TITLE_SCALE, 1f, fraction)
        val titlesTop = logoSide + lerp(MIN_LOGO_GAP, LOGO_GAP, fraction).roundToPx()
        val buttonsTop = titlesTop + (titles.height * titleScale).toInt() + lerp(MIN_BUTTON_GAP, BUTTON_GAP, fraction).roundToPx()
        val contentHeight = buttonsTop + buttonArea.height

        val width = constraints.maxWidth
        val height = maxOf(contentHeight, constraints.minHeight)
        layout(width, height) {
            val top = (height - contentHeight) / 2
            logo.place((width - logo.width) / 2, top)
            titles.placeWithLayer((width - titles.width) / 2, top + titlesTop) {
                transformOrigin = TransformOrigin(0.5f, 0f)
                scaleX = titleScale
                scaleY = titleScale
            }
            buttonArea.place((width - buttonArea.width) / 2, top + buttonsTop)
        }
    }
}

@Composable
private fun Modifier.scrollWithBar(): Modifier {
    val state = rememberScrollState()
    return verticalScrollIndicator(state, LocalSudokuColors.current.uiTextSecondary).verticalScroll(state)
}

/** A column whose rows all get higher by the same amount, up to [maxExtraHeight], to fill the minimum height. */
@Composable
private fun StretchedColumn(spacing: Dp, maxExtraHeight: Dp, modifier: Modifier = Modifier, content: @Composable () -> Unit) {
    Layout(content = content, modifier = modifier) { measurables, constraints ->
        val width = constraints.maxWidth
        val gap = spacing.roundToPx()
        val gaps = gap * (measurables.size - 1).coerceAtLeast(0)
        val heights = measurables.map { it.maxIntrinsicHeight(width) }
        val extra = ((constraints.minHeight - heights.sum() - gaps) / measurables.size.coerceAtLeast(1)).coerceIn(0, maxExtraHeight.roundToPx())
        val rows = measurables.mapIndexed { index, row -> row.measure(Constraints.fixed(width, heights[index] + extra)) }
        // Larger minimum height than the rows can fill is left to the parent.
        layout(width, rows.sumOf { it.height } + gaps) {
            var y = 0
            rows.forEach { row ->
                row.placeRelative(0, y)
                y += row.height + gap
            }
        }
    }
}

@Composable
private fun TitleActionButtonsSection(
    hasResumePuzzle: Boolean,
    resumePuzzleTitle: String?,
    onContinueClicked: () -> Unit,
    onRandomClicked: () -> Unit,
    onRandomFilterClicked: (() -> Unit)?,
    onFoldersClicked: () -> Unit,
    onWhatsNewClicked: () -> Unit,
    onAboutClicked: () -> Unit,
    onChallengeClicked: (() -> Unit)?,
    isCompact: Boolean,
    modifier: Modifier = Modifier
) {
    val buttonSpacing = if (isCompact) 8.dp else 14.dp
    val randomRow = rememberRemoteRow()

    val filterIconSize = if (isCompact) 16.sp else 18.sp
    val filterPadding = if (isCompact) 6.dp else 8.dp

    BoxWithConstraints(modifier = modifier.fillMaxWidth(), propagateMinConstraints = true) {
        val width = maxWidth
        StretchedColumn(
            spacing = buttonSpacing,
            maxExtraHeight = if (isCompact) MAX_EXTRA_ROW_HEIGHT else 0.dp,
            modifier = Modifier.fillMaxWidth()
        ) {
            if (hasResumePuzzle) {
                TitleActionButton(
                    icon = SudokuIcons.Play,
                    title = stringResource(Res.string.resume_puzzle),
                    subtitle = resumePuzzleTitle ?: stringResource(Res.string.resume_puzzle_subtitle),
                    isPrimary = true,
                    onClick = onContinueClicked,
                    isCompact = isCompact,
                    width = width
                )
            }

            TitleActionButton(
                icon = SudokuIcons.Dice,
                title = stringResource(Res.string.play_random_puzzle),
                subtitle = stringResource(Res.string.play_random_puzzle_subtitle),
                isPrimary = !hasResumePuzzle,
                onClick = onRandomClicked,
                remoteRow = randomRow,
                trailingIcon = onRandomFilterClicked?.let { onClickFilter ->
                    { contentColor ->
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .remoteRowButton(randomRow)
                                .clickable { onClickFilter() }
                                .padding(filterPadding)
                        ) {
                            EmojiSizedIcon(SudokuIcons.Filters, stringResource(Res.string.change_filters), contentColor, filterIconSize)
                        }
                    }
                },
                trailingWidth = if (onRandomFilterClicked != null) emojiSizedIconWidth(SudokuIcons.Filters, filterIconSize) + filterPadding * 2 else 0.dp,
                isCompact = isCompact,
                width = width
            )

            if (onChallengeClicked != null) {
                TitleActionButton(
                    icon = SudokuIcons.Tree,
                    title = stringResource(Res.string.xmas_challenge),
                    subtitle = null,
                    isPrimary = false,
                    onClick = onChallengeClicked,
                    isCompact = isCompact,
                    width = width
                )
            }

            TitleActionButton(
                icon = SudokuIcons.Folder,
                title = stringResource(Res.string.browse_puzzles),
                subtitle = stringResource(Res.string.browse_puzzles_subtitle),
                isPrimary = false,
                onClick = onFoldersClicked,
                isCompact = isCompact,
                width = width
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                val smallButtonWidth = (width - 10.dp) / 2
                TitleSmallButton(SudokuIcons.News, stringResource(Res.string.whats_new), onWhatsNewClicked, isCompact, smallButtonWidth, Modifier.weight(1f))
                TitleSmallButton(SudokuIcons.Info, stringResource(Res.string.about), onAboutClicked, isCompact, smallButtonWidth, Modifier.weight(1f))
            }
        }
    }
}

@Composable
private fun TitleSmallButton(
    icon: ImageVector,
    text: String,
    onClick: () -> Unit,
    isCompact: Boolean,
    /** The width that [modifier] gives. The text gets smaller when one of its words would be broken in it. */
    width: Dp,
    modifier: Modifier = Modifier
) {
    val colors = LocalSudokuColors.current
    val horizontalPadding = 8.dp
    val iconGap = 6.dp
    val iconSize = if (isCompact) 14.sp else 15.sp
    val fontSize = if (isCompact) 12.sp else 13.sp
    val textStyle = LocalTextStyle.current.merge(fontSize = fontSize, fontWeight = FontWeight.SemiBold)
    val scale = rememberFittingScale(text, textStyle, width - horizontalPadding * 2 - iconGap - emojiSizedIconWidth(icon, iconSize))

    Box(
        modifier = modifier
            .fillMaxHeight()
            .clip(RoundedCornerShape(if (isCompact) 10.dp else 12.dp))
            .background(colors.keypadButtonBackground)
            .clickable(onClick = onClick)
            .padding(vertical = if (isCompact) 8.dp else 12.dp, horizontal = horizontalPadding),
        contentAlignment = Alignment.Center
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(iconGap)
        ) {
            EmojiSizedIcon(icon, null, colors.keypadButtonContent, iconSize)
            Text(
                text = text,
                fontSize = fontSize * scale,
                fontWeight = FontWeight.SemiBold,
                color = colors.keypadButtonContent
            )
        }
    }
}

@Composable
private fun TitleActionButton(
    icon: ImageVector,
    title: String,
    subtitle: String?,
    isPrimary: Boolean,
    onClick: () -> Unit,
    remoteRow: RemoteRow? = null,
    /** Gets the color of the texts in the button. */
    trailingIcon: (@Composable (contentColor: Color) -> Unit)? = null,
    trailingWidth: Dp = 0.dp,
    isCompact: Boolean = false,
    /** The width of the button. Its texts get smaller when one of their words would be broken in it. */
    width: Dp
) {
    val colors = LocalSudokuColors.current
    val primaryContentColor = getContrastingContentColor(colors.activeModeBackground)

    val bg = if (isPrimary) {
        colors.activeModeBackground
    } else {
        colors.keypadButtonBackground
    }

    val textCol = if (isPrimary) {
        primaryContentColor
    } else {
        colors.keypadButtonContent
    }

    val subTextCol = if (isPrimary) {
        primaryContentColor.copy(alpha = 0.8f)
    } else {
        colors.keypadButtonContent.copy(alpha = 0.65f)
    }

    val verticalPadding = if (isCompact) 10.dp else 16.dp
    val horizontalPadding = if (isCompact) 16.dp else 20.dp
    val titleFontSize = if (isCompact) 15.sp else 17.sp
    val subtitleFontSize = if (isCompact) 11.sp else 12.sp
    val textWidth = width - horizontalPadding * 2 - trailingWidth

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(if (isCompact) 12.dp else 14.dp))
            .background(bg)
            .then(if (remoteRow != null) Modifier.remoteRow(remoteRow) else Modifier)
            .clickable(onClick = onClick)
            .padding(horizontal = horizontalPadding, vertical = verticalPadding),
        contentAlignment = Alignment.Center
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.weight(1f)) {
                IconLabel(
                    icon = icon,
                    gap = IconGap.WIDE,
                    text = title,
                    fontSize = titleFontSize,
                    fontWeight = FontWeight.Bold,
                    color = textCol,
                    width = textWidth
                )
                if (subtitle != null) {
                    Spacer(modifier = Modifier.height(if (isCompact) 1.dp else 2.dp))
                    val subtitleStyle = LocalTextStyle.current.merge(fontSize = subtitleFontSize)
                    Text(
                        text = subtitle,
                        fontSize = subtitleFontSize * rememberFittingScale(subtitle, subtitleStyle, textWidth),
                        color = subTextCol
                    )
                }
            }
            if (trailingIcon != null) {
                trailingIcon(textCol)
            }
        }
    }
}
