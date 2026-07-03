package ai.maidmatch.ui.worker.activities
import dagger.hilt.android.AndroidEntryPoint
import ai.maidmatch.utils.setBackgroundRes

import ai.maidmatch.R
import ai.maidmatch.api.request.ProfileRequest
import ai.maidmatch.base.BaseActivity
import ai.maidmatch.databinding.ActivityCollegeBinding
import ai.maidmatch.models.LoginResponse
import ai.maidmatch.`object`.Constants
import ai.maidmatch.`object`.FontManager
import ai.maidmatch.utils.Utils
import ai.maidmatch.utils.observeResource
import ai.maidmatch.viewmodel.ApiViewModel
import android.content.Intent
import android.os.Bundle
import android.text.Editable
import android.text.TextWatcher
import android.view.View
import androidx.activity.OnBackPressedCallback
import androidx.core.content.ContextCompat
import androidx.databinding.DataBindingUtil
import androidx.lifecycle.ViewModelProvider
import kotlinx.serialization.json.Json

@AndroidEntryPoint
class CollegeActivity : BaseActivity() {

    lateinit var binding: ActivityCollegeBinding
    private var requestBuilder: ProfileRequest? = ProfileRequest()
    private var loginModel: LoginResponse? = LoginResponse()
    lateinit var viewModel: ApiViewModel
    private var fromProfile = false
    private var college = ""
    private var study = ""

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = DataBindingUtil.setContentView(this, R.layout.activity_college)
        FontManager.applyLocalizedFont(binding.root,this)
        setUpToolBar()
        init()
        onBackPressedDispatcher.addCallback(this,onBackPressedCallback)
    }
    private val onBackPressedCallback = object : OnBackPressedCallback(true) {
        override fun handleOnBackPressed() {
            finish()
        }
    }
    private fun setUpToolBar() {
        binding.toolBar.ivBack.visibility = View.VISIBLE
        binding.toolBar.tvTitle.visibility = View.GONE
        binding.clickListener = this
        statusBarColor(R.color.white)

    }

    private fun init() {
        if (intent.hasExtra(Constants.INTENT_KEY_DATA)) {
            val requestJson = intent.getStringExtra(Constants.INTENT_KEY_DATA)
            val jsonRaw = Json { ignoreUnknownKeys = true }
            requestBuilder = requestJson?.let { jsonRaw.decodeFromString<ProfileRequest>(it) }
        }
        if (intent.hasExtra(Constants.INTENT_KEY_DATA_TWO)) {
            val loginJson = intent.getStringExtra(Constants.INTENT_KEY_DATA_TWO)
            val jsonRaw = Json { ignoreUnknownKeys = true }
            loginModel = loginJson?.let { jsonRaw.decodeFromString<LoginResponse>(it) }
        }
        if (intent.hasExtra(Constants.INTENT_KEY_DATA_THREE)) {
            fromProfile = intent.getBooleanExtra(Constants.INTENT_KEY_DATA_THREE, false)
        }
        if (intent.hasExtra(Constants.INTENT_KEY_DATA_FOUR) && intent.getStringExtra(Constants.INTENT_KEY_DATA_FOUR) != null) {
            college = intent.getStringExtra(Constants.INTENT_KEY_DATA_FOUR)!!
        }
        if (intent.hasExtra(Constants.INTENT_KEY_DATA_FIVE) && intent.getStringExtra(Constants.INTENT_KEY_DATA_FIVE) != null) {
            study = intent.getStringExtra(Constants.INTENT_KEY_DATA_FIVE)!!
        }
        viewModel = ViewModelProvider(this)[ApiViewModel::class.java]
        observeLoaderAndError(viewModel)
        if (fromProfile) {
            binding.edtCollege.setText(college)
            binding.edtStudy.setText(study)
            if (college.isNotEmpty()) {
                binding.edtCollege.setBackgroundRes(R.drawable.drawable_border_primary_white_bg)
            }
        } else {
            binding.layoutNext.btnNext.text = resources.getString(R.string._continue)
            setDataOnUI(loginModel)
        }
        binding.edtCollege.setOnFocusChangeListener { _, hasFocus ->
            if (hasFocus) {
            binding.edtCollege.setBackgroundRes(R.drawable.drawable_border_primary_white_bg)
            }
        }
        binding.edtStudy.setOnFocusChangeListener { _, hasFocus ->
            if (hasFocus) {
                binding.edtStudy.setBackgroundRes(R.drawable.drawable_border_primary_white_bg)
            }
        }
        binding.edtCollege.addTextChangedListener(object : TextWatcher {
            private var isUpdating = false
            override fun afterTextChanged(s: Editable?) {
                if (!isUpdating) {
                    isUpdating = true
                    s?.let {
                        val originalText = it.toString()
                        val capitalizedText = capitalizeWords(originalText)

                        if (originalText != capitalizedText) {
                            // Update the EditText content without losing cursor position
                            binding.edtCollege.setText(capitalizedText)
                            binding.edtCollege.setSelection(capitalizedText.length)
                        }
                    }
                    isUpdating = false
                }
            }

            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {
            }

            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {
            }
        })
        binding.edtStudy.addTextChangedListener(object : TextWatcher {
            private var isUpdating = false
            override fun afterTextChanged(s: Editable?) {


                if (!isUpdating) {
                    isUpdating = true
                    s?.let {
                        val originalText = it.toString()
                        val capitalizedText = capitalizeWords(originalText)

                        if (originalText != capitalizedText) {
                            // Update the EditText content without losing cursor position
                            binding.edtStudy.setText(capitalizedText)
                            binding.edtStudy.setSelection(capitalizedText.length)
                        }
                    }
                    isUpdating = false
                }
            }

            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {
            }

            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {
            }
        })
    }

    private fun setDataOnUI(loginModel: LoginResponse?) {
        if(loginModel!!.worker!!.collegeName!=null) {
            binding.edtCollege.setText(loginModel.worker.collegeName)
        }
        if(loginModel.worker.collegeStudy!=null) {
            binding.edtStudy.setText(loginModel.worker.collegeStudy)
        }
    }

    override fun onClick(view: View?) {
        super.onClick(view)
        when (view?.id) {
            R.id.ivBack -> {
                finish()
            }
            R.id.btnNext -> {
                checkBasicFields()
            }
        }
    }

    private fun checkBasicFields() {
        requestBuilder?.college_name = binding.edtCollege.text.trim().toString()
        requestBuilder?.college_study = binding.edtStudy.text.trim().toString()
        if (fromProfile) {
            val intent = Intent()
            intent.putExtra(Constants.INTENT_KEY_DATA, requestBuilder?.college_name)
            intent.putExtra(Constants.INTENT_KEY_DATA_TWO, requestBuilder?.college_study)
            setResult(10011, intent)
            finish()
            endAct(this@CollegeActivity)
        } else {
            if (Utils.isNetworkAvailableWithoutMessage(this)) {
                apiUpdateStep2(requestBuilder!!)
            } else {
                internetDialogShow()
            }
        }
    }
    private fun apiUpdateStep2(requestBuilder: ProfileRequest) {
        viewModel.updateProfile(requestBuilder, this).observeResource(this) {
            if (it.data?.status != null) {
                if (it.data.status!!) {
                    startActivity(Intent(this@CollegeActivity, Step3Activity::class.java))
                } else {
                    onInfo(it.data.message)
                }
            }
        }
    }
}

