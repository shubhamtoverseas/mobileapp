package ai.maidmatch.ui.worker.overseas
import dagger.hilt.android.AndroidEntryPoint
import ai.maidmatch.utils.setBackgroundRes

import ai.maidmatch.R
import ai.maidmatch.api.request.RequestBuilder
import ai.maidmatch.base.BaseActivity
import ai.maidmatch.databinding.ActivitySignupOverseasBinding
import ai.maidmatch.enums.LoginState
import ai.maidmatch.models.LoginResponse
import ai.maidmatch.models.MyExtraData
import ai.maidmatch.`object`.Constants
import ai.maidmatch.`object`.DataStoreUtils
import ai.maidmatch.`object`.FontManager
import ai.maidmatch.`object`.JsonUtil
import ai.maidmatch.`object`.StringUtility
import ai.maidmatch.ui.employer.activities.HelperStartDateActivity
import ai.maidmatch.ui.employer.activities.HomeActivityEmployer
import ai.maidmatch.ui.employer.activities.Step1ActivityEmployer
import ai.maidmatch.ui.employer.activities.Step2ActivityEmployer
import ai.maidmatch.ui.employer.activities.Step3ActivityEmployer
import ai.maidmatch.ui.employer.activities.Step4ActivityEmployer
import ai.maidmatch.ui.employer.activities.Step5ActivityEmployer
import ai.maidmatch.ui.main.activities.MobileVerifyActivity
import ai.maidmatch.ui.main.activities.SignupEmployerActivity
import ai.maidmatch.ui.main.activities.SignupWorkerActivity
import ai.maidmatch.ui.main.activities.SocialLoginActivity
import ai.maidmatch.ui.worker.activities.AddNewExperienceActivity
import ai.maidmatch.ui.worker.activities.BasicInfoActivity
import ai.maidmatch.ui.worker.activities.HomeActivity
import ai.maidmatch.ui.worker.activities.Step1Activity
import ai.maidmatch.ui.worker.activities.Step2Activity
import ai.maidmatch.ui.worker.activities.Step3Activity
import ai.maidmatch.ui.worker.activities.Step3Activity.Companion.expCount
import ai.maidmatch.ui.worker.activities.Step4Activity
import ai.maidmatch.ui.worker.activities.Step5Activity
import ai.maidmatch.utils.Utils
import ai.maidmatch.utils.observeResource
import ai.maidmatch.viewmodel.UserViewModel
import android.Manifest
import android.annotation.SuppressLint
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import android.text.Editable
import android.text.TextWatcher
import android.text.method.HideReturnsTransformationMethod
import android.text.method.PasswordTransformationMethod
import android.view.MotionEvent
import android.view.View
import android.view.Window
import android.widget.Button
import android.widget.TextView
import androidx.activity.OnBackPressedCallback
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatDialog
import androidx.core.content.ContextCompat
import androidx.core.view.isVisible
import androidx.databinding.DataBindingUtil
import androidx.lifecycle.ViewModelProvider


@AndroidEntryPoint
class OverseasSignupLoginActivity:BaseActivity() {
    lateinit var binding: ActivitySignupOverseasBinding
    lateinit var userModel: UserViewModel
    val requestLoginParams = RequestBuilder()
    private var isForgotPassword = false
    private var hasNotificationPermissionGranted = false
    private var response:LoginResponse?= null
    private var notificationDialog: AppCompatDialog? = null
    private var pendingHolidayIntent: Intent? = null
    private var shouldShowHolidayAfterPermission: Boolean = false

    @SuppressLint("ClickableViewAccessibility")
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = DataBindingUtil.setContentView(this, R.layout.activity_signup_overseas)
        FontManager.applyLocalizedFont(binding.root,this)
        binding.clickListener = this
        statusBarColor(R.color.white)
        userModel = ViewModelProvider(this)[UserViewModel::class.java]
        observeLoaderAndError(userModel)
        putBooleanDataInPreferences(Constants.PREFERENCE_KEY_IS_LOGGED_IN, false)
        if(intent.hasExtra(Constants.INTENT_KEY_DATA_TWO)){
            setLoginState(LoginState.FORGOT_PASSWORD)
        }else if(intent.hasExtra(Constants.INTENT_KEY_DATA_THREE)){
            requestLoginParams.email = intent.getStringExtra(Constants.INTENT_KEY_DATA_FIVE)
            setLoginState(LoginState.CREATE_PASSWORD)
        }else if(intent.hasExtra(Constants.INTENT_KEY_DATA_FOUR)){
            requestLoginParams.email = intent.getStringExtra(Constants.INTENT_KEY_DATA_FIVE)
            setLoginState(LoginState.REQUIRE_PASSWORD)
        }
        // Initialize the drawables
        val visibilityDrawable = ContextCompat.getDrawable(this, R.drawable.visibility)
        val nonVisibilityDrawable = ContextCompat.getDrawable(this, R.drawable.non_visibility)
        binding.edtMobile.addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {
                // Code to execute before the text is changed
            }
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {
                // Code to execute when the text is being changed
            }
            override fun afterTextChanged(s: Editable?) {
                // Code to execute after the text has been changed
                // For example, you can validate the email format here
                if (s.toString().trim().isEmpty()) {
                    binding.txtError2.visibility = View.VISIBLE
                    binding.txtError2.text = resources.getString(R.string.please_enter_your_email)
                    binding.llMobile.setBackgroundRes(R.drawable.drawable_border_red)
                }else {
                    binding.txtErrorMore.visibility = View.GONE
                    binding.txtError2.visibility = View.GONE
                    binding.emailId.setBackgroundRes(R.drawable.drawable_edittext_gray_round)
                    binding.llMobile.setBackgroundRes(R.drawable.drawable_edittext_gray_round)
                }
            }
        })
        binding.emailId.addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {
                // Code to execute before the text is changed
            }
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {
                // Code to execute when the text is being changed
            }
            override fun afterTextChanged(s: Editable?) {
                // Code to execute after the text has been changed
                // For example, you can validate the email format here
                if (s.toString().trim().isEmpty()) {
                    binding.txtErrorMore.visibility = View.VISIBLE
                    binding.txtErrorMore.text = resources.getString(R.string.please_enter_your_email)
                    binding.llMobile.setBackgroundRes(R.drawable.drawable_border_red)
                } else {
                    binding.txtErrorMore.visibility = View.GONE
                    binding.emailId.setBackgroundRes(R.drawable.drawable_edittext_gray_round)
                    binding.llMobile.setBackgroundRes(R.drawable.drawable_edittext_gray_round)
                }
            }
        })
        binding.passwordEditText.addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {
                // Code to execute before the text is changed
            }
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {
                // Code to execute when the text is being changed
            }
            override fun afterTextChanged(s: Editable?) {
                // Code to execute after the text has been changed
                // For example, you can validate the email format here
                if (s.toString().trim().isEmpty()) {
                    binding.txtErrorMore4.visibility = View.VISIBLE
                    binding.txtErrorMore4.text = resources.getString(R.string.please_enter_password)
                    binding.passwordEditText.setBackgroundRes(R.drawable.drawable_border_red)
                } else {
                    binding.txtErrorMore4.visibility = View.GONE
                    binding.passwordEditText.setBackgroundRes(R.drawable.drawable_edittext_gray_round)
                }
            }
        })
        binding.reEnterPassword.addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {
                // Code to execute before the text is changed
            }
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {
                // Code to execute when the text is being changed
            }
            override fun afterTextChanged(s: Editable?) {
                // Code to execute after the text has been changed
                // For example, you can validate the email format here
                if (s.toString().trim().isEmpty()) {
                    binding.txtError5.visibility = View.VISIBLE
                    binding.txtError5.text = resources.getString(R.string.please_enter_password)
                    binding.reEnterPassword.setBackgroundRes(R.drawable.drawable_border_red)
                } else {
                    binding.txtError5.visibility = View.GONE
                    binding.reEnterPassword.setBackgroundRes(R.drawable.drawable_edittext_gray_round)
                }
            }
        })

// Set the initial drawable
        binding.passwordEditText.setCompoundDrawablesWithIntrinsicBounds(null, null, visibilityDrawable, null)

// Set an OnTouchListener to detect clicks on the drawable
        binding.passwordEditText.setOnTouchListener { v, event ->
            if (event.action == MotionEvent.ACTION_UP) {
                val drawableEnd = binding.passwordEditText.compoundDrawables[2]
                if (drawableEnd != null && event.rawX >= (binding.passwordEditText.right - drawableEnd.bounds.width())) {
                    // Toggle password visibility
                    if (binding.passwordEditText.transformationMethod is PasswordTransformationMethod) {
                        binding.passwordEditText.transformationMethod = HideReturnsTransformationMethod.getInstance()
                        binding.passwordEditText.setCompoundDrawablesWithIntrinsicBounds(null, null, nonVisibilityDrawable, null)
                    } else {
                        binding.passwordEditText.transformationMethod = PasswordTransformationMethod.getInstance()
                        binding.passwordEditText.setCompoundDrawablesWithIntrinsicBounds(null, null, visibilityDrawable, null)
                    }
                    // Move the cursor to the end of the text
                    binding.passwordEditText.setSelection(binding.passwordEditText.text.length)
                    v.performClick()
                    return@setOnTouchListener true
                }
            }
            false
        }
        this.binding.reEnterPassword.setOnTouchListener { v, event ->
            if (event.action == MotionEvent.ACTION_UP) {
                val drawableEnd = binding.reEnterPassword.compoundDrawables[2]
                if (drawableEnd != null && event.rawX >= (binding.reEnterPassword.right - drawableEnd.bounds.width())) {
                    // Toggle password visibility
                    if (binding.reEnterPassword.transformationMethod is PasswordTransformationMethod) {
                        binding.reEnterPassword.transformationMethod = HideReturnsTransformationMethod.getInstance()
                        binding.reEnterPassword.setCompoundDrawablesWithIntrinsicBounds(null, null, nonVisibilityDrawable, null)
                    } else {
                        binding.reEnterPassword.transformationMethod = PasswordTransformationMethod.getInstance()
                        binding.reEnterPassword.setCompoundDrawablesWithIntrinsicBounds(null, null, visibilityDrawable, null)
                    }
                    // Move the cursor to the end of the text
                    binding.reEnterPassword.setSelection(binding.reEnterPassword.text.length)
                    v.performClick()
                    return@setOnTouchListener true
                }
            }
            false
        }

        onBackPressedDispatcher.addCallback(this,onBackPressedCallback)
    }

    private val onBackPressedCallback = object : OnBackPressedCallback(true) {
        override fun handleOnBackPressed() {
            onBackPressedEvents()
        }
    }
    fun onBackPressedEvents() {
        if(getIntDataFromPreferences(Constants.PREFERENCE_KEY_USER_ROLE)== Constants.EMPLOYEE){
            startActivity(
                Intent(
                    this@OverseasSignupLoginActivity,
                    SignupEmployerActivity::class.java)
                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK)
            )
            endAct(this@OverseasSignupLoginActivity)
            finish()
        }else {
            startActivity(
                Intent(
                    this@OverseasSignupLoginActivity,
                    SignupWorkerActivity::class.java)
                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK)
            )
            endAct(this@OverseasSignupLoginActivity)
            finish()
        }
    }

    override fun onClick(view: View?) {
        when (view?.id) {
            R.id.ivBack -> {
                onBackPressedEvents()
            }
            R.id.btnGo -> {
                if (Utils.isNetworkAvailableWithoutMessage(this)) {
                    checkLoginFields()
                } else {
                    internetDialogShow()
                }
            }
            R.id.forgot_password_txt -> {
                switchActivity(Intent(this, OverseasSignupLoginActivity::class.java)
                    .putExtra(Constants.INTENT_KEY_DATA_TWO, 2))
            }
            R.id.btnDone -> {
                if (Utils.isNetworkAvailableWithoutMessage(this)) {
                   checkLoginFields()
                } else {
                    internetDialogShow()
                }
            }
        }
    }

    internal fun goToOTPScreen(token: String?, emailAddress: String?) {
        switchActivity(
            Intent(
                this@OverseasSignupLoginActivity,
                MobileVerifyActivity::class.java)
                .putExtra(Constants.INTENT_KEY_DATA, token)
                .putExtra(Constants.INTENT_KEY_DATA_FOUR,  emailAddress)
                .putExtra(Constants.INTENT_KEY_DATA_FIVE, isForgotPassword)
        )
    }
    internal fun apiLogin( isOverseasLogin:Boolean,isResetPassword:Boolean,requestBuilder: RequestBuilder) {
        userModel.loginApi(requestBuilder, isOverseasLogin, isResetPassword).observeResource(this) {
                    if (it.data?.status != null) {
                        if (it.data.status!!) {
                            if(it.data.dataObject?.token!=null) {
                                putStringDataInPreferences(Constants.PREFERENCE_KEY_USER_TOKEN, "bearer $token")
                            }
                            if(it.data.dataObject?.user_id!=null) {
                                putIntDataInPreferences(
                                    Constants.PREFERENCE_KEY_USER_ID,
                                    it.data.dataObject?.user_id
                                )
                            }
                            if(it.data.dataObject?.passwordRequired!=null  && it.data.dataObject?.passwordRequired!!){
                                switchActivity(
                                    Intent(
                                        this@OverseasSignupLoginActivity,
                                        OverseasSignupLoginActivity::class.java
                                    ).putExtra(Constants.INTENT_KEY_DATA_FOUR, true)
                                        .putExtra(Constants.INTENT_KEY_DATA_FIVE, binding.edtMobile.text.toString())
                                )
                            }
                            else if(it.data.dataObject?.create_password!=null && it.data.dataObject?.create_password!!){

                             if(it.data.dataObject?.user_id!=null) {

                                    putIntDataInPreferences(
                                        Constants.PREFERENCE_KEY_USER_ID,
                                        it.data.dataObject?.user_id
                                    )
                                }
                             else if(it.data.dataObject?.worker!=null){
                                    putIntDataInPreferences(Constants.PREFERENCE_KEY_USER_ID, it.data.dataObject?.worker?.id)
                                }
                                switchActivity(
                                    Intent(
                                        this@OverseasSignupLoginActivity,
                                        OverseasSignupLoginActivity::class.java
                                    ).putExtra(Constants.INTENT_KEY_DATA_THREE, true)
                                        .putExtra(Constants.INTENT_KEY_DATA_FIVE, binding.edtMobile.text.toString())
                                )
                            }
                            else if(binding.llMobile.isVisible) {
                                goToOTPScreen(it.data.dataObject?.otpToken, binding.edtMobile.text.toString().trim())
                            }

                            else if(it.data.dataObject?.type=="signup" || it.data.dataObject?.type=="login"){
                                val overseasInputs = RequestBuilder()
                                overseasInputs.email = requestLoginParams.email
                                overseasInputs.country_code = getStringDataFromPreferences(Constants.GPS_COUNTRY_ISD_CODE)
                                overseasInputs.country_code_name = getStringDataFromPreferences(Constants.GPS_COUNTRY_CODE)
                                overseasInputs.password = binding.passwordEditText.text.toString()
                                overseasInputs.role_id = getIntDataFromPreferences(Constants.PREFERENCE_KEY_USER_ROLE)
                                apiLogin(
                                    isOverseasLogin = false,
                                    isResetPassword = false,
                                    requestBuilder = overseasInputs
                                )
                            }
                            else {

                                 if(it.data.dataObject?.mobileUpdate!=null && it.data.dataObject?.mobileUpdate!!){

                                    putStringDataInPreferences(Constants.PREFERENCE_KEY_USER_LOGIN_TYPE, "app")
                                    token = it.data.token!!
                                    putStringDataInPreferences(Constants.PREFERENCE_KEY_USER_EMAIL, requestLoginParams.email)
                                    putStringDataInPreferences(Constants.PREFERENCE_KEY_USER_TOKEN, "bearer $token")
                                    // Save worker step & role so MobileVerifyActivity can route correctly
                                    if (it.data.dataObject?.worker != null) {
                                        putIntDataInPreferences(Constants.PREFERENCE_KEY_LOGIN_STEP, it.data.dataObject!!.worker!!.step)
                                        putIntDataInPreferences(Constants.PREFERENCE_KEY_USER_ROLE, it.data.dataObject!!.roleId)
                                    } else {
                                        putIntDataInPreferences(Constants.PREFERENCE_KEY_LOGIN_STEP, 0)
                                    }
                                    switchActivity(
                                        Intent(
                                            this@OverseasSignupLoginActivity,
                                            SocialLoginActivity::class.java)
                                            .putExtra(Constants.INTENT_KEY_DATA_TWO, "mobile_update")
                                    )
                                }
                                 else   if(it.data.token!=null) {
                                     putStringDataInPreferences(Constants.PREFERENCE_KEY_USER_LOGIN_TYPE, "app")
                                     token = it.data.token!!
                                     response = it.data.dataObject
                                     goToNextScreen()
                                 }
                                else if(it.data.dataObject?.type=="signup"){
                                    putStringDataInPreferences(
                                        Constants.PREFERENCE_KEY_USER_TOKEN,
                                        it.data.dataObject?.token
                                    )
                                    switchActivity(
                                        Intent(
                                            this@OverseasSignupLoginActivity,
                                            SocialLoginActivity::class.java)
                                            .putExtra(Constants.INTENT_KEY_DATA_SIX, true)
                                    )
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

    private fun setLoginState(state: LoginState) {
        // Reset common fields
        binding.emailId.setText("")
        binding.passwordEditText.setText("")
        binding.btnDone.visibility = View.VISIBLE
        binding.txtSignup2.visibility = View.GONE
        binding.forgotPasswordTxt.visibility = View.GONE
        binding.reEnterPasswordLayout.visibility = View.GONE
        binding.reEnterPasswordtxt.visibility = View.GONE
        binding.llMobile.visibility = View.GONE
        binding.emailIdTxt.visibility = View.GONE
        binding.emailId.visibility = View.GONE

        when (state) {
            LoginState.FORGOT_PASSWORD -> {
                binding.cardview.visibility = View.VISIBLE
                binding.txtTitle.text = getString(R.string.forgot_password).replace("?", "")
                binding.passwordTxt.visibility = View.GONE
                binding.passwordLayout.visibility = View.GONE
                binding.emailId.visibility = View.VISIBLE
                binding.emailIdTxt.visibility = View.VISIBLE
                binding.txtSignup2.visibility = View.VISIBLE
                binding.txtSignup2.text = getString(R.string.forgot_password_link)
                isForgotPassword = true
            }
            LoginState.CREATE_PASSWORD -> {
                binding.txtTitle.text = getString(R.string.create_password)
                binding.passwordTxt.visibility = View.VISIBLE
                binding.txtSignup2.visibility = View.VISIBLE
                binding.txtSignup2.text = getString(R.string.password_should_be_minimum_8_characters)
                binding.passwordLayout.visibility = View.VISIBLE
                binding.reEnterPasswordLayout.visibility = View.VISIBLE
                binding.reEnterPasswordtxt.visibility = View.VISIBLE
            }
            LoginState.REQUIRE_PASSWORD -> {
                binding.txtTitle.text = getString(R.string.enter_password)
                binding.passwordTxt.visibility = View.VISIBLE
                binding.passwordLayout.visibility = View.VISIBLE
                binding.forgotPasswordTxt.visibility = View.VISIBLE
            }
        }
    }

    private fun goToNextScreen() {

        handleResponse(token)
        putIntDataInPreferences(Constants.PREFERENCE_KEY_USER_ROLE, response!!.roleId)

        var shouldShowHolidayDialog = false
        val currentCountryCode = response?.countryCodeName
        val currentStep = response?.worker?.step

        if (response!!.worker != null) {

            putStringDataInPreferences(Constants.PREFERENCE_KEY_SUR_NAME, response!!.worker?.surname)

            // 🌍 Holiday mode is scoped to the worker's CURRENT login location, not their
            // registration country: trigger only when they log in from overseas, and never when
            // they log in from HK/Macau. Keying off registration (the old isUserLocal check) showed
            // this dialog to HK/Macau workers, who the backend then rejects ("Holiday mode is not
            // available for Hong Kong and Macau workers") — surfacing an error popup over the dialog.
            val deviceCountry = getStringDataFromPreferences(Constants.GPS_COUNTRY_CODE)

            val isDeviceLocal = deviceCountry == "HK" || deviceCountry == "MO"
            // Require a resolved country so an unresolved GPS fix (blank) isn't treated as overseas.
            val isDeviceOverseas = deviceCountry.isNotBlank() && !isDeviceLocal

            if (
                isDeviceOverseas &&            // logged in from an overseas location (not HK/MO)
                (response!!.worker!!.profileStatus ?: 0) != 12
            ) {
                shouldShowHolidayDialog = true
            }

            // ✅ Save AFTER evaluation
            putStringDataInPreferences(
                Constants.PREFERENCE_KEY_COUNTRY_CODE_NAME,
                currentCountryCode
            )

            // existing persistence
            putStringDataInPreferences(Constants.PREFERENCE_KEY_PARTNER_REGISTRATION, response!!.worker?.registrationType)
            putIntDataInPreferences(Constants.PREFERENCE_KEY_ID, response!!.worker!!.id)
            putIntDataInPreferences(Constants.PREFERENCE_KEY_LOGIN_STEP, response!!.worker!!.step)
            putIntDataInPreferences(Constants.PREFERENCE_KEY_PROFILE_STATUS, response!!.worker!!.profileStatus ?: 0)
            putIntDataInPreferences(Constants.PREFERENCE_WORKER_STATUS_ID, response!!.worker!!.profileStatus ?: 0)

            val workerJson = JsonUtil.instance.encodeToString(response!!.worker)
            putStringDataInPreferences(Constants.PREFERENCE_KEY_USER_DATA, workerJson)

        } else {
            putIntDataInPreferences(Constants.PREFERENCE_KEY_ID, response!!.id)
        }

        if (response!!.notificationStatus != null) {
            putIntDataInPreferences(
                Constants.PREFERENCE_KEY_USER_NOTIFICATION,
                response!!.notificationStatus
            )
        }

        if (!response!!.email.isNullOrEmpty()) {
            putStringDataInPreferences(Constants.PREFERENCE_KEY_USER_EMAIL, response!!.email)
        }

        if (response?.mobileNumber != null && response?.mobileNumber!!.isEmpty()) {
            if (isLocalWorkerOverseas()) {
                switchActivity(
                    Intent(this, SocialLoginActivity::class.java)
                        .putExtra(Constants.INTENT_KEY_DATA_TWO, "mobile_update")
                )
            } else {
                notificationOnGoToNextScreen()
            }
            return
        }

        putStringDataInPreferences(
            Constants.PREFERENCE_KEY_USER_MOBILE,
            response?.countryCode + " " + response?.mobileNumber
        )

        // ✅ Build destination FIRST
        val destinationIntent = when (currentStep) {
            0 -> Intent(this, BasicInfoActivity::class.java)
            1 -> Intent(this, Step1Activity::class.java)
            2 -> Intent(this, Step2Activity::class.java)
            3 -> Intent(this, Step3Activity::class.java)
            4 -> {
                if (isLocalWorker()) {
                    val expCountLocal = getIntDataFromPreferences("KEY_EXP_COUNT")
                    if (expCountLocal > 1) {
                        Intent(this, AddNewExperienceActivity::class.java)
                            .putExtra(Constants.INTENT_KEY_DATA_THREE, false)
                            .putExtra(Constants.INTENT_KEY_DATA_NINE, 4)
                            .putExtra("KEY_SESSION_RESTORE_FROM_BASE", true)
                            .putExtra(Constants.INTENT_KEY_EXP_NUMBER, expCountLocal)
                    } else {
                        Intent(this, Step4Activity::class.java)
                    }
                } else {
                    if (expCount == 0 || expCount < 5) {
                        Intent(this, AddNewExperienceActivity::class.java)
                            .putExtra(Constants.INTENT_KEY_DATA_THREE, true)
                            .putExtra(Constants.INTENT_KEY_DATA_NINE, 4)
                            .putExtra(Constants.INTENT_KEY_DATA_TEN, true)
                    } else {
                        Intent(this, Step5Activity::class.java)
                    }
                }
            }

            5 -> Intent(this, Step5Activity::class.java)
            else -> Intent(this, HomeActivity::class.java)
        }

        destinationIntent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK)

        // ✅ Store decision BEFORE notification flow
        pendingHolidayIntent = destinationIntent
        shouldShowHolidayAfterPermission = shouldShowHolidayDialog

        // Always go via notification flow
        notificationScreen()
    }
    private fun notificationScreen() {

        if (isFinishing || isDestroyed) return

        val isFirstTime = Utils.getFirstTimeRun(this) == -1
        val isAndroid13OrAbove = Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU

        val isPermissionGranted = if (isAndroid13OrAbove) {
            ContextCompat.checkSelfPermission(
                this,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
        } else true

        val shouldShowDialog =
            (isFirstTime && !isAndroid13OrAbove) || (!isPermissionGranted)

        if (!shouldShowDialog) {
            notificationOnGoToNextScreen()
            return
        }

        notificationDialog = AppCompatDialog(
            this,
            android.R.style.Theme_Black_NoTitleBar_Fullscreen
        ).apply {
            setCancelable(true)
            setContentView(R.layout.dialog_notification_permission)

            findViewById<Button>(R.id.continue_btn)?.setOnClickListener {
                if (isAndroid13OrAbove) {
                    notificationPermissionLauncher.launch(
                        Manifest.permission.POST_NOTIFICATIONS
                    )
                } else {
                    // Don't dismiss here — let onDestroy handle it
                    // so the password screen doesn't flash while next screen loads
                    notificationOnGoToNextScreen()
                }
            }
        }

        notificationDialog?.show()
    }


    override fun notificationOnGoToNextScreen() {
        // ✅ Replay holiday decision AFTER permission screen
        if (shouldShowHolidayAfterPermission && pendingHolidayIntent != null) {
            showLocalToOverseasHolidayDialog(
                response?.countryCodeName ?: "HK",
                pendingHolidayIntent!!
            )
            shouldShowHolidayAfterPermission = false
            pendingHolidayIntent = null
            return
        }
        putStringDataInPreferences(Constants.PREFERENCE_KEY_USER_TOKEN, "bearer $token")
        putIntDataInPreferences(Constants.PREFERENCE_KEY_USER_ROLE, response!!.roleId)
        if (response!!.worker != null) {
            putIntDataInPreferences(Constants.PREFERENCE_KEY_ID, response!!.worker!!.id)
            putIntDataInPreferences(Constants.PREFERENCE_KEY_PROFILE_STATUS, response!!.worker!!.profileStatus)
            putIntDataInPreferences(Constants.PREFERENCE_KEY_LOGIN_STEP, response!!.worker!!.step)
            val json = JsonUtil.instance.encodeToString(response!!.worker)
            putStringDataInPreferences(Constants.PREFERENCE_KEY_USER_DATA, json)
            putStringDataInPreferences(Constants.PREFERENCE_KEY_SUR_NAME, response?.worker?.surname )
            putStringDataInPreferences(Constants.PREFERENCE_KEY_PARTNER_REGISTRATION, response?.worker?.registrationType)
            DataStoreUtils.putIntDataInPreferences(Constants.PREFERENCE_KEY_NATIONALITY, response?.worker?.nationality, this@OverseasSignupLoginActivity)
            putStringDataInPreferences(Constants.PREFERENCE_KEY_SUR_NAME,response!!.worker!!.surname)
            putStringDataInPreferences(Constants.PREFERENCE_KEY_USER_NAME,response!!.worker!!.name)
        } else if (response!!.employer != null) {
            putIntDataInPreferences(Constants.PREFERENCE_KEY_ID, response!!.employer!!.id)
            val json = JsonUtil.instance.encodeToString(response!!.employer)
            putStringDataInPreferences(Constants.PREFERENCE_KEY_USER_DATA, json)
        }
        putStringDataInPreferences(Constants.PREFERENCE_KEY_USER_MOBILE, response!!.countryCode + " " + response!!.mobileNumber)
        if (response!!.notificationStatus != null) {
            putIntDataInPreferences(Constants.PREFERENCE_KEY_USER_NOTIFICATION, response!!.notificationStatus)
        }
        if (!response!!.mobileNumber.isNullOrEmpty()) {
            putStringDataInPreferences(Constants.PREFERENCE_KEY_USER_MOBILE, response!!.countryCode + " " + response!!.mobileNumber)
        }
        if (!response!!.email.isNullOrEmpty()) {
            putStringDataInPreferences(Constants.PREFERENCE_KEY_USER_EMAIL, response!!.email)
        }
        if (getIntDataFromPreferences(Constants.PREFERENCE_KEY_USER_ROLE) == Constants.HELPER) {
            if (response!!.worker == null) {
                switchActivity(Intent(this@OverseasSignupLoginActivity, BasicInfoActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK))
            } else {
                putStringDataInPreferences(Constants.PREFERENCE_KEY_USER_NAME, response!!.worker!!.name)
                putStringDataInPreferences(Constants.PREFERENCE_KEY_USER_IMAGE, response!!.image)
                putIntDataInPreferences(Constants.PREFERENCE_KEY_PROFILE_UPDATE, response!!.profileComplete)
                putIntDataInPreferences(Constants.PREFERENCE_KEY_USER_ID, response!!.worker!!.userId)
                when (response!!.worker!!.step) {
                    0 -> switchActivity(Intent(this@OverseasSignupLoginActivity, BasicInfoActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK))
                    1 -> startActivity(Intent(this@OverseasSignupLoginActivity, Step1Activity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK))
                    2 -> startActivity(Intent(this@OverseasSignupLoginActivity, Step2Activity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK))
                    3 -> startActivity(Intent(this@OverseasSignupLoginActivity, Step3Activity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK))
                    4 -> {
                        if (isLocalWorker()) {
                            val savedExpCount = getIntDataFromPreferences("KEY_EXP_COUNT")
                            if (savedExpCount > 1) {
                                val intent = Intent(this, AddNewExperienceActivity::class.java)
                                    .putExtra(Constants.INTENT_KEY_DATA_THREE, false)
                                    .putExtra(Constants.INTENT_KEY_DATA_NINE, 4)
                                    .putExtra("KEY_SESSION_RESTORE_FROM_BASE", true)
                                    .putExtra(Constants.INTENT_KEY_EXP_NUMBER, savedExpCount)
                                startActivity(intent)
                            } else {
                                startActivity(Intent(this@OverseasSignupLoginActivity, Step4Activity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK))
                            }
                        } else {
                            if(expCount==0 || expCount < 5){
                                val intent = Intent(this, AddNewExperienceActivity::class.java)
                                    .putExtra(Constants.INTENT_KEY_DATA_THREE, true)
                                    .putExtra(Constants.INTENT_KEY_DATA_NINE, 4)
                                    .putExtra(Constants.INTENT_KEY_DATA_TEN, true)
                                startActivity(intent)
                                finish()
                            }else {
                                navigateTo(Step5Activity::class.java)
                            }
                        }
                    }
                    5 -> {
                        startActivity(Intent(this@OverseasSignupLoginActivity, Step5Activity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK))
                        finish()
                    }
                    else -> {
                        if (response!!.worker!!.currentLocation != null) {
                            putIntDataInPreferences(Constants.PREFERENCE_KEY_USER_IS_OVERSEAS, response!!.worker!!.currentLocation)
                        }
                        startActivity(Intent(this@OverseasSignupLoginActivity, HomeActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK))
                        finish()
                    }
                }
            }
            startAct(this)
            finish()
        } else {
            if (response!!.employer != null && response!!.employer!!.job == null) {
                dialog = AppCompatDialog(this,android.R.style.Theme_Black_NoTitleBar_Fullscreen)
                dialog.requestWindowFeature(Window.FEATURE_ACTION_BAR_OVERLAY)
                dialog.setCancelable(true)
                dialog.setContentView(R.layout.activity_start_hiring)
                dialog.findViewById<TextView>(R.id.btnContinue)?.setOnClickListener {
                    putBooleanDataInPreferences(Constants.SIGN_UP_JOB_OFFER, true)
                    switchActivityWithClearFlag(Intent(this, HelperStartDateActivity::class.java))
                }
                dialog.findViewById<TextView>(R.id.skip_for_no)?.setOnClickListener{
                    putBooleanDataInPreferences(Constants.PREFERENCE_KEY_USER_IS_INTRO_MATCHED, true)
                    switchActivityWithClearFlag(Intent(this, HomeActivityEmployer::class.java))
                }
                dialog.show()
            } else if (response!!.employer != null) {
                putStringDataInPreferences(Constants.PREFERENCE_KEY_USER_NAME, response!!.employer!!.name)
                putIntDataInPreferences(Constants.PREFERENCE_KEY_USER_ID, response!!.employer!!.userId)
                if(response!!.employer!!.officeLocation == 0){
                    putBooleanDataInPreferences(Constants.SIGN_UP_JOB_OFFER, true)
                }else{
                    response!!.employer!!.job!!.step = 7
                }
                if(response!!.employer!!.officeLocationInfo !=null){
                    putStringDataInPreferences(Constants.PREFERENCE_EMPLOYER_BRANCH_OFFICE, response!!.employer!!.officeLocationInfo?.branch_google_map_link)
                }
                when (response!!.employer!!.job!!.step) {
                    1 -> switchActivityWithClearFlag(Intent(this, Step1ActivityEmployer::class.java))
                    2 -> switchActivityWithClearFlag(Intent(this, Step2ActivityEmployer::class.java))
                    3 -> switchActivityWithClearFlag(Intent(this, Step3ActivityEmployer::class.java))
                    4 -> switchActivityWithClearFlag(Intent(this, Step4ActivityEmployer::class.java))
                    5 -> switchActivityWithClearFlag(Intent(this, Step5ActivityEmployer::class.java))
                    6, 7 -> {
                        putBooleanDataInPreferences(Constants.PREFERENCE_KEY_USER_IS_INTRO_MATCHED, true)
                        switchActivityWithClearFlag(Intent(this, HomeActivityEmployer::class.java))
                    }
                }
            }
        }
    }

    /*Run-time permission check for Notifications*/
    private val notificationPermissionLauncher =
        registerForActivityResult(ActivityResultContracts.RequestPermission()) { isGranted ->
            hasNotificationPermissionGranted = isGranted
            if (!isGranted) {
                // Permission denied — dismiss dialog so user can see the rationale
                notificationDialog?.dismiss()
                if (Build.VERSION.SDK_INT >= 33) {
                    when {
                        shouldShowRequestPermissionRationale(Manifest.permission.POST_NOTIFICATIONS) -> {
                            showNotificationPermissionRationale()
                        }
                        else -> {
                            showNotificationPermissionRationale()
                        }
                    }
                }
            }else{
                notificationOnGoToNextScreen()
            }
        }
    override fun onDestroy() {
        notificationDialog?.dismiss()
        notificationDialog = null
        super.onDestroy()
    }

    override fun onDialogClick(isOk: Boolean, tag: Int, extraData: MyExtraData) {
        super.onDialogClick(isOk, tag, extraData)
        if(isOk && tag == 3000){
            val intent = Intent().apply {
                action = Settings.ACTION_APP_NOTIFICATION_SETTINGS
                putExtra(Settings.EXTRA_APP_PACKAGE, packageName)
                // Optional: add UID if needed
              //  putExtra(Settings.EXTRA_CHANNEL_ID, applicationInfo.uid)
            }
            startActivity(intent)
        }
     /*   else if (isOk && tag == 1005) {
            loadOverseasLogin()
        }*/
    }


    private fun handleResponse( token: String?) {
        putStringDataInPreferences(Constants.PREFERENCE_KEY_USER_TOKEN, "bearer $token")
     //   putBooleanDataInPreferences(Constants.PREFERENCE_KEY_IS_LOGGED_IN, true)
    }

    /**
     * Returns true if the worker is local (HK or MO), false otherwise.
     */
    fun isLocalWorkerOverseas(): Boolean {
        val countryCode = getStringDataFromPreferences(Constants.GPS_COUNTRY_CODE)
        return countryCode == "HK" || countryCode == "MO"
    }

    override fun afterTextChanged(p0: Editable?) {
        // TODO: Implement if needed
    }

    override fun beforeTextChanged(p0: CharSequence?, p1: Int, p2: Int, p3: Int) {
        // TODO: Implement if needed
    }

    override fun onTextChanged(p0: CharSequence?, p1: Int, p2: Int, p3: Int) {
        // TODO: Implement if needed
    }
}
