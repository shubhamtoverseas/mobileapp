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

/** Edit-job form validation. Extracted verbatim from EditJobActivity (AN-27); imports
 *  mirror the activity's. */
internal fun EditJobActivity.checkBasicFields(): Boolean {
    var isValidated = true
    try {
        if (request.roleId == null) {
            binding.viewErrorRole.visibility = View.VISIBLE
            binding.txtTitleRole.setTextColor(ContextCompat.getColor(this, R.color._d72b27))

            scrollToPosition(binding.roleLayout, binding.scrollView)
            isValidated = false
        //    return
        }
    val expectedDateStr = binding.txtExpectedDate.text.toString()

    if (request.aboutMe.isNullOrEmpty()) {
            binding.viewErrorAnything.visibility = View.VISIBLE
            binding.txtTitleAnything.setTextColor(ContextCompat.getColor(this, R.color._d72b27))
            scrollToPosition(binding.anythingLayout, binding.scrollView)
        //    return
        isValidated = false
        }
    if (request.salaryBonus == null || request.salaryBonus==-1) {
        binding.viewErrorBonus.visibility = View.VISIBLE
        binding.txtTitleBonus.setTextColor(ContextCompat.getColor(this, R.color._d72b27))

        scrollToPosition(binding.offerPerfBonusLayout, binding.scrollView)
        //        return
        isValidated = false

    }
    if (request.higherSalary == null || request.higherSalary==-1) {
        binding.viewErrorRightCandidate.visibility = View.VISIBLE
        binding.txtTitleRightCandidate.setTextColor(
            ContextCompat.getColor(
                this,
                R.color._d72b27
            )
        )

        scrollToPosition(binding.offerHighSalLayout, binding.scrollView)
        //       return
        isValidated = false
    }
    if (request.expectedSalary == null) {
        binding.viewErrorSalary.visibility = View.VISIBLE
        binding.txtTitleSalary.setTextColor(ContextCompat.getColor(this, R.color._d72b27))

        scrollToPosition(binding.expectedSalLayout, binding.scrollView)
        //    return
        isValidated = false
    }
    if (request.coworkerStatus == null) {
        binding.viewErrorCoworker.visibility = View.VISIBLE
        binding.txtTitleCoworker.setTextColor(ContextCompat.getColor(this, R.color._d72b27))

        scrollToPosition(binding.coWorkerLayout, binding.scrollView)
        //    return
        isValidated = false
    }
    if (request.dayOff == null) {
        binding.viewErrorDayOff.visibility = View.VISIBLE
        binding.txtTitleDayOff.setTextColor(ContextCompat.getColor(this, R.color._d72b27))

        scrollToPosition(binding.dayOffLayout, binding.scrollView)
        //    return
        isValidated = false
    }
    if (request.helperAccommodation == null) {
        binding.viewErrorAccommodation.visibility = View.VISIBLE
        binding.txtTitleAccommodation.setTextColor(
            ContextCompat.getColor(
                this,
                R.color._d72b27
            )
        )

        scrollToPosition(binding.helperAccodLayout, binding.scrollView)
        //    return
        isValidated = false
    }
    if (request.education == null) {
        binding.viewErrorMinEducation.visibility = View.VISIBLE
        binding.txtTitleMinEducation.setTextColor(
            ContextCompat.getColor(
                this,
                R.color._d72b27
            )
        )

        scrollToPosition(binding.minEducationLayout, binding.scrollView)
        //   return
        isValidated = false
    }
    if (request.houseSize == null) {
        binding.viewErrorHouseSize.visibility = View.VISIBLE
        binding.txtTitleHouseSize.setTextColor(ContextCompat.getColor(this, R.color._d72b27))

        scrollToPosition(binding.houseSizeLayout, binding.scrollView)
        //   return
        isValidated = false
    }
    if (request.employerDistrict == null) {
        binding.viewErrorDistrict.visibility = View.VISIBLE
        binding.txtTitleDistrict.setTextColor(ContextCompat.getColor(this, R.color._d72b27))

        scrollToPosition(binding.districtLayout, binding.scrollView)
        //    return
        isValidated = false
    }
    if (request.nationality == null) {
        binding.viewErrorEmpNationality.visibility = View.VISIBLE
        binding.txtTitleEmpNationality.setTextColor(
            ContextCompat.getColor(
                this,
                R.color._d72b27
            )
        )

        scrollToPosition(binding.empNationalityLayout, binding.scrollView)
        //    return
        isValidated = false
    }
//    if (request.specialCourse.isNullOrEmpty()) {
//        binding.viewErrorSpecialCourse.visibility = View.VISIBLE
//        binding.txtTitleSpecialCourse.setTextColor(
//            ContextCompat.getColor(
//                this,
//                R.color._d72b27
//            )
//        )
//
//        scrollToPosition(binding.specialCourseLayout, binding.scrollView)
//        //    return
//        isValidated = false
//    }
//    if (request.otherSkills.isNullOrEmpty()) {
//        binding.viewErrorResponsblity.visibility = View.VISIBLE
//        binding.txtTitleResponsblity.setTextColor(ContextCompat.getColor(this, R.color._d72b27))
//
//        scrollToPosition(binding.otherRespLayout, binding.scrollView)
//        //  return
//        isValidated = false
//    }
    if (request.skills.isNullOrEmpty()) {
        binding.viewErrorDuty.visibility = View.VISIBLE
        binding.txtTitleDuty.setTextColor(ContextCompat.getColor(this, R.color._d72b27))

        scrollToPosition(binding.mainDutiesLayout, binding.scrollView)
        //  return
        isValidated = false
    }
    if(binding.cookingLayout.isVisible){
        if (request.cooking.isNullOrEmpty()) {
            binding.viewErrorCooking.visibility = View.VISIBLE
            binding.txtTitleCooking.setTextColor(ContextCompat.getColor(this, R.color._d72b27))

            scrollToPosition(binding.cookingLayout, binding.scrollView)
            //  return
            isValidated = false
        }
    }

      if (request.overseasExp == null) {
          request.overseasExp = 0
      }
//        binding.viewErrorContract.visibility = View.VISIBLE
//        binding.txtTitleContract.setTextColor(ContextCompat.getColor(this, R.color._d72b27))
//
//        scrollToPosition(binding.contractStatusLayout, binding.scrollView)
//       // return
//        isValidated = false
//    }
    if (request.currentLocation.isNullOrEmpty() && responseItem.currentLocation!! == "0") {
        binding.viewErrorLocation.visibility = View.VISIBLE
        binding.txtTitleLocation.setTextColor(ContextCompat.getColor(this, R.color._d72b27))

        scrollToPosition(binding.workerCurLocLayout, binding.scrollView)
        //     return
        isValidated = false
    }
    if (request.helperNationality.isNullOrEmpty() && responseItem.helperNationality!! == "0") {
        binding.viewErrorNationality.visibility = View.VISIBLE
        binding.txtTitleNationality.setTextColor(ContextCompat.getColor(this, R.color._d72b27))
        scrollToPosition(binding.nationalityLayout, binding.scrollView)
        //    return
        isValidated = false
    }
    if (request.spokenLanguage.isNullOrEmpty()) {
        binding.viewErrorSpeak.visibility = View.VISIBLE
        binding.txtTitleSpeak.setTextColor(ContextCompat.getColor(this, R.color._d72b27))
        scrollToPosition(binding.langSpeakLayout, binding.scrollView)
        //   return
        isValidated = false
    }
    if (request.asap==1 && request.flexibleStartDate == 0 && binding.flexibleRelLay.isVisible) {
        binding.viewErrorFlexiDate.visibility = View.VISIBLE
        binding.txtTitleFlexiDate.setTextColor(ContextCompat.getColor(this, R.color._d72b27))

        scrollToPosition(binding.flexibleRelLay, binding.scrollView)
       // return
        isValidated = false
    }
    if (request.asap == 0 && (fromReactivate || expectedDateStr == "" )) {

        if (expectedDateStr == "") {
            binding.startDateError.visibility = View.VISIBLE
            binding.startDateError.text = getString(R.string.please_select_the_expected_start_date)
            isValidated = false
        }else{
            val expectedDate = DateTimeUtils.parseDate(expectedDateStr)
            val today = Calendar.getInstance().time

           if (expectedDate.before(today)) {
                binding.startDateError.text = getString(R.string.start_date_cannot_be_in_the_past)
                binding.startDateError.visibility = View.VISIBLE
           }
        }

        binding.txtExpectedDate.setTextColor(
            ContextCompat.getColor(
                this,
                R.color._d72b27
            )
        )
        scrollToPosition(binding.expectedStDateLayout, binding.scrollView)
        //  return
        isValidated = false
    }

    }catch (ex:Exception){
        Log.e(TAG, "Job form validation failed", ex)
    }
        return isValidated
 }

    // `internal`: called by handleClick (EditJobClicks.kt) on Done (AN-27).
