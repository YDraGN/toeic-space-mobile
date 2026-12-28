package com.toeicspace.android.feature.classes.data

import android.content.Context
import android.database.Cursor
import android.provider.OpenableColumns
import androidx.core.net.toUri
import com.toeicspace.android.feature.classes.domain.PickedFile
import dagger.hilt.android.qualifiers.ApplicationContext
import java.io.FileNotFoundException
import java.io.IOException
import java.io.InputStream
import javax.inject.Inject

private const val UNKNOWN_SIZE = -1L

/** Reads files the student picked with the system file picker. */
interface AssignmentFileReader {
    /** Null when the file is gone or its app does not let it be read. */
    fun describe(uri: String): PickedFile?

    @Throws(IOException::class)
    fun open(uri: String): InputStream
}

internal class ContentFileReader
    @Inject
    constructor(
        @param:ApplicationContext private val context: Context,
    ) : AssignmentFileReader {
        override fun describe(uri: String): PickedFile? =
            try {
                context.contentResolver
                    .query(
                        uri.toUri(),
                        arrayOf(OpenableColumns.DISPLAY_NAME, OpenableColumns.SIZE),
                        null,
                        null,
                        null,
                    )?.use { cursor -> cursor.toPickedFile(uri) }
            } catch (_: SecurityException) {
                null
            } catch (_: IOException) {
                null
            }

        private fun Cursor.toPickedFile(uri: String): PickedFile? {
            if (!moveToFirst()) return null
            val nameIndex = getColumnIndex(OpenableColumns.DISPLAY_NAME)
            val sizeIndex = getColumnIndex(OpenableColumns.SIZE)
            val name = if (nameIndex >= 0) getString(nameIndex) else null
            val size =
                if (sizeIndex >= 0 && !isNull(sizeIndex)) getLong(sizeIndex) else measure(uri)
            return if (name == null || size == UNKNOWN_SIZE) null else PickedFile(uri, name, size)
        }

        /** Some providers leave the size out; the descriptor usually still knows it. */
        private fun measure(uri: String): Long =
            context.contentResolver
                .openAssetFileDescriptor(uri.toUri(), "r")
                ?.use { it.length }
                ?: UNKNOWN_SIZE

        override fun open(uri: String): InputStream =
            try {
                context.contentResolver.openInputStream(uri.toUri())
            } catch (exception: SecurityException) {
                // OkHttp only expects an IOException from a request body.
                throw IOException(exception)
            } ?: throw FileNotFoundException(uri)
    }
