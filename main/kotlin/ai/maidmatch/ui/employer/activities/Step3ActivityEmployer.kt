package ai.maidmatch.ui.employer.activities
import dagger.hilt.android.AndroidEntryPoint
import ai.maidmatch.utils.setBackgroundRes

import ai.maidmatch.R
import ai.maidmatch.adapters.RecyclerViewAdapter
import ai.maidmatch.api.request.EmployeeProfileRequest
import ai.maidmatch.api.response.InternalStatus
import ai.maidmatch.base.BaseActivity
import ai.maidmatch.databinding.ActivityStep3EmployerBinding
import ai.maidmatch.interfaces.OnItemClickListener
import ai.maidmatch.interfaces.OnItemClickListenerWithTag
import ai.maidmatch.models.LoginResponse
import ai.maidmatch.models.MyExtraData
import ai.maidmatch.models.RolesResponse
import ai.maidmatch.models.toSerializable
import ai.maidmatch.ui.dialogs.DialogMultiSelection
import ai.maidmatch.ui.dialogs.DialogSelection
import ai.maidmatch.ui.worker.activities.MoreSkillsActivity
import ai.maidmatch.`object`.Constants
import ai.maidmatch.`object`.FontManager
import ai.maidmatch.`object`.IntentSerializationHelper.serializedExtra
import ai.maidmatch.`object`.IntentSerializationHelper.withSerialized
import ai.maidmatch.`object`.JsonUtil
import ai.maidmatch.utils.Utils
import ai.maidmatch.utils.observeResource
import ai.maidmatch.viewmodel.ApiViewModel
import ai.maidmatch.viewmodel.UserViewModel
import android.content.Intent
import android.os.Bundle
import android.view.View
import androidx.activity.OnBackPressedCallback
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.content.ContextCompat
import androidx.databinding.DataBindingUtil
import androidx.lifecycle.ViewModelProvider
import androidx.recyclerview.widget.GridLayoutManager


@AndroidEntryPoint
class Step3ActivityEmployer : BaseActivity(), OnItemClickListener<RolesResponse>,
    OnItemClickListenerWithTag<RolesResponse> {

    lateinit var binding: ActivityStep3EmployerBinding
    lateinit var viewModel: ApiViewModel
    lateinit var userModel: UserViewModel
    var response = LoginResponse()
    lateinit var skillList: ArrayList<RolesResponse>

    lateinit var educationList: ArrayList<RolesResponse>
    lateinit var adapter: RecyclerViewAdapter<RolesResponse>
    lateinit var cookingList: ArrayList<RolesResponse>
    lateinit var courseList: ArrayList<RolesResponse>
    private var requestTagSpecialCourse = 1001
    private var requestTagMinEducation = 1002
    private var skillsCount = 0
    private var tagSkill = 101
    var jobId = 0
    private var skillIds = ""
    private var isCook = false
    private var cookingIds = ""
    var requestBuilder = EmployeeProfileRequest()
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = DataBindingUtil.setContentView(this, R.layout.activity_step3_employer)
        FontManager.applyLocalizedFont(binding.root, this)
        setUpToolbar()
        Utils.setUpNextButton(
            binding.layoutNext.btnNext,
            getString(R.string.next),
            binding.layoutNext.tvErrorMain,
            resources.getString(R.string.please_fill_all_required_fields)
        )
        init()
        onBackPressedDispatcher.addCallback(this,onBackPressedCallback)
    }
    private val onBackPressedCallback = object : OnBackPressedCallback(true) {
        override fun handleOnBackPressed() {
            startActivity(
                Intent(
                    this@Step3ActivityEmployer,
                    Step2ActivityEmployer::class.java
                )
            )
            endAct(this@Step3ActivityEmployer)
        }
    }

    private fun setUpToolbar() {
        if(getBooleanDataFromPreferences(Constants.SIGN_UP_JOB_OFFER)) {
            binding.toolBar.tvTitle.text = getString(R.string.step_3_of_5)
        }else{
            binding.toolBar.tvTitle.text = getString(R.string.step_3_of_4)
        }
        binding.toolBar.ivBack.visibility = View.VISIBLE
        binding.toolBar.ivRightStep.setBackgroundRes(R.drawable.ic_step_3)
        binding.toolBar.ivRightStep.visibility = View.VISIBLE
        setToolBarTitleCenter( binding.toolBar.tvTitle)
        statusBarColor(R.color.white)
    }

    private fun init() {
        if (intent.hasExtra(Constants.INTENT_KEY_DATA)) {
            jobId = intent.getIntExtra(Constants.INTENT_KEY_DATA, 0)
        }
        if (intent.hasExtra(Constants.INTENT_KEY_DATA_THREE)) {
            isCook = intent.getBooleanExtra(Constants.INTENT_KEY_DATA_THREE, false)
        }
        if (getBooleanDataFromPreferences(Constants.SIGN_UP_JOB_OFFER)){
            if (intent.hasExtra(Constants.INTENT_KEY_DATA_TWO)) {
                requestBuilder =
                    intent.serializedExtra<EmployeeProfileRequest>(Constants.INTENT_KEY_DATA_TWO)!!
            }
         }
        skillList = arrayListOf()

        cookingList = arrayListOf()
        courseList = arrayListOf()
        educationList = arrayListOf()
        binding.layoutCooking.linearLayout.setOnClickListener(this)
        binding.layoutEducation.linearLayout.setOnClickListener(this)
        binding.layoutSpecialCourse.linearLayout.setOnClickListener(this)
        putIntDataInPreferences(Constants.PREFERENCE_KEY_LOGIN_STEP, 3)
        setUpRecyclerView()
        viewModel = ViewModelProvider(this)[ApiViewModel::class.java]
        observeLoaderAndError(viewModel)
        userModel = ViewModelProvider(this)[UserViewModel::class.java]
        observeLoaderAndError(userModel)
        if (Utils.isNetworkAvailableWithoutMessage(this)) {
            getSkills()
        }
    }


    override fun onClick(view: View?) {
        super.onClick(view)
        when (view?.id) {
            R.id.ivBack -> {
                startActivity(
                    Intent(
                        this@Step3ActivityEmployer,
                        Step2ActivityEmployer::class.java
                    )
                )
                endAct(this@Step3ActivityEmployer)
            }

            R.id.layoutSpecialCourse -> {
                val myExtraData = MyExtraData()
                myExtraData.listRoles = courseList
                val dataInString = JsonUtil.instance.encodeToString(myExtraData.toSerializable())
                myExtraData.data = dataInString
                val dialog = DialogMultiSelection(
                    this,
                    requestTagSpecialCourse,
                    myExtraData,
                    "", R.layout.item_dialog_list_card
                )
                dialog.show(supportFragmentManager, "")

            }
            R.id.layoutCooking -> {
                resultLauncher.launch(
                    Intent(
                        this,
                        MoreSkillsActivity::class.java)
                        .withSerialized(Constants.INTENT_KEY_DATA_TWO,cookingList)
                     .putExtra(Constants.INTENT_KEY_DATA_FIVE, true)
                )
                startAct(this)
            }
            R.id.layoutEducation -> {
                val myExtraData = MyExtraData()
                myExtraData.listRoles = educationList

                val dataInString = JsonUtil.instance.encodeToString(myExtraData.toSerializable())
                myExtraData.data = dataInString
                val dialog = DialogSelection(
                    this,
                    requestTagMinEducation,
                    educationList,
                    ""
                )
                dialog.show(supportFragmentManager, "")

            }
            R.id.btnNext -> {

                if (Utils.isNetworkAvailableWithoutMessage(this)) {
                    if (!Utils.validateSelection(
                            courseList,
                            binding.layoutSpecialCourse.rlSelection,
                            binding.tvErrorSpecialCourse,
                            binding.layoutNext.tvErrorMain,
                            true,
                            R.drawable.editext_bg_default,
                            R.drawable.drawable_border_red_fafafa_25)) {

                        scrollToPosition(binding.txtEducation, binding.nestedScroll)
                        return
                    }
                    if (!Utils.validateSelection(
                            educationList,
                            binding.layoutEducation.rlSelection,
                            binding.tvErrorEducation,
                            binding.layoutNext.tvErrorMain,
                            true,
                            R.drawable.editext_bg_default,
                            R.drawable.drawable_border_red_fafafa_25)) {
                        scrollToPosition(binding.txtEducation, binding.nestedScroll)
                        return
                    }
                    if(isCook){
                        if(cookingIds.isEmpty()){
                            binding.layoutNext.tvErrorMain.visibility = View.GONE
                            if (!Utils.validateSelection(
                                    cookingList,
                                    binding.layoutCooking.rlSelection,
                                    binding.tvErrorCooking,
                                    binding.layoutNext.tvErrorMain,
                                    true,
                                    R.drawable.editext_bg_default,
                                    R.drawable.drawable_border_red_fafafa_25)) {
                                scrollToPosition(binding.txtCooking, binding.nestedScroll)
                                return
                            }
                        }
                    }
                    binding.layoutNext.tvErrorMain.visibility = View.GONE
                    binding.tvErrorSpecialCourse.visibility = View.INVISIBLE
                    val requestBuilder1 = EmployeeProfileRequest()
                    requestBuilder1.step = 4
                    requestBuilder1.specialCourse = Utils.getCommaSeparatedId(courseList)
                    requestBuilder1.education = Utils.getCommaSeparatedId(educationList)

                    if(cookingIds.isNotEmpty()) {
                        requestBuilder1.cooking = cookingIds
                    }
                    requestBuilder1.otherSkills = Utils.getCommaSeparatedId(skillList)

                    if (Utils.isNetworkAvailableWithoutMessage(this)) {
                            apiUpdateStep3(requestBuilder1)
                    }
                } else {
                    internetDialogShow()
                }
            }
        }
    }


    private fun getSkills() {
        viewModel.getSkillList(this@Step3ActivityEmployer)
            .observe(this) {
                when (it.internalStatus) {
                    InternalStatus.LOADING -> {
                        enableLoadingBar(true)
                    }
                    InternalStatus.SUCCESS -> {
                        if (it.data?.status != null) {
                            if (it.data.status!!) {
                                skillList.clear()
                                skillList.addAll(it.data.dataObject!!)
                                requestBuilder.otherSkills = Utils.getCommaSeparatedId(skillList)
                                //noinspection NotifyDataSetChanged
                                adapter.notifyDataSetChanged()
                                if(isCook){
                                  binding.txtCooking.visibility = View.VISIBLE
                                  binding.layoutCooking.linearLayout.visibility = View.VISIBLE
                                }
                                getEducationList()
                            } else {
                                enableLoadingBar(false)
                                binding.layoutNext.btnNext.visibility = View.GONE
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
                        binding.layoutNext.btnNext.visibility = View.GONE
                        processError(it.errorMessage, it.exception, it.statusCode)
                    }
                    InternalStatus.IDLE -> {
    // no-op
}
                }
            }
    }

    private fun getEducationList() {
        educationList.clear()
        val roleItem = RolesResponse()
        roleItem.id = 0
        roleItem.isSelect = true
        roleItem.name = resources.getString(R.string.no_preference_)
        educationList.add(roleItem)
        educationList.addAll(
            listOf(
                1 to getString(R.string.elementary_primary),      // "Primary School"
                2 to getString(R.string.junior_high_school),       // "Junior High School"
                3 to getString(R.string.senior_high_school),        // "Senior High School"
                4 to getString(R.string.college_university)         // "College / University"
            ).map { (id, name) ->
                RolesResponse().apply {
                    this.id = id
                    this.name = name
                }
            }
        )
        getSpecialCourseList()
    }

    private fun getSpecialCourseList() {
        courseList.apply {
            clear()
            // Add default "No Preference" option
            add(RolesResponse().apply {
                id = 0
                isSelect = true
                name = resources.getString(R.string.no_preference_)
            })
            // Add the course options
            addAll(
                listOf(
                    1 to getString(R.string.role_caregiving),
                    2 to getString(R.string.role_education),
                    3 to getString(R.string.role_maternity),
                    4 to getString(R.string.role_midwifery),
                    5 to getString(R.string.role_nursing)
                ).map { (id, name) ->
                    RolesResponse().apply {
                        this.id = id
                        this.name = name
                    }
                }
            )
        }

        if (Utils.isNetworkAvailableWithoutMessage(this)) {
             getJobOfferInDraft()
        }
    }

    private fun setUpRecyclerView() {
        adapter = RecyclerViewAdapter(skillList, this, R.layout.item_skills)
        binding.recyclerView.adapter = adapter
        binding.recyclerView.layoutManager = GridLayoutManager(this, 3)
        binding.recyclerView.isNestedScrollingEnabled = false
        binding.recyclerView.overScrollMode = View.OVER_SCROLL_NEVER
        adapter.setItemClickListenerWithTag(this, tagSkill)
        binding.recyclerView.layoutManager = object : GridLayoutManager(this, 3) {
            override fun canScrollVertically(): Boolean {
                return false // disable scrolling inside RecyclerView
            }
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

    override fun onItemClick(view: View, `object`: RolesResponse) {

    }


    override fun onDialogClick(isOk: Boolean, tag: Int, extraData: MyExtraData) {
        super.onDialogClick(isOk, tag, extraData)
        if (!isOk) {
            return
        }
        when (tag) {
            requestTagSpecialCourse -> {
                courseList = extraData.listRoles!!
                binding.layoutSpecialCourse.tvSelection.text = Utils.getCommaSeparatedName(courseList)
                Utils.validateSelection(
                    courseList,
                    binding.layoutSpecialCourse.rlSelection,
                    binding.tvErrorSpecialCourse,
                    binding.layoutNext.tvErrorMain,
                    true,
                    R.drawable.my_bg_solid_white_radius_60_stroke_color_08bbff_stroke_width_1dp,
                    R.drawable.editext_bg_default
                )
            }
            requestTagMinEducation -> {
                //  locationList = extraData.listRoles!!
                if (extraData.roleModel != null) {
                    binding.layoutEducation.tvSelection.text = extraData.roleModel!!.name
                    Utils.validateSelection(
                        educationList,
                        binding.layoutEducation.rlSelection,
                        binding.tvErrorEducation,
                        binding.layoutNext.tvErrorMain,
                        true,
                        R.drawable.my_bg_solid_white_radius_60_stroke_color_08bbff_stroke_width_1dp,
                        R.drawable.editext_bg_default
                    )
                }

            }
        }
    }

    override fun onItemClick(view: View, `object`: RolesResponse, tag: Int) {
        when (tag) {
            tagSkill -> {
                for (role in skillList) {
                    if (role == `object`) {
                        if (role.isSelect) {
                            skillsCount--
                            role.isSelect = false
                            if(role.id==10) {
                               isCook = false
                            }
                        } else {
                            skillsCount++
                            if(role.id==10) {
                                isCook = true
                            }
                            if (skillsCount > 0) {
                                binding.layoutNext.tvErrorMain.visibility = View.GONE
                            }
                            role.isSelect = true
                        }
                    }
                }
                adapter.notifyItemChanged(skillList.indexOf(`object`))
                if(isCook){
                    binding.txtCooking.visibility = View.VISIBLE
                    binding.layoutCooking.linearLayout.visibility = View.VISIBLE
                    cookingIds =""
                    binding.layoutCooking.tvSelection.text =""
                }else{
                    binding.txtCooking.visibility = View.GONE
                    binding.layoutCooking.linearLayout.visibility = View.GONE
                    binding.tvErrorCooking.visibility = View.GONE
                }
            }
        }
    }

    private fun apiUpdateStep3(requestBuilder: EmployeeProfileRequest) {
        if(jobId==0){
            jobId = getIntDataFromPreferences(Constants.NEW_JOB_OFFER_ID)
        }
        viewModel.addUpdateEmployerJob(requestBuilder, this, jobId).observeResource(this) {
            if (it.data?.status != null) {
               if (it.data.status!!) {
                    if(getBooleanDataFromPreferences(Constants.SIGN_UP_JOB_OFFER)){
                        goToNextScreen()
                    }else {

                        goToNextScreen(requestBuilder)
                    }
                } else {
                    onInfo(it.data.message)
                }
            }
        }
    }

    private fun  getJobOfferInDraft() {
        viewModel.getEmployerProfileData(this@Step3ActivityEmployer)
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
            putIntDataInPreferences(
                Constants.PREFERENCE_KEY_LOGIN_STEP, 3
            )
            jobId = response.employer.job!!.id!!
            if(response.employer.officeLocation == 0){
                putBooleanDataInPreferences(Constants.SIGN_UP_JOB_OFFER, true)
            }
            putIntDataInPreferences(Constants.NEW_JOB_OFFER_ID, jobId)
            if (response.employer.job!!.skills!=null && response.employer.job!!.skills!!.isNotEmpty()) {
                skillIds = response.employer.job!!.skills!!
            }

            if (response.employer.job!!.responsibilities!!.isNotEmpty()) {

                    for (skillItem in response.employer.job!!.responsibilities!!) {
                        for (item in skillList) {
                            if (skillItem.id == item.id) {
                                item.isSelect = true
                                skillsCount++
                                if(skillItem.id == 10){
                                    isCook = true
                                }
                            }
                        }
                    }
                if (skillIds.isNotEmpty()) {
                    val ids = skillIds.split(",")
                    for (id in ids) {
                        for (item in skillList) {
                            if (id.toInt() == item.id) {
                                item.isSelect = false
                                item.itemsSelected = true
                                item.selectedId2 = 5 // for set alpha
                                if(item.id == 10){
                                    isCook = true
                                }
                            }
                        }
                    }
                }
                //noinspection NotifyDataSetChanged
                adapter.notifyDataSetChanged()
                binding.layoutNext.btnNext.visibility = View.VISIBLE
                if(isCook){
                    if (response.employer.job!!.cooking!!.isNotEmpty()) {
                        cookingList = response.employer.job!!.cooking!!
                        var names=""
                       for(item in cookingList) {
                           names = names + item.name + ", "
                           cookingIds = cookingIds +item.id + ","
                        }
                        cookingIds = cookingIds.substring(0, cookingIds.length - 1)
                        names = names.dropLast(2)
                        binding.layoutCooking.tvSelection.text =names
                        Utils.getNamesFromIdsString(
                            this,
                            cookingIds,
                            cookingList,
                            binding.layoutCooking.rlSelection,
                            binding.layoutCooking.tvSelection
                        )
                    }
                    binding.txtCooking.visibility = View.VISIBLE
                    binding.layoutCooking.linearLayout.visibility = View.VISIBLE
                }
            } else {
                //noinspection NotifyDataSetChanged
                adapter.notifyDataSetChanged()
                binding.layoutNext.btnNext.visibility = View.VISIBLE
            }
            if (skillIds.isNotEmpty()) {
                val ids = skillIds.split(",")
                for (id in ids) {
                    for (item in skillList) {
                        if (id.toInt() == item.id) {
                            item.selectedId2 = 5 // for set alpha
                            item.isSelect = false
                            item.itemsSelected = true
                        //    skillsCount--
                        }
                    }
                }
            }
            //noinspection NotifyDataSetChanged
            adapter.notifyDataSetChanged()
       //     if (!getBooleanDataFromPreferences(Constants.SIGN_UP_JOB_OFFER)) {
                val specialCourseIDs = response.employer.job!!.specialCourse
                if (!specialCourseIDs.isNullOrEmpty()) {
                    Utils.getNamesFromIdsString(
                        this,
                        specialCourseIDs,
                        courseList,
                        binding.layoutSpecialCourse.rlSelection,
                        binding.layoutSpecialCourse.tvSelection
                    )
                }
                else {
                    Utils.getNamesFromIdsString(
                        this,
                        "0",
                        courseList,
                        binding.layoutSpecialCourse.rlSelection,
                        binding.layoutSpecialCourse.tvSelection
                    )
                }

                if (response.employer.job!!.educationInfo != null) {
                    val educationIds = response.employer.job!!.educationInfo?.id
                    if (educationIds != null) {
                        Utils.getNamesFromIdsString(
                            this,
                            educationIds.toString(),
                            educationList,
                            binding.layoutEducation.rlSelection,
                            binding.layoutEducation.tvSelection
                        )
                    }
                }
                else {
                    Utils.getNamesFromIdsString(
                        this,
                        "0",
                        educationList,
                        binding.layoutEducation.rlSelection,
                        binding.layoutEducation.tvSelection
                    )
                }

        }
    }

    private fun goToNextScreen() {
        startActivity(Intent(this@Step3ActivityEmployer,
            Step4ActivityEmployer::class.java))
        startAct(this)
    }

    private fun goToNextScreen(request: EmployeeProfileRequest) {
         resultLauncher.launch(
            Intent(
                this,
                Step5ActivityEmployer::class.java
            ).withSerialized(Constants.INTENT_KEY_DATA_TWO, request)
        )
        startAct(this)
    }
    var resultLauncher =
        registerForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
            if (result.resultCode == 1001) {
                setResult(result.resultCode)
                finish()
                endAct(this)
            }
            else if (result.resultCode == 1007) {

                val selectedCookingList =
                    result.data?.serializedExtra<ArrayList<RolesResponse>>(Constants.INTENT_KEY_DATA)
                        ?: return@registerForActivityResult

                val selected = selectedCookingList.filter { it.isSelect }

                // Reset previous selections
                cookingList.clear()
                cookingList.addAll(selected)

                cookingIds = selected.joinToString(",") { it.id.toString() }

                val names = selected.joinToString(", ") { it.name }

                binding.layoutCooking.tvSelection.text = names
                binding.layoutNext.tvErrorMain.visibility = View.GONE
                binding.tvErrorCooking.visibility = View.GONE

                Utils.getNamesFromIdsString(
                    this,
                    cookingIds,
                    cookingList,
                    binding.layoutCooking.rlSelection,
                    binding.layoutCooking.tvSelection
                )
            }
            else if (result.resultCode == 1005) {
                if (result.data!!.hasExtra(Constants.INTENT_KEY_DATA_FOUR)) {
                    requestBuilder = result.data!!.serializedExtra<EmployeeProfileRequest>(Constants.INTENT_KEY_DATA_FOUR)!!
                }
            }
        }
}



