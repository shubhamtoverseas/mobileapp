package ai.maidmatch.api.request

import ai.maidmatch.models.BaseModel
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
class SearchWorkerFilterRequest : BaseModel() {

     @SerialName("advance_filter")
     var advanceFilter: AdvanceFilterItem? = null

     @SerialName("limit")
     var limit: Int? = null

     @SerialName("page")
     var page: Int? = null

     @SerialName("flag")
     var flag: Int? = null

     @SerialName("type")
     var type: Int? = null

     @SerialName("interview_date")
     var interview_date: String? = null

}
@Serializable
class AdvanceFilterItem : BaseModel() {

     @SerialName("role")
    var role: Int? = null

     @SerialName("start_date")
    var startDate: String? = null

     @SerialName("current_location")
    var currentLocation: Int? = null

     @SerialName("language")
    var language: String? = null

     @SerialName("special_course")
    var special_course: String? = null

     @SerialName("contract_status")
    var contract_status: String? = null

     @SerialName("age")
    var age: String? = null

     @SerialName("nationality")
    var nationality: String? = null

     @SerialName("overseas_experience")
    var overseas_experience: Int? = null

     @SerialName("skills")
    var skills: String? = null

     @SerialName("marital_status")
    var marital_status: String? = null

     @SerialName("education")
    var education: Int? = null

     @SerialName("gender")
    var gender: Int? = null
}
