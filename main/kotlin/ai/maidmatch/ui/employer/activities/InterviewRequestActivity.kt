package ai.maidmatch.ui.employer.activities
import dagger.hilt.android.AndroidEntryPoint

import ai.maidmatch.R
import ai.maidmatch.api.request.InterviewRequest
import ai.maidmatch.api.response.InternalStatus
import ai.maidmatch.api.response.InterviewConfirmRequestResponse
import ai.maidmatch.base.BaseActivity
import ai.maidmatch.databinding.ActivityInterviewRequestBinding
import ai.maidmatch.models.ApplicantsItem
import ai.maidmatch.models.InterviewDetailResponse
import ai.maidmatch.models.MyExtraData
import ai.maidmatch.`object`.Constants
import ai.maidmatch.utils.DateTimeUtils
import ai.maidmatch.`object`.FontManager
import ai.maidmatch.`object`.IntentSerializationHelper.serializedExtra
import ai.maidmatch.utils.Utils
import ai.maidmatch.utils.observeResource
import ai.maidmatch.viewmodel.ApiViewModel
import android.content.Intent
import android.os.Bundle
import android.provider.CalendarContract
import android.view.View
import androidx.activity.OnBackPressedCallback
import androidx.core.net.toUri
import androidx.databinding.DataBindingUtil
import androidx.lifecycle.ViewModelProvider
import java.util.TimeZone


@AndroidEntryPoint
class InterviewRequestActivity : BaseActivity() {

    lateinit var binding: ActivityInterviewRequestBinding
    var request = InterviewRequest()
    lateinit var viewModel: ApiViewModel
    var applicantItem = ApplicantsItem()
    private var interviewDetailResponse = InterviewDetailResponse()
    var response = InterviewConfirmRequestResponse()
    private var fromMatch = false
    private var workerName = ""
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = DataBindingUtil.setContentView(this, R.layout.activity_interview_request)
        FontManager.applyLocalizedFont(binding.root,this)
        setUpToolbar()
        Utils.setUpTwoButton(
            binding.layoutTwoButton.btnSubmitOne,
            getString(R.string.cancel),
            binding.layoutTwoButton.btnSubmitTwo,
            getString(R.string.confirm),
            binding.layoutTwoButton.tvErrorTwoButtons,
            "")
        init()
    }

    private fun setUpToolbar() {
        if(!fromMatch){
            binding.toolBar.tvTitle.text = getString(R.string.interview_request)
        }else{
            binding.toolBar.tvTitle.text = getString(R.string.reschedule_request)
        }
        binding.toolBar.ivBack.visibility = View.VISIBLE

        statusBarColor(R.color.white)
    }

    private fun init() {
        viewModel = ViewModelProvider(this)[ApiViewModel::class.java]
        observeLoaderAndError(viewModel)
        if (intent.hasExtra(Constants.INTENT_KEY_DATA)) {
            request = intent.serializedExtra<InterviewRequest>(Constants.INTENT_KEY_DATA)!!
        }
        if (intent.hasExtra(Constants.INTENT_KEY_DATA_TWO)) {
            applicantItem = intent.serializedExtra<ApplicantsItem>(Constants.INTENT_KEY_DATA_TWO)!!
                val interviewRequest = InterviewRequest()
                interviewRequest.job_id = request.job_id //906
                interviewRequest.worker_id = request.worker_id //703
                interviewRequest.employer_id = getIntDataFromPreferences(Constants.PREFERENCE_KEY_ID) //702
                viewModel.basicInterviewDetails(this, interviewRequest)
                    .observe(this) {
                        when (it.internalStatus) {
                            InternalStatus.LOADING -> {
                                binding.shimmerLayout.visibility = View.VISIBLE
                                binding.shimmerLayout.startShimmer()
                            }
                            InternalStatus.SUCCESS -> {
                                binding.shimmerLayout.stopShimmer()
                                binding.shimmerLayout.visibility = View.GONE
                                binding.interviewDetailsLayout.visibility = View.VISIBLE
                                binding.layoutTwoButton.linearLayout.visibility = View.VISIBLE
                                if (it.data?.status != null) {
                                    if (it.data.status!!) {
                                        if (it.data.dataObject!=null) {
                                            interviewDetailResponse = it.data.dataObject!!
                                            binding.item = interviewDetailResponse
                                            workerName =interviewDetailResponse.name!!
                                            binding.dateTimeTxt.text = DateTimeUtils.getDateFromUTCString(
                                                request.interview_date + " " + request.interview_time,
                                                Constants.DATE_FORMAT_yyyy_mm_dd_HH_mm,
                                                Constants.DATE_FORMAT_EEEE_dd_MMM_hh_mm_a
                                            )

                                            if(request.interview_type==2) {
                                                //  items.address = applicantItem.address
                                                if(interviewDetailResponse.employer_interview_address!=null) {
                                                    binding.interviewLocation.text =interviewDetailResponse.employer_interview_address!!.branchAddress
                                                    binding.directionTxt.visibility = View.VISIBLE

                                                }else{
                                                    binding.interviewLocation.text =
                                                        getString(R.string.branch_address_not_found)
                                                }
                                            }else {
                                                binding.directionTxt.visibility = View.GONE
                                                binding.interviewLocation.text = getString(R.string.video_interview)
                                            }
                                        }
                                    }
                                }
                            }

                            InternalStatus.ERROR -> {
                                enableLoadingBar(false)
                                binding.shimmerLayout.stopShimmer()
                                binding.shimmerLayout.visibility = View.GONE
                                processError(it.errorMessage, it.exception, it.statusCode)
                            }

                            InternalStatus.IDLE -> {
                            }
                        }
                    }

       }
        if (intent.hasExtra(Constants.INTENT_KEY_DATA_FOUR)) {
            fromMatch = intent.getBooleanExtra(Constants.INTENT_KEY_DATA_FOUR,false)
        }
        onBackPressedDispatcher.addCallback(this,onBackPressedCallback)
        if(fromMatch){
            binding.toolBar.tvTitle.text = getString(R.string.reschedule_request)
        }
    }



    private val onBackPressedCallback = object : OnBackPressedCallback(true) {
        override fun handleOnBackPressed() {
            finish()
        }
    }

    override fun onClick(view: View?) {
        super.onClick(view)
        when (view?.id) {
            R.id.ivBack -> {
                finish()
            }
            R.id.tvInterview -> {
                openProfile(workerId = applicantItem.worker_id, isFromInterview = false)
            }
            R.id.btnSubmitOne -> {
                endAct(this)
                finish()
            }
            R.id.btnSubmitTwo -> {
                if(fromMatch && applicantItem.is_reschedule_again_after_cancel !=1){
                    val requestItem = InterviewRequest()
                    requestItem.interview_id = request.interview_id
                    requestItem.interview_type = request.interview_type
                    requestItem.new_interview_date = request.interview_date
                    requestItem.new_interview_time = request.interview_time
                    requestItem.time_zone = TimeZone.getDefault().id
                    viewModel.rescheduleInterview(this, requestItem)
                        .observeResource(this) {
                                    if (it.data?.status != null) {
                                        if (it.data.status!!) {
                                            if (it.data.message == "Interview request sent successfully") {
                                                response = it.data.dataObject!!

                                                showSuccessDialog(
                                                    resources.getString(R.string.we_will_let_you_once_we_confirm_interview_details_with_the_candidate),
                                                    resources.getString(R.string.got_it),
                                                    5,
                                                    this,
                                                    1003
                                                )
                                            } else {
                                                setResult(1009)
                                                finish()
                                            }
                                        } else {
                                        //    onInfo(it.data.message!!)
                                            setResult(1009)
                                            finish()
                                        }
                                    }
                        }
                }

                else {

                    interviewConfirm(request)
                }
            }
            R.id.ivEditDateTime -> {
//                val intent = Intent()
//                intent.putExtra(Constants.INTENT_KEY_DATA, request)
//                setResult(1007,intent)
//                finish()

                rescheduleInterview()
            }
            R.id.directionTxt -> {
                    if (interviewDetailResponse.employer_interview_address?.branch_google_map_link != null) {
                        val intent = Intent(
                            Intent.ACTION_VIEW,
                            interviewDetailResponse.employer_interview_address?.branch_google_map_link!!.toUri()
                        ).setPackage(
                            "com.google.android.apps.maps"
                        )
                        startActivity(intent)
                    }
            }
            R.id.ivLocation -> {
                val intent = Intent()
                setResult(1008, intent)
                finish()
            }
        }
    }


    private fun rescheduleInterview() {
        startActivity(
            SelectInterviewDateActivity.intent(this, applicantItem = applicantItem, fromMatch = false)
        )
    }
    private fun interviewConfirm(request: InterviewRequest) {
        if(request.interview_id!=null ) {
            val requestItem = InterviewRequest()
            requestItem.interview_id = request.interview_id
            requestItem.interview_type = request.interview_type
            requestItem.time_zone = TimeZone.getDefault().id
            if(applicantItem.is_reschedule_again_after_cancel != null || applicantItem.is_interview_again ==1) {
                requestItem.interview_date = request.interview_date
                requestItem.interview_time = request.interview_time
                requestItem.job_id =applicantItem.jobId
                requestItem.worker_id = applicantItem.worker_id

                requestItem.employer_id =  getIntDataFromPreferences(Constants.PREFERENCE_KEY_ID)
                if(applicantItem.is_reschedule_again_after_cancel != null) {
                    requestItem.is_reschedule_again_after_cancel =
                        applicantItem.is_reschedule_again_after_cancel
                }
                if(applicantItem.is_interview_again==1){
                    requestItem.is_interview_again =
                        applicantItem.is_interview_again
                }
                viewModel.interviewConfirm(this, requestItem)
                    .observeResource(this) {
                                if (it.data?.status != null) {
                                    if (it.data.status!!) {
                                        if (it.data.message == "Interview request sent successfully") {
                                            response = it.data.dataObject!!

                                            showSuccessDialog(
                                                resources.getString(R.string.we_will_let_you_once_we_confirm_interview_details_with_the_candidate),
                                                resources.getString(R.string.got_it),
                                                5,
                                                this,
                                                1003
                                            )
                                        } else {
                                            setResult(1009)
                                            finish()
                                        }
                                    } else {
                                        onInfo(it.data.message!!)
                                    }
                                }
                    }
            }
            else{
                requestItem.new_interview_date = request.interview_date
                requestItem.new_interview_time = request.interview_time
                viewModel.rescheduleInterview(this, requestItem)
                    .observeResource(this) {
                                if (it.data?.status != null) {
                                    if (it.data.status!!) {
                                        if (it.data.message == "Interview request sent successfully") {
                                            response = it.data.dataObject!!
                                             binding.interviewDetailsLayout.visibility = View.INVISIBLE
                                            showSuccessDialog(
                                                resources.getString(R.string.we_will_let_you_once_we_confirm_interview_details_with_the_candidate),
                                                resources.getString(R.string.got_it),
                                                5,
                                                this,
                                                1003
                                            )
                                        } else {
                                            setResult(1009)
                                            finish()
                                        }
                                    } else {
                                        binding.interviewDetailsLayout.visibility = View.INVISIBLE
                                        onInfo(it.data.message!!)
                                    }
                                }
                    }
            }

        }
        else {
            val requestItem = InterviewRequest()
            requestItem.interview_date = request.interview_date
            requestItem.interview_time = request.interview_time
            requestItem.interview_type = request.interview_type
            requestItem.employer_id =  getIntDataFromPreferences(Constants.PREFERENCE_KEY_ID)
            requestItem.job_id =applicantItem.jobId
            requestItem.worker_id = applicantItem.worker_id
            requestItem.time_zone = TimeZone.getDefault().id
            if(applicantItem.is_interview_again==1){
                requestItem.is_interview_again =applicantItem.is_interview_again
                requestItem.interview_id = applicantItem.interview_id
            }
            viewModel.interviewConfirm(this, requestItem).observeResource(this) {
                     if (it.data?.status != null) {
                        if (it.data.status!!) {
                           if (it.data.message == "Interview request sent successfully") {
                                    showSuccessDialog(
                                        resources.getString(R.string.we_will_let_you_once_we_confirm_interview_details_with_the_candidate),
                                        resources.getString(R.string.got_it),
                                        5,
                                        this,
                                        1003)
                            }
                            else {
                                setResult(1009)
                                finish()
                            }
                        }                        else {
                                    onInfo(it.data.message!!)
                              }
                          }
                }
        }
    }

    override fun onDialogClick(isOk: Boolean, tag: Int, extraData: MyExtraData) {
        super.onDialogClick(isOk, tag, extraData)
        if (isOk && tag == 1002) {
            setResult(1009)
            startActivity(Intent( this@InterviewRequestActivity, HomeActivityEmployer::class.java).putExtra(Constants.INTENT_KEY_DATA_SIX, true))
            startAct(this)
            finish()
        }else if (isOk && tag == 1003) {

       //    setResult(1009)
            startActivity(Intent(this@InterviewRequestActivity, HomeActivityEmployer::class.java)
                .putExtra(Constants.INTENT_KEY_DATA_SIX, true).
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK))

            startAct(this)
            addCalendarEvent()
            finish()
        }
    }

    private fun addCalendarEvent() {
        val intent = Intent(Intent.ACTION_EDIT)
        intent.type = "vnd.android.cursor.item/event"
        intent.putExtra(
            "beginTime",
            DateTimeUtils.getLocalMillisFormat(
                response.newInterviewDate + " " + response.newInterviewTime,
                Constants.DATE_FORMAT_yyyy_mm_dd_HH_mm_ss
            )
        )
        intent.putExtra("allDay", false)
        intent.putExtra(
            "endTime",
           DateTimeUtils.getLocalMillisFormat(
                response.newInterviewDate + " " + response.newInterviewTime,
                Constants.DATE_FORMAT_yyyy_mm_dd_HH_mm_ss
            ) + 60 * 60 * 1000
        )
        intent.putExtra("title", resources.getString(R.string.upcoming_interview) +" - "+ workerName)
        intent.putExtra(
            "location",
            interviewDetailResponse.employer_interview_address?.branchAddress
        )
        intent.putExtra(CalendarContract.Events.EVENT_LOCATION, interviewDetailResponse.employer_interview_address?.branch_google_map_link)
        intent.putExtra("description", resources.getString(R.string.interview))
        startActivity(intent)
    }
}
