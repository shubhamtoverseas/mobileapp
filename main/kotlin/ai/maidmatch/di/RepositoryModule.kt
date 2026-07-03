package ai.maidmatch.di

import ai.maidmatch.data.LookupRepository
import ai.maidmatch.data.RetrofitLookupRepository
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

/** Binds repository interfaces to their Retrofit-backed implementations (AN-17). */
@Module
@InstallIn(SingletonComponent::class)
abstract class RepositoryModule {
    @Binds
    @Singleton
    abstract fun bindLookupRepository(impl: RetrofitLookupRepository): LookupRepository
}
