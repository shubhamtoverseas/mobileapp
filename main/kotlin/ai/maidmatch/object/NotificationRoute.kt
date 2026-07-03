package ai.maidmatch.`object`

import ai.maidmatch.base.BaseFragment
import ai.maidmatch.ui.employer.activities.HomeActivityEmployer
import ai.maidmatch.ui.worker.activities.CheckInActivity
import ai.maidmatch.utils.CheckInTimerService
import ai.maidmatch.utils.Utils.Companion.removeAllNotifications
import android.app.Activity
import android.content.Intent
import org.json.JSONObject

object NotificationRouter {

    fun route(activity: Activity, intent: Intent?) {

        val type = intent?.getStringExtra("type") ?: return

        when (type) {

            "worker_branch_checkout" -> {
                removeAllNotifications(activity)
                val intentCheckIn = Intent(activity, CheckInTimerService::class.java)
                activity.stopService(intentCheckIn)
                activity.startActivity(
                    Intent(activity, CheckInActivity::class.java).apply {
                        putExtra(Constants.INTENT_KEY_DATA_TWO, true)
                        flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
                    }
                )
            }

            "reschedule_request_send_by_worker" -> {
                activity.startActivity(
                    Intent(activity, HomeActivityEmployer::class.java)
                )
            }

            "qr_scanned_interview" -> {
                val dictString = intent.getStringExtra("dictionary") ?: "{}"
                val dict = JSONObject(dictString)

                BaseFragment.isQRInterviewComplete = true
                BaseFragment.interviewId = dict.optInt("interview_id")
                BaseFragment.workerId = dict.optInt("worker_id")

                activity.startActivity(
                    Intent(activity, HomeActivityEmployer::class.java)
                        .putExtra(Constants.INTENT_KEY_DATA_TWO, 2)
                )
            }
        }
    }
}