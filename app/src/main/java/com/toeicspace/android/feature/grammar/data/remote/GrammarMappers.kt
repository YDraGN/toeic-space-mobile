package com.toeicspace.android.feature.grammar.data.remote

import com.toeicspace.android.feature.grammar.domain.AnswerResult
import com.toeicspace.android.feature.grammar.domain.AttemptResult
import com.toeicspace.android.feature.grammar.domain.ClozeBlank
import com.toeicspace.android.feature.grammar.domain.DiagramBox
import com.toeicspace.android.feature.grammar.domain.DiagramBranch
import com.toeicspace.android.feature.grammar.domain.DiagramRow
import com.toeicspace.android.feature.grammar.domain.DiagramStep
import com.toeicspace.android.feature.grammar.domain.DiagramTone
import com.toeicspace.android.feature.grammar.domain.Explanation
import com.toeicspace.android.feature.grammar.domain.GrammarBlock
import com.toeicspace.android.feature.grammar.domain.GrammarDiagram
import com.toeicspace.android.feature.grammar.domain.GrammarKnowledge
import com.toeicspace.android.feature.grammar.domain.GrammarProgress
import com.toeicspace.android.feature.grammar.domain.GrammarQuestion
import com.toeicspace.android.feature.grammar.domain.GrammarStageTest
import com.toeicspace.android.feature.grammar.domain.GrammarTopicContent
import com.toeicspace.android.feature.grammar.domain.GrammarWord
import com.toeicspace.android.feature.grammar.domain.KnowledgeExample
import com.toeicspace.android.feature.grammar.domain.KnowledgeRecall
import com.toeicspace.android.feature.grammar.domain.KnowledgeTrap
import com.toeicspace.android.feature.grammar.domain.KnowledgeUnit
import com.toeicspace.android.feature.grammar.domain.LessonProgress
import com.toeicspace.android.feature.grammar.domain.MistakeGroup
import com.toeicspace.android.feature.grammar.domain.MistakeQuestion
import com.toeicspace.android.feature.grammar.domain.QuestionKind
import com.toeicspace.android.feature.grammar.domain.QuestionResult
import com.toeicspace.android.feature.grammar.domain.Reveal
import com.toeicspace.android.feature.grammar.domain.ScorePair
import com.toeicspace.android.feature.grammar.domain.StageProgress
import com.toeicspace.android.feature.grammar.domain.StudyPosition
import com.toeicspace.android.feature.grammar.domain.TrapStat
import com.toeicspace.android.feature.grammar.domain.Underline
import com.toeicspace.android.feature.grammar.domain.UnitScore
import com.toeicspace.android.feature.grammar.domain.WhyWrong
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.booleanOrNull
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.doubleOrNull

private const val SENTENCE_BLANK = "sentence"

internal fun TopicPayloadDto.toDomain(): GrammarTopicContent {
    val quickChecks =
        exercises.quickChecks.entries
            .sortedBy { unitOrder(it.key) }
            .map { (code, questions) ->
                GrammarBlock(
                    key = GrammarBlock.quickCheckKey(code),
                    questions = questions.mapNotNull { it.toDomain() },
                    unitCode = code,
                )
            }
    return GrammarTopicContent(
        key = topic,
        number = topic.toIntOrNull() ?: 0,
        stage = stage,
        title = title,
        knowledge =
            GrammarKnowledge(
                goals = knowledge.goals,
                units = knowledge.units.map { it.toDomain() },
                summary = knowledge.summary,
            ),
        vocab = vocab.entries.map { it.toDomain() },
        quickChecks = quickChecks,
        miniTest =
            GrammarBlock(
                key = GrammarBlock.MINI_TEST,
                questions = exercises.miniTest.questions.mapNotNull { it.toDomain() },
                timeMinutes = exercises.miniTest.timeMinutes.takeIf { it > 0 },
                passMark = exercises.miniTest.passMark.takeIf { it > 0 },
            ),
    )
}

/** "CĐ04.2" → 2, so quick checks follow the unit order whatever order the JSON map has. */
private fun unitOrder(code: String): Int =
    code.substringAfterLast('.').toIntOrNull() ?: Int.MAX_VALUE

private fun KnowledgeUnitDto.toDomain(): KnowledgeUnit =
    KnowledgeUnit(
        code = code,
        number = number,
        title = title,
        mainIdea = mainIdea,
        signals = signals.orEmpty(),
        formula = formula?.takeIf { it.isNotBlank() },
        examples =
            examples.orEmpty().map {
                KnowledgeExample(it.sentence, it.translation, it.label, it.caption)
            },
        traps = toeicTraps.orEmpty().map { KnowledgeTrap(it.trap, it.why, it.avoid, it.part) },
        diagram = diagram?.toDiagram(),
        tip = tip?.takeIf { it.isNotBlank() },
        recall = recall?.takeIf { it.note.isNotBlank() }?.let { KnowledgeRecall(it.code, it.note) },
        subItems = subItems.orEmpty().map { it.toDomain() },
    )

private fun VocabEntryDto.toDomain(): GrammarWord =
    GrammarWord(
        id = id,
        word = word,
        ipa = ipa,
        partOfSpeech = partOfSpeech,
        countability = countability,
        meaning = meaning,
        collocations = collocations.orEmpty(),
        example = example?.sentence?.takeIf { it.isNotBlank() },
        exampleTranslation = example?.translation?.takeIf { it.isNotBlank() },
        wordFamily = wordFamily.orEmpty().map { "${it.word} (${it.partOfSpeech})" },
        trapNote = trapNote?.takeIf { it.isNotBlank() },
        isReview = isReview,
    )

/** Null for a kind this app does not know yet, so one new kind never hides the whole block. */
internal fun QuestionDto.toDomain(): GrammarQuestion? {
    val kind = QuestionKind.fromApi(kind) ?: return null
    return GrammarQuestion(
        id = id,
        kind = kind,
        prompt = prompt,
        unitCodes = unitCodes.orEmpty(),
        options = options.orEmpty(),
        baseWord = baseWord,
        hint = hint,
        underlines = underlines.orEmpty().map { Underline(it.label, it.text) },
        pieces = pieces.orEmpty(),
        segments = segments.orEmpty(),
        left = left.orEmpty(),
        right = right.orEmpty(),
        reasons = reasons.orEmpty(),
        passage = passage,
        blanks =
            subQuestions
                .orEmpty()
                .sortedBy { it.position }
                .map { ClozeBlank(it.id, it.position, it.options, it.kind == SENTENCE_BLANK) },
    )
}

internal fun StageTestDto.toDomain(): GrammarStageTest =
    GrammarStageTest(
        stage = stage,
        title = title,
        questionCount = questionCount,
        timeMinutes = timeMinutes,
        passMark = passMark,
        questions = questions.mapNotNull { it.toDomain() },
        status = status.toDomain(),
    )

internal fun LessonProgressDto.toDomain(): LessonProgress =
    LessonProgress(
        theoryDone = theoryDone,
        vocabDone = vocabDone,
        quickCheck = quickCheck?.let { ScorePair(it.correct, it.total) },
        quickCheckUnits = quickCheckUnits.mapValues { (_, v) -> UnitScore(v.correct, v.total) },
        miniTest = miniTest?.let { ScorePair(it.correct, it.total) },
        miniTestPassed = miniTestPassed,
        passMark = passMark,
        completed = completed,
    )

internal fun StageProgressDto.toDomain(): StageProgress =
    StageProgress(
        unlocked = unlocked,
        best = best,
        passed = passed,
        total = total,
        passMark = passMark,
        completedTopics = requirement.completed,
        requiredTopics = requirement.required,
        topicCount = requirement.total,
    )

internal fun ProgressDto.toDomain(): GrammarProgress =
    GrammarProgress(
        isLoaded = true,
        isSignedIn = true,
        completedTopics = stats.completedTopics,
        reviewCount = stats.reviewCount,
        progressPercent = stats.progressPercent,
        current = current?.let { StudyPosition(it.topic, it.part, it.anchor) },
        lessons = lessons.mapValues { (_, v) -> v.toDomain() },
        stages = stages.mapValues { (_, v) -> v.toDomain() },
    )

private fun ExplanationDto.toDomain(): Explanation? =
    if (signal.isBlank() && rule.isBlank()) null else Explanation(signal, rule)

internal fun AttemptResultDto.toDomain(): AttemptResult =
    AttemptResult(
        attemptId = attemptId,
        results =
            results.mapValues { (_, v) -> QuestionResult(v.correct, v.explanation?.toDomain()) },
        score = score,
        total = total,
        passMark = passMark,
        best = best,
        saved = saved,
        lesson = lesson?.toDomain(),
        stage = stage?.toDomain(),
    )

internal fun AnswerResultDto.toDomain(): AnswerResult =
    AnswerResult(correct = correct, explanation = explanation?.toDomain(), saved = saved)

internal fun RevealDto.toDomain(): Reveal =
    Reveal(
        questionId = questionId,
        answer = answer?.flatten().orEmpty(),
        signal = explanation?.signal?.takeIf { it.isNotBlank() },
        rule = explanation?.rule?.takeIf { it.isNotBlank() },
        whyWrong = explanation?.whyWrong.orEmpty().map { WhyWrong(it.option, it.reason) },
        trap = explanation?.trap?.takeIf { it.isNotBlank() },
        quickNote = explanation?.quickNote?.takeIf { it.isNotBlank() },
        correction = correction?.takeIf { it.isNotBlank() },
        acceptedAnswers = acceptedAnswers.orEmpty(),
        correctReason = correctReason?.takeIf { it.isNotBlank() },
    )

/** The revealed answer as text: a value, one entry per array item, or "key: value" per field. */
private fun JsonElement.flatten(): List<String> =
    when (this) {
        is JsonNull -> emptyList()
        is JsonPrimitive -> listOfNotNull(contentOrNull)
        is JsonArray -> flatMap { it.flatten() }
        is JsonObject ->
            entries.map { (key, value) ->
                "$key: ${value.flatten().joinToString(", ")}"
            }
    }

internal fun MistakeGroupDto.toDomain(): MistakeGroup =
    MistakeGroup(
        unitCode = unitCode,
        unitTitle = unitTitle,
        topic = topic,
        questions =
            questions.map {
                MistakeQuestion(it.questionId, it.block, it.wrongCount, it.topic, it.stage)
            },
    )

internal fun TrapDto.toDomain(): TrapStat =
    TrapStat(trapCode, description, unitCode, wrongCount, questionCount)

// ---- Diagrams ----

private fun JsonObject.str(key: String): String? = (this[key] as? JsonPrimitive)?.contentOrNull

private fun JsonObject.bool(key: String): Boolean =
    (this[key] as? JsonPrimitive)?.booleanOrNull ?: false

private fun JsonObject.num(key: String): Double = (this[key] as? JsonPrimitive)?.doubleOrNull ?: 0.0

private fun JsonObject.obj(key: String): JsonObject? = this[key] as? JsonObject

private fun JsonObject.objects(key: String): List<JsonObject> =
    (this[key] as? JsonArray).orEmpty().filterIsInstance<JsonObject>()

private fun JsonObject.strings(key: String): List<String> =
    (this[key] as? JsonArray).orEmpty().mapNotNull { (it as? JsonPrimitive)?.contentOrNull }

private fun JsonObject.box(
    label: String? = null,
    note: String? = null,
): DiagramBox =
    DiagramBox(
        text = str("text").orEmpty(),
        tone = DiagramTone.fromApi(str("tone")),
        label = label?.takeIf { it.isNotBlank() },
        note = note?.takeIf { it.isNotBlank() },
        optional = bool("optional"),
        highlight = bool("highlight"),
    )

/** One of the four drawings, or null for an unknown or empty diagram. */
internal fun JsonObject.toDiagram(): GrammarDiagram? {
    val title = str("title").orEmpty()
    val hook = str("memoryHook").orEmpty()
    return when (str("kind")) {
        "slot" -> {
            val boxes = objects("cells").map { it.box(label = it.str("label")) }
            GrammarDiagram.Sequence(title, hook, boxes, boxes.map { null })
        }
        "formula" -> {
            val blocks = objects("blocks")
            GrammarDiagram.Sequence(
                title = title,
                memoryHook = hook,
                boxes = blocks.map { it.box(label = it.str("label"), note = it.str("example")) },
                joiners = blocks.map { it.str("joinBefore")?.takeIf { j -> j.isNotBlank() } },
            )
        }
        "layers" -> layersDiagram(title, hook)
        "branch", "family" -> treeDiagram(title, hook)
        "compare" -> compareDiagram(title, hook)
        "matrix" -> matrixDiagram(title, hook)
        "decision" -> decisionDiagram(title, hook)
        "ladder" -> {
            val axis = obj("axis")
            GrammarDiagram.Steps(
                title = title,
                memoryHook = hook,
                steps = objects("steps").map { DiagramStep(it.box(note = it.str("example"))) },
                topLabel = axis?.str("high"),
                bottomLabel = axis?.str("low"),
            )
        }
        "timeline" ->
            GrammarDiagram.Steps(
                title = title,
                memoryHook = hook,
                steps =
                    objects(
                        "marks",
                    ).sortedBy { it.num("position") }.map { DiagramStep(it.box()) },
            )
        else -> null
    }?.takeIf { it.hasContent() }
}

private fun GrammarDiagram.hasContent(): Boolean =
    when (this) {
        is GrammarDiagram.Sequence -> boxes.isNotEmpty()
        is GrammarDiagram.Tree -> branches.isNotEmpty()
        is GrammarDiagram.Table -> rows.isNotEmpty()
        is GrammarDiagram.Steps -> steps.isNotEmpty()
    }

/** Layers before the core, the core, layers inside, then layers after it. */
private fun JsonObject.layersDiagram(
    title: String,
    hook: String,
): GrammarDiagram {
    val layers = objects("layers")

    fun side(name: String) =
        layers
            .filter {
                it.str("side") == name
            }.map { it.box(label = it.str("label")) }
    val core = obj("core")?.let { it.box(label = it.str("label")).copy(highlight = true) }
    val boxes = side("before") + listOfNotNull(core) + side("inside") + side("after")
    return GrammarDiagram.Sequence(title, hook, boxes, boxes.map { null }, str("fullSentence"))
}

/** A branch diagram (root → branches → children) or a word family (root → members). */
private fun JsonObject.treeDiagram(
    title: String,
    hook: String,
): GrammarDiagram {
    val root =
        obj("root")?.let { it.box(label = it.str("partOfSpeech")) }
            ?: DiagramBox("", DiagramTone.MAIN)
    val branches =
        objects("branches").map { branch ->
            DiagramBranch(
                box = branch.box(note = branch.str("example")),
                children = branch.objects("children").map { it.box() },
            )
        } +
            objects("members").map { member ->
                DiagramBranch(
                    member.box(label = member.str("partOfSpeech"), note = member.str("suffix")),
                )
            }
    return GrammarDiagram.Tree(title, hook, root, branches)
}

private fun JsonObject.compareDiagram(
    title: String,
    hook: String,
): GrammarDiagram =
    GrammarDiagram.Table(
        title = title,
        memoryHook = hook,
        corner = null,
        columns = objects("columns").map { it.box() },
        rows =
            objects("rows").map { row ->
                DiagramRow(
                    label =
                        DiagramBox(
                            row.str("criterion").orEmpty(),
                            DiagramTone.fromApi(row.str("tone")),
                        ),
                    cells = row.strings("cells"),
                )
            },
    )

private fun JsonObject.matrixDiagram(
    title: String,
    hook: String,
): GrammarDiagram {
    val cells = (this["cells"] as? JsonArray).orEmpty().map(::rowStrings)
    return GrammarDiagram.Table(
        title = title,
        memoryHook = hook,
        corner = str("root"),
        columns = objects("columns").map { it.box() },
        rows =
            objects("rows").mapIndexed {
                i,
                row,
                ->
                DiagramRow(row.box(), cells.getOrElse(i) { emptyList() })
            },
        caption = str("caption"),
    )
}

private fun rowStrings(element: JsonElement): List<String> =
    (element as? JsonArray).orEmpty().map { (it as? JsonPrimitive)?.contentOrNull.orEmpty() }

/** Question nodes from the start, each with where "yes" and "no" lead. */
private fun JsonObject.decisionDiagram(
    title: String,
    hook: String,
): GrammarDiagram {
    val nodes = objects("nodes").associateBy { it.str("id").orEmpty() }
    val ordered = mutableListOf<JsonObject>()
    val queue = ArrayDeque(listOfNotNull(nodes[str("start").orEmpty()]))
    val seen = mutableSetOf<String>()
    while (queue.isNotEmpty()) {
        val node = queue.removeFirst()
        val id = node.str("id").orEmpty()
        if (!seen.add(id)) continue
        ordered += node
        listOfNotNull(node.str("yes"), node.str("no"))
            .mapNotNull {
                nodes[it]
            }.forEach { queue.addLast(it) }
    }
    val questions = ordered.filter { it.str("yes") != null || it.str("no") != null }
    val stepOf = questions.mapIndexed { i, node -> node.str("id").orEmpty() to i + 1 }.toMap()

    fun target(id: String?): String? =
        id?.let { stepOf[it]?.let { n -> "→ $n" } ?: nodes[it]?.str("text") }
    return GrammarDiagram.Steps(
        title = title,
        memoryHook = hook,
        steps =
            questions.map {
                DiagramStep(it.box(), yes = target(it.str("yes")), no = target(it.str("no")))
            },
    )
}
