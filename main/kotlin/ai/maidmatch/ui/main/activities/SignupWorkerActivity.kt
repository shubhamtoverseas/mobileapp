package ai.maidmatch.ui.main.activities
import dagger.hilt.android.AndroidEntryPoint
import ai.maidmatch.utils.setBackgroundRes

import ai.maidmatch.BuildConfig
import ai.maidmatch.MaidMatchApp
import ai.maidmatch.R
import ai.maidmatch.api.request.RequestBuilder
import ai.maidmatch.api.request.SocialRequest
import ai.maidmatch.base.BaseActivity
import ai.maidmatch.databinding.ActivitySignupWorkerBinding
import ai.maidmatch.interfaces.SocialLoginCallback
import ai.maidmatch.models.LoginResponse
import ai.maidmatch.`object`.Constants
import ai.maidmatch.`object`.DataStoreUtils
import ai.maidmatch.`object`.FontManager
import ai.maidmatch.`object`.IntentSerializationHelper.withSerialized
import ai.maidmatch.`object`.StringUtility
import ai.maidmatch.ui.employer.activities.HelperStartDateActivity
import ai.maidmatch.ui.employer.activities.HomeActivityEmployer
import ai.maidmatch.ui.employer.activities.Step1ActivityEmployer
import ai.maidmatch.ui.employer.activities.Step2ActivityEmployer
import ai.maidmatch.ui.employer.activities.Step3ActivityEmployer
import ai.maidmatch.ui.employer.activities.Step4ActivityEmployer
import ai.maidmatch.ui.employer.activities.Step5ActivityEmployer
import ai.maidmatch.ui.worker.activities.AddNewExperienceActivity
import ai.maidmatch.ui.worker.activities.BasicInfoActivity
import ai.maidmatch.ui.worker.activities.HomeActivity
import ai.maidmatch.ui.worker.activities.Step1Activity
import ai.maidmatch.ui.worker.activities.Step2Activity
import ai.maidmatch.ui.worker.activities.Step3Activity
import ai.maidmatch.ui.worker.activities.Step3Activity.Companion.expCount
import ai.maidmatch.ui.worker.activities.Step4Activity
import ai.maidmatch.ui.worker.activities.Step5Activity
import ai.maidmatch.ui.worker.overseas.OverseasSignupLoginActivity
import ai.maidmatch.utils.DutySelectionState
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
import androidx.core.content.ContextCompat
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.databinding.DataBindingUtil
import androidx.lifecycle.ViewModelProvider
import com.google.firebase.auth.FirebaseAuth


@AndroidEntryPoint
class SignupWorkerActivity : BaseActivity(), SocialLoginCallback {

    lateinit var binding: ActivitySignupWorkerBinding
    private lateinit var auth: FirebaseAuth
    private var socialType: String = ""
    private var fromScreen: String = ""
    lateinit var userModel: UserViewModel

    private var isSpinnerInitialized = false
    private var lastSelectedPosition = -1


    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = DataBindingUtil.setContentView(this, R.layout.activity_signup_worker)
        FontManager.applyLocalizedFont(binding.root, this)
        binding.clickListener = this
        statusBarColor(R.color.white)
        auth = FirebaseAuth.getInstance()

        putBooleanDataInPreferences(Constants.AUTO_LOCATE, true)
        FontManager.applyLocalizedFont(binding.root,this)
        init()
        Utils.removeAllNotifications(this)
        termsAndConditionsSpanText(binding.tvTermsConditionPrivacyPolicy)

        isSignupScreen = true
        onBackPressedDispatcher.addCallback(this,onBackPressedCallback)
    }

    override fun onDestroy() {
        super.onDestroy()
        stopLocationUpdates()
    }

    fun loadSignUpView() {
     //   println(" country code in signup screen: "+getStringDataFromPreferences(Constants.GPS_COUNTRY_CODE))
        val countryCode = getStringDataFromPreferences(Constants.GPS_COUNTRY_CODE)
        if (countryCode == "HK" || countryCode == "MO") {
            binding.llMobile.visibility = View.VISIBLE
            binding.txtError.visibility = View.GONE
            binding.tvCode.text = getStringDataFromPreferences(Constants.GPS_COUNTRY_ISD_CODE)
        }
        else {
            binding.llMobile.visibility = View.GONE
            binding.txtError.visibility = View.GONE
            binding.llEmail.visibility = View.VISIBLE
            Utils.hideKeyboard(this@SignupWorkerActivity)
        }
    }

    private val onBackPressedCallback = object : OnBackPressedCallback(true) {
        override fun handleOnBackPressed() {
            finish()
        }
    }
    private fun init() {
        // Initialize FirebaseAuth
        FirebaseAuth.getInstance()

        if (intent.hasExtra(Constants.INTENT_KEY_DATA)) {
            fromScreen = intent.getStringExtra(Constants.INTENT_KEY_DATA)!!
        }
        userModel = ViewModelProvider(this)[UserViewModel::class.java]
        observeLoaderAndError(userModel)
        DutySelectionState.reset()

        setSocialLoginCallback(this) // Set callback before calling fbLogin()
        putBooleanDataInPreferences(Constants.AUTO_LOCATE, true)
        val versionName = BuildConfig.VERSION_NAME
        binding.appVersion.text = buildString {
        append("v")
        append(versionName)
        }
        val countryAbbreviations = arrayListOf("Auto-Locate", "HK", "MO", "PH", "ID")

        val adapter = ArrayAdapter(this, android.R.layout.simple_spinner_item, countryAbbreviations)
        adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item)

        binding.spinner.adapter = adapter
        binding.spinner.setSelection(0)

        binding.spinner.onItemSelectedListener = object : AdapterView.OnItemSelectedListener {

            override fun onItemSelected(
                parent: AdapterView<*>?,
                view: View?,
                position: Int,
                id: Long
            ) {

                // ✅ Ignore first automatic trigger
                if (!isSpinnerInitialized) {
                    isSpinnerInitialized = true
                    lastSelectedPosition = position
                    return
                }

                // ✅ Ignore duplicate selection
                if (position == lastSelectedPosition) return

                lastSelectedPosition = position

                if (position == 0) {

                    // =========================
                    // 🔥 AUTO LOCATION
                    // =========================
                    Log.d("AUTO_LOCATE", "Auto selected → restarting location")

                    putBooleanDataInPreferences(Constants.AUTO_LOCATE, true)

                    // ✅ Clear old manual values
                    putStringDataInPreferences(Constants.GPS_COUNTRY_CODE, "")
                    putStringDataInPreferences(Constants.GPS_COUNTRY_ISD_CODE, "")

                    // ✅ Restart location cleanly
                    stopLocationUpdates()
                    startTrackingUserLocation()



                } else {

                    // =========================
                    // 🔥 MANUAL LOCATION
                    // =========================
                    putBooleanDataInPreferences(Constants.AUTO_LOCATE, false)

                    // ✅ Stop all location updates
                    stopLocationUpdates()
                    stopPeriodicIpFetch()   // if using IP loop

                    val selectedCountry = countryAbbreviations[position]
                    val countryIsdCode = getISDCodeFromCountryCode(selectedCountry)

                    // ✅ Save manual selection
                    putStringDataInPreferences(Constants.GPS_COUNTRY_CODE, selectedCountry)
                    putStringDataInPreferences(Constants.GPS_COUNTRY_ISD_CODE, countryIsdCode)

                    Log.d("MANUAL_LOCATE", "Selected: $selectedCountry")

                    // ✅ Update UI immediately
                    redirectSignUp(selectedCountry)

                    // Optional: also update signup UI
                    loadSignUpView()
                }
            }

            override fun onNothingSelected(parent: AdapterView<*>?) {}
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
                    }
                    binding.btnGo.setBackgroundRes(R.drawable.button_go_bg)
                    binding.btnGo.isEnabled = true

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

        setupKeyboardHandling()
        loadSignUpView()
    }
    private fun setupKeyboardHandling() {
        binding.edtMobile.setOnFocusChangeListener { _, hasFocus ->
            if (hasFocus) {
                scrollMobileInputIntoView()
            }
        }

        binding.edtMobile.setOnClickListener {
            scrollMobileInputIntoView()
        }

        ViewCompat.setOnApplyWindowInsetsListener(binding.signupScrollView) { _, insets ->
            val imeVisible = insets.isVisible(WindowInsetsCompat.Type.ime())
            binding.viewShade.visibility = if (imeVisible) View.VISIBLE else View.GONE

            if (imeVisible && binding.edtMobile.hasFocus()) {
                scrollMobileInputIntoView()
            }

            insets
        }
        ViewCompat.requestApplyInsets(binding.signupScrollView)
    }

    private fun scrollMobileInputIntoView() {
        binding.signupScrollView.post {
            binding.signupScrollView.smoothScrollTo(0, binding.llMobile.top.coerceAtLeast(0))
        }
    }

   override fun onClick(view: View?) {
        when (view?.id) {
            R.id.ivBack -> {
                finish()
            }
            R.id.txtEmail -> {
                startActivity(
                    Intent(
                        this@SignupWorkerActivity,
                        OverseasSignupLoginActivity::class.java
                    )
                )
                startAct(this)
                finish()
            }
      /*      R.id.txtSignUp -> {
                if(getStringDataFromPreferences(Constants.GPS_COUNTRY_CODE)=="HK"||
                    getStringDataFromPreferences(Constants.GPS_COUNTRY_CODE)=="MO"){

                    startActivity(
                        Intent(
                            this@SignupWorkerActivity,
                            LoginWorkerActivity::class.java
                        ).putExtra(Constants.INTENT_KEY_DATA, "login")
                    )
                    startAct(this)
                    finish()
                }else{
                    startActivity(
                        Intent(
                            this@SignupWorkerActivity,
                            OverseasSignupLoginActivity::class.java
                        ).putExtra(Constants.INTENT_KEY_DATA, true)
                    )
                    startAct(this)
                    finish()
                }
            }*/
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
        if(!getBooleanDataFromPreferences(Constants.AUTO_LOCATE)){
            stopLocationUpdates()
        }else{
            startTrackingUserLocation()
        }
        if(Utils.isNetworkAvailableWithoutMessage(this)) {
            internetDialogDismiss()
        } else {
            internetDialogShow()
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
        requestBuilder.country_code_name =getStringDataFromPreferences(Constants.GPS_COUNTRY_CODE)
        apiLogin(requestBuilder)
    }

    private fun apiLogin(requestBuilder: RequestBuilder) {
        userModel.loginApi(requestBuilder, isOverseasLogin = false, isResetPassword = false).observeResource(this) {
                    if (it.data?.status != null) {
                        if (it.data.status!!) {
                            if(it.data.token!=null && it.data.token!!.isNotEmpty()){
                                token = it.data.token!!
                                goToOTPScreen(
                                    token,
                                    requestBuilder.mobile_number
                                )
                            }else {
                                goToOTPScreen(
                                    it.data.dataObject!!.otpToken,
                                    requestBuilder.mobile_number
                                )
                            }
                        }
                        else {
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
                                val inputCountryCode = model.countryCodeName ?: getStringDataFromPreferences(Constants.GPS_COUNTRY_CODE)
                                val responseCountryCode = it.data.dataObject!!.countryCodeName

                                if ((inputCountryCode == "HK" || inputCountryCode == "MO") &&
                                    !responseCountryCode.isNullOrEmpty() && responseCountryCode != inputCountryCode) {
                                    // Input is HK/MO but response differs → ask for local mobile number
                                    Log.e("SocialLogin", "Country code mismatch (HK/MO): input=$inputCountryCode, response=$responseCountryCode")
                                    model.nextScreenKey = "mobile_update"
                                    saveBasicUserDataFromAPI(it.data.dataObject, it.data.token)
                                    switchActivity(
                                        Intent(
                                            this@SignupWorkerActivity,
                                            SocialLoginActivity::class.java
                                        ).withSerialized(Constants.INTENT_KEY_DATA, model)
                                    )
                                    finish()
                                } else if (isLocalWorker()) {
                                    if (it.data.dataObject!!.mobileNumber!!.isEmpty()) {
                                        Log.e("SocialLogin", "Local worker with empty mobile: input=$inputCountryCode, response=$responseCountryCode")
                                        model.nextScreenKey = "mobile_update"
                                        saveBasicUserDataFromAPI(it.data.dataObject, it.data.token)
                                        switchActivity(
                                            Intent(
                                                this@SignupWorkerActivity,
                                                SocialLoginActivity::class.java
                                            ).withSerialized(Constants.INTENT_KEY_DATA, model)
                                        )
                                        finish()
                                    } else {
                                        goSocialLoginScreen(it.data.dataObject, it.data.token)
                                    }
                                } else {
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

                      }                   }
        }
    }

    private fun goSocialLoginScreen(response: LoginResponse?, token: String?) {
         saveBasicUserDataFromAPI(response, token)

        if(isLocalWorker()) {
            putStringDataInPreferences(
                Constants.PREFERENCE_KEY_USER_MOBILE,
                response!!.countryCode + " " + response.mobileNumber
            )
        }
        if (getIntDataFromPreferences(Constants.PREFERENCE_KEY_USER_ROLE) == Constants.HELPER) {
            handleWorkerResponse(response)
        } else {
            handleEmployerResponse(response)
        }
    }

    private fun saveBasicUserDataFromAPI(response: LoginResponse?, token: String?) {
        handleResponse(token)
        putIntDataInPreferences(Constants.PREFERENCE_KEY_USER_ROLE, response?.roleId)
        putStringDataInPreferences(Constants.PREFERENCE_KEY_USER_EMAIL,response?.email)
        putIntDataInPreferences(Constants.PREFERENCE_KEY_USER_ID,response?.worker!!.userId)
        putIntDataInPreferences(Constants.PREFERENCE_KEY_LOGIN_STEP,1)
        putStringDataInPreferences(Constants.PREFERENCE_KEY_SUR_NAME,response.worker.surname)
        putStringDataInPreferences(Constants.PREFERENCE_KEY_USER_NAME,response.worker.name)
        DataStoreUtils.putIntDataInPreferences(
            Constants.PREFERENCE_KEY_NATIONALITY,
            response.worker.nationality,
            this@SignupWorkerActivity
        )
        putStringDataInPreferences(
            Constants.PREFERENCE_KEY_USER_LOGIN_TYPE,
            socialType
        )
    }

    private fun handleWorkerResponse(response: LoginResponse?) {
        println("step>> "+response?.worker?.step)
        if (response!!.worker == null) {
            switchActivity(
                Intent(
                    this@SignupWorkerActivity,
                    BasicInfoActivity::class.java
                ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK)
            )
            finish()
        } else {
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
                0 -> switchActivityWithClearFlag(Intent(this, BasicInfoActivity::class.java))
                1 -> switchActivityWithClearFlag(Intent(this, Step1Activity::class.java))
                2 -> switchActivityWithClearFlag(Intent(this, Step2Activity::class.java))
                3 -> switchActivityWithClearFlag(Intent(this, Step3Activity::class.java))
                4 ->
                    if (isLocalWorker()) {
                        val savedExpCount = getIntDataFromPreferences("KEY_EXP_COUNT")
                        if (savedExpCount > 1) {
                            // Session restore: go directly to AddNewExperienceActivity
                            // It will fetch profile and load the largest experience
                            val intent = Intent(this, AddNewExperienceActivity::class.java)
                                .putExtra(Constants.INTENT_KEY_DATA_THREE, false)
                                .putExtra(Constants.INTENT_KEY_DATA_NINE, 4)
                                .putExtra("KEY_SESSION_RESTORE_FROM_BASE", true)
                                .putExtra(Constants.INTENT_KEY_EXP_NUMBER, savedExpCount)
                            startActivity(intent)
                        } else {
                            navigateTo(Step4Activity::class.java)
                        }

                    } else {
                        if(expCount==0 || expCount < 5 ){
                            val intent = Intent(this, AddNewExperienceActivity::class.java)
                                .putExtra(Constants.INTENT_KEY_DATA_THREE, true)
                                .putExtra(Constants.INTENT_KEY_DATA_NINE, 4)
                            startActivity(intent)
                        }
                         else {
                            navigateTo(Step5Activity::class.java)
                        }
                    }


                5 -> switchActivityWithClearFlag(Intent(this, Step5Activity::class.java))
                else -> switchActivityWithClearFlag(Intent(this, HomeActivity::class.java))
            }
        }
        startAct(this)
        finish()
    }

    private fun handleEmployerResponse(response: LoginResponse?) {
        if (response!!.employer!!.job == null) {
            switchActivityWithClearFlag(Intent(this, HelperStartDateActivity::class.java))
        } else {
            putStringDataInPreferences(
                Constants.PREFERENCE_KEY_USER_NAME,
                response.employer.name
            )
            when (response.employer.job!!.step) {
                1 -> switchActivityWithClearFlag(Intent(this, Step1ActivityEmployer::class.java))
                2 -> switchActivityWithClearFlag(Intent(this, Step2ActivityEmployer::class.java))
                3 -> switchActivityWithClearFlag(Intent(this, Step3ActivityEmployer::class.java))
                4 -> switchActivityWithClearFlag(Intent(this, Step4ActivityEmployer::class.java))
                5 -> switchActivityWithClearFlag(Intent(this, Step5ActivityEmployer::class.java))
                6 -> switchActivityWithClearFlag(Intent(this, HomeActivityEmployer::class.java))
                7 -> switchActivityWithClearFlag(Intent(this, HomeActivityEmployer::class.java))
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
                this@SignupWorkerActivity,
                MobileVerifyActivity::class.java
            ).putExtra(Constants.INTENT_KEY_DATA, token)
                .putExtra(Constants.INTENT_KEY_DATA_TWO, Constants.SIGN_UP)
                .putExtra(Constants.INTENT_KEY_DATA_THREE, getStringDataFromPreferences(Constants.GPS_COUNTRY_ISD_CODE) + " " + mobileNumber)
        )
    }

    override fun onSocialLoginSuccess(socialRequest: SocialRequest) {
        // Handle the received socialRequest data
        apiSocialLogin(socialRequest) // Call API
    }

}

