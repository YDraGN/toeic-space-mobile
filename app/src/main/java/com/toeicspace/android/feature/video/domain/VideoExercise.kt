package com.toeicspace.android.feature.video.domain

import java.text.Normalizer
import kotlin.math.abs

/** Wrong tries of a rewritten sentence before its meaning, then the whole answer, is shown. */
const val MISSES_TO_SHOW_MEANING = 2
const val MISSES_TO_SHOW_ANSWER = 4

private const val MIN_BLANK_LENGTH = 3
private const val PUNCTUATION = ".,!?;:\"()[]{}<>…—–*_/|~`@#$%^&+="

private val PlainWord = Regex("^[A-Za-z][A-Za-z-]*[A-Za-z]$")
private val SentenceEnd = Regex("[.?!…][\"')\\]]*$")
private val SoundOnly = Regex("^(?:♪|♫|🎵)+$")
private val Diacritics = Regex("\\p{Mn}+")
private val CurlyApostrophes = Regex("[’‘`]")
private val NotInKey = Regex("[^a-z0-9']")

/** Words too common to be worth a blank. */
private val FunctionWords =
    """
    a an the and or but so if then than that this these those there here what which who whom
    whose when where why how me my mine you your yours he him his she her hers its we us our ours
    they them their theirs myself yourself himself herself itself ourselves themselves is am are
    was were be been being do does did done doing have has had having will would shall should can
    could may might must not no nor yes to of in on at by for with from up down out off over under
    into onto about as just also too very all any some each every both few more most other such
    only own same again once oh okay yeah well like gonna wanna gotta let get got go going went
    come came say said know think thing things really right because
    """.trim().split(Regex("\\s+")).toSet()

private val LevelScores =
    mapOf("C2" to 5.0, "C1" to 5.0, "B2" to 4.0, "B1" to 3.0, "TOEIC" to 3.0)

/** A token with its punctuation set apart, so that only the word itself is hidden: "store." → "store" + ".". */
data class TokenParts(
    val before: String,
    val word: String,
    val after: String,
)

fun String.tokenParts(): TokenParts {
    val word = trim { it in PUNCTUATION }.trim('\'', '’')
    val start = if (word.isEmpty()) -1 else indexOf(word)
    if (start < 0) return TokenParts("", this, "")
    return TokenParts(take(start), word, substring(start + word.length))
}

/** Marks [Music], (laughs) and ♪, which are not speech. */
internal fun List<String>.soundMarks(): List<Boolean> {
    var closing: Char? = null
    return map { token ->
        if (closing == null) {
            closing =
                when (token.firstOrNull()) {
                    '[' -> ']'
                    '(' -> ')'
                    else -> null
                }
        }
        val close = closing
        if (close != null) {
            if (close in token) closing = null
            true
        } else {
            SoundOnly.matches(token)
        }
    }
}

/** How words are compared, same as the server: case, punctuation and accents do not count. */
internal fun String.wordKey(): String =
    Normalizer
        .normalize(this, Normalizer.Form.NFD)
        .replace(Diacritics, "")
        .lowercase()
        .replace(CurlyApostrophes, "'")
        .replace(NotInKey, "")

private fun String.rewriteKey(): String = wordKey().replace("'", "")

/** Where the sentence stops being spoken: automatic captions often overlap the next line. */
fun List<TranscriptLine>.stopSecondsAt(index: Int): Double {
    val line = this[index]
    val next = getOrNull(index + 1)?.start?.takeIf { it > line.start }
    return if (next == null) line.end else minOf(line.end, next)
}

// Fill in the blanks

private fun blankCount(wordCount: Int): Int =
    when {
        wordCount < 4 -> 0
        wordCount < 8 -> 1
        wordCount < 14 -> 2
        else -> 3
    }

/**
 * The words of the line to hide, as indexes into its words: same choice as the web. The hardest words come first
 * ([levels] is the server's word → CEFR or "TOEIC"), then long ones; common words and names are never hidden.
 */
fun TranscriptLine.blanks(levels: Map<String, String> = emptyMap()): List<Int> {
    val tokens = words
    val sounds = tokens.soundMarks()
    val spoken = tokens.indices.filter { !sounds[it] && tokens[it].tokenParts().hasWord }
    val candidates =
        spoken
            .filter { tokens.canBeBlank(it) }
            .sortedByDescending { tokens[it].tokenParts().word.difficulty(levels) }
    val needed = minOf(blankCount(spoken.size), candidates.size)
    val picked = mutableListOf<Int>()
    // Two blanks side by side are hard to hear, so they are only used when nothing else is left.
    candidates.forEach { index ->
        if (picked.size < needed && picked.none { abs(it - index) == 1 }) picked += index
    }
    candidates.forEach { index ->
        if (picked.size < needed && index !in picked) picked += index
    }
    return picked.sorted()
}

private val TokenParts.hasWord: Boolean get() = word.any { it.isLetterOrDigit() }

private fun List<String>.canBeBlank(index: Int): Boolean {
    val word = this[index].tokenParts().word
    if (word.length < MIN_BLANK_LENGTH || !PlainWord.matches(word)) return false
    if (word.lowercase() in FunctionWords) return false
    val startsSentence = index == 0 || SentenceEnd.containsMatchIn(this[index - 1])
    return startsSentence || word.first().isLowerCase()
}

private fun String.difficulty(levels: Map<String, String>): Double =
    LevelScores[levels[lowercase()]] ?: when {
        length >= 7 -> 2.0
        length >= 5 -> 1.5
        else -> 1.0
    }

enum class BlankResult {
    CORRECT,
    WRONG,

    /** The student asked for the answer. */
    SHOWN,
}

/** What the student did with the blanks of one line; both maps are by word index. */
data class ClozeTurn(
    val typed: Map<Int, String> = emptyMap(),
    val results: Map<Int, BlankResult> = emptyMap(),
    /** Counts the restarts, so the text fields know to empty themselves. */
    val round: Int = 0,
) {
    fun isDone(blanks: List<Int>): Boolean =
        blanks.all { results[it] == BlankResult.CORRECT || results[it] == BlankResult.SHOWN }

    fun type(
        blank: Int,
        text: String,
    ): ClozeTurn = copy(typed = typed + (blank to text), results = results - blank)

    /** Blanks left empty are not wrong, only not done. */
    fun check(
        line: TranscriptLine,
        blanks: List<Int>,
    ): ClozeTurn {
        val words = line.words
        val checked =
            blanks
                .filter { results[it] != BlankResult.SHOWN && !typed[it].isNullOrBlank() }
                .associateWith { blank ->
                    val isRight =
                        typed.getValue(blank).wordKey() == words[blank].tokenParts().word.wordKey()
                    if (isRight) BlankResult.CORRECT else BlankResult.WRONG
                }
        return copy(results = results + checked)
    }

    fun reveal(blanks: List<Int>): ClozeTurn =
        copy(
            results =
                blanks.associateWith {
                    results[it].takeIf { result -> result == BlankResult.CORRECT }
                        ?: BlankResult.SHOWN
                },
        )
}

// Write the whole sentence

/** The spoken words of the line, as they are written in it. */
fun TranscriptLine.spokenWords(): List<String> {
    val sounds = words.soundMarks()
    return words.filterIndexed { index, word -> !sounds[index] && word.rewriteKey().isNotEmpty() }
}

enum class RewriteStatus {
    WRITING,
    CORRECT,

    /** Asked for, or given after [MISSES_TO_SHOW_ANSWER] wrong tries. */
    SHOWN,
}

/** The student's tries at writing one line; [heard] and [hinted] are indexes into its spoken words. */
data class RewriteTurn(
    val typed: String = "",
    val attempts: Int = 0,
    val heard: Set<Int> = emptySet(),
    val hinted: Set<Int> = emptySet(),
    val status: RewriteStatus = RewriteStatus.WRITING,
    val round: Int = 0,
) {
    val isDone: Boolean get() = status != RewriteStatus.WRITING

    fun check(answer: List<String>): RewriteTurn {
        val target = answer.map { it.rewriteKey() }
        val words = typed.split(Regex("\\s+")).map { it.rewriteKey() }.filter { it.isNotEmpty() }
        if (words.isEmpty() || isDone) return this
        val tries = attempts + 1
        return copy(
            attempts = tries,
            heard = matchedIn(target, words),
            status =
                when {
                    words == target -> RewriteStatus.CORRECT
                    tries >= MISSES_TO_SHOW_ANSWER -> RewriteStatus.SHOWN
                    else -> RewriteStatus.WRITING
                },
        )
    }

    /** Shows the first word not heard yet. */
    fun hint(answer: List<String>): RewriteTurn {
        val next = answer.indices.firstOrNull { it !in heard && it !in hinted } ?: return this
        return copy(hinted = hinted + next)
    }

    fun reveal(): RewriteTurn = copy(status = RewriteStatus.SHOWN)
}

/** The words of [target] found in [typed] in the same order, so one missed word does not spoil the rest. */
private fun matchedIn(
    target: List<String>,
    typed: List<String>,
): Set<Int> {
    val longest = Array(target.size + 1) { IntArray(typed.size + 1) }
    for (i in target.indices.reversed()) {
        for (j in typed.indices.reversed()) {
            longest[i][j] =
                if (target[i] == typed[j]) {
                    longest[i + 1][j + 1] + 1
                } else {
                    maxOf(longest[i + 1][j], longest[i][j + 1])
                }
        }
    }
    val matched = mutableSetOf<Int>()
    var i = 0
    var j = 0
    while (i < target.size && j < typed.size) {
        when {
            target[i] == typed[j] -> {
                matched += i
                i++
                j++
            }
            longest[i + 1][j] >= longest[i][j + 1] -> i++
            else -> j++
        }
    }
    return matched
}
