package ai.maidmatch.ui.worker.fragments
import dagger.hilt.android.AndroidEntryPoint

import ai.maidmatch.R
import ai.maidmatch.adapters.CardStackSuggestedJobAdapter
import ai.maidmatch.api.request.RequestBuilder
import ai.maidmatch.api.response.InternalStatus
import ai.maidmatch.base.BaseFragment
import ai.maidmatch.databinding.FragmentSuggestedBinding
import ai.maidmatch.interfaces.OnItemClickListener
import ai.maidmatch.models.BaseModel
import ai.maidmatch.models.FindJobResponseItem
import ai.maidmatch.models.MyExtraData
import ai.maidmatch.`object`.Constants
import ai.maidmatch.`object`.DataStoreUtils
import ai.maidmatch.ui.worker.activities.HomeActivity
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
import androidx.core.content.res.ResourcesCompat
import androidx.databinding.DataBindingUtil
import androidx.lifecycle.ViewModelProvider
import androidx.recyclerview.widget.DefaultItemAnimator
import com.yuyakaido.android.cardstackview.CardStackLayoutManager
import com.yuyakaido.android.cardstackview.Direction
import com.yuyakaido.android.cardstackview.StackFrom
import com.yuyakaido.android.cardstackview.SwipeableMethod


@AndroidEntryPoint
class SuggestedFragment : BaseFragment(), OnItemClickListener<BaseModel> {

    lateinit var binding: FragmentSuggestedBinding
    var list: ArrayList<FindJobResponseItem> = arrayListOf()
    private val adapter by lazy { CardStackSuggestedJobAdapter(list, this) }
    lateinit var viewModel: ApiViewModel
    lateinit var userModel: UserViewModel
    var pageIndex = 1
    var pageLimit = Constants.PAGE
    var isLoading = false
    var pastVisibleItems = 0
    var visibleItemCount: Int = 0
    var totalItemCount: Int = 0
    var totalRecord: Int = 0

    private val manager by lazy { CardStackLayoutManager(requireContext()) }


    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View{
        binding = DataBindingUtil.inflate(inflater, R.layout.fragment_suggested, container, false)
        init()
        return binding.root
    }

    private fun init() {
        viewModel = ViewModelProvider(this)[ApiViewModel::class.java]
        observeLoaderAndError(viewModel)
        userModel = ViewModelProvider(this)[UserViewModel::class.java]
        observeLoaderAndError(userModel)
        setupCardStackView()
    }

    private fun setupCardStackView() {
        initialize()
    }

    private fun initialize() {
        manager.setStackFrom(StackFrom.None)
        manager.setVisibleCount(3)
        manager.setTranslationInterval(8.0f)
        manager.setScaleInterval(0.95f)
      //  manager.setSwipeThreshold(0.3f)
        manager.setMaxDegree(20.0f)
        manager.setDirections(Direction.HORIZONTAL)
        manager.setCanScrollHorizontal(true)
        manager.setCanScrollVertical(false)
        manager.setSwipeableMethod(SwipeableMethod.None)
        manager.setOverlayInterpolator(LinearInterpolator())
        binding.cardStackView.layoutManager = manager
        binding.cardStackView.adapter = adapter
        binding.cardStackView.itemAnimator.apply {
            if (this is DefaultItemAnimator) {
                supportsChangeAnimations = false
            }
        }
         if (Utils.isNetworkAvailableWithoutMessage(requireContext())) {
             suggestedJob(pageIndex, pageLimit)
         }
    }

    override fun onItemClick(view: View, `object`: BaseModel) {
        if (`object` is FindJobResponseItem) {
            when (view.id) {
                R.id.btnInterested -> {
                    val requestBuilder = RequestBuilder()
                    requestBuilder.status = 2 //for apply status is 2 and 1 for cancel
                 //   requestBuilder.worker_id = DataStoreUtils.getIntDataFromPreferences(Constants.PREFERENCE_KEY_USER_ID, requireContext())
                    requestBuilder.job_id = `object`.id
                    requestBuilder.employer_id = `object`.employerId
                    applyJob(requestBuilder)
                }
                R.id.btnDecline -> {
                    val requestBuilder = RequestBuilder()
                    requestBuilder.status = 1 //for apply status is 2 and
                    // 1 for cancel
                 //   requestBuilder.worker_id = DataStoreUtils.getIntDataFromPreferences(Constants.PREFERENCE_KEY_USER_ID, requireContext())
                    requestBuilder.job_id = `object`.id
                    requestBuilder.employer_id = `object`.employerId
                    applyJob(requestBuilder)
                }
                R.id.txtShare -> {
                    if (!`object`.shareLink.isNullOrEmpty()) {
                        shareWorkerProfile(`object`.shareLink)
                    }else{
                        onInfo(getString(R.string.no_link_found))
                    }
                }
            }
        }
    }
    fun shareWorkerProfile(url: String) {
        val shareText = "Check out this helper on MaidMatch: $url"

        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_TEXT, shareText)
        }
        startActivity(Intent.createChooser(intent, "Share via"))
    }
    private fun applyJob(request: RequestBuilder) {
        viewModel.manageJob(requireActivity(), request)
            .observeResource(this) {
                if (it.data?.status != null) {
                            if (it.data.status!!) {
                                if (it.data.statusValue == 2) {
                                    if (Utils.getFirstTimeRun(requireContext()) == 0) {
                                        showSuccessDialog(
                                            resources.getString(R.string.we_ll_notify_you_if_the_employer_is_interested),
                                            resources.getString(R.string.got_it),
                                            1,
                                            this,
                                            1002
                                        )
                                    } else {
                                        pageIndex = 1
                                        suggestedJob(pageIndex, pageLimit)
                                     //   onInfo("", it.data.message!!,"Ok",this, 1002)
                                    }
                                }
                                else {
                                    pageIndex = 1
                                    suggestedJob(pageIndex, pageLimit)
                                 //   onInfo("", it.data.message!!,"Ok",this, 1002)
                                }
                                if (activity is HomeActivity) {
                                    totalRecord -= 1
                                    (activity as HomeActivity).setSuggestedCount(totalRecord)
                                }
                                if (totalRecord > 0) {
                                    binding.cardStackView.visibility = View.VISIBLE
                                    binding.noData.visibility = View.GONE
                                    binding.noDataTitle.visibility = View.GONE
                                    binding.imvNoData.visibility = View.GONE
                                } else {

                                    println("suggested profile status>> "+DataStoreUtils.getStringDataFromPreferences(Constants.PREFERENCE_WORKER_STATUS, requireContext()))
                                    if(DataStoreUtils.getStringDataFromPreferences(Constants.PREFERENCE_WORKER_STATUS, requireContext())==getString(R.string.available)){
                                        binding.cardStackView.visibility = View.GONE
                                        binding.noData.visibility = View.VISIBLE
                                        binding.noDataTitle.visibility = View.VISIBLE
                                        binding.imvNoData.visibility = View.VISIBLE
                                        // When noData text is needed

                                    }else{
                                        // When noData text should be hidden
                                        updateNoDataLayout()
                                    }

                                    (activity as HomeActivity).binding.toolbarLayout.toolbarTitle.text = getString(R.string.suggested)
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

    private fun updateNoDataLayout() {
        binding.noData.visibility = View.GONE
        binding.noDataTitle.visibility = View.GONE
        binding.imvNoData.visibility = View.GONE
        binding.noDataTitleIncomplete.visibility = View.VISIBLE
        binding.imvNoDataIncomplete.visibility = View.VISIBLE

        binding.noDataTitleIncomplete.text =
            getString(R.string.complete_your_profile_to_receive_personalized_job_recommendations_from_our_team)
    }

    override fun onDestroyView() {
        super.onDestroyView()
        (activity as HomeActivity).binding.toolbarLayout.toolbarTitle.apply {
            typeface = ResourcesCompat.getFont(
                context,
                R.font.cooper_light
            )
        }
    }
    override fun onDialogClick(isOk: Boolean, tag: Int, extraData: MyExtraData) {
        super.onDialogClick(isOk, tag, extraData)
        if (isOk && tag == 1002) {

            pageIndex = 1
            suggestedJob(pageIndex, pageLimit)
        }


    }

    private fun suggestedJob(pageIndex: Int, pageLimit: Int) {
        viewModel.getSuggestedJobs(requireActivity(), pageIndex, pageLimit)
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

                                val jobRefId = it.data.dataObject!!.data?.get(0)?.referenceId
                                if (activity is HomeActivity) {
                                    (activity as HomeActivity).setSuggestedCount(totalRecord)
                                    if(jobRefId!=null) {
                                        (activity as HomeActivity).binding.toolbarLayout.toolbarTitle.apply {
                                            text =  jobRefId
                                            typeface = ResourcesCompat.getFont(
                                                context,
                                                R.font.mabry_pro
                                            )
                                        }
                                    }
                                }
                                if (!it.data.dataObject!!.data.isNullOrEmpty()) {
                                    list.clear()
                                    list.add(it.data.dataObject!!.data!![0])
                                    //noinspection NotifyDataSetChanged
                                    adapter.notifyDataSetChanged()
                                    binding.cardStackView.visibility = View.VISIBLE
                                    binding.noData.visibility = View.GONE
                                    binding.noDataTitle.visibility = View.GONE
                                    binding.imvNoData.visibility = View.GONE
                                  //  viewModel.getJobViewIncrease()
                                   // val requestBuilder = RequestBuilder()
                                   // requestBuilder.job_id = `object`.id
                                  //  jobViewIncrease(requestBuilder)
                                } else {
                                    println("suggested profile status>> "+DataStoreUtils.getStringDataFromPreferences(Constants.PREFERENCE_WORKER_STATUS, requireContext()))

                                    if(DataStoreUtils.getStringDataFromPreferences(Constants.PREFERENCE_WORKER_STATUS, requireContext())==getString(R.string.available)){
                                        binding.cardStackView.visibility = View.GONE
                                        binding.noData.visibility = View.VISIBLE
                                        binding.noDataTitle.visibility = View.VISIBLE
                                        binding.imvNoData.visibility = View.VISIBLE
                                    }else{
                                        // When noData text should be hidden
                                        updateNoDataLayout()
                                    }

                                    (activity as HomeActivity).binding.toolbarLayout.toolbarTitle.text = getString(R.string.suggested)
                                }
                            }

                            else {
                                when (it.statusCode) {
                                    Constants.UNAUTHORIZED -> {
                                        suspendOnInfo(
                                            resources.getString(R.string.app_name_display),
                                            it.data.message!!
                                        )
                                    }
                                    else -> {
                                        if(it.data.message!! != "Suggested job not found"){
                                          onInfo(it.data.message!!)
                                        }else{
                                            if(DataStoreUtils.getStringDataFromPreferences(Constants.PREFERENCE_WORKER_STATUS, requireContext())==getString(R.string.available)){
                                                binding.cardStackView.visibility = View.GONE
                                                binding.noData.visibility = View.VISIBLE
                                                binding.noDataTitle.visibility = View.VISIBLE
                                                binding.imvNoData.visibility = View.VISIBLE
                                            }else{
                                                    // When noData text should be hidden
                                                updateNoDataLayout()
                                            }
                                        }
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
}

