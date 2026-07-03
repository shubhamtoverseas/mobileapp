package ai.maidmatch.ui.main.activities
import dagger.hilt.android.AndroidEntryPoint

import ai.maidmatch.R
import ai.maidmatch.base.BaseActivity
import ai.maidmatch.databinding.ActivitySettingsBinding
import ai.maidmatch.`object`.Constants
import ai.maidmatch.viewmodel.UserViewModel
import android.os.Bundle
import android.view.View
import androidx.activity.OnBackPressedCallback
import androidx.databinding.DataBindingUtil
import androidx.lifecycle.ViewModelProvider

@AndroidEntryPoint
class AboutUsActivity : BaseActivity() {

    lateinit var binding: ActivitySettingsBinding
    lateinit var userModel: UserViewModel

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = DataBindingUtil.setContentView(this, R.layout.activity_settings)
        setUpToolBar()
        init()
        onBackPressedDispatcher.addCallback(this,onBackPressedCallback)
    }
    private val onBackPressedCallback = object : OnBackPressedCallback(true) {
        override fun handleOnBackPressed() {
            finish()
        }
    }

    private fun setUpToolBar() {
        binding.toolBar.ivBack.visibility = View.VISIBLE
        binding.toolBar.tvTitle.text = resources.getText(R.string.about_us)
        binding.clickListener = this
        statusBarColor(R.color.white)
    }

    private fun init() {
        userModel = ViewModelProvider(this)[UserViewModel::class.java]
        observeLoaderAndError(userModel)
    }

    override fun onClick(view: View?) {
        when (view?.id) {
            R.id.ivBack -> {
                finish()
            }
            R.id.privacyPolicy -> {
                openWebView(Constants.PRIVACY_POLICY)
            }
            R.id.termsCondition -> {
                openWebView(Constants.TERMS_CONDITIONS)
            }
            R.id.aboutUs -> {
                openWebView(Constants.ABOUT_US)
            }
        }
    }
}
