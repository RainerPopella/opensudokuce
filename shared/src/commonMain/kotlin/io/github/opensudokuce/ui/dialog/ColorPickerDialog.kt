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
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import io.github.opensudokuce.ui.common.BasicAlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.opensudokuce.ui.theme.LocalSudokuColors
import io.github.opensudokuce.ui.theme.colorOnBackground
import io.github.opensudokuce.ui.theme.hslToColor
import io.github.opensudokuce.ui.theme.parseHexColor
import io.github.opensudokuce.ui.theme.toHex
import io.github.opensudokuce.ui.theme.toHsl
import kotlin.math.roundToInt
import opensudoku.shared.generated.resources.Res
import org.jetbrains.compose.resources.stringResource
import opensudoku.shared.generated.resources.cancel
import opensudoku.shared.generated.resources.hex_code
import opensudoku.shared.generated.resources.new
import opensudoku.shared.generated.resources.ok
import opensudoku.shared.generated.resources.original
import opensudoku.shared.generated.resources.presets
import opensudoku.shared.generated.resources.reset
import opensudoku.shared.generated.resources.hue_value
import opensudoku.shared.generated.resources.lightness_percent
import opensudoku.shared.generated.resources.opacity_percent
import opensudoku.shared.generated.resources.saturation_percent
import opensudoku.shared.generated.resources.select_color
import io.github.opensudokuce.ui.common.verticalScrollWithIndicator
import io.github.opensudokuce.ui.tv.remoteInitialFocus
import io.github.opensudokuce.ui.tv.remoteTextField
import io.github.opensudokuce.ui.tv.remoteVerticalExit

internal const val ORIGINAL_COLOR_TAG = "originalColor"
internal const val NEW_COLOR_TAG = "newColor"
internal const val SLIDER_BAR_TAG = "sliderBar"
internal const val SLIDER_HANDLE_TAG = "sliderHandle"

private val PRESET_COLORS = listOf(
    Color(0xFF000000), // Black
    Color(0xFF424242), // Dark Gray
    Color(0xFF9E9E9E), // Gray
    Color(0xFFFFFFFF), // White
    Color(0xFFF44336), // Red
    Color(0xFFE91E63), // Pink
    Color(0xFF9C27B0), // Purple
    Color(0xFF3F51B5), // Indigo
    Color(0xFF2196F3), // Blue
    Color(0xFF00BCD4), // Cyan
    Color(0xFF009688), // Teal
    Color(0xFF4CAF50), // Green
    Color(0xFFFFEB3B), // Yellow
    Color(0xFFFF9800), // Orange
    Color(0xFF795548), // Brown
    Color(0xFF607D8B)  // Blue Gray
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ColorPickerDialog(
    title: String? = null,
    initialColor: Color,
    allowAlpha: Boolean = true,
    onColorSelected: (Color) -> Unit,
    onDismiss: () -> Unit
) {
    val sudokuColors = LocalSudokuColors.current

    val initialHsl = remember(initialColor) { initialColor.toHsl() }
    val initialAlpha = if (allowAlpha) initialColor.alpha else 1f
    var hue by remember { mutableFloatStateOf(initialHsl.hue) }
    var saturation by remember { mutableFloatStateOf(initialHsl.saturation) }
    var lightness by remember { mutableFloatStateOf(initialHsl.lightness) }
    var alpha by remember { mutableFloatStateOf(initialAlpha) }

    val currentColor = remember(hue, saturation, lightness, alpha) {
        hslToColor(hue, saturation, lightness, alpha)
    }

    var hexText by remember(currentColor) {
        mutableStateOf(currentColor.toHex(includeAlpha = allowAlpha))
    }
    var isHexError by remember { mutableStateOf(false) }

    BasicAlertDialog(
        onDismissRequest = onDismiss
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(16.dp))
                .background(sudokuColors.surface)
                .padding(20.dp)
                .verticalScrollWithIndicator()
        ) {
            Text(
                text = title ?: stringResource(Res.string.select_color),
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold,
                color = sudokuColors.uiText
            )

            Spacer(modifier = Modifier.height(14.dp))

            // Swatch comparison: Previous vs New
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .border(1.dp, sudokuColors.gridLine, RoundedCornerShape(8.dp)),
                verticalAlignment = Alignment.CenterVertically
            ) {
                ComparedColor(
                    label = stringResource(Res.string.original),
                    color = initialColor,
                    modifier = Modifier.weight(1f).testTag(ORIGINAL_COLOR_TAG)
                )
                ComparedColor(
                    label = stringResource(Res.string.new),
                    color = currentColor,
                    modifier = Modifier.weight(1f).testTag(NEW_COLOR_TAG)
                )
            }

            Spacer(modifier = Modifier.height(14.dp))

            // Hex Input
            OutlinedTextField(
                value = hexText,
                onValueChange = { input ->
                    hexText = input
                    val parsed = parseHexColor(input)
                    if (parsed != null) {
                        isHexError = false
                        val parsedHsl = parsed.toHsl()
                        hue = parsedHsl.hue
                        saturation = parsedHsl.saturation
                        lightness = parsedHsl.lightness
                        if (allowAlpha) alpha = parsed.alpha
                    } else {
                        isHexError = input.isNotEmpty()
                    }
                },
                label = { Text(stringResource(Res.string.hex_code)) },
                isError = isHexError,
                singleLine = true,
                textStyle = androidx.compose.ui.text.TextStyle(
                    fontFamily = FontFamily.Monospace,
                    fontSize = 14.sp
                ),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = sudokuColors.activeModeBackground,
                    unfocusedBorderColor = sudokuColors.gridLine,
                    focusedTextColor = sudokuColors.uiText,
                    unfocusedTextColor = sudokuColors.uiText
                ),
                modifier = Modifier.fillMaxWidth().remoteTextField()
            )

            Spacer(modifier = Modifier.height(14.dp))

            // Hue Slider
            ColorSlider(
                label = stringResource(Res.string.hue_value, hue.roundToInt()),
                value = hue,
                onValueChange = {
                    hue = it
                    hexText = hslToColor(hue, saturation, lightness, alpha).toHex(allowAlpha)
                    isHexError = false
                },
                valueRange = 0f..360f,
                modifier = Modifier.remoteInitialFocus(),
                trackColors = listOf(
                    Color.Red, Color.Yellow, Color.Green,
                    Color.Cyan, Color.Blue, Color.Magenta, Color.Red
                )
            )

            // Saturation Slider
            ColorSlider(
                label = stringResource(Res.string.saturation_percent, (saturation * 100f).roundToInt()),
                value = saturation,
                onValueChange = {
                    saturation = it
                    hexText = hslToColor(hue, saturation, lightness, alpha).toHex(allowAlpha)
                    isHexError = false
                },
                valueRange = 0f..1f,
                trackColors = listOf(
                    hslToColor(hue, 0f, lightness),
                    hslToColor(hue, 1f, lightness)
                )
            )

            // Lightness Slider
            ColorSlider(
                label = stringResource(Res.string.lightness_percent, (lightness * 100f).roundToInt()),
                value = lightness,
                onValueChange = {
                    lightness = it
                    hexText = hslToColor(hue, saturation, lightness, alpha).toHex(allowAlpha)
                    isHexError = false
                },
                valueRange = 0f..1f,
                trackColors = listOf(
                    Color.Black,
                    hslToColor(hue, saturation, 0.5f),
                    Color.White
                )
            )

            // Alpha Slider (if enabled)
            if (allowAlpha) {
                ColorSlider(
                    label = stringResource(Res.string.opacity_percent, (alpha * 100f).roundToInt()),
                    value = alpha,
                    onValueChange = {
                        alpha = it
                        hexText = hslToColor(hue, saturation, lightness, alpha).toHex(allowAlpha)
                        isHexError = false
                    },
                    valueRange = 0f..1f,
                    trackColors = listOf(
                        currentColor.copy(alpha = 0f),
                        currentColor.copy(alpha = 1f)
                    )
                )
            }

            Spacer(modifier = Modifier.height(10.dp))

            // Preset Swatches
            Text(
                text = stringResource(Res.string.presets),
                fontSize = 12.sp,
                fontWeight = FontWeight.SemiBold,
                color = sudokuColors.uiTextSecondary
            )
            Spacer(modifier = Modifier.height(6.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                PRESET_COLORS.take(8).forEach { preset ->
                    PresetColorChip(preset = preset) {
                        val hsl = preset.toHsl()
                        hue = hsl.hue
                        saturation = hsl.saturation
                        lightness = hsl.lightness
                        if (allowAlpha) alpha = preset.alpha
                        hexText = preset.toHex(allowAlpha)
                        isHexError = false
                    }
                }
            }
            Spacer(modifier = Modifier.height(6.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                PRESET_COLORS.drop(8).take(8).forEach { preset ->
                    PresetColorChip(preset = preset) {
                        val hsl = preset.toHsl()
                        hue = hsl.hue
                        saturation = hsl.saturation
                        lightness = hsl.lightness
                        if (allowAlpha) alpha = preset.alpha
                        hexText = preset.toHex(allowAlpha)
                        isHexError = false
                    }
                }
            }

            Spacer(modifier = Modifier.height(18.dp))

            // Action buttons: Reset at the start, the others at the end, or below it if a long translation needs the room.
            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                TextButton(
                    onClick = {
                        hue = initialHsl.hue
                        saturation = initialHsl.saturation
                        lightness = initialHsl.lightness
                        alpha = initialAlpha
                        hexText = hslToColor(hue, saturation, lightness, alpha).toHex(allowAlpha)
                        isHexError = false
                    }
                ) {
                    Text(
                        text = stringResource(Res.string.reset),
                        color = sudokuColors.activeModeBackground,
                        fontWeight = FontWeight.SemiBold
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    TextButton(onClick = onDismiss) {
                        Text(
                            text = stringResource(Res.string.cancel),
                            color = sudokuColors.activeModeBackground,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                    TextButton(
                        onClick = {
                            onColorSelected(currentColor)
                            onDismiss()
                        }
                    ) {
                        Text(
                            text = stringResource(Res.string.ok),
                            color = sudokuColors.activeModeBackground,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }
    }
}

/** One half of the bar that compares the original color with the new one. */
@Composable
private fun ComparedColor(label: String, color: Color, modifier: Modifier = Modifier) {
    Box(
        modifier = modifier
            .fillMaxHeight()
            .background(color),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            fontSize = 12.sp,
            fontWeight = FontWeight.SemiBold,
            // A translucent color is seen mixed with the dialog background.
            color = colorOnBackground(color.compositeOver(LocalSudokuColors.current.surface))
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ColorSlider(
    label: String,
    value: Float,
    onValueChange: (Float) -> Unit,
    valueRange: ClosedFloatingPointRange<Float>,
    trackColors: List<Color>,
    modifier: Modifier = Modifier
) {
    val sudokuColors = LocalSudokuColors.current
    val interactionSource = remember { MutableInteractionSource() }
    // The slider is mirrored in right-to-left languages, a gradient is not.
    val isMirrored = LocalLayoutDirection.current == LayoutDirection.Rtl

    Column(modifier = Modifier.fillMaxWidth().padding(vertical = 2.dp)) {
        Text(
            text = label,
            fontSize = 12.sp,
            fontWeight = FontWeight.Medium,
            color = sudokuColors.uiText
        )
        Slider(
            value = value,
            onValueChange = onValueChange,
            valueRange = valueRange,
            interactionSource = interactionSource,
            thumb = {
                Box(modifier = Modifier.fillMaxHeight(), contentAlignment = Alignment.Center) {
                    // The gap in the bar keeps the handle visible on a similar color.
                    Box(
                        modifier = Modifier
                            .size(width = 8.dp, height = 28.dp)
                            .background(sudokuColors.surface)
                            .testTag(SLIDER_HANDLE_TAG),
                        contentAlignment = Alignment.Center
                    ) {
                        SliderDefaults.Thumb(
                            interactionSource = interactionSource,
                            colors = SliderDefaults.colors(thumbColor = sudokuColors.activeModeBackground)
                        )
                    }
                }
            },
            track = {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(18.dp)
                        .clip(RoundedCornerShape(9.dp))
                        .background(Brush.horizontalGradient(if (isMirrored) trackColors.reversed() else trackColors))
                        .testTag(SLIDER_BAR_TAG)
                )
            },
            modifier = modifier
                .fillMaxWidth()
                .height(40.dp)
                .remoteVerticalExit()
        )
    }
}

@Composable
private fun PresetColorChip(
    preset: Color,
    onClick: () -> Unit
) {
    Box(
        modifier = Modifier
            .size(26.dp)
            .clip(CircleShape)
            .background(preset)
            .border(1.dp, Color.Gray.copy(alpha = 0.5f), CircleShape)
            .clickable(onClick = onClick)
    )
}
