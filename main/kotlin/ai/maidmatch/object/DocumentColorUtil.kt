package ai.maidmatch.`object`


import ai.maidmatch.R
import android.content.Context
import androidx.core.content.ContextCompat

object DocumentColorUtil {

    fun getBackgroundColor(context: Context, documentStatus: String): Int {
        return when (documentStatus) {
            context.getString(R.string.never_applied_before),
            context.getString(R.string.expired),
            context.getString(R.string.lost_stolen) -> R.color._666666
            ContextCompat.getString(context,R.string.in_review), Constants.IN_REVIEW -> R.color._d3e2fc
            Constants.NOT_COMPLETE,  ContextCompat.getString(context,R.string.incomplete),
            Constants.IN_COMPLETE -> R.color._FECDD2
            ContextCompat.getString(context,R.string.uploaded), Constants.UPLOADED -> R.color._FFE0B2
            ContextCompat.getString(context,R.string.action_required), Constants.ACTION_REQUIRED, "action_required" -> R.color._E1BEE7

            else -> R.color._d3e2fc
        }
    }

    fun getTextColor(context: Context, documentStatus: String): Int {
        return when (documentStatus) {
            context.getString(R.string.never_applied_before),
            context.getString(R.string.expired),
            context.getString(R.string.lost_stolen) -> R.color.white

            ContextCompat.getString(context,R.string.in_review), Constants.IN_REVIEW -> R.color._006EFF

            Constants.NOT_COMPLETE,
            ContextCompat.getString(context,R.string.incomplete),  Constants.IN_COMPLETE -> R.color._E15955

            ContextCompat.getString(context,R.string.uploaded),  Constants.UPLOADED -> R.color._B5F7CF70

            ContextCompat.getString(context,R.string.action_required), Constants.ACTION_REQUIRED, "action_required" -> R.color._6A1B9A

            else -> R.color._008000
        }
    }
}
