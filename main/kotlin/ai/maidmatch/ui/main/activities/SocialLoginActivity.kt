package ai.maidmatch.ui.main.activities
import dagger.hilt.android.AndroidEntryPoint
import ai.maidmatch.utils.setBackgroundRes

import ai.maidmatch.MaidMatchApp
import ai.maidmatch.R
import ai.maidmatch.api.request.RequestBuilder
import ai.maidmatch.api.request.SocialRequest
import ai.maidmatch.base.BaseActivity
import ai.maidmatch.databinding.ActivitySocialLoginBinding
import ai.maidmatch.`object`.Constants
import ai.maidmatch.`object`.Constants.GPS_COUNTRY_CODE
import ai.maidmatch.`object`.Constants.GPS_COUNTRY_ISD_CODE
import ai.maidmatch.`object`.FontManager
import ai.maidmatch.`object`.IntentSerializationHelper.serializedExtra
import ai.maidmatch.`object`.StringUtility
import ai.maidmatch.utils.Utils
import ai.maidmatch.utils.observeResource
import ai.maidmatch.viewmodel.UserViewModel
import android.content.Intent
import android.os.Bundle
import android.text.Editable
import android.text.InputFilter
import android.text.TextWatcher
import android.view.View
import androidx.activity.OnBackPressedCallback
import androidx.core.content.ContextCompat
import androidx.databinding.DataBindingUtil
import androidx.lifecycle.ViewModelProvider


@AndroidEntryPoint
class SocialLoginActivity : BaseActivity() {

    lateinit var binding: ActivitySocialLoginBinding
    lateinit var userModel: UserViewModel
    var request: SocialRequest = SocialRequest()
    private var socialId = ""
//  private var locationId = "HK" //HK, PH , ID
    private var nextScreenKey =""
    private var isOverseas = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = DataBindingUtil.setContentView(this, R.layout.activity_social_login)
        FontManager.applyLocalizedFont(binding.root, this)
        binding.clickListener = this
        binding.toolBar.ivBack.visibility = View.VISIBLE
        binding.toolBar.clParent.elevation = 0f
        binding.clickListener = this
        statusBarColor(R.color.white)
        init()
        onBackPressedDispatcher.addCallback(this,onBackPressedCallback)
    }
    private val onBackPressedCallback = object : OnBackPressedCallback(true) {
        override fun handleOnBackPressed() {
            finish()
        }
    }

    private fun init() {
        if (intent.hasExtra(Constants.INTENT_KEY_DATA)) {
            request = intent.serializedExtra<SocialRequest>(Constants.INTENT_KEY_DATA)!!
            socialId = request.socialId!!
            if(request.nextScreenKey!=null){
              nextScreenKey = request.nextScreenKey!!
            }
        }
        if (intent.hasExtra(Constants.INTENT_KEY_DATA_TWO)) {
            nextScreenKey = intent.getStringExtra(Constants.INTENT_KEY_DATA_TWO)!!
        }
        if (intent.hasExtra(Constants.INTENT_KEY_DATA_FIVE)) {
            isOverseas = intent.getBooleanExtra(Constants.INTENT_KEY_DATA_FIVE, false)
        }
        userModel = ViewModelProvider(this)[UserViewModel::class.java]
        observeLoaderAndError(userModel)

        binding.tvCode.text =getStringDataFromPreferences(GPS_COUNTRY_ISD_CODE)
        if(getStringDataFromPreferences(GPS_COUNTRY_CODE)=="HK"){
            val maxLength = 10
            binding.edtMobile.filters = arrayOf<InputFilter>(InputFilter.LengthFilter(maxLength))
        }
        if (getIntDataFromPreferences(Constants.PREFERENCE_KEY_USER_ROLE) == Constants.HELPER)
            binding.txtTitle.text = getString(R.string.so_we_can_send_you_job_offers)

        initGoogle()

    }

    private fun initGoogle() {
        //on text change for mobile number
        binding.edtMobile.addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(p0: CharSequence?, p1: Int, p2: Int, p3: Int) {

            }

            override fun onTextChanged(p0: CharSequence?, p1: Int, p2: Int, p3: Int) {

            }

            override fun afterTextChanged(s: Editable?) {
                val mobileNo = s.toString().trim()
                if (mobileNo.isNotEmpty()) {
                    binding.txtError.visibility = View.GONE
                    binding.txtErrorNext.visibility = View.GONE
                    binding.llMobile.setBackgroundRes(R.drawable.drawable_border_primary_white_bg)
                } else {
                    binding.txtError.visibility = View.GONE
                    binding.txtErrorNext.visibility = View.GONE
                    binding.llMobile.setBackgroundRes(R.drawable.drawable_border_primary_white_bg)
                }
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
        if (!StringUtility.validateString(binding.edtMobile.text.toString().trim())) {
            binding.txtError.text = resources.getString(R.string.enter_mobile_no)
            binding.txtErrorNext.visibility = View.VISIBLE
            binding.llMobile.setBackgroundRes(R.drawable.drawable_border_red)
            return
        }
        if (binding.edtMobile.text.toString().trim().length < 8) {
            binding.txtError.visibility = View.VISIBLE
            binding.txtErrorNext.visibility = View.VISIBLE
            binding.txtError.text = resources.getString(R.string.enter_valid_mobile_number)
            binding.llMobile.setBackgroundRes(R.drawable.drawable_border_red)
            return
        }
        binding.txtErrorNext.visibility = View.GONE
        //API call for login into App
        doLogin(socialId)
    }

    private fun doLogin(socialId: String) {
        val requestBuilder = RequestBuilder().apply {
            mobile_number = binding.edtMobile.text.toString().trim()
            country_code = getStringDataFromPreferences(GPS_COUNTRY_ISD_CODE)
            country_code_name = getStringDataFromPreferences(GPS_COUNTRY_CODE)
        }

        if (nextScreenKey == "mobile_update") {
            requestBuilder.source = "mobile_update"
            userModel.sendOTPEditMobile(requestBuilder, false, this@SocialLoginActivity)
                .observeResource(this) {
                        it.data?.let { data ->
                            if(data.status == true) {
                                if(isOverseas){
                                    val fullNumber = getStringDataFromPreferences(GPS_COUNTRY_ISD_CODE) + " " + (requestBuilder.mobile_number ?: "")
                                    val intent = Intent(this, UpdateMobileNumberActivity::class.java).apply {
                                        putExtra(Constants.INTENT_KEY_DATA, token)
                                        putExtra(Constants.INTENT_KEY_DATA_TWO, isOverseas)
                                        putExtra(Constants.INTENT_KEY_DATA_SIX,nextScreenKey)
                                        putExtra(Constants.INTENT_KEY_DATA_THREE, fullNumber)
                                    }
                                    switchActivity(intent)
                                    startAct(this)
                                }
                                else{
                                    if(it.data.dataObject?.token!=null){
                                        putStringDataInPreferences(Constants.PREFERENCE_KEY_USER_TOKEN,it.data.dataObject?.token)
                                        goToOTPScreen(
                                            it.data.dataObject?.token,
                                            requestBuilder.mobile_number
                                        )
                                    }else if(getStringDataFromPreferences(Constants.PREFERENCE_KEY_USER_TOKEN)!=""){
                                       if(it.data.dataObject?.otpToken!=null){
                                          otpToken = it.data.dataObject?.otpToken!!
                                           goToOTPScreen(
                                               otpToken,
                                               requestBuilder.mobile_number
                                           )
                                       }
                                    }
                                }
                            } else {
                                val message = data.message.orEmpty()
                                if (it.statusCode == Constants.UNAUTHORIZED) {
                                    suspendOnInfo(getString(R.string.app_name), message)
                                } else {
                                    onInfo(message)
                                }
                            }
                        }
                    }
        }
        else {
            requestBuilder.apply {
                role_id = getIntDataFromPreferences(Constants.PREFERENCE_KEY_USER_ROLE)
                this.social_id = socialId
                type = Constants.SIGN_UP
                social_type = request.socialType
                if (!request.email.isNullOrEmpty()) {
                    email = request.email
                }
            }

            apiLogin(requestBuilder)
        }
    }


    private fun apiLogin(requestBuilder: RequestBuilder) {
        userModel.loginApi(requestBuilder, isOverseasLogin = false, isResetPassword = false).observeResource(this) {
                    if (it.data?.status != null) {
                        if (it.data.status!!) {
                            if(it.data.dataObject!!.otpToken!=null){
                            goToOTPScreen(
                                it.data.dataObject!!.otpToken,
                                requestBuilder.mobile_number
                            )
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

    private fun goToOTPScreen(token: String?, mobileNumber: String?) {
        val fullNumber = getStringDataFromPreferences(GPS_COUNTRY_ISD_CODE) + " " + (mobileNumber ?: "")
        val intent = Intent(this, MobileVerifyActivity::class.java).apply {
            putExtra(Constants.INTENT_KEY_DATA, token)
            putExtra(Constants.INTENT_KEY_DATA_SIX,nextScreenKey)
            putExtra(Constants.INTENT_KEY_DATA_THREE, fullNumber)
        }
        switchActivity(intent)
    }
}
