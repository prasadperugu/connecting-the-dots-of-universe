package dev.prasad.ctdou.ui.favorites

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import dev.prasad.ctdou.data.repository.AuthorRepository
import dev.prasad.ctdou.data.repository.CanvasRepository
import dev.prasad.ctdou.data.repository.SpaceNewsRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import javax.inject.Inject

enum class FavoriteKind(val label: String) {
    SPACE("Space"),
    AUTHOR("Author"),
    CANVAS("Canvas")
}

enum class FavoriteFilter(val label: String) {
    ALL("All"),
    SPACE("Space"),
    AUTHOR("Author"),
    CANVAS("Canvas")
}

data class FavoriteItemUiModel(
    val id: String,
    val title: String,
    val kind: FavoriteKind,
    val subtitle: String
)

data class FavoritesUiState(
    val spaceCount: Int = 0,
    val authorCount: Int = 0,
    val canvasCount: Int = 0,
    val selectedFilter: FavoriteFilter = FavoriteFilter.ALL,
    val items: List<FavoriteItemUiModel> = emptyList()
) {
    val totalCount: Int get() = spaceCount + authorCount + canvasCount
}

@HiltViewModel
class FavoritesViewModel @Inject constructor(
    private val spaceNewsRepository: SpaceNewsRepository,
    private val authorRepository: AuthorRepository,
    private val canvasRepository: CanvasRepository
) : ViewModel() {

    private val filterState = MutableStateFlow(FavoriteFilter.ALL)

    val uiState: StateFlow<FavoritesUiState> = combine(
        spaceNewsRepository.observeFeed(),
        authorRepository.observeBookmarked(),
        canvasRepository.observeBookmarked(),
        filterState
    ) { spacePosts, authorSaved, canvasSaved, filter ->
        val spaceFavs = spacePosts.filter { it.isBookmarked }.map {
            FavoriteItemUiModel(
                id = it.id,
                title = it.title,
                kind = FavoriteKind.SPACE,
                subtitle = "${it.newsSite} • Protected from eviction"
            )
        }
        val authorFavs = authorSaved.map {
            FavoriteItemUiModel(
                id = it.id,
                title = it.title,
                kind = FavoriteKind.AUTHOR,
                subtitle = "Medium • ${it.publishedAt}"
            )
        }
        val canvasFavs = canvasSaved.map {
            FavoriteItemUiModel(
                id = it.id,
                title = it.title,
                kind = FavoriteKind.CANVAS,
                subtitle = "${it.mode.label} • Saved locally"
            )
        }
        val visible = when (filter) {
            FavoriteFilter.ALL -> spaceFavs + authorFavs + canvasFavs
            FavoriteFilter.SPACE -> spaceFavs
            FavoriteFilter.AUTHOR -> authorFavs
            FavoriteFilter.CANVAS -> canvasFavs
        }

        FavoritesUiState(
            spaceCount = spaceFavs.size,
            authorCount = authorFavs.size,
            canvasCount = canvasFavs.size,
            selectedFilter = filter,
            items = visible
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = FavoritesUiState()
    )

    fun selectFilter(filter: FavoriteFilter) {
        filterState.update { filter }
    }

    fun removeFavorite(item: FavoriteItemUiModel) {
        when (item.kind) {
            FavoriteKind.SPACE -> spaceNewsRepository.toggleBookmark(item.id)
            FavoriteKind.AUTHOR -> authorRepository.toggleBookmark(item.id, currentValue = true)
            FavoriteKind.CANVAS -> canvasRepository.toggleBookmark(item.id, currentValue = true)
        }
    }
}
