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
 * Worker-status popup / blocking subsystem extracted from [HomeActivity] (AN-27 god-class
 * reduction): fetches worker status, derives the popup state, gates the My-Jobs/Interviews tabs
 * when blocked, and drives the queued status popups. Verbatim relocation as internal extensions.
 */
internal fun HomeActivity.getWorkerStatus(blockMyJobsInterviews:Boolean) {
        viewModel.workerStatus(this).observe( this) {
            when (it.internalStatus) {
                InternalStatus.LOADING -> {
                 //   enableLoadingBar(true)
                }
                InternalStatus.SUCCESS -> {
                    if (it.data?.status != null) {
                        enableLoadingBar(false)
                        if (it.data.status!!) {
                            putStringDataInPreferences(
                                Constants.PREFERENCE_KEY_USER_NAME,
                                it.data.dataObject!!.name
                            )
                            putStringDataInPreferences(
                                Constants.PREFERENCE_KEY_USER_IMAGE,
                                it.data.dataObject!!.image
                            )
                            if (it.data.dataObject!!.workerStatusInfo != null) {
                                putStringDataInPreferences(Constants.PREFERENCE_WORKER_STATUS,it.data.dataObject!!.workerStatusInfo?.workerStatus)

                                setProfileData(it.data.dataObject?.overseas_user_appoved)
                            }
                            if (it.data.dataObject?.defaultAddress != null && it.data.dataObject?.defaultAddress?.address_id != null) {
                                putStringDataInPreferences(
                                    Constants.PREFERENCE_KEY_ADDRESS,
                                    it.data.dataObject?.defaultAddress?.address
                                )
                                putIntDataInPreferences(
                                    Constants.PREFERENCE_KEY_ADDRESS_ID,
                                    it.data.dataObject?.defaultAddress?.address_id
                                )
                            }

                            putIntDataInPreferences(Constants.PREFERENCE_WORKER_STATUS_ID,it.data.dataObject!!.workerStatusInfo?.id)

                            showPopUp(it.data.dataObject!!.workerStatusInfo!!, blockMyJobsInterviews)
                        }
                        else {
                            if (it.statusCode == Constants.UNAUTHORIZED) {
                                suspendOnInfo(
                                    resources.getString(R.string.app_name_display),
                                    it.data.message!!
                                )
                            } else {
                                onInfo(it.data.message!!)
                            }
                        }

                    }
                }
                InternalStatus.ERROR -> {
                    enableLoadingBar(false)
                      println(" ")
                    processError(it.errorMessage, it.exception, it.statusCode)
                }

                InternalStatus.IDLE -> {
    // no-op
}
            }
        }
    }
internal fun HomeActivity.getWorkerPopupState(worker: WorkerStatusInfo): String {

        return listOf(
            worker.workerStatus,
            worker.is_incomplete_profile,
            worker.image_missing,
            worker.is_visa_expired,
            worker.is_contract_expired,
            worker.is_pending_interview
        ).joinToString("_")
    }
internal fun HomeActivity.updateBottomNavigation(isBlocked: Boolean) {
        val menu = binding.bottomNavigation.menu
        val items = listOf(
            R.id.navigation_find_jobs,
            R.id.navigation_interviews,
            R.id.navigation_worker_jobs
        )

        items.forEach { id ->
            menu.findItem(id)?.apply {
                isCheckable = !isBlocked
                isEnabled = !isBlocked
                icon?.alpha = if (isBlocked) 0 else 255
            }
        }
    }

internal fun HomeActivity.isWorkerBlocked(): Boolean {
        return workerStatus.workerStatus == "Employed"
    }
internal fun HomeActivity.showNextWorkerPopup() {

        if (workerPopupQueue.isEmpty()) {
            // All popups dismissed → save state to prevent re-showing in same session
            if (pendingPopupState.isNotEmpty()) {
                putStringDataInPreferences(PREFERENCE_WORKER_POPUP_SHOWN, pendingPopupState)
                pendingPopupState = ""
            }
            isWorkerPopupShowing = false
            // Only force-navigate to Profile if the popup chain was blocking jobs/interviews access
            if (workerPopupIsBlocking) {
                workerPopupIsBlocking = false
                loadProfileFragment()
            }
            return
        }

        val tag = workerPopupQueue.removeFirst()
        val dismissCallback: () -> Unit = { showNextWorkerPopup() }

        when (tag) {

            1002 -> {
                showWorkerPopup(
                    workerStatus.title ?: "",
                    workerStatus.message ?: "",
                    6,
                    dismissCallback
                )
            }

            1001 -> showWorkerPopup("", "", 1, dismissCallback)

            1003 -> showWorkerPopup("", "", 2, dismissCallback)

            1004 -> showWorkerPopup("", "", 3, dismissCallback)

            1005 -> showWorkerPopup("", "", 4, dismissCallback)

            1006 -> showWorkerPopup("", "", 5, dismissCallback)
        }
    }

internal fun HomeActivity.showWorkerStatusPopup(
        dataObject: WorkerStatusInfo,
        blockJobsInterviewsAccess: Boolean
    ): Boolean {

        workerStatus = dataObject
        workerPopupQueue.clear()
        workerPopupIsBlocking = blockJobsInterviewsAccess

        if (blockJobsInterviewsAccess) {
            workerPopupQueue.add(1002)
        }

        // Compare against the non-translatable server-status constant, NOT getString(R.string.incomplete):
        // the user-facing resource resolves to the device locale (e.g. "Belum Lengkap" in Indonesian,
        // "未完成" in Chinese), so the equality silently failed in non-English locales and the
        // incomplete-profile popup went missing (surfaced on Android 13+, where the per-app locale is
        // reliably applied). server_status_incomplete is translatable="false" so it stays canonical.
        if (dataObject.workerStatus == getString(R.string.server_status_incomplete) ||
            dataObject.is_incomplete_profile == 1) {
            workerPopupQueue.add(1001)
        }

        if (dataObject.image_missing == 1) {
            workerPopupQueue.add(1003)
        }

        if (dataObject.is_visa_expired == 1) {
            workerPopupQueue.add(1004)
        }

        if (dataObject.is_contract_expired == 1) {
            workerPopupQueue.add(1005)
        }

        if (dataObject.is_pending_interview == 1) {
            workerPopupQueue.add(1006)
        }

        if (workerPopupQueue.isNotEmpty()) {
            showNextWorkerPopup()
            return true
        }

        return false
    }

internal fun HomeActivity.showPopUp(
        dataObject: WorkerStatusInfo,
        blockJobsInterviewsAccess: Boolean
    ) {

        workerStatus = dataObject

        if (suppressWorkerStatusPopup && !blockJobsInterviewsAccess) {
            updateBottomNavigation(isWorkerBlocked())
            workerPopupHandledThisSession = true
            isWorkerPopupShowing = false
            // Still show the tutorial spotlight for overseas workers on first signup
            if(!isLocalWorker() && workerStatus.workerStatus=="Available"){
                if (getBooleanDataFromPreferences(Constants.PREFERENCE_KEY_FROM_SIGNUP) ||
                    Utils.getFirstTimeRun(this) == -1) {
                    statusBarColor(R.color.white)
                    unSelectBottomNavigation()
                    showSpotLight(7)
                }
            }
            return
        }

        if(!isLocalWorker() && workerStatus.workerStatus=="Available"){
            if (getBooleanDataFromPreferences(Constants.PREFERENCE_KEY_FROM_SIGNUP) ||
                Utils.getFirstTimeRun(this) == -1) {
                statusBarColor(R.color.white)
                unSelectBottomNavigation()
                showSpotLight(7)
            }
        }

        // Skip if a popup chain is already in progress
        if (isWorkerPopupShowing) {
            return
        }

        // For non-blocking calls (from init/onResume), show only once per session
        if (!blockJobsInterviewsAccess && workerPopupHandledThisSession) {
            return
        }

        val currentState = getWorkerPopupState(dataObject)
        val lastState = getStringDataFromPreferences(PREFERENCE_WORKER_POPUP_SHOWN)

        if (currentState == lastState) {
            if (!blockJobsInterviewsAccess) {
                workerPopupHandledThisSession = true
            }
            return
        }

        val isBlocked = isWorkerBlocked()
        updateBottomNavigation(isBlocked)

        isWorkerPopupShowing = true

        if (!blockJobsInterviewsAccess) {
            workerPopupHandledThisSession = true
        }

        val popupShown = showWorkerStatusPopup(
            workerStatus,
            blockJobsInterviewsAccess
        )

        if (popupShown) {
            // Save state only after all popups are dismissed (in showNextWorkerPopup)
            pendingPopupState = currentState
        } else {
            isWorkerPopupShowing = false
        }
    }
