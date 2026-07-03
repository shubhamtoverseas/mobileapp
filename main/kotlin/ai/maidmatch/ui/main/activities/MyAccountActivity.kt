package ai.maidmatch.ui.main.activities
import dagger.hilt.android.AndroidEntryPoint
import ai.maidmatch.utils.setBackgroundRes

import ai.maidmatch.R
import ai.maidmatch.adapters.RecyclerViewAdapter
import ai.maidmatch.api.request.RequestBuilder
import ai.maidmatch.base.BaseActivity
import ai.maidmatch.databinding.ActivityMyAccountBinding
import ai.maidmatch.models.EmployeeItem
import ai.maidmatch.models.MyExtraData
import ai.maidmatch.models.SideMenuModel
import ai.maidmatch.models.WorkerItem
import ai.maidmatch.`object`.Constants
import ai.maidmatch.`object`.Constants.PREFERENCE_KEY_USER_SOCIAL_DISCONNECT
import ai.maidmatch.`object`.FontManager
import ai.maidmatch.`object`.JsonUtil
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
import androidx.core.content.ContextCompat
import androidx.databinding.DataBindingUtil
import androidx.lifecycle.ViewModelProvider
import com.google.android.gms.auth.api.identity.Identity
import com.google.android.gms.auth.api.identity.SignInClient
import kotlinx.serialization.json.Json

@AndroidEntryPoint
class MyAccountActivity : BaseActivity() {

    lateinit var binding: ActivityMyAccountBinding
    lateinit var userModel: UserViewModel

    lateinit var adapter: RecyclerViewAdapter<SideMenuModel>
    private var surName: String = ""
    private var socialType: String = ""
    private var isFBConnect: Boolean = false
    private var isGoogleConnect: Boolean = false

    // Add One Tap Client
    private lateinit var oneTapClient: SignInClient

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = DataBindingUtil.setContentView(this, R.layout.activity_my_account)
        FontManager.applyLocalizedFont(binding.root, this)
        setUpToolBar()
        init()

        // Initialize One Tap Client
        oneTapClient = Identity.getSignInClient(this)
        onBackPressedDispatcher.addCallback(this, onBackPressedCallback)
    }

    private val onBackPressedCallback = object : OnBackPressedCallback(true) {
        override fun handleOnBackPressed() {
            finish()
        }
    }

    private fun setUpToolBar() {
        binding.toolBar.ivBack.visibility = View.VISIBLE
        binding.toolBar.tvRight.visibility = View.VISIBLE
        binding.toolBar.tvTitle.text = resources.getText(R.string.my_account)
        binding.toolBar.tvRight.text = resources.getText(R.string.save)
        binding.clickListener = this
        statusBarColor(R.color.white)
        binding.etGivenName.onFocusChangeListener =
            View.OnFocusChangeListener { _, _ ->
                binding.etGivenName.setBackgroundRes(R.drawable.drawable_border_primary_bg)
            }
        Utils.focusEditTextColorChange(binding.etSurname, this@MyAccountActivity, false)
        Utils.focusEditTextColorChange(binding.etGivenName, this@MyAccountActivity, false)
    }

    private fun init() {
        userModel = ViewModelProvider(this)[UserViewModel::class.java]
        observeLoaderAndError(userModel)

        binding.etGivenName.addTextChangedListener(object : TextWatcher {
            private var isUpdating = false

            override fun afterTextChanged(s: Editable?) {
                val name = s.toString().trim()
                binding.tvErrorGivenName.visibility = if (name.isEmpty()) View.GONE else View.GONE

                if (!isUpdating) {
                    isUpdating = true
                    s?.let {
                        val originalText = it.toString()
                        val capitalizedText = capitalizeWords(originalText)
                        if (originalText != capitalizedText) {
                            binding.etGivenName.setText(capitalizedText)
                            binding.etGivenName.setSelection(capitalizedText.length)
                        }
                    }
                    isUpdating = false
                }
            }
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {}
        })

        binding.etSurname.addTextChangedListener(object : TextWatcher {
            private var isUpdating = false

            override fun afterTextChanged(s: Editable?) {
                val name = s.toString().trim()
                binding.tvErrorSurname.visibility = if (name.isEmpty()) View.GONE else View.GONE

                if (!isUpdating) {
                    isUpdating = true
                    s?.let {
                        val originalText = it.toString()
                        val capitalizedText = capitalizeWords(originalText)
                        if (originalText != capitalizedText) {
                            binding.etSurname.setText(capitalizedText)
                            binding.etSurname.setSelection(capitalizedText.length)
                        }
                    }
                    isUpdating = false
                }
            }

            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {}
        })
    }

    override fun onResume() {
        setDataOnUI()
        super.onResume()
    }

    override fun onClick(view: View?) {
        when (view?.id) {
            R.id.ivBack -> finish()
            R.id.txtMobileChnage -> {
                if (getStringDataFromPreferences(Constants.PREFERENCE_KEY_USER_MOBILE).isNotEmpty()) {
                    resultLauncher.launch(Intent(this@MyAccountActivity, EditMobileActivity::class.java))
                    startAct(this)
                }
            }
            R.id.txtEmailChnage -> {
                resultLauncher.launch(Intent(this@MyAccountActivity, EditEmailActivity::class.java))
                startAct(this)
            }
            R.id.txtGoogleChnage -> {
                if (isGoogleConnect) {
                    socialType = "google"
                    yesNoOnInfo(
                        resources.getString(R.string.app_name_display),
                        resources.getString(R.string.you_want_to_disconnect),
                        resources.getString(R.string.no),
                        resources.getString(R.string.yes),
                        this,
                        0
                    )
                }
            }
            R.id.txtFbChnage -> {
                if (isFBConnect) {
                    socialType = "facebook"
                    yesNoOnInfo(
                        resources.getString(R.string.app_name_display),
                        resources.getString(R.string.you_want_to_disconnect),
                        resources.getString(R.string.no),
                        resources.getString(R.string.yes),
                        this,
                        0
                    )
                }
            }
            R.id.tvRight -> {
                checkBasicFields()
            }
        }
    }

    private fun checkBasicFields() {
        if (binding.etSurname.text.isNullOrEmpty()) {
            binding.tvErrorSurname.text = resources.getString(R.string.please_enter_surname)
            binding.tvErrorSurname.visibility = View.VISIBLE
            return
        } else {
            val requestBuilder = RequestBuilder()
            if (binding.etGivenName.text.toString().trim().isNotEmpty()) {
                requestBuilder.name = binding.etGivenName.text.toString().trim()
            }
            requestBuilder.surname = binding.etSurname.text.toString().trim()
            if (getIntDataFromPreferences(Constants.PREFERENCE_KEY_USER_ROLE) == Constants.EMPLOYEE)
                updateName(1, requestBuilder)
            else
                updateName(2, requestBuilder)
        }
    }

    private fun updateName(role: Int, requestBuilder: RequestBuilder) {
        userModel.updateName(role, requestBuilder, this).observeResource(this) {
                    if (it.data?.status == true) {
                        putStringDataInPreferences(Constants.PREFERENCE_KEY_SUR_NAME, binding.etSurname.text.toString().trim())
                        putStringDataInPreferences(Constants.PREFERENCE_KEY_USER_NAME, binding.etGivenName.text.toString().trim())
                        updateLocalUserData()
                        onInfo(it.data.message.toString(), true)
                    } else {
                        if (it.statusCode == Constants.UNAUTHORIZED) {
                            suspendOnInfo(resources.getString(R.string.app_name_display), it.data?.message!!)
                        } else {
                            onInfo(it.data!!.message!!)
                        }
                    }
        }
    }

    private fun updateLocalUserData() {

        if (getIntDataFromPreferences(Constants.PREFERENCE_KEY_USER_ROLE) == Constants.HELPER) {
            val jsonString = getStringDataFromPreferences(Constants.PREFERENCE_KEY_USER_DATA)
            val jsonRaw = Json { ignoreUnknownKeys = true }
            val workerItem: WorkerItem? = jsonString.takeIf { it.isNotBlank() }?.let {
                jsonRaw.decodeFromString<WorkerItem>(it)
            }
            workerItem?.surname = binding.etSurname.text.toString().trim()
            workerItem?.name = binding.etGivenName.text.toString().trim()
            val json = JsonUtil.instance.encodeToString(workerItem)
            putStringDataInPreferences(Constants.PREFERENCE_KEY_USER_DATA, json)
        } else {
            val jsonRaw = Json { ignoreUnknownKeys = true }
            val jsonString = getStringDataFromPreferences(Constants.PREFERENCE_KEY_USER_DATA)
            val employeeItem = jsonRaw.decodeFromString<EmployeeItem>(jsonString)

            employeeItem.surname = binding.etSurname.text.toString().trim()
            employeeItem.name = binding.etGivenName.text.toString().trim()

            val updatedJson = JsonUtil.instance.encodeToString(employeeItem)
            putStringDataInPreferences(Constants.PREFERENCE_KEY_USER_DATA, updatedJson)
        }
    }

    var resultLauncher =
        registerForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
            if (result.resultCode == 1005 || result.resultCode == 1006) {
                binding.txtEmail.text = getStringDataFromPreferences(Constants.PREFERENCE_KEY_USER_EMAIL)
                if (result.data!!.hasExtra(Constants.INTENT_KEY_DATA)) {
                    setDataOnUI()
                }
            }
        }

    private fun setDataOnUI() {
        if (getStringDataFromPreferences(Constants.PREFERENCE_KEY_USER_MOBILE).isNotEmpty()) {
            if(getStringDataFromPreferences(Constants.PREFERENCE_KEY_USER_MOBILE).length>8) {
                binding.txtMobile.text =
                    getStringDataFromPreferences(Constants.PREFERENCE_KEY_USER_MOBILE)
            }else{
                binding.txtPhoneNumber.visibility = View.GONE
                binding.txtMobileChnage.visibility = View.GONE
                binding.txtMobile.visibility = View.GONE
            }
        } else {
            if (!isLocalWorker()) {
                binding.txtPhoneNumber.visibility = View.GONE
                binding.txtMobileChnage.visibility = View.GONE
                binding.txtMobile.visibility = View.GONE
            } else {
                binding.txtMobileChnage.text = getString(R.string.add)
            }
        }

        if (getStringDataFromPreferences(Constants.PREFERENCE_KEY_USER_EMAIL).isNotEmpty()) {
            binding.txtEmailChnage.text = getString(R.string.change)
            binding.txtEmail.text =
                getStringDataFromPreferences(Constants.PREFERENCE_KEY_USER_EMAIL)
        } else {
            binding.txtEmailChnage.text = getString(R.string.add)
        }

        if (getIntDataFromPreferences(Constants.PREFERENCE_KEY_USER_ROLE) == Constants.HELPER) {

                if (getStringDataFromPreferences(Constants.PREFERENCE_KEY_SUR_NAME).isNotEmpty()) {
                    surName = getStringDataFromPreferences(Constants.PREFERENCE_KEY_SUR_NAME)
                    binding.etSurname.setText(surName)
                }
                if(getStringDataFromPreferences(Constants.PREFERENCE_KEY_USER_NAME).isNotEmpty()) {
                    binding.etGivenName.setText(getStringDataFromPreferences(Constants.PREFERENCE_KEY_USER_NAME))
                }
          //  }
        }else {
            if (getStringDataFromPreferences(Constants.PREFERENCE_KEY_USER_DATA).isNotEmpty()) {
                val jsonString = getStringDataFromPreferences(
                    Constants.PREFERENCE_KEY_USER_DATA)
                val jsonRaw = Json { ignoreUnknownKeys = true }
                val employeeItem = jsonString.takeIf { it.isNotBlank() }?.let {

                    jsonRaw.decodeFromString<EmployeeItem>(it)
                }
                if (!employeeItem?.surname.isNullOrEmpty()) {
                    surName = employeeItem!!.surname!!
                    binding.etSurname.setText(employeeItem.surname!!)
                }
                if (!employeeItem?.name.isNullOrEmpty()) {
                    binding.etGivenName.setText(employeeItem!!.name!!)
                }
            }
        }

        if (getIntDataFromPreferences(Constants.PREFERENCE_KEY_USER_IS_GOOGLE_CONNECTED) == 1) {
            binding.txtGoogleChnage.visibility = View.VISIBLE
            binding.txtGoogleConnect.text = getStringDataFromPreferences(Constants.PREFERENCE_KEY_USER_EMAIL)
           if(getBooleanDataFromPreferences(PREFERENCE_KEY_USER_SOCIAL_DISCONNECT)){
               binding.txtGoogleChnage.isClickable = false
               binding.txtGoogleChnage.setTextColor(getColor(R.color._898989))
           }
           else{
               binding.txtGoogleChnage.isClickable = false
               binding.txtGoogleChnage.setTextColor(getColor(R.color._009AFA))
           }
            isGoogleConnect = true
        } else {
            binding.txtGoogleChnage.visibility = View.GONE
            isGoogleConnect = false
        }

        if (getIntDataFromPreferences(Constants.PREFERENCE_KEY_USER_IS_FACEBOOK_CONNECTED) == 1) {
            binding.txtFbChnage.visibility = View.VISIBLE
            binding.txtFbChnage.text = getStringDataFromPreferences(Constants.PREFERENCE_KEY_USER_EMAIL)

            isFBConnect = true
        } else {
            binding.txtFbChnage.visibility = View.GONE
            isFBConnect = false
        }
    }
    override fun onDialogClick(isOk: Boolean, tag: Int, extraData: MyExtraData) {
        super.onDialogClick(isOk, tag, extraData)
        if (isOk) {
            apiSocialDisconnect()
        }
    }

    private fun apiSocialDisconnect() {
        if (socialType.equals("google", ignoreCase = true)) {
            putIntDataInPreferences(Constants.PREFERENCE_KEY_USER_IS_GOOGLE_CONNECTED, 0)
            isGoogleConnect = false
            googleAuthLogout()
        } else if (socialType.equals("facebook", ignoreCase = true)) {
            putIntDataInPreferences(Constants.PREFERENCE_KEY_USER_IS_FACEBOOK_CONNECTED, 0)
            isFBConnect = false
        }
    }
}
