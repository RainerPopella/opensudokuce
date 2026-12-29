/*
 * This file is part of Open Sudoku - an open-source Sudoku game.
 * Copyright (C) 2026 by Open Sudoku authors.
 *
 * This program is free software: you can redistribute it and/or modify it under the terms of the GNU General Public License as published by the
 * Free Software Foundation, either version 3 of the License, or (at your option) any later version.
 *
 * This program is distributed in the hope that it will be useful, but WITHOUT ANY WARRANTY; without even the implied warranty of MERCHANTABILITY or
 * FITNESS FOR A PARTICULAR PURPOSE.  See the GNU General Public License for more details.
 */

package io.github.opensudokuce.ui.control

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathFillType
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.PathParser
import androidx.compose.ui.unit.dp

/**
 * Pixel-accurate vector icons matching Android OpenSudoku drawables.
 */
object SudokuIcons {

    val Undo: ImageVector by lazy {
        ImageVector.Builder(
            name = "ic_undo",
            defaultWidth = 24.dp,
            defaultHeight = 24.dp,
            viewportWidth = 24f,
            viewportHeight = 24f
        ).addPath(
            pathData = PathParser().parsePathString(
                "M12.5,8c-2.65,0 -5.05,0.99 -6.9,2.6L2,7v9h9l-3.62,-3.62c1.39,-1.16 3.16,-1.88 5.12,-1.88 3.54,0 6.55,2.31 7.6,5.5l2.37,-0.78C21.08,11.03 17.15,8 12.5,8z"
            ).toNodes(),
            fill = SolidColor(Color.White)
        ).build()
    }

    val Redo: ImageVector by lazy {
        ImageVector.Builder(
            name = "ic_redo",
            defaultWidth = 24.dp,
            defaultHeight = 24.dp,
            viewportWidth = 24f,
            viewportHeight = 24f
        ).addPath(
            pathData = PathParser().parsePathString(
                "M11.5,8c2.65,0 5.05,0.99 6.9,2.6L22,7v9h-9l3.62,-3.62c-1.39,-1.16 -3.16,-1.88 -5.12,-1.88 -3.54,0 -6.55,2.31 -7.6,5.5l-2.37,-0.78C2.92,11.03 6.85,8 11.5,8z"
            ).toNodes(),
            fill = SolidColor(Color.White)
        ).build()
    }

    val EnterNumber: ImageVector by lazy {
        ImageVector.Builder(
            name = "ic_enter_number",
            defaultWidth = 24.dp,
            defaultHeight = 24.dp,
            viewportWidth = 24f,
            viewportHeight = 24f
        ).addPath(
            pathData = PathParser().parsePathString(
                "M20.4718,0.9858L3.312,0.9858c-1.3483,0 -2.4514,1.1031 -2.4514,2.4514L0.8606,20.597c0,1.3483 1.1031,2.4514 2.4514,2.4514L20.4718,23.0484c1.3483,0 2.4514,-1.1031 2.4514,-2.4514L22.9232,3.4372c0,-1.3483 -1.1031,-2.4514 -2.4514,-2.4514zM20.4718,20.597L3.312,20.597L3.312,3.4372L20.4718,3.4372Z"
            ).toNodes(),
            pathFillType = PathFillType.EvenOdd,
            fill = SolidColor(Color.White)
        ).addPath(
            pathData = PathParser().parsePathString(
                "m13.8043,13.5q-1.0297,1.031 -2.4057,1.031 -1.7587,0 -2.8158,-1.2261 -1.057,-1.2354 -1.057,-3.3253 0,-1.3283 0.565,-2.4336 0.5741,-1.1146 1.5947,-1.7277 1.0206,-0.6223 2.2963,-0.6223 1.3122,0 2.3328,0.6688 1.0206,0.6688 1.5856,1.9227 0.565,1.254 0.5741,2.8702l0,0.9939q0,3.381 -1.6494,5.313 -1.6494,1.932 -4.6747,2.0621L9.5032,19.0359l0,-2.2385l0.5832,-0.0093q3.4354,-0.1579 3.7179,-3.2881zM12.0456,12.4782q0.6379,0 1.0935,-0.3344 0.4647,-0.3344 0.7017,-0.8081l0,-1.1053q0,-1.3654 -0.5103,-2.1178 -0.5103,-0.7524 -1.3669,-0.7524 -0.7928,0 -1.3031,0.7431 -0.5103,0.7338 -0.5103,1.8484 0,1.1053 0.4921,1.8206 0.5012,0.7059 1.4033,0.7059z"
            ).toNodes(),
            fill = SolidColor(Color.White)
        ).build()
    }

    val PrimaryMark: ImageVector by lazy {
        ImageVector.Builder(
            name = "ic_primary_mark",
            defaultWidth = 24.dp,
            defaultHeight = 24.dp,
            viewportWidth = 24f,
            viewportHeight = 24f
        ).addPath(
            pathData = PathParser().parsePathString(
                "M20.4718,0.9858L3.312,0.9858c-1.3483,0 -2.4514,1.1031 -2.4514,2.4514L0.8606,20.597c0,1.3483 1.1031,2.4514 2.4514,2.4514L20.4718,23.0484c1.3483,0 2.4514,-1.1031 2.4514,-2.4514L22.9232,3.4372c0,-1.3483 -1.1031,-2.4514 -2.4514,-2.4514zM20.4718,20.597L3.312,20.597L3.312,3.4372L20.4718,3.4372Z"
            ).toNodes(),
            pathFillType = PathFillType.EvenOdd,
            fill = SolidColor(Color.White)
        ).addPath(
            pathData = PathParser().parsePathString(
                "M6.4831,10.4997L6.4831,14.9997L7.6331,14.9997L7.6331,8.9997L6.7631,8.9997l-1.76,1.27 0.58,0.89z"
            ).toNodes(),
            fill = SolidColor(Color.White)
        ).addPath(
            pathData = PathParser().parsePathString(
                "m11.4631,10.0497c0.5,0 0.81,0.32 0.81,0.72 0,0.37 -0.14,0.64 -0.54,1.06 -0.36,0.38 -1.06,1.08 -2.13,2.15L9.6031,14.9997L13.4931,14.9997L13.4931,14.0097L11.1231,14.0097L11.0931,13.9597c0.68,-0.68 1.15,-1.14 1.4,-1.39 0.61,-0.6 0.92,-1.22 0.92,-1.86 0,-0.24 -0.05,-1.04 -0.91,-1.48C12.0331,8.9997 11.2431,8.8697 10.5531,9.1997c-0.82,0.39 -0.99,1.13 -1,1.15l1.01,0.42c0.1,-0.33 0.38,-0.72 0.9,-0.72z"
            ).toNodes(),
            fill = SolidColor(Color.White)
        ).addPath(
            pathData = PathParser().parsePathString(
                "m16.9831,13.9397c-0.83,0 -0.99,-0.76 -1.02,-0.86l-1.03,0.41c0.45,1.59 2.01,1.51 2.05,1.51 1.2,0 1.68,-0.72 1.76,-0.85 0.32,-0.49 0.36,-1.24 -0.01,-1.76 -0.17,-0.24 -0.4,-0.41 -0.68,-0.52L18.0531,11.7997c0.2,-0.1 0.37,-0.26 0.52,-0.48 0.26,-0.41 0.31,-1.07 -0.02,-1.57C18.4731,9.6397 18.0231,8.9997 16.9331,8.9997 15.6731,8.9997 15.1931,9.8997 15.0831,10.2397l0.99,0.41c0.11,-0.32 0.35,-0.64 0.85,-0.64 0.44,0 0.75,0.26 0.75,0.65 0,0.58 -0.55,0.72 -0.88,0.72h-0.46v1h0.5c0.56,0 1.04,0.24 1.04,0.79 0,0.49 -0.48,0.77 -0.89,0.77z"
            ).toNodes(),
            fill = SolidColor(Color.White)
        ).build()
    }

    val SecondaryMark: ImageVector by lazy {
        ImageVector.Builder(
            name = "ic_secondary_mark",
            defaultWidth = 24.dp,
            defaultHeight = 24.dp,
            viewportWidth = 24f,
            viewportHeight = 24f
        ).addPath(
            pathData = PathParser().parsePathString(
                "M20.4718,0.9858L3.312,0.9858c-1.3483,0 -2.4514,1.1031 -2.4514,2.4514L0.8606,20.597c0,1.3483 1.1031,2.4514 2.4514,2.4514L20.4718,23.0484c1.3483,0 2.4514,-1.1031 2.4514,-2.4514L22.9232,3.4372c0,-1.3483 -1.1031,-2.4514 -2.4514,-2.4514zM20.4718,20.597L3.312,20.597L3.312,3.4372L20.4718,3.4372Z"
            ).toNodes(),
            pathFillType = PathFillType.EvenOdd,
            fill = SolidColor(Color.White)
        ).addPath(
            pathData = PathParser().parsePathString(
                "M6.4831,6.1438L6.4831,10.6438L7.6331,10.6438L7.6331,4.6438L6.7631,4.6438l-1.76,1.27 0.58,0.89z"
            ).toNodes(),
            fill = SolidColor(Color.White)
        ).addPath(
            pathData = PathParser().parsePathString(
                "m11.4631,5.6938c0.5,0 0.81,0.32 0.81,0.72 0,0.37 -0.14,0.64 -0.54,1.06 -0.36,0.38 -1.06,1.08 -2.13,2.15L9.6031,10.6438L13.4931,10.6438L13.4931,9.6538L11.1231,9.6538L11.0931,9.6038c0.68,-0.68 1.15,-1.14 1.4,-1.39 0.61,-0.6 0.92,-1.22 0.92,-1.86 0,-0.24 -0.05,-1.04 -0.91,-1.48C12.0331,4.6438 11.2431,4.5138 10.5531,4.8438c-0.82,0.39 -0.99,1.13 -1,1.15l1.01,0.42c0.1,-0.33 0.38,-0.72 0.9,-0.72z"
            ).toNodes(),
            fill = SolidColor(Color.White)
        ).addPath(
            pathData = PathParser().parsePathString(
                "m16.9831,9.5838c-0.83,0 -0.99,-0.76 -1.02,-0.86l-1.03,0.41c0.45,1.59 2.01,1.51 2.05,1.51 1.2,0 1.68,-0.72 1.76,-0.85 0.32,-0.49 0.36,-1.24 -0.01,-1.76 -0.17,-0.24 -0.4,-0.41 -0.68,-0.52L18.0531,7.4438c0.2,-0.1 0.37,-0.26 0.52,-0.48 0.26,-0.41 0.31,-1.07 -0.02,-1.57C18.4731,5.2838 18.0231,4.6438 16.9331,4.6438 15.6731,4.6438 15.1931,5.5438 15.0831,5.8838l0.99,0.41c0.11,-0.32 0.35,-0.64 0.85,-0.64 0.44,0 0.75,0.26 0.75,0.65 0,0.58 -0.55,0.72 -0.88,0.72h-0.46v1h0.5c0.56,0 1.04,0.24 1.04,0.79 0,0.49 -0.48,0.77 -0.89,0.77z"
            ).toNodes(),
            fill = SolidColor(Color.White)
        ).build()
    }

    val Eraser: ImageVector by lazy {
        ImageVector.Builder(
            name = "ic_eraser",
            defaultWidth = 24.dp,
            defaultHeight = 24.dp,
            viewportWidth = 960f,
            viewportHeight = 960f
        ).addPath(
            pathData = PathParser().parsePathString(
                "M690,720L880,720L880,800L610,800L690,720ZM190,800L105,715Q82,692 81.5,658Q81,624 104,600L544,144Q567,120 600.5,120Q634,120 657,143L856,342Q879,365 879,399Q879,433 856,456L520,800L190,800ZM486,720L800,398Q800,398 800,398Q800,398 800,398L602,200Q602,200 602,200Q602,200 602,200L160,656Q160,656 160,656Q160,656 160,656L224,720L486,720ZM480,480L480,480L480,480Q480,480 480,480Q480,480 480,480L480,480Q480,480 480,480L480,480Q480,480 480,480L480,480Q480,480 480,480L480,480Z"
            ).toNodes(),
            fill = SolidColor(Color.White)
        ).build()
    }

    /** The cell coloring: nine dots of different hues in a frame of [frameColor]. */
    fun backgroundColorVector(frameColor: Color): ImageVector {
        val icon = ImageVector.Builder(
            name = "ic_cell_coloring",
            defaultWidth = 24.dp,
            defaultHeight = 24.dp,
            viewportWidth = 24f,
            viewportHeight = 24f
        )
        val centers = listOf(7, 12, 17)
        val dots = centers.flatMap { y -> centers.map { x -> x to y } }
        dots.forEachIndexed { index, (x, y) ->
            icon.addPath(
                pathData = PathParser().parsePathString(circle(x, y, 2)).toNodes(),
                fill = SolidColor(Color.hsv(hue = index * 360f / dots.size, saturation = 0.8f, value = 0.9f))
            )
        }
        return icon.addPath(
            pathData = PathParser().parsePathString("M4,2H20A2,2 0 0 1 22,4V20A2,2 0 0 1 20,22H4A2,2 0 0 1 2,20V4A2,2 0 0 1 4,2Z").toNodes(),
            stroke = SolidColor(frameColor),
            strokeLineWidth = 2f
        ).build()
    }

    val Check: ImageVector by lazy { simpleIcon("ic_check", "M9,16.17L4.83,12l-1.42,1.41L9,19 21,7l-1.41,-1.41z") }

    val Save: ImageVector by lazy {
        simpleIcon(
            "ic_save",
            "M17,3L5,3c-1.11,0 -2,0.9 -2,2v14c0,1.1 0.89,2 2,2h14c1.1,0 2,-0.9 2,-2L21,7l-4,-4zM12,19c-1.66,0 -3,-1.34 -3,-3s1.34,-3 3,-3 3,1.34 3,3 -1.34,3 -3,3zM15,9L5,9L5,5h10v4z"
        )
    }

    /** The app settings: a gear with eight teeth. Teeth and gaps are arcs of the same radius that touch each other, between circles of radius 7 and 9. */
    val Settings: ImageVector by lazy {
        outlineIcon(
            "ic_settings",
            "M10.33,4.33A1.71,1.71 0 0 1 13.67,4.33A1.71,1.71 0 0 0 16.24,5.40A1.71,1.71 0 0 1 18.60,7.76A1.71,1.71 0 0 0 19.67,10.33" +
                "A1.71,1.71 0 0 1 19.67,13.67A1.71,1.71 0 0 0 18.60,16.24A1.71,1.71 0 0 1 16.24,18.60A1.71,1.71 0 0 0 13.67,19.67" +
                "A1.71,1.71 0 0 1 10.33,19.67A1.71,1.71 0 0 0 7.76,18.60A1.71,1.71 0 0 1 5.40,16.24A1.71,1.71 0 0 0 4.33,13.67" +
                "A1.71,1.71 0 0 1 4.33,10.33A1.71,1.71 0 0 0 5.40,7.76A1.71,1.71 0 0 1 7.76,5.40A1.71,1.71 0 0 0 10.33,4.33Z" +
                circle(12, 12, 3)
        )
    }

    /** The filters of the random puzzle: three horizontal sliders. */
    val Filters: ImageVector by lazy {
        outlineIcon(
            "ic_filters",
            "M4,6H12M16,6H20" + circle(14, 6, 2) +
                "M4,12H6M10,12H20" + circle(8, 12, 2) +
                "M4,18H15M19,18H20" + circle(17, 18, 2)
        )
    }

    /** A light bulb. */
    val Hint: ImageVector by lazy { outlineIcon("ic_hint", "M9,17C9,14.5 6,13 6,9A6,6 0 0 1 18,9C18,13 15,14.5 15,17ZM10,21H14") }

    /** Marks favorites only: [StarFilled] for a puzzle that is one, this outline for one that can become one. */
    val Star: ImageVector by lazy { outlineIcon("ic_star", STAR_PATH) }

    val StarFilled: ImageVector by lazy { outlineIcon("ic_star_filled", STAR_PATH, isFilled = true) }

    /** Bars of growing height for the difficulty rating. */
    val Difficulty: ImageVector by lazy { outlineIcon("ic_difficulty", "M5,20V15M12,20V10M19,20V4", strokeWidth = 3f) }

    val Info: ImageVector by lazy { outlineIcon("ic_info", circle(12, 12, 9) + "M12,11V16M12,8h.01") }

    val Help: ImageVector by lazy { outlineIcon("ic_help", circle(12, 12, 9) + "M9.5,9.5A2.5,2.5 0 1 1 12,12V13.5M12,16.5h.01") }

    /** A newspaper. */
    val News: ImageVector by lazy { outlineIcon("ic_news", "M4,5H16V19H6A2,2 0 0 1 4,17ZM16,9H20V17A2,2 0 0 1 18,19H6M8,9H12M8,13H12") }

    /** A magnifying glass. */
    val Search: ImageVector by lazy { outlineIcon("ic_search", circle(11, 11, 7) + "M16,16L21,21") }

    val Eye: ImageVector by lazy { outlineIcon("ic_eye", "M2.5,12C6,6 18,6 21.5,12C18,18 6,18 2.5,12Z" + circle(12, 12, 3)) }

    val Pencil: ImageVector by lazy { outlineIcon("ic_pencil", "M4,20L5,15L16,4L20,8L9,19ZM13.5,6.5L17.5,10.5") }

    /** A page with two lines of text. */
    val Note: ImageVector by lazy {
        outlineIcon(
            "ic_note",
            "M14,3H7A2,2 0 0 0 5,5V19A2,2 0 0 0 7,21H17A2,2 0 0 0 19,19V8ZM14,3V8H19M9,12.5H15M9,16.5H13"
        )
    }

    /** Nine dots, like all pencil marks of a cell. */
    val AllMarks: ImageVector by lazy {
        outlineIcon(
            "ic_all_marks",
            "M5,5h.01M5,12h.01M5,19h.01M12,5h.01M12,12h.01M12,19h.01M19,5h.01M19,12h.01M19,19h.01",
            strokeWidth = 3f
        )
    }

    val Bookmark: ImageVector by lazy { outlineIcon("ic_bookmark", "M7,4H17V20L12,16L7,20Z") }

    /** An arrow that turns back. */
    val BackToCheckpoint: ImageVector by lazy { outlineIcon("ic_back_to_checkpoint", "M9,5L4,10L9,15M4,10H14.5A5,5 0 0 1 14.5,20H10") }

    val Rewind: ImageVector by lazy { outlineIcon("ic_rewind", "M11,6L4,12L11,18ZM20,6L13,12L20,18Z") }

    val Target: ImageVector by lazy { outlineIcon("ic_target", circle(12, 12, 9) + circle(12, 12, 4) + "M12,12h.01") }

    /** The solver. */
    val Bolt: ImageVector by lazy { outlineIcon("ic_bolt", "M13,3L5,14H12L11,21L19,10H12Z") }

    val Restart: ImageVector by lazy { outlineIcon("ic_restart", "M4,12A8,8 0 1 0 6.34,6.34L4,8.6M4,4V8.6H8.6") }

    val SoundOn: ImageVector by lazy { outlineIcon("ic_sound_on", "M11,5L7,9H3V15H7L11,19ZM15,9A4.24,4.24 0 0 1 15,15M18,6A8.5,8.5 0 0 1 18,18") }

    val SoundOff: ImageVector by lazy { outlineIcon("ic_sound_off", "M11,5L7,9H3V15H7L11,19ZM16,9.5L21,14.5M21,9.5L16,14.5") }

    val Copy: ImageVector by lazy {
        outlineIcon(
            "ic_copy",
            "M11,9H18A2,2 0 0 1 20,11V18A2,2 0 0 1 18,20H11A2,2 0 0 1 9,18V11A2,2 0 0 1 11,9ZM15,5A1,1 0 0 0 14,4H6" +
                "A2,2 0 0 0 4,6V14A1,1 0 0 0 5,15"
        )
    }

    /** A clipboard with an arrow into it. */
    val Paste: ImageVector by lazy {
        outlineIcon(
            "ic_paste",
            "M9,5H7A2,2 0 0 0 5,7V19A2,2 0 0 0 7,21H17A2,2 0 0 0 19,19V7A2,2 0 0 0 17,5H15M9,3H15V7H9ZM12,11V17M9.5,14.5L12,17L14.5,14.5"
        )
    }

    /** An arrow out of a tray. */
    val Export: ImageVector by lazy { outlineIcon("ic_export", "M4,15V19A1,1 0 0 0 5,20H19A1,1 0 0 0 20,19V15M12,15V4M7.5,8.5L12,4L16.5,8.5") }

    /** An arrow into a tray. */
    val Import: ImageVector by lazy { outlineIcon("ic_import", "M4,15V19A1,1 0 0 0 5,20H19A1,1 0 0 0 20,19V15M12,4V15M7.5,10.5L12,15L16.5,10.5") }

    /** Curly brackets. */
    val Json: ImageVector by lazy {
        outlineIcon(
            "ic_json",
            "M9,4C5.5,4 8,11.5 4,12C8,12.5 5.5,20 9,20M15,4C18.5,4 16,11.5 20,12C16,12.5 18.5,20 15,20"
        )
    }

    /** A floppy disk drawn with lines. [Save] is the filled one. */
    val Disk: ImageVector by lazy {
        outlineIcon(
            "ic_disk",
            "M5,4H16L20,8V19A1,1 0 0 1 19,20H5A1,1 0 0 1 4,19V5A1,1 0 0 1 5,4ZM8,4V9H15V4M8,20V14H16V20"
        )
    }

    val Camera: ImageVector by lazy {
        outlineIcon(
            "ic_camera",
            "M4,8H7.5L9.5,5H14.5L16.5,8H20A1,1 0 0 1 21,9V18A1,1 0 0 1 20,19H4A1,1 0 0 1 3,18V9A1,1 0 0 1 4,8Z" + circle(12, 13, 3)
        )
    }

    /** A trash can. */
    val Delete: ImageVector by lazy { outlineIcon("ic_delete", "M4,7H20M9,7V4H15V7M6,7L7,20H17L18,7M10,11V16M14,11V16") }

    val Dice: ImageVector by lazy {
        outlineIcon(
            "ic_dice",
            "M6,4H18A2,2 0 0 1 20,6V18A2,2 0 0 1 18,20H6A2,2 0 0 1 4,18V6A2,2 0 0 1 6,4ZM8.5,8.5h.01M15.5,8.5h.01" +
                "M12,12h.01M8.5,15.5h.01M15.5,15.5h.01"
        )
    }

    val Folder: ImageVector by lazy { outlineIcon("ic_folder", "M3,6A1,1 0 0 1 4,5H9L11.5,8H20A1,1 0 0 1 21,9V18A1,1 0 0 1 20,19H4A1,1 0 0 1 3,18Z") }

    /** Layers lying on each other: the puzzles of all folders. */
    val Layers: ImageVector by lazy { outlineIcon("ic_layers", "M12,3.5L21,8L12,12.5L3,8ZM3,12L12,16.5L21,12M3,16L12,20.5L21,16") }

    val File: ImageVector by lazy { outlineIcon("ic_file", "M14,3H7A2,2 0 0 0 5,5V19A2,2 0 0 0 7,21H17A2,2 0 0 0 19,19V8ZM14,3V8H19") }

    val Globe: ImageVector by lazy { outlineIcon("ic_globe", circle(12, 12, 9) + "M3,12H21M12,3C7,8 7,16 12,21C17,16 17,8 12,3") }

    /** A storage box. */
    val Archive: ImageVector by lazy { outlineIcon("ic_archive", "M3,4H21V8H3ZM5,8V20H19V8M10,12H14") }

    val PuzzlePiece: ImageVector by lazy { outlineIcon("ic_puzzle_piece", "M4,8H8A2.7,2.7 0 1 1 13,8H17V12A2.7,2.7 0 1 1 17,17V20H4Z") }

    val Lock: ImageVector by lazy {
        outlineIcon(
            "ic_lock",
            "M6,11H18A1,1 0 0 1 19,12V19A1,1 0 0 1 18,20H6A1,1 0 0 1 5,19V12A1,1 0 0 1 6,11ZM8,11V8A4,4 0 0 1 16,8V11"
        )
    }

    /** A stopwatch. */
    val Timer: ImageVector by lazy { outlineIcon("ic_timer", circle(12, 14, 7) + "M12,10.5V14L14.5,15.5M10,3H14M12,3V7") }

    val Pause: ImageVector by lazy { outlineIcon("ic_pause", "M6,5H10V19H6ZM14,5H18V19H14Z") }

    val Play: ImageVector by lazy { outlineIcon("ic_play", "M7,4L19,12L7,20Z") }

    val CheckCircle: ImageVector by lazy { outlineIcon("ic_check_circle", circle(12, 12, 9) + "M8,12.5L11,15.5L16.5,9.5") }

    val CrossCircle: ImageVector by lazy { outlineIcon("ic_cross_circle", circle(12, 12, 9) + "M9,9L15,15M15,9L9,15") }

    val Warning: ImageVector by lazy { outlineIcon("ic_warning", "M12,4L21.5,20H2.5ZM12,10V14M12,17h.01") }

    /** A crossed-out circle. */
    val Prohibited: ImageVector by lazy { outlineIcon("ic_prohibited", circle(12, 12, 9) + "M5.64,5.64L18.36,18.36") }

    val Backspace: ImageVector by lazy {
        outlineIcon(
            "ic_backspace",
            "M8,5H20A1,1 0 0 1 21,6V18A1,1 0 0 1 20,19H8L2.5,12ZM11,9.5L16,14.5M16,9.5L11,14.5"
        )
    }

    /** The December challenge. */
    val Tree: ImageVector by lazy { outlineIcon("ic_tree", "M12,3L7,9H9.5L5,16H19L14.5,9H17ZM12,16V21") }

    /** Points to the start of the line, so in right-to-left languages to the right. */
    val Back: ImageVector by lazy { outlineIcon("ic_back", "M20,12H4M11,5L4,12L11,19", isMirroredInRtl = true) }

    /** An arrow to a line, as on a Tab key. Not mirrored in right-to-left languages, because the board is not mirrored either. */
    val MoveRight: ImageVector by lazy { outlineIcon("ic_move_right", "M3,12H16M10.5,6.5L16,12L10.5,17.5M20,5V19") }

    val Sort: ImageVector by lazy { outlineIcon("ic_sort", "M8,19V5M4.5,8.5L8,5L11.5,8.5M16,5V19M12.5,15.5L16,19L19.5,15.5") }

    val Add: ImageVector by lazy { outlineIcon("ic_add", "M12,5V19M5,12H19") }

    val Close: ImageVector by lazy { outlineIcon("ic_close", "M6,6L18,18M18,6L6,18") }

    /** An arrow out to a web page, at the end of the line. In right-to-left languages it points up and to the left. */
    val OpenLink: ImageVector by lazy { outlineIcon("ic_open_link", "M7,17L17,7M9,7H17V15", isMirroredInRtl = true) }

    /** The overflow menu: three dots. It is narrower than the other icons, so that it takes little space in a top bar. */
    val More: ImageVector by lazy { outlineIcon("ic_more", "M5,5h.01M5,12h.01M5,19h.01", viewportWidth = 10f, strokeWidth = 3f) }

    private const val STAR_PATH = "M12,3L14.7,8.6L20.8,9.4L16.3,13.7L17.4,19.8L12,16.8L6.6,19.8L7.7,13.7L3.2,9.4L9.3,8.6Z"

    private fun circle(x: Int, y: Int, radius: Int) =
        "M${x - radius},${y}A$radius,$radius 0 1 0 ${x + radius},${y}A$radius,$radius 0 1 0 ${x - radius},${y}Z"

    private fun outlineIcon(
        name: String,
        path: String,
        viewportWidth: Float = 24f,
        strokeWidth: Float = 2f,
        isFilled: Boolean = false,
        isMirroredInRtl: Boolean = false
    ): ImageVector =
        ImageVector.Builder(
            name = name,
            defaultWidth = viewportWidth.dp,
            defaultHeight = 24.dp,
            viewportWidth = viewportWidth,
            viewportHeight = 24f,
            autoMirror = isMirroredInRtl
        ).addPath(
            pathData = PathParser().parsePathString(path).toNodes(),
            fill = if (isFilled) SolidColor(Color.White) else null,
            stroke = SolidColor(Color.White),
            strokeLineWidth = strokeWidth,
            strokeLineCap = StrokeCap.Round,
            strokeLineJoin = StrokeJoin.Round
        ).build()

    private fun simpleIcon(name: String, path: String): ImageVector =
        ImageVector.Builder(
            name = name,
            defaultWidth = 24.dp,
            defaultHeight = 24.dp,
            viewportWidth = 24f,
            viewportHeight = 24f
        ).addPath(
            pathData = PathParser().parsePathString(path).toNodes(),
            fill = SolidColor(Color.White)
        ).build()
}
