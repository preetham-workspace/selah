package com.example.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface SetlistDao {
    @Query("SELECT * FROM setlists ORDER BY updatedAt DESC, name COLLATE NOCASE ASC")
    fun observeAllSetlists(): Flow<List<Setlist>>

    @Query("SELECT * FROM setlist_songs ORDER BY setlistId ASC, position ASC")
    fun observeAllCrossRefs(): Flow<List<SetlistSongCrossRef>>

    @Query("SELECT MAX(position) FROM setlist_songs WHERE setlistId = :setlistId")
    suspend fun getMaxPosition(setlistId: Long): Int?

    @Insert
    suspend fun insertSetlist(setlist: Setlist): Long

    @Update
    suspend fun updateSetlist(setlist: Setlist)

    @Query("DELETE FROM setlists WHERE id = :setlistId")
    suspend fun deleteSetlist(setlistId: Long)

    @Query("UPDATE setlists SET updatedAt = :updatedAt WHERE id = :setlistId")
    suspend fun touchSetlist(setlistId: Long, updatedAt: Long)

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertCrossRef(crossRef: SetlistSongCrossRef)

    @Query("DELETE FROM setlist_songs WHERE setlistId = :setlistId AND songId = :songId")
    suspend fun removeSongFromSetlist(setlistId: Long, songId: Long)

    @Query("DELETE FROM setlist_songs WHERE setlistId = :setlistId")
    suspend fun clearSetlistSongs(setlistId: Long)

    @Query("SELECT songId FROM setlist_songs WHERE setlistId = :setlistId ORDER BY position ASC")
    suspend fun getOrderedSongIds(setlistId: Long): List<Long>

    @Transaction
    suspend fun replaceSongOrder(setlistId: Long, orderedSongIds: List<Long>, updatedAt: Long) {
        clearSetlistSongs(setlistId)
        orderedSongIds.forEachIndexed { index, songId ->
            insertCrossRef(SetlistSongCrossRef(setlistId = setlistId, songId = songId, position = index))
        }
        touchSetlist(setlistId, updatedAt)
    }
}
