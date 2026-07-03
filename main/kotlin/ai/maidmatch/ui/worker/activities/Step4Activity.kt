package ai.maidmatch.ui.worker.activities
import dagger.hilt.android.AndroidEntryPoint


import ai.maidmatch.R
import ai.maidmatch.adapters.RecyclerViewAdapter
import ai.maidmatch.api.request.ExperienceRequest
import ai.maidmatch.api.request.ProfileRequest
import ai.maidmatch.api.response.InternalStatus
import ai.maidmatch.base.BaseActivity
import ai.maidmatch.databinding.ActivityStep4Binding
import ai.maidmatch.interfaces.OnItemClickListener
import ai.maidmatch.models.BaseModel
import ai.maidmatch.models.ExperienceItem
import ai.maidmatch.models.LoginResponse
import ai.maidmatch.models.RolesResponse
import ai.maidmatch.`object`.Constants
import ai.maidmatch.`object`.ExperienceValidator
import ai.maidmatch.`object`.FontManager
import ai.maidmatch.`object`.IntentSerializationHelper.serializedExtra
import ai.maidmatch.`object`.IntentSerializationHelper.withSerialized
import ai.maidmatch.`object`.TAG
import ai.maidmatch.ui.worker.ContractEndDateActivity
import ai.maidmatch.ui.worker.activities.Step3Activity.Companion.expCount
import ai.maidmatch.ui.worker.activities.Step3Activity.Companion.expLocalCount
import ai.maidmatch.utils.DateTimeUtils
import ai.maidmatch.utils.Utils
import ai.maidmatch.utils.observeResource
import ai.maidmatch.utils.setBackgroundRes
import ai.maidmatch.viewmodel.ApiViewModel
import ai.maidmatch.viewmodel.UserViewModel
import android.app.AlertDialog
import android.content.Intent
import android.graphics.Color
import android.os.Bundle
import android.text.Editable
import android.text.TextWatcher
import android.util.Log
import android.view.View
import android.view.WindowManager
import android.widget.EditText
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import androidx.activity.OnBackPressedCallback
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.content.ContextCompat
import androidx.core.content.res.ResourcesCompat
import androidx.core.graphics.drawable.toDrawable
import androidx.core.widget.addTextChangedListener
import androidx.databinding.DataBindingUtil
import androidx.lifecycle.ViewModelProvider
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

@AndroidEntryPoint
class Step4Activity : BaseActivity(), OnItemClickListener<BaseModel> {

    lateinit var binding: ActivityStep4Binding
    lateinit var userModel: UserViewModel
    lateinit var viewModel: ApiViewModel
    lateinit var locationList: ArrayList<RolesResponse>
    internal lateinit var experienceList: ArrayList<ExperienceItem>
    internal lateinit var districtList: ArrayList<RolesResponse>
    lateinit var nationalityList: ArrayList<RolesResponse>
    lateinit var languageList: ArrayList<RolesResponse>
    internal lateinit var familyList: ArrayList<RolesResponse>
    private var contractStatusList = mutableListOf<RolesResponse>()
    internal lateinit var roleList: ArrayList<RolesResponse>
    internal lateinit var dutiesIds: ArrayList<Int>
    internal lateinit var childAgeDialog: androidx.appcompat.app.AlertDialog
    internal lateinit var childAgeDialogBuilder: androidx.appcompat.app.AlertDialog.Builder
    // Exposed for the extracted dialog extensions (Step4Dialogs.kt): a `this::foo.isInitialized`
    // check on a lateinit field can't be done from an extension in another file (AN-27).
    internal val isChildAgeDialogBuilderInitialized get() = this::childAgeDialogBuilder.isInitialized
    lateinit var adapterDialog: RecyclerViewAdapter<BaseModel>
    var linearLayoutManagerDialog: LinearLayoutManager? = null
    internal var locationId = "HK"
    internal var locationIdInt = 1
    internal var locationCode = ""
    internal var fromProfile = false
    internal var visaExpiryDate = ""
    internal var mEarlyReleaseDate = ""
    internal var mExceptReleasedEarly = 0
    internal var terminatedReason =0
    internal var contractStatusId = 0
    internal var nationalityId = 0
    internal var lastLocation = 0
    internal var lastRole =0
    private var lastReason = 0
    internal var lastNationality = 0
    internal var districtId = 0
    internal var actionStatus="add"
    var languageId = ""

    internal var familyId = 0
    internal var lastDistrict = 0
    internal var lastLanguage = 0
    internal var lastFamily = 0
    var openDialog = ""
    internal var cookingIds = ""

    internal var experienceId = 0
    internal var isMainDuties = false
    internal var currentLocationId = 1
    var roleId = 1
    internal var myRoleId = 1
    var isValidated = true
    val yes = 0
    val no = 1
    private var isContractStatusChanged = false
    internal var lastMonth = 0
    internal var lastYear = 0
    internal var selectedMonth = ""
    internal var selectedYear = ""
    private var flatOrHouseSize = ""
    internal var apiEndDate = ""
    internal var apiStartDate = ""
    private var requestBuilder = ProfileRequest()
    internal var currentContract = ExperienceItem()

    internal var shiftExpRequest = ExperienceItem()
    internal var contractStatusValid = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = DataBindingUtil.setContentView(this, R.layout.activity_step4)
        FontManager.applyLocalizedFont(binding.root,this)
        init()
        onBackPressedDispatcher.addCallback(this,onBackPressedCallback)
    }

    private fun setUpToolbar() {
        statusBarColor(R.color.white)
        if(fromProfile){
            binding.toolBar.tvTitle.text = getString(R.string.current_contract)
            binding.toolBar.ivRightStep.visibility = View.GONE
            binding.currentContractTitle.visibility = View.GONE
        } else {
            binding.toolBar.tvTitle.text = getString(R.string.step_4_of_5)
            binding.toolBar.ivRightStep.setBackgroundRes(R.drawable.ic_step_4)
            binding.toolBar.ivRightStep.visibility = View.VISIBLE
            setToolBarTitleCenter( binding.toolBar.tvTitle)
            putIntDataInPreferences(Constants.PREFERENCE_KEY_LOGIN_STEP, 4)
        }
        binding.toolBar.ivBack.visibility = View.VISIBLE
        binding.clicklistener = this
        if(isLocalWorker()) {
            binding.btnSubmit.text = buildString {
                append(
                    ContextCompat.getString(
                        this@Step4Activity,
                        R.string.confirm_current_contract
                    )
                )
            }
        }else{
            binding.btnSubmit.text = buildString {
                append(ContextCompat.getString(this@Step4Activity, R.string.confirm_work_experience))
                append(" 1")
            }
        }
    }
    internal fun fillContractStatus(){
        contractStatusValid = false
        binding.txtContractStatusValue.setTextColor(getColor(R.color.red))
        binding.txtContractStatusValue.text = getString(R.string.please_fill_the_contract_status)
        binding.txtContractStatusValue.setCompoundDrawablesWithIntrinsicBounds(R.drawable.ic_info_fill_red,0,R.drawable.open_in_new,0)
        binding.visaExpiryDateTitle.visibility = View.INVISIBLE
        binding.txtVisaExpiryDate.visibility = View.GONE
        binding.txtEarlyReleaseDate.visibility = View.GONE
        binding.earlyReleaseDateTitile.visibility = View.GONE
        binding.btnMoveToPastExp.setTextColor(getColor(R.color._7C7C7C))
        binding.btnMoveToPastExp.isClickable = false
        binding.btnMoveToPastExp.setBackgroundRes(R.drawable.drawable_button_bg_grey)
    }
    private fun resetContractStatus(){
        binding.txtContractStatusValue.setTextColor(getColor(R.color.black))
        binding.txtContractStatusValue.text = ""
        binding.txtContractStatusValue.setCompoundDrawablesWithIntrinsicBounds(0,0,0,0)
        binding.visaExpiryDateTitle.visibility = View.VISIBLE
        binding.txtVisaExpiryDate.visibility = View.VISIBLE
    }
    private fun init() {

        if (intent.hasExtra(Constants.INTENT_KEY_DATA)) {
            fromProfile = intent.getBooleanExtra(Constants.INTENT_KEY_DATA, false)
        }
        if(intent.hasExtra(Constants.INTENT_KEY_DATA_FOUR)){
            currentContract = intent.serializedExtra<ExperienceItem>(Constants.INTENT_KEY_DATA_FOUR)!!
            val currentExperienceId = currentContract.id ?: currentContract.experience_id
            if(currentExperienceId!=null){
                experienceId = currentExperienceId
                actionStatus = "edit"
            }
        }
        if(intent.hasExtra(Constants.INTENT_KEY_DATA_SEVEN)){
            shiftExpRequest = intent.serializedExtra<ExperienceItem>(Constants.INTENT_KEY_DATA_SEVEN)!!
        }
        if(fromProfile && shiftExpRequest.experience_id==null){
            binding.btnMoveToPastExp.visibility = View.VISIBLE
        }
        setUpToolbar()
        userModel = ViewModelProvider(this)[UserViewModel::class.java]
        observeLoaderAndError(userModel)
        viewModel = ViewModelProvider(this)[ApiViewModel::class.java]
        observeLoaderAndError(viewModel)
        experienceList = arrayListOf()
        if (intent.hasExtra(Constants.INTENT_KEY_DATA_FIVE)) {
            experienceList = intent.serializedExtra<ArrayList<ExperienceItem>>(Constants.INTENT_KEY_DATA_FIVE)
                ?: arrayListOf()
        }
        locationList = arrayListOf()
        districtList = arrayListOf()
        nationalityList = arrayListOf()
        languageList = arrayListOf()
        familyList = arrayListOf()
        contractStatusList = arrayListOf()

        dutiesIds = arrayListOf()
        roleList = arrayListOf()
        roleList.add(RolesResponse().apply {
            id = 100
            isSelect = true
            name = getString(R.string.helper)
        })

        roleList.add(RolesResponse().apply {
            id = 200
            isSelect = false
            name = getString(R.string.driver)
        })

        binding.txtMyRoleValue.text = roleList[0].name
        binding.txtMyRoleValue.setBackgroundRes(R.drawable.drawable_border_primary_white_bg)

        Utils.focusOrFilledCardViewColorChange(binding.cardExp, binding.edtSize,this)
        binding.edtSize.addTextChangedListener(object : TextWatcher {
                override fun afterTextChanged(s: Editable?) {
                    flatOrHouseSize = s.toString().trim()
                    // Only set houseSize if not empty and not zero
                    currentContract.houseSize = flatOrHouseSize.toIntOrNull() ?: 0
                    if (flatOrHouseSize.isNotEmpty() && flatOrHouseSize != "0") {
                        binding.txtErrorFlat.visibility = View.GONE
                        // Reset background to normal when valid
                        binding.edtSize.background = null
                        binding.cardExp.setCardBackgroundColor(ContextCompat.getColor(this@Step4Activity, android.R.color.transparent))
                        validationDone()
                    } else {
                        binding.txtErrorFlat.visibility = View.VISIBLE
                        // Set error border when invalid
                        binding.edtSize.background = null
                        binding.cardExp.setCardBackgroundColor(ContextCompat.getColor(this@Step4Activity, android.R.color.transparent))
                        binding.cardExp.strokeColor = ContextCompat.getColor(this@Step4Activity, R.color.red)
                        binding.cardExp.strokeWidth = resources.getDimensionPixelSize(R.dimen._2sdp)
                        validationDone()
                    }
                }

            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {
            }

            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {
            }
        })
        // Work location is now chosen from the country_list API via the in-app picker dialog
        // (see the R.id.txtLocationValue branch in onClick and the "Location" branch in
        // locationDialog), replacing the third-party CountryCodePicker.

        prepareMonthYear(isEnd = false)   // START

        if (Utils.isNetworkAvailableWithoutMessage(this)) {
            getLocation()
        }
    }

    override fun onResume() {
        super.onResume()
        isContractStatusChanged = false
        expCount = expLocalCount
    }

    override fun onClick(view: View?) {
        super.onClick(view)
        when (view?.id) {
            R.id.txtContractStatusValue -> {
                val endDate = currentContract.endDate
                if ((endDate.isNullOrEmpty() || endDate.length == 7)||
                    (currentContract.visa_expiry_date.isNullOrEmpty() || currentContract.visa_expiry_date!="") ) {
                        requestBuilder = ProfileRequest().apply {
                            contract_status = contractStatusId
                            visa_expiry_date = visaExpiryDate.ifEmpty { null }
                            earlyReleaseDate = mEarlyReleaseDate.ifEmpty { null }
                            exceptReleasedEarly = mExceptReleasedEarly
                            terminated_reason = if (terminatedReason != 0) terminatedReason else null
                            contract_end_date = apiEndDate.ifEmpty { null }
                        }
                        resultLauncher.launch(
                            Intent(this@Step4Activity,
                                ContractEndDateActivity::class.java).apply {
                                putExtra(Constants.INTENT_KEY_DATA_SEVEN, true)
                                withSerialized(Constants.INTENT_KEY_DATA, requestBuilder)
                            }
                        )
                        startAct(this)
                }
            }
            R.id.txtMonth,
            R.id.txtYear -> {
                openMonthYearDialog()
            }
            R.id.ivBack -> {
                if(fromProfile) {
                    setResult(1002)
                    finish()
                }
                else {
                    startActivity(Intent(this@Step4Activity, Step3Activity::class.java))
                    endAct(this)
                    finish()
                }

            }
            R.id.txtMyRoleValue -> {
                if (roleList.isNotEmpty()) {
                    openDialog = "My role"
                    locationDialog(resources.getString(R.string.my_role), roleList, binding.txtMyRoleValue)
                }
            }
            R.id.txtLocationValue -> {
                if (locationList.isNotEmpty()) {
                    openDialog = "Location"
                    locationDialog(
                        resources.getString(R.string.work_location),
                        locationList, binding.txtLocationValue
                    )
                }
            }
            R.id.txtDistrictValue -> {
                if (districtList.isNotEmpty()) {
                    openDialog = "District"
                    locationDialog(
                        resources.getString(R.string.district),
                        districtList, binding.txtDistrictValue
                    )
                } else if (Utils.isNetworkAvailableWithoutMessage(this)) {
                    // District list not yet loaded, fetch it first
                    getDistrict(true)
                }
            }
            R.id.txtNationalityValue -> {
                if (nationalityList.isNotEmpty()) {
                    openDialog = "Nationality"
                    locationDialog(
                        resources.getString(R.string.emplyer_nationality),
                        nationalityList, binding.txtNationalityValue
                    )
                }
            }
            R.id.txtLanguageValue -> {
                if (languageList.isNotEmpty()) {
                    openDialog = "Language"
                    locationDialog(
                        resources.getString(R.string.language_spoken),
                        languageList, binding.txtLanguageValue
                    )
                }
            }
            R.id.txtFamilyValue -> {
                if (familyList.isNotEmpty()) {
                    openDialog = "Family"
                    locationDialog(
                        resources.getString(R.string.family_size),
                        familyList, binding.txtFamilyValue
                    )
                }
            }
            R.id.txtReasonValue -> {
                if (contractStatusList.isNotEmpty()) {
                    openDialog = "Reason"
                    locationDialog(
                        resources.getString(R.string.contract_status),
                        contractStatusList as ArrayList<RolesResponse>, binding.txtReasonValue
                    )
                }
            }

            R.id.containerMain -> {
                resultLauncher.launch(
                    Intent(
                        this@Step4Activity, MainDutiesActivity::class.java)
                        .putIntegerArrayListExtra(Constants.INTENT_KEY_DATA, dutiesIds)
                        .putExtra(Constants.INTENT_KEY_DATA_TWO, 1)
                        .putExtra(Constants.INTENT_KEY_DATA_THREE, cookingIds)
                        .putExtra(Constants.INTENT_KEY_DATA_FIVE,myRoleId)
                        .putExtra(Constants.INTENT_KEY_DATA_SIX,fromProfile)
                )
                startAct(this)
            }

            R.id.btnSubmit -> {
                isNavigatingAway = true
                putBooleanDataInPreferences("KEY_SESSION_RESTORE", false)
                if (Utils.isNetworkAvailableWithoutMessage(this)) {
                    if (checkBasicFields()) {
                        // Request Builder
                        val experience = ExperienceItem().apply {

                            if (experienceId > 0) id = experienceId

                            experience_worker_role = myRoleId
                            domestic_experience = currentLocationId == 2
                            work_country_id = workCountryCodeName()
                            family_size = familyId

                            if (locationCode == getString(R.string.hk_country_code)) {
                                district_id = districtId
                            }

                            main_duties = ArrayList(dutiesIds)

                            if (dutiesIds.contains(10)) {
                                cooking = cookingIds
                            }

                            employer_nationality = nationalityId
                            houseSize = binding.edtSize.text.toString().trim().toIntOrNull() ?: 0
                            spoken_language = languageId
                            startDate = apiStartDate
                            contract_status = contractStatusId

                            if (contract_status == 1) {
                                endDate = apiEndDate
                                visa_expiry_date = visaExpiryDate

                                exceptReleasedEarly = mExceptReleasedEarly
                                earlyReleaseDate = if (mExceptReleasedEarly == 1) mEarlyReleaseDate else ""

                                contract_end_date = null
                            } else {
                                contract_end_date = apiEndDate
                                endDate = apiEndDate
                            }

                            if (contractStatusId == 5) {
                                terminated_reason = terminatedReason.toString()
                            }

                            current_contract = 1

                            action = actionStatus
                        }

                        // Use robust matching to update or add
                        val existingIndex = experienceList.indexOfFirst {
                            val idToMatch = it.id ?: it.experience_id
                            val myId = experienceId
                            (idToMatch != null && idToMatch > 0 && idToMatch == myId) || it.current_contract == 1
                        }

                        if (existingIndex >= 0) {
                            experienceList[existingIndex] = experience
                        } else {
                            experienceList.add(0, experience)
                        }

                        requestBuilder.step = 5
                        requestBuilder.experience = experienceList
                        apiUpdateStep4(requestBuilder)
                    }
                } else {
                    internetDialogShow()
                }
            }
            R.id.btnMoveToPastExp ->{
                isNavigatingAway = true
                putBooleanDataInPreferences("KEY_SESSION_RESTORE", false)
                expCount = 2
                val requestBuilder = ExperienceItem()
                requestBuilder.experience_id = experienceId
                requestBuilder.shiftType = "down"
                requestBuilder.action =""
                currentContract.work_country_id = workCountryCodeName()
                currentContract.work_country_id_val = locationIdInt
                currentContract.work_country_name = binding.txtLocationValue.text.toString().trim()
                currentContract.district_id = if (isHKLocationSelected()) districtId else 0
                currentContract.houseSize = binding.edtSize.text.toString().trim().toIntOrNull() ?: 0
                       resultLauncher.launch(
                    Intent(
                        this@Step4Activity,
                        AddNewExperienceActivity::class.java
                    ).withSerialized(Constants.INTENT_KEY_DATA_FOUR, currentContract)
                        .putExtra(Constants.INTENT_KEY_DATA_TWO, true)
                        .putExtra(Constants.INTENT_KEY_DATA_SIX,true)
                        .withSerialized(Constants.INTENT_KEY_DATA_SEVEN, requestBuilder)
                )
                startAct(this)
            }
        }
    }

    internal fun resetStartDateError() {

        binding.txtStartDateError.visibility = View.GONE
        binding.txtErrorNext.visibility = View.GONE

        binding.txtMonth.setBackgroundRes(R.drawable.drawable_border_primary_white_bg)

        binding.txtYear.setBackgroundRes(R.drawable.drawable_border_primary_white_bg)
    }
    internal fun showError(
        errorView: View,
        scrollToView: View,
        vararg backgroundViews: View
    ) {
        errorView.visibility = View.VISIBLE
        binding.txtErrorNext.visibility = View.VISIBLE

        backgroundViews.forEach { view ->
            view.setBackgroundRes(R.drawable.drawable_border_red_white_25)
        }

        scrollToPosition(scrollToView, binding.scrollView)
    }

    fun yearMonthValue(date: String): Int {
        val parts = date.split("-")
        val year = parts[0].toInt()
        val month = parts[1].toInt()
        return year * 12 + month
    }

    private fun findCurrentContractOverlap(): ExperienceItem? {
        if (apiStartDate.isEmpty() || experienceList.isEmpty()) return null

        // Filter out the current contract itself from the overlap check
        val otherExperiences = experienceList.filter { exp ->
            val expId = exp.id ?: exp.experience_id
            val isCurrentContract = exp.current_contract == 1
            val isEditing = experienceId > 0 && expId == experienceId
            !isCurrentContract && !isEditing
        }

        if (otherExperiences.isEmpty()) return null

        if (apiEndDate.isNotEmpty()) {
            return ExperienceValidator.findOverlap(
                otherExperiences,
                apiStartDate,
                apiEndDate,
                experienceId
            )
        }

        val selectedStartValue = ExperienceValidator.monthValue(apiStartDate)
        if (selectedStartValue == 0) return null

        return otherExperiences.firstOrNull { exp ->
            !exp.startDate.isNullOrEmpty() &&
                    !exp.endDate.isNullOrEmpty() &&
                    selectedStartValue >= ExperienceValidator.monthValue(exp.startDate) &&
                    selectedStartValue < ExperienceValidator.monthValue(exp.endDate)
        }
    }

    internal fun validateCurrentContractDoesNotOverlap(showPopup: Boolean = true): Boolean {
        val overlap = findCurrentContractOverlap() ?: return true

        val locationName = overlap.workLocation?.name
            ?: overlap.work_country_name
            ?: getString(R.string.work_experience)

        val message = getString(
            R.string.overlapping_work_experience_detailed,
            locationName,
            ExperienceValidator.formatMonth(overlap.startDate),
            ExperienceValidator.formatMonth(overlap.endDate)
        )

        binding.txtStartDateError.visibility = View.VISIBLE
        binding.txtStartDateError.text = message
        binding.txtMonth.setBackgroundRes(R.drawable.drawable_border_red_white_25)
        binding.txtYear.setBackgroundRes(R.drawable.drawable_border_red_white_25)
        scrollToPosition(binding.txtStartDate, binding.scrollView)
        if (showPopup) {
            onInfo(message)
        }
        return false
    }

    private fun checkBasicFields():Boolean {
         isValidated = true

        // Helper method for showing errors
        val month = binding.txtMonth.text.toString()
        val year = binding.txtYear.text.toString()
        if (month.isEmpty()){
            binding.txtStartDateError.visibility = View.VISIBLE
            binding.txtStartDateError.text = getString(R.string.please_select_start_date)
            binding.txtMonth.setBackgroundRes(R.drawable.drawable_border_red_white_25)

            isValidated = false
            scrollToPosition(binding.txtStartDate, binding.scrollView)
        }
        if(year.isEmpty()){
            binding.txtStartDateError.visibility = View.VISIBLE
            binding.txtStartDateError.text = getString(R.string.please_select_start_date)


            binding.txtYear.setBackgroundRes(R.drawable.drawable_border_red_white_25)

            isValidated = false
            scrollToPosition(binding.txtStartDate, binding.scrollView)
        }
        else{
            val startMonthYear ="$year-$month"
            apiStartDate = DateTimeUtils.getDateFromUTCString(
                startMonthYear,
                "yyyy-MMMM",
                Constants.DATE_FORMAT_YYYY_MM
            )
            if (apiEndDate.isNotEmpty()) {

                val endDate = extractYearMonth(apiEndDate)
                val startDate = extractYearMonth(apiStartDate)

                if (endDate != null && startDate != null) {

                    val (endYear, endMonth) = endDate
                    val (startYear, startMonth) = startDate

                    val startValue = startYear * 100 + startMonth
                    val endValue   = endYear * 100 + endMonth

                    // ✅ Correct rule: start must be <= end
                    if (startValue > endValue) {

                        binding.txtEndDateError.visibility = View.VISIBLE
                        binding.txtEndDateError.text =
                            getString(R.string.start_date_must_be_past_date)

                        scrollToPosition(binding.txtStartDate, binding.scrollView)
                        isValidated = false
                    }
                }
            }


        }

        if (!isMainDuties) {
            binding.txtDutiesError.visibility = View.VISIBLE
            scrollToPosition(binding.containerMain, binding.scrollView)
            isValidated = false
        }

        val flatSize = binding.edtSize.text.toString().trim()
        if (flatSize.isEmpty() || flatSize.matches("0+".toRegex())) {
            showError(binding.txtErrorFlat, binding.edtSize, binding.edtSize)
            scrollToPosition(binding.txtTitleFlat, binding.scrollView)
            isValidated = false
        }
        if (familyId == 0) {
            showError(
                binding.txtErrorFamily,
                binding.txtFamilyValue,
                binding.txtFamilyValue
            )
            scrollToPosition(binding.txtFamily, binding.scrollView)
            isValidated = false
        }
        if (languageId.isEmpty()) {
            showError(
                binding.txtErrorLanuage,
                binding.txtLanguageValue,
                binding.txtLanguageValue
            )
            scrollToPosition(binding.txtLanguage, binding.scrollView)
            isValidated = false
        }

        if (nationalityId == 0) {
            showError(
                binding.txtErrorNationality,
                binding.txtNationalityValue,
                binding.txtNationalityValue
            )
            scrollToPosition(binding.txtTitleNationality, binding.scrollView)
            isValidated = false
        }
        if (isHKLocationSelected() && binding.txtDistrictValue.text.toString()=="") {
            showError(
                binding.txtErrorDistrict,
                binding.txtDistrictValue,
                binding.txtDistrictValue
            )
            scrollToPosition(binding.txtTitleDistrict, binding.scrollView)
            isValidated = false
        }
        if (!contractStatusValid) {
            scrollToPosition(binding.currentContractTitle, binding.scrollView)
            isValidated = false
        }
        if (isValidated && !validateCurrentContractDoesNotOverlap()) {
            isValidated = false
        }

        return isValidated
    }
    /**
     * Country code name ("HK"/"MO"/ISO) for the work_country_code_name request field — never the
     * numeric id. Keeps an already-loaded code name, else resolves the selected country's
     * country_code_name from the list, falling back to HK/Macau detection then the raw locationId.
     */
    internal fun workCountryCodeName(): String {
        if (locationId.isNotBlank() && locationId.toIntOrNull() == null) return locationId
        locationList.firstOrNull { it.id == locationIdInt }?.countryCodeName
            ?.takeIf { it.isNotBlank() }?.let { return it }
        return when {
            isHKLocationSelected() -> "HK"
            locationIdInt == 853 || locationCode == "+853" -> "MO"
            else -> locationId
        }
    }

    private fun isHKLocationSelected(): Boolean {
        return locationId == "HK" ||
                locationCode == getString(R.string.hk_country_code) ||
                locationIdInt == 852 ||
                (locationList.isNotEmpty() && locationList.any { it.code == getString(R.string.hk_country_code) && it.id.toString() == locationId })
    }
    private fun isDistrictValid(): Boolean {
        return if (isHKLocationSelected()) {
            districtId != 0 && districtId != -1
        } else {
            true // district not required for other countries
        }
    }
    internal fun validationDone() {
        if(isDistrictValid() &&
            nationalityId != 0 &&  languageId.isNotEmpty() &&
            familyId != 0 && flatOrHouseSize.isNotEmpty()  &&
            isMainDuties && apiStartDate!="" && contractStatusValid &&
            findCurrentContractOverlap() == null) {

            binding.btnSubmit.setBackgroundRes(R.drawable.drawable_button_bg)
         //   binding.btnSubmit.isClickable = true
        //    binding.btnSubmit.isEnabled = true
            binding.btnMoveToPastExp.setTextColor(getColor(R.color._009AFA))
            binding.btnMoveToPastExp.isClickable = true
            binding.btnMoveToPastExp.setBackgroundRes(R.drawable.drawable_edittext_blue_round)

        }
        else{
            binding.btnSubmit.setBackgroundRes(R.drawable.drawable_button_gray)
        //    binding.btnSubmit.isClickable = false
        //    binding.btnSubmit.isEnabled = false
            binding.btnMoveToPastExp.setTextColor(getColor(R.color._7C7C7C))
            binding.btnMoveToPastExp.isClickable = false
            binding.btnMoveToPastExp.setBackgroundRes(R.drawable.drawable_button_bg_grey)

            Log.e(TAG, "detailsEnter " +  isDistrictValid()
                    +locationId+" "+districtId+" "
                    +nationalityId+" "+ languageId+" "+
                    isMainDuties+ " "+flatOrHouseSize+ " "+apiStartDate+ " "+apiEndDate)
        }
    }
    private val onBackPressedCallback = object : OnBackPressedCallback(true) {
        override fun handleOnBackPressed() {
            isNavigatingAway = true
            putBooleanDataInPreferences("KEY_SESSION_RESTORE", false)
            if(fromProfile) {
                setResult(1002)
            }else {
                startActivity(Intent(this@Step4Activity, Step3Activity::class.java))
                endAct(this@Step4Activity)
            }
            finish()
        }
    }

    private fun apiUpdateExperience(experienceRequest: ExperienceRequest) {
        viewModel.updateWorkExperience(experienceRequest, this)
            .observeResource(this) {
                val response = it.data ?: return@observeResource
                if (response.status != true) {
                    onInfo(response.message)
                    return@observeResource
                }
                // Decide next flow
                if (shiftExpRequest.experience_id != null) {
                    postShiftExperience()
                }else {
                    putBooleanDataInPreferences(Constants.KEY_SCROLL_TO_EXPERIENCE, true)
                    startActivity(
                        Intent(this@Step4Activity, HomeActivity::class.java)
                            .putExtra(Constants.INTENT_KEY_DATA_SEVEN, true)
                            .putExtra(Constants.INTENT_KEY_SUPPRESS_WORKER_POPUP, true)
                    )
                    startAct(this@Step4Activity)
                }
            }
    }
    private fun postShiftExperience() {
          shiftExpRequest.action =""
        shiftExpRequest.count =0
        shiftExpRequest.totalCount =0
       // "experience_id":248,"action":"edit","isLast":false,"count":1,"totalCount":1,"shift_type":"up"}
        userModel.postShiftExperience(this, shiftExpRequest)
            .observeResource(this) {

                val response = it.data ?: return@observeResource
                if (response.status == true) {
                    putBooleanDataInPreferences(Constants.KEY_SCROLL_TO_EXPERIENCE, true)
                    startActivity(
                        Intent(this@Step4Activity, HomeActivity::class.java)
                            .putExtra(Constants.INTENT_KEY_DATA_SEVEN, true)
                    )
                    startAct(this@Step4Activity)
                } else {
                    onInfo(response.message!!)
                }
            }
    }

    private fun apiUpdateStep4(requestBuilder: ProfileRequest) {

        viewModel.updateProfile(requestBuilder, this)
            .observeResource(this) { result ->

                val response = result.data ?: return@observeResource
                if (response.status != true) {
                    onInfo(response.message)
                    return@observeResource
                }

                response.dataObject?.experience
                    ?.firstOrNull()
                    ?.experience_id
                    ?.let { experienceId = it }

                goToNextScreen()
            }
    }

    private fun goToNextScreen() {
        getExperienceArrayAfterSave()
    }

    private fun getExperienceArrayAfterSave() {
        viewModel.getProfileData(this@Step4Activity)
            .observeResource(this) {
                        if (it.data?.status != null && it.data.status!!) {
                            val serverList = it.data.dataObject?.worker?.experience as? ArrayList<ExperienceItem> ?: arrayListOf()
                            experienceList.clear()
                            experienceList.addAll(serverList)
                            expCount = experienceList.size
                            expLocalCount = expCount
                            putIntDataInPreferences("KEY_EXP_COUNT", expCount)

                            val maxExp = 6
                            if (expCount >= maxExp) {
                                putIntDataInPreferences(Constants.PREFERENCE_KEY_LOGIN_STEP, 5)
                                startActivity(
                                    Intent(this@Step4Activity, Step5Activity::class.java)
                                        .putExtra(Constants.INTENT_KEY_DATA, true)
                                )
                                startAct(this)
                                finish()
                            } else if (experienceList.size > 1) {
                                val nextExp = experienceList[1] // WE2
                                expCount = 2
                                startActivity(
                                    Intent(this@Step4Activity, AddNewExperienceActivity::class.java)
                                        .withSerialized(Constants.INTENT_KEY_DATA_FOUR, nextExp)
                                        .withSerialized(Constants.INTENT_KEY_DATA_EIGHT, experienceList)
                                        .putExtra(Constants.INTENT_KEY_DATA_TWO, false)
                                        .putExtra(Constants.INTENT_KEY_DATA_THREE, false)
                                        .putExtra(Constants.INTENT_KEY_DATA_NINE, 4)
                                        .putExtra(Constants.INTENT_KEY_EXP_NUMBER, 2)
                                )
                                startAct(this)
                            } else {
                                startActivity(
                                    Intent(this@Step4Activity, AddExperienceActivity::class.java)
                                        .withSerialized(Constants.INTENT_KEY_DATA_FIVE, experienceList)
                                        .putExtra(Constants.INTENT_KEY_DATA_THREE, false)
                                )
                                startAct(this)
                            }
                        } else {
                            onInfo(it.data?.message)
                        }
                    }
    }




    override fun onItemClick(view: View, `object`: BaseModel) {
        if (`object` is RolesResponse) {
            when (view.id) {
                R.id.containerMain -> {
                    when (openDialog) {
                        "Language" -> {
                            if (lastLanguage != -1) {
                                languageList[lastLanguage].isSelect = false
                                adapterDialog.notifyItemChanged(lastLanguage)
                            }
                            languageList[languageList.indexOf(`object`)].isSelect = true
                            lastLanguage = languageList.indexOf(`object`)
                            adapterDialog.notifyItemChanged(lastLanguage)
                            languageId = languageList[lastLanguage].id.toString()
                            currentContract.spoken_language =languageId
                            binding.txtErrorLanuage.visibility = View.GONE
                            if (lastLanguage != -1) {
                                languageId = languageList[lastLanguage].id.toString()
                                binding.txtErrorLanuage.visibility = View.GONE
                                binding.txtErrorNext.visibility = View.GONE
                                binding.txtLanguageValue.text = languageList[lastLanguage].name
                                binding.txtLanguageValue.setBackgroundRes(R.drawable.drawable_border_primary_white_bg)
                                if (this::childAgeDialogBuilder.isInitialized && childAgeDialog.isShowing) {
                                    childAgeDialog.dismiss()
                                }
                            }
                            validationDone()
//                            if (!languageList[languageList.indexOf(`object`)].isSelect) {
//                                languageList[languageList.indexOf(`object`)].isSelect = true
//                                languageMap[`object`.id] = `object`.name
//                            } else {
//                                languageList[languageList.indexOf(`object`)].isSelect = false
//                                languageMap.remove(`object`.id)
//                            }
//                            adapterDialog.notifyItemChanged(languageList.indexOf(`object`))

                        }

                        "My role" -> {
                            binding.txtErrorMyRole.visibility = View.GONE
                            binding.txtErrorNext.visibility = View.GONE

                            if (lastRole != -1) {
                                roleList[lastRole].isSelect = false
                                adapterDialog.notifyItemChanged(lastRole)
                            }
                            roleList[roleList.indexOf(`object`)].isSelect = true
                            lastRole = roleList.indexOf(`object`)
                            myRoleId  = roleList[lastRole].id
                            adapterDialog.notifyItemChanged(lastRole)
                        }
                        "District" -> {
                            binding.txtErrorDistrict.visibility = View.GONE
                            binding.txtErrorNext.visibility = View.GONE
                            districtId = `object`.id
                            if (lastDistrict != -1) {
                                districtList[lastDistrict].isSelect = false
                                adapterDialog.notifyItemChanged(lastDistrict)
                            }
                            districtList[districtList.indexOf(`object`)].isSelect = true
                            lastDistrict = districtList.indexOf(`object`)
                            adapterDialog.notifyItemChanged(lastDistrict)
                            binding.txtDistrictValue.setBackgroundRes(R.drawable.drawable_border_primary_white_bg)
                            binding.txtDistrictValue.text =
                                districtList[lastDistrict].name
                            validationDone()
                        }
                        "Reason" -> {
                            binding.txtErrorReason.visibility = View.GONE
                            binding.txtErrorNext.visibility = View.GONE
                            contractStatusId = `object`.id
                            isContractStatusChanged = true
                            if (lastReason != -1) {
                                contractStatusList[lastReason].isSelect = false
                                adapterDialog.notifyItemChanged(lastReason)
                            }
                            contractStatusList[contractStatusList.indexOf(`object`)].isSelect = true
                            lastReason = contractStatusList.indexOf(`object`)
                            adapterDialog.notifyItemChanged(lastReason)
                            if (lastReason != -1) {
                                binding.txtReasonValue.setBackgroundRes(R.drawable.drawable_border_primary_white_bg)
                                if (contractStatusList[lastReason].name.contains("|")) {
                                    binding.txtReasonValue.text =  contractStatusList[lastReason].name
                                       /* buildString {
                                            append(
                                                contractStatusList[lastReason].name
                                                    .split("|")[0]
                                            )
                                            append(" ")
                                            append(
                                                contractStatusList[lastReason].name
                                                    .split("|")[1]
                                            )
                                        }*/
                                }
                                else {
                                    binding.txtReasonValue.text =
                                        contractStatusList[lastReason].name
                                }
                            }
                            if (this::childAgeDialogBuilder.isInitialized && childAgeDialog.isShowing) {
                                childAgeDialog.dismiss()
                            }
                            validationDone()
                        }
                        "Family" -> {
                            binding.txtErrorFamily.visibility = View.GONE
                            binding.txtErrorNext.visibility = View.GONE
                            familyId = `object`.id
                            if (lastFamily != -1) {
                                familyList[lastFamily].isSelect = false
                                adapterDialog.notifyItemChanged(lastFamily)
                            }
                            familyList[familyList.indexOf(`object`)].isSelect = true
                            lastFamily = familyList.indexOf(`object`)
                            adapterDialog.notifyItemChanged(lastFamily)
                            binding.txtFamilyValue.text = familyList[lastFamily].name
                            binding.txtFamilyValue.setBackgroundRes(R.drawable.drawable_border_primary_white_bg)
                            validationDone()
                        }
                    }
                }
            }
        }
    }
    var resultLauncher =
        registerForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
            if (result.resultCode == 1001) {
                if (result.data != null && result.data!!.hasExtra(Constants.INTENT_KEY_DATA)) {
                    isMainDuties = true
                    validationDone()
                    binding.imvCheck.visibility = View.VISIBLE
                    binding.txtDutiesError.visibility = View.GONE
                    binding.txtErrorNext.visibility = View.GONE
                    dutiesIds = result.data!!.getIntegerArrayListExtra(Constants.INTENT_KEY_DATA) as ArrayList<Int>

                    if (result.data!!.hasExtra(Constants.INTENT_KEY_DATA_TWO)) {
                        cookingIds = result.data!!.getStringExtra(Constants.INTENT_KEY_DATA_TWO)!!
                    }
                } else {
                    setResult(1001)
                    finish()
                }
            }
            else if(result.resultCode == 2004){
                if (result.data!!.hasExtra(Constants.INTENT_KEY_DATA)) {

                    val profileRequest =   result.data!!.serializedExtra<ProfileRequest>(Constants.INTENT_KEY_DATA)!!
                    if(profileRequest.contract_status!=null) {
                        contractStatusId = profileRequest.contract_status!!
                    }
                    if(profileRequest.contract_end_date!=null){
                        apiEndDate = profileRequest.contract_end_date!!
                    }
                    if(profileRequest.visa_expiry_date!=null){
                        visaExpiryDate = profileRequest.visa_expiry_date!!
                    }
                    if(profileRequest.exceptReleasedEarly == 1 && profileRequest.earlyReleaseDate!=null){
                        mEarlyReleaseDate = profileRequest.earlyReleaseDate!!
                        mExceptReleasedEarly = 1
                    } else {
                        mEarlyReleaseDate = ""
                        mExceptReleasedEarly = 0
                    }
                    if(contractStatusId>0) {
                        resetContractStatus()
                        binding.txtContractStatusValue.text =getContractStatusNameById(contractStatusId)
                        if(profileRequest.contract_status ==1){
                            apiEndDate =profileRequest.visa_expiry_date!!
                            binding.txtVisaExpiryDate.text =
                                DateTimeUtils.getDateFromUTCString(
                                    profileRequest.visa_expiry_date,
                                    Constants.DATE_FORMAT_yyyy_mm_dd,
                                    Constants.DATE_FORMAT_dd_MMMM_yyyy
                                )

                            if(profileRequest.exceptReleasedEarly == 1){
                                binding.txtEarlyReleaseDate.visibility = View.VISIBLE
                                binding.earlyReleaseDateTitile.visibility = View.VISIBLE
                                binding.txtEarlyReleaseDate.text = DateTimeUtils.getDateFromUTCString(
                                    profileRequest.earlyReleaseDate!!,
                                    Constants.DATE_FORMAT_yyyy_mm_dd,
                                    Constants.DATE_FORMAT_dd_MMMM_yyyy
                                )
                            }else{
                                binding.txtEarlyReleaseDate.text = ""
                                binding.txtEarlyReleaseDate.visibility = View.GONE
                                binding.earlyReleaseDateTitile.visibility = View.GONE
                            }
                        }
                        else{
                            if(profileRequest.contract_status ==5){
                                if(profileRequest.terminated_reason!!>0){
                                    terminatedReason =  profileRequest.terminated_reason!!
                                    binding.visaExpiryDateTitle.text = getString(R.string.termination_reason)
                                    binding.txtVisaExpiryDate.text = getTerminatedReasonName(terminatedReason)
                                }
                            }
                            else{
                                binding.visaExpiryDateTitle.visibility = View.GONE
                                binding.txtVisaExpiryDate.visibility = View.GONE
                            }
                            binding.txtEarlyReleaseDate.visibility = View.VISIBLE
                            binding.earlyReleaseDateTitile.visibility = View.VISIBLE
                            binding.earlyReleaseDateTitile.text = getString(R.string.contract_end_date)
                            apiEndDate =profileRequest.contract_end_date!!
                            binding.txtEarlyReleaseDate.text =
                                DateTimeUtils.getDateFromUTCString(
                                    profileRequest.contract_end_date,
                                    Constants.DATE_FORMAT_yyyy_mm_dd,
                                    Constants.DATE_FORMAT_dd_MMMM_yyyy
                                )
                        }
                    }
                    contractStatusValid = true
                    if (apiStartDate.isNotEmpty()) {
                        validateCurrentContractDoesNotOverlap(showPopup = true)
                    }
                    validationDone()
                }
            }
            else if(result.resultCode == 1002){
                setResult(1002)
                finish()
            }
        }
    internal fun getContractStatusNameById(
        id: Int
    ): String {
        val contractStatusList = generateContractStatusList(false)
        for(item in contractStatusList){
            if(item.id == id ){
                return item.name.replace("\n"," ")
            }
        }
       return ""
    }
    internal fun getTerminatedReasonName(
        terminatedId: Int
    ): String {
        val terminatedReasonList = generateTerminatedStatusList()
        for(item in terminatedReasonList){
            if(item.id == terminatedId ){
                return item.name
            }
        }
        return ""

    }

    internal fun getProfile() {
        viewModel.getProfileData(this@Step4Activity)
            .observeResource(this) {
                if (it.data?.status != null) {
                    if (it.data.status!!) {
                        binding.item = it.data.dataObject
                        setProfileData(it.data.dataObject)
                    } else {
                        onInfo(it.data.message!!)
                    }
                }
            }
    }

    override fun onPause() {
        super.onPause()

        if (!isFinishing && !isNavigatingAway && experienceList.isNotEmpty()) {
            putIntDataInPreferences("KEY_EXP_COUNT", experienceList.size)
        }
    }
}
