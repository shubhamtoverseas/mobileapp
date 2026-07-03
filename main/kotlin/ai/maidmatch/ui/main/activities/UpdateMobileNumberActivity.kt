package ai.maidmatch.ui.main.activities
import dagger.hilt.android.AndroidEntryPoint
import ai.maidmatch.utils.setBackgroundRes

import ai.maidmatch.MaidMatchApp
import ai.maidmatch.R
import ai.maidmatch.api.request.RequestBuilder
import ai.maidmatch.base.BaseActivity
import ai.maidmatch.databinding.ActivityUpdateMobileNumberBinding
import ai.maidmatch.enums.Nationality
import ai.maidmatch.`object`.Constants
import ai.maidmatch.`object`.Constants.GPS_COUNTRY_CODE
import ai.maidmatch.`object`.Constants.PREFERENCE_KEY_NATIONALITY
import ai.maidmatch.`object`.IntentSerializationHelper.serializedExtra
import ai.maidmatch.`object`.IntentSerializationHelper.withSerialized
import ai.maidmatch.`object`.StringUtility
import ai.maidmatch.ui.worker.activities.HomeActivity
import ai.maidmatch.ui.worker.overseas.OverseasSuccessActivity
import ai.maidmatch.utils.Utils
import ai.maidmatch.utils.observeResource
import ai.maidmatch.viewmodel.UserViewModel
import android.content.Intent
import android.os.Bundle
import android.text.Editable
import android.text.TextWatcher
import android.view.View
import android.widget.Toast
import androidx.activity.OnBackPressedCallback
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.content.ContextCompat
import androidx.databinding.DataBindingUtil
import androidx.lifecycle.ViewModelProvider


@AndroidEntryPoint
class UpdateMobileNumberActivity : BaseActivity() {
    lateinit var binding: ActivityUpdateMobileNumberBinding

    private var mobileNo = ""
    lateinit var userModel: UserViewModel
    private var isOverseas = false
    private var nextScreenKey = ""
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = DataBindingUtil.setContentView(this, R.layout.activity_update_mobile_number)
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
        if (intent.hasExtra(Constants.INTENT_KEY_DATA_SIX)) {
            nextScreenKey = intent.getStringExtra(Constants.INTENT_KEY_DATA_SIX)!!
        }
        if (intent.hasExtra(Constants.INTENT_KEY_DATA_THREE)) {
            mobileNo = intent.getStringExtra(Constants.INTENT_KEY_DATA_THREE)!!
            binding.txtMobile.text = buildString {
                append(resources.getString(R.string.code_sent))
                append(" ")
                append(mobileNo)
            }
        }
        if(intent.hasExtra(Constants.INTENT_KEY_DATA_TWO)){
            isOverseas = intent.getBooleanExtra(Constants.INTENT_KEY_DATA_TWO,false)
        }
        userModel = ViewModelProvider(this)[UserViewModel::class.java]
        observeLoaderAndError(userModel)

        //on text change for Code
        binding.edtCode.addTextChangedListener(object : TextWatcher {
            override fun afterTextChanged(s: Editable?) {
                val mobileNo = s.toString().trim()
                if (mobileNo.isEmpty() || mobileNo.isNotEmpty()) {
                    binding.txtError.visibility = View.GONE
                    binding.llCode.setBackgroundRes(R.drawable.editext_bg_default)
                    binding.btnNext.setBackgroundRes(R.drawable.button_go_bg)
                } else if (mobileNo.isNotEmpty() && mobileNo.length < 6) {
                    binding.txtError.visibility = View.VISIBLE
                    binding.txtError.text = resources.getString(R.string.enter_valid_mobile_number)
                    binding.llCode.setBackgroundRes(R.drawable.drawable_border_red)
                    binding.btnNext.setBackgroundRes(R.drawable.button_go_bg_grey)
                } else {
                    binding.txtError.visibility = View.GONE
                    binding.llCode.setBackgroundRes(R.drawable.drawable_border_primary)
                    binding.btnNext.setBackgroundRes(R.drawable.button_go_bg)
                }
            }

            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {
            }

            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {
            }
        })
    }


    override fun onClick(view: View?) {
        when (view?.id) {
            R.id.ivBack -> {
                finish()
            }
            R.id.btnNext -> {
                if (Utils.isNetworkAvailableWithoutMessage(this)) {
                    checkVerifyFields()
                } else {
                    internetDialogShow()
                }
            }
            R.id.llResendCode -> {
                if (Utils.isNetworkAvailableWithoutMessage(this@UpdateMobileNumberActivity)) {
                    resendOTP()
                } else {
                    internetDialogShow()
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

    private fun checkVerifyFields() {
        if (!StringUtility.validateString(binding.edtCode.text.toString().trim())) {
            binding.txtError.text = resources.getString(R.string.please_enter_mobile_number)
            binding.llCode.setBackgroundRes(R.drawable.drawable_border_red)
            return
        }
        if (binding.edtCode.text.toString().trim().length < 6) {
            binding.txtError.text = resources.getString(R.string.invalid)
            binding.llCode.setBackgroundRes(R.drawable.drawable_border_red)
            return
        }
        //API call for verify Mobile
        verifyMobile()
    }

    private fun verifyMobile() {
        val requestBuilder = RequestBuilder()
        if(isLocalWorker()) {
            requestBuilder.country_code = mobileNo.split(" ")[0]
            requestBuilder.country_code_name = getStringDataFromPreferences(GPS_COUNTRY_CODE)
        }
        requestBuilder.mobile_number = mobileNo.split(" ")[1]
        requestBuilder.source ="mobile_update"
        val code: String = binding.edtCode.text.toString().trim()
        requestBuilder.otp = code.toInt()
        apiMobileUpdate(requestBuilder)
    }

    private fun apiMobileUpdate(requestBuilder: RequestBuilder) {
        userModel.sendOTPEditMobile(requestBuilder, !isLocalWorker(),this).observeResource(this) {
                    if (it.data?.status != null) {
                        if (it.data.status!!) {
                            putStringDataInPreferences(
                                Constants.PREFERENCE_KEY_USER_MOBILE,
                                mobileNo.split(" ")[0] + " " + mobileNo.split(" ")[1]
                            )
                            if(nextScreenKey=="mobile_update"){
                                startActivity(
                                    Intent(this@UpdateMobileNumberActivity, HomeActivity::class.java)
                                        .putExtra(Constants.INTENT_KEY_DATA_SEVEN, true)

                                )
                                startAct(this@UpdateMobileNumberActivity)
                                finish()
                            }
                            else if(isOverseas) {
                                val nationalityId = getIntDataFromPreferences(PREFERENCE_KEY_NATIONALITY)
                                val nationality = Nationality.fromId(nationalityId)

                                if (nationality == Nationality.Filipino || nationality == Nationality.Indonesian) {
                                    startActivity(
                                        OverseasSuccessActivity.newIntent(
                                            this@UpdateMobileNumberActivity,
                                            nationality.loginCode,
                                            resources.getString(R.string.overseas_login_popup)
                                        )
                                    )
                                    startAct(this@UpdateMobileNumberActivity)
                                    finish()
                                }
                            }else {
                                goToNextScreen(requestBuilder)
                            }
                        } else {
                            onInfo(it.data.message)
                        }
                    }
        }
    }

    private fun goToNextScreen(request: RequestBuilder) {
        if (isLocalWorker()) {
            Toast.makeText(this@UpdateMobileNumberActivity,
                resources.getString(R.string.your_phone_number_has_been_successfully_changed),
                Toast.LENGTH_LONG)
                .show()
            val intent = Intent()
            intent.withSerialized(Constants.INTENT_KEY_DATA, request)
            setResult(1005, intent)
            finish()
            endAct(this)
        } else {
        resultLauncher.launch(
            Intent(
                this@UpdateMobileNumberActivity,
                VerificationActivity::class.java
            ).putExtra(Constants.INTENT_KEY_DATA, 1)
                .withSerialized(Constants.INTENT_KEY_DATA_THREE, request)
        )
        startAct(this)
        }
    }

    private fun resendOTP() {
        val requestBuilder = RequestBuilder()
        requestBuilder.country_code_name = getStringDataFromPreferences(GPS_COUNTRY_CODE)
        requestBuilder.country_code = mobileNo.split(" ")[0]
        requestBuilder.mobile_number = mobileNo.split(" ")[1]
        requestBuilder.source = "mobile_update"
        apiResendOTP(requestBuilder)
    }

    private fun apiResendOTP(requestBuilder: RequestBuilder) {
        userModel.sendOTPEditMobile(requestBuilder, false,this).observeResource(this) {
                    if (it.data?.status != null) {
                        if (it.data.status!!) {
                                onInfo(it.data.message!!)
                        } else {
                            if (it.statusCode == Constants.UNAUTHORIZED) {
                                suspendOnInfo(
                                    resources.getString(R.string.app_name_display),
                                    it.data.message!!
                                )
                            } else {
                                onInfo(it.data.message!!)
                            }

                        }
                    }
        }
    }

    var resultLauncher =
        registerForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
            if (result.resultCode == 1005) {
                if (result.data!!.hasExtra(Constants.INTENT_KEY_DATA)) {
                    val request: RequestBuilder =
                        result.data!!.serializedExtra<RequestBuilder>(Constants.INTENT_KEY_DATA)!!
                    val intent = Intent()
                    intent.withSerialized(Constants.INTENT_KEY_DATA, request)
                    setResult(1005, intent)
                    finish()
                    endAct(this)
                }
            }
        }
}
