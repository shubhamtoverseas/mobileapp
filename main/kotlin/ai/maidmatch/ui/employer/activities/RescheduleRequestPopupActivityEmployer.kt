package ai.maidmatch.ui.employer.activities
import dagger.hilt.android.AndroidEntryPoint

import ai.maidmatch.R
import ai.maidmatch.api.request.InterviewRequest
import ai.maidmatch.api.response.InternalStatus
import ai.maidmatch.base.BaseActivity
import ai.maidmatch.databinding.ActivityRescheduleRequestPopupBinding
import ai.maidmatch.models.ApplicantsItem
import ai.maidmatch.models.InterviewDetailResponse
import ai.maidmatch.models.MyExtraData
import ai.maidmatch.ui.worker.activities.SelectInterviewDateWorkerActivity
import ai.maidmatch.`object`.Constants
import ai.maidmatch.`object`.FontManager
import ai.maidmatch.`object`.IntentSerializationHelper.serializedExtra
import ai.maidmatch.`object`.IntentSerializationHelper.withSerialized
import ai.maidmatch.utils.observeResource
import ai.maidmatch.viewmodel.ApiViewModel
import ai.maidmatch.viewmodel.UserViewModel
import android.content.Intent
import android.os.Bundle
import android.view.View
import androidx.activity.OnBackPressedCallback
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.net.toUri
import androidx.databinding.DataBindingUtil
import androidx.lifecycle.ViewModelProvider

@AndroidEntryPoint
class RescheduleRequestPopupActivityEmployer : BaseActivity() {

    lateinit var binding: ActivityRescheduleRequestPopupBinding
    lateinit var viewModel: ApiViewModel
    lateinit var userModel: UserViewModel
    var list: ArrayList<InterviewDetailResponse> = arrayListOf()
    var request = InterviewRequest()
    var applicantItem = ApplicantsItem()
    private val requestTagSuggestTimeDate = 2003

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = DataBindingUtil.setContentView(this, R.layout.activity_reschedule_request_popup)
        FontManager.applyLocalizedFont(binding.root,this)
        setUpToolbar()
        onBackPressedDispatcher.addCallback(this, onBackPressedCallback)
    }

    private val onBackPressedCallback = object : OnBackPressedCallback(true) {
        override fun handleOnBackPressed() {
            finish()
        }
    }
    private fun setUpToolbar() {
        binding.tvTitle.text =getString(R.string.reschedule_request)
        statusBarColor(R.color.white)
        init()
    }

    private fun init() {
        viewModel = ViewModelProvider(this)[ApiViewModel::class.java]
        observeLoaderAndError(viewModel)
        userModel = ViewModelProvider(this)[UserViewModel::class.java]
        observeLoaderAndError(userModel)
        if (intent.hasExtra(Constants.INTENT_KEY_DATA)) {
            list = intent.serializedExtra<ArrayList<InterviewDetailResponse>>(Constants.INTENT_KEY_DATA) ?: arrayListOf()
            binding.shimmerLayout.visibility = View.GONE
            binding.interviewDetailsLayout.visibility = View.VISIBLE
            setDataOnUI()
        } else if (intent.hasExtra(Constants.INTENT_KEY_DATA_TWO)) {
            val interviewID = intent.getIntExtra(Constants.INTENT_KEY_DATA_TWO,0)
            if(interviewID>0){
                getDetails(interviewID)
            }
        }
    }
    private fun getDetails(interviewId: Int) {
        viewModel.interviewDetail(this, interviewId)
            .observe(this) {
                when (it.internalStatus) {
                    InternalStatus.LOADING -> {
                            binding.shimmerLayout.visibility = View.VISIBLE
                        lifecycle
                            binding.shimmerLayout.startShimmer()
                    }
                    InternalStatus.SUCCESS -> {
                            binding.shimmerLayout.stopShimmer()
                            binding.shimmerLayout.visibility = View.GONE
                            binding.interviewDetailsLayout.visibility = View.VISIBLE

                        if (it.data?.status != null) {
                            if (it.data.status!!) {
                                list.add(it.data.dataObject!!)
                                binding.item = list[0]
                                binding.tvMessage.visibility = View.VISIBLE
                                binding.declineTxt.visibility = View.GONE
                                binding.btnSuggested.visibility = View.GONE
                                binding.acceptTxt.text = getString(R.string.back)
                                setDataOnUI()
                            } else {
                                onInfo(it.data.message!!)
                            }
                        }
                    }
                    InternalStatus.ERROR -> {
                        binding.shimmerLayout.stopShimmer()
                        binding.shimmerLayout.visibility = View.GONE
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
            R.id.ivBack -> finish()
            R.id.tvInterview -> {
                openProfile(workerId = list[0].workerId, isFromInterview = false)
            }
            R.id.decline_txt -> {
                yesNoOnInfo(
                    getString(R.string.confirm),
                    getString(R.string.are_you_sure_you_want_to_decline_this_interview_will_get_cancelled_once_declined),
                    resources.getString(R.string.no),
                    resources.getString(R.string.yes), this, requestTagSuggestTimeDate
                )
            }
            R.id.accept_txt -> {
                if(binding.acceptTxt.text.toString() == getString(R.string.back)){
                    finish()
                }else {
                    val requestBuilder = InterviewRequest().apply {
                        interview_id = list[0].id
                        status = 1
                    }
                    interviewConfirm(requestBuilder)
                }
            }
            R.id.ivLocation -> {
                val item = ApplicantsItem().apply {
                    jobId = list[0].jobId
                    worker_id = list[0].workerId
                    employer_id = list[0].employerId
                }
                resultLauncher.launch(Intent(this, SelectInterviewDateWorkerActivity::class.java).apply {
                    withSerialized(Constants.INTENT_KEY_DATA, item)
                    putExtra(Constants.INTENT_KEY_DATA_TWO, list[0].id)
                    putExtra(Constants.INTENT_KEY_DATA_THREE, list[0].interviewDate)
                })
                startAct(this)
            }
            R.id.directionsLayout -> {
                val mapLink = list[0].employer_interview_address?.branch_google_map_link
                if (list[0].interviewType == 1 && !list[0].googleMeetLink.isNullOrEmpty()) {
                    startActivity(Intent(Intent.ACTION_VIEW, list[0].googleMeetLink?.toUri()).setClassName(/* TODO: provide the application ID. For example: */
                        packageName,
                        "com.google.android.apps.maps"
                    ))
                } else if (!mapLink.isNullOrEmpty()) {
                    startActivity(Intent(Intent.ACTION_VIEW, mapLink.toUri()).setClassName(/* TODO: provide the application ID. For example: */
                        packageName,
                        "com.google.android.apps.maps"
                    ))
                }
            }
            R.id.btnSuggested -> rescheduleInterview()
        }
    }

    override fun onDialogClick(isOk: Boolean, tag: Int, extraData: MyExtraData) {
        super.onDialogClick(isOk, tag, extraData)
        if (isOk && tag == requestTagSuggestTimeDate) {
            if (extraData.type == "1") {
                val requestBuilder = InterviewRequest().apply {
                    interview_id = list[0].id
                    status = 2
                    cancelFlag = "declined"
                }
                interviewConfirm(requestBuilder)
            } else {
                rescheduleInterview()
            }
        }
    }

    private fun rescheduleInterview() {
        request.apply {
            worker_id = list[0].workerId
            job_id = list[0].jobId
            employer_id = list[0].employerId
            interview_type = list[0].interviewType
            interview_date = list[0].interviewDate
            interview_id = list[0].id
        }
        applicantItem.apply {
            jobId = list[0].jobId
            worker_id = list[0].workerId
            employer_id = list[0].employerId
            interview_id = list[0].id
        }
        resultLauncher.launch(
            SelectInterviewDateActivity.intent(
                this, applicantItem = applicantItem, fromMatch = true, request = request
            )
        )
        startAct(this)
    }

    private fun interviewConfirm(request: InterviewRequest) {
        viewModel.acceptDeclineCancelInterview(this, request).observeResource(this) {
                    it.data?.status?.let { status ->
                        if (status) {
                            list.removeAt(0)
                            setDataOnUI()
                        } else {
                            onInfo(it.data.message!!)
                        }
                    }
        }
    }

    private fun setDataOnUI() {
        if (list.isNotEmpty()) {
            binding.item = list[0]
        } else {
            setResult(1002)
            finish()
        }
    }

    private val resultLauncher = registerForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
        when (result.resultCode) {
            1009 -> {
                list.removeAt(0)
                setDataOnUI()
            }
            1006 -> {
                setResult(result.resultCode)
                finish()
            }
        }
    }
}
