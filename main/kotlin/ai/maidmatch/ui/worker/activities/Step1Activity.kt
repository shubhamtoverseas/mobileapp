package ai.maidmatch.ui.worker.activities
import dagger.hilt.android.AndroidEntryPoint
import ai.maidmatch.utils.setBackgroundRes
 
 
import ai.maidmatch.R
import ai.maidmatch.adapters.RecyclerViewAdapter
import ai.maidmatch.api.request.ProfileRequest
import ai.maidmatch.api.request.RequestBuilder
import ai.maidmatch.base.BaseActivity
import ai.maidmatch.databinding.ActivityStep1Binding
import ai.maidmatch.enums.Nationality
import ai.maidmatch.interfaces.OnItemClickListener
import ai.maidmatch.models.BaseModel
import ai.maidmatch.models.ExperienceItem
import ai.maidmatch.models.LoginResponse
import ai.maidmatch.models.RolesResponse
import ai.maidmatch.models.WorkerItem
import ai.maidmatch.`object`.Constants
import ai.maidmatch.`object`.FontManager
import ai.maidmatch.`object`.IntentSerializationHelper.serializedExtra
import ai.maidmatch.`object`.IntentSerializationHelper.withSerialized
import ai.maidmatch.ui.worker.ContractEndDateActivity
import ai.maidmatch.ui.worker.activities.AddNewExperienceActivity.Companion.isAddNewExp
import ai.maidmatch.utils.DateTimeUtils
import ai.maidmatch.utils.DutySelectionState
import ai.maidmatch.utils.Utils
import ai.maidmatch.utils.observeResource
import ai.maidmatch.viewmodel.ApiViewModel
import ai.maidmatch.viewmodel.UserViewModel
import android.content.Intent
import android.graphics.Color
import android.os.Bundle
import android.view.View
import android.view.WindowManager
import android.widget.DatePicker
import android.widget.ImageView
import android.widget.RelativeLayout
import android.widget.TextView
import androidx.activity.OnBackPressedCallback
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AlertDialog
import androidx.core.content.ContextCompat
import androidx.core.graphics.drawable.toDrawable
import androidx.databinding.DataBindingUtil
import androidx.lifecycle.ViewModelProvider
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import java.util.Calendar

@AndroidEntryPoint
class Step1Activity : BaseActivity(), OnItemClickListener<BaseModel> {
    lateinit var binding: ActivityStep1Binding
    lateinit var userModel: UserViewModel
    lateinit var viewModel: ApiViewModel

    var request = RequestBuilder()
    internal lateinit var childAgeDialog: AlertDialog
    internal lateinit var childAgeDialogBuilder: AlertDialog.Builder
    // Exposed for Step1Dialogs.kt: a lateinit `this::foo.isInitialized` check can't run from an
    // extension in another file (AN-27).
    internal val isChildAgeDialogBuilderInitialized get() = this::childAgeDialogBuilder.isInitialized
    lateinit var adapterDialog: RecyclerViewAdapter<BaseModel>
    var linearLayoutManagerDialog: LinearLayoutManager? = null
    internal var helper = 0
    internal var driver = 1
    private var lastReason = 0
    internal var dobValue = ""
    internal var earliestStartDate = ""
    internal var nationalityId = 0

    internal var genderId = -1
    internal var genderPosition = 0
    private var selectedRole = 1

    private var contractStatusList = mutableListOf<RolesResponse>()
    internal var requestBuilder = ProfileRequest()
    internal var visaExpiryDate = ""
    internal var mEarlyReleaseDate = ""
    internal var terminatedReason = 0
    internal var mExceptReleasedEarly = 0
    internal var contractStatusId = 0

    internal var apiEndDate = ""

    var nationalityList = ArrayList<RolesResponse>()
    var openDialog = ""
    var workerItem = WorkerItem()
    var currentContract = ExperienceItem()
    internal lateinit var genderList: ArrayList<RolesResponse>

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = DataBindingUtil.setContentView(this, R.layout.activity_step1)
        FontManager.applyLocalizedFont(binding.root,this)
        setUpToolbar()
        init()
        onBackPressedDispatcher.addCallback(this,onBackPressedCallback)
    }

    private fun setUpToolbar() {
        binding.toolBar.tvTitle.text = getString(R.string.step_1_of_5)
        binding.toolBar.ivBack.visibility = View.VISIBLE
        binding.clickListener = this
        statusBarColor(R.color.white)
    }

    private fun init() {

        genderList = arrayListOf()
        contractStatusList = arrayListOf()
        putIntDataInPreferences(Constants.PREFERENCE_KEY_LOGIN_STEP, 1)
        binding.toolBar.ivRightStep.setBackgroundRes(R.drawable.ic_step_1)
        binding.toolBar.ivRightStep.visibility = View.VISIBLE
        setToolBarTitleCenter( binding.toolBar.tvTitle)
        userModel = ViewModelProvider(this)[UserViewModel::class.java]
        observeLoaderAndError(userModel)
        viewModel = ViewModelProvider(this)[ApiViewModel::class.java]
        observeLoaderAndError(viewModel)
        getGender()
        if(isLocalWorker()){
            binding.txtContractStatus.visibility = View.VISIBLE
            binding.txtContract.visibility = View.VISIBLE
        }else{
            binding.earliestStartDateTitle.visibility = View.VISIBLE
            binding.earliestStartDateValue.visibility = View.VISIBLE
        }
    }

    override fun onClick(view: View?) {
        super.onClick(view)
        when (view?.id) {
            R.id.txtDob -> {
               openDatePickerDialog(binding.txtDob, binding.txtErrorDob)
            }
            R.id.earliestStartDateValue -> {
                openDatePickerEarliestStartDateDialog(binding.earliestStartDateValue, binding.txtEarliestStartDateError)
            }
            R.id.ivBack -> {
                startActivity(Intent(this@Step1Activity, BasicInfoActivity::class.java))
                endAct(this)
                finish()
            }
            R.id.txtOldestChild -> {
                if (genderList.isNotEmpty()) {
                    openDialog = "Gender"
                    childAgeDialog(
                        resources.getString(R.string.gender),
                        genderList
                    )
                }
            }
            R.id.helperLayout -> {
                DutySelectionState.reset()
                HouseholdChoresActivity.isFirstTimeHouseholdLoad = true
                selectRole(helper)
            }
            R.id.driverlayout -> {
                DutySelectionState.reset()
                HouseholdChoresActivity.isFirstTimeHouseholdLoad = true
                selectRole(driver)
            }
            R.id.txtContractStatus -> {
                isAddNewExp = false
                resultLauncher.launch(
                    Intent(
                        this@Step1Activity,
                        ContractEndDateActivity::class.java
                    ).apply {
                        putExtra(Constants.INTENT_KEY_DATA_EIGHT, false)
                        putExtra(Constants.INTENT_KEY_DATA_SEVEN, true)
                        withSerialized(Constants.INTENT_KEY_DATA, requestBuilder)
                    }
                )
                startAct(this)
            }
            R.id.btnNext -> {
                if (Utils.isNetworkAvailableWithoutMessage(this)) {
                   if(checkBasicFields()){
                       if (dobValue.isNotEmpty() && isLocalWorker() && contractStatusId != 0) {
                           updateStep1Info()
                       } else if (dobValue.isNotEmpty() ) {
                           updateStep1Info()
                       }
                   }
                } else {
                    internetDialogShow()
                }
            }
        }




    }


    var resultLauncher =
        registerForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
            if(result.resultCode == 2004){
                if (result.data!!.hasExtra(Constants.INTENT_KEY_DATA)) {
                    val profileRequest =   result.data!!.serializedExtra<ProfileRequest>(Constants.INTENT_KEY_DATA)!!

                    if(profileRequest.contract_end_date!=null){
                        apiEndDate = profileRequest.contract_end_date!!
                        requestBuilder.contract_end_date = profileRequest.contract_end_date
                    }
                    if(profileRequest.visa_expiry_date!=null){
                        visaExpiryDate = profileRequest.visa_expiry_date!!
                        requestBuilder.visa_expiry_date = profileRequest.visa_expiry_date
                    }
                    if(profileRequest.exceptReleasedEarly == 1 && profileRequest.earlyReleaseDate!=null){
                        mEarlyReleaseDate = profileRequest.earlyReleaseDate!!
                        mExceptReleasedEarly = 1
                        requestBuilder.earlyReleaseDate = profileRequest.earlyReleaseDate
                        requestBuilder.exceptReleasedEarly = 1
                    } else {
                        mEarlyReleaseDate = ""
                        mExceptReleasedEarly = 0
                        requestBuilder.earlyReleaseDate = null
                        requestBuilder.exceptReleasedEarly = 0
                    }
                    if(profileRequest.terminated_reason!=null){
                        terminatedReason = profileRequest.terminated_reason!!
                        requestBuilder.terminated_reason = profileRequest.terminated_reason
                    }
                    if(profileRequest.contract_end_date!=null) {
                        apiEndDate = profileRequest.contract_end_date!!
                    }
                    if(profileRequest.contract_status!=null) {
                        requestBuilder.contract_status = profileRequest.contract_status
                        loadContractStatus(profileRequest.contract_status!!)
                    }
                }
        }
    }

    private fun loadContractStatus(contractStatus:Int) {
        for(role in contractStatusList) {
            role.isSelect = role.id == contractStatus
            if (role.isSelect) {
                lastReason = contractStatusList.indexOf(role)
            }
        }
        if (contractStatusList[lastReason].name.contains("|")) {
            binding.txtContractStatus.text = contractStatusList[lastReason].name
        } else {
            binding.txtContractStatus.text = contractStatusList[lastReason].name
        }

        contractStatusId = contractStatus
        binding.txtContractStatus.setBackgroundRes(R.drawable.drawable_border_primary_white_bg)
        binding.txtContractStatus.isClickable = true
        binding.txtContractError.visibility = View.GONE
    }
    private val onBackPressedCallback = object : OnBackPressedCallback(true) {
        override fun handleOnBackPressed() {
            startActivity(Intent(this@Step1Activity, BasicInfoActivity::class.java))
            endAct(this@Step1Activity)
            finish()
        }
    }
    internal fun selectRole(role: Int) {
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
        }
    }

    private fun checkBasicFields():Boolean {
        var isValidated = true
        if (isLocalWorker()) {
            if (contractStatusId == 0) {
                binding.txtContractError.visibility = View.VISIBLE
                binding.txtContractStatus.setBackgroundRes(R.drawable.drawable_border_red_white_25)
                scrollToPosition(binding.txtContract, binding.scrollView)
                 isValidated = false
            }
        }else {
            if (earliestStartDate.isEmpty()) {
                binding.txtEarliestStartDateError.visibility = View.VISIBLE
                //     binding.layoutNext.tvErrorMain.visibility = View.VISIBLE
                binding.txtEarliestStartDateError.text = resources.getString(R.string.please_select_earliest_date)
                //   binding.layoutNext.tvErrorMain.text = resources.getString(R.string.all_fields_required)
                binding.earliestStartDateValue.setBackgroundRes(R.drawable.drawable_border_red_white_25)
                scrollToPosition(binding.earliestStartDateTitle, binding.scrollView)
                isValidated = false
            }
        }
        if (dobValue.isEmpty()) {
            binding.txtErrorDob.visibility = View.VISIBLE
       //     binding.layoutNext.tvErrorMain.visibility = View.VISIBLE
            binding.txtErrorDob.text = resources.getString(R.string.please_select_dob)
         //   binding.layoutNext.tvErrorMain.text = resources.getString(R.string.all_fields_required)
            binding.txtDob.setBackgroundRes(R.drawable.drawable_border_red_white_25)
            scrollToPosition(binding.txtDate, binding.scrollView)
            isValidated = false
        }
        if (genderId < 0) {
            binding.txtErrorChild.visibility = View.VISIBLE
          //  binding.layoutNext.tvErrorMain.visibility = View.VISIBLE
            binding.txtOldestChild.setBackgroundRes(R.drawable.drawable_border_red_white_25)
            scrollToPosition(binding.txtGender, binding.scrollView)
            isValidated = false
        }
    return isValidated
}



    private fun getGender() {
        genderList.clear()
        genderList.addAll(
            listOf(
                RolesResponse().apply {
                    id = 1
                    name = getString(R.string.female)
                },
                RolesResponse().apply {
                    id = 2
                    name = getString(R.string.male)
                }
            )
        )
        if(isLocalWorker()) {
            contractStatusList.clear()
            contractStatusList = generateContractStatusList(false)
        }
        if (Utils.isNetworkAvailableWithoutMessage(this)) {
            getProfile()
        }
    }

    private fun getProfile() {
        viewModel.getProfileData(this@Step1Activity)
            .observeResource(this) {
                if (it.data?.status != null) {
                    if (it.data.status!!) {
                        if (it.data.dataObject?.worker?.gender != null && it.data.dataObject?.worker!!.gender == 0) {
                            it.data.dataObject?.worker!!.gender = 1
                        }
                        setProfileData(it.data.dataObject)
                    } else {
                        onInfo(it.data.message!!)
                    }
                }
            }
    }
    private fun updateStep1Info() {
        val requestBuilder = ProfileRequest()
        requestBuilder.step = 2
        requestBuilder.role = selectedRole
        requestBuilder.date_of_birth = dobValue
        requestBuilder.gender = genderId
        if(isLocalWorker()) {
            requestBuilder.contract_status = contractStatusId
            if (contractStatusId == 1) {
                requestBuilder.visa_expiry_date = visaExpiryDate
                if (mExceptReleasedEarly == 1) {
                    requestBuilder.earlyReleaseDate = mEarlyReleaseDate
                    requestBuilder.exceptReleasedEarly = mExceptReleasedEarly
                }else{
                    requestBuilder.exceptReleasedEarly = 0
                }
            } else if (contractStatusId == 5) {
                requestBuilder.terminated_reason = terminatedReason
            }
            if (apiEndDate != "") {
                requestBuilder.contract_end_date = apiEndDate
            }
        }
        else{
            requestBuilder.earliest_can_start_date = earliestStartDate
        }
        if (Utils.isNetworkAvailableWithoutMessage(this)) {
            apiUpdateStep1(requestBuilder)
        } else {
            internetDialogShow()
        }
    }
    private fun apiUpdateStep1(requestBuilder: ProfileRequest) {
        viewModel.updateProfile(requestBuilder, this).observeResource(this) {
            if (it.data?.status != null) {
                if (it.data.status!!) {
                    goToHomeScreen()
                } else {
                    onInfo(it.data.message)
                }
            }
        }
    }

    private fun goToHomeScreen() {

        startActivity(
            Intent(
                this@Step1Activity,
                Step2Activity::class.java
            )

        )
        startAct(this)
    }

    override fun onItemClick(view: View, `object`: BaseModel) {
        if (`object` is RolesResponse) {
            when (view.id) {
                R.id.containerMain -> {
                    when (openDialog) {
                        "Gender" -> {
                            if (genderPosition != -1) {
                                genderList[genderPosition].isSelect = false
                                adapterDialog.notifyItemChanged(genderPosition)
                            }
                            genderList[genderList.indexOf(`object`)].isSelect = true
                            genderPosition = genderList.indexOf(`object`)
                            adapterDialog.notifyItemChanged(genderPosition)
                            genderId = genderList[genderPosition].id
                            binding.txtOldestChild.text = genderList[genderPosition].name
                            binding.txtOldestChild.setBackgroundRes(R.drawable.drawable_border_primary_white_bg)
                            if (this::childAgeDialogBuilder.isInitialized && childAgeDialog.isShowing) {
                                childAgeDialog.dismiss()
                            }
                        }
                    }
                }
            }
        }


    }
    internal var dobValuePicker = ""

    override fun onResume() {
        super.onResume()
        if (Utils.isNetworkAvailableWithoutMessage(this)) {
            internetDialogDismiss()
        } else {
            internetDialogShow()
        }
    }

}
