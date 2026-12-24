package dev.prasad.ctdou.ui.studio

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import dev.prasad.ctdou.data.repository.AuthorRepository
import dev.prasad.ctdou.data.repository.CanvasRepository
import dev.prasad.ctdou.data.repository.SpaceNewsRepository
import dev.prasad.ctdou.model.CanvasDrawingData
import dev.prasad.ctdou.model.CanvasNote
import dev.prasad.ctdou.model.CanvasPoint
import dev.prasad.ctdou.model.CanvasStroke
import dev.prasad.ctdou.model.StudioMode
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

data class CanvasStudioUiState(
    val editingId: String? = null,
    val title: String = "",
    val mode: StudioMode = StudioMode.FREEHAND,
    val selectedColorArgb: Long = 0xFF5EEAD4L,
    val strokes: List<CanvasStroke> = emptyList(),
    val dots: List<CanvasPoint> = emptyList(),
    val noteText: String = "",
    val hasUnsavedChanges: Boolean = false,
    val canUndo: Boolean = false,
    val canRedo: Boolean = false,
    val savedNotes: List<CanvasNote> = emptyList(),
    val totalSavedCount: Int = 0,
    val savedFeedback: String? = null
)

private data class DraftState(
    val editingId: String? = null,
    val title: String = "",
    val mode: StudioMode = StudioMode.FREEHAND,
    val selectedColorArgb: Long = 0xFF5EEAD4L,
    val strokes: List<CanvasStroke> = emptyList(),
    val dots: List<CanvasPoint> = emptyList(),
    val noteText: String = "",
    val hasUnsavedChanges: Boolean = false,
    val savedFeedback: String? = null
)

@HiltViewModel
class CanvasStudioViewModel @Inject constructor(
    private val canvasRepository: CanvasRepository,
    spaceNewsRepository: SpaceNewsRepository,
    authorRepository: AuthorRepository
) : ViewModel() {

    private val draft = MutableStateFlow(DraftState())
    private val undoStack = MutableStateFlow<List<CanvasDrawingData>>(emptyList())
    private val redoStack = MutableStateFlow<List<CanvasDrawingData>>(emptyList())

    private val totalSavedCountFlow = combine(
        spaceNewsRepository.observeFeed(),
        authorRepository.observeBookmarked(),
        canvasRepository.observeBookmarked()
    ) { spacePosts, authorSaved, canvasSaved ->
        spacePosts.count { it.isBookmarked } + authorSaved.size + canvasSaved.size
    }

    val uiState: StateFlow<CanvasStudioUiState> = combine(
        draft,
        undoStack,
        redoStack,
        canvasRepository.observeNotes(),
        totalSavedCountFlow
    ) { d, undo, redo, notes, totalSaved ->
        CanvasStudioUiState(
            editingId = d.editingId,
            title = d.title,
            mode = d.mode,
            selectedColorArgb = d.selectedColorArgb,
            strokes = d.strokes,
            dots = d.dots,
            noteText = d.noteText,
            hasUnsavedChanges = d.hasUnsavedChanges,
            canUndo = undo.isNotEmpty(),
            canRedo = redo.isNotEmpty(),
            savedNotes = notes,
            totalSavedCount = totalSaved,
            savedFeedback = d.savedFeedback
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = CanvasStudioUiState()
    )

    fun setMode(mode: StudioMode) = draft.update { it.copy(mode = mode) }
    fun selectColor(colorArgb: Long) = draft.update { it.copy(selectedColorArgb = colorArgb) }

    fun updateTitle(value: String) =
        draft.update { it.copy(title = value, hasUnsavedChanges = true, savedFeedback = null) }

    fun updateNoteText(value: String) =
        draft.update { it.copy(noteText = value, hasUnsavedChanges = true, savedFeedback = null) }

    fun addStroke(points: List<CanvasPoint>) {
        if (points.size < 2) return
        pushUndoSnapshot()
        draft.update {
            it.copy(
                strokes = it.strokes + CanvasStroke(points = points, colorArgb = it.selectedColorArgb),
                hasUnsavedChanges = true,
                savedFeedback = null
            )
        }
    }

    fun addDot(point: CanvasPoint) {
        pushUndoSnapshot()
        draft.update {
            it.copy(
                dots = it.dots + point,
                hasUnsavedChanges = true,
                savedFeedback = null
            )
        }
    }

    fun undo() {
        val currentUndo = undoStack.value
        if (currentUndo.isEmpty()) return
        val current = draft.value
        redoStack.update { it + CanvasDrawingData(current.strokes, current.dots) }
        val previous = currentUndo.last()
        undoStack.update { it.dropLast(1) }
        draft.update {
            it.copy(
                strokes = previous.strokes,
                dots = previous.dots,
                hasUnsavedChanges = true
            )
        }
    }

    fun redo() {
        val currentRedo = redoStack.value
        if (currentRedo.isEmpty()) return
        val current = draft.value
        undoStack.update { it + CanvasDrawingData(current.strokes, current.dots) }
        val next = currentRedo.last()
        redoStack.update { it.dropLast(1) }
        draft.update {
            it.copy(
                strokes = next.strokes,
                dots = next.dots,
                hasUnsavedChanges = true
            )
        }
    }

    fun clearCanvas() {
        if (draft.value.strokes.isEmpty() && draft.value.dots.isEmpty() && draft.value.noteText.isBlank()) {
            return
        }
        pushUndoSnapshot()
        draft.update {
            it.copy(
                editingId = null,
                title = "",
                strokes = emptyList(),
                dots = emptyList(),
                noteText = "",
                hasUnsavedChanges = false,
                savedFeedback = null
            )
        }
    }

    fun saveCurrent(onSaved: (() -> Unit)? = null) {
        val d = draft.value
        if (d.strokes.isEmpty() && d.dots.isEmpty() && d.noteText.isBlank() && d.title.isBlank()) return
        viewModelScope.launch {
            canvasRepository.saveNote(
                id = d.editingId,
                title = d.title,
                mode = d.mode,
                drawing = CanvasDrawingData(d.strokes, d.dots),
                noteText = d.noteText,
                isBookmarked = true
            )
            // Clear canvas and undo/redo history so user can immediately start a fresh sketch/note
            undoStack.value = emptyList()
            redoStack.value = emptyList()
            draft.value = DraftState(
                mode = d.mode,
                selectedColorArgb = d.selectedColorArgb,
                savedFeedback = "Saved to Favorites Vault • Ready for a new one"
            )
            onSaved?.invoke()
        }
    }

    fun loadNote(note: CanvasNote) {
        undoStack.value = emptyList()
        redoStack.value = emptyList()
        draft.value = DraftState(
            editingId = note.id,
            title = note.title,
            mode = note.mode,
            strokes = note.drawing.strokes,
            dots = note.drawing.dots,
            noteText = note.noteText,
            hasUnsavedChanges = false,
            savedFeedback = null
        )
    }

    fun discardChanges() {
        undoStack.value = emptyList()
        redoStack.value = emptyList()
        draft.value = DraftState()
    }

    fun clearFeedback() = draft.update { it.copy(savedFeedback = null) }

    private fun pushUndoSnapshot() {
        val current = draft.value
        undoStack.update { (it + CanvasDrawingData(current.strokes, current.dots)).takeLast(30) }
        redoStack.value = emptyList()
    }
}
