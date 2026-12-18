package dev.tripmory.feature.trips

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import dev.tripmory.core.data.ai.AiTextService
import dev.tripmory.core.data.settings.AiSettingsRepository
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class PhotoCaptionUiState(
    val keyConfigured: Boolean = false,
    val generating: Boolean = false,
    val caption: String? = null,
    val needsKey: Boolean = false,
    val failed: Boolean = false,
)

@HiltViewModel
class PhotoCaptionViewModel @Inject constructor(
    private val aiTextService: AiTextService,
    private val aiSettingsRepository: AiSettingsRepository,
) : ViewModel() {
    private val _uiState = MutableStateFlow(PhotoCaptionUiState())
    val uiState: StateFlow<PhotoCaptionUiState> = _uiState.asStateFlow()

    init {
        viewModelScope.launch { runCatching { aiSettingsRepository.refreshApiKeyConfigured() } }
        viewModelScope.launch {
            aiSettingsRepository.apiKeyConfigured.collect { configured ->
                _uiState.update { it.copy(keyConfigured = configured == true) }
            }
        }
    }

    fun reset() {
        _uiState.update {
            it.copy(generating = false, caption = null, needsKey = false, failed = false)
        }
    }

    fun generate(photo: PhotoUi, locationText: String) {
        val state = _uiState.value
        if (state.generating) return
        if (!state.keyConfigured) {
            _uiState.update { it.copy(needsKey = true, failed = false) }
            return
        }
        _uiState.update {
            it.copy(generating = true, caption = null, needsKey = false, failed = false)
        }
        viewModelScope.launch {
            val prompt = buildString {
                append("请为这张旅行照片写一句适合发朋友圈的配文。")
                append("要求：中文、第一人称、轻松自然，不超过 30 字，可以加 1 个合适的 emoji；")
                append("不要编造照片里看不出来的具体地点、人物或事件。\n")
                append("照片时间：").append(photo.dateTimeLabel).append('\n')
                append("位置：").append(locationText)
            }
            val generated = runCatching { aiTextService.generate(prompt) }.getOrNull()
            _uiState.update {
                it.copy(
                    generating = false,
                    caption = generated?.take(150),
                    failed = generated.isNullOrBlank(),
                )
            }
        }
    }
}
