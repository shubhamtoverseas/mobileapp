package ai.maidmatch.ui.worker.profile
import dagger.hilt.android.AndroidEntryPoint

import ai.maidmatch.R
import ai.maidmatch.adapters.RecyclerViewAdapter
import ai.maidmatch.api.request.ProfileRequest
import ai.maidmatch.api.response.InternalStatus
import ai.maidmatch.base.BaseFragment
import ai.maidmatch.databinding.ActivityWorkerProfileBinding
import ai.maidmatch.interfaces.OnItemClickListener
import ai.maidmatch.models.BaseModel
import ai.maidmatch.models.ExperienceItem
import ai.maidmatch.models.OverseasDetailsResponse
import ai.maidmatch.models.RolesResponse
import ai.maidmatch.models.WorkerProfileResponse
import ai.maidmatch.models.WorkerStatusInfo
import ai.maidmatch.`object`.Constants
import ai.maidmatch.`object`.DataStoreUtils.getBooleanDataFromPreferences
import ai.maidmatch.`object`.DataStoreUtils.getIntDataFromPreferences
import ai.maidmatch.`object`.DataStoreUtils.getStringDataFromPreferences
import ai.maidmatch.`object`.DataStoreUtils.putStringDataInPreferences
import ai.maidmatch.`object`.IntentSerializationHelper.withSerialized
import ai.maidmatch.`object`.JsonUtil
import ai.maidmatch.`object`.TAG
import ai.maidmatch.ui.worker.ContractEndDateActivity
import ai.maidmatch.ui.worker.activities.AddAnythingActivity
import ai.maidmatch.ui.worker.activities.AddNewExperienceActivity.Companion.isAddNewExp
import ai.maidmatch.ui.worker.activities.AddWeightActivity
import ai.maidmatch.ui.worker.activities.CollegeActivity
import ai.maidmatch.ui.worker.activities.ElderlyCareActivity
import ai.maidmatch.ui.worker.activities.HomeActivity
import ai.maidmatch.ui.worker.activities.MoreSkillsActivity
import ai.maidmatch.ui.worker.activities.Step3Activity
import ai.maidmatch.ui.worker.activities.Step4Activity
import ai.maidmatch.ui.worker.overseas.MyApplicationActivity
import ai.maidmatch.utils.Utils
import ai.maidmatch.utils.observeResource
import ai.maidmatch.viewmodel.ApiViewModel
import ai.maidmatch.viewmodel.UserViewModel
import android.annotation.SuppressLint
import android.app.Activity
import android.content.Intent
import android.graphics.Color
import android.os.Build
import android.os.Bundle
import android.text.SpannableString
import android.text.Spanned
import android.text.TextPaint
import android.text.TextUtils
import android.text.method.LinkMovementMethod
import android.text.style.ClickableSpan
import android.util.Log
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Button
import android.widget.ImageView
import android.widget.TextView
import androidx.activity.result.ActivityResultLauncher
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatDialog
import androidx.appcompat.widget.AppCompatButton
import androidx.appcompat.widget.AppCompatTextView
import androidx.core.content.ContextCompat
import androidx.lifecycle.ViewModelProvider
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import androidx.transition.TransitionManager
import kotlinx.serialization.json.Json
import java.io.File


@AndroidEntryPoint
class MyProfileFragment : BaseFragment(), OnItemClickListener<BaseModel> {

    internal lateinit var binding: ActivityWorkerProfileBinding
    private lateinit var viewModel: ApiViewModel
    internal lateinit var userModel: UserViewModel
    internal lateinit var workExperiencesList: ArrayList<ExperienceItem>

    internal lateinit var apiWorkExperiencesList: ArrayList<ExperienceItem>

    internal lateinit var statusList: ArrayList<RolesResponse>
    private lateinit var nationalityList: ArrayList<RolesResponse>
    internal lateinit var genderList: ArrayList<RolesResponse>
    internal lateinit var maritalStatusList: ArrayList<RolesResponse>
    internal lateinit var childAgeList: ArrayList<RolesResponse>
    internal lateinit var heightList: ArrayList<RolesResponse>
    internal lateinit var religionList: ArrayList<RolesResponse>
    internal lateinit var languageList: ArrayList<RolesResponse>
    internal lateinit var courseList: ArrayList<RolesResponse>
    internal lateinit var educationList: ArrayList<RolesResponse>
    internal lateinit var domesticExperienceCountList: ArrayList<RolesResponse>

    internal lateinit var dayOffList: ArrayList<RolesResponse>
    internal lateinit var interviewLocationList: ArrayList<RolesResponse>
    internal lateinit var interviewDay: ArrayList<RolesResponse>
    internal lateinit var adapter: RecyclerViewAdapter<BaseModel>
    internal val selectedLocationIds = ArrayList<Int>()
    internal val selectedLocationNames = ArrayList<String>()
    private var linearLayoutManager: LinearLayoutManager? = null
    internal lateinit var childAgeDialog: AlertDialog
    internal lateinit var childAgeDialogBuilder: AlertDialog.Builder
    internal lateinit var selectTypeDialog: AlertDialog
    internal lateinit var selectTypeDialogBuilder: AlertDialog.Builder
    internal lateinit var datePickerDialog: AlertDialog
    internal lateinit var datePickerDialogBuilder: AlertDialog.Builder
    internal lateinit var stepIncreaseDialog: AlertDialog
    internal lateinit var stepIncreaseDialogBuilder: AlertDialog.Builder
    internal lateinit var threeOptionDialog: AlertDialog
    internal lateinit var threeOptionDialogBuilder: AlertDialog.Builder
    internal var dobValue = ""
    lateinit var adapterDialog: RecyclerViewAdapter<BaseModel>
    var response = WorkerProfileResponse()
    var linearLayoutManagerDialog: LinearLayoutManager? = null
    internal lateinit var childAgeDialog3: AppCompatDialog
    private lateinit var childAgeDialogBuilder3: AlertDialog.Builder
    internal lateinit var checkBoxAdapter: RecyclerViewAdapter<BaseModel>
    lateinit var file: File


    internal var visaExpiryDate = ""
    internal var mEarlyReleaseDate = ""
    internal var mExceptReleasedEarly = 0
    var key = ""
    var path = ""

    internal var contractId = 0
    internal lateinit var imageUploader: ProfileImageUploader

    internal var lastSelectStatus = -1
    var openDialog = ""
    internal var lastChildAge = -1
    internal var childAgeId = 0
    internal var lastHeight = -1

    internal var heightId = 0

    internal var lastReligion = -1
    var languageId = ""
    internal var courseId = ""
    internal var educationId = 0

    internal var lastEducation = -1
    internal var interviewID = ""
    internal var prefInterviewLocation=""

    internal var lastGender = -1
    internal var lastJobStatus = -1
    internal var lastMarital = -1

    internal var lastDayOffId = -1

    internal var isCooking = false
    internal var isPublicProfile = false
    internal var selectedHouseholdChores = ArrayList<Int>()
    internal var selectedChildCareDuties = ArrayList<Int>()
    internal var selectedChildAgeList = ArrayList<Int>()
    internal var selectedElderlyCareDuties = ArrayList<Int>()

    internal lateinit var childCareAgeList: ArrayList<RolesResponse>
    internal lateinit var childCareDutiesList: ArrayList<RolesResponse>
    internal lateinit var elderCareDutiesList: ArrayList<RolesResponse>
    internal lateinit var houseHoldChoresList: ArrayList<RolesResponse>
    internal var jobStatusList = ArrayList<RolesResponse>()
    internal var originalImageUpload: Boolean = true
    internal val languageMap: HashMap<Int, String> = HashMap()
    internal val courseMap: HashMap<Int, String> = HashMap()
    internal val interviewMap: HashMap<Int, String> = HashMap()
    internal val prefInterviewLocationMap: HashMap<Int, String> = HashMap()
    internal var request = ProfileRequest()
    internal var currentContract = ExperienceItem()

    internal var radius = 25f
    internal var experienceId = 0
    internal var lastExperience = 0
    internal var countryCodeName=""
    internal var ageOfElder = 0
    internal var isChildCare = false
    internal var isElderCare = false
    internal lateinit var btnContinue:AppCompatButton
    internal lateinit var txtError:AppCompatTextView

    internal lateinit var profileLauncher: ActivityResultLauncher<Intent>
    internal lateinit var mySkillsTitle:AppCompatTextView

    internal val elderlyCareResultLauncher = registerForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK && result.data != null) {
            val data = result.data!!
            val returnedAge = data.getIntExtra(ElderlyCareActivity.RESULT_AGE_OF_ELDER, 0)
            val returnedDutyIds = data.getStringExtra(ElderlyCareActivity.RESULT_SELECTED_DUTY_IDS) ?: ""
            val returnedDutyNames = data.getStringArrayListExtra(ElderlyCareActivity.RESULT_SELECTED_DUTY_NAMES) ?: arrayListOf()

            ageOfElder = returnedAge
            request.age_of_elder = returnedAge
            request.elderly_care_duty_ids = returnedDutyIds

            selectedElderlyCareDuties.clear()
            returnedDutyIds.split(",").mapNotNull { it.trim().toIntOrNull() }.forEach {
                selectedElderlyCareDuties.add(it)
            }

            if (returnedDutyNames.isNotEmpty()) {
                elderlyConfirmedNames = returnedDutyNames
                binding.txtElderlyCareValue.text = elderlyConfirmedNames.joinToString(", ")
                binding.viewErrorElderly.visibility = View.GONE
            } else {
                elderlyConfirmedNames = listOf()
                binding.txtElderlyCareValue.text = ""
                elderCareDutiesList = arrayListOf()
                request.elderly_care_duty_ids = ""
            }
            binding.txtElderly.setTextColor(
                ContextCompat.getColor(requireContext(), R.color._898989)
            )
        }
    }
    private var isHouseholdExpanded = false
    private var isChildExpanded = false
    private var isElderExpanded = false
    private var isCookingExpanded = false
    internal var householdConfirmedNames = listOf<String>()
    internal var childCareConfirmedNames = listOf<String>()
    private var elderlyConfirmedNames = listOf<String>()
    internal lateinit var locationList: ArrayList<RolesResponse>
    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        profileLauncher = registerForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
            if (result.resultCode == Activity.RESULT_OK && result.data != null) {
                imageUploader.onImagePicked(result)
            } else {
                parseError(result)
            }
            }


        init()
    }
    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?,
        savedInstanceState: Bundle?): View {
        binding = ActivityWorkerProfileBinding.inflate(inflater, container, false)
        // Bind this fragment as the click listener
        binding.clickListener =this
        return binding.root
    }

    internal fun init() {
        workExperiencesList = arrayListOf()
        apiWorkExperiencesList = arrayListOf()
        statusList = arrayListOf()
        nationalityList = arrayListOf()
        maritalStatusList = arrayListOf()
        childAgeList = arrayListOf()
        heightList = arrayListOf()
        religionList = arrayListOf()
        languageList = arrayListOf()
        courseList = arrayListOf()
        educationList = arrayListOf()
        domesticExperienceCountList = arrayListOf()

        dayOffList = arrayListOf()
        interviewLocationList = arrayListOf()
        interviewDay = arrayListOf()
        genderList = arrayListOf()
        locationList = arrayListOf()

        childCareDutiesList = arrayListOf()
        elderCareDutiesList = arrayListOf()
        childCareAgeList = arrayListOf()
        houseHoldChoresList = arrayListOf()
        jobStatusList = arrayListOf()

        childAgeDialogBuilder3 = AlertDialog.Builder(requireContext())
        childAgeDialog3= childAgeDialogBuilder3.create()

        viewModel = ViewModelProvider(this)[ApiViewModel::class.java]
        imageUploader = ProfileImageUploader(
            fragment = this,
            viewModel = viewModel,
            imageView = { binding.ivProfile },
            onLoading = { enableLoadingBar(it) },
            onInfo = { onInfo(it) },
            onProfileRefresh = { getWorkerProfile() },
        )
        observeLoaderAndError(viewModel)
        observeViewModel()
        userModel = ViewModelProvider(this)[UserViewModel::class.java]
        observeLoaderAndError(userModel)
        jobStatusList.clear()
        jobStatusList.addAll(generateJobStatusList())
        getLocations()

        if(!isLocalWorker()){
            binding.prefArrowDown.visibility= View.GONE
            binding.txtPreferredInterviewLocation.visibility = View.GONE
            binding.txtPrefInterViewLocValue.visibility = View.GONE
            binding.prefInterviewLocDash.visibility = View.GONE

        }
        // logical state
        isHouseholdExpanded = false
        isChildExpanded = false
        isElderExpanded = false
        isCookingExpanded = false
        // 🔥 FORCE UI TO COLLAPSED
        setTextMode(binding.txtHouseHoldValue, false)
        setTextMode(binding.txtChildCareValue, false)
        setTextMode(binding.txtElderlyCareValue, false)
        setTextMode(binding.txtCookingValue, false)
        toggleArrow(binding.imvExpendHouseHold, false)
        toggleArrow(binding.imvExpendBabyCare, false)
        toggleArrow(binding.imvExpendElderly, false)
        toggleArrow(binding.imvExpendCooking, false)
        setUpRecyclerView()
        if (Utils.isNetworkAvailableWithoutMessage(requireContext())) {
            getWorkerProfile()
        }
        if (activity is HomeActivity) {
            (activity as HomeActivity).binding.toolbarLayout.tvRight.visibility = View.VISIBLE
            (activity as HomeActivity).binding.toolbarLayout.tvRight.text =getString(R.string.save)
            (activity as HomeActivity).binding.toolbarLayout.tvRight.setOnClickListener(this)
            if(getBooleanDataFromPreferences(Constants.AUTO_LOCATE,requireContext())) {
                if (!(activity as HomeActivity).isLocationServicesEnabled(requireContext()))
                    (activity as HomeActivity).fetchIpLocation()
            }
          }

    }

    override fun onClick(view: View?) {
        super.onClick(view)
        when (view?.id) {
            R.id.llOverseas -> {
                resultLauncher.launch(Intent(activity, MyApplicationActivity::class.java)
                  )
                startAct(requireContext())
            }
            R.id.blurView -> {
                binding.blurView.visibility = View.GONE
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                    binding.scrollView.setRenderEffect(null)
                }
            }
            R.id.tvRight -> {
                if (Utils.isNetworkAvailableWithoutMessage(requireContext())) {
                      // Log.e(TAG, "visa expiry validated "+checkBasicFields())
                    initCompleteProfileUpdateAPI()
                }else {
                    internetDialogShow()
                }
            }
            R.id.btnStatus ->{
                (activity as HomeActivity).showMoveToOverseasDialog()
            }
            R.id.txtJobStatusValue -> {
                jobStatusValues()
            }
            R.id.txtJobStatusArrow -> {
                jobStatusValues()
            }
            R.id.contractArrowDown ->{
                contractStatus()
            }
            R.id.txtContractStatusValus -> {
                contractStatus()
            }
            R.id.txtEndDateValue -> {
                if(binding.txtEndDate.text.toString() == getString(R.string.i_m_open_to_working_in)) {
                    if(isLocalWorker()) {
                        openToWorkValues()
                    }
                }
            }
            R.id.endDateArrow -> {
                    openToWorkValues()
            }
            R.id.txtPassportDateValue -> {
                if(binding.txtPassportDate.text.toString() == getString(R.string.i_m_open_to_working_in)) {
                    openToWorkValues()
                }else {
                    endDateValues(binding.txtPassportDateValue, binding.txtPassportDate)
                }
            }
            R.id.viewArrowEndDate -> {
                if(binding.txtPassportDate.text.toString() == getString(R.string.i_m_open_to_working_in)) {
                    openToWorkValues()
                }else {
                    endDateValues(binding.txtPassportDateValue, binding.txtPassportDate)
                }
            }
            R.id.roleViewDown -> {
                roleValues()
            }
            R.id.txtRoleValue -> {
                roleValues()
            }
            R.id.txtGenderValue -> {
                genderValues()
            }
            R.id.genderArrowDown -> {
                genderValues()
            }
            R.id.txtDobValue -> {
                dobValues()
            }
            R.id.dobArrowDown -> {
                dobValues()
            }
            R.id.txtMaritalValue -> {
                maritalValues()
            }
            R.id.maritalArrowDown -> {
                maritalValues()
            }
            R.id.txtFamilyValue -> {
                familyValues()
            }
            R.id.familyArrowDown -> {
                familyValues()
            }
            R.id.txtChildrenValue -> {
                childrenValues()
            }
            R.id.childArrowDown -> {
                childrenValues()
            }
            R.id.txtHouseHoldValue -> {
                showHouseholdChores(false)
            }
            R.id.imvExpendHouseHold -> {
                if(binding.txtHouseHoldValue.text.toString().isEmpty()){
                    showHouseholdChores(false)
                    return
                }
                animate()
                // 🔥 read real UI state instead of flag
                val currentlyExpanded =
                    binding.txtHouseHoldValue.maxLines > 1

                isHouseholdExpanded = !currentlyExpanded
                toggleArrow(binding.imvExpendHouseHold, isHouseholdExpanded)
                setTextMode(binding.txtHouseHoldValue, isHouseholdExpanded)
                val names = householdConfirmedNames.ifEmpty { response.houseHold.map { it.name ?: "" } }
                binding.txtHouseHoldValue.text = if (isHouseholdExpanded) names.joinToString("\n") else names.joinToString(", ")
            }
            // ===== CHILD CARE =====
            R.id.txtChildCareValue -> {
                showChildCare()                // 🔥 open dialog
            }
            R.id.imvExpendBabyCare -> {
                if(binding.txtChildCareValue.text.toString().isEmpty()){
                    showChildCare()
                    return
                }
                animate()
                val currentlyExpanded =
                    binding.txtChildCareValue.maxLines > 1
                isChildExpanded = !currentlyExpanded
                toggleArrow(binding.imvExpendBabyCare, isChildExpanded)
                setTextMode(binding.txtChildCareValue, isChildExpanded)
                val names = childCareConfirmedNames.ifEmpty { response.childCareDuties.map { it.name ?: "" } }
                binding.txtChildCareValue.text = if (isChildExpanded) names.joinToString("\n") else names.joinToString(", ")

            }
            // ===== ELDERLY =====
            R.id.txtElderlyCareValue -> {
                showHouseholdChores(true)      // 🔥 open dialog
            }
            R.id.imvExpendElderly -> {
                if(binding.txtElderlyCareValue.text.toString().isEmpty()){
                    showHouseholdChores(true)
                    return
                }
                animate()
                val currentlyExpanded =
                    binding.txtElderlyCareValue.maxLines > 1
                isElderExpanded = !currentlyExpanded
                toggleArrow(binding.imvExpendElderly, isElderExpanded)
                setTextMode(binding.txtElderlyCareValue, isElderExpanded)
                val names = elderlyConfirmedNames.ifEmpty { response.elderlyCare.map { it.name ?: "" } }
                binding.txtElderlyCareValue.text = if (isElderExpanded) names.joinToString("\n") else names.joinToString(", ")
            }

            R.id.txtOldestChildValue -> {
                oldestChildValues()
            }
            R.id.childAgeArrowDown -> {
                oldestChildValues()
            }
            R.id.txtCurrentContractValues -> {
                if (isProfileEditingLockedByStatus()) return
                resultLauncher.launch(Intent(activity, Step4Activity::class.java)
                        .withSerialized(Constants.INTENT_KEY_DATA_FOUR,currentContract)
                        .withSerialized(Constants.INTENT_KEY_DATA_FIVE, apiWorkExperiencesList)
                        .putExtra(Constants.INTENT_KEY_DATA, true)
                )
                startAct(requireContext())
            }
            R.id.imvExpandCurrentContract -> {
                if (isProfileEditingLockedByStatus()) return
                resultLauncher.launch(Intent(activity, Step4Activity::class.java)
                    .withSerialized(Constants.INTENT_KEY_DATA_FOUR,currentContract)
                    .withSerialized(Constants.INTENT_KEY_DATA_FIVE, apiWorkExperiencesList)
                    .putExtra(Constants.INTENT_KEY_DATA, true)
                )
                startAct(requireContext())
            }
            R.id.txtHeightValue -> {
                heightValues()
            }
            R.id.heightArrowDown -> {
                heightValues()
            }
            R.id.txtWeightValue -> {
                weightValues()
            }
            R.id.weightArrowDown -> {
                weightValues()
            }
            R.id.txtReligionValue -> {
                religionValues()
            }
            R.id.religionArrowDown -> {
                religionValues()
            }
            R.id.txtLanguagesValue -> {
                languageValues()
            }
            R.id.langArrowDown -> {
                languageValues()
            }
            R.id.txtSpecialCourseValue -> {
                specialCourseValues()
            }
            R.id.speArrowDown -> {
                specialCourseValues()
            }
            R.id.txtEducationValue -> {
                educationValues()
            }
            R.id.eduArrowDown -> {
                educationValues()
            }
            R.id.txtCollegeValue -> {
                collegeValues()
            }
            R.id.imvExpendClg -> {
                collegeValues()
            }
            R.id.txtYearExpValue -> {
                yearExpValues()
            }
            R.id.yearExpArrowDown -> {
                yearExpValues()
            }
            R.id.txtMySkillsValue -> {
                mySkillsValues()
            }
            R.id.imvExpendSkill -> {
                mySkillsValues()
            }
            R.id.txtCookingValue -> {
                cookingValues()
            }
            R.id.imvExpendCooking -> {
                animate()
                val currentlyExpanded =
                    binding.txtCookingValue.maxLines > 1
                isCookingExpanded = !currentlyExpanded
                toggleArrow(binding.imvExpendCooking, isCookingExpanded)
                setTextMode(binding.txtCookingValue, isCookingExpanded)
            }
            R.id.txtNewBornBabyValue -> {
                newBornBabyValues()
            }
            R.id.imvExpendNewBorn -> {
                newBornBabyValues()
            }
            R.id.txtProvideElderlyCareValue -> {
                provideElderlyCareValues()
            }
            R.id.imvExpendElderlyCare -> {
                provideElderlyCareValues()
            }
            R.id.txtDisabilityValue -> {
                disabilityValues()
            }
            R.id.imvExpendDisablity -> {
                disabilityValues()
            }
            R.id.txtShareRoomValue -> {
                shareRoomValues()
            }
            R.id.shareRoomArrowDown -> {
                shareRoomValues()
            }
            R.id.txtAnotherHelperValue -> {
                anotherHelperValues()
            }
            R.id.shareHelArrowDown -> {
                anotherHelperValues()
            }
            R.id.txtDayOffValue -> {
                dayOffValues()
            }
            R.id.dayOffArrowDown -> {
                dayOffValues()
            }
            R.id.txtPrefInterViewLocValue -> {
                prefInterviewLocationValues()
            }
            R.id.prefArrowDown -> {
                prefInterviewLocationValues()
            }
            R.id.txtInterviewOnValue -> {
                interviewOnValues()
            }
            R.id.interviewArrowDown -> {
                interviewOnValues()
            }
            R.id.txtReferenceValue -> {
                referenceValues()
            }
            R.id.refArrowDown -> {
                referenceValues()
            }
            R.id.txtAnythingValue -> {
                anyThingValues()
            }
            R.id.anythingArrowDown -> {
                anyThingValues()
            }
            R.id.imvEdit -> {
                originalImageUpload = true
                imageUploader.pickProfileImage { profileLauncher.launch(it) }
            }
        }
    }

    internal fun initCompleteProfileUpdateAPI() {
        if(checkBasicFields()){
            if (!isCooking) {
                request.cooking = arrayListOf()
            }
            if (request.education != 3) {
                request.college_name = null
                request.college_study = null
            }
            if(request.experience?.get(0)?.startDate ==null){
                request.experience?.get(0)?.startDate =""
            }
            if(request.experience?.get(0)?.endDate ==null){
                request.experience?.get(0)?.endDate =""
            }
            if(request.experience?.get(0)?.current_contract ==1 && request.experience?.get(0)?.contract_end_date ==null){
                request.experience?.get(0)?.contract_end_date =""
            }
            apiUpdateProfile(request)
        }
    }

    private fun animate() {
        TransitionManager.beginDelayedTransition(binding.root as ViewGroup)
    }

    private fun toggleArrow(view: View, expanded: Boolean) {
        (view as? ImageView)?.setImageResource(
            if (expanded)
                R.drawable.ic_up_arrow
            else
                R.drawable.ic_expand_down_light
        )
    }


    private fun contractStatus() {
        isAddNewExp = false
        resultLauncher.launch(
            Intent(
                requireContext(),
                ContractEndDateActivity::class.java).apply {
                putExtra(Constants.INTENT_KEY_DATA_EIGHT, false)
                putExtra(Constants.INTENT_KEY_DATA_SEVEN, true)
                putExtra(Constants.INTENT_KEY_DATA_TEN, request.activeContract==1)
                withSerialized(Constants.INTENT_KEY_DATA, request)
            }
        )
        startAct(requireContext())
    }

    private fun apiUpdateProfile(request: ProfileRequest) {
//        if(workExperiencesList.size>1){
//            workExperiencesList.removeAt(workExperiencesList.size-1)
//        }
        viewModel.updateWorkerProfile(request, requireActivity()) .observeResource(this, owner = viewLifecycleOwner, onError = {
                    println("my profile error>>> "+it.exception)
                    processError(it.errorMessage, it.exception, it.statusCode)
        }) {
                    if (it.data?.status != null) {
                        if (it.data.status!!) {
                            if(it.data.message=="Worker profile updated"){
                                init()
                            }
                            onInfo(it.data.message!!, false)
                        } else {
                            onInfo(it.data.message!!)
                        }
                    }
        }
    }


    private fun observeViewModel() {
        imageUploader.observe()
    }

    private fun setUpRecyclerView() {
        linearLayoutManager = LinearLayoutManager(binding.root.context)
        binding.recyclerView.layoutManager = linearLayoutManager
        adapter = RecyclerViewAdapter(workExperiencesList, this, R.layout.item_exp_profile_worker)
        binding.recyclerView.adapter = adapter
        binding.recyclerView.setScrollingTouchSlop(RecyclerView.TOUCH_SLOP_PAGING)

    }

    private fun getWorkerProfile() {
        viewModel.getWorkerProfileData(activity)
             .observe(viewLifecycleOwner) {
                when (it.internalStatus) {
                    InternalStatus.LOADING -> {
                        binding.shimmerLayout.visibility = View.VISIBLE
                        binding.shimmerLayout.startShimmer()
                    }
                    InternalStatus.SUCCESS -> {
                        binding.shimmerLayout.stopShimmer()
                        binding.shimmerLayout.visibility = View.GONE
                        if (it.data?.status != null) {
                            if (it.data.status!!) {
                                binding.item = it.data.dataObject
                                response = it.data.dataObject!!
                                putStringDataInPreferences(
                                    Constants.PREFERENCE_KEY_USER_IMAGE,
                                    response.image, requireContext()
                                )

                                workExperiencesList.clear()
                                apiWorkExperiencesList.clear()
                                apiWorkExperiencesList =response.experience as ArrayList<ExperienceItem>
                                if(it.data.dataObject!!.experience.isNotEmpty()){
                                    for(item in response.experience){
                                        if(item.current_contract==0){
                                            workExperiencesList.add(item)
                                        }else if(item.current_contract==1){
                                            if(item.workerRole==null /*|| item.endDate==null || item.endDate==""*/){
                                                currentContract = ExperienceItem()
                                                currentContract = item
                                                binding.txtCurrentContract.setTextColor(requireContext().getColor(R.color.red))
                                                binding.txtCurrentContract.text = ContextCompat.getString(requireContext(),R.string.current_contract)+"*"
                                                binding.txtCurrentContract.setCompoundDrawablesWithIntrinsicBounds(0,0,R.drawable.ic_expand_down_light,0)
                                              //  binding.txtCurrentContractValues.visibility = View.GONE
                                                binding.imvExpandCurrentContract.visibility = View.GONE
                                             //   binding.txtCurrentContractValues.setCompoundDrawablesWithIntrinsicBounds(0,0,R.drawable.ic_expand_down_light,0)
                                            }else{
                                                currentContract = ExperienceItem()
                                                currentContract = item
                                            }
                                        }
                                    }
                                    if((currentContract.contract_status==1 &&currentContract.visa_expiry_date==null )|| currentContract.startDate==null || currentContract.startDate=="" ||currentContract.endDate==null || currentContract.endDate==""){
                                        binding.txtCurrentContract.setTextColor(requireContext().getColor(R.color.red))
                                        binding.txtCurrentContract.text =
                                            ContextCompat.getString(requireContext(),R.string.current_contract)+"*"

                                        binding.txtCurrentContract.setCompoundDrawablesWithIntrinsicBounds(0,0,R.drawable.ic_expand_down_light,0)
                                        //  binding.txtCurrentContractValues.visibility = View.GONE
                                        binding.imvExpandCurrentContract.visibility = View.GONE

                                    }
                                }
                                request.experience = apiWorkExperiencesList
                                // Show the "add experience" marker only when editing isn't locked
                                // (Hired / Holiday mode). The old text check was both locale-fragile
                                // AND always-true (`!= "Hired" || != "Holiday mode"` can never be
                                // false), so the add affordance showed even for hired workers.
                                if (!isProfileEditingLockedByStatus()) {
                                  // Ensure the list has the last item marker
                                    if (workExperiencesList.size < 5) {
                                        val experienceItem = ExperienceItem()
                                        experienceItem.isLast = true
                                        experienceItem.count = workExperiencesList.size + 1
                                        workExperiencesList.add(experienceItem)
                                        adapter.notifyDataSetChanged()
                                    }
                                }
                                 // Update the position count for each item
                                var pos = 1
                                if(isLocalWorker()){
                                    pos = 2
                                }
                                for (item in workExperiencesList) {
                                    item.count = pos
                                    pos++
                                }
                                HomeActivity.isNotPhotoUpload = false
                                getGender()
                                setDataToProfileRequest(response)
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
                                        onInfo(it.data.message!!)                                   }
                                }
                            }
                        }
                        else{
                            onInfo(it.data?.message!!)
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

    internal fun getOverseasApplicationStatus() {
        viewModel.getOverseasDetails(requireActivity(),true)
            .observe(requireActivity()) {
                when (it.internalStatus) {
                    InternalStatus.LOADING -> {

                    }
                    InternalStatus.SUCCESS -> {
                        if (it.data?.status != null) {
                            if (it.data.status!!) {
                                if (it.data.dataObject!=null) {
                                    try{
                                    val overseasObj = it.data.dataObject!!
                                        val allVerified =  allVerificationsVerifiedReflect(overseasObj)
                                        if (allVerified) {

                                                binding.incompleteIcon.visibility = View.INVISIBLE

                                            // proceed when all *_verification fields are "verified"
                                        } else {
                                            binding.incompleteIcon.visibility = View.VISIBLE
                                        }
                                    } catch(ex:Exception){
                                        Log.e("INDO",ex.toString())
                                    }
                                }

                            } else {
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
                        Log.e(TAG, "load overseas error"+it.exception)
                        processError(it.errorMessage, it.exception, it.statusCode)
                    }

                    InternalStatus.IDLE -> {
    // no-op
}
                }
            }
    }


    private fun allVerificationsVerifiedReflect(model: OverseasDetailsResponse): Boolean {
        return model.medical_status_verification == "verified" &&
                model.pdos_status_verification == "verified" &&
                model.pag_ibig_status_verification == "verified" &&
                model.oec_status_verification == "verified" &&
                model.owwa_status_verification == "verified" &&
                model.nbi_clearance_status_verification == "verified" &&
                model.th_membership_status_verification == "verified"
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
    fun generateContractStatusList(isPastExp:Boolean): ArrayList<RolesResponse> {
        return arrayListOf<RolesResponse>().apply {
            val id =  1
            val label = if (isLocalWorker() && !isPastExp) R.string.finished_contract else R.string.finished_contract_past_date
            add(createRole(id, label))
            add(createRole(2, R.string.terminated_employer_relocation))
            add(createRole(3, R.string.terminated_employer_financial))
            add(createRole(4, R.string.terminated_employer_pass_away))
            add(createRole(5, R.string.terminated_other_reason))

        }
    }
    internal fun setChildAgeView(isChildAge:Boolean){
        if(isChildAge){
            binding.txtOldestChild.visibility=View.VISIBLE
            binding.txtOldestChildValue.visibility = View.VISIBLE
            binding.childAgeArrowDown.visibility = View.VISIBLE
            binding.oldestChildDash.visibility = View.VISIBLE
            binding.viewErrorOldestChild.visibility = View.GONE
        }else{
            binding.txtOldestChild.visibility=View.GONE
            binding.txtOldestChildValue.visibility = View.GONE
            binding.childAgeArrowDown.visibility = View.GONE
            binding.oldestChildDash.visibility = View.GONE
            binding.viewErrorOldestChild.visibility = View.GONE
        }
    }

    fun resetEndDateField(topDimen:Int, colorCode:Int, visibility: Int){
        if( binding.txtEndDateValue.text.isNotEmpty()) {
            binding.txtEndDateValue.setTextColor(
                ContextCompat.getColor(
                    requireContext(),
                    colorCode
                )
            )
            binding.viewErrorEndate.visibility = visibility
            val params = binding.viewErrorEndate.layoutParams as ViewGroup.MarginLayoutParams
            params.setMargins(
                params.leftMargin,
                binding.viewErrorEndate.context.resources.getDimension(topDimen).toInt(),
                params.rightMargin,
                params.bottomMargin
            )
            binding.viewErrorEndate.layoutParams = params
        }
    }
    private fun generateJobStatusList() = buildList {
        add(createRole(1, R.string.looking_for_new_employer))

        if (isLocalWorker())
            add(createRole(2, R.string.planning_to_renew_not_visible))

        add(createRole(3, R.string.not_looking_right_now_not_visible))
    }.toCollection(ArrayList())

    internal fun handleLocationClick(obj: RolesResponse) {

        val index = locationList.indexOf(obj)

        if (!locationList[index].isSelect) {
            locationList[index].isSelect = true
            selectedLocationIds.add(obj.id)
            selectedLocationNames.add(obj.name)
        } else {
            locationList[index].isSelect = false
            selectedLocationIds.remove(obj.id)
            selectedLocationNames.remove(obj.name)
        }
        adapterDialog.notifyItemChanged(index)

    }
    private fun setTextMode(textView: TextView, expanded: Boolean) {
        if (expanded) {
            textView.maxLines = 20
            textView.ellipsize = null
            textView.isSingleLine = false
        } else {
            textView.maxLines = 1
            textView.ellipsize = TextUtils.TruncateAt.END
            textView.isSingleLine = true
        }
    }
    private fun disableViews(
        color: Int,
        vararg views: View
    ) {
        views.forEach { view ->
            view.isClickable = false
            view.isEnabled = false

            if (view is TextView) {
                view.setTextColor(color)
            }

            // Hide arrows / expand icons
            if (view is ImageView) {
                view.visibility = View.INVISIBLE
            }
        }
    }

    @SuppressLint("ClickableViewAccessibility")
    internal fun disableAllViews() {
        val color = ContextCompat.getColor(requireContext(), R.color._898989)
        binding.apply {

            disableViews(
                color,

                // ===== JOB / CONTRACT =====
                txtJobStatusValue,
                txtJobStatusArrow,
                txtContractStatusValus,
                contractArrowDown,

                // ===== DATES =====
                txtEndDateValue,
                endDateArrow,
                txtPassportDateValue,
                viewArrowEndDate,
                txtDobValue,
                dobArrowDown,

                // ===== PROFILE =====
                txtRoleValue,
                roleViewDown,
                txtGenderValue,
                genderArrowDown,
                txtMaritalValue,
                maritalArrowDown,

                // ===== FAMILY =====
                txtFamilyValue,
                familyArrowDown,
                txtChildrenValue,
                childArrowDown,
                txtOldestChildValue,
                childAgeArrowDown,

                // ===== HOUSE / CARE =====
                txtHouseHoldValue,
                imvExpendHouseHold,
                txtChildCareValue,
                imvExpendBabyCare,
                txtElderlyCareValue,
                imvExpendElderly,

                // ===== BODY =====
                txtHeightValue,
                heightArrowDown,
                txtWeightValue,
                weightArrowDown,
                recyclerView,
                speArrowDown,
                txtSpecialCourseValue,
                // ===== OTHERS =====
                txtReligionValue,
                religionArrowDown,
                txtLanguagesValue,
                langArrowDown,
                txtEducationValue,
                eduArrowDown,
                txtCollegeValue,
                imvExpendClg,
                txtYearExpValue,
                yearExpArrowDown,
                txtMySkillsValue,
                imvExpendSkill,
                txtCookingValue,
                imvExpendCooking,
                txtNewBornBabyValue,
                imvExpendNewBorn,
                txtProvideElderlyCareValue,
                imvExpendElderlyCare,
                txtDisabilityValue,
                imvExpendDisablity,
                txtShareRoomValue,
                shareRoomArrowDown,
                txtAnotherHelperValue,
                shareHelArrowDown,
                txtDayOffValue,
                dayOffArrowDown,
                txtPrefInterViewLocValue,
                prefArrowDown,
                txtInterviewOnValue,
                interviewArrowDown,
                txtReferenceValue,
                refArrowDown,
                txtAnythingValue,
                anythingArrowDown
            )
        }

    }
    internal fun changeJobStatusDialog(textView: TextView, actionRequired:String){
        var linkText ="Job status"
        if(actionRequired.contains("Job status")) {
            linkText = "Job status"

        }
// Create a SpannableString
        val spannable = SpannableString(actionRequired)
// Find start and end index of the link text
        val start = actionRequired.indexOf(linkText)
        val end = start + linkText.length

// Set clickable span
        val clickableSpan = object : ClickableSpan() {
            override fun onClick(widget: View) {
               jobStatusValues()
            }

            override fun updateDrawState(ds: TextPaint) {
                super.updateDrawState(ds)
                ds.isUnderlineText = false  // Optional

                ds.color = ContextCompat.getColor(requireContext(),R.color._009AFA)     // Hyperlink color
            }
        }
        spannable.setSpan(clickableSpan, start, end, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
// Apply to TextView
        textView.text = spannable
        textView.movementMethod = LinkMovementMethod.getInstance()
        textView.highlightColor = Color.TRANSPARENT

    }
    internal fun actionRequiredRedirect(textView: TextView, actionRequired:String){
        var linkText =getString(R.string.chat_messages)
        if(actionRequired.contains("chat message"))
         linkText = getString(R.string.chat_messages)
        else  if(actionRequired.contains("Tap here to resolve."))
         linkText = "Tap here to resolve."

// Create a SpannableString
        val spannable = SpannableString(actionRequired)
// Find start and end index of the link text
        val start = actionRequired.indexOf(linkText)
        val end = start + linkText.length

// Set clickable span
        val clickableSpan = object : ClickableSpan() {
            override fun onClick(widget: View) {
                openChat(actionType = "action_required")
            }

            override fun updateDrawState(ds: TextPaint) {
                super.updateDrawState(ds)
                ds.isUnderlineText = false  // Optional

                ds.color = ContextCompat.getColor(requireContext(),R.color._009AFA)     // Hyperlink color
            }
        }
        spannable.setSpan(clickableSpan, start, end, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
// Apply to TextView
        textView.text = spannable
        textView.movementMethod = LinkMovementMethod.getInstance()
        textView.highlightColor = Color.TRANSPARENT

    }

    override fun onItemClick(view: View, `object`: BaseModel) =
        onProfileItemClick(view, `object`)

    override fun onResume() {
        super.onResume()
        val workerStatusId = getIntDataFromPreferences(Constants.PREFERENCE_WORKER_STATUS_ID, requireContext())
        println("holiday mode my profile>> "+getIntDataFromPreferences(Constants.PREFERENCE_KEY_LOGIN_STEP,requireContext())+" "+
                workerStatusId)
    }
    internal fun changeButtonStatus(button: Button,txtError:AppCompatTextView) {
         txtError.visibility = View.GONE
         button.setTextColor(
                ContextCompat.getColor(
                    requireContext(),
                    R.color.white
                )
            )
            button.background = ContextCompat.getDrawable(
                requireContext(),
                R.drawable.drawable_button_bg
            )
    }

    var resultLauncher =
        registerForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
            handleProfileActivityResult(result)
        }

    // Guards for the dialog extensions in MyProfileDialogs.kt: `isInitialized` on a lateinit
    // backing field can only be queried from within the declaring class.
    internal fun dismissChildAgeDialogIfShowing() {
        if (this::childAgeDialogBuilder.isInitialized && childAgeDialog.isShowing) childAgeDialog.dismiss()
    }

    internal fun dismissSelectTypeDialogIfShowing() {
        if (this::selectTypeDialogBuilder.isInitialized && selectTypeDialog.isShowing) selectTypeDialog.dismiss()
    }

    internal fun dismissDatePickerDialogIfShowing() {
        if (this::datePickerDialog.isInitialized && datePickerDialog.isShowing) datePickerDialog.dismiss()
    }

    internal fun dismissStepIncreaseDialogIfShowing() {
        if (this::stepIncreaseDialogBuilder.isInitialized && stepIncreaseDialog.isShowing) stepIncreaseDialog.dismiss()
    }

    internal fun dismissThreeOptionDialogIfShowing() {
        if (this::threeOptionDialogBuilder.isInitialized && threeOptionDialog.isShowing) threeOptionDialog.dismiss()
    }

    internal fun changeProfileStatus() {
        viewModel.changeProfileStatus(activity, request.jobStatus!!) .observeResource(this, owner = viewLifecycleOwner) {
                    if (it.data?.status != null) {
                        if (it.data.status!!) {
                            if (it.data.dataObject != null) {
                                val json = JsonUtil.instance.encodeToString(it.data.dataObject)
                                putStringDataInPreferences(Constants.PREFERENCE_KEY_USER_DATA, json,requireContext())

                                if (getStringDataFromPreferences(Constants.PREFERENCE_KEY_USER_DATA,requireContext()).isNotEmpty()) {
                                    val jsonString = getStringDataFromPreferences(Constants.PREFERENCE_KEY_USER_DATA, requireContext())
                                    val jsonRaw = Json { ignoreUnknownKeys = true }
                                    val workerItem = jsonString.let { jsonRaw.decodeFromString<WorkerStatusInfo>(it) }
                                    setProfileStatus(workerItem)
                                }
                            }
                        } else {
                            if (it.statusCode == Constants.UNAUTHORIZED) {
                                suspendOnInfo(
                                    resources.getString(R.string.app_name_display),
                                    it.data.message!!
                                )
                            }
                            else {
                                onInfo(it.data.message!!)
                            }
                        }
                    }
        }
    }
}
