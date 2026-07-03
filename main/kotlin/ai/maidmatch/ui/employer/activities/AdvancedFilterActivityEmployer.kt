package ai.maidmatch.ui.employer.activities
import dagger.hilt.android.AndroidEntryPoint

import ai.maidmatch.R
import ai.maidmatch.adapters.RecyclerViewAdapter
import ai.maidmatch.api.request.AdvanceFilterItem
import ai.maidmatch.api.request.SearchWorkerFilterRequest
import ai.maidmatch.api.response.InternalStatus
import ai.maidmatch.base.BaseActivity
import ai.maidmatch.databinding.ActivityAdvancedFilterEmployerBinding
import ai.maidmatch.interfaces.OnItemClickListener
import ai.maidmatch.models.BaseModel
import ai.maidmatch.models.ExperienceItem
import ai.maidmatch.models.RolesResponse
import ai.maidmatch.`object`.Constants
import ai.maidmatch.`object`.FontManager
import ai.maidmatch.`object`.IntentSerializationHelper.serializedExtra
import ai.maidmatch.`object`.IntentSerializationHelper.withSerialized
import ai.maidmatch.ui.worker.activities.Step3Activity
import ai.maidmatch.utils.DateTimeUtils
import ai.maidmatch.utils.Utils
import ai.maidmatch.utils.observeResource
import ai.maidmatch.viewmodel.ApiViewModel
import ai.maidmatch.viewmodel.UserViewModel
import android.content.Intent
import android.content.res.ColorStateList
import android.content.res.Configuration
import android.graphics.Color
import android.os.Build
import android.os.Bundle
import android.view.ContextThemeWrapper
import android.view.Gravity
import android.view.View
import android.view.WindowInsets
import android.view.WindowManager
import android.widget.DatePicker
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.RelativeLayout
import android.widget.TextView
import androidx.activity.OnBackPressedCallback
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.content.ContextCompat
import androidx.core.content.res.ResourcesCompat
import androidx.core.graphics.drawable.toDrawable
import androidx.databinding.DataBindingUtil
import androidx.lifecycle.ViewModelProvider
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.shawnlin.numberpicker.NumberPicker
import java.util.Calendar
import java.util.Locale

@AndroidEntryPoint
class AdvancedFilterActivityEmployer : BaseActivity(), OnItemClickListener<BaseModel> {

    lateinit var binding: ActivityAdvancedFilterEmployerBinding
    lateinit var viewModel: ApiViewModel
    lateinit var userModel: UserViewModel
    private lateinit var experienceItemList: ArrayList<ExperienceItem>
    internal lateinit var statusList: ArrayList<RolesResponse>
    lateinit var nationalityList: ArrayList<RolesResponse>
    internal lateinit var locationList: ArrayList<RolesResponse>
    private lateinit var maritalStatusList: ArrayList<RolesResponse>
    private lateinit var childAgeList: ArrayList<RolesResponse>
    private lateinit var heightList: ArrayList<RolesResponse>
    private lateinit var religionList: ArrayList<RolesResponse>
    private lateinit var languageList: ArrayList<RolesResponse>
    private lateinit var courseList: ArrayList<RolesResponse>
    internal lateinit var educationList: ArrayList<RolesResponse>
    private lateinit var experienceList: ArrayList<RolesResponse>
    private lateinit var dayOffList: ArrayList<RolesResponse>
    private lateinit var interviewDay: ArrayList<RolesResponse>
    internal lateinit var overseasList: ArrayList<RolesResponse>
    private lateinit var skillList: ArrayList<RolesResponse>
    internal lateinit var genderList: ArrayList<RolesResponse>
    private lateinit var chipList: ArrayList<RolesResponse>
    var searchWorker = SearchWorkerFilterRequest()
    internal lateinit var datePickerDialog: androidx.appcompat.app.AlertDialog
    internal lateinit var datePickerDialogBuilder: androidx.appcompat.app.AlertDialog.Builder
    internal lateinit var childAgeDialog: androidx.appcompat.app.AlertDialog
    internal lateinit var childAgeDialogBuilder: androidx.appcompat.app.AlertDialog.Builder
    // Exposed for AdvancedFilterDialogs.kt: a lateinit `this::foo.isInitialized` check can't run from
    // an extension in another file (AN-27).
    internal val isChildAgeDialogBuilderInitialized get() = this::childAgeDialogBuilder.isInitialized

    var linearLayoutManagerDialog: LinearLayoutManager? = null
    lateinit var adapterDialog: RecyclerViewAdapter<BaseModel>
    internal var contractId = ""
    internal var lastSelectStatus = -1
    var languageId = ""
    internal var courseId = ""
    internal var educationId = 0
    var minAge = 18
    var maxAge = 60

    internal var lastEducation = 0

    internal var lastGender = 0
    internal var locationId = 0
    internal var maritalId = ""
    internal var genderId = 0
    internal var overseasId = 0
    internal var lastLocation = 0
    internal var lastOverseas = 0

    internal var nationalityId = ""
    val languageMap: HashMap<Int, String> = HashMap()
    internal val martialMap: HashMap<Int, String> = HashMap()
    internal val courseMap: HashMap<Int, String> = HashMap()
    internal val nationalityMap: HashMap<Int, String> = HashMap()

    internal var dobValue = ""
    internal var dobValuePicker = ""
    var openDialog = ""

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = DataBindingUtil.setContentView(this, R.layout.activity_advanced_filter__employer)
        FontManager.applyLocalizedFont(binding.root,this)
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
            searchWorker= intent.serializedExtra<SearchWorkerFilterRequest>(Constants.INTENT_KEY_DATA)!!
        }
        experienceItemList = arrayListOf()
        statusList = arrayListOf()
        nationalityList = arrayListOf()
        locationList = arrayListOf()
        maritalStatusList = arrayListOf()
        childAgeList = arrayListOf()
        heightList = arrayListOf()
        religionList = arrayListOf()
        languageList = arrayListOf()
        courseList = arrayListOf()
        educationList = arrayListOf()
        experienceList = arrayListOf()
        dayOffList = arrayListOf()
        interviewDay = arrayListOf()
        overseasList = arrayListOf()
        skillList = arrayListOf()
        genderList = arrayListOf()
        chipList = arrayListOf()
        viewModel = ViewModelProvider(this)[ApiViewModel::class.java]
        observeLoaderAndError(viewModel)
        userModel = ViewModelProvider(this)[UserViewModel::class.java]
        observeLoaderAndError(userModel)
        setupRangeSlider()
        searchWorker.advanceFilter!!.role =1
        if (searchWorker.advanceFilter?.startDate.isNullOrEmpty()) {
            setCurrentDate()
        }else{
            dobValuePicker = searchWorker.advanceFilter?.startDate.toString()
        }
        if (Utils.isNetworkAvailableWithoutMessage(this)) {
            getLanguageList()
        }
        addOverseasData()

    }

    override fun onClick(view: View?) {
        super.onClick(view)
        when (view?.id) {
            R.id.ivCross -> {
               finish()
            }
            R.id.btnClear -> {
                clearAllFilters()
            }
            R.id.ivBack -> {
              finish()
            }
            R.id.btnSearch -> {
                searchWorker.advanceFilter?.age = "$minAge-$maxAge"
                chipList = addDataIntoChip()
                val intent = Intent()
                intent.withSerialized(Constants.INTENT_KEY_DATA, searchWorker)
                intent.withSerialized(Constants.INTENT_KEY_DATA_TWO, chipList)
                setResult(1009, intent)
                finish()
                endAct(this@AdvancedFilterActivityEmployer)
            }
            R.id.llStartDate -> {
                openDatePickerDialog(dobValuePicker)
            }
            R.id.llLanguage -> {
                if (languageList.isNotEmpty()) {
                    openDialog = "Language"
                    childAgeDialog(
                        resources.getString(R.string.language),
                        languageList, binding.txtLanguagesValue
                    )
                }
            }
            R.id.llLocationValue -> {
                if (locationList.isNotEmpty()) {
                    openDialog = "Location"
                    childAgeDialog(
                        resources.getString(R.string.current_location),
                        locationList, binding.txtLocationValue
                    )
                }
            }
            R.id.llSpecialCourseValue -> {
                if (courseList.isNotEmpty()) {
                    openDialog = "Course"
                    childAgeDialog(
                        resources.getString(R.string.special_course),
                        courseList, binding.txtSpecialCourseValue
                    )

                }
            }
            R.id.llNationalityValue -> {
                if (nationalityList.isNotEmpty()) {
                    openDialog = "Nationality"
                    childAgeDialog(
                        resources.getString(R.string.nationality),
                        nationalityList, binding.txtNationalityValue
                    )
                }
            }
            R.id.llOverseas -> {
                if (overseasList.isEmpty()) {
                    addOverseasData()
                }
                if (overseasList.isNotEmpty()) {
                    openDialog = "Overseas"
                    childAgeDialog(
                        resources.getString(R.string.overseas_experience_),
                        overseasList, binding.txtOverseasValue
                    )
                }
            }
            R.id.llMySkillsValue -> {
                val selectedIds: ArrayList<Int> = arrayListOf()
                if (!searchWorker.advanceFilter!!.skills.isNullOrEmpty()) {
                    for (ids in searchWorker.advanceFilter!!.skills!!.split(",")) {
                        selectedIds.add(ids.toInt())
                    }
                } else {
                    selectedIds.clear()
                }
                resultLauncher.launch(
                    Intent(
                        this@AdvancedFilterActivityEmployer,
                        Step3Activity::class.java
                    ).putExtra(Constants.INTENT_KEY_DATA, true)
                        .withSerialized(
                            Constants.INTENT_KEY_DATA_TWO,
                            selectedIds
                        ).putExtra(Constants.INTENT_KEY_DATA_THREE, true)
                )
                startAct(this)
            }
            R.id.llContractStatusValus -> {
                if (statusList.isNotEmpty()) {
                    openDialog = "Contract"
                    childAgeDialog(
                        resources.getString(R.string.contract_status),
                        statusList, binding.txtContractStatusValus
                    )
                }
            }
            R.id.llMaritalValue -> {
                if (maritalStatusList.isNotEmpty()) {
                    openDialog = "Marital"
                    childAgeDialog(
                        resources.getString(R.string.marital_status),
                        maritalStatusList, binding.txtMaritalValue
                    )
                }
            }
            R.id.llGenderValue -> {
                if (genderList.isNotEmpty()) {
                    openDialog = "Gender"
                    childAgeDialog(
                        resources.getString(R.string.gender),
                        genderList, binding.txtGenderValue
                    )
                }
            }
            R.id.llEducationValue -> {
                if (educationList.isNotEmpty()) {
                    openDialog = "Education"
                    childAgeDialog(
                        resources.getString(R.string.education),
                        educationList, binding.txtEducationValue
                    )
                }
            }
            R.id.tvHelper -> {
                searchWorker.advanceFilter!!.role = 1
                binding.tvHelper.setBackgroundResource(R.drawable.drawable_edit_text_bg_round)
                binding.tvDriver.setBackgroundResource(0)
                binding.tvHelper.setTextColor(ContextCompat.getColor(this, R.color.black))
                binding.tvDriver.setTextColor(ContextCompat.getColor(this, R.color._898989))
            }
            R.id.tvDriver -> {
                searchWorker.advanceFilter!!.role = 2
                binding.tvHelper.setBackgroundResource(0)
                binding.tvDriver.setBackgroundResource(R.drawable.drawable_edit_text_bg_round)
                binding.tvHelper.setTextColor(ContextCompat.getColor(this, R.color._898989))
                binding.tvDriver.setTextColor(ContextCompat.getColor(this, R.color.black))
            }
        }
    }


    private fun addOverseasData() {
        overseasList.clear()
        overseasList.addAll(
            buildRolesList(
                0 to getString(R.string.no_preference_),
                1 to getString(R.string.yes),
                2 to getString(R.string.no)
            )
        )
        overseasList.firstOrNull()?.isSelect = true
    }

    override fun onItemClick(view: View, `object`: BaseModel) {
        if (`object` is RolesResponse) {
            when (view.id) {
                R.id.containerMain -> {
                    when (openDialog) {
                        "Language" -> {
                            if (`object`.id == 0) {
                                languageMap.clear()
                                Utils.resetListSelection(languageList)
                                languageList[0].isSelect = true
                                //noinspection NotifyDataSetChanged
                                adapterDialog.notifyDataSetChanged()
                            } else {
                                languageList[0].isSelect = false
                                languageMap.remove(0)
                                adapterDialog.notifyItemChanged(0)
                                if (!languageList[languageList.indexOf(`object`)].isSelect) {
                                    languageList[languageList.indexOf(`object`)].isSelect = true
                                    languageMap[`object`.id] = `object`.name
                                } else {
                                    languageList[languageList.indexOf(`object`)].isSelect = false
                                    languageMap.remove(`object`.id)
                                }

                                adapterDialog.notifyItemChanged(languageList.indexOf(`object`))
                            }                        }
                        "Contract" -> {
                            statusList[0].isSelect = false
                            if (lastSelectStatus != -1) {
                                statusList[lastSelectStatus].isSelect = false
                            }
                            statusList[statusList.indexOf(`object`)].isSelect = true
                            lastSelectStatus = statusList.indexOf(`object`)
                            //noinspection NotifyDataSetChanged
                            adapterDialog.notifyDataSetChanged()
                            contractId = statusList[lastSelectStatus].id.toString()
                        }
                        "Location" -> {
                            locationId = `object`.id
                            if (lastLocation != -1) {
                                locationList[lastLocation].isSelect = false
                                adapterDialog.notifyItemChanged(lastLocation)
                            }
                            locationList[locationList.indexOf(`object`)].isSelect = true
                            lastLocation = locationList.indexOf(`object`)
                            adapterDialog.notifyItemChanged(lastLocation)

                        }
                        "Overseas" -> {

                            if (lastOverseas != -1) {
                                overseasList[lastOverseas].isSelect = false
                                adapterDialog.notifyItemChanged(lastOverseas)
                            }
                            overseasList[overseasList.indexOf(`object`)].isSelect = true
                            lastOverseas = overseasList.indexOf(`object`)
                            adapterDialog.notifyItemChanged(lastOverseas)
                            overseasId = overseasList[lastOverseas].id
                        }
                        "Course" -> {
                            if (`object`.id == 0) {
                                courseMap.clear()
                                Utils.resetListSelection(courseList)
                                courseList[0].isSelect = true
                                //noinspection NotifyDataSetChanged
                                adapterDialog.notifyDataSetChanged()
                            } else {
                                courseList[0].isSelect = false
                                courseMap.remove(0)
                                adapterDialog.notifyItemChanged(0)
                                if (!courseList[courseList.indexOf(`object`)].isSelect) {
                                    courseList[courseList.indexOf(`object`)].isSelect = true
                                    courseMap[`object`.id] = `object`.name
                                } else {
                                    courseList[courseList.indexOf(`object`)].isSelect = false
                                    courseMap.remove(`object`.id)
                                }
                                adapterDialog.notifyItemChanged(courseList.indexOf(`object`))
                            }

                        }
                        "Nationality" -> {
                            if (`object`.id == 0) {
                                nationalityMap.clear()
                                Utils.resetListSelection(nationalityList)
                                nationalityList[0].isSelect = true
                                //noinspection NotifyDataSetChanged
                                adapterDialog.notifyDataSetChanged()
                            } else {
                                nationalityList[0].isSelect = false
                                nationalityMap.remove(0)
                                adapterDialog.notifyItemChanged(0)
                                if (!nationalityList[nationalityList.indexOf(`object`)].isSelect) {
                                    nationalityList[nationalityList.indexOf(`object`)].isSelect =
                                        true
                                    nationalityMap[`object`.id] = `object`.name
                                } else {
                                    nationalityList[nationalityList.indexOf(`object`)].isSelect =
                                        false
                                    nationalityMap.remove(`object`.id)
                                }
                                adapterDialog.notifyItemChanged(nationalityList.indexOf(`object`))
                            }


                        }
                        "Education" -> {
                            if (lastEducation != -1) {
                                educationList[lastEducation].isSelect = false
                                adapterDialog.notifyItemChanged(lastEducation)
                            }
                            educationList[educationList.indexOf(`object`)].isSelect = true
                            lastEducation = educationList.indexOf(`object`)
                            adapterDialog.notifyItemChanged(lastEducation)
                            educationId = educationList[lastEducation].id
                        }
                        "Marital" -> {
                            if (`object`.id == 0) {
                                martialMap.clear()
                                Utils.resetListSelection(maritalStatusList)
                                maritalStatusList[0].isSelect = true
                                //noinspection NotifyDataSetChanged
                                adapterDialog.notifyDataSetChanged()
                            } else {
                                maritalStatusList[0].isSelect = false
                                martialMap.remove(0)
                                adapterDialog.notifyItemChanged(0)
                                if (!maritalStatusList[maritalStatusList.indexOf(`object`)].isSelect) {
                                    maritalStatusList[maritalStatusList.indexOf(`object`)].isSelect = true
                                    martialMap[`object`.id] = `object`.name
                                } else {
                                    maritalStatusList[maritalStatusList.indexOf(`object`)].isSelect = false
                                    martialMap.remove(`object`.id)
                                }
                                adapterDialog.notifyItemChanged(maritalStatusList.indexOf(`object`))
                            }
                        }
                        "Gender" -> {
                            if (lastGender != -1) {
                                genderList[lastGender].isSelect = false
                                adapterDialog.notifyItemChanged(lastGender)
                            }
                            genderList[genderList.indexOf(`object`)].isSelect = true
                            lastGender = genderList.indexOf(`object`)
                            adapterDialog.notifyItemChanged(lastGender)
                            genderId = genderList[lastGender].id
                        }
                    }
                }

            }

        }
    }

    private fun clearAllFilters() {

        // ----------- MODEL -----------
        searchWorker.advanceFilter = AdvanceFilterItem().apply {
            role = 1
            age = ""
            startDate = null
            language = null
            nationality = null
            currentLocation = null
            overseas_experience = null
            skills = null
            special_course = null
            contract_status = null
            marital_status = null
            education = null
            gender = null
        }

        chipList.clear()

        // ----------- MAPS -----------
        languageMap.clear()
        courseMap.clear()
        nationalityMap.clear()
        martialMap.clear()

        // ----------- TRACKERS -----------
        lastEducation = -1
        lastGender = -1
        lastLocation = -1
        lastOverseas = -1

        contractId = ""
        educationId = 0
        genderId = 0
        locationId = 0
        overseasId = 0
        languageId = ""
        maritalId = ""

        // ----------- RESET LIST SELECTIONS -----------
        fun reset(list: ArrayList<RolesResponse>) {
            list.forEachIndexed { index, item ->
                item.isSelect = index == 0 // No preference
            }
        }

        reset(languageList)
        reset(courseList)
        reset(nationalityList)
        reset(locationList)
        reset(overseasList)
        reset(statusList)
        reset(maritalStatusList)
        reset(educationList)
        reset(genderList)

        // ----------- RANGE SLIDER -----------
        minAge = 18
        maxAge = 60
        binding.ageSlider.values = listOf(18f, 60f)
        binding.txtMinAge.text = "18"
        binding.txtMaxAge.text = "60"

        // ----------- DATE -----------
        setCurrentDate()
        binding.tvDateValue.text = ""
        binding.imvDate.setBackgroundResource(R.drawable.ic_start_date_unselect)

        // ----------- TEXT FIELDS -----------
        binding.txtLanguagesValue.text = ""
        binding.txtNationalityValue.text = ""
        binding.txtLocationValue.text = ""
        binding.txtOverseasValue.text = ""
        binding.txtMySkillsValue.text = ""
        binding.txtSpecialCourseValue.text = ""
        binding.txtContractStatusValus.text = ""
        binding.txtMaritalValue.text = ""
        binding.txtEducationValue.text = ""
        binding.txtGenderValue.text = ""

        // ----------- ICONS -----------
        binding.imvLanguage.setBackgroundResource(R.drawable.filter_inactive_language)
        binding.imvNationality.setBackgroundResource(R.drawable.filter_inactive_nationality)
        binding.imvLocation.setBackgroundResource(R.drawable.filter_inactive_current_location)
        binding.imvOverseas.setBackgroundResource(R.drawable.filter_inactive_overseas_experience)
        binding.imvSkills.setBackgroundResource(R.drawable.filter_inactive_skills)
        binding.imvCourse.setBackgroundResource(R.drawable.filter_inactive_special_course)
        binding.imvContract.setBackgroundResource(R.drawable.filter_inactive_contract_status)
        binding.imvMarital.setBackgroundResource(R.drawable.filter_inactive_marital_status)
        binding.imvEducation.setBackgroundResource(R.drawable.filter_inactive_minimum_education)
        binding.imvGender.setBackgroundResource(R.drawable.filter_inactive_gender)

        // ----------- ROLE UI -----------
        binding.tvHelper.performClick()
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
        if (!searchWorker.advanceFilter!!.language.isNullOrEmpty()) {
            for (language in languageList) {
                for (id in searchWorker.advanceFilter!!.language!!.split(",")) {
                    if (language.id == id.toInt()) {
                        languageMap[id.toInt()] = language.name
                        language.isSelect = true
                    }
                }
            }
        }
        getNationality()
    }
    private fun getNationality() {
        nationalityList.apply {
            clear()
            add(createNoPreferenceItem())
            addAll(
                buildRolesList(
                    71 to getString(R.string.filipino),
                    95 to getString(R.string.indonesian_nationality),
                    198 to getString(R.string.thai),
                    18 to getString(R.string.bangladeshi)
                )
            )
        }
        getLocation()
    }
    private fun getLocation() {
        locationList.apply {
            clear()
            add(createNoPreferenceItem())
            addAll(
                buildRolesList(
                    1 to getString(R.string.hong_kong),
                    2 to getString(R.string.overseas),
                    3 to getString(R.string.macau)
                )
            )
        }
        if (getStringDataFromPreferences(Constants.GPS_COUNTRY_CODE) == "MO") {
            locationList.removeAll { it.id == 2 }
        }
        getSpecialCourseList()
    }

private fun getContractStatus() {
    statusList.clear()
    statusList.add(createNoPreferenceItem())
    statusList.addAll(
        buildRolesList(
            9 to getString(R.string.prefer_finished_contract),
            10 to getString(R.string.require_finished_contract)
        )
    )

    getMaritalStatus()
}
    private fun getEducationList() {
        educationList.clear()
        educationList.add(createNoPreferenceItem())
        educationList.addAll(
            buildRolesList(
                1 to getString(R.string.elementary_primary),
                2 to getString(R.string.junior_high_school),
                3 to getString(R.string.senior_high_school),
                4 to getString(R.string.college_university)
            )
        )
        getSkills()
    }

    private fun getSpecialCourseList() {
        courseList.apply {
            clear()
            add(createNoPreferenceItem())
            addAll(
                buildRolesList(
                    5 to getString(R.string.bachelor_of_nursing),
                    4 to getString(R.string.midwifery_course),
                    3 to getString(R.string.maternity_course),
                    1 to getString(R.string.caregiver_course),
                    2 to getString(R.string.bachelor_in_education)
                )
            )
        }
        getContractStatus()
    }



    private fun getMaritalStatus() {
        userModel.getMaritalList(this@AdvancedFilterActivityEmployer, "employer")
            .observe(this) {
                when (it.internalStatus) {
                    InternalStatus.LOADING -> enableLoadingBar(true)
                    InternalStatus.SUCCESS -> {
                        if (it.data?.status == true) {
                            maritalStatusList.clear()
                            maritalStatusList.add(createNoPreferenceItem())
                            maritalStatusList.addAll(it.data.dataObject!!)
                            if (Utils.isNetworkAvailableWithoutMessage(this)) {
                                getEducationList()
                            }
                        } else {
                            enableLoadingBar(false)
                            it.data?.message?.let { msg -> onInfo(msg) }
                        }
                    }
                    InternalStatus.ERROR -> {
                        enableLoadingBar(false)
                        processError(it.errorMessage, it.exception, it.statusCode)
                    }
                    InternalStatus.IDLE -> { /* no-op */ }
                }
            }
    }



    private fun getSkills() {
        viewModel.getSkillList(this@AdvancedFilterActivityEmployer)
            .observeResource(this) {
                if (it.data?.status == true) {
                    skillList.clear()
                    skillList.addAll(it.data.dataObject!!)
                    getGender()
                } else {
                    it.data?.message?.let { msg -> onInfo(msg) }
                }
            }
    }
    private fun getGender() {
        genderList.clear()
        genderList.add(createNoPreferenceItem())
        genderList.addAll(
            buildRolesList(
                1 to getString(R.string.female),
                2 to getString(R.string.male)
            )
        )
        setDataOnUi()
    }


    private fun setDataOnUi() {
        if (searchWorker.advanceFilter!!.role == 2) {
            binding.tvHelper.setBackgroundResource(0)
            binding.tvDriver.setBackgroundResource(R.drawable.drawable_edit_text_bg_round)
            binding.tvHelper.setTextColor(ContextCompat.getColor(this, R.color._898989))
            binding.tvDriver.setTextColor(ContextCompat.getColor(this, R.color.black))
        } else if (searchWorker.advanceFilter!!.role == 1) {
            binding.tvHelper.setBackgroundResource(R.drawable.drawable_edit_text_bg_round)
            binding.tvDriver.setBackgroundResource(0)
            binding.tvHelper.setTextColor(ContextCompat.getColor(this, R.color.black))
            binding.tvDriver.setTextColor(ContextCompat.getColor(this, R.color._898989))
        }
        binding.tvDateValue.text = DateTimeUtils.getDateFromUTCString(
            searchWorker.advanceFilter!!.startDate,
            Constants.DATE_FORMAT_yyyy_mm_dd,
            Constants.FORMATE_dd_MMMM_yyyy
        )
        if (searchWorker.advanceFilter!!.startDate != null){
            dobValue = searchWorker.advanceFilter!!.startDate!!
           binding.imvDate.setBackgroundResource(R.drawable.ic_start_date_select)
        }
        if (!searchWorker.advanceFilter!!.language.isNullOrEmpty()) {
            binding.txtLanguagesValue.text =
                Utils.getNamesFromIds(searchWorker.advanceFilter!!.language!!, languageList)
            binding.imvLanguage.setBackgroundResource(R.drawable.filter_active_language)
        } else {
            binding.imvLanguage.setBackgroundResource(R.drawable.filter_inactive_language)
            binding.txtLanguagesValue.text = ""
        }
        if (!searchWorker.advanceFilter!!.nationality.isNullOrEmpty()) {
            binding.txtNationalityValue.text =
                Utils.getNamesFromIds(searchWorker.advanceFilter!!.nationality!!, nationalityList)
            binding.imvNationality.setBackgroundResource(R.drawable.filter_active_nationality)
        } else {
            binding.imvNationality.setBackgroundResource(R.drawable.filter_inactive_nationality)
            binding.txtNationalityValue.text = ""
        }
        if (searchWorker.advanceFilter!!.currentLocation != null) {
            binding.txtLocationValue.text =
                Utils.getNamesFromIds(
                    searchWorker.advanceFilter!!.currentLocation!!.toString(),
                    locationList
                )
            binding.imvLocation.setBackgroundResource(R.drawable.filter_active_current_location)
        } else {
            binding.imvLocation.setBackgroundResource(R.drawable.filter_inactive_current_location)
            binding.txtLocationValue.text = ""
        }
        if (searchWorker.advanceFilter!!.overseas_experience != null) {
            binding.txtOverseasValue.text =
                Utils.getNamesFromIds(
                    searchWorker.advanceFilter!!.overseas_experience!!.toString(),
                    overseasList
                )
            binding.imvOverseas.setBackgroundResource(R.drawable.filter_active_overseas_experience)
        } else {
            binding.imvOverseas.setBackgroundResource(R.drawable.filter_inactive_overseas_experience)
            binding.txtOverseasValue.text = ""
        }
        if (!searchWorker.advanceFilter!!.skills.isNullOrEmpty()) {
            binding.txtMySkillsValue.text =
                Utils.getNamesFromIds(
                    searchWorker.advanceFilter!!.skills!!,
                    skillList
                )
            binding.imvSkills.setBackgroundResource(R.drawable.filter_active_skills)
        } else {
            binding.imvSkills.setBackgroundResource(R.drawable.filter_inactive_skills)
            binding.txtMySkillsValue.text = ""
        }
        if (!searchWorker.advanceFilter!!.special_course.isNullOrEmpty()) {
            binding.txtSpecialCourseValue.text =
                Utils.getNamesFromIds(
                    searchWorker.advanceFilter!!.special_course!!,
                    courseList
                )
            binding.imvCourse.setBackgroundResource(R.drawable.filter_inactive_special_course)
        } else {
            binding.imvCourse.setBackgroundResource(R.drawable.filter_active_special_course)
            binding.txtSpecialCourseValue.text = ""
        }
        if (!searchWorker.advanceFilter!!.contract_status.isNullOrEmpty()) {
            binding.txtContractStatusValus.text =
                Utils.getNamesFromIds(
                    searchWorker.advanceFilter!!.contract_status!!,
                    statusList
                )
            binding.imvContract.setBackgroundResource(R.drawable.filter_active_contract_status)
        } else {
            binding.imvContract.setBackgroundResource(R.drawable.filter_inactive_contract_status)
            binding.txtContractStatusValus.text = ""
        }
        if (!searchWorker.advanceFilter!!.age.isNullOrEmpty()) {
            searchWorker.advanceFilter?.age?.let { ageRange ->

                val parts = ageRange.split("-")

                if (parts.size == 2) {

                    val min = parts[0].toFloatOrNull() ?: 18f
                    val max = parts[1].toFloatOrNull() ?: 60f

                    binding.ageSlider.values = listOf(min, max)

                    binding.txtMinAge.text = min.toInt().toString()
                    binding.txtMaxAge.text = max.toInt().toString()
                }
            }

        }
        if (searchWorker.advanceFilter!!.marital_status != null) {
            binding.txtMaritalValue.text = Utils.getNamesFromIds(
                searchWorker.advanceFilter!!.marital_status!!,
                maritalStatusList
            )
            binding.imvMarital.setBackgroundResource(R.drawable.filter_active_marital_status)
        } else {
            binding.imvMarital.setBackgroundResource(R.drawable.filter_inactive_marital_status)
            binding.txtMaritalValue.text = ""
        }
        if (searchWorker.advanceFilter!!.education != null) {
            binding.txtEducationValue.text = Utils.getNamesFromIds(
                searchWorker.advanceFilter!!.education!!.toString(),
                educationList)
            binding.imvEducation.setBackgroundResource(R.drawable.filter_active_minimum_education)
        } else {
            binding.imvEducation.setBackgroundResource(R.drawable.filter_inactive_minimum_education)
            binding.txtEducationValue.text = ""
        }
        if (searchWorker.advanceFilter!!.gender != null) {
            binding.txtGenderValue.text = Utils.getNamesFromIds(
                searchWorker.advanceFilter!!.gender!!.toString(),
                genderList)
            binding.imvGender.setBackgroundResource(R.drawable.filter_active_gender)
        } else {
            binding.imvGender.setBackgroundResource(R.drawable.filter_inactive_gender)
            binding.txtGenderValue.text = ""
        }
    }

    private fun setCurrentDate() {
        val cal = Calendar.getInstance(Locale.US)
        cal.timeInMillis = System.currentTimeMillis()
        dobValue = DateTimeUtils.getDate(
            cal.timeInMillis,
            Constants.DATE_FORMAT_yyyy_mm_dd
        )
        dobValuePicker = dobValue
        binding.imvDate.setBackgroundResource(R.drawable.ic_start_date_select)

    }


    var resultLauncher = registerForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
        if (result.resultCode == 1005 && result.data?.hasExtra(Constants.INTENT_KEY_DATA) == true) {
            val list: ArrayList<RolesResponse> =
                result.data!!.serializedExtra<ArrayList<RolesResponse>>(Constants.INTENT_KEY_DATA) ?: arrayListOf()
            val selectedItems = list.filter { it.isSelect }
            val ids = selectedItems.joinToString(",") { it.id.toString() }
            val name = selectedItems.joinToString(", ") { item ->
                if (item.name.contains("|")) item.name.split("|")[0] else item.name
            }
            if (ids.isNotEmpty()) {
                searchWorker.advanceFilter!!.skills = ids
                binding.imvSkills.setBackgroundResource(R.drawable.filter_active_skills)
            } else {
                searchWorker.advanceFilter!!.skills = null
                binding.imvSkills.setBackgroundResource(R.drawable.filter_inactive_skills)
            }
            binding.txtMySkillsValue.text = name
        }
    }


    private fun setupRangeSlider() {
        val sliderColor = ColorStateList.valueOf(getColor(R.color._009AFA))

        binding.ageSlider.apply {
            valueFrom = 18f
            valueTo = 60f
            stepSize = 1f
            trackActiveTintList = sliderColor
            thumbTintList = sliderColor
            haloTintList = sliderColor
            values = listOf(18f, 60f)
        }

        // Live update while dragging (UI only)
        binding.ageSlider.addOnChangeListener { slider, _, fromUser ->
            if (!fromUser) return@addOnChangeListener
            val values = slider.values
            minAge = values[0].toInt()
            maxAge = values[1].toInt()
            binding.txtMinAge.text = minAge.toString()
            binding.txtMaxAge.text = maxAge.toString()
            searchWorker.advanceFilter?.age = "$minAge-$maxAge"
        }

        binding.ageSlider.addOnSliderTouchListener(object :
            com.google.android.material.slider.RangeSlider.OnSliderTouchListener {
            override fun onStartTrackingTouch(slider: com.google.android.material.slider.RangeSlider) {}
            override fun onStopTrackingTouch(slider: com.google.android.material.slider.RangeSlider) {}
        })
    }




    private fun addDataIntoChip(): ArrayList<RolesResponse> {
        chipList.clear()
        if (searchWorker.advanceFilter!!.role != null && searchWorker.advanceFilter!!.role != 0) {
            val item = RolesResponse()
            if (searchWorker.advanceFilter!!.role == 1) {
                item.name = resources.getString(R.string.helper)
            } else {
                item.name = resources.getString(R.string.driver)
            }
            item.selectedValue = "role"
            chipList.add(item)
        }
        if (searchWorker.advanceFilter!!.age != null && searchWorker.advanceFilter!!.age!!.isNotEmpty()) {
            val item = RolesResponse()
            item.name = resources.getString(R.string.age) + " " + searchWorker.advanceFilter!!.age!!
            item.selectedValue = "age"
            chipList.add(item)
        }
        if (!searchWorker.advanceFilter!!.startDate.isNullOrEmpty()) {
            val item = RolesResponse()
            item.name =
                resources.getString(R.string.start) + " " + searchWorker.advanceFilter!!.startDate!!
            item.selectedValue = "start_date"
            chipList.add(item)
        }
        if (!searchWorker.advanceFilter!!.language.isNullOrEmpty()) {
            Utils.getNameFromIdsList(
                searchWorker.advanceFilter!!.language!!,
                chipList,
                languageList, "language"
            )
        }
        if (!searchWorker.advanceFilter!!.nationality.isNullOrEmpty()) {
            Utils.getNameFromIdsList(
                searchWorker.advanceFilter!!.nationality!!,
                chipList,
                nationalityList,
                "nationality"
            )
        }
        if (searchWorker.advanceFilter!!.currentLocation != null && searchWorker.advanceFilter!!.currentLocation!! != 0) {
            val item = RolesResponse()
            item.name = Utils.getNamesFromIds(
                searchWorker.advanceFilter!!.currentLocation!!.toString(),
                locationList
            )
            item.selectedValue = "current_location"
            chipList.add(item)
        }
        if (searchWorker.advanceFilter!!.overseas_experience != null) {
            val item = RolesResponse()
            item.name = resources.getString(R.string.overseas_experience_) + " " +
                    Utils.getNamesFromIds(
                        searchWorker.advanceFilter!!.overseas_experience!!.toString(),
                        overseasList
                    )
            item.selectedValue = "overseas_experience"
            chipList.add(item)
        }
        if (!searchWorker.advanceFilter!!.skills.isNullOrEmpty()) {
            Utils.getNameFromIdsList(
                searchWorker.advanceFilter!!.skills!!,
                chipList,
                skillList,
                "skills"
            )
        }
        if (!searchWorker.advanceFilter!!.special_course.isNullOrEmpty()) {
            Utils.getNameFromIdsList(
                searchWorker.advanceFilter!!.special_course!!,
                chipList,
                courseList,
                "special_course"
            )
        }
        if (!searchWorker.advanceFilter!!.contract_status.isNullOrEmpty()) {
            Utils.getNameFromIdsList(
                searchWorker.advanceFilter!!.contract_status!!,
                chipList,
                statusList,
                "contract_status"
            )
        }
        if (searchWorker.advanceFilter!!.marital_status != null) {
            Utils.getNameFromIdsList(
                searchWorker.advanceFilter!!.marital_status!!,
                chipList,
                maritalStatusList,
                "marital_status"
            )
        }
        if (searchWorker.advanceFilter!!.education != null) {
            Utils.getNameFromIdsList(
                searchWorker.advanceFilter!!.education!!.toString(),
                chipList,
                educationList,
                "education"
            )
        }
        if (searchWorker.advanceFilter!!.gender != null) {
            Utils.getNameFromIdsList(
                searchWorker.advanceFilter!!.gender!!.toString(),
                chipList,
                genderList,
                "gender"
            )
        }
        return chipList
    }

    // ─── Helper Methods ─────────────────────────────────────────────────────────

    /**
     * Creates a "No Preference" item with id=0 and isSelect=true.
     */
    private fun createNoPreferenceItem() = RolesResponse().apply {
        id = 0
        isSelect = true
        name = resources.getString(R.string.no_preference_)
    }

    /**
     * Builds a list of RolesResponse from id-name pairs.
     */
    private fun buildRolesList(vararg items: Pair<Int, String>): List<RolesResponse> {
        return items.map { (id, name) ->
            RolesResponse().apply {
                this.id = id
                this.name = name
            }
        }
    }
}
