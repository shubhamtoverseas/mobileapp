package ai.maidmatch.ui.main.activities
import dagger.hilt.android.AndroidEntryPoint
import ai.maidmatch.utils.setBackgroundRes

import ai.maidmatch.BuildConfig
import ai.maidmatch.MaidMatchApp
import ai.maidmatch.R
import ai.maidmatch.api.request.RequestBuilder
import ai.maidmatch.api.request.SocialRequest
import ai.maidmatch.base.BaseActivity
import ai.maidmatch.databinding.ActivitySignupBinding
import ai.maidmatch.interfaces.SocialLoginCallback
import ai.maidmatch.models.LoginResponse
import ai.maidmatch.`object`.Constants
import ai.maidmatch.`object`.DataStoreUtils
import ai.maidmatch.`object`.FontManager
import ai.maidmatch.`object`.IntentSerializationHelper.withSerialized
import ai.maidmatch.`object`.JsonUtil
import ai.maidmatch.`object`.StringUtility
import ai.maidmatch.ui.employer.activities.HelperStartDateActivity
import ai.maidmatch.ui.employer.activities.HomeActivityEmployer
import ai.maidmatch.ui.employer.activities.Step1ActivityEmployer
import ai.maidmatch.ui.employer.activities.Step2ActivityEmployer
import ai.maidmatch.ui.employer.activities.Step3ActivityEmployer
import ai.maidmatch.ui.employer.activities.Step4ActivityEmployer
import ai.maidmatch.ui.employer.activities.Step5ActivityEmployer
import ai.maidmatch.ui.worker.activities.BasicInfoActivity
import ai.maidmatch.ui.worker.activities.HomeActivity
import ai.maidmatch.ui.worker.activities.Step1Activity
import ai.maidmatch.ui.worker.activities.Step2Activity
import ai.maidmatch.ui.worker.activities.Step3Activity
import ai.maidmatch.ui.worker.activities.Step4Activity
import ai.maidmatch.ui.worker.activities.Step5Activity
import ai.maidmatch.ui.worker.overseas.OverseasSignupLoginActivity
import ai.maidmatch.utils.Utils
import ai.maidmatch.utils.observeResource
import ai.maidmatch.viewmodel.UserViewModel
import android.content.Intent
import android.os.Bundle
import android.text.Editable
import android.text.TextWatcher
import android.util.Log
import android.view.View
import android.widget.AdapterView
import android.widget.ArrayAdapter
import androidx.activity.OnBackPressedCallback
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.content.ContextCompat
import androidx.databinding.DataBindingUtil
import androidx.lifecycle.ViewModelProvider
import com.google.android.gms.auth.api.Auth


@AndroidEntryPoint
class SignupEmployerActivity : BaseActivity(), SocialLoginCallback {

    lateinit var binding: ActivitySignupBinding
    private val socialRequest = SocialRequest()

    private var socialType: String = ""
    private var fromScreen: String = ""
    lateinit var userModel: UserViewModel
    var isSpinnerInitial = true

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = DataBindingUtil.setContentView(this, R.layout.activity_signup)
        FontManager.applyLocalizedFont(binding.root, this)
        binding.clickListener = this
        statusBarColor(R.color.white)
        init()
        Utils.removeAllNotifications(this)
        isSignupScreen = true
        onBackPressedDispatcher.addCallback(this,onBackPressedCallback)
    }
    private val onBackPressedCallback = object : OnBackPressedCallback(true) {
        override fun handleOnBackPressed() {
            finish()
        }
    }

    private fun init() {
        val versionName = BuildConfig.VERSION_NAME
        binding.appVersion.text = buildString {
            append("v")
            append(versionName)
        }
        if (intent.hasExtra(Constants.INTENT_KEY_DATA)) {
            fromScreen = intent.getStringExtra(Constants.INTENT_KEY_DATA)!!
        }
        putIntDataInPreferences(Constants.NEW_JOB_OFFER_ID,-1)
        putBooleanDataInPreferences(Constants.SIGN_UP_JOB_OFFER,false)
        putBooleanDataInPreferences(Constants.AUTO_LOCATE, true)
        userModel = ViewModelProvider(this)[UserViewModel::class.java]
        observeLoaderAndError(userModel)

        termsAndConditionsSpanText(binding.tvTermsConditionPrivacyPolicy)
        setSocialLoginCallback(this) // Set callback before calling fbLogin()

        val countryAbbreviations = arrayListOf("Auto Locate","HK", "MO")
        val adapter = ArrayAdapter(this, android.R.layout.simple_spinner_item, countryAbbreviations)
        adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item)
        binding.spinner.adapter = adapter
        binding.spinner.setSelection(0)
        // Handle item selection
        binding.spinner.onItemSelectedListener = object : AdapterView.OnItemSelectedListener {
            override fun onItemSelected(
                parent: AdapterView<*>?,
                view: View?,
                position: Int,
                id: Long) {
                if (isSpinnerInitial) {
                    isSpinnerInitial = false
                    return
                }

                if(position ==0)
                {
                    putBooleanDataInPreferences(Constants.AUTO_LOCATE, true)
                    startTrackingUserLocation()
                    return
                }

                putBooleanDataInPreferences(Constants.AUTO_LOCATE, false)
                stopLocationUpdates()
                val selectedCountry = countryAbbreviations[position]
                  // Log.e(TAG, "Country Code: $selectedCountry")
                putStringDataInPreferences(Constants.GPS_COUNTRY_ISD_CODE, getISDCodeFromCountryCode(selectedCountry))
                  // Log.e(TAG, "Country Code: "+getISDCodeFromCountryCode(selectedCountry))
                putStringDataInPreferences(Constants.GPS_COUNTRY_CODE, selectedCountry)
                binding.tvCode.text = getStringDataFromPreferences(Constants.GPS_COUNTRY_ISD_CODE)

            }

            override fun onNothingSelected(parent: AdapterView<*>?) {
                // Handle case where no item is selected
            }
        }

        //on text change for mobile number
        binding.edtMobile.addTextChangedListener(object : TextWatcher {
            override fun afterTextChanged(s: Editable?) {
                val mobileNo = s?.toString()?.trim() ?: ""
                if (mobileNo.length >= 8 || mobileNo.isEmpty()) {
                    // VALID → enable button
                    binding.txtError.visibility = View.GONE
                    if(mobileNo.length >= 8) {
                        binding.llMobile.setBackgroundRes(R.drawable.drawable_border_primary)
                        binding.btnGo.setBackgroundRes(R.drawable.button_go_bg)
                        binding.btnGo.isEnabled = true
                    }


                } else {
                    binding.llMobile.setBackgroundRes(R.drawable.editext_inner_shadow)

                    // INVALID → keep button greyed
                    binding.btnGo.setBackgroundRes(R.drawable.button_go_bg_grey)
                    binding.btnGo.isEnabled = false
                }
            }

            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}

            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {}
        })

    }
    fun loadSignupView(){
        binding.tvCode.text = getStringDataFromPreferences(Constants.GPS_COUNTRY_ISD_CODE)
    }

    override fun onClick(view: View?) {
        when (view?.id) {
            R.id.ivBack -> {
                finish()
            }
            R.id.txtEmail -> {
                startActivity(
                    Intent(
                        this@SignupEmployerActivity,
                        OverseasSignupLoginActivity::class.java
                    )
                )
                startAct(this)
                finish()
            }
            R.id.btnGo -> {
                if (Utils.isNetworkAvailableWithoutMessage(this)) {
                    checkLoginFields()
                } else {
                    internetDialogShow()
                }
            }
            R.id.llGoogle -> {
                if (Utils.isNetworkAvailableWithoutMessage(this)) {
                    socialType = "google"
                    googleLogin()
                } else {
                    internetDialogShow()
                }
            }
            R.id.llApple ->{
                if (Utils.isNetworkAvailableWithoutMessage(this)) {
                    socialType = "apple"
                    promptAppleSignIn()
                } else {
                    internetDialogShow()
                }
            }
            R.id.llFB -> {
                if (Utils.isNetworkAvailableWithoutMessage(this)) {
                    socialType = "facebook"
                    fbLogin()
                } else {
                    internetDialogShow()
                }
            }
        }
    }

    override fun onResume() {
        super.onResume()
        MaidMatchApp.currentActivity = this

        putBooleanDataInPreferences(Constants.PREFERENCE_KEY_IS_LOGGED_IN, false)

        if (!getBooleanDataFromPreferences(Constants.AUTO_LOCATE)){
            stopLocationUpdates()
        }
        if (Utils.isNetworkAvailableWithoutMessage(this)) {
            internetDialogDismiss()
        } else {
            internetDialogShow()
        }
    }


    override fun onSocialLoginSuccess(socialRequest: SocialRequest) {
        // Handle the received socialRequest data
        Log.d("LoginActivity", "Social Login Success: $socialRequest")
        apiSocialLogin(socialRequest) // Call API
    }

    var resultLauncher = registerForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
        if (result.resultCode == RESULT_OK) {
            val data: Intent? = result.data
            val resultData = Auth.GoogleSignInApi.getSignInResultFromIntent(data!!)
            if (resultData!!.isSuccess) {
                val account = resultData.signInAccount
                socialRequest.countryCode = getStringDataFromPreferences(Constants.GPS_COUNTRY_ISD_CODE)
                socialRequest.socialId =account?.id
                socialRequest.email = account?.email
                socialRequest.countryCodeName = getStringDataFromPreferences(Constants.GPS_COUNTRY_CODE)
                socialRequest.roleId = getIntDataFromPreferences(Constants.PREFERENCE_KEY_USER_ROLE)
                socialRequest.socialType = socialType
                apiSocialLogin(socialRequest)
            }
        }
    }


    private fun checkLoginFields() {
        if (!StringUtility.validateString(binding.edtMobile.text.toString().trim())) {
            binding.txtError.text = resources.getString(R.string.enter_mobile_no)
            binding.llMobile.setBackgroundRes(R.drawable.drawable_border_red)
            return
        }
        if (binding.edtMobile.text.toString().trim().length < 8) {

            binding.txtError.visibility = View.VISIBLE
            binding.txtError.text = resources.getString(R.string.enter_valid_mobile_number)
            binding.llMobile.setBackgroundRes(R.drawable.drawable_border_red)
            binding.btnGo.setBackgroundRes(R.drawable.button_go_bg_grey)

            return
        }
        //API call for login into App
        doLogin()
    }


    private fun doLogin() {
        val requestBuilder = RequestBuilder()
        requestBuilder.country_code = getStringDataFromPreferences(Constants.GPS_COUNTRY_ISD_CODE)
        requestBuilder.mobile_number = binding.edtMobile.text.toString().trim()
        requestBuilder.role_id = getIntDataFromPreferences(Constants.PREFERENCE_KEY_USER_ROLE)
        requestBuilder.social_id = ""
        requestBuilder.country_code_name = getStringDataFromPreferences(Constants.GPS_COUNTRY_CODE)
        requestBuilder.type = Constants.SIGN_UP
        apiLogin(requestBuilder)
    }

    private fun apiLogin(requestBuilder: RequestBuilder) {
        userModel.loginApi(requestBuilder, isOverseasLogin = false, isResetPassword = false).observeResource(this) {
                    if (it.data?.status != null) {
                        if (it.data.status!!) {
                            goToOTPScreen(it.data.dataObject!!.otpToken,
                                requestBuilder.mobile_number)
                        } else {
                            if (it.statusCode == Constants.UNAUTHORIZED) {
                                suspendOnInfo(
                                    resources.getString(R.string.app_name_display),
                                    it.data.message!!
                                )
                            } else {
                                if(it.data.message?.contains("Hong Kong and Macau", ignoreCase = true) == true){
                                    showSuccessDialog(
                                        it.data.message!!,
                                        resources.getString(R.string.back),
                                        10,
                                        this,
                                        1003
                                    )
                                }else{
                                    onInfo(it.data.message!!)
                                }
                            }
                        }
                    }
        }
    }

    private fun apiSocialLogin(model: SocialRequest) {
        userModel.socialLoginApi(model).observeResource(this) {
                    if (it.data?.status != null) {
                        if (it.data.status!!) {
                            if (it.data.token.isNullOrEmpty()) {
                                suspendOnInfo(
                                    resources.getString(R.string.app_name_display),
                                    it.data.message!!
                                )
                            }
                            else {
                                if(model.type== "google") {
                                    putIntDataInPreferences(
                                        Constants.PREFERENCE_KEY_USER_IS_GOOGLE_CONNECTED,
                                        1
                                    )
                                }
                                if(it.data.token!=null){

                                    handleResponse(it.data.token)
                                }

                                if(isLocalWorker()) {

                                    if(it.data.dataObject!!.mobileNumber!!.isEmpty()) {

                                        if (BuildConfig.DEBUG) Log.e("next screen 1"," .... "+it.data.dataObject!!.countryCodeName+" --- "+
                                                getStringDataFromPreferences(Constants.GPS_COUNTRY_CODE))
                                            model.nextScreenKey = "mobile_update"
                                        switchActivity(
                                            Intent(
                                                this@SignupEmployerActivity,
                                                SocialLoginActivity::class.java
                                            ).withSerialized(Constants.INTENT_KEY_DATA, model)
                                        )
                                    }else{
                                        if (BuildConfig.DEBUG) Log.e("next screen 3"," .... "+it.data.dataObject!!.countryCodeName+" --- "+
                                                getStringDataFromPreferences(Constants.GPS_COUNTRY_CODE))
                                        goSocialLoginScreen(it.data.dataObject, it.data.token)
                                    }
                                }
                                else{
                                    if (BuildConfig.DEBUG) Log.e("next screen 5"," .... "+it.data.dataObject!!.countryCodeName+" --- "+
                                            getStringDataFromPreferences(Constants.GPS_COUNTRY_CODE))
                                    goSocialLoginScreen(it.data.dataObject, it.data.token)
                                }
                            }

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

    private fun goSocialLoginScreen(response: LoginResponse?, token: String?) {

        putIntDataInPreferences(Constants.PREFERENCE_KEY_USER_ROLE, response?.roleId)
        putStringDataInPreferences(Constants.PREFERENCE_KEY_USER_EMAIL,response?.email)
        if (getIntDataFromPreferences(Constants.PREFERENCE_KEY_USER_ROLE) == Constants.HELPER) {
            putIntDataInPreferences(Constants.PREFERENCE_KEY_ID, response?.worker!!.id!!)
        }else{
            putIntDataInPreferences(Constants.PREFERENCE_KEY_ID, response?.employer!!.id!!)
        }
        DataStoreUtils.putIntDataInPreferences(
            Constants.PREFERENCE_KEY_NATIONALITY,
            response.nationality,
            this@SignupEmployerActivity
        )

        putStringDataInPreferences(Constants.PREFERENCE_KEY_SUR_NAME,response.worker?.surname)
        putStringDataInPreferences(Constants.PREFERENCE_KEY_USER_NAME,response.worker?.name)
        if(isLocalWorker()) {
            putStringDataInPreferences(
                Constants.PREFERENCE_KEY_USER_MOBILE,
                response.countryCode + " " + response.mobileNumber
            )
        }
        putStringDataInPreferences(
            Constants.PREFERENCE_KEY_USER_LOGIN_TYPE,
            socialType
        )
        if (getIntDataFromPreferences(Constants.PREFERENCE_KEY_USER_ROLE) == Constants.HELPER) {
            if (response.worker == null) {
                switchActivity(
                    Intent(
                        this@SignupEmployerActivity,
                        BasicInfoActivity::class.java
                    ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK)
                )
            } else {

                val json = JsonUtil.instance.encodeToString(response.worker)
                putStringDataInPreferences(Constants.PREFERENCE_KEY_USER_DATA, json)
                putStringDataInPreferences(Constants.PREFERENCE_KEY_USER_DATA, json)
                putStringDataInPreferences(
                    Constants.PREFERENCE_KEY_USER_NAME,
                    response.worker.name
                )
                putStringDataInPreferences(Constants.PREFERENCE_KEY_USER_IMAGE, response.image)
                putIntDataInPreferences(
                    Constants.PREFERENCE_KEY_PROFILE_UPDATE,
                    response.profileComplete
                )
                when (response.worker.step) {
                    0 -> {
                        switchActivity(
                            Intent(
                                this@SignupEmployerActivity,
                                BasicInfoActivity::class.java
                            ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK)
                        )
                    }
                    1 -> {
                        startActivity(
                            Intent(
                                this@SignupEmployerActivity,
                                Step1Activity::class.java
                            ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK)

                        )
                    }
                    2 -> {
                        startActivity(
                            Intent(
                                this@SignupEmployerActivity,
                                Step2Activity::class.java
                            ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK)

                        )
                    }
                    3 -> {
                        startActivity(
                            Intent(
                                this@SignupEmployerActivity,
                                Step3Activity::class.java
                            ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK)
                        )
                    }
                    4 -> {
                        startActivity(
                            Intent(
                                this@SignupEmployerActivity,
                                Step4Activity::class.java
                            ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK)

                        )
                    }
                    5 -> {
                        startActivity(
                            Intent(
                                this@SignupEmployerActivity,
                                Step5Activity::class.java
                            ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK)
                        )
                    }
                    else -> {
                        startActivity(
                            Intent(
                                this@SignupEmployerActivity,
                                HomeActivity::class.java
                            ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK)
                        )
                    }
                }
            }
            startAct(this)
            finish()
        } else {
            if (response.employer != null) {
                val json = JsonUtil.instance.encodeToString(response.employer)
                putStringDataInPreferences(Constants.PREFERENCE_KEY_USER_DATA, json)
            }
            if (response.employer!!.job == null) {
                putIntDataInPreferences(Constants.NEW_JOB_OFFER_ID,-1)
                switchActivityWithClearFlag(Intent(this, HelperStartDateActivity::class.java).putExtra(
                    Constants.INTENT_KEY_DATA, true))
            } else {
                putStringDataInPreferences(
                    Constants.PREFERENCE_KEY_USER_NAME,
                    response.employer.name
                )
                when (response.employer.job!!.step) {
                    1 -> {
                        switchActivityWithClearFlag(Intent(this, Step1ActivityEmployer::class.java))
                    }
                    2 -> {
                        switchActivityWithClearFlag(Intent(this, Step2ActivityEmployer::class.java))
                    }
                    3 -> {
                        switchActivityWithClearFlag(Intent(this, Step3ActivityEmployer::class.java))
                    }
                    4 -> {
                        switchActivityWithClearFlag(Intent(this, Step4ActivityEmployer::class.java))
                    }
                    5 -> {
                        switchActivityWithClearFlag(Intent(this, Step5ActivityEmployer::class.java))
                    }
                    6 -> {
                        switchActivityWithClearFlag(Intent(this, HomeActivityEmployer::class.java))
                    }
                    7 -> {
                        switchActivityWithClearFlag(Intent(this, HomeActivityEmployer::class.java))
                    }

                }
            }
        }
    }

    private fun handleResponse(token: String?) {
        putStringDataInPreferences(
            Constants.PREFERENCE_KEY_USER_TOKEN, "bearer " +
                    token
        )
    }


    private fun goToOTPScreen(token: String?, mobileNumber: String?) {
        switchActivity(
            Intent(
                this@SignupEmployerActivity,
                MobileVerifyActivity::class.java
            ).putExtra(Constants.INTENT_KEY_DATA, token)
             .putExtra(Constants.INTENT_KEY_DATA_THREE, "${getStringDataFromPreferences(Constants.GPS_COUNTRY_ISD_CODE)} $mobileNumber")
        )
    }
}
