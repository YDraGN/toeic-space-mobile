package com.toeicspace.android.feature.classes.domain

import com.toeicspace.android.core.common.AppResult

interface ClassMaterialRepository {
    /** Newest first. */
    suspend fun getMaterials(classId: String): AppResult<List<ClassMaterial>>

    /** The class among [classIds] that has the material; null when none of them does. */
    suspend fun findClass(
        materialId: String,
        classIds: List<String>,
    ): AppResult<String?>

    /** Shows the file in the browser. Only valid for a few minutes, like [getDownloadUrl]. */
    suspend fun getViewUrl(
        classId: String,
        materialId: String,
    ): AppResult<String>

    /** Saves the file on the device. */
    suspend fun getDownloadUrl(
        classId: String,
        materialId: String,
    ): AppResult<String>
}
