package arg.adegtiarev.heartratetraining.ui

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import arg.adegtiarev.heartratetraining.R
import arg.adegtiarev.heartratetraining.workout.Sex
import java.text.DecimalFormatSymbols

@Composable
internal fun RiderProfileForm(modifier: Modifier, state: SettingsEditorState.Editing, model: SettingsViewModel) {
    val draft = state.profile
    val showErrors = state.showErrors && state.profileInvalid
    val locale = LocalConfiguration.current.locales[0]
    val decimal = remember(locale) { DecimalFormatSymbols.getInstance(locale).decimalSeparator }
    Surface(modifier = modifier.fillMaxWidth(), shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surfaceContainerLow) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(stringResource(R.string.profile_title), Modifier.semantics { heading() },
                style = MaterialTheme.typography.titleMedium)
            Text(stringResource(R.string.profile_explanation), style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text(stringResource(R.string.profile_sex), style = MaterialTheme.typography.labelLarge)
            FlowRow(Modifier.selectableGroup(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                for (sex in Sex.entries) {
                    FilterChip(selected = draft.sex == sex, onClick = { model.setSex(sex) }, enabled = !state.saving,
                        label = { Text(stringResource(if (sex == Sex.Male) R.string.profile_male else R.string.profile_female)) })
                }
            }
            if (showErrors && draft.sex == null) {
                Text(stringResource(R.string.profile_sex_error), color = MaterialTheme.colorScheme.error)
            }
            OutlinedTextField(value = draft.age, onValueChange = model::setAge, enabled = !state.saving, singleLine = true,
                modifier = Modifier.fillMaxWidth().keepVisibleWithKeyboard().testTag("profile-age"),
                label = { Text(stringResource(R.string.profile_age)) }, isError = showErrors && draft.years == null,
                supportingText = if (showErrors && draft.years == null) {
                    { Text(stringResource(R.string.profile_age_error)) }
                } else null,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number, imeAction = ImeAction.Next))
            OutlinedTextField(value = draft.weight.replace('.', decimal), onValueChange = { model.setWeight(it.replace(decimal, '.')) },
                enabled = !state.saving, singleLine = true,
                modifier = Modifier.fillMaxWidth().keepVisibleWithKeyboard().testTag("profile-weight"),
                label = { Text(stringResource(R.string.profile_weight)) }, isError = showErrors && draft.kg == null,
                supportingText = if (showErrors && draft.kg == null) {
                    { Text(stringResource(R.string.profile_weight_error)) }
                } else null,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal, imeAction = ImeAction.Done))
            if (!draft.empty) {
                TextButton(onClick = model::clearProfile, enabled = !state.saving) {
                    Text(stringResource(R.string.profile_clear))
                }
            }
        }
    }
}
