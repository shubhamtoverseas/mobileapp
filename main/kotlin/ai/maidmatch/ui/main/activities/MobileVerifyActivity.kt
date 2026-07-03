package ai.maidmatch.ui.main.activities
import dagger.hilt.android.AndroidEntryPoint
import ai.maidmatch.utils.setBackgroundRes
 
 
import ai.maidmatch.MaidMatchApp
import ai.maidmatch.R
import ai.maidmatch.api.request.RequestBuilder
import ai.maidmatch.base.BaseActivity
import ai.maidmatch.databinding.ActivityMobileVerifyBinding
import ai.maidmatch.models.LoginResponse
import ai.maidmatch.models.MyExtraData
import ai.maidmatch.`object`.Constants
import ai.maidmatch.`object`.Constants.KEY_HAS_SET_ORIGIN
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
import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import android.text.Editable
import android.text.TextWatcher
import android.view.View
import android.view.Window
import android.widget.Button
import android.widget.TextView
import android.widget.Toast
import androidx.activity.OnBackPressedCallback
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatDialog
import androidx.core.content.ContextCompat
import androidx.databinding.DataBindingUtil
import androidx.lifecycle.ViewModelProvider


@AndroidEntryPoint
class MobileVerifyActivity : BaseActivity() {

    lateinit var binding: ActivityMobileVerifyBinding
    internal var mobileNo = ""
    internal var emailAddress =""
    internal var isForgotPassword:Boolean=false
    lateinit var userModel: UserViewModel
    private var hasNotificationPermissionGranted = false
    internal var loginResponse:LoginResponse?= null
    private var nextScreenKey=""
    internal var changeEmail=false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = DataBindingUtil.setContentView(this, R.layout.activity_mobile_verify)
        FontManager.applyLocalizedFont(binding.root, this)
        setUpToolBar()
        init()
    }

    private fun setUpToolBar() {
        binding.clickListener = this
        statusBarColor(R.color.white)
    }
    private fun init() {
        if (intent.hasExtra(Constants.INTENT_KEY_DATA)) {
            otpToken = intent.getStringExtra(Constants.INTENT_KEY_DATA).orEmpty()
        }
        if (intent.hasExtra(Constants.INTENT_KEY_DATA_THREE)) {
            mobileNo = intent.getStringExtra(Constants.INTENT_KEY_DATA_THREE).orEmpty()
            binding.txtMobile.text = buildString {
                append(resources.getString(R.string.code_sent))
                append(" ")
                append(mobileNo)
            }
        }
        if (intent.hasExtra(Constants.INTENT_KEY_DATA_FOUR)) {
            emailAddress = intent.getStringExtra(Constants.INTENT_KEY_DATA_FOUR).orEmpty()
            binding.txtMobile.text = buildString {
                append(resources.getString(R.string.code_sent))
                append(" ")
                append(emailAddress)
            }

        }
        if (intent.hasExtra(Constants.INTENT_KEY_DATA_FIVE)) {
            isForgotPassword = intent.getBooleanExtra(Constants.INTENT_KEY_DATA_FIVE, false)
        }
        if(intent.hasExtra(Constants.INTENT_KEY_DATA_SIX)){
            nextScreenKey = intent.getStringExtra(Constants.INTENT_KEY_DATA_SIX).orEmpty()
        }
        if(intent.hasExtra(Constants.INTENT_KEY_DATA_SEVEN)){
            changeEmail = intent.getBooleanExtra(Constants.INTENT_KEY_DATA_SEVEN,false)
        }
        userModel = ViewModelProvider(this)[UserViewModel::class.java]
        observeLoaderAndError(userModel)
        //on text change for Code
        binding.edtCode.addTextChangedListener(object : TextWatcher {
            override fun afterTextChanged(s: Editable?) {
                val mobileNo = s.toString().trim()
                if (mobileNo.isEmpty()) {
                    binding.txtError.visibility = View.GONE
                    binding.llCode.setBackgroundRes(R.drawable.drawable_border_primary)
                    binding.btnNext.setBackgroundRes(R.drawable.button_go_bg_grey)
                } else if (mobileNo.isNotEmpty() && mobileNo.length < 6) {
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
        //        InviteReferralsApi.getInstance(this).showWelcomeMessage()
//        InviteReferralsApi.getInstance(this).getReferrerCode { refCode ->
//            // Log.e(
//                TAG,
//                "Refer Code $refCode"
//            )
//            referCode = refCode.toString()
//        }

        onBackPressedDispatcher.addCallback(this,onBackPressedCallback)

    }
    private val onBackPressedCallback = object : OnBackPressedCallback(true) {
        override fun handleOnBackPressed() {
            finish()
        }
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
                if (Utils.isNetworkAvailableWithoutMessage(this@MobileVerifyActivity)) {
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
        if(Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU){
            if(ContextCompat.checkSelfPermission(
                this, Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED){
                if(loginResponse!=null) {
                    notificationOnGoToNextScreen()
                }
            }
        }
    }

    private fun checkVerifyFields() {
        if (!StringUtility.validateString(binding.edtCode.text.toString().trim())) {
            binding.txtError.text = resources.getString(R.string.invalid)
            binding.llCode.setBackgroundRes(R.drawable.drawable_border_red)
            return
        }
        if (binding.edtCode.text.toString().trim().length < 6) {
              binding.txtError.visibility = View.VISIBLE

            binding.txtError.text = resources.getString(R.string.invalid)
            binding.llCode.setBackgroundRes(R.drawable.drawable_border_red)
            return
        }
        binding.txtError.visibility = View.GONE


        if(isForgotPassword)
            verifyEmail()
        else
            verifyMobile()  //API call for verify Mobile
    }
    private fun verifyEmail() {
        val requestBuilder = RequestBuilder()
        requestBuilder.email = emailAddress
        val code: String = binding.edtCode.text.toString().trim()
        requestBuilder.otp = code.toInt()
        apiMobileVerify("",false,requestBuilder)
    }

    private fun verifyMobile() {
        val requestBuilder = RequestBuilder()
        requestBuilder.country_code = getStringDataFromPreferences(Constants.GPS_COUNTRY_ISD_CODE)
        requestBuilder.role_id = getIntDataFromPreferences(Constants.PREFERENCE_KEY_USER_ROLE)
        val code: String = binding.edtCode.text.toString().trim()
        requestBuilder.otp = code.toInt()
        requestBuilder.source ="signup"
        if(mobileNo.isNotEmpty()) {
            requestBuilder.country_code =  mobileNo.split(" ")[0]
            requestBuilder.mobile_number = mobileNo.split(" ")[1]
            requestBuilder.country_code_name =getStringDataFromPreferences(Constants.GPS_COUNTRY_CODE)
            apiMobileVerify(nextScreenKey,false,requestBuilder)
        }else if(emailAddress.isNotEmpty()){
            requestBuilder.email = emailAddress
            requestBuilder.country_code_name =getStringDataFromPreferences(Constants.GPS_COUNTRY_CODE)
            apiMobileVerify("",true,requestBuilder)
        }
    }


    /*Run-time permission check for Notifications*/
    internal val notificationPermissionLauncher =
        registerForActivityResult(ActivityResultContracts.RequestPermission()) { isGranted ->
            hasNotificationPermissionGranted = isGranted
            if (!isGranted) {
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
            }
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
        else if(isOk && tag == 1001){
            finish()
        }
    }



    // Bridge for MobileVerifyApi.kt: notificationOnGoToNextScreen is `protected` in BaseActivity, so
    // the extracted extension functions can't call it directly — they go through this internal hop (AN-27).
    internal fun invokeNotificationGoToNextScreen() = notificationOnGoToNextScreen()

    override fun notificationOnGoToNextScreen() {

        putStringDataInPreferences(Constants.PREFERENCE_KEY_USER_TOKEN, "bearer $token")
        putBooleanDataInPreferences(Constants.PREFERENCE_KEY_IS_LOGGED_IN, true)
        putIntDataInPreferences(Constants.PREFERENCE_KEY_USER_ROLE, loginResponse!!.roleId)

        if (loginResponse!!.worker != null) {
            putIntDataInPreferences(Constants.PREFERENCE_KEY_ID, loginResponse!!.worker!!.id)
            putIntDataInPreferences(Constants.PREFERENCE_KEY_PROFILE_STATUS, loginResponse!!.worker!!.profileStatus)
            putIntDataInPreferences(Constants.PREFERENCE_KEY_LOGIN_STEP, loginResponse!!.worker!!.step)
            println("login step>> "+getIntDataFromPreferences(Constants.PREFERENCE_KEY_LOGIN_STEP))
            val json = JsonUtil.instance.encodeToString(loginResponse!!.worker)

            putStringDataInPreferences(Constants.PREFERENCE_KEY_USER_DATA, json)
//            val staffJson = JsonUtil.instance.encodeToString(loginResponse?.worker?.staff)
//            putStringDataInPreferences(Constants.PREFERENCE_KEY_STAFF_DATA,staffJson)
            putStringDataInPreferences(Constants.PREFERENCE_KEY_SUR_NAME,
                this@MobileVerifyActivity.loginResponse?.worker?.surname)
            putStringDataInPreferences(Constants.PREFERENCE_KEY_PARTNER_REGISTRATION, this@MobileVerifyActivity.loginResponse?.worker?.registrationType)
            //   putStringDataInPreferences(Constants.PREFERENCE_KEY_USER_EMAIL,it.data.dataObject!!.email)
            DataStoreUtils.putIntDataInPreferences(
                Constants.PREFERENCE_KEY_NATIONALITY,
                loginResponse?.worker?.nationality,
                this@MobileVerifyActivity
            )
            putStringDataInPreferences(Constants.PREFERENCE_KEY_SUR_NAME,loginResponse!!.worker!!.surname)
            putStringDataInPreferences(Constants.PREFERENCE_KEY_USER_NAME,loginResponse!!.worker!!.name)

        }
        else if (loginResponse!!.employer != null) {
            putIntDataInPreferences(Constants.PREFERENCE_KEY_ID, loginResponse!!.employer!!.id)
            val json = JsonUtil.instance.encodeToString(loginResponse!!.employer)
            putStringDataInPreferences(Constants.PREFERENCE_KEY_USER_DATA, json)
        }
        putStringDataInPreferences(
            Constants.PREFERENCE_KEY_USER_MOBILE,
            loginResponse!!.countryCode + " " + loginResponse!!.mobileNumber
        )
        if (loginResponse!!.notificationStatus != null) {
            putIntDataInPreferences(
                Constants.PREFERENCE_KEY_USER_NOTIFICATION,
                loginResponse!!.notificationStatus
            )
        }
        if (!loginResponse!!.mobileNumber.isNullOrEmpty()) {
            putStringDataInPreferences(
                Constants.PREFERENCE_KEY_USER_MOBILE,
                loginResponse!!.countryCode + " " + loginResponse!!.mobileNumber
            )
        }
        if (!loginResponse!!.email.isNullOrEmpty()) {
            putStringDataInPreferences(
                Constants.PREFERENCE_KEY_USER_EMAIL,
                loginResponse!!.email
            )
        }

        if (getIntDataFromPreferences(Constants.PREFERENCE_KEY_USER_ROLE) == Constants.HELPER) {
            if (loginResponse!!.worker == null) {
                switchActivity(
                    Intent(
                        this@MobileVerifyActivity,
                        BasicInfoActivity::class.java
                    ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK)
                )
            } else {
                putStringDataInPreferences(
                    Constants.PREFERENCE_KEY_USER_NAME,
                    loginResponse!!.worker!!.name
                )
                putStringDataInPreferences(Constants.PREFERENCE_KEY_USER_IMAGE, loginResponse!!.image)
                putIntDataInPreferences(
                    Constants.PREFERENCE_KEY_PROFILE_UPDATE,
                    loginResponse!!.profileComplete
                )
                putIntDataInPreferences(Constants.PREFERENCE_KEY_USER_ID, loginResponse!!.worker!!.userId)
                when (loginResponse!!.worker!!.step) {
                    0 -> {
                        switchActivity(
                            Intent(
                                this@MobileVerifyActivity,
                                BasicInfoActivity::class.java
                            ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK)
                        )
                    }

                    1 -> {
                        startActivity(
                            Intent(
                                this@MobileVerifyActivity,
                                Step1Activity::class.java
                            ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK)

                        )
                    }

                    2 -> {
                        startActivity(
                            Intent(
                                this@MobileVerifyActivity,
                                Step2Activity::class.java
                            ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK)

                        )
                    }

                    3 -> {
                        startActivity(
                            Intent(
                                this@MobileVerifyActivity,
                                Step3Activity::class.java
                            ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK)

                        )
                    }

                    4 -> {
                        startActivity(
                            Intent(
                                this@MobileVerifyActivity,
                                Step4Activity::class.java
                            ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK)

                        )
                    }

                    5 -> {
                        startActivity(
                            Intent(
                                this@MobileVerifyActivity,
                                Step5Activity::class.java
                            ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK)
                        )
                    }

                    else -> {
                          // Log.e(TAG, "country code 1:: "+getStringDataFromPreferences(Constants.GPS_COUNTRY_CODE))
                        if (loginResponse!!.worker!!.currentLocation != null) {
                            putIntDataInPreferences(
                                Constants.PREFERENCE_KEY_USER_IS_OVERSEAS,
                                loginResponse!!.worker!!.currentLocation
                            )
                        }
                        if (loginResponse!!.worker!!.currentLocationInfo != null) {

                            putStringDataInPreferences(
                                Constants.GPS_COUNTRY_CODE,
                                loginResponse!!.worker!!.currentLocationInfo!!.countryCodeName
                            )
                           //   // Log.e(TAG, "country code 2:: "+getStringDataFromPreferences(Constants.GPS_COUNTRY_CODE))
                        }
                        startActivity(
                            Intent(
                                this@MobileVerifyActivity,
                                HomeActivity::class.java
                            ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK)
                        )
                    }
                }
            }
            startAct(this)
            finish()
        }
        else {
            if (loginResponse!!.employer != null && loginResponse!!.employer!!.job == null) {
                dialog = AppCompatDialog(this,android.R.style.Theme_Black_NoTitleBar_Fullscreen)
                dialog.requestWindowFeature(Window.FEATURE_ACTION_BAR_OVERLAY)
                dialog.setCancelable(true)
                dialog.setContentView(R.layout.activity_start_hiring)
                dialog.findViewById<TextView>(R.id.btnContinue)?.setOnClickListener {
                    putBooleanDataInPreferences(Constants.SIGN_UP_JOB_OFFER, true)
                    switchActivityWithClearFlag(Intent(this, HelperStartDateActivity::class.java))
                }
                dialog.findViewById<TextView>(R.id.skip_for_no)?.setOnClickListener{
                    putBooleanDataInPreferences(
                        Constants.PREFERENCE_KEY_USER_IS_INTRO_MATCHED,
                        true
                    )
                    switchActivityWithClearFlag(Intent(this, HomeActivityEmployer::class.java))

                }
                dialog.show()
            }
            else if (loginResponse!!.employer != null) {
                putStringDataInPreferences(
                    Constants.PREFERENCE_KEY_USER_NAME,
                    loginResponse!!.employer!!.name
                )
                putIntDataInPreferences(
                    Constants.PREFERENCE_KEY_USER_ID,
                    loginResponse!!.employer!!.userId
                )
                if(loginResponse!!.employer!!.officeLocation == 0){
                    putBooleanDataInPreferences(Constants.SIGN_UP_JOB_OFFER, true)
                }else{
                    loginResponse!!.employer!!.job!!.step = 7
                }
                if(loginResponse!!.employer!!.officeLocationInfo !=null){
                    putStringDataInPreferences(Constants.PREFERENCE_EMPLOYER_BRANCH_OFFICE, loginResponse!!.employer!!.officeLocationInfo?.branch_google_map_link)
                }
                when (loginResponse!!.employer!!.job!!.step) {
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
                        putBooleanDataInPreferences(
                            Constants.PREFERENCE_KEY_USER_IS_INTRO_MATCHED,
                            true
                        )
                        switchActivityWithClearFlag(Intent(this, HomeActivityEmployer::class.java))
                    }
                    7 -> {
                        putBooleanDataInPreferences(
                            Constants.PREFERENCE_KEY_USER_IS_INTRO_MATCHED,
                            true
                        )
                        switchActivityWithClearFlag(Intent(this, HomeActivityEmployer::class.java))
                    }

                }
            }
        }
    }

    /**
     * Routes the user to the correct registration screen based on the saved worker step.
     * Used after mobile update verification for email-based signups.
     */
}
