package com.example.data

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface SongDao {
    @Query("SELECT * FROM songs ORDER BY isPinned DESC, updatedAt DESC, title COLLATE NOCASE ASC")
    fun observeAllSongs(): Flow<List<Song>>

    @Query(
        """
        SELECT * FROM songs
        WHERE LOWER(title) LIKE '%' || LOWER(:query) || '%'
           OR LOWER(lyrics) LIKE '%' || LOWER(:query) || '%'
        ORDER BY isPinned DESC, updatedAt DESC, title COLLATE NOCASE ASC
        """
    )
    fun searchSongs(query: String): Flow<List<Song>>

    @Query("SELECT * FROM songs WHERE id = :id LIMIT 1")
    fun observeSongById(id: Long): Flow<Song?>

    @Query("SELECT * FROM songs WHERE id = :id LIMIT 1")
    suspend fun getSongById(id: Long): Song?

    @Query("SELECT * FROM songs WHERE isPinned = 1 ORDER BY updatedAt DESC, title COLLATE NOCASE ASC")
    fun getPinnedSongsSync(): List<Song>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(song: Song): Long

    @Update
    suspend fun update(song: Song)

    @Delete
    suspend fun delete(song: Song)

    @Query("UPDATE songs SET isPinned = :isPinned WHERE id = :id")
    suspend fun setPinned(id: Long, isPinned: Boolean)

    @Query("UPDATE songs SET isPinned = :isPinned WHERE id IN (:ids)")
    suspend fun setPinnedForIds(ids: List<Long>, isPinned: Boolean)

    @Query("DELETE FROM songs WHERE id IN (:ids)")
    suspend fun deleteByIds(ids: List<Long>)

    @Query("UPDATE songs SET phoneticLyrics = :phoneticLyrics, updatedAt = :updatedAt WHERE id = :id")
    suspend fun updatePhoneticLyrics(id: Long, phoneticLyrics: String, updatedAt: Long)
}
