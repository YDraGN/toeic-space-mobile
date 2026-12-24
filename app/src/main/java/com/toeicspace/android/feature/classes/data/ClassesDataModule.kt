package com.toeicspace.android.feature.classes.data

import com.toeicspace.android.feature.classes.data.remote.AssignmentApiService
import com.toeicspace.android.feature.classes.data.remote.AssignmentUploadApiService
import com.toeicspace.android.feature.classes.data.remote.ClassroomApiService
import com.toeicspace.android.feature.classes.data.repository.ClassAssignmentRepositoryImpl
import com.toeicspace.android.feature.classes.data.repository.ClassSessionRepositoryImpl
import com.toeicspace.android.feature.classes.data.repository.StudentClassRepositoryImpl
import com.toeicspace.android.feature.classes.domain.ClassAssignmentRepository
import com.toeicspace.android.feature.classes.domain.ClassSessionRepository
import com.toeicspace.android.feature.classes.domain.StudentClassRepository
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
                .newBuilder()
                .client(
                    okHttpClient
                        .newBuilder()
                        .readTimeout(UPLOAD_ANSWER_MINUTES, TimeUnit.MINUTES)
                        .build(),
                ).build()
                .create(AssignmentUploadApiService::class.java)

        @Provides
        @Singleton
        fun provideClassroomApiService(retrofit: Retrofit): ClassroomApiService =
            retrofit.create(ClassroomApiService::class.java)
    }
}
