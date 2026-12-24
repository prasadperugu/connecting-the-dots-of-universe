package dev.prasad.ctdou.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import dev.prasad.ctdou.data.local.room.CanvasNoteEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface CanvasNotesDao {
    @Query("SELECT * FROM canvas_notes ORDER BY updated_at DESC")
    fun observeAll(): Flow<List<CanvasNoteEntity>>

    @Query("SELECT * FROM canvas_notes WHERE is_bookmarked = 1 ORDER BY updated_at DESC")
    fun observeBookmarked(): Flow<List<CanvasNoteEntity>>

    @Query("SELECT * FROM canvas_notes WHERE id = :id LIMIT 1")
    suspend fun getById(id: String): CanvasNoteEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(note: CanvasNoteEntity)

    @Query("UPDATE canvas_notes SET is_bookmarked = :bookmarked WHERE id = :id")
    suspend fun setBookmarked(id: String, bookmarked: Boolean)

    @Query("DELETE FROM canvas_notes WHERE id = :id")
    suspend fun deleteById(id: String)
}
