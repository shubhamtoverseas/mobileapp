package ai.maidmatch.api.request

import ai.maidmatch.models.LastEvaluatedKey
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
class RequestBuilder  {

   @SerialName("_id")
    var id: String? = null

    @SerialName("qr_id")
    var qrId: Int? = null

    @SerialName("id")
    var checkId: Int? = null

    @SerialName("view_id")
    var view_id: Int? = null

   @SerialName("country_code")
    var country_code: String? = null

   @SerialName("country_code_name")
    var country_code_name: String? = null

   @SerialName("worked_abroad")
    var worked_abroad: Int? = null

   @SerialName("worked_in")
    var worked_in: String? = null

    @SerialName("open_to_working_in")
    var open_to_working_in: ArrayList<Int>? = null

   @SerialName("mobile_number")
    var mobile_number: String? = null

   @SerialName("device_token")
    var deviceToken: String? = null

   @SerialName("device_type")
    var deviceType: String? = null

   @SerialName("social_id")
    var social_id: String? = null

   @SerialName("role_id")
    var role_id: Int? = null

   @SerialName("ExclusiveStartKey")
    var exclusiveStartKey: LastEvaluatedKey? = null

   @SerialName("residential_address_1_id")
    var residential_address_1_id: Int? = null

   @SerialName("residential_address_2_id")
    var residential_address_2_id: Int? = null

   @SerialName("present_address_id")
    var present_address_id: Int? = null

   @SerialName("domicile_address_id")
    var domicile_address_id: Int? = null

   @SerialName("correspondence_address_1_id")
    var correspondence_address_1_id: Int? = null

   @SerialName("correspondence_address_2_id")
    var correspondence_address_2_id: Int? = null

   @SerialName("correspondence_address_1")
    var correspondence_address_1: String? = null

   @SerialName("residential_address_1")
    var residential_address_1: String? = null

   @SerialName("correspondence_address_2")
    var correspondence_address_2: String? = null

   @SerialName("residential_address_2")
    var residential_address_2: String? = null

   @SerialName("present_address")
    var present_address: String? = null

   @SerialName("domicile_address")
    var domicile_address: String? = null

   @SerialName("otp")
    var otp: Int? = null

   @SerialName("token")
    var token: String? = null

    @SerialName("source")
    var source: String? = null

   @SerialName("city")
    var city: String? = null

   @SerialName("file")
    var file: String? = null

   @SerialName("type")
    var type: String? = null

   @SerialName("email")
    var email: String? = null

   @SerialName("password")
    var password: String? = null

   @SerialName("confirm_password")
    var confirmPassword: String? = null

   @SerialName("platform")
    var platform: String? = null

    @SerialName("friend_id")
    var friendId: Int? = null

    @SerialName("friend_type")
    var friendType: String? = null

   @SerialName("limit")
    var limit: Int? = null

   @SerialName("page")
    var page: Int? = null

   @SerialName("key")
    var key: String? = null

   @SerialName("name")
    var name: String? = null

   @SerialName("nationality")
    var nationality: Int? = null

   @SerialName("address")
    var address: String? = null

   @SerialName("work_country_code_name")
    var countryCodeName: String? = null

   @SerialName("comment")
    var comment: String? = null

   @SerialName("flag")
    var flag: String? = null


   @SerialName("ID")
    var ID: String? = null


   @SerialName("date_of_birth")
    var date_of_birth: String? = null

   @SerialName("social_type")
    var social_type: String? = null


   @SerialName("current_location")
    var current_location: Int? = null

   @SerialName("file_extension")
    var file_extension: String? = null

   @SerialName("path")
    var path: String? = null

   @SerialName("file_path")
    var filePath: String? = null

   @SerialName("asap")
    var asap: Int? = null

   @SerialName("start_date")
    var startDate: String? = null

   @SerialName("flexible_start_date")
    var flexibleStartDate: Int? = null

    //for apply or cancel job
   @SerialName("job_id")
    var job_id: Int? = null

   @SerialName("is_qr_entry")
    var is_qr_entry: Int? = null

   @SerialName("reason")
    var reason: String? = null

    @SerialName("qr_token")
    var qrToken: String? = null

   @SerialName("employer_id")
    var employer_id: Int? = null

   @SerialName("worker_id")
    var worker_id: Int? = null

   @SerialName("status")
    var status: Int? = null

   @SerialName("interview_month")
    var interview_month: Int? = null

   @SerialName("interview_year")
    var interview_year: Int? = null

   @SerialName("month")
    var month: Int? = null

   @SerialName("year")
    var year: Int? = null

   @SerialName("interview_date")
    var interview_date: String? = null

    @SerialName("time_zone")
    var time_zone: String? = null

   @SerialName("interview_id")
    var interview_id: Int? = null

   @SerialName("interview_type")
    var interview_type: Int? = null


   @SerialName("rating")
    var rating: Int? = null

   @SerialName("feedback_type")
    var feedback_type: String? = null

   @SerialName("interview_location_id")
    var  interview_location_id: Int? = null

   @SerialName("account_manager_id")
    var account_manager_id: Int? = null

   @SerialName("other_user_id")
    var other_user_id: Int? = null

   @SerialName("user_id")
    var user_id: Int? = null

   @SerialName("sid")
    var sid: Int? = null

   @SerialName("original_image_path")
    var originalImagePath: String? = null

   @SerialName("surname")
    var surname: String? = null

   @SerialName("address_id")
    var address_id: Int? = null

   @SerialName("valid_passport")
    var valid_passport: Int? = null

   @SerialName("passport_expiry_date")
    var passport_expiry_date: String? = null

   @SerialName("contract_end_date")
    var contract_end_date: String? = null

   @SerialName("visa_expiry_date")
    var visa_expiry_date: String? = null

   @SerialName("contract_termination_date")
    var contract_termination_date: String? = null

   @SerialName("contract_status")
    var contract_status: Int? = null

   @SerialName("early_release_date")
    var early_release_date: String? = null

   @SerialName("passport_lost_reason")
    var passport_lost_reason: Int? = null

   @SerialName("birth_certificate_available")
    var birthCertificateAvailable: Int? = null

   @SerialName("birth_certificate_lost_reason")
    var birth_certificate_lost_reason: Int? = null

    @SerialName("notification_id")
    var notificationId: Int? = null
}


