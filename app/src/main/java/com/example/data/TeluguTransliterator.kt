package com.example.data

/**
 * Offline Telugu-to-Romanized (phonetic English) transliterator.
 *
 * Provides two modes:
 * - [transliterateToPhoneticEnglish]: readable Tanglish output for display & singing
 *   (preserves line breaks, punctuation, English words, smart anusvara m/n, natural vowel length).
 * - [transliterateWordToLatin]: consistent normalized mapping used internally by search.
 */
object TeluguTransliterator {

    fun containsTelugu(text: String): Boolean {
        return text.any { it in '\u0C00'..'\u0C7F' }
    }

    fun resolvedPhoneticTitle(song: Song): String {
        return if (containsTelugu(song.title)) {
            transliterateToPhoneticEnglish(song.title)
        } else {
            song.title
        }
    }

    fun resolvedPhoneticLyrics(song: Song): String {
        val custom = song.phoneticLyrics.trimEnd()
        if (custom.isNotEmpty()) return custom
        return if (containsTelugu(song.lyrics)) {
            transliterateToPhoneticEnglish(song.lyrics)
        } else {
            ""
        }
    }

    data class BilingualLine(
        val original: String,
        val phonetic: String,
    )

    /**
     * Pairs original lyrics lines with their corresponding phonetic English lines
     * while preserving blank stanza breaks and avoiding redundant duplicates on
     * pure-English/punctuation lines.
     */
    fun buildBilingualLines(originalLyrics: String, phoneticLyrics: String): List<BilingualLine> {
        val originalLines = originalLyrics.trimEnd().split('\n')
        val phoneticLines = phoneticLyrics.trimEnd().split('\n')
        val maxLines = maxOf(originalLines.size, phoneticLines.size)

        return List(maxLines) { index ->
            val orig = originalLines.getOrNull(index)?.trimEnd().orEmpty()
            val phonRaw = phoneticLines.getOrNull(index)?.trimEnd().orEmpty()
            val phon = if (phonRaw.equals(orig, ignoreCase = true) ||
                phonRaw.isBlank()
            ) {
                ""
            } else {
                phonRaw
            }
            BilingualLine(original = orig, phonetic = phon)
        }
    }

    @Volatile
    private var customWordOverrides: Map<String, String> = emptyMap()

    fun setCustomWordOverrides(overrides: Map<String, String>) {
        customWordOverrides = overrides
    }

    /**
     * Safely learns word-level phonetic spelling corrections when the user edits
     * a Telugu song's phonetic text and keeps matching line & word structure.
     */
    fun learnWordCorrections(originalLyrics: String, editedPhonetic: String): Map<String, String> {
        val origLines = originalLyrics.trimEnd().split('\n')
        val editLines = editedPhonetic.trimEnd().split('\n')
        if (origLines.size != editLines.size) return emptyMap()

        val learned = LinkedHashMap<String, String>()
        for (lineIdx in origLines.indices) {
            val oLine = origLines[lineIdx].trim()
            val eLine = editLines[lineIdx].trim()
            if (oLine.isEmpty() || eLine.isEmpty() || !containsTelugu(oLine)) continue

            val origWords = oLine.split(Regex("\\s+"))
            val editWords = eLine.split(Regex("\\s+"))
            if (origWords.size != editWords.size) continue

            for (wordIdx in origWords.indices) {
                val rawOrig = origWords[wordIdx].trim { !isTeluguChar(it) }
                val rawEdit = editWords[wordIdx].trim { !it.isLetter() && it != '\'' && it != '-' }
                if (rawOrig.length < 2 || !rawOrig.all(::isTeluguChar)) continue
                if (rawEdit.length < 2 || rawEdit.any(::isTeluguChar)) continue

                val autoDefault = lookupWordOrTransliterate(rawOrig, includeCustom = false)
                if (!rawEdit.equals(autoDefault, ignoreCase = true)) {
                    learned[rawOrig] = rawEdit.lowercase()
                }
            }
        }
        return learned
    }

    private fun lookupWordOrTransliterate(word: String, includeCustom: Boolean = true): String {
        if (includeCustom) {
            customWordOverrides[word]?.let { return it }
        }
        WORSHIP_WORD_DICTIONARY[word]?.let { return it }
        return transliterateReadableWord(word)
    }

    fun transliterateToPhoneticEnglish(input: String): String {
        if (!containsTelugu(input)) return input

        return input
            .lineSequence()
            .joinToString("\n") { line ->
                transliterateLine(line)
            }
    }

    private fun transliterateLine(line: String): String {
        if (line.isEmpty() || !containsTelugu(line)) return line

        val out = StringBuilder(line.length * 2)
        var i = 0
        var shouldCapitalizeNextLetter = true

        while (i < line.length) {
            val ch = line[i]
            if (isTeluguChar(ch)) {
                val start = i
                while (i < line.length && isTeluguChar(line[i])) {
                    i++
                }
                val word = line.substring(start, i)
                val transliterated = lookupWordOrTransliterate(word)
                if (transliterated.isNotEmpty()) {
                    if (shouldCapitalizeNextLetter) {
                        out.append(transliterated[0].uppercaseChar())
                        if (transliterated.length > 1) {
                            out.append(transliterated.substring(1))
                        }
                        shouldCapitalizeNextLetter = false
                    } else {
                        out.append(transliterated)
                    }
                }
            } else {
                out.append(ch)
                if (ch.isLetter()) {
                    shouldCapitalizeNextLetter = false
                } else if (ch == '.' || ch == '!' || ch == '?') {
                    shouldCapitalizeNextLetter = true
                }
                i++
            }
        }

        return out.toString()
    }

    private fun transliterateReadableWord(word: String): String {
        val sb = StringBuilder(word.length * 2)
        val syllableCount = word.count { it in TELUGU_CONSONANTS || it in READABLE_INDEPENDENT_VOWELS }
        var i = 0

        while (i < word.length) {
            val ch = word[i]

            val indepVowel = READABLE_INDEPENDENT_VOWELS[ch]
            if (indepVowel != null) {
                sb.append(indepVowel)
                i++
                continue
            }

            val consonant = TELUGU_CONSONANTS[ch]
            if (consonant != null) {
                sb.append(consonant)
                val next = word.getOrNull(i + 1)
                val matra = if (next != null) READABLE_MATRAS[next] else null
                when {
                    next == '\u0C4D' -> {
                        // Halant/virama suppresses inherent 'a'.
                        i += 2
                    }
                    matra != null -> {
                        val isFinalLongAa = next == '\u0C3E' &&
                            i + 2 == word.length &&
                            syllableCount >= 2
                        sb.append(if (isFinalLongAa) "a" else matra)
                        i += 2
                    }
                    else -> {
                        sb.append('a')
                        i++
                    }
                }
                continue
            }

            when (ch) {
                '\u0C02' -> { // Anusvara ం
                    val next = word.getOrNull(i + 1)
                    if (next == null || next in LABIAL_CONSONANTS) {
                        sb.append('m')
                    } else {
                        sb.append('n')
                    }
                }
                '\u0C03' -> sb.append('h') // Visarga ః
                '\u0C01' -> sb.append('n') // Chandrabindu ఁ
                '\u0C4D' -> Unit // stray halant
                else -> {
                    val strayMatra = READABLE_MATRAS[ch]
                    if (strayMatra != null) sb.append(strayMatra) else sb.append(ch)
                }
            }
            i++
        }

        return sb.toString()
    }

    /**
     * Raw consistent Telugu -> Latin mapping used by [SongSearchMatcher] phonetic keys.
     */
    internal fun transliterateWordToLatin(input: String): String {
        val sb = StringBuilder(input.length * 2)
        var i = 0
        while (i < input.length) {
            val ch = input[i]
            val indepVowel = SEARCH_INDEPENDENT_VOWELS[ch]
            if (indepVowel != null) {
                sb.append(indepVowel)
                i++
                continue
            }

            val consonant = TELUGU_CONSONANTS[ch]
            if (consonant != null) {
                sb.append(consonant)
                val next = input.getOrNull(i + 1)
                val matra = if (next != null) SEARCH_MATRAS[next] else null
                when {
                    next == '\u0C4D' -> i += 2
                    matra != null -> {
                        sb.append(matra)
                        i += 2
                    }
                    else -> {
                        sb.append('a')
                        i++
                    }
                }
                continue
            }

            val sign = SEARCH_SIGNS[ch] ?: SEARCH_MATRAS[ch]
            if (sign != null) {
                sb.append(sign)
            } else if (ch != '\u0C4D') {
                sb.append(ch)
            }
            i++
        }
        return sb.toString()
    }

    private fun isTeluguChar(ch: Char): Boolean = ch in '\u0C00'..'\u0C7F'

    private val LABIAL_CONSONANTS = setOf('ప', 'ఫ', 'బ', 'భ', 'మ')

    private val READABLE_INDEPENDENT_VOWELS = mapOf(
        'అ' to "a", 'ఆ' to "aa", 'ఇ' to "i", 'ఈ' to "ee",
        'ఉ' to "u", 'ఊ' to "oo", 'ఋ' to "ru", 'ఎ' to "e",
        'ఏ' to "e", 'ఐ' to "ai", 'ఒ' to "o", 'ఓ' to "o", 'ఔ' to "au",
    )

    private val READABLE_MATRAS = mapOf(
        'ా' to "aa", 'ి' to "i", 'ీ' to "ee", 'ు' to "u",
        'ూ' to "oo", 'ృ' to "ru", 'ె' to "e", 'ే' to "e",
        'ై' to "ai", 'ొ' to "o", 'ో' to "o", 'ౌ' to "au",
    )

    private val SEARCH_INDEPENDENT_VOWELS = mapOf(
        'అ' to "a", 'ఆ' to "aa", 'ఇ' to "i", 'ఈ' to "ii",
        'ఉ' to "u", 'ఊ' to "uu", 'ఋ' to "ru", 'ఎ' to "e",
        'ఏ' to "ee", 'ఐ' to "ai", 'ఒ' to "o", 'ఓ' to "oo", 'ఔ' to "au",
    )

    private val SEARCH_MATRAS = mapOf(
        'ా' to "aa", 'ి' to "i", 'ీ' to "ii", 'ు' to "u",
        'ూ' to "uu", 'ృ' to "ru", 'ె' to "e", 'ే' to "ee",
        'ై' to "ai", 'ొ' to "o", 'ో' to "oo", 'ౌ' to "au",
    )

    private val SEARCH_SIGNS = mapOf(
        'ం' to "m", 'ః' to "h", 'ఁ' to "n",
    )

    private val TELUGU_CONSONANTS = mapOf(
        'క' to "k", 'ఖ' to "kh", 'గ' to "g", 'ఘ' to "gh", 'ఙ' to "ng",
        'చ' to "ch", 'ఛ' to "chh", 'జ' to "j", 'ఝ' to "jh", 'ఞ' to "ny",
        'ట' to "t", 'ఠ' to "th", 'డ' to "d", 'ఢ' to "dh", 'ణ' to "n",
        'త' to "t", 'థ' to "th", 'ద' to "d", 'ధ' to "dh", 'న' to "n",
        'ప' to "p", 'ఫ' to "ph", 'బ' to "b", 'భ' to "bh", 'మ' to "m",
        'య' to "y", 'ర' to "r", 'ఱ' to "r", 'ల' to "l", 'ళ' to "l",
        'వ' to "v", 'శ' to "sh", 'ష' to "sh", 'స' to "s", 'హ' to "h",
    )

    private val WORSHIP_WORD_DICTIONARY = mapOf(
        "యేసయ్యా" to "yesayya",
        "యేసు" to "yesu",
        "యేసుని" to "yesuni",
        "యేసువే" to "yesuve",
        "హల్లెలూయ" to "hallelujah",
        "హల్లెలూయా" to "hallelujah",
        "ప్రభువా" to "prabhuva",
        "ప్రభువు" to "prabhuvu",
        "ప్రభువును" to "prabhuvunu",
        "కృప" to "krupa",
        "ఆరాధన" to "aaraadhana",
        "ఆరాధింతును" to "aaraadhinthunu",
        "స్తోత్రం" to "stothram",
        "స్తోత్రము" to "stothramu",
        "స్తుతి" to "stuthi",
        "స్తుతియింతును" to "stuthiyinthunu",
        "తండ్రి" to "thandri",
        "తండ్రీ" to "thandri",
        "పరిశుద్ధ" to "parishuddha",
        "పరిశుద్ధాత్మ" to "parishuddhaathma",
        "ఆత్మ" to "aathma",
        "ఆత్మా" to "aathma",
        "మహిమ" to "mahima",
        "రక్షకుడు" to "rakshakudu",
        "రక్షణ" to "rakshana",
        "శాంతి" to "shaanthi",
        "సమాధానం" to "samaadhaanam",
        "సమాధానము" to "samaadhaanamu",
        "ప్రేమ" to "prema",
        "జీవము" to "jeevamu",
        "జీవం" to "jeevam",
        "జీవితం" to "jeevitham",
        "సిలువ" to "siluva",
        "దేవా" to "deva",
        "దేవుడు" to "devudu",
        "దేవుని" to "devuni",
        "ఆశీర్వాదం" to "aasheervaadam",
        "విశ్వాసం" to "vishwaasam",
        "హృదయం" to "hrudayam",
        "హృదయము" to "hrudayamu",
        "హృదయములోకి" to "hrudayamuloki",
        "రాజా" to "raaja",
        "రాజు" to "raaju",
        "ఆమెన్" to "aamen",
        "హోసన్నా" to "hosanna",
        "నిత్యం" to "nithyam",
        "నీతి" to "neethi",
        "దయ" to "daya",
        "క్షమ" to "kshama",
        "వందనం" to "vandanam",
        "వందనాలు" to "vandanaalu",
        "కీర్తన" to "keerthana",
        "పాడుదాం" to "paadudhaam",
        "స్వర్గం" to "swargam",
        "పరలోకం" to "paralokam",
        "నమ్మకం" to "nammakam",
        "శక్తి" to "shakthi",
        "వెలుగు" to "velugu",
        "ప్రార్థన" to "praarthana",
        "నాథా" to "naathaa",
        "సదా" to "sadaa",
        "నిన్నే" to "ninne",
        "నీవే" to "neeve",
        "నాకు" to "naaku",
        "నీవు" to "neevu",
        "నన్ను" to "nannu",
        "చాలు" to "chaalu",
        "బలం" to "balam",
        "నడిపించు" to "nadipinchu",
        "కరుణ" to "karuna",
    )
}
