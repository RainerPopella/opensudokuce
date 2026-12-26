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


package io.github.opensudokuce.ui.common

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.graphics.takeOrElse
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.isSpecified
import androidx.compose.ui.unit.min

/** Any emoji does: all of them have the same width. */
private const val SAMPLE_EMOJI = "📰"

/** The space an emoji takes in [style] and how far from its start the text after the gap begins. */
private class EmojiMetrics(val size: DpSize, val textStart: Dp)

/** The gap between an icon and its text, as wide as one or two spaces. */
internal enum class IconGap(val spaces: String) { NARROW(" "), WIDE("  ") }

@Composable
private fun rememberEmojiMetrics(style: TextStyle, gap: IconGap = IconGap.WIDE): EmojiMetrics {
    val measurer = rememberTextMeasurer()
    val density = LocalDensity.current
    return remember(measurer, density, style, gap) {
        val measured = measurer.measure("$SAMPLE_EMOJI${gap.spaces}x", style.copy(textDirection = TextDirection.Ltr), softWrap = false)
        with(density) {
            EmojiMetrics(
                size = DpSize(measured.getHorizontalPosition(SAMPLE_EMOJI.length, true).toDp(), measured.size.height.toDp()),
                textStart = measured.getHorizontalPosition(SAMPLE_EMOJI.length + gap.spaces.length, true).toDp()
            )
        }
    }
}

/**
 * A drawn icon that takes as much space as an emoji of the same [fontSize], so it lines up with text and grows with the system font.
 * An icon that is narrower than it is high takes less width.
 */
@Composable
internal fun EmojiSizedIcon(
    icon: ImageVector,
    contentDescription: String?,
    tint: Color,
    fontSize: TextUnit = TextUnit.Unspecified,
    modifier: Modifier = Modifier
) = IconInSpace(icon, contentDescription, tint, rememberEmojiMetrics(LocalTextStyle.current.merge(fontSize = fontSize)).size, modifier)

/** The width of an [EmojiSizedIcon] with this [icon] and [fontSize]. */
@Composable
internal fun emojiSizedIconWidth(icon: ImageVector, fontSize: TextUnit): Dp =
    rememberEmojiMetrics(LocalTextStyle.current.merge(fontSize = fontSize)).size.width * (icon.viewportWidth / icon.viewportHeight)

@Composable
private fun IconInSpace(icon: ImageVector, contentDescription: String?, tint: Color, space: DpSize, modifier: Modifier = Modifier) {
    val widthToHeight = icon.viewportWidth / icon.viewportHeight
    val iconHeight = min(space.width, space.height)
    Box(modifier = modifier.size(space.width * widthToHeight, space.height), contentAlignment = Alignment.Center) {
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            tint = tint,
            modifier = Modifier.size(iconHeight * widthToHeight, iconHeight)
        )
    }
}

/**
 * A text with a drawn icon before its first line. Both have the same color. The icon is only decoration for a screen reader.
 * In a given [width] of the whole label the text gets smaller when one of its words would be broken.
 */
@Composable
internal fun IconLabel(
    icon: ImageVector,
    text: String,
    modifier: Modifier = Modifier,
    color: Color = Color.Unspecified,
    fontSize: TextUnit = TextUnit.Unspecified,
    lineHeight: TextUnit = TextUnit.Unspecified,
    fontWeight: FontWeight? = null,
    textAlign: TextAlign = TextAlign.Unspecified,
    maxLines: Int = Int.MAX_VALUE,
    overflow: TextOverflow = TextOverflow.Clip,
    gap: IconGap = IconGap.NARROW,
    width: Dp = Dp.Unspecified
) {
    val style = LocalTextStyle.current.merge(fontSize = fontSize, lineHeight = lineHeight)
    val contentColor = color.takeOrElse { style.color.takeOrElse { LocalContentColor.current } }
    val metrics = rememberEmojiMetrics(style, gap)
    val scale = if (width.isSpecified) rememberFittingScale(text, style.merge(fontWeight = fontWeight), width - metrics.textStart) else 1f
    Row(modifier) {
        Box(Modifier.width(metrics.textStart)) { IconInSpace(icon, contentDescription = null, tint = contentColor, space = metrics.size) }
        Text(
            text = text,
            // Keeps the first line of a smaller text beside the middle of the icon.
            modifier = if (scale == 1f) Modifier else Modifier.padding(top = metrics.size.height * ((1f - scale) / 2)),
            color = contentColor,
            fontSize = if (scale == 1f) fontSize else style.fontSize * scale,
            lineHeight = lineHeight,
            fontWeight = fontWeight,
            textAlign = textAlign,
            maxLines = maxLines,
            overflow = overflow
        )
    }
}

/** The content of a menu item with a drawn icon. */
@Composable
internal fun MenuItemLabel(icon: ImageVector, text: String, color: Color = Color.Unspecified) = IconLabel(icon, text, color = color, gap = IconGap.WIDE)
