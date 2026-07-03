package ai.maidmatch.ui.employer.activities
import dagger.hilt.android.AndroidEntryPoint
import ai.maidmatch.utils.setBackgroundRes

import ai.maidmatch.R
import ai.maidmatch.api.request.RequestBuilder
import ai.maidmatch.base.BaseActivity
import ai.maidmatch.binding.DataBindingAdapter
import ai.maidmatch.databinding.ActivityCustomerFeedbackRateMeBinding
import ai.maidmatch.models.EmployeeItem
import ai.maidmatch.models.MyExtraData
import ai.maidmatch.models.WorkerItem
import ai.maidmatch.`object`.Constants
import ai.maidmatch.`object`.FontManager
import ai.maidmatch.utils.Utils
import ai.maidmatch.utils.observeResource
import ai.maidmatch.viewmodel.ApiViewModel
import android.content.Intent
import android.os.Bundle
import android.view.View
import android.widget.RatingBar
import androidx.activity.OnBackPressedCallback
import androidx.core.content.ContextCompat
import androidx.databinding.DataBindingUtil
import androidx.lifecycle.ViewModelProvider
import kotlinx.serialization.json.Json
@AndroidEntryPoint
class CustomerFeedbackRateMeActivity : BaseActivity() {

    lateinit var binding: ActivityCustomerFeedbackRateMeBinding
    var staffId = 0
    lateinit var viewModel: ApiViewModel

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = DataBindingUtil.setContentView(this, R.layout.activity_customer_feedback_rate_me)
        FontManager.applyLocalizedFont(binding.root,this)
        init()
        onBackPressedDispatcher.addCallback(this,onBackPressedCallback)
    }
    private val onBackPressedCallback = object : OnBackPressedCallback(true) {
        override fun handleOnBackPressed() {
            finish()
        }
    }
    private fun setUpToolBar() {
        binding.toolBar.ivBack.visibility = View.INVISIBLE
        binding.toolBar.ivRight.visibility = View.VISIBLE
        binding.toolBar.ivRight.setBackgroundRes(R.drawable.ic_cross_new)
        binding.toolBar.tvTitle.text = resources.getText(R.string.give_feedback)
        statusBarColor(R.color.white)
    }

    private fun init() {
        viewModel = ViewModelProvider(this)[ApiViewModel::class.java]
        observeLoaderAndError(viewModel)
        setUpToolBar()
        Utils.setUpNextButton(
            binding.layoutNext.btnNext,
            getString(R.string.submit),
            binding.layoutNext.tvErrorMain,
            ""
        )
        setDataOnUI()
        binding.rtbFeedbackRating.onRatingBarChangeListener =
            RatingBar.OnRatingBarChangeListener { ratingBar, rating, _ -> if (rating < 1.0f) ratingBar.rating =
                1.0f }
    }

    private fun setDataOnUI() {
        if (getIntDataFromPreferences(Constants.PREFERENCE_KEY_USER_ROLE) == Constants.HELPER) {
            if (getStringDataFromPreferences(Constants.PREFERENCE_KEY_USER_DATA).isNotEmpty()) {

                val jsonString = getStringDataFromPreferences(Constants.PREFERENCE_KEY_USER_DATA)
                val workerItem = if (jsonString.isNotEmpty()) {
                    Json.decodeFromString<WorkerItem>(jsonString)
                } else {
                    null
                }
                if (workerItem!!.staff!=null){
                    if (workerItem.staff.userId != null) {
                        staffId = workerItem.staff.userId!!
                        DataBindingAdapter.loadImage(
                            binding.ivProfile,
                            workerItem.staff.staffImage,
                            ContextCompat.getDrawable(this, R.drawable.ic_profile)!!
                        )
                        binding.txtName.text = buildString {
                            append(workerItem.staff.name)
                            append(" ")
                            append(workerItem.staff.surname)
                        }
                        binding.txtRole.text = resources.getString(R.string.account_manager)
                        binding.txtLocation.text = workerItem.staff.interviewLocation!!.name
                        binding.txtMessage.text =
                            buildString {
                                append(resources.getString(R.string.how_is))
                                append(" ")
                                append(workerItem.staff.name)
                                append(" ")
                                append(workerItem.staff.surname)
                                append(" ")
                                append(resources.getString(R.string.doing_so_far))
                            }
                        }
                    }
                }
        } else {
            if (getStringDataFromPreferences(Constants.PREFERENCE_KEY_USER_DATA).isNotEmpty()) {
                val jsonString = getStringDataFromPreferences(Constants.PREFERENCE_KEY_USER_DATA)
                val employeeItem = Json.decodeFromString<EmployeeItem>(jsonString)
                if (employeeItem.csOwnerInfo != null && employeeItem.csOwnerInfo.userId != null) {
                    staffId = employeeItem.csOwnerInfo.userId!!
                    DataBindingAdapter.loadImage(
                        binding.ivProfile,
                        employeeItem.csOwnerInfo.staffImage,
                        ContextCompat.getDrawable(this, R.drawable.ic_profile)!!
                    )
                    binding.txtName.text =
                        buildString {
                            append(employeeItem.csOwnerInfo.name)
                            append(" ")
                            append(employeeItem.csOwnerInfo.surname)
                        }
                    binding.txtRole.text = resources.getString(R.string.interpreter)
                    binding.txtLocation.text = employeeItem.csOwnerInfo.interviewLocation?.name
                    binding.txtMessage.text =
                        buildString {
                            append(resources.getString(R.string.how_is))
                            append(" ")
                            append(employeeItem.csOwnerInfo.name)
                            append(" ")
                         append(employeeItem.csOwnerInfo.surname)
                            append(" ")
                            append(
                                resources.getString(
                                    R.string.doing_so_far
                                )
                            )
                        }
                }
            }
        }
    }

    override fun onClick(view: View?) {
        super.onClick(view)
        when (view?.id) {
            R.id.ivRight -> {
            finish()
            }
            R.id.btnNext -> {
                checkBasicFields()
            }
        }
    }

    private fun checkBasicFields() {
        if (Utils.isNetworkAvailableWithoutMessage(this)) {
            val request = RequestBuilder()
            request.rating = binding.rtbFeedbackRating.rating.toInt()
            request.comment = binding.txtMore.text.toString()
            request.other_user_id = staffId
            apiFeedback(request)
        } else {
            internetDialogShow()
        }
    }

    private fun apiFeedback(request: RequestBuilder) {

        viewModel.customerFeedback(request, this).observeResource(this) {
            if (it.data?.status != null) {
                if (it.data.status!!) {
                    onInfo(
                        "",
                        it.data.message!!,
                        resources.getString(R.string.ok),
                        this,
                        1001
                    )
                } else {
                    onInfo(it.data.message)
                }
            }
        }
    }

    override fun onDialogClick(isOk: Boolean, tag: Int, extraData: MyExtraData) {
        super.onDialogClick(isOk, tag, extraData)
        if (isOk && tag == 1001) {
            val intent = Intent()
            setResult(1001, intent)
            finish()
            endAct(this@CustomerFeedbackRateMeActivity)
        }
    }
}
