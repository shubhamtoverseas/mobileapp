package ai.maidmatch.ui.employer.activities
import dagger.hilt.android.AndroidEntryPoint
import ai.maidmatch.utils.setBackgroundRes

import ai.maidmatch.R
import ai.maidmatch.api.request.EmployeeProfileRequest
import ai.maidmatch.base.BaseActivity
import ai.maidmatch.databinding.ActivityStep1EmployerBinding
import ai.maidmatch.models.JobItem
import ai.maidmatch.models.LoginResponse
import ai.maidmatch.models.MyExtraData
import ai.maidmatch.models.RolesResponse
import ai.maidmatch.models.toSerializable
import ai.maidmatch.`object`.Constants
import ai.maidmatch.`object`.FontManager
import ai.maidmatch.`object`.IntentSerializationHelper.serializedExtra
import ai.maidmatch.`object`.JsonUtil
import ai.maidmatch.ui.dialogs.DialogMultiSelection
import ai.maidmatch.ui.dialogs.DialogSelection
import ai.maidmatch.utils.Utils
import ai.maidmatch.utils.observeResource
import ai.maidmatch.viewmodel.ApiViewModel
import ai.maidmatch.viewmodel.UserViewModel
import android.content.Intent
import android.os.Bundle
import android.view.View
import androidx.activity.OnBackPressedCallback
import androidx.core.content.ContextCompat
import androidx.databinding.DataBindingUtil
import androidx.lifecycle.ViewModelProvider


@AndroidEntryPoint
class Step1ActivityEmployer : BaseActivity() {

    lateinit var binding: ActivityStep1EmployerBinding
    lateinit var userModel: UserViewModel
    lateinit var viewModel: ApiViewModel
    lateinit var nationalityList: ArrayList<RolesResponse>
    lateinit var languageList: ArrayList<RolesResponse>
    lateinit var contractStatusList: ArrayList<RolesResponse>
    lateinit var locationList: java.util.ArrayList<RolesResponse>
    var helper = 0
    var driver = 1
    private var experienceNo = 2
    private var experienceYes = 3
    private var selectedRole = 1
    var jobId = 0
    private var selectedExperience = 0
    private var requestTagNationality = 1001
    private var requestTagSpeak = 1002
    private var requestTagLocation = 1003
    private var requestTagContractStatus = 1004
    private var selectedContractStatus = 1
    var requestBuilder = EmployeeProfileRequest()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = DataBindingUtil.setContentView(this, R.layout.activity_step1_employer)
        FontManager.applyLocalizedFont(binding.root, this)
        setUpToolbar()
        init()
        Utils.setUpNextButton(binding.layoutNext.btnNext, getString(R.string.next), binding.layoutNext.tvErrorMain, getString(R.string.all_fields_required))
        applyClickListener()
        onBackPressedDispatcher.addCallback(this,onBackPressedCallback)
    }
    private val onBackPressedCallback = object : OnBackPressedCallback(true) {
        override fun handleOnBackPressed() {
            startActivity(Intent(this@Step1ActivityEmployer, HelperStartDateActivity::class.java))
            endAct(this@Step1ActivityEmployer)
            finish()        }
    }
    private fun applyClickListener() {
        binding.layoutSpeak.linearLayout.setOnClickListener(this)
        binding.layoutNationality.linearLayout.setOnClickListener(this)
        binding.layoutLocation.linearLayout.setOnClickListener(this)
        binding.layoutContract.linearLayout.setOnClickListener(this)
    }

    private fun setUpToolbar() {
        if(getStringDataFromPreferences(Constants.PREFERENCE_KEY_USER_NAME)=="")
            binding.toolBar.tvTitle.text = getString(R.string.step_1_of_5)
        else
            binding.toolBar.tvTitle.text = getString(R.string.step_1_of_4)

        binding.toolBar.ivBack.visibility = View.VISIBLE
        binding.toolBar.ivRightStep.setBackgroundRes(R.drawable.ic_step_1)
        binding.toolBar.ivRightStep.visibility = View.VISIBLE
        setToolBarTitleCenter( binding.toolBar.tvTitle)
        binding.clickListener = this
        statusBarColor(R.color.white)

    }

    private fun init() {
        if (intent.hasExtra(Constants.INTENT_KEY_DATA)) {
            jobId = intent.getIntExtra(Constants.INTENT_KEY_DATA, 0)
        }
        if (intent.hasExtra(Constants.INTENT_KEY_DATA_TWO)) {
            requestBuilder = intent.serializedExtra<EmployeeProfileRequest>(Constants.INTENT_KEY_DATA_TWO)!!
        }
        putIntDataInPreferences(Constants.PREFERENCE_KEY_LOGIN_STEP, 1)
        nationalityList = arrayListOf()
        contractStatusList = arrayListOf()
        languageList = arrayListOf()
        locationList = arrayListOf()
        userModel = ViewModelProvider(this)[UserViewModel::class.java]
        observeLoaderAndError(userModel)
        viewModel = ViewModelProvider(this)[ApiViewModel::class.java]
        observeLoaderAndError(viewModel)
        if (Utils.isNetworkAvailableWithoutMessage(this)) {
            getLanguageList()
        }
    }
    fun getLanguageList() {
        languageList.clear()
        languageList.addAll(
            listOf(
                1 to getString(R.string.english),
                2 to getString(R.string.cantonese),
                3 to getString(R.string.mandarin),
                4 to getString(R.string.arabic),
                5 to getString(R.string.tagalog),
                6 to getString(R.string.indonesian),
                7 to getString(R.string.hindi),
                8 to getString(R.string.japanese),
                9 to getString(R.string.thai)
            ).map { (id, name) -> RolesResponse().apply { this.id = id; this.name = name } }
        )
        getNationality()
    }
    private fun updateStep1InfoJobOffer() {
        requestBuilder.step = 2
        requestBuilder.roleId = selectedRole
        requestBuilder.spokenLanguage = Utils.getCommaSeparatedId(languageList)
        requestBuilder.helperNationality = Utils.getCommaSeparatedId(nationalityList)
        requestBuilder.currentLocation = Utils.getCommaSeparatedId(locationList)
        requestBuilder.overseasExp = selectedExperience
        requestBuilder.contractStatus = selectedContractStatus
        putIntDataInPreferences(Constants.PREFERENCE_KEY_HELPER_ROLE, selectedRole)
        apiUpdateStep1(requestBuilder)

    }
    override fun onClick(view: View?) {
        super.onClick(view)
        when (view?.id) {
            R.id.ivBack -> {
                startActivity(
                    Intent(
                        this@Step1ActivityEmployer,
                        HelperStartDateActivity::class.java
                    )
                )
                endAct(this@Step1ActivityEmployer)
                finish()
            }
            R.id.helperLayout -> {
                selectRole(helper)
            }
            R.id.driverlayout -> {
                selectRole(driver)
            }
            R.id.tvExperienceYes -> {
                selectRole(experienceYes)
            }
            R.id.tvExperienceNo -> {
                selectRole(experienceNo)
            }
            R.id.btnNext -> {
                if (Utils.isNetworkAvailableWithoutMessage(this)) {
                    binding.layoutNext.tvErrorMain.visibility = View.GONE
                    if(checkBasicFields()){
                        if (getBooleanDataFromPreferences(Constants.SIGN_UP_JOB_OFFER)){
                            updateStep1InfoJobOffer()
                        }else{

                            updateStep1Info()
                        }
                    }
                } else {
                    internetDialogShow()
                }
            }
            R.id.layoutNationality -> {
                val myExtraData = MyExtraData()
                myExtraData.listRoles = nationalityList
                val dataInString = JsonUtil.instance.encodeToString(myExtraData.toSerializable())
                myExtraData.data = dataInString
                val dialog = DialogMultiSelection(
                    this,
                    requestTagNationality,
                    myExtraData,
                    getString(R.string.helpers_nationality), R.layout.item_dialog_list_card
                )
                dialog.show(supportFragmentManager, "")

            }
            R.id.layoutSpeak -> {
                val myExtraData = MyExtraData()
                myExtraData.listRoles = languageList
                val dataInString = JsonUtil.instance.encodeToString(myExtraData.toSerializable())
                myExtraData.data = dataInString
                val dialog = DialogMultiSelection(
                    this,
                    requestTagSpeak,
                    myExtraData,
                    getString(R.string.should_speak),
                    R.layout.item_dialog_list_card
                )
                dialog.show(supportFragmentManager, "")

            }
            R.id.layoutLocation -> {
                val myExtraData = MyExtraData()
                myExtraData.listRoles = locationList
                val dataInString = JsonUtil.instance.encodeToString(myExtraData.toSerializable())
                myExtraData.data = dataInString
                val dialog = DialogMultiSelection(
                    this,
                    requestTagLocation,
                    myExtraData,
                    getString(R.string.helpers_current_location),   R.layout.item_dialog_list_card
                )
                dialog.show(supportFragmentManager, "")

            }
            R.id.layoutContract -> {
                val myExtraData = MyExtraData()
                myExtraData.listRoles = contractStatusList
                val dataInString = JsonUtil.instance.encodeToString(myExtraData.toSerializable())
                myExtraData.data = dataInString
                val dialog = DialogSelection(
                    this,requestTagContractStatus,
                    contractStatusList,
                    getString(R.string.contract_status)
                )
                dialog.show(supportFragmentManager, "")
            }
        }
    }
    override fun onDialogClick(isOk: Boolean, tag: Int, extraData: MyExtraData) {
        super.onDialogClick(isOk, tag, extraData)
        if (!isOk) {
            return
        }
        when (tag) {
            requestTagNationality -> {
                nationalityList = extraData.listRoles!!
                binding.layoutNationality.tvSelection.text = Utils.getCommaSeparatedName(
                    nationalityList
                )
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
            requestTagSpeak -> {
                languageList = extraData.listRoles!!
                binding.layoutSpeak.tvSelection.text = Utils.getCommaSeparatedName(languageList)
                Utils.validateSelection(
                    languageList,
                    binding.layoutSpeak.rlSelection,
                    binding.tvErrorSpeak,
                    binding.layoutNext.tvErrorMain,
                    false,
                    R.drawable.my_bg_solid_white_radius_60_stroke_color_08bbff_stroke_width_1dp,
                    R.drawable.drawable_border_red_fafafa_25
                )
                binding.layoutNext.tvErrorMain.visibility = View.GONE
            }
            requestTagLocation -> {
               locationList = extraData.listRoles!!
                binding.layoutLocation.tvSelection.text = Utils.getCommaSeparatedName(locationList)
                    Utils.validateSelection(
                        locationList,
                        binding.layoutLocation.rlSelection,
                        binding.tvErrorLocation,
                        binding.layoutNext.tvErrorMain,
                        false,
                        R.drawable.my_bg_solid_white_radius_60_stroke_color_08bbff_stroke_width_1dp,
                        R.drawable.drawable_border_red_fafafa_25
                    )
            }
            requestTagContractStatus -> {
                if(extraData.roleModel != null) {
                    binding.layoutContract.tvSelection.text = Utils.getCommaSeparatedName(
                        contractStatusList)
                    selectedContractStatus = extraData.roleModel!!.id
                    Utils.validateSelection(
                        contractStatusList,
                        binding.layoutContract.rlSelection,
                        binding.tvErrorContract,
                        binding.layoutNext.tvErrorMain,
                        false,
                        R.drawable.my_bg_solid_white_radius_60_stroke_color_08bbff_stroke_width_1dp,
                        R.drawable.drawable_border_red_fafafa_25
                    )
                }
            }
        }
    }

    private fun selectRole(role: Int) {
        when (role) {
            helper -> {
                selectedRole = 1
                binding.txtHelper.setTextColor(ContextCompat.getColor(this, R.color.black))
                binding.txtDriver.setTextColor(ContextCompat.getColor(this, R.color._898989))
                binding.helperLayout.setBackgroundResource(R.drawable.drawable_edit_text_bg)
                binding.imvHelper.setBackgroundResource(R.drawable.ic_helper_role_select)
                binding.imvDriver.setBackgroundResource(R.drawable.ic_driver_unselect_new)
                binding.driverlayout.setBackgroundResource(0)
            }
            driver -> {
                selectedRole = 2
                binding.txtDriver.setTextColor(ContextCompat.getColor(this, R.color.black))
                binding.txtHelper.setTextColor(ContextCompat.getColor(this, R.color._898989))
                binding.driverlayout.setBackgroundResource(R.drawable.drawable_edit_text_bg)
                binding.imvHelper.setBackgroundResource(R.drawable.ic_helper_role_unselect)
                binding.imvDriver.setBackgroundResource(R.drawable.ic_driver_select)
                binding.helperLayout.setBackgroundResource(0)
            }
            experienceYes -> {
                selectedExperience = 1
                binding.tvExperienceYes.setTextColor(ContextCompat.getColor(this, R.color.black))
                binding.tvExperienceNo.setTextColor(ContextCompat.getColor(this, R.color._898989))
                binding.tvExperienceYes.setBackgroundResource(R.drawable.drawable_edit_text_bg_round)
                binding.tvExperienceNo.setBackgroundResource(0)
            }
            experienceNo -> {
                selectedExperience = 0
                binding.tvExperienceNo.setTextColor(ContextCompat.getColor(this, R.color.black))
                binding.tvExperienceYes.setTextColor(ContextCompat.getColor(this, R.color._898989))
                binding.tvExperienceNo.setBackgroundResource(R.drawable.drawable_edit_text_bg_round)
                binding.tvExperienceYes.setBackgroundResource(0)
            }
        }
    }

    private fun checkBasicFields():Boolean {
        var isValidated = true
        if (!Utils.validateSelection(
                languageList,
                binding.layoutSpeak.rlSelection,
                binding.tvErrorSpeak,
                binding.layoutNext.tvErrorMain,
                true,
                R.drawable.my_bg_solid_white_radius_60_stroke_color_08bbff_stroke_width_1dp,
                R.drawable.drawable_border_red_fafafa_25
            )
        ) {

            scrollToPosition(binding.txtSpeak, binding.scrollView)
             isValidated = false
        }
//
//        if (!Utils.validateSelection(
//                nationalityList,
//                binding.layoutNationality.rlSelection,
//                binding.tvErrorNationality,
//                binding.layoutNext.tvErrorMain,
//
//               true,
//                R.drawable.editext_bg_default,
//                R.drawable.drawable_border_red_fafafa_25
//            )
//        ) {
//            scrollToPosition(binding.txtNationality, binding.scrollView)
//             isValidated = false
//        }
//        if (!Utils.validateSelection(
//                locationList,
//                binding.layoutLocation.rlSelection,
//                binding.tvErrorLocation,
//                binding.layoutNext.tvErrorMain,
//                true,
//                R.drawable.editext_bg_default,
//                R.drawable.drawable_border_red_fafafa_25
//            )
//        ) {
//            scrollToPosition(binding.txtLocation, binding.scrollView)
//             isValidated = false
//        }
//        if (!Utils.validateSelection(
//                contractStatusList,
//                binding.layoutContract.rlSelection,
//                binding.tvErrorContract,
//                binding.layoutNext.tvErrorMain,
//                true,
//                R.drawable.editext_bg_default,
//                R.drawable.drawable_border_red_fafafa_25
//            )
//        ) {
//            scrollToPosition(binding.txtContract, binding.scrollView)
//             isValidated = false
//        }
        return isValidated
    }

    private fun getNationality() {
        // Add "No Preference" option and other nationality options
        nationalityList.apply {
            clear()
            add(
                RolesResponse().apply {
                    id = 0
                    isSelect = true
                    name = resources.getString(R.string.no_preference_)
                }
            )
            addAll(
                listOf(
                    71 to getString(R.string.filipino),
                    95 to getString(R.string.indonesian_nationality),
                    198 to getString(R.string.thai),
                    18 to getString(R.string.bangladeshi)
                ).map { (id, name) ->
                    RolesResponse().apply {
                        this.id = id
                        this.name = name
                    }
                }
            )
        }
// Set the hint and show selected value for the nationality layout
        with(binding.layoutNationality) {
            tvSelection.hint = resources.getString(R.string.no_preference_)
            Utils.showSelected(
                tvSelection,
                resources.getString(R.string.no_preference_),
                R.drawable.my_bg_solid_white_radius_60_stroke_color_08bbff_stroke_width_1dp,
                rlSelection
            )
        }
        getLocation()
    }

    private fun getLocation() {
        locationList.apply {
            clear()
            add(RolesResponse().apply {
                id = 0
                isSelect = true
                name = resources.getString(R.string.no_preference_)
            })
            addAll(
                listOf(
                    1 to getString(R.string.hong_kong),
                    3 to getString(R.string.macau),
                    2 to getString(R.string.overseas)
                ).map { (id, name) ->
                    RolesResponse().apply {
                        this.id = id
                        this.name = name
                    }
                }
            )
        }

        if(getStringDataFromPreferences(Constants.GPS_COUNTRY_CODE)=="MO"){
            locationList.removeAll { it.id == 2 }   // remove Overseas safely
        }
        with(binding.layoutLocation) {
            tvSelection.hint = resources.getString(R.string.no_preference_)
            Utils.showSelected(
                tvSelection,
                resources.getString(R.string.no_preference_),
                R.drawable.my_bg_solid_white_radius_60_stroke_color_08bbff_stroke_width_1dp,
                rlSelection
            )
        }
        getContractStatus()
    }

    private fun getContractStatus() {
        contractStatusList.clear()
        val roleItem = RolesResponse()
        roleItem.id = 0
        roleItem.isSelect = true
        roleItem.name = resources.getString(R.string.no_preference_)
        contractStatusList.add(roleItem)
        contractStatusList.addAll(
            listOf(
                9 to getString(R.string.prefer_finished_contract),
                10 to getString(R.string.require_finished_contract)
            ).map { (id, name) ->
                RolesResponse().apply {
                    this.id = id
                    this.name = name
                }
            }
        )
        binding.layoutContract.tvSelection.hint = resources.getString(R.string.no_preference_)
        Utils.showSelected(
            binding.layoutContract.tvSelection,
            resources.getString(R.string.no_preference_),
            R.drawable.my_bg_solid_white_radius_60_stroke_color_08bbff_stroke_width_1dp,
            binding.layoutContract.rlSelection)
        if (Utils.isNetworkAvailableWithoutMessage(this)) {
             getJobOfferInDraft()
        }
    }

    private fun updateStep1Info() {
        val requestBuilder = EmployeeProfileRequest()
        requestBuilder.step = 2
        requestBuilder.roleId = selectedRole
        requestBuilder.spokenLanguage = Utils.getCommaSeparatedId(languageList)
        requestBuilder.helperNationality = Utils.getCommaSeparatedId(nationalityList)
        requestBuilder.currentLocation = Utils.getCommaSeparatedId(locationList)
        requestBuilder.overseasExp = selectedExperience
        requestBuilder.contractStatus =selectedContractStatus
        putIntDataInPreferences(Constants.PREFERENCE_KEY_HELPER_ROLE, selectedRole)

        if (Utils.isNetworkAvailableWithoutMessage(this)) {
            apiUpdateStep1(requestBuilder)
        } else {
            internetDialogShow()
        }
    }

    override fun onResume() {
        super.onResume()
        if (Utils.isNetworkAvailableWithoutMessage(this)) {
            internetDialogDismiss()
        } else {
            internetDialogShow()
        }
    }

    private fun apiUpdateStep1(requestBuilder: EmployeeProfileRequest) {
        if(jobId==0){
            jobId = getIntDataFromPreferences(Constants.NEW_JOB_OFFER_ID)
        }
        viewModel.addUpdateEmployerJob(requestBuilder, this, jobId).observeResource(this) {
            if (it.data?.status != null) {
                if (it.data.status!!) {
                    goToStep2Screen(it.data.dataObject)
                } else {
                    onInfo(it.data.message)
                }
            }
        }
    }

    private fun goToStep2Screen(response: JobItem?) {
        putIntDataInPreferences(Constants.PREFERENCE_KEY_LOGIN_STEP, 1)
        startActivity(
            Intent(this@Step1ActivityEmployer,
                Step2ActivityEmployer::class.java)
                .putExtra(Constants.INTENT_KEY_DATA, response?.id).putExtra(Constants.INTENT_KEY_DATA_FIVE,selectedRole)
        )
        startAct(this)
    }

    private fun  getJobOfferInDraft() {
        viewModel.getEmployerProfileData(this@Step1ActivityEmployer)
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
        if (response!!.employer?.job != null) {
            putIntDataInPreferences(Constants.PREFERENCE_KEY_LOGIN_STEP, 1)
            jobId = response.employer.job!!.id!!
            putIntDataInPreferences(Constants.NEW_JOB_OFFER_ID, jobId)
            if(response.employer.officeLocation == 0){
                putBooleanDataInPreferences(Constants.SIGN_UP_JOB_OFFER, true)
            }
            if (response.employer.job!!.roleId == 1) {
                selectRole(helper)
            } else if (response.employer.job!!.roleId == 2) {
                selectRole(driver)
            }
            val languageId = response.employer.job!!.spokenLanguage
            if (!languageId.isNullOrEmpty()) {
                Utils.getNamesFromIdsString(
                    this,
                    languageId,
                    languageList,
                    binding.layoutSpeak.rlSelection,
                    binding.layoutSpeak.tvSelection
                )
            }
            val nationalityIds = response.employer.job!!.helperNationality
            if (!nationalityIds.isNullOrEmpty()) {
                Utils.getNamesFromIdsString(
                    this,
                    nationalityIds,
                    nationalityList,
                    binding.layoutNationality.rlSelection,
                    binding.layoutNationality.tvSelection
                )
            }
            val locationIds = response.employer.job!!.currentLocation
            if (!locationIds.isNullOrEmpty()) {
                Utils.getNamesFromIdsString(
                    this,
                    locationIds,
                    locationList,
                    binding.layoutLocation.rlSelection,
                    binding.layoutLocation.tvSelection
                )
            }
            if (response.employer.job!!.overseasExp == 1) {
                selectRole(experienceYes)
            } else if (response.employer.job!!.overseasExp == 0) {
                selectRole(experienceNo)
            }
            var statusIds = response.employer.job!!.contractStatus

            if(statusIds=="1"){
                statusIds = "0"
            }
            if (!statusIds.isNullOrEmpty()) {
                Utils.getNamesFromIdsString(
                    this,
                    statusIds,
                    contractStatusList,
                    binding.layoutContract.rlSelection,
                    binding.layoutContract.tvSelection
                )
            }
        }
    }
}
