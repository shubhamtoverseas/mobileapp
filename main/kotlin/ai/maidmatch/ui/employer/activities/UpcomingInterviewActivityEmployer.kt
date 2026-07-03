package ai.maidmatch.ui.employer.activities
import dagger.hilt.android.AndroidEntryPoint
import ai.maidmatch.utils.setBackgroundRes

import ai.maidmatch.R
import ai.maidmatch.api.request.InterviewRequest
import ai.maidmatch.api.response.InternalStatus
import ai.maidmatch.base.BaseActivity
import ai.maidmatch.databinding.ActivityUpcomingInterviewEmployerBinding
import ai.maidmatch.models.ApplicantsItem
import ai.maidmatch.models.InterviewDetailResponse
import ai.maidmatch.models.MyExtraData
import ai.maidmatch.ui.dialogs.DialogInterviewLocation
import ai.maidmatch.`object`.Constants
import ai.maidmatch.`object`.FontManager
import ai.maidmatch.utils.Utils
import ai.maidmatch.utils.observeResource
import ai.maidmatch.viewmodel.ApiViewModel
import android.content.Intent
import android.os.Bundle
import android.view.View
import androidx.activity.OnBackPressedCallback
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.content.ContextCompat
import androidx.core.net.toUri
import androidx.databinding.DataBindingUtil
import androidx.lifecycle.ViewModelProvider


@AndroidEntryPoint
class UpcomingInterviewActivityEmployer : BaseActivity() {

    lateinit var binding: ActivityUpcomingInterviewEmployerBinding
    lateinit var viewModel: ApiViewModel
    var interviewId = 0
    var workerId = 0
    var type = 4
    val requestTagInterviewLocation = 2001
    private var interviewItem = InterviewDetailResponse()
    var requestBuilder = InterviewRequest()
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = DataBindingUtil.setContentView(this, R.layout.activity_upcoming_interview_employer)
        FontManager.applyLocalizedFont(binding.root, this)
        setUpToolbar()

        Utils.setUpNextButton(
            binding.layoutNext.btnNext,
            getString(R.string.reschedule),
            binding.layoutNext.tvErrorMain,
            getString(R.string.all_fields_required)
        )
        Utils.setUpTwoButton(
            binding.layoutTwoButton.btnSubmitOne,
            getString(R.string.cancel),
            binding.layoutTwoButton.btnSubmitTwo,
            getString(R.string.reschedule),
            binding.layoutTwoButton.tvErrorTwoButtons,
            ""
        )
        if (intent.hasExtra(Constants.INTENT_KEY_DATA)) {
            interviewId = intent.getIntExtra(Constants.INTENT_KEY_DATA, 0)
        }
        if (intent.hasExtra(Constants.INTENT_KEY_DATA_THREE)) {
            workerId = intent.getIntExtra(Constants.INTENT_KEY_DATA_THREE, 0)
        }
        if (intent.hasExtra(Constants.INTENT_KEY_DATA_TWO)) {
            type = intent.getIntExtra(Constants.INTENT_KEY_DATA_TWO, 0)
        }
        if (Utils.isNetworkAvailable(this)) {
            getDetails(interviewId, false)
        }
        onBackPressedDispatcher.addCallback(this,onBackPressedCallback)
    }
    private val onBackPressedCallback = object : OnBackPressedCallback(true) {
        override fun handleOnBackPressed() {
            setResult(1008)
            finish()
            endAct(this@UpcomingInterviewActivityEmployer)
        }
    }
    private fun setUpToolbar() {
        binding.toolBar.tvTitle.text = ""
        binding.toolBar.ivBack.visibility = View.VISIBLE
        binding.directionsLayout.setOnClickListener(this)
        statusBarColor(R.color.white)
        viewModel = ViewModelProvider(this)[ApiViewModel::class.java]
        observeLoaderAndError(viewModel)
    }
    private fun setDataToView() {
        // reset all optional views hidden by default
        binding.layoutTwoButton.linearLayout.visibility = View.GONE
        binding.ivEditDateTime.visibility = View.GONE
        binding.googleMeetTxt.visibility = View.GONE
        binding.directionsLayout.visibility = View.GONE
        binding.editLocation.visibility = View.GONE  // centralized control here

        when (type) {
            5 -> {
                binding.toolBar.tvTitle.text = getString(R.string.upcoming_interview)
                binding.layoutTwoButton.linearLayout.visibility = View.VISIBLE
                binding.editLocation.visibility = View.VISIBLE
                // show edit if needed
                if (!interviewItem.googleMeetLink.isNullOrEmpty()) {
                    binding.googleMeetTxt.visibility = View.VISIBLE
                }
            }

            6 -> {
                binding.toolBar.tvTitle.text = getString(R.string.upcoming_interview)
                // both buttons and edit are hidden (already reset above)
            }

            4 -> {
                binding.toolBar.tvTitle.text = getString(R.string.pending_interview)
                binding.layoutTwoButton.linearLayout.visibility = View.VISIBLE
            }

            10 -> {
                binding.llBottom.visibility = View.GONE

                if (interviewItem.cancel_flag == "cancelled") {
                    binding.toolBar.tvTitle.text = getString(R.string.cancelled_interview)
                    if (interviewItem.is_interview_again_id == null || interviewItem.is_interview_again_id == 0) {
                        binding.layoutNext.root.visibility = View.VISIBLE
                        binding.layoutNext.btnNext.setTextColor(getColor(R.color._009AFA))
                        binding.layoutNext.btnNext.setBackgroundRes(R.drawable.drawable_bg_primary_round_blue)
                    }
                } else {
                    binding.toolBar.tvTitle.text = getString(R.string.declined_interview)
                }

                binding.editLocation.isClickable = false
                // everything already hidden by reset
            }
        }
    }


    private fun getDetails(interviewId: Int, isLocationChange:Boolean) {
        viewModel.interviewDetail(this, interviewId)
            .observe(this) {
                when (it.internalStatus) {
                    InternalStatus.LOADING -> {
                        if(!isLocationChange) {
                            binding.shimmerLayout.visibility = View.VISIBLE
                            binding.shimmerLayout.startShimmer()
                        }
                    }
                    InternalStatus.SUCCESS -> {
                        if(!isLocationChange) {
                            binding.shimmerLayout.stopShimmer()
                            binding.shimmerLayout.visibility = View.GONE
                            binding.interviewDetailsLayout.visibility = View.VISIBLE
                            binding.llBottom.visibility = View.VISIBLE
                        }
                        if (it.data?.status != null) {
                            if (it.data.status!!) {
                                if(it.data.dataObject!=null) {
                                    interviewItem = it.data.dataObject!!
                                    binding.item = interviewItem
                                    if (workerId == 0) {
                                        workerId = it.data.dataObject!!.workerId!!
                                    }
                                    setDataToView()
                                }else{
                                    startActivity(
                                        Intent(
                                            this@UpcomingInterviewActivityEmployer,
                                            HomeActivityEmployer::class.java)
                                            .putExtra(Constants.INTENT_KEY_DATA_TWO, 1)
                                            .putExtra(Constants.INTENT_KEY_DATA_SIX, true)
                                    )
                                    startAct(this@UpcomingInterviewActivityEmployer)
                                    finish()
                                }
                            } else {
                                onInfo(it.data.message!!)
                            }
                        }
                    }
                    InternalStatus.ERROR -> {
                        binding.shimmerLayout.stopShimmer()
                        binding.shimmerLayout.visibility = View.GONE
                        binding.layoutNext.btnNext.visibility = View.GONE
                        processError(it.errorMessage, it.exception, it.statusCode)
                    }

                    InternalStatus.IDLE -> {
    // no-op

}
                }
            }
    }

    override fun onClick(view: View?) {
        super.onClick(view)
        when (view?.id) {
            R.id.google_meet_txt -> {
                joinGoogleMeet(interviewItem.googleMeetLink!!)
            }
            R.id.ivEditDateTime ->{
                rescheduleInterview()
            }
            //reschedule for canceled
            R.id.btnNext -> {
                rescheduleInterview()
            }
            R.id.btnSubmitOne -> {
                if (type == 4) {
                    yesNoOnInfo(
                        resources.getString(R.string.cancel_interview),
                        resources.getString(R.string.are_you_sure_cancel_interview_request),
                        resources.getString(R.string.no),
                        resources.getString(R.string.yes),
                        this,
                        1003
                    )
                } else {
                    yesNoOnInfo(
                        resources.getString(R.string.cancel_interview),
                        resources.getString(R.string.are_you_sure_cancel_interview),
                        resources.getString(R.string.no),
                        resources.getString(R.string.yes),
                        this,
                        1003
                    )
                }

            }
            R.id.btnSubmitTwo -> {
                rescheduleInterview()
            }
            R.id.ivBack -> {
                setResult(1008)
                finish()
                endAct(this@UpcomingInterviewActivityEmployer)
            }
            R.id.tvInterview -> {
                openProfile(workerId = workerId, isFromInterview = false)
            }
            R.id.directionsLayout -> {
                if (interviewItem.interviewType == 2) {
                    if (interviewItem.employer_interview_address?.branch_google_map_link != null) {
                        val intent = Intent(
                            Intent.ACTION_VIEW,
                            interviewItem.employer_interview_address?.branch_google_map_link?.toUri()
                        ).setPackage(
                            "com.google.android.apps.maps"
                        )
                        startActivity(intent)
                    }
                }
            }
   /*         R.id.txtChat -> {
                setResult(1006)
                finish()
                endAct(this)
            }*/
            R.id.edit_location -> {
                val dialog = DialogInterviewLocation(
                    this,
                    requestTagInterviewLocation,
                    getString(R.string.interview_location),
                    interviewItem.interviewType!!
                )
                dialog.show(supportFragmentManager, "")
            }
        }
    }

    override fun onDialogClick(isOk: Boolean, tag: Int, extraData: MyExtraData) {
        super.onDialogClick(isOk, tag, extraData)
        if (isOk && tag == 1003) {
            if (Utils.isNetworkAvailableWithoutMessage(this)) {
                cancelInterview(interviewId)
            }
        }
        else if (isOk && tag == requestTagInterviewLocation) {
            requestBuilder = InterviewRequest()

            requestBuilder.interview_type = extraData.valueInt

            requestBuilder.interview_id = interviewItem.id
            interviewConfirm(requestBuilder)
        }
    }
    private fun interviewConfirm(request: InterviewRequest) {
        viewModel.interviewLocationChangeRequest(this, request)
            .observeResource(this) {
                        if (it.data?.status != null) {
                            if (it.data.status!!) {

                              //  onInfo(it.data.message)
                                getDetails(interviewId, true)
                            } else {
                                onInfo(it.data.message!!)
                            }
                        }
            }
    }


    private fun rescheduleInterview() {
        val item = ApplicantsItem()
        item.jobId = interviewItem.jobId
        item.worker_id = workerId
        item.name = interviewItem.name
        item.ageAndNationality = interviewItem.showAgeWithNationality()
        item.address = interviewItem.employer_interview_address?.branchAddress
        item.interview_type = interviewItem.interviewType
        item.cancelFlag = interviewItem.cancel_flag
        if (item.cancelFlag == "cancelled" ) {
            item.is_reschedule_again_after_cancel = 1
        }
        item.interview_id = interviewId

        resultLauncher.launch(
            SelectInterviewDateActivity.intent(this, applicantItem = item, fromMatch = true)
        )
        startAct(this)
    }

    private fun cancelInterview(interviewId: Int) {
        val request = InterviewRequest()
        request.interview_id = interviewId
        request.status = 2
        request.cancelFlag = "cancelled"
        viewModel.acceptDeclineCancelInterview(this, request)
            .observeResource(this) {
                        if (it.data?.status != null) {
                            if (it.data.status!!) {
                                setResult(1005)
                                finish()
                                endAct(this)
                            } else {
                                onInfo(it.data.message!!)
                            }
                        }
            }
    }

    var resultLauncher =
        registerForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
            if (result.resultCode == 1009) {
                setResult(1005)
                finish()
                endAct(this)
            } else if (result.resultCode == 1001) {
                if (Utils.isNetworkAvailable(this)) {
                    getDetails(interviewId, false)
                }
            }
        }
}
