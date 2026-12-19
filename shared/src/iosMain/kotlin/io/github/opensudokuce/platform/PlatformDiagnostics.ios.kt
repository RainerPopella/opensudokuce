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

package io.github.opensudokuce.platform

import platform.Foundation.NSProcessInfo
import platform.UIKit.UIDevice

actual fun getPlatformDiagnosticInfo(): String {
    val device = UIDevice.currentDevice
    val processInfo = NSProcessInfo.processInfo
    val memMb = (processInfo.physicalMemory / (1024uL * 1024uL)).toString()
    return buildString {
        appendLine("Platform: iOS")
        appendLine("Device Model: ${device.model}")
        appendLine("System Name: ${device.systemName}")
        appendLine("System Version: ${device.systemVersion}")
        appendLine("Host Name: ${processInfo.hostName}")
        appendLine("Physical Memory: $memMb MB")
        appendLine("Active Processors: ${processInfo.activeProcessorCount}")
    }
}
