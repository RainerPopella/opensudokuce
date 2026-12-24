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

    fun backgroundColorVector(frameColor: Color): ImageVector {
        return ImageVector.Builder(
            name = "ic_background_color",
            defaultWidth = 24.dp,
            defaultHeight = 24.dp,
            viewportWidth = 24f,
            viewportHeight = 24f
        ).addPath(
            pathData = PathParser().parsePathString("M5,5h4v4h-4z").toNodes(),
            fill = SolidColor(Color(0xFFF44336))
        ).addPath(
            pathData = PathParser().parsePathString("M10,5h4v4h-4z").toNodes(),
            fill = SolidColor(Color(0xFFFF9800))
        ).addPath(
            pathData = PathParser().parsePathString("M15,5h4v4h-4z").toNodes(),
            fill = SolidColor(Color(0xFFFFEB3B))
        ).addPath(
            pathData = PathParser().parsePathString("M5,10h4v4h-4z").toNodes(),
            fill = SolidColor(Color(0xFF4CAF50))
        ).addPath(
            pathData = PathParser().parsePathString("M10,10h4v4h-4z").toNodes(),
            fill = SolidColor(Color(0xFF2196F3))
        ).addPath(
            pathData = PathParser().parsePathString("M15,10h4v4h-4z").toNodes(),
            fill = SolidColor(Color(0xFF9C27B0))
        ).addPath(
            pathData = PathParser().parsePathString("M5,15h4v4h-4z").toNodes(),
            fill = SolidColor(Color(0xFF00BCD4))
        ).addPath(
            pathData = PathParser().parsePathString("M10,15h4v4h-4z").toNodes(),
            fill = SolidColor(Color(0xFFFF5722))
        ).addPath(
            pathData = PathParser().parsePathString("M15,15h4v4h-4z").toNodes(),
            fill = SolidColor(Color(0xFF9E9E9E))
        ).addPath(
            pathData = PathParser().parsePathString(
                "M20.4718,0.9858L3.312,0.9858c-1.3483,0 -2.4514,1.1031 -2.4514,2.4514L0.8606,20.597c0,1.3483 1.1031,2.4514 2.4514,2.4514L20.4718,23.0484c1.3483,0 2.4514,-1.1031 2.4514,-2.4514L22.9232,3.4372c0,-1.3483 -1.1031,-2.4514 -2.4514,-2.4514zM20.4718,20.597L3.312,20.597L3.312,3.4372L20.4718,3.4372Z"
            ).toNodes(),
            pathFillType = PathFillType.EvenOdd,
            fill = SolidColor(frameColor)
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

    private fun circle(x: Int, y: Int, radius: Int) =
        "M${x - radius},${y}A$radius,$radius 0 1 0 ${x + radius},${y}A$radius,$radius 0 1 0 ${x - radius},${y}Z"

    private fun outlineIcon(name: String, path: String): ImageVector =
        ImageVector.Builder(
            name = name,
            defaultWidth = 24.dp,
            defaultHeight = 24.dp,
            viewportWidth = 24f,
            viewportHeight = 24f
        ).addPath(
            pathData = PathParser().parsePathString(path).toNodes(),
            stroke = SolidColor(Color.White),
            strokeLineWidth = 2f,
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
