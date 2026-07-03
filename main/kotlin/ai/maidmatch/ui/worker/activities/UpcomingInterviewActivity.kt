package ai.maidmatch.ui.worker.activities
import dagger.hilt.android.AndroidEntryPoint

import ai.maidmatch.R
import ai.maidmatch.adapters.RecyclerViewAdapter
import ai.maidmatch.api.request.InterviewRequest
import ai.maidmatch.api.response.InternalStatus
import ai.maidmatch.base.BaseActivity
import ai.maidmatch.databinding.ActivityUpcomingInterviewBinding
import ai.maidmatch.interfaces.OnItemClickListener
import ai.maidmatch.models.ApplicantsItem
import ai.maidmatch.models.BaseModel
import ai.maidmatch.models.InterviewDetailResponse
import ai.maidmatch.models.MyExtraData
import ai.maidmatch.models.RolesResponse
import ai.maidmatch.`object`.Constants
import ai.maidmatch.`object`.FontManager
import ai.maidmatch.`object`.IntentSerializationHelper.withSerialized
import ai.maidmatch.ui.dialogs.DialogInterviewLocation
import ai.maidmatch.ui.main.activities.PromotionActivity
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
import androidx.recyclerview.widget.LinearLayoutManager

@AndroidEntryPoint
class UpcomingInterviewActivity : BaseActivity(), OnItemClickListener<BaseModel> {

    lateinit var binding: ActivityUpcomingInterviewBinding
    lateinit var viewModel: ApiViewModel
    var interviewId = 0
    var workerId = 0
    private var interviewItem = InterviewDetailResponse()
    var requestBuilder = InterviewRequest()
    private val requestTagInterviewLocation = 2001
    private val requestTagLocationChange = 2002
    var linearLayoutManager: LinearLayoutManager? = null
    lateinit var adapter: RecyclerViewAdapter<BaseModel>
    private var whatWeOfferList: ArrayList<RolesResponse> = arrayListOf()
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = DataBindingUtil.setContentView(this, R.layout.activity_upcoming_interview)
        FontManager.applyLocalizedFont(binding.root,this)
        setupToolbar()
    }

    private fun setupToolbar() {
        if (intent.hasExtra(Constants.INTENT_KEY_DATA)) {
            interviewId = intent.getIntExtra(Constants.INTENT_KEY_DATA, 0)
        }
        if (intent.hasExtra(Constants.INTENT_KEY_DATA_THREE)) {
            workerId = intent.getIntExtra(Constants.INTENT_KEY_DATA_THREE, 0)
        }
        binding.toolBar.tvTitle.text = getString(R.string.upcoming_interview)
        binding.toolBar.ivBack.visibility = View.VISIBLE
        binding.clickListener = this
        statusBarColor(R.color.white)
        init()
        onBackPressedDispatcher.addCallback(this,onBackPressedCallback)
    }

    private val onBackPressedCallback = object : OnBackPressedCallback(true) {
        override fun handleOnBackPressed() {
            setResult(1008)
            finish()
        }
    }

    private fun init(){
        viewModel = ViewModelProvider(this)[ApiViewModel::class.java]
        observeLoaderAndError(viewModel)
        setupRecycleView()
        if (Utils.isNetworkAvailable(this)) {
            getDetails(interviewId)
        }
    }
    private fun setupRecycleView() {
        linearLayoutManager = LinearLayoutManager(this)
        binding.reusableInterviewDetailsLayout.recyclerView.layoutManager = linearLayoutManager
        adapter = RecyclerViewAdapter(whatWeOfferList, this, R.layout.item_what_we_offer)
        binding.reusableInterviewDetailsLayout.recyclerView.adapter = adapter
    }

    override fun onClick(view: View?) {
        super.onClick(view)
        when (view?.id) {
            R.id.google_meet_txt -> {
                joinGoogleMeet(interviewItem.googleMeetLink!!)
            }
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
                            interviewItem.employer_interview_address?.branch_google_map_link!!.toUri()
                        ).setPackage(
                            "com.google.android.apps.maps"
                        )
                        startActivity(intent)
                    }
                }
            }
            R.id.btnCancel -> {
                yesNoOnInfo(
                    resources.getString(R.string.confirm),
                    resources.getString(R.string.are_you_sure_cancel_interview),
                    resources.getString(R.string.no),
                    resources.getString(R.string.yes),
                    this,
                    1003
                )
            }
            R.id.btnReschedule -> {
                rescheduleInterview(interviewItem)
            }
         /*   R.id.txtChat -> {
                setResult(1006)
                finish()
                endAct(this)
            }*/
            R.id.ivedit -> {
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
            requestBuilder.interview_type =  extraData.valueInt
            requestBuilder.interview_id = interviewItem.id
            interviewLocationConfirm(requestBuilder)
        }else if(isOk && tag == requestTagLocationChange){
            getDetails(interviewId)
        }
    }
    private fun interviewLocationConfirm(request: InterviewRequest) {
        viewModel.interviewLocationChangeRequest(this, request)
            .observeResource(this) {
                        if (it.data?.status != null) {
                            if (it.data.status!!) {
                                  onInfo("",it.data.message!!,"OK",this, requestTagLocationChange)
                            } else {
                                onInfo(it.data.message!!)
                            }
                        }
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

        resultLauncher.launch(
            Intent(this, SelectInterviewDateWorkerActivity::class.java)
                .withSerialized(Constants.INTENT_KEY_DATA_TWO, item)
                  .putExtra(Constants.INTENT_KEY_DATA_FOUR, interviewId)
                .putExtra(Constants.INTENT_KEY_DATA_THREE, `object`.interviewDate))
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

                        if (it.data?.status != null) {
                            if (it.data.status!!) {
                                if(it.data.dataObject!=null) {
                                    interviewItem = it.data.dataObject!!

                                    if(interviewItem.completed_at!=null){
                                        val intent = Intent(this@UpcomingInterviewActivity, CompletedInterviewActivity::class.java)
                                        intent.putExtra(Constants.INTENT_KEY_DATA, interviewItem.id)
                                        startActivity(intent)
                                        finish()
                                    }
                                    else{
                                        binding.nestedScroll.visibility = View.VISIBLE
                                        binding.bottomLayout.visibility = View.VISIBLE
                                        binding.item = interviewItem
                                        if (interviewItem.worker_promotion_details != null && interviewItem.worker_promotion_details!!.isNotEmpty()) {
                                            whatWeOfferList.clear()
                                            whatWeOfferList.addAll(interviewItem.worker_promotion_details!!)
                                            //noinspection NotifyDataSetChanged
                                            adapter.notifyDataSetChanged()
                                        } else {
                                            binding.reusableInterviewDetailsLayout.recyclerView.visibility =
                                                View.GONE
                                            binding.reusableInterviewDetailsLayout.txtOffer.visibility =
                                                View.GONE
                                            binding.reusableInterviewDetailsLayout.ivtick.visibility =
                                                View.GONE
                                        }
                                    }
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

    private fun cancelInterview(interviewId: Int) {
        val request = InterviewRequest()
        request.interview_id = interviewId
        request.status = 2
        request.cancelFlag = "cancelled"
        viewModel.acceptDeclineCancelInterview(this, request)
            .observeResource(this) {
                        if (it.data?.status != null) {
                            if (it.data.status!!) {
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
                                endAct(this)
                            }
                        }
            }
    }
    var resultLauncher =
        registerForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
            if (result.resultCode == 1009) {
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
                endAct(this)
            }else if (result.resultCode == 1001) {
                if (Utils.isNetworkAvailable(this)) {
                    getDetails(interviewId)
                }
            }
        }

    override fun onItemClick(view: View, `object`: BaseModel) {

            when (view.id) {
                R.id.containerMain -> {
                    val whatWeOfferItems = `object` as RolesResponse

                    startActivity(
                        Intent(this@UpcomingInterviewActivity, PromotionActivity::class.java)
                            .putExtra(Constants.INTENT_KEY_DATA,  whatWeOfferItems.item)
                           .putExtra(Constants.INTENT_KEY_DATA_TWO,  whatWeOfferItems.description)
                    )
                    startAct(this@UpcomingInterviewActivity)
                }
            }
    }
}
