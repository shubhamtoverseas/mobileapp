package ai.maidmatch.ui.employer.fragments
import dagger.hilt.android.AndroidEntryPoint

import ai.maidmatch.R
import ai.maidmatch.adapters.PagingRecyclerAdapter
import ai.maidmatch.adapters.RecyclerViewAdapter
import ai.maidmatch.api.request.RequestBuilder
import ai.maidmatch.base.BaseFragment
import ai.maidmatch.data.paging.PagedLoadException
import ai.maidmatch.databinding.FragmentApplicantsBinding
import ai.maidmatch.interfaces.OnItemClickListener
import ai.maidmatch.models.ApplicantsItem
import ai.maidmatch.models.BaseModel
import ai.maidmatch.models.MyExtraData
import ai.maidmatch.models.RolesResponse
import ai.maidmatch.ui.employer.activities.HomeActivityEmployer
import ai.maidmatch.ui.employer.activities.SelectInterviewDateActivity
import ai.maidmatch.`object`.Constants
import ai.maidmatch.`object`.DataStoreUtils.getBooleanDataFromPreferences
import ai.maidmatch.`object`.FontManager
import ai.maidmatch.utils.Utils
import ai.maidmatch.utils.observeResource
import ai.maidmatch.viewmodel.ApiViewModel
import ai.maidmatch.viewmodel.UserViewModel
import android.content.Intent
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.content.ContextCompat
import androidx.core.text.HtmlCompat
import androidx.databinding.DataBindingUtil
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.lifecycleScope
import androidx.paging.LoadState
import androidx.recyclerview.widget.LinearLayoutManager
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch

@AndroidEntryPoint
class ApplicantsFragment : BaseFragment(), OnItemClickListener<BaseModel> {

    lateinit var binding: FragmentApplicantsBinding
    private lateinit var jobFilterAdapter: RecyclerViewAdapter<BaseModel>
    private lateinit var adapter: PagingRecyclerAdapter<ApplicantsItem>
    lateinit var viewModel: ApiViewModel
    lateinit var userModel: UserViewModel
    private var linearLayoutManager: LinearLayoutManager? = null
    var jobId = 0
    var jobIdFromPopup = 0
    var applicantsType = 2
    var workerId = 0
    var role = 2
    private var lastSelect = -1
    private var filterList: ArrayList<RolesResponse> = ArrayList()
    private var isJobOfferVisible = false
    private var spotlightShown = false
    private var applicantsJob: Job? = null
    var selected = ApplicantsItem()

    companion object {
        private const val ARG_TAB_INDEX = "tab_index"
        private const val ARG_WORKER_ID = "worker_id"
        private const val ARG_JOB_ID = "job_id"
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        applicantsType = arguments?.getInt(ARG_TAB_INDEX, 0) ?: 0
        workerId = arguments?.getInt(ARG_WORKER_ID, 0) ?: 0
        jobId = arguments?.getInt(ARG_JOB_ID, 0) ?: 0
        jobIdFromPopup = arguments?.getInt(ARG_JOB_ID, 0) ?: 0
    }

    fun newInstance(tabIndex: Int, workerId: Int, jobId: Int): ApplicantsFragment {
        val fragment = ApplicantsFragment()
        val args = Bundle()
        args.putInt(ARG_TAB_INDEX, tabIndex)
        args.putInt(ARG_WORKER_ID, workerId)
        args.putInt(ARG_JOB_ID, jobId)
        fragment.arguments = args
        return fragment
    }

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View {
        binding = DataBindingUtil.inflate(inflater, R.layout.fragment_applicants, container, false)
        FontManager.applyLocalizedFont(binding.root, requireContext())
        binding.clickListener = this
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        init()
    }

    private fun init() {
        filterList = arrayListOf()
        viewModel = ViewModelProvider(this)[ApiViewModel::class.java]
        observeLoaderAndError(viewModel)
        userModel = ViewModelProvider(this)[UserViewModel::class.java]
        observeLoaderAndError(userModel)
        setUpRecyclerView()
        observeApplicantsLoadState()
        observeJobIdChips()
        if (Utils.isNetworkAvailableWithoutMessage(requireContext())) {
            selectApplicant(applicantsType)
        }
    }

    private fun setUpRecyclerView() {
        linearLayoutManager = LinearLayoutManager(requireContext())
        binding.recyclerView.layoutManager = linearLayoutManager
        adapter = PagingRecyclerAdapter(R.layout.item_applicants, this)
        binding.recyclerView.adapter = adapter

        binding.jobFilterRecyclerView.layoutManager =
            LinearLayoutManager(requireContext(), LinearLayoutManager.HORIZONTAL, false)
        jobFilterAdapter = RecyclerViewAdapter(filterList, this, R.layout.item_chip)
        binding.jobFilterRecyclerView.adapter = jobFilterAdapter
    }

    /** (Re)starts collecting the paged applicants for the current tab + job filter (AN-19). */
    private fun loadApplicants() {
        applicantsJob?.cancel()
        applicantsJob = viewLifecycleOwner.lifecycleScope.launch {
            viewModel.applicantsPaged(applicantsType, jobId).collectLatest { adapter.submitData(it) }
        }
    }

    private fun observeApplicantsLoadState() {
        viewLifecycleOwner.lifecycleScope.launch {
            adapter.loadStateFlow.collectLatest { states ->
                val refresh = states.refresh

                val initialLoading = refresh is LoadState.Loading && adapter.itemCount == 0
                if (initialLoading) {
                    binding.txtNoData.visibility = View.GONE
                    binding.imvNoData.visibility = View.GONE
                    binding.applicantsDescTxt.visibility = View.GONE
                    binding.shimmerLayout.visibility = View.VISIBLE
                    binding.shimmerLayout.startShimmer()
                    binding.recyclerView.visibility = View.GONE
                }
                enableLoadingBar(states.append is LoadState.Loading)

                when (refresh) {
                    is LoadState.NotLoading -> {
                        binding.shimmerLayout.stopShimmer()
                        binding.shimmerLayout.visibility = View.GONE
                        if (adapter.itemCount == 0) {
                            showEmptyState()
                        } else {
                            binding.recyclerView.visibility = View.VISIBLE
                            binding.txtNoData.visibility = View.GONE
                            binding.imvNoData.visibility = View.GONE
                            binding.applicantsDescTxt.visibility = View.VISIBLE
                            autoOpenProfileIfRequested()
                            maybeShowSpotlight()
                        }
                    }

                    is LoadState.Error -> {
                        binding.shimmerLayout.stopShimmer()
                        binding.shimmerLayout.visibility = View.GONE
                        enableLoadingBar(false)
                        if (adapter.itemCount == 0) showEmptyState()
                        val error = refresh.error
                        if (error is PagedLoadException) {
                            if (error.statusCode == Constants.UNAUTHORIZED) {
                                suspendOnInfo(resources.getString(R.string.app_name_display), error.serverMessage ?: "")
                            } else {
                                onInfo(error.serverMessage ?: "")
                            }
                        } else {
                            processError(error.message, error as? Exception, -1)
                        }
                    }

                    else -> { /* Loading — shimmer above */ }
                }
            }
        }
    }

    /** Builds the job-offer filter chips from the list response's `job_ids` (once per tab). */
    private fun observeJobIdChips() {
        viewModel.applicantsJobIds.observe(viewLifecycleOwner) { jobIds ->
            if (!filterList.isEmpty() || jobIds == null) return@observe
            filterList.clear()
            lastSelect = 0
            val all = RolesResponse().apply {
                name = ContextCompat.getString(requireContext(), R.string.all)
                isAll = true
                jobId = 0
                isSelect = true
            }
            filterList.add(all)
            var i = 0
            jobIds.forEach { item ->
                i++
                filterList.add(RolesResponse().apply {
                    name = ContextCompat.getString(requireContext(), R.string.job_offer) + i
                    jobId = item.jobId
                })
            }
            if (filterList.size >= 3) {
                binding.jobFilterRecyclerView.visibility = View.VISIBLE
                if (applicantsType != 2) {
                    isJobOfferVisible = true
                    maybeShowSpotlight()
                }
                //noinspection NotifyDataSetChanged
                jobFilterAdapter.notifyDataSetChanged()
            } else {
                binding.jobFilterRecyclerView.visibility = View.GONE
                isJobOfferVisible = false
            }
        }
    }

    private fun showEmptyState() {
        binding.applicantsDescTxt.visibility = View.GONE
        binding.recyclerView.visibility = View.GONE
        binding.txtNoData.visibility = View.VISIBLE
        binding.imvNoData.visibility = View.VISIBLE
        if (applicantsType == 2) {
            binding.txtNoData.text = resources.getString(R.string.no_applications_yet)
            binding.applicantsDescTxt.text =
                resources.getString(R.string.these_applicants_are_interested_in_your_job_offer)
            binding.imvNoData.background =
                ContextCompat.getDrawable(requireContext(), R.drawable.no_applied_employer)
        } else {
            binding.imvNoData.background =
                ContextCompat.getDrawable(requireContext(), R.drawable.never_applied_passport)
            binding.txtNoData.text = HtmlCompat.fromHtml(
                getString(R.string.as_soon_as_there_a_match),
                HtmlCompat.FROM_HTML_MODE_LEGACY
            )
            binding.applicantsDescTxt.text = resources.getString(R.string.request_interview_now)
        }
    }

    /** Deep-link entry: when launched for a specific worker, open their profile once after load. */
    private fun autoOpenProfileIfRequested() {
        if (workerId <= 0) return
        val wid = workerId
        workerId = 0
        if (applicantsType == 2) {
            openProfile(
                workerId = wid, isFromInterview = true, isFromApplied = true,
                jobId = jobIdFromPopup, applicantType = getString(R.string.applied),
            )
        } else {
            openProfile(
                workerId = wid, isFromInterview = true, isFromApplied = false,
                jobId = jobIdFromPopup, applicantType = getString(R.string.matched),
            )
        }
    }

    private fun maybeShowSpotlight() {
        if (spotlightShown || applicantsType == 2) return
        if (adapter.itemCount > 0 && getBooleanDataFromPreferences(
                Constants.PREFERENCE_KEY_USER_IS_INTRO_MATCHED, requireContext()
            )
        ) {
            spotlightShown = true
            showSpotLight()
        }
    }

    override fun onClick(view: View?) {
        super.onClick(view)
        when (view?.id) {
            R.id.tvMatched -> {
                selectApplicant(1)
                role = 1
            }
            R.id.tvApplied -> {
                selectApplicant(2)
                role = 2
            }
        }
    }

    override fun onItemClick(view: View, `object`: BaseModel) {
        if (`object` is ApplicantsItem) {
            selected = `object`
            when (view.id) {
                R.id.tvInterview -> {
                    if (applicantsType == 1) {
                        resultLauncher.launch(
                            SelectInterviewDateActivity.intent(
                                requireContext(), applicantItem = `object`, fromMatch = false
                            )
                        )
                        startAct(requireContext())
                    } else if (applicantsType == 2) {
                        if (Utils.isNetworkAvailableWithoutMessage(requireContext())) {
                            val requestBuilder = RequestBuilder()
                            requestBuilder.job_id = `object`.jobId
                            requestBuilder.worker_id = `object`.worker_id
                            interestedProfile(requestBuilder)
                        }
                    }
                }
                R.id.llMain -> {
                    if (applicantsType == 2) {
                        openProfile(
                            workerId = `object`.workerItems!!.id,
                            isFromInterview = true,
                            isFromApplied = true,
                            jobId = `object`.jobId,
                            applicantType = getString(R.string.applied),
                        )
                    } else {
                        openProfile(
                            workerId = `object`.workerItems!!.id,
                            isFromInterview = true,
                            isFromApplied = false,
                            jobId = `object`.jobId,
                            applicantType = getString(R.string.matched),
                        )
                    }
                }
                R.id.imvCancel -> {
                    var message: String = resources.getString(R.string.are_you_sure_no_longer_interested)
                    var title: String = resources.getString(R.string.not_interested)
                    if (applicantsType == 2) {
                        message = resources.getString(R.string.reject_application)
                        title = resources.getString(R.string.remove_applicant)
                    }
                    yesNoOnInfo(
                        title,
                        message,
                        resources.getString(R.string.no),
                        resources.getString(R.string.yes),
                        this,
                        1005
                    )
                }
            }
        } else if (`object` is RolesResponse) {
            when (view.id) {
                R.id.containerMain -> {
                    if (lastSelect != -1) {
                        filterList[lastSelect].isSelect = false
                        jobFilterAdapter.notifyItemChanged(lastSelect)
                    }
                    if (filterList.contains(`object`)) {
                        filterList[filterList.indexOf(`object`)].isSelect = true
                        lastSelect = filterList.indexOf(`object`)
                        jobFilterAdapter.notifyItemChanged(lastSelect)
                    }
                    if (`object`.jobId != null) {
                        jobId = `object`.jobId!!
                        loadApplicants()
                    }
                }
            }
        }
    }

    override fun onDialogClick(isOk: Boolean, tag: Int, extraData: MyExtraData) {
        super.onDialogClick(isOk, tag, extraData)
        if (isOk && tag == 1005) {
            if (Utils.isNetworkAvailableWithoutMessage(requireContext())) {
                val requestBuilder = RequestBuilder()
                requestBuilder.job_id = selected.jobId
                requestBuilder.worker_id = selected.worker_id
                removeProfile(requestBuilder)
            }
        }
    }

    fun selectApplicant(role: Int) {
        applicantsType = role
        jobId = 0
        filterList.clear()

        val context = requireContext()
        val isMatched = role == 1
        val activeTextColor = ContextCompat.getColor(context, R.color.black)
        val inactiveTextColor = ContextCompat.getColor(context, R.color._898989)
        val activeBg = R.drawable.drawable_edit_text_bg_round

        // Toggle tab appearance
        binding.tvMatched.apply {
            setTextColor(if (isMatched) activeTextColor else inactiveTextColor)
            setBackgroundResource(if (isMatched) activeBg else 0)
        }
        binding.tvApplied.apply {
            setTextColor(if (isMatched) inactiveTextColor else activeTextColor)
            setBackgroundResource(if (isMatched) 0 else activeBg)
        }

        // Default no-data UI for this tab (refined per result in showEmptyState)
        binding.imvNoData.background = ContextCompat.getDrawable(
            context, if (isMatched) R.drawable.never_applied_passport else R.drawable.no_invites_helper
        )
        binding.txtNoData.text = resources.getString(
            if (isMatched) R.string.as_soon_as_there_a_match else R.string.no_applications_yet
        )
        binding.applicantsDescTxt.text = resources.getString(
            if (isMatched) R.string.request_interview_now else R.string.these_applicants_are_interested_in_your_job_offer
        )

        loadApplicants()
    }

    fun showHideLoader(isShow: Boolean) {
        enableLoadingBar(isShow)
    }

    private fun removeProfile(request: RequestBuilder) {
        viewModel.removeProfile(requireActivity(), request)
            .observeResource(this) {
                if (it.data?.status != null) {
                    if (it.data.status!!) {
                        onInfo(it.data.message!!)
                        if (Utils.isNetworkAvailableWithoutMessage(requireContext())) {
                            loadApplicants()
                        }
                    } else {
                        when (it.statusCode) {
                            Constants.UNAUTHORIZED -> {
                                suspendOnInfo(
                                    resources.getString(R.string.app_name_display),
                                    it.data.message!!
                                )
                            }
                            else -> {
                                onInfo(it.data.message!!)
                            }
                        }
                    }
                }
            }
    }

    var resultLauncher =
        registerForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
            if (result.resultCode == 1009) {
                if (Utils.isNetworkAvailableWithoutMessage(requireContext())) {
                    loadApplicants()
                }
            }
        }

    private fun interestedProfile(request: RequestBuilder) {
        viewModel.interestedProfile(requireActivity(), request)
            .observeResource(this) {
                if (it.data?.status != null) {
                    if (it.data.status!!) {
                        suspendOnInfo(
                            resources.getString(R.string.app_name_display),
                            it.data.message!!
                        )
                        jobId = 0
                        loadApplicants()
                    } else {
                        when (it.statusCode) {
                            Constants.UNAUTHORIZED -> {
                                suspendOnInfo(
                                    resources.getString(R.string.app_name_display),
                                    it.data.message!!
                                )
                            }
                            else -> {
                                onInfo(it.data.message!!)
                            }
                        }
                    }
                }
            }
    }

    private fun showSpotLight() {
        if (activity is HomeActivityEmployer) {
            (activity as HomeActivityEmployer).showMatchedSpotlightView(true, isJobOfferVisible)
        }
    }
}
