package com.example.data

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOn

class SetlistRepository(
    private val setlistDao: SetlistDao,
    private val songDao: SongDao,
) {
    fun observeSetlistsWithSongs(): Flow<List<SetlistWithSongs>> {
        return combine(
            setlistDao.observeAllSetlists(),
            setlistDao.observeAllCrossRefs(),
            songDao.observeAllSongs(),
        ) { setlists, crossRefs, songs ->
            val songsById = songs.associateBy { it.id }
            val refsBySetlist = crossRefs.groupBy { it.setlistId }
            setlists.map { setlist ->
                val ordered = refsBySetlist[setlist.id]
                    .orEmpty()
                    .sortedBy { it.position }
                    .mapNotNull { songsById[it.songId] }
                SetlistWithSongs(setlist = setlist, songs = ordered)
            }
        }.flowOn(Dispatchers.Default)
    }

    suspend fun getAllSetlistsWithSongsOnce(): List<SetlistWithSongs> {
        return observeSetlistsWithSongs().first()
    }

    suspend fun createSetlist(name: String): Long {
        val cleaned = name.trim()
        if (cleaned.isEmpty()) return -1L
        val now = System.currentTimeMillis()
        return setlistDao.insertSetlist(
            Setlist(name = cleaned, createdAt = now, updatedAt = now)
        )
    }

    suspend fun renameSetlist(setlist: Setlist, newName: String) {
        val cleaned = newName.trim()
        if (cleaned.isEmpty()) return
        setlistDao.updateSetlist(
            setlist.copy(name = cleaned, updatedAt = System.currentTimeMillis())
        )
    }

    suspend fun deleteSetlist(setlistId: Long) {
        setlistDao.deleteSetlist(setlistId)
    }

    suspend fun restoreSetlist(setlist: Setlist, songIds: List<Long>) {
        val restoredId = setlistDao.insertSetlist(setlist.copy(id = 0L))
        if (restoredId > 0L && songIds.isNotEmpty()) {
            addSongsToSetlist(restoredId, songIds)
        }
    }

    suspend fun addSongsToSetlist(setlistId: Long, songIds: List<Long>) {
        if (songIds.isEmpty()) return
        val existing = setlistDao.getOrderedSongIds(setlistId).toSet()
        var nextPos = (setlistDao.getMaxPosition(setlistId) ?: -1) + 1
        for (songId in songIds) {
            if (songId !in existing) {
                setlistDao.insertCrossRef(
                    SetlistSongCrossRef(setlistId = setlistId, songId = songId, position = nextPos)
                )
                nextPos++
            }
        }
        setlistDao.touchSetlist(setlistId, System.currentTimeMillis())
    }

    suspend fun removeSongFromSetlist(setlistId: Long, songId: Long) {
        setlistDao.removeSongFromSetlist(setlistId, songId)
        val remaining = setlistDao.getOrderedSongIds(setlistId)
        setlistDao.replaceSongOrder(setlistId, remaining, System.currentTimeMillis())
    }

    suspend fun moveSong(setlistId: Long, fromIndex: Int, toIndex: Int) {
        val current = setlistDao.getOrderedSongIds(setlistId).toMutableList()
        if (fromIndex !in current.indices || toIndex !in current.indices || fromIndex == toIndex) return
        val moved = current.removeAt(fromIndex)
        current.add(toIndex, moved)
        setlistDao.replaceSongOrder(setlistId, current, System.currentTimeMillis())
    }

    suspend fun importSetlists(backups: List<BackupSetlist>, allSongs: List<Song>): Int {
        if (backups.isEmpty()) return 0
        val existingSetlists = getAllSetlistsWithSongsOnce()
        val existingByName = existingSetlists.associateBy { it.setlist.name.trim().lowercase() }
        val songsByNormTitle = allSongs.associateBy { it.title.trim().lowercase() }

        var importedCount = 0
        for (backup in backups) {
            val normName = backup.name.trim().lowercase()
            if (normName.isEmpty()) continue
            val matchedSongIds = backup.songTitles
                .mapNotNull { title -> songsByNormTitle[title.trim().lowercase()]?.id }
                .distinct()

            val existing = existingByName[normName]
            if (existing != null) {
                val missing = matchedSongIds.filter { id -> existing.songs.none { it.id == id } }
                if (missing.isNotEmpty()) {
                    addSongsToSetlist(existing.setlist.id, missing)
                }
            } else {
                val newId = createSetlist(backup.name)
                if (newId > 0L) {
                    if (matchedSongIds.isNotEmpty()) {
                        addSongsToSetlist(newId, matchedSongIds)
                    }
                    importedCount++
                }
            }
        }
        return importedCount
    }
}
