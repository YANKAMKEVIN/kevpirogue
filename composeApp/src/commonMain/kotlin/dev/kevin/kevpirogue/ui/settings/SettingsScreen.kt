package dev.kevin.kevpirogue.ui.settings

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import dev.kevin.kevpirogue.presentation.settings.SettingsEvent
import dev.kevin.kevpirogue.presentation.settings.SettingsUiState
import dev.kevin.kevpirogue.presentation.settings.SettingsViewModel
import dev.kevin.kevpirogue.resources.Res
import dev.kevin.kevpirogue.resources.back
import dev.kevin.kevpirogue.resources.how_1
import dev.kevin.kevpirogue.resources.how_2
import dev.kevin.kevpirogue.resources.how_3
import dev.kevin.kevpirogue.resources.how_4
import dev.kevin.kevpirogue.resources.how_title
import dev.kevin.kevpirogue.resources.language_device
import dev.kevin.kevpirogue.resources.settings_fair
import dev.kevin.kevpirogue.resources.settings_haptics
import dev.kevin.kevpirogue.resources.settings_language
import dev.kevin.kevpirogue.resources.settings_music
import dev.kevin.kevpirogue.resources.settings_reset
import dev.kevin.kevpirogue.resources.settings_reset_confirm
import dev.kevin.kevpirogue.resources.settings_sfx
import dev.kevin.kevpirogue.resources.settings_title
import dev.kevin.kevpirogue.resources.settings_version
import dev.kevin.kevpirogue.ui.components.AppButton
import dev.kevin.kevpirogue.ui.components.MenuScaffold
import dev.kevin.kevpirogue.ui.components.Panel
import dev.kevin.kevpirogue.ui.theme.FleuveTheme
import dev.kevin.kevpirogue.ui.theme.ProueColors
import dev.kevin.kevpirogue.ui.theme.Spacing
import dev.kevin.kit.ui.i18n.LanguageChoices
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel

@Composable
fun SettingsScreen(viewModel: SettingsViewModel = koinViewModel()) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    SettingsScreenContent(state, viewModel::onEvent)
}

@Composable
fun SettingsScreenContent(
    state: SettingsUiState,
    onEvent: (SettingsEvent) -> Unit,
) {
    MenuScaffold(stringResource(Res.string.settings_title), stringResource(Res.string.back), {
        onEvent(SettingsEvent.BackClicked)
    }, "ecran-reglages") {
        Column(
            Modifier.verticalScroll(rememberScrollState()).padding(bottom = Spacing.xl),
            verticalArrangement = Arrangement.spacedBy(Spacing.m),
        ) {
            Panel(Modifier.fillMaxWidth()) {
                Volume(stringResource(Res.string.settings_music), state.music, "musique") { onEvent(SettingsEvent.MusicChanged(it)) }
                Volume(stringResource(Res.string.settings_sfx), state.sfx, "bruitages") { onEvent(SettingsEvent.SfxChanged(it)) }
                Row(
                    Modifier
                        .fillMaxWidth()
                        .toggleable(state.haptics, role = Role.Switch) { onEvent(SettingsEvent.HapticsToggled) }
                        .testTag("vibrations"),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(stringResource(Res.string.settings_haptics), style = FleuveTheme.type.bodyStrong, modifier = Modifier.weight(1f))
                    Switch(
                        checked = state.haptics,
                        onCheckedChange = null,
                        colors =
                            SwitchDefaults.colors(
                                checkedTrackColor = ProueColors.Coque,
                                checkedThumbColor = ProueColors.Frise,
                                checkedBorderColor = ProueColors.Frise,
                                uncheckedTrackColor = ProueColors.Planche,
                                uncheckedThumbColor = ProueColors.ChauxPassee,
                                uncheckedBorderColor = ProueColors.ChauxPassee,
                            ),
                    )
                }
            }
            Panel(Modifier.fillMaxWidth()) {
                Text(
                    stringResource(Res.string.settings_language),
                    style = FleuveTheme.type.heading,
                    modifier = Modifier.semantics { heading() },
                )
                LanguageChoices(stringResource(Res.string.language_device), FleuveTheme.type.bodyStrong, ProueColors.Frise)
            }
            Panel(Modifier.fillMaxWidth()) {
                Text(stringResource(Res.string.how_title), style = FleuveTheme.type.heading, modifier = Modifier.semantics { heading() })
                listOf(Res.string.how_1, Res.string.how_2, Res.string.how_3, Res.string.how_4).forEach {
                    Text(stringResource(it), style = FleuveTheme.type.body)
                }
            }
            Panel(Modifier.fillMaxWidth()) {
                Text(stringResource(Res.string.settings_fair), style = FleuveTheme.type.body)
            }
            AppButton(
                stringResource(if (state.isResetArmed) Res.string.settings_reset_confirm else Res.string.settings_reset),
                { onEvent(SettingsEvent.ResetClicked) },
                Modifier.fillMaxWidth().testTag("effacer"),
                small = true,
            )
            Text(
                stringResource(Res.string.settings_version, state.version),
                style = FleuveTheme.type.caption,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }
}

@Composable
private fun Volume(
    label: String,
    value: Float,
    tag: String,
    onChange: (Float) -> Unit,
) {
    Text(label, style = FleuveTheme.type.bodyStrong)
    Slider(
        value = value,
        onValueChange = onChange,
        colors =
            SliderDefaults.colors(
                thumbColor = ProueColors.Frise,
                activeTrackColor = ProueColors.Frise,
                inactiveTrackColor = ProueColors.Planche,
            ),
        modifier = Modifier.fillMaxWidth().testTag(tag).semantics { contentDescription = label },
    )
}
