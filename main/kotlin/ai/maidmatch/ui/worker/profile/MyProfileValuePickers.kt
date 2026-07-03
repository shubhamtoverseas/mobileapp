package ai.maidmatch.ui.worker.profile

import ai.maidmatch.R
import ai.maidmatch.adapters.RecyclerViewAdapter
import ai.maidmatch.api.request.ProfileRequest
import ai.maidmatch.api.response.InternalStatus
import ai.maidmatch.base.BaseFragment
import ai.maidmatch.databinding.ActivityWorkerProfileBinding
import ai.maidmatch.interfaces.OnItemClickListener
import ai.maidmatch.models.BaseModel
import ai.maidmatch.models.ExperienceItem
import ai.maidmatch.models.OverseasDetailsResponse
import ai.maidmatch.models.RolesResponse
import ai.maidmatch.models.WorkerProfileResponse
import ai.maidmatch.models.WorkerStatusInfo
import ai.maidmatch.`object`.Constants
import ai.maidmatch.`object`.DataStoreUtils.getBooleanDataFromPreferences
import ai.maidmatch.`object`.DataStoreUtils.getIntDataFromPreferences
import ai.maidmatch.`object`.DataStoreUtils.getStringDataFromPreferences
import ai.maidmatch.`object`.DataStoreUtils.putStringDataInPreferences
import ai.maidmatch.`object`.IntentSerializationHelper.withSerialized
import ai.maidmatch.`object`.JsonUtil
import ai.maidmatch.`object`.TAG
import ai.maidmatch.ui.worker.ContractEndDateActivity
import ai.maidmatch.ui.worker.activities.AddAnythingActivity
import ai.maidmatch.ui.worker.activities.AddNewExperienceActivity.Companion.isAddNewExp
import ai.maidmatch.ui.worker.activities.AddWeightActivity
import ai.maidmatch.ui.worker.activities.CollegeActivity
import ai.maidmatch.ui.worker.activities.ElderlyCareActivity
import ai.maidmatch.ui.worker.activities.HomeActivity
import ai.maidmatch.ui.worker.activities.MoreSkillsActivity
import ai.maidmatch.ui.worker.activities.Step3Activity
import ai.maidmatch.ui.worker.activities.Step4Activity
import ai.maidmatch.ui.worker.overseas.MyApplicationActivity
import ai.maidmatch.utils.Utils
import ai.maidmatch.utils.observeResource
import ai.maidmatch.viewmodel.ApiViewModel
import ai.maidmatch.viewmodel.UserViewModel
import android.annotation.SuppressLint
import android.app.Activity
import android.content.Intent
import android.graphics.Color
import android.os.Build
import android.os.Bundle
import android.text.SpannableString
import android.text.Spanned
import android.text.TextPaint
import android.text.TextUtils
import android.text.method.LinkMovementMethod
import android.text.style.ClickableSpan
import android.util.Log
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Button
import android.widget.ImageView
import android.widget.TextView
import androidx.activity.result.ActivityResultLauncher
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatDialog
import androidx.appcompat.widget.AppCompatButton
import androidx.appcompat.widget.AppCompatTextView
import androidx.core.content.ContextCompat
import androidx.lifecycle.ViewModelProvider
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import androidx.transition.TransitionManager
import kotlinx.serialization.json.Json
import java.io.File

/**
 * Dropdown / value-picker openers extracted from [MyProfileFragment] (AN-27 god-class reduction):
 * the ~30 small builders that populate + open each profile field picker (education, language,
 * religion, height, day-off, interview location, etc.). Verbatim relocation as internal extensions.
 */
internal fun MyProfileFragment.getLocations() {

        locationList = arrayListOf()

        // Always add Hong Kong
        locationList.add(
            RolesResponse().apply {
                id = 1
                name = getString(R.string.hong_kong)
            }
        )

        // Add Macau ONLY for local workers
        if (isLocalWorker()) {
            locationList.add(
                RolesResponse().apply {
                    id = 119
                    name = getString(R.string.macau)
                }
            )
        }
    }

internal fun MyProfileFragment.openToWorkValues() {
        if (locationList.isNotEmpty()) {
            openDialog = "OpenToWork"
            childAgeDialog(
                locationList,
                binding.txtPassportDateValue
            )
        }
    }
internal fun MyProfileFragment.educationValues() {
        if (educationList.isNotEmpty()) {
            openDialog = "Education"
            childAgeDialog(
                educationList,
                binding.txtEducationValue
            )
        }
    }

internal fun MyProfileFragment.specialCourseValues() {
        if (courseList.isNotEmpty()) {
            openDialog = "Course"
            childAgeDialog(
                courseList,
                binding.txtSpecialCourseValue
            )
        }
    }

internal fun MyProfileFragment.languageValues() {
        if (languageList.isNotEmpty()) {
            openDialog = "Language"
            childAgeDialog(
                languageList,
                binding.txtLanguagesValue
            )
        }
    }

internal fun MyProfileFragment.religionValues() {
        if (religionList.isNotEmpty()) {
            openDialog = "Religion"
            childAgeDialog(
                religionList,
                binding.txtReligionValue
            )

        }
    }

internal fun MyProfileFragment.weightValues() {
        resultLauncher.launch(
            Intent(
                activity,
                AddWeightActivity::class.java
            ).putExtra(Constants.INTENT_KEY_DATA, request.weight_measurement)
                .putExtra(Constants.INTENT_KEY_DATA_TWO, request.weight)
        )
        startAct(requireContext())
    }

internal fun MyProfileFragment.heightValues() {
        if (heightList.isNotEmpty()) {
            openDialog = "Height"
            childAgeDialog(
                heightList,
                binding.txtHeightValue
            )
        }
    }

internal fun MyProfileFragment.oldestChildValues() {
        if (request.children_count!! > 0) {
            if (childAgeList.isNotEmpty()) {
                openDialog = "ChildAge"
                childAgeDialog(
                    childAgeList,
                    binding.txtOldestChildValue
                )
            }
        }
    }

internal fun MyProfileFragment.collegeValues() {
        resultLauncher.launch(
            Intent(
                activity,
                CollegeActivity::class.java
            ).putExtra(Constants.INTENT_KEY_DATA_THREE, true)
                .putExtra(Constants.INTENT_KEY_DATA_FOUR, request.college_name)
                .putExtra(Constants.INTENT_KEY_DATA_FIVE, request.college_study)
        )
        startAct(requireContext())
    }

internal fun MyProfileFragment.yearExpValues() {
        if (domesticExperienceCountList.isNotEmpty()) {
            openDialog = "DomesticExperienceCount"
            childAgeDialog(
                domesticExperienceCountList,
                binding.txtYearExpValue
            )
        }
    }
internal fun MyProfileFragment.mySkillsValues() {
        resultLauncher.launch(
            Intent(
                activity,
                Step3Activity::class.java            )
                .putExtra(Constants.INTENT_KEY_DATA, true)
                .putExtra(Constants.INTENT_KEY_DATA_FOUR,request.role)
                .withSerialized(Constants.INTENT_KEY_DATA_TWO, request.skills)
        )
        startAct(requireContext())

    }

internal fun MyProfileFragment.cookingValues() {
        resultLauncher.launch(
            Intent(
                activity,
                MoreSkillsActivity::class.java
            ).putExtra(Constants.INTENT_KEY_DATA_THREE, true)
                .putExtra(Constants.INTENT_KEY_DATA_FOUR, request.cooking)
        )
        startAct(requireContext())
    }

internal fun MyProfileFragment.newBornBabyValues() {
        openDialog = "New Born"
        if(request.care_newborn!=null) {
            open3OptionDialog(
                request.care_newborn!!, binding.txtNewBornBabyValue
            )
        }
    }
internal fun MyProfileFragment.provideElderlyCareValues() {
        openDialog = "Provide Elderly Care"

        if(request.care_elderly!=null) {
            open3OptionDialog(
                request.care_elderly!!, binding.txtProvideElderlyCareValue
            )
        }
    }

internal fun MyProfileFragment.disabilityValues() {
        openDialog = "Disablity"
        open3OptionDialog(
            request.care_disability!!, binding.txtDisabilityValue
        )
    }

internal fun MyProfileFragment.shareRoomValues() {
        openDialog = "Share Room"
        if(request.share_room!=null) {
            request.share_room?.let {
                open3OptionDialog(
                    it, binding.txtShareRoomValue
                )
            }
        }
    }

internal fun MyProfileFragment.anotherHelperValues() {
        openDialog = "Share Work"
        if(request.share_work!=null) {
            open3OptionDialog(
                request.share_work!!, binding.txtAnotherHelperValue
            )
        }
    }

internal fun MyProfileFragment.dayOffValues() {
        if (dayOffList.isNotEmpty()) {
            openDialog = "DayOff"
            childAgeDialog(
                dayOffList,
                binding.txtDayOffValue
            )

        }
    }

internal fun MyProfileFragment.prefInterviewLocationValues() {
        if (interviewLocationList.isNotEmpty()) {
            openDialog = "PreferredInterviewLocation"
            childAgeDialog(
                interviewLocationList,
                binding.txtPrefInterViewLocValue
            )

        }
    }

internal fun MyProfileFragment.interviewOnValues() {
        if (interviewDay.isNotEmpty()) {
            openDialog = "InterviewDay"
            childAgeDialog(
                interviewDay,
                binding.txtInterviewOnValue
            )

        }
    }

internal fun MyProfileFragment.referenceValues() {
        val list: ArrayList<RolesResponse> = arrayListOf()
        val roles = RolesResponse()
        roles.id = 1
        roles.name = resources.getString(R.string.yes)
        list.add(roles)
        val roles2 = RolesResponse()
        roles2.id = 0
        roles2.name = resources.getString(R.string.no)
        list.add(roles2)
        for (item in list) {
            if (request.reference_letter == item.id) {
                item.isSelect = true
            }
        }
        openDialog = "Reference"
        openTypeSelection(
            list,
            binding.txtReferenceValue
        )
    }

internal fun MyProfileFragment.anyThingValues() {
        resultLauncher.launch(
            Intent(
                activity,
                AddAnythingActivity::class.java
            ).putExtra(Constants.INTENT_KEY_DATA, binding.txtAnythingValue.text.toString().trim())
        )
        startAct(requireContext())
    }

internal fun MyProfileFragment.childrenValues() {
        openDialog = "Children"
        openStepIncrease(
            resources.getString(R.string.children),
            request.children_count!!,
            binding.txtChildrenValue
        )
    }

internal fun MyProfileFragment.familyValues() {
        openDialog = "Family"
        if(request.siblings_count!=null){
            openStepIncrease(
                resources.getString(R.string.siblings),
                request.siblings_count!!,
                binding.txtFamilyValue
            )
        }

    }

internal fun MyProfileFragment.maritalValues() {
        if (maritalStatusList.isNotEmpty()) {
            for (item in maritalStatusList) {
                item.isSelect = request.marital_status == item.id
            }
            openDialog = "Marital"
            childAgeDialog(
                maritalStatusList,
                binding.txtMaritalValue
            )
        }
    }

internal fun MyProfileFragment.dobValues() {
        if (response.updateDobCount!=null && response.updateDobCount!! < 2) {
            openDialog = "Dob"
            openDatePickerDialog(
                binding.txtDobValue , binding.txtDob
            )
        }
    }
internal fun MyProfileFragment.jobStatusValues() {
        openDialog = "JobStatus"
        for (item in jobStatusList) {
            item.isSelect = request.jobStatus == item.id
        }
        childAgeDialog(
            jobStatusList,
            binding.txtJobStatusValue
        )
    }
internal fun MyProfileFragment.genderValues() {
        openDialog = "Gender"
        for (item in genderList) {
            item.isSelect = request.gender == item.id
        }
        childAgeDialog(
            genderList,
            binding.txtGenderValue
        )
    }

internal fun MyProfileFragment.endDateValues(textViewValue:TextView, textViewTitle:TextView) {
        openDialog = "Earliest_Start_Date"
        openDatePickerDialog(textViewValue,textViewTitle)
    }

internal fun MyProfileFragment.roleValues() {
        val roleList: ArrayList<RolesResponse> = arrayListOf()
        val roles = RolesResponse()
        roles.id = 1
        roles.name = resources.getString(R.string.helper)
        roleList.add(roles)
        val roles2 = RolesResponse()
        roles2.id = 2
        roles2.name = resources.getString(R.string.driver)
        roleList.add(roles2)
        for (item in roleList) {
            if (request.role == item.id) {
                item.isSelect = true
            }
        }
        openDialog = "Role"
        openTypeSelection(
            roleList,
            binding.txtRoleValue
        )
    }
