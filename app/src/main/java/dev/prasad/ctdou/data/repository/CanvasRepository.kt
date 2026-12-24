package dev.prasad.ctdou.data.repository

import dev.prasad.ctdou.data.local.CanvasNotesDao
import dev.prasad.ctdou.data.local.room.CanvasNoteEntity
import dev.prasad.ctdou.di.ApplicationScope
import dev.prasad.ctdou.di.IoDispatcher
import dev.prasad.ctdou.model.CanvasDrawingData
import dev.prasad.ctdou.model.CanvasNote
import dev.prasad.ctdou.model.StudioMode
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import java.util.UUID
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Room-backed repository for Constellation Studio sketches and notes.
 */
@Singleton
class CanvasRepository @Inject constructor(
    private val dao: CanvasNotesDao,
    private val json: Json,
    @param:IoDispatcher private val ioDispatcher: CoroutineDispatcher,
    @param:ApplicationScope private val scope: CoroutineScope
) {
    fun observeNotes(): Flow<List<CanvasNote>> =
        dao.observeAll().map { list -> list.map { it.toDomain(json) } }

    fun observeBookmarked(): Flow<List<CanvasNote>> =
        dao.observeBookmarked().map { list -> list.map { it.toDomain(json) } }

    suspend fun getNoteById(id: String): CanvasNote? = withContext(ioDispatcher) {
        dao.getById(id)?.toDomain(json)
    }

    suspend fun saveNote(
        id: String? = null,
        title: String,
        mode: StudioMode,
        drawing: CanvasDrawingData,
        noteText: String,
        isBookmarked: Boolean = true
    ): String = withContext(ioDispatcher) {
        val noteId = id ?: "canvas-${UUID.randomUUID()}"
        val cleanTitle = title.trim().ifBlank {
            when (mode) {
                StudioMode.FREEHAND -> "Cosmic Sketch"
                StudioMode.CONNECT_DOTS -> "Constellation Map (${drawing.dots.size} stars)"
                StudioMode.NOTE -> noteText.lineSequence().firstOrNull()?.take(32)?.ifBlank { null } ?: "Space Note"
            }
        }
        dao.upsert(
            CanvasNoteEntity(
                id = noteId,
                title = cleanTitle,
                mode = mode.name,
                drawingJson = json.encodeToString(drawing),
                noteText = noteText,
                isBookmarked = isBookmarked,
                updatedAt = System.currentTimeMillis()
            )
        )
        noteId
    }

    fun toggleBookmark(id: String, currentValue: Boolean) {
        scope.launch {
            dao.setBookmarked(id, !currentValue)
        }
    }

    fun deleteNote(id: String) {
        scope.launch {
            dao.deleteById(id)
        }
    }
}

private fun CanvasNoteEntity.toDomain(json: Json): CanvasNote {
    val parsedDrawing = runCatching {
        json.decodeFromString<CanvasDrawingData>(drawingJson)
    }.getOrDefault(CanvasDrawingData())
    val parsedMode = runCatching {
        StudioMode.valueOf(mode)
    }.getOrDefault(StudioMode.FREEHAND)
    return CanvasNote(
        id = id,
        title = title,
        mode = parsedMode,
        drawing = parsedDrawing,
        noteText = noteText,
        isBookmarked = isBookmarked,
        updatedAt = updatedAt
    )
}
