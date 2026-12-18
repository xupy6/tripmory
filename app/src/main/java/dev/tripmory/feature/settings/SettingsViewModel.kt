package dev.tripmory.feature.settings

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import dev.tripmory.core.data.location.LocationEnrichmentScheduler
import dev.tripmory.core.data.settings.AiSettingsRepository
import dev.tripmory.core.data.settings.AmapSettingsRepository
import dev.tripmory.core.data.trips.HiddenTripsRepository
import dev.tripmory.core.domain.amap.AmapKeyFormat
import dev.tripmory.core.domain.amap.GeocodeFailureKind
import java.time.Instant
import javax.inject.Inject
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class HiddenTripUi(
    val tripId: String,
    val title: String,
    val hiddenAt: Instant,
)

data class SettingsUiState(
    val loading: Boolean = true,
    val hiddenTrips: List<HiddenTripUi> = emptyList(),
    val amapKeyConfigured: Boolean = false,
    val amapConsent: Boolean = false,
    val amapKeyInput: String = "",
    val packageName: String = "",
    val signingSha1: String? = null,
    val amapLastError: GeocodeFailureKind? = null,
    val aiKeyConfigured: Boolean = false,
    val aiKeyInput: String = "",
)

private data class AmapSettingsState(
    val keyConfigured: Boolean?,
    val consent: Boolean,
    val lastError: GeocodeFailureKind?,
)

private data class AiSettingsState(
    val keyConfigured: Boolean?,
    val input: String,
)

sealed interface SettingsEvent {
    data object TripRestored : SettingsEvent
    data object RestoreFailed : SettingsEvent
    data object AmapKeySaved : SettingsEvent
    data object AmapKeyInvalidFormat : SettingsEvent
    data object AmapKeySaveFailed : SettingsEvent
    data object AmapKeyCleared : SettingsEvent
    data object AmapFailed : SettingsEvent
    data object AmapEnrichmentStarted : SettingsEvent
    data object AmapNotReady : SettingsEvent
    data object AiKeySaved : SettingsEvent
    data object AiKeyInvalidFormat : SettingsEvent
    data object AiKeySaveFailed : SettingsEvent
    data object AiKeyCleared : SettingsEvent
}

@HiltViewModel
class SettingsViewModel @Inject constructor(
    @ApplicationContext context: Context,
    private val hiddenTripsRepository: HiddenTripsRepository,
    private val amapSettingsRepository: AmapSettingsRepository,
    private val aiSettingsRepository: AiSettingsRepository,
    private val locationEnrichmentScheduler: LocationEnrichmentScheduler,
) : ViewModel() {
    private val _events = Channel<SettingsEvent>(Channel.BUFFERED)
    val events: Flow<SettingsEvent> = _events.receiveAsFlow()

    private val amapKeyInput = MutableStateFlow("")
    private val aiKeyInput = MutableStateFlow("")
    private val configLoaded = MutableStateFlow(false)
    private val signingInfo = AppSigningInfoReader.read(context)

    private val amapState = combine(
        amapSettingsRepository.apiKeyConfigured,
        amapSettingsRepository.amapConsent,
        amapSettingsRepository.amapLastError,
    ) { keyConfigured, consent, lastError ->
        AmapSettingsState(
            keyConfigured = keyConfigured,
            consent = consent,
            lastError = lastError,
        )
    }

    private val aiState = combine(
        aiSettingsRepository.apiKeyConfigured,
        aiKeyInput,
    ) { keyConfigured, input ->
        AiSettingsState(keyConfigured = keyConfigured, input = input)
    }

    init {
        viewModelScope.launch {
            try {
                amapSettingsRepository.refreshApiKeyConfigured()
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                // Leave the key as not configured; the page remains usable.
            }
            try {
                aiSettingsRepository.refreshApiKeyConfigured()
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                // AI remains offline until a key can be read.
            } finally {
                configLoaded.value = true
            }
        }
    }

    val uiState: StateFlow<SettingsUiState> = combine(
        hiddenTripsRepository.observeHiddenTrips(),
        amapState,
        amapKeyInput,
        configLoaded,
        aiState,
    ) { hiddenTrips, amap, amapKeyInput, loaded, ai ->
        SettingsUiState(
            loading = !loaded,
            hiddenTrips = hiddenTrips.map { trip ->
                HiddenTripUi(
                    tripId = trip.tripId,
                    title = trip.title,
                    hiddenAt = trip.hiddenAt,
                )
            },
            amapKeyConfigured = amap.keyConfigured == true,
            amapConsent = amap.consent,
            amapKeyInput = amapKeyInput,
            packageName = signingInfo.packageName,
            signingSha1 = signingInfo.signingSha1,
            amapLastError = amap.lastError,
            aiKeyConfigured = ai.keyConfigured == true,
            aiKeyInput = ai.input,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = SettingsUiState(),
    )

    fun restoreTrip(tripId: String) {
        viewModelScope.launch {
            try {
                hiddenTripsRepository.restoreTrip(tripId)
                _events.send(SettingsEvent.TripRestored)
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                _events.send(SettingsEvent.RestoreFailed)
            }
        }
    }

    fun onAmapKeyInputChanged(value: String) {
        amapKeyInput.value = value.take(MAX_KEY_INPUT_LENGTH)
    }

    fun saveAmapKey() {
        val input = amapKeyInput.value
        if (!AmapKeyFormat.isValid(input)) {
            _events.trySend(SettingsEvent.AmapKeyInvalidFormat)
            return
        }

        viewModelScope.launch {
            try {
                amapSettingsRepository.saveApiKey(input)
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                _events.send(SettingsEvent.AmapKeySaveFailed)
                return@launch
            }

            amapKeyInput.value = ""
            _events.send(SettingsEvent.AmapKeySaved)
            try {
                locationEnrichmentScheduler.enqueueIfReady()
            } catch (_: Exception) {
                // Saving the key succeeded; enrichment can be retried manually.
            }
        }
    }

    fun clearAmapKey() {
        viewModelScope.launch {
            try {
                amapSettingsRepository.clearApiKey()
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                _events.send(SettingsEvent.AmapFailed)
                return@launch
            }

            amapKeyInput.value = ""
            locationEnrichmentScheduler.cancel()
            _events.send(SettingsEvent.AmapKeyCleared)
        }
    }

    fun setAmapConsent(agreed: Boolean) {
        viewModelScope.launch {
            try {
                amapSettingsRepository.setAmapConsent(agreed)
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                _events.send(SettingsEvent.AmapFailed)
                return@launch
            }

            if (agreed) {
                try {
                    locationEnrichmentScheduler.enqueueIfReady()
                } catch (_: Exception) {
                    // The switch state is saved; enrichment can be retried manually.
                }
            } else {
                locationEnrichmentScheduler.cancel()
            }
        }
    }

    fun onAiKeyInputChanged(value: String) {
        aiKeyInput.value = value.take(MAX_KEY_INPUT_LENGTH)
    }

    fun saveAiKey() {
        val input = aiKeyInput.value
        if (!dev.tripmory.core.data.settings.AiKeyFormat.isValid(input)) {
            _events.trySend(SettingsEvent.AiKeyInvalidFormat)
            return
        }
        viewModelScope.launch {
            try {
                aiSettingsRepository.saveApiKey(input)
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                _events.send(SettingsEvent.AiKeySaveFailed)
                return@launch
            }
            aiKeyInput.value = ""
            _events.send(SettingsEvent.AiKeySaved)
        }
    }

    fun clearAiKey() {
        viewModelScope.launch {
            try {
                aiSettingsRepository.clearApiKey()
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                _events.send(SettingsEvent.AiKeySaveFailed)
                return@launch
            }
            aiKeyInput.value = ""
            _events.send(SettingsEvent.AiKeyCleared)
        }
    }

    fun retryLocationEnrichment() {
        viewModelScope.launch {
            val started = try {
                locationEnrichmentScheduler.enqueueIfReady()
            } catch (_: Exception) {
                false
            }
            _events.send(
                if (started) SettingsEvent.AmapEnrichmentStarted else SettingsEvent.AmapNotReady,
            )
        }
    }

    private companion object {
        const val MAX_KEY_INPUT_LENGTH = 128
    }
}
