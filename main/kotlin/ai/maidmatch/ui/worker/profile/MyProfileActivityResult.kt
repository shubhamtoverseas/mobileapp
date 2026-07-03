package ai.maidmatch.ui.worker.profile

import ai.maidmatch.R
import ai.maidmatch.api.request.ProfileRequest
import ai.maidmatch.models.RolesResponse
import ai.maidmatch.`object`.Constants
import ai.maidmatch.`object`.IntentSerializationHelper.serializedExtra
import ai.maidmatch.`object`.TAG
import ai.maidmatch.utils.DateTimeUtils
import ai.maidmatch.utils.Utils
import android.util.Log
import android.view.View
import androidx.activity.result.ActivityResult
import androidx.core.content.ContextCompat
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Handles every startActivityForResult callback for [MyProfileFragment] — the big
 * `when (result.resultCode)` switch that used to live inline in the `resultLauncher` property.
 */
internal fun MyProfileFragment.handleProfileActivityResult(result: ActivityResult) {
    when (result.resultCode) {
        1001 -> {
            init()
        }
        2004-> {
            result.data?.let { intent ->
                if (intent.hasExtra(Constants.INTENT_KEY_DATA)) {
             try{
                 val profileRequest = intent.serializedExtra<ProfileRequest>(Constants.INTENT_KEY_DATA) ?: return@let

                 if(profileRequest.contract_status!=null) {
                     if(currentContract.startDate==null){
                         request.experience?.get(0)?.startDate =""
                     }
                     contractId = profileRequest.contract_status!!

                     request.contract_status = contractId
                     currentContract.contract_status  = contractId
                     binding.txtContractStatus.setCompoundDrawablesWithIntrinsicBounds(0,0,0,0)
                     binding.txtContractStatus.setTextColor(requireActivity().getColor(R.color._898989))
                     binding.txtContractStatus.text = ContextCompat.getString(requireContext(),R.string.current_contract)
                     binding.txtContractStatusValus.text = Utils.getNamesFromIds(
                         contractId.toString(),
                         statusList
                     ).replace("\n"," ")
                     request.contractStatusChangeReason= profileRequest.contractStatusChangeReason
                     request.contractStatusChangeReasonType = profileRequest.contractStatusChangeReasonType
                  if(request.experience?.get(0)?.id!=null) {
                      request.experience?.get(0)?.contract_status =
                          profileRequest.contract_status

                      if(profileRequest.terminated_reason!=null){
                          request.experience?.get(0)?.terminated_reason = profileRequest.terminated_reason!!.toString()
                          currentContract.terminated_reason  = profileRequest.terminated_reason.toString()
                      }

                      if(profileRequest.contract_end_date!=null) {
                          request.contract_end_date = profileRequest.contract_end_date
                          request.experience?.get(0)?.contract_end_date =
                              profileRequest.contract_end_date
                          currentContract.contract_end_date =
                              profileRequest.contract_end_date

                      }
                      else if(profileRequest.activeContract==1){
                          val todayDate = SimpleDateFormat(
                              Constants.DATE_FORMAT_yyyy_mm_dd,
                              Locale.US
                          ).format(Date())

                          request.contract_end_date = todayDate
                          request.experience?.get(0)?.contract_end_date = todayDate
                          currentContract.contract_end_date = todayDate
                      }

                      if(profileRequest.contract_status ==1){
                          binding.txtEndDate.visibility = View.VISIBLE
                          binding.txtEndDateValue.visibility = View.VISIBLE
                          binding.txtEndDateValue.isClickable = false
                          binding.endDateArrow.visibility = View.GONE
                          binding.visaExpiryDash.visibility = View.VISIBLE
                          binding.txtEndDate.text = getString(R.string.visa_expire_date)
                          profileRequest.visa_expiry_date?.let { expiryDate ->
                              visaExpiryDate = expiryDate
                              binding.txtEndDateValue.text = DateTimeUtils.getDateFromUTCString(
                                  expiryDate,
                                  Constants.DATE_FORMAT_yyyy_mm_dd,
                                  Constants.DATE_FORMAT_dd_MMMM_yyyy
                              )
                              resetEndDateField(R.dimen._10sdp, R.color.black, View.GONE)

                              binding.viewErrorEndate.visibility = View.GONE
                              binding.txtEndDate.setTextColor(
                                  ContextCompat.getColor(
                                      requireContext(),
                                      R.color._898989
                                  )
                              )

                              //   workExperiencesList[0].visa_expiry_date = expiryDate
                              request.visa_expiry_date = expiryDate
                              currentContract.visa_expiry_date  = expiryDate
                              currentContract.endDate = expiryDate
                              currentContract.contract_end_date = expiryDate

                              request.experience?.get(0)?.visa_expiry_date = expiryDate
                              request.experience?.get(0)?.endDate = expiryDate
                              request.experience?.get(0)?.contract_end_date = expiryDate
                          }
                          if (profileRequest.exceptReleasedEarly == 1) {
                              request.exceptReleasedEarly = 1
                              profileRequest.earlyReleaseDate?.let { earlyReleaseDate ->
                                  request.earlyReleaseDate = earlyReleaseDate
                                  workExperiencesList[0].apply {
                                      exceptReleasedEarly = 1
                                      this.earlyReleaseDate = earlyReleaseDate
                                  }
                                  currentContract.earlyReleaseDate  = earlyReleaseDate
                                  request.experience?.get(0)?.earlyReleaseDate = earlyReleaseDate

                              }
                          } else {
                              request.exceptReleasedEarly = 0
                              request.earlyReleaseDate = null
                              currentContract.exceptReleasedEarly = 0
                          }
                      }
                      else{
                          binding.txtEndDate.visibility = View.VISIBLE
                          binding.txtEndDateValue.visibility = View.VISIBLE
                          binding.txtEndDateValue.isClickable = false
                          binding.endDateArrow.visibility = View.GONE
                          binding.visaExpiryDash.visibility = View.VISIBLE
                          binding.txtEndDate.text = getString(R.string.contract_end_date)
                          currentContract.contract_end_date?.let { expiryDate ->
                              currentContract.endDate = expiryDate
                              binding.txtEndDateValue.text = DateTimeUtils.getDateFromUTCString(
                                  expiryDate,
                                  Constants.DATE_FORMAT_yyyy_mm_dd,
                                  Constants.DATE_FORMAT_dd_MMMM_yyyy
                              )
                              currentContract.endDate  = expiryDate
                              currentContract.contract_end_date = expiryDate
                              binding.viewErrorEndate.visibility = View.GONE
                              binding.txtEndDate.setTextColor(
                                  ContextCompat.getColor(
                                      requireContext(),
                                      R.color._898989
                                  )
                              )
                              visaExpiryDate =""
                              mEarlyReleaseDate =""
                              mExceptReleasedEarly = 0
                              request.visa_expiry_date = null
                              request.earlyReleaseDate = null
                              request.exceptReleasedEarly = 0
                              currentContract.earlyReleaseDate = null
                              currentContract.visa_expiry_date = null
                              currentContract.exceptReleasedEarly = 0
                          }
                      }
                  }

                     if(currentContract.workLocation!=null && currentContract.startDate!=null && currentContract.startDate!=""){
                         currentContract.startDate?.length?.let {
                             if(it>7){
                                 currentContract.startDate = currentContract.startDate?.take(7)
                             }
                         }
                         val startEndDate = DateTimeUtils.getDateFromUTCString(currentContract.startDate,
                             Constants.DATE_FORMAT_YYYY_MM,
                             Constants.DATE_FORMAT_MMMM_YYYY) + " - " +
                                 DateTimeUtils.getDateFromUTCString(currentContract.contract_end_date,
                                     Constants.DATE_FORMAT_yyyy_mm_dd,
                                     Constants.DATE_FORMAT_MMMM_YYYY)

                         binding.txtCurrentContractValues.text = buildString {
                             append(currentContract.workLocation!!.name)
                             append("\n")
                             append(startEndDate)
                         }
                         binding.txtCurrentContract.setTextColor(requireContext().getColor(R.color._898989))
                         binding.txtCurrentContract.setCompoundDrawablesWithIntrinsicBounds(0,0,0,0)
                     }else{
                         binding.txtCurrentContract.setTextColor(requireContext().getColor(R.color.red))
                         binding.txtCurrentContract.text =
                             ContextCompat.getString(requireContext(),R.string.current_contract)+"*"
                       binding.txtCurrentContract.setCompoundDrawablesWithIntrinsicBounds(0,0,R.drawable.ic_expand_down_light,0)
                     }

                     initCompleteProfileUpdateAPI()

                 }
             }catch(ex:Exception){
                 Log.e(TAG, "Failed to apply contract-status result in MyProfile", ex)
             }
         }
    }
 }
        1003 -> {
            if (result.data!!.hasExtra(Constants.INTENT_KEY_DATA)) {
                request.weight_measurement =
                    result.data!!.getStringExtra(Constants.INTENT_KEY_DATA)
            }
            if (result.data!!.hasExtra(Constants.INTENT_KEY_DATA_TWO)) {
                request.weight =
                    result.data!!.getIntExtra(Constants.INTENT_KEY_DATA_TWO, 1)
            }
            binding.txtWeightValue.text =
                buildString {
                    append(request.weight.toString())
                    append(" ")
                    append(resources.getString(R.string.kg))
                }
        }
        1004 -> {
            if (result.data!!.hasExtra(Constants.INTENT_KEY_DATA_TWO)) {
                request.work_experience =
                    result.data!!.getIntExtra(Constants.INTENT_KEY_DATA_TWO, 1)
                binding.txtYearExpValue.text = request.work_experience.toString()
            }else{
                binding.txtYearExpValue.text ="0"
            }
        }
        1005 -> {
            if (result.data!!.hasExtra(Constants.INTENT_KEY_DATA)) {
                val selectedList = result.data!!
                    .serializedExtra<ArrayList<RolesResponse>>(Constants.INTENT_KEY_DATA) ?: arrayListOf()

                val selectedSkills = selectedList.filter { it.isSelect }
                request.skills = ArrayList(selectedSkills.map { it.id })

                val name = selectedSkills.joinToString(", ") {
                    it.name.split("|")[0]
                }

                isCooking = Utils.isCook(selectedList)
                isChildCare = Utils.isChildCare(selectedList)
                isElderCare = Utils.isElderlyCare(selectedList)
                openDialog = ""

                // Cooking Section
                if (isCooking) {
                    binding.txtCooking.visibility = View.VISIBLE
                    binding.txtCookingValue.visibility = View.VISIBLE
                    binding.imvExpendCooking.visibility = View.VISIBLE
                    binding.cookingDash.visibility = View.VISIBLE
                }
                else {
                    binding.txtCooking.visibility = View.GONE
                    binding.txtCookingValue.visibility = View.GONE
                    binding.txtCookingValue.text = ""
                    binding.imvExpendCooking.visibility = View.GONE
                    binding.cookingDash.visibility = View.GONE
                    request.cooking = arrayListOf()
                }
                // Child Care Section
                if (isChildCare) {
                    binding.txtChildCare.visibility = View.VISIBLE
                    binding.txtChildCareValue.visibility = View.VISIBLE
                    binding.imvExpendBabyCare.visibility = View.VISIBLE
                    binding.childCareDash.visibility = View.VISIBLE

                    if (binding.txtChildCareValue.text.isNullOrEmpty()) {
                        binding.txtChildCareValue.text = ""
                        request.child_care_duty_ids = ""
                        request.child_care_age_ids = ""
                        binding.txtElderlyCareValue.text = ""
                    }
                }
                else {
                    binding.txtChildCare.visibility = View.GONE
                    binding.txtChildCareValue.visibility = View.GONE
                    binding.imvExpendBabyCare.visibility = View.GONE
                    binding.childCareDash.visibility = View.GONE
                    request.child_care_duty_ids = ""
                    request.child_care_age_ids = ""
                }

                // Elder Care Section
                if (isElderCare) {
                    binding.txtElderly.visibility = View.VISIBLE
                    binding.txtElderlyCareValue.visibility = View.VISIBLE
                    binding.imvExpendElderly.visibility = View.VISIBLE
                    binding.elderlyCategoryDash.visibility = View.VISIBLE

                    if (binding.txtElderlyCareValue.text.isNullOrEmpty()) {
                        request.age_of_elder = 0
                        request.elderly_care_duty_ids = ""
                        binding.txtElderlyCareValue.text = ""
                    }
                } else {
                    binding.txtElderly.visibility = View.GONE
                    binding.txtElderlyCareValue.visibility = View.GONE
                    binding.imvExpendElderly.visibility = View.GONE
                    binding.elderlyCategoryDash.visibility = View.GONE
                    request.age_of_elder = 0
                    request.elderly_care_duty_ids = ""
                }

                // Skills Text
                binding.txtMySkillsValue.text = name
                binding.viewErrorSkills.visibility = View.GONE
                binding.txtMySkills.setTextColor(
                    ContextCompat.getColor(requireContext(), R.color._898989)
                )
            }

        }
        1007 -> {
            val list: ArrayList<RolesResponse>
            if (result.data!!.hasExtra(Constants.INTENT_KEY_DATA)) {
                var name = ""
                list = result.data!!.serializedExtra<ArrayList<RolesResponse>>(Constants.INTENT_KEY_DATA) ?: arrayListOf()
                request.cooking = arrayListOf()
                for (item in list) {
                    if (item.isSelect) {
                        request.cooking!!.add(item.id)
                        name = if (item.name.contains("|")) {
                            name + item.name.split("|")[0] + ", "
                        } else {
                            name + item.name + ", "
                        }
                    }
                }
                if (name.isNotEmpty()) {
                    name = name.dropLast(2)
                }
                binding.txtCooking.setTextColor(
                    ContextCompat.getColor(
                        requireContext(),
                        R.color._898989
                    )
                )
                binding.txtCookingValue.text = name
                binding.viewErrorCooking.visibility = View.GONE
            }
        }
        1009 -> {
            if (result.data!!.hasExtra(Constants.INTENT_KEY_DATA)) {
                val name = result.data!!.getStringExtra(Constants.INTENT_KEY_DATA)
                binding.txtAnythingValue.text = name
                binding.viewErrorAnything.visibility = View.GONE
                request.anything = name.toString()
            }
        }
        10011 -> {
            if (result.data!!.hasExtra(Constants.INTENT_KEY_DATA)) {
                val college = result.data!!.getStringExtra(Constants.INTENT_KEY_DATA)
                val study = result.data!!.getStringExtra(Constants.INTENT_KEY_DATA_TWO)
                binding.txtCollegeValue.text = college
                binding.viewErrorCollege.visibility = View.GONE
                request.college_name = college
                request.college_study = study
                binding.txtCollege.setTextColor(
                    ContextCompat.getColor(
                        requireContext(),
                        R.color._898989
                    )
                )
            }
        }
    }
}
