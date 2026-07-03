package ai.maidmatch.ui.worker
import dagger.hilt.android.AndroidEntryPoint
import ai.maidmatch.utils.setBackgroundRes

import ai.maidmatch.R
import ai.maidmatch.adapters.RecyclerViewAdapter
import ai.maidmatch.api.request.ProfileRequest
import ai.maidmatch.base.BaseActivity
import ai.maidmatch.databinding.ActivityEndDatePickerBinding
import ai.maidmatch.interfaces.OnItemClickListener
import ai.maidmatch.models.ExperienceItem
import ai.maidmatch.models.MyExtraData
import ai.maidmatch.models.RolesResponse
import ai.maidmatch.`object`.Constants
import ai.maidmatch.`object`.IntentSerializationHelper.serializedExtra
import ai.maidmatch.`object`.IntentSerializationHelper.withSerialized
import ai.maidmatch.ui.dialogs.DialogSelection
import ai.maidmatch.ui.employer.activities.GivesFeedbackActivity
import ai.maidmatch.ui.worker.activities.AddNewExperienceActivity.Companion.isAddNewExp
import ai.maidmatch.ui.worker.activities.EmployedContractUpdateActivity
import ai.maidmatch.utils.DateTimeUtils
import ai.maidmatch.utils.Utils
import ai.maidmatch.viewmodel.ApiViewModel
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
import androidx.constraintlayout.widget.ConstraintLayout
import androidx.core.content.ContextCompat
import androidx.core.graphics.drawable.toDrawable
import androidx.databinding.DataBindingUtil
import androidx.lifecycle.ViewModelProvider
import androidx.recyclerview.widget.LinearLayoutManager
import java.util.Calendar

@AndroidEntryPoint
class ContractEndDateActivity : BaseActivity() , OnItemClickListener<RolesResponse> {

    internal lateinit var binding: ActivityEndDatePickerBinding
    internal var requestBuilder = ProfileRequest()
    private lateinit var viewModel: ApiViewModel
    internal lateinit var datePickerDialog: AlertDialog
    // Exposed for ContractEndDatePicker.kt: a lateinit `this::foo.isInitialized` check can't run from
    // an extension in another file (AN-27).
    internal val isDatePickerDialogInitialized get() = this::datePickerDialog.isInitialized
    internal lateinit var datePickerDialogBuilder: AlertDialog.Builder
    private var requestTagTerminatedOtherReason = 1003
    private var selectedTerminatedOtherReason: RolesResponse? = null
    private lateinit var terminatedOtherReasonList: ArrayList<RolesResponse>
    internal var dateValue = ""
    private lateinit var experienceList: ArrayList<ExperienceItem>
    internal var type = ""
    internal var dobValuePicker = ""
    internal var fromProfile = ""
    private var fromContractStatus = false
    internal var isPastExp = false
    private var fromExperience = false
    private var experienceCount = 0
    internal lateinit var adapter: RecyclerViewAdapter<RolesResponse>
    internal var contractStatus =0
    internal var contractStatusList = mutableListOf<RolesResponse>()
    internal var isActiveContract = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = DataBindingUtil.setContentView(this, R.layout.activity_end_date_picker)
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
        binding.toolBar.ivBack.visibility = View.VISIBLE
        binding.toolBar.tvTitle.visibility = View.GONE
        binding.clickListener = this
        contractStatusList = arrayListOf()
        statusBarColor(R.color.white)
    }
    fun init() {
        experienceList = arrayListOf()
        terminatedOtherReasonList = arrayListOf()
        if (intent.hasExtra(Constants.INTENT_KEY_DATA_SEVEN)) {
            fromContractStatus = intent.getBooleanExtra(Constants.INTENT_KEY_DATA_SEVEN, false)
        }
        if (intent.hasExtra(Constants.INTENT_KEY_DATA_EIGHT)) {
            isPastExp = intent.getBooleanExtra(Constants.INTENT_KEY_DATA_EIGHT, false)
        }
        if (intent.hasExtra(Constants.INTENT_KEY_DATA)) {
            requestBuilder = intent.serializedExtra(Constants.INTENT_KEY_DATA) ?: requestBuilder
        }
        if (intent.hasExtra(Constants.INTENT_KEY_DATA_TWO)) {
            type = intent.getStringExtra(Constants.INTENT_KEY_DATA_TWO) ?: ""
        }
        if (intent.hasExtra(Constants.INTENT_KEY_DATA_THREE)) {
            fromProfile = intent.getStringExtra(Constants.INTENT_KEY_DATA_THREE) ?: ""
        }
        if (intent.hasExtra(Constants.INTENT_KEY_DATA_FOUR)) {
            experienceCount = intent.getIntExtra(Constants.INTENT_KEY_DATA_FOUR, 1)
        }
        if (intent.hasExtra(Constants.INTENT_KEY_DATA_FIVE)) {
            fromExperience = intent.getBooleanExtra(Constants.INTENT_KEY_DATA_FIVE, false)
        }
        if (intent.hasExtra(Constants.INTENT_KEY_DATA_NINE)) {
            experienceList = intent.serializedExtra(Constants.INTENT_KEY_DATA_NINE) ?: arrayListOf()
        }
        if (intent.hasExtra(Constants.INTENT_KEY_DATA_TEN)) {
            isActiveContract = intent.getBooleanExtra(Constants.INTENT_KEY_DATA_TEN, false)
        }
        if(fromContractStatus){
            getContractStatus()
        }
        else{
            binding.edtDate.visibility = View.VISIBLE
            when (type) {
                "Terminated" -> {
                    binding.edtDate.visibility = View.GONE
                    binding.layoutTerminatedOtherReason.linearLayout.visibility = View.VISIBLE
                    binding.textView.text = getString(R.string.please_select_reason)
                    binding.layoutTerminatedOtherReason.linearLayout.setOnClickListener(this)

                    terminatedOtherReasonList.clear()
                    terminatedOtherReasonList = generateTerminatedStatusList()
                    requestBuilder.terminated_reason?.let { id ->
                        val reason = terminatedOtherReasonList.firstOrNull { it.id == id }
                        reason?.let {
                            selectedTerminatedOtherReason = it
                            binding.layoutTerminatedOtherReason.tvSelection.text = it.name
                            binding.layoutTerminatedOtherReason.rlSelection.setBackgroundRes(R.drawable.drawable_border_primary_white_bg)
                        }
                    }
                }
                "Release" -> {
                    binding.textView.text = getString(R.string.early_release_date)
                    val earlyReleaseDate = requestBuilder.earlyReleaseDate
                    if(!earlyReleaseDate.isNullOrEmpty()){
                        dateValue = earlyReleaseDate
                        requestBuilder.earlyReleaseDate = dateValue
                        requestBuilder.exceptReleasedEarly = 1
                        binding.txtErrorDate.visibility = View.GONE
                        binding.edtDate.setBackgroundRes(R.drawable.drawable_border_primary_white_bg)
                    }
                }
                "Contract" -> {
                    binding.textView.text = getString(R.string.contract_end_date)
                    val contractEndDate = requestBuilder.contract_end_date
                    if(!contractEndDate.isNullOrEmpty()){
                        dateValue = contractEndDate
                        requestBuilder.contract_end_date = dateValue
                        requestBuilder.exceptReleasedEarly = 0
                        binding.txtErrorDate.visibility = View.GONE
                        binding.edtDate.setBackgroundRes(R.drawable.drawable_border_primary_white_bg)
                    }
                }
            }
            if(dateValue!="") {
                binding.edtDate.setText(
                    DateTimeUtils.getDateFromUTCString(
                        dateValue,
                        Constants.DATE_FORMAT_yyyy_mm_dd, Constants.DATE_FORMAT_dd_MM_yyyy
                    )
                )
            }
            viewModel = ViewModelProvider(this)[ApiViewModel::class.java]
            observeLoaderAndError(viewModel)
        }
    }

    override fun onClick(view: View?) {
        super.onClick(view)
        when (view?.id) {
            R.id.ivBack -> {
                finish()
            }
            R.id.edtDate -> {
                openDatePickerDialog(binding.edtDate)
            }
            R.id.layoutTerminatedOtherReason -> {
                if (terminatedOtherReasonList.isNotEmpty()) {
                    requestBuilder.terminated_reason?.let { id ->
                        terminatedOtherReasonList.forEach {
                            it.isSelect = it.id == id
                        }
                    }
                    val dialog = DialogSelection(
                        this,
                        requestTagTerminatedOtherReason,
                        terminatedOtherReasonList,
                        getString(R.string.termination_reason)
                    )
                    dialog.show(supportFragmentManager, "")
                }
            }
            R.id.btnNext -> {

                      if(fromContractStatus){
                      when (contractStatus) {
                        0 -> {
                            binding.layoutNext.tvErrorMain.visibility = View.VISIBLE
                            binding.layoutNext.tvErrorMain.text = getString(R.string.please_select_one_of_them)
                            return
                        }
                        1 -> {
                            if(isAddNewExp) {

                                val intent = Intent()
                                intent.withSerialized(Constants.INTENT_KEY_DATA, requestBuilder)
                                setResult(2004, intent)
                                finish()
                            }else {
                                binding.layoutNext.tvErrorMain.visibility = View.GONE
                                requestBuilder.contract_status = contractStatus
                                goToVisaDateScreen()
                            }

                        }
                        5 -> {
                            requestBuilder.contract_status = contractStatus

                                goToEndDateScreen(5)


                        }
                        else -> {
                            binding.layoutNext.tvErrorMain.visibility = View.GONE
                            requestBuilder.contract_status = contractStatus

                            if(isAddNewExp) {

                                val intent = Intent()
                                intent.withSerialized(Constants.INTENT_KEY_DATA, requestBuilder)
                                setResult(2004, intent)
                                finish()
                            }else {
                                if(isActiveContract){
                                    requestBuilder.activeContract = 1
                                    val intent = Intent(this@ContractEndDateActivity, EmployedContractUpdateActivity::class.java).apply {
                                        putExtra(Constants.INTENT_KEY_DATA, contractStatus)
                                        withSerialized(Constants.INTENT_KEY_DATA_TWO, requestBuilder)
                                    }
                                    resultLauncher.launch(intent)
                                }else {
                                    goToEndDateScreen(0)
                                }
                            }

                        }

                    }

                    }
                      else if(type =="Terminated"){

                          if(isAddNewExp) {
                              val intent = Intent()
                              intent.withSerialized(Constants.INTENT_KEY_DATA, requestBuilder)
                              setResult(2004, intent)
                              finish()
                          }else{
                              if(isActiveContract){
                                  requestBuilder.activeContract = 1
                                  val intent = Intent(this@ContractEndDateActivity, EmployedContractUpdateActivity::class.java).apply {
                                      putExtra(Constants.INTENT_KEY_DATA, requestBuilder.contract_status)
                                      withSerialized(Constants.INTENT_KEY_DATA_TWO, requestBuilder)
                                  }
                                  resultLauncher.launch(intent)
                              }else {
                                  goToEndDateScreen(0)
                              }
                          }
                     }
                    else if (dateValue.isNotEmpty()  ) {
                        when (type) {
                            "Release" -> {
                                requestBuilder.earlyReleaseDate = dateValue
                            }
                            "Contract" -> {
                                requestBuilder.contract_end_date = dateValue
                            }
                        }
                        val visaExpiryDateStr = requestBuilder.visa_expiry_date
                        val earlyReleaseDateStr = requestBuilder.earlyReleaseDate
                        if(!visaExpiryDateStr.isNullOrEmpty() && !earlyReleaseDateStr.isNullOrEmpty()) {
                            val visaExpiryDate =
                                DateTimeUtils.parseDate(visaExpiryDateStr)
                            val earlyReleaseDate =
                                DateTimeUtils.parseDate(earlyReleaseDateStr)
                            if (visaExpiryDate.before(earlyReleaseDate) || visaExpiryDate==earlyReleaseDate) {
                                binding.txtErrorDate.text = buildString {
                                    append(getString(R.string.visa_expiry_date_must_be_after_early_release_date))
                                    append(" ")
                                    append(
                                        DateTimeUtils.getDateFromUTCString(
                                            visaExpiryDateStr,
                                            Constants.DATE_FORMAT_yyyy_mm_dd,
                                            Constants.DATE_FORMAT_dd_MM_yyyy
                                        )
                                    )
                                }
                                binding.txtErrorDate.visibility = View.VISIBLE
                                return
                            }
                        }

                          when (type) {
                              "Contract" -> {
                                  if(isActiveContract){
                                      requestBuilder.activeContract = 1
                                      resultLauncher.launch(
                                          Intent(
                                              this@ContractEndDateActivity,
                                              GivesFeedbackActivity::class.java
                                          ).apply {
                                              withSerialized(Constants.INTENT_KEY_DATA_FIVE, requestBuilder)
                                              putExtra(Constants.INTENT_KEY_DATA_THREE, dateValue)
                                              putExtra(Constants.INTENT_KEY_DATA_TEN, isActiveContract)
                                          }
                                      )
                                      startAct(this)
                                  }else{
                                      val intent = Intent()
                                      intent.withSerialized(Constants.INTENT_KEY_DATA, requestBuilder)
                                      setResult(2004, intent)
                                      finish()
                                  }

                              }
                              "Release" -> {
                                  val profileRequest = ProfileRequest()
                                  profileRequest.contract_status = requestBuilder.contract_status
                                  profileRequest.contract_end_date = requestBuilder.contract_end_date
                                  profileRequest.visa_expiry_date = requestBuilder.visa_expiry_date
                                  profileRequest.exceptReleasedEarly = 1
                                  profileRequest.earlyReleaseDate = dateValue
                                  val intent = Intent()
                                  intent.withSerialized(
                                      Constants.INTENT_KEY_DATA,
                                      if (isActiveContract) requestBuilder else profileRequest
                                  )
                                  setResult(2004, intent)
                                  finish()
                              }
                              else -> {
                                  resultLauncher.launch(
                                      Intent(
                                          this@ContractEndDateActivity,
                                          GivesFeedbackActivity::class.java
                                      ).apply {
                                          withSerialized(Constants.INTENT_KEY_DATA_FIVE, requestBuilder)
                                          putExtra(Constants.INTENT_KEY_DATA_THREE, dateValue)
                                          putExtra(Constants.INTENT_KEY_DATA_TEN, isActiveContract)
                                      }
                                  )
                                  startAct(this)
                              }
                          }
                }
                else {
                    binding.edtDate.setBackgroundRes(R.drawable.drawable_border_red_white_25)
                    binding.txtErrorDate.visibility = View.VISIBLE
                }

            }
        }
    }
    override fun onDialogClick(isOk: Boolean, tag: Int, extraData: MyExtraData) {
        super.onDialogClick(isOk, tag, extraData)
        if (!isOk && extraData.roleModel == null) {
            return
        }
        val roleModel = extraData.roleModel
        if (isOk && tag == requestTagTerminatedOtherReason && roleModel != null) {
            selectedTerminatedOtherReason = roleModel
            binding.layoutTerminatedOtherReason.tvSelection.text = roleModel.name
            Utils.validateSelection(
                terminatedOtherReasonList,
                binding.layoutTerminatedOtherReason.rlSelection,
                binding.txtErrorDate,binding.layoutNext.tvErrorMain,
                false,
                R.drawable.my_bg_solid_white_radius_60_stroke_color_08bbff_stroke_width_1dp,
                R.drawable.drawable_border_red_fafafa_25
            )
        }
        when (tag) {

            requestTagTerminatedOtherReason -> {
                selectedTerminatedOtherReason = roleModel
                roleModel?.let {
                    requestBuilder.terminated_reason = it.id
                    binding.layoutTerminatedOtherReason.tvSelection.text = it.name
                    Utils.validateSelection(
                        terminatedOtherReasonList,
                        binding.layoutTerminatedOtherReason.rlSelection,
                        binding.txtErrorDate,
                        binding.layoutNext.tvErrorMain,
                        false,
                        R.drawable.my_bg_solid_white_radius_60_stroke_color_08bbff_stroke_width_1dp,
                        R.drawable.drawable_border_red_fafafa_25
                    )
                }
            }
        }
    }
    var resultLauncher =
        registerForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
         val data = result.data
         if (result.resultCode == 2004 && data != null) {
             if (data.hasExtra(Constants.INTENT_KEY_DATA)) {
                val profileRequest = data.serializedExtra<ProfileRequest>(Constants.INTENT_KEY_DATA)
                 val intent = Intent()
                 intent.withSerialized(Constants.INTENT_KEY_DATA,profileRequest)
                 setResult(2004, intent)
                 finish()
                 endAct(this@ContractEndDateActivity)
              }
            }
        }

    override fun onItemClick(view: View, `object`: RolesResponse) {
        // Create a local variable to make the code more readable
        val selectedItem = `object`
        when (view.id) {
            R.id.containerMain -> {
                // Deselect any currently selected items
                contractStatusList.forEachIndexed { index, role ->
                    if (role.isSelect) {
                        role.isSelect = false
                        adapter.notifyItemChanged(index)
                    }
                }
                // Find the index of the clicked (selected) item
                val selectedIndex = contractStatusList.indexOf(selectedItem)
                if (selectedIndex != -1) {
                    // Set the selected item's state to true
                    contractStatusList[selectedIndex].isSelect = true
                    contractStatus = contractStatusList[selectedIndex].id
                    requestBuilder.contract_status = contractStatus
                    adapter.notifyItemChanged(selectedIndex)
                }
            }
        }
    }
}
