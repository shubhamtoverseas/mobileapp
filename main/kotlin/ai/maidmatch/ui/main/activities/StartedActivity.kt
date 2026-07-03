package ai.maidmatch.ui.main.activities
import dagger.hilt.android.AndroidEntryPoint

import ai.maidmatch.MaidMatchApp
import ai.maidmatch.R
import ai.maidmatch.base.BaseActivity
import ai.maidmatch.databinding.ActivityStartedBinding
import ai.maidmatch.`object`.Constants
import ai.maidmatch.`object`.FontManager
import ai.maidmatch.utils.Utils
import android.content.Intent
import android.os.Bundle
import android.view.View
import androidx.activity.OnBackPressedCallback
import androidx.databinding.DataBindingUtil
import com.bumptech.glide.Glide


@AndroidEntryPoint
class StartedActivity : BaseActivity() {

    lateinit var binding: ActivityStartedBinding

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = DataBindingUtil.setContentView(this, R.layout.activity_started)
        FontManager.applyLocalizedFont(binding.root, this)
        binding.clickListener = this
        Glide.with(this)
        .load(R.drawable.started_anim) // Your animated WebP in res/drawable
        .into(binding.imageView5)
        statusBarColor(R.color._B6E5FC)
        onBackPressedDispatcher.addCallback(this,onBackPressedCallback)
    }
    private val onBackPressedCallback = object : OnBackPressedCallback(true) {
        override fun handleOnBackPressed() {
            finish()
        }
    }
    override fun onClick(view: View?) {
        when (view?.id) {
            R.id.ivBack -> {
                finish()
            }
            R.id.txtStarted -> {
                val userRole = getIntDataFromPreferences(Constants.PREFERENCE_KEY_USER_ROLE)
                if (userRole == Constants.HELPER) {
                    // Worker intro
                    startActivity(Intent(this@StartedActivity, IntroductionActivity::class.java).putExtra("role", "worker"))
                    startAct(this)
                } else {
                    // Employer intro
                    startActivity(Intent(this@StartedActivity, IntroductionActivity::class.java).putExtra("role", "employer"))
                    startAct(this)
                }
            }
        }
    }

    override fun onResume() {
        super.onResume()
        MaidMatchApp.currentActivity = this
        if (Utils.isNetworkAvailableWithoutMessage(this)) {
            internetDialogDismiss()
        } else {
            internetDialogShow()
        }
    }
}
