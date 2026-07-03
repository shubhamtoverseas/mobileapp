package ai.maidmatch.ui.worker.fragments
import dagger.hilt.android.AndroidEntryPoint

import ai.maidmatch.R
import ai.maidmatch.adapters.PagingRecyclerAdapter
import ai.maidmatch.adapters.RecyclerViewAdapter
import ai.maidmatch.api.request.FindJobFilterRequest
import ai.maidmatch.base.BaseFragment
import ai.maidmatch.data.paging.PagedLoadException
import ai.maidmatch.databinding.FragmentFindJobBinding
import ai.maidmatch.interfaces.OnItemClickListener
import ai.maidmatch.models.BaseModel
import ai.maidmatch.models.FindJobResponseItem
import ai.maidmatch.models.MyExtraData
import ai.maidmatch.models.RolesResponse
import ai.maidmatch.ui.worker.activities.HomeActivity
import ai.maidmatch.ui.worker.activities.JobDetailsActivity
import ai.maidmatch.`object`.Constants
import ai.maidmatch.`object`.DataStoreUtils
import ai.maidmatch.utils.Utils
import ai.maidmatch.viewmodel.ApiViewModel
import ai.maidmatch.viewmodel.UserViewModel
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.content.ContextCompat
import androidx.core.view.isVisible
import androidx.databinding.DataBindingUtil
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.lifecycleScope
import androidx.paging.LoadState
import androidx.recyclerview.widget.LinearLayoutManager
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch

@AndroidEntryPoint
class FindJobFragment : BaseFragment(), OnItemClickListener<BaseModel> {

    lateinit var binding: FragmentFindJobBinding

    lateinit var viewModel: ApiViewModel
    lateinit var userModel: UserViewModel
    private var searchChipList: ArrayList<RolesResponse> = arrayListOf()
    private lateinit var adapter: PagingRecyclerAdapter<FindJobResponseItem>
    private lateinit var adapter1: RecyclerViewAdapter<BaseModel>
    var request = FindJobFilterRequest()
    private var jobsJob: Job? = null

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        init()
    }

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        binding = DataBindingUtil.inflate(inflater, R.layout.fragment_find_job, container, false)
        return binding.root
    }

    override fun onResume() {
        super.onResume()
        if (activity is HomeActivity) {
            request = (activity as HomeActivity).findJobFilter
        }
    }

    private fun init() {
        setUpRecyclerView()

        viewModel = ViewModelProvider(this)[ApiViewModel::class.java].apply {
            observeLoaderAndError(this)
        }
        userModel = ViewModelProvider(this)[UserViewModel::class.java].apply {
            observeLoaderAndError(this)
        }

        observeJobsTotal()
        observeLoadState()

        if (Utils.isNetworkAvailableWithoutMessage(requireContext())) {
            prepareRequest()
            loadJobs()
            (activity as? HomeActivity)?.let {
                refreshFilterChip(it.filterChipList)
            }
        }
    }

    private fun setUpRecyclerView() {
        adapter = PagingRecyclerAdapter(R.layout.item_find_jobs, this)
        binding.recyclerView.apply {
            layoutManager = LinearLayoutManager(requireContext())
            adapter = this@FindJobFragment.adapter
        }

        adapter1 = RecyclerViewAdapter(searchChipList, this, R.layout.item_search_filter)
        binding.recyclerView1.apply {
            layoutManager = LinearLayoutManager(context, LinearLayoutManager.HORIZONTAL, false)
            adapter = adapter1
        }
    }

    /** (Re)starts collecting the paged jobs for the current [request] (Paging 3 — AN-19). */
    private fun loadJobs() {
        jobsJob?.cancel()
        jobsJob = viewLifecycleOwner.lifecycleScope.launch {
            viewModel.findJobsPaged(request).collectLatest { adapter.submitData(it) }
        }
    }

    private fun observeJobsTotal() {
        viewModel.findJobsTotal.observe(viewLifecycleOwner) { total ->
            binding.txtCount.text = buildString {
                append(total.toString())
                append(" ")
                append(getString(R.string.jobs))
            }
        }
    }

    /** Drives shimmer / count / empty / error UX off Paging's load state (replaces the old observer). */
    private fun observeLoadState() {
        viewLifecycleOwner.lifecycleScope.launch {
            adapter.loadStateFlow.collectLatest { states ->
                val refresh = states.refresh

                // Shimmer only on a cold first page (no items yet).
                val initialLoading = refresh is LoadState.Loading && adapter.itemCount == 0
                binding.shimmerLayout.isVisible = initialLoading
                if (initialLoading) binding.shimmerLayout.startShimmer() else binding.shimmerLayout.stopShimmer()

                // Spinner while appending the next page.
                enableLoadingBar(states.append is LoadState.Loading)

                when (refresh) {
                    is LoadState.NotLoading -> {
                        val empty = adapter.itemCount == 0
                        binding.recyclerView.isVisible = !empty
                        binding.txtCount.isVisible = !empty
                        binding.txtNoData.isVisible = empty
                        binding.containerMain.setBackgroundColor(
                            ContextCompat.getColor(
                                requireContext(),
                                if (empty) R.color.white else R.color._fafafa
                            )
                        )
                    }

                    is LoadState.Error -> {
                        binding.recyclerView.isVisible = false
                        binding.txtCount.isVisible = false
                        handleLoadError(refresh.error)
                    }

                    else -> { /* Loading — handled by shimmer above */ }
                }
            }
        }
    }

    /**
     * Reproduces the old `status == false` handling that this list endpoint doubles as: UNAUTHORIZED,
     * the "set your profile to Public" gate (suppressed when the worker is already Available), and
     * generic server messages. [FindJobPagingSource] surfaces those as a [PagedLoadException].
     */
    private fun handleLoadError(error: Throwable) {
        binding.txtNoData.isVisible = true
        binding.containerMain.setBackgroundColor(ContextCompat.getColor(requireContext(), R.color.white))

        if (error !is PagedLoadException) {
            processError(error.message, error as? Exception, -1)
            return
        }

        when (error.statusCode) {
            Constants.UNAUTHORIZED -> suspendOnInfo(
                resources.getString(R.string.app_name_display),
                error.serverMessage ?: ""
            )

            else -> {
                // Don't show the "set your profile to Public" gate when the worker is already
                // Available/public — compare to the non-translatable server_status_available so it
                // holds in every locale.
                val isWorkerAvailable = DataStoreUtils.getStringDataFromPreferences(
                    Constants.PREFERENCE_WORKER_STATUS, requireContext()
                ) == getString(R.string.server_status_available)
                when {
                    Constants.isProfilePublicGateMessage(error.serverMessage) && !isWorkerAvailable -> {
                        showSuccessDialog(
                            resources.getString(R.string.set_your_profile_to_public),
                            resources.getString(R.string.got_it),
                            4,
                            this,
                            1002
                        )
                    }

                    !Constants.isProfilePublicGateMessage(error.serverMessage) -> {
                        onInfo(error.serverMessage ?: "")
                    }
                    // gate message but worker IS Available → suppress (no popup).
                }
            }
        }
    }

    override fun onItemClick(view: View, `object`: BaseModel) {
        when (`object`) {
            is FindJobResponseItem -> if (view.id == R.id.containerMain) {
                resultLauncher.launch(
                    JobDetailsActivity.intent(requireContext(), jobId = `object`.id)
                )
                startAct(requireContext())
            }
            is RolesResponse -> if (view.id == R.id.imvCross) {
                removeChipsFromFilter(`object`)
            }
        }
    }

    override fun onDialogClick(isOk: Boolean, tag: Int, extraData: MyExtraData) {
        super.onDialogClick(isOk, tag, extraData)
        if (isOk && tag == 1002) {
            // Already inside HomeActivity — just switch the bottom-nav tab to Profile rather than
            // relaunching HomeActivity (which re-ran the worker-status API and flashed a blank screen).
            (activity as? HomeActivity)?.binding?.bottomNavigation?.selectedItemId =
                R.id.navigation_profile
        }
    }

    var resultLauncher =
        registerForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
            if (result.resultCode == 1001) {
                refreshListFromServer()
            }
        }

    fun refreshListFromServer() {
        if (Utils.isNetworkAvailableWithoutMessage(requireContext())) {
            binding.txtCount.text = ""
            prepareRequest()
            loadJobs()
        }
    }

    fun refreshFilterChip(filterChipList: ArrayList<RolesResponse>) {
        searchChipList.clear()
        searchChipList.addAll(filterChipList)
        //noinspection NotifyDataSetChanged
        adapter1.notifyDataSetChanged()
        binding.recyclerView1.visibility =
            if (searchChipList.isNotEmpty()) View.VISIBLE else View.GONE
    }

    private fun prepareRequest() {
        request.limit = Constants.PAGE
        request.page = 1
        (activity as? HomeActivity)?.let { request = it.findJobFilter }
    }

    /** Public entry HomeActivity calls after applying a filter: swap the request and re-page. */
    fun getJobs(request: FindJobFilterRequest, isFilter: Boolean) {
        this.request = request
        loadJobs()
    }

    private fun removeChipsFromFilter(item: RolesResponse) {
        when (item.selectedValue) {
            "start_date" -> request.advanceFilter?.startDate = null
            "job_location" -> cleanLocationFilter(item)
            "role" -> request.advanceFilter?.role = null
            "skills" -> cleanSkillsFilter(item)
        }

        (activity as? HomeActivity)?.findJobFilter = request

        prepareRequest()
        loadJobs()

        searchChipList.remove(item)
        adapter1.notifyDataSetChanged()

        (activity as? HomeActivity)?.filterChipList?.apply {
            clear()
            addAll(searchChipList)
        }

        binding.recyclerView1.visibility = if (searchChipList.isNotEmpty()) View.VISIBLE else View.GONE
    }

    private fun cleanLocationFilter(item: RolesResponse) {
        request.advanceFilter?.currentLocation = request.advanceFilter?.currentLocation
            ?.replace(item.locationId.toString(), "")
            ?.replace(",,", ",")
            ?.trim(',')
    }

    private fun cleanSkillsFilter(item: RolesResponse) {
        val skillsArray = Utils.getIdsList(request.advanceFilter?.skills)
        val updatedSkills = skillsArray.filter { it != item.selectedId }
        request.advanceFilter?.skills = if (updatedSkills.isNotEmpty()) {
            Utils.getIdsString(updatedSkills)
        } else null
    }
}
