package ai.maidmatch.ui.employer.activities
import dagger.hilt.android.AndroidEntryPoint

import ai.maidmatch.R
import ai.maidmatch.adapters.RecyclerViewAdapter
import ai.maidmatch.api.request.EmployeeProfileRequest
import ai.maidmatch.api.response.InternalStatus
import ai.maidmatch.base.BaseActivity
import ai.maidmatch.databinding.ActivityLastQuestionBinding
import ai.maidmatch.interfaces.OnItemClickListener
import ai.maidmatch.models.BaseModel
import ai.maidmatch.models.JobItem
import ai.maidmatch.models.RolesResponse
import ai.maidmatch.ui.dialogs.DialogSelection
import ai.maidmatch.`object`.Constants
import ai.maidmatch.`object`.FontManager
import ai.maidmatch.`object`.JsonUtil
import ai.maidmatch.utils.Utils
import ai.maidmatch.viewmodel.ApiViewModel
import ai.maidmatch.viewmodel.UserViewModel
import android.content.Intent
import android.os.Bundle
import android.view.View
import androidx.activity.OnBackPressedCallback
import androidx.databinding.DataBindingUtil
import androidx.lifecycle.ViewModelProvider
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.SimpleItemAnimator
import com.google.android.flexbox.AlignItems
import com.google.android.flexbox.FlexDirection
import com.google.android.flexbox.FlexWrap
import com.google.android.flexbox.FlexboxLayoutManager
import com.google.android.flexbox.JustifyContent


@AndroidEntryPoint
class LastQuestionActivity : BaseActivity() , OnItemClickListener<BaseModel> {

    lateinit var binding: ActivityLastQuestionBinding
    private var officeLocationList: ArrayList<RolesResponse> = ArrayList()
    lateinit var userModel: UserViewModel
    lateinit var viewModel: ApiViewModel
    var jobId = 0
    private var officeId = 0

    private var tagLocation = 1003
    private var lastSelect = -1

    lateinit var adapterDialog: RecyclerViewAdapter<BaseModel>
    var linearLayoutManagerDialog: LinearLayoutManager? = null
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = DataBindingUtil.setContentView(this, R.layout.activity_last_question)
        FontManager.applyLocalizedFont(binding.root,this)
        setUpToolbar()
        init()
        Utils.setUpNextButton(
            binding.layoutNext.btnNext,
            getString(R.string.finished),
            binding.layoutNext.tvErrorMain,
            getString(R.string.please_select_location)
        )
        onBackPressedDispatcher.addCallback(this,onBackPressedCallback)
    }
    private val onBackPressedCallback = object : OnBackPressedCallback(true) {
        override fun handleOnBackPressed() {
            finish()
        }
    }

    private fun setUpToolbar() {
        binding.toolBar.tvTitle.visibility = View.VISIBLE
        binding.toolBar.tvTitle.text = resources.getText(R.string.last_question)
        binding.toolBar.ivBack.visibility = View.VISIBLE
        statusBarColor(R.color.white)
    }
    private fun init() {
        binding.layoutNext.btnNext.visibility = View.VISIBLE
        binding.layoutLocation.rlSelection.visibility = View.GONE
        (binding.recyclerLocation.itemAnimator as? SimpleItemAnimator)?.supportsChangeAnimations = false

        officeLocationList = arrayListOf()
        userModel = ViewModelProvider(this)[UserViewModel::class.java]
        viewModel = ViewModelProvider(this)[ApiViewModel::class.java]

        observeLoaderAndError(viewModel)

        jobId = getIntDataFromPreferences(Constants.NEW_JOB_OFFER_ID)

        if (jobId == -1) getJobOfferInDraft()
        if (Utils.isNetworkAvailableWithoutMessage(this)) getOfficeLocation()
    }

    private fun getJobOfferInDraft() {
        viewModel.getEmployerProfileData(this).observe(this) { result ->
            when (result.internalStatus) {
                InternalStatus.LOADING -> enableLoadingBar(true)

                InternalStatus.SUCCESS -> {
                    enableLoadingBar(false)
                    val data = result.data ?: return@observe

                    if (data.status == true) {
                        data.dataObject?.employer?.job?.id?.let { jobId ->
                            this.jobId = jobId
                            putIntDataInPreferences(Constants.NEW_JOB_OFFER_ID, jobId)
                        }
                    } else {
                        onInfo(data.message.orEmpty())
                    }
                }

                InternalStatus.ERROR -> {
                    enableLoadingBar(false)
                    processError(result.errorMessage, result.exception, result.statusCode)
                }

                InternalStatus.IDLE -> Unit // Graceful no-op
            }
        }
    }

    override fun onClick(view: View?) {
        super.onClick(view)
        when (view?.id) {
            R.id.ivBack -> finish()

            R.id.layoutLocation -> {

                DialogSelection(
                    this,
                    tagLocation,
                    officeLocationList,
                    ""
                ).show(supportFragmentManager, null)
            }

            R.id.btnNext -> checkBasicFields()
        }
    }

    private fun checkBasicFields() {
        val hasError = officeId == 0
        binding.layoutNext.tvErrorMain.visibility = if (hasError) View.VISIBLE else View.GONE
        if (hasError) return

        val request = EmployeeProfileRequest().apply {
            officeLocation = officeId
            allFields = 1
            step = 7
        }
        apiUpdateStep5(request)
    }

    private fun getOfficeLocation() {
        userModel.getEmployerBranchList(this).observe(this) { result ->
            when (result.internalStatus) {
                InternalStatus.LOADING -> enableLoadingBar(true)

                InternalStatus.SUCCESS -> {
                    enableLoadingBar(false)
                    val data = result.data ?: return@observe

                    if (data.status == true) {
                        val newList = data.dataObject.orEmpty()
                        if(newList.size==1){
                            val request = EmployeeProfileRequest().apply {
                                officeLocation = newList[0].id
                                allFields = 1
                                step = 7
                            }
                            apiUpdateStep5(request)
                        }else {
                            officeLocationList.clear()
                            officeLocationList.addAll(newList)

                            if (officeLocationList.isNotEmpty()) {
                                setupOfficeRecycler()
                            }
                        }
                    } else {
                        onInfo(data.message.orEmpty())
                    }
                }

                InternalStatus.ERROR -> {
                    enableLoadingBar(false)
                    processError(result.errorMessage, result.exception, result.statusCode)
                }

                InternalStatus.IDLE -> Unit
            }
        }
    }

    private fun setupOfficeRecycler() {
        val layoutManager = FlexboxLayoutManager(this).apply {
            flexWrap = FlexWrap.WRAP
            flexDirection = FlexDirection.ROW
            justifyContent = JustifyContent.FLEX_START
            alignItems = AlignItems.FLEX_START
        }

        adapterDialog = RecyclerViewAdapter(
            officeLocationList,
            this,
            R.layout.item_office_locations
        )

        binding.recyclerLocation.apply {
            this.layoutManager = layoutManager
            adapter = adapterDialog
            (itemAnimator as? SimpleItemAnimator)?.supportsChangeAnimations = false
        }
    }

    private fun apiUpdateStep5(request: EmployeeProfileRequest) {
        viewModel.addUpdateEmployerJob(request, this, jobId).observe(this) { result ->
            when (result.internalStatus) {
                InternalStatus.LOADING -> enableLoadingBar(true)

                InternalStatus.SUCCESS -> {
                    enableLoadingBar(false)
                    val data = result.data ?: return@observe

                    if (data.status == true) {
                        goToNextScreen(data.dataObject)
                    } else {
                        onInfo(data.message.orEmpty())
                    }
                }

                InternalStatus.ERROR -> {
                    enableLoadingBar(false)
                    processError(result.errorMessage, result.exception, result.statusCode)
                }

                InternalStatus.IDLE -> Unit
            }
        }
    }

    private fun goToNextScreen(response: JobItem?) {
        response ?: return
        val employer = response.employerForStaffItem ?: return

        putIntDataInPreferences(Constants.PREFERENCE_KEY_LOGIN_STEP, 6)
        putBooleanDataInPreferences(Constants.SIGN_UP_JOB_OFFER, false)
        putBooleanDataInPreferences(Constants.PREFERENCE_KEY_USER_IS_INTRO_MATCHED, true)

        employer.id?.let {
            putIntDataInPreferences(Constants.PREFERENCE_KEY_USER_ID, it)
        }

        putStringDataInPreferences(
            Constants.PREFERENCE_KEY_USER_DATA,
            JsonUtil.instance.encodeToString(employer)
        )

        startActivity(
            Intent(this, HomeActivityEmployer::class.java)
                .putExtra(Constants.INTENT_KEY_DATA, true)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK)
        )

        startAct(this)
        finish()
    }

    override fun onItemClick(view: View, `object`: BaseModel) {
        if (`object` is RolesResponse && view.id == R.id.containerMain) {
            val newIndex = officeLocationList.indexOf(`object`)
            if (newIndex == -1) return
            // Deselect previous
            if (lastSelect != -1 && lastSelect != newIndex) {
                officeLocationList[lastSelect].isSelect = false
                adapterDialog.notifyItemChanged(lastSelect)
            }
            // Select new
            officeLocationList[newIndex].isSelect = true
            adapterDialog.notifyItemChanged(newIndex)

            lastSelect = newIndex
            officeId = officeLocationList[newIndex].id
        }
    }
}
