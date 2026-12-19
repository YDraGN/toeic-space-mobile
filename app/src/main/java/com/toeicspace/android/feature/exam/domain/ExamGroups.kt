package com.toeicspace.android.feature.exam.domain

/**
 * Attempt → ordered screens of the exam paper (port of the web `attemptGroups.ts`). A group is a
 * passage with its questions (Parts 3/4/6/7) or one standalone question (Parts 1/2/5). Pure.
 */
data class GroupQuestion(
    val id: String,
    val part: Int,
    /** Number shown to the learner: the source number, or 1..N when numbers repeat. */
    val number: Int,
    /** Prompt without a leading "N." prefix; empty for Parts 1–2 (the prompt is audio). */
    val text: String,
    val options: List<Pair<AnswerOption, String>>,
    val audioUrl: String?,
    val imageUrls: List<String>,
    val userAnswer: AnswerOption?,
    val revision: Long,
    val flagged: Boolean,
    val checked: Boolean,
    val reveal: QuestionReveal?,
) {
    val isAnswered: Boolean get() = userAnswer != null
}

data class QuestionGroup(
    /** "p_<passageId>" or "q_<questionId>". */
    val id: String,
    val passageId: String?,
    val part: Int,
    val title: String,
    /** English passage content (Part 6/7; Part 3/4 script only once revealed). */
    val content: String?,
    /** Vietnamese translation, once revealed. */
    val translation: String?,
    val audioUrl: String?,
    val imageUrls: List<String>,
    val questions: List<GroupQuestion>,
) {
    val firstNumber: Int get() = questions.minOf { it.number }
    val lastNumber: Int get() = questions.maxOf { it.number }
    val isListening: Boolean get() = ToeicParts.isListening(part)
}

private val ImageSplit = Regex("<\\s*image_split\\s*/?\\s*>", RegexOption.IGNORE_CASE)
private val TranslationSplit = Regex("<\\s*translation_split\\s*/?\\s*>", RegexOption.IGNORE_CASE)

/** Media fields may join several URLs with `<image_split>`. */
fun splitMedia(value: String?): List<String> =
    value
        .orEmpty()
        .split(ImageSplit)
        .map(String::trim)
        .filter(String::isNotEmpty)

/** `english<translation_split>vietnamese` → the two halves (blank → null). */
fun splitTranslation(value: String?): Pair<String?, String?> {
    val parts = value.orEmpty().split(TranslationSplit)
    val english = parts.first().trim().ifEmpty { null }
    val translation =
        parts
            .drop(1)
            .joinToString(" ")
            .trim()
            .ifEmpty { null }
    return english to translation
}

/** Drops a leading "(A)" or "A." from imported option text. */
fun cleanOption(
    text: String?,
    key: AnswerOption,
): String {
    val value = text.orEmpty().trim()
    return when {
        value.startsWith("(${key.name})") -> value.drop(3).trim()
        value.startsWith("${key.name}.") -> value.drop(2).trim()
        else -> value
    }
}

/** Drops a leading "101." from imported question text. */
fun cleanQuestionText(
    text: String?,
    number: Int?,
): String {
    val value = text.orEmpty().trim()
    val prefix = number?.let { "$it." }
    return if (prefix != null &&
        value.startsWith(prefix)
    ) {
        value.drop(prefix.length).trim()
    } else {
        value
    }
}

/** Source numbers when each question has a unique one, otherwise 1..N in attempt order. */
fun displayNumbers(questions: List<AttemptQuestion>): Map<String, Int> {
    val ordered = questions.sortedBy { it.orderIndex }
    val numbers = ordered.map { it.questionNumber }
    val unique = numbers.all { it != null } && numbers.toSet().size == numbers.size
    return ordered
        .mapIndexed { index, q -> q.id to if (unique) q.questionNumber!! else index + 1 }
        .toMap()
}

private fun groupNoun(part: Int) =
    when (part) {
        3 -> "conversation"
        4 -> "talk"
        else -> "text"
    }

/** "Questions 32-34 refer to the following conversation." */
fun generatedGroupTitle(
    part: Int,
    first: Int,
    last: Int,
): String =
    if (first == last) {
        "Question $first refers to the following ${groupNoun(part)}."
    } else {
        "Questions $first-$last refer to the following ${groupNoun(part)}."
    }

/**
 * Ordered groups of [attempt]. Questions follow `orderIndex`; consecutive questions sharing a
 * passage form one group (A–B–A keeps three groups so the order never changes). The attempt's
 * reveal is merged in.
 */
fun buildAttemptGroups(attempt: Attempt): List<QuestionGroup> {
    val numbers = displayNumbers(attempt.questions)
    val passages = attempt.passages.associateBy { it.id }
    val reveals = attempt.reveal.questions.associateBy { it.questionId }
    val passageReveals = attempt.reveal.passages.associateBy { it.id }
    val groups = mutableListOf<QuestionGroup>()
    var pending = mutableListOf<GroupQuestion>()
    var pendingPassage: String? = null

    fun flush() {
        if (pending.isEmpty()) return
        val passage = pendingPassage?.let(passages::get)
        groups += buildGroup(pending, passage, passage?.let { passageReveals[it.id] })
        pending = mutableListOf()
    }

    for (q in attempt.questions.sortedBy { it.orderIndex }) {
        val question = q.toGroupQuestion(numbers[q.id] ?: (q.orderIndex + 1), reveals[q.id])
        val passageId = q.passageId?.takeIf(passages::containsKey)
        if (passageId == null || passageId != pendingPassage) flush()
        pendingPassage = passageId
        pending += question
        if (passageId == null) flush()
    }
    flush()
    return groups
}

private fun AttemptQuestion.toGroupQuestion(
    number: Int,
    reveal: QuestionReveal?,
) = GroupQuestion(
    id = id,
    part = part,
    number = number,
    text = if (part <= 2) "" else cleanQuestionText(questionText, questionNumber),
    options = ToeicParts.optionsOf(part).map { key -> key to cleanOption(options[key], key) },
    audioUrl = audioUrl,
    imageUrls = splitMedia(imageUrl),
    userAnswer = userAnswer,
    revision = revision,
    flagged = flagged,
    checked = checked,
    reveal = reveal,
)

private fun buildGroup(
    questions: List<GroupQuestion>,
    passage: AttemptPassage?,
    passageReveal: PassageReveal?,
): QuestionGroup {
    val first = questions.first()
    val part = passage?.part ?: first.part
    val (content, inlineTranslation) = splitTranslation(passageReveal?.content ?: passage?.content)
    val passageImages = splitMedia(passage?.imageUrl)
    val firstNumber = questions.minOf { it.number }
    val lastNumber = questions.maxOf { it.number }
    return QuestionGroup(
        id = passage?.let { "p_${it.id}" } ?: "q_${first.id}",
        passageId = passage?.id,
        part = part,
        title =
            passage?.title?.trim()?.ifEmpty { null }
                ?: if (passage != null) generatedGroupTitle(part, firstNumber, lastNumber) else "",
        content = content,
        translation = passageReveal?.translation?.trim()?.ifEmpty { null } ?: inlineTranslation,
        audioUrl = passage?.audioUrl ?: questions.firstNotNullOfOrNull { it.audioUrl },
        imageUrls =
            when {
                passageImages.isNotEmpty() -> passageImages
                passage != null -> emptyList()
                else -> first.imageUrls
            },
        questions = questions,
    )
}

/** Navigator state of one question number. */
enum class QuestionMark { CURRENT, ANSWERED, FLAGGED, UNANSWERED, CORRECT, WRONG, SKIPPED }

/** What the navigator cell of [question] shows; review marks win over answered/flagged. */
fun markOf(
    question: GroupQuestion,
    isCurrent: Boolean,
): QuestionMark {
    val reveal = question.reveal
    return when {
        reveal != null && reveal.isCorrect == true -> QuestionMark.CORRECT
        reveal != null && reveal.isCorrect == false -> QuestionMark.WRONG
        reveal != null -> QuestionMark.SKIPPED
        isCurrent -> QuestionMark.CURRENT
        question.flagged -> QuestionMark.FLAGGED
        question.isAnswered -> QuestionMark.ANSWERED
        else -> QuestionMark.UNANSWERED
    }
}

/** Counts for the submit confirmation. */
data class PaperCounts(
    val total: Int,
    val answered: Int,
    val flagged: Int,
) {
    val unanswered: Int get() = total - answered
}

fun List<QuestionGroup>.counts(): PaperCounts {
    val questions = flatMap { it.questions }
    return PaperCounts(
        total = questions.size,
        answered = questions.count { it.isAnswered },
        flagged = questions.count { it.flagged },
    )
}

// ---- Card progress on the practice home ----

enum class ProgressState { TODO, DOING, DONE }

data class ItemProgress(
    val state: ProgressState,
    /** 0..100 */
    val percent: Int,
)

/** Progress of a test card (absent = never touched). */
fun TestProgress?.toItemProgress(): ItemProgress =
    when {
        this == null -> ItemProgress(ProgressState.TODO, 0)
        status == TestProgressStatus.IN_PROGRESS || activeAttemptId != null ->
            ItemProgress(ProgressState.DOING, percentOf(answeredCount, totalQuestions))
        status == TestProgressStatus.COMPLETED || completedCount > 0 ->
            ItemProgress(ProgressState.DONE, PERCENT_FULL)
        else -> ItemProgress(ProgressState.TODO, 0)
    }

/** Progress of a practice set card: distinct questions answered at least once. */
fun SetProgress?.toItemProgress(questionCount: Int): ItemProgress {
    val total = this?.totalQuestions?.takeIf { it > 0 } ?: questionCount
    val answered = (this?.answeredQuestions ?: 0).coerceAtMost(total)
    return when {
        total > 0 && answered >= total -> ItemProgress(ProgressState.DONE, PERCENT_FULL)
        answered > 0 || this?.activeAttemptId != null ->
            ItemProgress(ProgressState.DOING, percentOf(answered, total))
        else -> ItemProgress(ProgressState.TODO, 0)
    }
}

private const val PERCENT_FULL = 100

/** "ETS-2026-TEST-07" → "Test 07"; the title when the code has no trailing number. */
fun testLabel(test: ToeicTest): String {
    val number =
        Regex("(\\d+)\\s*$").find(test.code)?.groupValues?.get(1)
            ?: Regex("(\\d+)\\s*$").find(test.title)?.groupValues?.get(1)
    return number?.let { "Test ${it.padStart(2, '0')}" } ?: test.title
}

/** Tests grouped by category (series), tests sorted by code; uncategorised last. */
fun groupTestsBySeries(
    tests: List<ToeicTest>,
    otherLabel: String,
): List<Pair<String, List<ToeicTest>>> =
    tests
        .groupBy { it.category?.trim()?.ifEmpty { null } ?: otherLabel }
        .entries
        .sortedWith(compareBy({ it.key == otherLabel }, { it.key }))
        .map { (key, items) -> key to items.sortedWith(compareBy(NaturalOrder) { it.code }) }

/** Compares strings with their digit runs as numbers ("Test 2" < "Test 10"). */
private object NaturalOrder : Comparator<String> {
    private val chunks = Regex("\\d+|\\D+")

    override fun compare(
        a: String,
        b: String,
    ): Int {
        val left = chunks.findAll(a).map { it.value }.toList()
        val right = chunks.findAll(b).map { it.value }.toList()
        for (i in 0 until minOf(left.size, right.size)) {
            val l = left[i]
            val r = right[i]
            val result =
                if (l.first().isDigit() && r.first().isDigit()) {
                    l.toBigInteger().compareTo(r.toBigInteger())
                } else {
                    l.compareTo(r)
                }
            if (result != 0) return result
        }
        return left.size - right.size
    }
}

/** Sets of a part in display order: level sets, then drills, then topics. */
fun List<PracticeSet>.inDisplayOrder(): List<PracticeSet> =
    sortedWith(
        compareBy<PracticeSet>(
            {
                when (it.kind) {
                    PracticeSetKind.LEVEL -> 0
                    PracticeSetKind.PART_DRILL -> 1
                    PracticeSetKind.TOPIC -> 2
                }
            },
            { it.level ?: Int.MAX_VALUE },
            { it.orderIndex },
            { it.code },
        ),
    )
