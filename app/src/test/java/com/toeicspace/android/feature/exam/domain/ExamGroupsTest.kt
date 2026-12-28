package com.toeicspace.android.feature.exam.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class ExamGroupsTest {
    @Test
    fun `consecutive questions of a passage form one group, standalone ones their own`() {
        val groups = buildAttemptGroups(testAttempt())

        assertEquals(listOf("q_q1", "p_p1", "q_q4"), groups.map { it.id })
        val passage = groups[1]
        assertEquals(listOf(147, 148), passage.questions.map { it.number })
        assertEquals("Questions 147-148 refer to the following text.", passage.title)
        assertEquals("<p>Hello</p>", passage.content)
        assertNull(passage.translation)
        assertEquals(listOf("img1", "img2"), passage.imageUrls)
    }

    @Test
    fun `part 2 has three cleaned options and no prompt text`() {
        val q = buildAttemptGroups(testAttempt()).first().questions.single()

        assertEquals("", q.text)
        assertEquals(
            listOf(AnswerOption.A, AnswerOption.B, AnswerOption.C),
            q.options.map { it.first },
        )
        assertEquals("Yes", q.options.first().second)
    }

    @Test
    fun `question text loses its number prefix`() {
        val q = buildAttemptGroups(testAttempt())[1].questions.first()
        assertEquals("What is it?", q.text)
    }

    @Test
    fun `repeated source numbers fall back to 1 to N`() {
        val base = testAttempt()
        val attempt = base.copy(questions = base.questions.map { it.copy(questionNumber = 5) })

        assertEquals(
            listOf(
                1,
                2,
                3,
                4,
            ),
            buildAttemptGroups(attempt).flatMap { g ->
                g.questions.map {
                    it.number
                }
            },
        )
    }

    @Test
    fun `questions of one passage stay one group whatever their order inside it`() {
        val base = testAttempt()
        val questions = base.questions.map { moveToPassage(it, "q4") }
        // q1 (standalone), q2, q3, q4 (p1) → q1, p1
        assertEquals(2, buildAttemptGroups(base.copy(questions = questions)).size)
        val moved = questions.map { if (it.id == "q2") it.copy(orderIndex = 10) else it }
        // q1, q3, q4, q2 (all p1) stay one passage group because they are consecutive.
        assertEquals(
            listOf("q_q1", "p_p1"),
            buildAttemptGroups(base.copy(questions = moved)).map { it.id },
        )
    }

    private fun moveToPassage(
        question: AttemptQuestion,
        id: String,
    ) = if (question.id == id) question.copy(passageId = "p1") else question

    @Test
    fun `reveal rows are merged with the passage translation`() {
        val attempt =
            testAttempt().copy(
                reveal =
                    Reveal(
                        questions =
                            listOf(
                                QuestionReveal(
                                    "q2",
                                    AnswerOption.A,
                                    AnswerOption.B,
                                    false,
                                    "why",
                                    null,
                                ),
                            ),
                        passages =
                            listOf(
                                PassageReveal(
                                    "p1",
                                    "<p>Hello</p><translation_split>Xin chào",
                                    null,
                                ),
                            ),
                    ),
            )

        val passage = buildAttemptGroups(attempt)[1]

        assertEquals("<p>Hello</p>", passage.content)
        assertEquals("Xin chào", passage.translation)
        assertEquals(QuestionMark.WRONG, markOf(passage.questions.first(), isCurrent = true))
        assertEquals(QuestionMark.FLAGGED, markOf(passage.questions.last(), isCurrent = false))
    }

    @Test
    fun `navigator marks follow current, flag and answer`() {
        val groups = buildAttemptGroups(testAttempt())
        val answered = groups.first().questions.single()
        assertEquals(QuestionMark.ANSWERED, markOf(answered, isCurrent = false))
        assertEquals(QuestionMark.CURRENT, markOf(answered, isCurrent = true))
        assertEquals(
            QuestionMark.UNANSWERED,
            markOf(groups.last().questions.single(), isCurrent = false),
        )
    }

    @Test
    fun `paper counts for the submit dialog`() {
        val counts = buildAttemptGroups(testAttempt()).counts()
        assertEquals(PaperCounts(total = 4, answered = 1, flagged = 1), counts)
        assertEquals(3, counts.unanswered)
    }

    @Test
    fun `reveal plus replaces rows with the same id`() {
        val first =
            Reveal(questions = listOf(QuestionReveal("q1", AnswerOption.A, null, null, null, null)))
        val second =
            Reveal(
                questions =
                    listOf(
                        QuestionReveal("q1", AnswerOption.B, AnswerOption.B, true, null, null),
                    ),
            )
        assertEquals(AnswerOption.B, (first + second).questions.single().correctAnswer)
    }

    @Test
    fun `media and translation splitting`() {
        assertEquals(listOf("a", "b"), splitMedia(" a <image_split> b "))
        assertEquals(emptyList<String>(), splitMedia(null))
        assertEquals("en" to "vi", splitTranslation("en<translation_split>vi"))
        assertEquals("en" to null, splitTranslation("en"))
    }

    @Test
    fun `test and set progress cards`() {
        assertEquals(ItemProgress(ProgressState.TODO, 0), (null as TestProgress?).toItemProgress())
        val doing =
            TestProgress(
                "t1",
                TestProgressStatus.IN_PROGRESS,
                "a1",
                AttemptMode.FULL_TEST,
                50,
                200,
                0,
                null,
                null,
            )
        assertEquals(ItemProgress(ProgressState.DOING, 25), doing.toItemProgress())
        val done =
            doing.copy(
                status = TestProgressStatus.COMPLETED,
                activeAttemptId = null,
                completedCount = 1,
            )
        assertEquals(ProgressState.DONE, done.toItemProgress().state)

        val set = SetProgress("s1", totalQuestions = 20, answeredQuestions = 5, 3, 2, null)
        assertEquals(ItemProgress(ProgressState.DOING, 25), set.toItemProgress(20))
        assertEquals(ProgressState.DONE, set.copy(answeredQuestions = 20).toItemProgress(20).state)
        assertEquals(ProgressState.TODO, (null as SetProgress?).toItemProgress(10).state)
    }

    @Test
    fun `tests group by series in natural code order`() {
        fun test(
            code: String,
            category: String?,
        ) = ToeicTest(code, code, code, null, category, null, 200, 120)
        val series =
            groupTestsBySeries(
                listOf(
                    test("ETS-T10", "ETS"),
                    test("ETS-T2", "ETS"),
                    test("X-1", null),
                    test("A-1", "Alpha"),
                ),
                otherLabel = "Đề khác",
            )
        assertEquals(listOf("Alpha", "ETS", "Đề khác"), series.map { it.first })
        assertEquals(listOf("ETS-T2", "ETS-T10"), series[1].second.map { it.code })
        assertEquals("Test 10", testLabel(test("ETS-T10", "ETS")))
    }
}

/** Part 2 (answered), a Part 7 passage with two questions (one flagged), then Part 5. */
internal fun testAttempt(): Attempt =
    Attempt(
        id = "a1",
        mode = AttemptMode.FULL_TEST,
        status = AttemptStatus.IN_PROGRESS,
        title = "ETS 2026 Test 1",
        source = AttemptSource(AttemptSourceKind.TEST, "t1", "T1", "ETS 2026 Test 1", null),
        parts = ToeicParts.ALL,
        deadlineMillis = 7_200_000,
        timeLimitSeconds = 7200,
        serverOffsetMillis = 0,
        questions =
            listOf(
                question("q1", part = 2, order = 0, number = 7, answer = AnswerOption.B),
                question(
                    "q2",
                    part = 7,
                    order = 1,
                    number = 147,
                    passageId = "p1",
                    text = "147. What is it?",
                ),
                question("q3", part = 7, order = 2, number = 148, passageId = "p1", flagged = true),
                question("q4", part = 5, order = 3, number = 101, text = "She ------- late."),
            ),
        passages =
            listOf(
                AttemptPassage(
                    "p1",
                    7,
                    "email",
                    null,
                    "<p>Hello</p>",
                    null,
                    "img1<image_split>img2",
                    0,
                ),
            ),
        reveal = Reveal(),
    )

internal fun question(
    id: String,
    part: Int,
    order: Int,
    number: Int,
    passageId: String? = null,
    text: String? = null,
    answer: AnswerOption? = null,
    flagged: Boolean = false,
) = AttemptQuestion(
    id = id,
    sourceQuestionId = "b$id",
    passageId = passageId,
    part = part,
    orderIndex = order,
    questionNumber = number,
    questionText = text,
    options =
        mapOf(
            AnswerOption.A to "(A) Yes",
            AnswerOption.B to "(B) No",
            AnswerOption.C to "(C) Maybe",
            AnswerOption.D to "(D) Never",
        ),
    audioUrl = if (part <= 4) "audio-$id" else null,
    imageUrl = null,
    userAnswer = answer,
    revision = 1,
    flagged = flagged,
    checked = false,
    timeSpentSeconds = 0,
)
