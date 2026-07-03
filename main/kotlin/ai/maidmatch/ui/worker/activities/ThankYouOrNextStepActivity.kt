package ai.maidmatch.ui.worker.activities
import dagger.hilt.android.AndroidEntryPoint

import ai.maidmatch.R
import ai.maidmatch.base.BaseActivity
import ai.maidmatch.databinding.ActivityThankYouWorkerBinding
import ai.maidmatch.`object`.Constants
import ai.maidmatch.`object`.FontManager
import ai.maidmatch.ui.worker.overseas.MyApplicationActivity
import ai.maidmatch.ui.worker.overseas.MyApplicationActivity.Companion.indonesianPT
import ai.maidmatch.ui.worker.overseas.MyApplicationActivity.Companion.preDeparture
import ai.maidmatch.ui.worker.overseas.PassportActivity
import ai.maidmatch.utils.setBackgroundRes
import android.content.Intent
import android.os.Bundle
import android.view.View
import androidx.activity.OnBackPressedCallback
import androidx.core.content.res.ResourcesCompat
import androidx.databinding.DataBindingUtil

@AndroidEntryPoint
class ThankYouOrNextStepActivity : BaseActivity() {

    lateinit var binding: ActivityThankYouWorkerBinding
    private var messageValue =""
    private var initialSignUp = false
    private var accountManager = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = DataBindingUtil.setContentView(this, R.layout.activity_thank_you_worker)
        FontManager.applyLocalizedFont(binding.root,this)
        init()
        statusBarColor(R.color.white)
        onBackPressedDispatcher.addCallback(this,onBackPressedCallback)
    }
    private val onBackPressedCallback = object : OnBackPressedCallback(true) {
        override fun handleOnBackPressed() {
            if(preDeparture){
             //   preDeparture = false
                startActivity(Intent(this@ThankYouOrNextStepActivity, MyApplicationActivity::class.java))
                startAct(this@ThankYouOrNextStepActivity)
            }else if (!intent.hasExtra(Constants.INTENT_KEY_DATA)) {
                finish()
                endAct(this@ThankYouOrNextStepActivity)
            }else {
                finish()
            }
        }
    }
    private fun init() {
        statusBarColor(R.color.white)

        messageValue = intent.getStringExtra(Constants.INTENT_KEY_DATA).orEmpty()
        initialSignUp =  intent.getBooleanExtra(Constants.INTENT_KEY_DATA_FIVE, false)
        preDeparture = intent.getBooleanExtra(Constants.INTENT_KEY_DATA_THREE, false)
        accountManager = intent.getBooleanExtra(Constants.INTENT_KEY_DATA_FOUR, false)

        when {
            initialSignUp -> setupOverseasWorkerLayout()
            indonesianPT -> setupPreDepartureLayout()
            preDeparture -> setupPreDepartureLayout()
            accountManager -> setupJobOfferLayout()
            messageValue.isEmpty() -> setupDefaultLayout()

            else ->setupDefaultLayout()
        }
    }

    private fun setupOverseasWorkerLayout() = with(binding) {
       ptVerifiedLayout.ptVerified.visibility = View.GONE

        overseasWorkerLayout.visibility = View.VISIBLE
        tvTitle.text = getString(R.string.thank_you)
        tvDescription.text = messageValue
        toolBar.ivBack.visibility = View.GONE
        if(isLocalWorker())
            ivAlmostThere.setBackgroundRes(R.drawable.ic_start_hiring_job)
        else

            ivAlmostThere.setBackgroundRes(R.drawable.ic_new_match_pop)

        layoutNext.btnNext.setOnClickListener(this@ThankYouOrNextStepActivity)
    }

    private fun setupPreDepartureLayout() = with(binding.ptVerifiedLayout) {
        binding.overseasWorkerLayout.visibility = View.GONE
        ptVerified.visibility = View.VISIBLE
        layoutNext.btnNext.text = getString(R.string.my_application)
        layoutNext.btnNext.setOnClickListener(this@ThankYouOrNextStepActivity)
    }

    private fun setupJobOfferLayout() = with(binding.dialogJobOfferLayout) {
        binding.overseasWorkerLayout.visibility = View.GONE
        binding.ptVerifiedLayout.ptVerified.visibility = View.GONE

        dialogJobOffer.visibility = View.VISIBLE
        btnContinue.text = getString(R.string.back_to_main)
        tvTitleTwo.text = when {
            accountManager -> getString(R.string.thank_you_for_your_patience)
            intent.hasExtra(Constants.INTENT_KEY_DATA_TWO) ->
                intent.getStringExtra(Constants.INTENT_KEY_DATA_TWO).orEmpty()
            else -> getString(R.string.done)
        }
        tvDescriptionTwo.text = messageValue
        if(accountManager){
            ivAlmostThereTwo.visibility = View.GONE
            tvTitleTwo.typeface = ResourcesCompat.getFont(
                this@ThankYouOrNextStepActivity,
                R.font.cooper_light
            )
            tvDescriptionTwo.setPadding(32,0,32,0)
        }else {
            ivAlmostThereTwo.setBackgroundRes(R.drawable.ic_verify_mobile)
        }
        btnContinue.setOnClickListener(this@ThankYouOrNextStepActivity)
    }

    private fun setupDefaultLayout() = with(binding.dialogJobOfferLayout) {
        binding.overseasWorkerLayout.visibility = View.GONE
        dialogJobOffer.visibility = View.VISIBLE
        tvTitleTwo.text = getString(R.string.thank_you)
        tvDescriptionTwo.text = getString(R.string.once_a_referral_has_been_approved)
        btnContinue.text = getString(R.string.back_to_main)
        ivAlmostThereTwo.setBackgroundRes(R.drawable.ic_verify_mobile)
    }

    override fun onClick(view: View?) {
        super.onClick(view)
        when (view?.id) {
            R.id.ivBack -> finish()
            R.id.btnNext -> {
                if(binding.tvTitle.text.toString() ==getString(R.string.thank_you)){
                    if (isLocalWorker()){
                        val intent = Intent(this, HomeActivity::class.java).apply {
                            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK)
                        }
                        startActivity(intent)
                        finish()
                    }else{
                        navigateTo<PassportActivity>()
                    }
                }
         // println( "predeparture>> "+preDeparture)
           if(preDeparture||indonesianPT){
                   //  println( "predeparture "+" success")
                    endAct(this@ThankYouOrNextStepActivity)
                    startActivity(Intent(this@ThankYouOrNextStepActivity, MyApplicationActivity::class.java))
                    startAct(this@ThankYouOrNextStepActivity)
                }else if (!intent.hasExtra(Constants.INTENT_KEY_DATA)) {
                    endAct(this@ThankYouOrNextStepActivity)
                }else {
                    finish()
                }
            }
            R.id.btnContinue -> {
                val isGotIt = binding.dialogJobOfferLayout.tvTitleTwo.text.toString() == getString(R.string.got_it)
                if(isGotIt) {
                    navigateTo<MyApplicationActivity>()
                }else {
                    setResult(1003, intent)
                    finish()
                    endAct(this@ThankYouOrNextStepActivity)
                }
            }
        }
    }

    // Generic navigate helper
    private inline fun <reified T> navigateTo() {
        startActivity(Intent(this, T::class.java))
        startAct(this)
    }

}
