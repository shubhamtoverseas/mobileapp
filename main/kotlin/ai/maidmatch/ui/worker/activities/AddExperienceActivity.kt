package ai.maidmatch.ui.worker.activities
import dagger.hilt.android.AndroidEntryPoint
import ai.maidmatch.utils.setBackgroundRes

import ai.maidmatch.R
import ai.maidmatch.base.BaseActivity
import ai.maidmatch.databinding.ActivityAddExperienceBinding
import ai.maidmatch.models.ExperienceItem
import ai.maidmatch.`object`.Constants
import ai.maidmatch.`object`.IntentSerializationHelper.serializedExtra
import ai.maidmatch.`object`.IntentSerializationHelper.withSerialized
import ai.maidmatch.ui.worker.activities.Step3Activity.Companion.expCount
import android.content.Intent
import android.os.Bundle
import android.view.View
import androidx.activity.OnBackPressedCallback
import androidx.core.content.ContextCompat
import androidx.databinding.DataBindingUtil

@AndroidEntryPoint
class AddExperienceActivity : BaseActivity() {
    lateinit var binding: ActivityAddExperienceBinding
    val yes = 0
    val no = 1
    var isSelect = true
    private var myExpCount = 0 // Instance-level expCount to preserve back stack state
    private var workExperienceList = ArrayList<ExperienceItem>()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = DataBindingUtil.setContentView(this, R.layout.activity_add_experience)
        if (intent.hasExtra(Constants.INTENT_KEY_DATA_FIVE)) {
            workExperienceList = intent.serializedExtra<ArrayList<ExperienceItem>>(Constants.INTENT_KEY_DATA_FIVE) ?: arrayListOf()
        }
        myExpCount = expCount // Save this activity's expCount
        setUpToolBar()
        init()
        onBackPressedDispatcher.addCallback(this,onBackPressedCallback)
    }

    private fun setUpToolBar() {
        binding.toolBar.ivBack.visibility = View.VISIBLE
        binding.toolBar.tvTitle.visibility + View.GONE
        binding.clickListener = this
        statusBarColor(R.color.white)
    }

    private fun init() {

            if(expCount>1){
                binding.textView.text =
                    getString(R.string.would_you_like_to_add_another_past_work_experience)
            }
    }
    private val onBackPressedCallback = object : OnBackPressedCallback(true) {
        override fun handleOnBackPressed() {
            onbackPressEvents()
        }
    }
    private fun onbackPressEvents() {
            // Don't reset expCount — preserve the server-derived count
            finish()
    }

    override fun onResume() {
        super.onResume()
        // Restore this activity's expCount when coming back via back press
        expCount = myExpCount
    }

    override fun onClick(view: View?) {
        super.onClick(view)
        when (view?.id) {
            R.id.ivBack -> {
               onbackPressEvents()
            }
            R.id.txtYes -> {
                isSelect = true
                select(yes)
            }
            R.id.txtNo -> {
                isSelect = false
                select(no)
            }
            R.id.btnSubmit -> {
                if (isSelect) {
                    expCount++
                    startActivity(Intent(this@AddExperienceActivity, AddNewExperienceActivity::class.java)
                             .withSerialized(Constants.INTENT_KEY_DATA_EIGHT, workExperienceList)
                             .putExtra(Constants.INTENT_KEY_DATA_TWO, false)
                             .putExtra(Constants.INTENT_KEY_DATA_THREE, true)
                             .putExtra(Constants.INTENT_KEY_EXP_NUMBER, expCount)
                    )
                    startAct(this)
                    finish() // Remove from back stack so it doesn't appear on back navigation
                } else {
                    goToNextScreen()
                }
            }
        }
    }

    private fun select(status: Int) {
        if (status == yes) {
            binding.txtYes.setTextColor(ContextCompat.getColor(this, R.color.black))
            binding.txtNo.setTextColor(ContextCompat.getColor(this, R.color._898989))
            binding.txtNo.setBackgroundResource(0)
            binding.txtYes.setBackgroundRes(R.drawable.drawable_edit_text_bg_round)

        } else {
            binding.txtNo.setTextColor(ContextCompat.getColor(this, R.color.black))
            binding.txtYes.setTextColor(ContextCompat.getColor(this, R.color._898989))
            binding.txtYes.setBackgroundResource(0)
            binding.txtNo.setBackgroundRes(R.drawable.drawable_edit_text_bg_round)
        }
    }

    private fun goToNextScreen() {
//        if (fromProfile ) {
//            setResult(1001)
//            finish()
//        } else {
            putIntDataInPreferences(Constants.PREFERENCE_KEY_LOGIN_STEP, 5)
            startActivity(
                Intent(
                    this@AddExperienceActivity,
                    Step5Activity::class.java
                ).putExtra(Constants.INTENT_KEY_DATA, true)
            )
            startAct(this)
            finish()
 //       }
    }
}
