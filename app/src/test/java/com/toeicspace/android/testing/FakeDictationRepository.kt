package com.toeicspace.android.testing

import com.toeicspace.android.core.common.AppError
import com.toeicspace.android.core.common.AppResult
import com.toeicspace.android.feature.dictation.domain.CheckedWord
import com.toeicspace.android.feature.dictation.domain.DictationAudio
import com.toeicspace.android.feature.dictation.domain.DictationCheck
import com.toeicspace.android.feature.dictation.domain.DictationConfig
import com.toeicspace.android.feature.dictation.domain.DictationExercise
import com.toeicspace.android.feature.dictation.domain.DictationExercises
import com.toeicspace.android.feature.dictation.domain.DictationHint
import com.toeicspace.android.feature.dictation.domain.DictationLearnerState
import com.toeicspace.android.feature.dictation.domain.DictationLevel
import com.toeicspace.android.feature.dictation.domain.DictationRepository
import com.toeicspace.android.feature.dictation.domain.DictationRoadmap
import com.toeicspace.android.feature.dictation.domain.DictationSkeleton
import com.toeicspace.android.feature.dictation.domain.DictationStage
import com.toeicspace.android.feature.dictation.domain.DictationVocabWord
import com.toeicspace.android.feature.dictation.domain.DictationVoice
import com.toeicspace.android.feature.dictation.domain.HintMode
import com.toeicspace.android.feature.dictation.domain.SkeletonWord
import com.toeicspace.android.feature.dictation.domain.StageState
import com.toeicspace.android.feature.dictation.domain.WordStatus
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow

fun testStage(
    number: Int,
    state: StageState = StageState.LOCKED,
    passed: Int = 0,
    total: Int = 10,
) = DictationStage(
    number = number,
    courseId = 100 + number,
    title = "Stage $number",
    itemCount = total,
    passedCount = passed,
    stars = 0,
    state = state,
    wordsPerSentence = 6.0,
    vocabCount = 4,
)

fun testLevel(
    level: Int,
    stages: List<DictationStage>,
) = DictationLevel(
    level = level,
    name = "Level $level",
    band = "10-250",
    cefr = "A1",
    itemCount = stages.sumOf { it.itemCount },
    passedCount = stages.sumOf { it.passedCount },
    stagesCompleted = stages.count { it.state == StageState.DONE },
    stars = 0,
    stages = stages,
)

fun testRoadmap(
    authenticated: Boolean = true,
    levels: List<DictationLevel> =
        listOf(
            testLevel(1, listOf(testStage(1, StageState.CURRENT), testStage(2))),
            testLevel(2, listOf(testStage(1, StageState.CURRENT), testStage(2))),
        ),
) = DictationRoadmap(
    authenticated = authenticated,
    itemCount = levels.sumOf { it.itemCount },
    passedCount = levels.sumOf { it.passedCount },
    levels = levels,
)

fun testExercise(
    id: Int,
    passed: Boolean = false,
    clean: Boolean = passed,
    unlocked: Boolean = false,
) = DictationExercise(
    id = id,
    wordCount = 3,
    unlocked = unlocked,
    passed = passed,
    passedClean = clean,
)

val TestSkeleton =
    DictationSkeleton(
        words = listOf(SkeletonWord("", 3, ""), SkeletonWord("", 7, ""), SkeletonWord("", 4, ".")),
        translation = "Những quả chuối đã được bán.",
        keywords = emptyList(),
        ipa = "",
        notes = emptyList(),
    )

fun testCheck(
    correct: Boolean,
    saved: Boolean = false,
    unlocks: Boolean = correct,
) = DictationCheck(
    accuracy = if (correct) 100.0 else 33.3,
    isCorrect = correct,
    correctCount = if (correct) 3 else 1,
    totalCount = 3,
    words =
        listOf(
            CheckedWord("The", WordStatus.CORRECT, null),
            CheckedWord("bananas", if (correct) WordStatus.CORRECT else WordStatus.WRONG, "banana"),
            CheckedWord("sold", if (correct) WordStatus.CORRECT else WordStatus.MISSING, ""),
        ),
    correctText = "The bananas sold",
    translation = "Những quả chuối đã được bán.",
    saved = saved,
    unlocksNext = unlocks,
)

/** Serves the fields below; set one to a failure to make that call fail. */
class FakeDictationRepository : DictationRepository {
    override val learnerStateSaved = MutableSharedFlow<Unit>(extraBufferCapacity = 1)

    var config: AppResult<DictationConfig> =
        AppResult.Success(
            DictationConfig(
                defaultVoice = "andrew",
                voices =
                    listOf(
                        DictationVoice("andrew", "Andrew", "Mỹ", "Nam"),
                        DictationVoice("emma", "Emma", "Mỹ", "Nữ"),
                    ),
                cleanPassLevel = 3,
                supportGatedLevel = 3,
            ),
        )
    var roadmap: AppResult<DictationRoadmap> = AppResult.Success(testRoadmap())
    var exercises: AppResult<DictationExercises> =
        AppResult.Success(
            DictationExercises(
                level = 1,
                levelName = "Starter",
                levelBand = "10-250",
                courseTitle = "Course",
                authenticated = true,
                exercises = listOf(testExercise(1), testExercise(2), testExercise(3)),
            ),
        )
    var vocab: AppResult<List<DictationVocabWord>> = AppResult.Success(emptyList())
    var skeleton: AppResult<DictationSkeleton> = AppResult.Success(TestSkeleton)
    var hint: AppResult<DictationHint> = AppResult.Success(DictationHint(1, null, "b"))

    /** Answers of `check`, in order; the last one repeats. */
    var checks: MutableList<AppResult<DictationCheck>> =
        mutableListOf(AppResult.Success(testCheck(correct = true)))
    var learnerState: AppResult<DictationLearnerState> =
        AppResult.Success(DictationLearnerState(emptyMap(), emptyMap(), voice = ""))

    var roadmapCalls = 0
        private set
    val skeletonRequests = mutableListOf<Triple<Int, String?, List<Int>>>()
    val checkRequests = mutableListOf<CheckCall>()
    val hintRequests = mutableListOf<Pair<String, HintMode>>()
    val savedStates = mutableListOf<SavedState>()
    var learnerStateCalls = 0
        private set
    var vocabCalls = 0
        private set

    data class CheckCall(
        val itemId: Int,
        val text: String,
        val voice: String?,
        val hints: Int,
        val assisted: Boolean,
    )

    data class SavedState(
        val stars: Map<String, Int>,
        val dailySeconds: Map<String, Int>,
        val voice: String?,
    )

    override suspend fun getConfig() = config

    override suspend fun getRoadmap(): AppResult<DictationRoadmap> {
        roadmapCalls++
        return roadmap
    }

    override suspend fun getExercises(
        level: Int,
        courseId: Int,
    ) = exercises

    override suspend fun getCourseVocab(courseId: Int): AppResult<List<DictationVocabWord>> {
        vocabCalls++
        return vocab
    }

    override suspend fun getSkeleton(
        itemId: Int,
        voice: String?,
        next: List<Int>,
    ): AppResult<DictationSkeleton> {
        skeletonRequests += Triple(itemId, voice, next)
        return skeleton
    }

    override suspend fun hint(
        itemId: Int,
        userText: String,
        mode: HintMode,
    ): AppResult<DictationHint> {
        hintRequests += userText to mode
        return hint
    }

    override suspend fun check(
        itemId: Int,
        userText: String,
        voice: String?,
        hintCount: Int,
        assisted: Boolean,
    ): AppResult<DictationCheck> {
        checkRequests += CheckCall(itemId, userText, voice, hintCount, assisted)
        return if (checks.size >
            1
        ) {
            checks.removeAt(0)
        } else {
            checks.firstOrNull() ?: AppResult.Failure(AppError.Unknown)
        }
    }

    override suspend fun getLearnerState(): AppResult<DictationLearnerState> {
        learnerStateCalls++
        return learnerState
    }

    override suspend fun saveLearnerState(
        stars: Map<String, Int>,
        dailySeconds: Map<String, Int>,
        voice: String?,
    ): AppResult<Unit> {
        savedStates += SavedState(stars, dailySeconds, voice)
        if (stars.isNotEmpty() || dailySeconds.isNotEmpty()) learnerStateSaved.tryEmit(Unit)
        return AppResult.Success(Unit)
    }

    override fun audioUrl(
        itemId: Int,
        voice: String?,
    ) = "https://audio.test/$itemId?voice=$voice"
}

class FakeDictationAudio : DictationAudio {
    override val isPlaying = MutableStateFlow(false)
    override val failures = MutableStateFlow(0)
    val plays = mutableListOf<Pair<String, Float>>()
    var released = false
        private set

    override fun play(
        url: String,
        speed: Float,
    ) {
        plays += url to speed
        isPlaying.value = true
    }

    override fun stop() {
        isPlaying.value = false
    }

    override fun release() {
        released = true
    }
}
