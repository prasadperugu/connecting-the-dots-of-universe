package dev.prasad.ctdou.ui.component

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.displayCutoutPadding
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.MenuBook
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Draw
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dev.prasad.ctdou.ui.theme.CosmicIndigo
import dev.prasad.ctdou.ui.theme.NebulaCyan
import dev.prasad.ctdou.ui.theme.SlateText
import dev.prasad.ctdou.ui.theme.SpaceHairline
import dev.prasad.ctdou.ui.theme.SpaceSurface
import dev.prasad.ctdou.ui.theme.SpaceSurfaceElevated
import dev.prasad.ctdou.ui.theme.StarAmber
import dev.prasad.ctdou.ui.theme.StarWhite

enum class HubTab(val label: String, val icon: ImageVector) {
    COSMOS("Cosmos", Icons.Outlined.AutoAwesome),
    AUTHOR("Prasad", Icons.AutoMirrored.Outlined.MenuBook),
    STUDIO("Studio", Icons.Outlined.Draw)
}

@Composable
fun ConstellationBackdrop(modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        val pts = listOf(
            Offset(size.width * 0.12f, size.height * 0.25f),
            Offset(size.width * 0.34f, size.height * 0.12f),
            Offset(size.width * 0.62f, size.height * 0.35f),
            Offset(size.width * 0.85f, size.height * 0.18f),
            Offset(size.width * 0.78f, size.height * 0.72f),
            Offset(size.width * 0.22f, size.height * 0.78f)
        )
        for (i in 0 until pts.size - 1) {
            drawLine(
                color = NebulaCyan.copy(alpha = 0.16f),
                start = pts[i],
                end = pts[i + 1],
                strokeWidth = 1.5f
            )
        }
        pts.forEachIndexed { idx, pt ->
            drawCircle(
                color = if (idx % 2 == 0) NebulaCyan.copy(alpha = 0.5f) else CosmicIndigo.copy(alpha = 0.55f),
                radius = if (idx == 2) 5f else 3f,
                center = pt
            )
        }
    }
}

@Composable
fun CosmicHeaderBar(
    eyebrow: String,
    title: String,
    savedCount: Int,
    onFavoritesClicked: () -> Unit,
    modifier: Modifier = Modifier,
    trailingAction: (@Composable () -> Unit)? = null
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .statusBarsPadding()
            .displayCutoutPadding()
            .padding(horizontal = 20.dp, vertical = 12.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = eyebrow,
                fontSize = 11.sp,
                fontWeight = FontWeight.SemiBold,
                letterSpacing = 1.5.sp,
                color = NebulaCyan
            )
            Text(
                text = title,
                fontSize = 24.sp,
                fontWeight = FontWeight.Bold,
                color = StarWhite,
                letterSpacing = (-0.5).sp
            )
        }
        Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            trailingAction?.invoke()
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = SpaceSurface,
                border = BorderStroke(1.dp, SpaceHairline),
                modifier = Modifier
                    .clip(RoundedCornerShape(16.dp))
                    .clickable(onClick = onFavoritesClicked)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = Icons.Filled.Bookmark,
                        contentDescription = "Open favorites vault",
                        tint = StarAmber,
                        modifier = Modifier.size(17.dp)
                    )
                    Text(
                        text = savedCount.toString(),
                        color = StarWhite,
                        fontWeight = FontWeight.Bold,
                        fontSize = 13.sp
                    )
                }
            }
        }
    }
}

@Composable
fun FloatingBottomNav(
    selectedTab: HubTab,
    onTabSelected: (HubTab) -> Unit,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(horizontal = 20.dp, vertical = 12.dp),
        contentAlignment = Alignment.Center
    ) {
        Surface(
            shape = RoundedCornerShape(28.dp),
            color = SpaceSurfaceElevated.copy(alpha = 0.96f),
            border = BorderStroke(1.dp, SpaceHairline),
            shadowElevation = 12.dp
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 8.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                HubTab.entries.forEach { tab ->
                    val selected = tab == selectedTab
                    val bg = if (selected) {
                        Brush.horizontalGradient(
                            listOf(NebulaCyan.copy(alpha = 0.22f), CosmicIndigo.copy(alpha = 0.26f))
                        )
                    } else {
                        Brush.horizontalGradient(listOf(Color.Transparent, Color.Transparent))
                    }
                    Row(
                        modifier = Modifier
                            .clip(RoundedCornerShape(22.dp))
                            .background(bg)
                            .then(
                                if (selected) {
                                    Modifier.border(
                                        width = 1.dp,
                                        color = NebulaCyan.copy(alpha = 0.45f),
                                        shape = RoundedCornerShape(22.dp)
                                    )
                                } else {
                                    Modifier
                                }
                            )
                            .clickable { onTabSelected(tab) }
                            .padding(horizontal = 18.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(7.dp)
                    ) {
                        Icon(
                            imageVector = tab.icon,
                            contentDescription = tab.label,
                            tint = if (selected) NebulaCyan else SlateText,
                            modifier = Modifier.size(19.dp)
                        )
                        Text(
                            text = tab.label,
                            color = if (selected) StarWhite else SlateText,
                            fontSize = 13.sp,
                            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium
                        )
                    }
                }
            }
        }
    }
}
