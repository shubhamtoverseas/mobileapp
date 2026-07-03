package ai.maidmatch.api.response

import ai.maidmatch.R
import ai.maidmatch.models.BaseModel
import ai.maidmatch.models.StaffData
import android.content.Context
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
class InterviewConfirmRequestResponse : BaseModel() {@SerialName("end_date")
	val endDate: String? = null

	@SerialName("interview_date")
	val interviewDate: String? = null

	@SerialName("interview_type")
	val interviewType: Int? = null

	@SerialName("new_interview_time")
	val newInterviewTime: String? = null

	@SerialName("staff")
	val staff: StaffData? = null

	@SerialName("interview_time")
	val interview_time: String? = null

	@SerialName("new_interview_date")
	val newInterviewDate: String? = null

	@SerialName("status")
	val status: Int? = null

	fun showInterviewLocation(context: Context): String {
		return if (interviewType == 1) {
			context.resources.getString(R.string.video_interview)
		} else {
			if(staff?.interviewLocation != null && staff.interviewLocation.address!!.isNotEmpty()){
				staff.interviewLocation.address
			}else{
				""
			}
		}
	}
}


