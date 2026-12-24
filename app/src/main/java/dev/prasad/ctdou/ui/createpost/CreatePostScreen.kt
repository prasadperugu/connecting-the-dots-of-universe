package dev.prasad.ctdou.ui.createpost

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.FormatListBulleted
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.Code
import androidx.compose.material.icons.filled.FormatBold
import androidx.compose.material.icons.filled.FormatItalic
import androidx.compose.material.icons.filled.Link
import androidx.compose.material.icons.filled.Title
import androidx.compose.material3.AssistChip
import androidx.compose.material3.AssistChipDefaults
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil.compose.AsyncImage
import dev.prasad.ctdou.ui.component.NativeHtmlText
import dev.prasad.ctdou.ui.theme.MutedText
import dev.prasad.ctdou.ui.theme.NebulaCyan
import dev.prasad.ctdou.ui.theme.ObsidianBg
import dev.prasad.ctdou.ui.theme.SlateText
import dev.prasad.ctdou.ui.theme.SpaceHairline
import dev.prasad.ctdou.ui.theme.SpaceSurface
import dev.prasad.ctdou.ui.theme.SpaceSurfaceElevated
import dev.prasad.ctdou.ui.theme.StarWhite

@Composable
fun CreatePostRoute(
    onBackClicked: () -> Unit,
    onPostSubmitted: () -> Unit,
    viewModel: CreatePostViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    CreatePostScreen(
        uiState = uiState,
        onBackClicked = onBackClicked,
        onTitleChanged = viewModel::updateTitle,
        onSummaryChanged = viewModel::updateSummary,
        onContentHtmlChanged = viewModel::updateContentHtml,
        onImageUrlChanged = viewModel::updateImageUrl,
        onTogglePreview = viewModel::togglePreview,
        onInsertHeading = viewModel::insertHeading,
        onInsertBold = viewModel::insertBold,
        onInsertItalic = viewModel::insertItalic,
        onInsertBullet = viewModel::insertBullet,
        onInsertCode = viewModel::insertCode,
        onInsertLink = viewModel::insertLink,
        onSubmit = {
            if (viewModel.submitPost()) {
                onPostSubmitted()
            }
        }
    )
}

@Composable
fun CreatePostScreen(
    uiState: CreatePostUiState,
    onBackClicked: () -> Unit,
    onTitleChanged: (String) -> Unit,
    onSummaryChanged: (String) -> Unit,
    onContentHtmlChanged: (String) -> Unit,
    onImageUrlChanged: (String) -> Unit,
    onTogglePreview: () -> Unit,
    onInsertHeading: () -> Unit,
    onInsertBold: () -> Unit,
    onInsertItalic: () -> Unit,
    onInsertBullet: () -> Unit,
    onInsertCode: () -> Unit,
    onInsertLink: () -> Unit,
    onSubmit: () -> Unit
) {
    val fieldColors = OutlinedTextFieldDefaults.colors(
        focusedBorderColor = NebulaCyan,
        unfocusedBorderColor = SpaceHairline,
        focusedContainerColor = SpaceSurface,
        unfocusedContainerColor = SpaceSurface,
        focusedTextColor = StarWhite,
        unfocusedTextColor = StarWhite,
        focusedLabelColor = NebulaCyan,
        unfocusedLabelColor = SlateText
    )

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
            Text("Create Space Post", color = StarWhite, fontSize = 18.sp, fontWeight = FontWeight.Bold)
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 8.dp)
        ) {
            Text(
                text = "Share a discovery with the cosmos feed",
                color = SlateText,
                fontSize = 13.sp
            )

            Spacer(Modifier.height(14.dp))

            OutlinedTextField(
                value = uiState.title,
                onValueChange = onTitleChanged,
                label = { Text("Post Title *") },
                shape = RoundedCornerShape(14.dp),
                colors = fieldColors,
                modifier = Modifier.fillMaxWidth(),
                singleLine = true
            )

            Spacer(Modifier.height(12.dp))

            OutlinedTextField(
                value = uiState.summary,
                onValueChange = onSummaryChanged,
                label = { Text("Short Summary") },
                shape = RoundedCornerShape(14.dp),
                colors = fieldColors,
                modifier = Modifier.fillMaxWidth(),
                maxLines = 3
            )

            Spacer(Modifier.height(16.dp))

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("Rich Content Editor", color = StarWhite, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                FilterChip(
                    selected = uiState.showPreview,
                    onClick = onTogglePreview,
                    label = { Text(if (uiState.showPreview) "Edit HTML" else "Preview") },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = NebulaCyan,
                        selectedLabelColor = ObsidianBg,
                        containerColor = SpaceSurface,
                        labelColor = SlateText
                    )
                )
            }

            Spacer(Modifier.height(6.dp))

            val chipColors = AssistChipDefaults.assistChipColors(
                containerColor = SpaceSurface,
                labelColor = StarWhite,
                leadingIconContentColor = NebulaCyan
            )
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                AssistChip(onClick = onInsertHeading, label = { Text("H2") }, leadingIcon = { Icon(Icons.Default.Title, null, modifier = Modifier.size(16.dp)) }, colors = chipColors)
                AssistChip(onClick = onInsertBold, label = { Text("Bold") }, leadingIcon = { Icon(Icons.Default.FormatBold, null, modifier = Modifier.size(16.dp)) }, colors = chipColors)
                AssistChip(onClick = onInsertItalic, label = { Text("Italic") }, leadingIcon = { Icon(Icons.Default.FormatItalic, null, modifier = Modifier.size(16.dp)) }, colors = chipColors)
                AssistChip(onClick = onInsertBullet, label = { Text("List") }, leadingIcon = { Icon(Icons.AutoMirrored.Filled.FormatListBulleted, null, modifier = Modifier.size(16.dp)) }, colors = chipColors)
                AssistChip(onClick = onInsertCode, label = { Text("Code") }, leadingIcon = { Icon(Icons.Default.Code, null, modifier = Modifier.size(16.dp)) }, colors = chipColors)
                AssistChip(onClick = onInsertLink, label = { Text("Link") }, leadingIcon = { Icon(Icons.Default.Link, null, modifier = Modifier.size(16.dp)) }, colors = chipColors)
            }

            Spacer(Modifier.height(8.dp))

            if (uiState.showPreview) {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = SpaceSurfaceElevated,
                    border = BorderStroke(1.dp, SpaceHairline),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Box(modifier = Modifier.padding(14.dp)) {
                        val previewHtml = uiState.contentHtml.ifBlank {
                            "<h1>${uiState.title.ifBlank { "Post Preview" }}</h1><p>${uiState.summary.ifBlank { "Your formatted content appears here." }}</p>"
                        }
                        NativeHtmlText(
                            html = previewHtml,
                            linkColor = NebulaCyan,
                            codeBackground = ObsidianBg
                        )
                    }
                }
            } else {
                OutlinedTextField(
                    value = uiState.contentHtml,
                    onValueChange = onContentHtmlChanged,
                    label = { Text("HTML Content (toolbar or tags)") },
                    shape = RoundedCornerShape(14.dp),
                    colors = fieldColors,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(150.dp),
                    maxLines = 10
                )
            }

            Spacer(Modifier.height(12.dp))

            OutlinedTextField(
                value = uiState.imageUrl,
                onValueChange = onImageUrlChanged,
                label = { Text("Image URL (Optional)") },
                placeholder = { Text("https://…", color = MutedText) },
                shape = RoundedCornerShape(14.dp),
                colors = fieldColors,
                modifier = Modifier.fillMaxWidth(),
                singleLine = true
            )

            if (uiState.imageUrl.startsWith("https://") || uiState.imageUrl.startsWith("http://")) {
                Spacer(Modifier.height(12.dp))
                AsyncImage(
                    model = uiState.imageUrl,
                    contentDescription = "Post attachment preview",
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(160.dp)
                        .clip(RoundedCornerShape(16.dp)),
                    contentScale = ContentScale.Crop
                )
            }

            Spacer(Modifier.height(22.dp))

            Button(
                onClick = onSubmit,
                enabled = uiState.canSubmit,
                colors = ButtonDefaults.buttonColors(
                    containerColor = NebulaCyan,
                    contentColor = ObsidianBg,
                    disabledContainerColor = SpaceSurfaceElevated,
                    disabledContentColor = MutedText
                ),
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
            ) {
                Icon(Icons.AutoMirrored.Filled.Send, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text("POST SPACE UPDATE", fontWeight = FontWeight.Bold)
            }

            Spacer(Modifier.height(24.dp))
        }
    }
}
