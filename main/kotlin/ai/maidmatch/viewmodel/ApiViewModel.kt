package ai.maidmatch.viewmodel

import ai.maidmatch.api.ApiCallback
import ai.maidmatch.api.ApiService
import ai.maidmatch.api.request.DecodeProfileRequest
import ai.maidmatch.api.request.EmployeeProfileRequest
import ai.maidmatch.api.request.ExperienceRequest
import ai.maidmatch.api.request.FindJobFilterRequest
import ai.maidmatch.api.request.InterviewRequest
import ai.maidmatch.api.request.JobRequest
import ai.maidmatch.api.request.ProfileRequest
import ai.maidmatch.api.request.ProfileRequest.ExperienceIdRequest
import ai.maidmatch.api.request.RequestBuilder
import ai.maidmatch.api.request.SearchWorkerFilterRequest
import ai.maidmatch.api.response.BaseResponse
import ai.maidmatch.api.response.EmployeeStatusResponse
import ai.maidmatch.api.response.InternalStatus
import ai.maidmatch.api.response.InterviewConfirmRequestResponse
import ai.maidmatch.api.response.JsonArrayResponse
import ai.maidmatch.api.response.JsonObjectResponse
import ai.maidmatch.api.response.Resource
import ai.maidmatch.api.response.ResourceWithData
import ai.maidmatch.data.local.ProfileCacheStore
import ai.maidmatch.models.AccountManagerResponse
import ai.maidmatch.models.ApplicantsItem
import ai.maidmatch.models.ApplicantsResponse
import ai.maidmatch.models.ApplicantsSearchResponse
import ai.maidmatch.models.CheckInResponse
import ai.maidmatch.models.ConversationListResponse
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
import ai.maidmatch.models.MyExtraData
import ai.maidmatch.models.MyJobOfferResponse
import ai.maidmatch.models.NotificationListModel
import ai.maidmatch.models.NotificationListResponse
import ai.maidmatch.models.OverseasDetailsResponse
import ai.maidmatch.models.RolesResponse
import ai.maidmatch.models.SalaryResponse
import ai.maidmatch.models.SuggestedJobResponse
import ai.maidmatch.models.SuggestedWorkerResponse
import ai.maidmatch.models.UpcomingInterviewResponse
import ai.maidmatch.models.UserModel
import ai.maidmatch.models.WorkerItems
import ai.maidmatch.models.WorkerProfileDetailResponse
import ai.maidmatch.models.WorkerProfileResponse
import ai.maidmatch.models.WorkerStatusInfo
import ai.maidmatch.models.WorkerStatusResponse
import ai.maidmatch.`object`.Constants
import ai.maidmatch.`object`.DataStoreUtils
import ai.maidmatch.data.paging.FindJobPagingSource
import ai.maidmatch.data.paging.MyJobsPagingSource
import ai.maidmatch.data.paging.CandidatesPagingSource
import ai.maidmatch.data.paging.ApplicantsPagingSource
import ai.maidmatch.data.paging.InterviewEmployerPagingSource
import ai.maidmatch.data.paging.InterviewWorkerPagingSource
import ai.maidmatch.data.paging.NotificationsPagingSource
import ai.maidmatch.utils.Utils
import androidx.paging.Pager
import androidx.paging.PagingConfig
import androidx.paging.PagingData
import androidx.paging.cachedIn
import kotlinx.coroutines.flow.Flow
import android.app.Activity
import android.app.Application
import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import okhttp3.Headers
import okhttp3.RequestBody
import retrofit2.Call
import retrofit2.Callback
import retrofit2.Response
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject


@HiltViewModel
class ApiViewModel @Inject constructor(
    application: Application,
    apiService: ApiService,
) : BaseViewModel(application, apiService) {

    var uploadImageOnAmazonObserver = MutableLiveData<ResourceWithData<Response<Void>>>()

    fun uploadImageOnAmazonApi(
        url: String,
        file: RequestBody,
        showProgress: Boolean,
        extraData: MyExtraData
    ) {
        if (Utils.isNetworkAvailable(getApplication())) {
            hideKeyBoard.value = ""
            loading.value = showProgress

            apiService.uploadImageOnAmazon(url, file)
                .enqueue(object : Callback<Void> {
                    override fun onResponse(
                        call: Call<Void>,
                        response: Response<Void>
                    ) {
                        loading.value = false
                        uploadImageOnAmazonObserver.value =
                            ResourceWithData(response.code(), response, "", extraData)
                        extraData.fileUploadInterface?.onFileUploadSuccess(
                            ResourceWithData(
                                response.code(),
                                response,
                                "",
                                extraData
                            )
                        )

                    }

                    override fun onFailure(
                        call: Call<Void>,
                        t: Throwable
                    ) {
                        onFail(t.toString())
                    }
                })
        }
    }

    fun getProfileData(myActivity: Activity?): LiveData<Resource<JsonObjectResponse<LoginResponse>>> {
        return apiCall(
        apiService.getWorkerProfile()
        )
    }

    fun getEmployerProfileData(myActivity: Activity?): LiveData<Resource<JsonObjectResponse<LoginResponse>>> {
        return apiCall(
        apiService. getJobOfferInDraft()
        )
    }

    fun deleteExperience(
        builder: ExperienceIdRequest, myActivity: Activity
    ): LiveData<Resource<JsonObjectResponse<LoginResponse>>> {
        return apiCall(
        apiService.deleteExperience(builder
        )
        )
    }

    fun updateProfile(
        builder: ProfileRequest, myActivity: Activity
    ): LiveData<Resource<JsonObjectResponse<LoginResponse>>> {
        return apiCall(
        apiService.updateProfileInfo(builder
        )
        )
    }

    fun updateWorkExperience(
        request: ExperienceRequest, myActivity: Activity
    ): LiveData<Resource<JsonObjectResponse<LoginResponse>>> {
        return apiCall(
        apiService.updateWorkExperience(request
        )
        )
    }

    fun getSkillList(myActivity: Activity?): LiveData<Resource<JsonArrayResponse<RolesResponse>>> {
        // Offline-first reference data (AN-15): served from cache when offline, refreshed online.
        return apiCallCached(
            cacheKey = "lookup:skills",
            serializer = JsonArrayResponse.serializer(RolesResponse.serializer()),
            cacheEnabled = true,
            call = apiService.skills(),
        )
    }

    fun getCook(myActivity: Activity?): LiveData<Resource<JsonArrayResponse<RolesResponse>>> {
        return apiCallCached(
            cacheKey = "lookup:cook",
            serializer = JsonArrayResponse.serializer(RolesResponse.serializer()),
            cacheEnabled = true,
            call = apiService.cook(),
        )
    }


    fun getSignedURL(
        requestBuilder: RequestBuilder,
        myActivity: Activity?
    ): LiveData<Resource<JsonObjectResponse<UserModel>>> {
        return apiCall(
        apiService.imageURL(requestBuilder
        )
        )
    }

    fun mediaUpload(
        requestBuilder: RequestBuilder,
        myActivity: Activity?, isProfilePhoto: Boolean
    ): LiveData<Resource<JsonObjectResponse<UserModel>>> {
        val liveData = MutableLiveData<Resource<JsonObjectResponse<UserModel>>>()
        liveData.value = Resource(internalStatus = InternalStatus.LOADING)
if(isProfilePhoto) {

    apiService.updateProfileImage(requestBuilder
    ).enqueue(object : ApiCallback<JsonObjectResponse<UserModel>>() {
        override fun handleResponseData(
            data: JsonObjectResponse<UserModel>?,
            statusCode: Int,
            headers: Headers?
        ) {
            liveData.value = Resource(
                internalStatus = InternalStatus.SUCCESS,
                statusCode,
                data!!,
                headers = headers
            )
        }

        override fun handleException(
            ex: Exception,
            statusCode: Int,
            headers: Headers?,
            message: String
        ) {
            liveData.value =
                Resource(
                    internalStatus = InternalStatus.ERROR,
                    statusCode = statusCode,
                    exception = ex,
                    headers = headers,
                    errorMessage = message
                )
        }

    })
}else{
    apiService.uploadOverseasDoc(requestBuilder
    ).enqueue(object : ApiCallback<JsonObjectResponse<UserModel>>() {
        override fun handleResponseData(
            data: JsonObjectResponse<UserModel>?,
            statusCode: Int,
            headers: Headers?
        ) {
            liveData.value = Resource(
                internalStatus = InternalStatus.SUCCESS,
                statusCode,
                data!!,
                headers = headers
            )
        }

        override fun handleException(
            ex: Exception,
            statusCode: Int,
            headers: Headers?,
            message: String
        ) {
            liveData.value =
                Resource(
                    internalStatus = InternalStatus.ERROR,
                    statusCode = statusCode,
                    exception = ex,
                    headers = headers,
                    errorMessage = message
                )
        }

    })
}
        return liveData
    }


    /**
     * Offline-first worker profile (AN-15). Emits the Room-cached profile first (if any) so the
     * screen renders without connectivity, then refreshes from the network: on success the screen
     * updates and the cache is rewritten; on failure the cached profile is kept on screen and the
     * error is only surfaced when there was nothing cached to fall back on.
     */
    fun getWorkerProfileData(myActivity: Activity?): LiveData<Resource<JsonObjectResponse<WorkerProfileResponse>>> {
        val liveData = MutableLiveData<Resource<JsonObjectResponse<WorkerProfileResponse>>>()
        liveData.value = Resource(internalStatus = InternalStatus.LOADING)

        val context = getApplication<Application>()
        val userId = DataStoreUtils.getIntDataFromPreferences(Constants.PREFERENCE_KEY_USER_ID, context)
        val cacheStore = ProfileCacheStore.getInstance(context)

        // 1) Serve the cached profile (offline-first) unless the network already won the race.
        viewModelScope.launch {
            val cached = withContext(Dispatchers.IO) { cacheStore.read(userId) }
            if (cached != null && liveData.value?.internalStatus != InternalStatus.SUCCESS) {
                liveData.value = Resource(
                    internalStatus = InternalStatus.SUCCESS,
                    statusCode = 200,
                    data = JsonObjectResponse<WorkerProfileResponse>().apply {
                        status = true
                        dataObject = cached
                    }
                )
            }
        }

        // 2) Refresh from the network; update the cache on success.
        apiService.getCompleteWorkerProfile()
            .enqueue(object : ApiCallback<JsonObjectResponse<WorkerProfileResponse>>() {
                override fun handleResponseData(
                    data: JsonObjectResponse<WorkerProfileResponse>?,
                    statusCode: Int,
                    headers: Headers?,
                ) {
                    liveData.value = Resource(
                        internalStatus = InternalStatus.SUCCESS,
                        statusCode = statusCode,
                        data = data!!,
                        headers = headers,
                    )
                    data.dataObject?.let { profile ->
                        viewModelScope.launch(Dispatchers.IO) { cacheStore.write(userId, profile) }
                    }
                }

                override fun handleException(
                    ex: Exception,
                    statusCode: Int,
                    headers: Headers?,
                    message: String,
                ) {
                    // Keep the cached profile visible if we already served it; only surface the
                    // error when there was no cache to fall back on.
                    if (liveData.value?.internalStatus != InternalStatus.SUCCESS) {
                        liveData.value = Resource(
                            internalStatus = InternalStatus.ERROR,
                            statusCode = statusCode,
                            exception = ex,
                            headers = headers,
                            errorMessage = message,
                        )
                    }
                }
            })
        return liveData
    }


    fun flexibleDateList(myActivity: Activity?): LiveData<Resource<JsonArrayResponse<RolesResponse>>> {
        return apiCallCached(
            cacheKey = "lookup:flexible_date",
            serializer = JsonArrayResponse.serializer(RolesResponse.serializer()),
            cacheEnabled = true,
            call = apiService.flexibleDateList(),
        )
    }


    fun updateWorkerProfile(
        builder: ProfileRequest, myActivity: Activity
    ): LiveData<Resource<JsonObjectResponse<LoginResponse>>> {
        return apiCall(
        apiService.updateWorkerProfileInfo(builder
        )
        )
    }


    fun createJob(
        asap: Boolean, startDate: String, flexibleStartDate: Int, myActivity: Activity
    ): LiveData<Resource<JsonObjectResponse<JobItem>>> {
        val liveData = MutableLiveData<Resource<JsonObjectResponse<JobItem>>>()
        liveData.value = Resource(internalStatus = InternalStatus.LOADING)
        val builder = RequestBuilder()
        if(asap)
            builder.asap = 1
        else
            builder.asap = 0
        builder.startDate = startDate
        builder.flexibleStartDate = flexibleStartDate
        apiService.createJob(builder
        ).enqueue(object : ApiCallback<JsonObjectResponse<JobItem>>() {
            override fun handleResponseData(
                data: JsonObjectResponse<JobItem>?,
                statusCode: Int,
                headers: Headers?
            ) {
                liveData.value = Resource(
                    internalStatus = InternalStatus.SUCCESS,
                    statusCode,
                    data!!,
                    headers = headers
                )
            }

            override fun handleException(
                ex: Exception,
                statusCode: Int,
                headers: Headers?,
                message: String
            ) {
                liveData.value =
                    Resource(
                        internalStatus = InternalStatus.ERROR,
                        statusCode = statusCode,
                        exception = ex,
                        headers = headers,
                        errorMessage = message
                    )
            }

        })
        return liveData
    }

    fun updateJob(
        asap: Boolean, startDate: String, flexibleStartDate: Int, myActivity: Activity, jobId: Int
    ): LiveData<Resource<JsonObjectResponse<JobItem>>> {
        val liveData = MutableLiveData<Resource<JsonObjectResponse<JobItem>>>()
        liveData.value = Resource(internalStatus = InternalStatus.LOADING)
        val builder = RequestBuilder()
        if(asap)
            builder.asap = 1
        else
            builder.asap = 0
        builder.startDate = startDate
        builder.flexibleStartDate = flexibleStartDate
        apiService.updateJob(builder, jobId
        ).enqueue(object : ApiCallback<JsonObjectResponse<JobItem>>() {
            override fun handleResponseData(
                data: JsonObjectResponse<JobItem>?,
                statusCode: Int,
                headers: Headers?
            ) {
                liveData.value = Resource(
                    internalStatus = InternalStatus.SUCCESS,
                    statusCode,
                    data!!,
                    headers = headers
                )
            }

            override fun handleException(
                ex: Exception,
                statusCode: Int,
                headers: Headers?,
                message: String
            ) {
                liveData.value =
                    Resource(
                        internalStatus = InternalStatus.ERROR,
                        statusCode = statusCode,
                        exception = ex,
                        headers = headers,
                        errorMessage = message
                    )
            }

        })
        return liveData
    }

    fun gender(myActivity: Activity?): LiveData<Resource<JsonArrayResponse<RolesResponse>>> {
        return apiCallCached(
            cacheKey = "lookup:gender",
            serializer = JsonArrayResponse.serializer(RolesResponse.serializer()),
            cacheEnabled = true,
            call = apiService.gender(),
        )
    }

    fun addUpdateEmployerJob(
        builder: EmployeeProfileRequest, myActivity: Activity, jobId: Int
    ): LiveData<Resource<JsonObjectResponse<JobItem>>> {
        return apiCall(
        apiService.addUpdateEmployerJob(builder, jobId
        )
        )
    }

    fun helperAccommodation(
        myActivity: Activity?
    ): LiveData<Resource<JsonArrayResponse<RolesResponse>>> {
        return apiCallCached(
            cacheKey = "lookup:helper_accommodation",
            serializer = JsonArrayResponse.serializer(RolesResponse.serializer()),
            cacheEnabled = true,
            call = apiService.helperAccommodation(),
        )
    }


    fun findJobList(
        myActivity: Activity?, request: FindJobFilterRequest
    ): LiveData<Resource<JsonObjectResponse<JobFilter>>> {
        // Offline-first: cache the first page of find-jobs so the list renders offline (AN-15).
        // The shimmer shows only on a cold start (no cache) — see apiCallCached, which emits LOADING
        // only on a cache miss and serves cached data instantly (no shimmer) on a warm start.
        return apiCallCached(
            cacheKey = "find_jobs",
            serializer = JsonObjectResponse.serializer(JobFilter.serializer()),
            cacheEnabled = (request.page ?: 1) == 1,
            call = apiService.findJobFilter(request),
        )
    }

    // Find-jobs total reported by the most recent page load, so the screen can show its "N jobs"
    // count (Paging 3 doesn't expose a total).
    private val _findJobsTotal = MutableLiveData<Int>()
    val findJobsTotal: LiveData<Int> = _findJobsTotal

    /**
     * Find-jobs list as a Paging 3 stream (AN-19), replacing the manual page-index + scroll-listener
     * paging. A new [request] (e.g. after a filter change) needs a fresh call so the new
     * [FindJobPagingSource] is built.
     */
    fun findJobsPaged(request: FindJobFilterRequest): Flow<PagingData<FindJobResponseItem>> =
        Pager(
            config = PagingConfig(
                pageSize = Constants.PAGE,
                initialLoadSize = Constants.PAGE,
                enablePlaceholders = false,
            ),
        ) {
            FindJobPagingSource(apiService, request, Constants.PAGE) { total ->
                _findJobsTotal.postValue(total)
            }
        }.flow.cachedIn(viewModelScope)


    fun myJobList(
        myActivity: Activity?, status: Int, page: Int, limit: Int
    ): LiveData<Resource<JsonObjectResponse<JobFilter>>> {
        return apiCall(
        apiService.myJobs(status, page, limit
        )
        )
    }

    // "My Jobs" total reported by the most recent page load (Paging has no total) — AN-19.
    private val _myJobsTotal = MutableLiveData<Int>()
    val myJobsTotal: LiveData<Int> = _myJobsTotal

    /** "My Jobs" (Invited=1 / Applied=2) as a Paging 3 stream (AN-19). */
    fun myJobsPaged(status: Int): Flow<PagingData<FindJobResponseItem>> =
        Pager(
            config = PagingConfig(
                pageSize = Constants.PAGE,
                initialLoadSize = Constants.PAGE,
                enablePlaceholders = false,
            ),
        ) {
            MyJobsPagingSource(apiService, status, Constants.PAGE) { total ->
                _myJobsTotal.postValue(total)
            }
        }.flow.cachedIn(viewModelScope)


    fun getJobDetails(
        myActivity: Activity?,
        jobId: Int
    ): LiveData<Resource<JsonObjectResponse<FindJobResponseItem>>> {
        return apiCall(
        apiService.jobDetails(jobId
        )
        )
    }
    fun manageJobQRCode(
        myActivity: Activity?,
        request: RequestBuilder
    ): LiveData<Resource<JsonObjectResponse<InterviewDetailResponse>>> {
        return apiCall(
        apiService.manageJobQRCode(request
        )
        )
    }

    fun manageJob(
        myActivity: Activity?,
        request: RequestBuilder
    ): LiveData<Resource<JsonObjectResponse<BaseResponse>>> {
        return apiCall(
        apiService.manageJob(request
        )
        )
    }

    fun findJobCount(
        myActivity: Activity?, request: FindJobFilterRequest
    ): LiveData<Resource<JsonObjectResponse<UserModel>>> {
        return apiCall(
        apiService.findJobFilterCount(request)
        )
    }


        fun applicantsList(
        myActivity: Activity?, type: Int, page: Int, limit: Int, jobId: Int
    ): LiveData<Resource<JsonObjectResponse<ApplicantsResponse>>> {
        // Offline-first: cache the first page per applicants tab (AN-15). Keyed by type, plus jobId
        // for the per-job variant so the two endpoints never share a cache row.
        val serializer = JsonObjectResponse.serializer(ApplicantsResponse.serializer())
        return if (jobId != 0) {
            apiCallCached(
                cacheKey = "applicants:job:$jobId:type:$type",
                serializer = serializer,
                cacheEnabled = page == 1,
                call = apiService.applicantsListForJobID(type, page, limit, jobId),
            )
        } else {
            apiCallCached(
                cacheKey = "applicants:type:$type",
                serializer = serializer,
                cacheEnabled = page == 1,
                call = apiService.applicantsList(type, page, limit),
            )
        }
    }

    // Applicants total + job-offer filter chips reported by the most recent page load (Paging has no
    // total, and the list endpoint also carries the chips) — AN-19.
    private val _applicantsTotal = MutableLiveData<Int>()
    val applicantsTotal: LiveData<Int> = _applicantsTotal
    private val _applicantsJobIds = MutableLiveData<List<RolesResponse>>()
    val applicantsJobIds: LiveData<List<RolesResponse>> = _applicantsJobIds

    /** Employer Applicants (Matched type 1 / Applied type 2, optional jobId) as a Paging 3 stream. */
    fun applicantsPaged(type: Int, jobId: Int): Flow<PagingData<ApplicantsItem>> =
        Pager(
            config = PagingConfig(
                pageSize = Constants.PAGE,
                initialLoadSize = Constants.PAGE,
                enablePlaceholders = false,
            ),
        ) {
            ApplicantsPagingSource(apiService, type, jobId, Constants.PAGE) { total, jobIds ->
                _applicantsTotal.postValue(total)
                if (jobIds != null) _applicantsJobIds.postValue(jobIds)
            }
        }.flow.cachedIn(viewModelScope)

    fun notificationList(
        myActivity: Activity?, page: Int, limit: Int
    ): LiveData<Resource<JsonObjectResponse<NotificationListModel>>> {
        // Offline-first: cache the first page so notifications render without connectivity (AN-15).
        return apiCallCached(
            cacheKey = "notifications",
            serializer = JsonObjectResponse.serializer(NotificationListModel.serializer()),
            cacheEnabled = page == 1,
            call = apiService.notificationList(page, limit),
        )
    }

    // Notifications total reported by the most recent page load (Paging has no total) — AN-19.
    private val _notificationsTotal = MutableLiveData<Int>()
    val notificationsTotal: LiveData<Int> = _notificationsTotal

    /** Notifications list as a Paging 3 stream (AN-19). */
    fun notificationsPaged(): Flow<PagingData<NotificationListResponse>> =
        Pager(
            config = PagingConfig(
                pageSize = Constants.PAGE,
                initialLoadSize = Constants.PAGE,
                enablePlaceholders = false,
            ),
        ) {
            NotificationsPagingSource(apiService, Constants.PAGE) { total ->
                _notificationsTotal.postValue(total)
            }
        }.flow.cachedIn(viewModelScope)

    fun getProfileDetail(
        myActivity: Activity?,
        workerId: Int
    ): LiveData<Resource<JsonObjectResponse<WorkerProfileDetailResponse>>> {
        return apiCall(
        apiService.workerProfile(workerId
        )
        )
    }


    fun interestedProfile(
        myActivity: Activity?,
        request: RequestBuilder
    ): LiveData<Resource<JsonObjectResponse<MarkInterestResponse>>> {
        return apiCall(
        apiService.interestProfile(request
        )
        )
    }


    fun unInterestedProfile(
        myActivity: Activity?,
        request: RequestBuilder
    ): LiveData<Resource<JsonObjectResponse<BaseResponse>>> {
        return apiCall(
        apiService.unInterestProfile(request
        )
        )
    }


    fun getDecodedHashIds(
        myActivity: Activity?,
        request: DecodeProfileRequest
    ): LiveData<Resource<JsonObjectResponse<ApplicantsItem>>> {
        return apiCall(
        apiService.getDecodedHashIds(request
        )
        )
    }

    fun removeProfile(
        myActivity: Activity?,
        request: RequestBuilder
    ): LiveData<Resource<JsonObjectResponse<BaseResponse>>> {
        return apiCall(
        apiService.removeProfile(request
        )
        )
    }

    fun searchApplicantsList(
        myActivity: Activity?, request: SearchWorkerFilterRequest
    ): LiveData<Resource<JsonObjectResponse<ApplicantsSearchResponse>>> {
        return apiCall(
        apiService.searchApplicantsList(request
        )
        )
    }

    // Candidates total reported by the most recent page load (Paging has no total) — AN-19.
    private val _candidatesTotal = MutableLiveData<Int>()
    val candidatesTotal: LiveData<Int> = _candidatesTotal

    /** Employer "Candidates" (worker search) as a Paging 3 stream (AN-19). */
    fun searchApplicantsPaged(request: SearchWorkerFilterRequest): Flow<PagingData<WorkerItems>> =
        Pager(
            config = PagingConfig(
                pageSize = Constants.PAGE,
                initialLoadSize = Constants.PAGE,
                enablePlaceholders = false,
            ),
        ) {
            CandidatesPagingSource(apiService, request, Constants.PAGE) { total ->
                _candidatesTotal.postValue(total)
            }
        }.flow.cachedIn(viewModelScope)


    fun upcomingInterviewCountList(
        myActivity: Activity?, request: RequestBuilder
    ): LiveData<Resource<JsonArrayResponse<UserModel>>> {
        return apiCall(
        apiService.upcomingInterviewCount(request
        )
        )
    }

    fun getUpcomingInterviewList(
        myActivity: Activity?, request: SearchWorkerFilterRequest
    ): LiveData<Resource<JsonObjectResponse<UpcomingInterviewResponse>>> {
        return apiCall(
        apiService.interviewList(request
        )
        )
    }

    fun slotsList(
        myActivity: Activity?, request: RequestBuilder
    ): LiveData<Resource<JsonArrayResponse<InterviewSlotResponse>>> {
        return apiCall(
        apiService.slots(request
        )
        )
    }


    fun interviewRequest(
        myActivity: Activity?, request: InterviewRequest
    ): LiveData<Resource<JsonObjectResponse<InterviewConfirmRequestResponse>>> {
        return apiCall(
        apiService.interviewConfirm(request
        )
        )
    }
    fun interviewLocationChangeRequest(
        myActivity: Activity?, request: InterviewRequest
    ): LiveData<Resource<JsonObjectResponse<InterviewRequestResponse>>> {
        return apiCall(
        apiService.interviewLocationChangeRequest(request
        )
        )
    }
    fun interviewConfirm(
        myActivity: Activity?, request: InterviewRequest
    ): LiveData<Resource<JsonObjectResponse<InterviewConfirmRequestResponse>>> {
        return apiCall(
        apiService.interviewConfirm(request
        )
        )
    }


    fun rescheduleInterview(
        myActivity: Activity?, request: InterviewRequest
    ): LiveData<Resource<JsonObjectResponse<InterviewConfirmRequestResponse>>> {
        return apiCall(
        apiService.rescheduleInterview(request
        )
        )
    }

    fun interviewDates(
        myActivity: Activity?, status: Int
    ): LiveData<Resource<JsonObjectResponse<InterviewDateResponse>>> {
        return apiCall(
        apiService.interviewDates(status
        )
        )
    }


    fun interviewLists(
        myActivity: Activity?, status: InterviewRequest
    ): LiveData<Resource<JsonObjectResponse<InterviewEmployeeResponse>>> {
        // Offline-first: cache the first page per employer interview tab (type/status) (AN-15).
        return apiCallCached(
            cacheKey = "interviews_employer:${status.type}:${status.status}",
            serializer = JsonObjectResponse.serializer(InterviewEmployeeResponse.serializer()),
            cacheEnabled = (status.page ?: 1) == 1,
            call = apiService.interviewListEmployee(status),
        )
    }

    /** Employer interview-tab list as a Paging 3 stream (AN-19). [request] carries `type`/`interview_date`. */
    fun interviewEmployerPaged(request: InterviewRequest): Flow<PagingData<InterviewRequestResponse>> =
        Pager(
            config = PagingConfig(
                pageSize = Constants.PAGE,
                initialLoadSize = Constants.PAGE,
                enablePlaceholders = false,
            ),
        ) {
            InterviewEmployerPagingSource(apiService, request, Constants.PAGE)
        }.flow.cachedIn(viewModelScope)

    fun interviewDetail(
        myActivity: Activity?,
        interviewId: Int
    ): LiveData<Resource<JsonObjectResponse<InterviewDetailResponse>>> {
        return apiCall(
        apiService.interviewDetail(interviewId
        )
        )
    }
    fun interviewListWorker(
        myActivity: Activity?, status: InterviewRequest
    ): LiveData<Resource<JsonObjectResponse<InterviewWorkerResponse>>> {
        // Offline-first: cache the first page per interview tab (type/status) (AN-15).
        return apiCallCached(
            cacheKey = "interviews_worker:${status.type}:${status.status}",
            serializer = JsonObjectResponse.serializer(InterviewWorkerResponse.serializer()),
            cacheEnabled = (status.page ?: 1) == 1,
            call = apiService.interviewListWorker(status),
        )
    }

    /**
     * Worker interview-tab list as a Paging 3 stream (AN-19). [request] carries the tab `type` and
     * selected `interview_date`; [itemTitle] is the per-row header the screen stamps on each item.
     */
    fun interviewWorkerPaged(
        request: InterviewRequest,
        itemTitle: String,
        itemSelected: Boolean = true,
    ): Flow<PagingData<InterviewDetailResponse>> =
        Pager(
            config = PagingConfig(
                pageSize = Constants.PAGE,
                initialLoadSize = Constants.PAGE,
                enablePlaceholders = false,
            ),
        ) {
            InterviewWorkerPagingSource(apiService, request, Constants.PAGE, itemTitle, itemSelected)
        }.flow.cachedIn(viewModelScope)


    fun acceptDeclineCancelInterview(
        myActivity: Activity?,
        request: InterviewRequest
    ): LiveData<Resource<JsonObjectResponse<BaseResponse>>> {
        return apiCall(
        apiService.acceptDeclineInterview(request
        )
        )
    }
    fun getCountForWorkerHome(
        myActivity: Activity?
    ): LiveData<Resource<JsonObjectResponse<UserModel>>> {
        return apiCall(
        apiService.getWorkerHomeCount()
        )
    }


    fun rescheduledRequestsWorker(
        myActivity: Activity?
    ): LiveData<Resource<JsonArrayResponse<InterviewDetailResponse>>> {
        return apiCall(
        apiService.rescheduleInterviewWorker()
        )
    }


    fun rescheduledRequestsEmployee(
        myActivity: Activity?
    ): LiveData<Resource<JsonArrayResponse<InterviewDetailResponse>>> {
        return apiCall(
        apiService.rescheduleInterviewEmployee()
        )
    }
    fun basicInterviewDetails(
        myActivity: Activity?, request:InterviewRequest
    ): LiveData<Resource<JsonObjectResponse<InterviewDetailResponse>>> {
        return apiCall(
        apiService.interviewRequest(request
        )
        )
    }

    fun activeJobsEmployee(
        myActivity: Activity?
    ): LiveData<Resource<JsonArrayResponse<FindJobResponseItem>>> {
        return apiCall(
        apiService.activeJobsEmployee()
        )
    }

    fun myJobOffer(
        myActivity: Activity?, page: Int, limit: Int, status:Int
    ): LiveData<Resource<JsonObjectResponse<MyJobOfferResponse>>> {
        // Offline-first (AN-15). status==0 is the paginated active list (cache page 1); a non-zero
        // status hits the non-paginated filter endpoint (cache its single response, keyed by status).
        val serializer = JsonObjectResponse.serializer(MyJobOfferResponse.serializer())
        return if (status == 0) {
            apiCallCached(
                cacheKey = "job_offers:active",
                serializer = serializer,
                cacheEnabled = page == 1,
                call = apiService.myJobOffer(page, limit),
            )
        } else {
            apiCallCached(
                cacheKey = "job_offers:status:$status",
                serializer = serializer,
                cacheEnabled = true,
                call = apiService.myJobOfferFilter(status),
            )
        }
    }


    fun manageJobOffer(
        myActivity: Activity?,
        request: RequestBuilder, jobId: Int
    ): LiveData<Resource<JsonObjectResponse<BaseResponse>>> {
        return apiCall(
        apiService.manageJobOffer(request, jobId
        )
        )
    }



    fun getEditJobDetails(
        myActivity: Activity?,
        jobId: Int
    ): LiveData<Resource<JsonObjectResponse<FindJobResponseItem>>> {
        return apiCall(
        apiService.editJobDetails(jobId
        )
        )
    }


    fun editJob(isReactivate: Boolean,
        jobId: Int, builder: JobRequest, myActivity: Activity
    ): LiveData<Resource<JsonObjectResponse<BaseResponse>>> {
        val liveData = MutableLiveData<Resource<JsonObjectResponse<BaseResponse>>>()
        liveData.value = Resource(internalStatus = InternalStatus.LOADING)
        if(isReactivate) {
            builder.jobId = jobId
            apiService.reactivateJob(builder
            )
                .enqueue(object : ApiCallback<JsonObjectResponse<BaseResponse>>() {
                    override fun handleResponseData(
                        data: JsonObjectResponse<BaseResponse>?,
                        statusCode: Int,
                        headers: Headers?
                    ) {
                        liveData.value = Resource(
                            internalStatus = InternalStatus.SUCCESS,
                            statusCode,
                            data!!,
                            headers = headers
                        )
                    }

                    override fun handleException(
                        ex: Exception,
                        statusCode: Int,
                        headers: Headers?,
                        message: String
                    ) {
                        liveData.value =
                            Resource(
                                internalStatus = InternalStatus.ERROR,
                                statusCode = statusCode,
                                exception = ex,
                                headers = headers,
                                errorMessage = message
                            )
                    }

                })
        }
        else {

            apiService.editJob(jobId, builder
            )
                .enqueue(object : ApiCallback<JsonObjectResponse<BaseResponse>>() {
                    override fun handleResponseData(
                        data: JsonObjectResponse<BaseResponse>?,
                        statusCode: Int,
                        headers: Headers?
                    ) {
                        liveData.value = Resource(
                            internalStatus = InternalStatus.SUCCESS,
                            statusCode,
                            data!!,
                            headers = headers
                        )
                    }

                    override fun handleException(
                        ex: Exception,
                        statusCode: Int,
                        headers: Headers?,
                        message: String
                    ) {
                        liveData.value =
                            Resource(
                                internalStatus = InternalStatus.ERROR,
                                statusCode = statusCode,
                                exception = ex,
                                headers = headers,
                                errorMessage = message
                            )
                    }

                })
        }
        return liveData
    }


    fun workerInterviewDay(
        builder: RequestBuilder, myActivity: Activity
    ): LiveData<Resource<JsonArrayResponse<RolesResponse>>> {
        return apiCall(
        apiService.workerInterviewDay(builder
        )
        )
    }

    fun changeOfficeLocation(
        myActivity: Activity?,
        request: RequestBuilder
    ): LiveData<Resource<JsonObjectResponse<BaseResponse>>> {
        return apiCall(
        apiService.changeOfficeLocation(request
        )
        )
    }


    fun accountManager(
        myActivity: Activity?,
        request: RequestBuilder
    ): LiveData<Resource<JsonObjectResponse<AccountManagerResponse>>> {
        return apiCall(
        apiService.setAccountManager(request
        )
        )
    }


    fun changeManager(
        myActivity: Activity?,
        request: RequestBuilder
    ): LiveData<Resource<JsonObjectResponse<BaseResponse>>> {
        return apiCall(
        apiService.changeManager(request
        )
        )
    }

    fun changeProfileStatus(
        myActivity: Activity?, jobStatus:Int
    ): LiveData<Resource<JsonObjectResponse<WorkerStatusInfo>>> {
        return apiCall(
        apiService.changeProfileStatus(jobStatus
        )
        )
    }

    fun updateDeviceToken(
        myActivity: Activity?,
        requestBuilder: RequestBuilder
    ): LiveData<Resource<JsonObjectResponse<BaseResponse>>> {
        return apiCall(
        apiService.updateFCMToken(requestBuilder
        )
        )
    }

    fun allConversations(myActivity: Activity?, requestBuilder: RequestBuilder): LiveData<Resource<JsonArrayResponse<ConversationListResponse>>> {
        return apiCall(
        apiService.fetchAllConversations(
            Constants.CHAT_URL + Constants.CHAT_PATH_CONVERSATION_LIST, requestBuilder
        )
        )
    }

    fun createConversation(myActivity: Activity?, requestBuilder: RequestBuilder): LiveData<Resource<JsonObjectResponse<ConversationListResponse>>> {
        return apiCall(
        apiService.createConversation(
            Constants.CHAT_URL + Constants.CHAT_PATH_CREATE_CONVERSATION, requestBuilder
        )
        )
    }
    fun unReadChats(
        myActivity: Activity?, request: RequestBuilder
    ): LiveData<Resource<JsonObjectResponse<LoginResponse>>> {
        return apiCall(
        apiService.unreadChats(
            Constants.CHAT_URL + Constants.CHAT_PATH_UNREAD_COUNT, request
        )
        )
    }

    fun getMessageList(
        myActivity: Activity?, requestBuilder: RequestBuilder
    ): LiveData<Resource<JsonObjectResponse<MessageListModel>>> {
        return apiCall(
        apiService.messageList(
            Constants.CHAT_URL + Constants.CHAT_PATH_MESSAGE_LIST, requestBuilder
        )
        )
    }

        fun getSuggestedJobs(
        myActivity: Activity?, page: Int, limit: Int
    ): LiveData<Resource<JsonObjectResponse<SuggestedJobResponse>>> {
        return apiCall(
        apiService.suggestedJobs(page, limit
        )
        )
    }

    fun getJobViewIncrease(
    builder: RequestBuilder, myActivity: Activity
    ): LiveData<Resource<JsonObjectResponse<BaseResponse>>> {
        return apiCall(
        apiService.jobViewIncrease(builder
        )
        )
    }


    fun customerFeedback(
        builder: RequestBuilder, myActivity: Activity
    ): LiveData<Resource<JsonObjectResponse<BaseResponse>>> {
        return apiCall(
        apiService.customerFeedback(
            Constants.CHAT_URL + Constants.CHAT_PATH_FEEDBACK, builder
        )
        )
    }

    fun getSuggestedWorker(
        myActivity: Activity?, page: Int, limit: Int
    ): LiveData<Resource<JsonObjectResponse<SuggestedWorkerResponse>>> {
        return apiCall(
        apiService.suggestedWorker(page, limit
        )
        )
    }



    fun workerStatus(
        myActivity: Activity?
    ): LiveData<Resource<JsonObjectResponse<WorkerStatusResponse>>> {
        return apiCall(
        apiService.workerStatus()
        )
    }

    fun getRestrictedList(myActivity: Activity?): LiveData<Resource<JsonArrayResponse<RolesResponse>>> {
        return apiCallCached(
            cacheKey = "lookup:restricted",
            serializer = JsonArrayResponse.serializer(RolesResponse.serializer()),
            cacheEnabled = true,
            call = apiService.restricted(),
        )
    }



    fun employeeStatus(
        myActivity: Activity?
    ): LiveData<Resource<JsonObjectResponse<EmployeeStatusResponse>>> {
        return apiCall(
        apiService.employeeStatus()
        )
    }



    fun expectedSalary(
        myActivity: Activity?, requestBuilder: RequestBuilder
    ): LiveData<Resource<JsonObjectResponse<SalaryResponse>>> {
        return apiCall(
        apiService.getSalaryInfo(requestBuilder)
        )
    }



    fun updateInterviewLocation(
        myActivity: Activity?,
        request: RequestBuilder
    ): LiveData<Resource<JsonObjectResponse<BaseResponse>>> {
        return apiCall(
        apiService.updateInterviewLocation(request
        )
        )
    }

    fun markAsReadInterview(
        myActivity: Activity?,
        request: RequestBuilder
    ): LiveData<Resource<JsonObjectResponse<BaseResponse>>> {
        return apiCall(
        apiService.markAsReadInterview(request
        )
        )
    }
    fun getOverseasDetails(
        myActivity: Activity?,
        isPreDeparture: Boolean
    ): LiveData<Resource<JsonObjectResponse<OverseasDetailsResponse>>> {
        val liveData = MutableLiveData<Resource<JsonObjectResponse<OverseasDetailsResponse>>>()
        liveData.value = Resource(internalStatus = InternalStatus.LOADING)

        val call = if (isPreDeparture) {
            apiService.getPreDepartureDetails()
        } else {
            apiService.overseasDetails()
        }

        call.enqueue(object : ApiCallback<JsonObjectResponse<OverseasDetailsResponse>>() {
            override fun handleResponseData(
                data: JsonObjectResponse<OverseasDetailsResponse>?,
                statusCode: Int,
                headers: Headers?
            ) {
                liveData.value = Resource(
                    internalStatus = InternalStatus.SUCCESS,
                    statusCode = statusCode,
                    data = data!!,
                    headers = headers
                )
            }

            override fun handleException(
                ex: Exception,
                statusCode: Int,
                headers: Headers?,
                message: String
            ) {
                liveData.value = Resource(
                    internalStatus = InternalStatus.ERROR,
                    statusCode = statusCode,
                    exception = ex,
                    headers = headers,
                    errorMessage = message
                )
            }
        })

        return liveData
    }

    fun postCheckIn(
        myActivity: Activity?,
        request: RequestBuilder
    ): LiveData<Resource<JsonObjectResponse<CheckInResponse>>> {
        return apiCall(
        apiService.postCheckIn(request
        )
        )
    }

    fun postCheckOut(
        myActivity: Activity?,
        request: RequestBuilder
    ): LiveData<Resource<JsonObjectResponse<CheckInResponse>>> {
        return apiCall(
        apiService.postCheckOut(request
        )
        )
    }

    fun postCheckInConfirm(
        myActivity: Activity?,
        request: RequestBuilder
    ): LiveData<Resource<JsonObjectResponse<CheckInResponse>>> {
        return apiCall(
        apiService.postCheckInConfirm(request
        )
        )
    }


    fun getCheckInInfo(
        myActivity: Activity?
    ): LiveData<Resource<JsonObjectResponse<CheckInResponse>>> {
        val liveData = MutableLiveData<Resource<JsonObjectResponse<CheckInResponse>>>()
        liveData.value = Resource(internalStatus = InternalStatus.LOADING)
        apiService.getCheckInInfo()
            .enqueue(object : ApiCallback<JsonObjectResponse<CheckInResponse>>() {
                override fun handleResponseData(
                    data: JsonObjectResponse<CheckInResponse>?,
                    statusCode: Int,
                    headers: Headers?
                ) {
                    liveData.value = Resource(
                        internalStatus = InternalStatus.SUCCESS,
                        statusCode,
                        data!!,
                        headers = headers
                    )
                }

                override fun handleException(
                    ex: Exception,
                    statusCode: Int,
                    headers: Headers?,
                    message: String
                ) {
                    liveData.value =
                        Resource(
                            internalStatus = InternalStatus.ERROR,
                            statusCode = statusCode,
                            exception = ex,
                            headers = headers,
                            errorMessage = message
                        )
                }

            })
        return liveData
    }

}



