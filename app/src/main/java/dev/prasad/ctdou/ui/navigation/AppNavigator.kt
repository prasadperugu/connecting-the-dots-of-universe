package dev.prasad.ctdou.ui.navigation

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import dev.prasad.ctdou.ui.createpost.CreatePostScreen
import dev.prasad.ctdou.ui.postdetail.PostDetailScreen
import dev.prasad.ctdou.ui.universe.UniverseRoute
import dev.prasad.ctdou.ui.universe.UniverseViewModel

/**
 * Navigation routes passing postId instead of a stale post snapshot (sd_newsfeed.pdf Figure 3.5).
 */
sealed interface Screen {
    data object NewsFeed : Screen
    data class PostDetail(val postId: String) : Screen
    data object CreatePost : Screen
}

@Composable
fun AppNavigator(
    viewModel: UniverseViewModel = viewModel(factory = UniverseViewModel.Factory)
) {
    var currentScreen by remember { mutableStateOf<Screen>(Screen.NewsFeed) }

    when (val screen = currentScreen) {
        is Screen.NewsFeed -> {
            UniverseRoute(
                viewModel = viewModel,
                onPostSelected = { postId ->
                    currentScreen = Screen.PostDetail(postId)
                },
                onCreatePostClicked = {
                    currentScreen = Screen.CreatePost
                }
            )
        }
        is Screen.PostDetail -> {
            val postFlow = remember(screen.postId) { viewModel.observePost(screen.postId) }
            val post by postFlow.collectAsStateWithLifecycle(initialValue = null)

            LaunchedEffect(screen.postId) {
                viewModel.markPostViewed(screen.postId)
            }

            PostDetailScreen(
                post = post,
                onBackClicked = { currentScreen = Screen.NewsFeed },
                onLikeClicked = { viewModel.toggleLike(screen.postId) },
                onShareClicked = { viewModel.toggleShare(screen.postId) },
                onBookmarkClicked = { viewModel.toggleBookmark(screen.postId) }
            )
        }
        is Screen.CreatePost -> {
            CreatePostScreen(
                onBackClicked = { currentScreen = Screen.NewsFeed },
                onPostCreated = { title, summary, contentHtml, imageUrl ->
                    viewModel.createPost(title, summary, contentHtml, imageUrl)
                    currentScreen = Screen.NewsFeed
                }
            )
        }
    }
}
