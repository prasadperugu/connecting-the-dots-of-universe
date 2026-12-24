package dev.prasad.ctdou.ui.component

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import dev.prasad.ctdou.ui.theme.ShimmerBase
import dev.prasad.ctdou.ui.theme.ShimmerHighlight
import dev.prasad.ctdou.ui.theme.SpaceHairline
import dev.prasad.ctdou.ui.theme.SpaceSurface

/**
 * Simple animated shimmer brush shared by all loading skeleton placeholders.
 */
@Composable
fun rememberShimmerBrush(): Brush {
    val transition = rememberInfiniteTransition(label = "shimmer")
    val offset by transition.animateFloat(
        initialValue = -400f,
        targetValue = 1200f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1200, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "shimmerOffset"
    )
    return Brush.linearGradient(
        colors = listOf(ShimmerBase, ShimmerHighlight, ShimmerBase),
        start = Offset(offset, 0f),
        end = Offset(offset + 420f, 180f)
    )
}

@Composable
fun ShimmerBlock(
    modifier: Modifier = Modifier,
    brush: Brush = rememberShimmerBrush(),
    cornerRadius: Dp = 8.dp
) {
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(cornerRadius))
            .background(brush)
    )
}

@Composable
fun FeedHeroShimmer(modifier: Modifier = Modifier) {
    val brush = rememberShimmerBrush()
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(24.dp),
        color = SpaceSurface,
        border = BorderStroke(1.dp, SpaceHairline)
    ) {
        Column {
            ShimmerBlock(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(185.dp),
                brush = brush,
                cornerRadius = 0.dp
            )
            Column(modifier = Modifier.padding(16.dp)) {
                ShimmerBlock(modifier = Modifier.fillMaxWidth(0.9f).height(18.dp), brush = brush)
                Spacer(Modifier.height(8.dp))
                ShimmerBlock(modifier = Modifier.fillMaxWidth(0.6f).height(18.dp), brush = brush)
                Spacer(Modifier.height(14.dp))
                ShimmerBlock(modifier = Modifier.fillMaxWidth(0.95f).height(12.dp), brush = brush)
                Spacer(Modifier.height(6.dp))
                ShimmerBlock(modifier = Modifier.fillMaxWidth(0.7f).height(12.dp), brush = brush)
                Spacer(Modifier.height(14.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    ShimmerBlock(modifier = Modifier.width(96.dp).height(14.dp), brush = brush)
                    ShimmerBlock(modifier = Modifier.width(84.dp).height(14.dp), brush = brush)
                }
            }
        }
    }
}

@Composable
fun FeedCardShimmer(modifier: Modifier = Modifier) {
    val brush = rememberShimmerBrush()
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        color = SpaceSurface,
        border = BorderStroke(1.dp, SpaceHairline)
    ) {
        Row(
            modifier = Modifier.padding(14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            ShimmerBlock(
                modifier = Modifier.size(68.dp),
                brush = brush,
                cornerRadius = 14.dp
            )
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                ShimmerBlock(modifier = Modifier.width(78.dp).height(10.dp), brush = brush)
                Spacer(Modifier.height(8.dp))
                ShimmerBlock(modifier = Modifier.fillMaxWidth(0.92f).height(14.dp), brush = brush)
                Spacer(Modifier.height(6.dp))
                ShimmerBlock(modifier = Modifier.fillMaxWidth(0.6f).height(14.dp), brush = brush)
                Spacer(Modifier.height(8.dp))
                ShimmerBlock(modifier = Modifier.width(64.dp).height(10.dp), brush = brush)
            }
        }
    }
}

@Composable
fun AuthorStoryShimmer(modifier: Modifier = Modifier) {
    val brush = rememberShimmerBrush()
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        color = SpaceSurface,
        border = BorderStroke(1.dp, SpaceHairline)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                ShimmerBlock(modifier = Modifier.width(120.dp).height(11.dp), brush = brush)
                ShimmerBlock(modifier = Modifier.size(18.dp), brush = brush, cornerRadius = 4.dp)
            }
            Spacer(Modifier.height(10.dp))
            ShimmerBlock(modifier = Modifier.fillMaxWidth(0.75f).height(19.dp), brush = brush)
            Spacer(Modifier.height(8.dp))
            ShimmerBlock(modifier = Modifier.fillMaxWidth(0.95f).height(12.dp), brush = brush)
            Spacer(Modifier.height(5.dp))
            ShimmerBlock(modifier = Modifier.fillMaxWidth(0.65f).height(12.dp), brush = brush)
        }
    }
}

@Composable
fun DetailScreenShimmer(modifier: Modifier = Modifier) {
    val brush = rememberShimmerBrush()
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(16.dp)
    ) {
        ShimmerBlock(
            modifier = Modifier
                .fillMaxWidth()
                .height(220.dp),
            brush = brush,
            cornerRadius = 18.dp
        )
        Spacer(Modifier.height(16.dp))
        ShimmerBlock(modifier = Modifier.width(110.dp).height(22.dp), brush = brush, cornerRadius = 50.dp)
        Spacer(Modifier.height(12.dp))
        ShimmerBlock(modifier = Modifier.fillMaxWidth(0.92f).height(24.dp), brush = brush)
        Spacer(Modifier.height(8.dp))
        ShimmerBlock(modifier = Modifier.fillMaxWidth(0.65f).height(24.dp), brush = brush)
        Spacer(Modifier.height(10.dp))
        ShimmerBlock(modifier = Modifier.width(140.dp).height(12.dp), brush = brush)
        Spacer(Modifier.height(20.dp))
        repeat(5) { idx ->
            ShimmerBlock(
                modifier = Modifier
                    .fillMaxWidth(if (idx == 4) 0.55f else 0.96f)
                    .height(14.dp),
                brush = brush
            )
            Spacer(Modifier.height(10.dp))
        }
    }
}
