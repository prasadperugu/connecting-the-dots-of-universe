package dev.prasad.ctdou.ui.createpost

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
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
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import dev.prasad.ctdou.ui.component.HtmlEncoder
import dev.prasad.ctdou.ui.component.NativeHtmlText

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CreatePostScreen(
    onBackClicked: () -> Unit,
    onPostCreated: (title: String, summary: String, contentHtml: String, imageUrl: String) -> Unit
) {
    var title by remember { mutableStateOf("") }
    var summary by remember { mutableStateOf("") }
    var contentHtml by remember { mutableStateOf("") }
    var imageUrl by remember { mutableStateOf("") }
    var showPreview by remember { mutableStateOf(false) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Create Space Post") },
                navigationIcon = {
                    IconButton(onClick = onBackClicked) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surfaceVariant
                )
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(16.dp)
        ) {
            Text(
                text = "Share a space discovery or news update",
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.primary
            )

            Spacer(modifier = Modifier.height(16.dp))

            OutlinedTextField(
                value = title,
                onValueChange = { title = it },
                label = { Text("Post Title *") },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true
            )

            Spacer(modifier = Modifier.height(12.dp))

            OutlinedTextField(
                value = summary,
                onValueChange = { summary = it },
                label = { Text("Short Summary") },
                modifier = Modifier.fillMaxWidth(),
                maxLines = 3
            )

            Spacer(modifier = Modifier.height(16.dp))

            // Post Editor Toolbar + HTML Encoder (sd_newsfeed.pdf Figure 3.9)
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = "Rich Content Editor",
                    style = MaterialTheme.typography.labelLarge
                )
                FilterChip(
                    selected = showPreview,
                    onClick = { showPreview = !showPreview },
                    label = { Text(if (showPreview) "Edit HTML" else "Preview") }
                )
            }

            Spacer(modifier = Modifier.height(6.dp))

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                AssistChip(
                    onClick = { contentHtml = HtmlEncoder.appendLineTag(contentHtml, "h2", "Section Heading") },
                    label = { Text("H2") },
                    leadingIcon = { Icon(Icons.Default.Title, contentDescription = null) }
                )
                AssistChip(
                    onClick = { contentHtml = HtmlEncoder.wrapTag(contentHtml, "b", "bold text") },
                    label = { Text("Bold") },
                    leadingIcon = { Icon(Icons.Default.FormatBold, contentDescription = null) }
                )
                AssistChip(
                    onClick = { contentHtml = HtmlEncoder.wrapTag(contentHtml, "i", "italic text") },
                    label = { Text("Italic") },
                    leadingIcon = { Icon(Icons.Default.FormatItalic, contentDescription = null) }
                )
                AssistChip(
                    onClick = { contentHtml = HtmlEncoder.appendBullet(contentHtml, "Key finding") },
                    label = { Text("List") },
                    leadingIcon = { Icon(Icons.AutoMirrored.Filled.FormatListBulleted, contentDescription = null) }
                )
                AssistChip(
                    onClick = { contentHtml = HtmlEncoder.wrapTag(contentHtml, "code", "JWST-NIRSpec") },
                    label = { Text("Code") },
                    leadingIcon = { Icon(Icons.Default.Code, contentDescription = null) }
                )
                AssistChip(
                    onClick = { contentHtml = HtmlEncoder.appendLink(contentHtml, "NASA Source", "https://www.nasa.gov") },
                    label = { Text("Link") },
                    leadingIcon = { Icon(Icons.Default.Link, contentDescription = null) }
                )
            }

            Spacer(modifier = Modifier.height(8.dp))

            if (showPreview) {
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Box(modifier = Modifier.padding(14.dp)) {
                        val previewHtml = contentHtml.ifBlank {
                            "<h1>${title.ifBlank { "Post Preview" }}</h1><p>${summary.ifBlank { "Your formatted content appears here." }}</p>"
                        }
                        NativeHtmlText(html = previewHtml)
                    }
                }
            } else {
                OutlinedTextField(
                    value = contentHtml,
                    onValueChange = { contentHtml = it },
                    label = { Text("HTML Content (use toolbar or type tags)") },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(150.dp),
                    maxLines = 10
                )
            }

            Spacer(modifier = Modifier.height(12.dp))

            OutlinedTextField(
                value = imageUrl,
                onValueChange = { imageUrl = it },
                label = { Text("Image URL (Optional)") },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true
            )

            if (imageUrl.startsWith("https://") || imageUrl.startsWith("http://")) {
                Spacer(modifier = Modifier.height(12.dp))
                AsyncImage(
                    model = imageUrl,
                    contentDescription = "Post attachment preview",
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(160.dp)
                        .clip(RoundedCornerShape(8.dp)),
                    contentScale = ContentScale.Crop
                )
            }

            Spacer(modifier = Modifier.height(24.dp))

            Button(
                onClick = {
                    if (title.isNotBlank()) {
                        onPostCreated(title, summary, contentHtml, imageUrl)
                    }
                },
                enabled = title.isNotBlank(),
                modifier = Modifier.fillMaxWidth()
            ) {
                Icon(Icons.AutoMirrored.Filled.Send, contentDescription = null)
                Spacer(modifier = Modifier.padding(horizontal = 4.dp))
                Text("POST SPACE UPDATE")
            }
        }
    }
}
