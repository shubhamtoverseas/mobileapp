package ai.maidmatch.ui.worker.activities
import dagger.hilt.android.AndroidEntryPoint
import ai.maidmatch.utils.setBackgroundRes

import ai.maidmatch.R
import ai.maidmatch.adapters.RecyclerViewAdapter
import ai.maidmatch.api.request.ProfileRequest
import ai.maidmatch.api.response.InternalStatus
import ai.maidmatch.base.BaseActivity
import ai.maidmatch.databinding.ActivityMoreSkillsBinding
import ai.maidmatch.interfaces.OnItemClickListener
import ai.maidmatch.models.RolesResponse
import ai.maidmatch.`object`.Constants
import ai.maidmatch.`object`.FontManager
import ai.maidmatch.`object`.IntentSerializationHelper.serializedExtra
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
import kotlinx.serialization.json.Json

@AndroidEntryPoint
class MoreSkillsActivity : BaseActivity(), OnItemClickListener<RolesResponse> {

    lateinit var binding: ActivityMoreSkillsBinding
    lateinit var viewModel: ApiViewModel

    lateinit var skillList: ArrayList<RolesResponse>
    private lateinit var skillListServer: ArrayList<RolesResponse>

    lateinit var adapter: RecyclerViewAdapter<RolesResponse>

    var requestBuilder = ProfileRequest()

    private var selectedIds: ArrayList<Int> = arrayListOf()
    private var isSelected = false
    private var fromProfile = false
    private var isCookFromEmployer = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        binding = DataBindingUtil.setContentView(this, R.layout.activity_more_skills)

        FontManager.applyLocalizedFont(binding.root, this)

        setUpToolbar()
        init()

        binding.layoutNext.btnNext.setTextColor(
            ContextCompat.getColor(this, R.color._C6C6C6)
        )

        binding.layoutNext.btnNext.setBackgroundRes(R.drawable.drawable_edittext_gray_round)

        onBackPressedDispatcher.addCallback(this, onBackPressedCallback)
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

        skillList = arrayListOf()
        skillListServer = arrayListOf()

        if (intent.hasExtra(Constants.INTENT_KEY_DATA)) {

            val requestJson = intent.getStringExtra(Constants.INTENT_KEY_DATA)

            val jsonRaw = Json { ignoreUnknownKeys = true }

            requestBuilder = requestJson?.let {
                jsonRaw.decodeFromString<ProfileRequest>(it)
            } ?: ProfileRequest()
        }

        if (intent.hasExtra(Constants.INTENT_KEY_DATA_TWO)) {
            skillListServer =
                intent.serializedExtra(Constants.INTENT_KEY_DATA_TWO) ?: arrayListOf()
        }

        if (intent.hasExtra(Constants.INTENT_KEY_DATA_THREE)) {
            fromProfile =
                intent.getBooleanExtra(Constants.INTENT_KEY_DATA_THREE, false)
        }

        if (fromProfile) {
            binding.layoutNext.btnNext.text = resources.getText(R.string.done)
        }

        if (intent.hasExtra(Constants.INTENT_KEY_DATA_FOUR)) {
            selectedIds =
                intent.getIntegerArrayListExtra(Constants.INTENT_KEY_DATA_FOUR)
                    ?: arrayListOf()
        }

        if (intent.hasExtra(Constants.INTENT_KEY_DATA_FIVE)) {
            isCookFromEmployer =
                intent.getBooleanExtra(Constants.INTENT_KEY_DATA_FIVE, false)
        }

        if (isCookFromEmployer) {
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

            R.id.ivBack -> finish()

            R.id.btnNext -> checkBasicFields()
        }
    }

    private fun checkBasicFields() {

        isSelected = false
        requestBuilder.cooking = arrayListOf()

        skillList.forEach {
            if (it.isSelect) {
                isSelected = true
                requestBuilder.cooking!!.add(it.id)
            }
        }

        if (!isSelected) {
            binding.layoutNext.tvErrorMain.text =
                getString(R.string.please_select_one_of_them)
            binding.layoutNext.tvErrorMain.visibility = View.VISIBLE
            return
        }

        if (Utils.isNetworkAvailableWithoutMessage(this)) {

            if (fromProfile || isCookFromEmployer) {

                val intent = Intent()

                intent.withSerialized(
                    Constants.INTENT_KEY_DATA,
                    ArrayList(skillList)
                )

                setResult(1007, intent)

                finish()

                endAct(this)

            } else {
                apiUpdateStep3(requestBuilder)
            }

        } else {
            internetDialogShow()
        }
    }

    private fun getCook() {

        viewModel.getCook(this).observeResource(
            this,
            onError = {

                binding.layoutNext.btnNext.visibility = View.GONE

                processError(it.errorMessage, it.exception, it.statusCode)
            }
        ) {

            if (it.data?.status == true) {

                skillList.clear()

                skillList.addAll(it.data.dataObject!!)

                if (fromProfile && selectedIds.isNotEmpty()) {

                    skillList.forEach { item ->
                        if (selectedIds.contains(item.id)) {
                            item.isSelect = true
                            isSelected = true
                        }
                    }

                } else if (skillListServer.isNotEmpty()) {

                    val serverIds = skillListServer.map { it.id }

                    skillList.forEach { item ->
                        if (serverIds.contains(item.id)) {
                            item.isSelect = true
                            isSelected = true
                        }
                    }
                } else if (!fromProfile) {
                    // Fetch saved cooking selections from server profile
                    fetchSavedCookingFromProfile()
                }

                adapter.notifyDataSetChanged()

                binding.layoutNext.btnNext.visibility = View.VISIBLE

                if (isSelected) {

                    binding.layoutNext.btnNext.setTextColor(
                        ContextCompat.getColor(this, R.color.white)
                    )

                    binding.layoutNext.btnNext.setBackgroundRes(R.drawable.drawable_button_bg)
                }

            } else {

                binding.layoutNext.btnNext.visibility = View.GONE

                onInfo(it.data?.message ?: "")
            }
        }
    }

    private fun setUpRecyclerView() {

        adapter =
            RecyclerViewAdapter(skillList, this, R.layout.item_more_skills)

        binding.recyclerView.itemAnimator = null

        binding.recyclerView.adapter = adapter

        val layoutManager = FlexboxLayoutManager(this)

        layoutManager.flexWrap = FlexWrap.WRAP
        layoutManager.flexDirection = FlexDirection.ROW
        layoutManager.justifyContent = JustifyContent.FLEX_START
        layoutManager.alignItems = AlignItems.FLEX_START

        binding.recyclerView.layoutManager = layoutManager
    }

    /**
     * Fetch the user's profile from server to get previously saved cooking selections.
     * Used when cookingList was not passed through the intent chain.
     */
    private fun fetchSavedCookingFromProfile() {
        viewModel.getProfileData(this).observe(this) {
            when (it.internalStatus) {
                InternalStatus.SUCCESS -> {
                    if (it.data?.status == true) {
                        val savedCooking = it.data.dataObject?.worker?.cooking ?: emptyList()
                        if (savedCooking.isNotEmpty()) {
                            val serverIds = savedCooking.map { c -> c.id }
                            skillList.forEach { item ->
                                if (serverIds.contains(item.id)) {
                                    item.isSelect = true
                                    isSelected = true
                                }
                            }
                            adapter.notifyDataSetChanged()
                            if (isSelected) {
                                binding.layoutNext.btnNext.setTextColor(
                                    ContextCompat.getColor(this, R.color.white)
                                )
                                binding.layoutNext.btnNext.setBackgroundRes(R.drawable.drawable_button_bg)
                            }
                        }
                    }
                }
                else -> { /* no-op */ }
            }
        }
    }

    override fun onItemClick(view: View, `object`: RolesResponse) {

        when (view.id) {

            R.id.containerMain -> {

                `object`.isSelect = !`object`.isSelect

                if (`object`.isSelect) {

                    binding.layoutNext.tvErrorMain.visibility = View.GONE

                    binding.layoutNext.btnNext.setTextColor(
                        ContextCompat.getColor(this, R.color.white)
                    )

                    binding.layoutNext.btnNext.setBackgroundRes(R.drawable.drawable_button_bg)
                }

                adapter.notifyItemChanged(skillList.indexOf(`object`))

                val isAnySelected = skillList.any { it.isSelect }

                if (!isAnySelected) {

                    binding.layoutNext.btnNext.setTextColor(
                        ContextCompat.getColor(this, R.color._C6C6C6)
                    )

                    binding.layoutNext.btnNext.setBackgroundRes(R.drawable.drawable_edittext_gray_round)
                }
            }
        }
    }

    private fun apiUpdateStep3(requestBuilder: ProfileRequest) {

        viewModel.updateProfile(requestBuilder, this).observeResource(this) {

            if (it.data?.status == true) {
                goToNextScreen()
            } else {
                onInfo(it.data?.message)
            }
        }
    }

    private fun goToNextScreen() {

        if (isLocalWorker()) {
            startActivity(Intent(this, Step4Activity::class.java))
        } else {
            // Always show Work Experience 1 first
            startActivity(
                Intent(
                    this,
                    AddNewExperienceActivity::class.java
                ).putExtra(
                    Constants.INTENT_KEY_DATA_THREE,
                    true
                ).putExtra(
                    Constants.INTENT_KEY_DATA_NINE,
                    requestBuilder.step ?: 4
                ).putExtra(
                    Constants.INTENT_KEY_EXP_NUMBER,
                    1 // start from WE1
                )
            )
        }
        startAct(this)
        // Don't finish() — keep in back stack for back navigation
    }
}
