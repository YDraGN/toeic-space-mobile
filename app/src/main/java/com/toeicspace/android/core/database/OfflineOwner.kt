package com.toeicspace.android.core.database

import com.toeicspace.android.core.data.ignoringDatabaseErrors
import com.toeicspace.android.core.data.repository.SessionRepository
import com.toeicspace.android.core.model.SessionState
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.filterIsInstance
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import javax.inject.Inject

/** Rows opened without an account. Account ids are GUIDs, so none can be equal to it. */
internal const val GUEST_OWNER_ID = "guest"

/** Whose rows of the offline database may be read and written: the account, or the guest. */
class OfflineOwner
    @Inject
    constructor(
        sessionRepository: SessionRepository,
    ) {
        val id: Flow<String> =
            sessionRepository.session
                .filterIsInstance<SessionState.Ready>()
                .map { it.user?.id ?: GUEST_OWNER_ID }
                .distinctUntilChanged()

        val isGuest: Flow<Boolean> = id.map { it == GUEST_OWNER_ID }

        suspend fun currentId(): String = id.first()
    }

/**
 * Deletes what other accounts opened on this device as soon as the session changes, however it
 * ended (signed out, expired, another account), and once at each app start.
 */
class OfflineContentCleaner
    @Inject
    constructor(
        private val owner: OfflineOwner,
        private val vocabularyDao: VocabularyDao,
        private val newsDao: NewsDao,
    ) {
        /** Runs for as long as the app does. */
        suspend fun followSession() =
            owner.id.collect { ownerId ->
                ignoringDatabaseErrors { vocabularyDao.deleteOpenedSetsExceptOf(ownerId) }
                ignoringDatabaseErrors { newsDao.deleteOpenedArticlesExceptOf(ownerId) }
            }
    }
