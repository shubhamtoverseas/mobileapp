package ai.maidmatch.models

import ai.maidmatch.R
import ai.maidmatch.`object`.Constants
import ai.maidmatch.utils.DateTimeUtils
import android.content.Context
import android.graphics.drawable.Drawable
import androidx.core.content.ContextCompat
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
class MyJobOfferResponse : BaseModel() {

    @SerialName("jobs")
    var jobs: Jobs? = null

    @SerialName("job_status")
    var jobStatus: List<RolesResponse>? = null

}
@Serializable
class Jobs: BaseModel() {

    @SerialName("data")
    val data: List<JobOfferItem>? = null

    @SerialName("total")
    val total: Int? = null

    @SerialName("is_job_add")
    val isJobAdd: Int? = null
}


@Serializable
class JobOfferItem : BaseModel() {

    @SerialName("reference_id")
    val referenceId : String? = null

    @SerialName("expiry_date")
    val expiryDate: String? = null

    @SerialName("role")
    val role: MyItem? = null

    @SerialName("cs_owner_info")
    val csOwnerInfo: StaffItem? = null

    @SerialName("skill")
    val skill: List<SkillItem?>? = null

    @SerialName("employer")
    val employer: EmployeeItem? = null

    @SerialName("id")
    val id: Int? = null

    @SerialName("cooking")
    val cooking: List<RolesResponse?>? = null

    @SerialName("start_date")
    val startDate: String? = null

    @SerialName("asap")
    val asap: Int? = null

    @SerialName("status")
    val status: Int? = null

    override fun areItemsTheSame(other: BaseModel): Boolean =
        other is JobOfferItem && other.id == id

    override fun areContentsTheSame(other: BaseModel): Boolean =
        other is JobOfferItem && other.id == id && other.status == status &&
            other.referenceId == referenceId && other.expiryDate == expiryDate &&
            other.startDate == startDate && other.isSelect == isSelect

    @SerialName("current_location")
    val current_location: String? = null

    var applicantsType: Int? = null

    fun showAlphaCard(): Float {
        return if (applicantsType != null && applicantsType != 1) {
            0.5f
        } else {
            1f
        }
    }

    fun changeJobAction(context: Context): String {
        return when (status) {
            6 -> {
                context.resources.getString(R.string.reactivate)
            }
            else ->   context.resources.getString(R.string.edit)
        }
    }
    fun changeJobLeftAction(context: Context): String {
        return when (status) {
            6 -> {
                context.resources.getString(R.string.edit)
            }
            3 -> {
                context.resources.getString(R.string.delete)
            }
            7 -> {
                context.resources.getString(R.string.delete)
            }

            else ->   context.resources.getString(R.string.close_offer)
        }
    }
    fun showJobStatus(context: Context): String {
        return when (status) {
            1 -> {
                context.resources.getString(R.string.open)
            }
            2 -> {
                context.resources.getString(R.string.in_review)
            }
            3 -> {
                context.resources.getString(R.string.hold)
            }
            4 -> {
                context.resources.getString(R.string.expiring)
            }
            6 -> {
                context.resources.getString(R.string.closed)
            }
            7 -> {
                context.resources.getString(R.string.draft)
            }

            else -> ""
        }
    }
/*    fun startDateTextColor(context: Context): Int {
        return when (status) {
            1 -> {
                context.resources.getColor(R.color._009AFA, null)
            }
            2 -> {
                context.resources.getColor(R.color._898989,null)
            }
            3 -> {
                context.resources.getColor(R.color._B5F7CF70,null)
            }
            4 -> {
                context.resources.getColor(R.color._B5F7CF70,null)
            }
            6 -> {
                context.resources.getColor(R.color._898989,null)
            }
            7 -> {
                context.resources.getColor(R.color._E15955,null)
            }
            9 -> {
                context.resources.getColor(R.color._E15955,null)
            }
            else -> context.resources.getColor(R.color._009AFA,null)
        }
    }*/
    fun changeEditJobTextColor(context: Context): Int {
        return when (status) {
            6 -> {
                context.resources.getColor(R.color._d8d8d8,null)
            }
            else -> {
                context.resources.getColor(R.color._009AFA,null)
            }
        }
    }
    fun backgroundEditJobButton(context: Context): Drawable? {
        return when (status) {
            6 -> {
                ContextCompat.getDrawable(context,R.drawable.drawable_edittext_gray_round)
            }
            else -> {
                ContextCompat.getDrawable(context,R.drawable.drawable_edittext_blue_round)
            }
        }
    }
    fun changeJobStatusTextColor(context: Context): Int {
        return when (status) {
            1 -> {
                context.resources.getColor(R.color._36CB01, null)
            }
            2 -> {
                context.resources.getColor(R.color._FBBF2A,null)
            }
            3 -> {
                context.resources.getColor(R.color._FFA000,null)
            }
            4 -> {
                context.resources.getColor(R.color._E53935,null)
            }
            6 -> {
                context.resources.getColor(R.color._898989,null)
            }
            7 -> {
                context.resources.getColor(R.color._D81F1F,null)
            }
            9 -> {
                context.resources.getColor(R.color._D81F1F,null)
            }
            else -> context.resources.getColor(R.color._008000,null)
        }
    }
    fun disableEditJobOffer(): Boolean {
        return when (status) {
            6 -> {
                false
            }

            else -> true
        }
    }
    fun showDate(): String {
        return if (startDate != null){
            DateTimeUtils.getDateFromUTCString(
                startDate,
                Constants.DATE_FORMAT_yyyy_mm_dd,
                Constants.FORMATE_dd_MMMM_yyyy
            )
        }else{
            "ASAP"
        }
    }
    fun showAccountManager(context: Context):String {
        if(employer?.csOwnerInfo!=null){
            return employer.csOwnerInfo.name +" "+ employer.csOwnerInfo.surname
        }
        return "-"
    }
    fun showBranchOffice(context:Context):String?{
        if(employer?.officeLocationInfo!=null){
            return  employer.officeLocationInfo.branchName
        }
        return  "-"
    }
    fun showOfferExpireDate(): String {
        return DateTimeUtils.getDateFromUTCString(
            expiryDate,
            Constants.DATE_FORMAT_yyyy_mm_dd,
            Constants.DATE_FORMAT_dd_MMMM_yyyy
        )
    }

    fun showRole(context: Context): String? {
        return if (role?.id != null) {
            if (role.id == 1) {
                context.getString(R.string.domestic) + " " + role.name
            } else {
                role.name
            }
        } else {
            ""
        }

    }
}


