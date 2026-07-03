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

/** Child/elderly-care + duty/age list loaders extracted from [Step3Activity] (AN-27). Verbatim internal extensions. */
internal fun Step3Activity.getChildCare(isChildCare:Boolean, recyclerView: RecyclerView) {
        if(isChildCare) {
            val childCareTaskList = listOf(
                1 to getString(R.string.task_changing_diapers),
                2 to getString(R.string.task_feeding),
                3 to getString(R.string.task_preparing_food),
                4 to getString(R.string.task_sterilizing_bottles),
                5 to getString(R.string.task_night_care_baby),
                6 to getString(R.string.task_night_care_toddler),
                7 to getString(R.string.task_special_needs_care)
            ).map { (id, name) ->
                RolesResponse().apply {
                    this.id = id
                    this.name = name
                }
            }
            childCareDutiesList.clear()
            childCareDutiesList.addAll(childCareTaskList)
            loadChildCareDuties(recyclerView)
        }
        else{
            val elderlyCareTaskList = listOf(
                1 to getString(R.string.task_assist_daily_activities),
                2 to getString(R.string.task_medication_management),
                3 to getString(R.string.task_monitoring_health),
                4 to getString(R.string.task_mobility_assistance),
                5 to getString(R.string.task_meal_preparation),
                6 to getString(R.string.task_physical_therapy),
                7 to getString(R.string.task_special_needs_elderly)
            ).map { (id, name) ->
                RolesResponse().apply {
                    this.id = id
                    this.name = name
                }
            }
            elderCareDutiesList.clear()
            elderCareDutiesList.addAll(elderlyCareTaskList)
            elderlyCareAdapter = RecyclerViewAdapter(elderCareDutiesList, this, R.layout.item_dialog_list)
            recyclerView.adapter = elderlyCareAdapter

            val selectedIds = selectedElderlyCareDutiesIds
                ?.split(",")
                ?.mapNotNull { it.trim().toIntOrNull() }
                ?.toSet()
            if(isAllUnSelectedElderlyDuties){
                elderCareDutiesList.forEach { item ->
                    item.isSelect = false
                    selectedElderlyCareDuties.add(item.id)
                }
            }
            else if (!selectedIds.isNullOrEmpty()) {
                elderCareDutiesList.forEach { item ->
                    item.isSelect = selectedIds.contains(item.id)
                }
            } else {
                elderCareDutiesList.forEach { item ->
                    item.isSelect = true
                    selectedElderlyCareDuties.add(item.id)
                }
            }
            //noinspection NotifyDataSetChanged
            elderlyCareAdapter.notifyDataSetChanged()

        }

    }

internal fun Step3Activity.loadChildCareDuties(recyclerView: RecyclerView) {
        childCheckBoxAdapter = RecyclerViewAdapter(childCareDutiesList, this, R.layout.item_dialog_list)
        recyclerView.adapter = childCheckBoxAdapter
        val selectedIds = selectedChildCareDutiesIds
            ?.split(",")
            ?.mapNotNull { it.trim().toIntOrNull() }
            ?.toSet()

        if(isAllUnSelectedChildDuties){
            childCareDutiesList.forEach { item ->
                item.isSelect = false
                selectedChildCareDuties.add(item.id)
            }
        }
        else if (!selectedIds.isNullOrEmpty() ) {
            childCareDutiesList.forEach { item ->
                item.isSelect = selectedIds.contains(item.id)
            }
        } else {
            childCareDutiesList.forEach { item ->
                item.isSelect = true
                selectedChildCareDuties.add(item.id)
            }
        }
        //noinspection NotifyDataSetChanged
        childCheckBoxAdapter.notifyDataSetChanged()
    }

internal fun Step3Activity.getChildAgeOrHouseHoldList(recyclerView: RecyclerView) {
            val ageGroupList = listOf(
                1 to getString(R.string.age_group_newborn),  // Newborn (0-1 year)
                2 to getString(R.string.age_group_infant),   // Infant (1-3 years)
                3 to getString(R.string.age_group_toddler),  // Toddler (3-5 years)
                4 to getString(R.string.age_group_child),    // Child (5-12 years)
                5 to getString(R.string.age_group_teen)      // Teen (13-18 years)
            ).map { (id, name) ->
                RolesResponse().apply {
                    this.id = id
                    this.name = name
                }
            }
            childCareAgeList.clear()
            childCareAgeList.addAll(ageGroupList)
            childCareAdapter = RecyclerViewAdapter(childCareAgeList, this, R.layout.item_dialog_age_list_card)
            recyclerView.adapter = childCareAdapter
            TransitionManager.beginDelayedTransition(recyclerView)
            val selectedIds = selectedChildAgeListIds
                ?.split(",")
                ?.mapNotNull { it.trim().toIntOrNull() }
                ?.toSet()

            if (!selectedIds.isNullOrEmpty()) {
                childCareAgeList.forEach { item ->
                    item.isSelect = selectedIds.contains(item.id)
                }
            }
           //noinspection NotifyDataSetChanged
            childCareAdapter.notifyDataSetChanged()
    }
