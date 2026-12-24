package dev.prasad.ctdou.ui.author

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import dev.prasad.ctdou.data.repository.AuthorRepository
import dev.prasad.ctdou.data.repository.CanvasRepository
import dev.prasad.ctdou.data.repository.SpaceNewsRepository
import dev.prasad.ctdou.model.AuthorArticle
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

data class AuthorUiState(
    val articles: List<AuthorArticle> = emptyList(),
    val totalSavedCount: Int = 0,
    val isLoading: Boolean = true,
    val isOfflineFallback: Boolean = false
)

@HiltViewModel
class AuthorViewModel @Inject constructor(
    private val authorRepository: AuthorRepository,
    spaceNewsRepository: SpaceNewsRepository,
    canvasRepository: CanvasRepository
) : ViewModel() {

    private val loadingState = MutableStateFlow(true)
    private val offlineState = MutableStateFlow(false)

    private val totalSavedCountFlow = combine(
        spaceNewsRepository.observeFeed(),
        authorRepository.observeBookmarked(),
        canvasRepository.observeBookmarked()
    ) { spacePosts, authorSaved, canvasSaved ->
        spacePosts.count { it.isBookmarked } + authorSaved.size + canvasSaved.size
    }

    val uiState: StateFlow<AuthorUiState> = combine(
        authorRepository.observeArticles(),
        totalSavedCountFlow,
        loadingState,
        offlineState
    ) { articles, totalSaved, isLoading, isOffline ->
        AuthorUiState(
            articles = articles,
            totalSavedCount = totalSaved,
            isLoading = isLoading,
            isOfflineFallback = isOffline
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = AuthorUiState(isLoading = true)
    )

    init {
        refresh()
    }

    fun refresh() {
        loadingState.update { true }
        viewModelScope.launch {
            val result = authorRepository.refresh()
            offlineState.update { result.isFailure }
            loadingState.update { false }
        }
    }

    fun toggleBookmark(article: AuthorArticle) {
        authorRepository.toggleBookmark(article.id, article.isBookmarked)
    }

    fun observeArticle(id: String) = authorRepository.observeArticle(id)
}
