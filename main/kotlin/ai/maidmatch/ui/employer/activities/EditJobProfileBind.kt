package ai.maidmatch.ui.employer.activities
import dagger.hilt.android.AndroidEntryPoint

import ai.maidmatch.R
import ai.maidmatch.adapters.RecyclerViewAdapter
import ai.maidmatch.api.request.JobRequest
import ai.maidmatch.api.response.InternalStatus
import ai.maidmatch.base.BaseActivity
import ai.maidmatch.databinding.ActivityEditJobBinding
import ai.maidmatch.interfaces.OnItemClickListener
import ai.maidmatch.models.BaseModel
import ai.maidmatch.models.FindJobResponseItem
import ai.maidmatch.models.MyExtraData
import ai.maidmatch.models.MyItem
import ai.maidmatch.models.RolesResponse
import ai.maidmatch.models.toSerializable
import ai.maidmatch.`object`.Constants
import ai.maidmatch.`object`.FontManager
import ai.maidmatch.`object`.IntentSerializationHelper.serializedExtra
import ai.maidmatch.`object`.IntentSerializationHelper.withSerialized
import ai.maidmatch.`object`.JsonUtil
import ai.maidmatch.`object`.TAG
import ai.maidmatch.ui.dialogs.DialogMultiSelection
import ai.maidmatch.ui.dialogs.DialogNumberPicker
import ai.maidmatch.ui.dialogs.DialogSelection
import ai.maidmatch.ui.employer.activities.job.AddHouseSizeActivity
import ai.maidmatch.ui.employer.activities.job.HelperStartDateJobActivity
import ai.maidmatch.ui.employer.activities.job.MainDutyActivityEmployer
import ai.maidmatch.ui.employer.activities.job.SalaryJobActivity
import ai.maidmatch.ui.worker.activities.AddAnythingActivity
import ai.maidmatch.ui.worker.activities.MoreSkillsActivity
import ai.maidmatch.utils.DateTimeUtils
import ai.maidmatch.utils.Utils
import ai.maidmatch.utils.observeResource
import ai.maidmatch.viewmodel.ApiViewModel
import ai.maidmatch.viewmodel.UserViewModel
import android.content.Intent
import android.graphics.Color
import android.os.Build
import android.os.Bundle
import android.util.Log
import android.view.Gravity
import android.view.View
import android.view.WindowInsets
import android.view.WindowManager
import android.widget.EditText
import android.widget.ImageView
import android.widget.RelativeLayout
import android.widget.TextView
import androidx.activity.OnBackPressedCallback
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AlertDialog
import androidx.core.content.ContextCompat
import androidx.core.graphics.drawable.toDrawable
import androidx.core.view.isVisible
import androidx.databinding.DataBindingUtil
import androidx.lifecycle.ViewModelProvider
import androidx.recyclerview.widget.LinearLayoutManager
import java.util.Calendar

/** Populates the edit-job form from the server response. Extracted verbatim from
 *  EditJobActivity (AN-27 god-class reduction); imports mirror the activity's. */
internal fun EditJobActivity.setProfileData(findJobResponseItem: FindJobResponseItem?) {
        request.location = findJobResponseItem?.employer?.location
        responseItem = findJobResponseItem!!
        if (responseItem.role != null) {
            binding.txtRoleValue.text = responseItem.role!!.name
            request.roleId = responseItem.roleId
            roleID = request.roleId!!
        }
        request.asap = responseItem.asap
        if (request.asap==1) {
            val cal = Calendar.getInstance()
            cal.timeInMillis = System.currentTimeMillis()
            request.startDate =  DateTimeUtils.getDate(
                cal.timeInMillis,
                Constants.DATE_FORMAT_yyyy_mm_dd
            )
            flexibleStartDate = ""
            binding.txtExpectedDate.text = resources.getString(R.string.asap)
            binding.flexibleRelLay.visibility = View.GONE
            binding.flexibleStDtSep.visibility = View.GONE
        } else {
            if(responseItem.startDate!=null) {
                request.startDate = responseItem.startDate
                flexibleStartDate = responseItem.startDate!!
                binding.txtExpectedDate.text =

                DateTimeUtils.getDateFromUTCString(
                    responseItem.startDate,
                    Constants.DATE_FORMAT_yyyy_mm_dd, Constants.DATE_FORMAT_dd_MMMM_yyyy
                )
            }
             if(status == 2 && responseItem.expiryDate!=null){
                binding.flexibleRelLay.visibility = View.GONE
                binding.flexibleStDtSep.visibility = View.GONE
                binding.txtExpectedDate.text =
                 DateTimeUtils.getDateFromUTCString(
                     responseItem.expiryDate,
                     Constants.DATE_FORMAT_yyyy_mm_dd, Constants.DATE_FORMAT_dd_MMMM_yyyy
                 )
            }
        }
        if (fromReactivate) {
            binding.flexibleRelLay.visibility = View.GONE
            binding.flexibleStDtSep.visibility = View.GONE
            binding.txtExpectedDate.setTextColor(
                ContextCompat.getColor(
                    this,
                    R.color._d72b27
                )
            )

           // binding.viewErrorDate.visibility = View.VISIBLE
        } else {
            binding.txtExpectedDate.setTextColor(
                ContextCompat.getColor(
                    this,
                    R.color.black
                )
            )
            binding.viewErrorDate.visibility = View.GONE
        }
        if (responseItem.flexibleStartDateInfo!=null) {
            if(responseItem.flexibleStartDateInfo!!.name.isNullOrEmpty() || request.asap==1 ){
                binding.txtFlexibleDate.text = "-"
                binding.txtFlexibleDate.visibility = View.GONE
                binding.flexibleRelLay.visibility = View.GONE
                binding.flexibleStDtSep.visibility = View.GONE
                //
                binding.txtFlexibleDate.isClickable = false
                binding.txtFlexibleDate.isActivated = false
            } else {
                binding.txtFlexibleDate.visibility = View.VISIBLE
                binding.flexibleRelLay.visibility = View.VISIBLE
                binding.flexibleStDtSep.visibility = View.VISIBLE
                binding.txtFlexibleDate.text = responseItem.flexibleStartDateInfo!!.name
                binding.txtFlexibleDate.isClickable = true
                binding.txtFlexibleDate.isActivated = true
            }
        }
        request.flexibleStartDate = responseItem.flexibleStartDate
        binding.txtShouldSpeak.text =
            Utils.getNamesServer(responseItem.spokenLanguageInfo as ArrayList<MyItem>)
        request.spokenLanguage = responseItem.spokenLanguage

      if( responseItem.helperNationality!=null) {

          if (responseItem.helperNationality!!.isEmpty() || responseItem.helperNationality!! == "0") {
              binding.txtNationality.text = resources.getString(R.string.no_preference_)
              val idsList: java.util.ArrayList<Int> = arrayListOf()
              idsList.add(0)
              request.helperNationality = idsList
          } else {
              binding.txtNationality.text =
                  Utils.getNamesServer(responseItem.helperNationalityInfo as ArrayList<MyItem>)
              request.helperNationality = Utils.getIdsList(responseItem.helperNationality!!)
          }
      }else{
          binding.txtNationality.text = resources.getString(R.string.no_preference_)
          val idsList: java.util.ArrayList<Int> = arrayListOf()
          idsList.add(0)
          request.helperNationality = idsList
      }

        if(responseItem.currentLocation!=null) {
            if (responseItem.currentLocation!! == "0" ||responseItem.currentLocation!! == "") {
                binding.txtCurrentLocation.text = resources.getString(R.string.no_preference_)
                val idsList: java.util.ArrayList<Int> = arrayListOf()
                idsList.add(0)
                request.currentLocation = idsList
            } else {
                if (responseItem.currentLocationInfo != null) {
                    binding.txtCurrentLocation.text =
                        Utils.getNamesServer(responseItem.currentLocationInfo!! as ArrayList<MyItem>)
                }
                request.currentLocation = Utils.getIdsList(responseItem.currentLocation!!)
            }
        }else{
            binding.txtCurrentLocation.text = resources.getString(R.string.no_preference_)
            val idsList: java.util.ArrayList<Int> = arrayListOf()
            idsList.add(0)
            request.currentLocation = idsList
        }
        if (responseItem.overseasExp == 1) {
            binding.txtOverseas.text = resources.getString(R.string.yes)
        } else {
            binding.txtOverseas.text = resources.getString(R.string.no)
        }
        request.overseasExp = responseItem.overseasExp
        if (responseItem.contractStatus==0 || responseItem.contractStatus == null) {
            binding.txtContactStatus.text = resources.getString(R.string.no_preference_)

            request.contractStatus = 0

        } else {
            binding.txtContactStatus.text =
                Utils.getNamesServer(responseItem.contractStatusInfo as ArrayList<MyItem>)
            val contractStatus: Int = if(responseItem.contractStatus == 1)
                9
            else
                10


            request.contractStatus = contractStatus
        }

        request.skills = Utils.getIdsFromList(responseItem.skill!!, false)
        mainDuties = responseItem.skill!!
        binding.txtMainDuties.text =
            Utils.getCommaSeparatedNameWithoutSubTitle(responseItem.skill!!)
        if(responseItem.cooking!=null && responseItem.cooking!!.isNotEmpty()) {
            request.cooking = Utils.getIdsFromList(responseItem.cooking!!, false)
            binding.cookingLayout.visibility = View.VISIBLE
            binding.viewdashCooking.visibility = View.VISIBLE
            binding.txtCooking.text = Utils.getCommaSeparatedNameWithoutSubTitle(responseItem.cooking!!)
        }

        if(responseItem.responsibilities!=null && responseItem.responsibilities!!.isNotEmpty()){
            otherResponsibilities = responseItem.responsibilities!!
            request.otherSkills = Utils.getIdsFromList(responseItem.responsibilities!!, false)
            binding.txtOtherDuty.text =
                Utils.getCommaSeparatedNameWithoutSubTitle(responseItem.responsibilities!!)
        }else{
            binding.txtOtherDuty.text = getString(R.string.no_preference_)
        }

        if (responseItem.specialCourseInfo.isNullOrEmpty()) {
            binding.txtCourse.text =
                resources.getString(R.string.no_preference_)
            request.specialCourse = null
        } else {
            binding.txtCourse.text =
                Utils.getNamesServer(responseItem.specialCourseInfo!!)
            request.specialCourse = responseItem.specialCourse!!
        }

        if (responseItem.employer!!.nationalityInfo != null) {
            binding.txtEmpNationality.text = responseItem.employer!!.nationalityInfo!!.name
            request.nationality = responseItem.employer!!.nationalityInfo!!.id

            empNationalityList.forEachIndexed { index, city ->
                if (city.id ==  request.nationality) {
                    city.isSelect = true
                    lastNationality = index
                }
                
            }
        }

      //  showKidsElderCountServer()
      //  showPetsCountServer()
        if (responseItem.employer!!.districtInfo != null) {
            binding.txtDistrict.text = responseItem.employer!!.districtInfo!!.name
        }

        request.employerDistrict = responseItem.employer!!.district

        districtList.forEachIndexed { index, city ->
            if (city.id ==  request.employerDistrict) {
                city.isSelect = true
                lastDistrict = index
            }
        }
        binding.txtHouseSize.text =
            buildString {
                append(responseItem.employer!!.houseSize.toString())
                append(" ")
                append(resources.getString(R.string.sq_ft_))
            }
        request.houseSize = responseItem.employer!!.houseSize
        if (responseItem.helperAccommodationInfo != null) {
            binding.txtAccommodation.text = responseItem.helperAccommodationInfo!!.name
            request.helperAccommodation = responseItem.helperAccommadation
        }
        if (responseItem.education==0) {
            binding.txtMinEducation.text =
                resources.getString(R.string.no_preference_)
            request.education = responseItem.education!!
//            binding.collegeNUniversityLayout.visibility = View.GONE
//            binding.collegeDashView.visibility = View.GONE
        } else {
            binding.txtMinEducation.text = responseItem.educationInfo?.name
            request.education = responseItem.education!!
//            if(request.education==3){
//                binding.collegeNUniversityLayout.visibility = View.VISIBLE
//                binding.collegeDashView.visibility = View.VISIBLE
//            }else{
//                binding.collegeNUniversityLayout.visibility = View.GONE
//                binding.collegeDashView.visibility = View.GONE
//            }
        }
        if (responseItem.collegeName!=null) {
            request.collegeName = responseItem.collegeName
        }
        if (responseItem.collegeStudy!=null) {
            request.collegeStudy = responseItem.collegeStudy
        }
        binding.txtCoworker.text = responseItem.showCoworker(this)
        request.coworkerStatus = responseItem.coworkerStatus
        if(responseItem.dayOffInfo!=null) {
            binding.txtDayOff.text = responseItem.dayOffInfo!!.name
            request.dayOff = responseItem.dayOffInfo!!.id
        }
if(responseItem.expected_salary!=null && responseItem.expected_salary!=0){
    request.expectedSalary = responseItem.expected_salary
    if(request.expectedSalary==2) {
        request.maxSalary = responseItem.maxSalary
        request.minSalary = responseItem.minSalary
    }
    if(request.expectedSalary==3) {
        request.fixedSalary = responseItem.fixedSalary
    }
    when (responseItem.expected_salary) {
        1 -> {
            binding.txtSalary.text = responseItem.expected_salary_info?.name
        }
        2 -> {
            binding.txtSalary.text =
                buildString {
                    append("$")
                    append(responseItem.minSalary.toString())
                    append(" - $")
                    append(responseItem.maxSalary.toString())
                    append(
                        resources.getString(
                            R.string.HKD_
                        )
                    )
                }
        }
        3 -> {
            binding.txtSalary.text =
                buildString {
                    append("$")
                    append(responseItem.fixedSalary.toString())
                    append(resources.getString(R.string.HKD_))
                }
        }
    }
}
      if(responseItem.higherSalary!=null ) {
          show3StepData(responseItem.higherSalary!!, binding.txtRightCandidate)
          request.higherSalary = responseItem.higherSalary

      }
        if(responseItem.salaryBonus!=null) {
            show3StepData(responseItem.salaryBonus!!, binding.txtBonus)
            request.salaryBonus = responseItem.salaryBonus

        }
        if(responseItem.detailedDescription!=null) {
            binding.txtAnything.text = responseItem.detailedDescription
            request.aboutMe = responseItem.detailedDescription
        }
        getLanguageList()
    }
