package ai.maidmatch.ui.worker.profile

import ai.maidmatch.R
import ai.maidmatch.models.WorkerProfileResponse
import ai.maidmatch.`object`.Constants
import ai.maidmatch.`object`.DataStoreUtils.putBooleanDataInPreferences
import ai.maidmatch.`object`.DataStoreUtils.putIntDataInPreferences
import ai.maidmatch.`object`.TAG
import android.graphics.drawable.Drawable
import android.util.Log
import android.view.View
import androidx.core.content.ContextCompat
import com.bumptech.glide.Glide
import com.bumptech.glide.load.DataSource
import com.bumptech.glide.load.engine.GlideException
import com.bumptech.glide.request.RequestListener

/**
 * Mapping between the [WorkerProfileResponse] coming back from the API and the editable
 * `request`/UI state of [MyProfileFragment], plus the required-field validation run before save.
 * Extracted as extensions; both rely on the fragment's `internal` state and view bindings.
 */

internal fun MyProfileFragment.checkBasicFields(): Boolean {
   var isValidated = true

    if (binding.txtJobStatusValue.text.toString().trim().isEmpty()) {
        binding.viewErrorJobStatus.visibility = View.VISIBLE
        binding.txtJobStatus.setTextColor(ContextCompat.getColor(requireContext(), R.color._d72b27))
        scrollToPosition(binding.txtJobStatus, binding.scrollView)
        isValidated = false
    }
    if (!isLocalWorker() && binding.txtEndDateValue.text.toString() =="") {
        binding.viewErrorEndate.visibility = View.VISIBLE
        binding.txtEndDate.setTextColor(ContextCompat.getColor(requireContext(), R.color._d72b27))
        scrollToPosition(binding.txtEndDate, binding.scrollView)
        isValidated = false
    }

    if (!isLocalWorker() && binding.txtPassportDateValue.text.toString().trim().isEmpty()) {
        binding.viewErrorPassportDate.visibility = View.VISIBLE
        binding.txtPassportDate.setTextColor(ContextCompat.getColor(requireContext(), R.color._d72b27))
        scrollToPosition(binding.txtPassportDate, binding.scrollView)
        isValidated = false
    }

    if (binding.txtRoleValue.text.toString().trim().isEmpty()) {
        binding.viewErrorRole.visibility = View.VISIBLE
        binding.txtRole.setTextColor(ContextCompat.getColor(requireContext(), R.color._d72b27))
        scrollToPosition(binding.txtRole, binding.scrollView)
        isValidated = false
    }
    if (binding.txtGenderValue.text.toString().trim().isEmpty()) {
        binding.viewErrorGender.visibility = View.VISIBLE
        binding.txtGender.setTextColor(ContextCompat.getColor(requireContext(), R.color._d72b27))

        scrollToPosition(binding.txtGender, binding.scrollView)
        isValidated = false
    }
    if (binding.txtNationalityValue.text.toString().trim().isEmpty()) {
        binding.viewErrorNationality.visibility = View.VISIBLE
        binding.txtNationality.setTextColor(ContextCompat.getColor(requireContext(), R.color._d72b27))

        scrollToPosition(binding.txtNationality, binding.scrollView)
        isValidated = false
    }
    if (binding.txtDobValue.text.toString().trim().isEmpty()) {
        binding.viewErrorDob.visibility = View.VISIBLE
        binding.txtDob.setTextColor(ContextCompat.getColor(requireContext(), R.color._d72b27))

        scrollToPosition(binding.txtDob, binding.scrollView)
        isValidated = false
    }
    if (binding.txtMaritalValue.text.toString().trim().isEmpty()) {
        binding.viewErrorMarital.visibility = View.VISIBLE
        binding.txtMarital.setTextColor(ContextCompat.getColor(requireContext(), R.color._d72b27))

        scrollToPosition(binding.txtMarital, binding.scrollView)
        isValidated = false
    }
    if (binding.txtFamilyValue.text.toString().trim().isEmpty()) {
        binding.viewErrorFamily.visibility = View.VISIBLE
        binding.txtFamily.setTextColor(ContextCompat.getColor(requireContext(), R.color._d72b27))

        scrollToPosition(binding.txtFamily, binding.scrollView)
        isValidated = false
    }
    if (binding.txtChildrenValue.text.toString().trim().isEmpty()) {
        binding.viewErrorChildren.visibility = View.VISIBLE
        binding.txtChildren.setTextColor(ContextCompat.getColor(requireContext(), R.color._d72b27))

        scrollToPosition(binding.txtChildren, binding.scrollView)
        isValidated = false
    }
    if (request.children_count!=null && request.children_count!! > 0) {
        if (binding.txtOldestChildValue.text.toString().trim().isEmpty()) {
            binding.viewErrorOldestChild.visibility = View.VISIBLE
            binding.txtOldestChild.setTextColor(ContextCompat.getColor(requireContext(), R.color._d72b27))

            scrollToPosition(binding.txtOldestChild, binding.scrollView)
            isValidated = false
        }

    }
    if (binding.txtHeightValue.text.toString().trim().isEmpty()) {
        binding.viewErrorHeight.visibility = View.VISIBLE
        binding.txtHeight.setTextColor(ContextCompat.getColor(requireContext(), R.color._d72b27))

        scrollToPosition(binding.txtHeight, binding.scrollView)
        isValidated = false
    }
    if (binding.txtWeightValue.text.toString().trim().isEmpty()) {
        binding.viewErrorWeight.visibility = View.VISIBLE
        binding.txtWeight.setTextColor(ContextCompat.getColor(requireContext(), R.color._d72b27))

        scrollToPosition(binding.txtWeight, binding.scrollView)
         isValidated = false
    }
    if (binding.txtReligionValue.text.toString().trim().isEmpty()) {
        binding.viewErrorReligion.visibility = View.VISIBLE
        binding.txtReligion.setTextColor(ContextCompat.getColor(requireContext(), R.color._d72b27))

        scrollToPosition(binding.txtReligion, binding.scrollView)
         isValidated = false
    }
    if (binding.txtLanguagesValue.text.toString().trim().isEmpty()) {
        binding.viewErrorLanguage.visibility = View.VISIBLE
        binding.txtLanguages.setTextColor(ContextCompat.getColor(requireContext(), R.color._d72b27))

        scrollToPosition(binding.txtLanguages, binding.scrollView)
         isValidated = false
    }

    if (binding.txtEducationValue.text.toString().trim().isEmpty()) {
        binding.viewErrorEducation.visibility = View.VISIBLE
        binding.txtEducation.setTextColor(ContextCompat.getColor(requireContext(), R.color._d72b27))

        scrollToPosition(binding.txtEducation, binding.scrollView)
         isValidated = false
    }
    if (binding.txtYearExpValue.text.toString().trim().isEmpty()) {
        binding.viewErrorYearExp.visibility = View.VISIBLE
        binding.txtYearExp.setTextColor(ContextCompat.getColor(requireContext(), R.color._d72b27))

        scrollToPosition(binding.txtYearExp, binding.scrollView)
         isValidated = false
    }
    if (binding.txtMySkillsValue.text.toString().trim().isEmpty()) {
        binding.viewErrorSkills.visibility = View.VISIBLE
        binding.txtMySkills.setTextColor(ContextCompat.getColor(requireContext(), R.color._d72b27))

        scrollToPosition(binding.txtMySkills, binding.scrollView)
        isValidated = false
    }

    if (isCooking) {
        if (response.cooking.isEmpty() && binding.txtCookingValue.text.toString()
                .trim()
                .isEmpty()
        ) {
            binding.viewErrorCooking.visibility = View.VISIBLE
            binding.txtCooking.setTextColor(ContextCompat.getColor(requireContext(), R.color._d72b27))

            scrollToPosition(binding.txtCooking, binding.scrollView)
            isValidated = false
        }

    }
    if (request.role == 1 && binding.txtProvideElderlyCareValue.text.toString().trim()
            .isEmpty()
    ) {
        binding.viewErrorElderlyCare.visibility = View.VISIBLE
        binding.txtElderlyCare.setTextColor(ContextCompat.getColor(requireContext(), R.color._d72b27))
        scrollToPosition(binding.txtElderlyCare, binding.scrollView)
        isValidated = false
    }
    if (request.role == 1 && binding.txtNewBornBabyValue.text.toString().trim()
            .isEmpty()
    ) {
        binding.viewErrorNewBorn.visibility = View.VISIBLE
        binding.txtNewBornBaby.setTextColor(ContextCompat.getColor(requireContext(), R.color._d72b27))
        scrollToPosition(binding.txtNewBornBaby, binding.scrollView)
         isValidated = false
    }
    if (request.role == 1 && binding.txtDisabilityValue.text.toString().trim()
            .isEmpty()
    ) {
        binding.viewErrorDisablity.visibility = View.VISIBLE
        binding.txtDisability.setTextColor(ContextCompat.getColor(requireContext(), R.color._d72b27))

        scrollToPosition(binding.txtDisability, binding.scrollView)
         isValidated = false
    }
    if (binding.txtShareRoomValue.text.toString().trim().isEmpty()) {
        binding.viewErrorRoom.visibility = View.VISIBLE
        binding.txtShareRoom.setTextColor(ContextCompat.getColor(requireContext(), R.color._d72b27))

        scrollToPosition(binding.txtShareRoom, binding.scrollView)
         isValidated = false
    }
    if (binding.txtAnotherHelperValue.text.toString().trim().isEmpty()) {
        binding.viewErrorHelper.visibility = View.VISIBLE
        binding.txtAnotherHelper.setTextColor(ContextCompat.getColor(requireContext(), R.color._d72b27))

        scrollToPosition(binding.txtAnotherHelper, binding.scrollView)
         isValidated = false
    }
    if (binding.txtDayOffValue.text.toString().trim().isEmpty()) {
        binding.viewErrorDayOff.visibility = View.VISIBLE
        binding.txtDayOff.setTextColor(ContextCompat.getColor(requireContext(), R.color._d72b27))

        scrollToPosition(binding.txtDayOff, binding.scrollView)
         isValidated = false
    }
    if (binding.txtInterviewOnValue.text.toString().trim().isEmpty()) {
        binding.viewErrorInterviewOn.visibility = View.VISIBLE
        binding.txtInterviewOn.setTextColor(ContextCompat.getColor(requireContext(), R.color._d72b27))

        scrollToPosition(binding.txtInterviewOn, binding.scrollView)
         isValidated = false
    }
    if (binding.txtReferenceValue.text.toString().trim().isEmpty()) {
        binding.viewErrorReference.visibility = View.VISIBLE
        binding.txtReference.setTextColor(ContextCompat.getColor(requireContext(), R.color._d72b27))

        scrollToPosition(binding.txtReference, binding.scrollView)
         isValidated = false
    }

 return isValidated
}

internal fun MyProfileFragment.setDataToProfileRequest(response: WorkerProfileResponse) {
    try {
        if (!response.image.isNullOrEmpty()) {
            // Start shimmer
            binding.shimmerProfileLayout.startShimmer()
            binding.shimmerProfileLayout.visibility = View.VISIBLE

            Glide.with(requireContext())
                .load(response.image)
             //   .circleCrop() // keep profile circular
                .error(R.drawable.ic_profile) // fallback image
                .listener(object : RequestListener<Drawable> {
                    override fun onLoadFailed(
                        e: GlideException?,
                        model: Any?,
                        target: com.bumptech.glide.request.target.Target<Drawable?>,
                        isFirstResource: Boolean
                    ): Boolean {
                        binding.shimmerProfileLayout.stopShimmer()
                        binding.shimmerProfileLayout.visibility = View.GONE
                        binding.profileCardView.visibility = View.VISIBLE
                        return false
                    }
                    override fun onResourceReady(
                        resource: Drawable,
                        model: Any,
                        target: com.bumptech.glide.request.target.Target<Drawable?>?,
                        dataSource: DataSource,
                        isFirstResource: Boolean
                    ): Boolean {
                        binding.shimmerProfileLayout.stopShimmer()
                        binding.shimmerProfileLayout.visibility = View.GONE
                        binding.profileCardView.visibility = View.VISIBLE
                        return false
                    }
                })
            .into(binding.ivProfile)

            binding.ivProfile.setOnClickListener {
                binding.blurView.visibility = View.VISIBLE
                applyBlur(binding.scrollView, radius)
            }
        }
        else {
            binding.shimmerProfileLayout.stopShimmer()
            binding.shimmerProfileLayout.visibility = View.GONE
            binding.profileCardView.visibility = View.VISIBLE
            binding.ivProfile.setImageResource(R.drawable.no_profile_photo)
            binding.ivProfile.setOnClickListener {
                originalImageUpload = true
                imageUploader.pickProfileImage { profileLauncher.launch(it) }
            }
        }
        setProfileStatus(response.workerStatusInfo!!)
        putIntDataInPreferences(Constants.PREFERENCE_KEY_PROFILE_STATUS, response.workerStatusInfo.id!!, requireContext())
        putIntDataInPreferences(Constants.PREFERENCE_KEY_NATIONALITY, response.nationality!!.id,requireContext())
        putBooleanDataInPreferences(Constants.PREFERENCE_KEY_USER_SOCIAL_DISCONNECT, response.socialDisconnect, requireContext())
        if(response.currentLocationInfo?.name!=null){
            countryCodeName = response.currentLocationInfo.countryCodeName!!
            binding.txtLocationValue.text = response.currentLocationInfo.name
        }else if(response.currentLocation=="0"){
            countryCodeName = "HK"
            binding.txtLocationValue.text = getString(R.string.hong_kong)
        }
        request.jobStatus = response.job_status
        request.earliest_can_start_date = response.earliest_can_start_date
        if(request.jobStatus!=null && request.jobStatus!!>0){
            binding.txtJobStatusValue.text =
            jobStatusList.findNameById(request.jobStatus)
        }else {
            binding.txtJobStatusValue.text = jobStatusList[0].name
        }

            // Backend workerStatus is canonical English, so compare to the non-translatable
            // server-status constants — NOT getString(R.string.available/not_visible), which resolve to
            // the device locale and made this fail in non-English locales (job-status row hidden).
            if(response.workerStatusInfo.workerStatus==getString(R.string.server_status_available)||
                response.workerStatusInfo.workerStatus== getString(R.string.server_status_not_visible) ){
                binding.jobStatusDash.visibility = View.VISIBLE
                binding.txtJobStatus.visibility = View.VISIBLE
                binding.txtJobStatusValue.visibility = View.VISIBLE
                binding.txtJobStatusArrow.visibility = View.VISIBLE
            }

         if(response.openToWork!=null)
            request.open_to_working_in = response.openToWork
         else
            request.open_to_working_in = "1"

        request.activeContract = response.activeContract
        request.processingContract = response.processingContract
        request.employerName = response.employerName
        request.role = response.role!!.id
        request.image = response.image
        request.gender = response.gender!!.id
        request.date_of_birth = response.dateOfBirth
        request.marital_status = response.maritalStatus!!.id



        request.children_count = response.childrenCount!!
        request.oldest_child_age = response.oldestChildAge!!
        if(request.children_count!! >0){
            setChildAgeView(true)
        } else {
            // No children -> hide the oldest-child row (the layout shows it by default).
            setChildAgeView(false)
        }
        if(response.updateDobCount!=null && response.updateDobCount >= 1) {
            binding.dobArrowDown.visibility = View.GONE
        }
        request.height = response.height!!.id!!
        lastHeight = request.height!! - 1
        lastChildAge = request.oldest_child_age!! -1

        request.weight_measurement = response.weightMeasurement!!
        request.weight = response.weight!!
        request.religion = response.religion!!.id
        for (item in religionList) {
            if (item.id == request.religion) {
                item.isSelect = true
                lastReligion = religionList.indexOf(item)
                break
            }
        }
        request.language =response.spokenLanguage

        if (response.specialCourse != null) {
            request.special_course = response.specialCourse
        }else{
            request.special_course =  getString(R.string.none)
        }

        if (response.education != null) {
            request.education = response.education.id!!
            for (item in educationList) {
                if (request.education == item.id) {
                    item.isSelect = true
                    lastEducation = educationList.indexOf(item)
                }
            }
        }
        if (response.workExperience != null) {
            request.work_experience = response.workExperience.id!!

            lastExperience = response.workExperience.id - 2
        }
        request.skills = arrayListOf()

        for (item in response.skill) {
            request.skills!!.add(item.id)
            if (item.id == 10) {
                isCooking = true
            }
            if (item.id==1 || item.id == 2 || item.id == 3){
                isChildCare = true
            }
            if(item.id ==5){
                isElderCare = true
            }
        }
        if(request.role ==2){
            if(response.skill.isEmpty()){
                request.skills?.add(13)
            }
        }


        if (isCooking) {
            request.cooking = arrayListOf()
            for (item in response.cooking) {
               request.cooking!!.add(item.id)
            }
        }
        if (isChildCare) {
            request.child_care_duty_ids = response.childCareDutiesIds
            request.child_care_age_ids = response.childCareAgeIds
        }
        if (isElderCare) {
            request.elderly_care_duty_ids = response.elderlyCareIds
        }
        request.household_chores_id = response.houseHoldIds
        if(response.preferredInterviewLocations!=null && response.preferredInterviewLocations!="") {
            request.preferred_interview_locations = response.preferredInterviewLocations
        }else{
            request.preferred_interview_locations = "0"
        }

        request.care_newborn = response.careNewborn
        request.care_elderly = response.careElderly
        request.care_disability = response.careDisability
        request.share_room = response.shareRoom
        request.share_work = response.shareWork
        if (response.dayOff != null) {
            request.day_off = response.dayOff.id
        }
        if(response.interviewDay!=null && response.interviewDay!="") {
            request.interview_day = response.interviewDay
        }
        if(response.referenceLetter!=null) {
        request.reference_letter = response.referenceLetter
        }

        request.siblings_count = response.siblingsCount!!
        if (response.collegeName!=null) {
            request.college_name = response.collegeName
        }
        if (response.collegeStudy!=null) {
            request.college_study = response.collegeStudy
        }
        if (response.ageOfElder!=null) {
            request.age_of_elder = response.ageOfElder
            ageOfElder = response.ageOfElder!!
        }

        request.anything = response.anything
        if(response.visaExpiryDate!=null)
            visaExpiryDate = response.visaExpiryDate

        if(response.earlyReleaseDate!=null)
            mEarlyReleaseDate = response.earlyReleaseDate

        if(response.exceptReleasedEarly!=null)
            mExceptReleasedEarly =response.exceptReleasedEarly

        setViewContractAndEndDate()



    }catch (ex:Exception){
           Log.e(TAG, "contract load profile exception>>> ${ex.toString()}")
    }
}
