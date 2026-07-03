package ai.maidmatch.base

import ai.maidmatch.api.request.InterviewRequest
import ai.maidmatch.models.ApplicantsItem
import ai.maidmatch.models.ConversationListResponse
import ai.maidmatch.`object`.Constants
import ai.maidmatch.`object`.DataStoreUtils.clearUserSession
import ai.maidmatch.ui.employer.activities.HelperStartDateActivity
import ai.maidmatch.ui.employer.activities.HomeActivityEmployer
import ai.maidmatch.ui.employer.activities.LastQuestionActivity
import ai.maidmatch.ui.employer.activities.ProfileActivity
import ai.maidmatch.ui.employer.activities.SelectInterviewDateActivity
import ai.maidmatch.ui.employer.activities.Step1ActivityEmployer
import ai.maidmatch.ui.employer.activities.Step2ActivityEmployer
import ai.maidmatch.ui.employer.activities.Step3ActivityEmployer
import ai.maidmatch.ui.employer.activities.Step4ActivityEmployer
import ai.maidmatch.ui.employer.activities.Step5ActivityEmployer
import ai.maidmatch.ui.main.activities.ChatActivity
import ai.maidmatch.ui.main.activities.SignupEmployerActivity
import ai.maidmatch.ui.main.activities.SignupWorkerActivity
import ai.maidmatch.ui.main.activities.WebViewActivity
import ai.maidmatch.ui.worker.activities.AddNewExperienceActivity
import ai.maidmatch.ui.worker.activities.BasicInfoActivity
import ai.maidmatch.ui.worker.activities.HomeActivity
import ai.maidmatch.ui.worker.activities.JobDetailsActivity
import ai.maidmatch.ui.worker.activities.Step1Activity
import ai.maidmatch.ui.worker.activities.Step2Activity
import ai.maidmatch.ui.worker.activities.Step3Activity
import ai.maidmatch.ui.worker.activities.Step3Activity.Companion.expCount
import ai.maidmatch.ui.worker.activities.Step4Activity
import ai.maidmatch.ui.worker.activities.Step5Activity
import android.content.Intent
import android.os.Bundle

/**
 * Owns the login-step / role-based routing helpers extracted from [BaseActivity]
 * (goToLogin + navigateHelper/navigateEmployer/navigateToHomeActivity/navigateTo).
 *
 * BaseActivity keeps thin public delegators so the call sites — and the sibling controllers
 * that call `goToLogin()` — are unchanged. The lower-level primitives (switchActivity,
 * startAct, navigateToHome) stay on BaseActivity; this controller composes them via [activity].
 */
class NavigationController(private val activity: BaseActivity) {

    fun goToLogin() {
        if (activity.getIntDataFromPreferences(Constants.PREFERENCE_KEY_USER_ROLE) == Constants.EMPLOYEE) {
            clearUserSession(activity)
            activity.switchActivity(
                Intent(
                    activity,
                    SignupEmployerActivity::class.java
                ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK)
            )
        } else {
            clearUserSession(activity)
            activity.clearLocationState()
            activity.switchActivity(
                Intent(
                    activity,
                    SignupWorkerActivity::class.java
                ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK)
            )
        }
    }

    /** Navigates helper user based on the current login step */
    fun navigateHelper(loginStep: Int) {
        when (loginStep) {
            0 -> navigateTo(BasicInfoActivity::class.java)
            1 -> navigateTo(Step1Activity::class.java)
            2 -> navigateTo(Step2Activity::class.java)
            3 -> navigateTo(Step3Activity::class.java)
            4 -> {
                if (activity.isLocalWorker()) {
                    val savedExpCount = activity.getIntDataFromPreferences("KEY_EXP_COUNT")
                    if (savedExpCount > 1) {
                        // Session restore: go directly to AddNewExperienceActivity
                        // It will fetch profile and load the largest experience
                        val intent = Intent(activity, AddNewExperienceActivity::class.java)
                            .putExtra(Constants.INTENT_KEY_DATA_THREE, false)
                            .putExtra(Constants.INTENT_KEY_DATA_NINE, 4)
                            .putExtra("KEY_SESSION_RESTORE_FROM_BASE", true)
                            .putExtra(Constants.INTENT_KEY_EXP_NUMBER, savedExpCount)
                        activity.startActivity(intent)
                    } else {
                        navigateTo(Step4Activity::class.java)
                    }
                } else {
                    if (expCount == 0 || expCount < 5) {
                        val intent = Intent(activity, AddNewExperienceActivity::class.java)
                            .putExtra(Constants.INTENT_KEY_DATA_THREE, true)
                            .putExtra(Constants.INTENT_KEY_DATA_NINE, 4)
                        activity.startActivity(intent)
                    } else {
                        navigateTo(Step5Activity::class.java)
                    }
                }
            }
            5 -> navigateTo(Step5Activity::class.java)
            //   6 -> navigateTo(AlmostFinishedActivity::class.java)
            else -> navigateToHomeActivity(BaseActivity.bundle, HomeActivity::class.java)
        }
    }

    /** Navigates employer user based on the current login step */
    fun navigateEmployer(loginStep: Int) {
        when (loginStep) {
            0 -> navigateTo(HelperStartDateActivity::class.java)
            1 -> navigateTo(Step1ActivityEmployer::class.java)
            2 -> navigateTo(Step2ActivityEmployer::class.java)
            3 -> navigateTo(Step3ActivityEmployer::class.java)
            4 -> navigateTo(Step4ActivityEmployer::class.java)
            5 -> navigateTo(Step5ActivityEmployer::class.java)
            6 -> navigateTo(LastQuestionActivity::class.java)
            else -> navigateToHomeActivity(BaseActivity.bundle, HomeActivityEmployer::class.java)
        }
    }

    /** Navigates to the home activity with optional notification data */
    fun navigateToHomeActivity(bundle: Bundle?, target: Class<*>) {
        if (bundle != null && bundle.containsKey("type")) {
            val objPath = bundle.getString("type").toString()
            if (bundle.containsKey("dictionary")) {
                val objDictionary = bundle.getString("dictionary").toString()
                bundle.putString(Constants.NOTIFICATION_DATA, objDictionary)
            }
            bundle.putString(Constants.NOTIFICATION_TYPE, objPath)

            activity.startActivity(Intent(activity, target).putExtras(bundle))
        } else {
            navigateTo(target)
        }
    }

    /** Simplified navigation helper function */
    fun navigateTo(target: Class<*>) {
        activity.startActivity(Intent(activity, target))
    }

    // ---------------------------------------------------------------------------------------------
    // Typed, per-destination navigation.
    //
    // Each method below replaces a hand-rolled `Intent(this, X::class.java).putExtra(...)` scattered
    // across call sites with a single named entry point. The Intent itself is built by the
    // destination's own `intent(context, ...)` factory, so the extras contract lives next to the
    // screen that reads it — call sites never reference raw extra keys. Add one method here per
    // screen as it is migrated.
    // ---------------------------------------------------------------------------------------------

    /** Opens [WebViewActivity] for the given content [slug] (terms, privacy, about, FAQ, …). */
    fun openWebView(slug: String) {
        activity.switchActivity(WebViewActivity.intent(activity, slug))
    }

    /**
     * Opens [JobDetailsActivity] for [jobId]. Optional flags mirror the screen's extras:
     * [isMore], [isFromChat] (hides apply/share when launched from chat) and [tabName].
     * For result-based launches, call [JobDetailsActivity.intent] directly instead.
     */
    fun openJobDetails(
        jobId: Int?,
        isMore: Boolean = false,
        isFromChat: Boolean = false,
        tabName: String = "",
    ) {
        activity.switchActivity(
            JobDetailsActivity.intent(activity, jobId, isMore, isFromChat, tabName)
        )
    }

    /**
     * Opens [ChatActivity]. Pass [chatItem] to open an existing conversation, or [actionType]
     * to auto-create one. For result-based launches, call [ChatActivity.intent] directly.
     */
    fun openChat(chatItem: ConversationListResponse? = null, actionType: String? = null) {
        activity.switchActivity(ChatActivity.intent(activity, chatItem, actionType))
    }

    /**
     * Opens [ProfileActivity] for a worker. Only the supplied (non-null) arguments are passed,
     * preserving the screen's per-extra behaviour. See [ProfileActivity.intent].
     */
    fun openProfile(
        workerId: Int? = null,
        isFromInterview: Boolean? = null,
        isFromApplied: Boolean? = null,
        jobId: Int? = null,
        applicantType: String? = null,
        fromCandidate: Boolean? = null,
    ) {
        activity.switchActivity(
            ProfileActivity.intent(
                activity, workerId, isFromInterview, isFromApplied, jobId, applicantType, fromCandidate
            )
        )
    }

    /**
     * Opens [SelectInterviewDateActivity]. [request] is supplied only by the reschedule flow.
     * For result-based launches, call [SelectInterviewDateActivity.intent] directly.
     */
    fun openSelectInterviewDate(
        applicantItem: ApplicantsItem? = null,
        fromMatch: Boolean? = null,
        request: InterviewRequest? = null,
    ) {
        activity.switchActivity(
            SelectInterviewDateActivity.intent(activity, applicantItem, fromMatch, request)
        )
    }
}
