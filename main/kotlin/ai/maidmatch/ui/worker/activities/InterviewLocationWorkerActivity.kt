package ai.maidmatch.ui.worker.activities
import dagger.hilt.android.AndroidEntryPoint

import ai.maidmatch.R
import ai.maidmatch.api.request.InterviewRequest
import ai.maidmatch.api.request.RequestBuilder
import ai.maidmatch.api.response.InternalStatus
import ai.maidmatch.base.BaseActivity
import ai.maidmatch.databinding.ActivityInterviewLocationBinding
import ai.maidmatch.models.ApplicantsItem
import ai.maidmatch.`object`.Constants
import ai.maidmatch.`object`.IntentSerializationHelper.serializedExtra
import ai.maidmatch.`object`.IntentSerializationHelper.withSerialized
import ai.maidmatch.utils.Utils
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
class InterviewLocationWorkerActivity : BaseActivity(), View.OnClickListener {

    private lateinit var binding: ActivityInterviewLocationBinding
    private lateinit var viewModel: ApiViewModel
    private var interviewRequest = InterviewRequest()
    private var applicantItem: ApplicantsItem? = null
    private var interviewId = 0
    private var fromMatch = false
    private var isEditLocation = false

    private val resultLauncher =
        registerForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
            when (result.resultCode) {
                RESULT_CODE_1009, RESULT_CODE_1007, RESULT_CODE_1006 -> {
                    setResult(result.resultCode)
                    finish()
                }
            }
     }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = DataBindingUtil.setContentView(this, R.layout.activity_interview_location)
        viewModel = ViewModelProvider(this)[ApiViewModel::class.java]
        setUpToolbar()
        setupNextButton()
        initData()

        // Set click listeners
        binding.toolBar.ivBack.setOnClickListener(this)
        binding.cardVideo.setOnClickListener(this)
        binding.cardOffice.setOnClickListener(this)
        binding.layoutNext.btnNext.setOnClickListener(this)

        // Handle back press
        onBackPressedDispatcher.addCallback(this, object : OnBackPressedCallback(true) {
            override fun handleOnBackPressed() {
                finish()
            }
        })
    }

    private fun setupNextButton() {
        Utils.setUpNextButton(
            binding.layoutNext.btnNext,
            getString(R.string.next),
            binding.layoutNext.tvErrorMain,
            ""
        )
    }

    private fun setUpToolbar() {
        binding.toolBar.ivBack.visibility = View.VISIBLE
        binding.toolBar.tvTitle.text = getString(R.string.interview_location)
        binding.txtVideoInterview.text = getString(R.string.interview_remotely_by_video_or_phone)
        statusBarColor(R.color.white)
    }

    private fun initData() {
        intent.serializedExtra<InterviewRequest>(Constants.INTENT_KEY_DATA)?.let {
            interviewRequest = it
        }
        interviewId = intent.getIntExtra(Constants.INTENT_KEY_DATA_THREE, 0)
        intent.serializedExtra<ApplicantsItem>(Constants.INTENT_KEY_DATA_TWO)?.let {
            applicantItem = it
            interviewRequest.apply {
                worker_id = applicantItem?.worker_id ?: 0
                job_id = applicantItem?.jobId ?: 0
                interview_type = 2
            }
        }
        fromMatch = intent.getBooleanExtra(Constants.INTENT_KEY_DATA_FOUR, false)
    }

    override fun onClick(view: View?) {
        when (view?.id) {
            R.id.ivBack -> finish()
            R.id.cardVideo -> selectInterviewLocation(1)
            R.id.cardOffice -> selectInterviewLocation(2)
            R.id.btnNext -> handleNextClick()
        }
    }

    private fun selectInterviewLocation(locationId: Int) {
        interviewRequest.interview_type = locationId
        when (locationId) {
            1 -> {
                binding.cardVideo.apply {
                    strokeColor = ContextCompat.getColor(context, R.color._009AFA)
                    strokeWidth = context.resources.getDimension(R.dimen.card_stroke_selected).toInt()
                }
                binding.cardOffice.apply {
                    strokeColor = ContextCompat.getColor(context, R.color._EAEAEA)
                    strokeWidth = context.resources.getDimension(R.dimen.card_stroke_unselected).toInt()
                }
            }
            2 -> {
                binding.cardOffice.apply {
                    strokeColor = ContextCompat.getColor(context, R.color._009AFA)
                    strokeWidth = context.resources.getDimension(R.dimen.card_stroke_selected).toInt()
                }
                binding.cardVideo.apply {
                    strokeColor = ContextCompat.getColor(context, R.color._EAEAEA)
                    strokeWidth = context.resources.getDimension(R.dimen.card_stroke_unselected).toInt()
                }
            }
        }
    }

    private fun handleNextClick() {
        if (isEditLocation) {
            if (Utils.isNetworkAvailableWithoutMessage(this)) {
                val requestBuilder = RequestBuilder().apply {
                    interview_id = interviewRequest.interview_id
                    interview_type = interviewRequest.interview_type
                }
                updateInterviewLocation(requestBuilder)
            }
        } else {
            val intent = Intent(this, InterviewRequestActivityWorker::class.java).apply {
                withSerialized(Constants.INTENT_KEY_DATA, interviewRequest)
                withSerialized(Constants.INTENT_KEY_DATA_TWO, applicantItem)
                putExtra(Constants.INTENT_KEY_DATA_THREE, interviewId)
                putExtra(Constants.INTENT_KEY_DATA_FOUR, fromMatch)
            }
            resultLauncher.launch(intent)
            startAct(this)
        }
    }

    private fun updateInterviewLocation(requestBuilder: RequestBuilder) {
        viewModel.updateInterviewLocation(this, requestBuilder).observe(this) { result ->
            when (result.internalStatus) {
                InternalStatus.LOADING -> enableLoadingBar(true)
                InternalStatus.SUCCESS -> {
                    enableLoadingBar(false)
                    if (result.data?.status == true) {
                        setResult(RESULT_CODE_SUCCESS)
                        finish()
                        endAct(this@InterviewLocationWorkerActivity)
                    }
                    else {
                        result.data?.message?.let { onInfo(it) }
                    }
                }
                InternalStatus.ERROR -> {
                    enableLoadingBar(false)
                    processError(result.errorMessage, result.exception, result.statusCode)
                }

                InternalStatus.IDLE -> { /* No Operation */ }
            }
        }
    }
    companion object {
       const val RESULT_CODE_SUCCESS = 1001
        const val RESULT_CODE_1009 = 1009
        const val RESULT_CODE_1007 = 1007
        const val RESULT_CODE_1006 = 1006
    }
}
