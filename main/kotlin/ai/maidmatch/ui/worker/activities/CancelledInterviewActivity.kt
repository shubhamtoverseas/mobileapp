package ai.maidmatch.ui.worker.activities
import dagger.hilt.android.AndroidEntryPoint

import ai.maidmatch.R
import ai.maidmatch.adapters.RecyclerViewAdapter
import ai.maidmatch.api.response.InternalStatus
import ai.maidmatch.base.BaseActivity
import ai.maidmatch.databinding.ActivityCancelledInterviewBinding
import ai.maidmatch.interfaces.OnItemClickListener
import ai.maidmatch.models.ApplicantsItem
import ai.maidmatch.models.BaseModel
import ai.maidmatch.models.InterviewDetailResponse
import ai.maidmatch.models.RolesResponse
import ai.maidmatch.ui.main.activities.PromotionActivity
import ai.maidmatch.`object`.Constants
import ai.maidmatch.`object`.FontManager
import ai.maidmatch.`object`.IntentSerializationHelper.withSerialized
import ai.maidmatch.utils.Utils
import ai.maidmatch.viewmodel.ApiViewModel
import android.content.Intent
import android.os.Bundle
import android.view.View
import androidx.activity.OnBackPressedCallback
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.net.toUri
import androidx.databinding.DataBindingUtil
import androidx.lifecycle.ViewModelProvider
import androidx.recyclerview.widget.LinearLayoutManager

@AndroidEntryPoint
class CancelledInterviewActivity : BaseActivity() , OnItemClickListener<BaseModel> {

    lateinit var binding: ActivityCancelledInterviewBinding
    lateinit var viewModel: ApiViewModel
    var interviewId = 0
    private var interviewItem = InterviewDetailResponse()
    private var whatWeOfferList: ArrayList<RolesResponse> = arrayListOf()
    var linearLayoutManager: LinearLayoutManager? = null
    lateinit var adapter: RecyclerViewAdapter<BaseModel>

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = DataBindingUtil.setContentView(this, R.layout.activity_cancelled_interview)
        FontManager.applyLocalizedFont(binding.root,this)
        setupToolbar()
    }

    private fun setupToolbar() {
        binding.toolBar.tvTitle.text = ""
        binding.toolBar.ivBack.visibility = View.VISIBLE
        binding.clickListener = this
        statusBarColor(R.color.white)
        init()
        onBackPressedDispatcher.addCallback(this,onBackPressedCallback)
    }

    private fun setupRecycleView() {
        linearLayoutManager = LinearLayoutManager(this)
        binding.reusableInterviewDetailsLayout.recyclerView.layoutManager = linearLayoutManager
        adapter = RecyclerViewAdapter(whatWeOfferList, this, R.layout.item_what_we_offer)
        binding.reusableInterviewDetailsLayout.recyclerView.adapter = adapter
    }
    private val onBackPressedCallback = object : OnBackPressedCallback(true) {
        override fun handleOnBackPressed() {
            setResult(1008)
            finish()
        }
    }

    private fun init() {
        if (intent.hasExtra(Constants.INTENT_KEY_DATA)) {
            interviewId = intent.getIntExtra(Constants.INTENT_KEY_DATA, 0)
        }
        ViewModelProvider(this)[ApiViewModel::class.java].also { viewModel = it }
        observeLoaderAndError(viewModel)
        setupRecycleView()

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
                        ).setPackage(/* TODO: provide the application ID. For example: */
                            "com.google.android.apps.maps"
                        )
                        startActivity(intent)
                    }
                }
           }
            R.id.btnReschedule -> {

                if (Utils.isNetworkAvailableWithoutMessage(this)) {
                    rescheduleInterview(interviewItem)
                }else{
                    onInfo(getString(R.string.no_internet))
                }
            }
         /*   R.id.txtChat -> {
                setResult(1006)
                finish()
                endAct(this)
            }*/
        }
    }

    private fun rescheduleInterview(`object`: InterviewDetailResponse) {
        val item = ApplicantsItem()
        item.jobId = `object`.jobId
        item.worker_id = `object`.workerId
        item.employer_id = `object`.employerId
        item.interview_id = interviewId
        item.job = `object`.job
        item.headline = `object`.head_line
        item.address = `object`.nationality_info
        item.is_reschedule_again_after_cancel = 1
        resultLauncher.launch(
            Intent(
                this,
                SelectInterviewDateWorkerActivity::class.java
            ).withSerialized(
                Constants.INTENT_KEY_DATA_TWO,
                item
            ).putExtra(
                Constants.INTENT_KEY_DATA_FOUR,
                interviewId
            )

        )
        startAct(this)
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
                        binding.interviewDetailsLayout.visibility = View.VISIBLE
                        if (it.data?.status != null) {
                            if (it.data.status!!) {
                                interviewItem = it.data.dataObject!!
                                binding.toolBar.tvTitle.text = if (interviewItem.cancel_flag == "cancelled") {
                                    getString(R.string.cancelled_interview)
                                } else {
                                    getString(R.string.declined_interview)
                                }
                                binding.btnReschedule.visibility = if (interviewItem.cancel_flag == "cancelled" &&
                                    (interviewItem.is_interview_again_id == null || interviewItem.is_interview_again_id == 0)) {
                                    View.VISIBLE
                                } else {
                                    View.GONE
                                }
                                binding.item = interviewItem
                                if (interviewItem.worker_promotion_details!=null && interviewItem.worker_promotion_details!!.isNotEmpty()) {
                                    whatWeOfferList.clear()
                                    whatWeOfferList.addAll(interviewItem.worker_promotion_details!!)
                                    //noinspection NotifyDataSetChanged
                                    adapter.notifyDataSetChanged()
                                } else {
                                    binding.reusableInterviewDetailsLayout.recyclerView.visibility = View.INVISIBLE
                                    binding.reusableInterviewDetailsLayout.txtOffer.visibility = View.INVISIBLE
                                    binding.reusableInterviewDetailsLayout.ivtick.visibility = View.INVISIBLE
                                }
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


    override fun onItemClick(view: View, `object`: BaseModel) {
        when (view.id) {
            R.id.containerMain -> {
               val whatWeOfferItems = `object` as RolesResponse

                startActivity(
                    Intent(this@CancelledInterviewActivity, PromotionActivity::class.java)
                        .putExtra(Constants.INTENT_KEY_DATA,  whatWeOfferItems.item)
                        .putExtra(Constants.INTENT_KEY_DATA_TWO,  whatWeOfferItems.description)
                )
                startAct(this@CancelledInterviewActivity)
            }
        }
    }

    var resultLauncher =
        registerForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
            if (result.resultCode == 1009) {
                startActivity(
                    Intent(
                        this@CancelledInterviewActivity,
                        HomeActivity::class.java
                    ).putExtra(
                        Constants.INTENT_KEY_DATA_SIX, true
                    )
                )
                startAct(this@CancelledInterviewActivity)
                finish()
                endAct(this)
            }
            else if (result.resultCode == 1005) {
            startActivity(
                Intent(
                    this@CancelledInterviewActivity,
                    HomeActivity::class.java
                ).putExtra(
                    Constants.INTENT_KEY_DATA_SIX, true
                )
            )
            startAct(this@CancelledInterviewActivity)
            finish()
            endAct(this)
           }
        }
}
