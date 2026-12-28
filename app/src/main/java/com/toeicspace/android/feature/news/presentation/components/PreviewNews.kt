package com.toeicspace.android.feature.news.presentation.components

import com.toeicspace.android.feature.news.domain.NewsArticle
import com.toeicspace.android.feature.news.domain.NewsArticleSummary
import com.toeicspace.android.feature.news.domain.NewsParagraph
import com.toeicspace.android.feature.news.domain.NewsSentence
import com.toeicspace.android.feature.news.domain.NewsStage
import com.toeicspace.android.feature.news.domain.NewsTopic
import com.toeicspace.android.feature.news.domain.NewsVocabularyItem
import com.toeicspace.android.feature.news.domain.WordLookup
import com.toeicspace.android.feature.news.domain.WordPartOfSpeech

/** Sample data for @Preview only. */
internal fun previewNewsSummary(
    index: Int,
    done: Boolean = false,
    readingSeconds: Int? = null,
) = NewsArticleSummary(
    slug = "voa-$index",
    titleEn = "Companies try four-day work weeks",
    titleVi = "Các công ty thử nghiệm tuần làm việc bốn ngày",
    summaryVi = "Nhiều doanh nghiệp đang thử cho nhân viên nghỉ thêm một ngày mỗi tuần.",
    sourceName = "VOA Learning English",
    publishedAt = null,
    stage = NewsStage.entries[index % NewsStage.entries.size],
    topic = NewsTopic.entries[index % NewsTopic.entries.size],
    minutes = 2 + index,
    wordCount = 320,
    coverUrl = null,
    coverAlt = null,
    featured = index == 0,
    done = done,
    readingSeconds = readingSeconds,
)

internal val PreviewNewsSummaries =
    listOf(
        previewNewsSummary(0),
        previewNewsSummary(1, done = true),
        previewNewsSummary(2, readingSeconds = 60),
        previewNewsSummary(3),
    )

internal val PreviewNewsArticle =
    NewsArticle(
        slug = "voa-1",
        titleEn = "Companies try four-day work weeks",
        titleVi = "Các công ty thử nghiệm tuần làm việc bốn ngày",
        summaryVi = "Nhiều doanh nghiệp đang thử cho nhân viên nghỉ thêm một ngày mỗi tuần.",
        stage = NewsStage.C3,
        topic = NewsTopic.BUSINESS,
        minutes = 3,
        wordCount = 420,
        sourceName = "VOA Learning English",
        sourceUrl = "https://learningenglish.voanews.com",
        author = "Anna Matteo",
        publishedAt = null,
        attribution = "VOA Learning English (public domain)",
        coverUrl = null,
        coverAlt = null,
        coverCredit = "Unsplash",
        paragraphs =
            listOf(
                NewsParagraph(
                    id = "p1",
                    sentences =
                        listOf(
                            NewsSentence(
                                id = "p1s1",
                                text = "More companies are testing a four-day work week.",
                                translation = "Nhiều công ty thử nghiệm tuần làm việc bốn ngày.",
                            ),
                            NewsSentence(
                                id = "p1s2",
                                text = "Workers say they feel less tired.",
                                translation = "Người lao động cho biết họ thấy bớt mệt hơn.",
                            ),
                        ),
                ),
                NewsParagraph(
                    id = "p2",
                    sentences =
                        listOf(
                            NewsSentence(
                                id = "p2s1",
                                text = "Managers report that productivity stayed the same.",
                                translation = "Các quản lý cho biết năng suất vẫn giữ nguyên.",
                            ),
                        ),
                ),
            ),
        vocabulary =
            listOf(
                NewsVocabularyItem("productivity", "/ˌprɒdʌkˈtɪvəti/", "n", "năng suất", "medium"),
                NewsVocabularyItem("manager", "/ˈmænɪdʒər/", "n", "người quản lý", "easy"),
            ),
    )

internal val PreviewWordLookup =
    WordLookup(
        text = "productivity",
        headword = "productivity",
        phonetic = "/ˌprɒdʌkˈtɪvəti/",
        partOfSpeech = WordPartOfSpeech.NOUN,
        meaningVi = "năng suất",
        definitionEn = "the rate at which goods are produced",
        example = "Productivity stayed the same.",
        exampleVi = "Năng suất vẫn giữ nguyên.",
    )
