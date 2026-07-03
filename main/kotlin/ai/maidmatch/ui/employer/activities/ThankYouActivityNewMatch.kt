package ai.maidmatch.ui.employer.activities
import dagger.hilt.android.AndroidEntryPoint

import ai.maidmatch.R
import ai.maidmatch.base.BaseActivity
import ai.maidmatch.databinding.ActivityThankYouNewMatchBinding
import ai.maidmatch.models.ApplicantsItem
import ai.maidmatch.`object`.Constants
import ai.maidmatch.`object`.FontManager
import ai.maidmatch.`object`.IntentSerializationHelper.serializedExtra
import android.content.Intent
import android.os.Bundle
import android.view.View
import androidx.activity.OnBackPressedCallback
import androidx.databinding.DataBindingUtil

@AndroidEntryPoint
class ThankYouActivityNewMatch : BaseActivity() {

    lateinit var binding: ActivityThankYouNewMatchBinding
    var applicantItem: ApplicantsItem? = ApplicantsItem()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = DataBindingUtil.setContentView(this, R.layout.activity_thank_you_new_match)
        statusBarColor(R.color.white)
        FontManager.applyLocalizedFont(binding.root, this)
        if (intent.hasExtra(Constants.INTENT_KEY_DATA)) {
            applicantItem = intent.serializedExtra<ApplicantsItem>(Constants.INTENT_KEY_DATA)
        }
        onBackPressedDispatcher.addCallback(this,onBackPressedCallback)
    }
    private val onBackPressedCallback = object : OnBackPressedCallback(true) {
        override fun handleOnBackPressed() {
            scheduleLater()
        }
    }

    override fun onClick(view: View?) {
        super.onClick(view)
        when (view?.id) {
            R.id.btnContinue -> {
                scheduleInterview()
            }
            R.id.tvLater -> {
                scheduleLater()
            }
            R.id.ivBack -> {
                scheduleLater()
            }
        }
    }
    private fun scheduleInterview() {
        openSelectInterviewDate(applicantItem = applicantItem)
        finish()
    }

    private fun scheduleLater(){
        startActivity(
            Intent(
                this@ThankYouActivityNewMatch,
                HomeActivityEmployer::class.java
            ).putExtra(Constants.INTENT_KEY_DATA_EIGHT, true)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK)
        )
        startAct(this)
        finish()
    }

}
