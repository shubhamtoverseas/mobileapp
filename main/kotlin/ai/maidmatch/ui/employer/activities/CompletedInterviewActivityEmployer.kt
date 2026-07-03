package ai.maidmatch.ui.employer.activities
import dagger.hilt.android.AndroidEntryPoint

import ai.maidmatch.R
import ai.maidmatch.base.BaseActivity
import ai.maidmatch.base.BaseFragment
import ai.maidmatch.databinding.ActivityCompletedInterviewEmployerBinding
import ai.maidmatch.models.ApplicantsItem
import ai.maidmatch.models.InterviewDetailResponse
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
import androidx.core.net.toUri
import androidx.databinding.DataBindingUtil
import androidx.lifecycle.ViewModelProvider

@AndroidEntryPoint
class CompletedInterviewActivityEmployer : BaseActivity() {

    lateinit var binding: ActivityCompletedInterviewEmployerBinding
    lateinit var viewModel: ApiViewModel
    var interviewId = 0

    private var interviewItem = InterviewDetailResponse()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        if (intent.hasExtra(Constants.INTENT_KEY_DATA)) {
            interviewId = intent.getIntExtra(Constants.INTENT_KEY_DATA, 0)
        }
        binding = DataBindingUtil.setContentView(this, R.layout.activity_completed_interview_employer)
        FontManager.applyLocalizedFont(binding.root,this)
        setUpToolbar()
        viewModel = ViewModelProvider(this)[ApiViewModel::class.java]
        observeLoaderAndError(viewModel)
        if (Utils.isNetworkAvailable(this)) {
            getDetails(interviewId)
        }
        onBackPressedDispatcher.addCallback(this,onBackPressedCallback)
    }
    private val onBackPressedCallback = object : OnBackPressedCallback(true) {
        override fun handleOnBackPressed() {
            finish()
        }
    }

    private fun setUpToolbar() {
        binding.toolBar.tvTitle.text = getString(R.string.completed_interview)
        binding.toolBar.ivBack.visibility = View.VISIBLE
        statusBarColor(R.color.white)
    }

    override fun onClick(view: View?) {
        super.onClick(view)
        when (view?.id) {
            R.id.btnSubmitTwo -> {
                if (Utils.isNetworkAvailableWithoutMessage(this)) {
                    interviewAgain(interviewId)
                }
            }
            R.id.ivBack -> {
              finish()
            }
            R.id.tvInterview -> {
                openProfile(workerId = interviewItem.workerId, isFromInterview = false)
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
         /*   R.id.txtChat -> {
                setResult(1006)
                finish()
                endAct(this)
            }*/
        }
    }    private fun getDetails(interviewId: Int) {
       viewModel.interviewDetail(this, interviewId)
            .observeResource(this) {
                //   binding.shimmerLayout.stopShimmer()
                //   binding.shimmerLayout.visibility = View.GONE

                if (it.data?.status != null) {
                    if (it.data.status!!) {
                        if(it.data.dataObject!=null){
                            binding.interviewDetailsLayout.visibility = View.VISIBLE
                            interviewItem = it.data.dataObject!!
                            binding.item = interviewItem
                            if(BaseFragment.isQRInterviewComplete){
                                BaseFragment.isQRInterviewComplete = false
                                openProfile(workerId = interviewItem.workerId, isFromInterview = false)
                            }
                        }else{
                            binding.llBottom.visibility = View.GONE
                        }
//                                else{
//                                    startActivity(
//                                        Intent(
//                                            this@CompletedInterviewActivityEmployer,
//                                            HomeActivityEmployer::class.java)
//                                            .putExtra(Constants.INTENT_KEY_DATA_TWO, 2)
//                                            .putExtra(Constants.INTENT_KEY_DATA_SIX, true)
//                                    )
//                                    startAct(this@CompletedInterviewActivityEmployer)
//                                    finish()
//                                }
                    } else {
                        onInfo(it.data.message!!)
                    }
                }
            }
    }


    private fun interviewAgain(interviewId: Int) {
//        val requestBuilder = InterviewRequest()
//        requestBuilder.interview_id = interviewId
//        requestBuilder.interview_type = interviewItem.interviewType
//        requestBuilder.job_id = interviewItem.jobId
//        requestBuilder.worker_id = interviewItem.workerId
//        requestBuilder.employer_id = interviewItem.employerId
//        requestBuilder.interview_date = interviewItem.interviewDate
//        requestBuilder.interview_time = interviewItem.interview_time
//        requestBuilder.is_interview_again = 1
//        requestBuilder.time_zone = TimeZone.getDefault().id

            val item = ApplicantsItem()
            item.jobId = interviewItem.jobId
            item.worker_id = interviewItem.workerId
            item.name = interviewItem.name
            item.is_interview_again = 1
            item.ageAndNationality = interviewItem.showAgeWithNationality()
            item.address = interviewItem.employer_interview_address?.branchAddress
            item.interview_type = interviewItem.interviewType
            item.cancelFlag = interviewItem.cancel_flag
            item.interview_id = interviewId
            resultLauncher.launch(
                SelectInterviewDateActivity.intent(this, applicantItem = item, fromMatch = false)
            )
            startAct(this)

    }

    var resultLauncher =
        registerForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
            if (result.resultCode == 1009) {
                setResult(1005)
                finish()
                endAct(this)
            } else if (result.resultCode == 1005) {
                setResult(1005)
                finish()
                endAct(this)
            }
        }
}
