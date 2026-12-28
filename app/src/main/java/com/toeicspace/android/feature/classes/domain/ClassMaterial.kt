package com.toeicspace.android.feature.classes.domain

import java.time.Instant

enum class MaterialKind {
    LINK,
    DOCUMENT,
    IMAGE,
    AUDIO,
    VIDEO,
}

/** Something the teacher shared with the class: a file, or a link to another site. */
data class ClassMaterial(
    val id: String,
    val title: String,
    val description: String?,
    val kind: MaterialKind,
    /** Null when it belongs to the class as a whole. */
    val sessionId: String?,
    /** Null for a link. */
    val file: AssignmentFile?,
    /** Where a link leads, only when it is a web address. */
    val linkUrl: String?,
    val createdAt: Instant,
)
