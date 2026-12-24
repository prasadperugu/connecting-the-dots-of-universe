package dev.prasad.ctdou.data.local.room

import androidx.room.TypeConverter
import dev.prasad.ctdou.model.InteractionStatus
import dev.prasad.ctdou.model.InteractionType

class Converters {
    @TypeConverter
    fun fromInteractionType(value: InteractionType): String = value.name

    @TypeConverter
    fun toInteractionType(value: String): InteractionType = InteractionType.valueOf(value)

    @TypeConverter
    fun fromInteractionStatus(value: InteractionStatus): String = value.name

    @TypeConverter
    fun toInteractionStatus(value: String): InteractionStatus = InteractionStatus.valueOf(value)
}
