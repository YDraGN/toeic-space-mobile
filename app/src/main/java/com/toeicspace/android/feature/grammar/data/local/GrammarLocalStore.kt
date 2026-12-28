package com.toeicspace.android.feature.grammar.data.local

import com.toeicspace.android.core.common.Dispatcher
import com.toeicspace.android.core.common.ToeicDispatchers
import com.toeicspace.android.feature.grammar.domain.LessonProgress
import com.toeicspace.android.feature.grammar.domain.StudyPosition
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlinx.serialization.Serializable
import java.io.File
import java.io.IOException
import javax.inject.Inject
import javax.inject.Qualifier

/** A guest's roadmap progress, kept on the device as the web keeps it in localStorage. */
@Serializable
data class GuestGrammarSnapshot(
    val lessons: Map<String, LessonProgress> = emptyMap(),
    val current: StudyPosition? = null,
)

/**
 * Text values by key for the grammar roadmap: the guest's progress and the last copy of each topic,
 * so a topic already opened can be read offline. The repository owns the JSON.
 */
interface GrammarLocalStore {
    suspend fun read(key: String): String?

    suspend fun write(
        key: String,
        value: String,
    )
}

@Qualifier
@Retention(AnnotationRetention.BINARY)
annotation class GrammarStoreDir

/** One file per key, written through a temporary file so a crash never leaves half a value. */
internal class FileGrammarLocalStore
    @Inject
    constructor(
        @GrammarStoreDir private val directory: File,
        @Dispatcher(ToeicDispatchers.IO) private val ioDispatcher: CoroutineDispatcher,
    ) : GrammarLocalStore {
        private val mutex = Mutex()

        override suspend fun read(key: String): String? =
            withContext(ioDispatcher) {
                mutex.withLock {
                    val file = fileOf(key)
                    try {
                        if (file.exists()) file.readText() else null
                    } catch (_: IOException) {
                        null
                    }
                }
            }

        override suspend fun write(
            key: String,
            value: String,
        ) = withContext(ioDispatcher) {
            mutex.withLock {
                try {
                    directory.mkdirs()
                    val target = fileOf(key)
                    val temp = File(directory, "${target.name}.tmp")
                    temp.writeText(value)
                    if (!temp.renameTo(target)) {
                        target.delete()
                        temp.renameTo(target)
                    }
                } catch (_: IOException) {
                    // A full disk only costs the offline copy; the screen already has the data.
                }
                Unit
            }
        }

        private fun fileOf(key: String) =
            File(directory, key.replace(UnsafeKeyChars, "_") + ".json")

        private companion object {
            val UnsafeKeyChars = Regex("[^A-Za-z0-9_-]")
        }
    }
