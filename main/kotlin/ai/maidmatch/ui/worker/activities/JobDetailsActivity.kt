package ai.maidmatch.ui.worker.activities
import dagger.hilt.android.AndroidEntryPoint

import ai.maidmatch.R
import ai.maidmatch.adapters.RecyclerViewAdapter
import ai.maidmatch.api.request.RequestBuilder
import ai.maidmatch.api.response.InternalStatus
import ai.maidmatch.base.BaseActivity
import ai.maidmatch.databinding.ActivityJobDetailsBinding
import ai.maidmatch.interfaces.OnItemClickListener
import ai.maidmatch.models.BaseModel
import ai.maidmatch.models.FindJobResponseItem
import ai.maidmatch.models.MyExtraData
import ai.maidmatch.models.RolesResponse
import ai.maidmatch.`object`.Constants
import ai.maidmatch.`object`.FontManager
import ai.maidmatch.utils.Utils
import ai.maidmatch.viewmodel.ApiViewModel
import ai.maidmatch.viewmodel.UserViewModel
import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.view.View
import androidx.activity.OnBackPressedCallback
import androidx.core.content.res.ResourcesCompat
import androidx.databinding.DataBindingUtil
import androidx.lifecycle.ViewModelProvider
import com.google.android.flexbox.AlignItems
import com.google.android.flexbox.FlexDirection
import com.google.android.flexbox.FlexWrap
import com.google.android.flexbox.FlexboxLayoutManager
import com.google.android.flexbox.JustifyContent

@AndroidEntryPoint
class JobDetailsActivity : BaseActivity(), OnItemClickListener<BaseModel> {

    private lateinit var binding: ActivityJobDetailsBinding
    private var dutiesList: ArrayList<RolesResponse> = arrayListOf()
    private var responsibilityList: ArrayList<RolesResponse> = arrayListOf()
    private lateinit var dutiesAdapter: RecyclerViewAdapter<BaseModel>
    private lateinit var otherRespAdapter: RecyclerViewAdapter<BaseModel>
    private lateinit var viewModel: ApiViewModel
    private lateinit var userModel: UserViewModel
    private var jobDetailsResponse = FindJobResponseItem()
    private var isMore = false
    private var isFromChat = false
    private var jobId = 0
    private var employeeId = 0
    private var isApplied = 0
    private var tabName ="Applied"

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = DataBindingUtil.setContentView(this, R.layout.activity_job_details)
        FontManager.applyLocalizedFont(binding.root,this)
        setUpToolbar()
        init()
        onBackPressedDispatcher.addCallback(this, object : OnBackPressedCallback(true) {
            override fun handleOnBackPressed() {
                finish()
            }
        })
    }
    private fun setUpToolbar() {
        binding.toolBar.ivBack.visibility = View.VISIBLE
        binding.clickListener = this
        statusBarColor(R.color.white)
    }
/*    private fun applyTabBackground() {
        val drawable = when (tabName.trim()) {
            "Invited" -> R.drawable.ic_bg_pattern_three
            "Applied" -> R.drawable.ic_bg_pattern_four
            else -> R.drawable.ic_bg_pattern_one
        }
        binding.imvBg.alpha = if (tabName == "Find_Job") 0.5f else 1f
        binding.imvBg.background = ContextCompat.getDrawable(this@JobDetailsActivity,drawable)
    }*/
    private fun init() {
        // Initialize lists and RecyclerViews
        dutiesList = arrayListOf()
        responsibilityList = arrayListOf()
        setupRecyclerViews()
        viewModel = ViewModelProvider(this)[ApiViewModel::class.java]

        userModel = ViewModelProvider(this)[UserViewModel::class.java]
        observeLoaderAndError(viewModel)
        observeLoaderAndError(userModel)

        // Extract intent extras
        isMore = intent.getBooleanExtra(Constants.INTENT_KEY_DATA, false)
        jobId = intent.getIntExtra(Constants.INTENT_KEY_DATA_TWO, 0)
        isFromChat = intent.getBooleanExtra(Constants.INTENT_KEY_DATA_THREE, false)
        tabName = intent.getStringExtra(Constants.INTENT_KEY_DATA_FIVE).orEmpty()

        // Adjust UI if launched from chat
        if (isFromChat) {
            binding.txtApply.visibility = View.GONE
            binding.llShare.visibility = View.GONE
            tabName ="Interview"
        }

        if (Utils.isNetworkAvailableWithoutMessage(this)) {
            getJobDetails(jobId)
        }
    }
    private fun setupRecyclerViews() {
        dutiesAdapter = RecyclerViewAdapter(responsibilityList, this, R.layout.item_duty)
        binding.otherResponsibilitiesLayout.apply {
            adapter = dutiesAdapter
            layoutManager = createFlexboxLayoutManager()
        }
        otherRespAdapter =
            RecyclerViewAdapter(dutiesList, this, R.layout.item_suggested_duties)
        binding.recyclerView.apply {
            adapter = otherRespAdapter
            layoutManager = createFlexboxLayoutManager()
        }
    }

    private fun createFlexboxLayoutManager() = FlexboxLayoutManager(this).apply {
        flexWrap = FlexWrap.WRAP
        flexDirection = FlexDirection.ROW
        justifyContent = JustifyContent.FLEX_START
        alignItems = AlignItems.FLEX_START
    }

    override fun onClick(view: View?) {
        when (view?.id) {
            R.id.ivBack -> finish()
            R.id.txtApply -> handleApplyClick()
            R.id.txtShare -> {
                if (!jobDetailsResponse.shareLink.isNullOrEmpty()) {
                    shareWorkerProfile(jobDetailsResponse.shareLink!!, "job")
                }else{
                    onInfo(getString(R.string.no_link_found))
                }
            }
        }
    }

    private fun handleApplyClick() {
        if (Utils.isNetworkAvailableWithoutMessage(this)) {
            if (isApplied == 0) {
                val requestBuilder = RequestBuilder().apply {
                    status = 2 // For apply (2) and cancel (1)
                    job_id = jobId
                    employer_id = employeeId
                }
                applyJob(requestBuilder)
            } else {
                yesNoOnInfo(
                    getString(R.string.confirm),
                    getString(R.string.are_you_sure_you_want_to_cancel_your_application),
                    getString(R.string.no),
                    getString(R.string.yes),
                    this,
                    CANCEL_APPLICATION_TAG
                )
            }
        }
    }

    override fun onDialogClick(isOk: Boolean, tag: Int, extraData: MyExtraData) {
        super.onDialogClick(isOk, tag, extraData)
        if (isOk && tag == CANCEL_APPLICATION_TAG && Utils.isNetworkAvailableWithoutMessage(this)) {
            val requestBuilder = RequestBuilder().apply {
                status = 1 // Cancel application
                job_id = jobId
                employer_id = employeeId
            }
            applyJob(requestBuilder)
        } else if (isOk && tag == 1002) {
            switchActivity(Intent(this, HomeActivity::class.java)
                .putExtra(Constants.INTENT_KEY_DATA_SEVEN, true))
            endAct(this)
            finish()
        } else if(isOk && tag == 1003){
            setResult(1001)
            finish()
        }
    }

    override fun onItemClick(view: View, `object`: BaseModel) {
        // Handle item click if needed
    }

    private fun getJobDetails(jobId: Int) {
        viewModel.getJobDetails(this, jobId).observe(this) { result ->
            when (result.internalStatus) {
                InternalStatus.LOADING -> {
                    binding.shimmerLayout.visibility = View.VISIBLE
                    binding.shimmerLayout.startShimmer()
                }
                InternalStatus.SUCCESS -> {
                    binding.shimmerLayout.stopShimmer()
                    binding.shimmerLayout.visibility = View.GONE
                    binding.scrollViewJobDetails.visibility = View.VISIBLE
                    result.data?.let { data ->
                        if (data.status == true) {
                            jobDetailsResponse = data.dataObject!!
                            data.dataObject?.let { jobDetails ->
//                                binding.toolBar.tvTitle.text = buildString {
//                                    append("#")
//                                    append(jobDetails.referenceId)
//                                }

                                binding.toolBar.tvTitle.apply {
                                    text =  jobDetails.referenceId
                                    typeface = ResourcesCompat.getFont(
                                        context,
                                        R.font.mabry_pro
                                    )
                                }
                                jobDetails.tabName.set(tabName)
                                binding.item = jobDetails

                                employeeId = jobDetails.employerId ?: 0
                                isApplied = jobDetails.isApplied ?: 0

                                jobDetails.responsibilities?.takeIf { it.isNotEmpty() }?.let { skills ->
                                    responsibilityList.apply {
                                        clear()
                                        addAll(skills)
                                    }
                                    //noinspection NotifyDataSetChanged
                                    dutiesAdapter.notifyDataSetChanged()
                                }

                                jobDetails.skill?.takeIf { it.isNotEmpty() }?.let { responsibilities ->
                                    dutiesList.apply {
                                        clear()
                                        addAll(responsibilities)
                                    }
                                    //noinspection NotifyDataSetChanged
                                    otherRespAdapter.notifyDataSetChanged()
                                    binding.txtTitleOtherRespo.visibility = View.VISIBLE
                                    binding.recyclerView.visibility = View.VISIBLE
                                } ?: run {
                                    binding.txtTitleOtherRespo.visibility = View.GONE
                                    binding.recyclerView.visibility = View.GONE
                                }
                            }
                        } else {
                            when (result.statusCode) {
                                Constants.UNAUTHORIZED -> suspendOnInfo(getString(R.string.app_name), data.message ?: "")
                                else -> onInfo(data.message ?: "")
                            }
                        }
                    }
                }
                InternalStatus.ERROR -> {
                    binding.shimmerLayout.stopShimmer()
                    binding.shimmerLayout.visibility = View.GONE
                    processError(result.errorMessage, result.exception, result.statusCode)
                }
                InternalStatus.IDLE -> { /* No Operation */ }
            }
        }
    }

    private fun applyJob(request: RequestBuilder) {
        viewModel.manageJob(this, request).observe(this) { result ->
            when (result.internalStatus) {
                InternalStatus.LOADING -> enableLoadingBar(true)
                InternalStatus.SUCCESS -> {
                    enableLoadingBar(false)
                    result.data?.let { data ->
                        if (data.status == true) {
                        if (data.dataObject?.statusValue == 2 || data.dataObject?.message == "You have already applied to this job.") {
                                showSuccessDialog(
                                    getString(R.string.we_ll_notify_you_if_the_employer_is_interested),
                                    getString(R.string.got_it),
                                    1,
                                    this,
                                    1003
                                )
                            } else {
                            startActivity(
                                Intent(
                                    this@JobDetailsActivity,
                                    HomeActivity::class.java
                                ).putExtra(Constants.INTENT_KEY_DATA_EIGHT,true)
                                    .putExtra(Constants.INTENT_KEY_DATA_TEN, if(tabName=="Applied") 1 else 0)
                            )
                            }
                        } else {
                            when (result.statusCode) {
                                Constants.UNAUTHORIZED ->
                                    suspendOnInfo(getString(R.string.app_name), data.message ?: "")
                                else ->
                                    if(data.message!!.contains("Action not allowed. Profile Status is Incomplete")){
                                        showSuccessDialog(
                                            getString(R.string.we_can_t_match_you_with_employers_until_you_complete_your_profile),
                                            resources.getString(R.string.my_profile),
                                            4,
                                            this,
                                            1002
                                        )
                                    }else {
                                        onInfo(data.message)
                                    }
                                 //   onInfo(data.message ?: "")
                            }
                        }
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
        private const val CANCEL_APPLICATION_TAG = 1005

        /**
         * Typed entry point for this screen. Owns the extras contract (the four `INTENT_KEY_DATA*`
         * keys read in [init]) so callers never touch raw extra keys. Context-based so it works from
         * Activities, Fragments, and `ActivityResultLauncher.launch(...)`.
         *
         * Every extra is always set to a value matching the read-side default, so omitting an
         * optional argument is byte-for-byte equivalent to the previous hand-built intents.
         * [jobId] is nullable because the model id fields are `Int?`; it is normalised to 0 here,
         * exactly as the prior `putExtra(key, nullableId)` + `getIntExtra(key, 0)` behaved.
         */
        fun intent(
            context: Context,
            jobId: Int?,
            isMore: Boolean = false,
            isFromChat: Boolean = false,
            tabName: String = "",
        ): Intent =
            Intent(context, JobDetailsActivity::class.java)
                .putExtra(Constants.INTENT_KEY_DATA, isMore)
                .putExtra(Constants.INTENT_KEY_DATA_TWO, jobId ?: 0)
                .putExtra(Constants.INTENT_KEY_DATA_THREE, isFromChat)
                .putExtra(Constants.INTENT_KEY_DATA_FIVE, tabName)
    }
}
