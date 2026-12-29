package com.example.data

enum class DuplicateReason {
    EXACT,
    SIMILAR,
}

data class DuplicateGroup(
    val id: String,
    val reason: DuplicateReason,
    val songs: List<Song>,
) {
    /** The song recommended to keep (pinned first, then custom phonetic, then newest). */
    val recommendedKeep: Song
        get() = songs.first()

    val extrasToRemove: List<Song>
        get() = songs.drop(1)
}

/**
 * Pure offline detector that identifies exact and near-identical songs
 * (across both English and Telugu/phonetic scripts) for safe cleanup.
 */
object DuplicateDetector {

    fun pairKey(idA: Long, idB: Long): String {
        return if (idA <= idB) "$idA:$idB" else "$idB:$idA"
    }

    fun groupPairKeys(group: DuplicateGroup): List<String> {
        val ids = group.songs.map { it.id }
        val keys = ArrayList<String>()
        for (i in ids.indices) {
            for (j in i + 1 until ids.size) {
                keys.add(pairKey(ids[i], ids[j]))
            }
        }
        return keys
    }

    fun findDuplicateGroups(
        songs: List<Song>,
        ignoredPairs: Set<String> = emptySet(),
    ): List<DuplicateGroup> {
        if (songs.size < 2) return emptyList()

        val n = songs.size
        val parent = IntArray(n) { it }
        val groupReason = HashMap<Int, DuplicateReason>()

        fun find(x: Int): Int {
            var root = x
            while (parent[root] != root) root = parent[root]
            var curr = x
            while (parent[curr] != root) {
                val next = parent[curr]
                parent[curr] = root
                curr = next
            }
            return root
        }

        fun union(a: Int, b: Int, reason: DuplicateReason) {
            val ra = find(a)
            val rb = find(b)
            if (ra == rb) {
                if (reason == DuplicateReason.EXACT) {
                    groupReason[ra] = DuplicateReason.EXACT
                }
                return
            }
            parent[rb] = ra
            val existing = groupReason[ra]
            val other = groupReason[rb]
            groupReason[ra] = if (reason == DuplicateReason.EXACT ||
                existing == DuplicateReason.EXACT ||
                other == DuplicateReason.EXACT
            ) {
                DuplicateReason.EXACT
            } else {
                DuplicateReason.SIMILAR
            }
        }

        val normTitles = songs.map { SongSearchMatcher.normalizeText(it.title) }
        val phonTitles = songs.map {
            SongSearchMatcher.normalizeText(TeluguTransliterator.resolvedPhoneticTitle(it))
        }
        val normLyrics = songs.map { SongSearchMatcher.normalizeText(it.lyrics) }
        val lyricTokenSets = normLyrics.map { text ->
            text.split(' ').filter { it.length >= 2 }.toSet()
        }

        for (i in 0 until n) {
            for (j in i + 1 until n) {
                if (ignoredPairs.isNotEmpty() && pairKey(songs[i].id, songs[j].id) in ignoredPairs) {
                    continue
                }
                val sameTitle = normTitles[i].isNotEmpty() && normTitles[i] == normTitles[j]
                val sameLyrics = normLyrics[i].isNotEmpty() && normLyrics[i] == normLyrics[j]

                if (sameTitle && sameLyrics) {
                    union(i, j, DuplicateReason.EXACT)
                    continue
                }
                if (sameLyrics && normLyrics[i].length >= 20) {
                    union(i, j, DuplicateReason.EXACT)
                    continue
                }
                val samePhonTitle = phonTitles[i].length >= 4 && phonTitles[i] == phonTitles[j]
                if (sameTitle || samePhonTitle) {
                    val jaccard = jaccardSimilarity(lyricTokenSets[i], lyricTokenSets[j])
                    if (jaccard >= 0.45) {
                        union(i, j, DuplicateReason.SIMILAR)
                        continue
                    }
                }
                if (lyricTokenSets[i].size >= 5 && lyricTokenSets[j].size >= 5) {
                    val jaccard = jaccardSimilarity(lyricTokenSets[i], lyricTokenSets[j])
                    if (jaccard >= 0.82) {
                        union(i, j, DuplicateReason.SIMILAR)
                    }
                }
            }
        }

        val buckets = LinkedHashMap<Int, MutableList<Song>>()
        for (i in 0 until n) {
            val root = find(i)
            buckets.getOrPut(root) { mutableListOf() }.add(songs[i])
        }

        val keepComparator = compareByDescending<Song> { it.isPinned }
            .thenByDescending { it.phoneticLyrics.isNotBlank() }
            .thenByDescending { it.updatedAt }
            .thenBy { it.id }

        return buckets.entries
            .filter { it.value.size >= 2 }
            .map { (root, members) ->
                val sorted = members.sortedWith(keepComparator)
                val reason = groupReason[root] ?: DuplicateReason.SIMILAR
                DuplicateGroup(
                    id = "dup_${sorted.first().id}",
                    reason = reason,
                    songs = sorted,
                )
            }
            .sortedByDescending { it.reason == DuplicateReason.EXACT }
    }

    private fun jaccardSimilarity(a: Set<String>, b: Set<String>): Double {
        if (a.isEmpty() || b.isEmpty()) return 0.0
        val smaller = if (a.size <= b.size) a else b
        val larger = if (a.size <= b.size) b else a
        var intersection = 0
        for (token in smaller) {
            if (token in larger) intersection++
        }
        val union = a.size + b.size - intersection
        return if (union == 0) 0.0 else intersection.toDouble() / union.toDouble()
    }
}
