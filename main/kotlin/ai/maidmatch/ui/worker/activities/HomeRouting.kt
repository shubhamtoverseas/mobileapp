package ai.maidmatch.ui.worker.activities

import ai.maidmatch.utils.setBackgroundRes

import ai.maidmatch.R
import ai.maidmatch.api.request.AdvanceFilter
import ai.maidmatch.api.request.DecodeProfileRequest
import ai.maidmatch.api.request.FindJobFilterRequest
import ai.maidmatch.api.request.RequestBuilder
import ai.maidmatch.api.response.InternalStatus
import ai.maidmatch.base.BaseActivity
import ai.maidmatch.databinding.ActivityHomeBinding
import ai.maidmatch.enums.NotificationType
import ai.maidmatch.models.MyExtraData
import ai.maidmatch.models.RolesResponse
import ai.maidmatch.models.UserModel
import ai.maidmatch.models.WorkerStatusInfo
import ai.maidmatch.`object`.ChatPushEvents
import ai.maidmatch.`object`.Constants
import ai.maidmatch.`object`.Constants.KEY_HAS_SHOWN_GO_HOLIDAY
import ai.maidmatch.`object`.Constants.KEY_HAS_SHOWN_WELCOME_BACK_LOCAL
import ai.maidmatch.`object`.Constants.KEY_HAS_SHOWN_WELCOME_BACK_OVERSEAS
import ai.maidmatch.`object`.Constants.PREFERENCE_WORKER_POPUP_SHOWN
import ai.maidmatch.`object`.IntentSerializationHelper.serializedExtra
import ai.maidmatch.`object`.IntentSerializationHelper.withSerialized
import ai.maidmatch.`object`.TAG
import ai.maidmatch.ui.employer.activities.CustomerFeedbackRateMeActivity
import ai.maidmatch.ui.employer.fragments.ChatListFragment
import ai.maidmatch.ui.main.activities.EditMobileActivity
import ai.maidmatch.ui.worker.fragments.FindJobFragment
import ai.maidmatch.ui.worker.fragments.HomeFragment
import ai.maidmatch.ui.worker.fragments.InterviewTabFragment
import ai.maidmatch.ui.worker.fragments.MyJobFragment
import ai.maidmatch.ui.worker.profile.MyProfileFragment
import ai.maidmatch.ui.worker.fragments.SuggestedFragment
import ai.maidmatch.utils.Utils
import ai.maidmatch.utils.observeResource
import ai.maidmatch.viewmodel.ApiViewModel
import ai.maidmatch.viewmodel.UserViewModel
import android.annotation.SuppressLint
import android.content.Intent
import android.graphics.Bitmap
import android.net.Uri
import android.os.Bundle
import android.util.Log
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import androidx.activity.OnBackPressedCallback
import androidx.activity.result.contract.ActivityResultContracts
import androidx.annotation.DimenRes
import androidx.core.content.ContextCompat
import androidx.core.view.get
import androidx.core.view.isVisible
import androidx.core.view.size
import androidx.core.view.updateLayoutParams
import androidx.databinding.DataBindingUtil
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import com.facebook.login.LoginManager
import com.google.android.material.bottomnavigation.BottomNavigationItemView
import com.google.android.material.bottomnavigation.BottomNavigationMenuView
import com.google.firebase.messaging.FirebaseMessaging
import kotlinx.coroutines.launch
import okhttp3.MediaType.Companion.toMediaTypeOrNull
import okhttp3.RequestBody.Companion.asRequestBody
import org.json.JSONObject
import java.io.File

/**
 * Deep-link (app-link) + push-notification routing extracted from worker [HomeActivity]
 * (AN-27 god-class reduction). Verbatim relocation as internal extension functions.
 */
internal fun HomeActivity.handleAppLink(intent: Intent) {
        val data: Uri? = intent.data
        if (data != null) {
            // Log the full URL
            Log.d("HomeActivity", "App Link URI: $data")
            // Parse query parameters
            val interviewID = data.getQueryParameter("interview_id")
            val workerId = data.getQueryParameter("worker_id")
            val jobId = data.getQueryParameter("job_id")
            val employerId = data.getQueryParameter("employer_id")
            var page = data.getQueryParameter("page")

            Log.d("HomeActivity", "App Link URI: $page $workerId $jobId" )
            if(workerId !=null && jobId == "null"){
                Log.d("HomeActivity", "App Link URI: $page $workerId $jobId" )
                return
            }else{
                if(page==null){
                    page = data.getQueryParameter("type")
                }
                fetchJobDetailsFromServer(page,workerId,jobId,employerId, interviewID)
            }

            // Use these values as needed in your app logic
            // Log.d("HomeActivity", "Page: $page, Worker ID: $workerId, Job ID: $jobId, Employer ID: $employerId")
            // Example: Navigate to specific fragment or load data with these parameters
        }
        else {
            Log.d("HomeActivity", "App link URI No data in intent")
        }
    }

internal fun HomeActivity.getRelationshipDetails(requestBuilder: RequestBuilder) {
        userModel.getRelationshipDetails(this,requestBuilder)
            .observeResource(this) {
                        if (it.data?.status != null) {
                            if (it.data.status!!) {
                                openJobDetails(jobId = jobID)
                            } else {
                                onInfo(it.data.message!!)
                            }
                        }
            }
    }
internal fun HomeActivity.fetchJobDetailsFromServer(
        page: String?,
        workerId: String?,
        jobId: String?, employerId: String?, interviewId: String?
    ) {
        // Example pseudocode with Retrofit / Ktor etc.
        // API expects encrypted IDs, backend will decode internally.
        val profileRequest = DecodeProfileRequest()
        profileRequest.workerId = workerId
        profileRequest.jobId = jobId
        profileRequest.employerId = employerId
        profileRequest.interviewID = interviewId
        viewModel.getDecodedHashIds(this, profileRequest).observeResource(this) {

                    if (it.data?.status != null) {
                        if (it.data.status!!) {
                            if(it.data.dataObject!=null){
                                val workerIdAPI = it.data.dataObject!!.worker_id

                                if(workerIdAPI !=0 && workerIdAPI != getIntDataFromPreferences(Constants.PREFERENCE_KEY_ID)){
                                    onInfo(getString(R.string.unauthorised_employer_message))
                                    return@observeResource
                                }
                                when (page) {
                                    "interview" -> {
                                        val interviewID = it.data.dataObject!!.interview_id
                                        binding.bottomNavigation.selectedItemId = R.id.navigation_interviews
                                        loadInterviews(interviewID!!)
                                    }
                                    "job" -> {
                                        val requestBuilder = RequestBuilder()
                                        // Job ID
                                        requestBuilder.job_id = it.data.dataObject!!.jobId
                                        requestBuilder.type = "shared_job"
                                        getRelationshipDetails(requestBuilder)

                                    }
                                    "invited" -> {
                                       // val workerId = it.data.dataObject!!.worker_id
                                    }
                                    "suggested" -> {
                                        binding.bottomNavigation.selectedItemId = R.id.navigation_suggested
                                    }
                                    "matched" -> {
//                                        val workerId = it.data.dataObject!!.worker_id
//                                        val jobId = it.data.dataObject!!.jobId
                                      //  showApplicantsPopup(workerId!!, jobId!!)
                                    }
                                }
                            }
                        } else {
                            onInfo(it.data.message!!)
                        }
                    }
        }

    }

internal fun HomeActivity.handleNotification(bundle: Bundle) {
        Log.e("notification", bundle.toString() )

        if (bundle.containsKey(Constants.NOTIFICATION_TYPE)) {
            val type = bundle.getString(Constants.NOTIFICATION_TYPE)
            var notificationData: JSONObject? = null

            // Parse the JSON string into JSONObject (if present)
            if (bundle.containsKey(Constants.NOTIFICATION_DATA)) {
                val jsonString = bundle.getString(Constants.NOTIFICATION_DATA)
                if (!jsonString.isNullOrEmpty()) {
                    try {
                        notificationData = JSONObject(jsonString)
                    } catch (e: Exception) {
                        Log.e("notification", "Invalid JSON in NOTIFICATION_DATA", e)                    }
                }
            }

            Log.e("notification test>>", type.toString())

            when (type) {
                NotificationType.INVITE_WORKER.toString() -> {
                    binding.bottomNavigation.selectedItemId = R.id.navigation_worker_jobs
                    val jobId = notificationData?.optInt("job_id", 0) ?: 0
                    interviewTab = 0
                    loadJobs(jobId)
                }

                NotificationType.INTERVIEW_INVITE.toString() -> {
                    showInviteInterviewPopup()
                }

                NotificationType.INTERVIEW_ACCEPT.toString() -> {
                    val interviewId = notificationData?.optInt("interview_id", 0) ?: 0
                    interviewTab = 0
                    loadInterviews(interviewId)
                }

                NotificationType.CHAT_APP.toString() -> {
                    // event_id arrives inside the notification payload (notification_data JSON), not as
                    // a bundle Int extra — bundle.getInt always returned 0, so the chat list never
                    // auto-opened the specific conversation. Read it from notificationData (matching
                    // the employer handler). ChatListFragment auto-opens the chat when id > 0.
                    val eventId = notificationData?.optInt("event_id", 0) ?: 0
                    binding.toolbarLayout.ivHome.setImageDrawable(ContextCompat.getDrawable(this, R.drawable.ic_home_grey))
                    showChatTabs()
                    getReplaceFragment(
                        R.id.frame_container,
                        ChatListFragment().newInstance(0, eventId),
                        getString(R.string.chat)
                    )
                    setUpToolbar(getString(R.string.chat))
                    selectBottomNavigation()
                    unSelectBottomNavigation()
                }
                NotificationType.PROFILE_INCOMPLETE.toString(),
                NotificationType.UPDATE_VISA_EXPIRY_DATE.toString(),
                NotificationType.WORKER_ACCOUNT_STATUS_SUSPENDED.toString(),
                NotificationType.WORKER_ACCOUNT_STATUS_BANNED.toString(),
                NotificationType.WORKER_ACCOUNT_STATUS_HOLD.toString(),
                NotificationType.NOTIFICATION_TO_WORKER_FOR_NOT_COMPLETING_REGISTRATION.toString(),
                NotificationType.WORKER_STATUS_CHANGE_INTO_AVAILABLE_FROM_INREVIEW.toString() -> {
                    // Select the Profile tab so the bottom-nav highlight matches the screen; the
                    // item-selected listener then loads MyProfileFragment. Calling
                    // loadProfileFragment() directly left the default tab highlighted (Find Jobs
                    // for local workers), so the wrong item appeared selected after a notification.
                    binding.bottomNavigation.selectedItemId = R.id.navigation_profile
                }
                NotificationType.INTERVIEW_CANCELLED_BY_EMPLOYER.toString(),
                NotificationType.SUSPENSION_WARNING_TO_WORKER_DUE_TO_INTERVIEW_CANCELLED.toString() -> {
                    val interviewId = notificationData?.optInt("interview_id", 0) ?: 0
                    interviewTab = 3
                    loadInterviews(interviewId)
                }
                NotificationType.UPCOMING_INTERVIEW_INSTANT.toString(),
                NotificationType.UPCOMING_INTERVIEW_48_HOUR_PRIOR.toString(),
                NotificationType.UPCOMING_INTERVIEW_24_HOUR_PRIOR.toString(),
                NotificationType.RESCHEDULE_REQUEST_SEND_BY_EMPLOYER.toString() -> {
                    val interviewId = notificationData?.optInt("interview_id", 0) ?: 0
                    Log.e("notification", "Upcoming interview ID = $interviewId")
                    interviewTab = 1
                    loadInterviews(interviewId)
                }
                NotificationType.INVITE_INTERVIEW_BY_EMPLOYER.toString() -> {
                    val interviewId = notificationData?.optInt("interview_id", 0) ?: 0
                    interviewTab = 0
                    loadInterviews(interviewId)
                }
                NotificationType.MARK_INTERVIEW_AUTO_COMPLETE.toString() -> {
                    val interviewId = notificationData?.optInt("interview_id", 0) ?: 0
                    interviewTab = 2
                    loadInterviews(interviewId)
                }
                NotificationType.UPCOMING_INTERVIEW_48_HOUR_PRIOR.toString() -> {
                    val interviewId = notificationData?.optInt("interview_id", 0) ?: 0
                    interviewTab = 1
                    loadInterviews(interviewId)
                }
                NotificationType.RATE_US.toString() -> {
                    switchActivity(Intent(this, CustomerFeedbackRateMeActivity::class.java))
                }
                NotificationType.WORKER_BRANCH_CHECKOUT.toString() -> {
                   loadHomeScreen()
                }
                NotificationType.WORKER_BRANCH_CHECKIN.toString() -> {
                    switchActivity(Intent(this, CheckInActivity::class.java))
                }

            }
        }
    }

