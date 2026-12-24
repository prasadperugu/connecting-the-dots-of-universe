package dev.prasad.ctdou.ui.studio

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Redo
import androidx.compose.material.icons.automirrored.filled.Undo
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.outlined.Brush
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Hub
import androidx.compose.material.icons.outlined.TextFields
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import dev.prasad.ctdou.model.CanvasNote
import dev.prasad.ctdou.model.CanvasPoint
import dev.prasad.ctdou.model.StudioMode
import dev.prasad.ctdou.ui.component.CosmicHeaderBar
import dev.prasad.ctdou.ui.theme.CosmicIndigo
import dev.prasad.ctdou.ui.theme.MutedText
import dev.prasad.ctdou.ui.theme.NebulaCyan
import dev.prasad.ctdou.ui.theme.ObsidianBg
import dev.prasad.ctdou.ui.theme.SlateText
import dev.prasad.ctdou.ui.theme.SpaceCanvasBg
import dev.prasad.ctdou.ui.theme.SpaceHairline
import dev.prasad.ctdou.ui.theme.SpaceSurface
import dev.prasad.ctdou.ui.theme.SpaceSurfaceElevated
import dev.prasad.ctdou.ui.theme.StarAmber
import dev.prasad.ctdou.ui.theme.StarWhite
import dev.prasad.ctdou.ui.theme.SupernovaRose

private val StudioPalette = listOf(
    0xFF5EEAD4L, // NebulaCyan
    0xFF8B5CF6L, // CosmicIndigo
    0xFFFBBF24L, // StarAmber
    0xFFFB7185L, // SupernovaRose
    0xFFF4F7FBL  // StarWhite
)

@Composable
fun CanvasStudioRoute(
    onFavoritesClicked: () -> Unit,
    viewModel: CanvasStudioViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    CanvasStudioScreen(
        uiState = uiState,
        onModeSelected = viewModel::setMode,
        onColorSelected = viewModel::selectColor,
        onTitleChanged = viewModel::updateTitle,
        onNoteTextChanged = viewModel::updateNoteText,
        onStrokeCompleted = viewModel::addStroke,
        onDotAdded = viewModel::addDot,
        onUndo = viewModel::undo,
        onRedo = viewModel::redo,
        onClear = viewModel::clearCanvas,
        onSave = { viewModel.saveCurrent() },
        onLoadNote = viewModel::loadNote,
        onFavoritesClicked = onFavoritesClicked
    )
}

@Composable
fun CanvasStudioScreen(
    uiState: CanvasStudioUiState,
    onModeSelected: (StudioMode) -> Unit,
    onColorSelected: (Long) -> Unit,
    onTitleChanged: (String) -> Unit,
    onNoteTextChanged: (String) -> Unit,
    onStrokeCompleted: (List<CanvasPoint>) -> Unit,
    onDotAdded: (CanvasPoint) -> Unit,
    onUndo: () -> Unit,
    onRedo: () -> Unit,
    onClear: () -> Unit,
    onSave: () -> Unit,
    onLoadNote: (CanvasNote) -> Unit,
    onFavoritesClicked: () -> Unit
) {
    val activeStrokePoints = remember { mutableStateListOf<CanvasPoint>() }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianBg)
    ) {
        CosmicHeaderBar(
            eyebrow = "YOUR THOUGHTS • CANVAS",
            title = "Constellation Studio",
            savedCount = uiState.totalSavedCount,
            onFavoritesClicked = onFavoritesClicked,
            trailingAction = {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = NebulaCyan,
                    modifier = Modifier
                        .clip(RoundedCornerShape(14.dp))
                        .clickable(onClick = onSave)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Icon(Icons.Filled.Check, null, tint = ObsidianBg, modifier = Modifier.size(16.dp))
                        Text("Save", color = ObsidianBg, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }
        )

        // Title input
        OutlinedTextField(
            value = uiState.title,
            onValueChange = onTitleChanged,
            placeholder = { Text("Name this sketch or idea map…", color = MutedText, fontSize = 13.sp) },
            singleLine = true,
            shape = RoundedCornerShape(14.dp),
            colors = OutlinedTextFieldDefaults.colors(
                focusedBorderColor = NebulaCyan,
                unfocusedBorderColor = SpaceHairline,
                focusedContainerColor = SpaceSurface,
                unfocusedContainerColor = SpaceSurface,
                focusedTextColor = StarWhite,
                unfocusedTextColor = StarWhite
            ),
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
        )

        Spacer(Modifier.height(10.dp))

        // Mode switcher
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 20.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            StudioMode.entries.forEach { mode ->
                val active = mode == uiState.mode
                val icon = when (mode) {
                    StudioMode.FREEHAND -> Icons.Outlined.Brush
                    StudioMode.CONNECT_DOTS -> Icons.Outlined.Hub
                    StudioMode.NOTE -> Icons.Outlined.TextFields
                }
                Surface(
                    shape = RoundedCornerShape(50),
                    color = if (active) SpaceSurfaceElevated else SpaceSurface,
                    border = BorderStroke(1.dp, if (active) NebulaCyan else SpaceHairline),
                    modifier = Modifier
                        .clip(RoundedCornerShape(50))
                        .clickable { onModeSelected(mode) }
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Icon(icon, null, tint = if (active) NebulaCyan else SlateText, modifier = Modifier.size(15.dp))
                        Text(mode.label, color = if (active) StarWhite else SlateText, fontSize = 12.sp, fontWeight = FontWeight.Medium)
                    }
                }
            }
        }

        Spacer(Modifier.height(10.dp))

        // Interactive Star-Grid Canvas or Note Editor
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .padding(horizontal = 20.dp),
            shape = RoundedCornerShape(24.dp),
            color = SpaceCanvasBg,
            border = BorderStroke(1.dp, SpaceHairline)
        ) {
            Box(modifier = Modifier.fillMaxSize()) {
                if (uiState.mode == StudioMode.NOTE) {
                    OutlinedTextField(
                        value = uiState.noteText,
                        onValueChange = onNoteTextChanged,
                        placeholder = {
                            Text(
                                "Write a reflection, space observation, or quote…",
                                color = MutedText
                            )
                        },
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = Color.Transparent,
                            unfocusedBorderColor = Color.Transparent,
                            focusedTextColor = StarWhite,
                            unfocusedTextColor = StarWhite
                        ),
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(8.dp)
                    )

                    if (uiState.savedFeedback != null) {
                        Surface(
                            modifier = Modifier
                                .padding(12.dp)
                                .align(Alignment.BottomStart),
                            shape = RoundedCornerShape(12.dp),
                            color = ObsidianBg.copy(alpha = 0.85f),
                            border = BorderStroke(1.dp, NebulaCyan.copy(alpha = 0.5f))
                        ) {
                            Text(
                                text = uiState.savedFeedback,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                                color = NebulaCyan,
                                fontSize = 11.sp
                            )
                        }
                    }
                } else {
                    val activeColor = Color(uiState.selectedColorArgb)
                    Canvas(
                        modifier = Modifier
                            .fillMaxSize()
                            .pointerInput(uiState.mode, uiState.selectedColorArgb) {
                                if (uiState.mode == StudioMode.CONNECT_DOTS) {
                                    detectTapGestures { offset ->
                                        onDotAdded(CanvasPoint(offset.x, offset.y))
                                    }
                                } else {
                                    detectDragGestures(
                                        onDragStart = { start ->
                                            activeStrokePoints.clear()
                                            activeStrokePoints.add(CanvasPoint(start.x, start.y))
                                        },
                                        onDrag = { change, _ ->
                                            change.consume()
                                            activeStrokePoints.add(
                                                CanvasPoint(change.position.x, change.position.y)
                                            )
                                        },
                                        onDragEnd = {
                                            onStrokeCompleted(activeStrokePoints.toList())
                                            activeStrokePoints.clear()
                                        },
                                        onDragCancel = {
                                            activeStrokePoints.clear()
                                        }
                                    )
                                }
                            }
                    ) {
                        // Dot grid background
                        val step = 52f
                        var x = step
                        while (x < size.width) {
                            var y = step
                            while (y < size.height) {
                                drawCircle(
                                    color = Color(0xFF334155).copy(alpha = 0.4f),
                                    radius = 2f,
                                    center = Offset(x, y)
                                )
                                y += step
                            }
                            x += step
                        }

                        // Saved constellation dots & connecting lines
                        for (i in 0 until uiState.dots.size - 1) {
                            val a = uiState.dots[i]
                            val b = uiState.dots[i + 1]
                            drawLine(
                                color = CosmicIndigo.copy(alpha = 0.72f),
                                start = Offset(a.x, a.y),
                                end = Offset(b.x, b.y),
                                strokeWidth = 3.5f,
                                cap = StrokeCap.Round
                            )
                        }
                        uiState.dots.forEach { dot ->
                            val pt = Offset(dot.x, dot.y)
                            drawCircle(NebulaCyan.copy(alpha = 0.28f), radius = 16f, center = pt)
                            drawCircle(NebulaCyan, radius = 6f, center = pt)
                        }

                        // Saved freehand strokes
                        uiState.strokes.forEach { stroke ->
                            if (stroke.points.size >= 2) {
                                val path = Path().apply {
                                    moveTo(stroke.points.first().x, stroke.points.first().y)
                                    stroke.points.drop(1).forEach { p -> lineTo(p.x, p.y) }
                                }
                                drawPath(
                                    path = path,
                                    color = Color(stroke.colorArgb),
                                    style = Stroke(
                                        width = stroke.strokeWidth,
                                        cap = StrokeCap.Round,
                                        join = StrokeJoin.Round
                                    )
                                )
                            }
                        }

                        // Active in-progress stroke
                        if (activeStrokePoints.size >= 2) {
                            val path = Path().apply {
                                moveTo(activeStrokePoints.first().x, activeStrokePoints.first().y)
                                activeStrokePoints.drop(1).forEach { p -> lineTo(p.x, p.y) }
                            }
                            drawPath(
                                path = path,
                                color = activeColor,
                                style = Stroke(width = 6f, cap = StrokeCap.Round, join = StrokeJoin.Round)
                            )
                        }
                    }

                    // Helper badge
                    val badgeText = when {
                        uiState.savedFeedback != null -> uiState.savedFeedback
                        uiState.hasUnsavedChanges -> "Unsaved • Back prompts to save draft"
                        uiState.mode == StudioMode.CONNECT_DOTS -> "Tap anywhere to place & link stars"
                        else -> "Drag to sketch on the star grid"
                    }
                    val badgeColor = when {
                        uiState.savedFeedback != null -> NebulaCyan
                        uiState.hasUnsavedChanges -> StarAmber
                        else -> SlateText
                    }
                    Surface(
                        modifier = Modifier
                            .padding(12.dp)
                            .align(Alignment.TopStart),
                        shape = RoundedCornerShape(12.dp),
                        color = ObsidianBg.copy(alpha = 0.78f),
                        border = BorderStroke(1.dp, SpaceHairline)
                    ) {
                        Text(
                            text = badgeText,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                            color = badgeColor,
                            fontSize = 11.sp
                        )
                    }
                }
            }
        }

        // Saved drafts quick strip
        if (uiState.savedNotes.isNotEmpty()) {
            Spacer(Modifier.height(8.dp))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                uiState.savedNotes.take(6).forEach { note ->
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = SpaceSurface,
                        border = BorderStroke(1.dp, if (note.id == uiState.editingId) StarAmber else SpaceHairline),
                        modifier = Modifier
                            .clip(RoundedCornerShape(12.dp))
                            .clickable { onLoadNote(note) }
                    ) {
                        Text(
                            text = note.title,
                            color = StarWhite,
                            fontSize = 11.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                        )
                    }
                }
            }
        }

        Spacer(Modifier.height(8.dp))

        // Floating Color & Undo/Redo/Clear toolbar
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp),
            shape = RoundedCornerShape(20.dp),
            color = SpaceSurface,
            border = BorderStroke(1.dp, SpaceHairline)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    StudioPalette.forEach { argb ->
                        val selected = argb == uiState.selectedColorArgb
                        Box(
                            modifier = Modifier
                                .size(if (selected) 26.dp else 22.dp)
                                .clip(CircleShape)
                                .background(Color(argb))
                                .then(
                                    if (selected) Modifier.border(2.dp, StarWhite, CircleShape)
                                    else Modifier
                                )
                                .clickable { onColorSelected(argb) }
                        )
                    }
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = onUndo, enabled = uiState.canUndo, modifier = Modifier.size(36.dp)) {
                        Icon(
                            Icons.AutoMirrored.Filled.Undo,
                            contentDescription = "Undo",
                            tint = if (uiState.canUndo) StarWhite else MutedText,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    IconButton(onClick = onRedo, enabled = uiState.canRedo, modifier = Modifier.size(36.dp)) {
                        Icon(
                            Icons.AutoMirrored.Filled.Redo,
                            contentDescription = "Redo",
                            tint = if (uiState.canRedo) StarWhite else MutedText,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    IconButton(onClick = onClear, modifier = Modifier.size(36.dp)) {
                        Icon(
                            Icons.Outlined.DeleteOutline,
                            contentDescription = "Clear canvas",
                            tint = SupernovaRose,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }
        }

        // Leave space for floating bottom nav pill
        Spacer(Modifier.height(92.dp))
    }
}

@Composable
fun UnsavedDraftDialog(
    onSaveAndLeave: () -> Unit,
    onDiscardAndLeave: () -> Unit,
    onKeepEditing: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onKeepEditing,
        containerColor = SpaceSurfaceElevated,
        titleContentColor = StarWhite,
        textContentColor = SlateText,
        title = { Text("Save your sketch?", fontWeight = FontWeight.Bold) },
        text = { Text("You have unsaved changes in Constellation Studio. Save to your Favorites Vault before leaving?") },
        confirmButton = {
            Button(
                onClick = onSaveAndLeave,
                colors = ButtonDefaults.buttonColors(containerColor = NebulaCyan, contentColor = ObsidianBg)
            ) {
                Text("Save Draft", fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            Row {
                TextButton(onClick = onDiscardAndLeave) {
                    Text("Discard", color = SupernovaRose)
                }
                TextButton(onClick = onKeepEditing) {
                    Text("Keep Editing", color = SlateText)
                }
            }
        }
    )
}
