package ai.maidmatch.ui.employer.activities
import dagger.hilt.android.AndroidEntryPoint

import ai.maidmatch.R
import ai.maidmatch.api.request.EmployeeProfileRequest
import ai.maidmatch.base.BaseActivity
import ai.maidmatch.databinding.ActivityHelperStartDateBinding
import ai.maidmatch.models.JobItem
import ai.maidmatch.models.LoginResponse
import ai.maidmatch.`object`.Constants
import ai.maidmatch.`object`.FontManager
import ai.maidmatch.`object`.IntentSerializationHelper.serializedExtra
import ai.maidmatch.`object`.IntentSerializationHelper.withSerialized
import ai.maidmatch.ui.main.activities.CalendarActivity
import ai.maidmatch.utils.DateTimeUtils
import ai.maidmatch.utils.Utils
import ai.maidmatch.utils.observeResource
import ai.maidmatch.viewmodel.ApiViewModel
import android.content.Intent
import android.os.Bundle
import android.view.View
import androidx.activity.OnBackPressedCallback
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.content.ContextCompat
import androidx.databinding.DataBindingUtil
import androidx.lifecycle.ViewModelProvider

@AndroidEntryPoint
class HelperStartDateActivity : BaseActivity() {

    private lateinit var binding: ActivityHelperStartDateBinding
    private lateinit var viewModel: ApiViewModel
    private var startDateTimeStamp = 0L
    private var asSoonAsPossible = true
    private var jobId: Int = 0
    private var flexibleStartDateId = -1
    private var apiStartDate=""

    var requestBuilder: EmployeeProfileRequest? = EmployeeProfileRequest()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = DataBindingUtil.setContentView(this, R.layout.activity_helper_start_date)
        FontManager.applyLocalizedFont(binding.root,this)
        setUpToolbar()
        init()
        onBackPressedDispatcher.addCallback(this, onBackPressedCallback)
    }
    private val onBackPressedCallback = object : OnBackPressedCallback(true) {
        override fun handleOnBackPressed() {
                onBackPressEvents()
        }
    }
    private fun onBackPressEvents(){
        if(getBooleanDataFromPreferences(Constants.SIGN_UP_JOB_OFFER)){
            finishAffinity()
        }
        else{
            startActivity(
                Intent(this@HelperStartDateActivity, HomeActivityEmployer::class.java)
                    .putExtra(Constants.INTENT_KEY_DATA_SEVEN, true)
                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK)
            )
            startAct(this@HelperStartDateActivity)
            finish()
        }
    }
    private fun setUpToolbar() {
        binding.toolBar.ivBack.visibility = View.VISIBLE
        statusBarColor(R.color.white)
    }

    private fun init() {
        // Only reset login step during initial signup, not when editing existing job offer
        if (getIntDataFromPreferences(Constants.PREFERENCE_KEY_LOGIN_STEP) < 7) {
            putIntDataInPreferences(Constants.PREFERENCE_KEY_LOGIN_STEP, 0)
        }
        startDateTimeStamp = DateTimeUtils.getTimeStampLong()
        highlightViews(true)
        Utils.setUpNextButton(
            binding.layoutNext.btnNext,
            getString(R.string._continue),
            binding.layoutNext.tvErrorMain,
            getString(R.string.all_fields_required)
        )
        viewModel = ViewModelProvider(this)[ApiViewModel::class.java]
        observeLoaderAndError(viewModel)
        if(getIntDataFromPreferences(Constants.NEW_JOB_OFFER_ID)!=-1) {
            if (Utils.isNetworkAvailableWithoutMessage(this)) {
                getJobOfferInDraft()
            }
        }
    }

    override fun onClick(view: View?) {
        when (view?.id) {
            R.id.cvAsSoon -> {
                highlightViews(true)
                with(binding.cvAsSoon) {
                    strokeColor = ContextCompat.getColor(context, R.color._009AFA)
                    strokeWidth = context.resources.getDimension(R.dimen.card_stroke_selected).toInt()
                }
                binding.tvStartDate.text = ""
                startDateTimeStamp = DateTimeUtils.getTimeStampLong()
            }
            R.id.cvStartDate -> {
                resultLauncher.launch(
                    Intent(this, CalendarActivity::class.java)
                        .putExtra(Constants.INTENT_KEY_DATA, startDateTimeStamp)
                        .putExtra(Constants.INTENT_KEY_DATA_TWO, flexibleStartDateId)
                )
                startAct(this)
            }
            R.id.btnNext -> validateDataAndHitApi()
            R.id.ivBack -> {
                onBackPressEvents()
            }
        }
    }

    private fun validateDataAndHitApi() {
        binding.layoutNext.tvErrorMain.visibility = View.GONE
        if (Utils.isNetworkAvailable(this)) {
            if (getIntDataFromPreferences(Constants.NEW_JOB_OFFER_ID) == -1) {
                apiCreateJob()
            } else {
                jobId = getIntDataFromPreferences(Constants.NEW_JOB_OFFER_ID)
                apiUpdateJob()
            }
        }
    }

    var resultLauncher =
        registerForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
            if (result.resultCode == RESULT_OK) {
                result.data?.let { data ->
                    if (data.hasExtra(Constants.INTENT_KEY_DATA)) {
                        highlightViews(false)
                        startDateTimeStamp = data.getLongExtra(Constants.INTENT_KEY_DATA_TWO, 0L)
                        flexibleStartDateId = data.getIntExtra(Constants.INTENT_KEY_DATA, 0)
                       apiStartDate = DateTimeUtils.getDate(
                           startDateTimeStamp, Constants.DATE_FORMAT_yyyy_mm_dd
                       )
                        binding.tvStartDate.text = DateTimeUtils.getDate(
                            startDateTimeStamp, Constants.DATE_FORMAT_dd_MM_yyyy
                        )
                    } else if (result.resultCode == 1005 && data.hasExtra(Constants.INTENT_KEY_DATA)) {
                        requestBuilder = intent.serializedExtra<EmployeeProfileRequest>(Constants.INTENT_KEY_DATA)

                    }
                }
            }
        }

    private fun highlightViews(isInstant: Boolean) {
        asSoonAsPossible = isInstant
        if (asSoonAsPossible) {
            with(binding) {
                cvAsSoon.apply {
                    strokeColor = ContextCompat.getColor(context, R.color._009AFA)
                    strokeWidth = resources.getDimension(R.dimen.card_stroke_selected).toInt()
                }
                cvStartDate.apply {
                    strokeColor = ContextCompat.getColor(context, R.color._EAEAEA)
                    strokeWidth = resources.getDimension(R.dimen.card_stroke_unselected).toInt()
                }
                tvAsSoonAsPossible.setTextColor(ContextCompat.getColor(this@HelperStartDateActivity, R.color.black))
                tvStartDateTitle.setTextColor(ContextCompat.getColor(this@HelperStartDateActivity, R.color._898989))
            }
        } else {
            with(binding) {
                cvAsSoon.apply {
                    strokeColor = ContextCompat.getColor(context, R.color._EAEAEA)
                    strokeWidth = resources.getDimension(R.dimen.card_stroke_unselected).toInt()
                }
                cvStartDate.apply {
                    strokeColor = ContextCompat.getColor(context, R.color._009AFA)
                    strokeWidth = resources.getDimension(R.dimen.card_stroke_selected).toInt()
                }
                tvAsSoonAsPossible.setTextColor(ContextCompat.getColor(this@HelperStartDateActivity, R.color._898989))
                tvStartDateTitle.setTextColor(ContextCompat.getColor(this@HelperStartDateActivity, R.color.black))
            }
        }
    }

    private fun getJobOfferInDraft() {
        viewModel.getEmployerProfileData(this@HelperStartDateActivity).observeResource(this) {
                    it.data?.let { data ->
                        if (data.status == true) {
                            setProfileData(data.dataObject)
                        } else {
                            onInfo(data.message!!)
                        }
                    }
        }
    }

    private fun setProfileData(response: LoginResponse?) {
        response?.job?.let { job ->
            if (getIntDataFromPreferences(Constants.PREFERENCE_KEY_LOGIN_STEP) < 7) {
                putIntDataInPreferences(Constants.PREFERENCE_KEY_LOGIN_STEP, 0)
            }
            if(response.employer?.officeLocation == 0){
                putBooleanDataInPreferences(Constants.SIGN_UP_JOB_OFFER, true)
            }
            if (job.asap == 0) {
                highlightViews(false)
                flexibleStartDateId = response.flexibleStartDateInfo!!.id!!
                binding.tvStartDate.text =
                    DateTimeUtils.getDateFromUTCString(
                        job.startDate.toString(),Constants.DATE_FORMAT_yyyy_mm_dd, Constants.DATE_FORMAT_dd_MM_yyyy
                    )
            } else if (job.asap == 1) {
                highlightViews(true)
                binding.tvStartDate.text = ""
            }
        }
    }

    private fun apiCreateJob() {
        viewModel.createJob(asSoonAsPossible, apiStartDate, flexibleStartDateId, this)
            .observeResource(this) {
                        it.data?.let { data ->
                            if (data.status == true) {
                                goToNextScreen(data.dataObject)
                            } else {
                                onInfo(data.message)
                            }
                        }
            }
    }

    private fun apiUpdateJob() {
        viewModel.updateJob(asSoonAsPossible, apiStartDate, flexibleStartDateId, this, jobId)
            .observeResource(this) {
                        it.data?.let { data ->
                            if (data.status == true) {
                                goToNextScreen(data.dataObject)
                            } else {
                                onInfo(data.message)
                            }
                        }
            }
    }

    private fun goToNextScreen(response: JobItem?) {
        response?.let {
            putIntDataInPreferences(Constants.NEW_JOB_OFFER_ID, it.id)
            if (getIntDataFromPreferences(Constants.PREFERENCE_KEY_LOGIN_STEP) < 7) {
                putIntDataInPreferences(Constants.PREFERENCE_KEY_LOGIN_STEP, 0)
            }
            startActivity(
                Intent(this@HelperStartDateActivity, Step1ActivityEmployer::class.java)
                    .putExtra(Constants.INTENT_KEY_DATA, it.id)
                    .withSerialized(Constants.INTENT_KEY_DATA_TWO, requestBuilder)
            )
            startAct(this)
        }
    }
}
