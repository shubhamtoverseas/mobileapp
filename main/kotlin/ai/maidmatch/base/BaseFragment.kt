package ai.maidmatch.base
import dagger.hilt.android.AndroidEntryPoint

import ai.maidmatch.R
import ai.maidmatch.interfaces.IDialog
import ai.maidmatch.models.ConversationListResponse
import ai.maidmatch.models.MyExtraData
import ai.maidmatch.models.RolesResponse
import ai.maidmatch.ui.main.activities.SignupEmployerActivity
import ai.maidmatch.ui.employer.activities.ProfileActivity
import ai.maidmatch.ui.main.activities.ChatActivity
import ai.maidmatch.ui.main.activities.SignupWorkerActivity
import ai.maidmatch.ui.main.activities.WebViewActivity
import ai.maidmatch.ui.worker.activities.JobDetailsActivity
import ai.maidmatch.`object`.Constants
import ai.maidmatch.`object`.Constants.DATE_FORMAT_dd_MMMM_yyyy
import ai.maidmatch.`object`.Constants.DATE_FORMAT_dd_MM_yyyy
import ai.maidmatch.`object`.DataStoreUtils.clearUserSession
import ai.maidmatch.`object`.DataStoreUtils.getIntDataFromPreferences
import ai.maidmatch.`object`.DataStoreUtils.getStringDataFromPreferences
import ai.maidmatch.`object`.DataStoreUtils.putIntDataInPreferences
import ai.maidmatch.`object`.FontManager
import ai.maidmatch.`object`.LocaleUtils
import ai.maidmatch.`object`.TAG
import ai.maidmatch.utils.Utils
import ai.maidmatch.utils.reportNonFatal
import ai.maidmatch.viewmodel.BaseViewModel
import ai.maidmatch.viewmodel.UserViewModel
import android.app.Activity
import android.app.Activity.OVERRIDE_TRANSITION_OPEN
import android.app.Dialog
import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.graphics.RenderEffect
import android.graphics.Shader
import android.os.Build
import android.os.Bundle
import android.text.Editable
import android.text.TextWatcher
import android.util.Log
import android.view.LayoutInflater
import android.view.View
import android.view.Window
import android.view.WindowManager
import android.widget.ImageView
import android.widget.ScrollView
import android.widget.TextView
import androidx.activity.result.ActivityResult
import androidx.appcompat.app.AlertDialog
import androidx.core.app.ActivityOptionsCompat
import androidx.core.content.ContextCompat
import androidx.core.graphics.drawable.toDrawable
import androidx.fragment.app.Fragment
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.lifecycleScope
import com.github.drjacky.imagepicker.ImagePicker
import androidx.credentials.ClearCredentialStateRequest
import androidx.credentials.CredentialManager
import kotlinx.coroutines.launch
import com.lokalise.sdk.Lokalise
import io.socket.client.IO
import io.socket.client.Socket
import io.socket.emitter.Emitter
import java.net.URISyntaxException
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone
import kotlin.math.roundToInt

@AndroidEntryPoint
open class BaseFragment : Fragment(), TextWatcher, View.OnClickListener, IDialog {

    lateinit var dialog: AlertDialog
    private lateinit var dialogBuilder: AlertDialog.Builder
    private lateinit var dialogCustomAlert: AlertDialog
    private lateinit var suspendCustomAlertDialog: AlertDialog
    private lateinit var dialogBuilderCustomAlert: AlertDialog.Builder
    private lateinit var suspendCustomAlert: AlertDialog.Builder
    private lateinit var dialogYesNoCustomAlert: AlertDialog
    private lateinit var dialogYesNoBuilderCustomAlert: AlertDialog.Builder
    private lateinit var model: UserViewModel
    private lateinit var internetDialogBuilder: AlertDialog.Builder
    private lateinit var internetAlertDialog: AlertDialog
    var hitScreenVisitEventByDefault = true
    var mSocket: Socket? = null

    companion object {
        var isQRInterviewComplete = false
        var interviewId =0
        var workerId = 0
    }
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        try {
            mSocket = IO.socket(Constants.CHAT_URL)
        } catch (e: URISyntaxException) {
            Log.e(TAG, "Invalid socket URL: ${Constants.CHAT_URL}", e)
        }
        mSocket?.on("receive_message", onNewMessage)
        mSocket?.connect()
    }

//    override fun onResume() {
//        super.onResume()
//        if (activity is HomeActivity) {
//            if (!(activity as HomeActivity).isLocationServicesEnabled(requireContext()))
//                (activity as HomeActivity).fetchIpLocation()
//        }
//    }
    private val onNewMessage =
        Emitter.Listener { args ->
            activity?.runOnUiThread {
                if (isAdded) {
                    val data = args[0] as String
                   Log.e(TAG, "socket  received $data")
                }
            }
        }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        dialogBuilder = AlertDialog.Builder(requireActivity())
        dialogBuilder.setCancelable(true)
        dialogBuilder.setView(R.layout.layout_progress_dialog)
        dialog = dialogBuilder.create()
        dialog.window?.setBackgroundDrawable(Color.TRANSPARENT.toDrawable())
        dialog.window?.clearFlags(WindowManager.LayoutParams.FLAG_DIM_BEHIND)
        val dialogView = inflateLocalizedView(requireContext(), R.layout.dialog_no_internet)

        //no internet dialog
        internetDialogBuilder =
            AlertDialog.Builder(requireContext(), R.style.dialog_theme)
        internetDialogBuilder.setCancelable(true)
        internetDialogBuilder.setView(dialogView)
        internetAlertDialog = internetDialogBuilder.create()
        internetAlertDialog.window?.setBackgroundDrawable(Color.TRANSPARENT.toDrawable())
        internetAlertDialog.window?.setDimAmount(0F)
        model = ViewModelProvider(this)[UserViewModel::class.java]
        observeLoaderAndError(model)
    }
    fun updateLocale(language: String) {
        LocaleUtils.setLokaliseLocale(language, requireContext())
        Lokalise.updateTranslations()
    }

    override fun onClick(view: View?) {
        disableViewForFewSeconds(view)
    }
    fun parseError(activityResult: ActivityResult) {
        if (activityResult.resultCode == ImagePicker.RESULT_ERROR) {
            onInfo(ImagePicker.getError(activityResult.data))
        }
    }
    // Helper function to create a RolesResponse object
    internal fun createRole(id: Int, nameRes: Int) = RolesResponse().apply {
        this.id = id
        this.name = getString(nameRes)
    }
    private fun disableViewForFewSeconds(view: View?) {
        view?.isEnabled = false
        view?.postDelayed({
            view.isEnabled = true
        }, 1000)
    }
    fun switchActivity(intent: Intent) {
        startActivity(intent)
        startAct(requireContext(), intent)
    }

    /** Opens the in-app web view for the given content [slug]. Mirrors [BaseActivity.openWebView]. */
    fun openWebView(slug: String) =
        switchActivity(WebViewActivity.intent(requireContext(), slug))

    /** Opens the job-details screen for [jobId]. Mirrors [BaseActivity.openJobDetails]. */
    fun openJobDetails(
        jobId: Int?,
        isMore: Boolean = false,
        isFromChat: Boolean = false,
        tabName: String = "",
    ) = switchActivity(
        JobDetailsActivity.intent(requireContext(), jobId, isMore, isFromChat, tabName)
    )

    /** Opens the chat screen. Mirrors [BaseActivity.openChat]. */
    fun openChat(chatItem: ConversationListResponse? = null, actionType: String? = null) =
        switchActivity(ChatActivity.intent(requireContext(), chatItem, actionType))

    /** Opens a worker profile. Mirrors [BaseActivity.openProfile]. */
    fun openProfile(
        workerId: Int? = null,
        isFromInterview: Boolean? = null,
        isFromApplied: Boolean? = null,
        jobId: Int? = null,
        applicantType: String? = null,
        fromCandidate: Boolean? = null,
    ) = switchActivity(
        ProfileActivity.intent(
            requireContext(), workerId, isFromInterview, isFromApplied, jobId, applicantType, fromCandidate
        )
    )
    fun startAct(context: Context) {
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
                (context as Activity).overrideActivityTransition(OVERRIDE_TRANSITION_OPEN,
                    R.anim.slide_in_right,
                    R.anim.slide_out_left
                )
            }else{
                @Suppress("DEPRECATION")
                (context as Activity).overridePendingTransition(
                    R.anim.slide_in_right,
                    R.anim.slide_out_left
                )
            }
        } catch (e: Exception) {
            e.reportNonFatal()
        }
    }
    fun startAct(context: Context, intent: Intent) {
        if (context is Activity) {
            val options = ActivityOptionsCompat.makeCustomAnimation(
                context,
                R.anim.slide_in_right,
                R.anim.slide_out_left
            )
            context.startActivity(intent, options.toBundle())
        } else {
            context.startActivity(intent) // fallback (no animation possible)
        }
    }
    fun onInfo(message: String) {
        customOnInfo("", message, resources.getString(R.string.ok), false, null, 0)
    }

    fun onInfo(message: String, finishOnOk: Boolean) {
        customOnInfo("", message, resources.getString(R.string.ok), finishOnOk, null, 0)
    }

    fun onInfo(message: String, buttonName: String) {
        customOnInfo("", message, buttonName, false, null, 0)
    }

    fun onInfo(
        title: String,
        message: String,
        buttonName: String,
        callbackDialog: IDialog?,
        tag: Int
    ) {
        customOnInfo(title, message, buttonName, false, callbackDialog, tag)
    }

    fun scrollToPosition(view: View, scrollView: ScrollView) {
        try {
            scrollView.smoothScrollTo(view.x.roundToInt(), view.y.roundToInt())
        } catch (e: Exception) {
            e.reportNonFatal()
        }

    }

    /*=========================================================*/

    override fun onDialogClick(isOk: Boolean, tag: Int, extraData: MyExtraData) {
    }

    private fun getMyActivity(): Activity? {
        return activity
    }

    /*To show progress bar*/
    fun enableLoadingBar(enable: Boolean) {
        if (this::dialog.isInitialized) {
            if (enable && !requireActivity().isFinishing) {
                dialog.show()
            } else {
                dialog.dismiss()
            }
        }
    }


    private fun customOnInfo(
        title: String?,
        message: String?,
        buttonName: String,
        finishOnOk: Boolean,
        callbackDialog: IDialog?,
        tag: Int
    ) {
        if (this::dialogCustomAlert.isInitialized && dialogCustomAlert.isShowing) {
            dialogCustomAlert.dismiss()
        }
        val dialogView = inflateLocalizedView(requireContext(), R.layout.dialog_custom_alert)

        dialogBuilderCustomAlert =
            AlertDialog.Builder(requireContext(), R.style.dialog_theme)
        dialogBuilderCustomAlert.setCancelable(true)
        dialogBuilderCustomAlert.setView(dialogView)

        dialogCustomAlert = dialogBuilderCustomAlert.create()
        dialogCustomAlert.window?.setBackgroundDrawable(Color.TRANSPARENT.toDrawable())
        dialogCustomAlert.window?.setDimAmount(0F)
        dialogCustomAlert.show()

        val lp = WindowManager.LayoutParams()
        lp.copyFrom(dialogCustomAlert.window?.attributes)
        lp.width = WindowManager.LayoutParams.MATCH_PARENT
        lp.height = WindowManager.LayoutParams.MATCH_PARENT

        dialogCustomAlert.window?.attributes = lp

        val btnLeave = dialogCustomAlert.findViewById<TextView>(R.id.btnLeave) as TextView

        if (buttonName.equals("Ok", true)) {
            btnLeave.layoutParams.width = resources.getDimension(R.dimen._95sdp).toInt()
        }
        btnLeave.text = buttonName
        val tvAlertMessage =
            dialogCustomAlert.findViewById<TextView>(R.id.tvAlertMessage) as TextView
      //  tvAlertMessage.setTypeface(face)
        val tvAlertTitle = dialogCustomAlert.findViewById<TextView>(R.id.tvAlertTitle) as TextView
        if (title.isNullOrEmpty()) {
            tvAlertTitle.visibility = View.GONE
        } else {
            tvAlertTitle.visibility = View.VISIBLE
            tvAlertTitle.text = title
        }
        tvAlertMessage.text = message
        btnLeave.setOnClickListener {
            dialogCustomAlert.dismiss()

            if (callbackDialog != null) {
                callbackDialog.onDialogClick(true, tag, MyExtraData())
            } else {
                if (finishOnOk) {
                    requireActivity().onBackPressedDispatcher.onBackPressed()
                }
            }
        }

    }
    fun getReplaceFragment(container: Int, fragment: Fragment, tag: String) {
        val fragmentTransaction = parentFragmentManager
            .beginTransaction()
            .replace(container, fragment, tag)

        fragmentTransaction.commit()
    }
    fun suspendOnInfo(
        title: String?,
        message: String?
    ) {
        if (this::suspendCustomAlertDialog.isInitialized && suspendCustomAlertDialog.isShowing) {
            suspendCustomAlertDialog.dismiss()
        }
        val dialogView = inflateLocalizedView(requireContext(), R.layout.dialog_custom_alert)

        suspendCustomAlert =
            AlertDialog.Builder(requireContext())
        suspendCustomAlert.setCancelable(true)
        suspendCustomAlert.setView(dialogView)

        suspendCustomAlertDialog = suspendCustomAlert.create()
        suspendCustomAlertDialog.window?.setBackgroundDrawable(Color.TRANSPARENT.toDrawable())
        suspendCustomAlertDialog.window?.setDimAmount(0F)
        suspendCustomAlertDialog.show()

        val lp = WindowManager.LayoutParams()
        lp.copyFrom(suspendCustomAlertDialog.window?.attributes)
        lp.width = WindowManager.LayoutParams.MATCH_PARENT
        lp.height = WindowManager.LayoutParams.MATCH_PARENT

        suspendCustomAlertDialog.window?.attributes = lp

        val btnLeave = suspendCustomAlertDialog.findViewById<TextView>(R.id.btnLeave) as TextView

        btnLeave.layoutParams.width = resources.getDimension(R.dimen._95sdp).toInt()
        btnLeave.text =getString(R.string.ok)
        val tvAlertMessage =
            suspendCustomAlertDialog.findViewById<TextView>(R.id.tvAlertMessage) as TextView

        val tvAlertTitle =
            suspendCustomAlertDialog.findViewById<TextView>(R.id.tvAlertTitle) as TextView
        if (title.isNullOrEmpty()) {
            tvAlertTitle.visibility = View.GONE
        } else {
            tvAlertTitle.visibility = View.VISIBLE
            tvAlertTitle.text = title
        }
        tvAlertMessage.text = message

        btnLeave.setOnClickListener{
            suspendCustomAlertDialog.dismiss()
            clearUserSession(requireContext())
        }
    }


    fun observeLoaderAndError(viewModel: BaseViewModel) {
        viewModel.loading.observe(viewLifecycleOwner) { aBoolean -> enableLoadingBar(aBoolean) }

        viewModel.error.observe(viewLifecycleOwner
        ) { value ->
            onError(value)
        }

        viewModel.forceUpdate.observe(viewLifecycleOwner
        ) { value -> onError(value) }
        viewModel.hideKeyBoard.observe(viewLifecycleOwner
        ) { Utils.hideKeyboard(getMyActivity()) }
    }

    /*To show error message*/
    fun onError(reason: String) {
        Log.e("API ERROR", reason)
    }

    fun isLocalWorker(): Boolean {
        if(getStringDataFromPreferences(Constants.GPS_COUNTRY_CODE,requireContext())=="HK"){
            return true
        }else if (getStringDataFromPreferences(Constants.GPS_COUNTRY_CODE,requireContext())=="MO"){
            return true
        }
        return false
    }


    fun applyBlur(view: ScrollView, radius: Float = 20f) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {  // API 31+
            view.setRenderEffect(
                RenderEffect.createBlurEffect(
                    radius, radius, Shader.TileMode.CLAMP
                ))
        } else {
            // Fallback: No blur or custom blur logic for lower APIs
            view.alpha = 0.8f
        }
    }

    override fun beforeTextChanged(p0: CharSequence?, p1: Int, p2: Int, p3: Int) {

    }

    override fun onTextChanged(p0: CharSequence?, p1: Int, p2: Int, p3: Int) {

    }

    override fun afterTextChanged(p0: Editable?) {

    }
    fun View.setVisible(isVisible: Boolean) {
        visibility = if (isVisible) View.VISIBLE else View.GONE
    }
    fun processError(errorMessage: String?, exception: Exception?, statusCode: Int) {
        (activity as BaseActivity).processError(errorMessage, exception, statusCode)
    }
    fun yesNoOnInfo(
        title: String?,
        message: String?,
        buttonNag: String,
        buttonPos: String,
        callbackDialog: IDialog?,
        tag: Int
    ) {
        if (this::dialogYesNoCustomAlert.isInitialized && dialogYesNoCustomAlert.isShowing) {
            dialogYesNoCustomAlert.dismiss()
        }
        val dialogView = inflateLocalizedView(requireContext(), R.layout.dialog_yes_no_alert)

        dialogYesNoBuilderCustomAlert =
            AlertDialog.Builder(requireContext(), R.style.dialog_theme)
        dialogYesNoBuilderCustomAlert.setCancelable(true)
        dialogYesNoBuilderCustomAlert.setView(dialogView)

        dialogYesNoCustomAlert = dialogYesNoBuilderCustomAlert.create()
        dialogYesNoCustomAlert.window?.setBackgroundDrawable(Color.TRANSPARENT.toDrawable())
        dialogYesNoCustomAlert.window?.setDimAmount(0F)

        dialogYesNoCustomAlert.show()

        val lp = WindowManager.LayoutParams()
        lp.copyFrom(dialogYesNoCustomAlert.window?.attributes)
        lp.width = WindowManager.LayoutParams.MATCH_PARENT
        lp.height = WindowManager.LayoutParams.MATCH_PARENT

        dialogYesNoCustomAlert.window?.attributes = lp

        val btnNo = dialogYesNoCustomAlert.findViewById<TextView>(R.id.btnNo) as TextView
        val btnYes = dialogYesNoCustomAlert.findViewById<TextView>(R.id.btnYes) as TextView
        btnNo.text = buttonNag
        btnYes.text = buttonPos
        val tvAlertMessage =
            dialogYesNoCustomAlert.findViewById<TextView>(R.id.tvAlertMessage) as TextView

        val tvAlertTitle =
            dialogYesNoCustomAlert.findViewById<TextView>(R.id.tvAlertTitle) as TextView
        if (title.isNullOrEmpty()) {
            tvAlertTitle.visibility = View.GONE
        } else {
            tvAlertTitle.visibility = View.VISIBLE
            tvAlertTitle.text = title
        }
        tvAlertMessage.text = message
        btnNo.setOnClickListener {
            dialogYesNoCustomAlert.dismiss()

        }
        btnYes.setOnClickListener {
            dialogYesNoCustomAlert.dismiss()
            callbackDialog?.onDialogClick(true, tag, MyExtraData())
        }
    }

    fun internetDialogShow() {
        if (!internetAlertDialog.isShowing) {
            internetAlertDialog.show()
        }
        val btnRetry = internetAlertDialog.findViewById<TextView>(R.id.btnRetry) as TextView
        val lp = WindowManager.LayoutParams()
        lp.copyFrom(internetAlertDialog.window?.attributes)
        lp.width = WindowManager.LayoutParams.MATCH_PARENT
        lp.height = WindowManager.LayoutParams.MATCH_PARENT
        internetAlertDialog.window?.attributes = lp
        btnRetry.setOnClickListener {
            if (Utils.isNetworkAvailableWithoutMessage(requireContext())) {
                internetAlertDialog.dismiss()
            }
        }
    }

    fun internetDialogDismiss() {
        if (internetAlertDialog.isShowing) {
            internetAlertDialog.dismiss()
        }
    }

    fun showSuccessDialog(
        title: String, buttonText: String, type: Int, callbackDialog: IDialog?,
        tag: Int
    ) {
        try {
            val nagDialog =
                Dialog(requireContext(), android.R.style.Theme_Material_Light_LightStatusBar)
            nagDialog.requestWindowFeature(Window.FEATURE_NO_TITLE)
            nagDialog.window!!.setLayout(
                WindowManager.LayoutParams.MATCH_PARENT,
                WindowManager.LayoutParams.MATCH_PARENT
            )
            nagDialog.setCancelable(true)
            when (type) {
                1 -> {
                    nagDialog.setContentView(R.layout.apply_job_success_dialog)
                }
                2 -> {
                    nagDialog.setContentView(R.layout.job_intrest_dialog)
                }
                3 -> {
                    nagDialog.setContentView(R.layout.overseas_indonesian_complete)
                }
                4 -> {
                    nagDialog.setContentView(R.layout.mark_intrest_dialog)
                }
                5 -> {
                    nagDialog.setContentView(R.layout.popup_reschedule_confirm)
                }
                6 -> {
                    nagDialog.setContentView(R.layout.popup_new_match)
                }
                7 -> {
                    nagDialog.setContentView(R.layout.popup_job_expire)
                }
                8 -> {
                    nagDialog.setContentView(R.layout.pop_schedule_interview)
                }
            }
            val tvTitle: TextView? = nagDialog.findViewById(R.id.tvTitle)
            if(title == getString(R.string.you_have_no_active_job_offers)){
                val tvHeader: TextView? = nagDialog.findViewById(R.id.tvHeader)
                tvHeader?.text = title
                val tvTitle: TextView? = nagDialog.findViewById(R.id.tvTitle)
                tvTitle?.text = getString(R.string.no_job_offers)
                val ivAlmostThere: ImageView? = nagDialog.findViewById(R.id.ivAlmostThere)
                ivAlmostThere?.background =ContextCompat.getDrawable(requireContext(),R.drawable.apply_empty)

            }else{
                tvTitle?.text = title
            }
            if(title == getString(R.string.set_your_profile_to_public)){
                val ivAlmostThere: ImageView? = nagDialog.findViewById(R.id.ivAlmostThere)
                ivAlmostThere?.background = ContextCompat.getDrawable(requireContext(),R.drawable.ic_matched_no_data)

            }
            if (type != 3 && type != 8) {
                val btnContinue: TextView? = nagDialog.findViewById(R.id.btnNext)
                btnContinue?.text = buttonText
                btnContinue?.setOnClickListener {
                    nagDialog.dismiss()
                    if (tag in listOf(1002, 1003, 1004)) {
                        callbackDialog?.onDialogClick(true, tag, MyExtraData())
                    }
                }

            }
            nagDialog.show()
        } catch (e: java.lang.Exception) {
            e.reportNonFatal()
        }
    }
    fun safelyParseDate(input: String, outputFormat: String): String {
        val formatsToTry = listOf(
            DATE_FORMAT_dd_MMMM_yyyy,   // 16 May, 2024
            DATE_FORMAT_dd_MM_yyyy,     // 18/08/1994
            "yyyy-MM-dd"      // fallback
        )

        for (inputFormat in formatsToTry) {
            try {
                val sdfIn = SimpleDateFormat(inputFormat, Locale.getDefault())
                val sdfOut = SimpleDateFormat(outputFormat, Locale.getDefault())
                val date = sdfIn.parse(input)
                if (date != null) return sdfOut.format(date)
            } catch (e: Exception) {
                // Expected when this format doesn't match the input; try the next format
                Log.d(TAG, "Date parse with format '$inputFormat' failed for input '$input'", e)
            }
        }

        // fallback to today if nothing works
        val fallback = SimpleDateFormat(outputFormat, Locale.getDefault())
        return fallback.format(Date())
    }

    fun inflateLocalizedView(context: Context, layoutResId: Int): View {
        val inflater = LayoutInflater.from(context)
        val view = inflater.inflate(layoutResId, null)
        FontManager.applyLocalizedFont(view, context)
        return view
    }
    fun parseUtcToMillis(dateStr: String): Long {
        return try {
            val cleaned = dateStr.replace(
                Regex("\\.\\d{6}Z$"),
                "Z"
            )

            val sdf = SimpleDateFormat(
                "yyyy-MM-dd'T'HH:mm:ss'Z'",
                Locale.US
            )
            sdf.timeZone = TimeZone.getTimeZone("UTC")
            sdf.parse(cleaned)?.time ?: 0L

        } catch (e: Exception) {
            Log.e("DATE_PARSE", "Failed to parse: $dateStr", e)
            0L
        }
    }
    fun googleAuthLogout() {
        putIntDataInPreferences(
            Constants.PREFERENCE_KEY_USER_IS_GOOGLE_CONNECTED,
            0,requireContext()
        )
        val credentialManager = CredentialManager.create(requireContext())

        lifecycleScope.launch {
            try {
                credentialManager.clearCredentialState(ClearCredentialStateRequest())
                Log.d("GoogleLogout", "User signed out")
                goToLogin()
            } catch (e: Exception) {
                Log.e("GoogleLogout", "Sign-out failed", e)
            }
        }
    }
    fun goToLogin() {
        if(getIntDataFromPreferences(Constants.PREFERENCE_KEY_USER_ROLE,requireContext())==Constants.EMPLOYEE){
            clearUserSession(requireContext())
            switchActivity(
                Intent(
                    requireContext(),
                    SignupEmployerActivity::class.java
                ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK)
            )
        }
        else {
            clearUserSession(requireContext())
            switchActivity(
                Intent(
                    requireContext(),
                    SignupWorkerActivity::class.java
                ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK)
            )
        }
    }
    fun selectRole(role: Int, txtLeft: TextView, txtRight: TextView) {
        when (role) {
            0 -> {
                txtLeft.setTextColor(ContextCompat.getColor(requireContext(), R.color.black))
                txtRight.setTextColor(ContextCompat.getColor(requireContext(), R.color._898989))
                txtLeft.setBackgroundResource(R.drawable.drawable_edit_text_bg_round)
                txtRight.setBackgroundResource(0)
            }
            1 -> {
                txtRight.setTextColor(ContextCompat.getColor(requireContext(), R.color.black))
                txtLeft.setTextColor(ContextCompat.getColor(requireContext(), R.color._898989))
                txtRight.setBackgroundResource(R.drawable.drawable_edit_text_bg_round)
                txtLeft.setBackgroundResource(0)
            }
        }
    }
}
