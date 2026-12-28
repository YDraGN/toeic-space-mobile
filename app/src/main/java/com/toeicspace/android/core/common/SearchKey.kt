package com.toeicspace.android.core.common

import java.text.Normalizer

private val Marks = Regex("\\p{M}+")

/** How texts are compared in a search on this device: "Đời sống" is found by "doi song". */
fun String.searchKey(): String =
    Normalizer
        .normalize(trim(), Normalizer.Form.NFD)
        .replace(Marks, "")
        .lowercase()
        .replace('đ', 'd')

/** Every word of [query] is somewhere in one of the [texts]; a blank query matches everything. */
fun matchesSearch(
    query: String,
    vararg texts: String?,
): Boolean {
    val haystack = texts.filterNotNull().joinToString(" ") { it.searchKey() }
    return query.searchKey().split(' ').all { it in haystack }
}
