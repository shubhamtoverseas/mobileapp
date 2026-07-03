package ai.maidmatch.ui.employer.activities
import dagger.hilt.android.AndroidEntryPoint
import ai.maidmatch.utils.setBackgroundRes

import ai.maidmatch.R
import ai.maidmatch.base.BaseActivity
import ai.maidmatch.databinding.ActivityThankYouNewApplicentBinding
import ai.maidmatch.`object`.Constants
import ai.maidmatch.`object`.FontManager
import android.os.Bundle
import android.view.View
import androidx.activity.OnBackPressedCallback
import androidx.core.content.ContextCompat
import androidx.databinding.DataBindingUtil

@AndroidEntryPoint
class ThankYouActivityInterviewRequest : BaseActivity() {

    lateinit var binding: ActivityThankYouNewApplicentBinding

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = DataBindingUtil.setContentView(this, R.layout.activity_thank_you_new_applicent)
        FontManager.applyLocalizedFont(binding.root, this)
        statusBarColor(R.color.white)
        init()
    }

    private fun init() {
        if(getIntDataFromPreferences(Constants.PREFERENCE_KEY_USER_ROLE) == Constants.EMPLOYEE){
            binding.tvTitle.text = resources.getString(R.string.well_let_you_know_if_the_candidate_accepts)
            binding.ivAlmostThere.setBackgroundRes(R.drawable.ic_interview_again_popup)
        }else{
            binding.tvTitle.text = resources.getString(R.string.well_let_you_know_if_the_employer_accepts)
            binding.ivAlmostThere.setBackgroundRes(R.drawable.ic_no_conversations_list)
        }

        binding.btnContinue.text = resources.getString(R.string.got_it)

        onBackPressedDispatcher.addCallback(this,onBackPressedCallback)
    }
    private val onBackPressedCallback = object : OnBackPressedCallback(true) {
        override fun handleOnBackPressed() {
            setResult(1005)
            finish()
            endAct(this@ThankYouActivityInterviewRequest)
        }
    }

    override fun onClick(view: View?) {
        super.onClick(view)
        when (view?.id) {
            R.id.btnContinue -> {
                setResult(1005)
                finish()
                endAct(this)
            }
            R.id.ivBack -> {
                setResult(1005)
                finish()
                endAct(this)
            }
        }
    }
}
