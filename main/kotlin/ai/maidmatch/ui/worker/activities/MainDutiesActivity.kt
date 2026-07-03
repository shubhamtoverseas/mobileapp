package ai.maidmatch.ui.worker.activities
import dagger.hilt.android.AndroidEntryPoint

import ai.maidmatch.R
import ai.maidmatch.adapters.RecyclerViewAdapter
import ai.maidmatch.base.BaseActivity
import ai.maidmatch.databinding.ActivityMainDutiesBinding
import ai.maidmatch.interfaces.OnItemClickListener
import ai.maidmatch.models.RolesResponse
import ai.maidmatch.ui.worker.activities.Step3Activity.Companion.expCount
import ai.maidmatch.`object`.Constants
import ai.maidmatch.`object`.FontManager
import ai.maidmatch.utils.Utils
import ai.maidmatch.utils.observeResource
import ai.maidmatch.viewmodel.ApiViewModel
import android.content.Intent
import android.os.Bundle
import android.view.View
import androidx.activity.OnBackPressedCallback
import androidx.activity.result.contract.ActivityResultContracts
import androidx.databinding.DataBindingUtil
import androidx.lifecycle.ViewModelProvider
import androidx.recyclerview.widget.GridLayoutManager


@AndroidEntryPoint
class MainDutiesActivity : BaseActivity(), OnItemClickListener<RolesResponse> {

    lateinit var binding: ActivityMainDutiesBinding
    lateinit var viewModel: ApiViewModel
    lateinit var skillList: ArrayList<RolesResponse>
    lateinit var ids: ArrayList<Int>
    lateinit var adapter: RecyclerViewAdapter<RolesResponse>
    private var skillsCount = 0
    private var fromProfile = false
    private var cookingIds = ""
    private var fromAddNewExp =false
    private var roleID = 0

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = DataBindingUtil.setContentView(this, R.layout.activity_main_duties)
        FontManager.applyLocalizedFont(binding.root,this)

        if (intent.hasExtra(Constants.INTENT_KEY_DATA_FIVE)) {
            roleID = intent.getIntExtra(Constants.INTENT_KEY_DATA_FIVE, 0)
        }
        if (intent.hasExtra(Constants.INTENT_KEY_DATA_THREE)) {
            cookingIds = intent.getStringExtra(Constants.INTENT_KEY_DATA_THREE)!!
        }
        if (intent.hasExtra(Constants.INTENT_KEY_DATA_FOUR)) {
            fromAddNewExp = intent.getBooleanExtra(Constants.INTENT_KEY_DATA_FOUR,false)
        }
        if (intent.hasExtra(Constants.INTENT_KEY_DATA_SIX)) {
            fromProfile = intent.getBooleanExtra(Constants.INTENT_KEY_DATA_SIX,false)
        }
        setUpToolbar()
        init()
        onBackPressedDispatcher.addCallback(this,onBackPressedCallback)
    }

    fun setUpToolbar() {
        if(!fromProfile){
            binding.toolBar.tvTitle.text = buildString {
                append(getString(R.string.work_experience))
                append(" ")
                append(expCount)
            }
        }else{
            binding.toolBar.tvTitle.text = getString(R.string.main_duties)
        }

        binding.toolBar.ivBack.visibility = View.VISIBLE
        binding.clickListener = this
        statusBarColor(R.color.white)
    }
   fun init() {
        skillList = arrayListOf()
        ids = arrayListOf()
        if (intent.hasExtra(Constants.INTENT_KEY_DATA)) {
            ids = intent.getIntegerArrayListExtra(Constants.INTENT_KEY_DATA) as ArrayList<Int>
        }
        setUpRecyclerView()
        viewModel = ViewModelProvider(this)[ApiViewModel::class.java]
        observeLoaderAndError(viewModel)
        binding.layoutNext.btnNext.text = getString(R.string.confirm)
        if (Utils.isNetworkAvailableWithoutMessage(this)) {
            getSkills()
        }
    }

    override fun onClick(view: View?) {
        super.onClick(view)
        when (view?.id) {
            R.id.ivBack -> {
                if(fromProfile){
                    finish()
                }
                else if(!fromAddNewExp){
                    setResult(1002, intent)
                }
                finish()
            }
            R.id.btnNext -> {
                if (Utils.isNetworkAvailableWithoutMessage(this)) {
                    if (skillsCount < 1) {
                        binding.layoutNext.tvErrorMain.visibility = View.VISIBLE
                        binding.layoutNext.tvErrorMain.text = getString(R.string.please_select_main_duties)
                        return
                    }
                    else {
                        binding.layoutNext.tvErrorMain.visibility = View.GONE
                        ids.clear()
                        for (item in skillList) {
                            if (item.isSelect) {
                                ids.add(item.id)
                            }
                        }
                        if (ids.contains(10)) {
                            resultLauncher.launch(
                                Intent(this@MainDutiesActivity, CookingActivity::class.java)
                                    .putExtra(Constants.INTENT_KEY_DATA_SIX,true)
                                    .putExtra(Constants.INTENT_KEY_DATA,cookingIds)
                            )
                            startAct(this)
                        }
                        else {
                            val intent = Intent()
                            intent.putIntegerArrayListExtra(Constants.INTENT_KEY_DATA, ids)
                            setResult(1001, intent)
                            finish()
                            endAct(this@MainDutiesActivity)
                        }
                    }
                } else {
                    internetDialogShow()
                }
            }
        }
    }
    private val onBackPressedCallback = object : OnBackPressedCallback(true) {
        override fun handleOnBackPressed() {
            if(fromProfile){
              finish()
            }
            else if(!fromAddNewExp){
                setResult(1002)
            }
            finish()
        }
    }
    var resultLauncher =
        registerForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
            if (result.resultCode == 1007) {
                if (result.data!!.hasExtra(Constants.INTENT_KEY_DATA)) {
                    cookingIds =
                        result.data!!.getStringExtra(Constants.INTENT_KEY_DATA)!!
                    val intent = Intent()
                    intent.putIntegerArrayListExtra(Constants.INTENT_KEY_DATA, ids)
                    intent.putExtra(Constants.INTENT_KEY_DATA_TWO, cookingIds)
                    setResult(1001, intent)
                    finish()
                    endAct(this@MainDutiesActivity)
                }
            }
        }

    private fun getSkills() {
        viewModel.getSkillList(this@MainDutiesActivity)
            .observeResource(this, onError = {
                binding.layoutNext.btnNext.visibility = View.GONE
                processError(it.errorMessage, it.exception, it.statusCode)
            }) {
                        if (it.data?.status != null) {
                            if (it.data.status!!) {
                                skillList.clear()
                                skillList.addAll(it.data.dataObject!!)
                                if(roleID ==2) {
                                    for (items in skillList) {
                                        if (items.name == getString(R.string.driving)) {
                                          //  skillsCount = 1
                                            items.isSelect = true
                                        }
                                    }
                                }
                                //noinspection NotifyDataSetChanged
                                adapter.notifyDataSetChanged()
                                if (ids.isNotEmpty()) {
                                    for (skill in skillList) {
                                        for (id in ids) {
                                            if (skill.id == id) {
                                                skill.isSelect = true
                                                skillsCount++                                            }
                                        }
                                    }
                                    if(skillsCount<=2) {
                                        for (items in skillList) {
                                            items.itemsSelected = false
                                        }
                                        //noinspection NotifyDataSetChanged
                                        adapter.notifyDataSetChanged()
                                    }
                                    else if(skillsCount==3) {
                                        for (items in skillList) {
                                            items.itemsSelected = !items.isSelect
                                        }
                                        //noinspection NotifyDataSetChanged
                                        adapter.notifyDataSetChanged()
                                    }else{
                                        for (items in skillList) {
                                            items.itemsSelected = !items.isSelect
                                        }
                                    }
                                }
                                //noinspection NotifyDataSetChanged
                                adapter.notifyDataSetChanged()
                                binding.layoutNext.btnNext.visibility = View.VISIBLE
                                updateDutyConfirmButton()
                            } else {
                                binding.layoutNext.btnNext.visibility = View.GONE
                                onInfo(it.data.message!!)
                            }
                        }
            }
    }

    private fun setUpRecyclerView() {
        adapter = RecyclerViewAdapter(skillList, this, R.layout.item_skills)
        binding.recyclerView.adapter = adapter
        binding.recyclerView.layoutManager = GridLayoutManager(this, 3)
        updateDutyConfirmButton()
    }

    /** Greys out + disables the Confirm button until at least one main duty is selected. */
    private fun updateDutyConfirmButton() {
        val enabled = skillsCount > 0
        binding.layoutNext.btnNext.isEnabled = enabled
        binding.layoutNext.btnNext.setBackgroundResource(
            if (enabled) R.drawable.drawable_button_bg else R.drawable.drawable_button_bg_grey
        )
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
                    if (role == `object` ) {
                        if (role.isSelect) {
                            if(roleID==2 && `object`.name == getString(R.string.driving) ){
                                return
                            }
                            skillsCount--
                            role.isSelect = false
                            if(skillsCount==2) {
                                for (items in skillList) {
                                    items.itemsSelected = false
                                }
                                //noinspection NotifyDataSetChanged
                                adapter.notifyDataSetChanged()
                            }
                        }
                        else {
                            if(roleID==2 &&`object`.name ==getString(R.string.driving) ){
                                return
                            }
                            if (skillsCount <3) {
                                skillsCount++
                                if (skillsCount > 2) {
                                    binding.layoutNext.tvErrorMain.visibility = View.GONE
                                }
                                role.isSelect = true
                                 if(skillsCount==3) {
                                    for (items in skillList) {
                                        items.itemsSelected = !items.isSelect
                                    }
                                     //noinspection NotifyDataSetChanged
                                    adapter.notifyDataSetChanged()
                                }else{
                                    for (items in skillList) {
                                        items.itemsSelected = !items.isSelect
                                    }
                                }
                            }
                        }
                    }
                }
                adapter.notifyItemChanged(skillList.indexOf(`object`))
                updateDutyConfirmButton()
            }
        }
    }
}
