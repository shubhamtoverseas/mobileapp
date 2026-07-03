package ai.maidmatch.ui.worker.activities
import dagger.hilt.android.AndroidEntryPoint
import ai.maidmatch.utils.setBackgroundRes

import ai.maidmatch.R
import ai.maidmatch.adapters.RecyclerViewAdapter
import ai.maidmatch.api.request.ProfileRequest
import ai.maidmatch.base.BaseActivity
import ai.maidmatch.databinding.ActivityMoreSkillsBinding
import ai.maidmatch.interfaces.OnItemClickListener
import ai.maidmatch.models.RolesResponse
import ai.maidmatch.`object`.Constants
import ai.maidmatch.`object`.IntentSerializationHelper.withSerialized
import ai.maidmatch.utils.Utils
import ai.maidmatch.utils.observeResource
import ai.maidmatch.viewmodel.ApiViewModel
import android.content.Intent
import android.os.Bundle
import android.view.View
import androidx.activity.OnBackPressedCallback
import androidx.core.content.ContextCompat
import androidx.databinding.DataBindingUtil
import androidx.lifecycle.ViewModelProvider
import com.google.android.flexbox.AlignItems
import com.google.android.flexbox.FlexDirection
import com.google.android.flexbox.FlexWrap
import com.google.android.flexbox.FlexboxLayoutManager
import com.google.android.flexbox.JustifyContent


@AndroidEntryPoint
class CookingActivity : BaseActivity(), OnItemClickListener<RolesResponse> {

    lateinit var binding: ActivityMoreSkillsBinding
    lateinit var viewModel: ApiViewModel
    lateinit var skillList: ArrayList<RolesResponse>
    private lateinit var selectedIds: ArrayList<Int>
    lateinit var adapter: RecyclerViewAdapter<RolesResponse>
    private var cookingIds = ""
    var requestBuilder = ProfileRequest()
    private var fromProfile = false
    private var fromExpMainSkills = false
    private var isCookFromEmployer = false
    private var isSelected = false
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = DataBindingUtil.setContentView(this, R.layout.activity_more_skills)
        setUpToolbar()
        init()
        onBackPressedDispatcher.addCallback(this,onBackPressedCallback)
    }
    private val onBackPressedCallback = object : OnBackPressedCallback(true) {
        override fun handleOnBackPressed() {
            finish()
        }
    }

    private fun setUpToolbar() {
        binding.toolBar.tvTitle.visibility = View.GONE
        binding.toolBar.ivBack.visibility = View.VISIBLE
        binding.clickListener = this
        statusBarColor(R.color.white)
    }

    private fun init() {
        binding.layoutNext.btnNext.setTextColor(
            ContextCompat.getColor(
                this@CookingActivity,
                R.color._C6C6C6
            )
        )
        binding.layoutNext.btnNext.setBackgroundRes(R.drawable.drawable_edittext_gray_round)
        skillList = arrayListOf()
        selectedIds = arrayListOf()
        if(intent.hasExtra(Constants.INTENT_KEY_DATA_SIX)){
            fromExpMainSkills =  intent.getBooleanExtra(Constants.INTENT_KEY_DATA_SIX, false)
        }
        if(intent.hasExtra(Constants.INTENT_KEY_DATA)){
            cookingIds = intent.getStringExtra(Constants.INTENT_KEY_DATA)!!
        }
        if (intent.hasExtra(Constants.INTENT_KEY_DATA_THREE)) {
            fromProfile = intent.getBooleanExtra(Constants.INTENT_KEY_DATA_THREE, false)
        }

        if(fromProfile){
            binding.layoutNext.btnNext.text = resources.getText(R.string.done)
        }
        if (intent.hasExtra(Constants.INTENT_KEY_DATA_FOUR)) {
            selectedIds = intent.getIntegerArrayListExtra(Constants.INTENT_KEY_DATA_FOUR) as ArrayList<Int>
        }
        if(intent.hasExtra(Constants.INTENT_KEY_DATA_FIVE))      {
            isCookFromEmployer = intent.getBooleanExtra(Constants.INTENT_KEY_DATA_FIVE,false)
        }
        if(isCookFromEmployer){
            binding.textView.text = getString(R.string.cuisines)
        }
        setUpRecyclerView()
        viewModel = ViewModelProvider(this)[ApiViewModel::class.java]
        observeLoaderAndError(viewModel)
        if (Utils.isNetworkAvailableWithoutMessage(this)) {
            getCook()
        }
    }

    override fun onClick(view: View?) {
        super.onClick(view)
        when (view?.id) {
            R.id.ivBack -> {
                finish()
            }
            R.id.btnNext -> {
                checkBasicFields()
            }
        }
    }

    private fun checkBasicFields() {

        isSelected = false
        requestBuilder.cooking = arrayListOf()
        for (item in skillList) {
            if (item.isSelect) {
                isSelected = true
                requestBuilder.cooking!!.add(item.id)
            }
        }
        if (!isSelected) {
                binding.layoutNext.tvErrorMain.text = getString(R.string.please_select_one_of_them)
                binding.layoutNext.tvErrorMain.visibility = View.VISIBLE
            return
        }
            if (fromExpMainSkills){
                val intent = Intent()
                intent.putExtra(Constants.INTENT_KEY_DATA,cookingIds) // Ensure it's an ArrayList
                setResult(1007, intent)
                finish()
                endAct(this@CookingActivity)
            }else if (fromProfile || isCookFromEmployer) {
                val intent = Intent()
                intent.withSerialized(Constants.INTENT_KEY_DATA, ArrayList(skillList)) // Ensure it's an ArrayList
                setResult(1007, intent)
                finish()
                endAct(this@CookingActivity)
            }else {
                if (Utils.isNetworkAvailableWithoutMessage(this)) {
                apiUpdateStep3(requestBuilder)
                }
                else {
                    internetDialogShow()
                }
            }
    }
    private fun apiUpdateStep3(requestBuilder: ProfileRequest) {
        viewModel.updateProfile(requestBuilder, this).observeResource(this) {
            if (it.data?.status != null) {
                if (it.data.status!!) {
                    goToNextScreen()
                } else {
                    onInfo(it.data.message)
                }
            }
        }
    }
    private fun getCook() {
        viewModel.getCook(this@CookingActivity)
            .observeResource(this, onError = {
                binding.layoutNext.btnNext.visibility = View.GONE
                processError(it.errorMessage, it.exception, it.statusCode)
            }) {
                if (it.data?.status != null) {
                    if (it.data.status!!) {
                        skillList.clear()
                        skillList.addAll(it.data.dataObject!!)
                        if (cookingIds.isNotEmpty()) {
                            for (item in skillList) {
                                for (id in Utils.getIdsList(cookingIds)) {
                                    if (item.id == id) {
                                        item.isSelect = true
                                    }
                                }
                            }
                        }
                        //noinspection NotifyDataSetChanged
                        adapter.notifyDataSetChanged()
                        binding.layoutNext.btnNext.visibility = View.VISIBLE
                    } else {
                        binding.layoutNext.btnNext.visibility = View.GONE
                        onInfo(it.data.message!!)
                    }
                }
            }
    }
    private fun setUpRecyclerView() {
        adapter = RecyclerViewAdapter(skillList, this, R.layout.item_more_skills)
        binding.recyclerView.itemAnimator = null
        binding.recyclerView.adapter = adapter
        val layoutManager = FlexboxLayoutManager(this)
        layoutManager.flexWrap = FlexWrap.WRAP
        layoutManager.flexDirection = FlexDirection.ROW
        layoutManager.justifyContent = JustifyContent.FLEX_START
        layoutManager.alignItems = AlignItems.FLEX_START
        binding.recyclerView.layoutManager = layoutManager

    }
    override fun onItemClick(view: View, `object`: RolesResponse) {
        when (view.id) {
            R.id.containerMain -> {
                skillList.forEach { role ->
                    if (role == `object`) {
                        role.isSelect = !role.isSelect
                        updateContinueButton(role.isSelect)
                    }
                }
                // Notify the adapter for updated UI
                adapter.notifyItemChanged(skillList.indexOf(`object`))
                // Check if any item remains selected
                val isSelected = skillList.any { it.isSelect }
                updateContinueButton(isSelected)
            }
        }
    }

    // Helper method for UI updates
    private fun updateContinueButton(isActive: Boolean) {
        val (textColorRes, backgroundRes) = if (isActive) {
            R.color.white to R.drawable.drawable_button_bg
        } else {
            R.color._C6C6C6 to R.drawable.drawable_edittext_gray_round
        }
        binding.layoutNext.btnNext.apply {
            setTextColor(ContextCompat.getColor(this@CookingActivity, textColorRes))
            background = ContextCompat.getDrawable(this@CookingActivity, backgroundRes)
        }
        if (isActive) {
            binding.layoutNext.tvErrorMain.visibility = View.GONE
            binding.txtCookError.visibility = View.GONE
        }
    }
    private fun goToNextScreen() {
        val intent = Intent()
        intent.putExtra(Constants.INTENT_KEY_DATA, cookingIds)
        setResult(1007, intent)
        finish()
        endAct(this@CookingActivity)
    }
}
