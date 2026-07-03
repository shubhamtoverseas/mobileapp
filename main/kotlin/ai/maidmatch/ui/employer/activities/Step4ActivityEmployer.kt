 package ai.maidmatch.ui.employer.activities
import dagger.hilt.android.AndroidEntryPoint

import ai.maidmatch.R
import ai.maidmatch.utils.setBackgroundRes
import ai.maidmatch.api.request.EmployeeProfileRequest
import ai.maidmatch.api.response.InternalStatus
import ai.maidmatch.base.BaseActivity
import ai.maidmatch.databinding.ActivityStep4EmployerBinding
import ai.maidmatch.models.JobItem
import ai.maidmatch.models.LoginResponse
import ai.maidmatch.models.MyExtraData
import ai.maidmatch.models.RolesResponse
import ai.maidmatch.`object`.Constants
import ai.maidmatch.`object`.FontManager
import ai.maidmatch.`object`.IntentSerializationHelper.serializedExtra
import ai.maidmatch.`object`.TAG
import ai.maidmatch.ui.dialogs.DialogNumberPicker
import ai.maidmatch.ui.dialogs.DialogSelection
import ai.maidmatch.utils.Utils
import ai.maidmatch.utils.observeResource
import ai.maidmatch.viewmodel.ApiViewModel
import ai.maidmatch.viewmodel.UserViewModel
import android.content.Intent
import android.os.Bundle
import android.text.Editable
import android.text.TextWatcher
import android.util.Log
import android.view.View
import androidx.activity.OnBackPressedCallback
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.content.ContextCompat
import androidx.databinding.DataBindingUtil
import androidx.lifecycle.ViewModelProvider


@AndroidEntryPoint
 class Step4ActivityEmployer : BaseActivity() {
    lateinit var binding: ActivityStep4EmployerBinding
    private var requestTagNationality = 1001
    private var requestTagDistrict = 1002
    private var requestTagAccommodation = 1003
    private var selectedModelAccommodation: RolesResponse? = null
    private var selectedModelCountry: RolesResponse? = null
    private var selectedModelDistrict: RolesResponse? = null
    private lateinit var accommodationList: ArrayList<RolesResponse>
    private lateinit var districtList: ArrayList<RolesResponse>
    lateinit var locationList: ArrayList<RolesResponse>
    lateinit var userModel: UserViewModel
    lateinit var viewModel: ApiViewModel
    var jobId = 0
    private var districtId = 0
    var locationId : Int? = 0
    private var lastDistrict=0
    private var lastNationality = 0
    private var nationalityCode = 0
    lateinit var nationalityList: ArrayList<RolesResponse>
    var requestBuilder = EmployeeProfileRequest()
    var isMacau = false
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = DataBindingUtil.setContentView(this, R.layout.activity_step4_employer)
        FontManager.applyLocalizedFont(binding.root, this)
        setUpToolbar()
        init()
        applyClickListener()
        setDataToViews()

        onBackPressedDispatcher.addCallback(this,onBackPressedCallback)
    }    private val onBackPressedCallback = object : OnBackPressedCallback(true) {
        override fun handleOnBackPressed() {
            startActivity(
                Intent(
                    this@Step4ActivityEmployer,
                    Step3ActivityEmployer::class.java
                )
            )
            endAct(this@Step4ActivityEmployer)

        }
    }
    private fun setDataToViews() {
        Utils.focusCardViewColorChange(binding.cardExp,binding.edtSize,this)
        binding.layoutLocation.ivArrow.visibility = View.GONE
    }

    private fun applyClickListener() {
        binding.layoutNationality.linearLayout.setOnClickListener(this)
        binding.layoutDistrict.linearLayout.setOnClickListener(this)
        binding.layoutHelpersAccomodation.linearLayout.setOnClickListener(this)
        binding.layoutLocation.linearLayout.setOnClickListener(this)
    }

    private fun setUpToolbar() {
        binding.toolBar.tvTitle.text = getString(R.string.step_4_of_5)
        binding.toolBar.ivBack.visibility = View.VISIBLE
        binding.toolBar.ivRightStep.setBackgroundRes(R.drawable.ic_step_4)
        binding.toolBar.ivRightStep.visibility = View.VISIBLE
        setToolBarTitleCenter( binding.toolBar.tvTitle)
        statusBarColor(R.color.white)
    }

    private fun init() {
        binding.layoutNext.btnNext.visibility = View.VISIBLE
        binding.layoutNext.btnNext.text = resources.getString(R.string.next)
        accommodationList = arrayListOf()
        districtList = arrayListOf()
        locationList = arrayListOf()
        nationalityList = arrayListOf()
        binding.layoutNext.tvErrorMain.text =
            resources.getString(R.string.please_fill_all_required_fields)
        // Only set login step to 4 during initial signup, not when editing from home
        if (getIntDataFromPreferences(Constants.PREFERENCE_KEY_LOGIN_STEP) < 7) {
            putIntDataInPreferences(Constants.PREFERENCE_KEY_LOGIN_STEP, 4)
        }
        userModel = ViewModelProvider(this)[UserViewModel::class.java]
        viewModel = ViewModelProvider(this)[ApiViewModel::class.java]
        observeLoaderAndError(viewModel)
        if(getStringDataFromPreferences(Constants.GPS_COUNTRY_CODE) == "MO"){
          isMacau = true
        }
        binding.etSurname.addTextChangedListener(object : TextWatcher {
            private var isUpdating = false
            override fun afterTextChanged(s: Editable?) {
                if (!isUpdating) {
                    isUpdating = true
                    s?.let {
                        val originalText = it.toString()
                        val capitalizedText = capitalizeWords(originalText)

                        if (originalText != capitalizedText) {
                            // Update the EditText content without losing cursor position
                            binding.etSurname.setText(capitalizedText)
                            binding.etSurname.setSelection(capitalizedText.length)
                        }
                    }
                    isUpdating = false
                }
                val name = s.toString().trim()
                binding.tvErrorSurname.visibility = View.GONE
                if (name.isNotEmpty()) {
                    binding.etSurname.setBackgroundRes(R.drawable.my_bg_solid_white_radius_60_stroke_color_08bbff_stroke_width_1dp)
                } else {
                    binding.etSurname.setBackgroundRes(R.drawable.editext_bg_default)
                }

            }
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {
            }
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {
            }
        })
        binding.etGivenName.addTextChangedListener(object : TextWatcher {
            private var isUpdating = false
            override fun afterTextChanged(s: Editable?) {

                if (!isUpdating) {
                    isUpdating = true
                    s?.let {
                        val originalText = it.toString()
                        val capitalizedText = capitalizeWords(originalText)

                        if (originalText != capitalizedText) {
                            // Update the EditText content without losing cursor position
                            binding.etGivenName.setText(capitalizedText)
                            binding.etGivenName.setSelection(capitalizedText.length)
                        }
                    }
                    isUpdating = false
                }
                val name = s.toString().trim()
                binding.tvErrorGivenName.visibility = View.GONE
                if (name.isNotEmpty()) {
                    binding.etGivenName.setBackgroundRes(R.drawable.my_bg_solid_white_radius_60_stroke_color_08bbff_stroke_width_1dp)
                } else {
                    binding.etGivenName.setBackgroundRes(R.drawable.editext_bg_default)
                }
            }
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {
            }
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {
            }
        })

        binding.edtSize.addTextChangedListener(object : TextWatcher {
            override fun afterTextChanged(s: Editable?) {
                val sizeText = s.toString().trim()
                val invalidSizes = setOf("", "0", "00", "000", "0000", "00000")
                if (sizeText !in invalidSizes) {
                    binding.tvErrorFlatSize.visibility = View.GONE
                    binding.layoutNext.tvErrorMain.visibility = View.GONE
                }
            }
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {}
        })

        if (Utils.isNetworkAvailableWithoutMessage(this)) {
            getNationality()
        }
    }

    override fun onClick(view: View?) {
        super.onClick(view)
        when (view?.id) {
             R.id.ivBack -> {
                startActivity(
                    Intent(
                        this@Step4ActivityEmployer,
                        Step3ActivityEmployer::class.java
                    )
                )
                endAct(this)
               finish()
            }
            R.id.layoutHelpersAccomodation -> {
                if (accommodationList.isNotEmpty()) {
                    val dialog = DialogSelection(
                        this,
                        requestTagAccommodation,
                        accommodationList,
                        getString(R.string.helper_accomodation)
                    )
                    dialog.show(supportFragmentManager, "")

                }
            }
            R.id.layoutNationality -> {
                if (nationalityList.isNotEmpty()) {
                    val dialog = DialogNumberPicker(
                        this,
                        requestTagNationality,nationalityList,
                        "Nationality",lastNationality
                    )
                    dialog.show(supportFragmentManager, "")

                }
            }
            R.id.layoutDistrict -> {
                if(districtList.isNotEmpty()) {
                    val dialog = DialogNumberPicker(
                        this,
                        requestTagDistrict,
                        districtList,
                        getString(R.string.district),lastDistrict
                    )
                    dialog.show(supportFragmentManager, "")
                }else{
                    onInfo(ContextCompat.getString(this,R.string.no_data_found))
                }
            }
            R.id.btnNext -> {
               if(checkBasicFields()){
                   binding.layoutNext.tvErrorMain.visibility = View.GONE
                   binding.tvErrorFlatSize.visibility = View.GONE
                   val requestBuilder = EmployeeProfileRequest()
                   requestBuilder.step = 5
                   requestBuilder.surname = binding.etSurname.text.toString().trim()
                   requestBuilder.name = binding.etGivenName.text.toString().trim()
                   requestBuilder.nationality = nationalityCode
                   if(isMacau) {
                       Log.e(TAG,"no district")
                   }else{
                       requestBuilder.employerDistrict = selectedModelDistrict!!.id
                   }
                   requestBuilder.houseSize = binding.edtSize.text.toString().toInt()
                   requestBuilder.helperAccommadation = selectedModelAccommodation!!.id
                   apiUpdateStep4(requestBuilder)
               }
            }
        }
    }


    private fun checkBasicFields(): Boolean {
        var isValidated = true

        // Common styles
        val validStyle = R.drawable.my_bg_solid_white_radius_60_stroke_color_08bbff_stroke_width_1dp
        val errorStyle = R.drawable.my_bg_solid_white_radius_60_stroke_color_red_stroke_width_1dp
        val errorBorder = R.drawable.drawable_border_red_fafafa_25
        if (!Utils.validateSelection(
                accommodationList,
                binding.layoutHelpersAccomodation.rlSelection,
                binding.tvErrorHelpersAccomodation,
                binding.layoutNext.tvErrorMain,
                true,
                R.drawable.my_bg_solid_white_radius_60_stroke_color_08bbff_stroke_width_1dp,
                R.drawable.drawable_border_red_fafafa_25
            )) {
            scrollToPosition(binding.txtHelpersAccomodation, binding.scrollView)
            isValidated = false
        }
        // Surname
        if (!Utils.validateEditText(binding.etSurname, binding.tvErrorSurname, binding.layoutNext.tvErrorMain, true, validStyle, errorStyle)) {
            showErrorAndScroll(binding.textView)
            isValidated = false
        }

        // Given Name
        if (!Utils.validateEditText(binding.etGivenName, binding.tvErrorGivenName, binding.layoutNext.tvErrorMain, true, validStyle, errorStyle)) {
            showErrorAndScroll(binding.textView)
            isValidated = false
        }

        // Nationality
        if (nationalityCode == 0 && !Utils.validateSelection(nationalityList, binding.layoutNationality.rlSelection, binding.tvErrorNationality, binding.layoutNext.tvErrorMain, true, validStyle, errorBorder)) {
            showErrorAndScroll(binding.txtNationality)
            isValidated = false
        }

        // District
        if (!isMacau && districtId == 0 && !Utils.validateSelection(districtList, binding.layoutDistrict.rlSelection, binding.tvErrorDistrict, binding.layoutNext.tvErrorMain, true, validStyle, errorBorder)) {
            showErrorAndScroll(binding.txtDistrict)
            isValidated = false
        }

        // Flat Size
        val sizeText = binding.edtSize.text.toString().trim()
        val invalidSizes = setOf("", "0", "00", "000", "0000", "00000")

        if (sizeText in invalidSizes) {
            binding.layoutNext.tvErrorMain.visibility = View.VISIBLE
            binding.tvErrorFlatSize.visibility = View.VISIBLE
            isValidated = false
        } else {
            binding.tvErrorFlatSize.visibility = View.GONE
        }

        return isValidated
    }

    fun showErrorAndScroll(view: View) {
        binding.layoutNext.tvErrorMain.visibility = View.VISIBLE
        scrollToPosition(view, binding.scrollView)
    }

    private fun apiUpdateStep4(requestBuilder: EmployeeProfileRequest) {

        viewModel.addUpdateEmployerJob(requestBuilder, this, jobId).observeResource(this, onError = {
            Log.e("step 4 message>>",it.exception.toString())
            processError(it.errorMessage, it.exception, it.statusCode)
        }) {
            if (it.data?.status != null) {
                if (it.data.status!!) {
                    goToNextScreen(it.data.dataObject)
                } else {
                    onInfo(it.data.message)
                }
            }
        }
    }


    override fun onDialogClick(isOk: Boolean, tag: Int, extraData: MyExtraData) {
        super.onDialogClick(isOk, tag, extraData)
        if (!isOk && extraData.roleModel == null) {
             return
        }
        if (isOk && tag == requestTagAccommodation && extraData.roleModel != null) {
            selectedModelAccommodation = extraData.roleModel
            binding.layoutHelpersAccomodation.tvSelection.text = selectedModelAccommodation!!.name
            Utils.validateSelection(
                accommodationList,
                binding.layoutHelpersAccomodation.rlSelection,
                binding.tvErrorHelpersAccomodation,
                binding.layoutNext.tvErrorMain,
                false,
                R.drawable.my_bg_solid_white_radius_60_stroke_color_08bbff_stroke_width_1dp,
                R.drawable.drawable_border_red_fafafa_25
            )
        }
        when (tag) {

            requestTagNationality -> {
                selectedModelCountry = extraData.roleModel
                selectedModelCountry?.isSelect = true

                nationalityCode = extraData.roleModel!!.id
                lastNationality = extraData.orientation
                binding.layoutNationality.tvSelection.text = selectedModelCountry!!.name
                Utils.validateSelection(
                    nationalityList,
                    binding.layoutNationality.rlSelection,
                    binding.tvErrorNationality,
                    binding.layoutNext.tvErrorMain,
                    false,
                    R.drawable.my_bg_solid_white_radius_60_stroke_color_08bbff_stroke_width_1dp,
                    R.drawable.drawable_border_red_fafafa_25
                )
            }
            requestTagDistrict -> {
                selectedModelDistrict = extraData.roleModel
                districtId = selectedModelDistrict!!.id
                lastDistrict = extraData.orientation
                binding.layoutDistrict.tvSelection.text = selectedModelDistrict!!.name
                Utils.validateSelection(
                    districtList,
                    binding.layoutDistrict.rlSelection,
                    binding.tvErrorDistrict,
                    binding.layoutNext.tvErrorMain,
                    false,
                    R.drawable.my_bg_solid_white_radius_60_stroke_color_08bbff_stroke_width_1dp,
                    R.drawable.drawable_border_red_fafafa_25
                )
            }
            requestTagAccommodation -> {
                selectedModelAccommodation = extraData.roleModel

                binding.layoutHelpersAccomodation.tvSelection.text = selectedModelAccommodation!!.name
                Utils.validateSelection(
                    accommodationList,
                    binding.layoutHelpersAccomodation.rlSelection,
                    binding.tvErrorHelpersAccomodation,
                    binding.layoutNext.tvErrorMain,
                    false,
                    R.drawable.my_bg_solid_white_radius_60_stroke_color_08bbff_stroke_width_1dp,
                    R.drawable.drawable_border_red_fafafa_25
                )
            }
        }
    }

    private fun getNationality() {
        userModel.getNationalityList(this, 1)
            .observe(this) {
                when (it.internalStatus) {
                    InternalStatus.LOADING -> {
                        enableLoadingBar(true)
                    }
                    InternalStatus.SUCCESS -> {
                        if (it.data?.status != null) {
                            if (it.data.status!!) {
                                nationalityList.clear()
                                nationalityList.addAll(it.data.dataObject!!)
                                if(isMacau){
                                    binding.layoutDistrict.linearLayout.visibility = View.GONE
                                    binding.txtDistrict.visibility = View.GONE
                                    getHelperAccommodation()
                                }else {
                                    getDistrict(getStringDataFromPreferences(Constants.GPS_COUNTRY_CODE))
                                }
                            } else {
                                enableLoadingBar(false)
                                onInfo(it.data.message!!)
                            }
                        }
                    }
                    InternalStatus.ERROR -> {
                        enableLoadingBar(false)
                        processError(it.errorMessage, it.exception, it.statusCode)
                    }

                    InternalStatus.IDLE -> {
    // no-op
}
                }
            }
    }



    private fun getDistrict(countryId: String) {
        userModel.getDistrict(this, countryId,0)
            .observeResource(this) {
                if (it.data?.status != null) {
                    if (it.data.status!!) {
                        districtList.clear()
                        districtList.addAll(it.data.dataObject!!)
                        getHelperAccommodation()
                    } else {
                        onInfo(it.data.message!!)
                    }
                }
            }
    }
    private fun getHelperAccommodation() {
        viewModel.helperAccommodation(this)
            .observe(this) {
                when (it.internalStatus) {
                    InternalStatus.LOADING -> {
                        enableLoadingBar(true)
                    }

                    InternalStatus.SUCCESS -> {
                        if (it.data?.status != null) {
                            if (it.data.status!!) {
                                accommodationList.clear()
                                accommodationList.addAll(it.data.dataObject!!)

                                if (Utils.isNetworkAvailableWithoutMessage(this)) {
                                    getJobOfferInDraft()
                                }
                            } else {
                                enableLoadingBar(false)
                                when (it.statusCode) {
                                    Constants.UNAUTHORIZED -> {
                                        suspendOnInfo(
                                            resources.getString(R.string.app_name_display),
                                            it.data.message!!
                                        )
                                    }

                                    else -> {
                                        onInfo(it.data.message!!)
                                    }

                                }
                            }
                        }
                    }

                    InternalStatus.ERROR -> {
                        enableLoadingBar(false)
                        processError(it.errorMessage, it.exception, it.statusCode)
                    }

                    InternalStatus.IDLE -> {
    // no-op
}
                }
            }
    }
    private fun  getJobOfferInDraft() {
        viewModel.getEmployerProfileData(this@Step4ActivityEmployer)
            .observeResource(this) {
                if (it.data?.status != null) {
                    if (it.data.status!!) {
                        setProfileData(it.data.dataObject)
                    } else {
                        onInfo(it.data.message!!)
                    }
                }
            }
    }

    private fun setProfileData(response: LoginResponse?) {
        try {
            if (response!!.employer?.job != null) {
                // Only set login step to 4 if not already past signup flow
                if (getIntDataFromPreferences(Constants.PREFERENCE_KEY_LOGIN_STEP) < 7) {
                    putIntDataInPreferences(Constants.PREFERENCE_KEY_LOGIN_STEP, 4)
                }
                if(response.employer.officeLocation == 0){
                    putBooleanDataInPreferences(Constants.SIGN_UP_JOB_OFFER, true)
                }
                jobId = response.employer.job!!.id!!
                putIntDataInPreferences(Constants.NEW_JOB_OFFER_ID, jobId)
                if (!response.employer.surname.isNullOrEmpty()) {
                    binding.etSurname.setText(response.employer.surname.toString())
                }
                if (!response.employer.name.isNullOrEmpty()) {
                    binding.etGivenName.setText(response.employer.name.toString())
                }
                if (response.employer.houseSize != null && response.employer.houseSize > 0) {
                    binding.edtSize.setText(buildString {
                        append(response.employer.houseSize.toString())
                    })
                }
                if (response.employer.nationalityInfo != null) {

                 //   nationalityId = response.employer.nationality_info.countryCodeName.toString()
                    nationalityCode = response.employer.nationalityInfo.id!!
                    binding.layoutNationality.tvSelection.text = response.employer.nationalityInfo.name
                    binding.layoutNationality.rlSelection.setBackgroundRes(R.drawable.drawable_border_primary_white_bg)
                }

                if (response.employer.locationInfo != null) {
                    locationId = response.employer.locationInfo.id!!

                    locationList.forEachIndexed { _, city ->
                        if (city.id == locationId) {
                            city.isSelect = true
                        }
                    }
                    binding.layoutLocation.tvSelection.isEnabled = false
                    binding.layoutLocation.tvSelection.isClickable = false
                    binding.layoutLocation.tvSelection.text = response.employer.locationInfo.name
                    binding.layoutLocation.rlSelection.setBackgroundRes(R.drawable.drawable_edittext_gray_round)

                }

                if (response.employer.districtInfo != null) {
                    districtId = response.employer.districtInfo.id!!
                    selectedModelDistrict = RolesResponse()
                    selectedModelDistrict!!.id = districtId
                    binding.layoutDistrict.tvSelection.text = response.employer.districtInfo.name
                    binding.layoutDistrict.rlSelection.setBackgroundRes(R.drawable.my_bg_solid_white_radius_60_stroke_color_08bbff_stroke_width_1dp)
                }
                if (response.employer.job!!.helper_accommadation_info != null) {
                    selectedModelAccommodation = RolesResponse()
                    selectedModelAccommodation!!.id = response.employer.job!!.helper_accommadation_info!!.id!!
                    for(item in accommodationList){
                        if(item.id == selectedModelAccommodation!!.id){
                            item.isSelect = true
                        }
                    }
                    binding.layoutHelpersAccomodation.tvSelection.text = response.employer.job!!.helper_accommadation_info!!.name
                    binding.layoutHelpersAccomodation.rlSelection.setBackgroundRes(R.drawable.my_bg_solid_white_radius_60_stroke_color_08bbff_stroke_width_1dp)
                }
            }
        }catch (e:Exception){
            Log.e(TAG, "Failed to bind employer profile data", e)
        }
    }

    var resultLauncher =
        registerForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
            if (result.resultCode == 1001) {
                setResult(result.resultCode)
                finish()
                endAct(this)
            } else if (result.resultCode == 1005) {
                if (result.data!!.hasExtra(Constants.INTENT_KEY_DATA)) {
                    requestBuilder =
                        result.data!!.serializedExtra<EmployeeProfileRequest>(Constants.INTENT_KEY_DATA)!!
                }
            }
        }

    private fun goToNextScreen(response: JobItem?) {
            putStringDataInPreferences(Constants.PREFERENCE_KEY_USER_NAME, response!!.name)

            if (getIntDataFromPreferences(Constants.PREFERENCE_KEY_LOGIN_STEP) < 7) {
                putIntDataInPreferences(Constants.PREFERENCE_KEY_LOGIN_STEP, 4)
            }
            startActivity(Intent(this@Step4ActivityEmployer,
                Step5ActivityEmployer::class.java))
            startAct(this)
    }
}
