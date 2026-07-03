package ai.maidmatch.ui.employer.activities
import dagger.hilt.android.AndroidEntryPoint

import ai.maidmatch.R
import ai.maidmatch.base.BaseActivity
import ai.maidmatch.databinding.ActivityThankYouNewApplicentBinding
import ai.maidmatch.`object`.FontManager
import android.os.Bundle
import android.view.View
import androidx.databinding.DataBindingUtil

@AndroidEntryPoint
class ThankYouActivityNewApplicant : BaseActivity() {

    lateinit var binding: ActivityThankYouNewApplicentBinding

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = DataBindingUtil.setContentView(this, R.layout.activity_thank_you_new_applicent)
        FontManager.applyLocalizedFont(binding.root, this)
        statusBarColor(R.color.white)
    }

    override fun onClick(view: View?) {
        super.onClick(view)
        when (view?.id) {
            R.id.btnContinue -> {

            }
            R.id.ivBack -> {
                finish()
            }
        }
    }
}
