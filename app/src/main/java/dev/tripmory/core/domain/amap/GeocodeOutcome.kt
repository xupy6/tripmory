package dev.tripmory.core.domain.amap

enum class GeocodeFailureKind(val retryable: Boolean) {
    INVALID_KEY(retryable = false),
    QUOTA(retryable = false),
    NETWORK(retryable = true),
    TIMEOUT(retryable = true),
    SERVICE(retryable = true),
    EMPTY(retryable = false),
    NOT_READY(retryable = false),
    NEEDS_RESTART(retryable = false),
    UNKNOWN(retryable = false),
}

sealed interface GeocodeOutcome {
    data class Success(val place: SelectedPlaceLabel) : GeocodeOutcome

    data class Failure(
        val kind: GeocodeFailureKind,
        val errorCode: Int? = null,
    ) : GeocodeOutcome
}
