package ai.maidmatch.ui.employer.activities
import dagger.hilt.android.AndroidEntryPoint
import ai.maidmatch.utils.setBackgroundRes

import ai.maidmatch.R
import ai.maidmatch.adapters.RecyclerViewAdapter
import ai.maidmatch.api.request.EmployeeProfileRequest
import ai.maidmatch.api.response.InternalStatus
import ai.maidmatch.base.BaseActivity
import ai.maidmatch.databinding.ActivityStep5EmployerBinding
import ai.maidmatch.interfaces.OnItemClickListener
import ai.maidmatch.models.BaseModel
import ai.maidmatch.models.EmployeeItem
import ai.maidmatch.models.JobItem
import ai.maidmatch.models.LoginResponse
import ai.maidmatch.models.MyExtraData
import ai.maidmatch.models.RolesResponse
import ai.maidmatch.`object`.Constants
import ai.maidmatch.`object`.FontManager
import ai.maidmatch.`object`.IntentSerializationHelper.withSerialized
import ai.maidmatch.`object`.JsonUtil
import ai.maidmatch.ui.dialogs.DialogSelection
import ai.maidmatch.utils.Utils
import ai.maidmatch.utils.observeResource
import ai.maidmatch.viewmodel.ApiViewModel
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
import androidx.recyclerview.widget.LinearLayoutManager


@AndroidEntryPoint
class Step5ActivityEmployer : BaseActivity() , OnItemClickListener<BaseModel> {


    private var requestTagDayOff = 1002
    private var requestTagSalary = 1003
    lateinit var binding: ActivityStep5EmployerBinding
    lateinit var viewModel: ApiViewModel
    lateinit var userModel: UserViewModel

    internal lateinit var dayOffList: java.util.ArrayList<RolesResponse>
    internal lateinit var salaryList: java.util.ArrayList<RolesResponse>

    private var selectedModelDayOff: RolesResponse? = null
    internal var selectedModelSalary: RolesResponse? = null
    private var jobId = 0
    private var coworkerStatus = 1
    private var candidateRight = 1
    private var bonus = 1

    private var candidateRightYes = 3
    private var candidateRightNo = 4
    private var candidateRightConsider = 5
    private var bonusYes = 6
    private var bonusNo = 7
    private var bonusConsider = 8

    var yes = 1
    var no = 2
    internal var minSalary: Int = 0
    internal var maxSalary: Int = 0
    internal var fixedSalary: Int = 0
    internal var minSalaryForRole: Int =4990
    internal var maxSalaryForRole: Int = 20000
    private var lastSelect = -1

    lateinit var adapterDialog: RecyclerViewAdapter<BaseModel>
    var linearLayoutManagerDialog: LinearLayoutManager? = null

    var requestBuilder = EmployeeProfileRequest()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = DataBindingUtil.setContentView(this, R.layout.activity_step5_employer)
        FontManager.applyLocalizedFont(binding.root, this)
        setUpToolbar()
        Utils.setUpNextButton(
            binding.layoutNext.btnNext,
            getString(R.string.confirm),
            binding.layoutNext.tvErrorMain,
            getString(R.string.please_fill_all_required_fields)
        )
        binding.layoutNext.btnNext.visibility = View.VISIBLE

        init()

        onBackPressedDispatcher.addCallback(this,onBackPressedCallback)
    }

    private fun setUpToolbar() {
        if(getBooleanDataFromPreferences(Constants.SIGN_UP_JOB_OFFER))
            binding.toolBar.tvTitle.text = getString(R.string.step_5_of_5)
        else
            binding.toolBar.tvTitle.text = getString(R.string.step_4_of_4)

        binding.toolBar.ivBack.visibility = View.VISIBLE
        binding.toolBar.ivRightStep.setBackgroundRes(R.drawable.ic_step_5)
        binding.toolBar.ivRightStep.visibility = View.VISIBLE
        setToolBarTitleCenter( binding.toolBar.tvTitle)
        statusBarColor(R.color.white)
    }

    private fun init() {
     //   val roleID = getIntDataFromPreferences(Constants.PREFERENCE_KEY_HELPER_ROLE)
          // Log.e(TAG, "role id>>"+roleID)

      //  if(roleID == 1){
  //          minSalaryForRole = 4990
//        }else{
//            minSalaryForRole = 8000
//        }

        dayOffList = arrayListOf()
        salaryList = arrayListOf()
        applyClickListener()
        viewModel = ViewModelProvider(this)[ApiViewModel::class.java]
        observeLoaderAndError(viewModel)
        userModel = ViewModelProvider(this)[UserViewModel::class.java]
        observeLoaderAndError(userModel)
        if (Utils.isNetworkAvailableWithoutMessage(this)) {
            getDayOff()
        }
        Utils.focusCardViewColorChange(binding.salaryRangeLayout.layoutSalaryMin.cv,binding.salaryRangeLayout.layoutSalaryMin.et,this)

        Utils.focusCardViewColorChange(binding.salaryRangeLayout.layoutSalaryMax.cv,binding.salaryRangeLayout.layoutSalaryMax.et,this)
        binding.edtAnything.onFocusChangeListener =
            View.OnFocusChangeListener { _, hasFocus ->
                if (hasFocus) {
                    binding.edtAnything.setBackgroundRes(R.drawable.drawable_edit_text_bg)
                }else{
                    binding.edtAnything.setBackgroundRes(R.drawable.drawable_edittext_background)
                }
            }
     //   Utils.focusCardViewColorChange(binding.cvAnything,binding.edtAnything,this)
        binding.edtAnything.addTextChangedListener(object : TextWatcher {
            private var isUpdating = false

            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}

            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {}

            override fun afterTextChanged(s: Editable?) {
                val name = s.toString().trim()
                if (name.isNotEmpty()) {
                    binding.txtErrorMore.visibility = View.GONE
                    binding.layoutNext.tvErrorMain.visibility = View.GONE
                }
                if (!isUpdating) {
                    isUpdating = true
                    s?.let {
                        val originalText = it.toString()
                        val capitalizedText = capitalizeWords(originalText)

                        if (originalText != capitalizedText) {
                            // Update the EditText content without losing cursor position
                            binding.edtAnything.setText(capitalizedText)
                            binding.edtAnything.setSelection(capitalizedText.length)
                        }
                    }
                    isUpdating = false
                }
                val count = s?.length ?: 0
                binding.tvAnythingCounter.text = "$count / 1000"

                if (count == 1000) {
                    binding.tvAnythingCounter.setTextColor(ContextCompat.getColor(this@Step5ActivityEmployer, R.color.red))
                } else {
                    binding.tvAnythingCounter.setTextColor(ContextCompat.getColor(this@Step5ActivityEmployer, R.color.grey))
                }
            }
        })
    }


    private fun applyClickListener() {
       // binding.layoutHelpersAccomodation.linearLayout.setOnClickListener(this)
        binding.layoutDayOff.linearLayout.setOnClickListener(this)
        binding.layoutSalary.linearLayout.setOnClickListener(this)
    }

    override fun onClick(view: View?) {
        super.onClick(view)
        when (view?.id) {
            R.id.ivBack -> {
                if(getBooleanDataFromPreferences(Constants.SIGN_UP_JOB_OFFER)) {
                    startActivity(
                        Intent(
                            this@Step5ActivityEmployer,
                            Step4ActivityEmployer::class.java
                        )
                    )
                    endAct(this@Step5ActivityEmployer)
                    finish()
                }else{
                    startActivity(
                        Intent(
                            this@Step5ActivityEmployer,
                            Step3ActivityEmployer::class.java
                        )
                    )
                    endAct(this@Step5ActivityEmployer)
                    finish()
                }
            }
            R.id.txtSalary -> {
                switchActivity(
                    Intent(this@Step5ActivityEmployer, ExpectedSalaryActivity::class.java)
                )
            }

            R.id.layoutDayOff -> {
                if (dayOffList.isNotEmpty()) {
                    val dialog = DialogSelection(
                        this,
                        requestTagDayOff,
                        dayOffList,
                        getString(R.string.day_off)
                    )
                    dialog.show(supportFragmentManager, "")

                }
            }
            R.id.layoutSalary -> {
                if (salaryList.isNotEmpty()) {
              //      salaryOfferingDialog("Salary Offering", salaryList, binding.layoutSalary.tvSelection)
                    val dialog = DialogSelection(
                        this,
                        requestTagSalary,
                        salaryList,
                        getString(R.string.expected_salary)
                    )
                    dialog.show(supportFragmentManager, "")

                }
            }
            R.id.tvExperienceYes -> {
                coworkerStatus = 1
                select(yes)

            }
            R.id.tvExperienceNo -> {
                coworkerStatus = 2
                select(no)

            }
            R.id.txtCandidateYes -> {
                candidateRight = 1
                select(candidateRightYes)

            }
            R.id.txtCandidateNo -> {
                candidateRight = 0
                select(candidateRightNo)

            }
            R.id.txtCandidateConsider -> {
                candidateRight = 2
                select(candidateRightConsider)

            }
            R.id.txtBonusYes -> {
                bonus = 1
                select(bonusYes)

            }
            R.id.txtBonusNo -> {
                bonus = 0
                select(bonusNo)

            }
            R.id.txtBonusConsider -> {
                bonus = 2
                select(bonusConsider)

            }
            R.id.btnNext -> {
                if(checkBasicFields()){
                    binding.layoutNext.tvErrorMain.visibility = View.GONE
                    requestBuilder.step = 6
                    requestBuilder.dayOff = selectedModelDayOff!!.id
                    requestBuilder.coworkerStatus = coworkerStatus
                    requestBuilder.higherSalary = candidateRight
                    requestBuilder.salaryBonus = bonus
                    requestBuilder.expectedSalary = selectedModelSalary!!.id
                    requestBuilder.detailedDescription=binding.edtAnything.text.toString()
                    apiUpdateStep5(requestBuilder)
                }
            }
        }
    }

    private val onBackPressedCallback = object : OnBackPressedCallback(true) {
        override fun handleOnBackPressed() {

            if(getBooleanDataFromPreferences(Constants.SIGN_UP_JOB_OFFER)) {
                startActivity(
                    Intent(
                        this@Step5ActivityEmployer,
                        Step4ActivityEmployer::class.java
                    )
                )
                endAct(this@Step5ActivityEmployer)
                finish()
            }else{
                startActivity(
                    Intent(
                        this@Step5ActivityEmployer,
                        Step3ActivityEmployer::class.java
                    )
                )
                endAct(this@Step5ActivityEmployer)
                finish()
            }
        }
    }

    override fun onDialogClick(isOk: Boolean, tag: Int, extraData: MyExtraData) {
        super.onDialogClick(isOk, tag, extraData)
            if (isOk && tag == requestTagDayOff && extraData.roleModel != null) {
            selectedModelDayOff = extraData.roleModel
            binding.layoutDayOff.tvSelection.text = selectedModelDayOff!!.name
            Utils.validateSelection(
                dayOffList,
                binding.layoutDayOff.rlSelection,
                binding.tvErrorDayOff,
                binding.layoutNext.tvErrorMain,
                false,
                R.drawable.my_bg_solid_white_radius_60_stroke_color_08bbff_stroke_width_1dp,
                R.drawable.drawable_border_red_fafafa_25
            )
        } else if (isOk && requestTagSalary == tag && extraData.roleModel != null) {
                selectedModelSalary = extraData.roleModel
            Utils.validateSelection(
                salaryList,
                binding.layoutSalary.rlSelection,
                binding.tvErrorSalary,
                binding.layoutNext.tvErrorMain,
                false,
                R.drawable.my_bg_solid_white_radius_60_stroke_color_08bbff_stroke_width_1dp,
                R.drawable.drawable_border_red_fafafa_25
            )
            when (selectedModelSalary!!.id) {

                1 -> {
                    binding.tvErrorSalary.visibility = View.GONE
                    binding.salaryRangeLayout.llSalaryRange.visibility = View.GONE
                    binding.layoutSalary.tvSelection.text = selectedModelSalary!!.name
                }
                2 -> {
                    rangeSalaryLayout()
                }
                3 -> {
                    fixedSalaryLayout()
                }
            }
        }
    }

    internal fun setProfileData(response: LoginResponse?) {
        if (response?.employer?.job != null) {
            putIntDataInPreferences(
                Constants.PREFERENCE_KEY_LOGIN_STEP, 5
            )
            jobId = response.employer.job!!.id!!
            if(response.employer.officeLocation == 0){
                putBooleanDataInPreferences(Constants.SIGN_UP_JOB_OFFER, true)
            }
            putIntDataInPreferences(Constants.NEW_JOB_OFFER_ID, jobId)
        }
    }
    private fun apiUpdateStep5(requestBuilder: EmployeeProfileRequest) {
        requestBuilder.allFields =1
      //  jobId = getIntDataFromPreferences(Constants.NEW_JOB_OFFER_ID)
        viewModel.addUpdateEmployerJob(requestBuilder, this, jobId).observeResource(this) {
            if (it.data?.status != null) {
                if (it.data.status!!) {
                    if(getBooleanDataFromPreferences(Constants.SIGN_UP_JOB_OFFER)){
                        val employerItem = it.data.dataObject!!.employerForStaffItem
                        if(employerItem!=null){
                            val officeLocation = employerItem.officeLocation
                            if (officeLocation != null) {
                                if(officeLocation>0){
                                    putIntDataInPreferences(Constants.PREFERENCE_KEY_LOGIN_STEP, 7)

                                    putBooleanDataInPreferences(Constants.SIGN_UP_JOB_OFFER, false)
                                    putBooleanDataInPreferences(Constants.PREFERENCE_KEY_USER_IS_INTRO_MATCHED, true)

                                    employerItem.id?.let {
                                        putIntDataInPreferences(Constants.PREFERENCE_KEY_USER_ID, it)
                                    }

                                    putStringDataInPreferences(
                                        Constants.PREFERENCE_KEY_USER_DATA,
                                        JsonUtil.instance.encodeToString(employerItem)
                                    )

                                    startActivity(
                                        Intent(this, HomeActivityEmployer::class.java)
                                            .putExtra(Constants.INTENT_KEY_DATA, true)
                                            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK)
                                    )

                                    startAct(this)
                                    finish()
                                }else{
                                    goToNextScreen()
                                }
                            }
                            else{
                                goToNextScreen()
                            }
                        }

                    }else {
                        goToNextScreen(it.data.dataObject)
                    }
                } else {
                    onInfo(it.data.message)
                }
            }
        }
    }
    private fun goToNextScreen(response: JobItem?) {
      //  putIntDataInPreferences(Constants.PREFERENCE_KEY_LOGIN_STEP, response!!.step)
        val employer: EmployeeItem = response?.employerForStaffItem!!
        val json = JsonUtil.instance.encodeToString(employer)
        putStringDataInPreferences(Constants.PREFERENCE_KEY_USER_DATA, json)
        if (employer.userId != null) {
            putIntDataInPreferences(Constants.PREFERENCE_KEY_USER_ID, employer.userId)
        }
        Utils.putFirstTimeRun(this, 1)
        Utils.updateSp(this)
        putBooleanDataInPreferences(Constants.PREFERENCE_KEY_FROM_SIGNUP, false)
        startActivity(
            Intent(
                this@Step5ActivityEmployer,
                HomeActivityEmployer::class.java
            ).putExtra(Constants.INTENT_KEY_DATA_SEVEN, true)
        )
        startAct(this)
        finish()
    }
    private fun goToNextScreen() {
            startActivity(
                Intent(
                    this@Step5ActivityEmployer,
                    LastQuestionActivity::class.java
                )
                .withSerialized(Constants.INTENT_KEY_DATA_TWO, requestBuilder)
            )
            startAct(this)

    }

    private fun select(status: Int) {
        when (status) {
            yes -> {
                binding.tvExperienceYes.setTextColor(ContextCompat.getColor(this, R.color.black))
                binding.tvExperienceNo.setTextColor(ContextCompat.getColor(this, R.color._898989))
                binding.tvExperienceYes.setBackgroundResource(R.drawable.drawable_bg_primary_round_20dp)
                binding.tvExperienceNo.setBackgroundResource(0)
            }
            no -> {
                binding.tvExperienceNo.setTextColor(ContextCompat.getColor(this, R.color.black))
                binding.tvExperienceYes.setTextColor(ContextCompat.getColor(this, R.color._898989))
                binding.tvExperienceNo.setBackgroundResource(R.drawable.drawable_bg_primary_round_20dp)
                binding.tvExperienceYes.setBackgroundResource(0)
            }
            candidateRightYes -> {
                binding.txtCandidateYes.setTextColor(ContextCompat.getColor(this, R.color.black))
                binding.txtCandidateNo.setTextColor(ContextCompat.getColor(this, R.color._898989))
                binding.txtCandidateConsider.setTextColor(
                    ContextCompat.getColor(
                        this,
                        R.color._898989
                    )
                )
                binding.txtCandidateYes.setBackgroundResource(R.drawable.drawable_bg_primary_round_20dp)
                binding.txtCandidateNo.setBackgroundResource(0)
                binding.txtCandidateConsider.setBackgroundResource(0)
            }
            candidateRightNo -> {
                binding.txtCandidateNo.setTextColor(ContextCompat.getColor(this, R.color.black))
                binding.txtCandidateYes.setTextColor(ContextCompat.getColor(this, R.color._898989))
                binding.txtCandidateConsider.setTextColor(
                    ContextCompat.getColor(
                        this,
                        R.color._898989
                    )
                )
                binding.txtCandidateNo.setBackgroundResource(R.drawable.drawable_bg_primary_round_20dp)
                binding.txtCandidateYes.setBackgroundResource(0)
                binding.txtCandidateConsider.setBackgroundResource(0)
            }
            candidateRightConsider -> {
                binding.txtCandidateConsider.setTextColor(
                    ContextCompat.getColor(
                        this,
                        R.color.black
                    )
                )
                binding.txtCandidateNo.setTextColor(ContextCompat.getColor(this, R.color._898989))
                binding.txtCandidateYes.setTextColor(ContextCompat.getColor(this, R.color._898989))
                binding.txtCandidateConsider.setBackgroundResource(R.drawable.drawable_bg_primary_round_20dp)
                binding.txtCandidateNo.setBackgroundResource(0)
                binding.txtCandidateYes.setBackgroundResource(0)
            }
            bonusYes -> {
                binding.txtBonusYes.setTextColor(ContextCompat.getColor(this, R.color.black))
                binding.txtBonusNo.setTextColor(ContextCompat.getColor(this, R.color._898989))
                binding.txtBonusConsider.setTextColor(
                    ContextCompat.getColor(
                        this,
                        R.color._898989
                    )
                )
                binding.txtBonusYes.setBackgroundResource(R.drawable.drawable_bg_primary_round_20dp)
                binding.txtBonusNo.setBackgroundResource(0)
                binding.txtBonusConsider.setBackgroundResource(0)
            }
            bonusNo -> {
                binding.txtBonusNo.setTextColor(ContextCompat.getColor(this, R.color.black))
                binding.txtBonusYes.setTextColor(ContextCompat.getColor(this, R.color._898989))
                binding.txtBonusConsider.setTextColor(
                    ContextCompat.getColor(
                        this,
                        R.color._898989
                    )
                )
                binding.txtBonusNo.setBackgroundResource(R.drawable.drawable_bg_primary_round_20dp)
                binding.txtBonusYes.setBackgroundResource(0)
                binding.txtBonusConsider.setBackgroundResource(0)
            }
            bonusConsider -> {
                binding.txtBonusConsider.setTextColor(
                    ContextCompat.getColor(
                        this,
                        R.color.black
                    )
                )
                binding.txtBonusNo.setTextColor(ContextCompat.getColor(this, R.color._898989))
                binding.txtBonusYes.setTextColor(ContextCompat.getColor(this, R.color._898989))
                binding.txtBonusConsider.setBackgroundResource(R.drawable.drawable_bg_primary_round_20dp)
                binding.txtBonusNo.setBackgroundResource(0)
                binding.txtBonusYes.setBackgroundResource(0)
            }
        }
    }

    var resultLauncher =
        registerForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
            when (result.resultCode) {
                1001 -> {

                }
                1005 -> {
                    if (result.data!!.hasExtra(Constants.INTENT_KEY_DATA)) {
                        minSalary = result.data!!.getIntExtra(Constants.INTENT_KEY_DATA, 0)
                    }
                    if (result.data!!.hasExtra(Constants.INTENT_KEY_DATA_TWO)) {
                        maxSalary = result.data!!.getIntExtra(Constants.INTENT_KEY_DATA_TWO, 0)
                    }
                    binding.layoutSalary.tvSelection.text = selectedModelSalary!!.name
                    Utils.validateSelection(
                        salaryList,
                        binding.layoutSalary.rlSelection,
                        binding.tvErrorSalary,
                        binding.layoutNext.tvErrorMain,
                        false,
                        R.drawable.my_bg_solid_white_radius_60_stroke_color_08bbff_stroke_width_1dp,
                        R.drawable.drawable_border_red_fafafa_25
                    )
                }
                1006 -> {
                    if (result.data!!.hasExtra(Constants.INTENT_KEY_DATA)) {
                        fixedSalary = result.data!!.getIntExtra(Constants.INTENT_KEY_DATA, 0)
                        binding.layoutSalary.tvSelection.text = selectedModelSalary!!.name
                        Utils.validateSelection(
                            salaryList,
                            binding.layoutSalary.rlSelection,
                            binding.tvErrorSalary,
                            binding.layoutNext.tvErrorMain,
                            false,
                            R.drawable.my_bg_solid_white_radius_60_stroke_color_08bbff_stroke_width_1dp,
                            R.drawable.drawable_border_red_fafafa_25
                        )
                    }

                }
            }
        }

    override fun onItemClick(view: View, `object`: BaseModel) {
        if (`object` is RolesResponse) {
            when (view.id) {
                R.id.containerMain -> {
                    binding.layoutNext.tvErrorMain.visibility = View.GONE

                    if (lastSelect != -1) {
                        salaryList[lastSelect].isSelect = false
                        adapterDialog.notifyItemChanged(lastSelect)
                    }
                    if(salaryList.contains(`object`)){
                        salaryList[salaryList.indexOf(`object`)].isSelect = true
                        lastSelect = salaryList.indexOf(`object`)
                        adapterDialog.notifyItemChanged(lastSelect)
                    }

                }
            }
        }
    }
}
