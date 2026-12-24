package dev.prasad.ctdou.ui.author

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.displayCutoutPadding
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material.icons.outlined.BookmarkBorder
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import dev.prasad.ctdou.data.remote.AuthorRssRemoteDataSource
import dev.prasad.ctdou.model.AuthorArticle
import dev.prasad.ctdou.ui.component.AuthorStoryShimmer
import dev.prasad.ctdou.ui.component.ConstellationBackdrop
import dev.prasad.ctdou.ui.component.CosmicHeaderBar
import dev.prasad.ctdou.ui.component.DetailScreenShimmer
import dev.prasad.ctdou.ui.component.NativeHtmlText
import dev.prasad.ctdou.ui.theme.CosmicIndigo
import dev.prasad.ctdou.ui.theme.MutedText
import dev.prasad.ctdou.ui.theme.NebulaCyan
import dev.prasad.ctdou.ui.theme.ObsidianBg
import dev.prasad.ctdou.ui.theme.SlateText
import dev.prasad.ctdou.ui.theme.SpaceHairline
import dev.prasad.ctdou.ui.theme.SpaceSurface
import dev.prasad.ctdou.ui.theme.StarAmber
import dev.prasad.ctdou.ui.theme.StarWhite

@Composable
fun AuthorRoute(
    onArticleSelected: (String) -> Unit,
    onFavoritesClicked: () -> Unit,
    viewModel: AuthorViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    AuthorScreen(
        uiState = uiState,
        onRefresh = viewModel::refresh,
        onArticleSelected = onArticleSelected,
        onBookmarkToggled = viewModel::toggleBookmark,
        onFavoritesClicked = onFavoritesClicked
    )
}

@Composable
fun AuthorScreen(
    uiState: AuthorUiState,
    onRefresh: () -> Unit,
    onArticleSelected: (String) -> Unit,
    onBookmarkToggled: (AuthorArticle) -> Unit,
    onFavoritesClicked: () -> Unit
) {
    val uriHandler = LocalUriHandler.current

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianBg)
    ) {
        CosmicHeaderBar(
            eyebrow = "AUTHOR THOUGHTS • MEDIUM",
            title = "Prasad's Desk",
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
                            contentDescription = "Refresh Medium stories",
                            tint = SlateText,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }
        )

        if (uiState.isLoading && uiState.articles.isNotEmpty()) {
            LinearProgressIndicator(
                modifier = Modifier.fillMaxWidth(),
                color = CosmicIndigo,
                trackColor = SpaceSurface
            )
        }

        LazyColumn(
            contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 6.dp, bottom = 110.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier.fillMaxSize()
        ) {
            item(key = "author_profile") {
                Surface(
                    shape = RoundedCornerShape(24.dp),
                    color = SpaceSurface,
                    border = BorderStroke(1.dp, CosmicIndigo.copy(alpha = 0.4f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Box(
                        modifier = Modifier.background(
                            Brush.linearGradient(
                                listOf(Color(0xFF151C36), Color(0xFF1E163B), SpaceSurface)
                            )
                        )
                    ) {
                        ConstellationBackdrop(modifier = Modifier.matchParentSize())
                        Column(modifier = Modifier.padding(18.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Box(
                                    modifier = Modifier
                                        .size(56.dp)
                                        .clip(CircleShape)
                                        .background(Brush.linearGradient(listOf(NebulaCyan, CosmicIndigo))),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text("PP", color = ObsidianBg, fontWeight = FontWeight.ExtraBold, fontSize = 20.sp)
                                }
                                Spacer(Modifier.width(14.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Text("Prasad Perugu", color = StarWhite, fontSize = 18.sp, fontWeight = FontWeight.Bold)
                                        Spacer(Modifier.width(6.dp))
                                        Icon(Icons.Filled.Verified, null, tint = NebulaCyan, modifier = Modifier.size(16.dp))
                                    }
                                    Text("Android Engineer • @prasadperugu", color = SlateText, fontSize = 12.sp)
                                }
                            }
                            Spacer(Modifier.height(12.dp))
                            Text(
                                text = "Notes on Kotlin internals, Android architecture, Jetpack Compose, and connecting ideas across engineering.",
                                color = StarWhite.copy(alpha = 0.85f),
                                fontSize = 13.sp,
                                lineHeight = 19.sp
                            )
                            Spacer(Modifier.height(14.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                    Text("Kotlin", color = NebulaCyan, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                                    Text("•", color = MutedText)
                                    Text("Android", color = CosmicIndigo, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                                    Text("•", color = MutedText)
                                    Text("Compose", color = StarAmber, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                                }
                                Surface(
                                    shape = RoundedCornerShape(50),
                                    color = NebulaCyan,
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(50))
                                        .clickable { uriHandler.openUri(AuthorRssRemoteDataSource.MEDIUM_PROFILE_URL) }
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text("Medium", color = ObsidianBg, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                        Spacer(Modifier.width(4.dp))
                                        Icon(Icons.AutoMirrored.Filled.ArrowForward, null, tint = ObsidianBg, modifier = Modifier.size(13.dp))
                                    }
                                }
                            }
                        }
                    }
                }
            }

            item(key = "stories_label") {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 6.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "LATEST STORIES",
                        color = MutedText,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 1.4.sp
                    )
                    if (uiState.isOfflineFallback) {
                        Text("Showing cached stories", color = StarAmber, fontSize = 11.sp)
                    }
                }
            }

            if (uiState.isLoading && uiState.articles.isEmpty()) {
                items(4) { AuthorStoryShimmer() }
            } else {
                items(items = uiState.articles, key = { it.id }) { article ->
                    AuthorStoryCard(
                        article = article,
                        onClick = { onArticleSelected(article.id) },
                        onBookmarkClick = { onBookmarkToggled(article) }
                    )
                }
            }
        }
    }
}

@Composable
private fun AuthorStoryCard(
    article: AuthorArticle,
    onClick: () -> Unit,
    onBookmarkClick: () -> Unit
) {
    val primaryTag = article.categories.firstOrNull()?.uppercase() ?: "ARTICLE"
    val meta = "$primaryTag • ${article.publishedAt} • ${article.readTimeMinutes} MIN"

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(20.dp),
        color = SpaceSurface,
        border = BorderStroke(1.dp, SpaceHairline)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = meta,
                    color = CosmicIndigo,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 0.8.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                Icon(
                    imageVector = if (article.isBookmarked) Icons.Filled.Bookmark else Icons.Outlined.BookmarkBorder,
                    contentDescription = "Save story",
                    tint = if (article.isBookmarked) StarAmber else SlateText,
                    modifier = Modifier
                        .size(22.dp)
                        .clip(CircleShape)
                        .clickable(onClick = onBookmarkClick)
                        .padding(1.dp)
                )
            }
            Spacer(Modifier.height(6.dp))
            Text(
                text = article.title,
                color = StarWhite,
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold,
                fontFamily = FontFamily.Serif
            )
            Spacer(Modifier.height(6.dp))
            Text(
                text = article.snippet,
                color = SlateText,
                fontSize = 13.sp,
                lineHeight = 19.sp,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
fun AuthorDetailRoute(
    articleId: String,
    onBackClicked: () -> Unit,
    viewModel: AuthorViewModel = hiltViewModel()
) {
    val flow = remember(articleId) { viewModel.observeArticle(articleId) }
    val article by flow.collectAsStateWithLifecycle(initialValue = null)
    val uriHandler = LocalUriHandler.current

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianBg)
            .statusBarsPadding()
            .navigationBarsPadding()
            .displayCutoutPadding()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Surface(
                shape = CircleShape,
                color = SpaceSurface,
                border = BorderStroke(1.dp, SpaceHairline),
                modifier = Modifier
                    .size(40.dp)
                    .clip(CircleShape)
                    .clickable(onClick = onBackClicked)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, "Back", tint = StarWhite, modifier = Modifier.size(20.dp))
                }
            }
            Spacer(Modifier.width(12.dp))
            Text("Prasad's Story", color = StarWhite, fontSize = 18.sp, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
            if (article != null) {
                IconButton(onClick = { viewModel.toggleBookmark(article!!) }) {
                    Icon(
                        imageVector = if (article!!.isBookmarked) Icons.Filled.Bookmark else Icons.Outlined.BookmarkBorder,
                        contentDescription = "Bookmark",
                        tint = if (article!!.isBookmarked) StarAmber else StarWhite
                    )
                }
            }
        }

        val current = article
        if (current == null) {
            DetailScreenShimmer()
        } else {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp, vertical = 8.dp)
            ) {
                Text(
                    text = "BY PRASAD PERUGU • ${current.publishedAt}",
                    color = CosmicIndigo,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 1.sp
                )
                Spacer(Modifier.height(8.dp))
                Text(
                    text = current.title,
                    color = StarWhite,
                    fontSize = 24.sp,
                    lineHeight = 30.sp,
                    fontWeight = FontWeight.Bold,
                    fontFamily = FontFamily.Serif
                )
                Spacer(Modifier.height(16.dp))
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = SpaceSurface,
                    border = BorderStroke(1.dp, SpaceHairline),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Box(modifier = Modifier.padding(16.dp)) {
                        NativeHtmlText(
                            html = current.contentHtml,
                            linkColor = NebulaCyan,
                            codeBackground = ObsidianBg
                        )
                    }
                }
                Spacer(Modifier.height(16.dp))
                if (current.url.startsWith("https://")) {
                    OutlinedButton(
                        onClick = { uriHandler.openUri(current.url) },
                        border = BorderStroke(1.dp, NebulaCyan),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.AutoMirrored.Filled.OpenInNew, null, tint = NebulaCyan, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text("Open Full Story on Medium", color = NebulaCyan)
                    }
                }
                Spacer(Modifier.height(24.dp))
            }
        }
    }
}
