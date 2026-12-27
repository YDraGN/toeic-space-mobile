package com.toeicspace.android.feature.news.data.remote

import com.toeicspace.android.feature.news.domain.DICTATION_INPUT_MAX
import com.toeicspace.android.feature.news.domain.GuestReading
import com.toeicspace.android.feature.news.domain.NewsArticle
import com.toeicspace.android.feature.news.domain.NewsArticleSummary
import com.toeicspace.android.feature.news.domain.NewsDictationGrade
import com.toeicspace.android.feature.news.domain.NewsDictationRecord
import com.toeicspace.android.feature.news.domain.NewsDictationWord
import com.toeicspace.android.feature.news.domain.NewsMergeResult
import com.toeicspace.android.feature.news.domain.NewsPage
import com.toeicspace.android.feature.news.domain.NewsParagraph
import com.toeicspace.android.feature.news.domain.NewsReaderSettings
import com.toeicspace.android.feature.news.domain.NewsReadingState
import com.toeicspace.android.feature.news.domain.NewsSentence
import com.toeicspace.android.feature.news.domain.NewsStage
import com.toeicspace.android.feature.news.domain.NewsTopic
import com.toeicspace.android.feature.news.domain.NewsVocabularyItem
import com.toeicspace.android.feature.news.domain.WordLookup
import com.toeicspace.android.feature.news.domain.WordPartOfSpeech
import kotlinx.serialization.Serializable
import java.time.Instant
import java.time.LocalDateTime
import java.time.ZoneOffset
import java.time.format.DateTimeParseException

// Shapes of Content.Application/DTOs/News and DTOs/VocabularyLookup (camelCase JSON).

@Serializable
data class NewsArticleCardDto(
    val slug: String,
    val titleEn: String,
    val titleVi: String? = null,
    val summaryVi: String? = null,
    val sourceName: String = "",
    val publishedAt: String? = null,
    val stage: String? = null,
    val topic: String? = null,
    val minutes: Int = 1,
    val wordCount: Int = 0,
    val coverUrl: String? = null,
    val coverAlt: String? = null,
    val featured: Boolean = false,
    val done: Boolean = false,
    val readingSeconds: Int? = null,
)

@Serializable
data class NewsArticleListDto(
    val items: List<NewsArticleCardDto> = emptyList(),
    val total: Int = 0,
    val page: Int = 1,
    val pageSize: Int = 1,
    val doneCount: Int = 0,
    val readingCount: Int = 0,
)

@Serializable
data class NewsSentenceDto(
    val id: String,
    val text: String,
    val translation: String = "",
)

@Serializable
data class NewsParagraphDto(
    val id: String,
    val sentences: List<NewsSentenceDto> = emptyList(),
)

@Serializable
data class NewsVocabularyItemDto(
    val word: String,
    val ipa: String = "",
    val partOfSpeech: String = "",
    val meaning: String = "",
    val level: String = "",
)

@Serializable
data class NewsArticleDetailDto(
    val slug: String,
    val titleEn: String,
    val titleVi: String? = null,
    val summaryVi: String? = null,
    val stage: String? = null,
    val topic: String? = null,
    val minutes: Int = 1,
    val wordCount: Int = 0,
    val sourceName: String = "",
    val sourceUrl: String = "",
    val author: String? = null,
    val publishedAt: String? = null,
    val attribution: String = "",
    val coverUrl: String? = null,
    val coverAlt: String? = null,
    val coverCredit: String? = null,
    val paragraphs: List<NewsParagraphDto> = emptyList(),
    val vocabulary: List<NewsVocabularyItemDto> = emptyList(),
)

@Serializable
data class NewsReaderSettingsDto(
    val palette: String? = null,
    val mode: String? = null,
    val layout: String? = null,
    val fontSize: Int? = null,
    val dark: Boolean? = null,
    val panelWidth: Int? = null,
    val split: Int? = null,
    val showSuggested: Boolean? = null,
    val showLookedUp: Boolean? = null,
    val showMeaning: Boolean? = null,
    val hackMode: String? = null,
    val voice: String? = null,
)

@Serializable
data class NewsReadingStateDto(
    val slug: String,
    val done: Boolean = false,
    val readingSeconds: Int = 0,
    val settings: NewsReaderSettingsDto? = null,
    val settingsUpdatedAt: String? = null,
    val dictation: Map<String, NewsDictationEntryDto> = emptyMap(),
    val knownWords: List<String> = emptyList(),
)

@Serializable
data class CheckDictationRequestDto(
    val sentenceId: String,
    val text: String,
    val revealed: Boolean,
)

@Serializable
data class NewsDictationWordDto(
    val text: String,
    val ok: Boolean,
)

@Serializable
data class NewsDictationResultDto(
    val correct: Boolean,
    val words: List<NewsDictationWordDto> = emptyList(),
    val correctCount: Int = 0,
    val total: Int = 0,
    val extra: Int = 0,
    val recorded: Boolean = false,
)

@Serializable
data class NewsDictationEntryDto(
    val passed: Boolean = false,
    val unaided: Boolean = false,
    val revealed: Boolean = false,
    val attempts: Int = 0,
    val input: String? = null,
    val result: NewsDictationResultDto? = null,
)

/** Dictation progress of one sentence sent to the server (state and merge). */
@Serializable
data class NewsDictationEntryInputDto(
    val passed: Boolean,
    val unaided: Boolean,
    val revealed: Boolean,
    val attempts: Int,
    val input: String?,
)

/** Body of `PUT articles/{slug}/state`; null fields are left out (explicitNulls = false). */
@Serializable
data class UpdateReadingStateRequestDto(
    val readingSeconds: Int? = null,
    val settings: NewsReaderSettingsDto? = null,
    val dictation: Map<String, NewsDictationEntryInputDto>? = null,
    val resetDictation: Boolean? = null,
    val knownWords: List<String>? = null,
)

@Serializable
data class NewsGuestReadingDto(
    val slug: String,
    val readingSeconds: Int,
    val completed: Boolean,
    val updatedAt: String? = null,
    val dictation: Map<String, NewsDictationEntryInputDto>? = null,
)

@Serializable
data class NewsMergeRequestDto(
    val items: List<NewsGuestReadingDto>,
)

@Serializable
data class NewsMergeResultDto(
    val merged: Int = 0,
    val skipped: Int = 0,
)

@Serializable
data class NewsLookupRequestDto(
    val text: String,
    val context: String? = null,
)

@Serializable
data class WordLookupDto(
    val text: String,
    val headword: String? = null,
    val phonetic: String? = null,
    val partOfSpeech: String? = null,
    val meaningVi: String? = null,
    val definitionEn: String? = null,
    val example: String? = null,
    val exampleVi: String? = null,
)

/**
 * Covers come back as a gateway path ("/content/api/v1/news/covers/<hash>.webp"); [baseUrl] is
 * the API base the app talks to, so the image loads from the same gateway.
 */
internal fun resolveCoverUrl(
    coverUrl: String?,
    baseUrl: String,
): String? {
    val url = coverUrl?.takeIf(String::isNotBlank) ?: return null
    if (url.startsWith("http://") || url.startsWith("https://")) return url
    return baseUrl.trimEnd('/') + "/" + url.trimStart('/')
}

internal fun NewsArticleCardDto.toDomain(baseUrl: String): NewsArticleSummary =
    NewsArticleSummary(
        slug = slug,
        titleEn = titleEn,
        titleVi = titleVi.blankToNull() ?: titleEn,
        summaryVi = summaryVi.blankToNull(),
        sourceName = sourceName,
        publishedAt = publishedAt.toInstantOrNull(),
        stage = NewsStage.fromApi(stage),
        topic = NewsTopic.fromApi(topic),
        minutes = minutes,
        wordCount = wordCount,
        coverUrl = resolveCoverUrl(coverUrl, baseUrl),
        coverAlt = coverAlt.blankToNull(),
        featured = featured,
        done = done,
        readingSeconds = readingSeconds,
    )

internal fun NewsArticleListDto.toDomain(baseUrl: String): NewsPage =
    NewsPage(
        items = items.map { it.toDomain(baseUrl) },
        total = total,
        page = page,
        pageSize = pageSize.coerceAtLeast(1),
        doneCount = doneCount,
        readingCount = readingCount,
    )

internal fun NewsArticleDetailDto.toDomain(baseUrl: String): NewsArticle =
    NewsArticle(
        slug = slug,
        titleEn = titleEn,
        titleVi = titleVi.blankToNull() ?: titleEn,
        summaryVi = summaryVi.blankToNull(),
        stage = NewsStage.fromApi(stage),
        topic = NewsTopic.fromApi(topic),
        minutes = minutes,
        wordCount = wordCount,
        sourceName = sourceName,
        sourceUrl = sourceUrl,
        author = author.blankToNull(),
        publishedAt = publishedAt.toInstantOrNull(),
        attribution = attribution,
        coverUrl = resolveCoverUrl(coverUrl, baseUrl),
        coverAlt = coverAlt.blankToNull(),
        coverCredit = coverCredit.blankToNull(),
        paragraphs =
            paragraphs
                .map { paragraph ->
                    NewsParagraph(
                        id = paragraph.id,
                        sentences =
                            paragraph.sentences.map {
                                NewsSentence(
                                    id = it.id,
                                    text = it.text,
                                    translation = it.translation,
                                )
                            },
                    )
                }.filter { it.sentences.isNotEmpty() },
        vocabulary =
            vocabulary.map {
                NewsVocabularyItem(
                    word = it.word,
                    ipa = it.ipa,
                    partOfSpeech = it.partOfSpeech,
                    meaning = it.meaning,
                    level = it.level,
                )
            },
    )

internal fun NewsReaderSettingsDto.toDomain() =
    NewsReaderSettings(
        palette = palette,
        mode = mode,
        layout = layout,
        fontSize = fontSize,
        dark = dark,
        panelWidth = panelWidth,
        split = split,
        showSuggested = showSuggested,
        showLookedUp = showLookedUp,
        showMeaning = showMeaning,
        hackMode = hackMode,
        voice = voice,
    )

internal fun NewsReaderSettings.toDto() =
    NewsReaderSettingsDto(
        palette = palette,
        mode = mode,
        layout = layout,
        fontSize = fontSize,
        dark = dark,
        panelWidth = panelWidth,
        split = split,
        showSuggested = showSuggested,
        showLookedUp = showLookedUp,
        showMeaning = showMeaning,
        hackMode = hackMode,
        voice = voice,
    )

internal fun NewsReadingStateDto.toDomain() =
    NewsReadingState(
        slug = slug,
        done = done,
        readingSeconds = readingSeconds,
        settings = settings?.toDomain(),
        settingsUpdatedAt = settingsUpdatedAt.toInstantOrNull(),
        dictation = dictation.mapValues { (_, entry) -> entry.toDomain() },
        knownWords = knownWords.toSet(),
    )

internal fun NewsDictationResultDto.toDomain() =
    NewsDictationGrade(
        correct = correct,
        words = words.map { NewsDictationWord(text = it.text, correct = it.ok) },
        correctCount = correctCount,
        total = total,
        extra = extra,
        recorded = recorded,
    )

private fun NewsDictationEntryDto.toDomain() =
    NewsDictationRecord(
        passed = passed,
        unaided = unaided,
        revealed = revealed,
        attempts = attempts,
        input = input,
        grade = result?.toDomain(),
    )

internal fun NewsDictationRecord.toDto() =
    NewsDictationEntryInputDto(
        passed = passed,
        unaided = unaided,
        revealed = revealed,
        attempts = attempts.coerceIn(0, MAX_DICTATION_ATTEMPTS),
        input = input?.take(DICTATION_INPUT_MAX),
    )

internal fun GuestReading.toDto() =
    NewsGuestReadingDto(
        slug = slug,
        readingSeconds = readingSeconds.coerceIn(0, MAX_READING_SECONDS),
        completed = completed,
        updatedAt = updatedAtMillis.takeIf { it > 0 }?.let { Instant.ofEpochMilli(it).toString() },
        dictation =
            dictation
                .takeIf { it.isNotEmpty() }
                ?.mapValues { (_, record) -> record.toDto() },
    )

internal fun NewsMergeResultDto.toDomain() = NewsMergeResult(merged = merged, skipped = skipped)

internal fun WordLookupDto.toDomain() =
    WordLookup(
        text = text,
        headword = headword.blankToNull() ?: text,
        phonetic = phonetic.blankToNull(),
        partOfSpeech = WordPartOfSpeech.fromApi(partOfSpeech),
        meaningVi = meaningVi.blankToNull(),
        definitionEn = definitionEn.blankToNull(),
        example = example.blankToNull(),
        exampleVi = exampleVi.blankToNull(),
    )

/** `NewsRules.MaxReadingSeconds` on the backend. */
internal const val MAX_READING_SECONDS = 1_000_000

/** `NewsRules.Dictation` on the backend. */
private const val MAX_DICTATION_ATTEMPTS = 10_000

private fun String?.blankToNull(): String? = this?.takeIf(String::isNotBlank)

/** ISO instants; a .NET DateTime without an offset is UTC here (the API only returns UTC). */
internal fun String?.toInstantOrNull(): Instant? {
    val value = this?.takeIf(String::isNotBlank) ?: return null
    return try {
        Instant.parse(value)
    } catch (_: DateTimeParseException) {
        try {
            LocalDateTime.parse(value).toInstant(ZoneOffset.UTC)
        } catch (_: DateTimeParseException) {
            null
        }
    }
}
