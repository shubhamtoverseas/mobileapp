package ai.maidmatch.ui.employer.activities
import dagger.hilt.android.AndroidEntryPoint
import ai.maidmatch.utils.setBackgroundRes

import ai.maidmatch.MaidMatchApp
import ai.maidmatch.R
import ai.maidmatch.api.request.ProfileRequest
import ai.maidmatch.api.request.RequestBuilder
import ai.maidmatch.base.BaseActivity
import ai.maidmatch.databinding.ActivityAdditionalInfoBinding
import ai.maidmatch.models.MyExtraData
import ai.maidmatch.`object`.Constants
import ai.maidmatch.`object`.FontManager
import ai.maidmatch.`object`.IntentSerializationHelper.serializedExtra
import ai.maidmatch.`object`.IntentSerializationHelper.withSerialized
import ai.maidmatch.utils.Utils
import ai.maidmatch.utils.observeResource
import ai.maidmatch.viewmodel.UserViewModel
import android.content.ActivityNotFoundException
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Color
import android.os.Bundle
import android.text.Html
import android.view.View
import android.view.WindowManager
import android.widget.ImageView
import android.widget.RelativeLayout
import android.widget.TextView
import androidx.activity.OnBackPressedCallback
import androidx.core.content.ContextCompat
import androidx.core.graphics.drawable.toDrawable
import androidx.core.net.toUri
import androidx.databinding.DataBindingUtil
import androidx.lifecycle.ViewModelProvider


@AndroidEntryPoint
class GivesFeedbackActivity : BaseActivity() {

    lateinit var binding: ActivityAdditionalInfoBinding
    lateinit var userModel: UserViewModel
    private var feedBackType = ""
    private var rating = 0
    private var isEmployed = false
    var requestBuilder = ProfileRequest()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = DataBindingUtil.setContentView(this, R.layout.activity_additional_info)
        FontManager.applyLocalizedFont(binding.root,this)
        statusBarColor(R.color.white)
        setDataToViews()
        init()
        Utils.focusCardViewColorChange(binding.cardView,binding.edtAnything,this)
        onBackPressedDispatcher.addCallback(this,onBackPressedCallback)
    }
    private val onBackPressedCallback = object : OnBackPressedCallback(true) {
        override fun handleOnBackPressed() {
            finish()
        }
    }

    private fun init() {
        if (intent.hasExtra(Constants.INTENT_KEY_DATA)) {
            rating = intent.getIntExtra(Constants.INTENT_KEY_DATA, 0)
        }
        if (intent.hasExtra(Constants.INTENT_KEY_DATA_FIVE)) {
            requestBuilder = intent.serializedExtra<ProfileRequest>(Constants.INTENT_KEY_DATA_FIVE)!!
        }
        if (intent.hasExtra(Constants.INTENT_KEY_DATA_TWO)) {
            feedBackType = intent.getStringExtra(Constants.INTENT_KEY_DATA_TWO)!!
        }
        if (intent.hasExtra(Constants.INTENT_KEY_DATA_TEN)) {
            isEmployed = intent.getBooleanExtra(Constants.INTENT_KEY_DATA_TEN, false)
        }
        userModel = ViewModelProvider(this)[UserViewModel::class.java]
        observeLoaderAndError(userModel)
        binding.toolBar.ivBack.visibility = View.INVISIBLE
        binding.toolBar.ivRight.visibility = View.VISIBLE
        binding.toolBar.ivRight.setBackgroundRes(R.drawable.ic_cross_new)
        binding.toolBar.tvTitle.text = resources.getText(R.string.give_feedback)
        binding.layoutNext.tvErrorMain.text = getString(R.string.please_enter_your_comments_before_submit)
        binding.layoutNext.btnNext.setOnClickListener(this)
        binding.toolBar.ivRight.setOnClickListener(this)
        binding.layoutNext.btnNext.text = resources.getString(R.string.submit)
        if (feedBackType == Constants.REPORT) {
            binding.textView.text =
                resources.getString(R.string.kindly_provide_more_details_about_the_issue_so_we_can_work_to_resolve_it)
        }else if(isEmployed){
            binding.toolBar.ivBack.visibility = View.VISIBLE
            binding.toolBar.tvTitle.text =""
            binding.toolBar.ivRight.visibility = View.INVISIBLE
           binding.textView.text = getString(R.string.kindly_provide_more_details_on_your_current_contract_situation)
         //   binding.textView.textSize = resources.getDimension(R.dimen._12sdp)
           binding.layoutNext.root.visibility = View.GONE
           binding.layoutTwoButton.root.visibility = View.VISIBLE
           Utils.setUpTwoButton(
                binding.layoutTwoButton.btnSubmitOne,
                getString(R.string.cancel),
                binding.layoutTwoButton.btnSubmitTwo,
                getString(R.string.submit),
                binding.layoutTwoButton.tvErrorTwoButtons,
                ""
            )
        }else {
            binding.textView.text =
                resources.getString(R.string.please_tell_use_more_about_your_expirence_so_we_can_improve)
        }
    }
    private fun fiveStarDialog() {
        val dialogView = inflateLocalizedView(this, R.layout.dialog_5_star_review)

        val dialogBuilder =
            androidx.appcompat.app.AlertDialog.Builder(this, R.style.dialog_theme)
        dialogBuilder.setCancelable(true)
        dialogBuilder.setView(dialogView)
        val alertDialog = dialogBuilder.create()
        alertDialog.window?.setBackgroundDrawable(Color.TRANSPARENT.toDrawable())
        alertDialog.window?.setDimAmount(0F)
        alertDialog.show()
        val lp = WindowManager.LayoutParams()
        lp.copyFrom(alertDialog.window?.attributes)
        lp.width = WindowManager.LayoutParams.MATCH_PARENT
        lp.height = WindowManager.LayoutParams.MATCH_PARENT
        alertDialog.window?.attributes = lp
        val imvCross = alertDialog.findViewById<ImageView>(R.id.imvCross) as ImageView
        val btnSubmitLater = alertDialog.findViewById<TextView>(R.id.txtSubmitLater) as TextView

        val btnSubmit = alertDialog.findViewById<TextView>(R.id.txtSubmit) as TextView

        val relativeLayout = alertDialog.findViewById<RelativeLayout>(R.id.relativeLayout) as RelativeLayout
        relativeLayout.setOnClickListener {
            alertDialog.dismiss()
        }
        imvCross.setOnClickListener {
            alertDialog.dismiss()
            finish()
        }
        btnSubmitLater.setOnClickListener {

            alertDialog.dismiss()
            finish()

        }
        btnSubmit.setOnClickListener {
            alertDialog.dismiss()
            finish()
            var officeLocation = "https://goo.gl/maps/ptVX4euR9SczU4pRA"
            if(getIntDataFromPreferences(Constants.PREFERENCE_KEY_USER_ROLE)==Constants.HELPER) {
                if (getStringDataFromPreferences(Constants.GPS_COUNTRY_CODE) == "MO") {
                    officeLocation = "https://goo.gl/maps/cL72MyrnQykmYyMJ7"
                } else if (MaidMatchApp.LANGUAGE_CODE == Constants.ENGLISH_CODE) {
                    officeLocation = "https://goo.gl/maps/ptVX4euR9SczU4pRA"
                } else if (getStringDataFromPreferences(Constants.GPS_COUNTRY_CODE) == "ID") {
                    officeLocation = "https://goo.gl/maps/9PzhHgS758o71UTm7"
                }
            }else{
                officeLocation = getStringDataFromPreferences(Constants.PREFERENCE_EMPLOYER_BRANCH_OFFICE)
            }
            val mapIntent = Intent(Intent.ACTION_VIEW, officeLocation.toUri()).apply {
                addCategory(Intent.CATEGORY_BROWSABLE)
            }
            val packageManager = this.packageManager
            try {
                // Prefer Google Maps if available
                packageManager.getPackageInfo("com.google.android.apps.maps", 0)
                mapIntent.setPackage("com.google.android.apps.maps")
            } catch (_: PackageManager.NameNotFoundException) {
                // Google Maps not installed → do nothing, will open in default app
            }

            try {
                startActivity(mapIntent)
            } catch (_: ActivityNotFoundException) {
                // Fallback to browser if no maps app is available
                val browserIntent = Intent(Intent.ACTION_VIEW, officeLocation.toUri())
                startActivity(browserIntent)
            }
            }
    }

/*    private fun Activity.launchInAppReview(
        onComplete: (() -> Unit)? = null,
    ) {
        val reviewManager = ReviewManagerFactory.create(this)
        val request = reviewManager.requestReviewFlow()
        request.addOnCompleteListener { task ->
            if (task.isSuccessful) {
                val reviewInfo = task.result
                val flow = reviewManager.launchReviewFlow(this, reviewInfo)
                flow.addOnCompleteListener {
                    // The flow has finished. The API doesn't indicate whether the user
                    // reviewed or not, or even whether the review dialog was shown.
                    // Therefore, no matter the result, continue with your app's flow.
                    onComplete?.invoke()
                }
            } else {
                // Log or handle error if you want to
                onComplete?.invoke()
            }
            thankYouFeedbackPopup()
        }
    }*/

    private fun thankYouFeedbackPopup() {
        binding.giveUsFeedbackLayout.visibility = View.GONE
        binding.layoutNext.tvErrorMain.visibility = View.GONE
        binding.scrollView.visibility = View.VISIBLE
        binding.layoutNext.btnNext.text = getString(R.string.return_to_main_menu)
        binding.txtThankYouSubText.text =Html.fromHtml(getString(R.string.thank_you_feedback_content_main), Html.FROM_HTML_MODE_LEGACY)
        binding.layoutNext.btnNext.setOnClickListener{
            finish()
        }
    }

    private fun setDataToViews() {

    }

    override fun onClick(view: View?) {
        super.onClick(view)
        when (view?.id) {
            R.id.ivBack -> {
                finish()
            }
            R.id.btnSubmitOne -> {
                finish()
            }
            R.id.btnSubmitTwo ->{
                requestBuilder.contractStatusChangeReason = binding.edtAnything.text.toString()
                val intent = Intent()
                intent.withSerialized(Constants.INTENT_KEY_DATA,requestBuilder)
                setResult(2004, intent)
                finish()
            }
            R.id.btnNext -> {
                if (binding.edtAnything.text.toString().isEmpty()) {
                    binding.txtErrorMore.visibility = View.GONE
                    binding.layoutNext.tvErrorMain.visibility = View.VISIBLE
                    return
                }
                updateFeedback()

            }
            R.id.ivRight -> {
                finish()
            }
        }
    }

    private fun updateFeedback() {
        binding.txtErrorMore.visibility = View.GONE
        binding.layoutNext.tvErrorMain.visibility = View.GONE
        val requestBuilder = RequestBuilder()
        requestBuilder.rating = rating
        requestBuilder.comment = binding.edtAnything.text.toString().trim()
        requestBuilder.feedback_type = feedBackType
        requestBuilder.deviceType = "android"
        submitCustomerFeedback(requestBuilder)
    }

    private fun submitCustomerFeedback(requestBuilder: RequestBuilder) {
        userModel.submitFeedback(requestBuilder, this).observeResource(this) {
            if (it.data?.status != null) {
                if (it.data.status!!) {
                    if(rating==5){
                        fiveStarDialog()
                    }else {
                        thankYouFeedbackPopup()
                    }
//                            onInfo(
//                                "",
//                                it.data.message!!,
//                                resources.getString(R.string.ok),
//                                this,
//                                1001
//                            )
                } else {
                    if (it.statusCode == Constants.UNAUTHORIZED) {
                        suspendOnInfo(
                            resources.getString(R.string.app_name_display),
                            it.data.message!!
                        )
                    } else {
                        onInfo(it.data.message!!)
                    }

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
            endAct(this@GivesFeedbackActivity)
        }
    }
}
