package dev.prasad.ctdou.model

import kotlinx.serialization.Serializable

enum class StudioMode(val label: String) {
    FREEHAND("Freehand"),
    CONNECT_DOTS("Connect Dots"),
    NOTE("Note")
}

@Serializable
data class CanvasPoint(
    val x: Float,
    val y: Float
)

@Serializable
data class CanvasStroke(
    val points: List<CanvasPoint>,
    val colorArgb: Long,
    val strokeWidth: Float = 6f
)

@Serializable
data class CanvasDrawingData(
    val strokes: List<CanvasStroke> = emptyList(),
    val dots: List<CanvasPoint> = emptyList()
)

data class CanvasNote(
    val id: String,
    val title: String,
    val mode: StudioMode = StudioMode.FREEHAND,
    val drawing: CanvasDrawingData = CanvasDrawingData(),
    val noteText: String = "",
    val isBookmarked: Boolean = true,
    val updatedAt: Long = System.currentTimeMillis()
)
