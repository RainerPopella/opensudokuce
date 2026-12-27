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

import io.kotest.matchers.booleans.shouldBeFalse
import io.kotest.matchers.booleans.shouldBeTrue
import io.kotest.matchers.shouldBe
import kotlin.test.Test
import kotlin.time.Duration
import kotlin.time.Duration.Companion.seconds
import kotlin.time.TestTimeSource

class IdleMaintenanceRunnerTest {

    @Test
    fun `runner waits until the user is idle and no long operation runs`() {
        val time = TestTimeSource()
        val activity = UserActivityTracker(time)
        var isBusy = false
        val runner = IdleMaintenanceRunner(emptyList(), activity, isBusy = { isBusy }, idleThreshold = 3.seconds)

        runner.timeUntilIdle() shouldBe 3.seconds
        time += 2.seconds
        runner.timeUntilIdle() shouldBe 1.seconds
        time += 1.seconds
        (runner.timeUntilIdle() <= Duration.ZERO).shouldBeTrue()

        activity.onUserInput()
        runner.timeUntilIdle() shouldBe 3.seconds

        time += 5.seconds
        isBusy = true
        (runner.timeUntilIdle() > Duration.ZERO).shouldBeTrue()
    }

    @Test
    fun `failing task waits and does not stop the others`() {
        var calls = 0
        val failing = object : MaintenanceTask {
            override fun runStep(): Boolean {
                calls++
                error("database is locked")
            }
        }
        var stepsLeft = 2
        var passes = 0
        val working = object : MaintenanceTask {
            override fun startPass() {
                passes++
            }

            override fun runStep(): Boolean = stepsLeft-- > 0
        }
        val runner = IdleMaintenanceRunner(listOf(failing, working), UserActivityTracker())

        runner.runOneStep().shouldBeTrue()
        runner.runOneStep().shouldBeTrue()
        passes shouldBe 0
        runner.runOneStep().shouldBeFalse()
        passes shouldBe 1
        calls shouldBe 3
    }
}
