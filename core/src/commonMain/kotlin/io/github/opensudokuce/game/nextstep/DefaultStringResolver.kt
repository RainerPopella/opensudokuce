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

package io.github.opensudokuce.game.nextstep

/**
 * Built-in multiplatform string resolver providing human-readable English descriptions
 * and argument substitution for Sudoku solving hints and strategies.
 */
object DefaultStringResolver : StringResolver {

    private val templates = mapOf(
        "hint_confirm" to "This will fill in the correct value for the selected cell. Do you want to continue?",
        "hint_no_step_found" to "No next step found using the implemented strategies 😞",
        "hint_strategy_no_step_found" to "Next step not found",
        "hint_strategy_wrong_value" to "Wrong value",
        "hint_strategy_wrong_value_cell" to " ⊞ Cell ➠ %1\$s",
        "hint_strategy_missing_candidate" to "Missing Candidate in primary pencil marks",
        "hint_strategy_missing_candidate_cell" to " ⊞ Cell ➠ %1\$s",
        "hint_strategy_missing_candidate_note" to "Are your primary pencil marks valid?",
        "hint_strategy_obsolete_candidate" to "Obsolete Candidate",
        "hint_strategy_obsolete_candidate_cell" to " ⊞ Cell ➠ %1\$s",
        "hint_enter_value_into" to " ✎ enter value %1\$s into %2\$s",
        "hint_add_candidate_into" to " ✎ add candidate %1\$s into %2\$s",
        "hint_remove_candidate_from" to " ✎ remove candidate %1\$s from %2\$s",
        "hint_remove_candidates_from" to " ✎ remove candidates %1\$s from %2\$s",
        "hint_replace_value" to " ✎ replace %1\$s with %2\$s",
        "hint_strategy_last_digit" to "Last Digit",
        "hint_strategy_last_digit_value" to " ⊞ Value ➠ %1\$s",
        "hint_strategy_last_digit_house" to " ⊞ House ➠ %1\$s",
        "hint_strategy_naked_single" to "Naked Single",
        "hint_strategy_naked_single_candidate" to " ⊞ Candidate ➠ %1\$s",
        "hint_strategy_naked_single_cell" to " ⊞ Cell ➠ %1\$s",
        "hint_strategy_hidden_single" to "Hidden Single",
        "hint_strategy_hidden_single_candidate" to " ⊞ Candidate ➠ %1\$s",
        "hint_strategy_hidden_single_house" to " ⊞ House ➠ %1\$s",
        "hint_strategy_hidden_single_cell" to " ⊞ Cell ➠ %1\$s",
        "hint_strategy_naked_group" to "Naked Group with size %1\$s",
        "hint_strategy_naked_group_candidates" to " ⊞ Candidates ➠ %1\$s",
        "hint_strategy_naked_group_house" to " ⊞ House ➠ %1\$s",
        "hint_strategy_naked_group_cells" to " ⊞ Cells ➠ %1\$s",
        "hint_strategy_naked_pair" to "Naked Pair",
        "hint_strategy_naked_triple" to "Naked Triple",
        "hint_strategy_naked_quad" to "Naked Quad",
        "hint_strategy_locked_group" to "Locked Group with size %1\$s",
        "hint_strategy_locked_pair" to "Locked Pair",
        "hint_strategy_locked_triple" to "Locked Triple",
        "hint_strategy_hidden_group" to "Hidden Group with size %1\$s",
        "hint_strategy_hidden_pair" to "Hidden Pair",
        "hint_strategy_hidden_triple" to "Hidden Triple",
        "hint_strategy_hidden_quad" to "Hidden Quad",
        "hint_strategy_hidden_group_candidates" to " ⊞ Candidates ➠ %1\$s",
        "hint_strategy_hidden_group_house" to " ⊞ House ➠ %1\$s",
        "hint_strategy_hidden_group_cells" to " ⊞ Cells ➠ %1\$s",
        "hint_strategy_pointing_group" to "Locked Candidate Type 1 - Pointing Group with size %1\$s",
        "hint_strategy_pointing_pair" to "Locked Candidate Type 1 - Pointing Pair",
        "hint_strategy_pointing_triple" to "Locked Candidate Type 1 - Pointing Triple",
        "hint_strategy_pointing_candidate" to " ⊞ Candidate ➠ %1\$s",
        "hint_strategy_pointing_cells" to " ⊞ Cells ➠ %1\$s",
        "hint_strategy_pointing_extra" to " ⊞ Box %1\$s ➠ Line %2\$s",
        "hint_strategy_claiming_group" to "Locked Candidate Type 2 - Claiming Group with size %1\$s",
        "hint_strategy_claiming_pair" to "Locked Candidate Type 2 - Claiming Pair",
        "hint_strategy_claiming_triple" to "Locked Candidate Type 2 - Claiming Triple",
        "hint_strategy_claiming_candidate" to " ⊞ Candidate ➠ %1\$s",
        "hint_strategy_claiming_cells" to " ⊞ Cells ➠ %1\$s",
        "hint_strategy_claiming_extra" to " ⊞ Line %1\$s ➠ Box %2\$s",
        "hint_strategy_xy_wing" to "XY-Wing",
        "hint_strategy_xy_wing_candidates" to " ⊞ Candidates XY+Z ➠ %1\$s",
        "hint_strategy_xy_wing_pivot" to " ⊞ Pivot XY ➠ %1\$s ➠ %2\$s",
        "hint_strategy_xy_wing_wing_x" to " ⊞ Wing X ➠ %1\$s ➠ %2\$s",
        "hint_strategy_xy_wing_wing_y" to " ⊞ Wing Y ➠ %1\$s ➠ %2\$s",
        "hint_strategy_xyz_wing" to "XYZ-Wing",
        "hint_strategy_wxyz_wing" to "WXYZ-Wing (basic)",
        "hint_strategy_wxyz_wing_candidates" to " ⊞ Candidates Pivot , Z ➠ %1\$s",
        "hint_strategy_wxyz_wing_pivot" to " ⊞ Pivot WXYZ ➠ %1\$s ➠ %2\$s",
        "hint_strategy_wxyz_wing_wing_w" to " ⊞ Wing W ➠ %1\$s ➠ %2\$s",
        "hint_strategy_wxyz_wing_wing_x" to " ⊞ Wing X ➠ %1\$s ➠ %2\$s",
        "hint_strategy_wxyz_wing_wing_y" to " ⊞ Wing Y ➠ %1\$s ➠ %2\$s",
        "hint_strategy_fish_basic_group" to "Basic fish group with size %1\$s",
        "hint_strategy_fish_basic_2n" to "X-Wing",
        "hint_strategy_fish_basic_3n" to "Swordfish",
        "hint_strategy_fish_basic_4n" to "Jellyfish",
        "hint_strategy_fish_basic_5n" to "Squirmbag or Starfish",
        "hint_strategy_fish_basic_6n" to "Whale",
        "hint_strategy_fish_basic_7n" to "Leviathan",
        "hint_strategy_fish_basic_candidate" to " ⊞ Candidate ➠ %1\$s",
        "hint_strategy_fish_basic_cells" to " ⊞ Cells ➠ %1\$s",
        "hint_strategy_fish_basic_base_set" to " ⊞ BaseSet ➠ %1\$s",
        "hint_strategy_fish_basic_cover_set" to " ⊞ CoverSet ➠ %1\$s",
        "hint_strategy_turbot_skyscraper" to "Turbot - Skyscraper",
        "hint_strategy_turbot_skyscraper_candidate" to " ⊞ Candidate ➠ %1\$s",
        "hint_strategy_turbot_skyscraper_base" to " ⊞ Base ➠ %1\$s ➠ %2\$s",
        "hint_strategy_turbot_skyscraper_walls" to " ⊞ Walls ➠ %1\$s",
        "hint_strategy_turbot_skyscraper_roofs" to " ⊞ Roofs ➠ %1\$s",
        "hint_strategy_turbot_2_string_kite" to "Turbot - 2-String Kite",
        "hint_strategy_turbot_2_string_kite_candidate" to " ⊞ Candidate ➠ %1\$s",
        "hint_strategy_turbot_2_string_kite_row" to " ⊞ Row ➠ %1\$s ➠ %2\$s",
        "hint_strategy_turbot_2_string_kite_box" to " ⊞ Box ➠ %1\$s ➠ %2\$s",
        "hint_strategy_turbot_2_string_kite_col" to " ⊞ Column ➠ %1\$s ➠ %2\$s",
        "hint_strategy_turbot_crane" to "Turbot - Crane",
        "hint_strategy_turbot_crane_candidate" to " ⊞ Candidate ➠ %1\$s",
        "hint_strategy_turbot_crane_box" to " ⊞ Box ➠ %1\$s ➠ %2\$s",
        "hint_strategy_turbot_crane_row" to " ⊞ Row ➠ %1\$s ➠ %2\$s",
        "hint_strategy_turbot_crane_col" to " ⊞ Column ➠ %1\$s ➠ %2\$s",
        "hint_strategy_empty_rectangle" to "Empty Rectangle",
        "hint_strategy_empty_rectangle_candidate" to " ⊞ Candidate ➠ %1\$s",
        "hint_strategy_empty_rectangle_pair" to " ⊞ Pair ➠ %1\$s ➠ %2\$s",
        "hint_strategy_empty_rectangle_box" to " ⊞ Box ➠ %1\$s ➠ %2\$s ➠ %3\$s",
        "hint_strategy_empty_rectangle_cell" to " ⊞ Cell ➠ %1\$s ➠ %2\$s",
        "hint_strategy_remote_pair" to "Remote Pair",
        "hint_strategy_remote_pair_candidates" to " ⊞ Candidates ➠ %1\$s",
        "hint_strategy_remote_pair_houses" to " ⊞ Chain houses ➠ %1\$s",
        "hint_strategy_remote_pair_chain" to " ⊞ Chain cells ➠ %1\$s",
        "hint_strategy_remote_pair_cells" to " ⊞ Remote pair ➠ %1\$s",
        "hint_strategy_bug1" to "BUG +1 (Binary/Bi-Value Universal Grave)",
        "hint_strategy_bug1_candidate" to " ⊞ Candidate ➠ %1\$s",
        "hint_strategy_bug1_cell" to " ⊞ Cell ➠ %1\$s",
        "hint_strategy_bug1_cells_involved" to " ⊞ Cells involved ➠ %1\$s",
        "hint_strategy_unique_rectangle_candidates" to " ⊞ UR-Candidates ➠ %1\$s",
        "hint_strategy_unique_rectangle_cells" to " ⊞ UR-Cells ➠ %1\$s",
        "hint_strategy_unique_rectangle_type_1" to "Unique Rectangle Type 1 (unique corner)",
        "hint_strategy_unique_rectangle_type_1_extra_text" to " ⊞ Corner-Cell ➠ %1\$s",
        "hint_strategy_unique_rectangle_type_1m" to "Unique Rectangle Type 1- (incomplete unique corner)",
        "hint_strategy_unique_rectangle_type_1m_extra_text" to " ⊞ Corner-Cell ➠ %1\$s",
        "hint_strategy_unique_rectangle_type_2" to "Unique Rectangle Type 2 (unique side)",
        "hint_strategy_unique_rectangle_type_2_extra_text" to " ⊞ Side-Cells ➠ %1\$s",
        "hint_strategy_unique_rectangle_type_3" to "Unique Rectangle Type 3 (unique subset)",
        "hint_strategy_unique_rectangle_type_3_extra_text" to " ⊞ Subset ➠ %1\$s ➠ Cells ➠ %2\$s",
        "hint_strategy_unique_rectangle_type_4" to "Unique Rectangle Type 4 (unique subset)",
        "hint_strategy_unique_rectangle_type_4_extra_text" to " ⊞ Subset-Cells ➠ %1\$s",
        "hint_strategy_unique_rectangle_type_4m" to "Unique Rectangle Type 4- (incomplete unique subset)",
        "hint_strategy_unique_rectangle_type_4m_extra_text" to " ⊞ Subset-Cells ➠ %1\$s",
        "hint_strategy_unique_rectangle_type_5" to "Unique Rectangle Type 5 (unique diagonal)",
        "hint_strategy_unique_rectangle_type_5_extra_text" to " ⊞ Diagonal-Cells ➠ %1\$s",
        "hint_strategy_unique_rectangle_type_5p" to "Unique Rectangle Type 5+ (unique triple)",
        "hint_strategy_unique_rectangle_type_5p_extra_text" to " ⊞ Triple-Cells ➠ %1\$s",
        "hint_strategy_unique_rectangle_type_6" to "Unique Rectangle Type 6 (unique corner)",
        "hint_strategy_unique_rectangle_type_6_extra_text" to " ⊞ Restricted candidate ➠ %1\$s",
        "hint_strategy_unique_rectangle_type_7" to "Unique Rectangle Type 7 (hidden rectangle)",
        "hint_strategy_unique_rectangle_type_7_extra_text_1" to " ⊞ Cells in focus ➠ %1\$s ➠ %2\$s",
        "hint_strategy_unique_rectangle_type_7_extra_text_2" to " ⊞ Non-Restricted candidate ➠ %1\$s",
        "hint_strategy_chute_remote_pair_unknown" to "CRP - Chute Remote Pair (unknown)",
        "hint_strategy_chute_remote_pair_single" to "CRP - Chute Remote Pair (single)",
        "hint_strategy_chute_remote_pair_double" to "CRP - Chute Remote Pair (double)",
        "hint_strategy_chute_remote_pair_bonus" to "CRP - Chute Remote Pair (double with bonus)",
        "hint_strategy_chute_remote_pair_candidates" to " ⊞ Candidates ➠ %1\$s",
        "hint_strategy_chute_remote_pair_chute" to " ⊞ Chute ➠ %1\$s",
        "hint_strategy_chute_remote_pair_pair" to " ⊞ Remote Pair ➠ %1\$s",
        "hint_strategy_chute_remote_pair_check" to " ⊞ Check cells ➠ %1\$s",
        "hint_strategy_simple_coloring_type_1" to "Simple Coloring Type 1",
        "hint_strategy_simple_coloring_type_1_candidate" to " ⊞ Candidate ➠ %1\$s",
        "hint_strategy_simple_coloring_type_1_startcell" to " ⊞ Start cell ➠ %1\$s",
        "hint_strategy_simple_coloring_type_1_cellgroup_a" to " ⊞ Cell group A ➠ %1\$s",
        "hint_strategy_simple_coloring_type_1_cellgroup_b" to " ⊞ Cell group B ➠ %1\$s",
        "hint_strategy_simple_coloring_type_2" to "Simple Coloring Type 2",
        "hint_strategy_simple_coloring_type_2_candidate" to " ⊞ Candidate ➠ %1\$s",
        "hint_strategy_simple_coloring_type_2_startcell" to " ⊞ Start cell ➠ %1\$s",
        "hint_strategy_simple_coloring_type_2_cellgroup_a" to " ⊞ Cell group A ➠ %1\$s",
        "hint_strategy_simple_coloring_type_2_cellgroup_b" to " ⊞ Cell group B ➠ %1\$s",
        "hint_strategy_simple_coloring_type_2_cellgroup_a_false" to " ⊞ Cell group A is FALSE",
        "hint_strategy_simple_coloring_type_2_cellgroup_b_false" to " ⊞ Cell group B is FALSE",
        "hint_strategy_xy_chain" to "XY-Chain",
        "hint_strategy_xy_chain_loop" to "XY-Chain-Loop",
        "hint_strategy_xy_chain_start" to " ⊞ Start ➠ %1\$s",
        "hint_strategy_xy_chain_cells" to " ⊞ Cells ➠ %1\$s",
        "hint_strategy_xy_chain_candidates" to " ⊞ Candidates ➠ %1\$s",
        "hint_strategy_x_chain" to "X-Chain",
        "hint_strategy_x_chain_loop" to "X-Chain-Loop",
        "hint_strategy_x_chain_one_endpoint" to "X-Chain-One-Endpoint",
        "hint_strategy_x_chain_candidate" to " ⊞ Candidate ➠ %1\$s",
        "hint_strategy_x_chain_start" to " ⊞ Start ➠ %1\$s",
        "hint_strategy_x_chain_cells" to " ⊞ Cells ➠ %1\$s",
        "hint_strategy_sue_de_coq" to "SDC - Sue de Coq",
        "hint_strategy_sue_de_coq_type_1" to "SDC - Sue de Coq - Type 1 (N4)",
        "hint_strategy_sue_de_coq_type_2" to "SDC - Sue de Coq - Type 2 (N5)",
        "hint_strategy_sue_de_coq_line" to " ⊞ Line cell ➠ %1\$s",
        "hint_strategy_sue_de_coq_block" to " ⊞ Block cell ➠ %1\$s",
        "hint_strategy_sue_de_coq_subset" to " ⊞ Subset cells ➠ %1\$s",
        "hint_strategy_sue_de_coq_extra_candidate" to " ⊞ Extra candidate ➠ %1\$s",
        "hint_strategy_level_basic" to "Basic",
        "hint_strategy_level_intermediate" to "Intermediate",
        "hint_strategy_level_advanced" to "Advanced",
        "hint_strategy_level_master" to "Master",
        "hint_strategy_dynamic_forcing_chain" to "Dynamic Forcing Chain",
        "hint_strategy_dynamic_forcing_chain_hypothesis" to " ⊞ Hypothesis ➠ %1\$s = %2\$s",
        "hint_strategy_dynamic_forcing_chain_forced_move" to " ⊞ Forced move ➠ %1\$s",
        "hint_strategy_dynamic_forcing_chain_forced_moves" to " ⊞ Forced moves ➠ %1\$s",
        "hint_strategy_dynamic_forcing_chain_impossible_cell" to " ⊞ Impossible cell ➠ %1\$s has no valid candidates",
        "puzzle_has_no_solution" to "Puzzle has no solution",
        "puzzle_has_multiple_solutions" to "This is an invalid puzzle because it has multiple solutions.",
        "rating_stop_after_n_steps" to "Rating stopped after %s steps",
        "rating_puzzle_used_strategies" to "Strategies Used:",
        "rating_puzzle_level" to "Level: %s",
        "rating_puzzle_rating_value" to "Rating: %s"
    )

    override fun getString(stringRes: String, vararg formatArgs: Any): String {
        val raw = templates[stringRes] ?: stringRes
        if (formatArgs.isEmpty()) return raw

        var formatted = raw
        formatArgs.forEachIndexed { index, arg ->
            val argNum = index + 1
            formatted = formatted
                .replace("%$argNum\$s", arg.toString())
                .replace("%$argNum\$d", arg.toString())
        }
        // General %s replacement if indexed wasn't used
        for (arg in formatArgs) {
            if (formatted.contains("%s")) {
                formatted = formatted.replaceFirst("%s", arg.toString())
            }
        }
        return formatted
    }
}
