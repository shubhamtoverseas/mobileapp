package ai.maidmatch.ui.worker.overseas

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

/**
 * Login-form validation + forgot-password helpers extracted from [OverseasSignupLoginActivity]
 * (AN-27 god-class reduction). Verbatim relocation as internal extension functions.
 */
internal fun OverseasSignupLoginActivity.checkLoginFields() {
        val requestBuilder = RequestBuilder().apply {
            role_id = getIntDataFromPreferences(Constants.PREFERENCE_KEY_USER_ROLE)
            country_code_name = getStringDataFromPreferences(Constants.GPS_COUNTRY_CODE)
        }
        // Validate mobile/email field (first section)
        if (binding.llMobile.isVisible) {
            val email = binding.edtMobile.text?.toString()?.trim().orEmpty()
            if (!validateEmailField(email, binding.txtError2, binding.llMobile)) return
            requestBuilder.email = email
        }

        // Validate email from cardview (second section)
        if (binding.cardview.isVisible) {
            val email = binding.emailId.text?.toString()?.trim().orEmpty()
            if (!validateEmailField(email, binding.txtErrorMore, binding.emailId)) return
            requestBuilder.email = email
        }

        // Validate password section
        if (binding.passwordLayout.isVisible) {
            val password = binding.passwordEditText.text?.toString()?.trim().orEmpty()
            if (!validatePasswordField(password, binding.txtErrorMore4, binding.passwordEditText)) return
            requestBuilder.password = password
            requestBuilder.email = requestLoginParams.email
            requestBuilder.role_id = getIntDataFromPreferences(Constants.PREFERENCE_KEY_USER_ROLE)

            if (binding.reEnterPasswordtxt.isVisible) {
                val confirmPass = binding.reEnterPassword.text?.toString()?.trim().orEmpty()
                if (confirmPass.length < 8) {
                    showError(binding.txtError5, getString(R.string.password_should_be_minimum_8_characters), binding.reEnterPassword)
                    return
                }
                requestBuilder.confirmPassword = confirmPass
                requestBuilder.user_id = getIntDataFromPreferences(Constants.PREFERENCE_KEY_USER_ID)
            }
        }

        // Handle login flows by title
        when (binding.txtTitle.text.toString()) {
            getString(R.string.login_or_sign_up),
            getString(R.string.enter_password) -> {
                requestBuilder.country_code = getStringDataFromPreferences(Constants.GPS_COUNTRY_ISD_CODE)
                apiLogin(isOverseasLogin = false, isResetPassword = false, requestBuilder = requestBuilder)
            }
            getString(R.string.create_password) -> {
                apiLogin(isOverseasLogin = false, isResetPassword = true, requestBuilder = requestBuilder)
            }
            getString(R.string.forgot_password).replace("?", "") -> {
                handleForgotPassword(requestBuilder)
            }
            else -> {
                requestBuilder.type = Constants.LOGIN
                apiLogin(isOverseasLogin = true, isResetPassword = false, requestBuilder = requestBuilder)
            }
        }
    }

    /* ---------------------- Helper methods ---------------------- */

internal fun OverseasSignupLoginActivity.validateEmailField(email: String, errorView: TextView, fieldView: View): Boolean {
        return when {
            email.isEmpty() -> {
                showError(errorView, getString(R.string.please_enter_your_email), fieldView)
                false
            }
            !StringUtility.validateEmail(email) -> {
                showError(errorView, getString(R.string.please_enter_valid_email_address), fieldView)
                false
            }
            else -> true
        }
    }

internal fun OverseasSignupLoginActivity.validatePasswordField(password: String, errorView: TextView, fieldView: View): Boolean {
        return when {
            password.isEmpty() -> {
                showError(errorView, getString(R.string.please_enter_password), fieldView)
                false
            }
            password.length < 8 -> {
                showError(errorView, getString(R.string.password_should_be_minimum_8_characters), fieldView)
                false
            }
            else -> true
        }
    }

internal fun OverseasSignupLoginActivity.showError(errorView: TextView, errorMessage: String, fieldView: View) {
        errorView.visibility = View.VISIBLE
        errorView.text = errorMessage
        fieldView.setBackgroundRes(R.drawable.drawable_border_red)
    }

internal fun OverseasSignupLoginActivity.handleForgotPassword(requestBuilder: RequestBuilder) {
        userModel.forgotPasswordApi(requestBuilder).observeResource(this) {
                    if (it.data?.status == true) {
                        otpToken = ""
                        if(it.data.dataObject?.otpToken!=null) {
                            otpToken = it.data.dataObject?.otpToken!!
                        }
                        goToOTPScreen(otpToken, binding.emailId.text.toString().trim())
                    } else {
                        if (it.statusCode == Constants.UNAUTHORIZED) {
                            suspendOnInfo(getString(R.string.app_name_display), it.data?.message.orEmpty())
                        } else {
                            onInfo(it.data?.message.orEmpty())
                        }
                    }
        }
    }

