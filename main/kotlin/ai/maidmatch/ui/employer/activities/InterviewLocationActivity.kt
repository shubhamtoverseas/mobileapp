package ai.maidmatch.ui.employer.activities
import dagger.hilt.android.AndroidEntryPoint

import ai.maidmatch.R
import ai.maidmatch.api.request.InterviewRequest
import ai.maidmatch.api.request.RequestBuilder
import ai.maidmatch.base.BaseActivity
import ai.maidmatch.databinding.ActivityInterviewLocationBinding
import ai.maidmatch.models.ApplicantsItem
import ai.maidmatch.models.InterviewDetailResponse
import ai.maidmatch.models.InterviewRequestResponse
import ai.maidmatch.`object`.Constants
import ai.maidmatch.`object`.IntentSerializationHelper.serializedExtra
import ai.maidmatch.`object`.IntentSerializationHelper.withSerialized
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
class InterviewLocationActivity : BaseActivity() {
    lateinit var binding: ActivityInterviewLocationBinding
    lateinit var viewModel: ApiViewModel
    var request = InterviewRequest()
    var applicantItem: ApplicantsItem? = ApplicantsItem()
    var workerId = 0
    var jobId = 0
    var interviewId = 0
    var interviewDate = ""
    private var fromMatch = false
    private var isEditLocation = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = DataBindingUtil.setContentView(this, R.layout.activity_interview_location)
        setUpToolbar()
        Utils.setUpNextButton(
            binding.layoutNext.btnNext,
            getString(R.string.next),
            binding.layoutNext.tvErrorMain,
            ""
        )
        init()
      //  binding.layoutHeaderProgressLine.selectProgressImage.setImageResource(R.drawable.location_progress_line)

        onBackPressedDispatcher.addCallback(this,onBackPressedCallback)

    }
    private val onBackPressedCallback = object : OnBackPressedCallback(true) {
        override fun handleOnBackPressed() {
            finish()
        }
    }


    private fun setUpToolbar() {
        binding.toolBar.ivBack.visibility = View.VISIBLE
        binding.toolBar.tvTitle.text = getString(R.string.send_interview_request)
        statusBarColor(R.color.white)
    }

    private fun init() {
        viewModel = ViewModelProvider(this)[ApiViewModel::class.java]
        observeLoaderAndError(viewModel)
        if (intent.hasExtra(Constants.INTENT_KEY_DATA)) {
            applicantItem = intent.serializedExtra<ApplicantsItem>(Constants.INTENT_KEY_DATA)
            request.worker_id = applicantItem?.worker_id
            request.job_id = applicantItem?.jobId
            request.interview_id = applicantItem?.interview_id
            request.interview_type = 2

            if (applicantItem?.interview_type != null && applicantItem?.interview_type == 1) {
                select(1)
            } else {
                select(2)
            }
        }
        if (intent.hasExtra(Constants.INTENT_KEY_DATA_TWO)) {
            request.interview_time = intent.getStringExtra(Constants.INTENT_KEY_DATA_TWO)
        }
        if (intent.hasExtra(Constants.INTENT_KEY_DATA_THREE)) {
            interviewDate = intent.getStringExtra(Constants.INTENT_KEY_DATA_THREE)!!
            request.interview_date = interviewDate
        }
        if (intent.hasExtra(Constants.INTENT_KEY_DATA_FOUR)) {
            fromMatch = intent.getBooleanExtra(Constants.INTENT_KEY_DATA_FOUR, false)
        }
        if (intent.hasExtra(Constants.INTENT_KEY_DATA_FIVE)) {
            interviewId = intent.getIntExtra(Constants.INTENT_KEY_DATA_FIVE, -1)
        }
        if (intent.hasExtra(Constants.INTENT_KEY_DATA_SIX)) {
            isEditLocation = intent.getBooleanExtra(Constants.INTENT_KEY_DATA_SIX, false)
        }
        if (intent.hasExtra(Constants.INTENT_KEY_DATA_SEVEN)) {
            val type = intent.getIntExtra(Constants.INTENT_KEY_DATA_SEVEN, 1)
            select(type)
        }
        if(fromMatch){
            binding.toolBar.tvTitle.text = getString(R.string.reschedule_request)
        }
    }

    override fun onClick(view: View?) {
        super.onClick(view)
        when (view?.id) {
            R.id.ivBack -> {
                finish()
            }
            R.id.cardVideo -> {
                select(1)
            }
            R.id.cardOffice -> {
                select(2)
            }
            R.id.btnNext -> {
                if (isEditLocation) {
                    if (Utils.isNetworkAvailableWithoutMessage(this)) {
                        val requestBuilder = RequestBuilder()
                        requestBuilder.interview_id = interviewId
                        requestBuilder.interview_type = request.interview_type
                        updateInterviewLocation(requestBuilder)
                    }
                } else {
                 //   interviewRequest(request)
                    resultLauncher.launch(
                        Intent(this, InterviewRequestActivity::class.java)
                            .withSerialized(Constants.INTENT_KEY_DATA, request)
                            .withSerialized(Constants.INTENT_KEY_DATA_TWO, applicantItem)
                            .putExtra(Constants.INTENT_KEY_DATA_FOUR, fromMatch)//from applicants screen on match
                    )
                    startAct(this)
                }
            }
        }
    }


    private fun updateInterviewLocation(request: RequestBuilder) {
        viewModel.updateInterviewLocation(this, request)
            .observeResource(this) {
                        if (it.data?.status != null) {
                            if (it.data.status!!) {
                                setResult(1001)
                                finish()
                                endAct(this@InterviewLocationActivity)
                            } else {
                                onInfo(it.data.message!!)
                            }
                        }
            }
    }

    private fun select(locationId: Int) {
        request.interview_type = locationId
        when (locationId) {
            1 -> {
                binding.cardVideo.strokeColor = ContextCompat.getColor(this, R.color._009AFA)
                binding.cardOffice.strokeColor = ContextCompat.getColor(this, R.color._EAEAEA)
                request.interview_type =1
                binding.cardVideo.strokeWidth =  binding.cardVideo.context.resources.getDimension(
                    R.dimen.card_stroke_selected).toInt()
                binding.cardOffice.strokeWidth =  binding.cardOffice.context.resources.getDimension(
                    R.dimen.card_stroke_unselected).toInt()
            }
            2 -> {
                binding.cardOffice.strokeColor = ContextCompat.getColor(this, R.color._009AFA)
                binding.cardVideo.strokeColor = ContextCompat.getColor(this, R.color._EAEAEA)
                binding.cardOffice.strokeWidth =  binding.cardOffice.context.resources.getDimension(
                    R.dimen.card_stroke_selected
                ).toInt()
                binding.cardVideo.strokeWidth =  binding.cardVideo.context.resources.getDimension(
                    R.dimen.card_stroke_unselected).toInt()
                request.interview_type =2
            }
        }
    }

    var resultLauncher =
        registerForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
            if (result.resultCode == 1009) {
                setResult(result.resultCode)
                finish()
            } else if (result.resultCode == 1007) {
                val data =  result.data!!.serializedExtra<InterviewRequestResponse>(Constants.INTENT_KEY_DATA)
                request.interview_date = data!!.new_interview_date
                request.interview_id = data.id
                setResult(result.resultCode)
                finish()
            } else if (result.resultCode == 1008) {
                if (result.data!!.hasExtra(Constants.INTENT_KEY_DATA)) {
                    val data =  result.data!!.serializedExtra<InterviewDetailResponse>(Constants.INTENT_KEY_DATA)
                    request.interview_date = data!!.interviewDate
                    request.interview_id = data.id
                }
            }
        }
}
