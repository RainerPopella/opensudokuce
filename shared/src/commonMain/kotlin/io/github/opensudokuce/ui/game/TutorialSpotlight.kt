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

package io.github.opensudokuce.ui.game

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import io.github.opensudokuce.ui.common.verticalScrollWithIndicator
import io.github.opensudokuce.ui.common.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.AbsoluteAlignment
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.rememberVectorPainter
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import opensudoku.shared.generated.resources.Res
import opensudoku.shared.generated.resources.cell_coloring
import opensudoku.shared.generated.resources.first_run_hint
import opensudoku.shared.generated.resources.got_it
import opensudoku.shared.generated.resources.hint
import opensudoku.shared.generated.resources.im_disable_modes_hint
import opensudoku.shared.generated.resources.im_insert_on_tap_tutorial
import opensudoku.shared.generated.resources.im_popup_tutorial
import opensudoku.shared.generated.resources.im_select_on_tap_tutorial
import opensudoku.shared.generated.resources.input_method
import opensudoku.shared.generated.resources.insert_on_tap
import opensudoku.shared.generated.resources.long_tap_tutorial_intro
import opensudoku.shared.generated.resources.long_tap_tutorial_message
import opensudoku.shared.generated.resources.long_tap_tutorial_settings_hint
import opensudoku.shared.generated.resources.long_tap_tutorial_title
import opensudoku.shared.generated.resources.new_badge
import opensudoku.shared.generated.resources.pencil_marks_title
import opensudoku.shared.generated.resources.popup
import opensudoku.shared.generated.resources.select_on_tap
import opensudoku.shared.generated.resources.skip_tutorial
import opensudoku.shared.generated.resources.sudoku_rules
import opensudoku.shared.generated.resources.that_is_all
import opensudoku.shared.generated.resources.tutorial_color_button
import opensudoku.shared.generated.resources.tutorial_explore_features
import opensudoku.shared.generated.resources.tutorial_hint_button
import opensudoku.shared.generated.resources.tutorial_pencil_marks_button
import opensudoku.shared.generated.resources.tutorial_sudoku_rules
import opensudoku.shared.generated.resources.tutorial_switch_input_method
import opensudoku.shared.generated.resources.welcome
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource
import io.github.opensudokuce.gui.settings.InputMethodMode
import io.github.opensudokuce.settings.TUTORIAL_COLOR_BUTTON_STEP
import io.github.opensudokuce.ui.control.SudokuIcons
import io.github.opensudokuce.ui.theme.LocalSudokuColors
import io.github.opensudokuce.ui.tv.DimTvMargins
import io.github.opensudokuce.ui.tv.LocalIsTv
import io.github.opensudokuce.ui.tv.ReturnRemoteFocusWhenGone
import io.github.opensudokuce.ui.tv.notFocusableByRemote
import io.github.opensudokuce.ui.tv.remoteFocusTrap
import io.github.opensudokuce.ui.tv.remoteInitialFocus

/** One step of the introductory tutorial shown on the play screen; [key] identifies it in the settings. */
sealed class TutorialStep(val key: String) {
    data object Welcome : TutorialStep("welcome")

    /** The rules of classic sudoku. */
    data object Rules : TutorialStep("rules")

    /** Describes [method] with the digit keypad spotlighted; [withLongTap] also explains long-press highlighting. */
    data class InputMethod(val method: InputMethodMode, val withLongTap: Boolean) : TutorialStep(method.name)
    data object PencilMarks : TutorialStep("pencil_marks_note")
    data object SwitchInputMethod : TutorialStep("switch_input_method_note")
    data object ColorButton : TutorialStep(TUTORIAL_COLOR_BUTTON_STEP)
    data object HintButton : TutorialStep("hint_button")
    data object LongTap : TutorialStep("long_tap")
    data object ThatIsAll : TutorialStep("that_is_all")
}

/** Keypad parts a tutorial step can spotlight. */
enum class TutorialTarget { DIGITS, PRIMARY_MARKS, SECONDARY_MARKS, COLOR, INPUT_METHOD_SWITCH, HINT }

/** The keypad parts the step points at; their union is spotlighted. */
fun TutorialStep.targets(): List<TutorialTarget> = when (this) {
    TutorialStep.Welcome, TutorialStep.Rules, TutorialStep.ThatIsAll -> emptyList()
    is TutorialStep.InputMethod ->
        if (method == InputMethodMode.POPUP_DIAL) emptyList() else listOf(TutorialTarget.DIGITS)
    TutorialStep.LongTap -> listOf(TutorialTarget.DIGITS)
    TutorialStep.PencilMarks -> listOf(TutorialTarget.PRIMARY_MARKS, TutorialTarget.SECONDARY_MARKS)
    TutorialStep.SwitchInputMethod -> listOf(TutorialTarget.INPUT_METHOD_SWITCH)
    TutorialStep.ColorButton -> listOf(TutorialTarget.COLOR)
    TutorialStep.HintButton -> listOf(TutorialTarget.HINT)
}

/** Shows the card of [step]. Only the first two cards, Welcome and Rules, offer [onSkipTutorial]. */
@Composable
fun TutorialStepOverlay(step: TutorialStep, targetBounds: Map<TutorialTarget, Rect>, onDismiss: () -> Unit, onSkipTutorial: () -> Unit) {
    val spotlight = step.targets()
        .mapNotNull { targetBounds[it] }
        .reduceOrNull { acc, rect ->
            Rect(minOf(acc.left, rect.left), minOf(acc.top, rect.top), maxOf(acc.right, rect.right), maxOf(acc.bottom, rect.bottom))
        }
    val paragraphs = mutableListOf<String>()
    val title: StringResource
    var isNew = false
    when (step) {
        TutorialStep.Welcome -> {
            title = Res.string.welcome
            paragraphs += stringResource(Res.string.first_run_hint)
        }
        TutorialStep.Rules -> {
            title = Res.string.sudoku_rules
            paragraphs += stringResource(Res.string.tutorial_sudoku_rules)
        }
        is TutorialStep.InputMethod -> {
            val (methodTitle, message) = inputMethodTexts(step.method)
            title = methodTitle
            paragraphs += stringResource(message)
            if (step.withLongTap) paragraphs += stringResource(Res.string.long_tap_tutorial_intro)
        }
        TutorialStep.PencilMarks -> {
            title = Res.string.pencil_marks_title
            paragraphs += stringResource(Res.string.tutorial_pencil_marks_button)
        }
        TutorialStep.SwitchInputMethod -> {
            title = Res.string.input_method
            paragraphs += stringResource(Res.string.tutorial_switch_input_method)
        }
        TutorialStep.ColorButton -> {
            title = Res.string.cell_coloring
            paragraphs += stringResource(Res.string.tutorial_color_button)
        }
        TutorialStep.HintButton -> {
            title = Res.string.hint
            paragraphs += stringResource(Res.string.tutorial_hint_button)
        }
        TutorialStep.LongTap -> {
            title = Res.string.long_tap_tutorial_title
            isNew = true
            paragraphs += stringResource(Res.string.long_tap_tutorial_message)
            paragraphs += stringResource(Res.string.long_tap_tutorial_settings_hint)
        }
        TutorialStep.ThatIsAll -> {
            title = Res.string.that_is_all
            paragraphs += stringResource(Res.string.im_disable_modes_hint)
            paragraphs += stringResource(Res.string.tutorial_explore_features)
        }
    }
    TutorialSpotlight(
        spotlight = spotlight,
        title = stringResource(title),
        showNewBadge = isNew,
        paragraphs = paragraphs.map(::styledTutorialText),
        onDismiss = onDismiss,
        onSkipTutorial = onSkipTutorial.takeIf { step == TutorialStep.Welcome || step == TutorialStep.Rules }
    )
}

/**
 * Dims the screen except for [spotlight] (given in root coordinates) and shows a message card on top.
 * Tapping anywhere dismisses it. With [onSkipTutorial] the card also has a button that skips the whole tutorial.
 */
@Composable
fun TutorialSpotlight(
    spotlight: Rect?,
    title: String,
    paragraphs: List<AnnotatedString>,
    onDismiss: () -> Unit,
    showNewBadge: Boolean = false,
    onSkipTutorial: (() -> Unit)? = null
) {
    val colors = LocalSudokuColors.current
    var overlayPositionInRoot by remember { mutableStateOf(Offset.Zero) }
    var overlaySize by remember { mutableStateOf(IntSize.Zero) }
    val density = LocalDensity.current
    val isTv = LocalIsTv.current
    val dimColor = Color.Black.copy(alpha = 0.68f)
    // The card goes on the side of the spotlight with more room, so it never covers the spotlighted area. A TV is wide and low, so there it goes
    // to the left or right.
    val cardPlacement: Pair<Alignment, PaddingValues> = with(density) {
        val gap = 16.dp.toPx()
        val bounds = spotlight?.translate(-overlayPositionInRoot)
        if (bounds == null || overlaySize == IntSize.Zero) {
            Alignment.Center to PaddingValues()
        } else if (isTv) {
            val spaceRight = overlaySize.width - bounds.right
            if (bounds.left >= spaceRight) {
                AbsoluteAlignment.CenterLeft to PaddingValues.Absolute(right = (overlaySize.width - bounds.left + gap).toDp())
            } else {
                AbsoluteAlignment.CenterRight to PaddingValues.Absolute(left = (bounds.right + gap).toDp())
            }
        } else {
            val spaceAbove = bounds.top
            val spaceBelow = overlaySize.height - bounds.bottom
            if (spaceAbove >= spaceBelow) {
                Alignment.BottomCenter to PaddingValues(bottom = (overlaySize.height - bounds.top + gap).toDp())
            } else {
                Alignment.TopCenter to PaddingValues(top = (bounds.bottom + gap).toDp())
            }
        }
    }
    // The spotlighted area lies between the system bars, so only the other sides of the card can reach them.
    val cardInsets = WindowInsets.safeDrawing.only(
        when (cardPlacement.first) {
            Alignment.BottomCenter -> WindowInsetsSides.Top
            Alignment.TopCenter -> WindowInsetsSides.Bottom
            else -> WindowInsetsSides.Vertical
        }
    )
    ReturnRemoteFocusWhenGone()
    DimTvMargins(dimColor)
    Box(
        modifier = Modifier
            .fillMaxSize()
            .onSizeChanged { overlaySize = it }
            .remoteFocusTrap()
            .notFocusableByRemote()
            .clickable(onClick = onDismiss)
    ) {
        Canvas(
            modifier = Modifier
                .fillMaxSize()
                .onGloballyPositioned { overlayPositionInRoot = it.positionInRoot() }
                .graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen }
        ) {
            drawRect(dimColor)
            spotlight?.let { bounds ->
                val inset = 8.dp.toPx()
                drawRoundRect(
                    color = Color.Transparent,
                    topLeft = Offset(
                        x = bounds.left - overlayPositionInRoot.x - inset,
                        y = bounds.top - overlayPositionInRoot.y - inset
                    ),
                    size = Size(bounds.width + inset * 2, bounds.height + inset * 2),
                    cornerRadius = CornerRadius(12.dp.toPx()),
                    blendMode = BlendMode.Clear
                )
            }
        }

        Surface(
            modifier = Modifier
                .align(cardPlacement.first)
                .padding(cardPlacement.second)
                .windowInsetsPadding(cardInsets)
                .fillMaxWidth()
                .widthIn(max = 560.dp)
                .padding(horizontal = 24.dp)
                .notFocusableByRemote()
                .clickable {},
            shape = RoundedCornerShape(28.dp),
            color = colors.background,
            tonalElevation = 6.dp
        ) {
            Column(
                modifier = Modifier.padding(24.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // The label goes below a title that leaves no space for it.
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                    itemVerticalAlignment = Alignment.CenterVertically
                ) {
                    Text(text = title, fontWeight = FontWeight.Bold)
                    if (showNewBadge) {
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(6.dp))
                                .background(colors.activeModeBackground.copy(alpha = 0.15f))
                                .padding(horizontal = 6.dp, vertical = 2.dp)
                        ) {
                            Text(
                                text = stringResource(Res.string.new_badge),
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                color = colors.activeModeBackground
                            )
                        }
                    }
                }

                Column(
                    modifier = Modifier.weight(1f, fill = false).verticalScrollWithIndicator(),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    paragraphs.forEach { Text(it) }
                }

                // Buttons that do not fit side by side go below each other, so long labels are never squeezed.
                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.End)
                ) {
                    if (onSkipTutorial != null) {
                        TextButton(onClick = onSkipTutorial) {
                            Text(stringResource(Res.string.skip_tutorial), color = colors.uiTextSecondary)
                        }
                    }
                    TextButton(onClick = onDismiss, modifier = Modifier.remoteInitialFocus()) {
                        Text(stringResource(Res.string.got_it), color = colors.activeModeBackground)
                    }
                }
            }
        }
    }
}

/** Explains the coloring tab of the pop-up dial; shown over the dial. */
@Composable
fun ColorButtonExplanationDialog(onDismiss: () -> Unit) {
    val colors = LocalSudokuColors.current
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = colors.background,
        icon = {
            Icon(
                painter = rememberVectorPainter(SudokuIcons.backgroundColorVector(colors.keypadButtonContent)),
                contentDescription = null,
                tint = Color.Unspecified,
                modifier = Modifier.size(32.dp)
            )
        },
        title = { Text(stringResource(Res.string.cell_coloring)) },
        text = { Text(styledTutorialText(stringResource(Res.string.tutorial_color_button))) },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(Res.string.got_it), color = colors.activeModeBackground)
            }
        }
    )
}

private fun inputMethodTexts(method: InputMethodMode): Pair<StringResource, StringResource> = when (method) {
    InputMethodMode.CONTROL_PANEL -> Res.string.select_on_tap to Res.string.im_select_on_tap_tutorial
    InputMethodMode.INSERT_ON_TAP -> Res.string.insert_on_tap to Res.string.im_insert_on_tap_tutorial
    InputMethodMode.POPUP_DIAL -> Res.string.popup to Res.string.im_popup_tutorial
}

/** Collapses the source line wrapping and renders `<i>`/`<b>` markup that translations may carry. */
internal fun styledTutorialText(raw: String): AnnotatedString {
    val text = raw.trim().replace(Regex("\\s+"), " ")
    return buildAnnotatedString {
        var index = 0
        var italic = 0
        var bold = 0
        while (index < text.length) {
            val tagEnd = if (text[index] == '<') text.indexOf('>', index) else -1
            if (tagEnd > index) {
                when (text.substring(index + 1, tagEnd).trim().lowercase()) {
                    "i" -> italic++
                    "/i" -> italic = maxOf(0, italic - 1)
                    "b" -> bold++
                    "/b" -> bold = maxOf(0, bold - 1)
                }
                index = tagEnd + 1
                continue
            }
            val style = SpanStyle(
                fontStyle = if (italic > 0) FontStyle.Italic else null,
                fontWeight = if (bold > 0) FontWeight.Bold else null
            )
            withStyle(style) { append(text[index]) }
            index++
        }
    }
}
