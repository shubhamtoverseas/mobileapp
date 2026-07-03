package ai.maidmatch.api

import ai.maidmatch.BuildConfig
import ai.maidmatch.MaidMatchApp
import ai.maidmatch.R
import ai.maidmatch.`object`.Constants
import ai.maidmatch.`object`.DataStoreUtils
import ai.maidmatch.`object`.JsonUtil
import ai.maidmatch.`object`.TAG
import android.content.Context
import android.util.Log
import com.jakewharton.retrofit2.converter.kotlinx.serialization.asConverterFactory
import okhttp3.Authenticator
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.Response
import okhttp3.Route
import retrofit2.Retrofit

/**
 * Centralised, transparent token refresh.
 *
 * OkHttp invokes [authenticate] whenever a request comes back with HTTP 401. We synchronously call
 * `refresh/token` with the expired token, persist the new one, and return the original request with the
 * refreshed `Authorization` header so OkHttp retries it automatically. This replaces the per-screen
 * `refreshToken()` methods that each detected 401 and re-fired their own API call.
 *
 * Notes:
 * - Runs on an OkHttp background thread, so the `runBlocking` reads/writes in [DataStoreUtils] are safe here.
 * - The refresh call uses a dedicated client WITHOUT this authenticator to avoid infinite recursion.
 * - Concurrent 401s are coalesced behind [lock]: only the first thread refreshes; the rest reuse the result.
 */
class TokenAuthenticator(private val context: Context) : Authenticator {

    /** Serialises concurrent refreshes so a burst of 401s triggers a single `refresh/token` call. */
    private val lock = Any()

    /** Retrofit service for the refresh call only — no authenticator attached (recursion guard). */
    private val refreshService: ApiService by lazy {
        val client = OkHttpClient.Builder().build()
        Retrofit.Builder()
            .client(client)
            .baseUrl(Constants.BASE_URL)
            .addConverterFactory(JsonUtil.instance.asConverterFactory("application/json".toMediaType()))
            .build()
            .create(ApiService::class.java)
    }

    override fun authenticate(route: Route?, response: Response): Request? {
        // Never try to refresh the refresh endpoint itself — that means the (already-expired) token can't be
        // renewed, so force a logout instead of looping.
        if (response.request.url.encodedPath.endsWith("refresh/token")) {
            forceSessionExpired()
            return null
        }

        // We've already retried once with a refreshed token and still got 401 — give up.
        if (responseCount(response) >= 2) {
            forceSessionExpired()
            return null
        }

        synchronized(lock) {
            val requestAuth = response.request.header("Authorization")
            val storedAuth = DataStoreUtils.getToken(context).takeIf { it.isNotEmpty() }

            // Another thread already refreshed while we were waiting on the lock — retry with the new token
            // instead of refreshing again.
            if (storedAuth != null && storedAuth != requestAuth) {
                return response.request.newBuilder()
                    .header("Authorization", storedAuth)
                    .build()
            }

            val newAuth = refreshToken(requestAuth)
            if (newAuth == null) {
                forceSessionExpired()
                return null
            }

            DataStoreUtils.putStringDataInPreferences(
                Constants.PREFERENCE_KEY_USER_TOKEN,
                newAuth,
                context
            )

            return response.request.newBuilder()
                .header("Authorization", newAuth)
                .build()
        }
    }

    /**
     * Synchronously calls `refresh/token` with the expired [oldAuth] header.
     * Returns the new `"bearer <token>"` value, or null if the refresh failed.
     */
    private fun refreshToken(oldAuth: String?): String? {
        return try {
            val refreshResponse = refreshService.refreshToken(oldAuth).execute()
            val body = refreshResponse.body()
            val newToken = body?.token
            if (refreshResponse.isSuccessful && body?.status == true && !newToken.isNullOrEmpty()) {
                "bearer $newToken"
            } else {
                if (BuildConfig.DEBUG) Log.e(TAG, "Token refresh rejected (http=${refreshResponse.code()} status=${body?.status})")
                null
            }
        } catch (e: Exception) {
            if (BuildConfig.DEBUG) Log.e(TAG, "Token refresh call failed", e)
            null
        }
    }

    /**
     * Refresh is impossible — clear the session and route the user back to login, reusing the app's existing
     * session-expired dialog (shown on the main thread via the foreground activity).
     */
    private fun forceSessionExpired() {
        val activity = MaidMatchApp.currentActivity ?: return
        activity.runOnUiThread {
            activity.suspendOnInfo(
                activity.getString(R.string.app_name),
                activity.getString(R.string.token_is_expired)
            )
        }
    }

    /** Number of times this request has already been (re)tried, by walking the prior-response chain. */
    private fun responseCount(response: Response): Int {
        var count = 1
        var prior = response.priorResponse
        while (prior != null) {
            count++
            prior = prior.priorResponse
        }
        return count
    }
}
