package dev.prasad.ctdou.data.local.room

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "canvas_notes")
data class CanvasNoteEntity(
    @PrimaryKey
    val id: String,
    val title: String,
    val mode: String = "FREEHAND",
    @ColumnInfo(name = "drawing_json") val drawingJson: String = "{}",
    @ColumnInfo(name = "note_text") val noteText: String = "",
    @ColumnInfo(name = "is_bookmarked") val isBookmarked: Boolean = true,
    @ColumnInfo(name = "updated_at") val updatedAt: Long = System.currentTimeMillis()
)
