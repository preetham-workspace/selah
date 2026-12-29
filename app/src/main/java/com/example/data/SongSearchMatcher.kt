package com.example.data

import kotlin.math.max
import kotlin.math.min

/**
 * Offline phonetic, transliteration-aware, and typo-tolerant song matcher supporting:
 * - English text and prefix matching
 * - Native Unicode scripts (preserving Telugu/Indic vowel signs and halants)
 * - Romanized searches matching Romanized lyrics (e.g., "yakadike velalvu" -> "Yekkadiki Vellavu")
 * - Romanized searches matching Telugu-script lyrics (e.g., "nuvu rava" -> "నువ్వు రావా")
 * - Telugu-script searches matching Romanized lyrics (e.g., "నువ్వు రావా" -> "Nuvvu Raava")
 * - Unspaced fuzzy phrases (e.g., "yakadikevelalvu" -> "Yekkadiki Vellavu")
 * - Mid-word phonetic prefix matching (e.g., "yakad" -> "Yekkadiki Vellavu")
 */
object SongSearchMatcher {

    fun isTeluguSong(song: Song): Boolean {
        return if (song.title.any { it.isLetter() }) {
            TeluguTransliterator.containsTelugu(song.title)
        } else {
            TeluguTransliterator.containsTelugu(song.lyrics)
        }
    }

    fun sortSongs(songs: List<Song>, sortOrder: SortOrder): List<Song> {
        return songs.sortedWith(
            compareByDescending<Song> { it.isPinned }
                .then(secondaryComparator(sortOrder))
        )
    }

    private fun secondaryComparator(sortOrder: SortOrder): Comparator<Song> {
        return when (sortOrder) {
            SortOrder.RECENT -> compareByDescending<Song> { it.updatedAt }
                .thenComparator { a, b -> compareTitles(a.title, b.title) }

            SortOrder.OLDEST -> compareBy<Song> { it.updatedAt }
                .thenComparator { a, b -> compareTitles(a.title, b.title) }

            SortOrder.ALPHABETICAL -> Comparator { a, b ->
                val cmp = compareTitles(a.title, b.title)
                if (cmp != 0) cmp else b.updatedAt.compareTo(a.updatedAt)
            }

            SortOrder.ALPHABETICAL_DESC -> Comparator { a, b ->
                val cmp = compareTitles(b.title, a.title)
                if (cmp != 0) cmp else b.updatedAt.compareTo(a.updatedAt)
            }

            SortOrder.TELUGU_FIRST -> compareByDescending<Song> { isTeluguSong(it) }
                .thenComparator { a, b -> compareTitles(a.title, b.title) }
                .thenByDescending { it.updatedAt }

            SortOrder.ENGLISH_FIRST -> compareBy<Song> { isTeluguSong(it) }
                .thenComparator { a, b -> compareTitles(a.title, b.title) }
                .thenByDescending { it.updatedAt }

            SortOrder.PHONETIC_AZ -> Comparator { a, b ->
                val phonA = TeluguTransliterator.resolvedPhoneticTitle(a)
                val phonB = TeluguTransliterator.resolvedPhoneticTitle(b)
                val cmp = compareTitles(phonA, phonB)
                if (cmp != 0) {
                    cmp
                } else {
                    val origCmp = compareTitles(a.title, b.title)
                    if (origCmp != 0) origCmp else b.updatedAt.compareTo(a.updatedAt)
                }
            }
        }
    }

    /**
     * Deterministic title comparator covering ASCII/English (case-insensitive)
     * and traditional Telugu alphabetical order (independent vowels అ–ఔ, then
     * anusvara/visarga, then consonants క–హ, then vowel signs/halant).
     */
    internal fun compareTitles(a: String, b: String): Int {
        val cleanA = a.trim()
        val cleanB = b.trim()
        val len = min(cleanA.length, cleanB.length)
        for (i in 0 until len) {
            val rankA = sortRank(cleanA[i])
            val rankB = sortRank(cleanB[i])
            if (rankA != rankB) return rankA.compareTo(rankB)
        }
        if (cleanA.length != cleanB.length) return cleanA.length.compareTo(cleanB.length)
        return cleanA.lowercase().compareTo(cleanB.lowercase())
    }

    private fun sortRank(ch: Char): Int {
        val lower = ch.lowercaseChar()
        return when {
            lower in '0'..'9' -> 1_000 + (lower - '0')
            lower in 'a'..'z' -> 2_000 + (lower - 'a')
            lower in '\u0C00'..'\u0C7F' -> 3_000 + teluguCharRank(lower)
            else -> 10_000 + lower.code
        }
    }

    private fun teluguCharRank(ch: Char): Int {
        val code = ch.code
        return when (code) {
            // Independent vowels అ–ఔ come first in Telugu dictionaries.
            in 0x0C05..0x0C14 -> code - 0x0C05
            // Anusvara (ం) and visarga (ః) follow vowels.
            0x0C02 -> 20
            0x0C03 -> 21
            0x0C01 -> 22
            // Consonants క–హ.
            in 0x0C15..0x0C39 -> 30 + (code - 0x0C15)
            // Vowel signs (gunintalu) and halant/virama.
            in 0x0C3E..0x0C4D -> 80 + (code - 0x0C3E)
            // Remaining Telugu symbols/digits.
            else -> 120 + (code - 0x0C00)
        }
    }

    fun filterAndRank(
        songs: List<Song>,
        rawQuery: String,
        sortOrder: SortOrder = SortOrder.RECENT,
    ): List<Song> {
        val normalizedQuery = normalizeText(rawQuery)
        if (normalizedQuery.isEmpty()) return sortSongs(songs, sortOrder)

        val queryTokens = normalizedQuery.split(' ').filter { it.isNotEmpty() }
        if (queryTokens.isEmpty()) return sortSongs(songs, sortOrder)

        val queryPhoneticTokens = queryTokens.map(::phoneticKey)
        val queryLatinPhoneticTokens = queryTokens.map { tok ->
            if (containsTelugu(tok)) phoneticKey(transliterateTeluguToLatin(tok)) else phoneticKey(tok)
        }
        val queryCompactPhonetic = queryLatinPhoneticTokens.joinToString("")
        val tieBreaker = secondaryComparator(sortOrder)

        return songs
            .mapNotNull { song ->
                val score = scoreSong(
                    song = song,
                    normalizedQuery = normalizedQuery,
                    queryTokens = queryTokens,
                    queryPhoneticTokens = queryPhoneticTokens,
                    queryLatinPhoneticTokens = queryLatinPhoneticTokens,
                    queryCompactPhonetic = queryCompactPhonetic,
                )
                if (score > 0.0) song to score else null
            }
            .sortedWith(
                compareByDescending<Pair<Song, Double>> { it.second }
                    .thenByDescending { it.first.isPinned }
                    .thenComparator { a, b -> tieBreaker.compare(a.first, b.first) }
            )
            .map { it.first }
    }

    /**
     * Returns the best-matching non-empty lyric line for a query so result cards
     * can preview the exact line the user searched for, or falls back to [Song.previewLine].
     */
    fun findMatchedSnippet(song: Song, rawQuery: String): String {
        val trimmedQuery = rawQuery.trim()
        if (trimmedQuery.isEmpty()) return song.previewLine

        val originalLines = song.lyrics
            .lineSequence()
            .map { it.trim() }
            .filter { it.isNotEmpty() }
            .toList()
        val phoneticText = TeluguTransliterator.resolvedPhoneticLyrics(song)
        val phoneticLines = if (phoneticText.isNotEmpty() && phoneticText != song.lyrics.trimEnd()) {
            phoneticText
                .lineSequence()
                .map { it.trim() }
                .filter { it.isNotEmpty() }
                .toList()
        } else {
            emptyList()
        }
        val allLines = originalLines + phoneticLines
        if (allLines.isEmpty()) return ""

        val normQuery = normalizeText(trimmedQuery)
        if (normQuery.isEmpty()) return allLines.first()

        // Prefer exact substring hit first (checking original lines before phonetic).
        originalLines.firstOrNull { normalizeText(it).contains(normQuery) }?.let { return it }
        phoneticLines.firstOrNull { normalizeText(it).contains(normQuery) }?.let { return it }

        val queryTokens = normQuery.split(' ').filter { it.isNotEmpty() }
        val queryLatinPhon = queryTokens.map { tok ->
            if (containsTelugu(tok)) phoneticKey(transliterateTeluguToLatin(tok)) else phoneticKey(tok)
        }

        var bestLine = originalLines.firstOrNull() ?: phoneticLines.first()
        var bestScore = 0.0

        for (line in allLines) {
            val lineTokens = normalizeText(line).split(' ').filter { it.isNotEmpty() }
            val linePhonetic = buildPhoneticVariants(lineTokens)
            var score = 0.0
            for (i in queryTokens.indices) {
                val rawHit = bestTokenMatch(queryTokens[i], phoneticKey(queryTokens[i]), lineTokens, linePhonetic)
                val latinHit = if (queryLatinPhon[i] != phoneticKey(queryTokens[i])) {
                    bestTokenMatch(queryTokens[i], queryLatinPhon[i], lineTokens, linePhonetic)
                } else {
                    0.0
                }
                score += max(rawHit, latinHit)
            }
            if (score > bestScore) {
                bestScore = score
                bestLine = line
            }
        }
        return bestLine
    }

    /**
     * Returns individual lowercase query tokens (and close matching raw terms) suitable
     * for subtle visual highlighting inside search snippets.
     */
    fun highlightTermsForQuery(rawQuery: String): List<String> {
        return normalizeText(rawQuery)
            .split(' ')
            .filter { it.length >= 2 }
            .distinct()
    }

    private fun scoreSong(
        song: Song,
        normalizedQuery: String,
        queryTokens: List<String>,
        queryPhoneticTokens: List<String>,
        queryLatinPhoneticTokens: List<String>,
        queryCompactPhonetic: String,
    ): Double {
        val phoneticTitle = TeluguTransliterator.resolvedPhoneticTitle(song)
        val phoneticLyrics = TeluguTransliterator.resolvedPhoneticLyrics(song)
        val combinedTitle = if (phoneticTitle != song.title) {
            "${song.title} $phoneticTitle"
        } else {
            song.title
        }
        val combinedLyrics = if (phoneticLyrics.isNotEmpty()) {
            "${song.lyrics} $phoneticLyrics"
        } else {
            song.lyrics
        }

        val normTitle = normalizeText(combinedTitle)
        val normLyrics = normalizeText(combinedLyrics)

        // 1. Direct substring hits get top priority (checks both original and phonetic versions).
        if (normTitle.contains(normalizedQuery)) {
            val bonus = if (normTitle.startsWith(normalizedQuery) ||
                normalizeText(phoneticTitle).startsWith(normalizedQuery)
            ) {
                0.25
            } else {
                0.15
            }
            return 1.5 + bonus
        }
        if (normLyrics.contains(normalizedQuery)) {
            return 1.25
        }

        val titleTokens = normTitle.split(' ').filter { it.isNotEmpty() }
        val lyricsTokens = normLyrics.split(' ').filter { it.isNotEmpty() }

        // Build phonetic tokens for both original words and Telugu->Latin transliterations.
        val titlePhonetic = buildPhoneticVariants(titleTokens)
        val lyricsPhonetic = buildPhoneticVariants(lyricsTokens).distinct()
        val allPhonetic = (titlePhonetic + lyricsPhonetic).distinct()

        // 2. Spaced <-> unspaced phonetic phrase match (exact and fuzzy sliding window).
        if (queryCompactPhonetic.length >= 4) {
            val titleCompactRaw = titleTokens.joinToString("") { phoneticKey(it) }
            val titleCompactTr = titleTokens.joinToString("") { phoneticKey(transliterateTeluguToLatin(it)) }
            if (titleCompactRaw.contains(queryCompactPhonetic) ||
                titleCompactTr.contains(queryCompactPhonetic)
            ) {
                return 1.35
            }

            val lyricsCompactRaw = lyricsTokens.joinToString("") { phoneticKey(it) }
            val lyricsCompactTr = lyricsTokens.joinToString("") { phoneticKey(transliterateTeluguToLatin(it)) }
            if (lyricsCompactRaw.contains(queryCompactPhonetic) ||
                lyricsCompactTr.contains(queryCompactPhonetic)
            ) {
                return 1.15
            }

            // Fuzzy unspaced check (e.g., "yakadikevelalvu" -> "ekadikivelavu").
            if (queryTokens.size == 1 && queryCompactPhonetic.length >= 8) {
                val titleFuzzy = fuzzyCompactScore(queryCompactPhonetic, titleCompactRaw)
                    .coerceAtLeast(fuzzyCompactScore(queryCompactPhonetic, titleCompactTr))
                if (titleFuzzy >= 0.72) return 1.05 + (titleFuzzy * 0.2)

                val lyricsFuzzy = fuzzyCompactScore(queryCompactPhonetic, lyricsCompactRaw)
                    .coerceAtLeast(fuzzyCompactScore(queryCompactPhonetic, lyricsCompactTr))
                if (lyricsFuzzy >= 0.75) return 0.90 + (lyricsFuzzy * 0.15)
            }
        }

        // 3. Per-token phonetic + transliterated + prefix + vowel-lenient Damerau-Levenshtein matching.
        var totalScore = 0.0
        var titleHitCount = 0

        for (i in queryTokens.indices) {
            val rawTok = queryTokens[i]
            val qPhon = queryPhoneticTokens[i]
            val qLatinPhon = queryLatinPhoneticTokens[i]
            val minThreshold = when {
                qLatinPhon.length <= 2 -> 0.99
                qLatinPhon.length == 3 -> 0.80
                qLatinPhon.length == 4 -> 0.78
                else -> 0.65
            }

            val titleRaw = bestTokenMatch(rawTok, qPhon, titleTokens, titlePhonetic)
            val titleTranslit = if (qLatinPhon != qPhon) {
                bestTokenMatch(rawTok, qLatinPhon, titleTokens, titlePhonetic)
            } else {
                0.0
            }
            val bestTitle = max(titleRaw, titleTranslit)

            val bestAny = if (bestTitle >= 0.95) {
                bestTitle
            } else {
                val anyRaw = bestTokenMatch(rawTok, qPhon, lyricsTokens, allPhonetic)
                val anyTranslit = if (qLatinPhon != qPhon) {
                    bestTokenMatch(rawTok, qLatinPhon, lyricsTokens, allPhonetic)
                } else {
                    0.0
                }
                max(bestTitle, max(anyRaw, anyTranslit))
            }

            if (bestAny < minThreshold) {
                return 0.0
            }
            if (bestTitle >= minThreshold) {
                titleHitCount++
            }
            totalScore += bestAny
        }

        val avgScore = totalScore / queryTokens.size
        val titleBoost = if (queryTokens.isNotEmpty()) {
            0.2 * (titleHitCount.toDouble() / queryTokens.size)
        } else {
            0.0
        }
        return avgScore + titleBoost
    }

    private fun fuzzyCompactScore(queryCompact: String, targetCompact: String): Double {
        if (targetCompact.isEmpty() || isNonLatin(targetCompact)) return 0.0
        val qLen = queryCompact.length
        if (targetCompact.length < qLen - 2) return 0.0

        val windowSizes = listOf(qLen - 1, qLen, qLen + 1).filter { it in 4..targetCompact.length }
        var best = 0.0
        for (winSize in windowSizes) {
            // Slide gently in steps of 1 across compact text.
            for (start in 0..(targetCompact.length - winSize)) {
                val window = targetCompact.substring(start, start + winSize)
                val dist = weightedDamerauLevenshtein(queryCompact, window)
                val sim = 1.0 - (dist / max(qLen, winSize).toDouble())
                if (sim > best) best = sim
            }
        }
        return best
    }

    private fun buildPhoneticVariants(tokens: List<String>): List<String> {
        val result = ArrayList<String>(tokens.size * 2)
        for (token in tokens) {
            val direct = phoneticKey(token)
            if (direct.isNotEmpty()) result.add(direct)
            if (containsTelugu(token)) {
                val transliterated = phoneticKey(transliterateTeluguToLatin(token))
                if (transliterated.isNotEmpty() && transliterated != direct) {
                    result.add(transliterated)
                }
            }
        }
        return result
    }

    private fun bestTokenMatch(
        rawQueryToken: String,
        qPhon: String,
        rawCandidates: List<String>,
        phoneticCandidates: List<String>,
    ): Double {
        var best = 0.0

        for (cand in rawCandidates) {
            if (cand == rawQueryToken) return 1.0
            if (rawQueryToken.length >= 2 && cand.startsWith(rawQueryToken)) {
                best = max(best, 0.94)
            }
        }
        if (best >= 0.94) return best

        for (cPhon in phoneticCandidates) {
            if (cPhon.isEmpty()) continue
            if (cPhon == qPhon) return 0.98
            if (qPhon.length >= 3 && cPhon.startsWith(qPhon)) {
                best = max(best, 0.91)
                continue
            }

            // Native Unicode scripts (like Telugu) encode vowels explicitly, so match them
            // via exact/prefix rules rather than noisy character edit distance.
            if (isNonLatin(qPhon) && isNonLatin(cPhon)) {
                continue
            }
            // Don't compare Latin against raw non-Latin directly (transliterated copy exists separately).
            if (isNonLatin(qPhon) != isNonLatin(cPhon)) {
                continue
            }

            // Full-word similarity (for complete words and small typos/transpositions).
            val maxLen = max(qPhon.length, cPhon.length)
            if (maxLen - min(qPhon.length, cPhon.length) <= max(2, maxLen / 3)) {
                val dist = weightedDamerauLevenshtein(qPhon, cPhon)
                val similarity = 1.0 - (dist / maxLen.toDouble())
                if (similarity > best) {
                    best = similarity
                }
            }

            // Mid-word phonetic prefix similarity (e.g., "yakad" matching prefix of "ekadiki").
            if (qPhon.length >= 3 && cPhon.length > qPhon.length) {
                val prefixLen = qPhon.length
                val prefixScore = weightedPrefixSimilarity(qPhon, cPhon.substring(0, prefixLen))
                if (prefixScore > best) {
                    best = prefixScore
                }
                if (cPhon.length >= prefixLen + 1) {
                    val widerScore = weightedPrefixSimilarity(qPhon, cPhon.substring(0, prefixLen + 1))
                    if (widerScore > best) {
                        best = widerScore
                    }
                }
            }
        }
        return best
    }

    private fun weightedPrefixSimilarity(qPhon: String, candidatePrefix: String): Double {
        val dist = weightedDamerauLevenshtein(qPhon, candidatePrefix)
        val denom = max(qPhon.length, candidatePrefix.length).toDouble()
        return (1.0 - (dist / denom)) * 0.95
    }

    internal fun normalizeText(input: String): String {
        val sb = StringBuilder(input.length)
        var lastWasSpace = true
        for (ch in input.lowercase()) {
            val type = Character.getType(ch)
            val isCombiningMark = type == Character.NON_SPACING_MARK.toInt() ||
                type == Character.COMBINING_SPACING_MARK.toInt() ||
                type == Character.ENCLOSING_MARK.toInt()
            if (ch.isLetterOrDigit() || isCombiningMark) {
                sb.append(ch)
                lastWasSpace = false
            } else if (!lastWasSpace) {
                sb.append(' ')
                lastWasSpace = true
            }
        }
        return sb.toString().trim()
    }

    internal fun containsTelugu(text: String): Boolean {
        return TeluguTransliterator.containsTelugu(text)
    }

    internal fun transliterateTeluguToLatin(input: String): String {
        return TeluguTransliterator.transliterateWordToLatin(input)
    }

    internal fun phoneticKey(word: String): String {
        if (word.isEmpty()) return ""
        val isMostlyLatin = word.any { it in 'a'..'z' }
        if (!isMostlyLatin) return word

        var s = word.lowercase()

        if (containsTelugu(s)) {
            s = transliterateTeluguToLatin(s)
        }

        if (s.length >= 3 && (s[0] == 'y' || s[0] == 'h') && isVowel(s[1])) {
            s = s.substring(1)
        }

        s = s
            .replace("ph", "f")
            .replace("sh", "s")
            .replace("kh", "k")
            .replace("gh", "g")
            .replace("th", "t")
            .replace("dh", "d")
            .replace("bh", "b")
            .replace("jh", "j")
            .replace("zh", "l")
            .replace("ch", "c")
            .replace("wh", "v")
            .replace("ck", "k")
            .replace('w', 'v')
            .replace('z', 'j')
            .replace('q', 'k')

        val sb = StringBuilder(s.length)
        var prev = '\u0000'
        for (ch in s) {
            if (ch != prev) {
                sb.append(ch)
                prev = ch
            }
        }
        return sb.toString()
    }

    private fun isVowel(ch: Char): Boolean {
        return ch == 'a' || ch == 'e' || ch == 'i' || ch == 'o' || ch == 'u'
    }

    private fun isNonLatin(word: String): Boolean {
        return word.isNotEmpty() && word.none { it in 'a'..'z' }
    }

    private fun isCloseTransliterationVowel(a: Char, b: Char): Boolean {
        return (a == 'a' && b == 'e') || (a == 'e' && b == 'a') ||
            (a == 'e' && b == 'i') || (a == 'i' && b == 'e') ||
            (a == 'o' && b == 'u') || (a == 'u' && b == 'o')
    }

    private fun weightedDamerauLevenshtein(a: String, b: String): Double {
        val m = a.length
        val n = b.length
        if (m == 0) return n.toDouble()
        if (n == 0) return m.toDouble()

        val dp = Array(m + 1) { DoubleArray(n + 1) }
        for (i in 0..m) dp[i][0] = i.toDouble()
        for (j in 0..n) dp[0][j] = j.toDouble()

        for (i in 1..m) {
            for (j in 1..n) {
                val ca = a[i - 1]
                val cb = b[j - 1]
                val subCost = when {
                    ca == cb -> 0.0
                    isCloseTransliterationVowel(ca, cb) -> 0.45
                    isVowel(ca) && isVowel(cb) -> 0.9
                    else -> 1.0
                }

                var best = min(
                    min(dp[i - 1][j] + 1.0, dp[i][j - 1] + 1.0),
                    dp[i - 1][j - 1] + subCost,
                )

                if (i > 1 && j > 1 && ca == b[j - 2] && a[i - 2] == cb) {
                    best = min(best, dp[i - 2][j - 2] + 0.8)
                }
                dp[i][j] = best
            }
        }
        return dp[m][n]
    }

}
