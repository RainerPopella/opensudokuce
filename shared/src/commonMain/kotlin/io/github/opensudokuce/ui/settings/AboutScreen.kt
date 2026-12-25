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

package io.github.opensudokuce.ui.settings

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.opensudokuce.ui.common.IconGap
import io.github.opensudokuce.ui.common.IconLabel
import io.github.opensudokuce.ui.common.verticalScrollIndicator
import io.github.opensudokuce.ui.common.LocalWindowSizing
import io.github.opensudokuce.ui.common.listSidePadding
import io.github.opensudokuce.OpenSudokuVersion
import io.github.opensudokuce.ui.common.OpenSudokuTopBar
import io.github.opensudokuce.ui.control.SudokuIcons
import io.github.opensudokuce.ui.theme.LocalSudokuColors
import io.github.opensudokuce.ui.tv.remoteInitialFocus
import io.github.opensudokuce.ui.tv.remoteReadable
import io.github.opensudokuce.ui.tv.remoteScroll
import opensudoku.shared.generated.resources.Res
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource
import opensudoku.shared.generated.resources.about
import opensudoku.shared.generated.resources.andreas_pettersson_andyrn_t_me_anenasa_bart_uliasz_bebehei_bittin_ceskydj_christian_weiske_cweiske_claudio_strizzolo_cyclingcat_diego_pierotto_dragos_miron_dream_x_e2eeaes256_erik_dorner_ettore_atalan_fabpolli_gallegonovato_gokay_can_kayki_guy_teube_hamburger2048_jens_persson_joan_montane_joaquim_pedroto_costa_joonas_reinholm_jose_m_kaajjo_kevinshq_laur_libor_rejc_luan_m_d_lima_lula_bye_madcrow_maksim_220_manuel_tassi_martin_helff_martin_sobola_michalis_michte_muha_aliss_nico_one_lonelychinaday_oguz_ersen_paulo_schopf_poesty_li_porrumentzio_rainer_popella_rainslide_ssantos_stankendesokies_stunkymonkey_tetify_tubix_vit_hnilica_xavier_forestier_yurt_page_zatrit_oscar_garcia_amor_stefan_zaharia_anishprabu_t
import opensudoku.shared.generated.resources.app_icon
import opensudoku.shared.generated.resources.app_name
import opensudoku.shared.generated.resources.bart_uliasz
import opensudoku.shared.generated.resources.community_edition
import opensudoku.shared.generated.resources.contributors_2
import opensudoku.shared.generated.resources.current_developers_label
import opensudoku.shared.generated.resources.features
import opensudoku.shared.generated.resources.home_page_label
import opensudoku.shared.generated.resources.homepage
import opensudoku.shared.generated.resources.homepage_introduction
import opensudoku.shared.generated.resources.licensed_under_the_gnu_general_public_license_v3_0_gpl_3_0
import opensudoku.shared.generated.resources.licenses
import opensudoku.shared.generated.resources.localization_contributors_label
import opensudoku.shared.generated.resources.old_developers_label
import opensudoku.shared.generated.resources.oscar_garcia_amor_roman_masek
import opensudoku.shared.generated.resources.privacy_policy
import opensudoku.shared.generated.resources.privacy_policy_url
import opensudoku.shared.generated.resources.rainer_popella_nik_clayton_sergey_pimanov_tacothedank_steve3424_chris_lane_justin_nordin_jesus_fuentes_daniel
import opensudoku.shared.generated.resources.short_app_description
import opensudoku.shared.generated.resources.about_feature_no_ads
import opensudoku.shared.generated.resources.about_feature_puzzle_sources
import opensudoku.shared.generated.resources.about_feature_game_stats
import opensudoku.shared.generated.resources.about_feature_hint_strategies
import opensudoku.shared.generated.resources.about_feature_file_import_export
import opensudoku.shared.generated.resources.about_feature_themes
import opensudoku.shared.generated.resources.about_feature_input_modes
import opensudoku.shared.generated.resources.about_feature_pencil_marks
import opensudoku.shared.generated.resources.about_feature_more

@Composable
fun AboutScreen(
    onNavigateBack: () -> Unit,
    onLicensesClicked: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = LocalSudokuColors.current

    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = colors.background,
        topBar = {
            OpenSudokuTopBar(
                title = stringResource(Res.string.about),
                onNavigateBack = onNavigateBack
            )
        }
    ) { paddingValues ->
        val scrollState = rememberScrollState()
        AboutContent(
            onLicensesClicked = onLicensesClicked,
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
                .remoteInitialFocus()
                .verticalScrollIndicator(scrollState, colors.uiTextSecondary, isInside = true)
                .remoteScroll(scrollState)
                .verticalScroll(scrollState)
                .padding(horizontal = maxOf(20.dp, LocalWindowSizing.current.listSidePadding()), vertical = 16.dp)
        )
    }
}

@Composable
fun AboutContent(
    onLicensesClicked: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = LocalSudokuColors.current
    val uriHandler = LocalUriHandler.current

    Column(
        modifier = modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        // App Header
        Image(
            painter = painterResource(Res.drawable.app_icon),
            contentDescription = null,
            modifier = Modifier
                .size(64.dp)
                .clip(RoundedCornerShape(16.dp))
        )

        Spacer(modifier = Modifier.height(10.dp))

        Text(
            text = stringResource(Res.string.app_name),
            fontSize = 22.sp,
            fontWeight = FontWeight.Bold,
            color = colors.uiText
        )

        Text(
            text = stringResource(Res.string.community_edition),
            fontSize = 14.sp,
            fontWeight = FontWeight.SemiBold,
            color = colors.uiText
        )

        Text(
            text = "v.${OpenSudokuVersion.displayName}",
            fontSize = 14.sp,
            fontWeight = FontWeight.SemiBold,
            color = colors.activeModeBackground
        )

        Spacer(modifier = Modifier.height(10.dp))

        Text(
            text = stringResource(Res.string.short_app_description),
            fontSize = 13.sp,
            color = colors.uiTextSecondary,
            textAlign = TextAlign.Center
        )

        Spacer(modifier = Modifier.height(16.dp))

        // Features Section
        AboutSectionCard(title = stringResource(Res.string.features), modifier = Modifier.remoteReadable()) {
            val features = listOf(
                stringResource(Res.string.about_feature_no_ads),
                stringResource(Res.string.about_feature_puzzle_sources),
                stringResource(Res.string.about_feature_game_stats),
                stringResource(Res.string.about_feature_hint_strategies),
                stringResource(Res.string.about_feature_file_import_export),
                stringResource(Res.string.about_feature_themes),
                stringResource(Res.string.about_feature_input_modes),
                stringResource(Res.string.about_feature_pencil_marks),
                stringResource(Res.string.about_feature_more)
            )
            features.forEach { feature ->
                Row(
                    modifier = Modifier.padding(vertical = 2.dp),
                    verticalAlignment = Alignment.Top
                ) {
                    Text(
                        text = "•",
                        fontSize = 13.sp,
                        color = colors.keypadButtonContent.copy(alpha = 0.6f),
                        modifier = Modifier.width(14.dp)
                    )
                    Text(
                        text = feature,
                        fontSize = 12.sp,
                        color = colors.keypadButtonContent,
                        lineHeight = 17.sp
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        // Web Links Section
        AboutSectionCard(title = stringResource(Res.string.home_page_label)) {
            Text(
                text = stringResource(Res.string.homepage_introduction),
                fontSize = 12.sp,
                color = colors.keypadButtonContent,
                lineHeight = 16.sp
            )
            Spacer(modifier = Modifier.height(8.dp))
            val homepage = stringResource(Res.string.homepage)
            ClickableLinkButton(
                icon = SudokuIcons.Globe,
                title = homepage,
                onClick = { uriHandler.openUri(homepage) }
            )
        }

        Spacer(modifier = Modifier.height(12.dp))

        AboutSectionCard(title = stringResource(Res.string.privacy_policy)) {
            val privacyPolicyUrl = stringResource(Res.string.privacy_policy_url)
            ClickableLinkButton(
                icon = SudokuIcons.Lock,
                title = privacyPolicyUrl,
                onClick = { uriHandler.openUri(privacyPolicyUrl) }
            )
        }

        Spacer(modifier = Modifier.height(12.dp))

        // Credits Section
        AboutSectionCard(title = stringResource(Res.string.current_developers_label)) {
            Text(
                text = stringResource(Res.string.bart_uliasz),
                fontSize = 13.sp,
                fontWeight = FontWeight.SemiBold,
                color = colors.uiText
            )
        }

        Spacer(modifier = Modifier.height(12.dp))

        AboutSectionCard(title = stringResource(Res.string.old_developers_label)) {
            Text(
                text = stringResource(Res.string.oscar_garcia_amor_roman_masek),
                fontSize = 12.sp,
                color = colors.uiTextSecondary,
                lineHeight = 18.sp
            )
        }

        Spacer(modifier = Modifier.height(12.dp))

        AboutSectionCard(title = stringResource(Res.string.contributors_2)) {
            Text(
                text = stringResource(Res.string.rainer_popella_nik_clayton_sergey_pimanov_tacothedank_steve3424_chris_lane_justin_nordin_jesus_fuentes_daniel),
                fontSize = 12.sp,
                color = colors.uiTextSecondary,
                lineHeight = 18.sp
            )
        }

        Spacer(modifier = Modifier.height(12.dp))

        AboutSectionCard(title = stringResource(Res.string.localization_contributors_label)) {
            Text(
                text = stringResource(Res.string.andreas_pettersson_andyrn_t_me_anenasa_bart_uliasz_bebehei_bittin_ceskydj_christian_weiske_cweiske_claudio_strizzolo_cyclingcat_diego_pierotto_dragos_miron_dream_x_e2eeaes256_erik_dorner_ettore_atalan_fabpolli_gallegonovato_gokay_can_kayki_guy_teube_hamburger2048_jens_persson_joan_montane_joaquim_pedroto_costa_joonas_reinholm_jose_m_kaajjo_kevinshq_laur_libor_rejc_luan_m_d_lima_lula_bye_madcrow_maksim_220_manuel_tassi_martin_helff_martin_sobola_michalis_michte_muha_aliss_nico_one_lonelychinaday_oguz_ersen_paulo_schopf_poesty_li_porrumentzio_rainer_popella_rainslide_ssantos_stankendesokies_stunkymonkey_tetify_tubix_vit_hnilica_xavier_forestier_yurt_page_zatrit_oscar_garcia_amor_stefan_zaharia_anishprabu_t),
                fontSize = 12.sp,
                color = colors.uiTextSecondary,
                lineHeight = 18.sp
            )
        }

        Spacer(modifier = Modifier.height(16.dp))

        Text(
            text = stringResource(Res.string.licensed_under_the_gnu_general_public_license_v3_0_gpl_3_0),
            fontSize = 11.sp,
            color = colors.uiTextSecondary.copy(alpha = 0.8f),
            textAlign = TextAlign.Center
        )

        Spacer(modifier = Modifier.height(8.dp))

        ClickableLinkButton(
            icon = SudokuIcons.File,
            title = stringResource(Res.string.licenses),
            onClick = onLicensesClicked
        )

        Spacer(modifier = Modifier.height(8.dp))
    }
}

@Composable
private fun AboutSectionCard(
    title: String,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    val colors = LocalSudokuColors.current

    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(colors.keypadButtonBackground.copy(alpha = 0.6f))
            .padding(14.dp)
    ) {
        Text(
            text = title,
            fontSize = 13.sp,
            fontWeight = FontWeight.Bold,
            color = colors.uiText
        )
        Spacer(modifier = Modifier.height(6.dp))
        content()
    }
}

@Composable
private fun ClickableLinkButton(
    icon: ImageVector,
    title: String,
    onClick: () -> Unit
) {
    val colors = LocalSudokuColors.current

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(8.dp))
            .background(colors.keypadButtonBackground)
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 8.dp)
    ) {
        IconLabel(
            icon = icon,
            gap = IconGap.WIDE,
            text = title,
            fontSize = 12.sp,
            fontWeight = FontWeight.SemiBold,
            color = colors.activeModeBackground
        )
    }
}
