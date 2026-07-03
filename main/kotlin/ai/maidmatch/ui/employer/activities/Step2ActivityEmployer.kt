package ai.maidmatch.ui.employer.activities
import dagger.hilt.android.AndroidEntryPoint
import ai.maidmatch.utils.setBackgroundRes

import ai.maidmatch.R
import ai.maidmatch.adapters.RecyclerViewAdapter
import ai.maidmatch.api.request.EmployeeProfileRequest
import ai.maidmatch.base.BaseActivity
import ai.maidmatch.databinding.ActivityStep2EmployerBinding
import ai.maidmatch.interfaces.OnItemClickListener
import ai.maidmatch.models.JobItem
import ai.maidmatch.models.LoginResponse
import ai.maidmatch.models.RolesResponse
import ai.maidmatch.`object`.Constants
import ai.maidmatch.`object`.FontManager
import ai.maidmatch.`object`.IntentSerializationHelper.serializedExtra
import ai.maidmatch.`object`.IntentSerializationHelper.withSerialized
import ai.maidmatch.utils.Utils
import ai.maidmatch.utils.observeResource
import ai.maidmatch.viewmodel.ApiViewModel
import ai.maidmatch.viewmodel.UserViewModel
import android.content.Intent
import android.os.Bundle
import android.view.View
import androidx.activity.OnBackPressedCallback
import androidx.core.content.ContextCompat
import androidx.core.view.isVisible
import androidx.databinding.DataBindingUtil
import androidx.lifecycle.ViewModelProvider
import androidx.recyclerview.widget.GridLayoutManager


@AndroidEntryPoint
class Step2ActivityEmployer : BaseActivity(), OnItemClickListener<RolesResponse> {

    private lateinit var binding: ActivityStep2EmployerBinding
    private lateinit var viewModel: ApiViewModel
    private lateinit var userModel: UserViewModel
    private lateinit var skillList: ArrayList<RolesResponse>
    private lateinit var adapter: RecyclerViewAdapter<RolesResponse>
    private lateinit var cookingList: ArrayList<RolesResponse>
    private var skillsCount = 0
    private var isCook = false
    var jobId = 0
    private var roleID = 0
    var requestBuilder = EmployeeProfileRequest()
    private var isEditJobMainDuties = false
    var request = ArrayList<RolesResponse>()
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = DataBindingUtil.setContentView(this, R.layout.activity_step2_employer)
        FontManager.applyLocalizedFont(binding.root,this)
        setUpToolbar()
        init()
        onBackPressedDispatcher.addCallback(this,onBackPressedCallback)
    }
    private val onBackPressedCallback = object : OnBackPressedCallback(true) {
        override fun handleOnBackPressed() {
            if(isEditJobMainDuties){
                finish()
            }
            else {
                startActivity(
                    Intent(
                        this@Step2ActivityEmployer,
                        Step1ActivityEmployer::class.java
                    )
                )
                endAct(this@Step2ActivityEmployer)
            }
        }
    }
    private fun setUpToolbar() {
        if(getBooleanDataFromPreferences(Constants.SIGN_UP_JOB_OFFER))
            binding.toolBar.tvTitle.text = getString(R.string.step_2_of_5)
        else
            binding.toolBar.tvTitle.text = getString(R.string.step_2_of_4)

        binding.toolBar.ivBack.visibility = View.VISIBLE
        binding.toolBar.ivRightStep.setBackgroundRes(R.drawable.ic_step_2)
        binding.toolBar.ivRightStep.visibility = View.VISIBLE

        statusBarColor(R.color.white)
        binding.layoutNext.btnNext.setBackgroundRes(R.drawable.drawable_button_bg_grey)

    }

    private fun init() {
        if (intent.hasExtra(Constants.INTENT_KEY_DATA)) {
            jobId = intent.getIntExtra(Constants.INTENT_KEY_DATA, 0)
        }
        if (intent.hasExtra(Constants.INTENT_KEY_DATA_FIVE)) {
            roleID = intent.getIntExtra(Constants.INTENT_KEY_DATA_FIVE, 0)
        }
        if (intent.hasExtra(Constants.INTENT_KEY_DATA_FOUR)) {
            request = intent.serializedExtra<ArrayList<RolesResponse>>(Constants.INTENT_KEY_DATA_FOUR) ?: arrayListOf()
        }
        if (intent.hasExtra(Constants.INTENT_KEY_DATA_TWO)) {
            requestBuilder = intent.serializedExtra<EmployeeProfileRequest>(Constants.INTENT_KEY_DATA_TWO)!!
        }
        if (intent.hasExtra(Constants.INTENT_KEY_DATA_THREE)) {
            isEditJobMainDuties = intent.getBooleanExtra(Constants.INTENT_KEY_DATA_THREE, false)
        }
        if (isEditJobMainDuties) {
            binding.toolBar.tvTitle.text = getString(R.string.edit_job)
            binding.textView.text = getString(R.string.main_duties)
            binding.toolBar.ivRightStep.visibility = View.GONE
        }
        if(binding.toolBar.ivRightStep.isVisible) {
            setToolBarTitleCenter(binding.toolBar.tvTitle)
        }
        binding.layoutNext.tvErrorMain.text = resources.getString(R.string.please_select_at_least_3_duties)
        skillList = arrayListOf()
        cookingList = arrayListOf()
        putIntDataInPreferences(Constants.PREFERENCE_KEY_LOGIN_STEP, 2)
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
                if(isEditJobMainDuties){
                finish()
            }else {
                    startActivity(
                        Intent(
                            this@Step2ActivityEmployer,
                            Step1ActivityEmployer::class.java
                        )
                    )
                    endAct(this@Step2ActivityEmployer)
                }
            }
            R.id.btnNext -> {
                if (Utils.isNetworkAvailableWithoutMessage(this)) {
                    if (skillsCount > 0) {

                        binding.layoutNext.tvErrorMain.visibility = View.GONE
                        if (isEditJobMainDuties) {
                                returnToEditJobScreen(skillList)
                        }else{
                            val  requestBuilder1 =EmployeeProfileRequest()
                            requestBuilder1.step = 3
                            requestBuilder1.skills =   Utils.getCommaSeparatedId(skillList)
                            requestBuilder.skills =   Utils.getCommaSeparatedId(skillList)
                            if (Utils.isNetworkAvailableWithoutMessage(this)) {
                                apiUpdateStep3(requestBuilder1)
                            } else {
                                internetDialogShow()
                            }
                        }
                    }
                } else {
                    internetDialogShow()
                }
            }
        }
    }


    private fun getSkills() {
        viewModel.getSkillList(this@Step2ActivityEmployer)
            .observeResource(this) {
                if (it.data?.status != null) {
                    if (it.data.status!!) {
                        skillList.clear()
                        skillList.addAll(it.data.dataObject!!)
                        //noinspection NotifyDataSetChanged
                        adapter.notifyDataSetChanged()
                        if(isEditJobMainDuties) {
                            setEditJobProfileData(request)
                        }else{
                            if (Utils.isNetworkAvailableWithoutMessage(this)) {
                               getJobOfferInDraft()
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
    }

    private fun setUpRecyclerView() {
        adapter = RecyclerViewAdapter(skillList, this, R.layout.item_skills)
        binding.recyclerView.adapter = adapter
        binding.recyclerView.layoutManager = GridLayoutManager(this, 3)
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
        when (view.id) {
            R.id.containerMain -> {
                for (role in skillList) {
                    if (role == `object`) {
                        if (role.isSelect ){
                            if(roleID==2 &&`object`.name ==getString(R.string.driving) ){
                                return
                            }
                            skillsCount--
                            role.isSelect = false
                            if (role.id == 10) {
                                isCook = false
                            }
                            if(skillsCount==2) {
                                for (items in skillList) {
                                    items.itemsSelected = false
                                }
                                //noinspection NotifyDataSetChanged
                                adapter.notifyDataSetChanged()
                            }
                        } else {
                            if(roleID==2 &&`object`.name ==getString(R.string.driving) ){
                                return
                            }
                            if (skillsCount < 3) {
                                skillsCount++
                                if (skillsCount > 2) {
                                    binding.layoutNext.tvErrorMain.visibility = View.GONE
                                }
                                role.isSelect = true
                                if (role.id == 10) {
                                    isCook = true
                                }
                                when (skillsCount) {
                                    2 -> {
                                        for (items in skillList) {
                                            items.itemsSelected = false
                                        }
                                        adapter.notifyDataSetChanged()
                                    }
                                    3 -> {
                                        for (items in skillList) {
                                            items.itemsSelected = !items.isSelect
                                        }
                                        adapter.notifyDataSetChanged()
                                    }
                                    else -> {
                                        for (items in skillList) {
                                            items.itemsSelected = !items.isSelect
                                        }
                                    }
                                }
                            }

                        }

                    }
                }
                adapter.notifyItemChanged(skillList.indexOf(`object`))
                if (skillsCount == 0) {
                    binding.layoutNext.btnNext.setBackgroundRes(R.drawable.drawable_button_bg_grey)
                    binding.layoutNext.btnNext.text =
                        resources.getString(R.string.confirm_main_duties)
                } else {
                    binding.layoutNext.btnNext.setBackgroundRes(R.drawable.drawable_button_bg)
                    binding.layoutNext.btnNext.text =
                        buildString {
                            append(resources.getString(R.string.confirm_))
                            append(skillsCount)
                            append(
                                resources.getString(
                                    R.string._main_duties
                                )
                            )
                        }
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
                    goToNextScreen(it.data.dataObject)
                } else {
                    onInfo(it.data.message)
                }
            }
        }
    }

    private fun  getJobOfferInDraft() {
        viewModel.getEmployerProfileData(this@Step2ActivityEmployer)
            .observeResource(this) {
                if (it.data?.status != null) {
                    if (it.data.status!!) {
                        adapter.notifyDataSetChanged()
                        setProfileData(it.data.dataObject)
                    } else {
                        onInfo(it.data.message!!)
                    }
                }
            }
    }
    private fun applyGreyOutLogic() {

        when (skillsCount) {

            in 0..2 -> {
                skillList.forEach {
                    it.itemsSelected = false
                }
            }

            3 -> {
                skillList.forEach {
                    it.itemsSelected = !it.isSelect
                }
            }

            else -> {
                skillList.forEach {
                    it.itemsSelected = !it.isSelect
                }
            }
        }
    }

    private fun setEditJobProfileData(response: ArrayList<RolesResponse>) {

        skillsCount = 0

        // --- Driving preselect ---
        if (roleID == 2) {
            skillList.find { it.name == getString(R.string.driving) }?.let {
                it.isSelect = true
                skillsCount = 1
            }
        }

        // --- From API ---
        response.forEach { skillItem ->
            skillList.find { it.id == skillItem.id && !it.isSelect }?.let {
                it.isSelect = true
                skillsCount++
            }
        }

        // 🔥 IMPORTANT – same as click flow
        applyGreyOutLogic()

        adapter.notifyDataSetChanged()
        updateButtonUI()
    }


    private fun setProfileData(response: LoginResponse?) {

        val employerJob = response?.employer?.job ?: return

        putIntDataInPreferences(Constants.PREFERENCE_KEY_LOGIN_STEP, 2)
        jobId = employerJob.id ?: return

        if (response.employer.officeLocation == 0) {
            putBooleanDataInPreferences(Constants.SIGN_UP_JOB_OFFER, true)
        }

        putIntDataInPreferences(Constants.NEW_JOB_OFFER_ID, jobId)

        roleID = employerJob.roleId ?: 0
        skillsCount = 0

        // --- Driving preselect ---
        if (roleID == 2) {
            skillList.find { it.name == getString(R.string.driving) }?.let {
                it.isSelect = true
                skillsCount = 1
            }
        }

        // --- From API ---
        employerJob.skill?.forEach { skillItem ->
            skillList.find { it.id == skillItem.id && !it.isSelect }?.let {
                it.isSelect = true
                skillsCount++

                if (it.id == 10) isCook = true
            }
        }

        // 🔥 THIS WAS MISSING
        applyGreyOutLogic()

        adapter.notifyDataSetChanged()
        updateButtonUI()

        binding.layoutNext.btnNext.visibility = View.VISIBLE
    }

    private fun updateButtonUI() {

        val btn = binding.layoutNext.btnNext

        if (skillsCount == 0) {
            btn.setBackgroundRes(R.drawable.drawable_button_bg_grey)

            btn.text = getString(R.string.confirm_main_duties)

        } else {

            btn.setBackgroundRes(R.drawable.drawable_button_bg)

            btn.text = buildString {
                append(getString(R.string.confirm_))
                append(skillsCount)
                append(getString(R.string._main_duties))
            }
        }
    }



    private fun goToNextScreen(response: JobItem?) {
        putIntDataInPreferences(Constants.PREFERENCE_KEY_LOGIN_STEP, 2)
        startActivity(Intent(this@Step2ActivityEmployer,
                 Step3ActivityEmployer::class.java)
                .putExtra(Constants.INTENT_KEY_DATA, response?.id)
                .putExtra(Constants.INTENT_KEY_DATA_THREE, isCook)
                .withSerialized(Constants.INTENT_KEY_DATA_TWO, requestBuilder))
        startAct(this)
    }
    private fun returnToEditJobScreen(skillList: ArrayList<RolesResponse>) {
        val intent = Intent()
        intent.withSerialized(Constants.INTENT_KEY_DATA, skillList)
        setResult(1005, intent)
        finish()
        endAct(this)
    }
}
