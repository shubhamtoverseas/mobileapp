package ai.maidmatch.ui.worker.activities
import dagger.hilt.android.AndroidEntryPoint

import ai.maidmatch.R
import ai.maidmatch.adapters.RecyclerViewAdapter
import ai.maidmatch.api.request.ProfileRequest
import ai.maidmatch.api.request.ProfileRequest.ExperienceIdRequest
import ai.maidmatch.base.BaseActivity
import ai.maidmatch.databinding.ActivityAddNewExperienceBinding
import ai.maidmatch.interfaces.OnItemClickListener
import ai.maidmatch.models.BaseModel
import ai.maidmatch.models.ExperienceItem
import ai.maidmatch.models.MyExtraData
import ai.maidmatch.models.RolesResponse
import ai.maidmatch.`object`.Constants
import ai.maidmatch.`object`.IntentSerializationHelper.serializedExtra
import ai.maidmatch.`object`.IntentSerializationHelper.withSerialized
import ai.maidmatch.`object`.TAG
import ai.maidmatch.ui.worker.ContractEndDateActivity
import ai.maidmatch.ui.worker.activities.Step3Activity.Companion.expCount
import ai.maidmatch.utils.Utils
import ai.maidmatch.utils.observeResource
import ai.maidmatch.utils.setBackgroundRes
import ai.maidmatch.viewmodel.ApiViewModel
import ai.maidmatch.viewmodel.UserViewModel
import android.content.Intent
import android.os.Bundle
import android.text.Editable
import android.text.TextWatcher
import android.util.Log
import android.view.View
import android.widget.TextView
import androidx.activity.OnBackPressedCallback
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.content.ContextCompat
import androidx.databinding.DataBindingUtil
import androidx.lifecycle.ViewModelProvider
import androidx.recyclerview.widget.LinearLayoutManager

@AndroidEntryPoint
class AddNewExperienceActivity : BaseActivity(), OnItemClickListener<BaseModel> {
    enum class DateType {
        START,
        END
    }
    lateinit var binding: ActivityAddNewExperienceBinding
    lateinit var userModel: UserViewModel
    lateinit var viewModel: ApiViewModel
    private lateinit var vm: AddNewExperienceViewModel
    internal lateinit var locationList: ArrayList<RolesResponse>
    internal lateinit var districtList: ArrayList<RolesResponse>
    lateinit var nationalityList: ArrayList<RolesResponse>
    lateinit var languageList: ArrayList<RolesResponse>
    private var currentContract = ExperienceItem()
    internal lateinit var familyList: ArrayList<RolesResponse>
    internal var lastLanguage = 0
    internal lateinit var contractStatusList: ArrayList<RolesResponse>
    internal var actionStatus="add"
    internal lateinit var dutiesIds: ArrayList<Int>
    internal lateinit var roleList: ArrayList<RolesResponse>
    internal lateinit var childAgeDialog: androidx.appcompat.app.AlertDialog
    internal lateinit var childAgeDialogBuilder: androidx.appcompat.app.AlertDialog.Builder
    lateinit var adapterDialog: RecyclerViewAdapter<BaseModel>
    var linearLayoutManagerDialog: LinearLayoutManager? = null

    var requestBuilder = ProfileRequest()

    internal var locationId = "HK"
    internal var locationCode = ""
    internal var nationalityId = 0

    private var isContractStatusChanged = false
    internal var lastMonth = 0
    internal var lastYear = 0
    internal var lastEndMonth = 0
    internal var lastEndYear = 0

    internal var contractStatusId = 0
    internal var terminatedReasonId =0
    internal var lastLocation = 0
    internal var lastRole =0
    internal var lastReason = 0
    internal var lastNationality = 0
    internal var districtId = -1
    internal var languageId = ""
    internal var familyId = -1
    internal var lastDistrict = 0
    internal var locationIdInt = 0
    internal var lastFamily = 0
    internal var openDialog = ""

    internal var cookingIds = ""
    internal var visaExpiryDate = ""
    internal var mEarlyReleaseDate = ""
    internal var mExceptReleasedEarly = 0
    internal var isMainDuties = false
 
    val yes = 0
    val no = 1
    internal var experienceId = -1
    internal var currentLocationId = 1
    var roleId = 1
    internal var myRoleId = 1
    internal var  apiStartDate = ""
    internal var apiEndDate =""
    internal var fromProfile = false
    private var flatOrHouseSize = ""
    internal var newExperience = false
    private var fromLogin = false
    internal var sessionRestoreFromBase = false
    internal var isBindingExperienceData = false

    internal var experienceItem = ExperienceItem()
    companion object {
        var isAddNewExp = false
    }
    private var shiftType = "up"
    private var shiftExp = false
    private var workExperienceList = ArrayList<ExperienceItem>()
    internal var shiftExpRequest = ExperienceItem()
    internal var step = 0
    internal var myExpCount = 1 // Instance-level expCount to preserve back stack state
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = DataBindingUtil.setContentView(this, R.layout.activity_add_new_experience)

        // If exp number was passed explicitly, use it
        if (intent.hasExtra(Constants.INTENT_KEY_EXP_NUMBER)) {
            expCount = intent.getIntExtra(Constants.INTENT_KEY_EXP_NUMBER, 1)
        }
        if(expCount==0){
            expCount = 1
        }

        // Hide title until data is fully loaded to prevent showing wrong WE number briefly
        binding.toolBar.tvTitle.visibility = View.INVISIBLE

        init()
        myExpCount = expCount // Save this activity's own expCount


        onBackPressedDispatcher.addCallback(this,onBackPressedCallback)
    }

    private fun setUpToolbar() {
        binding.toolBar.tvTitle.text = buildString {
            append(getString(R.string.work_experience))
            append(" ")
            append(expCount)
        }
        binding.toolBar.ivBack.visibility = View.VISIBLE
        binding.toolBar.tvTitle.visibility = View.VISIBLE
        binding.clicklistener = this
        if (expCount > 1){
            binding.txtSTitle.text = buildString {
                append(getString(R.string.work_experience))
                append(" ")
                append(expCount)
            }
            binding.txtETitle.text = buildString {
                append(getString(R.string.work_experience))
                append(" ")
                append(expCount)
            }
        }
        if(isLocalWorker()){
            binding.txtReasonSubTitle.visibility = View.GONE
        }
        binding.btnSubmit.text = buildString {
            append(getString(R.string.confirm_work_experience))
            append(" ")
            append(expCount)
        }
        statusBarColor(R.color.white)
    }
    private val onBackPressedCallback = object : OnBackPressedCallback(true) {
        override fun handleOnBackPressed() {
            onBackPressEvents()
        }
    }
    private fun init() {
        userModel = ViewModelProvider(this)[UserViewModel::class.java]
        observeLoaderAndError(userModel)
        viewModel = ViewModelProvider(this)[ApiViewModel::class.java]
        observeLoaderAndError(viewModel)
        vm = ViewModelProvider(this)[AddNewExperienceViewModel::class.java]
        locationList = arrayListOf()
        districtList = arrayListOf()
        nationalityList = arrayListOf()
        languageList = arrayListOf()
        familyList = arrayListOf()

        contractStatusList = arrayListOf()
        dutiesIds = arrayListOf()
        roleList = arrayListOf()

        val rolesResponse = RolesResponse()
        rolesResponse.id = 100
        rolesResponse.isSelect =true
        rolesResponse.name =getString(R.string.helper)
        roleList.add(rolesResponse)
        val rolesResponse2 = RolesResponse()
        rolesResponse2.id = 200
        rolesResponse2.isSelect =false
        rolesResponse2.name =getString(R.string.driver)
        roleList.add(rolesResponse2)
//        if(isLocalWorker()) {
//            binding.txtReason.text = getString(R.string.reason_for_leaving)
//        }
        contractStatusList.clear()
        contractStatusList = generateContractStatusList(true)
        binding.txtMyRoleValue.text = roleList[0].name
        binding.txtMyRoleValue.setBackgroundRes(R.drawable.drawable_border_primary_white_bg)
        Utils.focusOrFilledCardViewColorChange(binding.cardExp, binding.edtSize,this)
        if (intent.hasExtra(Constants.INTENT_KEY_DATA_TWO)) {
            fromProfile = intent.getBooleanExtra(Constants.INTENT_KEY_DATA_TWO, false)
        }
        if (intent.hasExtra(Constants.INTENT_KEY_DATA_THREE)) {
            newExperience = intent.getBooleanExtra(Constants.INTENT_KEY_DATA_THREE,false)
        }
        // Hardened logic for loading experienceItem
        if (intent.hasExtra(Constants.INTENT_KEY_DATA_FOUR)) {
            val expItem = intent.serializedExtra<ExperienceItem>(Constants.INTENT_KEY_DATA_FOUR)
            val isShiftExp = intent.getBooleanExtra(Constants.INTENT_KEY_DATA_SIX, false)
            if (isShiftExp && expItem != null) {
                // Move to past experience from Step4: use the current contract data directly
                experienceItem = expItem
            } else {
                val expList: ArrayList<ExperienceItem>? = if (intent.hasExtra(Constants.INTENT_KEY_DATA_EIGHT)) {
                    intent.serializedExtra<ArrayList<ExperienceItem>>(Constants.INTENT_KEY_DATA_EIGHT)
                } else null
                if (expList != null && expItem != null) {
                    val found = expList.any { it.experience_id == expItem.experience_id }
                    if (found) {
                        experienceItem = expItem
                    } else {
                        experienceItem = ExperienceItem() // treat as new
                    }
                } else if (expItem != null) {                    experienceItem = expItem
                } else {
                    experienceItem = ExperienceItem() // treat as new if list missing or item missing
                }
            }
        } else {
            experienceItem = ExperienceItem() // treat as new if not editing
        }
        if (intent.hasExtra(Constants.INTENT_KEY_DATA_FIVE)) {
            currentContract = intent.serializedExtra<ExperienceItem>(Constants.INTENT_KEY_DATA_FIVE) ?: currentContract
        }
        if (intent.hasExtra(Constants.INTENT_KEY_DATA_EIGHT)) {
            workExperienceList = intent.serializedExtra<ArrayList<ExperienceItem>>(Constants.INTENT_KEY_DATA_EIGHT) ?: workExperienceList
        }
        if(intent.hasExtra(Constants.INTENT_KEY_DATA_NINE)){
            step = intent.getIntExtra(Constants.INTENT_KEY_DATA_NINE,0)
        }
        if(intent.hasExtra(Constants.INTENT_KEY_DATA_TEN)){
            fromLogin = intent.getBooleanExtra(Constants.INTENT_KEY_DATA_TEN, false)
        }
        if (intent.hasExtra(Constants.INTENT_KEY_DATA_SIX)) {
            shiftExp = intent.getBooleanExtra(Constants.INTENT_KEY_DATA_SIX,false)
        }
        if(intent.hasExtra(Constants.INTENT_KEY_DATA_SEVEN)){
            shiftExpRequest = intent.serializedExtra<ExperienceItem>(Constants.INTENT_KEY_DATA_SEVEN) ?: shiftExpRequest
        }
        if(intent.hasExtra("KEY_SESSION_RESTORE_FROM_BASE")){
            sessionRestoreFromBase = intent.getBooleanExtra("KEY_SESSION_RESTORE_FROM_BASE", false)
        }

        setUpToolbar()

        if (sessionRestoreFromBase && workExperienceList.isEmpty()) {
            loadSessionRestoreData()
        } else {
            getCountryList()
        }

        prepareMonthYear(isEnd = false)   // START
        prepareMonthYear(isEnd = true)    // END

        binding.edtSize.addTextChangedListener(object : TextWatcher {
            override fun afterTextChanged(s: Editable?) {
                flatOrHouseSize = s.toString().trim()
                if (isBindingExperienceData) {
                    binding.txtErrorFlat.visibility = View.GONE
                    validationDone()
                    return
                }
                if (flatOrHouseSize.isNotEmpty() && !flatOrHouseSize.matches("0+".toRegex())) {
                    binding.txtErrorFlat.visibility = View.GONE
                    validationDone()
                } else {
                    binding.txtErrorFlat.visibility = View.VISIBLE
                    validationDone()
                }
            }

            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {}
        })

        // Work location is now selected from the country_list API via the in-app picker
        // dialog (see the "Location" branch in locationDialog / onWorkLocationSelected),
        // replacing the third-party CountryCodePicker.

        if(shiftExp && isLocalWorker() && fromProfile) {
            if(expCount == 2) {
                if(shiftExpRequest.experience_id!=null && shiftExpRequest.experience_id!=0){
                    binding.moveContractOrExperience.visibility = View.GONE
                }else  if (currentContract.endDate == null) {
                    disableMoveToContractBtn(true)
                }
            }
        }else{
            binding.moveContractOrExperience.visibility = View.GONE
        }
    }

    internal fun disableMoveToContractBtn(isLocal:Boolean) {
        // Only allow button visibility when opened from profile with shift experience for local worker
        if (!(shiftExp && isLocalWorker() && fromProfile)) return
        if(step ==0) {
            if (isLocal) {
                binding.moveContractOrExperience.setTextColor(getColor(R.color._009AFA))
                binding.moveContractOrExperience.isClickable = true
                binding.moveContractOrExperience.setBackgroundRes(R.drawable.drawable_edittext_blue_round)
                binding.moveContractOrExperience.visibility = View.VISIBLE
            } else {
                if (!newExperience) {
                    binding.moveContractOrExperience.setTextColor(getColor(R.color._7C7C7C))
                    binding.moveContractOrExperience.isClickable = false
                    binding.moveContractOrExperience.setBackgroundRes(R.drawable.drawable_button_bg_grey)
                    binding.moveContractOrExperience.visibility = View.VISIBLE
                }
            }
        }
    }

    override fun onResume() {
        super.onResume()
        // Skip re-loading if contract status was just changed (result already applied)
        if (isContractStatusChanged) {
            isContractStatusChanged = false
            if(expCount==0){
                expCount = 1
            }
            expCount = myExpCount
            setUpToolbar()
            return
        }

        // Restore this activity's expCount when coming back via back press
        expCount = myExpCount
        setUpToolbar()
    }
    override fun onDialogClick(isOk: Boolean, tag: Int, extraData: MyExtraData) {
        super.onDialogClick(isOk, tag, extraData)
        if (isOk && tag ==2004) {
          deleteExperience()
        }
    }

    private fun deleteExperience() {
        actionStatus = "delete"
        val requestBuilder = ExperienceIdRequest()
        // The delete endpoint keys on the server `experience_id` (the same field the profile list is
        // matched by — see init's `it.experience_id == expItem.experience_id`). setExperienceData
        // stores `id` in `experienceId` (preferring id), which differs from experience_id for past
        // experiences, so WE2+ deletes sent the wrong key and the server no-opped. Send experience_id.
        requestBuilder.experienceId =
            experienceItem.experience_id ?: experienceItem.id ?: experienceId
        // API Call
        apiDeleteExperience(requestBuilder)
    }

    // buildExperience() — maps the form state into an ExperienceItem — lives in
    // AddNewExperienceFormMapper.kt (AN-27 god-class trim).

    override fun onClick(view: View?) {
        super.onClick(view)
        when (view?.id) {
            R.id.ivRight -> {
                yesNoOnInfo(
                    "",
                    getString(R.string.delete_work_experience),
                    resources.getString(R.string.no),
                    resources.getString(R.string.yes),
                    this,
                    2004
                )
            }
            R.id.ivBack -> {

                onBackPressEvents()
            }
            R.id.txtMyRoleValue -> {
                if (roleList.isNotEmpty()) {
                    openDialog = "Role"
                    locationDialog(
                        resources.getString(R.string.my_role),
                        roleList, binding.txtMyRoleValue
                    )
                }
            }
            R.id.txtLocationValue -> {
                if (expCount >= 1 /*&& currentLocationId == 1*/) {
                    if (locationList.isNotEmpty()) {
                        openDialog = "Location"
                        locationDialog(
                            resources.getString(R.string.work_location),
                            locationList, binding.txtLocationValue
                        )
                   }
                } else if (currentLocationId == 2) {
                    if (locationList.isNotEmpty()) {
                        openDialog = "Location"
                        locationDialog(
                            resources.getString(R.string.work_location),
                            locationList, binding.txtLocationValue
                        )
                    }
                }
            }
            R.id.txtDistrictValue -> {
                if (districtList.isNotEmpty()) {
                    openDialog = "District"
                    locationDialog(
                        resources.getString(R.string.district),
                        districtList, binding.txtDistrictValue
                    )
                } else if (isHKLocationSelected()) {
                    // District list not yet loaded, fetch it first
                    getDistrict()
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
            R.id.txtReasonValue -> {
                isAddNewExp= true
                // Sync current selections into requestBuilder before passing to ContractEndDateActivity
                if (contractStatusId > 0) {
                    requestBuilder.contract_status = contractStatusId
                }
                if (contractStatusId == 5 && terminatedReasonId > 0) {
                    requestBuilder.terminated_reason = terminatedReasonId
                }
                resultLauncher.launch(
                    Intent(
                        this@AddNewExperienceActivity,
                        ContractEndDateActivity::class.java
                    ).apply {
                        putExtra(Constants.INTENT_KEY_DATA_EIGHT, true)
                        putExtra(Constants.INTENT_KEY_DATA_SEVEN, true)
                        withSerialized(Constants.INTENT_KEY_DATA, requestBuilder)
                    }
                )
                startAct(this)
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
            R.id.txtMonth,
            R.id.txtYear -> {
                openMonthYearDialog(DateType.START)
            }

            R.id.txtEndMonth,
            R.id.txtEndYear -> {
                openMonthYearDialog(DateType.END)
            }

            R.id.containerMain -> {
                resultLauncher.launch(
                    Intent(
                        this@AddNewExperienceActivity, MainDutiesActivity::class.java)
                        .putIntegerArrayListExtra(Constants.INTENT_KEY_DATA, dutiesIds)
                        .putExtra(Constants.INTENT_KEY_DATA_TWO, expCount)
                        .putExtra(Constants.INTENT_KEY_DATA_THREE, cookingIds)
                        .putExtra(Constants.INTENT_KEY_DATA_FOUR,true)
                        .putExtra(Constants.INTENT_KEY_DATA_FIVE,myRoleId)
                )
                startAct(this)

            }
            R.id.btnSubmit -> {
                if (Utils.isNetworkAvailableWithoutMessage(this)) {
                    if (checkBasicFields()) {
                        if (experienceId > 0) {
                            actionStatus = "edit"
                        }

                        val requestBuilder = ProfileRequest()
                        requestBuilder.step = 5

                        val currentExperience = ExperienceItem().apply {
                            if (experienceId > 0) {
                                id = experienceId
                            }
                            experience_worker_role = myRoleId
                            domestic_experience = (currentLocationId == 2)
                            work_country_id = workCountryCodeName()
                            family_size = familyId
                            count = expCount
                            work_country_name = binding.txtLocationValue.text.toString()
                            district_id = districtId
                            main_duties = ArrayList(dutiesIds)
                            if (dutiesIds.contains(10)) {
                                cooking = cookingIds
                            }
                            employer_nationality = nationalityId
                            houseSize = binding.edtSize.text.toString().trim().toInt()
                            spoken_language = languageId
                            startDate = apiStartDate
                            endDate = apiEndDate
                            contract_end_date = apiEndDate
                            contract_status = contractStatusId
                            if (contractStatusId == 5) {
                                terminated_reason = terminatedReasonId.toString()
                            }
                            current_contract = if (shiftExpRequest.experience_id != null) {
                                if (shiftExpRequest.shiftType == "down") 0 else 1
                            } else {
                                0
                            }
                            action = if (newExperience) "add" else actionStatus
                        }

                        // Robust matching to update existing or add new
                        val existingIndex = if (experienceId > 0) {
                            workExperienceList.indexOfFirst { it.id == experienceId || it.experience_id == experienceId }
                        } else {
                            // Match by position
                            val targetInList = getExperienceByCount(myExpCount)
                            if (targetInList != null) workExperienceList.indexOf(targetInList) else -1
                        }

                        if (existingIndex >= 0) {
                            workExperienceList[existingIndex] = currentExperience
                        } else {
                            workExperienceList.add(currentExperience)
                        }

                        requestBuilder.experience = workExperienceList
                        apiUpdateStep4(requestBuilder)
                    }
                } else {
                    internetDialogShow()
                }
            }

            R.id.moveContractOrExperience ->{
                val requestBuilder = ExperienceItem()
                requestBuilder.experience_id = experienceId
                requestBuilder.shiftType = shiftType
                startActivity(
                    Intent(
                        this@AddNewExperienceActivity,
                        Step4Activity::class.java
                    ).withSerialized(Constants.INTENT_KEY_DATA_FOUR, buildExperience())
                        .withSerialized(Constants.INTENT_KEY_DATA_FIVE, workExperienceList)
                        .withSerialized(Constants.INTENT_KEY_DATA_SEVEN, requestBuilder)
                        .putExtra(Constants.INTENT_KEY_DATA, true)
                )
                startAct(this)
            }
        }
    }

    internal fun getExperienceByCount(count: Int): ExperienceItem? =
        vm.getExperienceByCount(count, workExperienceList, isLocalWorker())

    internal fun ExperienceItem.hasRecordData(): Boolean {
        return id != null ||
                experience_id != null ||
                !startDate.isNullOrEmpty() ||
                !endDate.isNullOrEmpty()
    }

    private fun onBackPressEvents() {
        if (fromProfile) {
            finish()
            return
        }

        if (isLocalWorker()) {
            val currentExpCount = if (myExpCount > 0) myExpCount else expCount
            if (currentExpCount > 2) {
                // Navigate back to previous work experience (WE3+ goes to previous WE)
                val previousExpCount = currentExpCount - 1
                expCount = previousExpCount
                val previousExperience = getExperienceByCount(previousExpCount)
                val intent = Intent(this, AddNewExperienceActivity::class.java)
                    .putExtra(Constants.INTENT_KEY_EXP_NUMBER, previousExpCount)
                    .putExtra(Constants.INTENT_KEY_DATA_TWO, false)
                    .putExtra(Constants.INTENT_KEY_DATA_THREE, false)
                    .putExtra(Constants.INTENT_KEY_DATA_NINE, step)
                    .putExtra(Constants.INTENT_KEY_DATA_TEN, fromLogin)
                    .withSerialized(Constants.INTENT_KEY_DATA_EIGHT, workExperienceList)

                if (previousExperience != null) {
                    intent.withSerialized(Constants.INTENT_KEY_DATA_FOUR, previousExperience)
                }

                startActivity(intent)
                finish()
            } else {
                // WE2 or WE1 goes back to Step4Activity (which is the current contract / WE1 for local workers)
                val intent = Intent(this, Step4Activity::class.java)
                    .putExtra(Constants.INTENT_KEY_DATA, false)
                    .withSerialized(Constants.INTENT_KEY_DATA_FIVE, workExperienceList)
                intent.flags = Intent.FLAG_ACTIVITY_CLEAR_TOP
                startActivity(intent)
                finish()
            }
            return
        }

        val currentExpCount = if (myExpCount > 0) myExpCount else expCount
        if (currentExpCount > 1) {
            val previousExpCount = currentExpCount - 1
            expCount = previousExpCount
            val previousExperience = getExperienceByCount(previousExpCount)
            val intent = Intent(this, AddNewExperienceActivity::class.java)
                .putExtra(Constants.INTENT_KEY_EXP_NUMBER, previousExpCount)
                .putExtra(Constants.INTENT_KEY_DATA_TWO, false)
                .putExtra(Constants.INTENT_KEY_DATA_THREE, false)
                .putExtra(Constants.INTENT_KEY_DATA_NINE, step)
                .putExtra(Constants.INTENT_KEY_DATA_TEN, fromLogin)
                .withSerialized(Constants.INTENT_KEY_DATA_EIGHT, workExperienceList)

            if (previousExperience != null) {
                intent.withSerialized(Constants.INTENT_KEY_DATA_FOUR, previousExperience)
            }

            startActivity(intent)
            finish()
        } else {
            val intent = Intent(this, Step3Activity::class.java)
            intent.flags = Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
            startActivity(intent)
            finish()
        }
    }

    private fun openMonthYearDialog(type: DateType) {
        WorkExperienceMonthYearPicker(this).show(
            isEnd = type == DateType.END,
            apiStartDate = apiStartDate,
            apiEndDate = apiEndDate,
        ) { apiValue, year, monthName ->
            if (type == DateType.START) {
                apiStartDate = apiValue
                binding.txtYear.text = year
                binding.txtMonth.text = monthName
                binding.txtStartDateError.visibility = View.GONE
                selectedStartEndDateBorder(binding.txtMonth, binding.txtYear)

                if (showDuplicateStartDateError(showPopup = false)) {
                    validationDone()
                    return@show
                }
            } else {
                apiEndDate = apiValue
                binding.txtEndYear.text = year
                binding.txtEndMonth.text = monthName
                binding.txtEndDateError.visibility = View.GONE
                selectedStartEndDateBorder(binding.txtEndMonth, binding.txtEndYear)
            }

            // ⭐ Reset end date if invalid
            if (apiEndDate.isNotEmpty() && apiStartDate.isNotEmpty()) {
                try {
                    val startParts = apiStartDate.split("-")
                    val endParts = apiEndDate.split("-")

                    val startValue = startParts[0].toInt() * 12 + startParts[1].toInt()
                    val endValue = endParts[0].toInt() * 12 + endParts[1].toInt()

                    if (endValue < startValue + 1) {
                        apiEndDate = ""
                        binding.txtEndYear.text = ""
                        binding.txtEndMonth.text = ""
                    }
                } catch (e: Exception) {
                    Log.e(TAG, "Failed to reset invalid end date (start=$apiStartDate end=$apiEndDate)", e)
                }
            }

            // Clear any previous overlap/date errors before re-validating
            binding.txtStartDateError.visibility = View.GONE
            binding.txtEndDateError.visibility = View.GONE

            validateStartEndDate()
            validationDone()
        }
    }

    /**
     * Returns the work experience list with the currently-edited experience excluded,
     * so validation checks (duplicate, overlap, same start date) never self-match.
     *
     * Uses both experienceItem.id and experienceItem.experience_id for matching,
     * so the exclusion works even when id != experience_id or one is null/0.
     */
    internal fun otherExperiences(): List<ExperienceItem> =
        vm.otherExperiences(workExperienceList, experienceItem)

    internal fun hasDuplicateStartDate(): Boolean =
        vm.hasDuplicateStartDate(workExperienceList, experienceItem, apiStartDate, experienceId)

    // Start/end-date validation + its error display live in AddNewExperienceDateValidation.kt
    // (AN-27 god-class trim): validateStartEndDate(), showDuplicateStartDateError(),
    // showStartDateError(), selectedStartEndDateBorder(), showEndDateErrorBorder().
    /**
     * Country code name ("HK"/"MO"/ISO) for the work_country_code_name request field. Keeps an
     * already-loaded code name (when locationId holds one), else resolves the selected country's
     * country_code_name from the list, falling back to HK/Macau detection then the raw locationId.
     * Prevents sending the numeric country id (e.g. "1") where the backend expects "HK".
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

    internal fun isHKLocationSelected(): Boolean {
        return locationId == "HK" ||
                locationIdInt == 852 ||
                (locationList.isNotEmpty() && locationList.any { it.code == getString(R.string.hk_country_code) && it.id.toString() == locationId })
    }
    private fun isDistrictValid(): Boolean {
        return if (isHKLocationSelected()) {
            districtId > 0
        } else {
            true
        }
    }
    internal fun validationDone() {
        val locationOk = binding.txtLocationValue.text.toString()!=""
        val districtOk = isDistrictValid()
        val nationalityOk = nationalityId != 0
        val languageOk = languageId.isNotEmpty()
        val familyOk = familyId != 0
        val sizeOk = binding.edtSize.text.toString()!=""
        val dutiesOk = isMainDuties
        val startOk = apiStartDate!=""
        val endOk = apiEndDate!=""
        val contractOk = contractStatusId != 0
        val noDuplicate = !hasDuplicateStartDate()

        if(locationOk && districtOk && nationalityOk && languageOk &&
            familyOk && sizeOk && dutiesOk && startOk && endOk &&
            contractOk && noDuplicate) {
            binding.btnSubmit.setBackgroundRes(R.drawable.drawable_button_bg)
            binding.btnSubmit.isClickable = true
            binding.btnSubmit.isEnabled = true
        }
        else{
            binding.btnSubmit.setBackgroundRes(R.drawable.drawable_button_gray)
         //   binding.btnSubmit.isClickable = false
         //   binding.btnSubmit.isEnabled = false
           Log.e(TAG, "validationDone FAILED: loc=$locationOk dist=$districtOk(locId=$locationId locIdInt=$locationIdInt distId=$districtId) " +
                   "nat=$nationalityOk($nationalityId) lang=$languageOk($languageId) " +
                   "fam=$familyOk($familyId) size=$sizeOk duties=$dutiesOk " +
                   "start=$startOk($apiStartDate) end=$endOk($apiEndDate) " +
                   "contract=$contractOk($contractStatusId) noDup=$noDuplicate expId=$experienceId")
        }
    }
    internal fun showError(      errorView: View,
        message: String? = null,
        scrollTarget: View
    ) {
        errorView.visibility = View.VISIBLE
        if (errorView is TextView && message != null) {
            errorView.text = message
        }
        scrollToPosition(scrollTarget, binding.scrollView)
    }

    internal fun hide(vararg views: View) {
        views.forEach { it.visibility = View.GONE }
    }

    // checkBasicFields() — pre-submit field validation — lives in
    // AddNewExperienceFieldValidation.kt (AN-27 god-class trim).

    private fun apiUpdateStep4(requestBuilder: ProfileRequest) {
        viewModel.updateProfile(requestBuilder, this).observeResource(this) {
            if (it.data?.status != null) {
                if (it.data.status == true) {
                    goToNextScreen()
                } else {
                    onInfo(it.data.message)
                }
            }
        }
    }

    private fun apiDeleteExperience(requestBuilder: ExperienceIdRequest) {
        viewModel.deleteExperience(requestBuilder, this).observeResource(this) {
            if (it.data?.status != null) {
                if (it.data.status == true) {
                    goToNextScreen()
                } else {
                    onInfo(it.data.message)
                }
            }
        }
    }

    private fun loadSessionRestoreData() {
        viewModel.getProfileData(this@AddNewExperienceActivity).observeResource(
            this,
            onError = {
                // Fallback to Step4 on error
                startActivity(Intent(this, Step4Activity::class.java))
                startAct(this)
                finish()
            },
        ) {
            if (it.data?.status == true && it.data.dataObject?.worker?.experience?.isNotEmpty() == true) {
                val allExperiences = it.data.dataObject?.worker?.experience as? ArrayList<ExperienceItem> ?: arrayListOf()

                // For local workers, if only the current contract exists (no past experiences),
                // redirect to Step4Activity instead of showing it as "Work Experience 1"
                if (isLocalWorker() && allExperiences.size <= 1) {
                    putIntDataInPreferences("KEY_EXP_COUNT", allExperiences.size)
                    startActivity(Intent(this, Step4Activity::class.java))
                    startAct(this)
                    finish()
                    return@observeResource
                }

                workExperienceList = allExperiences
                // Find the last non-current-contract experience (largest exp)
                val lastExp = allExperiences.last()
                expCount = allExperiences.size
                myExpCount = expCount
                experienceItem = lastExp

                // Now continue with normal init flow
                getCountryList()
            } else {
                // No experiences found — fallback to Step4
                startActivity(Intent(this, Step4Activity::class.java))
                startAct(this)
                finish()
            }
        }
    }

    internal fun getExperienceArray(isUpdated:Boolean) {
        viewModel.getProfileData(this@AddNewExperienceActivity).observeResource(
            this,
            onError = {
                binding.scrollView.visibility = View.VISIBLE
                processError(it.errorMessage, it.exception, it.statusCode)
            },
        ) {
                        if (it.data?.status != null) {
                            if (it.data.status == true) {

                                workExperienceList.clear()
                                workExperienceList = it.data.dataObject?.worker?.experience as? ArrayList<ExperienceItem> ?: arrayListOf()
                              //  binding.item = it.data.dataObject
                             //   setProfileData(it.data.dataObject)
                                if(isUpdated) {
                                    expCount = workExperienceList.size
                                    putIntDataInPreferences("KEY_EXP_COUNT", expCount)

                                    // Update experienceId from server data so back-navigation re-saves match by ID
                                    val serverExp = getExperienceByCount(myExpCount)
                                    if (serverExp != null) {
                                        experienceId = serverExp.id ?: serverExp.experience_id ?: experienceId
                                    }

                                    // After saving, this experience exists on server — no longer "new"
                                    newExperience = false
                                    actionStatus = "edit"

                                    if(isLocalWorker() && expCount==6){
                                        startActivity(
                                            Intent(
                                                this@AddNewExperienceActivity,
                                                Step5Activity::class.java
                                            ).putExtra(Constants.INTENT_KEY_DATA, true)
                                        )
                                        startAct(this)
                                        finish()
                                    }else if(!isLocalWorker() && expCount ==5){
                                        startActivity(
                                            Intent(
                                                this@AddNewExperienceActivity,
                                                Step5Activity::class.java
                                            ).putExtra(Constants.INTENT_KEY_DATA, true)
                                        )
                                        startAct(this)
                                        finish()
                                    } else if (myExpCount < workExperienceList.size) {
                                        // Not the highest experience — go directly to next one
                                        val nextExp = workExperienceList[myExpCount] // myExpCount is 0-based index for next
                                        expCount = myExpCount + 1
                                        startActivity(
                                            Intent(
                                                this@AddNewExperienceActivity,
                                                AddNewExperienceActivity::class.java
                                            )
                                                .withSerialized(Constants.INTENT_KEY_DATA_FOUR, nextExp)
                                                .withSerialized(Constants.INTENT_KEY_DATA_EIGHT, workExperienceList)
                                                .putExtra(Constants.INTENT_KEY_DATA_TWO, false)
                                                .putExtra(Constants.INTENT_KEY_DATA_THREE, false)
                                                .putExtra(Constants.INTENT_KEY_DATA_NINE, step)
                                                .putExtra(Constants.INTENT_KEY_EXP_NUMBER, myExpCount + 1)
                                        )
                                        startAct(this)
                                    } else {
                                        // Highest experience — ask "would you like to add another?"
                                        startActivity(
                                            Intent(
                                                this@AddNewExperienceActivity,
                                                AddExperienceActivity::class.java
                                            )
                                                .withSerialized(
                                                    Constants.INTENT_KEY_DATA_FIVE,
                                                    workExperienceList
                                                )
                                                .putExtra(Constants.INTENT_KEY_DATA_THREE, false)
                                        )
                                        startAct(this)
                                    }
                                }

                                else if(workExperienceList.isNotEmpty()){
                                    if(step>0){
                                        if (intent.hasExtra(Constants.INTENT_KEY_EXP_NUMBER)) {
                                            // Normal forward from Step3/HouseholdChores — show the WE matching expCount
                                            val serverExp = getExperienceByCount(myExpCount)
                                            if (serverExp != null) {
                                                newExperience = false
                                                actionStatus = "edit"
                                                setExperienceData(serverExp)
                                                setUpToolbar()
                                            }
                                        } else {
                                            // Session kill — bring back user to experience with biggest number
                                            expCount = workExperienceList.size
                                            myExpCount = expCount
                                            newExperience = false
                                            actionStatus = "edit"
                                            setExperienceData(workExperienceList.last())
                                            setUpToolbar()
                                        }
                                    }
                                }
                                binding.scrollView.visibility = View.VISIBLE
                            } else {
                                onInfo(it.data.message)
                                binding.scrollView.visibility = View.VISIBLE
                            }
                        }
        }
    }
    private fun goToNextScreen() {

        if (actionStatus == "delete" || fromProfile ){
            setResult(1001)
            finish()
        }
        else if (expCount < 6  && isLocalWorker()) {
            // Don't decrement expCount — it represents the experience we just saved.
            // Fetch fresh data from server to get accurate count.
            getExperienceArrayAfterSave()
        }
        else if (expCount < 5 ) {
            println(" expCount "+expCount +""+workExperienceList.size)
            // Fetch fresh data from server to get accurate count.
            getExperienceArrayAfterSave()
            } else{
                startActivity(
                    Intent(
                        this@AddNewExperienceActivity,
                        Step5Activity::class.java
                    ).putExtra(Constants.INTENT_KEY_DATA, true)
                )
                startAct(this)
                finish()
            }
    }

    /**
     * After saving a work experience, fetch the profile from server to get
     * the accurate workExperienceList and expCount, then navigate to AddExperienceActivity.
     */
    private fun getExperienceArrayAfterSave() {
        viewModel.getProfileData(this@AddNewExperienceActivity).observeResource(this) {
                        if (it.data?.status != null) {
                            if (it.data.status == true) {
                                val serverList = it.data.dataObject?.worker?.experience as? ArrayList<ExperienceItem> ?: arrayListOf()
                                workExperienceList.clear()
                                workExperienceList.addAll(serverList)
                                // Set expCount from the actual server data
                                expCount = workExperienceList.size
                                putIntDataInPreferences("KEY_EXP_COUNT", expCount)

                                // Update experienceId from server data so back-navigation re-saves match by ID
                                val serverExp = getExperienceByCount(myExpCount)
                                if (serverExp != null) {
                                    experienceId = serverExp.id ?: serverExp.experience_id ?: experienceId
                                }

                                // After saving, this experience exists on server — no longer "new"
                                newExperience = false
                                actionStatus = "edit"

                                val maxExp = if (isLocalWorker()) 6 else 5
                                if (expCount >= maxExp) {
                                    startActivity(
                                        Intent(
                                            this@AddNewExperienceActivity,
                                            Step5Activity::class.java
                                        ).putExtra(Constants.INTENT_KEY_DATA, true)
                                    )
                                    startAct(this)
                                    finish()
                                } else if (myExpCount < workExperienceList.size) {
                                    // Not the highest experience — go directly to next one
                                    val nextExp = workExperienceList[myExpCount] // myExpCount is 0-based index for next
                                    expCount = myExpCount + 1
                                    startActivity(
                                        Intent(
                                            this@AddNewExperienceActivity,
                                            AddNewExperienceActivity::class.java
                                             )
                                            .withSerialized(Constants.INTENT_KEY_DATA_FOUR, nextExp)
                                            .withSerialized(Constants.INTENT_KEY_DATA_EIGHT, workExperienceList)
                                            .putExtra(Constants.INTENT_KEY_DATA_TWO, false)
                                            .putExtra(Constants.INTENT_KEY_DATA_THREE, false)
                                            .putExtra(Constants.INTENT_KEY_DATA_NINE, step)
                                            .putExtra(Constants.INTENT_KEY_EXP_NUMBER, myExpCount + 1)
                                    )
                                    startAct(this)
                                    // Don't finish() — keep in back stack for back navigation
                                } else {
                                    // Highest experience — ask "would you like to add another?"
                                    startActivity(
                                        Intent(
                                            this@AddNewExperienceActivity,
                                            AddExperienceActivity::class.java
                                        ).withSerialized(Constants.INTENT_KEY_DATA_FIVE, workExperienceList)
                                         .putExtra(Constants.INTENT_KEY_DATA_THREE, fromProfile)
                                    )
                                    startAct(this)
                                    // Don't finish() — keep in back stack for back navigation
                                }
                            } else {
                                onInfo(it.data.message)
                            }
                        }
        }
    }

    // Work-location & district reference-data loading lives in AddNewExperienceLocationLoader.kt
    // (AN-27 god-class trim): getDistrict(), getCountryList(), syncLocationSelection(),
    // onWorkLocationSelected().

    // Reference-list builders + initial load routing live in AddNewExperienceLoader.kt
    // (AN-27 god-class trim): getNationality(), getLanguage(), getFamilySize().



    /**
     * Dismisses the shared picker dialog if it's currently shown. Kept in the activity because
     * `lateinit ::isInitialized` is only allowed from code lexically inside the class — the
     * extension-file picker ([locationDialog]) calls this instead of checking directly.
     */
    internal fun dismissOpenDialog() {
        if (this::childAgeDialogBuilder.isInitialized && childAgeDialog.isShowing) {
            childAgeDialog.dismiss()
        }
    }

    // The shared picker dialog lives in AddNewExperienceDialog.kt (AN-27 god-class trim):
    // locationDialog(). Its recycler-item selection handling stays in onItemClick() below.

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
                            binding.txtErrorLanuage.visibility = View.GONE
                            if (lastLanguage != -1) {
                                languageId = languageList[lastLanguage].id.toString()
                                binding.txtErrorLanuage.visibility = View.GONE
                                binding.txtErrorNext.visibility = View.GONE
                                binding.txtLanguageValue.text = languageList[lastLanguage].name
                                binding.txtLanguageValue.setBackgroundRes(R.drawable.drawable_border_primary_bg)
                                if (this::childAgeDialogBuilder.isInitialized && childAgeDialog.isShowing) {
                                    childAgeDialog.dismiss()
                                }
                            }

//                            if (!languageList[languageList.indexOf(`object`)].isSelect) {
//                                languageList[languageList.indexOf(`object`)].isSelect = true
//                                languageMap[`object`.id] = `object`.name
//                            } else {
//                                languageList[languageList.indexOf(`object`)].isSelect = false
//                                languageMap.remove(`object`.id)
//                            }
//                            adapterDialog.notifyItemChanged(languageList.indexOf(`object`))
                       }
                        "Role" -> {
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
                        "Reason" -> {
                            binding.txtErrorReason.visibility = View.GONE
                            if (lastReason != -1) {
                                contractStatusList[lastReason].isSelect = false
                                adapterDialog.notifyItemChanged(lastReason)
                            }
                            contractStatusList[contractStatusList.indexOf(`object`)].isSelect = true
                            lastReason = contractStatusList.indexOf(`object`)
                            adapterDialog.notifyItemChanged(lastReason)
                            if (lastReason != -1) {
                                binding.txtReasonValue.setBackgroundRes(R.drawable.drawable_border_primary_white_bg)
                                contractStatusId = contractStatusList[lastReason].id
                             if(contractStatusId==1 || contractStatusId == 7){
                                 isContractStatusChanged = true
                             }
                                if (contractStatusList[lastReason].name.contains("|")) {
                                    binding.txtReasonValue.text = contractStatusList[lastReason].name
                                  /*      buildString {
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
                                } else {
                                    binding.txtReasonValue.text =
                                        contractStatusList[lastReason].name
                                }
                                validationDone()
                            }
                            if (this::childAgeDialogBuilder.isInitialized && childAgeDialog.isShowing) {
                                childAgeDialog.dismiss()
                            }
                        }
                        "District" -> {
                            binding.txtErrorDistrict.visibility = View.GONE
                            districtId = `object`.id
                            if (lastDistrict != -1) {
                                districtList[lastDistrict].isSelect = false
                                adapterDialog.notifyItemChanged(lastDistrict)
                            }
                            districtList[districtList.indexOf(`object`)].isSelect = true
                            lastDistrict = districtList.indexOf(`object`)
                            adapterDialog.notifyItemChanged(lastDistrict)
                            binding.txtErrorDistrict.visibility = View.GONE
                            binding.txtDistrictValue.setBackgroundRes(R.drawable.drawable_border_primary_bg)
                            binding.txtDistrictValue.text =
                                districtList[lastDistrict].name
                            if (this::childAgeDialogBuilder.isInitialized && childAgeDialog.isShowing) {
                                childAgeDialog.dismiss()
                            }
                            validationDone()
                        }
                        /*    openDialog == "Nationality" -> {
                                                    binding.txtErrorNationality.visibility = View.GONE
                                                    nationalityId = `object`.id
                                                    if (lastNationality != -1) {
                                                        nationalityList[lastNationality].isSelect = false
                                                        adapterDialog.notifyItemChanged(lastNationality)
                                                    }
                                                    nationalityList[nationalityList.indexOf(`object`)].isSelect = true
                                                    lastNationality = nationalityList.indexOf(`object`)
                                                    adapterDialog.notifyItemChanged(lastNationality)
                                                    binding.txtNationalityValue.text =
                                                        nationalityList[lastNationality].name
                                                    binding.txtNationalityValue.setBackgroundRes(R.drawable.drawable_border_primary_white_bg)
                                                    if (this::childAgeDialogBuilder.isInitialized && childAgeDialog.isShowing) {
                                                        childAgeDialog.dismiss()
                                                    }
                                                }*/
                        "Family" -> {
                            binding.txtErrorFamily.visibility = View.GONE
                            familyId = `object`.id
                            if (lastFamily != -1) {
                                familyList[lastFamily].isSelect = false
                                adapterDialog.notifyItemChanged(lastFamily)
                            }
                            familyList[familyList.indexOf(`object`)].isSelect = true
                            lastFamily = familyList.indexOf(`object`)
                            adapterDialog.notifyItemChanged(lastFamily)
                            binding.txtFamilyValue.text = familyList[lastFamily].name
                            binding.txtFamilyValue.setBackgroundRes(R.drawable.drawable_border_primary_bg)
                            if (this::childAgeDialogBuilder.isInitialized && childAgeDialog.isShowing) {
                                childAgeDialog.dismiss()
                            }
                        }
                    }
                }
            }
        }
    }

    var resultLauncher =
        registerForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
            val data = result.data
            if (result.resultCode == 1001) {
                if (data != null && data.hasExtra(Constants.INTENT_KEY_DATA)) {
                    isMainDuties = true
                    binding.imvCheck.visibility = View.VISIBLE
                    binding.txtDutiesError.visibility = View.GONE
                    binding.txtErrorNext.visibility = View.GONE
                    dutiesIds =
                        data.getIntegerArrayListExtra(Constants.INTENT_KEY_DATA) ?: arrayListOf()
                    if (data.hasExtra(Constants.INTENT_KEY_DATA_TWO)) {
                        cookingIds = data.getStringExtra(Constants.INTENT_KEY_DATA_TWO) ?: cookingIds
                    }
                    // Prevent onResume from re-loading old data over user selections
                    isContractStatusChanged = true
                    validationDone()
                }
            }
            else if (result.resultCode == 1002) {
                setResult(1001)
                finish()
            }
            else if(result.resultCode == 2004){
                if (data != null && data.hasExtra(Constants.INTENT_KEY_DATA)) {
                    val profileRequest = data.serializedExtra<ProfileRequest>(Constants.INTENT_KEY_DATA)
                    val contractStatus = profileRequest?.contract_status

                    if(contractStatus != null) {
                        val terminatedReason = profileRequest.terminated_reason
                        if(contractStatus == 5 && terminatedReason != null) {
                            terminatedReasonId = terminatedReason
                            requestBuilder.terminated_reason = terminatedReasonId
                            experienceItem.terminated_reason = terminatedReasonId.toString()
                        }
                        loadContractStatus(contractStatus)
                        // Keep requestBuilder and experienceItem in sync so onResume won't overwrite
                        requestBuilder.contract_status = contractStatus
                        experienceItem.contract_status = contractStatus
                        // Prevent onResume from re-loading old data
                        isContractStatusChanged = true
                    }
                    validationDone()
                }
            }
        }

    private fun loadContractStatus(contractStatus:Int) {

        for (role in contractStatusList) {
            role.isSelect = role.id == contractStatus
            if (role.isSelect) {
                lastReason = contractStatusList.indexOf(role)
            }
        }
        if (contractStatusList[lastReason].name.contains("|")) {
            binding.txtReasonValue.text = contractStatusList[lastReason].name
            /*    buildString {
                    append(contractStatusList[lastReason].name.split("|")[0])
                    append(" ")
                    append(
                        contractStatusList[lastReason].name.split(
                            "|"
                        )[1]
                    )
                }*/
        } else {
            binding.txtReasonValue.text = contractStatusList[lastReason].name

        }

        contractStatusId = contractStatus
        binding.txtReasonValue.setBackgroundRes(R.drawable.drawable_border_primary_bg)
        binding.txtReasonValue.isClickable = true
        binding.txtErrorReason.visibility = View.GONE
    }

    fun getMonthIndex(month: String): Int =
        vm.getMonthIndex(month, getLocalizedMonths())

    fun getYearIndex(list: ArrayList<RolesResponse>, year: String): Int =
        vm.getYearIndex(list, year)

    fun splitYearMonth(date: String): Pair<String, String> =
        vm.splitYearMonth(date, getLocalizedMonths())


}
