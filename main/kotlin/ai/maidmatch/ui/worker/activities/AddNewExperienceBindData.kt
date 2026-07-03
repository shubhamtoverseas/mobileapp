package ai.maidmatch.ui.worker.activities

import ai.maidmatch.R
import ai.maidmatch.adapters.RecyclerViewAdapter
import ai.maidmatch.api.request.ProfileRequest
import ai.maidmatch.api.request.ProfileRequest.ExperienceIdRequest
import ai.maidmatch.base.BaseActivity
import ai.maidmatch.databinding.ActivityAddNewExperienceBinding
import ai.maidmatch.interfaces.OnItemClickListener
import ai.maidmatch.models.BaseModel
import ai.maidmatch.models.ExperienceItem
import ai.maidmatch.models.MyExtraData
import ai.maidmatch.models.RolesResponse
import ai.maidmatch.`object`.Constants
import ai.maidmatch.`object`.IntentSerializationHelper.serializedExtra
import ai.maidmatch.`object`.IntentSerializationHelper.withSerialized
import ai.maidmatch.`object`.TAG
import ai.maidmatch.ui.worker.ContractEndDateActivity
import ai.maidmatch.ui.worker.activities.Step3Activity.Companion.expCount
import ai.maidmatch.utils.Utils
import ai.maidmatch.utils.observeResource
import ai.maidmatch.utils.setBackgroundRes
import ai.maidmatch.viewmodel.ApiViewModel
import ai.maidmatch.viewmodel.UserViewModel
import android.content.Intent
import android.os.Bundle
import android.text.Editable
import android.text.TextWatcher
import android.util.Log
import android.view.View
import android.widget.TextView
import androidx.activity.OnBackPressedCallback
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.content.ContextCompat
import androidx.databinding.DataBindingUtil
import androidx.lifecycle.ViewModelProvider
import androidx.recyclerview.widget.LinearLayoutManager

/**
 * Binds an existing [ExperienceItem] back into the form fields of [AddNewExperienceActivity]
 * (AN-27 god-class reduction). Verbatim relocation as an internal extension function; call site
 * in the activity is unchanged.
 */
    internal fun AddNewExperienceActivity.setExperienceData(experienceItem: ExperienceItem?) {

        if (experienceItem!= null) {
            // Keep the class field in sync with the item being edited (the parameter shadows it).
            // hasDuplicateStartDate() excludes "self" from the list via this field; if it stays the
            // stale empty default (id == null), otherExperiences() can't filter self out, the
            // restored experience is compared against itself, and the Confirm button stays greyed.
            this.experienceItem = experienceItem
            actionStatus = "edit"

            if(!isLocalWorker()){
                binding.txtSTitle.text = buildString {
                    append(getString(R.string.work_experience))
                    append(" ")
                    append(expCount)
                }
                binding.txtETitle.text = buildString {
                    append(getString(R.string.work_experience))
                    append(" ")
                    append(expCount)
                }
            }
                // Delete is allowed for every past experience (WE2, WE3, …) — only the Current
                // Contract (current_contract == 1) can't be deleted. Previously gated on
                // totalCount > 1, which hid the delete icon whenever WE2 was the *only* past
                // experience (totalCount arrived as 1), so WE2 couldn't be deleted at all.
                if(experienceItem.current_contract != 1) {
                    binding.toolBar.ivRight.visibility = View.VISIBLE
                    binding.toolBar.ivRight.setBackgroundRes(R.drawable.ic_cross_new)
                }
                val workerRole = experienceItem.experience_worker_role
                if(workerRole!=null) {
                    myRoleId = workerRole
                    if (myRoleId == 1) {
                        binding.txtMyRoleValue.text = getString(R.string.helper)
                        lastRole = 0
                        roleList[0].isSelect = true
                        roleList[1].isSelect = false
                    } else {
                        binding.txtMyRoleValue.text = getString(R.string.driver)
                        lastRole = 1
                        roleList[1].isSelect = true
                        roleList[0].isSelect = false
                    }
                }
                val itemId = experienceItem.id
                val itemExpId = experienceItem.experience_id
                if (itemId != null) {
                    experienceId = itemId
                } else if (itemExpId != null) {
                    experienceId = itemExpId
                }
                val countryIdVal = experienceItem.work_country_id_val
                if (countryIdVal != null) {
                    locationIdInt = countryIdVal
                    if(locationIdInt == 853){
                        locationIdInt =0
                    }
                    validationDone()
                }
                val countryId = experienceItem.work_country_id
                if (!countryId.isNullOrEmpty()) {
                    locationId = countryId
                    // Match the saved country against the loaded country_list so the picker
                    // pre-selects it and locationCode is known for district handling.
                    syncLocationSelection()
                }

                val workLocationName = experienceItem.workLocation?.name
                    ?: experienceItem.work_country_name
                if (!workLocationName.isNullOrBlank()) {
                    binding.txtLocationValue.text = workLocationName

                    binding.txtLocationValue.setBackgroundRes(R.drawable.drawable_border_primary_bg)
                    if(workLocationName!="Hong Kong" && workLocationName!="Macau"){
                         disableMoveToContractBtn(false)
                    }
                }
                if (experienceItem.district!=null ) {
                    districtId = experienceItem.district.id ?: districtId

                    if (isHKLocationSelected()) {
                        binding.txtTitleDistrict.visibility = View.VISIBLE
                        binding.txtDistrictValue.visibility = View.VISIBLE
                        binding.txtDistrictValue.text =experienceItem.district.name
                        binding.txtDistrictValue.setBackgroundRes(R.drawable.drawable_border_primary_bg)
                        binding.txtDistrictValue.isClickable = true
                        getDistrict()
                    }
                    else{
                        binding.txtDistrictValue.isClickable = false

                        binding.txtDistrictValue.text = resources.getString(R.string.n_a)

                        binding.txtDistrictValue.setBackgroundRes(R.drawable.drawable_border_primary_bg)
                    }

                } else if (isHKLocationSelected()) {
                    // district is null but work location is HK — show district field so user can select
                    districtId = experienceItem.district_id?.takeIf { it > 0 } ?: -1
                    binding.txtTitleDistrict.visibility = View.VISIBLE
                    binding.txtDistrictValue.visibility = View.VISIBLE
                    binding.txtDistrictValue.text = ""
                    binding.txtDistrictValue.setBackgroundRes(R.drawable.editext_bg_default)
                    binding.txtDistrictValue.isClickable = true
                    binding.txtDistrictValue.isEnabled = true
                    getDistrict()
                }
                if(experienceItem.employerNationalityInfo!=null) {
                    nationalityId = experienceItem.employerNationalityInfo.id ?: nationalityId

                }

                binding.txtNationalityValue.text = experienceItem.employerNationalityInfo?.name
                binding.txtNationalityValue.background =
                    ContextCompat.getDrawable(
                        this,
                        if (experienceItem.employerNationalityInfo?.name != null)
                            R.drawable.drawable_border_primary_white_bg
                        else
                            R.drawable.editext_bg_default
                    )

                val spokenLanguage = experienceItem.spoken_language
                if (spokenLanguage != null) {
                    languageId = spokenLanguage

                    if (languageId.isNotEmpty()) {
                        if(!languageId.contains(",")){
                            lastLanguage = languageId.toInt() - 1
                        }
                        val ids = languageId.split(",")

                        var names = ""
                        for (role in languageList) {
                            for (id in ids) {
                                if(id.toInt()<10) {
                                    if (role.id == id.toInt()) {
                                        role.isSelect = true
                                    //    languageMap[role.id] = role.name
                                        names = names + role.name + ", "
                                    }
                                }
//                                else{
//                                    languageMap.remove(id.toInt())
//                                }
                            }
                        }
                        if (names.isNotEmpty()) {
                            names = names.dropLast(2)
                        }
                    binding.txtLanguageValue.text = names
                    binding.txtLanguageValue.setBackgroundRes(R.drawable.drawable_border_primary_bg)
                    }
                }
                else {
                    languageId = ""
                }
                val familySize = experienceItem.family_size
                if (familySize != null) {
                    familyId = familySize
                    if(familyList.isNotEmpty()) {
                        lastFamily = familyList.indexOfFirst {
                            it.id == familyId
                        }
                        if(lastFamily!=-1) {
                            for (role in familyList) {
                                role.isSelect = role.id == familyId
                            }
                            binding.txtFamilyValue.text = familyList[lastFamily].name
                            binding.txtFamilyValue.setBackgroundRes(R.drawable.drawable_border_primary_bg)
                        }else{
                            binding.txtFamilyValue.text = "20+"
                            binding.txtFamilyValue.setBackgroundRes(R.drawable.drawable_border_primary_bg)
                        }
                    }
                }
                val houseSizeText = experienceItem.houseSize
                    ?.takeIf { it > 0 }
                    ?.toString()
                    .orEmpty()
                isBindingExperienceData = true
                binding.edtSize.setText(houseSizeText)
                isBindingExperienceData = false
                binding.txtErrorFlat.visibility = View.GONE
                if (experienceItem.duty!=null) {
                    isMainDuties = true
                    binding.txtDutiesError.visibility = View.GONE
                    dutiesIds.clear()
                    for (idsItem in experienceItem.duty) {
                        idsItem.duty_id?.let { dutiesIds.add(it) }
                    }
                    if (dutiesIds.contains(10)) {
                        experienceItem.cooking?.let { cookingIds = it }
                    }
                    experienceItem.main_duties = dutiesIds
                    binding.imvCheck.visibility = View.VISIBLE
                }
                else {
                    isMainDuties = false

                    binding.imvCheck.visibility = View.GONE
                }
            experienceItem.visa_expiry_date?.let { visaExpiryDate = it }

            experienceItem.earlyReleaseDate?.let { mEarlyReleaseDate = it }

            experienceItem.exceptReleasedEarly?.let { mExceptReleasedEarly = it }

            val startDate = experienceItem.startDate
            if (!startDate.isNullOrEmpty()) {

                val (month, year) = splitYearMonth(startDate)

                binding.txtMonth.text = month
                binding.txtYear.text = year

                apiStartDate = startDate
                // 🔥 PRESELECT LOGIC
                lastMonth = getMonthIndex(month)
                lastYear = getYearIndex(startYearList, year)

                // restrict months for current year rule
                startMonthList.clear()
                startMonthList.addAll(getStartAllowedMonths(year.toInt()))
                binding.txtYear.setBackgroundRes(R.drawable.drawable_border_primary_bg)

                binding.txtMonth.setBackgroundRes(R.drawable.drawable_border_primary_bg)
                validationDone()
            }

            val endDate = experienceItem.endDate
            if (!endDate.isNullOrEmpty()) {

                val (month, year) = splitYearMonth(endDate)

                binding.txtEndMonth.text = month
                binding.txtEndYear.text = year

                apiEndDate = endDate
                // 🔥 PRESELECT
                lastEndMonth = getMonthIndex(month)
                lastEndYear = getYearIndex(endYearList, year)

                endMonthList.clear()
                endMonthList.addAll(getEndAllowedMonths(year.toInt()))
                binding.txtEndYear.setBackgroundRes(R.drawable.drawable_border_primary_bg)

                binding.txtEndMonth.setBackgroundRes(R.drawable.drawable_border_primary_bg)
            }

            if(apiEndDate!="") {
//                 isPastEndDate =
//                    (DateTimeUtils.getTimeInMillis(apiEndDate) / 1000) < (System.currentTimeMillis() / 1000)
                contractStatusList.clear()
                contractStatusList = generateContractStatusList(true)
            }
            if(contractStatusList.isNotEmpty()) {
                val itemContractStatus = experienceItem.contract_status
                if (itemContractStatus != null && itemContractStatus != 0) {
                    contractStatusId = itemContractStatus
                    requestBuilder.contract_status = contractStatusId
                    // Also load terminated_reason if applicable
                    val itemTerminatedReason = experienceItem.terminated_reason
                    if (contractStatusId == 5 && itemTerminatedReason != null) {
                        try {
                            terminatedReasonId = itemTerminatedReason.toInt()
                            requestBuilder.terminated_reason = terminatedReasonId
                        } catch (e: NumberFormatException) {
                            Log.e(TAG, "Invalid terminated_reason '$itemTerminatedReason'", e)
                        }
                    }
                    for (role in contractStatusList) {
                        role.isSelect = role.id == contractStatusId
                        if (role.isSelect) {
                            lastReason = contractStatusList.indexOf(role)
                        }
                    }
                    if (contractStatusList[lastReason].name.contains("|")) {
                        binding.txtReasonValue.text = contractStatusList[lastReason].name
                           /* buildString {
                                append(contractStatusList[lastReason].name.split("|")[0])
                                append(" ")
                                append(
                                    contractStatusList[lastReason].name.split(
                                        "|"
                                    )[1]
                                )
                            }*/
                    } else {
                        binding.txtReasonValue.text = contractStatusList[lastReason].name
                    }
                    binding.txtReasonValue.setBackgroundRes(R.drawable.drawable_border_primary_bg)
                    binding.txtReasonValue.isClickable = true
                    binding.txtErrorReason.visibility = View.GONE
                }
            }
        }
        binding.scrollView.visibility = View.VISIBLE
        newExperience = false
        validationDone()

        if (nationalityList.isEmpty()) {
            getNationality()
        }

    }
