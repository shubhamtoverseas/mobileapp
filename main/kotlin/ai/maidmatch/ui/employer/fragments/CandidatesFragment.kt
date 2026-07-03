package ai.maidmatch.ui.employer.fragments
import dagger.hilt.android.AndroidEntryPoint

import ai.maidmatch.R
import ai.maidmatch.adapters.PagingRecyclerAdapter
import ai.maidmatch.adapters.RecyclerViewAdapter
import ai.maidmatch.api.request.SearchWorkerFilterRequest
import ai.maidmatch.base.BaseFragment
import ai.maidmatch.data.paging.PagedLoadException
import ai.maidmatch.databinding.FragmentSearchBinding
import ai.maidmatch.interfaces.OnItemClickListener
import ai.maidmatch.models.BaseModel
import ai.maidmatch.models.RolesResponse
import ai.maidmatch.models.WorkerItems
import ai.maidmatch.ui.employer.activities.HomeActivityEmployer
import ai.maidmatch.ui.employer.activities.ProfileActivity
import ai.maidmatch.`object`.Constants
import ai.maidmatch.`object`.FontManager
import ai.maidmatch.utils.Utils
import ai.maidmatch.viewmodel.ApiViewModel
import ai.maidmatch.viewmodel.UserViewModel
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.activity.result.contract.ActivityResultContracts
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
class CandidatesFragment : BaseFragment(), OnItemClickListener<BaseModel> {
    lateinit var binding: FragmentSearchBinding
    private var searchChipList: ArrayList<RolesResponse> = arrayListOf()
    private lateinit var adapter: PagingRecyclerAdapter<WorkerItems>
    private lateinit var adapter1: RecyclerViewAdapter<BaseModel>
    lateinit var viewModel: ApiViewModel
    lateinit var userModel: UserViewModel
    var searchWorker = SearchWorkerFilterRequest()
    private var candidatesJob: Job? = null

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?,
        savedInstanceState: Bundle?): View {
        binding = DataBindingUtil.inflate(inflater, R.layout.fragment_search, container, false)
        FontManager.applyLocalizedFont(binding.root, requireContext())
        binding.clickListener = this
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        init()
    }

    private fun init() {
        if (activity is HomeActivityEmployer) {
            searchWorker = (activity as HomeActivityEmployer).searchWorker
        }
        setUpRecyclerView()
        viewModel = ViewModelProvider(this)[ApiViewModel::class.java]
        observeLoaderAndError(viewModel)
        userModel = ViewModelProvider(this)[UserViewModel::class.java]
        observeLoaderAndError(userModel)

        observeCandidatesTotal()
        observeLoadState()

        if (Utils.isNetworkAvailableWithoutMessage(requireContext())) {
            loadCandidates()
            if (activity is HomeActivityEmployer) {
                refreshFilterChip((activity as HomeActivityEmployer).filterChipList)
            }
        }
    }

    private fun setUpRecyclerView() {
        binding.recyclerView.layoutManager = LinearLayoutManager(requireContext())
        adapter = PagingRecyclerAdapter(R.layout.item_search, this)
        binding.recyclerView.adapter = adapter

        binding.recyclerView1.layoutManager =
            LinearLayoutManager(context, LinearLayoutManager.HORIZONTAL, false)
        adapter1 = RecyclerViewAdapter(searchChipList, this, R.layout.item_search_filter)
        binding.recyclerView1.adapter = adapter1
    }

    /** (Re)starts collecting the paged candidates for the current [searchWorker] (Paging 3 — AN-19). */
    private fun loadCandidates() {
        candidatesJob?.cancel()
        candidatesJob = viewLifecycleOwner.lifecycleScope.launch {
            viewModel.searchApplicantsPaged(searchWorker).collectLatest { adapter.submitData(it) }
        }
    }

    private fun observeCandidatesTotal() {
        viewModel.candidatesTotal.observe(viewLifecycleOwner) { total ->
            binding.txtCount.text = "$total ${getString(R.string._79_candidates)}"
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
                        binding.txtCount.isVisible = !empty
                    }

                    is LoadState.Error -> {
                        binding.recyclerView.isVisible = false
                        binding.txtCount.isVisible = false
                        binding.txtNoData.isVisible = false
                        val error = refresh.error
                        if (error is PagedLoadException) {
                            if (error.statusCode == Constants.UNAUTHORIZED) {
                                suspendOnInfo(getString(R.string.app_name_display), error.serverMessage ?: "")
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

    override fun onItemClick(view: View, `object`: BaseModel) {
        if (`object` is WorkerItems) {
            when (view.id) {
                R.id.containerMain -> {
                    resultLauncher.launch(
                        ProfileActivity.intent(
                            requireContext(), workerId = `object`.id, fromCandidate = true
                        )
                    )
                    startAct(requireContext())
                }
            }
        } else if (`object` is RolesResponse) {
            when (view.id) {
                R.id.imvCross -> {
                    removeChipsFromFilter(`object`)
                    loadCandidates()
                    searchChipList.remove(`object`)

                    if (activity is HomeActivityEmployer) {
                        (activity as HomeActivityEmployer).filterChipList.clear()
                        (activity as HomeActivityEmployer).filterChipList.addAll(searchChipList)
                    }
                    //noinspection NotifyDataSetChanged
                    adapter1.notifyDataSetChanged()
                    binding.recyclerView1.visibility =
                        if (searchChipList.isNotEmpty()) View.VISIBLE else View.GONE
                }
            }
        }
    }

    var resultLauncher =
        registerForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
            if (result.resultCode == 1009) {
                refreshListFromServer(searchWorker)
            }
        }

    fun refreshListFromServer(search: SearchWorkerFilterRequest) {
        searchWorker = search
        binding.txtCount.text = ""
        if (Utils.isNetworkAvailableWithoutMessage(requireContext())) {
            loadCandidates()
            if (activity is HomeActivityEmployer) {
                refreshFilterChip((activity as HomeActivityEmployer).filterChipList)
            }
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

    private fun removeChipsFromFilter(item: RolesResponse) {
        when (item.selectedValue) {
            "age" -> searchWorker.advanceFilter!!.age = "18-60"
            "role" -> searchWorker.advanceFilter!!.role = null
            "start_date" -> searchWorker.advanceFilter!!.startDate = null
            "language" -> searchWorker.advanceFilter!!.language =
                removeFilterValue(searchWorker.advanceFilter!!.language, item.selectedId.toString())
            "nationality" -> searchWorker.advanceFilter?.nationality =
                removeFilterValue(searchWorker.advanceFilter!!.nationality, item.selectedId.toString())
            "overseas_experience" -> searchWorker.advanceFilter!!.overseas_experience = null
            "current_location" -> searchWorker.advanceFilter!!.currentLocation = null
            "skills" -> searchWorker.advanceFilter!!.skills =
                removeFilterValue(searchWorker.advanceFilter!!.skills, item.selectedId.toString())
            "special_course" -> searchWorker.advanceFilter!!.special_course =
                removeFilterValue(searchWorker.advanceFilter!!.special_course, item.selectedId.toString())
            "contract_status" -> {
                searchWorker.advanceFilter!!.contract_status =
                    searchWorker.advanceFilter!!.contract_status!!.replace(item.selectedId.toString(), "")
                if (searchWorker.advanceFilter!!.contract_status!!.contains(",,")) {
                    searchWorker.advanceFilter!!.contract_status =
                        searchWorker.advanceFilter!!.contract_status!!.replace(",,", ",")
                }
                if (searchWorker.advanceFilter!!.contract_status!!.endsWith(",")) {
                    if (searchWorker.advanceFilter!!.contract_status!!.isNotEmpty()) {
                        searchWorker.advanceFilter!!.contract_status =
                            searchWorker.advanceFilter!!.contract_status!!.substring(
                                0,
                                searchWorker.advanceFilter!!.contract_status!!.length - 1
                            )
                    }
                }
                if (searchWorker.advanceFilter!!.contract_status!!.isEmpty()) {
                    searchWorker.advanceFilter!!.contract_status = null
                }
            }
            "marital_status" -> searchWorker.advanceFilter!!.marital_status = null
            "education" -> searchWorker.advanceFilter!!.education = null
            "gender" -> searchWorker.advanceFilter!!.gender = null
        }
    }

    fun removeFilterValue(value: String?, removeId: String): String? {
        return value
            ?.split(",")
            ?.filter { it.isNotBlank() && it != removeId }
            ?.takeIf { it.isNotEmpty() }
            ?.joinToString(",")
    }
}
