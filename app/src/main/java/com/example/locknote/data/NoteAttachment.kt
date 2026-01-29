package com.example.locknote.data

import android.os.Parcelable
import kotlinx.parcelize.Parcelize

@Parcelize
data class NoteAttachment(
    val path: String,
    val type: NoteType
) : Parcelable
