package com.toeicspace.android.testing

import com.toeicspace.android.core.common.AppError
import com.toeicspace.android.core.common.AppResult
import com.toeicspace.android.feature.grammar.data.local.GrammarLocalStore
import com.toeicspace.android.feature.grammar.domain.AnswerResult
import com.toeicspace.android.feature.grammar.domain.AttemptResult
import com.toeicspace.android.feature.grammar.domain.Fetched
import com.toeicspace.android.feature.grammar.domain.GrammarBlock
import com.toeicspace.android.feature.grammar.domain.GrammarKnowledge
import com.toeicspace.android.feature.grammar.domain.GrammarProgress
import com.toeicspace.android.feature.grammar.domain.GrammarQuestion
import com.toeicspace.android.feature.grammar.domain.GrammarRepository
import com.toeicspace.android.feature.grammar.domain.GrammarStageTest
import com.toeicspace.android.feature.grammar.domain.GrammarTopicContent
import com.toeicspace.android.feature.grammar.domain.KnowledgeUnit
import com.toeicspace.android.feature.grammar.domain.LessonPart
import com.toeicspace.android.feature.grammar.domain.LessonProgress
import com.toeicspace.android.feature.grammar.domain.MistakeGroup
import com.toeicspace.android.feature.grammar.domain.QuestionKind
import com.toeicspace.android.feature.grammar.domain.QuestionResult
import com.toeicspace.android.feature.grammar.domain.Reveal
import com.toeicspace.android.feature.grammar.domain.StageProgress
import com.toeicspace.android.feature.grammar.domain.StudyPosition
import com.toeicspace.android.feature.grammar.domain.TrapStat
import com.toeicspace.android.feature.grammar.domain.topicKey
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonPrimitive

fun choice(
    id: String,
    vararg options: String,
) = GrammarQuestion(
    id = id,
    kind = QuestionKind.CHOICE,
    prompt = "Q $id -------",
    options = options.toList(),
)

/** Topic 1 with one quick check of two questions and a mini test of two questions. */
fun testTopic(): GrammarTopicContent =
    GrammarTopicContent(
        key = "01",
        number = 1,
        stage = "01",
        title = "Cấu trúc câu",
        knowledge =
            GrammarKnowledge(
                goals = emptyList(),
                units =
                    listOf(
                        KnowledgeUnit(
                            code = "CĐ01.1",
                            number = "1",
                            title = "Thành phần của câu",
                            mainIdea = "",
                        ),
                    ),
                summary = emptyList(),
            ),
        vocab = emptyList(),
        quickChecks =
            listOf(
                GrammarBlock(
                    key = "qc-1",
                    questions =
                        listOf(
                            choice("q1", "a", "b", "c", "d"),
                            choice("q2", "a", "b", "c", "d"),
                        ),
                    unitCode = "CĐ01.1",
                ),
            ),
        miniTest =
            GrammarBlock(
                key = "mt",
                questions =
                    listOf(
                        choice("m1", "a", "b", "c", "d"),
                        choice("m2", "a", "b", "c", "d"),
                    ),
                timeMinutes = 15,
                passMark = 2,
            ),
    )

class FakeGrammarRepository : GrammarRepository {
    private val state = MutableStateFlow(GrammarProgress())
    override val progress: StateFlow<GrammarProgress> = state

    var topicResult: AppResult<Fetched<GrammarTopicContent>> =
        AppResult.Success(
            Fetched(testTopic()),
        )
    var stageResult: AppResult<GrammarStageTest> =
        AppResult.Success(
            GrammarStageTest(
                stage = "01",
                title = "Checkpoint 250+",
                questionCount = 1,
                timeMinutes = 40,
                passMark = 1,
                questions = listOf(choice("s1", "a", "b", "c", "d")),
                status = StageProgress(unlocked = true, total = 1, passMark = 1),
            ),
        )
    var mistakesResult: AppResult<List<MistakeGroup>> = AppResult.Success(emptyList())
    var trapsResult: AppResult<List<TrapStat>> = AppResult.Success(emptyList())
    var confirmResult: AppResult<Unit> = AppResult.Success(Unit)

    /** Correct letter per scored id for answer / retry; anything else is wrong. */
    var correctLetters: Map<String, String> = emptyMap()
    var submitFailure: AppError? = null

    val refreshCalls = mutableListOf<Boolean>()
    val positions = mutableListOf<Pair<Int, LessonPart>>()
    val confirmed = mutableListOf<Pair<Int, LessonPart>>()
    val answered = mutableListOf<Pair<String, JsonElement>>()
    val retried = mutableListOf<Triple<String, String, JsonElement>>()
    val submitted = mutableListOf<Pair<String, Map<String, JsonElement>>>()
    val revealed = mutableListOf<String>()

    fun setProgress(progress: GrammarProgress) {
        state.value = progress
    }

    override suspend fun refreshProgress(signedIn: Boolean): AppResult<Unit> {
        refreshCalls += signedIn
        state.value = state.value.copy(isLoaded = true, isSignedIn = signedIn)
        return AppResult.Success(Unit)
    }

    override suspend fun getTopic(number: Int) = topicResult

    override suspend fun getStageTest(stage: String) = stageResult

    private fun grade(
        id: String,
        value: JsonElement,
    ): Boolean = (value as? JsonPrimitive)?.content == correctLetters[id]

    private fun attempt(answers: Map<String, JsonElement>): AppResult<AttemptResult> {
        submitFailure?.let { return AppResult.Failure(it) }
        val results = answers.mapValues { (id, v) -> QuestionResult(grade(id, v)) }
        return AppResult.Success(
            AttemptResult(
                attemptId = "42",
                results = results,
                score = results.values.count { it.correct },
                total = 2,
                passMark = 2,
                best = null,
                saved = true,
            ),
        )
    }

    override suspend fun submitTopicBlock(
        topic: Int,
        blockKey: String,
        answers: Map<String, JsonElement>,
    ): AppResult<AttemptResult> {
        submitted += blockKey to answers
        return attempt(answers)
    }

    override suspend fun submitStageTest(
        stage: String,
        answers: Map<String, JsonElement>,
    ): AppResult<AttemptResult> {
        submitted += "stage-$stage" to answers
        return attempt(answers)
    }

    override suspend fun retryAnswer(
        attemptId: String,
        questionId: String,
        value: JsonElement,
    ): AppResult<AnswerResult> {
        retried += Triple(attemptId, questionId, value)
        return AppResult.Success(AnswerResult(grade(questionId, value), saved = true))
    }

    override suspend fun revealInAttempt(
        attemptId: String,
        questionId: String,
    ): AppResult<Reveal> = revealQuestion(questionId)

    override suspend fun answerQuestion(
        questionId: String,
        value: JsonElement,
    ): AppResult<AnswerResult> {
        answered += questionId to value
        return AppResult.Success(AnswerResult(grade(questionId, value)))
    }

    override suspend fun revealQuestion(questionId: String): AppResult<Reveal> {
        revealed += questionId
        return AppResult.Success(Reveal(questionId, listOfNotNull(correctLetters[questionId])))
    }

    override suspend fun confirmPart(
        topic: Int,
        part: LessonPart,
    ): AppResult<Unit> {
        confirmed += topic to part
        if (confirmResult is AppResult.Success) {
            val lesson = state.value.lesson(topic) ?: LessonProgress()
            val next =
                if (part ==
                    LessonPart.THEORY
                ) {
                    lesson.copy(theoryDone = true)
                } else {
                    lesson.copy(vocabDone = true)
                }
            state.value =
                state.value.copy(lessons = state.value.lessons + (topicKey(topic) to next))
        }
        return confirmResult
    }

    override suspend fun rememberPosition(
        topic: Int,
        part: LessonPart,
    ) {
        positions += topic to part
        state.value = state.value.copy(current = StudyPosition(topicKey(topic), part.apiValue))
    }

    override suspend fun getMistakes() = mistakesResult

    override suspend fun getTraps() = trapsResult

    override suspend fun getKnownWords(topic: Int): AppResult<Set<String>> =
        AppResult.Success(emptySet())

    override suspend fun setKnownWord(
        topic: Int,
        word: String,
        known: Boolean,
    ): AppResult<Unit> = AppResult.Success(Unit)
}

class InMemoryGrammarLocalStore : GrammarLocalStore {
    val values = mutableMapOf<String, String>()

    override suspend fun read(key: String): String? = values[key]

    override suspend fun write(
        key: String,
        value: String,
    ) {
        values[key] = value
    }
}
