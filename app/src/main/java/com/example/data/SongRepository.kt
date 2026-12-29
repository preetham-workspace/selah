package com.example.data

import android.content.Context
import com.example.widget.WidgetUpdater
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map

class SongRepository(
    private val songDao: SongDao,
    private val appContext: Context,
) {
    fun observeSongs(
        query: String,
        sortOrder: SortOrder = SortOrder.RECENT,
    ): Flow<List<Song>> {
        val trimmed = query.trim()
        return songDao.observeAllSongs()
            .map { songs ->
                if (trimmed.isEmpty()) {
                    SongSearchMatcher.sortSongs(songs, sortOrder)
                } else {
                    SongSearchMatcher.filterAndRank(songs, trimmed, sortOrder)
                }
            }
            .flowOn(Dispatchers.Default)
    }

    fun observeSong(id: Long): Flow<Song?> = songDao.observeSongById(id)

    suspend fun getSong(id: Long): Song? = songDao.getSongById(id)

    suspend fun getAllSongsOnce(): List<Song> = songDao.observeAllSongs().first()

    suspend fun addSong(title: String, lyrics: String): Long {
        val now = System.currentTimeMillis()
        val id = songDao.insert(
            Song(
                title = title.trim(),
                lyrics = lyrics.trimEnd(),
                isPinned = false,
                updatedAt = now,
            )
        )
        WidgetUpdater.refreshPinnedWidgets(appContext)
        return id
    }

    suspend fun restoreSong(song: Song): Long {
        val id = songDao.insert(song)
        WidgetUpdater.refreshPinnedWidgets(appContext)
        return id
    }

    suspend fun renameSong(songId: Long, newTitle: String) {
        val existing = songDao.getSongById(songId) ?: return
        val cleaned = newTitle.trim()
        if (cleaned.isEmpty()) return
        songDao.update(
            existing.copy(
                title = cleaned,
                updatedAt = System.currentTimeMillis(),
            )
        )
        WidgetUpdater.refreshPinnedWidgets(appContext)
    }

    suspend fun updateSong(song: Song, newTitle: String, newLyrics: String) {
        songDao.update(
            song.copy(
                title = newTitle.trim(),
                lyrics = newLyrics.trimEnd(),
                updatedAt = System.currentTimeMillis(),
            )
        )
        WidgetUpdater.refreshPinnedWidgets(appContext)
    }

    suspend fun updatePhoneticLyrics(songId: Long, phoneticLyrics: String) {
        songDao.updatePhoneticLyrics(
            id = songId,
            phoneticLyrics = phoneticLyrics.trimEnd(),
            updatedAt = System.currentTimeMillis(),
        )
    }

    suspend fun togglePin(id: Long, currentPinned: Boolean) {
        songDao.setPinned(id, !currentPinned)
        WidgetUpdater.refreshPinnedWidgets(appContext)
    }

    suspend fun setPinnedForSongs(ids: List<Long>, pinned: Boolean) {
        if (ids.isEmpty()) return
        songDao.setPinnedForIds(ids, pinned)
        WidgetUpdater.refreshPinnedWidgets(appContext)
    }

    suspend fun deleteSong(song: Song) {
        songDao.delete(song)
        WidgetUpdater.refreshPinnedWidgets(appContext)
    }

    suspend fun deleteSongs(songs: List<Song>) {
        if (songs.isEmpty()) return
        songDao.deleteByIds(songs.map { it.id })
        WidgetUpdater.refreshPinnedWidgets(appContext)
    }

    suspend fun restoreSongs(songs: List<Song>) {
        if (songs.isEmpty()) return
        for (song in songs) {
            songDao.insert(song)
        }
        WidgetUpdater.refreshPinnedWidgets(appContext)
    }

    /**
     * Imports songs from a local backup JSON, skipping exact normalized duplicates
     * (matching both title and lyrics) so repeated imports stay clean.
     */
    suspend fun importSongs(incoming: List<Song>): Int {
        if (incoming.isEmpty()) return 0
        val existingKeys = songDao.observeAllSongs().first()
            .map { "${SongSearchMatcher.normalizeText(it.title)}||${SongSearchMatcher.normalizeText(it.lyrics)}" }
            .toMutableSet()

        var addedCount = 0
        for (song in incoming) {
            val key = "${SongSearchMatcher.normalizeText(song.title)}||${SongSearchMatcher.normalizeText(song.lyrics)}"
            if (existingKeys.add(key)) {
                songDao.insert(song.copy(id = 0L))
                addedCount++
            }
        }
        if (addedCount > 0) {
            WidgetUpdater.refreshPinnedWidgets(appContext)
        }
        return addedCount
    }
}
