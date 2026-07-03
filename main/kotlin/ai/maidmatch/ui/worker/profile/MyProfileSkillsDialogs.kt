package ai.maidmatch.ui.worker.profile

import ai.maidmatch.R
import ai.maidmatch.adapters.RecyclerViewAdapter
import ai.maidmatch.models.RolesResponse
import ai.maidmatch.ui.worker.activities.ElderlyCareActivity
import ai.maidmatch.utils.Utils
import android.content.Intent
import android.view.View
import android.view.Window
import androidx.appcompat.app.AppCompatDialog
import androidx.appcompat.widget.AppCompatButton
import androidx.appcompat.widget.AppCompatImageView
import androidx.appcompat.widget.AppCompatTextView
import androidx.core.content.ContextCompat
import androidx.recyclerview.widget.RecyclerView
import androidx.transition.TransitionManager

/**
 * The full-screen skill-selection dialogs for [MyProfileFragment]: infant/child-care, household
 * chores, and elderly-care (which launches [ElderlyCareActivity]). Extracted as extensions; each
 * builds its list, binds the RecyclerView to the fragment's adapters, and writes back to `request`.
 */

internal fun MyProfileFragment.launchElderlyCare() {
    val intent = Intent(requireContext(), ElderlyCareActivity::class.java).apply {
        putExtra(ElderlyCareActivity.EXTRA_AGE_OF_ELDER, ageOfElder)
        putExtra(ElderlyCareActivity.EXTRA_SELECTED_DUTY_IDS, request.elderly_care_duty_ids ?: "")
        putExtra(ElderlyCareActivity.EXTRA_IS_ALL_UNSELECTED, false)
    }
    elderlyCareResultLauncher.launch(intent)
}
internal fun MyProfileFragment.showChildCare() {
    childAgeDialog3 = AppCompatDialog(requireContext(),R.style.FullScreenDialogWithStatusBar)
    childAgeDialog3.requestWindowFeature(Window.FEATURE_ACTION_BAR_OVERLAY)

    childAgeDialog3.setCancelable(true)
    childAgeDialog3.setContentView(R.layout.dialog_child_care)
    childAgeDialog3.findViewById<AppCompatImageView>(R.id.ivBack)?.setOnClickListener{
        childAgeDialog3.dismiss()
    }
    txtError = childAgeDialog3.findViewById<AppCompatTextView>(R.id.tvErrorMain) as AppCompatTextView
    txtError.visibility = View.INVISIBLE
    btnContinue =   childAgeDialog3.findViewById<AppCompatButton>(R.id.btnNext) as AppCompatButton
    btnContinue.text =getString(R.string.confirm)
    btnContinue.setOnClickListener {

        selectedChildAgeList.clear()
        for (item in childCareAgeList) {
            if (item.isSelect) {
                selectedChildAgeList.add(item.id)
            }else{
                selectedChildAgeList.remove(item.id)
            }
        }

        selectedChildCareDuties.clear()
        for (item in childCareDutiesList) {
            if (item.isSelect) {
                selectedChildCareDuties.add(item.id)
            }else{
                selectedChildCareDuties.remove(item.id)
            }
        }
        if(selectedChildAgeList.isNotEmpty()){
            request.child_care_age_ids = selectedChildAgeList.joinToString(separator = ", ")
        }
        if(selectedChildCareDuties.isNotEmpty()) {
            request.child_care_duty_ids = selectedChildCareDuties.joinToString(separator = ", ")
            childCareConfirmedNames = childCareDutiesList.filter { it.isSelect }.map { it.name }
            binding.txtChildCareValue.text = childCareConfirmedNames.joinToString(", ")
        }else{
            childCareConfirmedNames = listOf()
            binding.txtChildCareValue.text = ""
            selectedChildCareDuties = arrayListOf()
            request.child_care_duty_ids = ""
        }

        binding.viewErrorChildCare.visibility = View.GONE
        binding.txtChildCare.setTextColor(
            ContextCompat.getColor(
                requireContext(),
                R.color._898989
            )
        )
        childAgeDialog3.dismiss()
    }
    val recyclerView = childAgeDialog3.findViewById<RecyclerView>(R.id.child_care_age_list) as RecyclerView
    val recyclerView2 = childAgeDialog3.findViewById<RecyclerView>(R.id.child_care_duties) as RecyclerView
    mySkillsTitle =  childAgeDialog3.findViewById<AppCompatTextView>(R.id.tvTitle)  as AppCompatTextView
    mySkillsTitle.text = getString(R.string.infant_child_care)
    getChildAgeOrHouseHoldList(true, recyclerView )
    getChildCare(isChildCare,recyclerView2)
    childAgeDialog3.show()
}
internal fun MyProfileFragment.showHouseholdChores(isElderCare: Boolean) {
    if(isElderCare){
        launchElderlyCare()
    }
    else{
        childAgeDialog3 = AppCompatDialog(requireContext(),R.style.FullScreenDialogWithStatusBar)
        childAgeDialog3.requestWindowFeature(Window.FEATURE_ACTION_BAR_OVERLAY)

        childAgeDialog3.setCancelable(true)
        childAgeDialog3.setContentView(R.layout.dialog_household_chores)
        mySkillsTitle =  childAgeDialog3.findViewById<AppCompatTextView>(R.id.tvTitle)  as AppCompatTextView
        mySkillsTitle.text  = getString(R.string.household_chores)
        childAgeDialog3.findViewById<AppCompatImageView>(R.id.ivBack)?.setOnClickListener{
            childAgeDialog3.dismiss()
        }
        btnContinue =   childAgeDialog3.findViewById<AppCompatButton>(R.id.btnNext) as AppCompatButton
        btnContinue.text =getString(R.string.confirm)
        txtError = childAgeDialog3.findViewById<AppCompatTextView>(R.id.tvErrorMain) as AppCompatTextView
        txtError.visibility = View.INVISIBLE
        btnContinue.setOnClickListener {

            if (Utils.isNetworkAvailableWithoutMessage(requireContext())) {
                selectedHouseholdChores.clear()
                for (item in houseHoldChoresList) {
                    if (item.isSelect) {
                        selectedHouseholdChores.add(item.id)
                    }else{
                        selectedHouseholdChores.remove(item.id)
                    }
                }

                if(selectedHouseholdChores.isNotEmpty()){
                    request.household_chores_id = selectedHouseholdChores.joinToString(separator = ", ")
                    householdConfirmedNames = houseHoldChoresList.filter { it.isSelect }.map { it.name }
                    binding.txtHouseHoldValue.text = householdConfirmedNames.joinToString(", ")
                }else{
                    householdConfirmedNames = listOf()
                    binding.txtHouseHoldValue.text = ""
                    selectedHouseholdChores = arrayListOf()
                    request.household_chores_id = ""
                }

                binding.viewErrorHouseHoldChores.visibility = View.GONE
                binding.txtHouseHoldChores.setTextColor(
                    ContextCompat.getColor(
                        requireContext(),
                        R.color._898989
                    )
                )
                childAgeDialog3.dismiss()
            } else {
                internetDialogShow()
            }
        }
        val recyclerView = childAgeDialog3.findViewById<RecyclerView>(R.id.household_chores)

        if (recyclerView != null) {
            getChildAgeOrHouseHoldList(false,recyclerView)
        }
        childAgeDialog3.show()
    }
}
internal fun MyProfileFragment.getChildCare(isChildCare:Boolean, recyclerView: RecyclerView) {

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
        checkBoxAdapter = RecyclerViewAdapter(childCareDutiesList, this, R.layout.item_dialog_list)
        recyclerView.adapter = checkBoxAdapter

        if(request.child_care_duty_ids!=null) {
            val ids = request.child_care_duty_ids!!.split(",")
            for (role in childCareDutiesList) {
                for (id in ids) {
                    if(id != "null" && id.isNotEmpty()) {
                        if(role.id == id.trim().toInt()){
                            role.isSelect = true

                        }
                    }
                }
            }
            //noinspection NotifyDataSetChanged
            checkBoxAdapter.notifyDataSetChanged()
        }
        else{
            for (item in childCareDutiesList) {
                item.isSelect =true
                selectedChildCareDuties.add(item.id)

            }
        }
        changeButtonStatus(btnContinue,txtError)

    }else{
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
        adapter = RecyclerViewAdapter(elderCareDutiesList, this, R.layout.item_dialog_list)
        recyclerView.adapter = adapter

        if(request.elderly_care_duty_ids!=null) {
            val ids = request.elderly_care_duty_ids!!.split(",")

            for (role in elderCareDutiesList) {
                for (id in ids) {
                    if(id != "null" && id.isNotEmpty()) {
                        if(role.id == id.trim().toInt()){
                            role.isSelect = true
                        }
                    }
                }
            }
            //noinspection NotifyDataSetChanged
            adapter.notifyDataSetChanged()
        }else{
            for (item in elderCareDutiesList) {
                item.isSelect =true
                selectedElderlyCareDuties.add(item.id)

            }
        }
        changeButtonStatus(btnContinue,txtError)

    }
}
internal fun MyProfileFragment.getChildAgeOrHouseHoldList(isChildAgeList:Boolean, recyclerView: RecyclerView) {
    if (isChildAgeList) {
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
        adapter = RecyclerViewAdapter(childCareAgeList, this, R.layout.item_dialog_age_list_card)
        recyclerView.adapter = adapter
        TransitionManager.beginDelayedTransition(recyclerView)
        if(request.child_care_age_ids!=null) {
            val ids = request.child_care_age_ids!!.split(",")
            for (role in childCareAgeList) {
                for (id in ids) {
                    if(id != "null" && id.isNotEmpty()) {
                        if(role.id == id.trim().toInt()){
                            role.isSelect = true
                        }
                    }
                }
            }
            //noinspection NotifyDataSetChanged
            adapter.notifyDataSetChanged()

            changeButtonStatus(btnContinue,txtError)
        }
    }
    else {
        val householdTaskList = listOf(
            1 to getString(R.string.task_general_cleaning),
            2 to getString(R.string.task_furniture_care),
            3 to getString(R.string.task_washing_machine),
            4 to getString(R.string.task_bed_making),
            5 to getString(R.string.task_window_cleaning),
            6 to getString(R.string.task_ironing),
            7 to getString(R.string.task_sewing),
            8 to getString(R.string.task_hand_washing),
            9 to getString(R.string.task_floor_cleaning),
            10 to getString(R.string.task_vacuum_cleaning)
        ).map { (id, name) ->
            RolesResponse().apply {
                this.id = id
                this.name = name
            }
        }
        houseHoldChoresList.clear()
        houseHoldChoresList.addAll(householdTaskList)
        adapter = RecyclerViewAdapter(houseHoldChoresList, this, R.layout.item_dialog_list)
        recyclerView.adapter = adapter
        TransitionManager.beginDelayedTransition(recyclerView)

        if(request.household_chores_id!=null && request.household_chores_id != "null" && request.household_chores_id != "[]" && request.household_chores_id!!.isNotEmpty()) {
            val ids = request.household_chores_id!!.split(",")
            for (role in houseHoldChoresList) {
                for (id in ids) {
                    if(id != "null" && id.isNotEmpty()) {
                        if(role.id == id.trim().toIntOrNull()){
                            role.isSelect = true
                        }
                    }
                }
            }
            //noinspection NotifyDataSetChanged
            adapter.notifyDataSetChanged()
        }
        else{
                for (item in houseHoldChoresList) {
                    item.isSelect = true
                    selectedHouseholdChores.add(item.id)
                }

            //noinspection NotifyDataSetChanged
            adapter.notifyDataSetChanged()
        }
        changeButtonStatus(btnContinue,txtError)
    }

}
