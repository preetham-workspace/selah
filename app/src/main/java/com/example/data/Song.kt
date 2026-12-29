package com.example.data

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "songs")
data class Song(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val title: String,
    val lyrics: String,
    val isPinned: Boolean = false,
    val updatedAt: Long = System.currentTimeMillis(),
    val phoneticLyrics: String = "",
) {
    /** First non-empty line of lyrics used as a subtle library preview. */
    val previewLine: String
        get() = lyrics
            .lineSequence()
            .map { it.trim() }
            .firstOrNull { it.isNotEmpty() }
            .orEmpty()
}
