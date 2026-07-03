package ai.maidmatch.ui.employer.activities

import ai.maidmatch.utils.setBackgroundRes

import ai.maidmatch.MaidMatchApp
import ai.maidmatch.R
import ai.maidmatch.adapters.RecyclerViewAdapter
import ai.maidmatch.api.request.AdvanceFilterItem
import ai.maidmatch.api.request.DecodeProfileRequest
import ai.maidmatch.api.request.RequestBuilder
import ai.maidmatch.api.request.SearchWorkerFilterRequest
import ai.maidmatch.api.response.InternalStatus
import ai.maidmatch.base.BaseActivity
import ai.maidmatch.base.BaseFragment
import ai.maidmatch.databinding.ActivityHomeEmployerBinding
import ai.maidmatch.enums.NotificationType
import ai.maidmatch.models.MyExtraData
import ai.maidmatch.models.RolesResponse
import ai.maidmatch.models.SideMenuModel
import ai.maidmatch.`object`.ChatPushEvents
import ai.maidmatch.`object`.Constants
import ai.maidmatch.`object`.IntentSerializationHelper.serializedExtra
import ai.maidmatch.`object`.IntentSerializationHelper.withSerialized
import ai.maidmatch.`object`.TAG
import ai.maidmatch.ui.employer.fragments.ApplicantsFragment
import ai.maidmatch.ui.employer.fragments.CandidatesFragment
import ai.maidmatch.ui.employer.fragments.ChatListFragment
import ai.maidmatch.ui.employer.fragments.HomeFragmentEmployer
import ai.maidmatch.ui.employer.fragments.InterviewTabFragmentEmployer
import ai.maidmatch.ui.employer.fragments.MyJobOffersFragment
import ai.maidmatch.ui.employer.fragments.SuggestedFragmentEmployer
import ai.maidmatch.utils.Utils
import ai.maidmatch.utils.observeResource
import ai.maidmatch.viewmodel.ApiViewModel
import ai.maidmatch.viewmodel.UserViewModel
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.util.Log
import android.view.View
import android.view.ViewGroup
import android.view.ViewGroup.GONE
import android.view.ViewGroup.VISIBLE
import androidx.activity.OnBackPressedCallback
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.content.ContextCompat
import androidx.core.view.isVisible
import androidx.databinding.DataBindingUtil
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import com.facebook.login.LoginManager
import com.google.firebase.messaging.FirebaseMessaging
import kotlinx.coroutines.launch
import org.json.JSONObject

/**
 * Deep-link (app-link) + push-notification routing extracted from [HomeActivityEmployer]
 * (AN-27 god-class reduction): parses the notification/app-link payload and navigates to the
 * right screen. Verbatim relocation as internal extension functions.
 */
internal fun HomeActivityEmployer.handleNotification(bundle: Bundle) {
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
                        Log.e("notification", "Invalid JSON in NOTIFICATION_DATA", e)
                    }
                }
            }
            when (type) {
                NotificationType.JOB_APPLY.toString() -> {
                    binding.bottomNavigation.selectedItemId = R.id.navigation_applicants
                    if (supportFragmentManager.findFragmentByTag(getString(R.string.applicants)) is ApplicantsFragment) {
                        (supportFragmentManager.findFragmentByTag(getString(R.string.applicants)) as ApplicantsFragment).showHideLoader(
                            false
                        )
                        (supportFragmentManager.findFragmentByTag(getString(R.string.applicants)) as ApplicantsFragment).selectApplicant(
                            1)
                    }
                }
                NotificationType.MARK_INTERVIEW_AUTO_COMPLETE.toString(),
                NotificationType.INTERVIEW_COMPLETED_BY_ADMIN.toString(),
                NotificationType.QR_SCANNED_INTERVIEW.toString()-> {
                    val interviewId = notificationData?.optInt("interview_id", 0) ?: 0
                    Log.e("notification", "Pending interview ID = $interviewId")
                    interviewTab = 2
                    loadInterviews(interviewId)
                }
                NotificationType.JOB_MATCHED.toString(), NotificationType.APPLY_JOB.toString() -> {
                    jobId = notificationData?.optInt("job_id", 0) ?: 0
                    workerId = notificationData?.optInt("worker_id", 0) ?: 0
                    showSuccessDialog(
                        resources.getString(R.string.a_candidate_is_intersted_in_your_job_offer),
                        resources.getString(R.string.let_s_see),
                        6,
                        this,
                        1003
                    )
                }
                NotificationType.INTERVIEW_ACCEPT.toString() -> {
                    val interviewId = notificationData?.optInt("interview_id", 0) ?: 0
                    interviewTab = 0
                    loadInterviews(interviewId)
                }
                NotificationType.INTERVIEW_CANCELLED.toString() -> {
                    val interviewId = notificationData?.optInt("interview_id", 0) ?: 0
                    interviewTab = 0
                    loadInterviews(interviewId)
                }

                NotificationType.INVITE_INTERVIEW_BY_EMPLOYER.toString() -> {
                    binding.bottomNavigation.selectedItemId = R.id.navigation_interviews
                    val interviewId = notificationData?.optInt("interview_id", 0) ?: 0
                    interviewTab = 0
                    loadInterviews(interviewId)
                }
                NotificationType.APPLY_JOB_AFTER_SUGGESTION.toString() -> {
                  //  val jobId = notificationData?.optInt("job_id", 0) ?: 0
                    binding.bottomNavigation.selectedItemId = R.id.navigation_suggested

                }
                NotificationType.RESCHEDULE_REQUEST_SEND_BY_WORKER.toString(),NotificationType.RESCHEDULE_REQUEST.toString() -> {
                    binding.bottomNavigation.selectedItemId = R.id.navigation_interviews
                    val interviewId = notificationData?.optInt("interview_id", 0) ?: 0
                    interviewTab = 1
                    loadInterviews(interviewId)
                }
                NotificationType.CHAT_APP.toString() -> {
                    binding.bottomNavigation.selectedItemId = R.id.navigation_interviews
                    val chatID = notificationData?.optInt("event_id", 0) ?: 0
                    interviewTab = 1
                    binding.toolbarLayout.ivHome.setImageDrawable(ContextCompat.getDrawable(this, R.drawable.ic_home_grey))
                    unSelectBottomNavigation()
                    showChat()
                    getReplaceFragment(
                        R.id.frame_container,
                        ChatListFragment().newInstance(interviewTab,chatID),
                        getString(R.string.chat)
                    )
                    setUpToolbar(getString(R.string.chat))
                }
                NotificationType.JOB_OFFER_EXPIRE_SOON.toString() -> {
                    binding.bottomNavigation.selectedItemId = R.id.navigation_my_jobs
                    showOtherTabs(false)
                    val myJobOffersFragment = MyJobOffersFragment()
                    getReplaceFragment(
                        R.id.frame_container,
                        myJobOffersFragment,
                        getString(R.string.my_job_offers)
                    )
                    setUpToolbar(getString(R.string.my_job_offers))
                }
                NotificationType.JOB_EXPIRED_INSTANT_NOTIFICATION_TO_EMPLOYER.toString(),
                NotificationType.JOB_OFFER_EXPIRED.toString() -> {
                    showSuccessDialog(
                        resources.getString(R.string.please_repost_if_you_would_like_us_to_continue_assisting_you),
                        resources.getString(R.string.got_it),
                        7,
                        this,
                        1004
                    )
                }
                NotificationType.UPCOMING_INTERVIEW_48_HOUR_PRIOR.toString(),
                NotificationType.UPCOMING_INTERVIEW_24_HOUR_PRIOR.toString(),
                NotificationType.UPCOMING_INTERVIEW_INSTANT.toString() -> {
                    binding.bottomNavigation.selectedItemId = R.id.navigation_interviews
                    interviewTab = 1
                    val interviewId = notificationData?.optInt("interview_id", 0) ?: 0
                    loadInterviews(interviewId)
                }
                NotificationType.RATE_US.toString() -> {
                    switchActivity(Intent(this, CustomerFeedbackRateMeActivity::class.java))
                }
            }
        }

    }


internal fun HomeActivityEmployer.handleAppLink(intent: Intent) {
        val data: Uri? = intent.data
        if (data != null) {
            // Log the full URL
            Log.d("HomeActivity", "App Link URI: $data")

            // Parse query parameters
            var page = data.getQueryParameter("page")

            val interviewID = data.getQueryParameter("interview_id")
            val workerId = data.getQueryParameter("worker_id")
            val jobId = data.getQueryParameter("job_id")
            val employerId = data.getQueryParameter("employer_id")
            if(workerId=="null" && jobId !=null){
                return
            }else {
                Log.d("HomeActivity", "App Link URI: $page $workerId $jobId")
                if (page == null) {
                    page = data.getQueryParameter("type")
                }
                fetchJobDetailsFromServer(page, workerId, jobId, employerId, interviewID)
            }
            // Use these values as needed in your app logic
            // Log.d("HomeActivity", "Page: $page, Worker ID: $workerId, Job ID: $jobId, Employer ID: $employerId")
            // Example: Navigate to specific fragment or load data with these parameters
        } else {
            Log.d("HomeActivity", "No data in intent")
        }
    }
internal fun HomeActivityEmployer.getRelationshipDetails(requestBuilder: RequestBuilder) {
        userModel.getRelationshipDetails(this,requestBuilder)
            .observeResource(this) {
                if (it.data?.status != null) {
                    if (it.data.status!!) {
                        openProfile(workerId = workerId, fromCandidate = true)
                    } else {
                        onInfo(it.data.message!!)
                    }
                }
            }
    }
internal fun HomeActivityEmployer.fetchJobDetailsFromServer(
        page: String?,
        workerId: String?,
        jobId: String?,
        employerId: String?, interviewId: String?
    ) {
        // Example pseudo-code with Retrofit / Ktor etc.
        // API expects encrypted IDs, backend will decode internally.
        val profileRequest = DecodeProfileRequest()
        profileRequest.workerId = workerId
        profileRequest.jobId = jobId
        profileRequest.employerId = employerId
        profileRequest.interviewID = interviewId
        viewModel.getDecodedHashIds(this, profileRequest).observeResource(this) {
            //   binding.shimmerLayout.stopShimmer()
            //   binding.shimmerLayout.visibility = View.GONE

            if (it.data?.status != null) {
                if (it.data.status!!) {
                    if(it.data.dataObject!=null){
                        val employerId = it.data.dataObject!!.employer_id

                        if(employerId !=0 && employerId != getIntDataFromPreferences(Constants.PREFERENCE_KEY_ID)){
                            onInfo(getString(R.string.unauthorised_employer_message))
                            return@observeResource
                        }
                                when (page) {
                                    "interview" -> {
                                        val interviewID = it.data.dataObject!!.interview_id
                                        binding.bottomNavigation.selectedItemId = R.id.navigation_interviews
                                        loadInterviews(interviewID!!)
                                    }
                                    "worker" -> {
                                        val workerId = it.data.dataObject!!.worker_id
                                        val requestBuilder = RequestBuilder()
                                        requestBuilder.worker_id = workerId

                                        requestBuilder.type = "shared_worker"

                                        getRelationshipDetails(requestBuilder)

                                    }
                                    "invited" -> {
                                        val workerId = it.data.dataObject!!.worker_id
                                        showApplicantsPopup(workerId!!)
                                    }
                                    "suggested" -> {
                                        binding.bottomNavigation.selectedItemId = R.id.navigation_suggested
                                    }
                                    "matched" -> {
                                        val workerId = it.data.dataObject!!.worker_id
                                        val jobId = it.data.dataObject!!.jobId
                                        showApplicantsPopup(workerId!!, jobId!!)
                                    }
                                }
                            }
                } else {
                    onInfo(it.data.message!!)
                }
            }
        }

    }

