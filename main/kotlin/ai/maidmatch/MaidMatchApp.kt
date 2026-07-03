package ai.maidmatch

import ai.maidmatch.api.NetworkStatusManager
import ai.maidmatch.base.BaseActivity
import ai.maidmatch.`object`.Constants
import android.app.Activity
import android.app.Application
import android.app.Application.ActivityLifecycleCallbacks
import android.app.NotificationChannel
import android.app.NotificationManager
import android.graphics.Bitmap
import android.os.Build
import android.os.Bundle
import android.util.Log
import android.webkit.WebView
import com.facebook.FacebookSdk
import com.facebook.LoggingBehavior
import com.facebook.appevents.AppEventsLogger
import com.lokalise.sdk.Lokalise
import com.lokalise.sdk.LokaliseFallbackStrategy
import com.lokalise.sdk.ota.LokaliseOtaUpdateCallback
import com.lokalise.sdk.ota.LokaliseOtaUpdateErrorType
import dagger.hilt.android.HiltAndroidApp
import io.socket.client.IO
import io.socket.client.Socket
import java.net.URISyntaxException

@HiltAndroidApp
class MaidMatchApp : Application(), ActivityLifecycleCallbacks {

    private var mSocket: Socket? = null

    companion object {
        var currentActivity: BaseActivity? = null
        var softUpdateDisable = false
        var bitmap: Bitmap? = null
        var softUpdateAvailConsume = false
        var LANGUAGE_CODE: String = Constants.ENGLISH_CODE

        private lateinit var instance: MaidMatchApp
        fun getInstance(): MaidMatchApp = instance
    }

    fun getSocket(): Socket? = mSocket

    override fun onCreate() {
        super.onCreate()
        instance = this
        NetworkStatusManager.init(this)
        // Facebook SDK Initzz
        FacebookSdk.setApplicationId(getString(R.string.facebook_app_id))
        FacebookSdk.setClientToken(getString(R.string.facebook_client_token))
        AppEventsLogger.activateApp(this)
        FacebookSdk.setIsDebugEnabled(true)
        FacebookSdk.addLoggingBehavior(LoggingBehavior.APP_EVENTS)
        registerActivityLifecycleCallbacks(this)
        // IGNORE_BUNDLE_DEFAULT_LANGUAGE: when the OTA bundle has no translation for the
        // current locale, fall back to the APK's bundled strings instead of the bundle's
        // default language (English). Required for Indonesian on Android 15/16 (targetSdk
        // 35+), where the locale code changed from "in" to "id" so the OTA lookup misses
        // the bundle's "in_ID" keys and would otherwise serve English everywhere.
        Lokalise.init(this,
            BuildConfig.LOKALISE_SDK_TOKEN,
            BuildConfig.LOKALISE_PROJECT_ID,
            LokaliseFallbackStrategy.IGNORE_BUNDLE_DEFAULT_LANGUAGE)
        Lokalise.logsEnabled = true // TEMP: diagnosing Indonesian OTA on Android 15; logs every string lookup + the locale it resolves
        Lokalise.isPreRelease = true
        Lokalise.updateTranslations()
        // Start updating translations (asynchronous)
        // Apply saved locale at startup
        Lokalise.addCallback(object : LokaliseOtaUpdateCallback {
            override fun onUpdateFailed(error: LokaliseOtaUpdateErrorType) {
                Log.e("LokaliseDebug", "Lokalise error: $error")
            }
            override fun onUpdateFailedNotEnoughSpace() {
                Log.e("Lokalise", "OTA update failed not enough space:")
            }
            override fun onUpdateNotNeeded() {
                Log.e("Lokalise", "OTA update not needed")
            }
            override fun onUpdated(oldBundleId: Long, newBundleId: Long) {
                Log.d("LokaliseDebug", "Lokalise updated. Current locale =")
            }
        })
        // Socket.IO Setup
        initSocket()
        createNotificationChannel()
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            WebView.setDataDirectorySuffix(BuildConfig.APPLICATION_ID)
        }
    }

    private fun initSocket() {
        try {


            val options = IO.Options()
            options.forceNew = false
            options.reconnection = true
            options.multiplex = false
            // Use the per-flavor chat host (AN-21) so staging doesn't connect to the prod socket.
            mSocket = IO.socket(Constants.CHAT_URL + "?EIO=3", options)
            mSocket?.connect()
        } catch (e: URISyntaxException) {
            throw RuntimeException(e)
        }
    }

    private fun createNotificationChannel() {
        val channelId = getString(R.string.default_notification_channel_id)
        val channelName = getString(R.string.app_name) // give user-friendly name
        val descriptionText = getString(R.string.app_name)

        val channel = NotificationChannel(
            channelId,
            channelName,
            NotificationManager.IMPORTANCE_HIGH
        ).apply {
            description = descriptionText
            enableLights(true)
            enableVibration(true)
        }

        val notificationManager =
            getSystemService(NOTIFICATION_SERVICE) as NotificationManager
        notificationManager.createNotificationChannel(channel)
    }
    // Activity lifecycle tracking
    override fun onActivityCreated(activity: Activity, savedInstanceState: Bundle?) {
        if (activity is BaseActivity) currentActivity = activity
    }

    override fun onActivityStarted(activity: Activity) {
        if (activity is BaseActivity) currentActivity = activity
    }

    override fun onActivityResumed(activity: Activity) {
        if (activity is BaseActivity) currentActivity = activity
    }

    override fun onActivityPaused(activity: Activity) {
        if (activity is BaseActivity) currentActivity = activity
    }

    override fun onActivityStopped(activity: Activity) {}
    override fun onActivitySaveInstanceState(activity: Activity, outState: Bundle) {}

    override fun onActivityDestroyed(activity: Activity) {
        // Clear the static reference so the destroyed Activity can be garbage-collected.
        // Guard with referential equality: during an A -> B transition B is created/resumed
        // before A is destroyed, so only null out when the destroyed Activity is the one held.
        if (currentActivity === activity) currentActivity = null
    }
}