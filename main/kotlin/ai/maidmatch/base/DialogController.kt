package ai.maidmatch.base

import ai.maidmatch.MaidMatchApp
import ai.maidmatch.R
import ai.maidmatch.api.request.RequestBuilder
import ai.maidmatch.api.response.InternalStatus
import ai.maidmatch.interfaces.IDialog
import ai.maidmatch.models.ApplicantViewItem
import ai.maidmatch.models.MyExtraData
import ai.maidmatch.`object`.Constants
import ai.maidmatch.`object`.DataStoreUtils.clearUserSession
import ai.maidmatch.ui.main.activities.LanguageSelectActivity
import ai.maidmatch.ui.worker.activities.HomeActivity
import ai.maidmatch.utils.CustomTypefaceSpan
import ai.maidmatch.utils.reportNonFatal
import ai.maidmatch.utils.setBackgroundRes
import android.app.AlertDialog
import android.app.Dialog
import android.content.ActivityNotFoundException
import android.content.Intent
import android.graphics.Color
import android.graphics.RenderEffect
import android.graphics.Shader
import android.graphics.drawable.Drawable
import android.os.Build
import android.provider.Settings
import android.text.SpannableStringBuilder
import android.text.Spanned
import android.text.style.AbsoluteSizeSpan
import android.view.View
import android.view.Window
import android.view.WindowManager
import android.widget.ImageView
import android.widget.TextView
import androidx.appcompat.widget.AppCompatButton
import androidx.appcompat.widget.AppCompatImageView
import androidx.core.content.res.ResourcesCompat
import androidx.core.graphics.drawable.toDrawable
import androidx.core.net.toUri
import com.bogdwellers.pinchtozoom.ImageMatrixTouchHandler
import com.bumptech.glide.Glide

/**
 * Owns the generic alert/info dialogs extracted from [BaseActivity]
 * (onInfo / suspendOnInfo / yesNoOnInfo and the soft/force-update prompts).
 *
 * BaseActivity keeps thin public methods that delegate here, so the ~100 call sites are
 * unchanged. Dialog results still route to the activity's `onDialogClick`, because the
 * `callbackDialog: IDialog?` passed by callers (typically the activity) is threaded
 * through untouched. The controller reaches the activity for context/helpers via [activity].
 */
class DialogController(private val activity: BaseActivity) {

    private lateinit var alertBuilder: AlertDialog.Builder
    private lateinit var dialogCustomAlert: androidx.appcompat.app.AlertDialog
    private lateinit var suspendCustomAlert: androidx.appcompat.app.AlertDialog.Builder
    private lateinit var dialogBuilderCustomAlert: androidx.appcompat.app.AlertDialog.Builder
    private lateinit var suspendCustomAlertDialog: androidx.appcompat.app.AlertDialog
    private lateinit var dialogYesNoCustomAlert: androidx.appcompat.app.AlertDialog
    private lateinit var dialogYesNoBuilderCustomAlert: androidx.appcompat.app.AlertDialog.Builder

    fun onInfo(message: String?) {
        if (!message.isNullOrEmpty()) {
            customOnInfo("", message, activity.resources.getString(R.string.ok), false, null, 0)
        } else {
            customOnInfo(
                "",
                activity.resources.getString(R.string.something_went_wrong),
                activity.resources.getString(R.string.ok),
                false,
                null,
                0
            )
        }
    }

    fun onInfo(message: String, finishOnOk: Boolean) {
        customOnInfo("", message, activity.resources.getString(R.string.ok), finishOnOk, null, 0)
    }

    fun onInfo(message: String, buttonName: String) {
        customOnInfo("", message, buttonName, false, null, 0)
    }

    fun onInfo(message: String, buttonName: String, callbackDialog: IDialog?) {
        customOnInfo("", message, buttonName, false, callbackDialog, 0)
    }

    fun onInfo(
        title: String,
        message: String,
        buttonName: String,
        callbackDialog: IDialog?
    ) {
        customOnInfo(title, message, buttonName, false, callbackDialog, 0)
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

    fun applyBlur(view: View, radius: Float = 20f) {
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

    private fun customOnInfo(
        title: String?,
        message: String?,
        buttonName: String,
        finishOnOk: Boolean,
        callbackDialog: IDialog?,
        tag: Int
    ) {
        if (activity.isFinishing || activity.isDestroyed) return
        if (this::dialogCustomAlert.isInitialized && dialogCustomAlert.isShowing) {
            dialogCustomAlert.dismiss()
        }

        val dialogView = activity.inflateLocalizedView(activity, R.layout.dialog_custom_alert)

        dialogBuilderCustomAlert =
            androidx.appcompat.app.AlertDialog.Builder(activity)
        dialogBuilderCustomAlert.setCancelable(true)
        dialogBuilderCustomAlert.setView(dialogView)
        dialogCustomAlert = dialogBuilderCustomAlert.create()
        dialogCustomAlert.window?.setBackgroundDrawable(Color.TRANSPARENT.toDrawable())
        dialogCustomAlert.window?.setDimAmount(0f)
        if (!activity.isFinishing && !activity.isDestroyed) {
            dialogCustomAlert.show()
        }

        val lp = WindowManager.LayoutParams()
        lp.copyFrom(dialogCustomAlert.window?.attributes)
        lp.width = WindowManager.LayoutParams.MATCH_PARENT
        lp.height = WindowManager.LayoutParams.MATCH_PARENT

        dialogCustomAlert.window?.attributes = lp

        val btnLeave = dialogCustomAlert.findViewById<TextView>(R.id.btnLeave) as TextView
        if (buttonName.equals("Ok", true)) {
            btnLeave.layoutParams.width = activity.resources.getDimension(R.dimen._95sdp).toInt()
        }
        btnLeave.text = buttonName
        val tvAlertMessage =
            dialogCustomAlert.findViewById<TextView>(R.id.tvAlertMessage) as TextView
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
                    activity.finish()
                }
            }
        }
    }

    fun suspendOnInfo(
        title: String?,
        message: String?
    ) {
        if (this::suspendCustomAlertDialog.isInitialized && suspendCustomAlertDialog.isShowing) {
            suspendCustomAlertDialog.dismiss()
        }
        val dialogView = activity.inflateLocalizedView(activity, R.layout.dialog_custom_alert)

        suspendCustomAlert =
            androidx.appcompat.app.AlertDialog.Builder(activity, R.style.dialog_theme)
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
        btnLeave.layoutParams.width = activity.resources.getDimension(R.dimen._95sdp).toInt()
        btnLeave.text = activity.getString(R.string.ok)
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
        btnLeave.setOnClickListener {
            suspendCustomAlertDialog.dismiss()

            clearUserSession(activity)
            activity.clearLocationState()
            activity.switchActivity(
                Intent(activity, LanguageSelectActivity::class.java)
                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or
                            Intent.FLAG_ACTIVITY_CLEAR_TASK)
            )
        }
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
        val dialogDeclinedView = activity.inflateLocalizedView(activity, R.layout.dialog_decline_interview)
        val dialogYesNoView = activity.inflateLocalizedView(activity, R.layout.dialog_yes_no_alert)

        dialogYesNoBuilderCustomAlert =
            androidx.appcompat.app.AlertDialog.Builder(activity, R.style.dialog_theme)
        dialogYesNoBuilderCustomAlert.setCancelable(true)
        if(tag==2003)
            dialogYesNoBuilderCustomAlert.setView(dialogDeclinedView)
        else
             dialogYesNoBuilderCustomAlert.setView(dialogYesNoView)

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

        val btnCancel = dialogYesNoCustomAlert.findViewById<AppCompatImageView>(R.id.imvCross) as AppCompatImageView
        btnCancel.setOnClickListener{
            dialogYesNoCustomAlert.dismiss()
        }
        if(tag!=2003) {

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
        }
        btnNo.setOnClickListener{
            if(tag==2003) {
                val myExtraData = MyExtraData()
                myExtraData.type = "2"
                callbackDialog?.onDialogClick(true, tag,myExtraData)
            }
            dialogYesNoCustomAlert.dismiss()
        }
        btnYes.setOnClickListener{

            if(btnYes.text.toString().equals(activity.getString(R.string.settings),true)){
                val intent = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS)
                intent.data = "package:${activity.packageName}".toUri()
                activity.startActivity(intent)
                dialogYesNoCustomAlert.dismiss()
            }else{
                dialogYesNoCustomAlert.dismiss()
            }
            if(title==activity.getString(R.string.confirm)){
                val myExtraData = MyExtraData()
                myExtraData.type = "1"
                callbackDialog?.onDialogClick(true, tag,myExtraData)
            }else {
                callbackDialog?.onDialogClick(true, tag, MyExtraData())
            }
        }
    }

    private fun getAlertDialogBuilder(title: String?, message: String): AlertDialog.Builder {
        alertBuilder = AlertDialog.Builder(activity)
            .setTitle(title)
            .setMessage(message)
            .setCancelable(true)
        return alertBuilder
    }

    fun showSoftUpdate() {
        activity.runOnUiThread {
            MaidMatchApp.softUpdateAvailConsume = true
            getAlertDialogBuilder(activity.getString(R.string.app_name), activity.getString(R.string.soft_update_msg))
                .setPositiveButton(activity.getString(R.string.yes)) { dialogInterface, _ ->
                    dialogInterface.dismiss()
                    MaidMatchApp.softUpdateAvailConsume = false
                    try {
                        activity.startActivity(
                            Intent(
                                Intent.ACTION_VIEW,
                                "market://details?id=${activity.packageName}".toUri()
                            ).setPackage(
                                "com.android.vending")
                        )
                    } catch (_: ActivityNotFoundException) {
                        activity.startActivity(
                            Intent(
                                Intent.ACTION_VIEW,
                                "https://play.google.com/store/apps/details?id=${activity.packageName}".toUri()
                            ).setPackage(
                                "com.android.vending"
                            )
                        )
                    }
                }
                .setNegativeButton(activity.getString(R.string.no)) { dialogInterface, _ ->
                    MaidMatchApp.softUpdateDisable = true
                    dialogInterface.dismiss()

                }.show()
        }
    }

    fun showForceUpdate(message: String) {
        activity.runOnUiThread {
            getAlertDialogBuilder(activity.getString(R.string.app_name), message)
                .setPositiveButton(activity.getString(R.string.update)) { dialogInterface, _ ->
                    dialogInterface.dismiss()
                    try {
                        activity.startActivity(
                            Intent(
                                Intent.ACTION_VIEW,
                                "market://details?id=${activity.packageName}".toUri()
                            ).setPackage(
                                "com.android.vending"
                            )
                        )
                    } catch (_: ActivityNotFoundException) {
                        activity.startActivity(
                            Intent(
                                Intent.ACTION_VIEW,
                                "https://play.google.com/store/apps/details?id=${activity.packageName}".toUri()
                            ).setPackage(
                                "com.android.vending"
                            )
                        )
                    }
                }.setCancelable(true).show()
        }
    }

    fun showMaintenanceMode(message: String) {
        onInfo(message)
    }

    private val tagDialogSuccess: Int = 1001

    /** "Applicant viewed" confirmation popup; on continue, marks the worker viewed then calls back. */
    fun showApplicantsPopUp(
        title: String,
        buttonText: String,
        applicantItem: ApplicantViewItem,
        callbackDialog: IDialog?,
        tag: Int
    ) {
        try {
            // Safely dismiss any existing dialog
            activity.nagDialog?.dismiss()

            activity.nagDialog = Dialog(activity, android.R.style.Theme_Material_Light_LightStatusBar).apply {
                requestWindowFeature(Window.FEATURE_NO_TITLE)
                setContentView(R.layout.apply_job_success_dialog)
                window?.setLayout(
                    WindowManager.LayoutParams.MATCH_PARENT,
                    WindowManager.LayoutParams.MATCH_PARENT
                )
                setCancelable(false)
                setCanceledOnTouchOutside(false)
            }

            val tvTitle: TextView? = activity.nagDialog?.findViewById(R.id.tvTitle)

            tvTitle?.text = title
            val btnContinue: TextView? = activity.nagDialog?.findViewById(R.id.btnNext)
            btnContinue?.text = buttonText
            btnContinue?.setOnClickListener {
                activity.nagDialog?.dismiss()
                val requestBuilder = RequestBuilder()
                requestBuilder.view_id = applicantItem.id
                activity.model.viewedAppliedWorkerApi(requestBuilder, activity).observe(activity) {
                    when (it.internalStatus) {
                        InternalStatus.LOADING -> {
                            activity.enableLoadingBar(true)
                        }
                        InternalStatus.SUCCESS -> {
                            activity.enableLoadingBar(false)
                            if (it.data?.status != null) {
                                if (it.data.status!!) {
                                    val myExtraData = MyExtraData()
                                    myExtraData.valueInt = applicantItem.workerId
                                    myExtraData.layout = applicantItem.jobId!!

                                    callbackDialog?.onDialogClick(true, tag, myExtraData)
                                    activity.nagDialog?.dismiss()
                                } else {
                                    onInfo(it.data.message!!)
                                    activity.nagDialog?.dismiss()
                                }
                            }
                        }
                        InternalStatus.ERROR -> {
                            activity.enableLoadingBar(false)
                            activity.processError(it.errorMessage, it.exception, it.statusCode)
                        }

                        InternalStatus.IDLE -> {
                            // no-op
                        }
                    }
                }
            }

            activity.nagDialog?.show()
        } catch (e: Exception) {
            e.reportNonFatal()
        }
    }

    /** Multi-type success/info dialog (apply, interest, reschedule, completion screens, etc.). */
    fun showSuccessDialog(
        title: String,
        buttonText: String,
        type: Int,
        callbackDialog: IDialog?,
        tag: Int
    ) {
        try {
            // If dialog is already showing → just update content, don't recreate
            if (activity.nagDialog?.isShowing == true) {
                val tvTitle: TextView? = activity.nagDialog?.findViewById(R.id.tvTitle)
                tvTitle?.text = title
                if (tag == 4000) {
                    tvTitle?.text = ""
                }
                val ivBack: AppCompatImageView? = activity.nagDialog?.findViewById(R.id.ivBack)

                ivBack?.setOnClickListener {
                    activity.setResult(4000)
                    activity.nagDialog?.dismiss()
                    activity.finish()
                }

                val btnContinue: AppCompatButton? = activity.nagDialog?.findViewById(R.id.btnNext)
                btnContinue?.text = activity.getString(R.string.dismiss_button_content_description)

                if (tag == 4000) {
                    btnContinue?.text = activity.getString(R.string.home)
                }

                btnContinue?.setOnClickListener {
                    activity.nagDialog?.dismiss()

                    activity.startActivity(
                        Intent(activity, HomeActivity::class.java)
                            .putExtra(Constants.INTENT_KEY_DATA_SEVEN, true)
                    )
                    activity.startAct(activity)
                    activity.finish()
                }
                return
            }

            activity.nagDialog = Dialog(activity, android.R.style.Theme_Material_Light_LightStatusBar).apply {
                requestWindowFeature(Window.FEATURE_NO_TITLE)
                setContentView(
                    when (type) {
                        1 -> R.layout.apply_job_success_dialog
                        2 -> R.layout.job_intrest_dialog
                        3 -> R.layout.overseas_indonesian_complete
                        4 -> R.layout.mark_intrest_dialog
                        5 -> R.layout.popup_reschedule_confirm
                        6 -> R.layout.popup_new_match
                        7 -> R.layout.popup_job_expire
                        8 -> R.layout.overseas_filipino_pre_departure_complete
                        9 -> R.layout.overseas_filipino_complete
                        10 -> R.layout.layout_employer_hk_mo_only
                        else -> R.layout.apply_job_success_dialog
                    }
                )
                window?.setLayout(
                    WindowManager.LayoutParams.MATCH_PARENT,
                    WindowManager.LayoutParams.MATCH_PARENT
                )
                setCancelable(false)
                setCanceledOnTouchOutside(false)
            }

            val tvTitle: TextView? = activity.nagDialog?.findViewById(R.id.tvTitle)
            val ivBack: AppCompatImageView? = activity.nagDialog?.findViewById(R.id.ivBack)

            ivBack?.setOnClickListener {
                if (tvTitle?.text.toString() == activity.getString(R.string.my_application)) {
                    activity.setResult(4000)
                    activity.nagDialog?.dismiss()
                    activity.finish()
                } else if (tvTitle?.text.toString() == activity.getString(R.string.home)) {
                    activity.startActivity(
                        Intent(activity, HomeActivity::class.java)
                            .putExtra(Constants.INTENT_KEY_DATA_SEVEN, true)
                    )
                    activity.startAct(activity)
                    activity.nagDialog?.dismiss()
                    activity.finish()
                }
            }

            if (type == 5) {
                if (title == activity.resources.getString(R.string.well_let_you_know_if_the_employer_accepts)) {
                    activity.nagDialog?.findViewById<ImageView>(R.id.ivAlmostThere)?.setImageResource(R.drawable.ic_no_conversations_list)
                }
            }
            if (type != 3 && type != 8 && type != 9) {
                val btnContinue: TextView? = activity.nagDialog?.findViewById(R.id.btnNext)
                if (title == activity.getString(R.string.you_have_no_active_job_offers)) {
                    activity.nagDialog?.findViewById<TextView>(R.id.tvHeader)?.text = title
                    activity.nagDialog?.findViewById<TextView>(R.id.tvTitle)?.text = activity.getString(R.string.no_job_offers)
                    activity.nagDialog?.findViewById<ImageView>(R.id.ivAlmostThere)?.setBackgroundRes(R.drawable.apply_empty)
                } else {
                    tvTitle?.text = title
                }
                if (type == 10) {
                    val parts = title.split("Body:", limit = 2)
                    val header = parts.getOrNull(0) ?: ""
                    val titleStr = parts.getOrNull(1) ?: ""

                    activity.nagDialog?.findViewById<TextView>(R.id.tvHeader)?.text = header
                    activity.nagDialog?.findViewById<TextView>(R.id.tvTitle)?.text = titleStr
                    val btnBack: AppCompatImageView? = activity.nagDialog?.findViewById(R.id.ivBack)
                    btnBack?.setOnClickListener {
                        activity.dialog.dismiss()
                    }
                }
                btnContinue?.text = buttonText
                btnContinue?.setOnClickListener {
                    activity.nagDialog?.dismiss()
                    activity.setResult(tagDialogSuccess)
                    when (tag) {
                        1010 -> {
                            val requestBuilder = RequestBuilder().apply { view_id = 77 }
                            activity.model.viewedAppliedWorkerApi(requestBuilder, activity).observe(activity) {
                                when (it.internalStatus) {
                                    InternalStatus.LOADING -> activity.enableLoadingBar(true)
                                    InternalStatus.SUCCESS -> {
                                        activity.enableLoadingBar(false)
                                        if (it.data?.status == false) {
                                            onInfo(it.data.message!!)
                                        }
                                    }
                                    InternalStatus.ERROR -> {
                                        activity.enableLoadingBar(false)
                                        activity.processError(it.errorMessage, it.exception, it.statusCode)
                                    }
                                    else -> {}
                                }
                            }
                        }
                        in listOf(1002, 1003, 1004) -> {
                            callbackDialog?.onDialogClick(true, tag, MyExtraData())
                        }
                        else -> activity.finish()
                    }
                }
            } else {
                // Special handling for type 3 & 8
                if (activity.getBooleanDataFromPreferences(Constants.PREFERENCE_PROFILE_STATUS) && type != 9) {
                    activity.nagDialog?.findViewById<ImageView>(R.id.ivHeadImage)?.visibility = View.INVISIBLE
                    activity.nagDialog?.findViewById<TextView>(R.id.tvHeadTitle)?.text =
                        activity.getString(R.string.you_re_almost_there)
                    activity.nagDialog?.findViewById<TextView>(R.id.tvDescription)?.text =
                        loadPreDepartureComplete()
                }

                val btnContinue: AppCompatButton? = activity.nagDialog?.findViewById(R.id.btnNext)
                btnContinue?.text = activity.getString(R.string.dismiss_button_content_description)

                if (tag == 4000) {
                    tvTitle?.text = ""
                    btnContinue?.text = activity.getString(R.string.home)
                }

                btnContinue?.setOnClickListener {
                    activity.navigateToHome()
                    activity.nagDialog?.dismiss()
                }
            }
            activity.nagDialog?.show()
        } catch (e: Exception) {
            e.reportNonFatal()
        }
    }

    private fun loadPreDepartureComplete(): SpannableStringBuilder {

        val cooper = ResourcesCompat.getFont(activity, R.font.cooper_light)!!
        val mabyPro = ResourcesCompat.getFont(activity, R.font.mabry_pro)!!
        val mabyProMedium = ResourcesCompat.getFont(activity, R.font.mabry_pro_bold)!!

        val part1 = activity.getString(R.string.what_s_next_br_br)
        val part2 = activity.getString(R.string.final_arrangements_br)
        val part3 = activity.getString(R.string.your_philippines_recruitment_agency_will_inform_you_once_your_departure_date_and_other_important_details_are_confirmed_please_keep_an_eye_out_for_further_instructions_from_your_agency)

        val builder = SpannableStringBuilder()

        builder.append(part1)
        builder.setSpan(CustomTypefaceSpan(cooper), 0, part1.length, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
        builder.setSpan(AbsoluteSizeSpan(18, true), 0, part1.length, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)

        val start2 = builder.length
        builder.append(part2)
        builder.setSpan(CustomTypefaceSpan(mabyProMedium), start2, builder.length, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
        builder.setSpan(AbsoluteSizeSpan(14, true), start2, builder.length, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)

        val start3 = builder.length
        builder.append(part3)
        builder.setSpan(CustomTypefaceSpan(mabyPro), start3, builder.length, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
        builder.setSpan(AbsoluteSizeSpan(14, true), start3, builder.length, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)

        return builder
    }

    /** Worker status popup (incomplete profile / photo missing / visa / contract / interview). */
    fun showWorkerPopup(
        title: String,
        message: String,
        type: Int,
        onDismiss: (() -> Unit)? = null,
    ) {
        try {
            val nagDialog = Dialog(activity, android.R.style.Theme_Material_Light_LightStatusBar)
            nagDialog.requestWindowFeature(Window.FEATURE_NO_TITLE)
            nagDialog.window!!.setLayout(
                WindowManager.LayoutParams.MATCH_PARENT,
                WindowManager.LayoutParams.MATCH_PARENT
            )
            nagDialog.setCancelable(true)
            when (type) {
                1 -> nagDialog.setContentView(R.layout.popup_incomplete_profile)
                2 -> nagDialog.setContentView(R.layout.popup_photo_missing)
                3 -> nagDialog.setContentView(R.layout.popup_visa_expire_date)
                4 -> nagDialog.setContentView(R.layout.popup_contract_end_date)
                5 -> nagDialog.setContentView(R.layout.pop_interview_request)
                6 -> {
                    nagDialog.setContentView(R.layout.popup_contract_end_date)
                    val txtTitle: TextView = nagDialog.findViewById(R.id.tvHeader)
                    txtTitle.text = title
                    val txtMsg: TextView = nagDialog.findViewById(R.id.tvTitle)
                    txtMsg.text = message
                    val ivPopImage: ImageView = nagDialog.findViewById(R.id.ivAlmostThere)
                    ivPopImage.setBackgroundRes(R.drawable.ic_applied_no_data)
                }
            }

            val btnContinue: TextView = nagDialog.findViewById(R.id.btnContinue)
            btnContinue.setOnClickListener {
                nagDialog.dismiss()
                onDismiss?.invoke()
            }
            nagDialog.show()
        } catch (e: java.lang.Exception) {
            e.reportNonFatal()
        }
    }

    /** Full-screen, pinch-to-zoom image preview (http URL or bundled asset path). */
    fun showFullScreenImage(url: String) {
        try {
            val nagDialog = Dialog(activity, R.style.dialogTheme)
            nagDialog.requestWindowFeature(Window.FEATURE_NO_TITLE)
            nagDialog.setCancelable(true)
            nagDialog.window!!.setBackgroundDrawable(Color.WHITE.toDrawable())
            nagDialog.setContentView(R.layout.preview_image)
            val btnClose: ImageView = nagDialog.findViewById(R.id.btnIvClose)
            val ivPreview: ImageView = nagDialog.findViewById(R.id.iv_preview_image)
            ivPreview.setOnTouchListener(ImageMatrixTouchHandler(activity))
            if (url.startsWith("http")) {
                Glide.with(ivPreview.context)
                    .load(url)
                    .placeholder(R.drawable.ic_placeholder_chat)
                    .error(R.drawable.ic_placeholder_chat)
                    // Zoomable full-screen preview: without a bound Glide decodes the source at full
                    // resolution (multi-MB camera photos can OOM). Cap at 2048px (~16MB bitmap) — enough
                    // detail for pinch-zoom — and show a quick low-res thumbnail first (AN-18).
                    .override(PREVIEW_MAX_DIMEN_PX, PREVIEW_MAX_DIMEN_PX)
                    // thumbnail(Float) is deprecated — pass a low-res thumbnail request instead.
                    .thumbnail(
                        Glide.with(ivPreview.context)
                            .load(url)
                            .sizeMultiplier(0.25f)
                    )
                    .into(ivPreview)
            } else {
                val assetManager = activity.assets
                val inputStream = assetManager.open(url) // e.g., "images/example.png"
                val drawable = Drawable.createFromStream(inputStream, null)
                ivPreview.setImageDrawable(drawable)
                inputStream.close()
            }
            btnClose.setOnClickListener {
                nagDialog.dismiss()
            }
            if (!activity.isFinishing && !activity.isDestroyed) {
                nagDialog.show()
            }
        } catch (e: java.lang.Exception) {
            e.reportNonFatal()
        }
    }

    private companion object {
        // Cap full-screen preview decode at ~16MB bitmap; enough detail for pinch-zoom (AN-18).
        private const val PREVIEW_MAX_DIMEN_PX = 2048
    }
}
