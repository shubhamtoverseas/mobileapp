package ai.maidmatch.ui.main.activities
import dagger.hilt.android.AndroidEntryPoint

import ai.maidmatch.base.BaseActivity
import ai.maidmatch.ui.employer.activities.HomeActivityEmployer
import ai.maidmatch.ui.worker.activities.HomeActivity
import ai.maidmatch.`object`.Constants
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.util.Log

@AndroidEntryPoint
class DeepLinkHomeRouterActivity : BaseActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // We don't show UI here, just route and finish.
        routeToCorrectHome(intent?.data, intent)
        finish()    }

    override fun onNewIntent(intent: Intent?) {
        super.onNewIntent(intent)
        routeToCorrectHome(intent?.data, intent)
        finish()
    }

    private fun routeToCorrectHome(data: Uri?, sourceIntent: Intent?) {
        if (data == null) {
            openWorkerHome()
            return
        }
        Log.d("DeepLinkHomeRouter", "App link URI: $data")
        // NEW: type parameter from URL
        val typeFromUrl = data.getQueryParameter("type") // "worker" or "job"
        //  type = worker → Employer
        //  type = job    → Worker
        val roleFromType = when (typeFromUrl) {
            "worker" -> "employer"
            "job" -> "worker"
            else -> null
        }
        // Fallback if no type in URL
        val roleFromPrefs = when (
            getIntDataFromPreferences(Constants.PREFERENCE_KEY_USER_ROLE)) {
            Constants.HELPER -> "worker"
            Constants.EMPLOYER -> "employer"
            else -> null
        }
        // Highest priority → roleFromType (if URL contains type)
        val resolvedRole = roleFromType ?: roleFromPrefs

        val target = when (resolvedRole) {
            "employer" -> Intent(this, HomeActivityEmployer::class.java)
            "worker" -> Intent(this, HomeActivity::class.java)
            else -> Intent(this, HomeActivityEmployer::class.java)
        }.apply {
            setData(data) // correct setter
            sourceIntent?.extras?.let { putExtras(it) }
            addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP)
        }

        startActivity(target)
    }

    private fun openWorkerHome() {
        val intent = Intent(this, HomeActivity::class.java).apply {
            // Forward extras from the router activity’s own intent
            this@DeepLinkHomeRouterActivity.intent?.extras?.let { putExtras(it) }
            addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP)
        }
        startActivity(intent)
    }
}
