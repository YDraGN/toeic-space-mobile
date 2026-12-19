package com.toeicspace.android.feature.exam.presentation.player

import com.toeicspace.android.feature.exam.domain.AnswerOption
import com.toeicspace.android.feature.exam.domain.Attempt
import com.toeicspace.android.feature.exam.domain.AttemptMode
import com.toeicspace.android.feature.exam.domain.AttemptPassage
import com.toeicspace.android.feature.exam.domain.AttemptQuestion
import com.toeicspace.android.feature.exam.domain.AttemptSource
import com.toeicspace.android.feature.exam.domain.AttemptSourceKind
import com.toeicspace.android.feature.exam.domain.AttemptStatus
import com.toeicspace.android.feature.exam.domain.PassageReveal
import com.toeicspace.android.feature.exam.domain.QuestionReveal
import com.toeicspace.android.feature.exam.domain.Reveal
import com.toeicspace.android.feature.exam.domain.ToeicParts

/** Sample attempt for @Preview only: one Part 2 question and a Part 7 email with two questions. */
internal fun previewAttempt(review: Boolean): Attempt {
    fun q(
        id: String,
        part: Int,
        order: Int,
        number: Int,
        text: String?,
        options: List<String>,
        answer: AnswerOption?,
        passageId: String? = null,
        flagged: Boolean = false,
    ) = AttemptQuestion(
        id = id,
        sourceQuestionId = "b$id",
        passageId = passageId,
        part = part,
        orderIndex = order,
        questionNumber = number,
        questionText = text,
        options = AnswerOption.entries.zip(options).toMap(),
        audioUrl = if (part <= 4) "https://example.test/audio.mp3" else null,
        imageUrl = null,
        userAnswer = answer,
        revision = 1,
        flagged = flagged,
        checked = review,
        timeSpentSeconds = 0,
    )
    return Attempt(
        id = "a1",
        mode = AttemptMode.FULL_TEST,
        status = if (review) AttemptStatus.COMPLETED else AttemptStatus.IN_PROGRESS,
        title = "ETS 2026 Test 1",
        source =
            AttemptSource(
                AttemptSourceKind.TEST,
                "t1",
                "ETS-2026-TEST-01",
                "ETS 2026 Test 1",
                null,
            ),
        parts = ToeicParts.ALL,
        deadlineMillis = null,
        timeLimitSeconds = 7200,
        serverOffsetMillis = 0,
        questions =
            listOf(
                q("q1", 2, 0, 7, null, listOf("", "", ""), AnswerOption.B),
                q(
                    "q2",
                    7,
                    1,
                    147,
                    "147. Why did Ms. Tran write the email?",
                    listOf(
                        "To confirm a booking",
                        "To cancel an order",
                        "To request a refund",
                        "To introduce a colleague",
                    ),
                    AnswerOption.A,
                    passageId = "p1",
                ),
                q(
                    "q3",
                    7,
                    2,
                    148,
                    "148. What is attached to the email?",
                    listOf("A floor plan", "An invoice", "A contract", "A menu"),
                    null,
                    passageId = "p1",
                    flagged = true,
                ),
            ),
        passages =
            listOf(
                AttemptPassage(
                    id = "p1",
                    part = 7,
                    passageType = "email",
                    title = null,
                    content =
                        "<p><b>To:</b> Hotel Reservations<br><b>From:</b> Linh Tran</p>" +
                            "<p>I am writing to confirm my booking of two rooms " +
                            "from 12 to 15 March. " +
                            "Please find the signed invoice attached.</p>",
                    audioUrl = null,
                    imageUrl = null,
                    orderIndex = 0,
                ),
            ),
        reveal =
            if (review) {
                Reveal(
                    questions =
                        listOf(
                            QuestionReveal(
                                "q1",
                                AnswerOption.C,
                                AnswerOption.B,
                                false,
                                "Câu hỏi về thời gian → trả lời bằng mốc giờ.",
                                "Script<hr/>Bản dịch",
                            ),
                            QuestionReveal(
                                "q2",
                                AnswerOption.A,
                                AnswerOption.A,
                                true,
                                "**Confirm my booking** ở câu đầu email.",
                                null,
                            ),
                            QuestionReveal(
                                "q3",
                                AnswerOption.B,
                                null,
                                null,
                                "Câu cuối: *signed invoice attached*.",
                                null,
                            ),
                        ),
                    passages =
                        listOf(
                            PassageReveal("p1", null, "Tôi viết thư để xác nhận đặt hai phòng…"),
                        ),
                )
            } else {
                Reveal()
            },
    )
}
