package com.example.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.data.BackupHelper
import com.example.data.DuplicateDetector
import com.example.data.DuplicateGroup
import com.example.data.LibraryLayout
import com.example.data.LyricsAlignment
import com.example.data.ReaderScriptMode
import com.example.data.Setlist
import com.example.data.SetlistRepository
import com.example.data.SetlistWithSongs
import com.example.data.Song
import com.example.data.SongRepository
import com.example.data.SortOrder
import com.example.data.TeluguTransliterator
import com.example.data.ThemeMode
import com.example.data.UserPreferencesRepository
import com.example.data.UserPrefs
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class BackupImportSummary(
    val songsAdded: Int,
    val setlistsAdded: Int,
    val wordsAdded: Int,
)

sealed interface LibraryUiState {
    data object Loading : LibraryUiState
    data class Content(
        val songs: List<Song>,
        val totalSongCount: Int,
        val searchQuery: String,
        val appliedSortOrder: SortOrder = SortOrder.RECENT,
    ) : LibraryUiState
}

sealed interface DeepLinkRequest {
    data object FocusSearch : DeepLinkRequest
    data object OpenAddSong : DeepLinkRequest
    data class OpenSong(val songId: Long) : DeepLinkRequest
}

@OptIn(ExperimentalCoroutinesApi::class)
class LyricsViewModel(
    private val songRepository: SongRepository,
    private val setlistRepository: SetlistRepository,
    private val prefsRepository: UserPreferencesRepository,
) : ViewModel() {

    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

    private val _focusSearchTrigger = MutableStateFlow(0)
    val focusSearchTrigger: StateFlow<Int> = _focusSearchTrigger.asStateFlow()

    private val _deepLinkRequest = MutableStateFlow<DeepLinkRequest?>(null)
    val deepLinkRequest: StateFlow<DeepLinkRequest?> = _deepLinkRequest.asStateFlow()

    private val _lastDeletedSongs = MutableStateFlow<List<Song>>(emptyList())
    private val _lastDeletedSetlist = MutableStateFlow<SetlistWithSongs?>(null)

    val userPrefs: StateFlow<UserPrefs> = prefsRepository.userPrefs
        .onEach { TeluguTransliterator.setCustomWordOverrides(it.customPhoneticWords) }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = UserPrefs(),
        )

    private val allSongsFlow = songRepository.observeSongs("")
    val allSongs: StateFlow<List<Song>> = allSongsFlow.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = emptyList(),
    )
    private val filteredSongsFlow = combine(_searchQuery, userPrefs) { query, prefs ->
        query to prefs.sortOrder
    }.flatMapLatest { (query, sortOrder) ->
        songRepository.observeSongs(query, sortOrder).map { songs -> sortOrder to songs }
    }

    val setlists: StateFlow<List<SetlistWithSongs>> = setlistRepository
        .observeSetlistsWithSongs()
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = emptyList(),
        )

    val duplicateGroups: StateFlow<List<DuplicateGroup>> = combine(
        allSongsFlow,
        userPrefs.map { it.ignoredDuplicatePairs }.distinctUntilChanged(),
    ) { songs, ignoredPairs ->
        DuplicateDetector.findDuplicateGroups(songs, ignoredPairs)
    }
        .flowOn(Dispatchers.Default)
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = emptyList(),
        )

    val libraryState: StateFlow<LibraryUiState> = combine(
        filteredSongsFlow,
        allSongsFlow,
        _searchQuery,
    ) { (appliedSort, filtered), all, query ->
        LibraryUiState.Content(
            songs = filtered,
            totalSongCount = all.size,
            searchQuery = query,
            appliedSortOrder = appliedSort,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = LibraryUiState.Loading,
    )

    fun observeSong(songId: Long): StateFlow<Song?> = songRepository.observeSong(songId).stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = null,
    )

    fun onSearchQueryChange(newQuery: String) {
        _searchQuery.value = newQuery
    }

    fun clearSearch() {
        _searchQuery.value = ""
    }

    fun requestSearchFocus() {
        _focusSearchTrigger.value += 1
    }

    fun submitDeepLink(request: DeepLinkRequest) {
        _deepLinkRequest.value = request
    }

    fun consumeDeepLink() {
        _deepLinkRequest.value = null
    }

    fun setThemeMode(mode: ThemeMode) {
        viewModelScope.launch { prefsRepository.setThemeMode(mode) }
    }

    fun setAmoledDark(enabled: Boolean) {
        viewModelScope.launch { prefsRepository.setAmoledDark(enabled) }
    }

    fun toggleLibraryLayout() {
        val next = if (userPrefs.value.libraryLayout == LibraryLayout.LIST) {
            LibraryLayout.GRID
        } else {
            LibraryLayout.LIST
        }
        viewModelScope.launch { prefsRepository.setLibraryLayout(next) }
    }

    fun setSortOrder(order: SortOrder) {
        viewModelScope.launch { prefsRepository.setSortOrder(order) }
    }

    fun setReaderFontSizeSp(sizeSp: Float) {
        viewModelScope.launch { prefsRepository.setReaderFontSizeSp(sizeSp) }
    }

    fun setLineSpacingMultiplier(multiplier: Float) {
        viewModelScope.launch { prefsRepository.setLineSpacingMultiplier(multiplier) }
    }

    fun setLyricsAlignment(alignment: LyricsAlignment) {
        viewModelScope.launch { prefsRepository.setLyricsAlignment(alignment) }
    }

    fun setAutoScrollSpeed(speed: Float) {
        viewModelScope.launch { prefsRepository.setAutoScrollSpeed(speed) }
    }

    fun setReaderScriptMode(mode: ReaderScriptMode) {
        viewModelScope.launch { prefsRepository.setReaderScriptMode(mode) }
    }

    fun setKeepScreenAwake(enabled: Boolean) {
        viewModelScope.launch { prefsRepository.setKeepScreenAwake(enabled) }
    }

    fun toggleVoiceSearchTelugu() {
        val next = !userPrefs.value.voiceSearchTelugu
        viewModelScope.launch { prefsRepository.setVoiceSearchTelugu(next) }
    }

    fun ignoreDuplicateGroup(group: DuplicateGroup) {
        val keys = DuplicateDetector.groupPairKeys(group)
        viewModelScope.launch {
            keys.forEach { prefsRepository.ignoreDuplicatePair(it) }
        }
    }

    fun resetIgnoredDuplicates() {
        viewModelScope.launch { prefsRepository.clearIgnoredDuplicatePairs() }
    }

    fun upsertCustomPhoneticWord(teluguWord: String, phoneticWord: String) {
        viewModelScope.launch {
            prefsRepository.upsertCustomPhoneticWord(teluguWord, phoneticWord)
        }
    }

    fun removeCustomPhoneticWord(teluguWord: String) {
        viewModelScope.launch {
            prefsRepository.removeCustomPhoneticWord(teluguWord)
        }
    }

    fun clearCustomPhoneticWords() {
        viewModelScope.launch {
            prefsRepository.clearCustomPhoneticWords()
        }
    }

    fun addSong(title: String, lyrics: String, onSaved: (Long) -> Unit) {
        viewModelScope.launch {
            val id = songRepository.addSong(title, lyrics)
            onSaved(id)
        }
    }

    fun renameSong(songId: Long, newTitle: String, onRenamed: () -> Unit = {}) {
        viewModelScope.launch {
            songRepository.renameSong(songId, newTitle)
            onRenamed()
        }
    }

    fun updateSong(song: Song, title: String, lyrics: String, onSaved: () -> Unit) {
        viewModelScope.launch {
            songRepository.updateSong(song, title, lyrics)
            onSaved()
        }
    }

    fun updatePhoneticLyrics(
        songId: Long,
        originalLyrics: String,
        phoneticLyrics: String,
        onSaved: (learnedCount: Int) -> Unit = {},
    ) {
        viewModelScope.launch {
            songRepository.updatePhoneticLyrics(songId, phoneticLyrics)
            val learned = if (phoneticLyrics.isNotBlank() && TeluguTransliterator.containsTelugu(originalLyrics)) {
                TeluguTransliterator.learnWordCorrections(originalLyrics, phoneticLyrics)
            } else {
                emptyMap()
            }
            if (learned.isNotEmpty()) {
                prefsRepository.mergeCustomPhoneticWords(learned)
                val merged = userPrefs.value.customPhoneticWords + learned
                TeluguTransliterator.setCustomWordOverrides(merged)
            }
            onSaved(learned.size)
        }
    }

    fun createSetlist(name: String, initialSongIds: List<Long> = emptyList(), onCreated: (Long) -> Unit = {}) {
        viewModelScope.launch {
            val id = setlistRepository.createSetlist(name)
            if (id > 0L && initialSongIds.isNotEmpty()) {
                setlistRepository.addSongsToSetlist(id, initialSongIds)
            }
            onCreated(id)
        }
    }

    fun renameSetlist(setlist: Setlist, newName: String) {
        viewModelScope.launch { setlistRepository.renameSetlist(setlist, newName) }
    }

    fun deleteSetlist(item: SetlistWithSongs, onDeleted: () -> Unit = {}) {
        _lastDeletedSetlist.value = item
        viewModelScope.launch {
            setlistRepository.deleteSetlist(item.setlist.id)
            onDeleted()
        }
    }

    fun undoLastSetlistDelete() {
        val item = _lastDeletedSetlist.value ?: return
        _lastDeletedSetlist.value = null
        viewModelScope.launch {
            setlistRepository.restoreSetlist(item.setlist, item.songs.map { it.id })
        }
    }

    fun addSongsToSetlist(setlistId: Long, songIds: List<Long>, onDone: () -> Unit = {}) {
        viewModelScope.launch {
            setlistRepository.addSongsToSetlist(setlistId, songIds)
            onDone()
        }
    }

    fun removeSongFromSetlist(setlistId: Long, songId: Long) {
        viewModelScope.launch { setlistRepository.removeSongFromSetlist(setlistId, songId) }
    }

    fun moveSongInSetlist(setlistId: Long, fromIndex: Int, toIndex: Int) {
        viewModelScope.launch { setlistRepository.moveSong(setlistId, fromIndex, toIndex) }
    }

    fun togglePin(song: Song, onComplete: (Boolean) -> Unit = {}) {
        val nextPinned = !song.isPinned
        viewModelScope.launch {
            songRepository.togglePin(song.id, song.isPinned)
            onComplete(nextPinned)
        }
    }

    fun setPinnedForSongs(songs: List<Song>, pinned: Boolean, onComplete: (Int, Boolean) -> Unit = { _, _ -> }) {
        if (songs.isEmpty()) return
        viewModelScope.launch {
            songRepository.setPinnedForSongs(songs.map { it.id }, pinned)
            onComplete(songs.size, pinned)
        }
    }

    fun deleteSong(song: Song, onDeleted: () -> Unit = {}) {
        _lastDeletedSongs.value = listOf(song)
        viewModelScope.launch {
            songRepository.deleteSong(song)
            onDeleted()
        }
    }

    fun deleteSongs(songs: List<Song>, onDeleted: (Int) -> Unit = {}) {
        if (songs.isEmpty()) return
        _lastDeletedSongs.value = songs
        viewModelScope.launch {
            songRepository.deleteSongs(songs)
            onDeleted(songs.size)
        }
    }

    fun deleteSongById(songId: Long, onDeleted: () -> Unit = {}) {
        viewModelScope.launch {
            val song = songRepository.getSong(songId) ?: return@launch
            songRepository.deleteSong(song)
            onDeleted()
        }
    }

    fun undoLastDelete() {
        val songs = _lastDeletedSongs.value
        if (songs.isEmpty()) return
        _lastDeletedSongs.value = emptyList()
        viewModelScope.launch {
            songRepository.restoreSongs(songs)
        }
    }

    suspend fun exportBackupJson(selectedSongs: List<Song>? = null): Pair<Int, String> {
        val isFullBackup = selectedSongs == null
        val songs = selectedSongs ?: songRepository.getAllSongsOnce()
        val allSetlists = if (isFullBackup) setlistRepository.getAllSetlistsWithSongsOnce() else emptyList()
        val customWords = if (isFullBackup) userPrefs.value.customPhoneticWords else emptyMap()
        return songs.size to BackupHelper.exportToJson(
            songs = songs,
            setlists = allSetlists,
            customPhoneticWords = customWords,
        )
    }

    suspend fun importBackupJson(rawJson: String): Result<BackupImportSummary> {
        val parsed = BackupHelper.parseBackupFromJson(rawJson)
        return parsed.map { payload ->
            val songsAdded = songRepository.importSongs(payload.songs)
            val allSongs = songRepository.getAllSongsOnce()
            val setlistsAdded = setlistRepository.importSetlists(payload.setlists, allSongs)
            val existingWords = userPrefs.value.customPhoneticWords
            val newWords = payload.customPhoneticWords.filterKeys { it !in existingWords }
            if (payload.customPhoneticWords.isNotEmpty()) {
                prefsRepository.mergeCustomPhoneticWords(payload.customPhoneticWords)
            }
            BackupImportSummary(
                songsAdded = songsAdded,
                setlistsAdded = setlistsAdded,
                wordsAdded = newWords.size,
            )
        }
    }

    suspend fun getSongOnce(songId: Long): Song? = songRepository.getSong(songId)

    class Factory(
        private val songRepository: SongRepository,
        private val setlistRepository: SetlistRepository,
        private val prefsRepository: UserPreferencesRepository,
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return LyricsViewModel(songRepository, setlistRepository, prefsRepository) as T
        }
    }
}
