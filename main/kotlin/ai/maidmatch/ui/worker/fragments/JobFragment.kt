package ai.maidmatch.ui.worker.fragments

import ai.maidmatch.R
import ai.maidmatch.adapters.PagingRecyclerAdapter
import ai.maidmatch.api.request.RequestBuilder
import ai.maidmatch.base.BaseFragment
import ai.maidmatch.data.paging.PagedLoadException
import ai.maidmatch.databinding.FragmentJobBinding
import ai.maidmatch.interfaces.OnItemClickListener
import ai.maidmatch.models.BaseModel
import ai.maidmatch.models.FindJobResponseItem
import ai.maidmatch.models.MyExtraData
import ai.maidmatch.`object`.Constants
import ai.maidmatch.`object`.FontManager
import ai.maidmatch.ui.worker.activities.JobDetailsActivity
import ai.maidmatch.utils.Utils
import ai.maidmatch.utils.observeResource
import ai.maidmatch.viewmodel.ApiViewModel
import ai.maidmatch.viewmodel.UserViewModel
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.content.ContextCompat
import androidx.core.view.ViewCompat
import androidx.core.view.isVisible
import androidx.databinding.DataBindingUtil
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.lifecycleScope
import androidx.paging.LoadState
import androidx.recyclerview.widget.LinearLayoutManager
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch


@AndroidEntryPoint
class JobFragment : BaseFragment(), OnItemClickListener<BaseModel> {

    lateinit var binding: FragmentJobBinding
    lateinit var viewModel: ApiViewModel
    lateinit var userModel: UserViewModel
    private lateinit var adapter: PagingRecyclerAdapter<FindJobResponseItem>
    private var jobsJob: Job? = null
    private var tabName = "Invited"
    var status: Int = 1
    var jobId: Int = 0
    private var employeeId: Int = 0

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        binding = DataBindingUtil.inflate(inflater, R.layout.fragment_job, container, false)
        FontManager.applyLocalizedFont(binding.root, requireContext())
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        hitScreenVisitEventByDefault = false
        init()
    }

    private fun init() {
        status = if (tag.equals(getString(R.string.my_job_invited))) 1 else 2
        if (status == 1) {
            tabName = "Invited"
            binding.txtNoData.text = resources.getString(R.string.if_youre_invited_to_apply_for_a_job_well_show_it_here)
            binding.imvNoData.background = ContextCompat.getDrawable(requireContext(), R.drawable.apply_empty)
        } else {
            tabName = "Applied"
            binding.txtNoData.text = resources.getString(R.string.jobs_youve_applied_to_are_shown_here)
            binding.imvNoData.background = ContextCompat.getDrawable(requireContext(), R.drawable.no_applied_employer)
        }

        setUpRecyclerView()
        viewModel = ViewModelProvider(this)[ApiViewModel::class.java]
        observeLoaderAndError(viewModel)
        userModel = ViewModelProvider(this)[UserViewModel::class.java]
        observeLoaderAndError(userModel)
        binding.textView10.visibility = View.GONE

        observeLoadState()
        if (Utils.isNetworkAvailableWithoutMessage(requireContext())) {
            loadJobs()
        }
    }

    private fun setUpRecyclerView() {
        val extraData = MyExtraData().apply {
            layout = R.layout.item_find_job_duties
            orientation = LinearLayoutManager.VERTICAL
        }
        adapter = PagingRecyclerAdapter(R.layout.item_my_jobs, this, extraData)
        binding.recyclerView.apply {
            layoutManager = LinearLayoutManager(requireContext())
            isNestedScrollingEnabled = false
            ViewCompat.setNestedScrollingEnabled(this, false)
        }
    }

    /** (Re)starts collecting the paged "My Jobs" list for the current [status] (Paging 3 — AN-19). */
    private fun loadJobs() {
        jobsJob?.cancel()
        jobsJob = viewLifecycleOwner.lifecycleScope.launch {
            viewModel.myJobsPaged(status).collectLatest { adapter.submitData(it) }
        }
    }

    private fun observeLoadState() {
        viewLifecycleOwner.lifecycleScope.launch {
            adapter.loadStateFlow.collectLatest { states ->
                val refresh = states.refresh

                val initialLoading = refresh is LoadState.Loading && adapter.itemCount == 0
                binding.shimmerLayout.isVisible = initialLoading
                if (initialLoading) binding.shimmerLayout.startShimmer() else binding.shimmerLayout.stopShimmer()

                enableLoadingBar(states.append is LoadState.Loading)

                when (refresh) {
                    is LoadState.NotLoading -> {
                        val empty = adapter.itemCount == 0
                        binding.recyclerView.isVisible = !empty
                        binding.txtNoData.isVisible = empty
                        binding.imvNoData.isVisible = empty
                    }

                    is LoadState.Error -> handleLoadError(refresh.error)

                    else -> { /* Loading — shimmer above */ }
                }
            }
        }
    }

    private fun handleLoadError(error: Throwable) {
        if (error !is PagedLoadException) {
            // Network/parse failure: keep the empty illustration hidden, surface the error.
            binding.txtNoData.isVisible = false
            binding.imvNoData.isVisible = false
            processError(error.message, error as? Exception, -1)
            return
        }
        // status == false → show the tab's empty state (matches the old behavior).
        binding.recyclerView.isVisible = false
        binding.txtNoData.isVisible = true
        binding.imvNoData.isVisible = true
        if (error.statusCode == Constants.UNAUTHORIZED) {
            suspendOnInfo(resources.getString(R.string.app_name_display), error.serverMessage ?: "")
        }
    }

    override fun onItemClick(view: View, `object`: BaseModel) {
        if (`object` is FindJobResponseItem) {
            when (view.id) {
                R.id.containerMain -> {
                    resultLauncher.launch(
                        JobDetailsActivity.intent(
                            requireContext(), jobId = `object`.id, tabName = tabName
                        )
                    )
                    startAct(requireContext())
                }
                R.id.viewRemove -> {
                    jobId = `object`.id!!
                    employeeId = `object`.employerId!!
                    if (status == 1) {
                        yesNoOnInfo(
                            resources.getString(R.string.confirm),
                            resources.getString(R.string.decline_invitation_to_apply),
                            resources.getString(R.string.no),
                            resources.getString(R.string.yes),
                            this,
                            1005
                        )
                    } else if (status == 2) {
                        yesNoOnInfo(
                            resources.getString(R.string.confirm),
                            resources.getString(R.string.are_you_sure_you_want_to_cancel_your_application),
                            resources.getString(R.string.no),
                            resources.getString(R.string.yes),
                            this,
                            1005
                        )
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
                requestBuilder.status = 3 //for remove
                requestBuilder.job_id = jobId
                requestBuilder.employer_id = employeeId
                applyJob(requestBuilder)
            }
        }
    }

    var resultLauncher =
        registerForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
            if (result.resultCode == 1001) {
                if (Utils.isNetworkAvailableWithoutMessage(requireContext())) {
                    loadJobs()
                }
            }
        }

    private fun applyJob(request: RequestBuilder) {
        viewModel.manageJob(requireActivity(), request)
            .observeResource(this) {
                if (it.data?.status != null) {
                    if (it.data.status!!) {
                        loadJobs()
                    } else {
                        when (it.statusCode) {
                            Constants.UNAUTHORIZED -> suspendOnInfo(
                                resources.getString(R.string.app_name_display),
                                it.data.message!!
                            )
                            else -> onInfo(it.data.message!!)
                        }
                    }
                }
            }
    }
}
