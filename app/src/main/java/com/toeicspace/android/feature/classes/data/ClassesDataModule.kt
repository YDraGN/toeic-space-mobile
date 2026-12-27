package com.toeicspace.android.feature.classes.data

import com.toeicspace.android.feature.classes.data.remote.AssignmentApiService
import com.toeicspace.android.feature.classes.data.remote.AssignmentUploadApiService
import com.toeicspace.android.feature.classes.data.remote.ClassLearningApiService
import com.toeicspace.android.feature.classes.data.remote.ClassPostApiService
import com.toeicspace.android.feature.classes.data.remote.ClassPostUploadApiService
import com.toeicspace.android.feature.classes.data.remote.ClassroomApiService
import com.toeicspace.android.feature.classes.data.repository.ClassAssignmentRepositoryImpl
import com.toeicspace.android.feature.classes.data.repository.ClassLearningRepositoryImpl
import com.toeicspace.android.feature.classes.data.repository.ClassPostRepositoryImpl
import com.toeicspace.android.feature.classes.data.repository.ClassSessionRepositoryImpl
import com.toeicspace.android.feature.classes.data.repository.StudentClassRepositoryImpl
import com.toeicspace.android.feature.classes.domain.ClassAssignmentRepository
import com.toeicspace.android.feature.classes.domain.ClassFeedUpdates
import com.toeicspace.android.feature.classes.domain.ClassMaterialRepository
import com.toeicspace.android.feature.classes.domain.ClassPostRepository
import com.toeicspace.android.feature.classes.domain.ClassResultsRepository
import com.toeicspace.android.feature.classes.domain.ClassSessionRepository
import com.toeicspace.android.feature.classes.domain.StudentClassRepository
import com.toeicspace.android.feature.classes.domain.StudyOverviewRepository
import dagger.Binds
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import okhttp3.OkHttpClient
import retrofit2.Retrofit
import java.util.concurrent.TimeUnit
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
internal abstract class ClassesDataModule {
    @Binds
    @Singleton
    abstract fun bindStudentClassRepository(
        impl: StudentClassRepositoryImpl,
    ): StudentClassRepository

    @Binds
    @Singleton
    abstract fun bindClassSessionRepository(
        impl: ClassSessionRepositoryImpl,
    ): ClassSessionRepository

    @Binds
    @Singleton
    abstract fun bindClassAssignmentRepository(
        impl: ClassAssignmentRepositoryImpl,
    ): ClassAssignmentRepository

    @Binds
    @Singleton
    abstract fun bindClassPostRepository(impl: ClassPostRepositoryImpl): ClassPostRepository

    @Binds
    abstract fun bindClassFeedUpdates(impl: HubClassFeedUpdates): ClassFeedUpdates

    @Binds
    abstract fun bindClassMaterialRepository(
        impl: ClassLearningRepositoryImpl,
    ): ClassMaterialRepository

    @Binds
    abstract fun bindClassResultsRepository(
        impl: ClassLearningRepositoryImpl,
    ): ClassResultsRepository

    @Binds
    abstract fun bindStudyOverviewRepository(
        impl: ClassLearningRepositoryImpl,
    ): StudyOverviewRepository

    @Binds
    abstract fun bindAssignmentFileReader(impl: ContentFileReader): AssignmentFileReader

    companion object {
        /** The server only answers once it has stored the whole file. */
        private const val UPLOAD_ANSWER_MINUTES = 5L

        @Provides
        @Singleton
        fun provideAssignmentApiService(retrofit: Retrofit): AssignmentApiService =
            retrofit.create(AssignmentApiService::class.java)

        @Provides
        @Singleton
        fun provideAssignmentUploadApiService(
            retrofit: Retrofit,
            okHttpClient: OkHttpClient,
        ): AssignmentUploadApiService =
            retrofit
                .waitingForUploads(okHttpClient)
                .create(AssignmentUploadApiService::class.java)

        @Provides
        @Singleton
        fun provideClassPostApiService(retrofit: Retrofit): ClassPostApiService =
            retrofit.create(ClassPostApiService::class.java)

        @Provides
        @Singleton
        fun provideClassPostUploadApiService(
            retrofit: Retrofit,
            okHttpClient: OkHttpClient,
        ): ClassPostUploadApiService =
            retrofit
                .waitingForUploads(okHttpClient)
                .create(ClassPostUploadApiService::class.java)

        private fun Retrofit.waitingForUploads(okHttpClient: OkHttpClient): Retrofit =
            newBuilder()
                .client(
                    okHttpClient
                        .newBuilder()
                        .readTimeout(UPLOAD_ANSWER_MINUTES, TimeUnit.MINUTES)
                        .build(),
                ).build()

        @Provides
        @Singleton
        fun provideClassLearningApiService(retrofit: Retrofit): ClassLearningApiService =
            retrofit.create(ClassLearningApiService::class.java)

        @Provides
        @Singleton
        fun provideClassroomApiService(retrofit: Retrofit): ClassroomApiService =
            retrofit.create(ClassroomApiService::class.java)
    }
}
