package ai.maidmatch.ui.worker.activities

import ai.maidmatch.utils.setBackgroundRes
 
 
import ai.maidmatch.R
import ai.maidmatch.adapters.RecyclerViewAdapter
import ai.maidmatch.api.request.ProfileRequest
import ai.maidmatch.api.request.RequestBuilder
import ai.maidmatch.base.BaseActivity
import ai.maidmatch.databinding.ActivityStep1Binding
import ai.maidmatch.enums.Nationality
import ai.maidmatch.interfaces.OnItemClickListener
import ai.maidmatch.models.BaseModel
import ai.maidmatch.models.ExperienceItem
import ai.maidmatch.models.LoginResponse
import ai.maidmatch.models.RolesResponse
import ai.maidmatch.models.WorkerItem
import ai.maidmatch.`object`.Constants
import ai.maidmatch.`object`.FontManager
import ai.maidmatch.`object`.IntentSerializationHelper.serializedExtra
import ai.maidmatch.`object`.IntentSerializationHelper.withSerialized
import ai.maidmatch.ui.worker.ContractEndDateActivity
import ai.maidmatch.ui.worker.activities.AddNewExperienceActivity.Companion.isAddNewExp
import ai.maidmatch.utils.DateTimeUtils
import ai.maidmatch.utils.DutySelectionState
import ai.maidmatch.utils.Utils
import ai.maidmatch.utils.observeResource
import ai.maidmatch.viewmodel.ApiViewModel
import ai.maidmatch.viewmodel.UserViewModel
import android.content.Intent
import android.graphics.Color
import android.os.Bundle
import android.view.View
import android.view.WindowManager
import android.widget.DatePicker
import android.widget.ImageView
import android.widget.RelativeLayout
import android.widget.TextView
import androidx.activity.OnBackPressedCallback
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AlertDialog
import androidx.core.content.ContextCompat
import androidx.core.graphics.drawable.toDrawable
import androidx.databinding.DataBindingUtil
import androidx.lifecycle.ViewModelProvider
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import java.util.Calendar

/** Profile-response → form population extracted from [Step1Activity] (AN-27). Verbatim internal extension. */
internal fun Step1Activity.setProfileData(dataObject: LoginResponse?) {
        if (dataObject!!.worker != null) {
            workerItem = dataObject.worker
            if (workerItem.role == 1) {
                selectRole(helper)
            } else if (workerItem.role == 2) {
                selectRole(driver)
            }
            if (workerItem.gender != null && workerItem.gender != 0) {
                genderId = workerItem.gender!!
                genderList.forEachIndexed { index, element ->
                    if (element.id == dataObject.worker.gender) {
                        element.isSelect = true
                        genderPosition = index
                    }
                }
                binding.txtOldestChild.text = genderList[genderPosition].name
                binding.txtOldestChild.isClickable = true
                binding.txtOldestChild.setBackgroundRes(R.drawable.drawable_border_primary_white_bg)
            }
            nationalityId =dataObject.worker.nationality!!
            if(intent.hasExtra(Constants.INTENT_KEY_DATA)) {
                request = intent.serializedExtra<RequestBuilder>(Constants.INTENT_KEY_DATA)!!
                nationalityId = request.nationality!!
                if(nationalityId != getIntDataFromPreferences(Constants.PREFERENCE_KEY_NATIONALITY)){
                    binding.txtDob.text =""
                }else if (!dataObject.worker.dateOfBirth.isNullOrEmpty()) {
                    nationalityId = dataObject.worker.nationality
                    binding.txtDob.text = DateTimeUtils.getDateFromUTCString(dataObject.worker.dateOfBirth,
                        Constants.DATE_FORMAT_yyyy_mm_dd,Constants.DATE_FORMAT_dd_MM_yyyy)
                    dobValue = dataObject.worker.dateOfBirth
                    if (dobValue.isNotEmpty()) {
                        binding.txtDob.setBackgroundRes(R.drawable.drawable_border_primary_white_bg)
                    }
                }
            }
            else if (!dataObject.worker.dateOfBirth.isNullOrEmpty()) {

                    binding.txtDob.text = DateTimeUtils.getDateFromUTCString(dataObject.worker.dateOfBirth,
                        Constants.DATE_FORMAT_yyyy_mm_dd,Constants.DATE_FORMAT_dd_MM_yyyy)
                    dobValue = dataObject.worker.dateOfBirth
                    if (dobValue.isNotEmpty()) {
                        binding.txtDob.setBackgroundRes(R.drawable.drawable_border_primary_white_bg)
                    }
            }
            if (dataObject.worker.experience.isNotEmpty()) {

                currentContract = dataObject.worker.experience[0]

                if(currentContract.contractStatusInfo!=null) {
                    binding.txtContractStatus.text = currentContract.contractStatusInfo!!.name
                    contractStatusId = currentContract.contract_status!!
                    requestBuilder.contract_status = contractStatusId
                    if (contractStatusId == 1) {
                        if(currentContract.visa_expiry_date!=null) {
                            visaExpiryDate = currentContract.visa_expiry_date!!
                            requestBuilder.visa_expiry_date = visaExpiryDate
                        }
                        if (currentContract.exceptReleasedEarly == 1) {
                            mEarlyReleaseDate = currentContract.earlyReleaseDate!!
                            mExceptReleasedEarly = currentContract.exceptReleasedEarly!!
                            requestBuilder.earlyReleaseDate = mEarlyReleaseDate
                            requestBuilder.exceptReleasedEarly = mExceptReleasedEarly
                        }
                    } else {
                        if (contractStatusId == 5) {
                            if(currentContract.terminated_reason_info!=null) {
                                requestBuilder.terminated_reason =
                                    currentContract.terminated_reason_info!!.id
                                terminatedReason = requestBuilder.terminated_reason!!
                            }
                        }
                        if (currentContract.contract_end_date != null) {
                            apiEndDate = currentContract.contract_end_date!!
                            requestBuilder.contract_end_date = apiEndDate
                        }

                    }
                    binding.txtContractStatus.setBackgroundRes(R.drawable.drawable_border_primary_white_bg)
                }
            }
            if(!isLocalWorker() && dataObject.worker.earliest_can_start_date!=null){
                earliestStartDate =dataObject.worker.earliest_can_start_date
                val earliestDate = DateTimeUtils.getDateFromUTCString(earliestStartDate,
                    Constants.DATE_FORMAT_yyyy_mm_dd,Constants.DATE_FORMAT_dd_MM_yyyy)
                binding.earliestStartDateValue.setText(earliestDate)
                binding.earliestStartDateValue.setBackgroundRes(R.drawable.drawable_border_primary_white_bg)
            }
        }
    }

