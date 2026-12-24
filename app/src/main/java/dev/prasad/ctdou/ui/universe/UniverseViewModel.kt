package dev.prasad.ctdou.ui.universe

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import dev.prasad.ctdou.CtdouApp
import dev.prasad.ctdou.data.repository.SpaceNewsRepository
import dev.prasad.ctdou.model.SpacePost
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class UniverseUiState(
    val posts: List<SpacePost> = emptyList(),
    val isLoading: Boolean = false,
    val isLoadingMore: Boolean = false,
    val hasMorePages: Boolean = true,
    val pendingSyncCount: Int = 0,
    val failedCreatePostCount: Int = 0,
    val errorMessage: String? = null
)

private data class FeedControlState(
    val isLoading: Boolean = false,
    val isLoadingMore: Boolean = false,
    val errorMessage: String? = null
)

class UniverseViewModel(private val repository: SpaceNewsRepository) : ViewModel() {

    private val controlState = MutableStateFlow(FeedControlState(isLoading = true))

    val uiState: StateFlow<UniverseUiState> = combine(
        repository.observeFeed(),
        repository.hasMorePages,
        repository.observePendingInteractionCount(),
        repository.observeFailedCreatePostCount(),
        controlState
    ) { posts, hasMore, pendingCount, failedCreateCount, control ->
        UniverseUiState(
            posts = posts,
            isLoading = control.isLoading,
            isLoadingMore = control.isLoadingMore,
            hasMorePages = hasMore,
            pendingSyncCount = pendingCount,
            failedCreatePostCount = failedCreateCount,
            errorMessage = control.errorMessage
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = UniverseUiState(isLoading = true)
    )

    init {
        viewModelScope.launch {
            repository.loadInitialCache()
            refreshFeed()
        }
    }

    fun observePost(postId: String): Flow<SpacePost?> = repository.observePost(postId)

    fun refreshFeed() {
        if (controlState.value.isLoading && controlState.value.errorMessage != null) {
            return
        }
        controlState.update { it.copy(isLoading = true, errorMessage = null) }
        viewModelScope.launch {
            val result = repository.refreshFeed()
            controlState.update {
                it.copy(
                    isLoading = false,
                    errorMessage = if (result.isFailure) {
                        "Offline mode: showing cached posts. Check your connection and try refreshing."
                    } else {
                        null
                    }
                )
            }
        }
    }

    fun loadNextPage() {
        val current = uiState.value
        if (current.isLoading || current.isLoadingMore || !current.hasMorePages) return

        controlState.update { it.copy(isLoadingMore = true) }
        viewModelScope.launch {
            val result = repository.loadNextPage()
            controlState.update {
                it.copy(
                    isLoadingMore = false,
                    errorMessage = if (result.isFailure) {
                        "Couldn't load more articles while offline."
                    } else {
                        it.errorMessage
                    }
                )
            }
        }
    }

    fun dismissError() {
        controlState.update { it.copy(errorMessage = null) }
    }

    fun toggleLike(postId: String) {
        repository.toggleLike(postId)
    }

    fun toggleShare(postId: String) {
        repository.toggleShare(postId)
    }

    fun toggleBookmark(postId: String) {
        repository.toggleBookmark(postId)
    }

    fun markPostViewed(postId: String) {
        repository.markPostViewed(postId)
    }

    fun retryPendingSync() {
        repository.retryPendingSync()
    }

    fun createPost(title: String, summary: String, contentHtml: String, imageUrl: String) {
        repository.createPost(title, summary, contentHtml, imageUrl)
    }

    companion object {
        val Factory = viewModelFactory {
            initializer {
                val app = this[APPLICATION_KEY] as CtdouApp
                UniverseViewModel(app.container.spaceNewsRepository)
            }
        }
    }
}
