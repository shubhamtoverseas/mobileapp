package ai.maidmatch.ui.worker.fragments
import dagger.hilt.android.AndroidEntryPoint


import ai.maidmatch.R
import ai.maidmatch.adapters.PagingRecyclerAdapter
import ai.maidmatch.adapters.RecyclerViewAdapter
import ai.maidmatch.api.request.InterviewRequest
import ai.maidmatch.api.request.RequestBuilder
import ai.maidmatch.api.response.InternalStatus
import ai.maidmatch.base.BaseFragment
import ai.maidmatch.data.paging.PagedLoadException
import ai.maidmatch.databinding.FragmentCancelledInterviewBinding
import ai.maidmatch.interfaces.OnItemClickListener
import ai.maidmatch.models.BaseModel
import ai.maidmatch.models.DateItem
import ai.maidmatch.models.InterviewDetailResponse
import ai.maidmatch.ui.worker.activities.CancelledInterviewActivity
import ai.maidmatch.`object`.Constants
import ai.maidmatch.utils.Utils
import ai.maidmatch.viewmodel.ApiViewModel
import ai.maidmatch.viewmodel.UserViewModel
import android.content.Intent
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
import androidx.paging.PagingData
import androidx.recyclerview.widget.LinearLayoutManager
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch

@AndroidEntryPoint
class CancelledInterviewFragment : BaseFragment(), OnItemClickListener<BaseModel> {

    lateinit var binding: FragmentCancelledInterviewBinding
    private lateinit var adapterDate: RecyclerViewAdapter<BaseModel>
    private lateinit var adapter: PagingRecyclerAdapter<InterviewDetailResponse>
    private var datesList: ArrayList<DateItem> = arrayListOf()
    lateinit var viewModel: ApiViewModel
    lateinit var userModel: UserViewModel
    var type: Int = 10 //for Cancelled
    var interviewRequest = InterviewRequest()
    var selectedDate = ""
    private var refreshScreen = true
    private var interviewsJob: Job? = null

    override fun onResume() {
        super.onResume()
        if (refreshScreen) {
            init()
        }
        refreshScreen = true
    }

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        binding = DataBindingUtil.inflate(
            inflater,
            R.layout.fragment_cancelled_interview,
            container,
            false
        )
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        hitScreenVisitEventByDefault = false
        enableLoadingBar(false)
    }

    private fun init() {
        binding.card1.visibility = View.GONE
        binding.layoutBanner.llInfo.background = ContextCompat.getDrawable(requireActivity(), R.color._CCEBFE)
        binding.layoutBanner.txtInfo.text = requireActivity().getString(R.string.to_reschedule_an_interview)
        viewModel = ViewModelProvider(this)[ApiViewModel::class.java]
        observeLoaderAndError(viewModel)
        userModel = ViewModelProvider(this)[UserViewModel::class.java]
        observeLoaderAndError(userModel)
        setUpRecyclerView()
        observeInterviewsLoadState()

        if (Utils.isNetworkAvailableWithoutMessage(requireContext())) {
            val parentFrag: InterviewTabFragment =
                this@CancelledInterviewFragment.parentFragment as InterviewTabFragment
            if (parentFrag.getTabCount(3) == 0) {
                getDates()
            } else {
                val requestStatus = RequestBuilder()
                requestStatus.status = type
                viewModel.markAsReadInterview(requireActivity(), requestStatus)
                    .observe(viewLifecycleOwner) {
                        when (it.internalStatus) {
                            InternalStatus.LOADING -> { }
                            InternalStatus.SUCCESS -> {
                                enableLoadingBar(false)
                                if (it.data?.status != null) {
                                    if (it.data.status!!) {
                                        getDates()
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
                            InternalStatus.ERROR -> {
                                enableLoadingBar(false)
                                processError(it.errorMessage, it.exception, it.statusCode)
                            }
                            InternalStatus.IDLE -> { }
                        }
                    }
            }
        }
    }

    private fun setUpRecyclerView() {
        adapterDate = RecyclerViewAdapter(datesList, this, R.layout.item_dates)
        binding.recyclerviewDates.adapter = adapterDate
        binding.recyclerviewDates.layoutManager =
            LinearLayoutManager(context, LinearLayoutManager.HORIZONTAL, false)

        binding.recyclerView.layoutManager = LinearLayoutManager(requireContext())
        adapter = PagingRecyclerAdapter(R.layout.item_interview_worker, this)
        binding.recyclerView.adapter = adapter
    }

    /** (Re)starts collecting the paged cancelled interviews for the selected date (AN-19). */
    private fun loadInterviews() {
        interviewRequest.limit = Constants.PAGE
        interviewRequest.type = type
        interviewRequest.interview_date = selectedDate
        interviewsJob?.cancel()
        interviewsJob = viewLifecycleOwner.lifecycleScope.launch {
            // Cancelled rows don't get a stamped title/isSelect (the old code left them as-is).
            viewModel.interviewWorkerPaged(interviewRequest, "", itemSelected = false)
                .collectLatest { adapter.submitData(it) }
        }
    }

    private fun observeInterviewsLoadState() {
        viewLifecycleOwner.lifecycleScope.launch {
            adapter.loadStateFlow.collectLatest { states ->
                val refresh = states.refresh

                val initialLoading = refresh is LoadState.Loading && adapter.itemCount == 0
                binding.interviewListShimmer.isVisible = initialLoading
                if (initialLoading) binding.recyclerView.visibility = View.GONE

                enableLoadingBar(states.append is LoadState.Loading)

                when (refresh) {
                    is LoadState.NotLoading -> {
                        binding.interviewListShimmer.visibility = View.GONE
                        binding.recyclerviewDates.visibility = View.VISIBLE
                        val empty = adapter.itemCount == 0
                        binding.recyclerView.isVisible = !empty
                        binding.txtNoData.isVisible = empty
                        binding.imvNoData.isVisible = empty
                        binding.card1.isVisible = !empty
                    }

                    is LoadState.Error -> {
                        binding.interviewListShimmer.visibility = View.GONE
                        binding.recyclerView.visibility = View.GONE
                        binding.txtNoData.visibility = View.VISIBLE
                        binding.imvNoData.visibility = View.VISIBLE
                        binding.card1.visibility = View.GONE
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

    override fun onItemClick(view: View, `object`: BaseModel) {
        if (`object` is InterviewDetailResponse) {
            resultLauncher.launch(
                Intent(requireContext(), CancelledInterviewActivity::class.java)
                    .putExtra(Constants.INTENT_KEY_DATA, `object`.id)
                    .putExtra(Constants.INTENT_KEY_DATA_TWO, type)
            )
            startAct(requireContext())
        } else if (`object` is DateItem) {
            when (view.id) {
                R.id.card1 -> {
                    if (!`object`.isSelect) {
                        Utils.resetListSelection(datesList)
                        datesList[datesList.indexOf(`object`)].isSelect = true
                        //noinspection NotifyDataSetChanged
                        adapterDate.notifyDataSetChanged()
                        selectedDate = `object`.interviewDate!!
                        loadInterviews()
                    }
                }
            }
        }
    }

    private fun getDates() {
        viewModel.interviewDates(requireActivity(), type).observe(viewLifecycleOwner) { result ->
            when (result.internalStatus) {
                InternalStatus.LOADING -> {
                    binding.shimmerLayout.startShimmer()
                    binding.shimmerLayout.visibility = View.VISIBLE
                    binding.recyclerviewDates.visibility = View.GONE
                }
                InternalStatus.SUCCESS -> {
                    result.data?.let { data ->
                        if (data.status == true) {
                            updateTabBadge()
                            handleDateData(data.dataObject?.date)
                        } else {
                            handleErrorStatus(result.statusCode, data.message)
                        }
                    }
                }
                InternalStatus.ERROR -> {
                    enableLoadingBar(false)
                    processError(result.errorMessage, result.exception, result.statusCode)
                    showNoDataView()
                }
                InternalStatus.IDLE -> { }
            }
        }
    }

    private fun updateTabBadge() {
        (parentFragment as? InterviewTabFragment)?.setTabBadge(3, 0)
    }

    private fun handleDateData(dateData: List<DateItem>?) {
        if (!dateData.isNullOrEmpty()) {
            selectedDate = dateData[0].interviewDate ?: ""
            datesList.apply {
                clear()
                dateData[0].isSelect = true
                addAll(dateData)
            }
            //noinspection NotifyDataSetChanged
            adapterDate.notifyDataSetChanged()
            if (selectedDate.isNotEmpty()) {
                loadInterviews()
            } else {
                binding.recyclerView.visibility = View.GONE
                binding.txtNoData.visibility = View.VISIBLE
            }
        } else {
            showNoDataView()
        }
    }

    private fun handleErrorStatus(statusCode: Int?, message: String?) {
        when (statusCode) {
            Constants.UNAUTHORIZED -> suspendOnInfo(getString(R.string.app_name), message.orEmpty())
            else -> {
                onInfo(message.orEmpty())
                showNoDataView()
            }
        }
    }

    private fun showNoDataView() {
        datesList.clear()
        //noinspection NotifyDataSetChanged
        adapterDate.notifyDataSetChanged()
        adapter.submitData(viewLifecycleOwner.lifecycle, PagingData.empty())

        with(binding) {
            shimmerLayout.stopShimmer()
            shimmerLayout.visibility = View.GONE
            recyclerView.visibility = View.GONE
            txtNoData.visibility = View.VISIBLE
            imvNoData.visibility = View.VISIBLE
            card1.visibility = View.GONE
        }
    }

    var resultLauncher =
        registerForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
            when (result.resultCode) {
                1005 -> getDates()
                1008 -> refreshScreen = false
                1009 -> getDates()
            }
        }
}
