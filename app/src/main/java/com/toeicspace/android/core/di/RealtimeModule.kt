package com.toeicspace.android.core.di

import com.toeicspace.android.BuildConfig
import com.toeicspace.android.core.datastore.SessionTokenStore
import com.toeicspace.android.core.network.TokenRefresher
import com.toeicspace.android.core.realtime.HubConnector
import com.toeicspace.android.core.realtime.SignalRHubConnector
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object RealtimeModule {
    @Provides
    @Singleton
    fun provideHubConnector(
        sessionTokenStore: SessionTokenStore,
        tokenRefresher: TokenRefresher,
    ): HubConnector =
        SignalRHubConnector(BuildConfig.API_BASE_URL, sessionTokenStore, tokenRefresher)
}
