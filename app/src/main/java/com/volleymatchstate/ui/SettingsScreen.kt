package com.volleymatchstate.ui

import androidx.activity.compose.BackHandler
import androidx.annotation.StringRes
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Card
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.volleymatchstate.AppLanguage
import com.volleymatchstate.R

/**
 * Entries of the settings menu. A new settings page needs an entry here
 * and a branch in the `when` of [SettingsScreen].
 */
private enum class SettingsSection(
    @StringRes val titleRes: Int,
    @StringRes val summaryRes: Int,
) {
    LANGUAGE(R.string.language_title, R.string.language_summary),
    DISPLAY(R.string.display_title, R.string.display_summary),
    SUBSTITUTION_RULES(R.string.rules_title, R.string.rules_summary),
}

private val substitutionRules = listOf(
    R.string.rules_limit_heading to R.string.rules_limit_body,
    R.string.rules_starter_heading to R.string.rules_starter_body,
    R.string.rules_substitute_heading to R.string.rules_substitute_body,
    R.string.rules_example_heading to R.string.rules_example_body,
    R.string.rules_app_heading to R.string.rules_app_body,
    R.string.rules_libero_heading to R.string.rules_libero_body,
    R.string.rules_excluded_heading to R.string.rules_excluded_body,
)

/** Settings menu; selecting an entry opens its page. */
@Composable
fun SettingsScreen(
    language: AppLanguage,
    onLanguage: (AppLanguage) -> Unit,
    keepScreenOn: Boolean,
    onKeepScreenOn: (Boolean) -> Unit,
    onBack: () -> Unit,
) {
    var section by rememberSaveable { mutableStateOf<SettingsSection?>(null) }
    val goBack = { if (section == null) onBack() else section = null }
    BackHandler(onBack = goBack)

    Column(Modifier.fillMaxSize().padding(16.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                stringResource(section?.titleRes ?: R.string.settings),
                Modifier.weight(1f),
                style = MaterialTheme.typography.headlineSmall,
            )
            TextButton(onClick = goBack) { Text(stringResource(R.string.back)) }
        }
        // Each page starts at its own top.
        key(section) {
            Column(
                Modifier.fillMaxWidth().verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                val selected = section
                if (selected == null) {
                    SettingsSection.entries.forEach { entry ->
                        MenuEntry(entry) { section = entry }
                    }
                } else {
                    when (selected) {
                        SettingsSection.LANGUAGE -> LanguagePage(language, onLanguage)
                        SettingsSection.DISPLAY -> DisplayPage(keepScreenOn, onKeepScreenOn)
                        SettingsSection.SUBSTITUTION_RULES -> RulesPage()
                    }
                }
            }
        }
    }
}

@Composable
private fun MenuEntry(section: SettingsSection, onClick: () -> Unit) {
    Card(Modifier.fillMaxWidth().clickable(onClick = onClick)) {
        Column(Modifier.padding(16.dp)) {
            Text(stringResource(section.titleRes), style = MaterialTheme.typography.titleMedium)
            Text(stringResource(section.summaryRes), style = MaterialTheme.typography.bodyMedium)
        }
    }
}

@Composable
private fun LanguagePage(selected: AppLanguage, onSelect: (AppLanguage) -> Unit) {
    AppLanguage.entries.forEach { language ->
        Row(
            Modifier.fillMaxWidth()
                .selectable(selected = language == selected) { onSelect(language) }
                .padding(vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            RadioButton(selected = language == selected, onClick = null)
            Text(
                stringResource(language.labelRes),
                Modifier.padding(start = 12.dp),
                style = MaterialTheme.typography.bodyLarge,
            )
        }
    }
}

@Composable
private fun DisplayPage(keepScreenOn: Boolean, onKeepScreenOn: (Boolean) -> Unit) {
    Row(
        Modifier.fillMaxWidth()
            .toggleable(value = keepScreenOn, onValueChange = onKeepScreenOn)
            .padding(vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            stringResource(R.string.keep_screen_on),
            Modifier.weight(1f).padding(end = 12.dp),
            style = MaterialTheme.typography.bodyLarge,
        )
        Switch(checked = keepScreenOn, onCheckedChange = null)
    }
}

@Composable
private fun RulesPage() {
    substitutionRules.forEach { (heading, body) ->
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(stringResource(heading), style = MaterialTheme.typography.titleMedium)
            Text(stringResource(body), style = MaterialTheme.typography.bodyLarge)
        }
    }
}
