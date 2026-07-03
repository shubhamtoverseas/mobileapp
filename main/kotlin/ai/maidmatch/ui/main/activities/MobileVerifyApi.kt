package ai.maidmatch.ui.main.activities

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

/** Mobile/email verify + OTP + resend API actions extracted from [MobileVerifyActivity] (AN-27). Verbatim internal extensions. */
internal fun MobileVerifyActivity.apiMobileVerify(isOverseasToLocal:String,isOverseas: Boolean, requestBuilder: RequestBuilder) {
     if(isOverseasToLocal=="mobile_update"){
      userModel.sendOTPEditMobile(requestBuilder, false,this).observeResource(this) {
                if (it.data?.status != null) {
                    if (it.data.status!!) {
                        putStringDataInPreferences(
                            Constants.PREFERENCE_KEY_USER_MOBILE,
                            mobileNo.split(" ")[0] + " " + mobileNo.split(" ")[1]
                        )
                        putBooleanDataInPreferences(KEY_HAS_SET_ORIGIN, false)
                         if(it.data.dataObject?.mobileVerified!=null && it.data.dataObject?.mobileVerified==1){
                            verifyOTP(isOverseas, requestBuilder)
                        }
                       else if(getStringDataFromPreferences(Constants.PREFERENCE_KEY_USER_TOKEN)!=""){
                            if (getIntDataFromPreferences(Constants.PREFERENCE_KEY_USER_ROLE) == Constants.HELPER) {
                                putBooleanDataInPreferences(Constants.PREFERENCE_KEY_IS_LOGGED_IN, true)
                                navigateByWorkerStep()
                            }else if (getIntDataFromPreferences(Constants.PREFERENCE_KEY_USER_ROLE) == Constants.EMPLOYER) {
                                switchActivityWithClearFlag(Intent(this, HomeActivityEmployer::class.java))
                            }
                        }
                         else if(getStringDataFromPreferences(Constants.PREFERENCE_KEY_USER_LOGIN_TYPE)=="app"){
                          if(it.data.dataObject!=null && it.data.dataObject!!.token!=null) {
                              loginResponse = it.data.dataObject
                              token = it.data.token!!
                              invokeNotificationGoToNextScreen()
                          } else{
                              putBooleanDataInPreferences(Constants.PREFERENCE_KEY_IS_LOGGED_IN, true)
                              navigateByWorkerStep()
                          }
                        }
                    }
                    else {
                                onInfo(it.data.message)
                    }
                }
       }
     }
     else{
         if(changeEmail){
             updateEmail(requestBuilder)
         }else {
             verifyOTP(isOverseas, requestBuilder)
         }
      }
    }
internal fun MobileVerifyActivity.updateEmail(requestBuilder: RequestBuilder) {
        userModel.updateEmail(requestBuilder, this).observeResource(this) {
                    if (it.data?.status != null) {
                        if (it.data.status!!) {
                            putStringDataInPreferences(
                                Constants.PREFERENCE_KEY_USER_EMAIL,
                                emailAddress
                            )
                            Toast.makeText(this,
                                resources.getString(R.string.your_email_has_been_successfully_changed),
                                Toast.LENGTH_LONG)
                                .show()
                            finish()
//                            startActivity(Intent(this,
//                                MyAccountActivity::class.java))
//                            startAct(this)
//                            finish()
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
internal fun MobileVerifyActivity.verifyOTP(isOverseas:Boolean, requestBuilder: RequestBuilder){
        userModel.verifyMobileAPI(isOverseas,isForgotPassword,requestBuilder).observeResource(this) {
                    if (it.data?.status != null) {
                        if (it.data.status!!) {

                                putStringDataInPreferences(
                                    Constants.PREFERENCE_KEY_USER_LOGIN_TYPE,
                                    "app"
                                )
                                if(it.data.dataObject?.user_id!=null) {

                                    putIntDataInPreferences(
                                        Constants.PREFERENCE_KEY_USER_ID,
                                        it.data.dataObject?.user_id
                                    )
                                }
                                if(emailAddress.isNotEmpty()){
                                    putStringDataInPreferences(
                                        Constants.PREFERENCE_KEY_USER_EMAIL,
                                        emailAddress
                                    )
                                    if(isForgotPassword){
                                        if(it.data.dataObject!!.user_id!=null) {
                                            putIntDataInPreferences(
                                                Constants.PREFERENCE_KEY_USER_ID,
                                                it.data.dataObject!!.user_id
                                            )
                                        }
                                    }else {
                                        if (it.data.dataObject!!.id != null) {
                                            putIntDataInPreferences(
                                                Constants.PREFERENCE_KEY_USER_ID,
                                                it.data.dataObject!!.id
                                            )
                                        }
                                    }
                                    switchActivity(
                                        Intent(
                                            this,
                                            OverseasSignupLoginActivity::class.java
                                        ).putExtra(Constants.INTENT_KEY_DATA_THREE, true)
                                            .putExtra(Constants.INTENT_KEY_DATA_FIVE, emailAddress)
                                    )
                                    finish()
                                }
                                else{
                                    loginResponse = it.data.dataObject
                                    token = it.data.token!!

                                    verifiedMobileResponse()
                                }
                        } else {
                            when (it.data.message) {
                                "lang.USER_BANNED",
                                "lang.USER_SUSPENDED" -> {
                                    val isWorker = getIntDataFromPreferences(Constants.PREFERENCE_KEY_USER_ROLE) == Constants.HELPER
                                    val title = if (it.data.message == "lang.USER_BANNED")
                                        "Your account has been banned." else "Your account has been suspended."
                                    val displayMsg = if (isWorker)
                                        "We can't match you with employers until the issue is resolved!"
                                    else
                                        "We can't match you with helpers until the issue is resolved!"
                                    showWorkerPopup(title, displayMsg, 6) {
                                        val targetClass = if (isWorker)
                                            SignupWorkerActivity::class.java
                                        else
                                            SignupEmployerActivity::class.java
                                        startActivity(
                                            Intent(this, targetClass)
                                                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK)
                                        )
                                        finish()
                                    }
                                }
                                else -> {
                                    onInfo(it.data.message)
                                }
                            }

                        }
                    }
        }
    }

internal fun MobileVerifyActivity.verifiedMobileResponse() {

        val isFirstTime = Utils.getFirstTimeRun(this) == -1
        val isAndroid13OrAbove = Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU

        val isPermissionGranted = if (isAndroid13OrAbove) {
            ContextCompat.checkSelfPermission(
                this,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
        } else {
            true // considered granted on Android 12 and below
        }

// Show dialog if:
// - First launch on Android < 13
// - OR permission is NOT granted on Android 13+
        val shouldShowDialog = (isFirstTime && !isAndroid13OrAbove) || (!isPermissionGranted && isAndroid13OrAbove)

        if (shouldShowDialog) {
            dialog = AppCompatDialog(this, android.R.style.Theme_Black_NoTitleBar_Fullscreen)
            dialog.requestWindowFeature(Window.FEATURE_ACTION_BAR_OVERLAY)
            dialog.setCancelable(true)
            dialog.setContentView(R.layout.dialog_notification_permission)

            dialog.findViewById<Button>(R.id.continue_btn)?.setOnClickListener {
                if (isAndroid13OrAbove ) {
                    if (shouldShowRequestPermissionRationale(Manifest.permission.POST_NOTIFICATIONS)) {
                        notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                    } else {
                        notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                    }
                } else {
                    invokeNotificationGoToNextScreen()
                }
            }

            dialog.show()
        }else {
            invokeNotificationGoToNextScreen()
        }

    }

internal fun MobileVerifyActivity.navigateByWorkerStep() {
        val step = getIntDataFromPreferences(Constants.PREFERENCE_KEY_LOGIN_STEP)
        val targetClass = when (step) {
            0 -> BasicInfoActivity::class.java
            1 -> Step1Activity::class.java
            2 -> Step2Activity::class.java
            3 -> Step3Activity::class.java
            4 -> Step4Activity::class.java
            5 -> Step5Activity::class.java
            else -> HomeActivity::class.java
        }
        startActivity(
            Intent(this, targetClass)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK)
        )
        startAct(this)
        finish()
    }

internal fun MobileVerifyActivity.resendOTP() {
        val requestBuilder = RequestBuilder()
        if(isLocalWorker() && mobileNo != "") {
            requestBuilder.country_code = mobileNo.split(" ")[0]
            requestBuilder.mobile_number = mobileNo.split(" ")[1]
            requestBuilder.token = otpToken
            requestBuilder.source = "mobile_update"
            apiResendOTP(requestBuilder, isLocalWorker(),true)

        }else{
            requestBuilder.email = emailAddress
            requestBuilder.country_code =getStringDataFromPreferences(Constants.GPS_COUNTRY_ISD_CODE)
            requestBuilder.token = otpToken
            requestBuilder.source = "email_update"
            apiResendOTP(requestBuilder, isLocalWorker(),false)
        }
    }

internal fun MobileVerifyActivity.apiResendOTP(requestBuilder: RequestBuilder, isLocal:Boolean, isMobile:Boolean) {
        userModel.reQuestOTPApi(requestBuilder,isLocal,isMobile).observeResource(this) {

                    if (it.data?.status != null) {
                        if (it.data.status!!) {
                            onInfo(it.data.message!!)
                        } else {
                            if (it.statusCode == Constants.UNAUTHORIZED) {
                                suspendOnInfo(
                                    resources.getString(R.string.app_name_display),it.data.message!!
                                )

                            } else {
                                onInfo(it.data.message!!)
                            }
                        }
                    }
        }
    }
