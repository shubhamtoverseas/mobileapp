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
import ai.maidmatch.utils.DutySelectionState.Companion.isAllUnSelectedElderlyDuties
import ai.maidmatch.utils.DutySelectionState.Companion.savedAgeOfElder
import ai.maidmatch.utils.DutySelectionState.Companion.selectedElderlyCareDuties
import ai.maidmatch.utils.DutySelectionState.Companion.selectedElderlyCareDutiesIds
import ai.maidmatch.utils.Utils
import ai.maidmatch.utils.observeResource
import ai.maidmatch.viewmodel.ApiViewModel
import android.annotation.SuppressLint
import android.content.Intent
import android.os.Bundle
import android.text.Editable
import android.text.TextWatcher
import android.view.MotionEvent
import android.view.View
import android.view.inputmethod.EditorInfo
import android.widget.Button
import android.widget.EditText
import android.widget.TextView
import androidx.activity.OnBackPressedCallback
import androidx.appcompat.widget.AppCompatImageView
import androidx.appcompat.widget.AppCompatTextView
import androidx.constraintlayout.widget.ConstraintLayout
import androidx.lifecycle.ViewModelProvider
import androidx.recyclerview.widget.RecyclerView
import com.google.android.material.card.MaterialCardView

@AndroidEntryPoint
class ElderlyCareActivity : BaseActivity(), OnItemClickListener<RolesResponse> {

    private lateinit var elderCareDutiesList: ArrayList<RolesResponse>
    private lateinit var elderlyCareAdapter: RecyclerViewAdapter<RolesResponse>
    private var errorAgeText: AppCompatTextView? = null
    private var ageOfElder = 0
    private var selectedElderlyCareDutiesIdsLocal: String? = ""

    // ===== Household chores forwarding =====
    private var isHouseHoldChores = false
    private var isCook = false
    private var profileRequest: ProfileRequest? = null
    private var cookingList: ArrayList<RolesResponse> = arrayListOf()

    private lateinit var viewModel: ApiViewModel

    companion object {
        const val EXTRA_AGE_OF_ELDER = "extra_age_of_elder"
        const val EXTRA_SELECTED_DUTY_IDS = "extra_selected_duty_ids"
        const val EXTRA_IS_ALL_UNSELECTED = "extra_is_all_unselected"

        // Household chores forwarding extras
        const val EXTRA_IS_HOUSEHOLD_CHORES = "extra_is_household_chores"
        const val EXTRA_IS_COOK = "extra_is_cook"
        const val EXTRA_PROFILE_REQUEST = "extra_profile_request"
        const val EXTRA_COOKING_LIST = "extra_cooking_list"

        const val RESULT_AGE_OF_ELDER = "result_age_of_elder"
        const val RESULT_SELECTED_DUTY_IDS = "result_selected_duty_ids"
        const val RESULT_SELECTED_DUTY_NAMES = "result_selected_duty_names"
        const val RESULT_IS_ALL_UNSELECTED = "result_is_all_unselected"
        const val RESULT_FORWARDED_TO_HOUSEHOLD = "result_forwarded_to_household"
    }

    @SuppressLint("ClickableViewAccessibility")
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_elderly_care)
        statusBarColor(R.color.white)

        viewModel = ViewModelProvider(this)[ApiViewModel::class.java]
        observeLoaderAndError(viewModel)

        ageOfElder = intent.getIntExtra(EXTRA_AGE_OF_ELDER, 0)
        // Use the saved value from DutySelectionState if available (persisted across back-navigation)
        if (savedAgeOfElder > 0) {
            ageOfElder = savedAgeOfElder
        }
        selectedElderlyCareDutiesIdsLocal = intent.getStringExtra(EXTRA_SELECTED_DUTY_IDS) ?: ""
        val isAllUnSelected = intent.getBooleanExtra(EXTRA_IS_ALL_UNSELECTED, false)

        // Read household chores forwarding extras
        isHouseHoldChores = intent.getBooleanExtra(EXTRA_IS_HOUSEHOLD_CHORES, false)
        isCook = intent.getBooleanExtra(EXTRA_IS_COOK, false)
        if (intent.hasExtra(EXTRA_PROFILE_REQUEST)) {
            profileRequest = intent.serializedExtra<ProfileRequest>(EXTRA_PROFILE_REQUEST)
        }
        if (intent.hasExtra(EXTRA_COOKING_LIST)) {
            cookingList = intent.serializedExtra(EXTRA_COOKING_LIST) ?: arrayListOf()
        }

        elderCareDutiesList = arrayListOf()

        // ===== BACK PRESS =====
        onBackPressedDispatcher.addCallback(this, object : OnBackPressedCallback(true) {
            override fun handleOnBackPressed() {
                endAct(this@ElderlyCareActivity)
                finish()
            }
        })
        findViewById<ConstraintLayout>(R.id.constraintLayout)?.setOnClickListener {
            // no-op to prevent clicks from passing through to underlying views when tapping on empty space
             Utils.hideKeyboard(this)
        }
        // ===== TOOLBAR =====
        findViewById<AppCompatImageView>(R.id.ivBack)?.setOnClickListener {
            finish()
        }

        findViewById<TextView>(R.id.tvTitle)?.text = getString(R.string.elderly_care)

        // ===== AGE INPUT =====
        val ageElderEditText = findViewById<EditText>(R.id.txtElderAge)
        val cardView = findViewById<MaterialCardView>(R.id.cardElderAge)
        errorAgeText = findViewById(R.id.txtErrorWeight)

        if (ageOfElder > 0) {
            ageElderEditText?.setText(ageOfElder.toString())
        }
        if (ageElderEditText != null && cardView != null) {
            Utils.focusCardViewColorChange(cardView, ageElderEditText, this)
        }

        ageElderEditText?.addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence, start: Int, count: Int, after: Int) {}
            override fun onTextChanged(s: CharSequence, start: Int, before: Int, count: Int) {}
            override fun afterTextChanged(s: Editable) {
                if (s.isNotEmpty()) {
                    val value = s.toString().toInt()
                    ageOfElder = value
                    if (value >= 119) {
                        errorAgeText?.visibility = View.VISIBLE
                        errorAgeText?.text = getString(R.string.age_must_be_120)
                    } else if (value < 65) {
                        errorAgeText?.visibility = View.VISIBLE
                        errorAgeText?.text = getString(R.string.age_must_be_65_or_over)
                    } else {
                        errorAgeText?.visibility = View.GONE
                    }
                } else {
                    ageOfElder = 0
                }
            }
        })

        // ⭐ Hide keyboard when "Done" is pressed
        ageElderEditText?.setOnEditorActionListener { v, actionId, _ ->
            if (actionId == EditorInfo.IME_ACTION_DONE ||
                actionId == EditorInfo.IME_ACTION_UNSPECIFIED ||
                actionId == EditorInfo.IME_ACTION_NONE) {
                v.clearFocus()
                Utils.hideKeyboard(this)
                true
            } else false
        }

        // ⭐ Hide keyboard when tapping outside the EditText
        val nestedScroll = findViewById<View>(R.id.nestedScroll)
        nestedScroll?.setOnTouchListener { _, event ->
            if (event.action == MotionEvent.ACTION_DOWN) {
                ageElderEditText?.clearFocus()
                Utils.hideKeyboard(this)
            }
            false
        }

        // ===== RECYCLER VIEW (Elderly Duties) =====
        val recyclerView = findViewById<RecyclerView>(R.id.elderly_care_duties)
        if (recyclerView != null) {
            loadElderlyCareDuties(recyclerView, isAllUnSelected)
        }

        // ===== CONFIRM BUTTON =====
        val btnNext = findViewById<Button>(R.id.btnNext)
        btnNext?.text = getString(R.string.confirm)
        btnNext?.setOnClickListener {
            if (ageOfElder == 0) {
                errorAgeText?.visibility = View.VISIBLE
                errorAgeText?.text = getString(R.string.please_enter_age)
            } else if (ageOfElder > 119) {
                errorAgeText?.visibility = View.VISIBLE
                errorAgeText?.text = getString(R.string.the_age_should_be_less_than_150)
            } else if (ageOfElder < 65) {
                errorAgeText?.visibility = View.VISIBLE
                errorAgeText?.text = getString(R.string.age_must_be_65_or_over)
            } else {
                val collectedDuties = ArrayList<Int>()
                for (item in elderCareDutiesList) {
                    if (item.isSelect) {
                        collectedDuties.add(item.id)
                    }
                }

                val dutyIds = collectedDuties.joinToString(separator = ", ")
                val dutyNames = elderCareDutiesList.filter { it.isSelect }.map { it.name }
                val allUnSelected = dutyIds.isEmpty() || dutyIds == "[]"

                // Update DutySelectionState so values are persisted when navigating back
                selectedElderlyCareDuties.clear()
                selectedElderlyCareDuties.addAll(collectedDuties)
                selectedElderlyCareDutiesIds = dutyIds
                isAllUnSelectedElderlyDuties = allUnSelected
                savedAgeOfElder = ageOfElder

                if (isHouseHoldChores && profileRequest != null) {
                    // Update the request with elderly care data
                    profileRequest!!.elderly_care_duty_ids = dutyIds
                    profileRequest!!.age_of_elder = ageOfElder

                    // Call API update, then navigate to HouseholdChoresActivity
                    apiUpdateAndNavigateToHousehold(profileRequest!!)

                } else {
                    val resultIntent = Intent().apply {
                        putExtra(RESULT_AGE_OF_ELDER, ageOfElder)
                        putExtra(RESULT_SELECTED_DUTY_IDS, dutyIds)
                        putStringArrayListExtra(RESULT_SELECTED_DUTY_NAMES, ArrayList(dutyNames))
                        putExtra(RESULT_IS_ALL_UNSELECTED, allUnSelected)
                        putExtra(RESULT_FORWARDED_TO_HOUSEHOLD, false)
                    }
                    setResult(RESULT_OK, resultIntent)
                    endAct(this@ElderlyCareActivity)
                    finish()
                }
            }
        }
    }

    private fun apiUpdateAndNavigateToHousehold(request: ProfileRequest) {
        viewModel.updateProfile(request, this).observeResource(this) {
            if (it.data?.status != null && it.data.status!!) {
                startActivity(
                    Intent(this, HouseholdChoresActivity::class.java)
                        .withSerialized(Constants.INTENT_KEY_DATA, request)
                        .putExtra(Constants.INTENT_KEY_DATA_TWO, isCook)
                        .withSerialized(Constants.INTENT_KEY_DATA_THREE, cookingList) // forward cooking data
                )
                startAct(this)
            } else {
                onInfo(it.data?.message)
            }
        }
    }

    private fun loadElderlyCareDuties(recyclerView: RecyclerView, isAllUnSelected: Boolean) {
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

        if (isAllUnSelected) {
            elderCareDutiesList.forEach { item ->
                item.isSelect = false
            }
        } else if (!selectedIds.isNullOrEmpty()) {
            elderCareDutiesList.forEach { item ->
                item.isSelect = selectedIds.contains(item.id)
            }
        } else {
            elderCareDutiesList.forEach { item ->
                item.isSelect = true
            }
        }
        //noinspection NotifyDataSetChanged
        elderlyCareAdapter.notifyDataSetChanged()
    }

    override fun onItemClick(view: View, `object`: RolesResponse) {
        when (view.id) {
            R.id.containerMain2 -> {
                for (role in elderCareDutiesList) {
                    if (role.id == `object`.id) {
                        when {
                            `object`.id == 0 -> {
                                if (!`object`.isSelect) {
                                    Utils.resetListNoPreferenceSelection(elderCareDutiesList)
                                    `object`.isSelect = !`object`.isSelect
                                    //noinspection NotifyDataSetChanged
                                    elderlyCareAdapter.notifyDataSetChanged()
                                }
                            }
                            elderCareDutiesList[0].id == 0 -> {
                                elderCareDutiesList[0].isSelect = false
                                `object`.isSelect = !`object`.isSelect
                                elderlyCareAdapter.notifyItemChanged(0)
                                elderlyCareAdapter.notifyItemChanged(elderCareDutiesList.indexOf(`object`))
                            }
                            else -> {
                                `object`.isSelect = !`object`.isSelect
                                elderlyCareAdapter.notifyItemChanged(elderCareDutiesList.indexOf(`object`))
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
