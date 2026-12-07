package com.example.murekkep.ui.onboarding

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.intl.LocaleList
import androidx.compose.ui.unit.dp
import com.example.murekkep.R
import com.example.murekkep.data.preferences.EducationLevel
import com.example.murekkep.ui.components.MurekkepMark
import com.example.murekkep.ui.components.PaperPanel

internal val NameKeyboardOptions = KeyboardOptions(
    capitalization = KeyboardCapitalization.Words,
    autoCorrectEnabled = false,
    hintLocales = LocaleList("tr-TR")
)

@Composable
internal fun ProfileSetupScreen(
    status: ProfileSetupStatus,
    form: NameStepForm,
    education: EducationStepForm,
    onNameChange: (String) -> Unit,
    onContinue: () -> Unit,
    onSkip: () -> Unit,
    onSelectEducation: (EducationLevel) -> Unit,
    onContinueWithEducation: () -> Unit,
    onRetry: () -> Unit,
    preferencesContent: @Composable () -> Unit
) {
    Scaffold { insets ->
        Box(Modifier.fillMaxSize().padding(insets).consumeWindowInsets(insets)) {
            when (status) {
                ProfileSetupStatus.LOADING -> CircularProgressIndicator(Modifier.align(Alignment.Center))

                ProfileSetupStatus.LOAD_ERROR -> Column(
                    modifier = Modifier.align(Alignment.Center).padding(16.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(stringResource(R.string.onboarding_load_error))
                    TextButton(onClick = onRetry) {
                        Text(stringResource(R.string.retry))
                    }
                }

                ProfileSetupStatus.NAME_REQUIRED -> Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .imePadding()
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = 16.dp, vertical = 24.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    MurekkepMark(Modifier.size(80.dp))
                    Text(
                        text = stringResource(R.string.onboarding_name_title),
                        style = MaterialTheme.typography.headlineSmall,
                        modifier = Modifier.semantics { heading() }
                    )
                    PaperPanel(Modifier.fillMaxWidth()) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            OutlinedTextField(
                                value = form.name,
                                onValueChange = onNameChange,
                                modifier = Modifier.fillMaxWidth(),
                                enabled = !form.isSaving,
                                singleLine = true,
                                keyboardOptions = NameKeyboardOptions,
                                shape = MaterialTheme.shapes.small,
                                isError = form.error == R.string.onboarding_name_length_error,
                                label = { Text(stringResource(R.string.onboarding_name_label)) },
                                supportingText = form.error?.let { error ->
                                    { Text(stringResource(error)) }
                                }
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.End,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                TextButton(onClick = onSkip, enabled = !form.isSaving) {
                                    Text(stringResource(R.string.onboarding_skip))
                                }
                                Button(onClick = onContinue, enabled = !form.isSaving, shape = MaterialTheme.shapes.small) {
                                    Text(stringResource(R.string.onboarding_continue))
                                }
                            }
                        }
                    }
                }

                ProfileSetupStatus.EDUCATION_REQUIRED -> EducationStepScreen(
                    form = education,
                    onSelect = onSelectEducation,
                    onContinue = onContinueWithEducation
                )

                ProfileSetupStatus.PREFERENCES_REQUIRED -> preferencesContent()
                ProfileSetupStatus.COMPLETE -> Unit
            }
        }
    }
}
