package ai.maidmatch.di

import ai.maidmatch.api.ApiService
import ai.maidmatch.utils.Utils
import android.content.Context
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import retrofit2.Retrofit
import javax.inject.Singleton

/**
 * Hilt graph for networking (AN-17 — introduce DI; provide Retrofit/OkHttp/ApiService as scoped
 * singletons). This is the single source of truth for the API client; it reuses the existing
 * [Utils.getRetrofit] builder so all configured behavior (token interceptor + Authenticator, retry
 * with backoff, disk cache, logging gating) is preserved exactly. It can be swapped in tests via
 * Hilt's `@TestInstallIn`.
 *
 * [ApiService] is consumed via constructor `@Inject` (ViewModels are `@HiltViewModel`) or field
 * `@Inject` in `@AndroidEntryPoint` screens — the old manual `ApiSingleTonCore` singleton is gone.
 */
@Module
@InstallIn(SingletonComponent::class)
object NetworkModule {

    @Provides
    @Singleton
    fun provideRetrofit(@ApplicationContext context: Context): Retrofit =
        Utils.getRetrofit(context)

    @Provides
    @Singleton
    fun provideApiService(retrofit: Retrofit): ApiService =
        retrofit.create(ApiService::class.java)
}
