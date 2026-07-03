package ai.maidmatch.ui.worker.activities
import dagger.hilt.android.AndroidEntryPoint

import ai.maidmatch.R
import ai.maidmatch.adapters.RecyclerViewAdapter
import ai.maidmatch.api.request.ProfileRequest
import ai.maidmatch.base.BaseActivity
import ai.maidmatch.databinding.DialogHouseholdChoresBinding
import ai.maidmatch.interfaces.OnItemClickListener
import ai.maidmatch.models.RolesResponse
import ai.maidmatch.`object`.Constants
import ai.maidmatch.`object`.FontManager
import ai.maidmatch.`object`.IntentSerializationHelper.serializedExtra
import ai.maidmatch.`object`.IntentSerializationHelper.withSerialized
import ai.maidmatch.utils.DutySelectionState.Companion.isAllUnSelectedHouseHoldChores
import ai.maidmatch.utils.DutySelectionState.Companion.selectedHouseholdChores
import ai.maidmatch.utils.DutySelectionState.Companion.selectedHouseholdChoresIds
import ai.maidmatch.utils.Utils
import ai.maidmatch.utils.observeResource
import ai.maidmatch.viewmodel.ApiViewModel
import android.content.Intent
import android.os.Bundle
import android.view.View
import androidx.activity.OnBackPressedCallback
import androidx.databinding.DataBindingUtil
import androidx.lifecycle.ViewModelProvider
import androidx.recyclerview.widget.RecyclerView
import androidx.transition.TransitionManager

@AndroidEntryPoint
class HouseholdChoresActivity : BaseActivity(), OnItemClickListener<RolesResponse> {

    private lateinit var binding: DialogHouseholdChoresBinding  // Use view binding for dialog layout if available
    lateinit var viewModel: ApiViewModel
    private var isCook = false
    companion object {var isFirstTimeHouseholdLoad = true}
    lateinit var adapter: RecyclerViewAdapter<RolesResponse>

    private lateinit var houseHoldChoresList: ArrayList<RolesResponse>
    private lateinit var cookingList: ArrayList<RolesResponse>

    private var requestBuilder: ProfileRequest = ProfileRequest()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // Initialize binding if your layout uses binding
        binding = DataBindingUtil.setContentView(this, R.layout.dialog_household_chores)
        FontManager.applyLocalizedFont(binding.root,this)

        statusBarColor(R.color.white)
        binding.toolBar.tvTitle.text = getString(R.string.household_chores)
        binding.layoutNext.btnNext.text = getString(R.string.confirm)
        onBackPressedDispatcher.addCallback(this,onBackPressedCallback)

        init()
    }
    private val onBackPressedCallback = object : OnBackPressedCallback(true) {
        override fun handleOnBackPressed() {
            finish()
        }
    }
    fun String?.isNullOrEmptySelection(): Boolean {
        return this.isNullOrBlank() ||
                this.equals("null", true) ||
                this == "[]"
    }
    private fun init() {
        houseHoldChoresList = arrayListOf()
        cookingList = arrayListOf()
        viewModel = ViewModelProvider(this)[ApiViewModel::class.java]
        observeLoaderAndError(viewModel)
        if (intent.hasExtra(Constants.INTENT_KEY_DATA)) {
            requestBuilder = intent.serializedExtra<ProfileRequest>(Constants.INTENT_KEY_DATA)!!
        }
        if(intent.hasExtra(Constants.INTENT_KEY_DATA_TWO)){
            isCook = intent.getBooleanExtra(Constants.INTENT_KEY_DATA_TWO, false)
        }
        if(intent.hasExtra(Constants.INTENT_KEY_DATA_THREE)){
            cookingList = intent.serializedExtra(Constants.INTENT_KEY_DATA_THREE) ?: arrayListOf()
        }
        putIntDataInPreferences(Constants.PREFERENCE_KEY_LOGIN_STEP, 3)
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

        val chores = requestBuilder.household_chores_id
      //  println("household>> "+chores +" -- "+ isFirstTimeHouseholdLoad)

        // If both the request and the static saved IDs are empty, treat as first time (fresh signup)
        if (chores.isNullOrEmptySelection() && selectedHouseholdChoresIds.isNullOrEmptySelection()) {
            isFirstTimeHouseholdLoad = true
        }

        isAllUnSelectedHouseHoldChores = if(isFirstTimeHouseholdLoad)
            false
        else
            chores.isNullOrEmptySelection()

        // If requestBuilder has valid saved IDs and the static var is stale, sync it
        if (!chores.isNullOrEmptySelection() && selectedHouseholdChoresIds.isNullOrEmptySelection()) {
            selectedHouseholdChoresIds = chores
        }

        loadFromSavedHousehold(binding.householdChores)
    }

    override fun onClick(view: View?) {
        super.onClick(view)
        when (view?.id) {
            R.id.ivBack -> {
               finish()
           }
            R.id.btnNext -> {
                    if (Utils.isNetworkAvailableWithoutMessage(this)) {
                        selectedHouseholdChores.clear()
                        for (item in houseHoldChoresList) {
                            if (item.isSelect) {
                                selectedHouseholdChores.add(item.id)
                            }else{
                                selectedHouseholdChores.remove(item.id)
                            }
                        }
                           requestBuilder.step = 4
                            requestBuilder.household_chores_id =  selectedHouseholdChores.joinToString(separator = ", ")
                            isAllUnSelectedHouseHoldChores = requestBuilder.household_chores_id!!.isEmpty()||  requestBuilder.household_chores_id=="[]"
                            apiUpdateStep3(requestBuilder)
                    } else {
                        internetDialogShow()
                    }
                }
        }
    }

    private fun apiUpdateStep3(requestBuilder: ProfileRequest) {
        viewModel.updateProfile(requestBuilder, this).observeResource(this) {
            if (it.data?.status != null) {
                if (it.data.status!!) {
                        isFirstTimeHouseholdLoad = false
                        // Update the static IDs so next open reflects saved selections
                        selectedHouseholdChoresIds = requestBuilder.household_chores_id
                        goToNextScreen(requestBuilder)
                } else {
                        onInfo(it.data.message)
                }
            }
        }
    }

    private fun loadFromSavedHousehold(recyclerView: RecyclerView) {
        adapter = RecyclerViewAdapter(houseHoldChoresList, this, R.layout.item_dialog_list)
        recyclerView.adapter = adapter
        TransitionManager.beginDelayedTransition(recyclerView)
        // Treat "null" string as empty
        val rawIds = if (selectedHouseholdChoresIds.equals("null", true)) null else selectedHouseholdChoresIds
        val selectedIds = rawIds
            ?.split(",")
            ?.mapNotNull { it.trim().toIntOrNull() }
            ?.toSet()
        if(isAllUnSelectedHouseHoldChores){
            houseHoldChoresList.forEach { item ->
                item.isSelect = false
                selectedHouseholdChores.add(item.id)
            }
        }
        else if (!selectedIds.isNullOrEmpty()) {
            houseHoldChoresList.forEach { item ->
                item.isSelect = selectedIds.contains(item.id)
            }
        }
        else {
            houseHoldChoresList.forEach { item ->
                item.isSelect = true
                selectedHouseholdChores.add(item.id)
            }
        }
        adapter.notifyDataSetChanged()
    }

    private fun goToNextScreen(requestBuilder: ProfileRequest?) {
        if (isCook) {
            startActivity(
                Intent(
                    this,
                    MoreSkillsActivity::class.java
                )   .putExtra(Constants.INTENT_KEY_DATA_THREE,false)
                    .withSerialized(Constants.INTENT_KEY_DATA, requestBuilder)
                    .withSerialized(Constants.INTENT_KEY_DATA_TWO, cookingList)

            )
            startAct(this)
        } else{
            if (isLocalWorker()) {                startActivity(Intent(this, Step4Activity::class.java))
            } else {
                putIntDataInPreferences(Constants.PREFERENCE_KEY_LOGIN_STEP, 4)
                     val intent = Intent(this, AddNewExperienceActivity::class.java)
                        .putExtra(Constants.INTENT_KEY_DATA_THREE, true)
                         .putExtra(Constants.INTENT_KEY_DATA_NINE, requestBuilder?.step)
                         .putExtra(Constants.INTENT_KEY_EXP_NUMBER, 1) // start from WE1
                    startActivity(intent)
            }
            startAct(this)
        }
    }

    override fun onItemClick(view: View, `object`: RolesResponse) {
        when (view.id) {

            R.id.containerMain2 ->{

                for (role in houseHoldChoresList) {
                    if (role == `object`) {
                        when {
                            `object`.id == 0 -> {
                                if (!`object`.isSelect) {
                                    Utils.resetListNoPreferenceSelection(houseHoldChoresList)
                                    `object`.isSelect = !`object`.isSelect
                                    //noinspection NotifyDataSetChanged
                                    adapter.notifyDataSetChanged()
                                }
                            }
                            houseHoldChoresList[0].id == 0 -> {
                                houseHoldChoresList[0].isSelect = false
                                `object`.isSelect = !`object`.isSelect
                                adapter.notifyItemChanged(0)
                                adapter.notifyItemChanged(houseHoldChoresList.indexOf(`object`))
                            }
                            else -> {
                                `object`.isSelect = !`object`.isSelect
                                adapter.notifyItemChanged(houseHoldChoresList.indexOf(`object`))
                            }
                        }
                    }
                }
            }
        }
    }
}
