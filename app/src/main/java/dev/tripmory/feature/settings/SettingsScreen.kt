package dev.tripmory.feature.settings

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import dev.tripmory.R
import dev.tripmory.core.domain.amap.GeocodeFailureKind
import dev.tripmory.ui.components.GlassTabBarDefaults
import dev.tripmory.ui.components.IosCard
import dev.tripmory.ui.components.IosDivider
import dev.tripmory.ui.components.IosPrimaryButton
import dev.tripmory.ui.components.IosScreenTitle
import dev.tripmory.ui.components.IosSecondaryButton
import dev.tripmory.ui.components.IosSectionHeader
import dev.tripmory.ui.components.IosTextButton
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

private val hiddenAtFormatter: DateTimeFormatter =
    DateTimeFormatter.ofPattern("yyyy.MM.dd HH:mm", Locale.ROOT)

private const val AMAP_PRIVACY_URL = "https://lbs.amap.com/pages/privacy/"
private const val AMAP_CONSOLE_URL = "https://console.amap.com/dev/key"

@Composable
fun SettingsScreen(
    uiState: SettingsUiState,
    onRestoreTrip: (String) -> Unit,
    onAmapKeyInputChanged: (String) -> Unit,
    onSaveAmapKey: () -> Unit,
    onClearAmapKey: () -> Unit,
    onAmapConsentChanged: (Boolean) -> Unit,
    onRetryLocationEnrichment: () -> Unit,
    onAiKeyInputChanged: (String) -> Unit,
    onSaveAiKey: () -> Unit,
    onClearAiKey: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var showConsentDialog by rememberSaveable { mutableStateOf(false) }
    var showClearKeyDialog by rememberSaveable { mutableStateOf(false) }
    val uriHandler = LocalUriHandler.current

    if (uiState.loading) {
        Box(
            modifier = modifier.fillMaxSize(),
            contentAlignment = Alignment.Center,
        ) {
            CircularProgressIndicator()
        }
        return
    }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .navigationBarsPadding(),
        contentPadding = PaddingValues(
            start = 20.dp,
            end = 20.dp,
            top = 12.dp,
            bottom = GlassTabBarDefaults.contentClearance,
        ),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        item {
            IosScreenTitle(title = stringResource(R.string.settings_title))
        }

        item {
            AiSettingsCard(
                uiState = uiState,
                onAiKeyInputChanged = onAiKeyInputChanged,
                onSaveAiKey = onSaveAiKey,
                onClearAiKey = onClearAiKey,
            )
        }

        item {
            AmapSettingsCard(
                uiState = uiState,
                onAmapKeyInputChanged = onAmapKeyInputChanged,
                onSaveAmapKey = onSaveAmapKey,
                onRequestClearKey = { showClearKeyDialog = true },
                onAmapConsentChecked = { checked ->
                    if (checked) {
                        showConsentDialog = true
                    } else {
                        onAmapConsentChanged(false)
                    }
                },
                onRetryLocationEnrichment = onRetryLocationEnrichment,
                onOpenConsole = {
                    runCatching { uriHandler.openUri(AMAP_CONSOLE_URL) }
                },
            )
        }

        item {
            IosSectionHeader(
                text = stringResource(R.string.settings_hidden_title),
                modifier = Modifier.padding(top = 6.dp),
            )
        }

        if (uiState.hiddenTrips.isEmpty()) {
            item {
                HiddenTripsEmptyCard()
            }
        } else {
            items(
                items = uiState.hiddenTrips,
                key = { it.tripId },
            ) { trip ->
                HiddenTripCard(
                    trip = trip,
                    onRestore = { onRestoreTrip(trip.tripId) },
                )
            }
        }
    }

    if (showConsentDialog) {
        AlertDialog(
            onDismissRequest = { showConsentDialog = false },
            shape = RoundedCornerShape(28.dp),
            containerColor = MaterialTheme.colorScheme.surface,
            title = { Text(stringResource(R.string.settings_amap_consent_dialog_title)) },
            text = {
                Column(
                    modifier = Modifier
                        .heightIn(max = 420.dp)
                        .verticalScroll(rememberScrollState()),
                ) {
                    Text(stringResource(R.string.settings_amap_consent_dialog_body))
                    TextButton(
                        onClick = {
                            runCatching { uriHandler.openUri(AMAP_PRIVACY_URL) }
                        },
                    ) {
                        Text(stringResource(R.string.settings_amap_privacy_policy))
                    }
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        showConsentDialog = false
                        onAmapConsentChanged(true)
                    },
                ) {
                    Text(stringResource(R.string.settings_amap_consent_confirm))
                }
            },
            dismissButton = {
                TextButton(onClick = { showConsentDialog = false }) {
                    Text(stringResource(R.string.settings_amap_consent_cancel))
                }
            },
        )
    }

    if (showClearKeyDialog) {
        AlertDialog(
            onDismissRequest = { showClearKeyDialog = false },
            shape = RoundedCornerShape(28.dp),
            containerColor = MaterialTheme.colorScheme.surface,
            title = { Text(stringResource(R.string.settings_amap_clear_confirm_title)) },
            text = { Text(stringResource(R.string.settings_amap_clear_confirm_body)) },
            confirmButton = {
                TextButton(
                    onClick = {
                        showClearKeyDialog = false
                        onClearAmapKey()
                    },
                ) {
                    Text(stringResource(R.string.settings_amap_clear_confirm_yes))
                }
            },
            dismissButton = {
                TextButton(onClick = { showClearKeyDialog = false }) {
                    Text(stringResource(R.string.settings_amap_clear_confirm_cancel))
                }
            },
        )
    }
}

@Composable
private fun AiSettingsCard(
    uiState: SettingsUiState,
    onAiKeyInputChanged: (String) -> Unit,
    onSaveAiKey: () -> Unit,
    onClearAiKey: () -> Unit,
) {
    IosCard(modifier = Modifier.fillMaxWidth()) {
        Text(
            text = stringResource(R.string.settings_ai_title),
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onSurface,
        )
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = stringResource(R.string.settings_ai_note),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Spacer(modifier = Modifier.height(10.dp))
        Text(
            text = stringResource(
                if (uiState.aiKeyConfigured) {
                    R.string.settings_ai_key_configured
                } else {
                    R.string.settings_ai_key_not_configured
                },
            ),
            style = MaterialTheme.typography.labelLarge,
            color = if (uiState.aiKeyConfigured) {
                MaterialTheme.colorScheme.primary
            } else {
                MaterialTheme.colorScheme.onSurfaceVariant
            },
        )
        Spacer(modifier = Modifier.height(8.dp))
        OutlinedTextField(
            value = uiState.aiKeyInput,
            onValueChange = onAiKeyInputChanged,
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(18.dp),
            label = { Text(stringResource(R.string.settings_ai_key_input_label)) },
            placeholder = { Text(stringResource(R.string.settings_ai_key_input_placeholder)) },
            singleLine = true,
            visualTransformation = PasswordVisualTransformation(),
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
        )
        Spacer(modifier = Modifier.height(10.dp))
        Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            IosPrimaryButton(
                text = stringResource(R.string.settings_ai_save_key),
                onClick = onSaveAiKey,
                enabled = uiState.aiKeyInput.isNotBlank(),
            )
            if (uiState.aiKeyConfigured) {
                IosTextButton(
                    text = stringResource(R.string.settings_ai_clear_key),
                    onClick = onClearAiKey,
                    color = MaterialTheme.colorScheme.error,
                )
            }
        }
    }
}

@Composable
private fun AmapSettingsCard(
    uiState: SettingsUiState,
    onAmapKeyInputChanged: (String) -> Unit,
    onSaveAmapKey: () -> Unit,
    onRequestClearKey: () -> Unit,
    onAmapConsentChecked: (Boolean) -> Unit,
    onRetryLocationEnrichment: () -> Unit,
    onOpenConsole: () -> Unit,
) {
    IosCard(modifier = Modifier.fillMaxWidth()) {
        Text(
            text = stringResource(R.string.settings_amap_title),
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onSurface,
        )
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = stringResource(R.string.settings_amap_free_note),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Spacer(modifier = Modifier.height(10.dp))
        Text(
            text = stringResource(
                if (uiState.amapKeyConfigured) {
                    R.string.settings_amap_key_configured
                } else {
                    R.string.settings_amap_key_not_configured
                },
            ),
            style = MaterialTheme.typography.labelLarge,
            color = if (uiState.amapKeyConfigured) {
                MaterialTheme.colorScheme.primary
            } else {
                MaterialTheme.colorScheme.onSurfaceVariant
            },
        )
        Spacer(modifier = Modifier.height(8.dp))
        OutlinedTextField(
            value = uiState.amapKeyInput,
            onValueChange = onAmapKeyInputChanged,
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(18.dp),
            label = { Text(stringResource(R.string.settings_amap_key_input_label)) },
            placeholder = { Text(stringResource(R.string.settings_amap_key_input_placeholder)) },
            singleLine = true,
            visualTransformation = PasswordVisualTransformation(),
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
        )
        Spacer(modifier = Modifier.height(10.dp))
        Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            IosPrimaryButton(
                text = stringResource(R.string.settings_amap_save_key),
                onClick = onSaveAmapKey,
                enabled = uiState.amapKeyInput.isNotBlank(),
            )
            if (uiState.amapKeyConfigured) {
                IosTextButton(
                    text = stringResource(R.string.settings_amap_clear_key),
                    onClick = onRequestClearKey,
                    color = MaterialTheme.colorScheme.error,
                )
            }
        }
        Spacer(modifier = Modifier.height(8.dp))
        Text(
            text = stringResource(R.string.settings_amap_restart_note),
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Spacer(modifier = Modifier.height(16.dp))
        IosDivider()
        Spacer(modifier = Modifier.height(14.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = stringResource(R.string.settings_amap_consent_title),
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.weight(1f),
            )
            Switch(
                checked = uiState.amapConsent,
                onCheckedChange = onAmapConsentChecked,
            )
        }
        Spacer(modifier = Modifier.height(14.dp))
        IosSecondaryButton(
            text = stringResource(R.string.settings_amap_retry),
            onClick = onRetryLocationEnrichment,
            enabled = uiState.amapConsent,
            modifier = Modifier.fillMaxWidth(),
        )
        val errorText = uiState.amapLastError?.let { kind ->
            stringResource(
                when (kind) {
                    GeocodeFailureKind.INVALID_KEY -> R.string.settings_amap_error_invalid_key
                    GeocodeFailureKind.QUOTA -> R.string.settings_amap_error_quota
                    GeocodeFailureKind.NETWORK -> R.string.settings_amap_error_network
                    GeocodeFailureKind.TIMEOUT -> R.string.settings_amap_error_timeout
                    GeocodeFailureKind.SERVICE -> R.string.settings_amap_error_service
                    GeocodeFailureKind.EMPTY -> R.string.settings_amap_error_empty
                    GeocodeFailureKind.NEEDS_RESTART -> R.string.settings_amap_error_needs_restart
                    GeocodeFailureKind.NOT_READY,
                    GeocodeFailureKind.UNKNOWN,
                    -> R.string.settings_amap_error_unknown
                },
            )
        }
        if (errorText != null) {
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = errorText,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.error,
            )
        }
        Spacer(modifier = Modifier.height(16.dp))
        IosDivider()
        Spacer(modifier = Modifier.height(14.dp))
        Text(
            text = stringResource(R.string.settings_amap_register_title),
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.onSurface,
        )
        Spacer(modifier = Modifier.height(6.dp))
        SelectionContainer {
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = stringResource(
                        R.string.settings_amap_package_name,
                        uiState.packageName,
                    ),
                    style = MaterialTheme.typography.bodySmall,
                )
                Text(
                    text = if (uiState.signingSha1 != null) {
                        stringResource(
                            R.string.settings_amap_signing_sha1,
                            uiState.signingSha1,
                        )
                    } else {
                        stringResource(R.string.settings_amap_signing_sha1_unavailable)
                    },
                    style = MaterialTheme.typography.bodySmall,
                )
            }
        }
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = stringResource(R.string.settings_amap_register_note),
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Spacer(modifier = Modifier.height(2.dp))
        IosTextButton(
            text = stringResource(R.string.settings_amap_open_console),
            onClick = onOpenConsole,
            contentPadding = PaddingValues(horizontal = 0.dp, vertical = 4.dp),
        )
    }
}

@Composable
private fun HiddenTripsEmptyCard() {
    IosCard {
        Text(
            text = stringResource(R.string.settings_hidden_empty_title),
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onSurface,
        )
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = stringResource(R.string.settings_hidden_empty_body),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
private fun HiddenTripCard(
    trip: HiddenTripUi,
    onRestore: () -> Unit,
) {
    IosCard(contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp)) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = trip.title,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = stringResource(
                        R.string.settings_hidden_at,
                        hiddenAtFormatter.format(trip.hiddenAt.atZone(ZoneId.systemDefault())),
                    ),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            val restoreDescription = stringResource(
                R.string.settings_restore_content_description,
                trip.title,
            )
            IosTextButton(
                text = stringResource(R.string.settings_restore_action),
                onClick = onRestore,
                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                modifier = Modifier.semantics {
                    contentDescription = restoreDescription
                },
            )
        }
    }
}
