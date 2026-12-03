package com.example.mobileapp.feature.settings

import androidx.annotation.StringRes
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.example.mobileapp.R
import com.example.mobileapp.data.ThemeMode

private val themeLabels = linkedMapOf(
    ThemeMode.System to R.string.appearance_system,
    ThemeMode.Light to R.string.appearance_light,
    ThemeMode.Dark to R.string.appearance_dark,
)

private val languageLabels = linkedMapOf(
    "" to R.string.appearance_system,
    "ru" to R.string.language_russian,
    "kk" to R.string.language_kazakh,
    "en" to R.string.language_english,
)

@Composable
internal fun AppearanceScreen(
    theme: ThemeMode,
    saveStatus: SaveStatus,
    languageTag: String,
    onThemeSelected: (ThemeMode) -> Unit,
    onLanguageSelected: (String) -> Unit,
    onBack: () -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    Scaffold(containerColor = colors.background) { insets ->
        Box(Modifier.fillMaxSize().padding(insets), contentAlignment = Alignment.TopCenter) {
            Column(
                modifier = Modifier.widthIn(max = 536.dp).fillMaxWidth()
                    .verticalScroll(rememberScrollState()).padding(horizontal = 24.dp, vertical = 20.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                TextButton(onClick = onBack, modifier = Modifier.heightIn(min = 48.dp)) {
                    Text(stringResource(R.string.appearance_back))
                }
                Text(
                    text = stringResource(R.string.appearance_title),
                    style = MaterialTheme.typography.headlineMedium,
                    modifier = Modifier.semantics { heading() },
                )
                PreferenceOptions(
                    label = R.string.appearance_theme,
                    choices = themeLabels,
                    selected = theme,
                    enabled = saveStatus != SaveStatus.Saving,
                    onSelected = onThemeSelected,
                )
                if (saveStatus == SaveStatus.Failed) {
                    Text(stringResource(R.string.appearance_save_error), color = colors.error)
                }
                PreferenceOptions(
                    label = R.string.appearance_language,
                    choices = languageLabels,
                    selected = languageTag.substringBefore('-'),
                    enabled = true,
                    onSelected = onLanguageSelected,
                )
            }
        }
    }
}

@Composable
private fun <T> PreferenceOptions(
    @StringRes label: Int,
    choices: Map<T, Int>,
    selected: T,
    enabled: Boolean,
    onSelected: (T) -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(stringResource(label), modifier = Modifier.semantics { heading() }, style = MaterialTheme.typography.titleMedium)
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = MaterialTheme.shapes.large,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        ) {
            Column(Modifier.selectableGroup().padding(vertical = 4.dp)) {
                for ((value, name) in choices) {
                    Row(
                        modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
                            .selectable(value == selected, enabled = enabled, role = Role.RadioButton) { onSelected(value) }
                            .padding(horizontal = 16.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        RadioButton(selected = value == selected, onClick = null, enabled = enabled)
                        Text(stringResource(name))
                    }
                }
            }
        }
    }
}
