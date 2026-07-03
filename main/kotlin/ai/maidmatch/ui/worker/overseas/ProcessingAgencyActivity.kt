package ai.maidmatch.ui.worker.overseas
import dagger.hilt.android.AndroidEntryPoint
import ai.maidmatch.utils.setBackgroundRes

import ai.maidmatch.R
import ai.maidmatch.base.BaseActivity
import ai.maidmatch.databinding.ActivityProcessingAgencyBinding
import ai.maidmatch.models.LoginResponse
import ai.maidmatch.models.MyItem
import ai.maidmatch.ui.worker.activities.BasicInfoActivity
import ai.maidmatch.ui.worker.activities.HomeActivity
import ai.maidmatch.ui.worker.activities.Step1Activity
import ai.maidmatch.ui.worker.activities.Step2Activity
import ai.maidmatch.ui.worker.activities.Step3Activity
import ai.maidmatch.ui.worker.activities.Step4Activity
import ai.maidmatch.ui.worker.activities.Step5Activity
import ai.maidmatch.`object`.Constants
import ai.maidmatch.`object`.IntentSerializationHelper.serializedExtra
import android.content.Intent
import android.os.Bundle
import android.text.SpannableString
import android.text.Spanned
import android.text.TextPaint
import android.text.method.LinkMovementMethod
import android.text.style.ClickableSpan
import android.view.View
import androidx.activity.OnBackPressedCallback
import androidx.core.content.ContextCompat
import androidx.databinding.DataBindingUtil

@AndroidEntryPoint
class ProcessingAgencyActivity : BaseActivity() {

    lateinit var binding: ActivityProcessingAgencyBinding
    var response: LoginResponse? = LoginResponse()
    val fullText =
        getString(R.string.i_agree_to_this_agency_processing_my_application_and_accept_the_terms_conditions_and_privacy_policy)
    val spannable = SpannableString(fullText)

    val termsStart = fullText.indexOf("Terms & Conditions")
    val termsEnd = termsStart + "Terms & Conditions".length

    val privacyStart = fullText.indexOf(getString(R.string._privacy_policy))
    val privacyEnd = privacyStart + getString(R.string._privacy_policy).length

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = DataBindingUtil.setContentView(this, R.layout.activity_processing_agency)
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
        binding.clickListener = this
        statusBarColor(R.color.white)
    }

    private fun init() {
        binding.btnNext.setTextColor(
            ContextCompat.getColor(
                this@ProcessingAgencyActivity,
                R.color._C6C6C6
            )
        )
        binding.btnNext.setBackgroundRes(R.drawable.drawable_edittext_gray_round)
        if (intent.hasExtra(Constants.INTENT_KEY_DATA)) {
            response = intent.serializedExtra<LoginResponse>(Constants.INTENT_KEY_DATA)
        }
        if (intent.hasExtra(Constants.INTENT_KEY_DATA_TWO)) {
            val agencyDetails = intent.serializedExtra<MyItem>(Constants.INTENT_KEY_DATA_TWO)
            if(agencyDetails?.agency_license==""){
                agencyDetails.agency_license=="-"
            }
            binding.agencyDetailsTxt.text = buildString {
                append(agencyDetails?.agency_name)
                append("\n")
                append(getString(R.string.license_no))
                append(agencyDetails?.agency_license)
            }
        }

// Terms clickable span
        spannable.setSpan(object : ClickableSpan() {
            override fun onClick(widget: View) {
                // Open Terms & Conditions screen
                openWebView(Constants.TERMS_CONDITIONS)
            }

            override fun updateDrawState(ds: TextPaint) {
                super.updateDrawState(ds)
                ds.isUnderlineText = true
                ds.color = ContextCompat.getColor(this@ProcessingAgencyActivity, R.color._009AFA) // customize color
            }
        }, termsStart, termsEnd, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)

// Privacy clickable span
        spannable.setSpan(object : ClickableSpan() {
            override fun onClick(widget: View) {
                // Open Privacy Policy screen
                openWebView(Constants.PRIVACY_POLICY)
            }

            override fun updateDrawState(ds: TextPaint) {
                super.updateDrawState(ds)
                ds.isUnderlineText = true
                ds.color = ContextCompat.getColor(this@ProcessingAgencyActivity, R.color._009AFA)
            }
        }, privacyStart, privacyEnd, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)

        binding.tvTerms.text = spannable
        binding.tvTerms.movementMethod = LinkMovementMethod.getInstance()
        binding.tvTerms.setOnClickListener {
            binding.checkBox.isChecked = !binding.checkBox.isChecked
            updateContinueButton(binding.checkBox.isChecked)
        }

        binding.checkBox.setOnCheckedChangeListener { _, isChecked ->
            updateContinueButton(isChecked)
        }

    }

    override fun onClick(view: View?) {
        super.onClick(view)
        when (view?.id) {
            R.id.ivBack -> {
               finish()
            }
            R.id.btnNext -> {
                if(binding.checkBox.isChecked) {
                    response?.let {
                        when (it.worker?.step) {
                            0 -> {
                                switchActivity(
                                    Intent(
                                        this@ProcessingAgencyActivity,
                                        BasicInfoActivity::class.java
                                    ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK)
                                )
                            }

                            1 -> {
                                startActivity(
                                    Intent(
                                        this@ProcessingAgencyActivity,
                                        Step1Activity::class.java
                                    ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK)
                                )
                            }

                            2 -> {
                                startActivity(
                                    Intent(
                                        this@ProcessingAgencyActivity,
                                        Step2Activity::class.java
                                    ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK)

                                )
                            }

                            3 -> {
                                startActivity(
                                    Intent(
                                        this@ProcessingAgencyActivity,
                                        Step3Activity::class.java
                                    ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK)

                                )
                            }

                            4 -> {
                                startActivity(
                                    Intent(
                                        this@ProcessingAgencyActivity,
                                        Step4Activity::class.java
                                    ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK)

                                )
                            }

                            5 -> {
                                startActivity(
                                    Intent(
                                        this@ProcessingAgencyActivity,
                                        Step5Activity::class.java
                                    ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK)
                                )
                            }

                            else -> {

                                if (response!!.nationality == null) {

                                    switchActivity(
                                        Intent(
                                            this@ProcessingAgencyActivity,
                                            BasicInfoActivity::class.java
                                        ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK)
                                    )
                                }else{
                                    putIntDataInPreferences(
                                        Constants.PREFERENCE_KEY_NATIONALITY,
                                        response!!.worker?.nationality
                                    )
                                    startActivity(
                                        Intent(
                                            this@ProcessingAgencyActivity,
                                            HomeActivity::class.java
                                        ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK)
                                    )
                                }

                            }
                        }
                    }
                }
            }
        }
    }
    // Helper method for UI updates
    private fun updateContinueButton(isActive: Boolean) {
        val (textColorRes, backgroundRes) = if (isActive) {
            R.color.white to R.drawable.drawable_button_bg
        } else {
            R.color._C6C6C6 to R.drawable.drawable_edittext_gray_round
        }
        binding.btnNext.apply {
            setTextColor(ContextCompat.getColor(this@ProcessingAgencyActivity, textColorRes))
            background = ContextCompat.getDrawable(this@ProcessingAgencyActivity, backgroundRes)
        }

    }
}
