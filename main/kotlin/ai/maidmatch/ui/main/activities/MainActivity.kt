package ai.maidmatch.ui.main.activities
import dagger.hilt.android.AndroidEntryPoint

import ai.maidmatch.R
import ai.maidmatch.base.BaseActivity
import ai.maidmatch.base.BaseFragment
import ai.maidmatch.databinding.ActivityMainBinding
import ai.maidmatch.enums.NotificationType
import ai.maidmatch.`object`.Constants
import ai.maidmatch.`object`.NotificationRouter
import ai.maidmatch.ui.employer.activities.HomeActivityEmployer
import ai.maidmatch.ui.worker.activities.BasicInfoActivity
import android.content.Intent
import android.os.Bundle
import android.util.Log
import androidx.databinding.DataBindingUtil
import androidx.lifecycle.lifecycleScope
import com.bumptech.glide.Glide
import com.bumptech.glide.load.DataSource
import com.bumptech.glide.load.engine.GlideException
import com.bumptech.glide.load.resource.gif.GifDrawable
import com.bumptech.glide.request.RequestListener
import com.bumptech.glide.request.target.Target
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch


@AndroidEntryPoint
class MainActivity : BaseActivity() {
    private val delayTime = 1000L
    lateinit var binding: ActivityMainBinding
    override fun onNewIntent(intent: Intent?) {
        super.onNewIntent(intent)
        NotificationRouter.route(this, intent)
       // processNotification(intent!!)
    }
    fun processNotification(intent:Intent){
        intent.extras?.let {
            bundle = it
            if (it.containsKey("type")) {
                val typeString = it.getString("type") ?: ""
                try {
                    val type = NotificationType.valueOf(typeString.uppercase())
                    // Overwrite type in bundle with enum name
                    bundle?.putString("type", type.name)
                    // Also keep dictionary if present
                    if(it.containsKey("dictionary")) {
                        val dictionary = it.getString("dictionary")
                        bundle?.putString("dictionary", dictionary)
                    }
                    if(bundle?.getString("type").toString() == "reschedule_request_send_by_worker"){
                        startActivity(Intent(this@MainActivity, HomeActivityEmployer::class.java)
                            .putExtra(Constants.INTENT_KEY_DATA_SIX, true))
                        startAct(this@MainActivity)
                    }else if(bundle?.getString("type").toString() == "qr_scanned_interview"){
                        BaseFragment.isQRInterviewComplete = true
                        startActivity(Intent(this@MainActivity, HomeActivityEmployer::class.java)
                            .putExtra(Constants.INTENT_KEY_DATA_SIX, true)
                            .putExtra(Constants.INTENT_KEY_DATA_TWO, 2))
                        startAct(this@MainActivity)
                    }
                    Log.e("Notification", "Parsed enum: $type")
                    Log.e("Notification redirect to home>>", bundle?.getString("type").toString())
                    Log.e("Notification dictionary>>", bundle?.getString("dictionary").toString())

                } catch (e: IllegalArgumentException) {
                    Log.e("Notification", "Unknown notification type: $typeString$e")
                }
            }
        }
    }


    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        statusBarColor(R.color.white)
        binding = DataBindingUtil.setContentView(this, R.layout.activity_main)
        processNotification(intent!!)
        Glide.with(this)
            .asGif()
            .load(R.drawable.ic_splash_anim)
            .listener(object : RequestListener<GifDrawable> {
                override fun onLoadFailed(
                    e: GlideException?,
                    model: Any?,
                    target: Target<GifDrawable>?,
                    isFirstResource: Boolean
                ): Boolean {
                    return false // Glide handles the error
                }

                override fun onResourceReady(
                    resource: GifDrawable,
                    model: Any?,
                    target: Target<GifDrawable>?,
                    dataSource: DataSource?,
                    isFirstResource: Boolean
                ): Boolean {
                    // ❗ Play GIF only once
                    resource.setLoopCount(1)

                    return false // Let Glide handle displaying it
                }
            }).into(binding.imageView)

        // Optimized Delay with Coroutine
        lifecycleScope.launch {
            delay(delayTime)
            handleNavigation()
        }
    }

    /**
     * Handles user navigation based on login status, role, and preferences
     */
    private fun handleNavigation() {
        if (!getBooleanDataFromPreferences(Constants.PREFERENCE_KEY_IS_LOGGED_IN)) {
            // User not logged in
            if (getBooleanDataFromPreferences(Constants.PREFERENCE_KEY_USER_IS_INTRO_COMPLETE)) {
                if (getIntDataFromPreferences(Constants.PREFERENCE_KEY_USER_ROLE) == Constants.HELPER) {
                    navigateTo(SignupWorkerActivity::class.java)
                } else {
                    navigateTo(SignupEmployerActivity::class.java)
                }
            } else {
                navigateTo(LanguageSelectActivity::class.java)
            }
        } else {
            // User logged in
            val userRole = getIntDataFromPreferences(Constants.PREFERENCE_KEY_USER_ROLE)
            val loginStep = getIntDataFromPreferences(Constants.PREFERENCE_KEY_LOGIN_STEP)

            if (userRole == Constants.HELPER) {
                if(loginStep>=1){
                    navigateHelper(loginStep)
                }
                else if(getIntDataFromPreferences(Constants.PREFERENCE_KEY_NATIONALITY)==0 ){
                    navigateTo(BasicInfoActivity::class.java)
                }else {
                    navigateHelper(loginStep)
                }
            } else {
                // Only route to step screens if employer is actively in job creation flow
                if (getBooleanDataFromPreferences(Constants.SIGN_UP_JOB_OFFER) && loginStep < 7) {
                    navigateEmployer(loginStep)
                } else {
                    // Employer already completed signup, skipped job creation, or any other case — go to home
                    navigateToHomeActivity(bundle, HomeActivityEmployer::class.java)
                }
            }
        }
        finish()
    }
}
