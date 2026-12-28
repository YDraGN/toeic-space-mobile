package com.toeicspace.android.feature.grammar.domain

/*
 * Content of the grammar roadmap as the Content service serves it (toeic-space-be docs/grammar.md):
 * theory, words and questions of a topic, and the stage tests. Answers stay on the server; they only
 * come back through a reveal.
 */

/** Parts of a topic, in roadmap order. [apiValue] is what `position` and `complete` expect. */
enum class LessonPart(
    val apiValue: String,
) {
    THEORY("theory"),
    VOCAB("vocab"),
    EXERCISES("exercises"),
    ;

    companion object {
        fun fromApi(value: String?): LessonPart =
            entries.firstOrNull { it.apiValue == value } ?: THEORY
    }
}

data class GrammarTopicContent(
    /** "04". */
    val key: String,
    val number: Int,
    val stage: String,
    val title: String,
    val knowledge: GrammarKnowledge,
    val vocab: List<GrammarWord>,
    /** One quick check per knowledge unit, in unit order. */
    val quickChecks: List<GrammarBlock>,
    val miniTest: GrammarBlock,
)

data class GrammarKnowledge(
    val goals: List<String>,
    val units: List<KnowledgeUnit>,
    val summary: List<String>,
)

/** A unit ("CĐ04.1") or a sub-unit ("CĐ04.1.2") of a topic's theory. */
data class KnowledgeUnit(
    val code: String,
    val number: String,
    val title: String,
    val mainIdea: String,
    val signals: List<String> = emptyList(),
    val formula: String? = null,
    val examples: List<KnowledgeExample> = emptyList(),
    val traps: List<KnowledgeTrap> = emptyList(),
    val diagram: GrammarDiagram? = null,
    /** Oysteic's tip. */
    val tip: String? = null,
    val recall: KnowledgeRecall? = null,
    val subItems: List<KnowledgeUnit> = emptyList(),
)

data class KnowledgeExample(
    val sentence: String,
    val translation: String,
    /** Phrase of [sentence] to highlight. */
    val label: String,
    val caption: String? = null,
)

/** "Bẫy TOEIC" teaching block. */
data class KnowledgeTrap(
    val trap: String,
    val why: String,
    val avoid: String,
    val part: String? = null,
)

/** "Nhắc lại" link to older units. */
data class KnowledgeRecall(
    val codes: List<String>,
    val note: String,
)

/**
 * Colour role of a diagram box, as in the source PDF: the main idea, the slot a question asks
 * about, a trap, and plain context.
 */
enum class DiagramTone {
    MAIN,
    FOCUS,
    TRAP,
    SOFT,
    ;

    companion object {
        fun fromApi(value: String?): DiagramTone =
            when (value) {
                "moss" -> MAIN
                "lime" -> FOCUS
                "gold" -> TRAP
                else -> SOFT
            }
    }
}

/** One box of a diagram. */
data class DiagramBox(
    val text: String,
    val tone: DiagramTone,
    /** Small caption above the box: "S", "V", a part of speech. */
    val label: String? = null,
    /** Example or note under the box. */
    val note: String? = null,
    val optional: Boolean = false,
    val highlight: Boolean = false,
)

/**
 * The ten diagram kinds of the web reduced to four drawings that read well on a phone: boxes in a
 * row (slot, formula, layers), a root with branches (branch, family), a table (compare, matrix)
 * and a list of steps (decision, ladder, timeline).
 */
sealed interface GrammarDiagram {
    val title: String
    val memoryHook: String

    data class Sequence(
        override val title: String,
        override val memoryHook: String,
        val boxes: List<DiagramBox>,
        /** Word written before each box ("+", "and"); null for none. Same size as [boxes]. */
        val joiners: List<String?>,
        val fullSentence: String? = null,
    ) : GrammarDiagram

    data class Tree(
        override val title: String,
        override val memoryHook: String,
        val root: DiagramBox,
        val branches: List<DiagramBranch>,
    ) : GrammarDiagram

    data class Table(
        override val title: String,
        override val memoryHook: String,
        val corner: String?,
        val columns: List<DiagramBox>,
        val rows: List<DiagramRow>,
        val caption: String? = null,
    ) : GrammarDiagram

    data class Steps(
        override val title: String,
        override val memoryHook: String,
        val steps: List<DiagramStep>,
        val topLabel: String? = null,
        val bottomLabel: String? = null,
    ) : GrammarDiagram
}

data class DiagramBranch(
    val box: DiagramBox,
    val children: List<DiagramBox> = emptyList(),
)

data class DiagramRow(
    val label: DiagramBox,
    val cells: List<String>,
)

data class DiagramStep(
    val box: DiagramBox,
    /** Decision diagrams: where "yes" and "no" lead. */
    val yes: String? = null,
    val no: String? = null,
)

/** A word of a topic's vocabulary part. */
data class GrammarWord(
    val id: String,
    val word: String,
    val ipa: String,
    /** Raw part of speech key: n, v, adj, adv, prep, conj, pron, det, phrase. */
    val partOfSpeech: String,
    val countability: String? = null,
    val meaning: String,
    val collocations: List<String> = emptyList(),
    val example: String? = null,
    val exampleTranslation: String? = null,
    val wordFamily: List<String> = emptyList(),
    val trapNote: String? = null,
    /** Taught first in an earlier topic. */
    val isReview: Boolean = false,
)

/** A block of questions graded together: a unit's quick check, the mini test or a stage test. */
data class GrammarBlock(
    /** `qc-<unit>`, `mt` or `stage`. */
    val key: String,
    val questions: List<GrammarQuestion>,
    /** The unit a quick check belongs to, "CĐ04.1". */
    val unitCode: String? = null,
    val timeMinutes: Int? = null,
    val passMark: Int? = null,
) {
    /** Scored items: a Part 6 passage counts once per blank. */
    val total: Int get() = questions.sumOf { it.scoredIds.size }

    val isQuickCheck: Boolean get() = key.startsWith(QUICK_CHECK_PREFIX)

    companion object {
        const val QUICK_CHECK_PREFIX = "qc-"
        const val MINI_TEST = "mt"
        const val STAGE = "stage"

        /** "CĐ04.1" → "qc-1", the block key of that unit's quick check. */
        fun quickCheckKey(unitCode: String): String =
            QUICK_CHECK_PREFIX + unitCode.substringAfterLast('.')
    }
}

/** How a question is answered. The ten web kinds; A–D questions of Part 5 share [CHOICE]. */
enum class QuestionKind {
    CHOICE,
    WORD_FORM,
    TRANSFORM,
    ERROR,
    ORDER,
    PARSE,
    MATCH,
    JUDGE,
    CLOZE,
    ;

    companion object {
        fun fromApi(value: String): QuestionKind? =
            when (value) {
                "mcq5", "pair990" -> CHOICE
                "wordform" -> WORD_FORM
                "transform" -> TRANSFORM
                "error" -> ERROR
                "order" -> ORDER
                "parse" -> PARSE
                "match" -> MATCH
                "judge" -> JUDGE
                "cloze6" -> CLOZE
                else -> null
            }
    }
}

data class Underline(
    val label: String,
    val text: String,
)

/** One gap of a Part 6 passage, graded on its own id. */
data class ClozeBlank(
    val id: String,
    val position: Int,
    val options: List<String>,
    /** Sentence insertion: the option is not written into the gap. */
    val isSentence: Boolean = false,
)

data class GrammarQuestion(
    val id: String,
    val kind: QuestionKind,
    val prompt: String,
    val unitCodes: List<String> = emptyList(),
    /** CHOICE: the A–D options. */
    val options: List<String> = emptyList(),
    /** WORD_FORM: the word in brackets. */
    val baseWord: String? = null,
    /** TRANSFORM: how the new sentence starts. */
    val hint: String? = null,
    /** ERROR: the four underlined parts. */
    val underlines: List<Underline> = emptyList(),
    /** ORDER: pieces to put in order. */
    val pieces: List<String> = emptyList(),
    /** PARSE: parts of the sentence to label. */
    val segments: List<String> = emptyList(),
    /** MATCH: items on the left and the right. */
    val left: List<String> = emptyList(),
    val right: List<String> = emptyList(),
    /** JUDGE: reasons (A)–(C). */
    val reasons: List<String> = emptyList(),
    /** CLOZE: the passage with `{{n}}` gaps and the gaps. */
    val passage: String? = null,
    val blanks: List<ClozeBlank> = emptyList(),
) {
    /** Ids the server scores: every gap of a passage, or the question itself. */
    val scoredIds: List<String>
        get() = if (kind == QuestionKind.CLOZE) blanks.map { it.id } else listOf(id)
}

data class GrammarStageTest(
    val stage: String,
    val title: String,
    val questionCount: Int,
    val timeMinutes: Int,
    val passMark: Int,
    val questions: List<GrammarQuestion>,
    val status: StageProgress,
) {
    val block: GrammarBlock
        get() =
            GrammarBlock(
                GrammarBlock.STAGE,
                questions,
                timeMinutes = timeMinutes,
                passMark = passMark,
            )
}

/** Shown after a correct answer. */
data class Explanation(
    val signal: String,
    val rule: String,
)

data class QuestionResult(
    val correct: Boolean,
    val explanation: Explanation? = null,
)

data class AttemptResult(
    /** Opaque: a number for signed-in learners, a signed `g.…` ticket for guests. */
    val attemptId: String,
    val results: Map<String, QuestionResult>,
    val score: Int,
    val total: Int,
    val passMark: Int?,
    val best: Int?,
    /** False for guests: graded, nothing stored. */
    val saved: Boolean,
    val lesson: LessonProgress? = null,
    val stage: StageProgress? = null,
)

data class AnswerResult(
    val correct: Boolean,
    val explanation: Explanation? = null,
    val saved: Boolean = false,
)

data class WhyWrong(
    val option: String,
    val reason: String,
)

/** The answer and the full explanation of a question. */
data class Reveal(
    val questionId: String,
    /** The answer flattened to text: "C", or one entry per part ("1-C", "S"). */
    val answer: List<String>,
    val signal: String? = null,
    val rule: String? = null,
    val whyWrong: List<WhyWrong> = emptyList(),
    val trap: String? = null,
    val quickNote: String? = null,
    val correction: String? = null,
    val acceptedAnswers: List<String> = emptyList(),
    val correctReason: String? = null,
)

/** Questions answered wrong whose latest answer is still wrong, grouped by unit ("Sổ lỗi"). */
data class MistakeGroup(
    val unitCode: String,
    val unitTitle: String,
    val topic: String,
    val questions: List<MistakeQuestion>,
)

data class MistakeQuestion(
    val questionId: String,
    val block: String,
    val wrongCount: Int,
    val topic: String?,
    val stage: String?,
)

/** A TOEIC trap the learner falls into most. */
data class TrapStat(
    val trapCode: String,
    val description: String,
    val unitCode: String,
    val wrongCount: Int,
    val questionCount: Int,
)

data class Fetched<out T>(
    val data: T,
    val fromCache: Boolean = false,
)
