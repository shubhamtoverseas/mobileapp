package ai.maidmatch.ui.worker.activities
import dagger.hilt.android.AndroidEntryPoint

import ai.maidmatch.R
import ai.maidmatch.adapters.RecyclerViewAdapter
import ai.maidmatch.api.request.SearchWorkerFilterRequest
import ai.maidmatch.api.response.InternalStatus
import ai.maidmatch.base.BaseActivity
import ai.maidmatch.databinding.ActivityUpcomingInterviewsEmployerBinding
import ai.maidmatch.interfaces.OnItemClickListener
import ai.maidmatch.models.ApplicantsItem
import ai.maidmatch.models.BaseModel
import ai.maidmatch.models.InterviewItem
import ai.maidmatch.`object`.Constants
import ai.maidmatch.`object`.FontManager
import ai.maidmatch.utils.Utils
import ai.maidmatch.viewmodel.ApiViewModel
import android.content.Intent
import android.os.Bundle
import android.view.View
import androidx.activity.OnBackPressedCallback
import androidx.activity.result.contract.ActivityResultContracts
import androidx.databinding.DataBindingUtil
import androidx.lifecycle.ViewModelProvider
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView

@AndroidEntryPoint
class UpcomingInterviewsWorkerActivity : BaseActivity(), OnItemClickListener<BaseModel> {

    lateinit var binding: ActivityUpcomingInterviewsEmployerBinding
    lateinit var adapter: RecyclerViewAdapter<BaseModel>
    var list: ArrayList<InterviewItem> = ArrayList()
    lateinit var viewModel: ApiViewModel
    var linearLayoutManager: LinearLayoutManager? = null
    var pageIndex = 1
    var pageLimit = Constants.PAGE
    var isLoading = false
    var pastVisibleItems = 0
    var visibleItemCount: Int = 0
    var totalItemCount: Int = 0
    var totalRecord: Int = 0
    var searchJobs = SearchWorkerFilterRequest()
    var date = ""
    var applicantItem = ApplicantsItem()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = DataBindingUtil.setContentView(this, R.layout.activity_upcoming_interviews_employer)
        FontManager.applyLocalizedFont(binding.root,this)
        setUpToolbar()
        viewModel = ViewModelProvider(this)[ApiViewModel::class.java]
        observeLoaderAndError(viewModel)
        if (intent.hasExtra(Constants.INTENT_KEY_DATA)) {
            date = intent.getStringExtra(Constants.INTENT_KEY_DATA)!!
        }
        setUpRecyclerView()
        if (Utils.isNetworkAvailableWithoutMessage(this)) {
            searchJobs.limit = pageLimit
            searchJobs.page = pageIndex
            searchJobs.type = 5
            searchJobs.interview_date = date
            getInterview(searchJobs)       }
        binding.recyclerView.addOnScrollListener(object : RecyclerView.OnScrollListener() {
            override fun onScrolled(recyclerView: RecyclerView, dx: Int, dy: Int) {
                super.onScrolled(recyclerView, dx, dy)
                if (dy > 0) {
                    visibleItemCount = linearLayoutManager!!.childCount
                    totalItemCount = linearLayoutManager!!.itemCount
                    pastVisibleItems = linearLayoutManager!!.findFirstVisibleItemPosition()
                    if (!isLoading && totalRecord > list.size) {
                        if ((visibleItemCount + pastVisibleItems) >= totalItemCount) {
                            isLoading = true
                            if (Utils.isNetworkAvailableWithoutMessage(this@UpcomingInterviewsWorkerActivity)) {
                                searchJobs.limit = pageLimit
                                searchJobs.page = pageIndex
                                searchJobs.interview_date = date
                                getInterview(searchJobs)
                            }
                        }
                    }
                }
            }
        })
        onBackPressedDispatcher.addCallback(this,onBackPressedCallback)
    }

    private val onBackPressedCallback = object : OnBackPressedCallback(true) {
        override fun handleOnBackPressed() {
            finish()
        }
    }

    private fun setUpToolbar() {
        binding.toolBar.ivBack.visibility = View.VISIBLE
        binding.toolBar.tvTitle.text = getString(R.string.upcoming_interviews)
        statusBarColor(R.color.white)
    }

    private fun setUpRecyclerView() {
        linearLayoutManager = LinearLayoutManager(this)
        binding.recyclerView.layoutManager = linearLayoutManager
        adapter = RecyclerViewAdapter(
            list,
            this,
            R.layout.item_upcoming_interviews_worker
        )
        binding.recyclerView.adapter = adapter
    }
    override fun onItemClick(view: View, `object`: BaseModel) {
        if (`object` is InterviewItem) {
            when (view.id) {
                R.id.containerMain -> {
                    resultLauncher.launch(
                        Intent(
                            this,
                            UpcomingInterviewActivity::class.java
                        ).putExtra(Constants.INTENT_KEY_DATA, `object`.id)
                            .putExtra(Constants.INTENT_KEY_DATA_TWO, 5)
                    )
                    startAct(this)
                }
            }
        }
    }
    override fun onClick(view: View?) {
        super.onClick(view)
        when (view?.id) {
            R.id.ivBack -> {
                finish()
            }
        }
    }
    private fun getInterview(request: SearchWorkerFilterRequest) {
        viewModel.getUpcomingInterviewList(this, request)
            .observe(this) {
                when (it.internalStatus) {
                    InternalStatus.LOADING -> {
                        binding.shimmerLayout.visibility = View.VISIBLE
                        binding.shimmerLayout.startShimmer()
                    }

                    InternalStatus.SUCCESS -> {
                        binding.shimmerLayout.visibility = View.GONE
                        binding.shimmerLayout.stopShimmer()
                        if (it.data?.status != null) {
                            if (it.data.status!!) {
                                totalRecord = it.data.dataObject!!.total!!
                                if (!it.data.dataObject!!.data.isNullOrEmpty()) {
                                    if (!isLoading) {
                                        list.clear()
                                    }
                                    pageIndex += 1
                                    list.addAll(it.data.dataObject!!.data!!)
                                    //noinspection NotifyDataSetChanged
                                    adapter.notifyDataSetChanged()
                                    isLoading = false
                                    binding.recyclerView.visibility = View.VISIBLE
                                } else {
                                    if (!isLoading) {
                                        binding.recyclerView.visibility = View.GONE
                                        totalRecord = it.data.dataObject!!.total!!
                                    }
                                }
                            } else {
                                onInfo(it.data.message!!)
                            }
                        }
                    }
                    InternalStatus.ERROR -> {
                        binding.shimmerLayout.visibility = View.GONE
                        binding.shimmerLayout.stopShimmer()
                        processError(it.errorMessage, it.exception, it.statusCode)
                    }

                    InternalStatus.IDLE -> {
    // no-op
}
                }
            }
    }


    var resultLauncher =
        registerForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
            when (result.resultCode) {
                1005 -> {
                    if (Utils.isNetworkAvailableWithoutMessage(this@UpcomingInterviewsWorkerActivity)) {
                        searchJobs.limit = pageLimit
                        searchJobs.page = 1
                        searchJobs.interview_date = date
                        getInterview(searchJobs)
                    }
                }
                1009 -> {
                    searchJobs.limit = pageLimit
                    searchJobs.page = 1
                    searchJobs.interview_date = date
                    getInterview(searchJobs)
                }
            }
        }
}
