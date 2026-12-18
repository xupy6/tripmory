package dev.tripmory.feature.collections

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import dev.tripmory.core.data.collections.MemoryCollection
import dev.tripmory.core.data.collections.MemoryCollectionsRepository
import dev.tripmory.core.data.collections.PhotoClassificationScheduler
import javax.inject.Inject
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class CollectionsUiState(
    val loading: Boolean = true,
    val collections: List<MemoryCollection> = emptyList(),
    val remaining: Int = 0,
) {
    val visibleCollections: List<MemoryCollection>
        get() = collections.filter { it.photoCount > 0 }
}

@HiltViewModel
class CollectionsViewModel @Inject constructor(
    repository: MemoryCollectionsRepository,
    private val classificationScheduler: PhotoClassificationScheduler,
) : ViewModel() {
    init {
        viewModelScope.launch {
            runCatching { classificationScheduler.enqueue() }
        }
    }

    val uiState: StateFlow<CollectionsUiState> = combine(
        repository.observeCollections(),
        repository.observeRemainingCount(),
    ) { collections, remaining ->
        CollectionsUiState(
            loading = false,
            collections = collections,
            remaining = remaining,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = CollectionsUiState(),
    )
}
