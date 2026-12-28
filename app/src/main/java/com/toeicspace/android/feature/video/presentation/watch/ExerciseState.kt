package com.toeicspace.android.feature.video.presentation.watch

import com.toeicspace.android.feature.video.domain.BlankResult
import com.toeicspace.android.feature.video.domain.ClozeTurn
import com.toeicspace.android.feature.video.domain.RewriteStatus
import com.toeicspace.android.feature.video.domain.RewriteTurn
import com.toeicspace.android.feature.video.domain.TranscriptLine
import com.toeicspace.android.feature.video.domain.blanks
import com.toeicspace.android.feature.video.domain.spokenWords

enum class ReaderMode {
    /** The transcript follows the video. */
    READ,

    /** One sentence at a time with 1–3 words missing. */
    CLOZE,

    /** One sentence at a time, to be written whole. */
    REWRITE,
}

/** What the player is asked to do besides seeking. */
data class PlayerCue(
    val play: Boolean,
    val rate: Double = 1.0,
)

/** The exercises on the transcript. Turns are kept by line, so going back to one finds it as it was left. */
data class ExerciseState(
    val mode: ReaderMode = ReaderMode.READ,
    /** The line being practised. */
    val index: Int = -1,
    /** Lines that can be practised in this mode; very short ones and sounds cannot. */
    val lineIndexes: List<Int> = emptyList(),
    val blanks: Map<Int, List<Int>> = emptyMap(),
    val clozeTurns: Map<Int, ClozeTurn> = emptyMap(),
    val rewriteTurns: Map<Int, RewriteTurn> = emptyMap(),
) {
    val isActive: Boolean get() = mode != ReaderMode.READ
    val position: Int get() = lineIndexes.indexOf(index)
    val previousIndex: Int? get() = lineIndexes.getOrNull(position - 1)
    val nextIndex: Int? get() = lineIndexes.getOrNull(position + 1)

    val currentBlanks: List<Int> get() = blanks[index].orEmpty()
    val clozeTurn: ClozeTurn get() = clozeTurns[index] ?: ClozeTurn()
    val rewriteTurn: RewriteTurn get() = rewriteTurns[index] ?: RewriteTurn()

    val isLineDone: Boolean
        get() =
            when (mode) {
                ReaderMode.READ -> false
                ReaderMode.CLOZE -> clozeTurn.isDone(currentBlanks)
                ReaderMode.REWRITE -> rewriteTurn.isDone
            }

    /** Blanks filled in by the student, or sentences written right. */
    val score: Int
        get() =
            when (mode) {
                ReaderMode.READ -> 0
                ReaderMode.CLOZE ->
                    clozeTurns.values.sumOf { turn ->
                        turn.results.values.count { it == BlankResult.CORRECT }
                    }
                ReaderMode.REWRITE ->
                    rewriteTurns.values.count { it.status == RewriteStatus.CORRECT }
            }

    /** Switches to [mode] at the line being heard, or the first one after it that can be practised. */
    fun start(
        mode: ReaderMode,
        lines: List<TranscriptLine>,
        levels: Map<String, String>,
        activeIndex: Int,
    ): ExerciseState {
        val blanks =
            if (mode == ReaderMode.CLOZE) {
                lines.associate { it.index to it.blanks(levels) }.filterValues { it.isNotEmpty() }
            } else {
                emptyMap()
            }
        val indexes =
            when (mode) {
                ReaderMode.READ -> emptyList()
                ReaderMode.CLOZE -> blanks.keys.toList()
                ReaderMode.REWRITE ->
                    lines.filter { it.spokenWords().isNotEmpty() }.map { it.index }
            }
        val from = if (isActive) index else activeIndex
        return copy(
            mode = mode,
            index = indexes.firstOrNull { it >= from } ?: indexes.firstOrNull() ?: -1,
            lineIndexes = indexes,
            blanks = blanks,
        )
    }

    fun withClozeTurn(turn: ClozeTurn) = copy(clozeTurns = clozeTurns + (index to turn))

    fun withRewriteTurn(turn: RewriteTurn) = copy(rewriteTurns = rewriteTurns + (index to turn))
}
