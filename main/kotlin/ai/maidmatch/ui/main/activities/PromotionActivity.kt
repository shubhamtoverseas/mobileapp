package ai.maidmatch.ui.main.activities
import dagger.hilt.android.AndroidEntryPoint

import ai.maidmatch.R
import ai.maidmatch.base.BaseActivity
import ai.maidmatch.databinding.ActivityPromotionWhatWeOfferBinding
import ai.maidmatch.`object`.Constants
import android.os.Bundle
import android.view.View
import androidx.activity.OnBackPressedCallback
import androidx.databinding.DataBindingUtil

@AndroidEntryPoint
class PromotionActivity : BaseActivity() {

    lateinit var binding: ActivityPromotionWhatWeOfferBinding
    private var whatWeOfferTitle =""
    private var whatWeOfferDescription =""
        override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = DataBindingUtil.setContentView(this, R.layout.activity_promotion_what_we_offer)
        statusBarColor(R.color.white)
        setDataToViews()
        onBackPressedDispatcher.addCallback(this,onBackPressedCallback)
    }
    private val onBackPressedCallback = object : OnBackPressedCallback(true) {
        override fun handleOnBackPressed() {
            finish()
        }
    }

    private fun setDataToViews() {
        if(intent.hasExtra(Constants.INTENT_KEY_DATA)) {
            whatWeOfferTitle = intent.getStringExtra(Constants.INTENT_KEY_DATA)!!
        }
        if(intent.hasExtra(Constants.INTENT_KEY_DATA_TWO)) {
            whatWeOfferDescription = intent.getStringExtra(Constants.INTENT_KEY_DATA_TWO)!!
        }
        binding.toolBar.tvTitle.text = getString(R.string.promotion)
        binding.btnContinue.text = resources.getString(R.string.back)
        binding.tvTitle.text = whatWeOfferTitle
        binding.tvDescription.text = whatWeOfferDescription
    }

    override fun onClick(view: View?) {
        super.onClick(view)
        when (view?.id) {
            R.id.btnContinue -> {
                finish()
            }
            R.id.ivBack -> {
                finish()
            }
        }
    }

}
