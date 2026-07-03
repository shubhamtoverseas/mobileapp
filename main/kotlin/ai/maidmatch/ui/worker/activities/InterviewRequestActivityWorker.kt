package ai.maidmatch.ui.worker.activities
import dagger.hilt.android.AndroidEntryPoint

import ai.maidmatch.R
import ai.maidmatch.adapters.RecyclerViewAdapter
import ai.maidmatch.api.request.InterviewRequest
import ai.maidmatch.api.response.InternalStatus
import ai.maidmatch.base.BaseActivity
import ai.maidmatch.databinding.ActivityRescheduledRequestWorkerBinding
import ai.maidmatch.interfaces.OnItemClickListener
import ai.maidmatch.models.ApplicantsItem
import ai.maidmatch.models.BaseModel
import ai.maidmatch.models.InterviewDetailResponse
import ai.maidmatch.models.MyExtraData
import ai.maidmatch.models.RolesResponse
import ai.maidmatch.models.WorkerItems
import ai.maidmatch.ui.employer.activities.ThankYouActivityInterviewRequest
import ai.maidmatch.utils.observeResource
import ai.maidmatch.`object`.Constants
import ai.maidmatch.`object`.IntentSerializationHelper.serializedExtra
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
import androidx.recyclerview.widget.LinearLayoutManager
import java.util.TimeZone

@AndroidEntryPoint
class InterviewRequestActivityWorker : BaseActivity(), OnItemClickListener<BaseModel> {

    lateinit var binding: ActivityRescheduledRequestWorkerBinding
    var request: InterviewRequest? = InterviewRequest()
    lateinit var viewModel: ApiViewModel
    lateinit var userModel: UserViewModel
    var applicantItem = ApplicantsItem()
    private var interviewDetailResponse = InterviewDetailResponse()
    private var fromMatch = false
    private val requestTagLocationChange = 2002
    private val requestTagInterviewLocation = 2001
    var interviewId =0
    var linearLayoutManager: LinearLayoutManager? = null
    lateinit var adapter: RecyclerViewAdapter<BaseModel>
    private var whatWeOfferList: ArrayList<RolesResponse> = arrayListOf()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = DataBindingUtil.setContentView(this, R.layout.activity_rescheduled_request_worker)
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
        binding.toolBar.ivBack.visibility = View.VISIBLE
        binding.toolBar.tvTitle.text = getString(R.string.reschedule_request)
        binding.clickListener = this
        statusBarColor(R.color.white)
        setupRecycleView()
    }
    private fun setupRecycleView() {
        linearLayoutManager = LinearLayoutManager(this)
        binding.recyclerView.layoutManager = linearLayoutManager
        adapter = RecyclerViewAdapter(whatWeOfferList, this, R.layout.item_what_we_offer)
        binding.recyclerView.adapter = adapter
    }
    private fun init() {
        viewModel = ViewModelProvider(this)[ApiViewModel::class.java]
        observeLoaderAndError(viewModel)
        userModel = ViewModelProvider(this)[UserViewModel::class.java]
        observeLoaderAndError(userModel)
        if (intent.hasExtra(Constants.INTENT_KEY_DATA)) {
            request = intent.serializedExtra<InterviewRequest>(Constants.INTENT_KEY_DATA)

            binding.item = request
        }
        if (intent.hasExtra(Constants.INTENT_KEY_DATA_TWO)) {
            applicantItem = intent.serializedExtra<ApplicantsItem>(Constants.INTENT_KEY_DATA_TWO)!!
            val interviewRequest = InterviewRequest()
            interviewRequest.job_id = request!!.job_id
            interviewRequest.worker_id =getIntDataFromPreferences(Constants.PREFERENCE_KEY_ID)  //703
            interviewRequest.employer_id = applicantItem.employer_id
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
                            binding.twoButtonLayout.visibility = View.VISIBLE
                            if (it.data?.status != null) {
                                if (it.data.status!!) {
                                    if (it.data.dataObject!=null) {
                                        interviewDetailResponse = it.data.dataObject!!

                                        val items = WorkerItems()
                                        items.head_line = interviewDetailResponse.head_line
                                        items.image = interviewDetailResponse.skill?.get(0)?.color_image
                                        items.ageNationality= interviewDetailResponse.employer_nationality_info +" "+getString(R.string.family)

                                        binding.date.text = request!!.showDate()
                                      if(interviewDetailResponse.employer_interview_address!=null) {
                                          items.address = interviewDetailResponse.employer_interview_address!!.branchAddress
                                          binding.directionsLayout.text =  getString(R.string.get_directions)
                                          binding.directionsLayout.visibility = View.VISIBLE
                                      }else {
                                          binding.directionsLayout.visibility = View.GONE
                                          items.address = ""
                                        }
                                        if(interviewDetailResponse.district_info!=null){
                                            items.district = interviewDetailResponse.district_info!!.name
                                        }
                                        else {
                                            items.district = ""
                                        }
                                        if(interviewDetailResponse.agencyDetails!=null){
                                            items.agencyDetails = interviewDetailResponse.agencyDetails
                                        }
                                        if(interviewDetailResponse.csOwnerInfo!=null){
                                            items.csOwnerInfo = interviewDetailResponse.csOwnerInfo
                                        }
                                        if(interviewDetailResponse.jobReferenceId!=null){
                                            items.jobReferenceId = interviewDetailResponse.jobReferenceId
                                        }
                                        applicantItem.workerItems = items
                                        binding.applicant = applicantItem
                                        if (interviewDetailResponse.worker_promotion_details!=null) {
                                            whatWeOfferList.clear()
                                            whatWeOfferList.addAll(interviewDetailResponse.worker_promotion_details!!)
                                            //noinspection NotifyDataSetChanged
                                            adapter.notifyDataSetChanged()
                                        } else {
                                            binding.recyclerView.visibility = View.INVISIBLE
                                            binding.txtOffer.visibility = View.INVISIBLE
                                            binding.ivtick.visibility = View.INVISIBLE
                                        }
                                        if(request!!.interview_type==2) {
                                            if(interviewDetailResponse.employer_interview_address!=null) {
                                                binding.txtAddressLocation.text =
                                                interviewDetailResponse.employer_interview_address!!.branchAddress
                                            }
                                        }else {
                                            binding.directionsLayout.visibility = View.GONE
                                            binding.txtAddressLocation.text = getString(R.string.video_interview)
                                        }

                                    }
                                }
                            }
                        }

                        InternalStatus.ERROR -> {
                            enableLoadingBar(false)
                            binding.shimmerLayout.stopShimmer()
                            binding.shimmerLayout.visibility = View.GONE
                            binding.interviewDetailsLayout.visibility = View.GONE
                            binding.twoButtonLayout.visibility = View.GONE
                            processError(it.errorMessage, it.exception, it.statusCode)
                        }

                        InternalStatus.IDLE -> {
                        }
                    }
                }
            binding.applicant = applicantItem

        }
        if (intent.hasExtra(Constants.INTENT_KEY_DATA_THREE)) {
            interviewId = intent.getIntExtra(Constants.INTENT_KEY_DATA_THREE, 0)
        }
        if (intent.hasExtra(Constants.INTENT_KEY_DATA_FOUR)) {
            fromMatch = intent.getBooleanExtra(Constants.INTENT_KEY_DATA_FOUR, false)
        }

        if(request?.interview_type==2) {
            if(request?.interviewAddress!=null){
                binding.txtAddressLocation.text = request?.interviewAddress
                binding.directionsLayout.visibility = View.VISIBLE
            }
            else {
                binding.directionsLayout.visibility = View.GONE
            }
        }
        else {
            binding.txtAddressLocation.text = getString(R.string.video_interview)
            if(!isLocalWorker()){
                binding.editLocation.visibility = View.GONE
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
                openJobDetails(jobId = request?.job_id, isFromChat = true)
            }
            R.id.ivEditDateTime -> {
                setResult(1007)
                finish()
            }
            R.id.edit_location -> {
                //setResult(1008)
                finish()
//                val dialog = DialogInterviewLocation(
//                    this,
//                    REQUEST_TAG_INTERVIEW_LOCATION,
//                    getString(R.string.interview_location)
//                )
//                dialog.show(supportFragmentManager, "")
            }
            R.id.btnCancel -> {
                //1= Confirm, 2= Cancel
//                val requestBuilder = RequestBuilder()
//                requestBuilder.interview_id = request?.id
//                requestBuilder.is_confirm = 2
//                interviewConfirm(request?)
                endAct(this)
                finish()
            }
            R.id.btnConfirm -> {
                //1= Confirm, 2= Cancel
                val requestItem = InterviewRequest()
                if(applicantItem.is_reschedule_again_after_cancel==1) {
                    requestItem.interview_date = request?.interview_date
                    requestItem.interview_time = request?.interview_time
                    requestItem.interview_type = request?.interview_type
                    requestItem.time_zone = TimeZone.getDefault().id
                    requestItem.employer_id =  applicantItem.employer_id
                    requestItem.job_id =applicantItem.jobId
                    requestItem.interview_id = interviewId
                    requestItem.is_reschedule_again_after_cancel = 1
                    requestItem.worker_id =getIntDataFromPreferences(Constants.PREFERENCE_KEY_ID)
                    viewModel.interviewConfirm(this, requestItem)
                        .observeResource(this) {
                                if (it.data?.status != null) {
                                    if (it.data.status!!) {
                                        if (it.data.message == "Interview request sent successfully") {
                                            //    response = it.data.dataObject!!
                                            showSuccessDialog(
                                                resources.getString(R.string.well_let_you_know_if_the_employer_accepts),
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
                    requestItem.interview_id = interviewId
                    requestItem.new_interview_date = request?.interview_date
                    requestItem.new_interview_time = request?.interview_time
                    requestItem.interview_type = request?.interview_type
                    requestItem.time_zone = TimeZone.getDefault().id
                    rescheduleInterview(requestItem)
                }
            }
            R.id.directionsLayout -> {
              //  if (interviewDetailResponse.interviewType == 2) {
                    if(interviewDetailResponse.employer_interview_address!=null) {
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
             //   }
            }

        }
    }

    override fun onDialogClick(isOk: Boolean, tag: Int, extraData: MyExtraData) {
        super.onDialogClick(isOk, tag, extraData)
        if (isOk && tag == requestTagInterviewLocation) {
            val requestBuilder = InterviewRequest()
            requestBuilder.interview_type = extraData.valueInt
            requestBuilder.interview_id = interviewId
            changeInterviewLocation(requestBuilder)
        }
        else if (isOk && tag == 1003) {
            setResult(1009)
            startActivity(Intent(this@InterviewRequestActivityWorker, HomeActivity::class.java)
                .putExtra(Constants.INTENT_KEY_DATA_SIX, true))
            startAct(this)
            finish()
        }
        else if(isOk && tag == requestTagLocationChange){
            startActivity(
                Intent(
                    this@InterviewRequestActivityWorker,
                    HomeActivity::class.java
                ).putExtra(
                    Constants.INTENT_KEY_DATA_SIX, true
                )
            )
            startAct(this@InterviewRequestActivityWorker)
            finish()
        }
    }
    private fun rescheduleInterview(request: InterviewRequest) {
        viewModel.rescheduleInterview(this, request)
            .observeResource(this) {
                        if (it.data?.status != null) {
                            if (it.data.status!!) {
                                if (it.data.status!!) {
                                    resultLauncher.launch(
                                        Intent(
                                            this@InterviewRequestActivityWorker,
                                            ThankYouActivityInterviewRequest::class.java
                                        )
                                    )
                                    startAct(this@InterviewRequestActivityWorker)

                                } else {
                                    onInfo(it.data.message!!)
                                }
                            } else {
                                onInfo(it.data.message!!)
                            }
                        }
            }
    }
    var resultLauncher =
        registerForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
     if (result.resultCode == 1005) {
                startActivity(
                    Intent(
                        this@InterviewRequestActivityWorker,
                        HomeActivity::class.java
                    ).putExtra(
                        Constants.INTENT_KEY_DATA_SIX, true
                    )
                )
                startAct(this@InterviewRequestActivityWorker)
                finish()
                endAct(this)
            }
    }
    override fun onItemClick(view: View, `object`: BaseModel) {
        if (`object` is RolesResponse) {
            when (view.id) {
                R.id.containerMain -> {

                }
            }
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
}
