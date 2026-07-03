package ai.maidmatch.viewmodel

import ai.maidmatch.api.ApiService
import ai.maidmatch.api.request.PreDepartureBuilder
import ai.maidmatch.api.request.RequestBuilder
import ai.maidmatch.api.request.SocialRequest
import ai.maidmatch.api.response.AddressResponse
import ai.maidmatch.api.response.BaseResponse
import ai.maidmatch.api.response.JsonArrayResponse
import ai.maidmatch.api.response.JsonObjectResponse
import ai.maidmatch.api.response.Resource
import ai.maidmatch.models.ExperienceItem
import ai.maidmatch.models.InterviewDetailResponse
import ai.maidmatch.models.LoginResponse
import ai.maidmatch.models.RolesResponse
import ai.maidmatch.models.UserModel
import ai.maidmatch.`object`.DataStoreUtils
import android.app.Activity
import android.app.Application
import androidx.lifecycle.LiveData
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject


@HiltViewModel
class UserViewModel @Inject constructor(
    application: Application,
    apiService: ApiService,
) : BaseViewModel(application, apiService) {

    // API Methods
    fun loginApi(builder: RequestBuilder, isOverseasLogin: Boolean, isResetPassword: Boolean): LiveData<Resource<JsonObjectResponse<LoginResponse>>> {
        val call = when {
            isResetPassword -> apiService.resetPassword(builder)
            isOverseasLogin -> apiService.login(builder)
            else -> apiService.login(builder)
        }
        return apiCall(call)
    }

    fun forgotPasswordApi(builder: RequestBuilder): LiveData<Resource<JsonObjectResponse<LoginResponse>>> {
        val call = apiService.sendOtpEmail(builder)
        return apiCall(call)
    }

    fun getRolesList(): LiveData<Resource<JsonArrayResponse<RolesResponse>>> {
        // Offline-first reference data (AN-15): served from cache when offline, refreshed online.
        return apiCallCached(
            cacheKey = "lookup:roles",
            serializer = JsonArrayResponse.serializer(RolesResponse.serializer()),
            cacheEnabled = true,
            call = apiService.getRoles(),
        )
    }

    fun reQuestOTPApi(builder: RequestBuilder, isLocal:Boolean, isMobile:Boolean): LiveData<Resource<JsonObjectResponse<LoginResponse>>> {
        val call = when {
            isLocal && isMobile -> apiService.resendOTP(builder)
            else -> apiService.resendOTPEmail(builder)
        }

        return apiCall(call)
    }

    fun verifyMobileAPI(isEmailOverseas: Boolean, isForgotPassword: Boolean, builder: RequestBuilder): LiveData<Resource<JsonObjectResponse<LoginResponse>>> {
        val call = when {
            isEmailOverseas -> apiService.login(builder)
            isForgotPassword -> apiService.sendOtpEmail(builder)
            else -> apiService.login(builder)
        }
        return apiCall(call)
    }

    fun updateBasicInfo(builder: RequestBuilder, myActivity: Activity): LiveData<Resource<JsonObjectResponse<LoginResponse>>> {
        val call = apiService.updateBasicInfo(builder)
        return apiCall(call)
    }
    fun saveOverseasWorkerOtherDetails(builder: RequestBuilder, myActivity: Activity): LiveData<Resource<JsonObjectResponse<LoginResponse>>> {
        val call = apiService.saveOverseasWorkerOtherDetails(builder)
        return apiCall(call)
    }

    fun updatePassportBirthAvailability(isPassport: Boolean, builder: RequestBuilder, myActivity: Activity): LiveData<Resource<JsonArrayResponse<LoginResponse>>> {
        val call = if (isPassport) {
            apiService.saveWorkerPassportDetails(builder)
        } else {
            apiService.saveBirthCertificateDetails(builder)
        }
        return apiCall(call)
    }

    fun updateIndonesianPTAvailability(builder: PreDepartureBuilder, isPreDeparture:Boolean, myActivity: Activity): LiveData<Resource<JsonObjectResponse<LoginResponse>>> {
        val call = if (isPreDeparture) {
            apiService.updatePreDepartureDetails(builder)
        } else {
            apiService.updateDocumentStatusIndonesianPT(builder)
        }
        return apiCall(call)
    }

    fun logoutAPI(myActivity: Activity?, request: RequestBuilder): LiveData<Resource<JsonObjectResponse<UserModel>>> {
        val call = apiService.logout(request)
        return apiCall(call)
    }

    fun viewedAppliedWorkerApi(builder: RequestBuilder, myActivity: Activity): LiveData<Resource<JsonObjectResponse<LoginResponse>>> {
        val call = apiService.viewedAppliedWorker(builder)
        return apiCall(call)
    }
    // Method for Social Login API
    fun socialLoginApi(model: SocialRequest): LiveData<Resource<JsonObjectResponse<LoginResponse>>> {
        val call = apiService.socialLogin(model)
        return apiCall(call)
    }

    // Method to get Nationality List
    fun getNationalityList(myActivity: Activity?, id: Int): LiveData<Resource<JsonArrayResponse<RolesResponse>>> {
        return apiCallCached(
            cacheKey = "lookup:nationality:$id",
            serializer = JsonArrayResponse.serializer(RolesResponse.serializer()),
            cacheEnabled = true,
            call = apiService.getNationality(id),
        )
    }

    // Method to get Contract Status List
    fun getContractStatusList(myActivity: Activity?, role: String): LiveData<Resource<JsonArrayResponse<RolesResponse>>> {
        val call = apiService.getContractStatus(role)
        return apiCall(call)
    }

    // Method for getMaritalList
    fun getMaritalList(myActivity: Activity?, isWorker: String?): LiveData<Resource<JsonArrayResponse<RolesResponse>>> {
        val call = apiService.getMarital(isWorker)
        return apiCall(call)
    }

    // Method for getHeight
    fun getHeight(myActivity: Activity?): LiveData<Resource<JsonArrayResponse<RolesResponse>>> {
        val call = apiService.height()
        return apiCall(call)
    }

    // Method for getSpecialCourseList
    fun getSpecialCourseList(myActivity: Activity?): LiveData<Resource<JsonArrayResponse<RolesResponse>>> {
        val call = apiService.specialCourse("worker")
        return apiCall(call)
    }

    // Method for getEducationList
    fun getEducationList(myActivity: Activity?): LiveData<Resource<JsonArrayResponse<RolesResponse>>> {
        val call = apiService.educationList()
        return apiCall(call)
    }

    // Method for getLocation
    fun getLocation(myActivity: Activity?, type: Int): LiveData<Resource<JsonArrayResponse<RolesResponse>>> {
        val call = if (type == 1) {
            apiService.locationHelper()
        } else {
            apiService.location()
        }
        return apiCall(call)
    }

    // Method for getCountry
    fun getCountry(myActivity: Activity?, type: String): LiveData<Resource<JsonArrayResponse<RolesResponse>>> {
        return apiCallCached(
            cacheKey = "lookup:country:$type",
            serializer = JsonArrayResponse.serializer(RolesResponse.serializer()),
            cacheEnabled = true,
            call = apiService.country(type),
        )
    }

    // Method for getDistrict
    fun getDistrict(myActivity: Activity?, countryCodeName: String, locationID: Int): LiveData<Resource<JsonArrayResponse<RolesResponse>>> {
        val call: retrofit2.Call<JsonArrayResponse<RolesResponse>>
        val cacheKey: String
        if (locationID != 0) {
            call = apiService.districtByLocationId(locationID)
            cacheKey = "lookup:district:loc:$locationID"
        } else {
            call = apiService.district(countryCodeName)
            cacheKey = "lookup:district:code:$countryCodeName"
        }
        return apiCallCached(
            cacheKey = cacheKey,
            serializer = JsonArrayResponse.serializer(RolesResponse.serializer()),
            cacheEnabled = true,
            call = call,
        )
    }


    fun getDayOff(myActivity: Activity?): LiveData<Resource<JsonArrayResponse<RolesResponse>>> {
        return apiCall(
        apiService.getDayOff()
        )
    }


    fun getInterviewLocation(myActivity: Activity?): LiveData<Resource<JsonArrayResponse<RolesResponse>>> {
        return apiCall(
        apiService.interviewLocation()
        )
    }

    fun getInterviewDay(myActivity: Activity?): LiveData<Resource<JsonArrayResponse<RolesResponse>>> {
        return apiCall(
        apiService.interviewDay()
        )
    }

    fun getEmployerBranchList(myActivity: Activity?): LiveData<Resource<JsonArrayResponse<RolesResponse>>> {
        return apiCall(
        apiService.employerBranchList()
        )
    }
    fun getSalaryList(myActivity: Activity?): LiveData<Resource<JsonArrayResponse<RolesResponse>>> {
        return apiCall(
        apiService.salaryList()
        )
    }

    fun switchNotification(myActivity: Activity?, deviceToken: RequestBuilder): LiveData<Resource<JsonArrayResponse<LoginResponse>>> {
        return apiCall(
        apiService.switchNotification(deviceToken
        )
        )
    }
    fun submitFeedback(builder: RequestBuilder, myActivity: Activity?): LiveData<Resource<JsonObjectResponse<BaseResponse>>> {
        return apiCall(apiService.submitFeedback(builder))
    }

    fun sendOTPEditMobile(
        builder: RequestBuilder,
        isOverseas: Boolean,
        myActivity: Activity?
    ): LiveData<Resource<JsonObjectResponse<LoginResponse>>> {
        val call = if (isOverseas) {
            apiService.updateMobileNumberOverseas(builder)
        } else {
            apiService.updateMobile(builder)
        }
        return apiCall(call)
    }

    fun updateEmail(builder: RequestBuilder, myActivity: Activity?): LiveData<Resource<JsonObjectResponse<LoginResponse>>> {
        return apiCall(apiService.updateEmail(builder))
    }

    fun getWorkLocation(myActivity: Activity?): LiveData<Resource<JsonArrayResponse<RolesResponse>>> {
        return apiCall(apiService.jobLocation())
    }

    fun updateName(role: Int, builder: RequestBuilder, myActivity: Activity?): LiveData<Resource<JsonObjectResponse<BaseResponse>>> {

        val call = if (role == 1) {
            apiService.updateName(builder)
        } else {
            apiService.updateNameForWorker(builder)
        }
        return apiCall(call)
    }
    fun notificationMarkAsRead(builder: RequestBuilder, myActivity: Activity?): LiveData<Resource<JsonObjectResponse<BaseResponse>>> {
        return apiCall(apiService.notificationMarkAsRead(builder))
    }
    private fun safeToken(activity: Activity?): String {
        requireNotNull(activity) { "Activity cannot be null when fetching token." }
        return DataStoreUtils.getToken(activity)
    }

    // Address related methods
    fun getAddress(role: Int, myActivity: Activity?): LiveData<Resource<JsonObjectResponse<AddressResponse>>> {
        val call = if (role == 1) {
            apiService.getWorkerAddress()
        } else {
            apiService.getEmployeeAddress()
        }
        return apiCall(call)
    }

    fun updateAddress(role: Int, builder: RequestBuilder, myActivity: Activity?): LiveData<Resource<JsonObjectResponse<AddressResponse>>> {
        val call = if (role == 1) {
            apiService.updateWorkerAddress(builder)
        } else {
            apiService.updateEmployerAddress(builder)
        }
        return apiCall(call)
    }

/*    // Social disconnect method
    fun socialDisconnect(myActivity: Activity?, request: RequestBuilder): LiveData<Resource<JsonObjectResponse<BaseResponse>>> {
        val call = apiService.removeSocialAccount(request)
        return apiCall(call)
    }*/

    // Delete address method
    fun deleteAddress(builder: RequestBuilder, myActivity: Activity?): LiveData<Resource<JsonObjectResponse<AddressResponse>>> {
        val call = apiService.deleteAddressEmployer(builder)
        return apiCall(call)
    }

    // Change location update
    fun changeLocationUpdate(myActivity: Activity?, builder: RequestBuilder): LiveData<Resource<JsonObjectResponse<BaseResponse>>> {
        val call = apiService.locationUpdate(builder)
        return apiCall(call)
    }

    // Method for getLanguageList
    fun getLanguageList(myActivity: Activity?): LiveData<Resource<JsonArrayResponse<RolesResponse>>> {
        return apiCallCached(
            cacheKey = "lookup:languages",
            serializer = JsonArrayResponse.serializer(RolesResponse.serializer()),
            cacheEnabled = true,
            call = apiService.getLanguageList(),
        )
    }

    // Change location update
    fun setOrResetHolidayMode(isHolidayMode:Boolean,myActivity: Activity?, builder: RequestBuilder): LiveData<Resource<JsonObjectResponse<LoginResponse>>> {
        val call = if (isHolidayMode) {
            apiService.setProfileStatusToHoliday(builder)
        } else {
            apiService.setProfileStatusToHolidayToAvailable(builder)
        }
        return apiCall(call)
    }
    // Change location update
    fun getHolidaysForInterviewInterview(myActivity: Activity?, builder: RequestBuilder): LiveData<Resource<JsonObjectResponse<InterviewDetailResponse>>> {
        val call = apiService.getHolidaysForInterviewCalendar(builder)
        return apiCall(call)
    }
    // Get share link details
    fun getRelationshipDetails(myActivity: Activity?, builder: RequestBuilder): LiveData<Resource<JsonObjectResponse<LoginResponse>>> {
        val call = apiService.getRelationshipDetails(builder)
        return apiCall(call)
    }
   // shiftExperience
    fun postShiftExperience(myActivity: Activity?, builder: ExperienceItem): LiveData<Resource<JsonObjectResponse<LoginResponse>>> {
        val call = apiService.shiftExperience(builder)
        return apiCall(call)
    }
}