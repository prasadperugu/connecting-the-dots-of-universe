package dev.prasad.ctdou.ui.universe

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import dev.prasad.ctdou.data.repository.AuthorRepository
import dev.prasad.ctdou.data.repository.CanvasRepository
import dev.prasad.ctdou.data.repository.SpaceNewsRepository
import dev.prasad.ctdou.ui.model.PostPreviewUiModel
import dev.prasad.ctdou.ui.model.toPreviewUiModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

enum class FeedCategory(val label: String) {
    ALL("All"),
    NASA("NASA"),
    WEBB("Webb"),
    MISSIONS("Missions")
}

data class UniverseUiState(
    val posts: List<PostPreviewUiModel> = emptyList(),
    val selectedCategory: FeedCategory = FeedCategory.ALL,
    val totalSavedCount: Int = 0,
    val isLoading: Boolean = false,
    val isLoadingMore: Boolean = false,
    val hasMorePages: Boolean = true,
    val pendingSyncCount: Int = 0,
    val failedCreatePostCount: Int = 0,
    val errorMessage: String? = null
)

private data class FeedControlState(
    val selectedCategory: FeedCategory = FeedCategory.ALL,
    val isLoading: Boolean = false,
    val isLoadingMore: Boolean = false,
    val errorMessage: String? = null
)

@HiltViewModel
class UniverseViewModel @Inject constructor(
    private val repository: SpaceNewsRepository,
    authorRepository: AuthorRepository,
    canvasRepository: CanvasRepository
) : ViewModel() {

    private val controlState = MutableStateFlow(FeedControlState(isLoading = true))

    private val totalSavedCountFlow = combine(
        repository.observeFeed(),
        authorRepository.observeBookmarked(),
        canvasRepository.observeBookmarked()
    ) { spacePosts, authorSaved, canvasSaved ->
        spacePosts.count { it.isBookmarked } + authorSaved.size + canvasSaved.size
    }

    val uiState: StateFlow<UniverseUiState> = combine(
        repository.observeFeed(),
        repository.hasMorePages,
        repository.observePendingInteractionCount(),
        totalSavedCountFlow,
        controlState
    ) { posts, hasMore, pendingCount, totalSaved, control ->
        val filtered = posts
            .map { it.toPreviewUiModel() }
            .filter { post -> matchesCategory(post, control.selectedCategory) }

        UniverseUiState(
            posts = filtered,
            selectedCategory = control.selectedCategory,
            totalSavedCount = totalSaved,
            isLoading = control.isLoading,
            isLoadingMore = control.isLoadingMore,
            hasMorePages = hasMore && control.selectedCategory == FeedCategory.ALL,
            pendingSyncCount = pendingCount,
            errorMessage = control.errorMessage
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = UniverseUiState(isLoading = true)
    )

    init {
        refreshFeed()
    }

    fun selectCategory(category: FeedCategory) {
        controlState.update { it.copy(selectedCategory = category) }
    }

    fun refreshFeed() {
        controlState.update { it.copy(isLoading = true, errorMessage = null) }
        viewModelScope.launch {
            val result = repository.refreshFeed()
            controlState.update {
                it.copy(
                    isLoading = false,
                    errorMessage = if (result.isFailure) {
                        "Offline mode: showing cached posts."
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

    fun toggleLike(postId: String) = repository.toggleLike(postId)
    fun toggleShare(postId: String) = repository.toggleShare(postId)
    fun toggleBookmark(postId: String) = repository.toggleBookmark(postId)
    fun retryPendingSync() = repository.retryPendingSync()

    private fun matchesCategory(post: PostPreviewUiModel, category: FeedCategory): Boolean {
        val text = "${post.title} ${post.summary} ${post.sourceLabel}".lowercase()
        return when (category) {
            FeedCategory.ALL -> true
            FeedCategory.NASA -> text.contains("nasa") || text.contains("artemis") || text.contains("jpl")
            FeedCategory.WEBB -> text.contains("webb") || text.contains("jwst") || text.contains("telescope")
            FeedCategory.MISSIONS -> text.contains("launch") || text.contains("mission") || text.contains("rocket") || text.contains("spacex") || text.contains("orbit")
        }
    }
}
