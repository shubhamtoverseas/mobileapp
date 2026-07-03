package ai.maidmatch.ui.worker.profile

import ai.maidmatch.R
import ai.maidmatch.models.BaseModel
import ai.maidmatch.models.ExperienceItem
import ai.maidmatch.models.RolesResponse
import ai.maidmatch.`object`.Constants
import ai.maidmatch.`object`.IntentSerializationHelper.withSerialized
import ai.maidmatch.ui.worker.activities.AddNewExperienceActivity
import ai.maidmatch.ui.worker.activities.AddNewExperienceActivity.Companion.isAddNewExp
import ai.maidmatch.ui.worker.activities.Step3Activity.Companion.expCount
import ai.maidmatch.utils.Utils
import android.content.Intent
import android.view.View

/**
 * The RecyclerView item-selection dispatch for [MyProfileFragment]. The fragment keeps the
 * [androidx.recyclerview.widget.RecyclerView]/dialog `OnItemClickListener.onItemClick` override and
 * delegates straight here. Split out because the `when (openDialog)` switch alone was ~450 lines.
 */
internal fun MyProfileFragment.onProfileItemClick(view: View, `object`: BaseModel) {
    if (`object` is ExperienceItem) {
        val item: ExperienceItem = `object`
        when (view.id) {
            R.id.containerMain -> {

                // Locale-safe lock check (Hired / Holiday mode) — see isProfileEditingLockedByStatus.
                if (isProfileEditingLockedByStatus()) return
                if (!item.isLast) {
                    expCount = item.count
                    item.totalCount = workExperiencesList.count { experience -> !experience.isLast }

                    resultLauncher.launch(
                        Intent(activity, AddNewExperienceActivity::class.java)
                            .withSerialized(Constants.INTENT_KEY_DATA_FOUR, item)
                            .withSerialized(Constants.INTENT_KEY_DATA_FIVE, currentContract)
                            .withSerialized(Constants.INTENT_KEY_DATA_EIGHT, apiWorkExperiencesList)
                            .putExtra(Constants.INTENT_KEY_DATA_SIX, true)
                            .putExtra(Constants.INTENT_KEY_DATA_TWO, true)
                            .putExtra(Constants.INTENT_KEY_EXP_NUMBER, expCount)
                    )
                    startAct(requireContext())
                }
            }
            R.id.addNewExp -> {
                println("work exp arrow ")

                if (isProfileEditingLockedByStatus()) return
                       isAddNewExp = true
                if (!item.isLast) {
                    expCount = item.count
                    item.totalCount = workExperiencesList.count { experience -> !experience.isLast }

                    resultLauncher.launch(
                        Intent(activity, AddNewExperienceActivity::class.java)
                            .withSerialized(Constants.INTENT_KEY_DATA_FOUR, item)
                            .withSerialized(Constants.INTENT_KEY_DATA_FIVE, currentContract)
                            .withSerialized(Constants.INTENT_KEY_DATA_EIGHT, apiWorkExperiencesList)
                            .putExtra(Constants.INTENT_KEY_DATA_SIX, true)
                            .putExtra(Constants.INTENT_KEY_DATA_TWO, true)
                            .putExtra(Constants.INTENT_KEY_EXP_NUMBER, expCount)
                    )
                    startAct(requireContext())
                } else {
                    expCount = item.count
                    resultLauncher.launch(
                        Intent(activity, AddNewExperienceActivity::class.java)
                            .putExtra(Constants.INTENT_KEY_DATA_TWO, true)
                            .withSerialized(Constants.INTENT_KEY_DATA_EIGHT, apiWorkExperiencesList)
                            .putExtra(Constants.INTENT_KEY_DATA_THREE, true)
                            .putExtra(Constants.INTENT_KEY_EXP_NUMBER, expCount))
                    startAct(requireContext())
                }
            }
        }
    } else if (`object` is RolesResponse) {
        when (view.id) {
            R.id.containerMain -> {
                when (openDialog) {
                    "OpenToWork" ->{
                        handleLocationClick(`object`)
                        return
                    }
                    "Contract" -> {
                        val newIndex = statusList.indexOf(`object`)
                        if (newIndex == -1) return // or handle this case gracefully
                        val selectedStatus = statusList[newIndex]
                       if(contractId == selectedStatus.id)return

                    // Update selection
                    if (lastSelectStatus != -1 && lastSelectStatus != newIndex) {
                        statusList[lastSelectStatus].isSelect = false
                        adapterDialog.notifyItemChanged(lastSelectStatus)
                    }
                    statusList[newIndex].isSelect = true
                    adapterDialog.notifyItemChanged(newIndex)
                    lastSelectStatus = newIndex
                    contractId = selectedStatus.id
                    // Set contract name
                    binding.txtContractStatusValus.text = selectedStatus.name
                    // Update request model
                    request.contract_status = contractId
                    workExperiencesList[0].contract_status =contractId
                    // Show contract-related UI
                    setViewContractAndEndDate()
                    visaExpiryDate = ""
                    mEarlyReleaseDate = ""
                    mExceptReleasedEarly = 0
                    workExperiencesList[0].visa_expiry_date = null
                    workExperiencesList[0].earlyReleaseDate = null
                    workExperiencesList[0].exceptReleasedEarly = 0
                    request.exceptReleasedEarly = 0
                    request.earlyReleaseDate  = null
                    request.visa_expiry_date = null

                        // Dismiss dialog if showing
                        dismissChildAgeDialogIfShowing()
                    }

                    "ChildAge" -> {
                        if (lastChildAge != -1) {
                            childAgeList[lastChildAge].isSelect = false
                            adapterDialog.notifyItemChanged(lastChildAge)
                        }
                        childAgeList[childAgeList.indexOf(`object`)].isSelect = true
                        lastChildAge = childAgeList.indexOf(`object`)
                        adapterDialog.notifyItemChanged(lastChildAge)
                    }
                    "Religion" -> {
                        if (lastReligion != -1) {
                            religionList[lastReligion].isSelect = false
                            adapterDialog.notifyItemChanged(lastReligion)
                        }
                        religionList[religionList.indexOf(`object`)].isSelect = true
                        lastReligion = religionList.indexOf(`object`)
                        adapterDialog.notifyItemChanged(lastReligion)
                        request.religion = religionList[lastReligion].id
                        binding.viewErrorReligion.visibility = View.GONE
                        binding.txtReligionValue.text =
                            religionList[lastReligion].name
                        dismissChildAgeDialogIfShowing()
                    }
                    "Language" -> {
                        if (!languageList[languageList.indexOf(`object`)].isSelect) {
                            languageList[languageList.indexOf(`object`)].isSelect = true
                            languageMap[`object`.id] = `object`.name
                        } else {
                            languageList[languageList.indexOf(`object`)].isSelect = false
                            languageMap.remove(`object`.id)

                        }
                        adapterDialog.notifyItemChanged(languageList.indexOf(`object`))

                    }
                    "Course" -> {
                        if (`object`.id == 0) {
                            courseMap.clear()
                            if (!courseList[courseList.indexOf(`object`)].isSelect) {
                                for (item in courseList) {
                                    item.isSelect = false
                                }
                                courseList[courseList.indexOf(`object`)].isSelect =
                                    true
                                courseMap[`object`.id] = `object`.name
                            } else {
                                courseList[courseList.indexOf(`object`)].isSelect =
                                    false
                                courseMap.remove(`object`.id)
                            }
                            //noinspection NotifyDataSetChanged
                            adapterDialog.notifyDataSetChanged()

                        } else {
                            if (courseList[5].isSelect) {
                                courseList[5].isSelect =
                                    false
                                courseMap.clear()
                            }

                            if (!courseList[courseList.indexOf(`object`)].isSelect) {
                                courseList[courseList.indexOf(`object`)].isSelect =
                                    true
                                courseMap[`object`.id] = `object`.name
                            } else {
                                courseList[courseList.indexOf(`object`)].isSelect =
                                    false
                                courseMap.remove(`object`.id)
                            }

                            courseMap.remove(0)
                            adapterDialog.notifyItemChanged(5)
                            adapterDialog.notifyItemChanged(courseList.indexOf(`object`))
                        }
                    }
                    "Education" -> {
                        if (lastEducation != -1) {
                            educationList[lastEducation].isSelect = false
                            adapterDialog.notifyItemChanged(lastEducation)
                        }
                        educationList[educationList.indexOf(`object`)].isSelect = true
                        lastEducation = educationList.indexOf(`object`)
                        adapterDialog.notifyItemChanged(lastEducation)
                        educationId = educationList[lastEducation].id
                        request.education = educationId
                        binding.viewErrorEducation.visibility = View.GONE
                        binding.txtEducationValue.text = educationList[lastEducation].name
                        if (request.education == 4) {
                            if (response.collegeName!=null) {
                                request.college_study = response.collegeStudy
                                request.college_name = response.collegeName
                            } else {
                                request.college_study = ""
                                request.college_name = ""
                            }
                            binding.txtCollege.visibility = View.VISIBLE
                            binding.txtCollegeValue.visibility = View.VISIBLE
                            binding.imvExpendClg.visibility = View.VISIBLE
                            binding.collegeDash.visibility = View.VISIBLE
                        } else {
                            binding.txtCollege.visibility = View.GONE
                            binding.txtCollegeValue.visibility = View.GONE
                            binding.imvExpendClg.visibility = View.GONE
                            binding.collegeDash.visibility = View.GONE
                        }
                        dismissChildAgeDialogIfShowing()
                    }
                    "DayOff" -> {
                        binding.viewErrorDayOff.visibility = View.GONE
                        request.day_off = `object`.id
                        if (lastDayOffId != -1) {
                            dayOffList[lastDayOffId].isSelect = false
                            adapterDialog.notifyItemChanged(lastDayOffId)
                        }
                        dayOffList[dayOffList.indexOf(`object`)].isSelect = true
                        lastDayOffId = dayOffList.indexOf(`object`)
                        adapterDialog.notifyItemChanged(lastDayOffId)
                        binding.txtDayOffValue.text =
                            dayOffList[lastDayOffId].name
                        dismissChildAgeDialogIfShowing()
                    }
                    "JobStatus" -> {
                        binding.viewErrorJobStatus.visibility = View.GONE
                        request.jobStatus = `object`.id
                        if (lastJobStatus != -1) {
                            jobStatusList[lastJobStatus].isSelect = false
                            adapterDialog.notifyItemChanged(lastJobStatus)
                        }
                        jobStatusList[jobStatusList.indexOf(`object`)].isSelect = true
                        lastJobStatus = jobStatusList.indexOf(`object`)
                        adapterDialog.notifyItemChanged(lastJobStatus)
                        binding.txtJobStatusValue.text = jobStatusList[lastJobStatus].name
                        dismissChildAgeDialogIfShowing()
                        if (Utils.isNetworkAvailableWithoutMessage(requireContext())) {
                            changeProfileStatus()
                        }
                    }
                    "Gender" -> {
                        binding.viewErrorGender.visibility = View.GONE
                        request.gender = `object`.id
                        if (lastGender != -1) {
                            genderList[lastGender].isSelect = false
                            adapterDialog.notifyItemChanged(lastGender)
                        }
                        genderList[genderList.indexOf(`object`)].isSelect = true
                        lastGender = genderList.indexOf(`object`)
                        adapterDialog.notifyItemChanged(lastGender)
                        binding.txtGenderValue.text =
                            genderList[lastGender].name
                        dismissChildAgeDialogIfShowing()
                    }
                    "Marital" -> {
                        binding.viewErrorMarital.visibility = View.GONE
                        request.marital_status = `object`.id
                        if (lastMarital != -1) {
                            maritalStatusList[lastMarital].isSelect = false
                            adapterDialog.notifyItemChanged(lastMarital)
                        }
                        maritalStatusList[maritalStatusList.indexOf(`object`)].isSelect = true
                        lastMarital = maritalStatusList.indexOf(`object`)
                        adapterDialog.notifyItemChanged(lastMarital)
                        binding.txtMaritalValue.text =
                            maritalStatusList[lastMarital].name
                        dismissChildAgeDialogIfShowing()
                    }
                    "PreferredInterviewLocation" -> {
                        binding.viewErrorPrefInterviewLocation.visibility = View.GONE
                        if (`object`.id == 0) {
                            prefInterviewLocationMap.clear()
                            if (!interviewLocationList[interviewLocationList.indexOf(`object`)].isSelect) {
                                for (item in interviewLocationList) {
                                    item.isSelect = false
                                }
                                interviewLocationList[interviewLocationList.indexOf(`object`)].isSelect =
                                    true
                                prefInterviewLocationMap[`object`.id] = `object`.name
                            } else {
                                interviewLocationList[interviewLocationList.indexOf(`object`)].isSelect =
                                    false
                                prefInterviewLocationMap.remove(`object`.id)
                            }
                            //noinspection NotifyDataSetChanged
                            adapterDialog.notifyDataSetChanged()

                        } else {
                            if (interviewLocationList[0].isSelect) {
                                interviewLocationList[0].isSelect = false
                                prefInterviewLocationMap.remove(0)
                            }
                            if (!interviewLocationList[interviewLocationList.indexOf(`object`)].isSelect) {
                                interviewLocationList[interviewLocationList.indexOf(`object`)].isSelect = true
                                prefInterviewLocationMap[`object`.id] = `object`.name
                            }
                            else {
                                interviewLocationList[interviewLocationList.indexOf(`object`)].isSelect =
                                    false
                                prefInterviewLocationMap.remove(`object`.id)
                            }
                            adapterDialog.notifyItemChanged(0)
                            adapterDialog.notifyItemChanged(interviewLocationList.indexOf(`object`))
                        }
                    }
                    "Experience" -> {
                        if (lastExperience != -1) {
                            domesticExperienceCountList[lastExperience].isSelect = false
                            adapterDialog.notifyItemChanged(lastExperience)
                        }
                        domesticExperienceCountList[domesticExperienceCountList.indexOf(`object`)].isSelect = true
                        lastExperience = domesticExperienceCountList.indexOf(`object`)
                        adapterDialog.notifyItemChanged(lastExperience)
                    }
                    "InterviewDay" -> {
                        binding.viewErrorInterviewOn.visibility = View.GONE

                        if (`object`.id == 8) {
                            interviewMap.clear()
                            if (!interviewDay[interviewDay.indexOf(`object`)].isSelect) {
                                for (item in interviewDay) {
                                    item.isSelect = false
                                }
                                interviewDay[interviewDay.indexOf(`object`)].isSelect =
                                    true
                                interviewMap[`object`.id] = `object`.name
                            } else {
                                interviewDay[interviewDay.indexOf(`object`)].isSelect =
                                    false
                                interviewMap.remove(`object`.id)
                            }
                            //noinspection NotifyDataSetChanged
                            adapterDialog.notifyDataSetChanged()

                        } else {
                            if (interviewDay[7].isSelect) {
                                interviewDay[7].isSelect =
                                    false
                                interviewMap.remove(8)
                            }
                            if (!interviewDay[interviewDay.indexOf(`object`)].isSelect) {
                                interviewDay[interviewDay.indexOf(`object`)].isSelect =
                                    true
                                interviewMap[`object`.id] = `object`.name
                            } else {
                                interviewDay[interviewDay.indexOf(`object`)].isSelect =
                                    false
                                interviewMap.remove(`object`.id)
                            }

                            interviewMap.remove(8)
                            adapterDialog.notifyItemChanged(7)
                            adapterDialog.notifyItemChanged(interviewDay.indexOf(`object`))
                        }
                    }
                }
            }

            R.id.containerMain2 -> {
                if(mySkillsTitle.text.toString() ==getString(R.string.infant_child_care)) {
                    for (role in childCareAgeList) {
                        if (role.name == `object`.name) {
                            `object`.isSelect = !`object`.isSelect
                            adapter.notifyItemChanged(childCareAgeList.indexOf(`object`))
                        }
                    }
                    for (role in childCareDutiesList) {
                        if (role.name == `object`.name) {
                            `object`.isSelect = !`object`.isSelect
                            checkBoxAdapter.notifyItemChanged(childCareDutiesList.indexOf(`object`))
                        }
                    }
                    changeButtonStatus(btnContinue,txtError)
                }
                if(mySkillsTitle.text.toString() ==getString(R.string.elderly_care)) {
                    for (role in elderCareDutiesList) {
                        if (role.id == `object`.id) {
                            `object`.isSelect = !`object`.isSelect
                            adapter.notifyItemChanged(
                                elderCareDutiesList.indexOf(
                                    `object`
                                )
                            )
                        }
                    }
                    changeButtonStatus(btnContinue,txtError)
                }
                if(mySkillsTitle.text.toString() ==getString(R.string.household_chores)) {
                    for (role in houseHoldChoresList) {
                        if (role.id == `object`.id) {
                            `object`.isSelect = !`object`.isSelect
                            adapter.notifyItemChanged(houseHoldChoresList.indexOf(`object`))
                        }
                    }
                    changeButtonStatus(btnContinue,txtError)

                }
            }
        }
    }
}
