package ai.maidmatch.ui.worker.activities

import ai.maidmatch.utils.setBackgroundRes

import ai.maidmatch.R
import ai.maidmatch.adapters.RecyclerViewAdapter
import ai.maidmatch.api.request.ProfileRequest
import ai.maidmatch.base.BaseActivity
import ai.maidmatch.databinding.ActivityStep3Binding
import ai.maidmatch.interfaces.OnItemClickListener
import ai.maidmatch.models.LoginResponse
import ai.maidmatch.models.RolesResponse
import ai.maidmatch.`object`.Constants
import ai.maidmatch.`object`.FontManager
import ai.maidmatch.`object`.IntentSerializationHelper.serializedExtra
import ai.maidmatch.`object`.IntentSerializationHelper.withSerialized
import ai.maidmatch.utils.DutySelectionState
import ai.maidmatch.utils.DutySelectionState.Companion.isAllUnSelectedChildDuties
import ai.maidmatch.utils.DutySelectionState.Companion.isAllUnSelectedElderlyDuties
import ai.maidmatch.utils.DutySelectionState.Companion.selectedChildAgeList
import ai.maidmatch.utils.DutySelectionState.Companion.selectedChildAgeListIds
import ai.maidmatch.utils.DutySelectionState.Companion.selectedChildCareDuties
import ai.maidmatch.utils.DutySelectionState.Companion.selectedChildCareDutiesIds
import ai.maidmatch.utils.DutySelectionState.Companion.selectedElderlyCareDuties
import ai.maidmatch.utils.DutySelectionState.Companion.selectedElderlyCareDutiesIds
import ai.maidmatch.utils.DutySelectionState.Companion.selectedHouseholdChoresIds
import ai.maidmatch.utils.Utils
import ai.maidmatch.utils.observeResource
import ai.maidmatch.viewmodel.ApiViewModel
import ai.maidmatch.viewmodel.UserViewModel
import android.content.Intent
import android.os.Bundle
import android.text.Editable
import android.text.TextWatcher
import android.view.View
import androidx.activity.OnBackPressedCallback
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.widget.AppCompatTextView
import androidx.core.content.ContextCompat
import androidx.core.view.isVisible
import androidx.databinding.DataBindingUtil
import androidx.lifecycle.ViewModelProvider
import androidx.recyclerview.widget.GridLayoutManager
import androidx.recyclerview.widget.RecyclerView
import androidx.transition.TransitionManager

/** Profile-response → form population extracted from [Step3Activity] (AN-27). Verbatim internal extension. */
internal fun Step3Activity.setProfileData(dataObject: LoginResponse?) {
        roleID = dataObject!!.worker!!.role!!

        if (dataObject.worker.skill.isNotEmpty()) {
          //  putIntDataInPreferences(Constants.PREFERENCE_KEY_LOGIN_STEP, dataObject.worker.step)
            skillsCount = 0

            for (skillItem in dataObject.worker.skill) {
                for (item in skillList) {
                    if (skillItem.id == item.id) {
                        item.isSelect = true
                        skillsCount++
                        when (item.id) {
                            10 -> {
                                isCook = true
                            }
                            1, 2, 3 -> {
                                isChildCare =true
                            }
                            5 -> {
                                isElderCare = true
                            }
                        }
                    }
                }
            }
            if(skillsCount<=5) {
                for (items in skillList) {
                    items.itemsSelected = false
                }
                //noinspection NotifyDataSetChanged
                skillsAdapter.notifyDataSetChanged()
            }
            else if(skillsCount==6) {
                for (items in skillList) {
                    items.itemsSelected = !items.isSelect
                }
                //noinspection NotifyDataSetChanged
                skillsAdapter.notifyDataSetChanged()
            }
            else{
                for (items in skillList) {
                    items.itemsSelected = !items.isSelect
                }
                //noinspection NotifyDataSetChanged
                skillsAdapter.notifyDataSetChanged()
            }

            if (dataObject.worker.cooking.isNotEmpty()) {
                cookingList.clear()
                cookingList.addAll(dataObject.worker.cooking)
            }
            selectedHouseholdChoresIds =""
            selectedChildAgeListIds =""
            selectedElderlyCareDutiesIds =""
            selectedChildCareDutiesIds =""

            selectedChildAgeListIds = dataObject.worker.childCareAgeIds.toString()
            selectedElderlyCareDutiesIds = dataObject.worker.elderlyCareDutyIds.toString()
            selectedChildCareDutiesIds= dataObject.worker.childCareDutyIds.toString()
            selectedHouseholdChoresIds = dataObject.worker.householdChoresId.toString()

            if(dataObject.worker.ageOfElder!=null) {
                ageOfElder = dataObject.worker.ageOfElder
                DutySelectionState.savedAgeOfElder = ageOfElder
            }

            if(!fromFilter){
                    if (skillsCount == 0) {
                        binding.layoutNext.btnNext.text = resources.getString(R.string.confirm_skills)
                    } else {
                        binding.layoutNext.btnNext.text =
                            buildString {
                                append(resources.getString(R.string.confirm_))
                                append(skillsCount)
                                append(resources.getString(R.string._skill))
                            }
                    }
                }

            binding.layoutNext.btnNext.visibility = View.VISIBLE
            updateSkillConfirmButton()

        }
        else {
            if(roleID ==2) {
                for (items in skillList) {
                    if (items.name == getString(R.string.driving)) {
                        skillsCount = 1
                        items.isSelect = true
                    }
                }
            }
            //noinspection NotifyDataSetChanged
            skillsAdapter.notifyDataSetChanged()
            if(!fromFilter){
                if (skillsCount == 0) {
                    binding.layoutNext.btnNext.text = resources.getString(R.string.confirm_skills)
                } else {
                    binding.layoutNext.btnNext.text =
                        buildString {
                            append(resources.getString(R.string.confirm_))
                            append(skillsCount)
                            append(resources.getString(R.string._skill))
                        }
                }
            }
            binding.layoutNext.btnNext.visibility = View.VISIBLE
            updateSkillConfirmButton()
            selectedHouseholdChoresIds =""
            selectedChildAgeListIds =""
            selectedElderlyCareDutiesIds =""
            selectedChildCareDutiesIds =""

            selectedChildAgeListIds = dataObject.worker.childCareAgeIds.toString()
            selectedElderlyCareDutiesIds = dataObject.worker.elderlyCareDutyIds.toString()
            selectedChildCareDutiesIds= dataObject.worker.childCareDutyIds.toString()
            selectedHouseholdChoresIds = dataObject.worker.householdChoresId.toString()
        }
    }
