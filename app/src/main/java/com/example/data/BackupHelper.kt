package com.example.data

import org.json.JSONArray
import org.json.JSONObject

data class BackupSetlist(
    val name: String,
    val songTitles: List<String>,
)

data class BackupPayload(
    val songs: List<Song>,
    val setlists: List<BackupSetlist> = emptyList(),
    val customPhoneticWords: Map<String, String> = emptyMap(),
)

/**
 * Offline JSON serialization and validation for Selah local backups.
 * Exports songs, worship setlists, and learned phonetic words while remaining
 * 100% compatible with legacy v1 song-only backups.
 */
object BackupHelper {
    private const val BACKUP_VERSION = 2
    private const val MAX_SONGS_IMPORT = 5_000
    private const val MAX_SETLISTS_IMPORT = 500
    private const val MAX_WORDS_IMPORT = 300
    const val MAX_BACKUP_BYTES = 5 * 1024 * 1024 // 5 MB safety limit
    private const val MAX_TITLE_LENGTH = 200
    private const val MAX_LYRICS_LENGTH = 100_000
    private const val MAX_SETLIST_NAME_LENGTH = 100

    fun exportToJson(
        songs: List<Song>,
        setlists: List<SetlistWithSongs> = emptyList(),
        customPhoneticWords: Map<String, String> = emptyMap(),
    ): String {
        val root = JSONObject()
        root.put("app", "Selah")
        root.put("version", BACKUP_VERSION)
        root.put("exportedAt", System.currentTimeMillis())

        val array = JSONArray()
        for (song in songs) {
            val obj = JSONObject()
            obj.put("title", song.title)
            obj.put("lyrics", song.lyrics)
            obj.put("phoneticLyrics", song.phoneticLyrics)
            obj.put("isPinned", song.isPinned)
            obj.put("updatedAt", song.updatedAt)
            array.put(obj)
        }
        root.put("songs", array)

        if (setlists.isNotEmpty()) {
            val setlistsArr = JSONArray()
            for (item in setlists) {
                val slObj = JSONObject()
                slObj.put("name", item.setlist.name)
                val titlesArr = JSONArray()
                for (song in item.songs) {
                    titlesArr.put(song.title)
                }
                slObj.put("songTitles", titlesArr)
                setlistsArr.put(slObj)
            }
            root.put("setlists", setlistsArr)
        }

        if (customPhoneticWords.isNotEmpty()) {
            val wordsObj = JSONObject()
            for ((k, v) in customPhoneticWords) {
                if (k.isNotBlank() && v.isNotBlank()) {
                    wordsObj.put(k, v)
                }
            }
            root.put("customPhoneticWords", wordsObj)
        }

        return root.toString(2)
    }

    fun parseSongsFromJson(rawJson: String): Result<List<Song>> {
        return parseBackupFromJson(rawJson).map { it.songs }
    }

    fun parseBackupFromJson(rawJson: String): Result<BackupPayload> {
        if (rawJson.length > MAX_BACKUP_BYTES) {
            return Result.failure(IllegalArgumentException("Backup file is too large"))
        }
        return runCatching {
            val root = JSONObject(rawJson)
            val array = root.getJSONArray("songs")
            val count = array.length().coerceAtMost(MAX_SONGS_IMPORT)
            val parsedSongs = ArrayList<Song>(count)

            for (i in 0 until count) {
                val obj = array.optJSONObject(i) ?: continue
                val title = obj.optString("title", "").trim().take(MAX_TITLE_LENGTH)
                val lyrics = obj.optString("lyrics", "").trimEnd().take(MAX_LYRICS_LENGTH)
                val phoneticLyrics = obj.optString("phoneticLyrics", "").trimEnd().take(MAX_LYRICS_LENGTH)
                if (title.isEmpty() || lyrics.isBlank()) continue

                val isPinned = obj.optBoolean("isPinned", false)
                val updatedAt = obj.optLong("updatedAt", System.currentTimeMillis())
                    .takeIf { it > 0L } ?: System.currentTimeMillis()

                parsedSongs.add(
                    Song(
                        id = 0L,
                        title = title,
                        lyrics = lyrics,
                        isPinned = isPinned,
                        updatedAt = updatedAt,
                        phoneticLyrics = phoneticLyrics,
                    )
                )
            }

            val parsedSetlists = ArrayList<BackupSetlist>()
            val setlistsArr = root.optJSONArray("setlists")
            if (setlistsArr != null) {
                val slCount = setlistsArr.length().coerceAtMost(MAX_SETLISTS_IMPORT)
                for (i in 0 until slCount) {
                    val obj = setlistsArr.optJSONObject(i) ?: continue
                    val name = obj.optString("name", "").trim().take(MAX_SETLIST_NAME_LENGTH)
                    if (name.isEmpty()) continue
                    val titlesArr = obj.optJSONArray("songTitles") ?: JSONArray()
                    val titles = ArrayList<String>(titlesArr.length())
                    for (j in 0 until titlesArr.length().coerceAtMost(MAX_SONGS_IMPORT)) {
                        val t = titlesArr.optString(j, "").trim().take(MAX_TITLE_LENGTH)
                        if (t.isNotEmpty()) titles.add(t)
                    }
                    parsedSetlists.add(BackupSetlist(name = name, songTitles = titles))
                }
            }

            val parsedWords = LinkedHashMap<String, String>()
            val wordsObj = root.optJSONObject("customPhoneticWords")
            if (wordsObj != null) {
                val keys = wordsObj.keys()
                while (keys.hasNext() && parsedWords.size < MAX_WORDS_IMPORT) {
                    val k = keys.next().trim()
                    val v = wordsObj.optString(k, "").trim().lowercase()
                    if (k.isNotEmpty() && v.isNotEmpty()) {
                        parsedWords[k] = v
                    }
                }
            }

            BackupPayload(
                songs = parsedSongs,
                setlists = parsedSetlists,
                customPhoneticWords = parsedWords,
            )
        }
    }
}
