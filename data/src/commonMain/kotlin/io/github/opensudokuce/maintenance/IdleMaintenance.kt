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

package io.github.opensudokuce.maintenance

import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.delay
import kotlin.concurrent.Volatile
import kotlin.time.Duration
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Duration.Companion.seconds
import kotlin.time.TimeMark
import kotlin.time.TimeSource

/** Knows when the user last touched the screen or pressed a key. Written on the UI thread, read by the maintenance worker. */
class UserActivityTracker(private val timeSource: TimeSource = TimeSource.Monotonic) {
    @Volatile
    private var lastInput: TimeMark = timeSource.markNow()

    fun onUserInput() {
        lastInput = timeSource.markNow()
    }

    val idleTime: Duration
        get() = lastInput.elapsedNow()
}

/** One kind of background update of stored puzzles. */
interface MaintenanceTask {
    /** Called when no task has anything left to do. Work that was passed over is tried again from now on. */
    fun startPass() {}

    /**
     * Does one small piece of work (at most one puzzle row written).
     * Returns false when there is nothing left to do in this pass.
     */
    fun runStep(): Boolean
}

/**
 * Runs maintenance tasks one small step at a time, only while the user is idle and no long operation runs,
 * so that background work never competes with a user action.
 */
class IdleMaintenanceRunner(
    private val tasks: List<MaintenanceTask>,
    private val activity: UserActivityTracker,
    private val isBusy: () -> Boolean = { false },
    private val idleThreshold: Duration = 3.seconds,
    private val pauseBetweenSteps: Duration = 100.milliseconds,
    private val recheckWhenDone: Duration = 1.minutes,
) {
    /** Runs until cancelled. Call it on a background dispatcher. */
    suspend fun run() {
        while (true) {
            awaitIdle()
            val didWork = runOneStep()
            delay(if (didWork) pauseBetweenSteps else recheckWhenDone)
        }
    }

    private suspend fun awaitIdle() {
        while (true) {
            val wait = timeUntilIdle()
            if (wait <= Duration.ZERO) return
            delay(wait)
        }
    }

    /** How long to wait before a step may run; zero or less when it may run now. */
    internal fun timeUntilIdle(): Duration = if (isBusy()) idleThreshold else idleThreshold - activity.idleTime

    /**
     * Runs one step of the first task that still has work. If no task had any, returns false and the next step starts a new pass.
     * A task whose step fails (e.g. because the database is locked) counts as one without work, so it waits and the others go on.
     */
    internal fun runOneStep(): Boolean {
        for (task in tasks) {
            val didWork = try {
                task.runStep()
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                false
            }
            if (didWork) return true
        }
        tasks.forEach { it.startPass() }
        return false
    }
}
