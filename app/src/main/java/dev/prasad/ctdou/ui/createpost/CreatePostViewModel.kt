package dev.prasad.ctdou.ui.createpost

import androidx.lifecycle.ViewModel
import dagger.hilt.android.lifecycle.HiltViewModel
import dev.prasad.ctdou.data.repository.SpaceNewsRepository
import dev.prasad.ctdou.ui.component.HtmlEncoder
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import javax.inject.Inject

data class CreatePostUiState(
    val title: String = "",
    val summary: String = "",
    val contentHtml: String = "",
    val imageUrl: String = "",
    val showPreview: Boolean = false
) {
    val canSubmit: Boolean get() = title.isNotBlank()
}

/**
 * Dedicated Create Post state holder (sd_newsfeed.pdf Figure 3.4 & 3.9).
 */
@HiltViewModel
class CreatePostViewModel @Inject constructor(
    private val repository: SpaceNewsRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(CreatePostUiState())
    val uiState: StateFlow<CreatePostUiState> = _uiState.asStateFlow()

    fun updateTitle(value: String) = _uiState.update { it.copy(title = value) }
    fun updateSummary(value: String) = _uiState.update { it.copy(summary = value) }
    fun updateContentHtml(value: String) = _uiState.update { it.copy(contentHtml = value) }
    fun updateImageUrl(value: String) = _uiState.update { it.copy(imageUrl = value) }
    fun togglePreview() = _uiState.update { it.copy(showPreview = !it.showPreview) }

    fun insertHeading() = _uiState.update {
        it.copy(contentHtml = HtmlEncoder.appendLineTag(it.contentHtml, "h2", "Section Heading"))
    }

    fun insertBold() = _uiState.update {
        it.copy(contentHtml = HtmlEncoder.wrapTag(it.contentHtml, "b", "bold text"))
    }

    fun insertItalic() = _uiState.update {
        it.copy(contentHtml = HtmlEncoder.wrapTag(it.contentHtml, "i", "italic text"))
    }

    fun insertBullet() = _uiState.update {
        it.copy(contentHtml = HtmlEncoder.appendBullet(it.contentHtml, "Key finding"))
    }

    fun insertCode() = _uiState.update {
        it.copy(contentHtml = HtmlEncoder.wrapTag(it.contentHtml, "code", "JWST-NIRSpec"))
    }

    fun insertLink() = _uiState.update {
        it.copy(contentHtml = HtmlEncoder.appendLink(it.contentHtml, "NASA Source", "https://www.nasa.gov"))
    }

    fun submitPost(): Boolean {
        val state = _uiState.value
        if (!state.canSubmit) return false
        repository.createPost(
            title = state.title,
            summary = state.summary,
            contentHtml = state.contentHtml,
            imageUrl = state.imageUrl
        )
        return true
    }
}
