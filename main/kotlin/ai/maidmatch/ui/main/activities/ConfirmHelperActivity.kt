package ai.maidmatch.ui.main.activities
import dagger.hilt.android.AndroidEntryPoint
 
 
import ai.maidmatch.MaidMatchApp
import ai.maidmatch.R
import ai.maidmatch.base.BaseActivity
import ai.maidmatch.databinding.ActivityConfirmHelperBinding
import ai.maidmatch.`object`.Constants
import ai.maidmatch.`object`.FontManager
import ai.maidmatch.utils.Utils
import android.content.Intent
import android.os.Bundle
import android.view.View
import androidx.activity.OnBackPressedCallback
import androidx.databinding.DataBindingUtil

@AndroidEntryPoint
class ConfirmHelperActivity : BaseActivity() {

    lateinit var binding: ActivityConfirmHelperBinding

    override fun onCreate(savedInstanceState: Bundle?) {
        hitScreenVisitEventByDefault = false
        super.onCreate(savedInstanceState)
        binding = DataBindingUtil.setContentView(this, R.layout.activity_confirm_helper)
        binding.clickListener = this
        statusBarColor(R.color.white)
        FontManager.applyLocalizedFont(binding.root,this)
        onBackPressedDispatcher.addCallback(this,onBackPressedCallback)
        setDataOnViews()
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

    private fun setDataOnViews() {
        when (getIntDataFromPreferences(Constants.PREFERENCE_KEY_USER_ROLE)) {
            Constants.HELPER -> {
                binding.txtYes.text = getString(R.string.yes_i_m_a_helper)
                binding.ivHelper.setImageResource(R.drawable.ic_helper_role)
            }
            Constants.EMPLOYEE -> {
                binding.txtYes.text = getString(R.string.yes_i_m_a_employer)
                binding.ivHelper.setImageResource(R.drawable.ic_employer_role)
            }
        }
    }

    override fun onClick(view: View?) {
        when (view?.id) {
            R.id.txtNo -> {
                finish()
            }
            R.id.txtYes -> {
                startActivity(
                    Intent(
                        this@ConfirmHelperActivity,
                        StartedActivity::class.java
                    )
                )
                startAct(this)
            }
        }
    }
    private val onBackPressedCallback = object : OnBackPressedCallback(true) {
        override fun handleOnBackPressed() {
            finish()
        }
    }

}
