package com.toeicspace.android.feature.exam.data

import com.toeicspace.android.BuildConfig
import com.toeicspace.android.feature.exam.data.remote.ExamApiService
import com.toeicspace.android.feature.exam.data.remote.MediaUrlResolver
import com.toeicspace.android.feature.exam.data.repository.ExamClock
import com.toeicspace.android.feature.exam.data.repository.ExamRepositoryImpl
import com.toeicspace.android.feature.exam.domain.ExamRepository
import dagger.Binds
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import okhttp3.HttpUrl.Companion.toHttpUrl
import okhttp3.OkHttpClient
import retrofit2.Retrofit
import java.util.concurrent.TimeUnit
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
internal abstract class ExamDataModule {
    @Binds
    @Singleton
    abstract fun bindExamRepository(impl: ExamRepositoryImpl): ExamRepository

    companion object {
        /**
         * Starting an attempt copies its media into the snapshot first: the server may spend up to
         * 240 s on a cold full test, so this client waits longer than the shared one. It shares the
         * connection pool, the auth interceptor and the authenticator.
         */
        private const val EXAM_TIMEOUT_SECONDS = 245L

        @Provides
        @Singleton
        fun provideExamApiService(
            retrofit: Retrofit,
            okHttpClient: OkHttpClient,
        ): ExamApiService =
            retrofit
                .newBuilder()
                .client(
                    okHttpClient
                        .newBuilder()
                        .readTimeout(EXAM_TIMEOUT_SECONDS, TimeUnit.SECONDS)
                        .callTimeout(EXAM_TIMEOUT_SECONDS, TimeUnit.SECONDS)
                        .build(),
                ).build()
                .create(ExamApiService::class.java)

        /** Practice media are served as `/assessment/api/v1/practice-media/{hash}` by the gateway. */
        @Provides
        fun provideMediaUrlResolver(): MediaUrlResolver {
            val base = BuildConfig.API_BASE_URL.toHttpUrl()
            return MediaUrlResolver { url ->
                url?.trim()?.takeIf { it.isNotEmpty() }?.let { base.resolve(it)?.toString() }
            }
        }

        @Provides
        fun provideExamClock(): ExamClock = ExamClock { System.currentTimeMillis() }
    }
}
