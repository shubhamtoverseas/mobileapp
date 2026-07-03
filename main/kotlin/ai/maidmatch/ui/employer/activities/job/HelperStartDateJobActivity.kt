package ai.maidmatch.ui.employer.activities.job
import dagger.hilt.android.AndroidEntryPoint

import ai.maidmatch.R
import ai.maidmatch.api.request.EmployeeProfileRequest
import ai.maidmatch.api.request.JobRequest
import ai.maidmatch.base.BaseActivity
import ai.maidmatch.databinding.ActivityHelperStartDateBinding
import ai.maidmatch.models.MyExtraData
import ai.maidmatch.models.RolesResponse
import ai.maidmatch.viewmodel.ApiViewModel
import ai.maidmatch.ui.main.activities.CalendarActivity
import ai.maidmatch.`object`.Constants
import ai.maidmatch.utils.DateTimeUtils
import ai.maidmatch.`object`.FontManager
import ai.maidmatch.`object`.IntentSerializationHelper.withSerialized
import android.content.Intent
import android.os.Bundle
import android.view.View
import androidx.activity.OnBackPressedCallback
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.content.ContextCompat
import androidx.databinding.DataBindingUtil
import androidx.lifecycle.ViewModelProvider
import kotlinx.serialization.json.Json


@AndroidEntryPoint
class HelperStartDateJobActivity : BaseActivity() {

    lateinit var binding: ActivityHelperStartDateBinding
    private var startDateTimeStamp = 0L
    lateinit var viewModel: ApiViewModel
    private var requestTagReason = 1001
    private var selectedModel: RolesResponse? = null
    private var asSoonAsPossible = 1
    private var fromEditJob = false
    private var flexibleStartDateId = -1
    var jobId: Int = 0
    var requestBuilder: EmployeeProfileRequest? = EmployeeProfileRequest()
    var request: JobRequest? = JobRequest()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = DataBindingUtil.setContentView(this, R.layout.activity_helper_start_date)
        FontManager.applyLocalizedFont(binding.root,this)
        setUpToolbar()
        init()
        onBackPressedDispatcher.addCallback(this,onBackPressedCallback)
    }
    private val onBackPressedCallback = object : OnBackPressedCallback(true) {
        override fun handleOnBackPressed() {
               finish()
        }
    }

    private fun setUpToolbar() {
        binding.toolBar.ivBack.visibility = View.VISIBLE
        statusBarColor(R.color.white)
    }

    private fun init() {
        startDateTimeStamp = DateTimeUtils.getTimeStampLong()
        highlightViews(1)
        viewModel = ViewModelProvider(this)[ApiViewModel::class.java]
        observeLoaderAndError(viewModel)
        if (intent.hasExtra(Constants.INTENT_KEY_DATA)) {
            val requestJson = intent.getStringExtra(Constants.INTENT_KEY_DATA)
            val jsonRaw = Json { ignoreUnknownKeys = true }
             request = requestJson?.let { jsonRaw.decodeFromString<JobRequest>(it) }

        }

        if (intent.hasExtra(Constants.INTENT_KEY_DATA_TWO)) {
            fromEditJob = intent.getBooleanExtra(Constants.INTENT_KEY_DATA_TWO,false)
        }
        if(fromEditJob){
            setProfileData()
        }else{
            selectedModel = RolesResponse()
            selectedModel!!.id = 0
        }
    }

    private fun setProfileData() {
        if(request?.asap != null){
            if(request?.asap==1){
                highlightViews(1)
                isASAP(true)
                binding.cvAsSoon.strokeColor = ContextCompat.getColor(this, R.color._009AFA)
                binding.cvAsSoon.strokeWidth =  binding.cvAsSoon.context.resources.getDimension(R.dimen.card_stroke_selected).toInt()

                binding.tvStartDate.text = getString(R.string.asap)
                startDateTimeStamp = DateTimeUtils.getTimeStampLong()
            }
            else{
                highlightViews(0)
                isASAP(false)
                if(request?.startDate!=null) {
                    startDateTimeStamp = DateTimeUtils.getTimeInMillis(
                        request?.startDate!!,
                        Constants.DATE_FORMAT_yyyy_mm_dd
                    )
                    flexibleStartDateId = request?.flexibleStartDate!!
                    selectedModel = RolesResponse()
                    selectedModel?.id = flexibleStartDateId
                    binding.tvStartDate.text = DateTimeUtils.getDate(
                        startDateTimeStamp,
                        Constants.DATE_FORMAT_dd_MM_yyyy
                    )
                }
            }
        }
    }


    override fun onClick(view: View?) {
        when (view?.id) {
            R.id.cvAsSoon -> {
                highlightViews(1)
                isASAP(true)
                binding.cvAsSoon.strokeColor = ContextCompat.getColor(this, R.color._009AFA)
                binding.tvStartDate.text = getString(R.string.asap)
                startDateTimeStamp = DateTimeUtils.getTimeStampLong()
            }
            R.id.cvStartDate -> {
                resultLauncher.launch(
                    Intent(
                        this,
                        CalendarActivity::class.java).putExtra(Constants.INTENT_KEY_DATA, startDateTimeStamp)
                     .putExtra(Constants.INTENT_KEY_DATA_TWO, flexibleStartDateId)
                )
                startAct(this)
            }
            R.id.btnNext -> {
                validateDataAndHitApi()
            }
            R.id.ivBack -> {
                finish()
            }
        }
    }

    private fun isASAP(isAsap: Boolean) {
        if (isAsap) {
            selectedModel = RolesResponse()
            selectedModel!!.id = 0
        }
    }

    private fun validateDataAndHitApi() {

        if (fromEditJob) {
           request?.asap = asSoonAsPossible
            if(binding.tvStartDate.text.toString() != "") {

                request?.startDate = DateTimeUtils.getDate(
                    startDateTimeStamp,
                    Constants.DATE_FORMAT_yyyy_mm_dd
                )
                request?.flexibleStartDate = selectedModel!!.id

                val resultIntent = Intent().apply {
                    withSerialized(Constants.INTENT_KEY_DATA, request)
                }
                setResult(RESULT_OK, resultIntent)
                finish()
            }else{
                finish()
            }
        }
    }

    var resultLauncher =
        registerForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
            if (result.resultCode == RESULT_OK) {
                if (result.data!!.hasExtra(Constants.INTENT_KEY_DATA)) {
                    highlightViews(0)
                    isASAP(false)
                    startDateTimeStamp =
                        result.data!!.getLongExtra(Constants.INTENT_KEY_DATA_TWO, 0L)
                    flexibleStartDateId = result.data!!.getIntExtra(Constants.INTENT_KEY_DATA, 0)
                    selectedModel = RolesResponse()
                    selectedModel?.id = flexibleStartDateId
                    binding.tvStartDate.text = DateTimeUtils.getDate(
                        startDateTimeStamp,
                        Constants.DATE_FORMAT_dd_MM_yyyy
                    )
                }
            } else if (result.resultCode == 1001) {
                setResult(result.resultCode)
                finish()
                endAct(this)
            } else if (result.resultCode == 1005) {
                val json = result.data?.getStringExtra(Constants.INTENT_KEY_DATA)
                val jsonRaw = Json { ignoreUnknownKeys = true }
                requestBuilder = json?.let { jsonRaw.decodeFromString<EmployeeProfileRequest>(it) }
            }
        }

    private fun highlightViews(isInstant: Int) {
        asSoonAsPossible = isInstant
        if (asSoonAsPossible==1) {
            binding.cvAsSoon.strokeColor = ContextCompat.getColor(this, R.color._009AFA)
            binding.cvStartDate.strokeColor = ContextCompat.getColor(this, R.color._EAEAEA)
            binding.cvAsSoon.strokeWidth = resources.getDimension(
                R.dimen.card_stroke_selected).toInt()
            binding.cvStartDate.strokeWidth = resources.getDimension(
                R.dimen.card_stroke_unselected).toInt()
            binding.tvAsSoonAsPossible.setTextColor(ContextCompat.getColor(this, R.color.black))
            binding.tvStartDateTitle.setTextColor(ContextCompat.getColor(this, R.color._898989))
        } else {
            binding.cvAsSoon.strokeColor = ContextCompat.getColor(this, R.color._EAEAEA)
            binding.cvStartDate.strokeColor = ContextCompat.getColor(this, R.color._009AFA)
            binding.cvStartDate.strokeWidth = resources.getDimension(
                R.dimen.card_stroke_selected).toInt()
            binding.cvAsSoon.strokeWidth = resources.getDimension(
                R.dimen.card_stroke_unselected).toInt()
            binding.tvAsSoonAsPossible.setTextColor(ContextCompat.getColor(this, R.color._898989))
            binding.tvStartDateTitle.setTextColor(ContextCompat.getColor(this, R.color.black))
        }
    }


    override fun onDialogClick(isOk: Boolean, tag: Int, extraData: MyExtraData) {
        super.onDialogClick(isOk, tag, extraData)
        if (tag == requestTagReason && isOk) {
            selectedModel = extraData.roleModel
            //  binding.layoutFlexible.tvSelection.setText(extraData.roleModel!!.name)
        }
    }


}
