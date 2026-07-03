package ai.maidmatch.ui.employer.activities
import dagger.hilt.android.AndroidEntryPoint

import ai.maidmatch.R
import ai.maidmatch.adapters.RecyclerViewAdapter
import ai.maidmatch.api.request.JobRequest
import ai.maidmatch.api.response.InternalStatus
import ai.maidmatch.base.BaseActivity
import ai.maidmatch.databinding.ActivityEditJobBinding
import ai.maidmatch.interfaces.OnItemClickListener
import ai.maidmatch.models.BaseModel
import ai.maidmatch.models.FindJobResponseItem
import ai.maidmatch.models.MyExtraData
import ai.maidmatch.models.MyItem
import ai.maidmatch.models.RolesResponse
import ai.maidmatch.models.toSerializable
import ai.maidmatch.`object`.Constants
import ai.maidmatch.`object`.FontManager
import ai.maidmatch.`object`.IntentSerializationHelper.serializedExtra
import ai.maidmatch.`object`.IntentSerializationHelper.withSerialized
import ai.maidmatch.`object`.JsonUtil
import ai.maidmatch.`object`.TAG
import ai.maidmatch.ui.dialogs.DialogMultiSelection
import ai.maidmatch.ui.dialogs.DialogNumberPicker
import ai.maidmatch.ui.dialogs.DialogSelection
import ai.maidmatch.ui.employer.activities.job.AddHouseSizeActivity
import ai.maidmatch.ui.employer.activities.job.HelperStartDateJobActivity
import ai.maidmatch.ui.employer.activities.job.MainDutyActivityEmployer
import ai.maidmatch.ui.employer.activities.job.SalaryJobActivity
import ai.maidmatch.ui.worker.activities.AddAnythingActivity
import ai.maidmatch.ui.worker.activities.MoreSkillsActivity
import ai.maidmatch.utils.DateTimeUtils
import ai.maidmatch.utils.Utils
import ai.maidmatch.utils.observeResource
import ai.maidmatch.viewmodel.ApiViewModel
import ai.maidmatch.viewmodel.UserViewModel
import android.content.Intent
import android.graphics.Color
import android.os.Build
import android.os.Bundle
import android.util.Log
import android.view.Gravity
import android.view.View
import android.view.WindowInsets
import android.view.WindowManager
import android.widget.EditText
import android.widget.ImageView
import android.widget.RelativeLayout
import android.widget.TextView
import androidx.activity.OnBackPressedCallback
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AlertDialog
import androidx.core.content.ContextCompat
import androidx.core.graphics.drawable.toDrawable
import androidx.core.view.isVisible
import androidx.databinding.DataBindingUtil
import androidx.lifecycle.ViewModelProvider
import androidx.recyclerview.widget.LinearLayoutManager
import java.util.Calendar

@AndroidEntryPoint
class EditJobActivity : BaseActivity(), OnItemClickListener<BaseModel> {

    lateinit var binding: ActivityEditJobBinding
    var openDialog = ""
    lateinit var viewModel: ApiViewModel
    lateinit var userModel: UserViewModel
    var request = JobRequest()
    // Dialog handles are `internal` (not private) so the selection-dialog builders extracted into
    // EditJobDialogs.kt (AN-27) can drive them.
    internal lateinit var selectTypeDialog: AlertDialog
    internal lateinit var selectTypeDialogBuilder: AlertDialog.Builder
    internal lateinit var threeOptionDialog: AlertDialog
    internal lateinit var threeOptionDialogBuilder: AlertDialog.Builder
    // A lateinit `.isInitialized` check only compiles inside the declaring class, so expose it for
    // the dialog builders extracted to EditJobDialogs.kt (AN-27).
    internal val isThreeOptionDialogBuilderInitialized get() = this::threeOptionDialogBuilder.isInitialized
    internal val isSelectTypeDialogBuilderInitialized get() = this::selectTypeDialogBuilder.isInitialized
    lateinit var adapterDialog: RecyclerViewAdapter<BaseModel>
    var linearLayoutManagerDialog: LinearLayoutManager? = null
    var languageId = ""

    // `internal` so handleDialogClick (EditJobDialogs.kt) can record the last selection (AN-27).
    internal var lastDistrict = 0
    internal var lastNationality = 0
    // `internal` so handleClick (EditJobClicks.kt) can read/set them on Done (AN-27).
    internal var isReactivate = false
    internal var isCook = false
    internal var fromReactivate: Boolean = false
    // Reference-list fields are `internal` (not private) so the EditJobActivity.getX() builders
    // extracted into EditJobLookupLists.kt (AN-27) can populate them.
    internal lateinit var flexList: ArrayList<RolesResponse>
    lateinit var nationalityList: ArrayList<RolesResponse>
    internal lateinit var empNationalityList: ArrayList<RolesResponse>
    lateinit var languageList: ArrayList<RolesResponse>
    internal lateinit var courseList: ArrayList<RolesResponse>
    internal lateinit var dayOffList: ArrayList<RolesResponse>
    lateinit var list: ArrayList<RolesResponse>
    lateinit var locationList: java.util.ArrayList<RolesResponse>
    internal lateinit var contractStatusList: java.util.ArrayList<RolesResponse>
    internal lateinit var districtList: java.util.ArrayList<RolesResponse>
    lateinit var educationList: ArrayList<RolesResponse>
    internal lateinit var accommodationList: java.util.ArrayList<RolesResponse>
    // Dialog request tags are `internal` so handleDialogClick (EditJobDialogs.kt) can switch on
    // them (AN-27).
    internal var REQUEST_TAG_REASON = 1001
    internal var REQUEST_TAG_SPEAK = 1002
    internal var REQUEST_TAG_NATIONALITY = 1003
    internal var REQUEST_TAG_LOCATION = 1004
    internal var REQUEST_TAG_CONTRACT_STATUS = 1005
    internal var REQUEST_TAG_SPECIAL_COURSE = 1006
    internal var REQUEST_TAG_EMPLOYER_NATIONALITY = 1007
    internal var REQUEST_TAG_EMPLOYER_DISTRICT = 1008
    internal var REQUEST_TAG_HELPER_ACCOMMODATION = 1009
    internal var REQUEST_TAG_DAY_OFF = 1010
    internal var REQUEST_TAG_MIN_EDUCATION = 1012
    internal var asSoonAsPossible = 1
    internal var flexibleStartDate = ""
    internal var jobId: Int = 0
    internal var status: Int = 0
    internal var roleID:Int =0
    internal var responseItem: FindJobResponseItem = FindJobResponseItem()
    // `internal` so handleClick (EditJobClicks.kt) can pass them to the sub-activities (AN-27).
    internal lateinit var mainDuties:ArrayList<RolesResponse>
    internal lateinit var cookingSkills:ArrayList<RolesResponse>
    internal lateinit var otherResponsibilities:ArrayList<RolesResponse>

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = DataBindingUtil.setContentView(this, R.layout.activity_edit_job)
        FontManager.applyLocalizedFont(binding.root,this)
        setUpToolBar()
        init()
        onBackPressedDispatcher.addCallback(this,onBackPressedCallback)
    }
    private val onBackPressedCallback = object : OnBackPressedCallback(true) {
        override fun handleOnBackPressed() {
            finish()
        }
    }
    private fun setUpToolBar() {
        if (intent.hasExtra(Constants.INTENT_KEY_DATA)) {
            jobId = intent.getIntExtra(Constants.INTENT_KEY_DATA, -1)
        }
        if (intent.hasExtra(Constants.INTENT_KEY_DATA_TWO)) {
            fromReactivate = intent.getBooleanExtra(Constants.INTENT_KEY_DATA_TWO, false)
        }
        if (intent.hasExtra(Constants.INTENT_KEY_DATA_THREE)) {
            status = intent.getIntExtra(Constants.INTENT_KEY_DATA_THREE, 0)
        }
        binding.toolBar.tvRight.visibility = View.VISIBLE
        binding.toolBar.tvRight.setOnClickListener(this)
        binding.toolBar.ivBack.visibility = View.VISIBLE

        if(fromReactivate) {
            if (status == 1 || status == 6) {
                binding.toolBar.tvTitle.text = getString(R.string.reactivate_offer)
            }
            else {
                binding.toolBar.tvTitle.text = getString(R.string.extend_offer)
            }
        }else {
            binding.toolBar.tvTitle.text = getString(R.string.edit_job)
        }
        binding.toolBar.tvRight.text = getString(R.string.done)
        statusBarColor(R.color.white)
    }

    private fun init() {
        this.viewModel = ViewModelProvider(this)[ApiViewModel::class.java]
        observeLoaderAndError(viewModel)
        this.userModel = ViewModelProvider(this)[UserViewModel::class.java]
        observeLoaderAndError(userModel)
        flexList = arrayListOf()
        nationalityList = arrayListOf()
        empNationalityList = arrayListOf()
        languageList = arrayListOf()
        courseList = arrayListOf()
        educationList = arrayListOf()
        dayOffList = arrayListOf()
        list = arrayListOf()
        locationList = arrayListOf()
        contractStatusList = arrayListOf()
        districtList = arrayListOf()
        accommodationList = arrayListOf()
        cookingSkills = arrayListOf()
        otherResponsibilities = arrayListOf()
        if (Utils.isNetworkAvailableWithoutMessage(this)) {
            getJobDetails()
        }
    }
    override fun onStart() {
        super.onStart()
        if (binding.txtExpectedDate.text.equals("ASAP")) {
            binding.flexibleRelLay.visibility=View.GONE
            binding.flexibleStDtSep.visibility=View.GONE
        }
    }

    override fun onClick(view: View?) {
        super.onClick(view)
        // Body extracted to EditJobClicks.kt (AN-27).
        handleClick(view)
    }

    // `internal`: called by handleClick (EditJobClicks.kt) on Done (AN-27).
    internal fun apiEditJob(request: JobRequest) {

        viewModel.editJob(isReactivate,jobId, request, this).observeResource(this, onError = {
            onInfo(getString(R.string.you_have_already_added_the_maximum_of_two_jobs))
            processError(it.errorMessage, it.exception, it.statusCode)
        }) {
            if (it.data?.status != null) {
                if (it.data.status!!) {
                    setResult(1001)
                    finish()
                    switchActivity(Intent(this, HomeActivityEmployer::class.java)
                        .putExtra(Constants.INTENT_KEY_DATA_SEVEN, true))
                    endAct(this)
                    finish()

//                            onInfo(
//                                "",
//                                it.data.message!!,
//                                resources.getString(R.string.ok),
//                                this,
//                                REQUEST_TAG_EDIT_SUCCESS
//                            )
                } else {
                    onInfo(it.data.message)
                }
            }
        }
    }

    override fun onItemClick(view: View, `object`: BaseModel) {

    }

    override fun onDialogClick(isOk: Boolean, tag: Int, extraData: MyExtraData) {
        super.onDialogClick(isOk, tag, extraData)
        // Body extracted to EditJobDialogs.kt (AN-27).
        handleDialogClick(isOk, tag, extraData)
    }

    var resultLauncher =
        registerForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
            when (result.resultCode) {
                RESULT_OK -> {
                    if (result.data!!.hasExtra(Constants.INTENT_KEY_DATA)) {

                        request =
                            result.data!!.serializedExtra<JobRequest>(Constants.INTENT_KEY_DATA)!!

                    }
                    asSoonAsPossible = request.asap!!
                    flexibleStartDate = request.startDate!!
                    request.asap = asSoonAsPossible
                    if (asSoonAsPossible==1) {
                        val cal = Calendar.getInstance()
                        cal.timeInMillis = System.currentTimeMillis()
                        request.startDate =  DateTimeUtils.getDate(
                            cal.timeInMillis,
                            Constants.DATE_FORMAT_yyyy_mm_dd
                        )

                        binding.txtExpectedDate.text = resources.getString(R.string.asap)
                        binding.txtFlexibleDate.text = "-"
                        binding.startDateError.visibility = View.GONE
                        binding.txtTitleExpactDate.setTextColor(
                            ContextCompat.getColor(
                                this,
                                R.color._898989
                            )
                        )
                        binding.txtFlexibleDate.isClickable = false
                        binding.txtFlexibleDate.isActivated = false
                        binding.txtFlexibleDate.visibility = View.GONE
                        binding.flexibleRelLay.visibility = View.GONE
                        binding.flexibleStDtSep.visibility = View.GONE
                    }
                    else {
                        fromReactivate = false
                        binding.txtExpectedDate.text = flexibleStartDate

                        binding.viewErrorFlexiDate.visibility = View.GONE
                        binding.txtTitleFlexiDate.setTextColor(
                            ContextCompat.getColor(
                                this,
                                R.color._898989
                            )
                        )
                        binding.txtTitleFlexiDate.setTextColor(
                            ContextCompat.getColor(
                                this,
                                R.color._898989
                            )
                        )
                        binding.txtExpectedDate.setTextColor(
                            ContextCompat.getColor(
                                this,
                                R.color.black
                            )
                        )
                        binding.startDateError.visibility = View.GONE
                        binding.txtTitleExpactDate.setTextColor(
                            ContextCompat.getColor(
                                this,
                                R.color._898989
                            )
                        )
                        binding.txtFlexibleDate.isClickable = true
                        binding.txtFlexibleDate.isActivated = true
                    }
                }
                1003 -> {
                    if (result.data!!.hasExtra(Constants.INTENT_KEY_DATA)) {
                        request.houseSize =
                            result.data!!.getIntExtra(Constants.INTENT_KEY_DATA, 100)
                    }
                    binding.txtHouseSize.text =
                        buildString {
                            append(request.houseSize.toString())
                            append(" ")
                            append(resources.getString(R.string.sq_ft))
                        }
                    binding.viewErrorHouseSize.visibility = View.GONE
                    binding.txtTitleHouseSize.setTextColor(
                        ContextCompat.getColor(
                            this,
                            R.color._898989
                        )
                    )
                }
                1005 -> {
                    if (result.data!!.hasExtra(Constants.INTENT_KEY_DATA)) {
                        val skillList: ArrayList<RolesResponse> = result.data!!.serializedExtra<ArrayList<RolesResponse>>(Constants.INTENT_KEY_DATA) ?: arrayListOf()
                        if (skillList!!.isNotEmpty()) {
                            val list = ArrayList<RolesResponse>()
                            for (item in skillList) {
                                if (item.isSelect) {
                                    list.add(item)
                                }
                            }
                            var isCookFromOtherResp =false
                                isCook = Utils.isCook(list)
                            if (otherResponsibilities.isNotEmpty()){
                                isCookFromOtherResp = Utils.isCook(otherResponsibilities)
                            }else{
                                binding.txtOtherDuty.text = getString(R.string.no_preference_)
                            }
                            if (isCook) {
                                showCooking(View.VISIBLE)
                            }else if(!isCookFromOtherResp){
                                showCooking(View.GONE)
                            }
                            request.skills = Utils.getIdsFromList(list, true)
                            mainDuties = list
                            binding.txtMainDuties.text =
                                Utils.getCommaSeparatedNameNoTitleServer(skillList)
                            request.otherSkills = arrayListOf()

                            otherResponsibilities = arrayListOf()
                        }

                        binding.viewErrorDuty.visibility = View.GONE
                        binding.txtTitleDuty.setTextColor(
                            ContextCompat.getColor(
                                this,
                                R.color._898989
                            )
                        )
                    }
                }
                1006 -> {
                    if (result.data!!.hasExtra(Constants.INTENT_KEY_DATA)) {
                        val skillList: ArrayList<RolesResponse> = result.data!!.serializedExtra<ArrayList<RolesResponse>>(Constants.INTENT_KEY_DATA) ?: arrayListOf()
                        if (skillList!!.isNotEmpty()) {
                            val list = ArrayList<RolesResponse>()
                            for (item in skillList){
                                    if (item.isSelect) {
                                        list.add(item)
                                    }
                            }
                                isCook = Utils.isCook(list)

                                if (isCook) {
                                    showCooking(View.VISIBLE)
                                }

                            for (ids in mainDuties) {
                                for (item in skillList) {
                                    if (ids.id == item.id) {
                                     list.remove(item)
                                    }
                                }
                            }
                            request.otherSkills = Utils.getIdsFromList(list, true)
                            otherResponsibilities = arrayListOf()
                            otherResponsibilities= list
                            if(otherResponsibilities.isNotEmpty()){
                                binding.txtOtherDuty.text =
                                    Utils.getCommaSeparatedName(otherResponsibilities)

                            }else {
                                binding.txtOtherDuty.text = getString(R.string.no_preference_)
                            }
                        } else {
                            request.otherSkills = arrayListOf()
                            binding.txtOtherDuty.text = getString(R.string.no_preference_)
                        }

                        binding.viewErrorResponsblity.visibility = View.GONE
                        binding.txtTitleResponsblity.setTextColor(
                            ContextCompat.getColor(
                                this,
                                R.color._898989
                            )
                        )
                    }
                }
                1007 -> {
                    if (result.data!!.hasExtra(Constants.INTENT_KEY_DATA)) {
                        val cookingSkillList: ArrayList<RolesResponse> = result.data!!.serializedExtra<ArrayList<RolesResponse>>(Constants.INTENT_KEY_DATA) ?: arrayListOf()
                        if (cookingSkillList!!.isNotEmpty()) {
                            val list = ArrayList<RolesResponse>()
                            for (item in cookingSkillList){
                                if(item.isSelect){
                                    list.add(item)
                                }
                            }
                            request.cooking = Utils.getIdsFromList(cookingSkillList, true)
                            cookingSkills = list
                            binding.txtCooking.text =
                                Utils.getCommaSeparatedNameNoTitleServer(cookingSkillList)
                        }

                        binding.viewErrorCooking.visibility = View.GONE
                        binding.txtTitleCooking.setTextColor(
                            ContextCompat.getColor(
                                this,
                                R.color._898989
                            )
                        )
                    }
                }
                1008 -> {
                    val data = result.data
                    if (data != null && data.hasExtra(Constants.INTENT_KEY_DATA)) {
                        val requestExpectedSalary =
                            data.serializedExtra<JobRequest>(Constants.INTENT_KEY_DATA)
                        if (requestExpectedSalary != null) {
                            request.expectedSalary = requestExpectedSalary.expectedSalary
                            when (requestExpectedSalary.expectedSalary) {
                                1 -> {

                                    binding.txtSalary.text =
                                        resources.getString(R.string.to_be_discuss)
                                }

                                2 -> {
                                    request.minSalary = requestExpectedSalary.minSalary
                                    request.maxSalary = requestExpectedSalary.maxSalary

                                    binding.txtSalary.text =
                                        buildString {
                                            append("$")
                                            append(request.minSalary.toString())
                                            append(" - $")
                                            append(request.maxSalary.toString())
                                            append(
                                                resources.getString(
                                                    R.string.HKD_
                                                )
                                            )
                                        }
                                }

                                3 -> {
                                    request.fixedSalary = requestExpectedSalary.fixedSalary
                                    binding.txtSalary.text =
                                        buildString {
                                            append("$")
                                            append(request.fixedSalary.toString())
                                            append(resources.getString(R.string.HKD_))
                                        }
                                }
                            }
                            binding.viewErrorSalary.visibility = View.GONE
                            binding.txtTitleSalary.setTextColor(
                                ContextCompat.getColor(
                                    this,
                                    R.color._898989
                                )
                            )
                        }
                    }

                }
                1009 -> {
                    if (result.data!!.hasExtra(Constants.INTENT_KEY_DATA)) {
                        val text =
                            result.data!!.getStringExtra(Constants.INTENT_KEY_DATA)
                        request.aboutMe = text
                        binding.txtAnything.text = text
                        binding.viewErrorAnything.visibility = View.GONE
                        binding.txtTitleAnything.setTextColor(
                            ContextCompat.getColor(
                                this,
                                R.color._898989
                            )
                        )
                    }
                }
            }
        }

    internal fun showCooking(visibility: Int) {
     binding.cookingLayout.visibility = visibility
     binding.viewdashCooking.visibility = visibility
     binding.txtCooking.text = ""
     cookingSkills.clear()
    }

    private fun getJobDetails() {
        viewModel.getEditJobDetails(this, jobId)
            .observe(this) {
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
                                setProfileData(it.data.dataObject)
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


    internal fun show3StepData(status: Int, textview: TextView) {
        when (status) {
            1 -> {
                textview.text = resources.getString(R.string.yes)
            }
            0 -> {
                textview.text = resources.getString(R.string.no)
            }
            2 -> {
                textview.text = resources.getString(R.string.consider)
            }
        }
    }
}
