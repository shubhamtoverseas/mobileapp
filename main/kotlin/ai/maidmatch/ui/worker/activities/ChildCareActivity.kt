package ai.maidmatch.ui.worker.activities
import dagger.hilt.android.AndroidEntryPoint

import ai.maidmatch.R
import ai.maidmatch.adapters.RecyclerViewAdapter
import ai.maidmatch.api.request.ProfileRequest
import ai.maidmatch.base.BaseActivity
import ai.maidmatch.interfaces.OnItemClickListener
import ai.maidmatch.models.RolesResponse
import ai.maidmatch.`object`.Constants
import ai.maidmatch.`object`.IntentSerializationHelper.serializedExtra
import ai.maidmatch.`object`.IntentSerializationHelper.withSerialized
import ai.maidmatch.utils.DutySelectionState.Companion.isAllUnSelectedChildDuties
import ai.maidmatch.utils.DutySelectionState.Companion.selectedChildAgeList
import ai.maidmatch.utils.DutySelectionState.Companion.selectedChildAgeListIds
import ai.maidmatch.utils.DutySelectionState.Companion.selectedChildCareDuties
import ai.maidmatch.utils.DutySelectionState.Companion.selectedChildCareDutiesIds
import ai.maidmatch.utils.Utils
import ai.maidmatch.utils.observeResource
import ai.maidmatch.viewmodel.ApiViewModel
import android.content.Intent
import android.os.Bundle
import android.view.View
import android.widget.Button
import android.widget.TextView
import androidx.activity.OnBackPressedCallback
import androidx.appcompat.widget.AppCompatImageView
import androidx.lifecycle.ViewModelProvider
import androidx.recyclerview.widget.RecyclerView
import androidx.transition.TransitionManager

@AndroidEntryPoint
class ChildCareActivity : BaseActivity(), OnItemClickListener<RolesResponse> {

    private lateinit var childCareAgeList: ArrayList<RolesResponse>
    private lateinit var childCareDutiesList: ArrayList<RolesResponse>
    private lateinit var childCareAdapter: RecyclerViewAdapter<RolesResponse>
    private lateinit var childCheckBoxAdapter: RecyclerViewAdapter<RolesResponse>

    private var selectedChildAgeListIdsLocal: String? = ""
    private var selectedChildCareDutiesIdsLocal: String? = ""
    private var isAllUnSelectedChildDutiesLocal = false

    // ===== Elderly care forwarding =====
    private var isElderCare = false
    private var ageOfElder = 0
    private var selectedElderlyCareDutiesIds: String? = ""
    private var isAllUnSelectedElderlyDuties = false

    // ===== Household chores forwarding (passed through to ElderlyCare) =====
    private var isHouseHoldChores = false
    private var isCook = false
    private var cookingList: ArrayList<RolesResponse> = arrayListOf()

    private lateinit var viewModel: ApiViewModel

    companion object {
        const val EXTRA_SELECTED_AGE_IDS = "extra_selected_age_ids"
        const val EXTRA_SELECTED_DUTY_IDS = "extra_selected_duty_ids"
        const val EXTRA_IS_ALL_UNSELECTED = "extra_is_all_unselected"

        // Elderly care forwarding extras
        const val EXTRA_IS_ELDER_CARE = "extra_is_elder_care"
        const val EXTRA_ELDER_AGE = "extra_elder_age"
        const val EXTRA_ELDER_DUTY_IDS = "extra_elder_duty_ids"
        const val EXTRA_ELDER_ALL_UNSELECTED = "extra_elder_all_unselected"

        // Household chores forwarding extras (passed through to ElderlyCare)
        const val EXTRA_IS_HOUSEHOLD_CHORES = "extra_is_household_chores"
        const val EXTRA_IS_COOK = "extra_is_cook"
        const val EXTRA_PROFILE_REQUEST = "extra_profile_request"
        const val EXTRA_COOKING_LIST = "extra_cooking_list"

        const val RESULT_SELECTED_AGE_IDS = "result_selected_age_ids"
        const val RESULT_SELECTED_DUTY_IDS = "result_selected_duty_ids"
        const val RESULT_IS_ALL_UNSELECTED = "result_is_all_unselected"
        const val RESULT_HAS_ELDERLY_CARE = "result_has_elderly_care"
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_child_care)
        statusBarColor(R.color.white)

        viewModel = ViewModelProvider(this)[ApiViewModel::class.java]
        observeLoaderAndError(viewModel)

        selectedChildAgeListIdsLocal = intent.getStringExtra(EXTRA_SELECTED_AGE_IDS) ?: ""
        selectedChildCareDutiesIdsLocal = intent.getStringExtra(EXTRA_SELECTED_DUTY_IDS) ?: ""
        isAllUnSelectedChildDutiesLocal = intent.getBooleanExtra(EXTRA_IS_ALL_UNSELECTED, false)

        // Read elderly care forwarding extras
        isElderCare = intent.getBooleanExtra(EXTRA_IS_ELDER_CARE, false)
        ageOfElder = intent.getIntExtra(EXTRA_ELDER_AGE, 0)
        selectedElderlyCareDutiesIds = intent.getStringExtra(EXTRA_ELDER_DUTY_IDS) ?: ""
        isAllUnSelectedElderlyDuties = intent.getBooleanExtra(EXTRA_ELDER_ALL_UNSELECTED, false)

        // Read household chores forwarding extras
        isHouseHoldChores = intent.getBooleanExtra(EXTRA_IS_HOUSEHOLD_CHORES, false)
        isCook = intent.getBooleanExtra(EXTRA_IS_COOK, false)
        if (intent.hasExtra(EXTRA_COOKING_LIST)) {
            cookingList = intent.serializedExtra(EXTRA_COOKING_LIST) ?: arrayListOf()
        }

        childCareAgeList = arrayListOf()
        childCareDutiesList = arrayListOf()

        // ===== BACK PRESS =====
        onBackPressedDispatcher.addCallback(this, object : OnBackPressedCallback(true) {
            override fun handleOnBackPressed() {
                endAct(this@ChildCareActivity)
                finish()
            }
        })

        // ===== TOOLBAR =====
        findViewById<AppCompatImageView>(R.id.ivBack)?.setOnClickListener {
            endAct(this@ChildCareActivity)
            finish()
        }

        findViewById<TextView>(R.id.tvTitle)?.text = getString(R.string.infant_child_care)

        // ===== RECYCLER VIEWS =====
        val ageRecyclerView = findViewById<RecyclerView>(R.id.child_care_age_list)
        val dutiesRecyclerView = findViewById<RecyclerView>(R.id.child_care_duties)

        if (ageRecyclerView != null) {
            loadChildAgeList(ageRecyclerView)
        }
        if (dutiesRecyclerView != null) {
            loadChildCareDuties(dutiesRecyclerView)
        }

        // ===== CONFIRM BUTTON =====
        val btnNext = findViewById<Button>(R.id.btnNext)
        btnNext?.text = getString(R.string.confirm)
        btnNext?.setOnClickListener {
            val collectedAges = ArrayList<Int>()
            for (item in childCareAgeList) {
                if (item.isSelect) {
                    collectedAges.add(item.id)
                }
            }

            val collectedDuties = ArrayList<Int>()
            for (item in childCareDutiesList) {
                if (item.isSelect) {
                    collectedDuties.add(item.id)
                }
            }

            val ageIds = collectedAges.joinToString(separator = ", ")
            val dutyIds = collectedDuties.joinToString(separator = ", ")
            val allUnSelected = dutyIds.isEmpty() || dutyIds == "[]"

            // Update DutySelectionState so values are persisted when navigating back
            selectedChildAgeList.clear()
            selectedChildAgeList.addAll(collectedAges)
            selectedChildAgeListIds = ageIds

            selectedChildCareDuties.clear()
            selectedChildCareDuties.addAll(collectedDuties)
            selectedChildCareDutiesIds = dutyIds

            isAllUnSelectedChildDuties = allUnSelected

            // Update the profileRequest with child care data
            val request = if (intent.hasExtra(EXTRA_PROFILE_REQUEST)) {
                intent.serializedExtra<ProfileRequest>(EXTRA_PROFILE_REQUEST)
            } else null
            request?.child_care_age_ids = ageIds
            request?.child_care_duty_ids = dutyIds

            if (isElderCare) {
                // Call API update, then navigate to ElderlyCareActivity
                if (request != null) {
                    apiUpdateAndNavigate(request, navigateToElder = true)
                } else {
                    navigateToElderCare(null)
                }
            } else if (isHouseHoldChores && request != null) {
                // No elder care, but household chores — call API, then go to HouseholdChores directly
                apiUpdateAndNavigate(request, navigateToElder = false)
            } else {
                // Fallback: return result to Step3
                val resultIntent = Intent().apply {
                    putExtra(RESULT_SELECTED_AGE_IDS, ageIds)
                    putExtra(RESULT_SELECTED_DUTY_IDS, dutyIds)
                    putExtra(RESULT_IS_ALL_UNSELECTED, allUnSelected)
                    putExtra(RESULT_HAS_ELDERLY_CARE, false)
                }
                setResult(RESULT_OK, resultIntent)
                endAct(this@ChildCareActivity)
                finish()
            }
        }
    }

    private fun apiUpdateAndNavigate(request: ProfileRequest, navigateToElder: Boolean) {
        viewModel.updateProfile(request, this).observeResource(this) {
            if (it.data?.status != null && it.data.status!!) {
                if (navigateToElder) {
                    navigateToElderCare(request)
                } else {
                    navigateToHouseholdChores(request)
                }
            } else {
                onInfo(it.data?.message)
            }
        }
    }

    private fun navigateToHouseholdChores(request: ProfileRequest) {
        startActivity(
            Intent(this, HouseholdChoresActivity::class.java)
                .withSerialized(Constants.INTENT_KEY_DATA, request)
                .putExtra(Constants.INTENT_KEY_DATA_TWO, isCook)
                .withSerialized(Constants.INTENT_KEY_DATA_THREE, cookingList) // forward cooking data
        )
        startAct(this)
    }

    private fun navigateToElderCare(request: ProfileRequest?) {
        val elderIntent = Intent(this, ElderlyCareActivity::class.java).apply {
            putExtra(ElderlyCareActivity.EXTRA_AGE_OF_ELDER, ageOfElder)
            putExtra(ElderlyCareActivity.EXTRA_SELECTED_DUTY_IDS, selectedElderlyCareDutiesIds ?: "")
            putExtra(ElderlyCareActivity.EXTRA_IS_ALL_UNSELECTED, isAllUnSelectedElderlyDuties)
            // Pass household chores forwarding data
            putExtra(ElderlyCareActivity.EXTRA_IS_HOUSEHOLD_CHORES, isHouseHoldChores)
            putExtra(ElderlyCareActivity.EXTRA_IS_COOK, isCook)
            if (request != null) {
                withSerialized(ElderlyCareActivity.EXTRA_PROFILE_REQUEST, request)
            }
            withSerialized(ElderlyCareActivity.EXTRA_COOKING_LIST, cookingList) // forward cooking data
        }
        startActivity(elderIntent)
        startAct(this)
    }

    private fun loadChildAgeList(recyclerView: RecyclerView) {
        val ageGroupList = listOf(
            1 to getString(R.string.age_group_newborn),
            2 to getString(R.string.age_group_infant),
            3 to getString(R.string.age_group_toddler),
            4 to getString(R.string.age_group_child),
            5 to getString(R.string.age_group_teen)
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

    private fun loadChildCareDuties(recyclerView: RecyclerView) {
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
        childCheckBoxAdapter = RecyclerViewAdapter(childCareDutiesList, this, R.layout.item_dialog_list)
        recyclerView.adapter = childCheckBoxAdapter

        val selectedIds = selectedChildCareDutiesIds
            ?.split(",")
            ?.mapNotNull { it.trim().toIntOrNull() }
            ?.toSet()

        if (isAllUnSelectedChildDuties) {
            childCareDutiesList.forEach { item ->
                item.isSelect = false
            }
        } else if (!selectedIds.isNullOrEmpty()) {
            childCareDutiesList.forEach { item ->
                item.isSelect = selectedIds.contains(item.id)
            }
        } else {
            childCareDutiesList.forEach { item ->
                item.isSelect = true
            }
        }
        //noinspection NotifyDataSetChanged
        childCheckBoxAdapter.notifyDataSetChanged()
    }

    override fun onItemClick(view: View, `object`: RolesResponse) {
        when (view.id) {
            R.id.containerMain2 -> {
                // Handle age list clicks
                for (role in childCareAgeList) {
                    if (role == `object`) {
                        when {
                            `object`.id == 0 -> {
                                if (!`object`.isSelect) {
                                    Utils.resetListNoPreferenceSelection(childCareAgeList)
                                    `object`.isSelect = !`object`.isSelect
                                    //noinspection NotifyDataSetChanged
                                    childCareAdapter.notifyDataSetChanged()
                                }
                            }
                            childCareAgeList[0].id == 0 -> {
                                childCareAgeList[0].isSelect = false
                                `object`.isSelect = !`object`.isSelect
                                childCareAdapter.notifyItemChanged(0)
                                childCareAdapter.notifyItemChanged(childCareAgeList.indexOf(`object`))
                            }
                            else -> {
                                `object`.isSelect = !`object`.isSelect
                                childCareAdapter.notifyItemChanged(childCareAgeList.indexOf(`object`))
                            }
                        }
                    }
                }
                // Handle duty list clicks
                for (role in childCareDutiesList) {
                    if (role == `object`) {
                        when {
                            `object`.id == 0 -> {
                                if (!`object`.isSelect) {
                                    Utils.resetListNoPreferenceSelection(childCareDutiesList)
                                    `object`.isSelect = !`object`.isSelect
                                    //noinspection NotifyDataSetChanged
                                    childCheckBoxAdapter.notifyDataSetChanged()
                                }
                            }
                            childCareDutiesList[0].id == 0 -> {
                                childCareDutiesList[0].isSelect = false
                                `object`.isSelect = !`object`.isSelect
                                childCheckBoxAdapter.notifyItemChanged(0)
                                childCheckBoxAdapter.notifyItemChanged(childCareDutiesList.indexOf(`object`))
                            }
                            else -> {
                                `object`.isSelect = !`object`.isSelect
                                childCheckBoxAdapter.notifyItemChanged(childCareDutiesList.indexOf(`object`))
                            }
                        }
                    }
                }
            }
        }
    }

    override fun onClick(view: View?) {
        // no-op
    }
}
