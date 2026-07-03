package ai.maidmatch.ui.employer.activities.job
import dagger.hilt.android.AndroidEntryPoint
import ai.maidmatch.utils.setBackgroundRes

import ai.maidmatch.R
import ai.maidmatch.adapters.RecyclerViewAdapter
import ai.maidmatch.base.BaseActivity
import ai.maidmatch.databinding.ActivityJobMainDutyBinding
import ai.maidmatch.interfaces.OnItemClickListener
import ai.maidmatch.models.RolesResponse
import ai.maidmatch.`object`.Constants
import ai.maidmatch.`object`.FontManager
import ai.maidmatch.`object`.IntentSerializationHelper.serializedExtra
import ai.maidmatch.`object`.IntentSerializationHelper.withSerialized
import ai.maidmatch.utils.Utils
import ai.maidmatch.utils.observeResource
import ai.maidmatch.viewmodel.ApiViewModel
import ai.maidmatch.viewmodel.UserViewModel
import android.content.Intent
import android.os.Bundle
import android.view.View
import androidx.activity.OnBackPressedCallback
import androidx.core.content.ContextCompat
import androidx.databinding.DataBindingUtil
import androidx.lifecycle.ViewModelProvider
import androidx.recyclerview.widget.GridLayoutManager


@AndroidEntryPoint
class MainDutyActivityEmployer : BaseActivity(), OnItemClickListener<RolesResponse> {

    lateinit var binding: ActivityJobMainDutyBinding
    lateinit var viewModel: ApiViewModel
    lateinit var userModel: UserViewModel
    lateinit var skillList: ArrayList<RolesResponse>
    private lateinit var othersList: ArrayList<RolesResponse>
    lateinit var adapter: RecyclerViewAdapter<RolesResponse>
    private var skillsCount = 0
    private var isCook = false
    var request = ArrayList<RolesResponse>()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        statusBarColor(R.color.white)
        binding = DataBindingUtil.setContentView(this, R.layout.activity_job_main_duty)
        FontManager.applyLocalizedFont(binding.root,this)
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
        if (intent.hasExtra(Constants.INTENT_KEY_DATA)) {
            request = intent.serializedExtra<ArrayList<RolesResponse>>(Constants.INTENT_KEY_DATA) ?: arrayListOf()
        }
        if (intent.hasExtra(Constants.INTENT_KEY_DATA_TWO)) {
            othersList = intent.serializedExtra<ArrayList<RolesResponse>>(Constants.INTENT_KEY_DATA_TWO) ?: arrayListOf()
        }
            binding.toolBar.tvTitle.text = getString(R.string.edit_job)
            binding.textView.text = getString(R.string.other_responsibility)
            binding.textViewHint.visibility = View.GONE

            binding.toolBar.ivBack.visibility = View.VISIBLE
            statusBarColor(R.color.white)
    }

    private fun init() {

        skillList = arrayListOf()

        setUpRecyclerView()
        viewModel = ViewModelProvider(this)[ApiViewModel::class.java]
        observeLoaderAndError(viewModel)
        userModel = ViewModelProvider(this)[UserViewModel::class.java]
        observeLoaderAndError(userModel)
        if (Utils.isNetworkAvailableWithoutMessage(this)) {
            getSkills()
        }
        binding.layoutNext.btnNext.visibility = View.GONE
    }

    override fun onClick(view: View?) {
        super.onClick(view)
        when (view?.id) {
            R.id.ivBack -> {
                finish()
            }
            R.id.btnNext -> {
            binding.layoutNext.tvErrorMain.visibility = View.GONE
            goToNextScreen(skillList)
            }
        }
    }

    private fun getSkills() {
        viewModel.getSkillList(this@MainDutyActivityEmployer)
            .observeResource(this, onError = {
                binding.layoutNext.btnNext.visibility = View.GONE
                processError(it.errorMessage, it.exception, it.statusCode)
            }) {
                if (it.data?.status != null) {
                    if (it.data.status!!) {
                        skillList.clear()
                        skillList.addAll(it.data.dataObject!!)
                        //noinspection NotifyDataSetChanged
                        adapter.notifyDataSetChanged()
                        setProfileData(request)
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

    private fun setUpRecyclerView() {
        adapter = RecyclerViewAdapter(skillList, this, R.layout.item_skills)
        binding.recyclerView.adapter = adapter
        binding.recyclerView.layoutManager = GridLayoutManager(this, 3)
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
                    for (role in skillList) {
                        if (role == `object`) {
                            if (role.isSelect) {
                                skillsCount--
                                role.isSelect = false
                                if (role.id == 10) {
                                    isCook = false
                                }
                            } else {
                                skillsCount++
                                role.isSelect = true
                            }
                        }
                    }
                    binding.layoutNext.btnNext.setBackgroundRes(R.drawable.drawable_button_bg)
                    binding.layoutNext.btnNext.text =
                        resources.getString(R.string.save)
                adapter.notifyItemChanged(skillList.indexOf(`object`))
            }
        }
    }

    private fun setProfileData(response: ArrayList<RolesResponse>) {

            if (response.isNotEmpty()) {

                for (ids in response) {
                    for (item in skillList) {
                        if (ids.id == item.id) {
                            item.isSelect = false
                            item.itemsSelected = true
                            item.selectedId2 = 5 // for set alpha
                        }
                    }
                }
                if (othersList.isNotEmpty()) {
                    skillsCount = 0
                    for (others in othersList) {
                        for (item in skillList) {
                            if (others.id == item.id && !item.isSelect) {
                                item.isSelect = true
                                skillsCount++
                            }
                        }
                    }
                }
                //noinspection NotifyDataSetChanged
                adapter.notifyDataSetChanged()
                binding.layoutNext.btnNext.text =
                    resources.getString(R.string.save)
                if (skillsCount == 0) {
                    binding.layoutNext.btnNext.setBackgroundRes(R.drawable.drawable_button_bg_grey)

                } else {
                    binding.layoutNext.btnNext.setBackgroundRes(R.drawable.drawable_button_bg)
                }
                binding.layoutNext.btnNext.visibility = View.VISIBLE
            }else{
                binding.layoutNext.btnNext.setBackgroundRes(R.drawable.drawable_button_bg_grey)
                binding.layoutNext.btnNext.visibility = View.VISIBLE
            }

    }

    private fun goToNextScreen(skillList: ArrayList<RolesResponse>) {
        val intent = Intent()
        intent.withSerialized(Constants.INTENT_KEY_DATA, skillList)
//        if (isMainDuty) {
//            setResult(1005, intent)
//        } else {
            setResult(1006, intent)
 //       }
        finish()
        endAct(this)
    }
}
