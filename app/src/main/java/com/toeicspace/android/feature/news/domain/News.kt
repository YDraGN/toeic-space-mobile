package com.toeicspace.android.feature.news.domain

import java.time.Instant

/** The five TOEIC stages of the news library (same milestones as the grammar roadmap). */
enum class NewsStage(
    val apiName: String,
    val score: String,
) {
    C1("c1", "250+"),
    C2("c2", "450+"),
    C3("c3", "650+"),
    C4("c4", "800+"),
    C5("c5", "990"),
    ;

    companion object {
        fun fromApi(value: String?): NewsStage? = entries.firstOrNull { it.apiName == value }
    }
}

/** The six topics of the news library, keyed by the backend slug. */
enum class NewsTopic(
    val apiName: String,
) {
    BUSINESS("business"),
    TECHNOLOGY("technology"),
    LIFESTYLE("lifestyle"),
    TRAVEL("travel"),
    ENVIRONMENT("environment"),
    EDUCATION("education"),
    ;

    companion object {
        fun fromApi(value: String?): NewsTopic? = entries.firstOrNull { it.apiName == value }
    }
}

/** Server-side list filters; null and blank values are not sent. */
data class NewsFilter(
    val search: String = "",
    val stage: NewsStage? = null,
    val topic: NewsTopic? = null,
)

/** One card of the article list. [done] and [readingSeconds] belong to the viewer (guest: local). */
data class NewsArticleSummary(
    val slug: String,
    val titleEn: String,
    val titleVi: String,
    val summaryVi: String?,
    val sourceName: String,
    val publishedAt: Instant?,
    val stage: NewsStage?,
    val topic: NewsTopic?,
    val minutes: Int,
    val wordCount: Int,
    val coverUrl: String?,
    val coverAlt: String?,
    val featured: Boolean,
    val done: Boolean,
    val readingSeconds: Int?,
) {
    /** Opened and read for a while, but not finished (the web's 20 second rule). */
    val inProgress: Boolean get() = !done && (readingSeconds ?: 0) > IN_PROGRESS_SECONDS

    companion object {
        const val IN_PROGRESS_SECONDS = 20
    }
}

data class NewsPage(
    val items: List<NewsArticleSummary>,
    val total: Int,
    val page: Int,
    val pageSize: Int,
    val doneCount: Int,
    val readingCount: Int,
) {
    val hasNextPage: Boolean get() = page * pageSize < total
}

data class NewsSentence(
    val id: String,
    val text: String,
    val translation: String,
)

data class NewsParagraph(
    val id: String,
    val sentences: List<NewsSentence>,
) {
    val text: String get() = sentences.joinToString(" ") { it.text }
    val translation: String get() = sentences.joinToString(" ") { it.translation }.trim()
}

data class NewsVocabularyItem(
    val word: String,
    val ipa: String,
    val partOfSpeech: String,
    val meaning: String,
    val level: String,
)

data class NewsArticle(
    val slug: String,
    val titleEn: String,
    val titleVi: String,
    val summaryVi: String?,
    val stage: NewsStage?,
    val topic: NewsTopic?,
    val minutes: Int,
    val wordCount: Int,
    val sourceName: String,
    val sourceUrl: String,
    val author: String?,
    val publishedAt: Instant?,
    val attribution: String,
    val coverUrl: String?,
    val coverAlt: String?,
    val coverCredit: String?,
    val paragraphs: List<NewsParagraph>,
    val vocabulary: List<NewsVocabularyItem>,
)

/** How the article body is shown. Only English and bilingual are stored on the server. */
enum class NewsReadingMode(
    val apiName: String?,
) {
    ENGLISH("english"),
    BILINGUAL("bilingual"),
    VIETNAMESE(null),
    ;

    companion object {
        fun fromApi(value: String?): NewsReadingMode? =
            entries.firstOrNull { it.apiName != null && it.apiName == value }

        fun fromName(value: String?): NewsReadingMode? = entries.firstOrNull { it.name == value }
    }
}

/**
 * Learner-wide reader settings stored on the server. The web writes all of them and `PUT state`
 * replaces the whole object, so the app sends back what it received and changes only [mode], [dark]
 * and [fontSize].
 */
data class NewsReaderSettings(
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

/** The signed-in learner's reading of one article. */
data class NewsReadingState(
    val slug: String,
    val done: Boolean,
    val readingSeconds: Int,
    val settings: NewsReaderSettings?,
    val settingsUpdatedAt: Instant?,
    /** Dictation progress by sentence id. */
    val dictation: Map<String, NewsDictationRecord> = emptyMap(),
    /** Words of the article's list the learner marked as known. */
    val knownWords: Set<String> = emptySet(),
)

/** How an article is laid out: like a printed paper, or like the rest of the app. */
enum class ReaderStyle { CLASSIC, MODERN }

/**
 * How the news reader looks. [isDark] is null until the learner picks one: the reader then follows
 * the app. The style stays on this device; the web has no such setting.
 */
data class ReaderLook(
    val style: ReaderStyle = ReaderStyle.CLASSIC,
    val isDark: Boolean? = null,
    val fontSize: Int = DEFAULT_FONT_SIZE,
) {
    val fontPercent: Int get() = fontSize * FULL_PERCENT / DEFAULT_FONT_SIZE

    fun resized(step: Int): ReaderLook =
        copy(fontSize = (fontSize + step).coerceIn(MIN_FONT_SIZE, MAX_FONT_SIZE))

    companion object {
        const val DEFAULT_FONT_SIZE = 17

        /** The server takes 15 to 26. */
        const val MIN_FONT_SIZE = 15
        const val MAX_FONT_SIZE = 26
        private const val FULL_PERCENT = 100
    }
}

/** The reader mode and look remembered on this device and when they were last chosen. */
data class LocalReaderMode(
    val mode: NewsReadingMode,
    val updatedAtMillis: Long,
    val look: ReaderLook = ReaderLook(),
)

/** What a guest read on this device, merged into the account after sign-in. */
data class GuestReading(
    val slug: String,
    val readingSeconds: Int,
    val completed: Boolean,
    val updatedAtMillis: Long,
    /** Dictation progress by sentence id. */
    val dictation: Map<String, NewsDictationRecord> = emptyMap(),
)

/** Reading progress of one article as this device knows it. */
data class NewsProgress(
    val done: Boolean,
    val readingSeconds: Int,
)

data class NewsMergeResult(
    val merged: Int,
    val skipped: Int,
)

/** Meaning of a tapped word, from the fast lookup tiers (never AI). */
data class WordLookup(
    val text: String,
    val headword: String,
    val phonetic: String?,
    val partOfSpeech: WordPartOfSpeech?,
    val meaningVi: String?,
    val definitionEn: String?,
    val example: String?,
    val exampleVi: String?,
) {
    val hasMeaning: Boolean get() = !meaningVi.isNullOrBlank() || !definitionEn.isNullOrBlank()
}

/** Backend `PartOfSpeech` enum, sent by name. */
enum class WordPartOfSpeech {
    NOUN,
    VERB,
    ADJECTIVE,
    ADVERB,
    PREPOSITION,
    CONJUNCTION,
    PRONOUN,
    DETERMINER,
    INTERJECTION,
    PHRASE,
    OTHER,
    ;

    companion object {
        fun fromApi(value: String?): WordPartOfSpeech? =
            entries.firstOrNull { it.name.equals(value, ignoreCase = true) }
    }
}
