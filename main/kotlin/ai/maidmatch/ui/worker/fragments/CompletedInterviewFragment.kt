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
import ai.maidmatch.databinding.FragmentCompletedInterviewBinding
import ai.maidmatch.interfaces.OnItemClickListener
import ai.maidmatch.models.BaseModel
import ai.maidmatch.models.DateItem
import ai.maidmatch.models.InterviewDetailResponse
import ai.maidmatch.ui.worker.activities.CompletedInterviewActivity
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
class CompletedInterviewFragment : BaseFragment(), OnItemClickListener<BaseModel> {

    lateinit var binding: FragmentCompletedInterviewBinding
    private lateinit var adapterDate: RecyclerViewAdapter<BaseModel>
    private lateinit var adapter: PagingRecyclerAdapter<InterviewDetailResponse>
    private var datesList: ArrayList<DateItem> = arrayListOf()
    lateinit var viewModel: ApiViewModel
    lateinit var userModel: UserViewModel
    var type: Int = 6 //for completed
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
            R.layout.fragment_completed_interview,
            container,
            false
        )
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        hitScreenVisitEventByDefault = false
    }

    private fun init() {
        binding.card1.visibility = View.GONE
        binding.layoutBanner.llInfo.background = ContextCompat.getDrawable(requireActivity(), R.color._CBF6F1)
        binding.layoutBanner.txtInfo.text = requireActivity().getString(R.string.we_ll_let_you_know_asap_if_we_hear_back_from_the_employer)
        viewModel = ViewModelProvider(this)[ApiViewModel::class.java]
        observeLoaderAndError(viewModel)
        userModel = ViewModelProvider(this)[UserViewModel::class.java]
        observeLoaderAndError(userModel)
        setUpRecyclerView()
        observeInterviewsLoadState()

        if (Utils.isNetworkAvailableWithoutMessage(requireContext())) {
            val parentFrag: InterviewTabFragment =
                this@CompletedInterviewFragment.parentFragment as InterviewTabFragment

            if (parentFrag.getTabCount(2) == 0) {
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
                                        if (Utils.isNetworkAvailableWithoutMessage(requireContext())) {
                                            getDates()
                                        }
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
        binding.recyclerViewDates.adapter = adapterDate
        binding.recyclerViewDates.layoutManager = LinearLayoutManager(context, LinearLayoutManager.HORIZONTAL, false)

        binding.recyclerView.layoutManager = LinearLayoutManager(requireContext())
        adapter = PagingRecyclerAdapter(R.layout.item_interview_worker, this)
        binding.recyclerView.adapter = adapter
    }

    /** (Re)starts collecting the paged completed interviews for the selected date (AN-19). */
    private fun loadInterviews() {
        interviewRequest.limit = Constants.PAGE
        interviewRequest.type = type
        interviewRequest.interview_date = selectedDate
        interviewsJob?.cancel()
        interviewsJob = viewLifecycleOwner.lifecycleScope.launch {
            viewModel.interviewWorkerPaged(
                interviewRequest,
                resources.getString(R.string.completed_interview),
                itemSelected = false,
            ).collectLatest { adapter.submitData(it) }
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
                        binding.recyclerViewDates.visibility = View.VISIBLE
                        val empty = adapter.itemCount == 0
                        binding.recyclerView.isVisible = !empty
                        binding.txtNoData.isVisible = empty
                        binding.imvNoData.isVisible = empty
                        binding.card1.isVisible = !empty

                        // After a QR-scan completes an interview, auto-open its detail once the list
                        // has loaded (preserves the old post-fetch behavior).
                        if (!empty && isQRInterviewComplete) {
                            isQRInterviewComplete = false
                            resultLauncher.launch(
                                Intent(requireContext(), CompletedInterviewActivity::class.java)
                                    .putExtra(Constants.INTENT_KEY_DATA, interviewId)
                                    .putExtra(Constants.INTENT_KEY_DATA_TWO, type)
                            )
                            startAct(requireContext())
                        }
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
                Intent(requireContext(), CompletedInterviewActivity::class.java)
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
        viewModel.interviewDates(requireActivity(), type)
            .observe(viewLifecycleOwner) {
                when (it.internalStatus) {
                    InternalStatus.LOADING -> {
                        binding.shimmerLayout.startShimmer()
                        binding.shimmerLayout.visibility = View.VISIBLE
                        binding.recyclerViewDates.visibility = View.GONE
                    }
                    InternalStatus.SUCCESS -> {
                        if (it.data?.status != null) {
                            if (it.data.status!!) {
                                val parentFrag: InterviewTabFragment =
                                    this@CompletedInterviewFragment.parentFragment as InterviewTabFragment
                                parentFrag.setTabBadge(2, 0)
                                if (it.data.dataObject!!.date.isNotEmpty()) {
                                    selectedDate = it.data.dataObject!!.date[0].interviewDate!!
                                    datesList.clear()
                                    it.data.dataObject!!.date[0].isSelect = true
                                    datesList.addAll(it.data.dataObject!!.date)
                                    //noinspection NotifyDataSetChanged
                                    adapterDate.notifyDataSetChanged()
                                    if (selectedDate.isNotEmpty()) {
                                        loadInterviews()
                                    } else {
                                        binding.recyclerView.visibility = View.GONE
                                        binding.txtNoData.visibility = View.VISIBLE
                                        binding.imvNoData.visibility = View.VISIBLE
                                    }
                                } else {
                                    datesList.clear()
                                    //noinspection NotifyDataSetChanged
                                    adapterDate.notifyDataSetChanged()
                                    adapter.submitData(viewLifecycleOwner.lifecycle, PagingData.empty())
                                    enableLoadingBar(false)
                                    binding.shimmerLayout.stopShimmer()
                                    binding.shimmerLayout.visibility = View.GONE
                                    binding.recyclerView.visibility = View.GONE
                                    binding.recyclerViewDates.visibility = View.VISIBLE
                                    binding.txtNoData.visibility = View.VISIBLE
                                    binding.imvNoData.visibility = View.VISIBLE
                                    binding.card1.visibility = View.GONE
                                }
                            } else {
                                when (it.statusCode) {
                                    Constants.UNAUTHORIZED -> suspendOnInfo(
                                        resources.getString(R.string.app_name_display),
                                        it.data.message!!
                                    )
                                    else -> {
                                        onInfo(it.data.message!!)
                                        binding.recyclerView.visibility = View.GONE
                                        binding.txtNoData.visibility = View.VISIBLE
                                        binding.imvNoData.visibility = View.VISIBLE
                                        binding.card1.visibility = View.GONE
                                    }
                                }
                            }
                        }
                    }
                    InternalStatus.ERROR -> {
                        enableLoadingBar(false)
                        processError(it.errorMessage, it.exception, it.statusCode)
                        binding.recyclerView.visibility = View.GONE
                        binding.txtNoData.visibility = View.VISIBLE
                        binding.imvNoData.visibility = View.VISIBLE
                        binding.card1.visibility = View.GONE
                    }
                    InternalStatus.IDLE -> { }
                }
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
