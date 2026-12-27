package com.toeicspace.android.feature.video.domain

import kotlin.math.abs

/** Vietnamese subtitles: the server always keeps this code and translates it when YouTube has none. */
const val VIETNAMESE_CODE = "vi"

/** A Vietnamese cue this far from the English one (seconds) is still the same line. */
private const val PAIR_TOLERANCE_SECONDS = 1.0

private val Whitespace = Regex("\\s+")
private val SpeakerMark = Regex("^(?:>+|(?:&gt;)+)$")
private const val LEADING_PUNCTUATION = ".,;:!?-–—…>»·•"

/** One transcript row: the English line and, when there is one, its Vietnamese translation. */
data class TranscriptLine(
    val index: Int,
    val start: Double,
    val end: Double,
    val text: String,
    val translation: String?,
) {
    /** The words of [text], split the way the reader taps them. */
    val words: List<String> get() = text.split(' ').filter { it.isNotEmpty() }
}

/**
 * The English track of a video, same rule as the web (`pickSourceLanguage`) and the server: the original language
 * (`en` → `en-orig`, `en`), then any manual English track, then `en-orig`, then the first manual one. Falling back
 * to "the first code" would pick an alphabetical auto-translation such as `aa`, which YouTube blocks hardest.
 */
fun OpenedVideo.sourceLanguage(): String? {
    val codes = (manual + auto).map { it.code }.distinct()
    if (codes.isEmpty()) return null
    val byLower = codes.associateBy { it.lowercase() }
    val lang = language.trim().lowercase()
    val base = lang.substringBefore('-')
    if (lang.isNotEmpty()) {
        listOf("$lang-orig", lang, "$base-orig", base)
            .firstNotNullOfOrNull {
                byLower[it]
            }?.let { return it }
        codes
            .firstOrNull {
                it.lowercase().startsWith("$base-") && it.lowercase().endsWith("-orig")
            }?.let { return it }
        codes.firstOrNull { it.lowercase().startsWith("$base-") }?.let { return it }
    }
    val manualCodes = manual.map { it.code }
    return manualCodes.firstOrNull { it.lowercase().substringBefore('-') == "en" }
        ?: byLower["en-orig"]
        ?: manualCodes.firstOrNull()
        ?: codes.firstOrNull { it.lowercase().endsWith("-orig") }
        ?: byLower["en"]
        ?: codes.first()
}

/**
 * Line breaks and runs of spaces become one space. Speaker marks (">>"), stray leading punctuation and cues
 * without a word are dropped, same as the web and the server.
 */
internal fun List<SubtitleCue>.cleaned(): List<SubtitleCue> =
    mapNotNull { cue ->
        val text =
            cue.text
                .split(Whitespace)
                .filterNot { SpeakerMark.matches(it) }
                .joinToString(" ")
                .trimStart { it == ' ' || it in LEADING_PUNCTUATION }
                .trimEnd()
        if (text.none { it.isLetterOrDigit() }) null else cue.copy(text = text)
    }

/**
 * Pairs every English cue with the Vietnamese cue that starts closest to it (both tracks share one time axis; the
 * server translates line by line). A translation further than [PAIR_TOLERANCE_SECONDS] away is left out rather
 * than shown next to the wrong sentence.
 */
fun buildTranscript(
    source: List<SubtitleCue>,
    translation: List<SubtitleCue>,
): List<TranscriptLine> {
    val english = source.cleaned()
    val vietnamese = translation.cleaned()
    var cursor = 0
    return english.mapIndexed { index, cue ->
        while (cursor + 1 < vietnamese.size &&
            abs(vietnamese[cursor + 1].start - cue.start) <=
            abs(vietnamese[cursor].start - cue.start)
        ) {
            cursor++
        }
        val match =
            vietnamese.getOrNull(cursor)?.takeIf {
                abs(it.start - cue.start) <=
                    PAIR_TOLERANCE_SECONDS
            }
        TranscriptLine(
            index = index,
            start = cue.start,
            end = cue.end,
            text = cue.text,
            translation = match?.text,
        )
    }
}

/** The line being spoken at [seconds]: the last one that has started (gaps keep the previous line lit). */
fun List<TranscriptLine>.activeIndexAt(seconds: Double): Int {
    if (isEmpty() || seconds < first().start) return -1
    var low = 0
    var high = lastIndex
    while (low < high) {
        val mid = (low + high + 1) / 2
        if (this[mid].start <= seconds) low = mid else high = mid - 1
    }
    return low
}

/** A transcript word without the punctuation around it, lower case, for the word card. */
fun String.lookupWord(): String =
    trim {
        !it.isLetterOrDigit() && it != '\''
    }.trim('\'').lowercase()

/** The server looks up phrases of at most this many words. */
const val MAX_PHRASE_WORDS = 5

/**
 * The words looked up together after tapping the word at [position]: a neighbour joins, either end leaves, and any
 * other word starts a new lookup.
 */
fun IntRange.tapWord(position: Int): IntRange {
    val isNeighbour = position == first - 1 || position == last + 1
    return when {
        isNeighbour && last - first + 1 < MAX_PHRASE_WORDS ->
            minOf(first, position)..maxOf(last, position)
        first == last -> position..position
        position == first -> first + 1..last
        position == last -> first..last - 1
        else -> position..position
    }
}

/** The words at [range] as the server expects them, empty when they are only punctuation. */
fun TranscriptLine.phraseAt(range: IntRange): String =
    words
        .filterIndexed { position, _ -> position in range }
        .map { it.lookupWord() }
        .filter { it.isNotEmpty() }
        .joinToString(" ")
