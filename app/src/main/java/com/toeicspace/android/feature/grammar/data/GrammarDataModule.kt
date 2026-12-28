package com.toeicspace.android.feature.grammar.data

import android.content.Context
import com.toeicspace.android.feature.grammar.data.local.FileGrammarLocalStore
import com.toeicspace.android.feature.grammar.data.local.GrammarLocalStore
import com.toeicspace.android.feature.grammar.data.local.GrammarStoreDir
import com.toeicspace.android.feature.grammar.data.remote.GrammarApiService
import com.toeicspace.android.feature.grammar.data.remote.GrammarCommentApiService
import com.toeicspace.android.feature.grammar.data.repository.GrammarCommentRepositoryImpl
import com.toeicspace.android.feature.grammar.data.repository.GrammarRepositoryImpl
import com.toeicspace.android.feature.grammar.domain.GrammarCommentRepository
import com.toeicspace.android.feature.grammar.domain.GrammarRepository
import dagger.Binds
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import retrofit2.Retrofit
import java.io.File
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
internal abstract class GrammarDataModule {
    /** One instance: the progress it holds is shared by every grammar screen. */
    @Binds
    @Singleton
    abstract fun bindGrammarRepository(impl: GrammarRepositoryImpl): GrammarRepository

    @Binds
    @Singleton
    abstract fun bindGrammarLocalStore(impl: FileGrammarLocalStore): GrammarLocalStore

    @Binds
    abstract fun bindGrammarCommentRepository(
        impl: GrammarCommentRepositoryImpl,
    ): GrammarCommentRepository

    companion object {
        @Provides
        @Singleton
        fun provideGrammarApiService(retrofit: Retrofit): GrammarApiService =
            retrofit.create(GrammarApiService::class.java)

        @Provides
        @Singleton
        fun provideGrammarCommentApiService(retrofit: Retrofit): GrammarCommentApiService =
            retrofit.create(GrammarCommentApiService::class.java)

        /** App-private files, not the cache folder: a guest's progress lives here. */
        @Provides
        @GrammarStoreDir
        fun provideGrammarStoreDir(
            @ApplicationContext context: Context,
        ): File = File(context.filesDir, "grammar")
    }
}
