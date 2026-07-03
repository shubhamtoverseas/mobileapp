package ai.maidmatch.ui.employer.fragments
import dagger.hilt.android.AndroidEntryPoint

import ai.maidmatch.R
import ai.maidmatch.adapters.CardStackSuggestedWorkerAdapter
import ai.maidmatch.adapters.RecyclerViewAdapter
import ai.maidmatch.api.request.RequestBuilder
import ai.maidmatch.api.response.InternalStatus
import ai.maidmatch.base.BaseFragment
import ai.maidmatch.databinding.FragmentSuggestedEmployerBinding
import ai.maidmatch.interfaces.OnItemClickListener
import ai.maidmatch.models.ApplicantsItem
import ai.maidmatch.models.BaseModel
import ai.maidmatch.models.DataChild
import ai.maidmatch.models.FindJobResponseItem
import ai.maidmatch.models.MyExtraData
import ai.maidmatch.models.WorkerItems
import ai.maidmatch.ui.employer.activities.HomeActivityEmployer
import ai.maidmatch.ui.employer.activities.ThankYouActivityNewMatch
import ai.maidmatch.`object`.Constants
import ai.maidmatch.`object`.DataStoreUtils
import ai.maidmatch.`object`.FontManager
import ai.maidmatch.`object`.IntentSerializationHelper.withSerialized
import ai.maidmatch.utils.Utils
import ai.maidmatch.utils.observeResource
import ai.maidmatch.viewmodel.ApiViewModel
import ai.maidmatch.viewmodel.UserViewModel
import android.content.Intent
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.view.animation.LinearInterpolator
import androidx.databinding.DataBindingUtil
import androidx.lifecycle.ViewModelProvider
import androidx.recyclerview.widget.DefaultItemAnimator
import androidx.recyclerview.widget.LinearLayoutManager
import com.yuyakaido.android.cardstackview.CardStackLayoutManager
import com.yuyakaido.android.cardstackview.CardStackListener
import com.yuyakaido.android.cardstackview.Direction
import com.yuyakaido.android.cardstackview.StackFrom

@AndroidEntryPoint
class SuggestedFragmentEmployer : BaseFragment(), OnItemClickListener<BaseModel>, CardStackListener {
    lateinit var binding: FragmentSuggestedEmployerBinding
    var list: ArrayList<DataChild> = arrayListOf()
    private lateinit var activeJobsList: ArrayList<FindJobResponseItem>
    lateinit var viewModel: ApiViewModel
    lateinit var userModel: UserViewModel
    private lateinit var adapterActiveJObs: RecyclerViewAdapter<BaseModel>
    private val adapter by lazy { CardStackSuggestedWorkerAdapter(list, this) }
    var workerId = 0
    var jobId = 0
    var pageIndex = 1
    var pageLimit = Constants.PAGE
    var isLoading = false
    var pastVisibleItems = 0
    var visibleItemCount: Int = 0
    var totalItemCount: Int = 0
    var totalRecord: Int = 0
    private var itemPosition: Int = 0
    private var workerData = DataChild()

    private val manager by lazy { CardStackLayoutManager(requireContext(), this) }

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        binding = DataBindingUtil.inflate(
            inflater,
            R.layout.fragment_suggested_employer,
            container,
            false
        )
        FontManager.applyLocalizedFont(binding.root, requireContext())
        binding.clickListener = this
        return binding.root
    }
    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        init()
        viewModel = ViewModelProvider(this)[ApiViewModel::class.java]
        observeLoaderAndError(viewModel)
        userModel = ViewModelProvider(this)[UserViewModel::class.java]
        observeLoaderAndError(userModel)
        initialize()
        if (Utils.isNetworkAvailableWithoutMessage(requireContext())) {
            suggestedWorker(pageIndex, pageLimit)
        }
    }
    private fun initialize() {
        manager.setStackFrom(StackFrom.Top)
        manager.setVisibleCount(3)
        manager.setTranslationInterval(8.0f)
        manager.setScaleInterval(0.95f)
        manager.setSwipeThreshold(0.3f)
        manager.setMaxDegree(20.0f)
        manager.setDirections(Direction.HORIZONTAL)
        manager.setCanScrollHorizontal(false)
        manager.setCanScrollVertical(false)
        manager.setOverlayInterpolator(LinearInterpolator())
        val extraData = MyExtraData()
        extraData.layout = R.layout.item_skills_employer
        extraData.orientation = LinearLayoutManager.HORIZONTAL
        extraData.layout1 = R.layout.item_experience_worker_details
        extraData.orientation1 = LinearLayoutManager.VERTICAL
        extraData.layout2 = R.layout.item_expanded_list

        adapter.extraData = extraData
        binding.cardStackView.layoutManager = manager
        binding.cardStackView.adapter = adapter
        binding.cardStackView.itemAnimator.apply {
            if (this is DefaultItemAnimator) {
                supportsChangeAnimations = false
            }
        }
        binding.okayTxt.setOnClickListener{
            binding.okayTxt.visibility = View.GONE
            binding.txtNoData.text = getString(R.string.suggested_message_employe)
            binding.txtNo.visibility = View.VISIBLE
        }
    }

    private fun init() {
        activeJobsList = arrayListOf()
    }


    private fun suggestedWorker(pageIndex: Int, pageLimit: Int) {
        viewModel.getSuggestedWorker(requireActivity(), pageIndex, pageLimit)
            .observe(viewLifecycleOwner) {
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
                                totalRecord = it.data.dataObject!!.total!!
                                if (activity is HomeActivityEmployer) {
                                    (activity as HomeActivityEmployer).setSuggestedCount(totalRecord)
                                }
                                if (!it.data.dataObject!!.data.isNullOrEmpty()) {
                                    list.clear()
                                    list.addAll(it.data.dataObject!!.data!!)
                                    //noinspection NotifyDataSetChanged
                                    adapter.notifyDataSetChanged()
                                    binding.cardStackView.visibility = View.VISIBLE
                                    binding.txtNoData.visibility = View.GONE
                                    binding.txtNo.visibility = View.GONE
                                }
                                else {
                                    binding.cardStackView.visibility = View.GONE
                                    binding.txtNoData.visibility = View.VISIBLE
                                    binding.imvNoData.visibility = View.VISIBLE
                                    binding.txtNo.visibility = View.VISIBLE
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
                    InternalStatus.ERROR -> {
                        enableLoadingBar(false)
                        processError(it.errorMessage, it.exception, it.statusCode)

                    }

                    InternalStatus.IDLE -> {
    // no-op
}
                }
            }
    }

    private fun unInterestedProfile(request: RequestBuilder) {
        viewModel.unInterestedProfile(requireActivity(), request)
            .observeResource(this) {
                        if (it.data?.status != null) {
                            if (it.data.status!!) {
                                if (activity is HomeActivityEmployer) {
                                    totalRecord -= 1
                                    (activity as HomeActivityEmployer).setSuggestedCount(totalRecord)
                                }
                                if (totalRecord > 0) {
                                    binding.cardStackView.visibility = View.VISIBLE
                                    binding.txtNoData.visibility = View.GONE
                                    binding.txtNo.visibility = View.GONE
                                } else {
                                    binding.cardStackView.visibility = View.GONE
                                   // binding.okayTxt.visibility = View.VISIBLE
                                  //  binding.txtNoData.text = getString(R.string.no_problem_we_ll_continue_searching_for_qualified_candidates_for_you_to_review)
                                    binding.txtNoData.visibility = View.VISIBLE
                                    binding.imvNoData.visibility = View.VISIBLE
                                    binding.txtNo.visibility = View.VISIBLE
                                }
                                if (Utils.isNetworkAvailableWithoutMessage(requireContext())) {
                                    suggestedWorker(pageIndex, pageLimit)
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

    private fun interestedProfile(request: RequestBuilder) {
        viewModel.interestedProfile(requireActivity(), request)
            .observeResource(this) {
                        if (it.data?.status != null) {
                            if (it.data.status!!) {
                                if (activity is HomeActivityEmployer) {
                                    totalRecord -= 1
                                    (activity as HomeActivityEmployer).setSuggestedCount(totalRecord)
                                }
                                if (totalRecord > 0) {
                                    binding.cardStackView.visibility = View.VISIBLE
                                    binding.txtNoData.visibility = View.GONE
                                    binding.txtNo.visibility = View.GONE
                                } else {
                                    binding.cardStackView.visibility = View.GONE
                                    binding.txtNoData.visibility = View.VISIBLE
                                    binding.imvNoData.visibility = View.VISIBLE
                                    binding.txtNo.visibility = View.VISIBLE
                                }
                                if(totalRecord ==0){
                                    scheduleInterview()
                                }
                                if (Utils.isNetworkAvailableWithoutMessage(requireContext())) {
                                    suggestedWorker(pageIndex, pageLimit)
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

    private fun scheduleInterview() {
        val item = ApplicantsItem()
        item.jobId = jobId
        item.worker_id = workerId
        item.employer_id = DataStoreUtils.getIntDataFromPreferences(Constants.PREFERENCE_KEY_ID,requireContext())
        val workerItem = WorkerItems()
        workerItem.image = workerData.workerItem?.image
        workerItem.name = workerData.workerItem?.name
        workerItem.age = workerData.workerItem?.age
        workerItem.id = workerData.workerItem?.id
        workerItem.nationality_info = workerData.workerItem?.nationality
        item.workerItems = workerItem
        switchActivity(
            Intent(
                requireContext(),
                ThankYouActivityNewMatch::class.java
            ).withSerialized(
                Constants.INTENT_KEY_DATA,
                item
            )
        )
    }



    override fun onItemClick(view: View, `object`: BaseModel) {
        if (`object` is DataChild) {
            when (view.id) {
                R.id.btnDecline -> {
                    if (Utils.isNetworkAvailableWithoutMessage(requireContext())) {
                        workerId = `object`.workerId!!
                        val requestBuilder = RequestBuilder()
                        requestBuilder.worker_id = `object`.workerId
                        requestBuilder.job_id = `object`.jobId
                        unInterestedProfile(requestBuilder)
                    }
                }
                R.id.btnInterested -> {
                    if (Utils.isNetworkAvailableWithoutMessage(requireContext())) {
                        workerId = `object`.workerId!!
                        jobId = `object`.jobId!!
                        val requestBuilder = RequestBuilder()
                        requestBuilder.job_id = jobId
                        requestBuilder.worker_id = workerId
                        workerData = `object`
                        interestedProfile(requestBuilder)
                    }
                }
                R.id.llShare -> {
                    if (!`object`.workerItem?.shareLink.isNullOrEmpty()) {
                        shareWorkerProfile(`object`.workerItem.shareLink)
                    }
                }
                R.id.blurView -> {
                    `object`.isFull = false
                    adapter.notifyItemChanged(list.indexOf(`object`))
                }
                R.id.ivProfile -> {
                    `object`.isFull = true
                    adapter.notifyItemChanged(list.indexOf(`object`))
                }

            }
        } else if (`object` is FindJobResponseItem) {
            when (view.id) {
                R.id.containerMain -> {
                    Utils.resetListSelection(activeJobsList)
                    activeJobsList[activeJobsList.indexOf(`object`)].isSelect = true
                    //noinspection NotifyDataSetChanged
                    adapterActiveJObs.notifyDataSetChanged()
                }
            }
        }
    }

    fun shareWorkerProfile(url: String) {
        val shareText = "Check out this job on MaidMatch: $url"

        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_TEXT, shareText)
        }
        startActivity(Intent.createChooser(intent, "Share via"))
    }
    override fun onCardDragging(direction: Direction?, ratio: Float) {

    }

    override fun onCardSwiped(direction: Direction?) {
        workerId = list[itemPosition].workerId!!
        jobId = list[itemPosition].jobId!!
        workerData = list[itemPosition]
        if (direction!!.name == "Right") {
            if (Utils.isNetworkAvailableWithoutMessage(requireContext())) {
                val requestBuilder = RequestBuilder()
                requestBuilder.job_id = jobId
                requestBuilder.worker_id = workerId
                interestedProfile(requestBuilder)
            }
        } else {
            if (Utils.isNetworkAvailableWithoutMessage(requireContext())) {
                val requestBuilder = RequestBuilder()
                requestBuilder.worker_id = workerId
                requestBuilder.job_id = jobId
                unInterestedProfile(requestBuilder)
            }
        }
    }

    override fun onCardRewound() {

    }

    override fun onCardCanceled() {

    }

    override fun onCardAppeared(view: View?, position: Int) {
        itemPosition = position
    }

    override fun onCardDisappeared(view: View?, position: Int) {

    }


    fun nextSuggestion() {
        if (Utils.isNetworkAvailableWithoutMessage(requireContext())) {
            if(itemPosition>=0) {
                workerId = list[itemPosition].workerId!!
                val requestBuilder = RequestBuilder()
                requestBuilder.worker_id = workerId
                requestBuilder.job_id = list[itemPosition].jobId
                unInterestedProfile(requestBuilder)
            }
        }
    }
}
