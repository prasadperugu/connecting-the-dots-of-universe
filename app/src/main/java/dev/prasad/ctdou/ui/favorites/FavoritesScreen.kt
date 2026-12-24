package dev.prasad.ctdou.ui.favorites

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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.outlined.BookmarkBorder
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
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
fun FavoritesRoute(
    onBackClicked: () -> Unit,
    onSpacePostSelected: (String) -> Unit,
    onAuthorArticleSelected: (String) -> Unit,
    onCanvasSelected: () -> Unit,
    viewModel: FavoritesViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    FavoritesScreen(
        uiState = uiState,
        onBackClicked = onBackClicked,
        onFilterSelected = viewModel::selectFilter,
        onItemClicked = { item ->
            when (item.kind) {
                FavoriteKind.SPACE -> onSpacePostSelected(item.id)
                FavoriteKind.AUTHOR -> onAuthorArticleSelected(item.id)
                FavoriteKind.CANVAS -> onCanvasSelected()
            }
        },
        onRemoveClicked = viewModel::removeFavorite
    )
}

@Composable
fun FavoritesScreen(
    uiState: FavoritesUiState,
    onBackClicked: () -> Unit,
    onFilterSelected: (FavoriteFilter) -> Unit,
    onItemClicked: (FavoriteItemUiModel) -> Unit,
    onRemoveClicked: (FavoriteItemUiModel) -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianBg)
            .statusBarsPadding()
            .navigationBarsPadding()
            .displayCutoutPadding()
    ) {
        // Header with back button
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 12.dp),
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
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "SAVED LOCALLY • ROOM SSOT",
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 1.4.sp,
                    color = StarAmber
                )
                Text(
                    text = "Your Favorites Vault",
                    fontSize = 22.sp,
                    fontWeight = FontWeight.Bold,
                    color = StarWhite
                )
            }
        }

        // Live counts row
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            SummaryMetricCard("${uiState.spaceCount}", "Space", NebulaCyan, Modifier.weight(1f)) {
                onFilterSelected(FavoriteFilter.SPACE)
            }
            SummaryMetricCard("${uiState.authorCount}", "Author", CosmicIndigo, Modifier.weight(1f)) {
                onFilterSelected(FavoriteFilter.AUTHOR)
            }
            SummaryMetricCard("${uiState.canvasCount}", "Canvas", StarAmber, Modifier.weight(1f)) {
                onFilterSelected(FavoriteFilter.CANVAS)
            }
        }

        Spacer(Modifier.height(14.dp))

        // Filter pills
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            FavoriteFilter.entries.forEach { filter ->
                val active = filter == uiState.selectedFilter
                val label = if (filter == FavoriteFilter.ALL) "All (${uiState.totalCount})" else filter.label
                Surface(
                    shape = RoundedCornerShape(50),
                    color = if (active) StarAmber else SpaceSurface,
                    border = BorderStroke(1.dp, if (active) StarAmber else SpaceHairline),
                    modifier = Modifier
                        .clip(RoundedCornerShape(50))
                        .clickable { onFilterSelected(filter) }
                ) {
                    Text(
                        text = label,
                        modifier = Modifier.padding(horizontal = 13.dp, vertical = 6.dp),
                        color = if (active) ObsidianBg else SlateText,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
        }

        Spacer(Modifier.height(12.dp))

        if (uiState.items.isEmpty()) {
            Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.padding(32.dp)) {
                    Icon(
                        imageVector = Icons.Outlined.BookmarkBorder,
                        contentDescription = null,
                        tint = MutedText,
                        modifier = Modifier.size(44.dp)
                    )
                    Spacer(Modifier.height(10.dp))
                    Text("No saved items yet", color = StarWhite, fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = "Bookmark Space articles, Prasad's Medium stories, or save a Studio sketch.",
                        color = SlateText,
                        fontSize = 13.sp
                    )
                }
            }
        } else {
            LazyColumn(
                contentPadding = PaddingValues(horizontal = 20.dp, vertical = 6.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.fillMaxSize()
            ) {
                items(items = uiState.items, key = { "${it.kind.name}_${it.id}" }) { item ->
                    val accent = when (item.kind) {
                        FavoriteKind.SPACE -> NebulaCyan
                        FavoriteKind.AUTHOR -> CosmicIndigo
                        FavoriteKind.CANVAS -> StarAmber
                    }
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(18.dp))
                            .clickable { onItemClicked(item) },
                        shape = RoundedCornerShape(18.dp),
                        color = SpaceSurface,
                        border = BorderStroke(1.dp, SpaceHairline)
                    ) {
                        Row(
                            modifier = Modifier.padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .width(4.dp)
                                    .height(44.dp)
                                    .clip(RoundedCornerShape(4.dp))
                                    .background(accent)
                            )
                            Spacer(Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = item.kind.label.uppercase(),
                                    color = accent,
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold,
                                    letterSpacing = 1.sp
                                )
                                Spacer(Modifier.height(3.dp))
                                Text(
                                    text = item.title,
                                    color = StarWhite,
                                    fontSize = 15.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    fontFamily = if (item.kind == FavoriteKind.AUTHOR) FontFamily.Serif else FontFamily.Default,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Spacer(Modifier.height(2.dp))
                                Text(item.subtitle, color = MutedText, fontSize = 11.sp)
                            }
                            IconButton(onClick = { onRemoveClicked(item) }) {
                                Icon(Icons.Filled.Bookmark, "Remove bookmark", tint = StarAmber, modifier = Modifier.size(20.dp))
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SummaryMetricCard(
    count: String,
    label: String,
    color: Color,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Surface(
        modifier = modifier
            .clip(RoundedCornerShape(18.dp))
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(18.dp),
        color = SpaceSurface,
        border = BorderStroke(1.dp, color.copy(alpha = 0.35f))
    ) {
        Column(
            modifier = Modifier.padding(vertical = 12.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(count, color = color, fontSize = 22.sp, fontWeight = FontWeight.ExtraBold)
            Text(label, color = SlateText, fontSize = 11.sp, fontWeight = FontWeight.Medium)
        }
    }
}
