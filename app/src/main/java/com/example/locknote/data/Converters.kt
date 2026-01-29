package com.example.locknote.data

import androidx.room.TypeConverter
import com.google.gson.Gson
import com.google.gson.reflect.TypeToken
import java.util.Date

class Converters {
    @TypeConverter
    fun fromAttachmentList(attachments: List<NoteAttachment>?): String? {
        if (attachments == null) {
            return null
        }
        val gson = Gson()
        val type = object : TypeToken<List<NoteAttachment>>() {}.type
        return gson.toJson(attachments, type)
    }

    @TypeConverter
    fun toAttachmentList(attachmentsString: String?): List<NoteAttachment>? {
        if (attachmentsString == null) {
            return null
        }
        val gson = Gson()
        val type = object : TypeToken<List<NoteAttachment>>() {}.type
        return gson.fromJson(attachmentsString, type)
    }

    @TypeConverter
    fun fromTimestamp(value: Long?): Date? {
        return value?.let { Date(it) }
    }

    @TypeConverter
    fun dateToTimestamp(date: Date?): Long? {
        return date?.time
    }
}
