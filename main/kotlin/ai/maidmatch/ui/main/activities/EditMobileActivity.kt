package ai.maidmatch.ui.main.activities
import dagger.hilt.android.AndroidEntryPoint
import ai.maidmatch.utils.setBackgroundRes

import ai.maidmatch.MaidMatchApp
import ai.maidmatch.R
import ai.maidmatch.api.request.RequestBuilder
import ai.maidmatch.api.response.InternalStatus
import ai.maidmatch.base.BaseActivity
import ai.maidmatch.databinding.ActivityEditMobileBinding
import ai.maidmatch.enums.Nationality
import ai.maidmatch.models.MyExtraData
import ai.maidmatch.`object`.Constants
import ai.maidmatch.`object`.Constants.GPS_COUNTRY_CODE
import ai.maidmatch.`object`.Constants.GPS_COUNTRY_ISD_CODE
import ai.maidmatch.`object`.Constants.PREFERENCE_KEY_NATIONALITY
import ai.maidmatch.`object`.DataStoreUtils
import ai.maidmatch.`object`.IntentSerializationHelper.serializedExtra
import ai.maidmatch.`object`.IntentSerializationHelper.withSerialized
import ai.maidmatch.`object`.StringUtility
import ai.maidmatch.ui.worker.activities.HomeActivity
import ai.maidmatch.ui.worker.overseas.OverseasSuccessActivity
import ai.maidmatch.utils.Utils
import ai.maidmatch.viewmodel.UserViewModel
import android.content.Intent
import android.os.Bundle
import android.text.Editable
import android.text.TextWatcher
import android.view.View
import androidx.activity.OnBackPressedCallback
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.content.ContextCompat
import androidx.databinding.DataBindingUtil
import androidx.lifecycle.ViewModelProvider


@AndroidEntryPoint
class EditMobileActivity : BaseActivity() {

    lateinit var binding: ActivityEditMobileBinding
    lateinit var userModel: UserViewModel
    var request: RequestBuilder = RequestBuilder()
    var isUpdateMobile = false
    private var mobileNumber =""
    override fun onCreate(savedInstanceState: Bundle?) {
       super.onCreate(savedInstanceState)
        binding = DataBindingUtil.setContentView(this, R.layout.activity_edit_mobile)
        binding.clickListener = this
        if(intent.hasExtra(Constants.INTENT_KEY_DATA)){
            binding.txtMyName.text = getString(R.string.enter_mobile_no)
            binding.txtSubText.visibility = View.VISIBLE

        }else {
            binding.toolBar.tvTitle.text = resources.getText(R.string.change_phone_no)
            isUpdateMobile = true
        }
        binding.toolBar.ivBack.visibility = View.VISIBLE
        binding.clickListener = this
        statusBarColor(R.color.white)
        init()
        onBackPressedDispatcher.addCallback(this,onBackPressedCallback)
    }
    private val onBackPressedCallback = object : OnBackPressedCallback(true) {
        override fun handleOnBackPressed() {
            if (!isLocalWorker()){
                startActivity(
                    Intent(this@EditMobileActivity, HomeActivity::class.java)
                        .putExtra(Constants.INTENT_KEY_DATA_SEVEN, true))
                startAct(this@EditMobileActivity)
                finish()
           }
           finish()
        }
    }

    private fun init() {
        userModel = ViewModelProvider(this)[UserViewModel::class.java]
        observeLoaderAndError(userModel)

        binding.tvCode.text = getStringDataFromPreferences(GPS_COUNTRY_ISD_CODE)
        token = DataStoreUtils.getToken(this@EditMobileActivity).substringAfter("bearer ")

        if(getStringDataFromPreferences(Constants.PREFERENCE_KEY_USER_MOBILE)!=""){
            val parts = mobileNumber.split(" ")
            val numberPart = parts.getOrNull(1) ?: ""
            if(numberPart!="") {
                mobileNumber = getStringDataFromPreferences(Constants.PREFERENCE_KEY_USER_MOBILE)
            }
        }

        //on text change for mobile number
        binding.edtMobile.addTextChangedListener(object : TextWatcher {
            override fun afterTextChanged(s: Editable?) {
                val mobileNo = s.toString().trim()
                if (mobileNo.isNotEmpty()) {
                    binding.txtError.visibility = View.GONE
                    binding.llMobile.setBackgroundRes(R.drawable.drawable_border_primary_white_bg)
                }
                // Change button to blue when 8+ digits, grey otherwise
                if (mobileNo.length >= 8) {
                    binding.btnNext.setBackgroundRes(R.drawable.button_go_bg)
                } else {
                    binding.btnNext.setBackgroundRes(R.drawable.button_go_bg_grey)
                }
            }

            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {
            }

            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {
            }
        })
        setDataOnUI()
    }

    private fun setDataOnUI() {
        if(mobileNumber!="") {
            binding.tvCode.text =
                mobileNumber.split(" ")[0]
            binding.edtMobile.setText(
                mobileNumber.split(
                    " "
                )[1]
            )
        }
    }

    override fun onClick(view: View?) {
        when (view?.id) {
            R.id.ivBack -> {
                if (!isLocalWorker()){
                    startActivity(
                        Intent(this@EditMobileActivity, HomeActivity::class.java)
                            .putExtra(Constants.INTENT_KEY_DATA_SEVEN, true))
                    startAct(this@EditMobileActivity)
                }
                finish()
            }
            R.id.btnNext -> {
                updateMobileAPI()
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
    private fun updateMobileAPI() {
        val mobile = binding.edtMobile.text.toString().trim()
        val fullMobile = "${binding.tvCode.text} $mobile"

        // 1️⃣ Empty check
        if (!StringUtility.validateString(mobile)) {
            showError(getString(R.string.enter_mobile_no))
            return
        }

        // 2️⃣ Length check
        if (mobile.length < 8) {
            showError(getString(R.string.enter_valid_mobile_number))
            return
        }

        // 3️⃣ Same number check
        if (getStringDataFromPreferences(Constants.PREFERENCE_KEY_USER_MOBILE) == fullMobile) {
            showError(getString(R.string.pleasE_enter_new_mobile_number))
            return
        }

        // ✅ Passed validation
        hideError()
        editMobile()
    }

    private fun showError(message: String) {
        binding.txtError.text = message
        binding.txtError.visibility = View.VISIBLE
        binding.txtErrorNext.visibility = View.GONE
        binding.llMobile.setBackgroundRes(R.drawable.drawable_border_red)
    }

    private fun hideError() {
        binding.txtError.visibility = View.GONE
        binding.txtErrorNext.visibility = View.GONE
    }

    private fun editMobile() {
        val mobile = binding.edtMobile.text.toString().trim()
        val request = RequestBuilder().apply {
            if (isLocalWorker()) {
                country_code_name = getStringDataFromPreferences(GPS_COUNTRY_CODE)
                country_code = getStringDataFromPreferences(GPS_COUNTRY_ISD_CODE)
            }
            mobile_number = mobile
            source ="mobile_update"
        }

        val isOverseas = !isLocalWorker()

        sendOTP(isOverseas, request)
    }

    private fun sendOTP(isOverseas: Boolean, request: RequestBuilder) {
        userModel.sendOTPEditMobile(request, isOverseas, this).observe(this) { result ->
            when (result.internalStatus) {
                InternalStatus.LOADING -> enableLoadingBar(true)

                InternalStatus.SUCCESS -> {
                    enableLoadingBar(false)
                    val data = result.data ?: return@observe

                    if (data.status == true) {
                        if (!isLocalWorker()) {
                            putStringDataInPreferences(
                                Constants.PREFERENCE_KEY_USER_MOBILE,
                                "${getStringDataFromPreferences(GPS_COUNTRY_ISD_CODE)} ${request.mobile_number}"
                            )
                            request.otp = 123456
                            apiMobileUpdate(request)
                        } else {
                            goToOTPScreen(
                                getStringDataFromPreferences(GPS_COUNTRY_ISD_CODE),
                                request.mobile_number
                            )
                        }
                    } else {
                        handleApiError(data.message.orEmpty(), result.statusCode)
                    }
                }

                InternalStatus.ERROR -> {
                    enableLoadingBar(false)
                    processError(result.errorMessage, result.exception, result.statusCode)
                }

                InternalStatus.IDLE -> Unit
            }
        }
    }

    private fun apiMobileUpdate(request: RequestBuilder) {
        userModel.sendOTPEditMobile(request, !isLocalWorker(), this).observe(this) { result ->
            when (result.internalStatus) {
                InternalStatus.LOADING -> enableLoadingBar(true)

                InternalStatus.SUCCESS -> {
                    enableLoadingBar(false)
                    val data = result.data ?: return@observe
                    if (data.status == true) {
                        if (!isLocalWorker()) {
                            if (!isUpdateMobile) {
                                // Overseas worker adding mobile for the first time: show final arrangements screen
                                val nationalityId = getIntDataFromPreferences(PREFERENCE_KEY_NATIONALITY)
                                val nationality = Nationality.fromId(nationalityId)
                                if (nationality == Nationality.Filipino || nationality == Nationality.Indonesian) {
                                    startActivity(
                                        OverseasSuccessActivity.newIntent(
                                            this@EditMobileActivity,
                                            nationality.loginCode,
                                            getString(R.string.overseas_login_popup)
                                        )
                                    )
                                    startAct(this@EditMobileActivity)
                                    finish()
                                } else {
                                    navigateToHome()
                                }
                            } else {
                                // Overseas worker changing mobile from My Account: go back to MyAccountActivity with toast
                                android.widget.Toast.makeText(
                                    this@EditMobileActivity,
                                    data.message.orEmpty(),
                                    android.widget.Toast.LENGTH_SHORT
                                ).show()
                                setResult(1005, Intent().withSerialized(Constants.INTENT_KEY_DATA, request))
                                finish()
                                endAct(this@EditMobileActivity)
                            }
                        } else if (isUpdateMobile) {
                            // Local worker updating mobile: go to verification
                            resultLauncher.launch(
                                Intent(
                                    this@EditMobileActivity,
                                    VerificationActivity::class.java
                                ).putExtra(Constants.INTENT_KEY_DATA, 1)
                                    .withSerialized(Constants.INTENT_KEY_DATA_THREE, request)
                            )
                            startAct(this@EditMobileActivity)
                        }
                    } else if (data.status == false) {
                        onInfo(data.message.orEmpty())
                    }
                }

                InternalStatus.ERROR -> {
                    enableLoadingBar(false)
                    processError(result.errorMessage, result.exception, result.statusCode)
                }

                InternalStatus.IDLE -> Unit
            }
        }
    }

    private fun handleApiError(message: String, code: Int?) {
        if (code == Constants.UNAUTHORIZED) {
            suspendOnInfo(getString(R.string.app_name_display), message)
        } else {
            onInfo(message)
        }
    }


    private fun goToOTPScreen(countryCode: String?, mobileNumber: String?) {
        val intent = Intent(this, UpdateMobileNumberActivity::class.java).apply {

            if (!isLocalWorker()) {
                putExtra(Constants.INTENT_KEY_DATA_TWO, true)
            }

            putExtra(Constants.INTENT_KEY_DATA, countryCode)
            putExtra(
                Constants.INTENT_KEY_DATA_THREE,
                "$countryCode $mobileNumber"
            )
        }

        resultLauncher.launch(intent)
        startAct(this)

    }

    private val resultLauncher =
        registerForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
            if (result.resultCode == 1005) {
                result.data?.serializedExtra<RequestBuilder>(Constants.INTENT_KEY_DATA)?.let { request ->
                    setResult(1005, Intent().withSerialized(Constants.INTENT_KEY_DATA, request))
                    finish()
                    endAct(this)
                }
            }
        }

}
