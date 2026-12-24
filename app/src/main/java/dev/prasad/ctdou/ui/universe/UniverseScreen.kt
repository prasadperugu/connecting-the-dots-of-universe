package dev.prasad.ctdou.ui.universe

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.CloudOff
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Sync
import androidx.compose.material.icons.outlined.BookmarkBorder
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil.compose.AsyncImage
import coil.request.ImageRequest
import dev.prasad.ctdou.ui.component.ConstellationBackdrop
import dev.prasad.ctdou.ui.component.CosmicHeaderBar
import dev.prasad.ctdou.ui.component.FeedCardShimmer
import dev.prasad.ctdou.ui.component.FeedHeroShimmer
import dev.prasad.ctdou.ui.model.PostPreviewUiModel
import dev.prasad.ctdou.ui.theme.CosmicIndigo
import dev.prasad.ctdou.ui.theme.MutedText
import dev.prasad.ctdou.ui.theme.NebulaCyan
import dev.prasad.ctdou.ui.theme.ObsidianBg
import dev.prasad.ctdou.ui.theme.SlateText
import dev.prasad.ctdou.ui.theme.SpaceHairline
import dev.prasad.ctdou.ui.theme.SpaceSurface
import dev.prasad.ctdou.ui.theme.SpaceSurfaceElevated
import dev.prasad.ctdou.ui.theme.StarAmber
import dev.prasad.ctdou.ui.theme.StarWhite
import dev.prasad.ctdou.ui.theme.SupernovaRose
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.filter

@Composable
fun UniverseRoute(
    onPostSelected: (String) -> Unit,
    onCreatePostClicked: () -> Unit,
    onFavoritesClicked: () -> Unit,
    viewModel: UniverseViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    UniverseScreen(
        uiState = uiState,
        onCategorySelected = viewModel::selectCategory,
        onRefresh = viewModel::refreshFeed,
        onLoadMore = viewModel::loadNextPage,
        onDismissError = viewModel::dismissError,
        onRetrySync = viewModel::retryPendingSync,
        onLikeClicked = viewModel::toggleLike,
        onShareClicked = viewModel::toggleShare,
        onBookmarkClicked = viewModel::toggleBookmark,
        onPostSelected = onPostSelected,
        onCreatePostClicked = onCreatePostClicked,
        onFavoritesClicked = onFavoritesClicked
    )
}

@Composable
fun UniverseScreen(
    uiState: UniverseUiState,
    onCategorySelected: (FeedCategory) -> Unit,
    onRefresh: () -> Unit,
    onLoadMore: () -> Unit,
    onDismissError: () -> Unit,
    onRetrySync: () -> Unit,
    onLikeClicked: (String) -> Unit,
    onShareClicked: (String) -> Unit,
    onBookmarkClicked: (String) -> Unit,
    onPostSelected: (String) -> Unit,
    onCreatePostClicked: () -> Unit,
    onFavoritesClicked: () -> Unit
) {
    val listState = rememberLazyListState()

    LaunchedEffect(listState, uiState.posts.size, uiState.hasMorePages, uiState.isLoadingMore) {
        snapshotFlow {
            val layoutInfo = listState.layoutInfo
            val totalItems = layoutInfo.totalItemsCount
            val lastVisible = layoutInfo.visibleItemsInfo.lastOrNull()?.index ?: 0
            totalItems > 0 && lastVisible >= totalItems - 3
        }
            .distinctUntilChanged()
            .filter { shouldLoad -> shouldLoad && uiState.hasMorePages && !uiState.isLoadingMore }
            .collect { onLoadMore() }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianBg)
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            CosmicHeaderBar(
                eyebrow = "CONNECTING THE DOTS",
                title = "Cosmos Feed",
                savedCount = uiState.totalSavedCount,
                onFavoritesClicked = onFavoritesClicked,
                trailingAction = {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = SpaceSurface,
                        border = BorderStroke(1.dp, SpaceHairline),
                        modifier = Modifier
                            .size(38.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .clickable(onClick = onRefresh)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Default.Refresh,
                                contentDescription = "Refresh feed",
                                tint = SlateText,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }
            )

            // Category Filter Chips
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp, vertical = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                FeedCategory.entries.forEach { category ->
                    val active = category == uiState.selectedCategory
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = if (active) NebulaCyan else SpaceSurface,
                        border = BorderStroke(1.dp, if (active) NebulaCyan else SpaceHairline),
                        modifier = Modifier
                            .clip(RoundedCornerShape(50))
                            .clickable { onCategorySelected(category) }
                    ) {
                        Text(
                            text = category.label,
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp),
                            color = if (active) ObsidianBg else SlateText,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }

            if (uiState.isLoading && uiState.posts.isNotEmpty()) {
                LinearProgressIndicator(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 6.dp),
                    color = NebulaCyan,
                    trackColor = SpaceSurface
                )
            }

            if (uiState.errorMessage != null) {
                CosmicStatusBanner(
                    icon = Icons.Default.CloudOff,
                    message = uiState.errorMessage,
                    accent = SupernovaRose,
                    actionLabel = "Retry",
                    onAction = onRefresh,
                    onDismiss = onDismissError
                )
            }

            if (uiState.pendingSyncCount > 0) {
                CosmicStatusBanner(
                    icon = Icons.Default.Sync,
                    message = "${uiState.pendingSyncCount} interaction(s) queued offline",
                    accent = StarAmber,
                    actionLabel = "Sync",
                    onAction = onRetrySync,
                    onDismiss = null
                )
            }

            if (uiState.isLoading && uiState.posts.isEmpty()) {
                LazyColumn(
                    contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 12.dp, bottom = 110.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp),
                    modifier = Modifier.fillMaxSize()
                ) {
                    item { FeedHeroShimmer() }
                    items(4) { FeedCardShimmer() }
                }
            } else if (uiState.posts.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(bottom = 90.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = "No articles in this filter yet.",
                            color = SlateText,
                            fontSize = 15.sp
                        )
                        Spacer(Modifier.height(8.dp))
                        TextButton(onClick = { onCategorySelected(FeedCategory.ALL) }) {
                            Text("Show All Articles", color = NebulaCyan)
                        }
                    }
                }
            } else {
                val hero = uiState.posts.first()
                val rest = uiState.posts.drop(1)

                LazyColumn(
                    state = listState,
                    contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 12.dp, bottom = 110.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.fillMaxSize()
                ) {
                    item(key = "hero_${hero.id}") {
                        FeaturedSpaceHeroCard(
                            post = hero,
                            onPostClick = { onPostSelected(hero.id) },
                            onLikeClick = { onLikeClicked(hero.id) },
                            onShareClick = { onShareClicked(hero.id) },
                            onBookmarkClick = { onBookmarkClicked(hero.id) }
                        )
                    }

                    items(items = rest, key = { it.id }) { post ->
                        CompactSpaceCard(
                            post = post,
                            onPostClick = { onPostSelected(post.id) },
                            onLikeClick = { onLikeClicked(post.id) },
                            onBookmarkClick = { onBookmarkClicked(post.id) }
                        )
                    }

                    if (uiState.isLoadingMore) {
                        item(key = "loading_more_shimmer") {
                            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                                FeedCardShimmer()
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(vertical = 8.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    CircularProgressIndicator(
                                        modifier = Modifier.size(22.dp),
                                        color = NebulaCyan,
                                        strokeWidth = 2.dp
                                    )
                                }
                            }
                        }
                    } else if (!uiState.hasMorePages && uiState.selectedCategory == FeedCategory.ALL) {
                        item(key = "end_of_feed") {
                            Text(
                                text = "You're all caught up on cosmos news.",
                                color = MutedText,
                                fontSize = 12.sp,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 14.dp)
                            )
                        }
                    }
                }
            }
        }

        // Compose new post FAB positioned above the floating nav pill
        FloatingActionButton(
            onClick = onCreatePostClicked,
            containerColor = NebulaCyan,
            contentColor = ObsidianBg,
            shape = CircleShape,
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(end = 22.dp, bottom = 96.dp)
        ) {
            Icon(Icons.Default.Add, contentDescription = "Create Space Post")
        }
    }
}

@Composable
private fun FeaturedSpaceHeroCard(
    post: PostPreviewUiModel,
    onPostClick: () -> Unit,
    onLikeClick: () -> Unit,
    onShareClick: () -> Unit,
    onBookmarkClick: () -> Unit
) {
    val context = LocalContext.current
    val imageRequest = remember(post.previewImageUrl, context) {
        ImageRequest.Builder(context)
            .data(post.previewImageUrl)
            .size(width = 960, height = 540)
            .crossfade(true)
            .build()
    }

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(24.dp))
            .clickable(onClick = onPostClick),
        shape = RoundedCornerShape(24.dp),
        color = SpaceSurface,
        border = BorderStroke(1.dp, SpaceHairline)
    ) {
        Column {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(195.dp)
                    .background(
                        Brush.linearGradient(
                            listOf(Color(0xFF0E1B36), Color(0xFF1E1747), Color(0xFF0B2E38))
                        )
                    )
            ) {
                if (post.previewImageUrl.isNotBlank()) {
                    AsyncImage(
                        model = imageRequest,
                        contentDescription = post.title,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                }
                ConstellationBackdrop(modifier = Modifier.fillMaxSize())
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                listOf(Color.Transparent, ObsidianBg.copy(alpha = 0.88f))
                            )
                        )
                )

                Surface(
                    modifier = Modifier
                        .padding(14.dp)
                        .align(Alignment.TopStart),
                    shape = RoundedCornerShape(50),
                    color = ObsidianBg.copy(alpha = 0.78f),
                    border = BorderStroke(1.dp, NebulaCyan.copy(alpha = 0.5f))
                ) {
                    Text(
                        text = "FEATURED • ${post.sourceLabel.uppercase()}",
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                        color = NebulaCyan,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 0.9.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                Surface(
                    modifier = Modifier
                        .padding(14.dp)
                        .align(Alignment.TopEnd)
                        .size(36.dp)
                        .clip(CircleShape)
                        .clickable(onClick = onBookmarkClick),
                    shape = CircleShape,
                    color = ObsidianBg.copy(alpha = 0.78f)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = if (post.isBookmarked) Icons.Filled.Bookmark else Icons.Outlined.BookmarkBorder,
                            contentDescription = "Bookmark",
                            tint = if (post.isBookmarked) StarAmber else StarWhite,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }

                Text(
                    text = post.title,
                    color = StarWhite,
                    fontSize = 19.sp,
                    lineHeight = 24.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .padding(16.dp)
                )
            }

            Column(modifier = Modifier.padding(16.dp)) {
                Text(
                    text = post.summary,
                    color = SlateText,
                    fontSize = 13.sp,
                    lineHeight = 19.sp,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(Modifier.height(12.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .clickable(onClick = onLikeClick)
                            .padding(horizontal = 4.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = if (post.isLiked) Icons.Filled.Favorite else Icons.Filled.FavoriteBorder,
                            contentDescription = "Like",
                            tint = if (post.isLiked) SupernovaRose else SlateText,
                            modifier = Modifier.size(17.dp)
                        )
                        Spacer(Modifier.width(5.dp))
                        Text("${post.likeCount}", color = StarWhite, fontSize = 12.sp, fontWeight = FontWeight.Medium)
                    }
                    Spacer(Modifier.width(12.dp))
                    Row(
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .clickable(onClick = onShareClick)
                            .padding(horizontal = 4.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Share,
                            contentDescription = "Share",
                            tint = if (post.isShared) NebulaCyan else SlateText,
                            modifier = Modifier.size(17.dp)
                        )
                        Spacer(Modifier.width(5.dp))
                        Text("${post.shareCount}", color = SlateText, fontSize = 12.sp)
                    }
                    Spacer(Modifier.weight(1f))
                    Text(post.publishedAt, color = MutedText, fontSize = 11.sp)
                }
            }
        }
    }
}

@Composable
private fun CompactSpaceCard(
    post: PostPreviewUiModel,
    onPostClick: () -> Unit,
    onLikeClick: () -> Unit,
    onBookmarkClick: () -> Unit
) {
    val context = LocalContext.current
    val imageRequest = remember(post.previewImageUrl, context) {
        ImageRequest.Builder(context)
            .data(post.previewImageUrl)
            .size(width = 240, height = 240)
            .crossfade(true)
            .build()
    }

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .clickable(onClick = onPostClick),
        shape = RoundedCornerShape(18.dp),
        color = SpaceSurface,
        border = BorderStroke(1.dp, SpaceHairline)
    ) {
        Row(
            modifier = Modifier.padding(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(72.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(
                        Brush.linearGradient(listOf(SpaceSurfaceElevated, CosmicIndigo.copy(alpha = 0.45f)))
                    ),
                contentAlignment = Alignment.Center
            ) {
                if (post.previewImageUrl.isNotBlank()) {
                    AsyncImage(
                        model = imageRequest,
                        contentDescription = post.title,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                }
            }

            Spacer(Modifier.width(12.dp))

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = if (post.isUserCreated) "YOUR POST" else post.sourceLabel.uppercase(),
                    color = if (post.isUserCreated) StarAmber else NebulaCyan,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 0.8.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(Modifier.height(3.dp))
                Text(
                    text = post.title,
                    color = StarWhite,
                    fontSize = 14.sp,
                    lineHeight = 19.sp,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(Modifier.height(5.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = "${post.likeCount} likes • ${post.publishedAt}",
                        color = MutedText,
                        fontSize = 11.sp,
                        modifier = Modifier.clickable(onClick = onLikeClick)
                    )
                }
            }

            IconButton(onClick = onBookmarkClick) {
                Icon(
                    imageVector = if (post.isBookmarked) Icons.Filled.Bookmark else Icons.Outlined.BookmarkBorder,
                    contentDescription = "Bookmark",
                    tint = if (post.isBookmarked) StarAmber else SlateText,
                    modifier = Modifier.size(20.dp)
                )
            }
        }
    }
}

@Composable
private fun CosmicStatusBanner(
    icon: ImageVector,
    message: String,
    accent: Color,
    actionLabel: String,
    onAction: () -> Unit,
    onDismiss: (() -> Unit)?
) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp, vertical = 6.dp),
        shape = RoundedCornerShape(14.dp),
        color = SpaceSurfaceElevated,
        border = BorderStroke(1.dp, accent.copy(alpha = 0.45f))
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
        ) {
            Icon(icon, contentDescription = null, tint = accent, modifier = Modifier.size(16.dp))
            Spacer(Modifier.width(8.dp))
            Text(
                text = message,
                color = StarWhite,
                fontSize = 12.sp,
                modifier = Modifier.weight(1f)
            )
            TextButton(onClick = onAction) {
                Text(actionLabel, color = accent, fontSize = 12.sp, fontWeight = FontWeight.Bold)
            }
            if (onDismiss != null) {
                IconButton(onClick = onDismiss, modifier = Modifier.size(28.dp)) {
                    Icon(Icons.Default.Close, contentDescription = "Dismiss", tint = SlateText, modifier = Modifier.size(15.dp))
                }
            }
        }
    }
}
