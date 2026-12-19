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

package io.github.opensudokuce.ui.common

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource
import opensudoku.shared.generated.resources.*
import io.github.opensudokuce.game.nextstep.DefaultStringResolver
import io.github.opensudokuce.game.nextstep.StringResolver

@Composable
fun rememberLocalizedSolverStringResolver(): StringResolver {
    val templates = mapOf(
        "hint_confirm" to stringResource(Res.string.hint_confirm),
        "hint_no_step_found" to stringResource(Res.string.hint_no_step_found),
        "hint_strategy_no_step_found" to stringResource(Res.string.hint_strategy_no_step_found),
        "hint_strategy_wrong_value" to stringResource(Res.string.hint_strategy_wrong_value),
        "hint_strategy_wrong_value_cell" to stringResource(Res.string.hint_strategy_wrong_value_cell),
        "hint_strategy_missing_candidate" to stringResource(Res.string.hint_strategy_missing_candidate),
        "hint_strategy_missing_candidate_cell" to stringResource(Res.string.hint_strategy_missing_candidate_cell),
        "hint_strategy_missing_candidate_note" to stringResource(Res.string.hint_strategy_missing_candidate_note),
        "hint_strategy_obsolete_candidate" to stringResource(Res.string.hint_strategy_obsolete_candidate),
        "hint_strategy_obsolete_candidate_cell" to stringResource(Res.string.hint_strategy_obsolete_candidate_cell),
        "hint_enter_value_into" to stringResource(Res.string.hint_enter_value_into),
        "hint_add_candidate_into" to stringResource(Res.string.hint_add_candidate_into),
        "hint_remove_candidate_from" to stringResource(Res.string.hint_remove_candidate_from),
        "hint_remove_candidates_from" to stringResource(Res.string.hint_remove_candidates_from),
        "hint_replace_value" to stringResource(Res.string.hint_replace_value),
        "hint_strategy_last_digit" to stringResource(Res.string.hint_strategy_last_digit),
        "hint_strategy_last_digit_value" to stringResource(Res.string.hint_strategy_last_digit_value),
        "hint_strategy_last_digit_house" to stringResource(Res.string.hint_strategy_last_digit_house),
        "hint_strategy_naked_single" to stringResource(Res.string.hint_strategy_naked_single),
        "hint_strategy_naked_single_candidate" to stringResource(Res.string.hint_strategy_naked_single_candidate),
        "hint_strategy_naked_single_cell" to stringResource(Res.string.hint_strategy_naked_single_cell),
        "hint_strategy_hidden_single" to stringResource(Res.string.hint_strategy_hidden_single),
        "hint_strategy_hidden_single_candidate" to stringResource(Res.string.hint_strategy_hidden_single_candidate),
        "hint_strategy_hidden_single_house" to stringResource(Res.string.hint_strategy_hidden_single_house),
        "hint_strategy_hidden_single_cell" to stringResource(Res.string.hint_strategy_hidden_single_cell),
        "hint_strategy_naked_group" to stringResource(Res.string.hint_strategy_naked_group),
        "hint_strategy_naked_group_candidates" to stringResource(Res.string.hint_strategy_naked_group_candidates),
        "hint_strategy_naked_group_cells" to stringResource(Res.string.hint_strategy_naked_group_cells),
        "hint_strategy_naked_pair" to stringResource(Res.string.hint_strategy_naked_pair),
        "hint_strategy_naked_triple" to stringResource(Res.string.hint_strategy_naked_triple),
        "hint_strategy_naked_quad" to stringResource(Res.string.hint_strategy_naked_quad),
        "hint_strategy_locked_group" to stringResource(Res.string.hint_strategy_locked_group),
        "hint_strategy_locked_pair" to stringResource(Res.string.hint_strategy_locked_pair),
        "hint_strategy_locked_triple" to stringResource(Res.string.hint_strategy_locked_triple),
        "hint_strategy_hidden_group" to stringResource(Res.string.hint_strategy_hidden_group),
        "hint_strategy_hidden_pair" to stringResource(Res.string.hint_strategy_hidden_pair),
        "hint_strategy_hidden_triple" to stringResource(Res.string.hint_strategy_hidden_triple),
        "hint_strategy_hidden_quad" to stringResource(Res.string.hint_strategy_hidden_quad),
        "hint_strategy_hidden_group_candidates" to stringResource(Res.string.hint_strategy_hidden_group_candidates),
        "hint_strategy_hidden_group_house" to stringResource(Res.string.hint_strategy_hidden_group_house),
        "hint_strategy_hidden_group_cells" to stringResource(Res.string.hint_strategy_hidden_group_cells),
        "hint_strategy_pointing_group" to stringResource(Res.string.hint_strategy_pointing_group),
        "hint_strategy_pointing_pair" to stringResource(Res.string.hint_strategy_pointing_pair),
        "hint_strategy_pointing_triple" to stringResource(Res.string.hint_strategy_pointing_triple),
        "hint_strategy_pointing_candidate" to stringResource(Res.string.hint_strategy_pointing_candidate),
        "hint_strategy_pointing_cells" to stringResource(Res.string.hint_strategy_pointing_cells),
        "hint_strategy_pointing_extra" to stringResource(Res.string.hint_strategy_pointing_extra),
        "hint_strategy_claiming_group" to stringResource(Res.string.hint_strategy_claiming_group),
        "hint_strategy_claiming_pair" to stringResource(Res.string.hint_strategy_claiming_pair),
        "hint_strategy_claiming_triple" to stringResource(Res.string.hint_strategy_claiming_triple),
        "hint_strategy_claiming_candidate" to stringResource(Res.string.hint_strategy_claiming_candidate),
        "hint_strategy_claiming_cells" to stringResource(Res.string.hint_strategy_claiming_cells),
        "hint_strategy_claiming_extra" to stringResource(Res.string.hint_strategy_claiming_extra),
        "hint_strategy_xy_wing" to stringResource(Res.string.hint_strategy_xy_wing),
        "hint_strategy_xy_wing_candidates" to stringResource(Res.string.hint_strategy_xy_wing_candidates),
        "hint_strategy_xy_wing_pivot" to stringResource(Res.string.hint_strategy_xy_wing_pivot),
        "hint_strategy_xy_wing_wing_x" to stringResource(Res.string.hint_strategy_xy_wing_wing_x),
        "hint_strategy_xy_wing_wing_y" to stringResource(Res.string.hint_strategy_xy_wing_wing_y),
        "hint_strategy_xyz_wing" to stringResource(Res.string.hint_strategy_xyz_wing),
        "hint_strategy_wxyz_wing" to stringResource(Res.string.hint_strategy_wxyz_wing),
        "hint_strategy_wxyz_wing_candidates" to stringResource(Res.string.hint_strategy_wxyz_wing_candidates),
        "hint_strategy_wxyz_wing_pivot" to stringResource(Res.string.hint_strategy_wxyz_wing_pivot),
        "hint_strategy_wxyz_wing_wing_w" to stringResource(Res.string.hint_strategy_wxyz_wing_wing_w),
        "hint_strategy_wxyz_wing_wing_x" to stringResource(Res.string.hint_strategy_wxyz_wing_wing_x),
        "hint_strategy_wxyz_wing_wing_y" to stringResource(Res.string.hint_strategy_wxyz_wing_wing_y),
        "hint_strategy_fish_basic_group" to stringResource(Res.string.hint_strategy_fish_basic_group),
        "hint_strategy_fish_basic_2n" to stringResource(Res.string.hint_strategy_fish_basic_2n),
        "hint_strategy_fish_basic_3n" to stringResource(Res.string.hint_strategy_fish_basic_3n),
        "hint_strategy_fish_basic_4n" to stringResource(Res.string.hint_strategy_fish_basic_4n),
        "hint_strategy_fish_basic_5n" to stringResource(Res.string.hint_strategy_fish_basic_5n),
        "hint_strategy_fish_basic_6n" to stringResource(Res.string.hint_strategy_fish_basic_6n),
        "hint_strategy_fish_basic_7n" to stringResource(Res.string.hint_strategy_fish_basic_7n),
        "hint_strategy_fish_basic_candidate" to stringResource(Res.string.hint_strategy_fish_basic_candidate),
        "hint_strategy_fish_basic_cells" to stringResource(Res.string.hint_strategy_fish_basic_cells),
        "hint_strategy_fish_basic_base_set" to stringResource(Res.string.hint_strategy_fish_basic_base_set),
        "hint_strategy_fish_basic_cover_set" to stringResource(Res.string.hint_strategy_fish_basic_cover_set),
        "hint_strategy_turbot_skyscraper" to stringResource(Res.string.hint_strategy_turbot_skyscraper),
        "hint_strategy_turbot_skyscraper_candidate" to stringResource(Res.string.hint_strategy_turbot_skyscraper_candidate),
        "hint_strategy_turbot_skyscraper_base" to stringResource(Res.string.hint_strategy_turbot_skyscraper_base),
        "hint_strategy_turbot_skyscraper_walls" to stringResource(Res.string.hint_strategy_turbot_skyscraper_walls),
        "hint_strategy_turbot_skyscraper_roofs" to stringResource(Res.string.hint_strategy_turbot_skyscraper_roofs),
        "hint_strategy_turbot_2_string_kite" to stringResource(Res.string.hint_strategy_turbot_2_string_kite),
        "hint_strategy_turbot_2_string_kite_candidate" to stringResource(Res.string.hint_strategy_turbot_2_string_kite_candidate),
        "hint_strategy_turbot_2_string_kite_row" to stringResource(Res.string.hint_strategy_turbot_2_string_kite_row),
        "hint_strategy_turbot_2_string_kite_box" to stringResource(Res.string.hint_strategy_turbot_2_string_kite_box),
        "hint_strategy_turbot_2_string_kite_col" to stringResource(Res.string.hint_strategy_turbot_2_string_kite_col),
        "hint_strategy_turbot_crane" to stringResource(Res.string.hint_strategy_turbot_crane),
        "hint_strategy_turbot_crane_candidate" to stringResource(Res.string.hint_strategy_turbot_crane_candidate),
        "hint_strategy_turbot_crane_box" to stringResource(Res.string.hint_strategy_turbot_crane_box),
        "hint_strategy_turbot_crane_row" to stringResource(Res.string.hint_strategy_turbot_crane_row),
        "hint_strategy_turbot_crane_col" to stringResource(Res.string.hint_strategy_turbot_crane_col),
        "hint_strategy_empty_rectangle" to stringResource(Res.string.hint_strategy_empty_rectangle),
        "hint_strategy_empty_rectangle_candidate" to stringResource(Res.string.hint_strategy_empty_rectangle_candidate),
        "hint_strategy_empty_rectangle_pair" to stringResource(Res.string.hint_strategy_empty_rectangle_pair),
        "hint_strategy_empty_rectangle_box" to stringResource(Res.string.hint_strategy_empty_rectangle_box),
        "hint_strategy_empty_rectangle_cell" to stringResource(Res.string.hint_strategy_empty_rectangle_cell),
        "hint_strategy_remote_pair" to stringResource(Res.string.hint_strategy_remote_pair),
        "hint_strategy_remote_pair_candidates" to stringResource(Res.string.hint_strategy_remote_pair_candidates),
        "hint_strategy_remote_pair_houses" to stringResource(Res.string.hint_strategy_remote_pair_houses),
        "hint_strategy_remote_pair_chain" to stringResource(Res.string.hint_strategy_remote_pair_chain),
        "hint_strategy_remote_pair_cells" to stringResource(Res.string.hint_strategy_remote_pair_cells),
        "hint_strategy_bug1" to stringResource(Res.string.hint_strategy_bug1),
        "hint_strategy_bug1_candidate" to stringResource(Res.string.hint_strategy_bug1_candidate),
        "hint_strategy_bug1_cell" to stringResource(Res.string.hint_strategy_bug1_cell),
        "hint_strategy_bug1_cells_involved" to stringResource(Res.string.hint_strategy_bug1_cells_involved),
        "hint_strategy_unique_rectangle_candidates" to stringResource(Res.string.hint_strategy_unique_rectangle_candidates),
        "hint_strategy_unique_rectangle_cells" to stringResource(Res.string.hint_strategy_unique_rectangle_cells),
        "hint_strategy_unique_rectangle_type_1" to stringResource(Res.string.hint_strategy_unique_rectangle_type_1),
        "hint_strategy_unique_rectangle_type_1_extra_text" to stringResource(Res.string.hint_strategy_unique_rectangle_type_1_extra_text),
        "hint_strategy_unique_rectangle_type_1m" to stringResource(Res.string.hint_strategy_unique_rectangle_type_1m),
        "hint_strategy_unique_rectangle_type_1m_extra_text" to stringResource(Res.string.hint_strategy_unique_rectangle_type_1m_extra_text),
        "hint_strategy_unique_rectangle_type_2" to stringResource(Res.string.hint_strategy_unique_rectangle_type_2),
        "hint_strategy_unique_rectangle_type_2_extra_text" to stringResource(Res.string.hint_strategy_unique_rectangle_type_2_extra_text),
        "hint_strategy_unique_rectangle_type_3" to stringResource(Res.string.hint_strategy_unique_rectangle_type_3),
        "hint_strategy_unique_rectangle_type_3_extra_text" to stringResource(Res.string.hint_strategy_unique_rectangle_type_3_extra_text),
        "hint_strategy_unique_rectangle_type_4" to stringResource(Res.string.hint_strategy_unique_rectangle_type_4),
        "hint_strategy_unique_rectangle_type_4_extra_text" to stringResource(Res.string.hint_strategy_unique_rectangle_type_4_extra_text),
        "hint_strategy_unique_rectangle_type_4m" to stringResource(Res.string.hint_strategy_unique_rectangle_type_4m),
        "hint_strategy_unique_rectangle_type_4m_extra_text" to stringResource(Res.string.hint_strategy_unique_rectangle_type_4m_extra_text),
        "hint_strategy_unique_rectangle_type_5" to stringResource(Res.string.hint_strategy_unique_rectangle_type_5),
        "hint_strategy_unique_rectangle_type_5_extra_text" to stringResource(Res.string.hint_strategy_unique_rectangle_type_5_extra_text),
        "hint_strategy_unique_rectangle_type_5p" to stringResource(Res.string.hint_strategy_unique_rectangle_type_5p),
        "hint_strategy_unique_rectangle_type_5p_extra_text" to stringResource(Res.string.hint_strategy_unique_rectangle_type_5p_extra_text),
        "hint_strategy_unique_rectangle_type_6" to stringResource(Res.string.hint_strategy_unique_rectangle_type_6),
        "hint_strategy_unique_rectangle_type_6_extra_text" to stringResource(Res.string.hint_strategy_unique_rectangle_type_6_extra_text),
        "hint_strategy_unique_rectangle_type_7" to stringResource(Res.string.hint_strategy_unique_rectangle_type_7),
        "hint_strategy_unique_rectangle_type_7_extra_text_1" to stringResource(Res.string.hint_strategy_unique_rectangle_type_7_extra_text_1),
        "hint_strategy_unique_rectangle_type_7_extra_text_2" to stringResource(Res.string.hint_strategy_unique_rectangle_type_7_extra_text_2),
        "hint_strategy_chute_remote_pair_unknown" to stringResource(Res.string.hint_strategy_chute_remote_pair_unknown),
        "hint_strategy_chute_remote_pair_single" to stringResource(Res.string.hint_strategy_chute_remote_pair_single),
        "hint_strategy_chute_remote_pair_double" to stringResource(Res.string.hint_strategy_chute_remote_pair_double),
        "hint_strategy_chute_remote_pair_bonus" to stringResource(Res.string.hint_strategy_chute_remote_pair_bonus),
        "hint_strategy_chute_remote_pair_candidates" to stringResource(Res.string.hint_strategy_chute_remote_pair_candidates),
        "hint_strategy_chute_remote_pair_chute" to stringResource(Res.string.hint_strategy_chute_remote_pair_chute),
        "hint_strategy_chute_remote_pair_pair" to stringResource(Res.string.hint_strategy_chute_remote_pair_pair),
        "hint_strategy_chute_remote_pair_check" to stringResource(Res.string.hint_strategy_chute_remote_pair_check),
        "hint_strategy_simple_coloring_type_1" to stringResource(Res.string.hint_strategy_simple_coloring_type_1),
        "hint_strategy_simple_coloring_type_1_candidate" to stringResource(Res.string.hint_strategy_simple_coloring_type_1_candidate),
        "hint_strategy_simple_coloring_type_1_startcell" to stringResource(Res.string.hint_strategy_simple_coloring_type_1_startcell),
        "hint_strategy_simple_coloring_type_1_cellgroup_a" to stringResource(Res.string.hint_strategy_simple_coloring_type_1_cellgroup_a),
        "hint_strategy_simple_coloring_type_1_cellgroup_b" to stringResource(Res.string.hint_strategy_simple_coloring_type_1_cellgroup_b),
        "hint_strategy_simple_coloring_type_2" to stringResource(Res.string.hint_strategy_simple_coloring_type_2),
        "hint_strategy_simple_coloring_type_2_candidate" to stringResource(Res.string.hint_strategy_simple_coloring_type_2_candidate),
        "hint_strategy_simple_coloring_type_2_startcell" to stringResource(Res.string.hint_strategy_simple_coloring_type_2_startcell),
        "hint_strategy_simple_coloring_type_2_cellgroup_a" to stringResource(Res.string.hint_strategy_simple_coloring_type_2_cellgroup_a),
        "hint_strategy_simple_coloring_type_2_cellgroup_b" to stringResource(Res.string.hint_strategy_simple_coloring_type_2_cellgroup_b),
        "hint_strategy_simple_coloring_type_2_cellgroup_a_false" to stringResource(Res.string.hint_strategy_simple_coloring_type_2_cellgroup_a_false),
        "hint_strategy_simple_coloring_type_2_cellgroup_b_false" to stringResource(Res.string.hint_strategy_simple_coloring_type_2_cellgroup_b_false),
        "hint_strategy_xy_chain" to stringResource(Res.string.hint_strategy_xy_chain),
        "hint_strategy_xy_chain_loop" to stringResource(Res.string.hint_strategy_xy_chain_loop),
        "hint_strategy_xy_chain_start" to stringResource(Res.string.hint_strategy_xy_chain_start),
        "hint_strategy_xy_chain_cells" to stringResource(Res.string.hint_strategy_xy_chain_cells),
        "hint_strategy_xy_chain_candidates" to stringResource(Res.string.hint_strategy_xy_chain_candidates),
        "hint_strategy_x_chain" to stringResource(Res.string.hint_strategy_x_chain),
        "hint_strategy_x_chain_loop" to stringResource(Res.string.hint_strategy_x_chain_loop),
        "hint_strategy_x_chain_one_endpoint" to stringResource(Res.string.hint_strategy_x_chain_one_endpoint),
        "hint_strategy_x_chain_candidate" to stringResource(Res.string.hint_strategy_x_chain_candidate),
        "hint_strategy_x_chain_start" to stringResource(Res.string.hint_strategy_x_chain_start),
        "hint_strategy_x_chain_cells" to stringResource(Res.string.hint_strategy_x_chain_cells),
        "hint_strategy_sue_de_coq" to stringResource(Res.string.hint_strategy_sue_de_coq),
        "hint_strategy_sue_de_coq_type_1" to stringResource(Res.string.hint_strategy_sue_de_coq_type_1),
        "hint_strategy_sue_de_coq_type_2" to stringResource(Res.string.hint_strategy_sue_de_coq_type_2),
        "hint_strategy_sue_de_coq_line" to stringResource(Res.string.hint_strategy_sue_de_coq_line),
        "hint_strategy_sue_de_coq_block" to stringResource(Res.string.hint_strategy_sue_de_coq_block),
        "hint_strategy_sue_de_coq_subset" to stringResource(Res.string.hint_strategy_sue_de_coq_subset),
        "hint_strategy_sue_de_coq_extra_candidate" to stringResource(Res.string.hint_strategy_sue_de_coq_extra_candidate),
        "hint_strategy_level_basic" to stringResource(Res.string.hint_strategy_level_basic),
        "hint_strategy_level_intermediate" to stringResource(Res.string.hint_strategy_level_intermediate),
        "hint_strategy_level_advanced" to stringResource(Res.string.hint_strategy_level_advanced),
        "hint_strategy_level_master" to stringResource(Res.string.hint_strategy_level_master),
        "hint_strategy_dynamic_forcing_chain" to stringResource(Res.string.hint_strategy_dynamic_forcing_chain),
        "hint_strategy_dynamic_forcing_chain_hypothesis" to stringResource(Res.string.hint_strategy_dynamic_forcing_chain_hypothesis),
        "hint_strategy_dynamic_forcing_chain_forced_move" to stringResource(Res.string.hint_strategy_dynamic_forcing_chain_forced_move),
        "hint_strategy_dynamic_forcing_chain_forced_moves" to stringResource(Res.string.hint_strategy_dynamic_forcing_chain_forced_moves),
        "hint_strategy_dynamic_forcing_chain_impossible_cell" to stringResource(Res.string.hint_strategy_dynamic_forcing_chain_impossible_cell),
        "puzzle_has_no_solution" to stringResource(Res.string.puzzle_has_no_solution),
        "puzzle_has_multiple_solutions" to stringResource(Res.string.puzzle_has_multiple_solutions),
        "rating_stop_after_n_steps" to stringResource(Res.string.rating_stop_after_n_steps),
        "rating_puzzle_used_strategies" to stringResource(Res.string.rating_puzzle_used_strategies),
        "rating_puzzle_level" to stringResource(Res.string.rating_puzzle_level),
        "rating_puzzle_rating_value" to stringResource(Res.string.rating_puzzle_rating_value)
    )
    val nakedGroupHouseTemplates = mapOf(
        1 to pluralStringResource(Res.plurals.hint_strategy_naked_group_house, 1, 1, "%1\$s"),
        2 to pluralStringResource(Res.plurals.hint_strategy_naked_group_house, 2, 2, "%1\$s"),
        3 to pluralStringResource(Res.plurals.hint_strategy_naked_group_house, 3, 3, "%1\$s"),
        4 to pluralStringResource(Res.plurals.hint_strategy_naked_group_house, 4, 4, "%1\$s"),
        5 to pluralStringResource(Res.plurals.hint_strategy_naked_group_house, 5, 5, "%1\$s"),
        6 to pluralStringResource(Res.plurals.hint_strategy_naked_group_house, 6, 6, "%1\$s"),
        7 to pluralStringResource(Res.plurals.hint_strategy_naked_group_house, 7, 7, "%1\$s"),
        8 to pluralStringResource(Res.plurals.hint_strategy_naked_group_house, 8, 8, "%1\$s"),
        9 to pluralStringResource(Res.plurals.hint_strategy_naked_group_house, 9, 9, "%1\$s")
    )

    return remember(templates, nakedGroupHouseTemplates) {
        LocalizedSolverStringResolver(
            templates,
            mapOf("hint_strategy_naked_group_house" to nakedGroupHouseTemplates)
        )
    }
}

private class LocalizedSolverStringResolver(
    private val templates: Map<String, String>,
    private val pluralTemplates: Map<String, Map<Int, String>>
) : StringResolver {
    override fun getString(stringRes: String, vararg formatArgs: Any): String {
        val template = templates[stringRes] ?: return DefaultStringResolver.getString(stringRes, *formatArgs)
        return format(template, formatArgs)
    }

    override fun getQuantityString(pluralsRes: String, quantity: Int, vararg formatArgs: Any): String {
        val template = pluralTemplates[pluralsRes]?.get(quantity)
            ?: return DefaultStringResolver.getQuantityString(pluralsRes, quantity, *formatArgs)
        return format(template, formatArgs)
    }

    private fun format(template: String, formatArgs: Array<out Any>): String {
        var formatted = template
        formatArgs.forEachIndexed { index, argument ->
            val position = index + 1
            formatted = formatted
                .replace("%$position\$s", argument.toString())
                .replace("%$position\$d", argument.toString())
        }
        return formatted
    }
}
