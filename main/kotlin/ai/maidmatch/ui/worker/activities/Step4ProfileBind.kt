package ai.maidmatch.ui.worker.activities

import ai.maidmatch.R
import ai.maidmatch.adapters.RecyclerViewAdapter
import ai.maidmatch.api.request.ExperienceRequest
import ai.maidmatch.api.request.ProfileRequest
import ai.maidmatch.api.response.InternalStatus
import ai.maidmatch.base.BaseActivity
import ai.maidmatch.databinding.ActivityStep4Binding
import ai.maidmatch.interfaces.OnItemClickListener
import ai.maidmatch.models.BaseModel
import ai.maidmatch.models.ExperienceItem
import ai.maidmatch.models.LoginResponse
import ai.maidmatch.models.RolesResponse
import ai.maidmatch.`object`.Constants
import ai.maidmatch.`object`.ExperienceValidator
import ai.maidmatch.`object`.FontManager
import ai.maidmatch.`object`.IntentSerializationHelper.serializedExtra
import ai.maidmatch.`object`.IntentSerializationHelper.withSerialized
import ai.maidmatch.`object`.TAG
import ai.maidmatch.ui.worker.ContractEndDateActivity
import ai.maidmatch.ui.worker.activities.Step3Activity.Companion.expCount
import ai.maidmatch.ui.worker.activities.Step3Activity.Companion.expLocalCount
import ai.maidmatch.utils.DateTimeUtils
import ai.maidmatch.utils.Utils
import ai.maidmatch.utils.observeResource
import ai.maidmatch.utils.setBackgroundRes
import ai.maidmatch.viewmodel.ApiViewModel
import ai.maidmatch.viewmodel.UserViewModel
import android.app.AlertDialog
import android.content.Intent
import android.graphics.Color
import android.os.Bundle
import android.text.Editable
import android.text.TextWatcher
import android.util.Log
import android.view.View
import android.view.WindowManager
import android.widget.EditText
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import androidx.activity.OnBackPressedCallback
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.content.ContextCompat
import androidx.core.content.res.ResourcesCompat
import androidx.core.graphics.drawable.toDrawable
import androidx.core.widget.addTextChangedListener
import androidx.databinding.DataBindingUtil
import androidx.lifecycle.ViewModelProvider
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

/**
 * Profile/experience form-population extracted from [Step4Activity] (AN-27 god-class reduction):
 * setProfileData hydrates the screen from the login/profile response; setExperienceItem fills the
 * current-contract/experience fields. Verbatim relocation as internal extension functions.
 */
    internal fun Step4Activity.setProfileData(dataObject: LoginResponse?) {

        if (dataObject!!.worker != null) {

            putIntDataInPreferences(Constants.PREFERENCE_KEY_LOGIN_STEP, 4)
            currentLocationId = dataObject.worker.currentLocation!!

            putIntDataInPreferences(Constants.PREFERENCE_KEY_NATIONALITY,dataObject.worker.nationality)
            roleId = dataObject.worker.role!!

            if(dataObject.worker.visaExpiryDate!=null) {
                visaExpiryDate = dataObject.worker.visaExpiryDate!!
            }
            if(dataObject.worker.earlyReleaseDate!=null) {
                mEarlyReleaseDate = dataObject.worker.earlyReleaseDate!!
            }
            if(dataObject.worker.exceptReleasedEarly!=null) {
                mExceptReleasedEarly = dataObject.worker.exceptReleasedEarly
            }
            if(roleId==1) {
                binding.txtMyRoleValue.text = getString(R.string.helper)
                lastRole =0
                roleList[0].isSelect = true
                roleList[1].isSelect = false
            }
            else {
                binding.txtMyRoleValue.text = getString(R.string.driver)
                lastRole =1
                roleList[1].isSelect = true
                roleList[0].isSelect = false
            }
            if (roleId == 2) {
                binding.containerMain.visibility = View.VISIBLE
                binding.view3.visibility = View.VISIBLE
              }
            }

            if (dataObject.worker?.experience?.isNotEmpty() == true) {
                experienceList = dataObject.worker.experience as ArrayList<ExperienceItem>
                if(dataObject.worker.experience.isNotEmpty()) {
                    val expCountAPI  = dataObject.worker.experience.size

                    expCount = expCountAPI
                    expLocalCount = expCount
                }
                for (item in dataObject.worker.experience) {
                       if (item.current_contract == 1) {
                          currentContract = item
                        }
                    }
                 setExperienceItem(currentContract)

                // Save exp count for session restore
                putIntDataInPreferences("KEY_EXP_COUNT", experienceList.size)

                }
           validationDone()
    }

    internal fun Step4Activity.setExperienceItem(currentContractItem: ExperienceItem) {
        enableLoadingBar(false)
        try {
            val currentExperienceId = currentContractItem.id ?: currentContractItem.experience_id
            if (currentExperienceId != null && currentContractItem.current_contract!=0) {
                experienceId = currentExperienceId
            }
            if(currentContractItem.endDate==null && currentContractItem.contract_status ==null ){
                fillContractStatus()
            }
            else if(currentContractItem.contract_status!= 0){
                if(currentContractItem.contract_status == 1){
                    if(currentContractItem.visa_expiry_date!=null && currentContractItem.visa_expiry_date!=""){
                        visaExpiryDate = currentContractItem.visa_expiry_date!!
                        binding.txtVisaExpiryDate.visibility = View.VISIBLE
                        binding.visaExpiryDateTitle.visibility = View.VISIBLE
                        binding.txtVisaExpiryDate.text =
                            DateTimeUtils.getDateFromUTCString(
                                currentContractItem.visa_expiry_date,
                                Constants.DATE_FORMAT_yyyy_mm_dd,
                                Constants.DATE_FORMAT_dd_MMMM_yyyy
                            )


                    binding.txtContractStatusValue.visibility = View.VISIBLE
                    binding.txtContractStatusValue.text =getContractStatusNameById(currentContractItem.contract_status!!)
                    //      binding.txtContractStatusValue.text = currentContractItem.contractStatusInfo!!.name

                    if(currentContractItem.exceptReleasedEarly!=null){
                        if(currentContractItem.earlyReleaseDate!=null&& currentContractItem.earlyReleaseDate!=""){
                            mExceptReleasedEarly = 1
                            mEarlyReleaseDate = currentContractItem.earlyReleaseDate!!
                            binding.txtEarlyReleaseDate.visibility = View.VISIBLE
                            binding.earlyReleaseDateTitile.visibility = View.VISIBLE
                            binding.txtEarlyReleaseDate.text = DateTimeUtils.getDateFromUTCString(
                                currentContractItem.earlyReleaseDate!!,
                                Constants.DATE_FORMAT_yyyy_mm_dd,
                                Constants.DATE_FORMAT_dd_MMMM_yyyy
                            )
                        }

                    }
                        contractStatusValid = true
                    }
                    else{
                        fillContractStatus()
                    }

                }
                else{
                    binding.txtContractStatusValue.text = getContractStatusNameById(currentContractItem.contract_status!!)
                    if(currentContractItem.contract_status == 5){
                        if(currentContractItem.terminated_reason!=""){
                            terminatedReason =  currentContractItem.terminated_reason!!.toInt()
                            binding.visaExpiryDateTitle.text = getString(R.string.termination_reason)
                            binding.txtVisaExpiryDate.text = getTerminatedReasonName(currentContractItem.terminated_reason!!.toInt())
                        }
                    }else{
                        binding.visaExpiryDateTitle.visibility = View.GONE
                        binding.txtVisaExpiryDate.visibility = View.GONE
                    }
                    binding.txtEarlyReleaseDate.visibility = View.VISIBLE
                    binding.earlyReleaseDateTitile.visibility = View.VISIBLE
                    binding.earlyReleaseDateTitile.text = getString(R.string.contract_end_date)

                    val contractEndDateValue = currentContractItem.contract_end_date
                        ?: currentContractItem.endDate
                    binding.txtEarlyReleaseDate.text =
                        DateTimeUtils.getDateFromUTCString(
                            contractEndDateValue,
                            Constants.DATE_FORMAT_yyyy_mm_dd,
                            Constants.DATE_FORMAT_dd_MMMM_yyyy
                        )
                    contractStatusValid = true
                }
            }
            if (experienceId > 0) {
                actionStatus = "edit"
            }
            if (!currentContractItem.startDate.isNullOrEmpty()) {
                var apiDate = currentContractItem.startDate!!
                // yyyy-MM-dd
                apiStartDate = apiDate
                if (apiDate.length > 7) {
                    apiDate = apiDate.take(7)
                    apiStartDate = apiDate
                }
                val inputFormat = SimpleDateFormat("yyyy-MM", Locale.getDefault())
                val parsed = inputFormat.parse(apiDate)!!
                val month = SimpleDateFormat("MMMM", Locale.getDefault()).format(parsed)
                val year = SimpleDateFormat("yyyy", Locale.getDefault()).format(parsed)

                binding.txtMonth.text = month
                binding.txtYear.text = year

                binding.txtMonth.setBackgroundRes(R.drawable.drawable_border_primary_white_bg)

                binding.txtYear.setBackgroundRes(R.drawable.drawable_border_primary_white_bg)
            }
            else{
                binding.btnMoveToPastExp.setTextColor(getColor(R.color._7C7C7C))
                binding.btnMoveToPastExp.isClickable = false
                binding.btnMoveToPastExp.setBackgroundRes(R.drawable.drawable_button_bg_grey)
            }
            if(currentContractItem.contract_status != null && currentContractItem.contract_status != 0) {
                contractStatusId = currentContractItem.contract_status!!
                apiEndDate = when {
                    contractStatusId == 1 && !currentContractItem.visa_expiry_date.isNullOrEmpty() -> {
                        currentContractItem.visa_expiry_date!!
                    }
                    !currentContractItem.contract_end_date.isNullOrEmpty() -> {
                        currentContractItem.contract_end_date!!
                    }
                    !currentContractItem.endDate.isNullOrEmpty() -> {
                        currentContractItem.endDate!!
                    }
                    else -> ""
                }
            } else if(!currentContractItem.endDate.isNullOrEmpty()) {
                apiEndDate = currentContractItem.endDate!!
            }
            // Determine if work location is HK (check both code name and integer id)
            val isHKLocation = currentContractItem.work_country_id == "HK" ||
                    currentContractItem.work_country_id_val == 1 ||
                    (currentContractItem.work_country_id != null && locationList.any { it.code == getString(R.string.hk_country_code) && it.id.toString() == currentContractItem.work_country_id })

            if(currentContractItem.work_country_id!=null) {
                locationId = currentContractItem.work_country_id!!
                binding.txtLocationValue.setBackgroundRes(R.drawable.drawable_border_primary_white_bg)
                // Pre-select the saved country in the picker list, show its name and cache its
                // phone code so the district section behaves correctly. Accepts the id form and
                // the legacy ISO "HK".
                val hkCode = getString(R.string.hk_country_code)
                locationList.forEachIndexed { index, country ->
                    val matches = country.id.toString() == locationId ||
                            (locationId == "HK" && country.code == hkCode)
                    country.isSelect = matches
                    if (matches) {
                        lastLocation = index
                        locationCode = country.code ?: locationCode
                        binding.txtLocationValue.text = country.name
                    }
                }
            }

            // Set district from district object first (most reliable)
            if (currentContractItem.district != null) {
                districtId = currentContractItem.district.id!!
                binding.txtDistrictValue.text = currentContractItem.district.name
                binding.txtDistrictValue.setBackgroundRes(R.drawable.drawable_border_primary_white_bg)
                binding.txtDistrictValue.isClickable = true
                binding.txtDistrictValue.isEnabled = true
                binding.txtDistrictValue.visibility = View.VISIBLE
                binding.txtTitleDistrict.visibility = View.VISIBLE
            }
            // Fallback: use district_id to look up in districtList
            else if (isHKLocation && currentContractItem.district_id != null
                && currentContractItem.district_id != -1 && currentContractItem.district_id != 0) {
                districtId = currentContractItem.district_id!!
                for (items in districtList) {
                    if (items.id == districtId) {
                        binding.txtDistrictValue.text = items.name
                        binding.txtDistrictValue.setBackgroundRes(R.drawable.drawable_border_primary_white_bg)
                        binding.txtDistrictValue.isClickable = true
                        binding.txtDistrictValue.isEnabled = true
                        binding.txtDistrictValue.visibility = View.VISIBLE
                        binding.txtTitleDistrict.visibility = View.VISIBLE
                        break
                    }
                }
            }
            if (currentContractItem.employerNationalityInfo != null ) {
                nationalityId = currentContractItem.employerNationalityInfo.id!!
                nationalityList.forEachIndexed { index, element ->
                    if (element.id == nationalityId) {
                        element.isSelect = true
                        lastNationality = index
                    }
                }
                binding.txtNationalityValue.text = nationalityList[lastNationality].name
                binding.txtNationalityValue.setBackgroundRes(R.drawable.drawable_border_primary_white_bg)
            } else{
                binding.btnMoveToPastExp.setTextColor(getColor(R.color._7C7C7C))
                binding.btnMoveToPastExp.isClickable = false
                binding.btnMoveToPastExp.setBackgroundRes(R.drawable.drawable_button_bg_grey)
            }
            languageId = currentContractItem.spoken_language!!
            if(languageId.isNotEmpty()) {
                if (!languageId.contains(",")) {
                    lastLanguage = languageId.toInt() - 1
                }
                val ids = languageId.split(",")
                var names = ""
                for (role in languageList) {
                    for (id in ids) {
                        if (role.id == id.toInt()) {
                            role.isSelect = true
                            //   languageMap[role.id] = role.name
                            names = names + role.name + ", "
                        }
                    }
                }
                if (names.isNotEmpty()) {
                    names = names.dropLast(2)
                }
                binding.txtLanguageValue.text = names
                binding.txtLanguageValue.setBackgroundRes(R.drawable.drawable_border_primary_white_bg)
            }
            else{
                binding.btnMoveToPastExp.setTextColor(getColor(R.color._7C7C7C))
                binding.btnMoveToPastExp.isClickable = false
                binding.btnMoveToPastExp.setBackgroundRes(R.drawable.drawable_button_bg_grey)
            }
            familyId = currentContractItem.family_size!!
            if(familyId>0){
                if (familyId == 21) {
                    familyId = 20
                }
                lastFamily = familyId - 1
                for (role in familyList) {
                    role.isSelect = role.id == familyId
                }
                binding.txtFamilyValue.text = familyList[lastFamily].name
                binding.txtFamilyValue.setBackgroundRes(R.drawable.drawable_border_primary_white_bg)
                binding.edtSize.setText(currentContractItem.houseSize.toString())
            } else{
                binding.btnMoveToPastExp.setTextColor(getColor(R.color._7C7C7C))
                binding.btnMoveToPastExp.isClickable = false
                binding.btnMoveToPastExp.setBackgroundRes(R.drawable.drawable_button_bg_grey)
            }

            if(currentContract.main_duties!!.isNotEmpty()){
                isMainDuties = true
                dutiesIds.clear()
                for (idsItem in currentContract.main_duties!!) {
                    dutiesIds.add(idsItem)
                }
                if (dutiesIds.contains(10)) {
                    if(currentContract.cooking!=null) {
                        cookingIds = currentContract.cooking!!
                    }
                }
                binding.imvCheck.visibility = View.VISIBLE
            }
            else if (currentContract.duty!!.isNotEmpty()) {
                isMainDuties = true
                dutiesIds.clear()
                for (idsItem in currentContract.duty!!) {

                    dutiesIds.add(idsItem.duty_id!!)
                }
                if (dutiesIds.contains(10)) {
                    cookingIds = currentContract.cooking!!
                }
                binding.imvCheck.visibility = View.VISIBLE
            }

            else {
                    isMainDuties = false
                    binding.imvCheck.visibility = View.GONE
                    binding.btnMoveToPastExp.setTextColor(getColor(R.color._7C7C7C))
                    binding.btnMoveToPastExp.isClickable = false
                    binding.btnMoveToPastExp.setBackgroundRes(R.drawable.drawable_button_bg_grey)

            }


        }catch (e: Exception){
            Log.e(TAG,"exp load error "+e.message)
        }

        validationDone()
        if(shiftExpRequest.experience_id!=null) {
            experienceId = shiftExpRequest.experience_id!!
        }
    }
