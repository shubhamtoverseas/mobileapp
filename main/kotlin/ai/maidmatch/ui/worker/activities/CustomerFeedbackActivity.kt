package ai.maidmatch.ui.worker.activities
import dagger.hilt.android.AndroidEntryPoint
import ai.maidmatch.utils.setBackgroundRes

import ai.maidmatch.R
import ai.maidmatch.base.BaseActivity
import ai.maidmatch.databinding.ActivityCustomerFeedbackBinding
import ai.maidmatch.ui.employer.activities.GivesFeedbackActivity
import ai.maidmatch.`object`.Constants
import ai.maidmatch.`object`.FontManager
import ai.maidmatch.utils.Utils
import ai.maidmatch.viewmodel.UserViewModel
import android.content.Intent
import android.os.Bundle
import android.view.View
import androidx.activity.OnBackPressedCallback
import androidx.activity.result.contract.ActivityResultContracts

import androidx.core.content.ContextCompat
import androidx.databinding.DataBindingUtil
import androidx.lifecycle.ViewModelProvider

@AndroidEntryPoint
class CustomerFeedbackActivity : BaseActivity(), View.OnClickListener {

    private lateinit var binding: ActivityCustomerFeedbackBinding
    private lateinit var userViewModel: UserViewModel
    private var feedbackType = Constants.CUSTOMER_SERVICE

    private val resultLauncher =
        registerForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
            if (result.resultCode == 1001) finish()
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = DataBindingUtil.setContentView(this, R.layout.activity_customer_feedback)
        FontManager.applyLocalizedFont(binding.root, this)
        setupToolbar()
        validateViews()
        setupNextButton()
        setupRatingBar()
        setupClickListeners()
        userViewModel = ViewModelProvider(this)[UserViewModel::class.java]
        observeLoaderAndError(userViewModel)
        onBackPressedDispatcher.addCallback(this, object : OnBackPressedCallback(true) {
            override fun handleOnBackPressed() {
                finish()
            }
        })
    }

    private fun setupToolbar() {
        binding.toolBar.apply {
            ivBack.visibility = View.INVISIBLE
            ivRight.visibility = View.VISIBLE
            ivRight.setBackgroundRes(R.drawable.ic_cross_new)
            tvTitle.text = if (getIntDataFromPreferences(Constants.PREFERENCE_KEY_USER_ROLE) == Constants.HELPER)
                resources.getText(R.string.customer_feedback)
            else
                resources.getText(R.string.give_feedback)
        }
        binding.ivEmployer.background = ContextCompat.getDrawable(
            this,
            if (getIntDataFromPreferences(Constants.PREFERENCE_KEY_USER_ROLE) == Constants.HELPER)
                R.drawable.ic_feedback_employee
            else
                R.drawable.ic_feedback_helper
        )
        statusBarColor(R.color.white)
        binding.clickListener = this
    }

    private fun setupNextButton() {
        Utils.setUpNextButton(
            binding.layoutNext.btnNext,
            getString(R.string._continue),
            binding.layoutNext.tvErrorMain,
            resources.getString(R.string.all_fields_required)
        )
    }

    private fun setupRatingBar() {
        binding.rtbFeedbackRating.setOnRatingBarChangeListener { ratingBar, rating, _ ->
            if (rating < 1.0f) ratingBar.rating = 1.0f
        }
    }

    private fun setupClickListeners() {
        // Register click listeners on all interactive views.
        binding.toolBar.ivRight.setOnClickListener(this)
        binding.card1.setOnClickListener(this)
        binding.ivCustomerService.setOnClickListener(this)
        binding.card2.setOnClickListener(this)
        binding.ivEmployer.setOnClickListener(this)
        binding.card3.setOnClickListener(this)
        binding.ivReport.setOnClickListener(this)
        binding.card4.setOnClickListener(this)
        binding.ivOther.setOnClickListener(this)
        binding.layoutNext.btnNext.setOnClickListener(this)
    }

    private fun validateViews() {
        when (getIntDataFromPreferences(Constants.PREFERENCE_KEY_USER_ROLE)) {
            Constants.HELPER -> binding.tvUserType.text = getString(R.string.employer)
            Constants.EMPLOYEE -> binding.tvUserType.text = getString(R.string.helper)
        }
    }

    override fun onClick(view: View?) {
        when (view?.id) {
            R.id.ivRight -> finish()
            R.id.card1, R.id.ivCustomerService -> selectRole(Constants.CUSTOMER_SERVICE)
            R.id.card2, R.id.ivEmployer ->
                if(getIntDataFromPreferences(Constants.PREFERENCE_KEY_USER_ROLE)==Constants.HELPER)
                    selectRole("employer")
                else
                    selectRole("helper")
            R.id.card3, R.id.ivReport -> selectRole(Constants.REPORT)
            R.id.card4, R.id.ivOther -> selectRole(Constants.OTHER)
            R.id.btnNext -> {
                val intent = Intent(this, GivesFeedbackActivity::class.java).apply {
                    putExtra(Constants.INTENT_KEY_DATA, binding.rtbFeedbackRating.rating.toInt())
                    putExtra(Constants.INTENT_KEY_DATA_TWO, feedbackType)
                }
                resultLauncher.launch(intent)
                startAct(this)
            }
        }
    }

    private fun selectRole(selectedRole: String) {
        feedbackType = selectedRole
        val defaultStrokeColor = ContextCompat.getColor(this, R.color.border_color)
        val selectedStrokeColor = ContextCompat.getColor(this, R.color._009AFA)
        val unselectedStrokeWidth = resources.getDimensionPixelSize(R.dimen._1sdp)
        val selectedStrokeWidth = resources.getDimensionPixelSize(R.dimen._2sdp)

        // Reset all card styles
        listOf(binding.card1, binding.card2, binding.card3, binding.card4).forEach {
            it.strokeColor = defaultStrokeColor
            it.strokeWidth = unselectedStrokeWidth
        }

        // Apply selected style to the appropriate card
        when (selectedRole) {
            Constants.CUSTOMER_SERVICE -> binding.card1.apply {
                strokeColor = selectedStrokeColor
                strokeWidth = selectedStrokeWidth
            }
            "helper","employer" -> binding.card2.apply {
                strokeColor = selectedStrokeColor
                strokeWidth = selectedStrokeWidth
            }
            Constants.REPORT -> binding.card3.apply {
                strokeColor = selectedStrokeColor
                strokeWidth = selectedStrokeWidth
            }
            Constants.OTHER -> binding.card4.apply {
                strokeColor = selectedStrokeColor
                strokeWidth = selectedStrokeWidth
            }
        }
    }
}
