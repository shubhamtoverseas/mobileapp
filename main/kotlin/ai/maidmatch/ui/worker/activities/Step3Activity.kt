package ai.maidmatch.ui.worker.activities
import dagger.hilt.android.AndroidEntryPoint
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

@AndroidEntryPoint
class Step3Activity : BaseActivity(), OnItemClickListener<RolesResponse> {

    lateinit var binding: ActivityStep3Binding
    lateinit var viewModel: ApiViewModel
    lateinit var userModel: UserViewModel
    lateinit var skillList: ArrayList<RolesResponse>
    internal lateinit var childCareAgeList: ArrayList<RolesResponse>
    internal lateinit var childCareDutiesList: ArrayList<RolesResponse>
    internal lateinit var elderCareDutiesList: ArrayList<RolesResponse>
    private lateinit var houseHoldChoresList: ArrayList<RolesResponse>
    lateinit var adapter: RecyclerViewAdapter<RolesResponse>
    lateinit var elderlyCareAdapter: RecyclerViewAdapter<RolesResponse>
    lateinit var childCareAdapter: RecyclerViewAdapter<RolesResponse>
    internal lateinit var skillsAdapter: RecyclerViewAdapter<RolesResponse>
    companion object {
        var expCount =0
        var expLocalCount =0
    }

    internal lateinit var childCheckBoxAdapter: RecyclerViewAdapter<RolesResponse>
    internal lateinit var cookingList: ArrayList<RolesResponse>
    private var selectedIds: ArrayList<Int> = arrayListOf()
    internal var skillsCount = 0
    internal var isCook = false
    internal var isChildCare = false
    internal var isElderCare = false
    private var isHouseHoldChores = false

    private var pendingRequestBuilder: ProfileRequest? = null

    private val childCareResultLauncher = registerForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode == RESULT_OK && result.data != null) {
            val data = result.data!!

            val returnedAgeIds = data.getStringExtra(ChildCareActivity.RESULT_SELECTED_AGE_IDS) ?: ""
            val returnedDutyIds = data.getStringExtra(ChildCareActivity.RESULT_SELECTED_DUTY_IDS) ?: ""
            val returnedAllUnSelected = data.getBooleanExtra(ChildCareActivity.RESULT_IS_ALL_UNSELECTED, false)

            selectedChildAgeList.clear()
            returnedAgeIds.split(",").mapNotNull { it.trim().toIntOrNull() }.forEach {
                selectedChildAgeList.add(it)
            }
            selectedChildCareDuties.clear()
            returnedDutyIds.split(",").mapNotNull { it.trim().toIntOrNull() }.forEach {
                selectedChildCareDuties.add(it)
            }
            isAllUnSelectedChildDuties = returnedAllUnSelected

            pendingRequestBuilder?.let { requestBuilder ->
                requestBuilder.child_care_age_ids = returnedAgeIds
                requestBuilder.child_care_duty_ids = returnedDutyIds
                isHouseHoldChores = true
                enableLoadingBar(true)
                apiUpdateStep3(requestBuilder, isElderCare)
            }
            pendingRequestBuilder = null
        }
    }

    private val elderlyCareResultLauncher = registerForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode == RESULT_OK && result.data != null) {
            val data = result.data!!
            val returnedAge = data.getIntExtra(ElderlyCareActivity.RESULT_AGE_OF_ELDER, 0)
            val returnedDutyIds = data.getStringExtra(ElderlyCareActivity.RESULT_SELECTED_DUTY_IDS) ?: ""
            val returnedAllUnSelected = data.getBooleanExtra(ElderlyCareActivity.RESULT_IS_ALL_UNSELECTED, false)

            ageOfElder = returnedAge
            selectedElderlyCareDuties.clear()
            returnedDutyIds.split(",").mapNotNull { it.trim().toIntOrNull() }.forEach {
                selectedElderlyCareDuties.add(it)
            }
            isAllUnSelectedElderlyDuties = returnedAllUnSelected

            pendingRequestBuilder?.let { requestBuilder ->
                requestBuilder.elderly_care_duty_ids = returnedDutyIds
                requestBuilder.age_of_elder = returnedAge
                isHouseHoldChores = true
                enableLoadingBar(true)
                apiUpdateStep3(requestBuilder, isElderCare = false)
            }
            pendingRequestBuilder = null
        }
    }

    private var fromProfile = false
    internal var fromFilter = false
    internal var roleID = 0
    internal var ageOfElder = 0
    private var errorAgeText: AppCompatTextView? =null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = DataBindingUtil.setContentView(this, R.layout.activity_step3)
        FontManager.applyLocalizedFont(binding.root,this)
        setUpToolbar()
        init()
        onBackPressedDispatcher.addCallback(this,onBackPressedCallback)

    }

    fun setUpToolbar() {
        if (intent.hasExtra(Constants.INTENT_KEY_DATA)) {
            fromProfile = intent.getBooleanExtra(Constants.INTENT_KEY_DATA, false)
        }
        if (intent.hasExtra(Constants.INTENT_KEY_DATA_TWO)) {
            selectedIds = intent.serializedExtra(Constants.INTENT_KEY_DATA_TWO) ?: arrayListOf()
        }
        if (intent.hasExtra(Constants.INTENT_KEY_DATA_THREE)) {
            fromFilter = intent.getBooleanExtra(Constants.INTENT_KEY_DATA_THREE, false)
        }
        if(intent.hasExtra(Constants.INTENT_KEY_DATA_FOUR)){
            roleID = intent.getIntExtra(Constants.INTENT_KEY_DATA_FOUR,0)
        }
        binding.toolBar.ivBack.visibility = View.VISIBLE
        binding.clickListener = this
        statusBarColor(R.color.white)
        binding.toolBar.ivRightStep.setBackgroundRes(R.drawable.ic_step_3)
        binding.toolBar.ivRightStep.visibility = View.VISIBLE

        if (!fromProfile) {
            binding.toolBar.tvTitle.text = getString(R.string.step_3_of_5)
            binding.layoutNext.btnNext.text = getString(R.string.confirm_skills)
        }else if (fromFilter) {
            binding.txtSelect.visibility = View.VISIBLE
            binding.layoutNext.btnNext.text = getString(R.string.confirm)
            binding.toolBar.tvTitle.text = getString(R.string.advanced_filter)
            binding.textView.text =  getString(R.string.skills)
            binding.txtSelect.visibility = View.GONE
            binding.toolBar.ivRightStep.visibility = View.GONE

        }else {
            binding.toolBar.tvTitle.text =getString(R.string.my_skills_profile)
            binding.toolBar.ivRightStep.visibility = View.GONE
        }

        if(binding.toolBar.ivRightStep.isVisible) {
            setToolBarTitleCenter(binding.toolBar.tvTitle)
        }
    }

    private fun init() {
        skillList = arrayListOf()
        childCareDutiesList = arrayListOf()
        elderCareDutiesList = arrayListOf()
        childCareAgeList = arrayListOf()
        houseHoldChoresList = arrayListOf()
        cookingList = arrayListOf()


        setUpRecyclerView()
        viewModel = ViewModelProvider(this)[ApiViewModel::class.java]
        observeLoaderAndError(viewModel)
        userModel = ViewModelProvider(this)[UserViewModel::class.java]
        observeLoaderAndError(userModel)
        putIntDataInPreferences(Constants.PREFERENCE_KEY_LOGIN_STEP, 3)
        if (Utils.isNetworkAvailableWithoutMessage(this)) {
            getSkills()
        }
    }

    override fun onClick(view: View?) {
        super.onClick(view)
        when (view?.id) {
            R.id.ivBack -> {
                onBackPressEvents()
            }
            R.id.btnNext -> {
                if (fromProfile) {
                    if (!fromFilter) {
                        if (skillsCount < 3) {
                            binding.layoutNext.tvErrorMain.visibility = View.VISIBLE
                            binding.layoutNext.tvErrorMain.text= getString(R.string.please_select_at_least_3_skills)
                            return
                        }
                    }
                    val intent = Intent()
                    intent.withSerialized(Constants.INTENT_KEY_DATA, skillList)
                    setResult(1005, intent)
                    finish()
                    endAct(this@Step3Activity)
                }
                else {
                    if (Utils.isNetworkAvailableWithoutMessage(this)) {
                        if (skillsCount < 1) {
                            binding.layoutNext.tvErrorMain.visibility = View.VISIBLE
                            binding.layoutNext.tvErrorMain.text= getString(R.string.please_select_at_least_3_skills)
                            return
                        } else {
                            binding.layoutNext.tvErrorMain.visibility = View.GONE
                            val requestBuilder = ProfileRequest()
                            requestBuilder.step = 4
                            requestBuilder.experience = null
                            requestBuilder.cooking = null
                            requestBuilder.skills = arrayListOf()

                            for (item in skillList) {
                                if (item.isSelect) {
                                    requestBuilder.skills!!.add(item.id)
                                }
                            }
                            requestBuilder.elderly_care_duty_ids = selectedElderlyCareDutiesIds
                            requestBuilder.child_care_duty_ids = selectedChildCareDutiesIds
                            requestBuilder.child_care_age_ids = selectedChildAgeListIds
                            requestBuilder.household_chores_id = selectedHouseholdChoresIds
                            requestBuilder.age_of_elder = ageOfElder
                            if(isChildCare) {
                                launchChildCare(requestBuilder)
                            }else if(isElderCare ) {
                                launchElderlyCare(requestBuilder)
                            }else{
                                isHouseHoldChores = true
                                goToNextScreen(requestBuilder)
                            //   showHouseholdChores(false,requestBuilder)
//                                startActivity(Intent(this@Step3Activity, HouseholdChoresActivity::class.java)
//                                .withSerialized(Constants.INTENT_KEY_DATA, requestBuilder))
//                                startAct(this)
                            }
                        }
                    } else {
                        internetDialogShow()
                    }
                }

            }
        }
    }
    private fun launchElderlyCare(requestBuilder: ProfileRequest) {
        val intent = Intent(this, ElderlyCareActivity::class.java).apply {
            putExtra(ElderlyCareActivity.EXTRA_AGE_OF_ELDER, ageOfElder)
            putExtra(ElderlyCareActivity.EXTRA_SELECTED_DUTY_IDS, selectedElderlyCareDutiesIds ?: "")
            putExtra(ElderlyCareActivity.EXTRA_IS_ALL_UNSELECTED, isAllUnSelectedElderlyDuties)
            // Pass household chores data so ElderlyCareActivity can forward to HouseholdChoresActivity
            putExtra(ElderlyCareActivity.EXTRA_IS_HOUSEHOLD_CHORES, true)
            putExtra(ElderlyCareActivity.EXTRA_IS_COOK, isCook)
            withSerialized(ElderlyCareActivity.EXTRA_PROFILE_REQUEST, requestBuilder)
            withSerialized(ElderlyCareActivity.EXTRA_COOKING_LIST, cookingList) // pass saved cooking data
        }
        // Chain: ElderlyCare → HouseholdChores (via startActivity, back stack preserved)
        startActivity(intent)
        startAct(this)
    }
    private fun launchChildCare(requestBuilder: ProfileRequest) {
        val intent = Intent(this, ChildCareActivity::class.java).apply {
            putExtra(ChildCareActivity.EXTRA_SELECTED_AGE_IDS, selectedChildAgeListIds ?: "")
            putExtra(ChildCareActivity.EXTRA_SELECTED_DUTY_IDS, selectedChildCareDutiesIds ?: "")
            putExtra(ChildCareActivity.EXTRA_IS_ALL_UNSELECTED, isAllUnSelectedChildDuties)
            // Pass elderly care data so ChildCareActivity can chain to ElderlyCareActivity
            putExtra(ChildCareActivity.EXTRA_IS_ELDER_CARE, isElderCare)
            putExtra(ChildCareActivity.EXTRA_ELDER_AGE, ageOfElder)
            putExtra(ChildCareActivity.EXTRA_ELDER_DUTY_IDS, selectedElderlyCareDutiesIds ?: "")
            putExtra(ChildCareActivity.EXTRA_ELDER_ALL_UNSELECTED, isAllUnSelectedElderlyDuties)
            // Pass household chores data so the chain can forward to HouseholdChoresActivity
            putExtra(ChildCareActivity.EXTRA_IS_HOUSEHOLD_CHORES, true)
            putExtra(ChildCareActivity.EXTRA_IS_COOK, isCook)
            withSerialized(ChildCareActivity.EXTRA_PROFILE_REQUEST, requestBuilder)
            withSerialized(ChildCareActivity.EXTRA_COOKING_LIST, cookingList) // pass saved cooking data
        }
        if (isElderCare) {
            // Chain: ChildCare → ElderlyCare → HouseholdChores (all via startActivity, back stack preserved)
            startActivity(intent)
            startAct(this)
        } else {
            // Only child care, no elder care — use result launcher so Step3 gets child care data back
            pendingRequestBuilder = requestBuilder
            childCareResultLauncher.launch(intent)
            startAct(this)
        }
    }


    private val onBackPressedCallback = object : OnBackPressedCallback(true) {
        override fun handleOnBackPressed() {
             onBackPressEvents()
        }
    }

    private fun onBackPressEvents() {
     if (fromProfile) {
            finish()
        } else {
            startActivity(Intent(this, Step2Activity::class.java))
            endAct(this)
            finish()
        }
    }

    private fun setUpRecyclerView() {
        skillsAdapter = RecyclerViewAdapter(skillList, this, R.layout.item_skills)
        binding.recyclerView.adapter = skillsAdapter
        binding.recyclerView.layoutManager = GridLayoutManager(this, 3)
        updateSkillConfirmButton()
    }

    /**
     * Greys out + disables the bottom Confirm button until at least one skill is selected, then
     * restores the blue/enabled state. internal so the profile-bind extension can call it too.
     */
    internal fun updateSkillConfirmButton() {
        val enabled = skillsCount > 0
        binding.layoutNext.btnNext.isEnabled = enabled
        binding.layoutNext.btnNext.setBackgroundRes(
            if (enabled) R.drawable.drawable_button_bg else R.drawable.drawable_button_bg_grey
        )
    }

    private fun getSkills() {
        viewModel.getSkillList(this@Step3Activity)
            .observeResource(this, onError = {
                binding.layoutNext.btnNext.visibility = View.GONE
                processError(it.errorMessage, it.exception, it.statusCode)
            }) {
                        if (it.data?.status != null) {
                            if (it.data.status!!) {
                                skillList.clear()
                                skillList.addAll(it.data.dataObject!!)

                                if (fromProfile) {
                                    skillsCount = 0

                                    if(selectedIds.isNotEmpty()) {
                                        for (skillItem in selectedIds) {

                                            for (item in skillList) {

                                                if (skillItem == item.id) {

                                                    item.isSelect = true
                                                    skillsCount++
                                                }
                                            }
                                        }
                                        //noinspection NotifyDataSetChanged
                                        skillsAdapter.notifyDataSetChanged()
                                    }
                                    if(!fromFilter){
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
                                        }
                                        //noinspection NotifyDataSetChanged
                                        skillsAdapter.notifyDataSetChanged()
                                        if (skillsCount == 0) {
                                            binding.layoutNext.btnNext.text =
                                                resources.getString(R.string.confirm_skills)
                                        } else {
                                            binding.layoutNext.btnNext.text =
                                                buildString {
                                                    append(resources.getString(R.string.confirm_))
                                                    append(skillsCount)
                                                    append(
                                                        resources.getString(
                                                            R.string._skill
                                                        )
                                                    )
                                                }
                                        }
                                    }
                                    else{
                                        //noinspection NotifyDataSetChanged
                                        skillsAdapter.notifyDataSetChanged()
                                    }
                                    binding.layoutNext.btnNext.visibility = View.VISIBLE
                                    updateSkillConfirmButton()
                                } else {
                                    if (Utils.isNetworkAvailableWithoutMessage(this)) {
                                        getProfile()
                                    }
                                }
                            } else {
                                binding.layoutNext.btnNext.visibility = View.GONE
                                when (it.statusCode) {
                                    Constants.UNAUTHORIZED -> {
                                        suspendOnInfo(
                                            resources.getString(R.string.app_name_display),
                                            it.data.message!!
                                        )
                                    }
                                    else -> {
                                         onInfo(it.data.message!!)
                                    }
                                }
                            }
                        }
            }
    }
    private var textWatcher: TextWatcher = object : TextWatcher {
        override fun beforeTextChanged(s: CharSequence, start: Int, count: Int, after: Int) {

        }

        override fun onTextChanged(s: CharSequence, start: Int, before: Int, count: Int) {
            binding.layoutNext.tvErrorMain.visibility = View.GONE
        }

        override fun afterTextChanged(s: Editable) {
            if(s.isNotEmpty()) {
                if(s.toString().toInt()>=150) {
                    ageOfElder = s.toString().toInt()
               //     errorAgeText?.visibility = View.VISIBLE
              //      errorAgeText?.text = getString(R.string.the_age_should_be_less_than_150)
                }
                else if(s.toString().toInt()<65) {
                    ageOfElder = s.toString().toInt()
                  //  errorAgeText?.visibility = View.VISIBLE
                  //  errorAgeText?.text = getString(R.string.the_elderly_age_should_be_more_than_65)
                }
                else{
                    errorAgeText?.visibility = View.GONE
                    ageOfElder = s.toString().toInt()

                }
            }else{
               ageOfElder = 0
            }
        }
    }

    override fun onResume() {
        super.onResume()
        if (Utils.isNetworkAvailableWithoutMessage(this)) {
            internetDialogDismiss()
        } else {
            internetDialogShow()
        }
    }

    override fun onItemClick(view: View, `object`: RolesResponse) {
        when (view.id) {
            R.id.containerMain -> {
              
                binding.layoutNext.tvErrorMain.visibility = View.GONE
                for (role in skillList) {
                    if (role == `object`) {
                        if (role.isSelect) {
                            if(roleID==2 &&`object`.name ==getString(R.string.driving) ){
                                return
                            }
                            skillsCount--
                            role.isSelect = false
                            when (role.id) {
                                10 -> {
                                    isCook = false
                                }
                                1, 2, 3 -> {
                                    isChildCare =false
                                }
                                5 -> {
                                    isElderCare = false
                                }
                            }

                            if(skillsCount==5) {
                                for (items in skillList) {
                                    items.itemsSelected = false
                                }
                                //noinspection NotifyDataSetChanged
                                skillsAdapter.notifyDataSetChanged()
                            }
                        } else{
                            if(roleID==2 &&`object`.name ==getString(R.string.driving) ){
                                return
                            }
                            if (fromFilter) {
                                skillsCount++
                                if (skillsCount > 2) {
                                    binding.layoutNext.tvErrorMain.visibility = View.GONE
                                }
                                role.isSelect = true
                                when (role.id) {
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

                            } else {
                                if (skillsCount < 6) {
                                    skillsCount++
                                    if (skillsCount > 2) {
                                        binding.layoutNext.tvErrorMain.visibility = View.GONE
                                    }
                                    role.isSelect = true
                                    when (role.id) {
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
                                    if(skillsCount==6) {
                                        for (items in skillList) {
                                            items.itemsSelected = !items.isSelect
                                        }
                                        //noinspection NotifyDataSetChanged
                                        skillsAdapter.notifyDataSetChanged()
                                    } else if(skillsCount>5) {
                                        for (items in skillList) {
                                            items.itemsSelected = false
                                        }
                                        //noinspection NotifyDataSetChanged
                                        skillsAdapter.notifyDataSetChanged()
                                    } else{
                                        for (items in skillList) {
                                            items.itemsSelected = !items.isSelect
                                        }
                                    }
                                }
                            }
                        }

                    }
                }


                skillsAdapter.notifyItemChanged(skillList.indexOf(`object`))
                updateSkillConfirmButton()
                if(!fromFilter){
                    if (skillsCount == 0) {
                        binding.layoutNext.btnNext.text = resources.getString(R.string.confirm_skills)
                    } else {
                        if(skillsCount == 1){
                            binding.layoutNext.btnNext.text =
                                buildString {
                                    append(resources.getString(R.string.confirm_))
                                    append(skillsCount)
                                    append(
                                        resources.getString(
                                            R.string.skill
                                        )
                                    )
                                }
                        }
                        else{
                            binding.layoutNext.btnNext.text =
                                buildString {
                                    append(resources.getString(R.string.confirm_))
                                    append(skillsCount)
                                    append(
                                        resources.getString(
                                            R.string._skill
                                        )
                                    )
                                }
                        }
                    }
                }
            }
            R.id.containerMain2 ->{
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
                for (role in elderCareDutiesList) {
                    if (role == `object`) {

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

    private fun apiUpdateStep3(requestBuilder: ProfileRequest, isElderCare:Boolean) {
        viewModel.updateProfile(requestBuilder, this).observeResource(this) {
            if (it.data?.status != null) {
                if (it.data.status!!) {
                    if(isElderCare){
                     //   getSkills()
                      //  goToNextScreen(requestBuilder)
                       // showHouseholdChores(true, requestBuilder)
                        launchElderlyCare(requestBuilder)
                    }
                    else{
                        goToNextScreen(requestBuilder)
                    }

                } else {
                    onInfo(it.data.message)
                }
            }
        }
    }

    private fun getProfile() {
        viewModel.getProfileData(this@Step3Activity)
            .observeResource(this) {
                if (it.data?.status != null) {
                    if (it.data.status!!) {
                        //noinspection NotifyDataSetChanged
                        skillsAdapter.notifyDataSetChanged()
                        setProfileData(it.data.dataObject)
                    } else {
                        onInfo(it.data.message!!)
                    }
                }
            }
    }


    private fun goToNextScreen(requestBuilder: ProfileRequest?) {
       if(isHouseHoldChores) {
            startActivity(Intent(this@Step3Activity, HouseholdChoresActivity::class.java)
                .withSerialized(Constants.INTENT_KEY_DATA, requestBuilder)
                .putExtra(Constants.INTENT_KEY_DATA_TWO, isCook)
                .withSerialized(Constants.INTENT_KEY_DATA_THREE, cookingList)) // pass saved cooking data
            startAct(this)
        }
        else{
            if (isLocalWorker()) {
                startActivity(Intent(this, Step4Activity::class.java))
            } else {
                putIntDataInPreferences(Constants.PREFERENCE_KEY_LOGIN_STEP, 4)
                val intent = Intent(this, AddNewExperienceActivity::class.java)
                    .putExtra(Constants.INTENT_KEY_DATA_THREE, true)
                    .putExtra(Constants.INTENT_KEY_DATA_NINE, 4)
                    .putExtra(Constants.INTENT_KEY_EXP_NUMBER, 1) // start from WE1
                startActivity(intent)
            }
            startAct(this)
        }
    }
}
