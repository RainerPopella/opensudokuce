/*
 * This file is part of Open Sudoku - an open-source Sudoku game.
 * Copyright (C) 2009-2025 by Open Sudoku authors.
 *
 * This program is free software: you can redistribute it and/or modify it under the terms of the GNU General Public License as published by the
 * Free Software Foundation, either version 3 of the License, or (at your option) any later version.
 *
 * This program is distributed in the hope that it will be useful, but WITHOUT ANY WARRANTY; without even the implied warranty of MERCHANTABILITY or
 * FITNESS FOR A PARTICULAR PURPOSE.  See the GNU General Public License for more details.
 *
 * You should have received a copy of the GNU General Public License along with this program.  If not, see <https://www.gnu.org/licenses/>.
 */

package io.github.opensudokuce.game

import io.github.opensudokuce.game.nextstep.StringResolver
import io.github.opensudokuce.game.nextstep.HintLevels
import io.github.opensudokuce.game.nextstep.NextStep
import io.github.opensudokuce.game.nextstep.NextStepBUG
import io.github.opensudokuce.game.nextstep.NextStepClaimingPairTriple
import io.github.opensudokuce.game.nextstep.NextStepDynamicForcingChain
import io.github.opensudokuce.game.nextstep.NextStepChuteRemotePair
import io.github.opensudokuce.game.nextstep.NextStepEmptyRectangle
import io.github.opensudokuce.game.nextstep.NextStepFish3nSwordfish
import io.github.opensudokuce.game.nextstep.NextStepFish2nXWing
import io.github.opensudokuce.game.nextstep.NextStepFish4nJellyfish
import io.github.opensudokuce.game.nextstep.NextStepFish5nStarfish
import io.github.opensudokuce.game.nextstep.NextStepFish6nWhale
import io.github.opensudokuce.game.nextstep.NextStepFish7nLeviathan
import io.github.opensudokuce.game.nextstep.NextStepLastDigit
import io.github.opensudokuce.game.nextstep.NextStepHiddenPair
import io.github.opensudokuce.game.nextstep.NextStepHiddenQuad
import io.github.opensudokuce.game.nextstep.NextStepHiddenSingle
import io.github.opensudokuce.game.nextstep.NextStepHiddenTriple
import io.github.opensudokuce.game.nextstep.NextStepMissingCandidate
import io.github.opensudokuce.game.nextstep.NextStepNakedPair
import io.github.opensudokuce.game.nextstep.NextStepNakedQuad
import io.github.opensudokuce.game.nextstep.NextStepNakedSingle
import io.github.opensudokuce.game.nextstep.NextStepNakedTriple
import io.github.opensudokuce.game.nextstep.NextStepNotFound
import io.github.opensudokuce.game.nextstep.NextStepObsoleteCandidate
import io.github.opensudokuce.game.nextstep.NextStepPointingPairTriple
import io.github.opensudokuce.game.nextstep.NextStepRemotePair
import io.github.opensudokuce.game.nextstep.NextStepSDC
import io.github.opensudokuce.game.nextstep.NextStepSimpleColoring
import io.github.opensudokuce.game.nextstep.NextStepTurbot2StringKite
import io.github.opensudokuce.game.nextstep.NextStepTurbotCrane
import io.github.opensudokuce.game.nextstep.NextStepTurbotSkyscraper
import io.github.opensudokuce.game.nextstep.NextStepUniqueRectangle
import io.github.opensudokuce.game.nextstep.NextStepWXYZWing
import io.github.opensudokuce.game.nextstep.NextStepWrongValue
import io.github.opensudokuce.game.nextstep.NextStepXChain
import io.github.opensudokuce.game.nextstep.NextStepXYChain
import io.github.opensudokuce.game.nextstep.NextStepXYWing
import io.github.opensudokuce.game.nextstep.NextStepXYZWing

/** NextStepHint
 *
 * This class is the interface between the gui and the implemented strategies to find a next step.
 * Object of a next step is to reduce the candidates or to find a value for a cell.
 *
 * Data used to find the next step:
 * 	- value of the cells
 * 		- given and entered
 * 	- the primary marks, the secondary marks are not used
 *  - solutions value for the cell
 *
 * The output to user is on one hand a message with the main details to understand the
 * used strategy and on the other highlighted cells to see the region, the cause and the target
 * of the used strategy.
 *
 * A list of the implemented strategies can be found in the class NextStep.
 */
class NextStepHint(private val stringResolver: StringResolver,
                   private val board: SudokuBoard,
                   private val hintLevel: HintLevels) {

    fun getNextStepHint(): NextStep {

        var nextStep: Any?

        // check for wrong values
        nextStep = NextStepWrongValue(stringResolver,board,hintLevel)
        if ( nextStep.search() ) return nextStep

        // check for missing candidates
        nextStep = NextStepMissingCandidate(stringResolver,board,hintLevel)
        if ( nextStep.search() ) return nextStep

        // check for obsolete candidates
        nextStep = NextStepObsoleteCandidate(stringResolver,board,hintLevel)
        if ( nextStep.search() ) return nextStep

        // check for Full House (Last Digit)
        nextStep = NextStepLastDigit(stringResolver,board,hintLevel)
        if ( nextStep.search() ) return nextStep

        // check for Naked Single
        nextStep = NextStepNakedSingle(stringResolver,board,hintLevel)
        if ( nextStep.search() ) return nextStep

        // check for Hidden Single
        nextStep = NextStepHiddenSingle(stringResolver,board,hintLevel)
        if ( nextStep.search() ) return nextStep

        // check for Naked Pair / Locked Pair -> Naked Group with size 2
        nextStep = NextStepNakedPair(stringResolver,board,hintLevel)
        if ( nextStep.search() ) return nextStep

        // check for Hidden Pair -> Hidden Group with size 2
        nextStep = NextStepHiddenPair(stringResolver,board,hintLevel)
        if ( nextStep.search() ) return nextStep

        // check for Pointing Pair / Pointing Triple
        nextStep = NextStepPointingPairTriple(stringResolver,board,hintLevel)
        if ( nextStep.search() ) return nextStep

        // check for Claiming Pair / Claiming Triple
        nextStep = NextStepClaimingPairTriple(stringResolver,board,hintLevel)
        if ( nextStep.search() ) return nextStep

        // check for Naked Triple / Locked Triple -> Naked Group with size 3
        nextStep = NextStepNakedTriple(stringResolver,board,hintLevel)
        if ( nextStep.search() ) return nextStep

        // check for Hidden Triple -> Hidden Group with size 3
        nextStep = NextStepHiddenTriple(stringResolver,board,hintLevel)
        if ( nextStep.search() ) return nextStep

        // check for Naked Quad -> Naked Group with size 4
        nextStep = NextStepNakedQuad(stringResolver,board,hintLevel)
        if ( nextStep.search() ) return nextStep

        // check for Hidden Quad -> Hidden Group with size 4
        nextStep = NextStepHiddenQuad(stringResolver,board,hintLevel)
        if ( nextStep.search() ) return nextStep

        // check for X-Wing -> Fish Basic Group with size 2
        nextStep = NextStepFish2nXWing(stringResolver,board,hintLevel)
        if ( nextStep.search() ) return nextStep

        // check for Turbot Skyscraper
        nextStep = NextStepTurbotSkyscraper(stringResolver,board,hintLevel)
        if ( nextStep.search() ) return nextStep

        // check for Turbot 2-String-Kite
        nextStep = NextStepTurbot2StringKite(stringResolver,board,hintLevel)
        if ( nextStep.search() ) return nextStep

        // check for Turbot Crane
        nextStep = NextStepTurbotCrane(stringResolver,board,hintLevel)
        if ( nextStep.search() ) return nextStep

        // check for XY-Wing
        nextStep = NextStepXYWing(stringResolver,board,hintLevel)
        if ( nextStep.search() ) return nextStep

        // check for XYZ-Wing
        nextStep = NextStepXYZWing(stringResolver,board,hintLevel)
        if ( nextStep.search() ) return nextStep

        // check for Remote Pair
        nextStep = NextStepRemotePair(stringResolver,board,hintLevel)
        if ( nextStep.search() ) return nextStep

        // check for Chute Remote Pair
        nextStep = NextStepChuteRemotePair(stringResolver,board,hintLevel)
        if ( nextStep.search() ) return nextStep

        // check for Simple Coloring Type 1 and 2
        nextStep = NextStepSimpleColoring(stringResolver,board,hintLevel)
        if ( nextStep.search() ) return nextStep

        // check for Empty Rectangle
        nextStep = NextStepEmptyRectangle(stringResolver,board,hintLevel)
        if ( nextStep.search() ) return nextStep

        // check for Swordfish -> Fish Basic Group with size 3
        nextStep = NextStepFish3nSwordfish(stringResolver,board,hintLevel)
        if ( nextStep.search() ) return nextStep

        // check for X-Chain
        nextStep = NextStepXChain(stringResolver,board,hintLevel)
        if ( nextStep.search() ) return nextStep

        // check for XY-Chain
        nextStep = NextStepXYChain(stringResolver,board,hintLevel)
        if ( nextStep.search() ) return nextStep

        // check for BUG
        nextStep = NextStepBUG(stringResolver,board,hintLevel)
        if ( nextStep.search() ) return nextStep

        // check for Unique Rectangle Type 1-7
        nextStep = NextStepUniqueRectangle(stringResolver,board,hintLevel)
        if ( nextStep.search() ) return nextStep

        // check for Jellyfish -> Fish Basic Group with size 4
        nextStep = NextStepFish4nJellyfish(stringResolver,board,hintLevel)
        if ( nextStep.search() ) return nextStep

        // check for WXYZ-Wing
        nextStep = NextStepWXYZWing(stringResolver,board,hintLevel)
        if ( nextStep.search() ) return nextStep

        // check for SDC - Sue De Coq
        nextStep = NextStepSDC(stringResolver,board,hintLevel)
        if ( nextStep.search() ) return nextStep

        // check for Starfish -> Fish Basic Group with size 5
        nextStep = NextStepFish5nStarfish(stringResolver,board,hintLevel)
        if ( nextStep.search() ) return nextStep

        // check for Whale -> Fish Basic Group with size 6
        nextStep = NextStepFish6nWhale(stringResolver,board,hintLevel)
        if ( nextStep.search() ) return nextStep

        // check for Leviathan -> Fish Basic Group with size 7
        nextStep = NextStepFish7nLeviathan(stringResolver,board,hintLevel)
        if ( nextStep.search() ) return nextStep

        // check for Dynamic Forcing Chain
        nextStep = NextStepDynamicForcingChain(stringResolver,board,hintLevel)
        if ( nextStep.search() ) return nextStep

        // no next step found
        nextStep = NextStepNotFound(stringResolver,board,hintLevel)
        return nextStep
    }

}
