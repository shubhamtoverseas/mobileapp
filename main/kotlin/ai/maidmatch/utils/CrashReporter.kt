package ai.maidmatch.utils

import ai.maidmatch.BuildConfig
import android.util.Log
import com.google.firebase.crashlytics.FirebaseCrashlytics

/**
 * Single entry point for reporting handled (non-fatal) errors to Firebase Crashlytics.
 *
 * Fatal/uncaught crashes are already captured automatically by the Crashlytics SDK. This closes the
 * other half: caught exceptions that were previously only `printStackTrace()`-d or `Log.e`-d are
 * lost in release (no logcat access). Routing them here makes them visible in the Crashlytics
 * dashboard as non-fatals, with an optional breadcrumb message. In debug it still logs to logcat so
 * the local workflow is unchanged.
 */
object CrashReporter {
    private val crashlytics get() = FirebaseCrashlytics.getInstance()

    /** Records [throwable] as a non-fatal, with an optional [message] breadcrumb. */
    fun report(throwable: Throwable, message: String? = null) {
        message?.let { crashlytics.log(it) }
        crashlytics.recordException(throwable)
        if (BuildConfig.DEBUG) {
            Log.e("CrashReporter", message ?: throwable.message ?: "non-fatal", throwable)
        }
    }

    /** Adds a breadcrumb to the Crashlytics log (attached to the next crash/non-fatal). */
    fun log(message: String) {
        crashlytics.log(message)
        if (BuildConfig.DEBUG) Log.d("CrashReporter", message)
    }
}

/**
 * Records [this] throwable to Crashlytics as a non-fatal. Drop-in replacement for the bare
 * `printStackTrace()` calls so swallowed exceptions become visible in release.
 */
fun Throwable.reportNonFatal(message: String? = null) = CrashReporter.report(this, message)
