package ai.maidmatch.ui.worker.activities
import dagger.hilt.android.AndroidEntryPoint
import ai.maidmatch.utils.setBackgroundRes

import ai.maidmatch.R
import ai.maidmatch.api.request.InterviewRequest
import ai.maidmatch.api.response.InternalStatus
import ai.maidmatch.base.BaseActivity
import ai.maidmatch.databinding.ActivityInterviewRequestPopupWorkerNewBinding
import ai.maidmatch.models.ApplicantsItem
import ai.maidmatch.models.InterviewDetailResponse
import ai.maidmatch.models.MyExtraData
import ai.maidmatch.ui.dialogs.DialogInterviewLocation
import ai.maidmatch.utils.observeResource
import ai.maidmatch.`object`.Constants
import ai.maidmatch.`object`.FontManager
import ai.maidmatch.`object`.IntentSerializationHelper.serializedExtra
import ai.maidmatch.`object`.IntentSerializationHelper.withSerialized
import ai.maidmatch.viewmodel.ApiViewModel
import ai.maidmatch.viewmodel.UserViewModel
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
class RescheduleRequestPopupWorkerActivity : BaseActivity() {

    lateinit var binding: ActivityInterviewRequestPopupWorkerNewBinding
    lateinit var viewModel: ApiViewModel
    lateinit var userModel: UserViewModel
    var list: ArrayList<InterviewDetailResponse> = arrayListOf()
    var request = InterviewRequest()
    var applicantItem = ApplicantsItem()

    private val requestTagInterviewLocation = 2001
    private val requestTagSuggestAnotherDate = 2003

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = DataBindingUtil.setContentView(this, R.layout.activity_interview_request_popup_worker_new)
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
        binding.reusableInterviewDetailsLayout.tvTitle.text = getString(R.string.reschedule_request)
        binding.reusableInterviewDetailsLayout.tvTitle.visibility = View.VISIBLE
        statusBarColor(R.color.white)
    }

    private fun init() {

        viewModel = ViewModelProvider(this)[ApiViewModel::class.java]
        observeLoaderAndError(viewModel)
        userModel = ViewModelProvider(this)[UserViewModel::class.java]
        observeLoaderAndError(userModel)
        if (intent.hasExtra(Constants.INTENT_KEY_DATA)) {
            list = intent.serializedExtra<ArrayList<InterviewDetailResponse>>(Constants.INTENT_KEY_DATA) ?: arrayListOf()
            binding.shimmerLayout.visibility = View.GONE
            binding.reusableInterviewDetailsLayout.view.visibility = View.VISIBLE
            setDataOnUI()
        }
        else if (intent.hasExtra(Constants.INTENT_KEY_DATA_TWO)) {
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
                        binding.shimmerLayout.startShimmer()
                    }

                    InternalStatus.SUCCESS -> {
                        binding.shimmerLayout.stopShimmer()
                        binding.shimmerLayout.visibility = View.GONE
                        binding.reusableInterviewDetailsLayout.view.visibility = View.VISIBLE

                        if (it.data?.status != null) {
                            if (it.data.status!!) {
                               list.add(it.data.dataObject!!)
                                if(list.isNotEmpty()) {
                                    binding.item = list[0]
                                }
                                binding.reusableInterviewDetailsLayout.datetxt.text = getString(R.string.suggested_date_and_time)
                                binding.reusableInterviewDetailsLayout.tvMessage.visibility = View.VISIBLE
                                binding.reusableInterviewDetailsLayout.ivtick.visibility = View.GONE
                                binding.reusableInterviewDetailsLayout.date.text = list[0].showNewDate(this@RescheduleRequestPopupWorkerActivity)
                                binding.reusableInterviewDetailsLayout.recyclerView.visibility = View.GONE
                                binding.buttonlayout.visibility = View.INVISIBLE
                                binding.viewTop.visibility = View.GONE
                                binding.btnSuggested.text = getString(R.string.back)

                                binding.reusableInterviewDetailsLayout.txtOffer.text =  list[0].showOriginalDate(this@RescheduleRequestPopupWorkerActivity)
                                binding.btnSuggested.setTextColor(getColor(R.color.white))
                                binding.btnSuggested.setBackgroundRes(R.drawable.drawable_button_bg)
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
            R.id.ivBack -> {
                finish()
            }
            R.id.btnJObDetails -> {
                openJobDetails(jobId = list[0].jobId, isFromChat = true)
            }
            R.id.declineTxt -> {
                //1= Confirm, 2= Cancel
                yesNoOnInfo(getString(R.string.confirm),getString(R.string.are_you_sure_you_want_to_decline_this_interview_will_get_cancelled_once_declined
                ),getString(R.string.no),getString(R.string.yes),this,requestTagSuggestAnotherDate)
            }
            R.id.acceptTxt -> {
                    //1= Confirm, 2= Cancel
                    val requestBuilder = InterviewRequest()
                    requestBuilder.interview_id = list[0].id
                    requestBuilder.status = 1
                    interviewConfirm(requestBuilder)
            }
            R.id.ivLocationEdit -> {
                val dialog = DialogInterviewLocation(
                    this,
                    requestTagInterviewLocation,
                    getString(R.string.interview_location),
                    list[0].interviewType!!
                )
                dialog.show(supportFragmentManager, "")
            }
            R.id.directionsLayout -> {
                if (list[0].interviewType == 2) {
                    if (list[0].employer_interview_address?.branch_google_map_link != null) {
                        val geoUri =list[0].employer_interview_address?.branch_google_map_link

                        val intent = Intent(
                            Intent.ACTION_VIEW,
                            geoUri!!.toUri()
                        ).setPackage(
                            "com.google.android.apps.maps"
                        )
                        startActivity(intent)
                    }
                }
            }
      /*      R.id.txtChat -> {
                setResult(1006)
                finish()
                endAct(this)
            }*/
            R.id.btnSuggested -> {
                if(binding.btnSuggested.text.toString() != getString(R.string.back)) {
                    rescheduleInterview()
                }else{
                    finish()
                }
            }
        }
    }

    private fun rescheduleInterview() {
        request.worker_id = list[0].workerId
        request.job_id = list[0].jobId
        request.employer_id = list[0].employerId
        request.interview_type = list[0].interviewType
        request.interview_date = list[0].interviewDate
        request.interview_id = list[0].id
        applicantItem.jobId = list[0].jobId
        applicantItem.interview_id = list[0].id
        applicantItem.worker_id = list[0].workerId
        applicantItem.employer_id = list[0].employerId
        applicantItem.job = list[0].job
        resultLauncher.launch(
            Intent(
                this,
                SelectInterviewDateWorkerActivity::class.java
            ).withSerialized(Constants.INTENT_KEY_DATA, request)
                .withSerialized(Constants.INTENT_KEY_DATA_TWO, applicantItem)
                .putExtra(Constants.INTENT_KEY_DATA_FOUR,  applicantItem.interview_id)
        )
        startAct(this)
    }

    override fun onDialogClick(isOk: Boolean, tag: Int, extraData: MyExtraData) {
        super.onDialogClick(isOk, tag, extraData)
/*       if (isOk && tag == REQUEST_TAG_INTERVIEW_LOCATION) {
            val requestBuilder = InterviewRequest()
           requestBuilder.interview_type =  extraData.valueInt
           requestBuilder.interview_id = list[0].id
           changeInterviewLocation(requestBuilder)
        }*/
        if (isOk && tag == requestTagSuggestAnotherDate) {
            if(extraData.type=="1"){
                val requestBuilder = InterviewRequest()
                requestBuilder.interview_id = list[0].id
                requestBuilder.status = 2
                requestBuilder.cancelFlag = "declined"
                interviewConfirm(requestBuilder)
            }else{
                rescheduleInterview()
            }
        }
      /* else if(isOk && tag == REQUEST_TAG_LOCATION_CHANGE){
           startActivity(
               Intent(
                   this@UpcomingInterviewActivity,
                   HomeActivity::class.java
               ).putExtra(
                   Constants.INTENT_KEY_DATA_SIX, true
               )
           )
           startAct(this@UpcomingInterviewActivity)
           finish()
       }*/
    }

    private fun interviewConfirm(request: InterviewRequest) {
        viewModel.acceptDeclineCancelInterview(this, request)
            .observeResource(this) {
                        if (it.data?.status != null) {
                            if (it.data.status!!) {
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

                binding.reusableInterviewDetailsLayout.recyclerView.visibility =
                    View.GONE
                binding.reusableInterviewDetailsLayout.txtOffer.visibility =
                    View.GONE
                binding.reusableInterviewDetailsLayout.ivtick.visibility =
                    View.GONE

        } else {
            intent = null
            setResult(1002)
            finish()
        }
    }

    var resultLauncher =
        registerForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
            if (result.resultCode == 1009) {
                list.removeAt(0)
                setDataOnUI()
            }
        }
}
