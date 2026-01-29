package com.example.locknote.data

import java.util.UUID

sealed class NoteContentBlock {
    abstract val id: String

    data class Text(
        override val id: String = UUID.randomUUID().toString(),
        val text: String
    ) : NoteContentBlock()

    data class Image(
        override val id: String = UUID.randomUUID().toString(),
        val uri: String
    ) : NoteContentBlock()

    data class Audio(
        override val id: String = UUID.randomUUID().toString(),
        val path: String
    ) : NoteContentBlock()
}
