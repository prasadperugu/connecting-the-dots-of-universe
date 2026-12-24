package dev.prasad.ctdou.ui.navigation

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.toRoute
import dev.prasad.ctdou.ui.author.AuthorDetailRoute
import dev.prasad.ctdou.ui.component.HubTab
import dev.prasad.ctdou.ui.createpost.CreatePostRoute
import dev.prasad.ctdou.ui.favorites.FavoritesRoute
import dev.prasad.ctdou.ui.postdetail.PostDetailRoute as PostDetailScreenRoute
import kotlinx.serialization.Serializable

/**
 * Type-safe Navigation Compose routes for the 3-tab hub + detail screens.
 */
@Serializable
data object MainHubRoute

@Serializable
data class PostDetailRoute(val postId: String)

@Serializable
data class AuthorDetailRoute(val articleId: String)

@Serializable
data object CreatePostRoute

@Serializable
data object FavoritesRoute

@Composable
fun AppNavigator() {
    val navController = rememberNavController()
    var selectedTab by rememberSaveable { mutableStateOf(HubTab.COSMOS) }

    NavHost(
        navController = navController,
        startDestination = MainHubRoute
    ) {
        composable<MainHubRoute> {
            MainHubScreen(
                selectedTab = selectedTab,
                onTabSelected = { selectedTab = it },
                onPostSelected = { postId ->
                    navController.navigate(PostDetailRoute(postId = postId))
                },
                onAuthorArticleSelected = { articleId ->
                    navController.navigate(AuthorDetailRoute(articleId = articleId))
                },
                onCreatePostClicked = {
                    navController.navigate(CreatePostRoute)
                },
                onFavoritesClicked = {
                    navController.navigate(FavoritesRoute)
                }
            )
        }
        composable<PostDetailRoute> {
            PostDetailScreenRoute(
                onBackClicked = { navController.popBackStack() }
            )
        }
        composable<AuthorDetailRoute> { backStackEntry ->
            val route = backStackEntry.toRoute<AuthorDetailRoute>()
            AuthorDetailRoute(
                articleId = route.articleId,
                onBackClicked = { navController.popBackStack() }
            )
        }
        composable<CreatePostRoute> {
            CreatePostRoute(
                onBackClicked = { navController.popBackStack() },
                onPostSubmitted = { navController.popBackStack() }
            )
        }
        composable<FavoritesRoute> {
            FavoritesRoute(
                onBackClicked = { navController.popBackStack() },
                onSpacePostSelected = { postId ->
                    navController.navigate(PostDetailRoute(postId = postId))
                },
                onAuthorArticleSelected = { articleId ->
                    navController.navigate(AuthorDetailRoute(articleId = articleId))
                },
                onCanvasSelected = {
                    selectedTab = HubTab.STUDIO
                    navController.popBackStack()
                }
            )
        }
    }
}
