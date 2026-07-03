package ai.maidmatch.ui.worker.activities
import dagger.hilt.android.AndroidEntryPoint

import ai.maidmatch.R
import ai.maidmatch.base.BaseActivity
import ai.maidmatch.base.BaseFragment
import ai.maidmatch.databinding.ActivityCompletedInterviewBinding
import ai.maidmatch.models.InterviewDetailResponse
import ai.maidmatch.`object`.Constants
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
class CompletedInterviewActivity : BaseActivity() {

    lateinit var binding: ActivityCompletedInterviewBinding
    lateinit var viewModel: ApiViewModel
    var interviewId = 0
    private var interviewItem = InterviewDetailResponse()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = DataBindingUtil.setContentView(this, R.layout.activity_completed_interview)
        setupToolbar()
        init()
        onBackPressedDispatcher.addCallback(this,onBackPressedCallback)
    }
    private val onBackPressedCallback = object : OnBackPressedCallback(true) {
        override fun handleOnBackPressed() {
            setResult(1008)
            finish()
        }
    }
    private fun setupToolbar() {
        binding.toolBar.tvTitle.text = getString(R.string.completed_interview)
        binding.toolBar.ivBack.visibility = View.VISIBLE
        binding.clickListener = this
        statusBarColor(R.color.white)
    }
    private fun init() {
        if (intent.hasExtra(Constants.INTENT_KEY_DATA)) {
            interviewId = intent.getIntExtra(Constants.INTENT_KEY_DATA, 0)
        }
        viewModel = ViewModelProvider(this)[ApiViewModel::class.java]
        observeLoaderAndError(viewModel)
        if (Utils.isNetworkAvailable(this)) {
            getDetails(interviewId)
        }
    }
    override fun onClick(view: View?) {
        super.onClick(view)
        when (view?.id) {
            R.id.ivBack -> {
                setResult(1008)
                finish()
            }
            R.id.btnJObDetails -> {
                openJobDetails(jobId = interviewItem.jobId, isFromChat = true)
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
      /*      R.id.txtChat -> {
                setResult(1006)
                finish()
                endAct(this)
            }*/
        }
    }

    private fun getDetails(interviewId: Int) {
        viewModel.interviewDetail(this, interviewId)
            .observeResource(this) {
                binding.reusableInterviewDetailsLayout.recyclerView.visibility = View.GONE
                binding.reusableInterviewDetailsLayout.txtOffer.visibility = View.GONE
                binding.reusableInterviewDetailsLayout.ivtick.visibility = View.GONE
                if (it.data?.status != null) {
                    if (it.data.status!!) {
                        if(it.data.dataObject!=null) {
                            binding.interviewDetailsLayout.visibility = View.VISIBLE
                            interviewItem = it.data.dataObject!!
                            binding.item = interviewItem
                            if (BaseFragment.isQRInterviewComplete) {
                                BaseFragment.isQRInterviewComplete = false
                                openJobDetails(jobId = interviewItem.jobId, isFromChat = true)
                            }
                        }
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
            }
        }
}






