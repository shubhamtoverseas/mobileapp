package ai.maidmatch.ui.main.activities
import dagger.hilt.android.AndroidEntryPoint
import ai.maidmatch.utils.setBackgroundRes

import ai.maidmatch.MaidMatchApp
import ai.maidmatch.R
import ai.maidmatch.api.request.RequestBuilder
import ai.maidmatch.base.BaseActivity
import ai.maidmatch.databinding.ActivityEditEmailBinding
import ai.maidmatch.databinding.DialogHolidayModeBinding
import ai.maidmatch.`object`.Constants
import ai.maidmatch.`object`.DataStoreUtils
import ai.maidmatch.`object`.FontManager
import ai.maidmatch.`object`.IntentSerializationHelper.serializedExtra
import ai.maidmatch.`object`.IntentSerializationHelper.withSerialized
import ai.maidmatch.`object`.StringUtility
import ai.maidmatch.utils.Utils
import ai.maidmatch.utils.observeResource
import ai.maidmatch.viewmodel.UserViewModel
import android.content.Intent
import android.os.Bundle
import android.text.Editable
import android.text.TextWatcher
import android.view.View
import androidx.activity.OnBackPressedCallback
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.widget.AppCompatEditText
import androidx.appcompat.widget.AppCompatTextView
import androidx.core.content.ContextCompat
import androidx.databinding.DataBindingUtil
import androidx.databinding.ViewDataBinding
import androidx.lifecycle.ViewModelProvider


@AndroidEntryPoint
class EditEmailActivity : BaseActivity() {

    lateinit var binding: ViewDataBinding
    lateinit var userModel: UserViewModel
    var request: RequestBuilder = RequestBuilder()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val isHolidayMode = intent.getBooleanExtra(Constants.INTENT_KEY_DATA, false)

        binding = if (isHolidayMode) {
            DataBindingUtil.setContentView(this, R.layout.dialog_holiday_mode)
        } else {
            DataBindingUtil.setContentView(this, R.layout.activity_edit_email)
        }
        if (binding is DialogHolidayModeBinding) {

            val holidayBinding = binding as DialogHolidayModeBinding
            setupHolidayUI(holidayBinding)

        } else if (binding is ActivityEditEmailBinding) {

            val emailBinding = binding as ActivityEditEmailBinding

            FontManager.applyLocalizedFont(emailBinding.root, this)
            emailBinding.clickListener = this
            emailBinding.toolBar.ivBack.visibility = View.VISIBLE
            Utils.focusEditTextColorChange(emailBinding.edtMobile,this,false)

            statusBarColor(R.color.white)
            init(emailBinding)
            onBackPressedDispatcher.addCallback(this,onBackPressedCallback)
        }

        token = DataStoreUtils.getToken(this@EditEmailActivity).substringAfter("bearer ")

    }
    private fun setupHolidayUI(holidayBinding: DialogHolidayModeBinding) {

        holidayBinding.emailLayout.visibility = View.VISIBLE
        holidayBinding.txtHoliday.visibility = View.GONE
        holidayBinding.txtRelocated.visibility = View.GONE

    }
    private val onBackPressedCallback = object : OnBackPressedCallback(true) {
        override fun handleOnBackPressed() {
            finish()
        }
    }

    private fun init(binding: ActivityEditEmailBinding) {
        userModel = ViewModelProvider(this)[UserViewModel::class.java]
        observeLoaderAndError(userModel)
        if(getStringDataFromPreferences(Constants.PREFERENCE_KEY_USER_EMAIL)==""){
            binding.toolBar.tvTitle.text = getString(R.string.add_email)
        }else {
            binding.toolBar.tvTitle.text = getString(R.string.change_email)
            binding.edtMobile.setText((getStringDataFromPreferences(Constants.PREFERENCE_KEY_USER_EMAIL)))
        }
        //on text change for mobile number
        binding.edtMobile.addTextChangedListener(object : TextWatcher {
            override fun afterTextChanged(s: Editable?) {
                val mobileNo = s.toString().trim()
                if (mobileNo.isNotEmpty()) {
                    binding.txtError.visibility = View.GONE
                    binding.edtMobile.setBackgroundRes(R.drawable.drawable_border_primary_white_bg)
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
                checkLoginFields()
            }
            R.id.btnGo -> {
                checkLoginFields()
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
    private fun checkLoginFields() {

        when (binding) {

            is ActivityEditEmailBinding -> {
                val b = binding as ActivityEditEmailBinding
                handleEmailValidation(b.edtMobile, b.txtError)
            }

            is DialogHolidayModeBinding -> {
                val b = binding as DialogHolidayModeBinding
                handleEmailValidation(b.edtMobile, b.txtError2)
            }
        }
    }

    private fun handleEmailValidation(
        edtMobile: AppCompatEditText,
        txtError: AppCompatTextView
    ) {

        val emailText = edtMobile.text.toString().trim()

        if (emailText.isEmpty()) {
            txtError.visibility = View.VISIBLE
            txtError.text = getString(R.string.please_enter_your_email)
            edtMobile.setBackgroundRes(R.drawable.drawable_border_red_white_25)
            return
        }

        if (!StringUtility.validateEmail(emailText)) {
            txtError.visibility = View.VISIBLE
            txtError.text = getString(R.string.please_enter_valid_email_address)
            edtMobile.setBackgroundRes(R.drawable.drawable_border_red_white_25)
            return
        }

        if (getStringDataFromPreferences(Constants.PREFERENCE_KEY_USER_EMAIL) == emailText) {
            txtError.visibility = View.VISIBLE
            txtError.text = getString(R.string.pleasE_enter_new_email)
            edtMobile.setBackgroundRes(R.drawable.drawable_border_red)
            return
        }

        txtError.visibility = View.GONE

        val requestBuilder = RequestBuilder()
        requestBuilder.email = emailText

        updateEmail(requestBuilder)
    }
    private fun updateEmail(requestBuilder: RequestBuilder) {
        userModel.updateEmail(requestBuilder, this).observeResource(this) {
                    if (it.data?.status != null) {
                        if (it.data.status!!) {
                            val otpToken = it.data.dataObject?.otpToken
                            switchActivity(
                                Intent(
                                    this@EditEmailActivity,
                                    MobileVerifyActivity::class.java)
                                    .putExtra(Constants.INTENT_KEY_DATA, otpToken)
                                    .putExtra(Constants.INTENT_KEY_DATA_FOUR,  requestBuilder.email)
                                    .putExtra(Constants.INTENT_KEY_DATA_FIVE, true)
                                    .putExtra(Constants.INTENT_KEY_DATA_SEVEN, true)
                            )
                            finish()
//                            putStringDataInPreferences(
//                                Constants.PREFERENCE_KEY_USER_EMAIL,
//                                requestBuilder.email
//                            )

//                            resultLauncher.launch(
//                                Intent(
//                                    this@EditEmailActivity,
//                                    VerificationActivity::class.java
//                                ).putExtra(Constants.INTENT_KEY_DATA,2).putExtra(
//                                    Constants.INTENT_KEY_DATA_TWO,
//                                    binding.edtMobile.text.toString().trim()
//                                ).withSerialized(Constants.INTENT_KEY_DATA_THREE, requestBuilder)
//                            )
//                            startAct(this)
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

