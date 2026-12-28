package com.toeicspace.android.feature.vocabulary.data.local

import com.toeicspace.android.core.database.OfflineOwner
import com.toeicspace.android.feature.vocabulary.domain.WordOrigin
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.serialization.builtins.MapSerializer
import kotlinx.serialization.builtins.serializer
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Where each saved word came from, by saved word id. The server has no field for it, so it is
 * known only for words saved on this device, for each account apart.
 */
@Singleton
internal class WordOriginStore
    @Inject
    constructor(
        private val store: VocabularyLocalStore,
        private val owner: OfflineOwner,
    ) {
        private val mutex = Mutex()

        suspend fun getAll(): Map<String, WordOrigin> =
            read(key())
                .mapNotNull { (id, name) ->
                    WordOrigin.entries.firstOrNull { it.name == name }?.let { id to it }
                }.toMap()

        /** A word saved again keeps the place it was first met in. */
        suspend fun record(
            savedWordId: String,
            origin: WordOrigin,
        ) = change { names ->
            if (savedWordId in names) names else names + (savedWordId to origin.name)
        }

        suspend fun forget(savedWordId: String) = change { it - savedWordId }

        private suspend fun change(edit: (Map<String, String>) -> Map<String, String>) =
            mutex.withLock {
                val key = key()
                val old = read(key)
                val new = edit(old)
                if (new != old) store.write(key, Names, new)
            }

        private suspend fun read(key: String) = store.read(key, Names).orEmpty()

        private suspend fun key() = "word_origins_${owner.currentId()}"

        private companion object {
            val Names = MapSerializer(String.serializer(), String.serializer())
        }
    }
