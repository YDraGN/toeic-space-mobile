package com.toeicspace.android.feature.dictation.domain

/**
 * Basic mode learns words in between sentences: each round only the new words of the next 2–3
 * sentences (a sentence with many new words stands alone), never the whole course at once.
 * [start] and [end] are 0-based sentence indexes, [end] inclusive.
 */
data class VocabChunk(
    val start: Int,
    val end: Int,
    val words: List<DictationVocabWord>,
)

private const val MAX_SENTENCES = 3
private const val MAX_WORDS = 8
private const val LONG_SENTENCE_WORDS = 5

/** Port of the web's `planVocabChunks`; rounds without new words are left out. */
fun planVocabChunks(
    words: List<DictationVocabWord>,
    total: Int,
): List<VocabChunk> {
    val bySentence = List(total.coerceAtLeast(0)) { mutableListOf<DictationVocabWord>() }
    words.forEach { word -> bySentence.getOrNull(word.sentence - 1)?.add(word) }
    val chunks = mutableListOf<VocabChunk>()
    var i = 0
    while (i < bySentence.size) {
        val start = i
        val list = bySentence[i].toMutableList()
        i++
        if (list.size < LONG_SENTENCE_WORDS) {
            while (
                i < bySentence.size &&
                i - start < MAX_SENTENCES &&
                bySentence[i].size < LONG_SENTENCE_WORDS &&
                list.size + bySentence[i].size <= MAX_WORDS
            ) {
                list += bySentence[i]
                i++
            }
        }
        if (list.isNotEmpty()) chunks += VocabChunk(start, i - 1, list)
    }
    return chunks
}
