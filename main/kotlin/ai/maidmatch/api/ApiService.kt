package ai.maidmatch.api

import ai.maidmatch.api.request.DecodeProfileRequest
import ai.maidmatch.api.request.EmployeeProfileRequest
import ai.maidmatch.api.request.ExperienceRequest
import ai.maidmatch.api.request.FindJobFilterRequest
import ai.maidmatch.api.request.InterviewRequest
import ai.maidmatch.api.request.JobRequest
import ai.maidmatch.api.request.PreDepartureBuilder
import ai.maidmatch.api.request.ProfileRequest
import ai.maidmatch.api.request.ProfileRequest.ExperienceIdRequest
import ai.maidmatch.api.request.RequestBuilder
import ai.maidmatch.api.request.SearchWorkerFilterRequest
import ai.maidmatch.api.request.SocialRequest
import ai.maidmatch.api.response.AddressResponse
import ai.maidmatch.api.response.BaseResponse
import ai.maidmatch.api.response.EmployeeStatusResponse
import ai.maidmatch.api.response.InterviewConfirmRequestResponse
import ai.maidmatch.api.response.JsonArrayResponse
import ai.maidmatch.api.response.JsonObjectResponse
import ai.maidmatch.models.AccountManagerResponse
import ai.maidmatch.models.ApplicantsItem
import ai.maidmatch.models.ApplicantsResponse
import ai.maidmatch.models.ApplicantsSearchResponse
import ai.maidmatch.models.CheckInResponse
import ai.maidmatch.models.ConversationListResponse
import ai.maidmatch.models.ExperienceItem
import ai.maidmatch.models.FindJobResponseItem
import ai.maidmatch.models.InterviewDateResponse
import ai.maidmatch.models.InterviewDetailResponse
import ai.maidmatch.models.InterviewEmployeeResponse
import ai.maidmatch.models.InterviewRequestResponse
import ai.maidmatch.models.InterviewSlotResponse
import ai.maidmatch.models.InterviewWorkerResponse
import ai.maidmatch.models.JobFilter
import ai.maidmatch.models.JobItem
import ai.maidmatch.models.LoginResponse
import ai.maidmatch.models.MarkInterestResponse
import ai.maidmatch.models.MessageListModel
import ai.maidmatch.models.MyJobOfferResponse
import ai.maidmatch.models.NotificationListModel
import ai.maidmatch.models.OverseasDetailsResponse
import ai.maidmatch.models.RolesResponse
import ai.maidmatch.models.SalaryResponse
import ai.maidmatch.models.SuggestedJobResponse
import ai.maidmatch.models.SuggestedWorkerResponse
import ai.maidmatch.models.UpcomingInterviewResponse
import ai.maidmatch.models.UserModel
import ai.maidmatch.models.WorkerProfileDetailResponse
import ai.maidmatch.models.WorkerProfileResponse
import ai.maidmatch.models.WorkerStatusInfo
import ai.maidmatch.models.WorkerStatusResponse
import ai.maidmatch.`object`.Constants
import okhttp3.RequestBody
import retrofit2.Call
import retrofit2.http.Body
import retrofit2.http.GET
import retrofit2.http.Header
import retrofit2.http.Headers
import retrofit2.http.POST
import retrofit2.http.PUT
import retrofit2.http.Path
import retrofit2.http.Query
import retrofit2.http.Url

interface ApiService {
    @PUT
    fun uploadImageOnAmazon(@Url url: String, @Body image: RequestBody): Call<Void>
    @POST("auth/signed-url")
    @Headers(
        "Content-Type: application/json",
        "os: " + Constants.OS, "x-api-key: " + Constants.API_KEY, "host-type: "+Constants.HOST_TYPE
    )
    fun imageURL(
        @Body requestBuilder: RequestBuilder
    ): Call<JsonObjectResponse<UserModel>>

    @POST("my-profile")
    @Headers(
        "Content-Type: application/json",
        "os: " + Constants.OS, "x-api-key: " + Constants.API_KEY, "host-type: "+Constants.HOST_TYPE
    )
    fun updateProfile(
        @Body requestBuilder: RequestBuilder
    ): Call<JsonObjectResponse<UserModel>>

    @GET("roles")
    @Headers("Content-Type: application/json", "x-api-key: " + Constants.API_KEY, "host-type: "+Constants.HOST_TYPE)
    fun getRoles(): Call<JsonArrayResponse<RolesResponse>>

    @POST("auth/login")
    @Headers("Content-Type: application/json", "os: " + Constants.OS, "x-api-key: " + Constants.API_KEY, "host-type: "+Constants.HOST_TYPE)
    fun login(@Body requestBuilder: RequestBuilder): Call<JsonObjectResponse<LoginResponse>>

    @POST("auth/resend_otp")
    @Headers("Content-Type: application/json", "x-api-key: " + Constants.API_KEY, "host-type: "+Constants.HOST_TYPE)
    fun resendOTP(@Body requestBuilder: RequestBuilder): Call<JsonObjectResponse<LoginResponse>>

    @POST("auth/resend_otp_email")
    @Headers("Content-Type: application/json", "x-api-key: " + Constants.API_KEY, "host-type: "+Constants.HOST_TYPE)
    fun resendOTPEmail(@Body requestBuilder: RequestBuilder): Call<JsonObjectResponse<LoginResponse>>

    @POST("auth/send_otp_in_email")
    @Headers("Content-Type: application/json", "x-api-key: " + Constants.API_KEY, "host-type: "+Constants.HOST_TYPE)
    fun sendOtpEmail(@Body requestBuilder: RequestBuilder): Call<JsonObjectResponse<LoginResponse>>

    @POST("auth/reset_password")
    @Headers("Content-Type: application/json", "os: " + Constants.OS, "x-api-key: " + Constants.API_KEY, "host-type: "+Constants.HOST_TYPE)
    fun resetPassword(@Body requestBuilder: RequestBuilder): Call<JsonObjectResponse<LoginResponse>>

    @POST("basic_info")
    @Headers("Content-Type: application/json", "x-api-key: " + Constants.API_KEY, "host-type: "+Constants.HOST_TYPE)
    fun updateBasicInfo(@Body requestBuilder: RequestBuilder): Call<JsonObjectResponse<LoginResponse>>

    @POST("auth/logout")
    @Headers(
        "Content-Type: application/json",
        "os: " + Constants.OS, "x-api-key: " + Constants.API_KEY, "host-type: "+Constants.HOST_TYPE
    )
        fun logout(
        @Body requestBuilder: RequestBuilder
    ): Call<JsonObjectResponse<UserModel>>

    @POST("auth/social-login")
    @Headers(
        "Content-Type: application/json",

        "os: " + Constants.OS, "x-api-key: " + Constants.API_KEY, "host-type: "+Constants.HOST_TYPE
    )
    fun socialLogin(@Body model: SocialRequest): Call<JsonObjectResponse<LoginResponse>>

    @POST("update_mobile_for_overseas")
    @Headers(
        "Content-Type: application/json",
        "os: " + Constants.OS, "x-api-key: " + Constants.API_KEY, "host-type: "+Constants.HOST_TYPE
    )
    fun updateMobileNumberOverseas(
        @Body requestBuilder: RequestBuilder
    ): Call<JsonObjectResponse<LoginResponse>>


    @GET("nationality_list/{id}")
    @Headers(
        "Content-Type: application/json",
        "os: " + Constants.OS, "x-api-key: " + Constants.API_KEY, "host-type: "+Constants.HOST_TYPE
    )
    fun getNationality(
        @Path("id") id: Int?
    ): Call<JsonArrayResponse<RolesResponse>>


    @GET("contract_status")
    @Headers(
        "Content-Type: application/json",
        "os: " + Constants.OS, "x-api-key: " + Constants.API_KEY, "host-type: "+Constants.HOST_TYPE
    )
    fun getContractStatus(
        @Query("type", encoded = true) type: String? = null
    ): Call<JsonArrayResponse<RolesResponse>>


    @GET("worker_profile")
    @Headers(
        "Content-Type: application/json",
        "os: " + Constants.OS, "x-api-key: " + Constants.API_KEY, "host-type: "+Constants.HOST_TYPE
    )

    fun getWorkerProfile(): Call<JsonObjectResponse<LoginResponse>>
    @GET("employer_profile")
    @Headers(
        "Content-Type: application/json",
        "os: " + Constants.OS, "x-api-key: " + Constants.API_KEY, "host-type: "+Constants.HOST_TYPE
    )
    fun  getJobOfferInDraft(): Call<JsonObjectResponse<LoginResponse>>
    @POST("view_applied_worker")
    @Headers(
        "Content-Type: application/json",
        "os: " + Constants.OS, "x-api-key: " + Constants.API_KEY, "host-type: "+Constants.HOST_TYPE
    )
    fun viewedAppliedWorker(
        @Body requestBuilder: RequestBuilder
    ): Call<JsonObjectResponse<LoginResponse>>

    @POST("update_profile")
    @Headers(
        "Content-Type: application/json",
        "os: " + Constants.OS, "x-api-key: " + Constants.API_KEY, "host-type: "+Constants.HOST_TYPE
    )
    fun updateProfileInfo(
        @Body requestBuilder: ProfileRequest
    ): Call<JsonObjectResponse<LoginResponse>>

    @POST("update_experience")
    @Headers(
        "Content-Type: application/json",
        "os: " + Constants.OS, "x-api-key: " + Constants.API_KEY, "host-type: "+Constants.HOST_TYPE
    )
    fun updateWorkExperience(
        @Body requestBuilder: ExperienceRequest
    ): Call<JsonObjectResponse<LoginResponse>>

    @POST("delete_experience")
    @Headers(
        "Content-Type: application/json",
        "os: " + Constants.OS, "x-api-key: " + Constants.API_KEY, "host-type: "+Constants.HOST_TYPE
    )
    fun deleteExperience(
        @Body requestBuilder: ExperienceIdRequest
    ): Call<JsonObjectResponse<LoginResponse>>


   @POST("save_worker_passport_details")
   @Headers(
        "Content-Type: application/json",
        "os: " + Constants.OS, "x-api-key: " + Constants.API_KEY, "host-type: "+Constants.HOST_TYPE
    )
    fun saveWorkerPassportDetails(
        @Body requestBuilder: RequestBuilder
    ): Call<JsonArrayResponse<LoginResponse>>

    @POST("save_worker_birth_certificate_details")
   @Headers(
        "Content-Type: application/json",
        "os: " + Constants.OS, "x-api-key: " + Constants.API_KEY, "host-type: "+Constants.HOST_TYPE
    )
    fun saveBirthCertificateDetails(
        @Body requestBuilder: RequestBuilder
    ): Call<JsonArrayResponse<LoginResponse>>

    @POST("update_document_status_after_pt_for_overseas")
   @Headers(
        "Content-Type: application/json",
        "os: " + Constants.OS, "x-api-key: " + Constants.API_KEY, "host-type: "+Constants.HOST_TYPE
    )
    fun updateDocumentStatusIndonesianPT(
        @Body requestBuilder: PreDepartureBuilder
    ): Call<JsonObjectResponse<LoginResponse>>

    @GET("marital_status_list")
   @Headers(
        "Content-Type: application/json",
        "os: " + Constants.OS, "x-api-key: " + Constants.API_KEY, "host-type: "+Constants.HOST_TYPE
    )
    fun getMarital(
        @Query("type", encoded = true) type: String? = null
    ): Call<JsonArrayResponse<RolesResponse>>


    @GET("kids_age_list")
   @Headers(
        "Content-Type: application/json",
        "os: " + Constants.OS, "x-api-key: " + Constants.API_KEY, "host-type: "+Constants.HOST_TYPE
    )
    fun oldestChild(
        
    ): Call<JsonArrayResponse<RolesResponse>>

    @GET("height_list")
   @Headers(
        "Content-Type: application/json",
        "os: " + Constants.OS, "x-api-key: " + Constants.API_KEY, "host-type: "+Constants.HOST_TYPE
    )
    fun height(
        
    ): Call<JsonArrayResponse<RolesResponse>>


    @GET("religion")
   @Headers(
        "Content-Type: application/json",
        "os: " + Constants.OS, "x-api-key: " + Constants.API_KEY, "host-type: "+Constants.HOST_TYPE
    )
    fun religion(
        
    ): Call<JsonArrayResponse<RolesResponse>>


    @GET("language_spoken")
   @Headers(
        "Content-Type: application/json",
        "os: " + Constants.OS, "x-api-key: " + Constants.API_KEY, "host-type: "+Constants.HOST_TYPE
    )
    fun language(
        
    ): Call<JsonArrayResponse<RolesResponse>>

    @GET("special_course")
   @Headers(
        "Content-Type: application/json",
        "os: " + Constants.OS, "x-api-key: " + Constants.API_KEY, "host-type: "+Constants.HOST_TYPE
    )
    fun specialCourse(
        @Query("type", encoded = true) type: String? = null // ?type=employer
    ): Call<JsonArrayResponse<RolesResponse>>

    @GET("education_list")
   @Headers(
        "Content-Type: application/json",
        "os: " + Constants.OS, "x-api-key: " + Constants.API_KEY, "host-type: "+Constants.HOST_TYPE
    )
    fun educationList(
        
    ): Call<JsonArrayResponse<RolesResponse>>

    @GET("work_location")
   @Headers(
        "Content-Type: application/json",
        "os: " + Constants.OS, "x-api-key: " + Constants.API_KEY, "host-type: "+Constants.HOST_TYPE
    )
    fun location(
        
    ): Call<JsonArrayResponse<RolesResponse>>

    @GET("work_location?type=worker")
   @Headers(
        "Content-Type: application/json",
        "os: " + Constants.OS, "x-api-key: " + Constants.API_KEY, "host-type: "+Constants.HOST_TYPE
    )
    fun locationHelper(
        
    ): Call<JsonArrayResponse<RolesResponse>>

    @GET("country_list")
   @Headers(
        "Content-Type: application/json",
        "os: " + Constants.OS, "x-api-key: " + Constants.API_KEY, "host-type: "+Constants.HOST_TYPE
    )
    fun country(
        @Query("type", encoded = true) type: String? = null
    ): Call<JsonArrayResponse<RolesResponse>>

    @GET("number_counter?type=years")
   @Headers(
        "Content-Type: application/json",
        "os: " + Constants.OS, "x-api-key: " + Constants.API_KEY, "host-type: "+Constants.HOST_TYPE
    )
    fun experienceList(
        
    ): Call<JsonArrayResponse<RolesResponse>>

    @GET("skills_list")
   @Headers(
        "Content-Type: application/json",
        "os: " + Constants.OS, "x-api-key: " + Constants.API_KEY, "host-type: "+Constants.HOST_TYPE
    )
    fun skills(
        
    ): Call<JsonArrayResponse<RolesResponse>>



    @GET("cooking_list")
   @Headers(
        "Content-Type: application/json",
        "os: " + Constants.OS, "x-api-key: " + Constants.API_KEY, "host-type: "+Constants.HOST_TYPE
    )
    fun cook(
        
    ): Call<JsonArrayResponse<RolesResponse>>


    @GET("district/{path}")
   @Headers(
        "Content-Type: application/json",
        "os: " + Constants.OS, "x-api-key: " + Constants.API_KEY, "host-type: "+Constants.HOST_TYPE
    )
    fun district(
        @Path("path") countryCodeName: String?
    ): Call<JsonArrayResponse<RolesResponse>>

    @GET("district_by_location/{path}")
   @Headers(
        "Content-Type: application/json",
        "os: " + Constants.OS, "x-api-key: " + Constants.API_KEY, "host-type: "+Constants.HOST_TYPE
    )
    fun districtByLocationId(
        @Path("path") locationID: Int?
    ): Call<JsonArrayResponse<RolesResponse>>

    @GET("refresh/token")
   @Headers(
        "Content-Type: application/json",
        "os: " + Constants.OS, "x-api-key: " + Constants.API_KEY, "host-type: "+Constants.HOST_TYPE
    )
    fun refreshToken(
        @Header("Authorization") token: String?
    ): Call<JsonObjectResponse<LoginResponse>>


    @GET("day_off_list")
   @Headers(
        "Content-Type: application/json",
        "os: " + Constants.OS, "x-api-key: " + Constants.API_KEY, "host-type: "+Constants.HOST_TYPE
    )
    fun getDayOff(
        
    ): Call<JsonArrayResponse<RolesResponse>>


    @GET("preffered_interview_location_list")
   @Headers(
        "Content-Type: application/json",
        "os: " + Constants.OS, "x-api-key: " + Constants.API_KEY, "host-type: "+Constants.HOST_TYPE
    )
    fun interviewLocation(
        
    ): Call<JsonArrayResponse<RolesResponse>>


    @GET("interview_day_list")
   @Headers(
        "Content-Type: application/json",
        "os: " + Constants.OS, "x-api-key: " + Constants.API_KEY, "host-type: "+Constants.HOST_TYPE
    )
    fun interviewDay(
        
    ): Call<JsonArrayResponse<RolesResponse>>


    @POST("media_upload")
   @Headers(
        "Content-Type: application/json",
        "os: " + Constants.OS, "x-api-key: " + Constants.API_KEY, "host-type: "+Constants.HOST_TYPE
    )
    fun updateProfileImage(
        @Body requestBuilder: RequestBuilder
    ): Call<JsonObjectResponse<UserModel>>

    @POST("overseas_doc_update")
   @Headers(
        "Content-Type: application/json",
        "os: " + Constants.OS, "x-api-key: " + Constants.API_KEY, "host-type: "+Constants.HOST_TYPE
    )
    fun uploadOverseasDoc(
        @Body requestBuilder: RequestBuilder
    ): Call<JsonObjectResponse<UserModel>>

    @GET("worker_profile_details")
   @Headers(
        "Content-Type: application/json",
        "os: " + Constants.OS, "x-api-key: " + Constants.API_KEY, "host-type: "+Constants.HOST_TYPE
    )
    fun getCompleteWorkerProfile(            ): Call<JsonObjectResponse<WorkerProfileResponse>>

    @POST("complete_profile_update")
   @Headers(
        "Content-Type: application/json",
        "os: " + Constants.OS, "x-api-key: " + Constants.API_KEY, "host-type: "+Constants.HOST_TYPE
    )
    fun updateWorkerProfileInfo(
        @Body requestBuilder: ProfileRequest
    ): Call<JsonObjectResponse<LoginResponse>>


    @GET("flexible_date_list")
   @Headers(
        "Content-Type: application/json",
        "os: " + Constants.OS, "x-api-key: " + Constants.API_KEY, "host-type: "+Constants.HOST_TYPE
    )
    fun flexibleDateList(
        

    ): Call<JsonArrayResponse<RolesResponse>>



    @POST("create_job")
   @Headers(
        "Content-Type: application/json",
        "os: " + Constants.OS, "x-api-key: " + Constants.API_KEY, "host-type: "+Constants.HOST_TYPE
    )
    fun createJob(
        @Body requestBuilder: RequestBuilder
    ): Call<JsonObjectResponse<JobItem>>


    @POST("update_job/{job_id}")
   @Headers(
        "Content-Type: application/json",
        "os: " + Constants.OS, "x-api-key: " + Constants.API_KEY, "host-type: "+Constants.HOST_TYPE    )
    fun updateJob(
        @Body requestBuilder: RequestBuilder,
        @Path("job_id") jobId: Int?
    ): Call<JsonObjectResponse<JobItem>>

    @GET("gender")
   @Headers(
        "Content-Type: application/json",
        "os: " + Constants.OS, "x-api-key: " + Constants.API_KEY, "host-type: "+Constants.HOST_TYPE
    )
    fun gender(
        
    ): Call<JsonArrayResponse<RolesResponse>>

    @POST("update_job_detail/{job_id}")
   @Headers(
        "Content-Type: application/json",
        "os: " + Constants.OS, "x-api-key: " + Constants.API_KEY, "host-type: "+Constants.HOST_TYPE
    )
    fun addUpdateEmployerJob(
        @Body requestBuilder: EmployeeProfileRequest,
        @Path("job_id") jobId: Int?
    ): Call<JsonObjectResponse<JobItem>>

    @GET("accommodation_list")
   @Headers(
        "Content-Type: application/json",
        "os: " + Constants.OS, "x-api-key: " + Constants.API_KEY, "host-type: "+Constants.HOST_TYPE
    )
    fun helperAccommodation(
        
    ): Call<JsonArrayResponse<RolesResponse>>
    @GET("employer_branch_list")
   @Headers(
        "Content-Type: application/json",
        "os: " + Constants.OS, "x-api-key: " + Constants.API_KEY, "host-type: "+Constants.HOST_TYPE
    )
    fun employerBranchList(
        
    ): Call<JsonArrayResponse<RolesResponse>>

    @GET("expected_salary")
   @Headers(
        "Content-Type: application/json",
        "os: " + Constants.OS, "x-api-key: " + Constants.API_KEY, "host-type: "+Constants.HOST_TYPE
    )
    fun salaryList(
        
    ): Call<JsonArrayResponse<RolesResponse>>


    @POST("find_job_list")
   @Headers(
        "Content-Type: application/json",
        "os: " + Constants.OS, "x-api-key: " + Constants.API_KEY, "host-type: "+Constants.HOST_TYPE
    )
    fun findJobFilter(
        @Body requestBuilder: FindJobFilterRequest,
    ): Call<JsonObjectResponse<JobFilter>>

    @GET("my_job/{status}")
   @Headers(
        "Content-Type: application/json",
        "os: " + Constants.OS, "x-api-key: " + Constants.API_KEY, "host-type: "+Constants.HOST_TYPE
    )
    fun myJobs(
        @Path("status") status: Int?,
        @Query("page") page: Int?,
        @Query("limit") limit: Int?
    ): Call<JsonObjectResponse<JobFilter>>

    @GET("find_job_details/{job_id}?type=find")
   @Headers(
        "Content-Type: application/json",
        "os: " + Constants.OS, "x-api-key: " + Constants.API_KEY, "host-type: "+Constants.HOST_TYPE
    )
    fun jobDetails(
        @Path("job_id") jobId: Int?
    ): Call<JsonObjectResponse<FindJobResponseItem>>

    @GET("get_overseas_details")
    @Headers(
        "Content-Type: application/json",
        "os: " + Constants.OS, "x-api-key: " + Constants.API_KEY, "host-type: "+Constants.HOST_TYPE
    )
    fun overseasDetails(
        ): Call<JsonObjectResponse<OverseasDetailsResponse>>

    @GET("get_predeparture_details")
    @Headers(
        "Content-Type: application/json",
        "os: " + Constants.OS, "x-api-key: " + Constants.API_KEY, "host-type: "+Constants.HOST_TYPE
    )
    fun getPreDepartureDetails(
        ): Call<JsonObjectResponse<OverseasDetailsResponse>>

   @POST("manage_job")
   @Headers(
        "Content-Type: application/json",
        "os: " + Constants.OS, "x-api-key: " + Constants.API_KEY, "host-type: "+Constants.HOST_TYPE
    )
    fun manageJob(
        @Body requestBuilder: RequestBuilder
    ): Call<JsonObjectResponse<BaseResponse>>

    @POST("manage_job")
    @Headers(
        "Content-Type: application/json",
        "os: " + Constants.OS, "x-api-key: " + Constants.API_KEY, "host-type: "+Constants.HOST_TYPE
    )
    fun manageJobQRCode(
        @Body requestBuilder: RequestBuilder
    ): Call<JsonObjectResponse<InterviewDetailResponse>>

    @POST("find_job_list")
   @Headers(
        "Content-Type: application/json",
        "os: " + Constants.OS, "x-api-key: " + Constants.API_KEY, "host-type: "+Constants.HOST_TYPE
    )
    fun findJobFilterCount(
        @Body requestBuilder: FindJobFilterRequest,
    ): Call<JsonObjectResponse<UserModel>>

    @GET("appointment_list/{type}")
   @Headers(
        "Content-Type: application/json",
        "os: " + Constants.OS, "x-api-key: " + Constants.API_KEY, "host-type: "+Constants.HOST_TYPE
    )
    fun applicantsList(
        @Path("type") type: Int?,
        @Query("page") page: Int?,
        @Query("limit") limit: Int?
    ): Call<JsonObjectResponse<ApplicantsResponse>>

    @GET("notification_list")
    @Headers(
        "Content-Type: application/json",
        "os: " + Constants.OS, "x-api-key: " + Constants.API_KEY, "host-type: "+Constants.HOST_TYPE
    )
    fun notificationList(
        @Query("page") page: Int?,
        @Query("limit") limit: Int?
    ): Call<JsonObjectResponse<NotificationListModel>>

    @GET("appointment_list/{type}")
   @Headers(
        "Content-Type: application/json",
        "os: " + Constants.OS, "x-api-key: " + Constants.API_KEY, "host-type: "+Constants.HOST_TYPE
    )
    fun applicantsListForJobID(
        @Path("type") type: Int?,
        @Query("page") page: Int?,
        @Query("limit") limit: Int?,
        @Query("job_id") jobID: Int?
    ): Call<JsonObjectResponse<ApplicantsResponse>>

    @GET("worker_details/{worker_id}?type=find")
   @Headers(
        "Content-Type: application/json",
        "os: " + Constants.OS, "x-api-key: " + Constants.API_KEY, "host-type: "+Constants.HOST_TYPE
    )
    fun workerProfile(
        @Path("worker_id") workerId: Int,
    ): Call<JsonObjectResponse<WorkerProfileDetailResponse>>


    @POST("interested_worker")
    @Headers(
        "Content-Type: application/json",
        "os: " + Constants.OS, "x-api-key: " + Constants.API_KEY, "host-type: "+Constants.HOST_TYPE
    )
    fun interestProfile(
        @Body requestBuilder: RequestBuilder
    ): Call<JsonObjectResponse<MarkInterestResponse>>


    @POST("remove_appointment_job")
   @Headers(
        "Content-Type: application/json",
        "os: " + Constants.OS, "x-api-key: " + Constants.API_KEY, "host-type: "+Constants.HOST_TYPE
    )
    fun removeProfile(
        @Body requestBuilder: RequestBuilder
    ): Call<JsonObjectResponse<BaseResponse>>


    @POST("worker_list")
   @Headers(
        "Content-Type: application/json",
        "os: " + Constants.OS, "x-api-key: " + Constants.API_KEY, "host-type: "+Constants.HOST_TYPE
    )
    fun searchApplicantsList(
        @Body requestBuilder: SearchWorkerFilterRequest
    ): Call<JsonObjectResponse<ApplicantsSearchResponse>>


    @POST("upcoming_interview_count")
   @Headers(
        "Content-Type: application/json",
        "os: " + Constants.OS, "x-api-key: " + Constants.API_KEY, "host-type: "+Constants.HOST_TYPE
    )
    fun upcomingInterviewCount(
        @Body requestBuilder: RequestBuilder,
    ): Call<JsonArrayResponse<UserModel>>

    @POST("interview_list")
   @Headers(
        "Content-Type: application/json",
        "os: " + Constants.OS, "x-api-key: " + Constants.API_KEY, "host-type: "+Constants.HOST_TYPE
    )
    fun interviewList(
        @Body requestBuilder: SearchWorkerFilterRequest
    ): Call<JsonObjectResponse<UpcomingInterviewResponse>>


    @POST("time_slot")
   @Headers(
        "Content-Type: application/json",
        "os: " + Constants.OS, "x-api-key: " + Constants.API_KEY, "host-type: "+Constants.HOST_TYPE
    )
    fun slots(
        @Body requestBuilder: RequestBuilder,
    ): Call<JsonArrayResponse<InterviewSlotResponse>>

    @POST("interview_location_type_change")
   @Headers(
        "Content-Type: application/json",
        "os: " + Constants.OS, "x-api-key: " + Constants.API_KEY, "host-type: "+Constants.HOST_TYPE
    )
    fun interviewLocationChangeRequest(
        @Body requestBuilder: InterviewRequest,
    ): Call<JsonObjectResponse<InterviewRequestResponse>>

    @POST("basic_interview_details")
   @Headers(
        "Content-Type: application/json",
        "os: " + Constants.OS, "x-api-key: " + Constants.API_KEY, "host-type: "+Constants.HOST_TYPE
    )
    fun interviewRequest(
        @Body requestBuilder: InterviewRequest,
    ): Call<JsonObjectResponse<InterviewDetailResponse>>


    @POST("interview_request")
   @Headers(
        "Content-Type: application/json",
        "os: " + Constants.OS, "x-api-key: " + Constants.API_KEY, "host-type: "+Constants.HOST_TYPE
    )
    fun interviewConfirm(
        @Body requestBuilder: InterviewRequest,
    ): Call<JsonObjectResponse<InterviewConfirmRequestResponse>>

    @POST("reschedule_interview")
    @Headers(
        "Content-Type: application/json",
        "os: " + Constants.OS, "x-api-key: " + Constants.API_KEY, "host-type: "+Constants.HOST_TYPE
    )
    fun rescheduleInterview(
        @Body requestBuilder: InterviewRequest,
    ): Call<JsonObjectResponse<InterviewConfirmRequestResponse>>

    @GET("interview_date_list/{status}")
   @Headers(
        "Content-Type: application/json",
        "os: " + Constants.OS, "x-api-key: " + Constants.API_KEY, "host-type: "+Constants.HOST_TYPE
    )
    fun interviewDates(
        @Path("status") status: Int,
    ): Call<JsonObjectResponse<InterviewDateResponse>>


    @POST("interview_list")
   @Headers(
        "Content-Type: application/json",
        "os: " + Constants.OS, "x-api-key: " + Constants.API_KEY, "host-type: "+Constants.HOST_TYPE
    )
    fun interviewListEmployee(
        @Body requestBuilder: InterviewRequest,
    ): Call<JsonObjectResponse<InterviewEmployeeResponse>>


    @GET("interview_detail/{interview_id}")
   @Headers(
        "Content-Type: application/json",
        "os: " + Constants.OS, "x-api-key: " + Constants.API_KEY, "host-type: "+Constants.HOST_TYPE
    )
    fun interviewDetail(
        @Path("interview_id") interviewId: Int,
    ): Call<JsonObjectResponse<InterviewDetailResponse>>

    @POST("interview_list")
   @Headers(
        "Content-Type: application/json",
        "os: " + Constants.OS, "x-api-key: " + Constants.API_KEY, "host-type: "+Constants.HOST_TYPE
    )
    fun interviewListWorker(
        @Body requestBuilder: InterviewRequest,
    ): Call<JsonObjectResponse<InterviewWorkerResponse>>


    @POST("accept_decline_interview")
   @Headers(
        "Content-Type: application/json",
        "os: " + Constants.OS, "x-api-key: " + Constants.API_KEY, "host-type: "+Constants.HOST_TYPE
    )
    fun acceptDeclineInterview(
        @Body requestBuilder: InterviewRequest,
    ): Call<JsonObjectResponse<BaseResponse>>


    @GET("badge_count")
   @Headers(
        "Content-Type: application/json",
        "os: " + Constants.OS, "x-api-key: " + Constants.API_KEY, "host-type: "+Constants.HOST_TYPE
    )
    fun getWorkerHomeCount(
        
    ): Call<JsonObjectResponse<UserModel>>



    @GET("worker_reschedule_request")
   @Headers(
        "Content-Type: application/json",
        "os: " + Constants.OS, "x-api-key: " + Constants.API_KEY, "host-type: "+Constants.HOST_TYPE
    )
    fun rescheduleInterviewWorker(
        
    ): Call<JsonArrayResponse<InterviewDetailResponse>>


    @GET("employer_reschedule_request")
   @Headers(
        "Content-Type: application/json",
        "os: " + Constants.OS, "x-api-key: " + Constants.API_KEY, "host-type: "+Constants.HOST_TYPE
    )
    fun rescheduleInterviewEmployee(
        
    ): Call<JsonArrayResponse<InterviewDetailResponse>>

    @GET("my_active_job")
   @Headers(
        "Content-Type: application/json",
        "os: " + Constants.OS, "x-api-key: " + Constants.API_KEY, "host-type: "+Constants.HOST_TYPE
    )
    fun activeJobsEmployee(
        
    ): Call<JsonArrayResponse<FindJobResponseItem>>


    @POST("notification_toggle")
   @Headers(
        "Content-Type: application/json",
        "os: " + Constants.OS, "x-api-key: " + Constants.API_KEY, "host-type: "+Constants.HOST_TYPE
    )
    fun switchNotification(
        @Body requestBuilder: RequestBuilder
    ): Call<JsonArrayResponse<LoginResponse>>


    @POST("update_mobile")
   @Headers(
        "Content-Type: application/json",
        "os: " + Constants.OS, "x-api-key: " + Constants.API_KEY, "host-type: "+Constants.HOST_TYPE
    )
    fun updateMobile(
        @Body requestBuilder: RequestBuilder
    ): Call<JsonObjectResponse<LoginResponse>>


    @POST("store_feedback")
   @Headers(
        "Content-Type: application/json",
        "os: " + Constants.OS, "x-api-key: " + Constants.API_KEY, "host-type: "+Constants.HOST_TYPE
    )
    fun submitFeedback(
        @Body requestBuilder: RequestBuilder
    ): Call<JsonObjectResponse<BaseResponse>>


    @GET("my_job_list")
    @Headers(
        "Content-Type: application/json",
        "os: " + Constants.OS, "x-api-key: " + Constants.API_KEY, "host-type: "+Constants.HOST_TYPE
    )
    fun myJobOffer(
        /* @Path("type") type: Int?,*/
        @Query("page") page: Int?,
        @Query("limit") limit: Int?
    ): Call<JsonObjectResponse<MyJobOfferResponse>>

    @GET("my_job_list")
   @Headers(
        "Content-Type: application/json",
        "os: " + Constants.OS, "x-api-key: " + Constants.API_KEY, "host-type: "+Constants.HOST_TYPE
    )
    fun myJobOfferFilter(
        @Query("status") status: Int?
    ): Call<JsonObjectResponse<MyJobOfferResponse>>
    @POST("manage_job_offer/{job_id}")
   @Headers(
        "Content-Type: application/json",
        "os: " + Constants.OS, "x-api-key: " + Constants.API_KEY, "host-type: "+Constants.HOST_TYPE
    )
    fun manageJobOffer(
        @Body requestBuilder: RequestBuilder,
        @Path("job_id") jobId: Int?,
    ): Call<JsonObjectResponse<BaseResponse>>


    @GET("job_details/{job_id}")
   @Headers(
        "Content-Type: application/json",
        "os: " + Constants.OS, "x-api-key: " + Constants.API_KEY, "host-type: "+Constants.HOST_TYPE
    )
    fun editJobDetails(
        @Path("job_id") jobId: Int?
    ): Call<JsonObjectResponse<FindJobResponseItem>>


    @POST("update_predeparture_details")
    @Headers(
        "Content-Type: application/json",
        "os: " + Constants.OS, "x-api-key: " + Constants.API_KEY, "host-type: "+Constants.HOST_TYPE
    )
    fun updatePreDepartureDetails(
        @Body requestBuilder: PreDepartureBuilder
    ): Call<JsonObjectResponse<LoginResponse>>

    @POST("update_job_complete/{job_id}")
   @Headers(
        "Content-Type: application/json",
        "os: " + Constants.OS, "x-api-key: " + Constants.API_KEY, "host-type: "+Constants.HOST_TYPE
    )
    fun editJob(
        @Path("job_id") jobId: Int?,
        @Body requestBuilder: JobRequest
    ): Call<JsonObjectResponse<BaseResponse>>

    @POST("reactive_job")
   @Headers(
        "Content-Type: application/json",
        "os: " + Constants.OS, "x-api-key: " + Constants.API_KEY, "host-type: "+Constants.HOST_TYPE
    )
    fun reactivateJob(
        @Body requestBuilder: JobRequest
    ): Call<JsonObjectResponse<BaseResponse>>


    @POST("worker_interview_day")
   @Headers(
        "Content-Type: application/json",
        "os: " + Constants.OS, "x-api-key: " + Constants.API_KEY, "host-type: "+Constants.HOST_TYPE
    )

    fun workerInterviewDay(
        @Body requestBuilder: RequestBuilder
    ): Call<JsonArrayResponse<RolesResponse>>


    @POST("set_interview_location")
   @Headers(
        "Content-Type: application/json",
        "os: " + Constants.OS, "x-api-key: " + Constants.API_KEY, "host-type: "+Constants.HOST_TYPE
    )
    fun changeOfficeLocation(
        @Body requestBuilder: RequestBuilder
    ): Call<JsonObjectResponse<BaseResponse>>


    @POST("set_account_manager")
   @Headers(
        "Content-Type: application/json",
        "os: " + Constants.OS, "x-api-key: " + Constants.API_KEY, "host-type: "+Constants.HOST_TYPE
    )
    fun setAccountManager(
        @Body requestBuilder: RequestBuilder
    ): Call<JsonObjectResponse<AccountManagerResponse>>

    @POST("set_account_manager")
   @Headers(
        "Content-Type: application/json",
        "os: " + Constants.OS, "x-api-key: " + Constants.API_KEY, "host-type: "+Constants.HOST_TYPE
    )
    fun changeManager(
        @Body requestBuilder: RequestBuilder
    ): Call<JsonObjectResponse<BaseResponse>>


    @GET("set_profile_status")
    @Headers(
        "Content-Type: application/json",
        "os: " + Constants.OS,
        "x-api-key: " + Constants.API_KEY,
        "host-type: " + Constants.HOST_TYPE
    )
    fun changeProfileStatus(
        @Query("job_status") jobStatus: Int
    ): Call<JsonObjectResponse<WorkerStatusInfo>>

    @POST("update_email")
   @Headers(
        "Content-Type: application/json",
        "os: " + Constants.OS, "x-api-key: " + Constants.API_KEY, "host-type: "+Constants.HOST_TYPE
    )
    fun updateEmail(
        @Body requestBuilder: RequestBuilder
    ): Call<JsonObjectResponse<LoginResponse>>


    @POST("update_device_token")
    @Headers(
        "Content-Type: application/json",
        "os: " + Constants.OS, "x-api-key: " + Constants.API_KEY, "host-type: "+Constants.HOST_TYPE
    )
    fun updateFCMToken(
        @Body requestBuilder: RequestBuilder
    ): Call<JsonObjectResponse<BaseResponse>>

    // Chat endpoints target CHAT_URL (a different host than the Retrofit baseUrl), so the full URL
    // is passed via @Url (same pattern as uploadImageOnAmazon) instead of concatenating the host
    // into the annotation. Call sites build it from Constants.CHAT_URL + Constants.CHAT_PATH_* (AN-22).
    @POST
    @Headers(
        "Content-Type: application/json",
        "os:" + Constants.OS, "x-api-key: " + Constants.API_KEY, "host-type: "+Constants.HOST_TYPE
    )
    fun messageList(
        @Url url: String,
        @Body requestBuilder: RequestBuilder
    ): Call<JsonObjectResponse<MessageListModel>>

    @POST
    @Headers(
        "Content-Type: application/json",
        "os:" + Constants.OS, "x-api-key: " + Constants.API_KEY, "host-type: "+Constants.HOST_TYPE
    )
    fun unreadChats(
        @Url url: String,
        @Body requestBuilder: RequestBuilder
    ): Call<JsonObjectResponse<LoginResponse>>


    @POST
    @Headers(
        "Content-Type: application/json",
        "os:" + Constants.OS, "x-api-key: " + Constants.API_KEY , "host-type: "+Constants.HOST_TYPE
    )
    fun fetchAllConversations(
        @Url url: String,
        @Body requestBuilder: RequestBuilder  ): Call<JsonArrayResponse<ConversationListResponse>>

    @POST
    @Headers(
        "Content-Type: application/json",
        "os:" + Constants.OS, "x-api-key: " + Constants.API_KEY, "host-type: "+Constants.HOST_TYPE
    )
    fun createConversation(
        @Url url: String,
        @Body requestBuilder: RequestBuilder  ): Call<JsonObjectResponse<ConversationListResponse>>

    @GET("job_location")
    @Headers(
        "Content-Type: application/json",
        "os: " + Constants.OS, "x-api-key: " + Constants.API_KEY, "host-type: "+Constants.HOST_TYPE
    )
    fun jobLocation(
        
    ): Call<JsonArrayResponse<RolesResponse>>


    @POST("job_view_increase")
   @Headers(
        "Content-Type: application/json",
        "os: " + Constants.OS, "x-api-key: " + Constants.API_KEY, "host-type: "+Constants.HOST_TYPE
    )
    fun jobViewIncrease(
        @Body requestBuilder: RequestBuilder
    ): Call<JsonObjectResponse<BaseResponse>>

    @GET("suggested_job")
   @Headers(
        "Content-Type: application/json",
        "os: " + Constants.OS, "x-api-key: " + Constants.API_KEY, "host-type: "+Constants.HOST_TYPE
    )
    fun suggestedJobs(
        @Query("page") page: Int?,
      @Query("limit") limit: Int?
   ): Call<JsonObjectResponse<SuggestedJobResponse>>
    @POST
   @Headers(
        "Content-Type: application/json",
        "os: " + Constants.OS, "x-api-key: " + Constants.API_KEY, "host-type: "+Constants.HOST_TYPE
    )
    fun customerFeedback(
        @Url url: String,
        @Body requestBuilder: RequestBuilder
    ): Call<JsonObjectResponse<BaseResponse>>

    @POST("uninterested_worker")
  @Headers(
        "Content-Type: application/json",
        "os: " + Constants.OS, "x-api-key: " + Constants.API_KEY, "host-type: "+Constants.HOST_TYPE
  )
   fun unInterestProfile(
       @Body requestBuilder: RequestBuilder
    ): Call<JsonObjectResponse<BaseResponse>>

    @POST("get-decoded-hashids")
    @Headers(
        "Content-Type: application/json",
        "os: " + Constants.OS, "x-api-key: " + Constants.API_KEY, "host-type: "+Constants.HOST_TYPE
    )
    fun getDecodedHashIds(
        @Body requestBuilder: DecodeProfileRequest
    ): Call<JsonObjectResponse<ApplicantsItem>>



    @GET("suggested_worker")
   @Headers(
        "Content-Type: application/json",
        "os: " + Constants.OS, "x-api-key: " + Constants.API_KEY, "host-type: "+Constants.HOST_TYPE
    )
    fun suggestedWorker(
        @Query("page") page: Int?,
        @Query("limit") limit: Int?
   ): Call<JsonObjectResponse<SuggestedWorkerResponse>>

    @GET("worker_status_info")
   @Headers(
        "Content-Type: application/json",
        "os: " + Constants.OS, "x-api-key: " + Constants.API_KEY, "host-type: "+Constants.HOST_TYPE
    )
    fun workerStatus(
       
    ): Call<JsonObjectResponse<WorkerStatusResponse>>

    @GET("get_restricted_Key")
   @Headers(
        "Content-Type: application/json",
        "os: " + Constants.OS, "x-api-key: " + Constants.API_KEY, "host-type: "+Constants.HOST_TYPE
    )
    fun restricted(
        
    ): Call<JsonArrayResponse<RolesResponse>>


    @GET("employer_status")
   @Headers(
        "Content-Type: application/json",
        "os: " + Constants.OS, "x-api-key: " + Constants.API_KEY, "host-type: "+Constants.HOST_TYPE
    )
    fun employeeStatus(
        
    ): Call<JsonObjectResponse<EmployeeStatusResponse>>

    @POST("get_salary_info")
   @Headers(
        "Content-Type: application/json",
        "os: " + Constants.OS, "x-api-key: " + Constants.API_KEY, "host-type: "+Constants.HOST_TYPE    )
    fun getSalaryInfo(
        @Body requestBuilder: RequestBuilder
    ): Call<JsonObjectResponse<SalaryResponse>>

    @POST("update_employer_profile")
   @Headers(
        "Content-Type: application/json",
        "os: " + Constants.OS, "x-api-key: " + Constants.API_KEY, "host-type: "+Constants.HOST_TYPE
    )
    fun updateName(
        @Body requestBuilder: RequestBuilder
    ): Call<JsonObjectResponse<BaseResponse>>

    @POST("update_worker_profile")
    @Headers(
        "Content-Type: application/json",
        "os: " + Constants.OS, "x-api-key: " + Constants.API_KEY, "host-type: "+Constants.HOST_TYPE
    )
    fun updateNameForWorker(
        @Body requestBuilder: RequestBuilder
    ): Call<JsonObjectResponse<BaseResponse>>

    @POST("manage_worker_address")
   @Headers(
        "Content-Type: application/json",
        "os: " + Constants.OS, "x-api-key: " + Constants.API_KEY, "host-type: "+Constants.HOST_TYPE
    )
    fun updateWorkerAddress(
        @Body requestBuilder: RequestBuilder
   ): Call<JsonObjectResponse<AddressResponse>>

    @POST("manage_employer_address")
   @Headers(
        "Content-Type: application/json",
        "os: " + Constants.OS, "x-api-key: " + Constants.API_KEY, "host-type: "+Constants.HOST_TYPE
    )
    fun updateEmployerAddress(
        @Body requestBuilder: RequestBuilder
    ): Call<JsonObjectResponse<AddressResponse>>

    @GET("get_worker_address")
   @Headers(
        "Content-Type: application/json",
        "os: " + Constants.OS, "x-api-key: " + Constants.API_KEY, "host-type: "+Constants.HOST_TYPE
    )
    fun getWorkerAddress(
        
    ): Call<JsonObjectResponse<AddressResponse>>

    @GET("get_employer_address")
   @Headers(
        "Content-Type: application/json",
        "os: " + Constants.OS, "x-api-key: " + Constants.API_KEY, "host-type: "+Constants.HOST_TYPE
    )
    fun getEmployeeAddress(): Call<JsonObjectResponse<AddressResponse>>
    @POST("delete_employer_address")
    @Headers(
        "Content-Type: application/json",
        "os: " + Constants.OS, "x-api-key: " + Constants.API_KEY, "host-type: "+Constants.HOST_TYPE
    )
    fun deleteAddressEmployer(
        @Body requestBuilder: RequestBuilder
    ): Call<JsonObjectResponse<AddressResponse>>

    @POST("mark_as_read_interview")
    @Headers(
        "Content-Type: application/json",
        "os: " + Constants.OS, "x-api-key: " + Constants.API_KEY, "host-type: "+Constants.HOST_TYPE
    )
    fun markAsReadInterview(
        @Body requestBuilder: RequestBuilder
    ): Call<JsonObjectResponse<BaseResponse>>

    @POST("update_interview_location")
   @Headers(
        "Content-Type: application/json",
        "os: " + Constants.OS, "x-api-key: " + Constants.API_KEY, "host-type: "+Constants.HOST_TYPE
    )
    fun updateInterviewLocation(
        @Body requestBuilder: RequestBuilder
    ): Call<JsonObjectResponse<BaseResponse>>


/* @POST("remove_social_account")
   @Headers(
        "Content-Type: application/json",
        "os: " + Constants.OS, "x-api-key: " + Constants.API_KEY, "host-type: "+Constants.HOST_TYPE
    )
    fun removeSocialAccount(
        @Body model: RequestBuilder
    ): Call<JsonObjectResponse<BaseResponse>>*/

    @POST("notification_mark_as_read")
    @Headers(
        "Content-Type: application/json",
        "os: " + Constants.OS, "x-api-key: " + Constants.API_KEY, "host-type: "+Constants.HOST_TYPE
    )
    fun notificationMarkAsRead(
        @Body requestBuilder: RequestBuilder
    ): Call<JsonObjectResponse<BaseResponse>>

    @POST("save_overseas_worker_other_details")
   @Headers(
        "Content-Type: application/json",
        "os: " + Constants.OS, "x-api-key: " + Constants.API_KEY, "host-type: "+Constants.HOST_TYPE
    )
    fun saveOverseasWorkerOtherDetails(@Body requestBuilder: RequestBuilder): Call<JsonObjectResponse<LoginResponse>>


    @POST("change_location_update")
   @Headers(
        "Content-Type: application/json",
        "os: " + Constants.OS, "x-api-key: " + Constants.API_KEY, "host-type: "+Constants.HOST_TYPE
    )
    fun locationUpdate(@Body requestBuilder: RequestBuilder): Call<JsonObjectResponse<BaseResponse>>


    @GET("language-list")
    @Headers(
        "Content-Type: application/json",
        "os: " + Constants.OS, "x-api-key: " + Constants.API_KEY, "host-type: "+Constants.HOST_TYPE
    )
    fun getLanguageList(
        @Query("type", encoded = true) type: String? = null // ?type=employer
    ): Call<JsonArrayResponse<RolesResponse>>

    @POST("set_profile_status_to_holiday")
    @Headers(
        "Content-Type: application/json",
        "os: " + Constants.OS, "x-api-key: " + Constants.API_KEY, "host-type: "+Constants.HOST_TYPE
    )
    fun setProfileStatusToHoliday(
        @Body requestBuilder: RequestBuilder
    ): Call<JsonObjectResponse<LoginResponse>>

    @POST("set_profile_status_holiday_to_available")
    @Headers(
        "Content-Type: application/json",
        "os: " + Constants.OS, "x-api-key: " + Constants.API_KEY, "host-type: "+Constants.HOST_TYPE
    )
    fun setProfileStatusToHolidayToAvailable(
        @Body requestBuilder: RequestBuilder
    ): Call<JsonObjectResponse<LoginResponse>>

    @POST("date_slot")
    @Headers(
        "Content-Type: application/json",
        "os: " + Constants.OS, "x-api-key: " + Constants.API_KEY, "host-type: "+Constants.HOST_TYPE
    )
    fun getHolidaysForInterviewCalendar(
        @Body requestBuilder: RequestBuilder
    ): Call<JsonObjectResponse<InterviewDetailResponse>>

    @POST("get-relationship-details")
    @Headers(
        "Content-Type: application/json",
        "os: " + Constants.OS, "x-api-key: " + Constants.API_KEY, "host-type: "+Constants.HOST_TYPE
    )
    fun getRelationshipDetails(
        @Body requestBuilder: RequestBuilder
    ): Call<JsonObjectResponse<LoginResponse>>


    @POST("shift_experience")
    @Headers(
        "Content-Type: application/json",
        "os: " + Constants.OS, "x-api-key: " + Constants.API_KEY, "host-type: "+Constants.HOST_TYPE
    )
    fun shiftExperience(
        @Body requestBuilder: ExperienceItem
    ): Call<JsonObjectResponse<LoginResponse>>


    @POST("branch_check_in")
    @Headers(
        "Content-Type: application/json",
        "os: " + Constants.OS, "x-api-key: " + Constants.API_KEY, "host-type: "+Constants.HOST_TYPE
    )
    fun postCheckIn(
        @Body requestBuilder: RequestBuilder
    ): Call<JsonObjectResponse<CheckInResponse>>

    @POST("branch_check_out")
    @Headers(
        "Content-Type: application/json",
        "os: " + Constants.OS, "x-api-key: " + Constants.API_KEY, "host-type: "+Constants.HOST_TYPE
    )
    fun postCheckOut(
        @Body requestBuilder: RequestBuilder
    ): Call<JsonObjectResponse<CheckInResponse>>


    @POST("branch_check_in_confirm")
    @Headers(
        "Content-Type: application/json",
        "os: " + Constants.OS, "x-api-key: " + Constants.API_KEY, "host-type: "+Constants.HOST_TYPE
    )
    fun postCheckInConfirm(
        @Body requestBuilder: RequestBuilder
    ): Call<JsonObjectResponse<CheckInResponse>>

    @GET("get_checkin_info")
    @Headers(
        "Content-Type: application/json",
        "os: " + Constants.OS, "x-api-key: " + Constants.API_KEY, "host-type: "+Constants.HOST_TYPE
    )
    fun getCheckInInfo(
        ): Call<JsonObjectResponse<CheckInResponse>>

}




