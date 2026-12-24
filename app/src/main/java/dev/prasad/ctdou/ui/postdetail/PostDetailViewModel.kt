package dev.prasad.ctdou.ui.postdetail

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.navigation.toRoute
import dagger.hilt.android.lifecycle.HiltViewModel
import dev.prasad.ctdou.data.repository.SpaceNewsRepository
import dev.prasad.ctdou.ui.model.PostDetailUiModel
import dev.prasad.ctdou.ui.model.toDetailUiModel
import dev.prasad.ctdou.ui.navigation.PostDetailRoute
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import javax.inject.Inject

/**
 * Dedicated Post Detail state holder (sd_newsfeed.pdf Figure 3.4).
 * Reads type-safe `postId` from Navigation Compose's SavedStateHandle and observes Room SSOT.
 */
@HiltViewModel
class PostDetailViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    private val repository: SpaceNewsRepository
) : ViewModel() {

    private val route: PostDetailRoute = savedStateHandle.toRoute()
    private val postId: String = route.postId

    val post: StateFlow<PostDetailUiModel?> = repository.observePost(postId)
        .map { it?.toDetailUiModel() }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = null
        )

    init {
        repository.markPostViewed(postId)
    }

    fun toggleLike() = repository.toggleLike(postId)

    fun toggleShare() = repository.toggleShare(postId)

    fun toggleBookmark() = repository.toggleBookmark(postId)
}
