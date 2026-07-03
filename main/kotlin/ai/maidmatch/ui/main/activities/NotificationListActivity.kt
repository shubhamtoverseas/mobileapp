package ai.maidmatch.ui.main.activities
import dagger.hilt.android.AndroidEntryPoint
import ai.maidmatch.utils.setBackgroundRes

import ai.maidmatch.R
import ai.maidmatch.adapters.PagingRecyclerAdapter
import ai.maidmatch.api.request.RequestBuilder
import ai.maidmatch.base.BaseActivity
import ai.maidmatch.databinding.ActivityNotificationListBinding
import ai.maidmatch.interfaces.OnItemClickListener
import ai.maidmatch.models.NotificationListResponse
import ai.maidmatch.ui.employer.activities.CompletedInterviewActivityEmployer
import ai.maidmatch.ui.employer.activities.HomeActivityEmployer
import ai.maidmatch.ui.employer.activities.RescheduleRequestPopupActivityEmployer
import ai.maidmatch.ui.employer.activities.UpcomingInterviewActivityEmployer
import ai.maidmatch.ui.worker.activities.CancelledInterviewActivity
import ai.maidmatch.ui.worker.activities.CompletedInterviewActivity
import ai.maidmatch.ui.worker.activities.CustomerFeedbackActivity
import ai.maidmatch.ui.worker.activities.HomeActivity
import ai.maidmatch.ui.worker.activities.InvitedInterviewActivity
import ai.maidmatch.ui.worker.activities.RescheduleRequestPopupWorkerActivity
import ai.maidmatch.ui.worker.activities.UpcomingInterviewActivity
import ai.maidmatch.`object`.Constants
import ai.maidmatch.`object`.FontManager
import ai.maidmatch.utils.Utils
import ai.maidmatch.utils.observeResource
import ai.maidmatch.viewmodel.ApiViewModel
import ai.maidmatch.viewmodel.UserViewModel
import android.content.Intent
import android.os.Bundle
import android.view.View
import androidx.activity.OnBackPressedCallback
import androidx.core.view.isVisible
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.lifecycleScope
import androidx.paging.LoadState
import androidx.recyclerview.widget.LinearLayoutManager
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch
import org.json.JSONObject

@AndroidEntryPoint
class NotificationListActivity : BaseActivity(), OnItemClickListener<NotificationListResponse> {

    private lateinit var binding: ActivityNotificationListBinding
    private lateinit var adapter: PagingRecyclerAdapter<NotificationListResponse>
    private lateinit var viewModel: ApiViewModel
    private lateinit var userModel: UserViewModel
    private lateinit var linearLayoutManager: LinearLayoutManager
    private var selected = NotificationListResponse()
    private var notificationsJob: Job? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityNotificationListBinding.inflate(layoutInflater)
        FontManager.applyLocalizedFont(binding.root, this)
        binding.clickListener = this
        setContentView(binding.root)
        init()
    }

    private fun init() {
        viewModel = ViewModelProvider(this)[ApiViewModel::class.java]
        observeLoaderAndError(viewModel)
        userModel = ViewModelProvider(this)[UserViewModel::class.java]
        observeLoaderAndError(userModel)
        statusBarColor(R.color.white)
        setupRecyclerView()
        binding.toolBar.tvTitle.text = getString(R.string.notifications)
        observeNotificationsLoadState()
        if (Utils.isNetworkAvailableWithoutMessage(this)) {
            loadNotifications()
        }
        onBackPressedDispatcher.addCallback(this, onBackPressedCallback)
    }
    private val onBackPressedCallback = object : OnBackPressedCallback(true) {
        override fun handleOnBackPressed() {
            finish()
        }
    }
    private fun setupRecyclerView() {
        linearLayoutManager = LinearLayoutManager(this)
        binding.recyclerView.layoutManager = linearLayoutManager
        adapter = PagingRecyclerAdapter(R.layout.item_notification, this)
        binding.recyclerView.adapter = adapter
    }

    /** (Re)starts collecting the paged notifications (Paging 3 — AN-19). */
    private fun loadNotifications() {
        notificationsJob?.cancel()
        notificationsJob = lifecycleScope.launch {
            viewModel.notificationsPaged().collectLatest { adapter.submitData(it) }
        }
    }

    private fun observeNotificationsLoadState() {
        lifecycleScope.launch {
            adapter.loadStateFlow.collectLatest { states ->
                val refresh = states.refresh

                val initialLoading = refresh is LoadState.Loading && adapter.itemCount == 0
                binding.shimmerLayout.isVisible = initialLoading
                if (initialLoading) binding.shimmerLayout.startShimmer() else binding.shimmerLayout.stopShimmer()

                when (refresh) {
                    is LoadState.NotLoading -> {
                        val empty = adapter.itemCount == 0
                        binding.recyclerView.isVisible = !empty
                        binding.txtNoData.isVisible = empty
                        binding.imvNoData.isVisible = empty
                        if (empty) {
                            binding.txtNoData.text = getString(R.string.you_have_no_new_notifications)
                            binding.imvNoData.setBackgroundRes(R.drawable.ic_no_invite_interview)
                        }
                    }

                    is LoadState.Error -> {
                        binding.recyclerView.isVisible = false
                        binding.txtNoData.isVisible = false
                        binding.imvNoData.isVisible = false
                        val err = refresh.error
                        processError(err.message, err as? Exception, -1)
                    }

                    else -> { /* Loading — shimmer above */ }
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

    override fun onItemClick(view: View, `object`: NotificationListResponse) {
            when (view.id) {
                R.id.content_main -> {
                    if (`object`.isRead == 0) {
                        selected = `object`
                        val requestBuilder = RequestBuilder()
                        requestBuilder.notificationId = `object`.id
                        userModel.notificationMarkAsRead(
                            requestBuilder,
                            this@NotificationListActivity)
                            .observeResource(this) { response ->
                                        response.data?.let { data ->
                                            if (data.status == true) {
                                                // Mark read locally then refresh the pager so the row's
                                                // read state updates (PagingData is immutable — no
                                                // in-place notifyItemChanged).
                                                `object`.isRead = 1
                                                adapter.refresh()
                                                redirectScreen(`object`)
                                            } else if (response.statusCode == Constants.UNAUTHORIZED)
                                                suspendOnInfo(
                                                    getString(R.string.app_name),
                                                    data.message!!
                                                )
                                            else onInfo(data.message!!)
                                        }
                           }
                 }
                    else{
                        redirectScreen(`object`)
                    }
                }
            }
    }

    private fun redirectScreen(notificationItem: NotificationListResponse) {
        val userRole = getIntDataFromPreferences(Constants.PREFERENCE_KEY_USER_ROLE)
        val title = selected.title?.lowercase().orEmpty()
        when {
            notificationItem.type =="reschedule_request_send_by_employer" ||
                    notificationItem.type == "reschedule_request_send_by_admin" ||
                    notificationItem.type == "reschedule_request_send_by_worker" -> {
                if(userRole == Constants.HELPER) {
                    val intent = Intent(
                        this@NotificationListActivity,
                        RescheduleRequestPopupWorkerActivity::class.java
                    )
                    intent.putExtra(Constants.INTENT_KEY_DATA_TWO, notificationItem.relativeId)
                    startActivity(intent)
                }else{
                    val intent = Intent(
                        this@NotificationListActivity,
                        RescheduleRequestPopupActivityEmployer::class.java
                    )
                    intent.putExtra(Constants.INTENT_KEY_DATA_TWO, notificationItem.relativeId)
                    startActivity(intent)
                }
            }

            notificationItem.type =="job_opened_after_4_days_notification_to_employer" ||
                    notificationItem.type == "worker_in_review_after_4_days_notification_to_worker" -> {
                val intent = Intent(
                    this@NotificationListActivity,
                    CustomerFeedbackActivity::class.java
                )
                startActivity(intent)
            }

            notificationItem.type =="mark_interview_auto_complete" ||
                    notificationItem.type == "interview_completed_by_admin" ||
                notificationItem.type == "qr_scanned_interview" -> {
                if(userRole == Constants.HELPER){
                    val intent = Intent(this@NotificationListActivity, CompletedInterviewActivity::class.java)
                    intent.putExtra(Constants.INTENT_KEY_DATA, notificationItem.relativeId)
                    startActivity(intent)
                }else{
                    val intent = Intent(this@NotificationListActivity,
                        CompletedInterviewActivityEmployer::class.java)
                    intent.putExtra(Constants.INTENT_KEY_DATA, notificationItem.relativeId)
                    startActivity(intent)
                }
            }

            notificationItem.type =="upcoming_interview_instant" ||
                    notificationItem.type == "upcoming_interview_24_hour_prior" ||
                    notificationItem.type == "upcoming_interview_48_hour_prior" -> {
                if(userRole == Constants.HELPER){
                    val intent = Intent(this@NotificationListActivity, UpcomingInterviewActivity::class.java)
                    intent.putExtra(Constants.INTENT_KEY_DATA, notificationItem.relativeId)
                    intent.putExtra(Constants.INTENT_KEY_DATA_TWO, getIntDataFromPreferences(Constants.PREFERENCE_KEY_USER_ID))
                    startActivity(intent)
                }else{
                    val intent = Intent(this@NotificationListActivity,
                        UpcomingInterviewActivityEmployer::class.java)


                    intent.putExtra(Constants.INTENT_KEY_DATA, notificationItem.relativeId)

                    intent.putExtra(Constants.INTENT_KEY_DATA_TWO, 5)
                    startActivity(intent)
                }
            }

            notificationItem.type =="invite_interview_by_employer" -> {
                if(userRole == Constants.HELPER){
                    val intent = Intent(this@NotificationListActivity, InvitedInterviewActivity::class.java)
                    intent.putExtra(Constants.INTENT_KEY_DATA, notificationItem.relativeId)
                    intent.putExtra(Constants.INTENT_KEY_DATA_TWO, 4)
                    startActivity(intent)
                }
            }

            notificationItem.type =="interview_cancelled_by_employer" -> {
                if(userRole == Constants.HELPER){
                    val intent = Intent(this@NotificationListActivity, CancelledInterviewActivity::class.java)
                    intent.putExtra(Constants.INTENT_KEY_DATA, notificationItem.relativeId)
                    startActivity(intent)
                }
            }

            notificationItem.type =="job_matched" -> {

                val jsonObject = JSONObject(notificationItem.jsonData!!)
                val jobId = jsonObject.optInt("job_id", -1)       // Provide a default value in case key is missing
                val workerId = jsonObject.optInt("worker_id", -1)
                openProfile(
                    workerId = workerId,
                    isFromInterview = true,
                    isFromApplied = false,
                    jobId = jobId,
                    applicantType = getString(R.string.matched),
                    fromCandidate = true,
                )
            }

            title.contains("reschedule")
                    || title.contains("interview") -> {
                val destinationClass = when (userRole) {
                    Constants.EMPLOYEE -> HomeActivityEmployer::class.java
                    Constants.HELPER -> HomeActivity::class.java
                    else -> null
                }

                destinationClass?.let {
                    val intent = Intent(this@NotificationListActivity, it)
                    intent.putExtra(Constants.INTENT_KEY_DATA_SIX, true)
                    startActivity(intent)
                    finish()
                }
            }

            notificationItem.type =="apply_job" || notificationItem.type == "invite_worker" ||
                    title.contains("New Applicant") ||
                    title.contains("invitation to apply") || title.contains("applicant") -> {
                val destinationClass = when (userRole) {
                    Constants.EMPLOYEE -> HomeActivityEmployer::class.java
                    Constants.HELPER -> HomeActivity::class.java
                    else -> null
                }
                destinationClass?.let {
                    val intent = Intent(this@NotificationListActivity, it)
                    intent.putExtra(Constants.INTENT_KEY_DATA_EIGHT, true)
                    intent.putExtra(Constants.INTENT_KEY_DATA_NINE, notificationItem.relativeId)
                    startActivity(intent)
                    finish()
                }
            }

            notificationItem.type =="apply_job_after_suggestion" -> {
                val destinationClass = when (userRole) {
                    Constants.EMPLOYEE -> HomeActivityEmployer::class.java
                    Constants.HELPER -> HomeActivity::class.java
                    else -> null
                }
                destinationClass?.let {
                    val intent = Intent(this@NotificationListActivity, it)
                    intent.putExtra(Constants.INTENT_KEY_DATA_FIVE, true)
                    startActivity(intent)
                    finish()
                }
            }

            title.contains("job offer") || title.contains("your account") -> {
                val destinationClass = when (userRole) {
                    Constants.EMPLOYEE -> HomeActivityEmployer::class.java
                    Constants.HELPER -> HomeActivity::class.java
                    else -> null
                }

                destinationClass?.let {
                    val intent = Intent(this@NotificationListActivity, it)
                    intent.putExtra(Constants.INTENT_KEY_DATA_SEVEN, true)
                    startActivity(intent)
                    finish()
                }
            }

            else -> {
                val destinationClass = when (userRole) {
                    Constants.EMPLOYEE -> HomeActivityEmployer::class.java
                    Constants.HELPER -> HomeActivity::class.java
                    else -> null
                }

                destinationClass?.let {
                    val intent = Intent(this@NotificationListActivity, it)
                    intent.putExtra(Constants.INTENT_KEY_DATA_SEVEN, true)
                    startActivity(intent)
                    finish()
                }
            }
        }

    }

}






