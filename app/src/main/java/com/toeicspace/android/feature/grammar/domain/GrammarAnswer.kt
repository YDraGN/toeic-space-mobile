package com.toeicspace.android.feature.grammar.domain

import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put

/**
 * What the learner has entered for a question, per kind. [toApiValues] turns it into the `value`
 * the server grades (docs/grammar.md, "Grading"); nothing is graded on the device.
 */
sealed interface GrammarAnswer {
    /** CHOICE: "A".."D". */
    data class Choice(
        val letter: String,
    ) : GrammarAnswer

    /** WORD_FORM and TRANSFORM: typed text. */
    data class Typed(
        val text: String,
    ) : GrammarAnswer

    /** ERROR: the wrong underlined part and its fix. */
    data class ErrorFix(
        val label: String? = null,
        val correction: String = "",
    ) : GrammarAnswer

    /** ORDER: indexes of [GrammarQuestion.pieces] in the order picked. */
    data class Order(
        val indexes: List<Int>,
    ) : GrammarAnswer

    /** PARSE: a label per segment; MATCH: a right-hand letter per left item. Null = not set. */
    data class Slots(
        val values: List<String?>,
    ) : GrammarAnswer

    /** JUDGE: "correct" / "incorrect" and a reason letter. */
    data class Verdict(
        val verdict: String? = null,
        val reason: String? = null,
    ) : GrammarAnswer

    /** CLOZE: a letter per gap position. */
    data class Cloze(
        val picks: Map<Int, String>,
    ) : GrammarAnswer

    companion object {
        const val VERDICT_CORRECT = "correct"
        const val VERDICT_INCORRECT = "incorrect"
        val PARSE_LABELS = listOf("S", "V", "O", "C", "M", "LT")
        val LETTERS = listOf("A", "B", "C", "D", "E", "F", "G", "H")
    }
}

/** True when every scored part of [question] has an answer, so it can be checked or counted. */
fun GrammarAnswer?.isComplete(question: GrammarQuestion): Boolean =
    when (this) {
        null -> false
        is GrammarAnswer.Choice -> letter.isNotBlank()
        is GrammarAnswer.Typed -> text.isNotBlank()
        is GrammarAnswer.ErrorFix -> !label.isNullOrBlank()
        is GrammarAnswer.Order -> indexes.isNotEmpty()
        is GrammarAnswer.Slots -> {
            val size =
                if (question.kind ==
                    QuestionKind.PARSE
                ) {
                    question.segments.size
                } else {
                    question.left.size
                }
            values.size == size && values.all { !it.isNullOrBlank() }
        }
        is GrammarAnswer.Verdict -> !verdict.isNullOrBlank() && !reason.isNullOrBlank()
        is GrammarAnswer.Cloze -> question.blanks.all { !picks[it.position].isNullOrBlank() }
    }

/**
 * `{scoredId: value}` for the server. A passage gives one value per answered gap; an unfinished
 * single answer gives nothing, because a blank never counts as answered.
 */
fun GrammarAnswer?.toApiValues(question: GrammarQuestion): Map<String, JsonElement> {
    val answer = this ?: return emptyMap()
    if (answer is GrammarAnswer.Cloze) {
        return question.blanks
            .mapNotNull { blank ->
                answer.picks[blank.position]?.takeIf { it.isNotBlank() }?.let {
                    blank.id to
                        JsonPrimitive(it)
                }
            }.toMap()
    }
    if (!answer.isComplete(question)) return emptyMap()
    val value: JsonElement =
        when (answer) {
            is GrammarAnswer.Choice -> JsonPrimitive(answer.letter)
            is GrammarAnswer.Typed -> JsonPrimitive(answer.text.trim())
            is GrammarAnswer.ErrorFix ->
                buildJsonObject {
                    put("part", answer.label)
                    put("correction", answer.correction.trim())
                }
            is GrammarAnswer.Order -> JsonArray(answer.indexes.map { JsonPrimitive(it) })
            is GrammarAnswer.Slots -> JsonArray(answer.values.map { JsonPrimitive(it) })
            is GrammarAnswer.Verdict ->
                buildJsonObject {
                    put("verdict", answer.verdict)
                    put("reason", answer.reason)
                }
            // Passages returned above, gap by gap.
            is GrammarAnswer.Cloze -> return emptyMap()
        }
    return mapOf(question.id to value)
}
