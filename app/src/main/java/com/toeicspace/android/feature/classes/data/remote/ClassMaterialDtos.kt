package com.toeicspace.android.feature.classes.data.remote

import com.toeicspace.android.feature.classes.domain.AssignmentFile
import com.toeicspace.android.feature.classes.domain.ClassMaterial
import com.toeicspace.android.feature.classes.domain.MaterialKind
import kotlinx.serialization.Serializable
import java.time.Instant

@Serializable
internal data class ClassMaterialDto(
    val id: String,
    val title: String,
    val description: String? = null,
    val kind: String,
    val classSessionId: String? = null,
    val fileName: String? = null,
    val contentType: String? = null,
    val sizeBytes: Long? = null,
    val externalUrl: String? = null,
    val status: String = "Published",
    val createdAt: String,
    val accessUrl: String? = null,
)

@Serializable
internal data class MaterialDownloadDto(
    val downloadUrl: String,
)

private val WebAddress = Regex("https?://\\S+", RegexOption.IGNORE_CASE)

/** Null for a draft, or for a kind this version does not know. */
internal fun ClassMaterialDto.toDomain(): ClassMaterial? {
    if (status != "Published") return null
    val isLink = kind == "Link"
    if (!isLink && kind != "File") return null
    return ClassMaterial(
        id = id,
        title = title,
        description = description?.trim()?.ifEmpty { null },
        kind = if (isLink) MaterialKind.LINK else contentType.toFileKind(),
        sessionId = classSessionId,
        file = AssignmentFile(id, fileName ?: title, sizeBytes ?: 0).takeUnless { isLink },
        linkUrl = externalUrl?.trim()?.takeIf { isLink && WebAddress.matches(it) },
        createdAt = createdAt.toInstantOrNull() ?: Instant.EPOCH,
    )
}

private fun String?.toFileKind(): MaterialKind =
    when (this?.substringBefore('/')?.lowercase()) {
        "image" -> MaterialKind.IMAGE
        "audio" -> MaterialKind.AUDIO
        "video" -> MaterialKind.VIDEO
        else -> MaterialKind.DOCUMENT
    }
