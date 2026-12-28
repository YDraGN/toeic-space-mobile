package com.toeicspace.android.feature.studytools.data

import com.toeicspace.android.core.common.AppResult
import com.toeicspace.android.core.common.map
import com.toeicspace.android.core.data.repository.SessionRepository
import com.toeicspace.android.core.model.SessionState
import com.toeicspace.android.feature.course.domain.CourseRepository
import com.toeicspace.android.feature.dictation.domain.DictationLevel
import com.toeicspace.android.feature.dictation.domain.DictationRepository
import com.toeicspace.android.feature.dictation.domain.DictationStage
import com.toeicspace.android.feature.dictation.domain.StageState
import com.toeicspace.android.feature.enrollment.domain.EnrollmentRepository
import com.toeicspace.android.feature.exam.domain.ExamRepository
import com.toeicspace.android.feature.exam.domain.ItemProgress
import com.toeicspace.android.feature.exam.domain.PracticeSet
import com.toeicspace.android.feature.exam.domain.ProgressState
import com.toeicspace.android.feature.exam.domain.groupTestsBySeries
import com.toeicspace.android.feature.exam.domain.inDisplayOrder
import com.toeicspace.android.feature.exam.domain.testLabel
import com.toeicspace.android.feature.exam.domain.toItemProgress
import com.toeicspace.android.feature.grammar.domain.CurriculumStage
import com.toeicspace.android.feature.grammar.domain.CurriculumTopic
import com.toeicspace.android.feature.grammar.domain.GrammarCurriculum
import com.toeicspace.android.feature.grammar.domain.GrammarProgress
import com.toeicspace.android.feature.grammar.domain.GrammarRepository
import com.toeicspace.android.feature.news.domain.NewsArticleSummary
import com.toeicspace.android.feature.news.domain.NewsFilter
import com.toeicspace.android.feature.news.domain.NewsRepository
import com.toeicspace.android.feature.news.domain.NewsStage
import com.toeicspace.android.feature.studytools.domain.StudyCatalog
import com.toeicspace.android.feature.studytools.domain.StudyContent
import com.toeicspace.android.feature.studytools.domain.StudyCount
import com.toeicspace.android.feature.studytools.domain.StudyGroup
import com.toeicspace.android.feature.studytools.domain.StudyItem
import com.toeicspace.android.feature.studytools.domain.StudyKind
import com.toeicspace.android.feature.studytools.domain.StudyLessons
import com.toeicspace.android.feature.studytools.domain.StudyStatus
import com.toeicspace.android.feature.video.domain.VideoRepository
import com.toeicspace.android.feature.video.domain.VideoTrack
import com.toeicspace.android.feature.video.domain.WatchProgress
import com.toeicspace.android.feature.vocabulary.domain.ReviewRepository
import com.toeicspace.android.feature.vocabulary.domain.VocabularyRepository
import com.toeicspace.android.feature.vocabulary.domain.VocabularySet
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.channelFlow
import kotlinx.coroutines.flow.filterIsInstance
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.last
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import javax.inject.Inject
import com.toeicspace.android.feature.vocabulary.domain.SetProgress as WordProgress

private const val PART_COUNT = 7
private const val GRAMMAR_PARTS = 3
private const val NEWS_PAGE_SIZE = 50
private const val SECONDS_PER_MINUTE = 60

/** Reads the lessons and the learner's progress from the repositories the features already have. */
internal class RepositoryStudyCatalog
    @Inject
    constructor(
        private val sessionRepository: SessionRepository,
        private val dictation: DictationRepository,
        private val news: NewsRepository,
        private val grammar: GrammarRepository,
        private val vocabulary: VocabularyRepository,
        private val review: ReviewRepository,
        private val video: VideoRepository,
        private val exam: ExamRepository,
        private val enrollment: EnrollmentRepository,
        private val courses: CourseRepository,
    ) : StudyCatalog {
        override fun counts(): Flow<Map<StudyKind, StudyCount>> =
            channelFlow {
                val found = mutableMapOf<StudyKind, StudyCount>()
                val mutex = Mutex()
                val signedIn = isSignedIn()
                StudyKind.entries.forEach { kind ->
                    launch {
                        val count = count(kind, signedIn) ?: return@launch
                        mutex.withLock {
                            found[kind] = count
                            send(found.toMap())
                        }
                    }
                }
            }

        private suspend fun count(
            kind: StudyKind,
            signedIn: Boolean,
        ): StudyCount? =
            when (kind) {
                StudyKind.DICTATION ->
                    dictation.getRoadmap().orNull()?.let { roadmap ->
                        StudyCount(
                            done = roadmap.levels.sumOf { it.stagesCompleted },
                            total = roadmap.levels.sumOf { it.stages.size },
                        )
                    }
                StudyKind.NEWS ->
                    news.getArticles(NewsFilter(), page = 1, pageSize = 1).orNull()?.let {
                        StudyCount(done = it.doneCount, total = it.total)
                    }
                StudyKind.GRAMMAR ->
                    StudyCount(
                        grammarProgress(signedIn).completedTopics,
                        GrammarCurriculum.topicCount,
                    )
                StudyKind.VOCABULARY ->
                    if (signedIn) {
                        review.getSummary().orNull()?.let { StudyCount(done = it.data.learned) }
                    } else {
                        null
                    }
                StudyKind.VIDEO -> videoCount(signedIn)
                StudyKind.PART -> null
                StudyKind.EXAM ->
                    if (signedIn) {
                        exam.getStats().orNull()?.let {
                            StudyCount(
                                it.testsCompleted,
                                it.testsTotal,
                            )
                        }
                    } else {
                        exam.getTests().orNull()?.let { StudyCount(done = 0, total = it.size) }
                    }
                StudyKind.COURSE ->
                    if (signedIn) {
                        enrollment
                            .getMyCourses(
                                "",
                                page = 1,
                            ).orNull()
                            ?.let { StudyCount(it.totalCount) }
                    } else {
                        null
                    }
            }

        private suspend fun videoCount(signedIn: Boolean): StudyCount? {
            val path = video.getLearningPath(videoTrack(null, signedIn)).orNull() ?: return null
            val watched = watchedVideos(signedIn)
            return StudyCount(
                done = path.steps.count { watched[it.video.videoId]?.completed == true },
                total = path.trackCounts[path.track] ?: path.steps.size,
            )
        }

        override suspend fun lessons(
            kind: StudyKind,
            groupId: String?,
        ): AppResult<StudyLessons> {
            val signedIn = isSignedIn()
            return when (kind) {
                StudyKind.DICTATION -> dictationLessons(groupId)
                StudyKind.NEWS -> newsLessons(groupId)
                StudyKind.GRAMMAR -> AppResult.Success(grammarLessons(groupId, signedIn))
                StudyKind.VOCABULARY -> vocabularyLessons(groupId, signedIn)
                StudyKind.VIDEO -> videoLessons(groupId, signedIn)
                StudyKind.PART -> partLessons(groupId, signedIn)
                StudyKind.EXAM -> examLessons(signedIn)
                StudyKind.COURSE -> courseLessons(groupId)
            }
        }

        override suspend fun next(
            kind: StudyKind,
            group: String,
        ): StudyContent? {
            val signedIn = isSignedIn()
            return when (kind) {
                StudyKind.DICTATION ->
                    dictation.getRoadmap().orNull()?.continueStage?.let { (level, stage) ->
                        stage.toContent(level)
                    }
                StudyKind.NEWS -> nextArticle()
                StudyKind.GRAMMAR -> nextTopic(grammarProgress(signedIn))?.toContent()
                StudyKind.VOCABULARY -> nextWords(signedIn)
                StudyKind.VIDEO ->
                    videoLessons(groupId = null, signedIn).orNull()?.items?.firstUnfinished()
                StudyKind.PART ->
                    partLessons(group.ifEmpty { null }, signedIn).orNull()?.items?.firstUnfinished()
                StudyKind.EXAM -> examLessons(signedIn).orNull()?.items?.firstUnfinished()
                StudyKind.COURSE -> null
            }
        }

        /** What was started comes before what was not. */
        private fun List<StudyItem>.firstUnfinished(): StudyContent? {
            val item =
                firstOrNull { it.status == StudyStatus.DOING }
                    ?: firstOrNull {
                        it.status != StudyStatus.DONE &&
                            it.status != StudyStatus.LOCKED
                    }
            return item?.content
        }

        private suspend fun isSignedIn(): Boolean =
            sessionRepository.session
                .filterIsInstance<SessionState.Ready>()
                .first()
                .isSignedIn

        // --- Dictation ---

        private suspend fun dictationLessons(groupId: String?): AppResult<StudyLessons> =
            dictation.getRoadmap().map { roadmap ->
                val level =
                    roadmap.levels.firstOrNull { it.level.toString() == groupId }
                        ?: roadmap.continueStage?.first
                        ?: roadmap.levels.firstOrNull()
                StudyLessons(
                    groups = roadmap.levels.map { StudyGroup("${it.level}", order = it.level) },
                    selectedGroup = level?.level?.toString(),
                    items = level?.stages.orEmpty().map { it.toItem(requireNotNull(level)) },
                )
            }

        private fun DictationStage.toContent(level: DictationLevel) =
            StudyContent(
                kind = StudyKind.DICTATION,
                id = courseId.toString(),
                group = level.level.toString(),
                order = number,
                title = title,
            )

        private fun DictationStage.toItem(level: DictationLevel) =
            StudyItem(
                content = toContent(level),
                status =
                    when {
                        state == StageState.DONE -> StudyStatus.DONE
                        state == StageState.LOCKED -> StudyStatus.LOCKED
                        passedCount > 0 -> StudyStatus.DOING
                        else -> StudyStatus.TODO
                    },
                done = passedCount,
                total = itemCount,
                stars = stars,
            )

        // --- News ---

        private suspend fun newsLessons(groupId: String?): AppResult<StudyLessons> {
            val stage = NewsStage.fromApi(groupId) ?: NewsStage.entries.first()
            return news
                .getArticles(NewsFilter(stage = stage), page = 1, pageSize = NEWS_PAGE_SIZE)
                .map { page ->
                    StudyLessons(
                        groups =
                            NewsStage.entries.map {
                                StudyGroup(
                                    it.apiName,
                                    order = it.ordinal + 1,
                                )
                            },
                        selectedGroup = stage.apiName,
                        items = page.items.map { it.toItem() },
                    )
                }
        }

        private suspend fun nextArticle(): StudyContent? {
            val page =
                news.getArticles(NewsFilter(), page = 1, pageSize = NEWS_PAGE_SIZE).orNull()
            return page?.items?.map { it.toItem() }?.firstUnfinished()
        }

        private fun NewsArticleSummary.toItem() =
            StudyItem(
                content =
                    StudyContent(
                        StudyKind.NEWS,
                        id = slug,
                        title = titleVi.ifBlank { titleEn },
                    ),
                status =
                    when {
                        done -> StudyStatus.DONE
                        inProgress -> StudyStatus.DOING
                        else -> StudyStatus.TODO
                    },
                minutes = minutes,
            )

        // --- Grammar ---

        /** Read again only when nothing has been loaded for this session. */
        private suspend fun grammarProgress(signedIn: Boolean): GrammarProgress {
            val known = grammar.progress.value
            if (!known.isLoaded || known.isSignedIn != signedIn) grammar.refreshProgress(signedIn)
            return grammar.progress.value
        }

        private suspend fun grammarLessons(
            groupId: String?,
            signedIn: Boolean,
        ): StudyLessons {
            val progress = grammarProgress(signedIn)
            val stage = grammarStage(groupId, progress)
            return StudyLessons(
                groups = GrammarCurriculum.stages.map { StudyGroup(it.number, order = it.order) },
                selectedGroup = stage.number,
                items = stage.topics.map { it.toItem(progress) },
            )
        }

        private fun grammarStage(
            groupId: String?,
            progress: GrammarProgress,
        ): CurriculumStage {
            val next = nextTopic(progress)
            return GrammarCurriculum.stages.firstOrNull { it.number == groupId }
                ?: GrammarCurriculum.stages.firstOrNull { next in it.topics }
                ?: GrammarCurriculum.stages.first()
        }

        /** Where the learner stopped, else the first topic that is not finished. */
        private fun nextTopic(progress: GrammarProgress): CurriculumTopic? {
            val open =
                GrammarCurriculum.stages
                    .flatMap { it.topics }
                    .filter { progress.lesson(it.number)?.completed != true }
            return open.firstOrNull { it.number == progress.current?.topicNumber }
                ?: open.firstOrNull()
        }

        private fun CurriculumTopic.toContent() =
            StudyContent(StudyKind.GRAMMAR, id = number.toString(), order = number, title = title)

        private fun CurriculumTopic.toItem(progress: GrammarProgress): StudyItem {
            val lesson = progress.lesson(number)
            return StudyItem(
                content = toContent(),
                status =
                    when {
                        lesson?.completed == true -> StudyStatus.DONE
                        lesson?.isStarted == true -> StudyStatus.DOING
                        else -> StudyStatus.TODO
                    },
                done = lesson?.partsDone ?: 0,
                total = GRAMMAR_PARTS,
            )
        }

        // --- Vocabulary ---

        private suspend fun vocabularyLessons(
            groupId: String?,
            signedIn: Boolean,
        ): AppResult<StudyLessons> {
            val stages =
                when (val result = vocabulary.getStages().last()) {
                    is AppResult.Failure -> return result
                    is AppResult.Success -> result.data.data.sortedBy { it.order }
                }
            val stage =
                stages.firstOrNull { it.id == groupId }
                    ?: stages.firstOrNull {
                        it.id ==
                            openStageId(
                                signedIn,
                                stages.map { s ->
                                    s.id
                                },
                            )
                    }
                    ?: stages.firstOrNull()
                    ?: return AppResult.Success(StudyLessons(emptyList(), null, emptyList()))
            val progress = wordProgress(stage.id, signedIn)
            val due =
                if (signedIn) {
                    review
                        .getSummary()
                        .orNull()
                        ?.data
                        ?.due
                } else {
                    null
                }
            val dueWords = due?.let { StudyItem(StudyContent.DueWords, total = it) }
            return vocabulary.getStageSets(stage.id).last().map { sets ->
                StudyLessons(
                    groups = stages.map { StudyGroup(it.id, order = it.order) },
                    selectedGroup = stage.id,
                    items =
                        listOfNotNull(dueWords) +
                            sets.data
                                .sortedBy { it.order }
                                .map { it.toItem(progress?.get(it.id), signedIn) },
                )
            }
        }

        /** The first stage with sets left to learn. */
        private suspend fun openStageId(
            signedIn: Boolean,
            stageIds: List<String>,
        ): String? {
            if (!signedIn) return null
            val progress = vocabulary.getStagesProgress().orNull() ?: return null
            return stageIds.firstOrNull { id ->
                progress[id]?.let { it.setsCompleted < it.setCount } ?: true
            }
        }

        private suspend fun wordProgress(
            stageId: String,
            signedIn: Boolean,
        ): Map<String, WordProgress>? =
            if (signedIn) vocabulary.getStageProgress(stageId).orNull() else null

        private fun VocabularySet.toItem(
            progress: WordProgress?,
            signedIn: Boolean,
        ): StudyItem {
            val learned = progress?.learned ?: 0
            return StudyItem(
                content = StudyContent(StudyKind.VOCABULARY, id = id, order = order, title = title),
                status =
                    when {
                        !signedIn -> null
                        learned >= wordCount -> StudyStatus.DONE
                        learned > 0 -> StudyStatus.DOING
                        else -> StudyStatus.TODO
                    },
                done = learned,
                total = wordCount,
            )
        }

        private suspend fun nextWords(signedIn: Boolean): StudyContent? {
            val due =
                if (signedIn) {
                    review
                        .getSummary()
                        .orNull()
                        ?.data
                        ?.due ?: 0
                } else {
                    0
                }
            if (due > 0) return StudyContent.DueWords
            return vocabularyLessons(groupId = null, signedIn)
                .orNull()
                ?.items
                ?.filterNot { it.content.isDueWords }
                ?.firstUnfinished()
        }

        // --- Video ---

        private suspend fun videoTrack(
            groupId: String?,
            signedIn: Boolean,
        ): VideoTrack =
            VideoTrack.fromApi(groupId)
                ?: (if (signedIn) video.getPathTrack().orNull() else null)
                ?: VideoTrack.EASY

        private suspend fun watchedVideos(signedIn: Boolean): Map<String, WatchProgress> =
            if (signedIn) {
                video
                    .getWatchProgress()
                    .orNull()
                    .orEmpty()
                    .associateBy { it.videoId }
            } else {
                emptyMap()
            }

        private suspend fun videoLessons(
            groupId: String?,
            signedIn: Boolean,
        ): AppResult<StudyLessons> {
            val track = videoTrack(groupId, signedIn)
            val watched = watchedVideos(signedIn)
            return video.getLearningPath(track).map { path ->
                StudyLessons(
                    groups =
                        VideoTrack.entries.map {
                            StudyGroup(
                                it.apiName,
                                order = it.ordinal + 1,
                            )
                        },
                    selectedGroup = track.apiName,
                    items =
                        path.steps.map { step ->
                            val progress = watched[step.video.videoId]
                            StudyItem(
                                content =
                                    StudyContent(
                                        kind = StudyKind.VIDEO,
                                        id = step.video.videoId,
                                        title = step.video.title,
                                    ),
                                status =
                                    when {
                                        !signedIn -> null
                                        progress?.completed == true -> StudyStatus.DONE
                                        progress != null -> StudyStatus.DOING
                                        else -> StudyStatus.TODO
                                    },
                                minutes =
                                    (step.video.durationSeconds + SECONDS_PER_MINUTE - 1) /
                                        SECONDS_PER_MINUTE,
                            )
                        },
                )
            }
        }

        // --- Practice parts and full tests ---

        private suspend fun partLessons(
            groupId: String?,
            signedIn: Boolean,
        ): AppResult<StudyLessons> {
            val part = groupId?.toIntOrNull()?.takeIf { it in 1..PART_COUNT } ?: 1
            val progress = if (signedIn) exam.getSetsProgress(part).orNull() else null
            return exam.getPracticeSets(part).map { sets ->
                StudyLessons(
                    groups = (1..PART_COUNT).map { StudyGroup("$it", order = it) },
                    selectedGroup = "$part",
                    items =
                        sets.inDisplayOrder().map { set ->
                            val answered = progress?.get(set.id)
                            StudyItem(
                                content = set.toContent(),
                                status =
                                    progress?.let {
                                        answered.toItemProgress(set.questionCount).toStatus()
                                    },
                                done = answered?.answeredQuestions ?: 0,
                                total = set.questionCount,
                            )
                        },
                )
            }
        }

        private fun PracticeSet.toContent() =
            StudyContent(StudyKind.PART, id = id, group = "$part", title = title)

        private suspend fun examLessons(signedIn: Boolean): AppResult<StudyLessons> {
            val progress = if (signedIn) exam.getTestsProgress().orNull() else null
            return exam.getTests().map { tests ->
                val series = groupTestsBySeries(tests, otherLabel = "")
                StudyLessons(
                    groups = emptyList(),
                    selectedGroup = null,
                    items =
                        series.flatMap { (name, items) ->
                            items.map { test ->
                                StudyItem(
                                    content =
                                        StudyContent(
                                            kind = StudyKind.EXAM,
                                            id = test.id,
                                            // Several series can have a "Test 02".
                                            title =
                                                listOf(name, testLabel(test))
                                                    .filter { it.isNotEmpty() }
                                                    .joinToString(" "),
                                        ),
                                    status =
                                        progress
                                            ?.get(test.id)
                                            .toItemProgress()
                                            .toStatus()
                                            .takeIf { progress != null },
                                    total = test.totalQuestions,
                                    minutes = test.durationMinutes,
                                )
                            }
                        },
                )
            }
        }

        private fun ItemProgress.toStatus(): StudyStatus =
            when (state) {
                ProgressState.TODO -> StudyStatus.TODO
                ProgressState.DOING -> StudyStatus.DOING
                ProgressState.DONE -> StudyStatus.DONE
            }

        // --- Courses ---

        private suspend fun courseLessons(groupId: String?): AppResult<StudyLessons> {
            val mine =
                when (
                    val result =
                        enrollment.getMyCourses(
                            search = "",
                            page = 1,
                            pageSize = EnrollmentRepository.MAX_PAGE_SIZE,
                        )
                ) {
                    is AppResult.Failure -> return result
                    is AppResult.Success -> result.data.items
                }
            val course =
                mine.firstOrNull { it.courseId == groupId }
                    ?: mine.firstOrNull()
                    ?: return AppResult.Success(StudyLessons(emptyList(), null, emptyList()))
            return courses.getCourse(course.courseId).map { detail ->
                StudyLessons(
                    groups = mine.map { StudyGroup(it.courseId, title = it.title) },
                    selectedGroup = course.courseId,
                    items =
                        detail.modules.flatMap { module ->
                            module.lessons.map { lesson ->
                                StudyItem(
                                    content =
                                        StudyContent(
                                            kind = StudyKind.COURSE,
                                            id = lesson.id,
                                            group = course.courseId,
                                            title = lesson.title,
                                        ),
                                    note = module.title,
                                )
                            }
                        },
                )
            }
        }

        private fun <T> AppResult<T>.orNull(): T? = (this as? AppResult.Success)?.data
    }
