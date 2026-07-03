package ai.maidmatch.ui.worker.activities
import dagger.hilt.android.AndroidEntryPoint

import ai.maidmatch.R
import ai.maidmatch.adapters.RecyclerViewAdapter
import ai.maidmatch.api.request.InterviewRequest
import ai.maidmatch.api.response.InternalStatus
import ai.maidmatch.base.BaseActivity
import ai.maidmatch.databinding.ActivityInvitedInterviewBinding
import ai.maidmatch.interfaces.OnItemClickListener
import ai.maidmatch.models.ApplicantsItem
import ai.maidmatch.models.BaseModel
import ai.maidmatch.models.InterviewDetailResponse
import ai.maidmatch.models.MyExtraData
import ai.maidmatch.models.RolesResponse
import ai.maidmatch.ui.dialogs.DialogInterviewLocation
import ai.maidmatch.ui.main.activities.PromotionActivity
import ai.maidmatch.`object`.Constants
import ai.maidmatch.`object`.IntentSerializationHelper.withSerialized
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
class InvitedInterviewActivity : BaseActivity(), OnItemClickListener<BaseModel> {

    lateinit var binding: ActivityInvitedInterviewBinding
    lateinit var viewModel: ApiViewModel
    private var interviewId = 0

    private var interviewItem = InterviewDetailResponse()
    private var request = InterviewRequest()
    private var applicantItem = ApplicantsItem()
    private val changeInterviewMode = 2001

    private val requestDeclineAcceptInterview = 2003
    var linearLayoutManager: LinearLayoutManager? = null
    lateinit var adapter: RecyclerViewAdapter<BaseModel>
    private var whatWeOfferList: ArrayList<RolesResponse> = arrayListOf()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = DataBindingUtil.setContentView(this, R.layout.activity_invited_interview)
        setupToolbar()
        onBackPressedDispatcher.addCallback(this,onBackPressedCallback)
    }
    private val onBackPressedCallback = object : OnBackPressedCallback(true) {
        override fun handleOnBackPressed() {
            setResult(1008)
            finish()
        }
    }
    private fun setupToolbar() {
        binding.toolBar.tvTitle.text = getString(R.string.invitation_to_interview)
        binding.toolBar.ivBack.visibility = View.VISIBLE
        binding.clickListener = this
        statusBarColor(R.color.white)
        init()
    }
    private fun setupRecycleView() {
        linearLayoutManager = LinearLayoutManager(this)
        binding.reusableInterviewDetailsLayout.recyclerView.layoutManager = linearLayoutManager
        adapter = RecyclerViewAdapter(whatWeOfferList, this, R.layout.item_what_we_offer)
        binding.reusableInterviewDetailsLayout.recyclerView.adapter = adapter
    }
    private fun init() {
        if (intent.hasExtra(Constants.INTENT_KEY_DATA)) {
            interviewId = intent.getIntExtra(Constants.INTENT_KEY_DATA, 0)
        }
        viewModel = ViewModelProvider(
            this)[ApiViewModel::class.java]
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
                    if (interviewItem.employer_interview_address != null) {
                       val geoUri = interviewItem.employer_interview_address?.branch_google_map_link
                        val intent = Intent(
                            Intent.ACTION_VIEW,
                            geoUri!!.toUri()
                        ).setPackage(
                            "com.google.android.apps.maps"
                        )
                        startActivity(intent)
                    }
            }
            R.id.btnDecline -> {
                yesNoOnInfo(getString(R.string.confirm),getString(R.string.are_you_sure_you_want_to_decline_this_interview_will_get_cancelled_once_declined
                ),"",
                    "",this,requestDeclineAcceptInterview)
            }
            R.id.btnAccept -> {
                val requestBuilder = InterviewRequest()
                requestBuilder.interview_id = interviewId
                requestBuilder.status = 1
                acceptDeclineCancelInterview(requestBuilder)

            }
            R.id.btnSuggested -> {
              rescheduleInterview()
            }
            R.id.ivedit -> {
                val dialog = DialogInterviewLocation(
                    this,
                    changeInterviewMode,
                    getString(R.string.interview_location),  interviewItem.interviewType!!
                )
                dialog.show(supportFragmentManager, "")
            }
        }
    }

    override fun onDialogClick(isOk: Boolean, tag: Int, extraData: MyExtraData) {
        super.onDialogClick(isOk, tag, extraData)

        if (isOk && tag == requestDeclineAcceptInterview) {
            if(extraData.type=="1"){
                val requestBuilder = InterviewRequest()
                requestBuilder.interview_id = interviewId
                requestBuilder.status = 2
                requestBuilder.cancelFlag = "declined"
                acceptDeclineCancelInterview(requestBuilder)
            }else{
                rescheduleInterview()
            }
        }
        else if (isOk && tag == changeInterviewMode) {
            val requestBuilder = InterviewRequest()
            requestBuilder.interview_type = extraData.valueInt
            requestBuilder.interview_id = interviewId
            changeInterviewLocation(requestBuilder)
        }
    }
    private fun changeInterviewLocation(request: InterviewRequest) {
        viewModel.interviewLocationChangeRequest(this, request)
            .observeResource(this) {
                        if (it.data?.status != null) {
                            if (it.data.status!!) {
                                init()
                            } else {
                                onInfo(it.data.message!!)
                            }
                        }
            }
    }
    private fun rescheduleInterview() {
        request.worker_id = interviewItem.workerId
        request.job_id = interviewItem.jobId
        request.employer_id = interviewItem.employerId
        request.interview_type = interviewItem.interviewType
        request.interview_date = interviewItem.interviewDate
        request.interview_id = interviewItem.id
        applicantItem.jobId = interviewItem.jobId
        applicantItem.worker_id = interviewItem.workerId
        applicantItem.employer_id = interviewItem.employerId
        applicantItem.interview_type = interviewItem.interviewType
        applicantItem.interview_id =  interviewItem.id
        applicantItem.job = interviewItem.job
        resultLauncher.launch(
            Intent(this, SelectInterviewDateWorkerActivity::class.java)
                .withSerialized(Constants.INTENT_KEY_DATA, request)
                .withSerialized(Constants.INTENT_KEY_DATA_TWO, applicantItem)
                .putExtra(Constants.INTENT_KEY_DATA_FOUR,  applicantItem.interview_id)
        )
        startAct(this)
    }

    private fun acceptDeclineCancelInterview(request: InterviewRequest) {
        viewModel.acceptDeclineCancelInterview(this, request)
            .observeResource(this) {
                        if (it.data?.status != null) {
                            if (it.data.status!!) {

                                startActivity(
                                    Intent(
                                        this@InvitedInterviewActivity,
                                        HomeActivity::class.java
                                    ).putExtra(
                                        Constants.INTENT_KEY_DATA_SIX, true
                                    )
                                )
                                startAct(this@InvitedInterviewActivity)
                                finish()
                                endAct(this)
                             //  onInfo("",it.data.message!!,"OK",this, redirectHomeInterview)
                            } else {
                                onInfo(it.data.message!!)
                            }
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

                        if (it.data?.status != null) {
                            if (it.data.status!!) {
                                interviewItem = it.data.dataObject!!

                                if(interviewItem.completed_at!=null){
                                    val intent = Intent(this@InvitedInterviewActivity, CompletedInterviewActivity::class.java)
                                    intent.putExtra(Constants.INTENT_KEY_DATA, interviewItem.id)
                                    startActivity(intent)
                                    finish()
                                }
                                else {
                                    binding.interviewDetailsLayout.visibility = View.VISIBLE
                                    binding.bottomLayout.visibility = View.VISIBLE
                                    binding.item = interviewItem
                                    if (interviewItem.worker_promotion_details != null && interviewItem.worker_promotion_details!!.isNotEmpty()) {
                                        whatWeOfferList.clear()
                                        whatWeOfferList.addAll(interviewItem.worker_promotion_details!!)
                                        //noinspection NotifyDataSetChanged
                                        adapter.notifyDataSetChanged()
                                    } else {
                                        binding.reusableInterviewDetailsLayout.recyclerView.visibility =
                                            View.INVISIBLE
                                        binding.reusableInterviewDetailsLayout.txtOffer.visibility =
                                            View.INVISIBLE
                                        binding.reusableInterviewDetailsLayout.ivtick.visibility =
                                            View.INVISIBLE
                                    }
                                    if (interviewItem.rescheduleBy == getIntDataFromPreferences(
                                            Constants.PREFERENCE_KEY_USER_ID
                                        )
                                    ) {
                                        binding.btnAccept.visibility = View.GONE
                                        binding.btnDecline.visibility = View.GONE
                                    } else {
                                        binding.btnAccept.visibility = View.VISIBLE
                                        binding.btnDecline.visibility = View.VISIBLE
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

    override fun onItemClick(view: View, `object`: BaseModel) {

        when (view.id) {
            R.id.containerMain -> {
                val whatWeOfferItems = `object` as RolesResponse

                startActivity(
                    Intent(this@InvitedInterviewActivity, PromotionActivity::class.java)
                        .putExtra(Constants.INTENT_KEY_DATA,  whatWeOfferItems.item)
                        .putExtra(Constants.INTENT_KEY_DATA_TWO,  whatWeOfferItems.description)
                )
                startAct(this@InvitedInterviewActivity)
            }
        }
    }
    var resultLauncher =
        registerForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
            if (result.resultCode == 1009) {
                startActivity(
                    Intent(
                        this@InvitedInterviewActivity,
                        HomeActivity::class.java
                    ).putExtra(
                        Constants.INTENT_KEY_DATA_SIX, true
                    )
                )
                startAct(this@InvitedInterviewActivity)
                finish()
                endAct(this)
            } else if (result.resultCode == 1001) {
                if (Utils.isNetworkAvailable(this)) {
                   getDetails(interviewId)
                }
            } else if (result.resultCode == 1006) {
                setResult(result.resultCode)
                finish()
            }
        }
}
