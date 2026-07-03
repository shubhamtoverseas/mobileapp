@file:Suppress("DEPRECATION")

package ai.maidmatch.base

import ai.maidmatch.MaidMatchApp
import ai.maidmatch.R
import ai.maidmatch.api.NetworkStatusManager
import ai.maidmatch.api.request.InterviewRequest
import ai.maidmatch.enums.HolidayTrigger
import ai.maidmatch.interfaces.IDialog
import ai.maidmatch.interfaces.SocialLoginCallback
import ai.maidmatch.models.ApplicantViewItem
import ai.maidmatch.models.ApplicantsItem
import ai.maidmatch.models.ConversationListResponse
import ai.maidmatch.models.MyExtraData
import ai.maidmatch.models.RolesResponse
import ai.maidmatch.`object`.Constants
import ai.maidmatch.`object`.CryptoManager
import ai.maidmatch.`object`.DataStoreUtils
import ai.maidmatch.`object`.FontManager
import ai.maidmatch.`object`.JsonUtil
import ai.maidmatch.`object`.LocaleUtils
import ai.maidmatch.`object`.TAG
import ai.maidmatch.`object`.dataStore
import ai.maidmatch.ui.employer.activities.HomeActivityEmployer
import ai.maidmatch.ui.main.activities.ChatActivity
import ai.maidmatch.ui.main.activities.LanguageSelectActivity
import ai.maidmatch.ui.main.activities.SignupEmployerActivity
import ai.maidmatch.ui.main.activities.SignupWorkerActivity
import ai.maidmatch.ui.worker.activities.HomeActivity
import ai.maidmatch.utils.CrashReporter
import ai.maidmatch.utils.DateRangeUtils
import ai.maidmatch.utils.attachDebugLanguageSwitcher
import ai.maidmatch.utils.TextFormatUtils
import ai.maidmatch.utils.Utils
import ai.maidmatch.utils.reportNonFatal
import ai.maidmatch.viewmodel.BaseViewModel
import ai.maidmatch.viewmodel.UserViewModel
import android.Manifest
import android.annotation.SuppressLint
import android.app.Activity
import android.app.Dialog
import android.content.Context
import android.content.Intent
import android.content.pm.ActivityInfo
import android.content.pm.PackageManager
import android.content.res.Configuration
import android.content.res.Resources
import android.graphics.Bitmap
import android.graphics.Color
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import android.text.Editable
import android.text.Spannable
import android.text.SpannableString
import android.text.TextPaint
import android.text.TextWatcher
import android.text.method.LinkMovementMethod
import android.text.style.ClickableSpan
import android.text.style.ForegroundColorSpan
import android.util.Log
import android.view.LayoutInflater
import android.view.MotionEvent
import android.view.View
import android.view.ViewGroup
import android.view.WindowManager
import android.view.inputmethod.InputMethodManager
import android.widget.EditText
import android.widget.ImageView
import android.widget.ScrollView
import android.widget.TextView
import androidx.activity.OnBackPressedCallback
import androidx.activity.result.ActivityResult
import androidx.annotation.ColorRes
import androidx.annotation.DimenRes
import androidx.annotation.RequiresPermission
import androidx.appcompat.app.AppCompatActivity
import androidx.appcompat.app.AppCompatDelegate
import androidx.appcompat.app.AppCompatDialog
import androidx.appcompat.app.ViewPumpAppCompatDelegate
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import androidx.core.graphics.drawable.toDrawable
import androidx.core.net.toUri
import androidx.core.view.WindowCompat
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.fragment.app.Fragment
import androidx.lifecycle.ViewModelProvider
import com.github.drjacky.imagepicker.ImagePicker
import com.lokalise.sdk.LokaliseContext
import dagger.hilt.android.AndroidEntryPoint
import io.socket.client.Socket
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.json.JSONObject
import java.net.SocketTimeoutException
import java.net.UnknownHostException
import java.security.MessageDigest
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale
import kotlin.math.roundToInt


@Suppress("DEPRECATION")
@AndroidEntryPoint
open class BaseActivity : AppCompatActivity(), View.OnClickListener, IDialog,
    TextWatcher {
    var mSocket: Socket? = null
    var currentCountry: String? = null
    enum class UserLocationState {
        LOCAL,
        OVERSEAS
    }
    private val socialAuth = SocialAuthController(this)
    private val locationHoliday = LocationHolidayController(this)
    // internal so DialogController can manage the shared "nag" dialog it builds (AN-27).
    internal var nagDialog: Dialog? = null
    val locationPermissionRequestCode = 999
    var token = ""
    var otpToken = ""
    protected var isNavigatingAway = false
    var isSignupScreen = false
    private val dialogs = DialogController(this)
    private val navigation = NavigationController(this)

    private lateinit var dialogBuilder: androidx.appcompat.app.AlertDialog.Builder

    private lateinit var internetDialogBuilder: androidx.appcompat.app.AlertDialog.Builder
    private lateinit var internetAlertDialog: androidx.appcompat.app.AlertDialog
    internal lateinit var model: UserViewModel
    var hitScreenVisitEventByDefault = true
    lateinit var dialog: AppCompatDialog
    private var isActivityIsLive = false
    private var requestCodeSettings = 151
    internal var requestLocationPermissionCodeSettings = 152

    val startMonthList = arrayListOf<RolesResponse>()
    val startYearList = arrayListOf<RolesResponse>()

    val endMonthList = arrayListOf<RolesResponse>()
    val endYearList = arrayListOf<RolesResponse>()
    private var languageCode =""
    var app: MaidMatchApp? =null

    companion object {
        const val NOTIFICATION_PERMISSION_REQUEST_CODE = 1002
        var bundle: Bundle? = null
        var countryName =""
        var locationVersion = 0L
    }

    override fun onSaveInstanceState(outState: Bundle) {
    super.onSaveInstanceState(outState)
       outState.clear()
    }
    @SuppressLint("SourceLockedOrientationActivity")
    override fun onCreate(savedInstanceState: Bundle?) {
        requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_PORTRAIT
        super.onCreate(savedInstanceState)
        // Ensure the system bars (status and navigation bars) are properly handled
//        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.VANILLA_ICE_CREAM) {
//            window.decorView.setOnApplyWindowInsetsListener { v, insets ->
//                val systemBars = insets.getInsets(WindowInsets.Type.systemBars())
//                v.setPadding(0, systemBars.top, 0,systemBars.bottom)
//                insets
//            }
//        }

        model = ViewModelProvider(this)[UserViewModel::class.java]
        observeLoaderAndError(model)

        val dialogView = inflateLocalizedView(this, R.layout.layout_progress_dialog)

        dialogBuilder = androidx.appcompat.app.AlertDialog.Builder(this)
        dialogBuilder.setCancelable(true)
        dialogBuilder.setView(dialogView)
        dialog = dialogBuilder.create()
        dialog.window?.setBackgroundDrawable(Color.TRANSPARENT.toDrawable())
        dialog.window?.clearFlags(WindowManager.LayoutParams.FLAG_DIM_BEHIND)
        //no internet dialog
        val dialogNoInternetView = inflateLocalizedView(this, R.layout.dialog_no_internet)

        internetDialogBuilder =
            androidx.appcompat.app.AlertDialog.Builder(this, R.style.dialog_theme)
        internetDialogBuilder.setCancelable(true)
        internetDialogBuilder.setView(dialogNoInternetView)
        internetAlertDialog = internetDialogBuilder.create()
        internetAlertDialog.window?.setBackgroundDrawable(Color.TRANSPARENT.toDrawable())
        internetAlertDialog.window?.setDimAmount(0F)
        isSignupScreen = false
        init()
        onBackPressedDispatcher.addCallback(this,onBackPressedCallback)
        // Example usage:
   //     val facebookKeyHash = getFacebookKeyHash()
    //    Log.d("KeyHash", facebookKeyHash)
       logAppSha1()
       logFacebookKeyHash()
        languageCode = getStringDataFromPreferences(Constants.PREFERENCE_KEY_USER_LANGUAGE_CODE)
    }
    override fun attachBaseContext(newBase: Context) {
        val code = DataStoreUtils.getStringDataFromPreferences(
            Constants.PREFERENCE_KEY_USER_LANGUAGE_CODE, newBase
        )
        MaidMatchApp.LANGUAGE_CODE = code

        // Tell Lokalise which OTA translations to serve and resolve the matching Locale.
        // (No updateTranslations() here: the OTA bundle refresh runs at app start and on
        // language change; doing it per-Activity added a check to every screen open.)
        LocaleUtils.setLokaliseLocale(code, newBase)
        val locale = LocaleUtils.localeForCode(code)

        // Make the selected locale the app-wide default so date/number formatting
        // and resource fallbacks stay consistent with the chosen language.
        Locale.setDefault(locale)

        // Apply the locale to the framework Configuration BEFORE wrapping with Lokalise.
        // On Android 15+ / targetSdk 35+ AppCompat no longer honours a context-wrapper
        // locale unless it is also present on the Configuration, which is why the
        // Indonesian selection stopped taking effect after bumping the target SDK.
        // Setting it here guarantees the bundled values-id / values-in (and zh-rXX)
        // strings resolve correctly, with Lokalise OTA translations layered on top.
        val config = Configuration(newBase.resources.configuration)
        config.setLocale(locale)
        val localizedContext = newBase.createConfigurationContext(config)

        // LokaliseContextWrapper became private in SDK 2.4.x; wrapContext is the public API.
        super.attachBaseContext(LokaliseContext.wrapContext(localizedContext))
    }

    override fun applyOverrideConfiguration(overrideConfiguration: Configuration?) {
        // Re-assert the app-selected locale whenever the framework re-applies a
        // configuration (e.g. night-mode / window-size changes on Android 15+),
        // otherwise the override would reset the language back to the system default.
        overrideConfiguration?.setLocale(LocaleUtils.localeForCode(MaidMatchApp.LANGUAGE_CODE))
        super.applyOverrideConfiguration(overrideConfiguration)
    }

    // Lokalise SDK 2.4.0+ replaces its inflater hook with ViewPump: every Activity
    // that overrides attachBaseContext() must also route its AppCompat delegate
    // through ViewPump, otherwise OTA translations are not applied to inflated views.
    private val viewPumpDelegate: AppCompatDelegate by lazy {
        ViewPumpAppCompatDelegate(
            baseDelegate = super.getDelegate(),
            baseContext = this,
            wrapContext = LokaliseContext::wrapContext
        )
    }

    override fun getDelegate(): AppCompatDelegate = viewPumpDelegate
    private fun init() {
        app = application as MaidMatchApp
        isActivityIsLive = true

        NetworkStatusManager.getNetworkStatus().observe(this) { isConnected ->
            if (isConnected) {
                mSocket = app?.getSocket()
                if(mSocket?.connected() == false) {
                    mSocket?.connect()
                }

                    if (internetAlertDialog.isShowing) {
                        internetAlertDialog.dismiss()
                    }
                    internetDialogDismiss()
                    if(this is LanguageSelectActivity){
                        this.getRoles()
                    }
                   Log.e(TAG, "Network is connected")
                // Perform actions for connected state
            } else {
                  mSocket = app?.getSocket()
                  mSocket?.disconnect()
                   Log.e(TAG, "Network is disconnected")
                // Perform actions for disconnected state
                   internetDialogShow()
            }
        }

    }

    fun fbLogin() = socialAuth.fbLogin()

    fun setSocialLoginCallback(callback: SocialLoginCallback) =
        socialAuth.setSocialLoginCallback(callback)

    override fun onDialogClick(isOk: Boolean, tag: Int, extraData: MyExtraData) {
        if (isOk && tag == requestCodeSettings) {
           startActivity(Intent(Settings.ACTION_LOCATION_SOURCE_SETTINGS))
        }else if(isOk && tag==requestLocationPermissionCodeSettings){
            val intent = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
                data = Uri.fromParts("package", packageName, null)
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            startActivity(intent)
        }else if(!isOk && tag==requestLocationPermissionCodeSettings){
           startPeriodicIpFetch(5000)
        }
    }
    override fun onPause() {
        super.onPause()
        stopLocationUpdates()
    }
    fun fetchIpLocation() = locationHoliday.fetchIpLocation()

    override fun onResume() {
        super.onResume()

        MaidMatchApp.currentActivity = this
        val outer = this@BaseActivity

        locationHoliday.onResumeAutoLocate()

        if (outer is HomeActivityEmployer) {
            outer.getRescheduledRequests()
        }

        // ⭐ CRITICAL FIX (ensures Holiday logic always runs)
        val lastCountry = getStringDataFromPreferences("LAST_COUNTRY")

        val workerStatusId = getIntDataFromPreferences(Constants.PREFERENCE_WORKER_STATUS_ID)
        Log.d("HOLIDAY_DEBUG", "step=${getIntDataFromPreferences(Constants.PREFERENCE_KEY_LOGIN_STEP)} status=$workerStatusId country=$lastCountry")

//        if (lastCountry.isNotEmpty()) {
//            //   handleResolvedCountry(lastCountry)
//            evaluateHolidayState(HolidayTrigger.RESUME)
//        }
        println("holiday mode>> "+getIntDataFromPreferences(Constants.PREFERENCE_KEY_LOGIN_STEP)+" "+
                workerStatusId)


        // Lokalise OTA callback + updateTranslations() are handled once in
        // MaidMatchApp.onCreate; registering them on every onResume leaked
        // callbacks and triggered an OTA check on each screen open.

        // QA-only floating language switcher (staging/debug only) — lets a tester flip the locale
        // on whatever screen they're on to verify translation strings. No-op on production.
        attachDebugLanguageSwitcher()
    }

    fun startPeriodicIpFetch(intervalMillis: Long) = locationHoliday.startPeriodicIpFetch(intervalMillis)

    fun stopPeriodicIpFetch() = locationHoliday.stopPeriodicIpFetch()

    fun startTrackingUserLocation() = locationHoliday.startTrackingUserLocation()

    @Suppress("unused") // delegation wrapper kept for parity; re-enabled at commented call sites
    fun evaluateHolidayState(trigger: HolidayTrigger) = locationHoliday.evaluateHolidayState(trigger)

    fun stopLocationUpdates() = locationHoliday.stopLocationUpdates()

    fun resetHolidayDialogFlags() = locationHoliday.resetHolidayDialogFlags()

    fun showMoveToOverseasDialog() = locationHoliday.showMoveToOverseasDialog()

    protected fun showLocalToOverseasHolidayDialog(country: String, nextIntent: Intent? = null) =
        locationHoliday.showLocalToOverseasHolidayDialog(country, nextIntent)

    fun redirectSignUp(countryCode: String?) = locationHoliday.redirectSignUp(countryCode)

    fun clearLocationState() = locationHoliday.clearLocationState()

    override fun onStop() {
        super.onStop()
        stopLocationUpdates()
    }

    @RequiresPermission(allOf = [Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.ACCESS_COARSE_LOCATION])
    override fun onRequestPermissionsResult(
        requestCode: Int,
        permissions: Array<String>,
        grantResults: IntArray
    ) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults)
        when (requestCode) {
            locationPermissionRequestCode -> {
                locationHoliday.handleLocationPermissionResult(grantResults)
            }

            NOTIFICATION_PERMISSION_REQUEST_CODE -> {
                if (grantResults.isNotEmpty() && grantResults[0] == PackageManager.PERMISSION_GRANTED) {
                    onNotificationPermissionGranted()
                } else {
                    showNotificationPermissionRationale()
                }
            }
        }
    }

    protected open fun onNotificationPermissionGranted() {
        dialog.dismiss()
        if(token!="") {
           notificationOnGoToNextScreen()
        }
    }
    protected open fun notificationOnGoToNextScreen() {
        // Default no-op. Child will override this.
    }
    protected open fun showNotificationPermissionRationale() {
        if (!isFinishing && !isDestroyed) {
            onInfo(
                getString(R.string.app_name),
                getString(R.string.notification_permission_is_required_please_allow_notification_permission_from_settings),
                "Ok",
                this,
                3000
            )
        }
    }

    // Helper function to create a RolesResponse object
    internal fun createRole(id: Int, nameRes: Int) = RolesResponse().apply {
        this.id = id
        this.name = getString(nameRes)
    }
    /*To show error message*/
    private fun onError(reason: String) {
        onInfo(reason, false)
    }
    override fun dispatchTouchEvent(event: MotionEvent): Boolean {
        if (MaidMatchApp.currentActivity is ChatActivity) {
            return super.dispatchTouchEvent(event)
        }
        val view = currentFocus
        val ret = super.dispatchTouchEvent(event)
        if (view is EditText) {
            val w = currentFocus
            val location = IntArray(2)
            if (w != null) {
                w.getLocationOnScreen(location)
                val x = event.rawX + w.left - location[0]
                val y = event.rawY + w.top - location[1]
                if (event.action == MotionEvent.ACTION_DOWN
                    && (x < w.left || x >= w.right || y < w.top || y > w.bottom)
                ) {
                    val imm: InputMethodManager =
                        getSystemService(INPUT_METHOD_SERVICE) as InputMethodManager
                    imm.hideSoftInputFromWindow(window.currentFocus!!.windowToken, 0)
                }
            }
        }
        return ret
    }

    fun onInfo(message: String?) = dialogs.onInfo(message)

    fun onInfo(message: String, finishOnOk: Boolean) = dialogs.onInfo(message, finishOnOk)

    fun onInfo(message: String, buttonName: String) = dialogs.onInfo(message, buttonName)

    fun onInfo(message: String, buttonName: String, callbackDialog: IDialog?) = dialogs.onInfo(message, buttonName, callbackDialog)

    fun onInfo(title: String, message: String, buttonName: String, callbackDialog: IDialog?) = dialogs.onInfo(title, message, buttonName, callbackDialog)

    fun onInfo(title: String, message: String, buttonName: String, callbackDialog: IDialog?, tag: Int) = dialogs.onInfo(title, message, buttonName, callbackDialog, tag)

    fun applyBlur(view: View, radius: Float = 20f) = dialogs.applyBlur(view, radius)

    fun suspendOnInfo(title: String?, message: String?) = dialogs.suspendOnInfo(title, message)

    fun yesNoOnInfo(title: String?, message: String?, buttonNag: String, buttonPos: String, callbackDialog: IDialog?, tag: Int) =
        dialogs.yesNoOnInfo(title, message, buttonNag, buttonPos, callbackDialog, tag)

    /*To show progress bar*/
    fun enableLoadingBar(enable: Boolean) {
        if (enable && !isFinishing) {
            dialog.show()
        } else {
            dialog.dismiss()
        }
    }
    override fun onClick(view: View?) {
        disableViewForFewSeconds(view)
    }
    private fun disableViewForFewSeconds(view: View?) {
        view?.isEnabled = false
        view?.postDelayed({
            view.isEnabled = true
        }, 1000)
    }

    fun switchActivity(intent: Intent) {
        startActivity(intent)
        startAct(this)
    }

    fun switchActivity(intent: Intent, requestCode: Int) {
        startActivityForResult(intent, requestCode)
        startAct(this)
    }

    fun switchActivityWithClearFlag(intent: Intent) {
        startActivity(intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK))
        startAct(this)
    }


    fun startAct(context: Context) {
        try {
            (context as Activity).overridePendingTransition(
                R.anim.slide_in_right,
                R.anim.slide_out_left
            )
        } catch (e: Exception) {
            e.reportNonFatal()
        }
    }

    /**
     * animation on finishing activity
     *
     * @param context
     */
    fun endAct(context: Context) {
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
                (context as Activity).overrideActivityTransition(OVERRIDE_TRANSITION_OPEN,
                    R.anim.slide_in_left,
                    R.anim.slide_out_right
                )
            }else{
                (context as Activity).overridePendingTransition(
                    R.anim.slide_in_left,
                    R.anim.slide_out_right
                )
            }
        } catch (e: Exception) {
            e.reportNonFatal()
        }
    }

    private val onBackPressedCallback = object : OnBackPressedCallback(true) {
        override fun handleOnBackPressed() {
            if(nagDialog==null) {
                endAct(this@BaseActivity)
            }
        }
    }
    fun getReplaceFragment(container: Int, fragment: Fragment, tag: String) {
        val fragmentTransaction =
            supportFragmentManager.beginTransaction().replace(container, fragment, tag)
        fragmentTransaction.commit()
    }

    fun observeLoaderAndError(viewModel: BaseViewModel) {
        viewModel.loading.observe(this
        ) { aBoolean -> enableLoadingBar(aBoolean!!) }

        viewModel.error.observe(this
        ) { value ->
            onError(value)
        }
        viewModel.forceUpdate.observe(this
        ) { value -> onError(value) }
        viewModel.hideKeyBoard.observe(this
        ) { Utils.hideKeyboard(this@BaseActivity) }
    }

    /*============================    Shared Preferences   =====================================*/

    fun putStringDataInPreferences(key: String, value: String?) {
        val prefKey = stringPreferencesKey(key)
        // Credentials / PII are encrypted at rest (see CryptoManager.SECURE_KEYS).
        val storedValue = CryptoManager.encryptIfSecure(key, value)
        runBlocking {
            this@BaseActivity.dataStore.edit { prefs ->
                if (storedValue == null) prefs.remove(prefKey)
                else prefs[prefKey] = storedValue
            }
        }
    }

    fun getStringDataFromPreferences(key: String): String {
        val prefKey = stringPreferencesKey(key)
        return runBlocking {
            val prefs = this@BaseActivity.dataStore.data.first()
            CryptoManager.decryptIfSecure(key, prefs[prefKey] ?: "")
        }
    }

    fun putBooleanDataInPreferences(key: String, value: Boolean?) {
        val prefKey = booleanPreferencesKey(key)
        runBlocking {
            this@BaseActivity.dataStore.edit { prefs ->
                if (value == null) prefs.remove(prefKey)
                else prefs[prefKey] = value
            }
        }
    }

    fun getBooleanDataFromPreferences(key: String): Boolean {
        val prefKey = booleanPreferencesKey(key)
        return runBlocking {
            val prefs = this@BaseActivity.dataStore.data.first()
            prefs[prefKey] == true
        }
    }

    fun putIntDataInPreferences(key: String, value: Int?) {
        val prefKey = intPreferencesKey(key)
        runBlocking {
            this@BaseActivity.dataStore.edit { prefs ->
                if (value == null) prefs.remove(prefKey)
                else prefs[prefKey] = value
            }
        }
    }

    fun getIntDataFromPreferences(key: String): Int {
        return runBlocking {
            val prefs = dataStore.data.first().asMap()
            val intKey = intPreferencesKey(key)
            val value = prefs[intKey]
            value as? Int ?: -1
        }
    }
    fun processError(errorMessage: String?, exception: Exception?, statusCode: Int) {
        // Report unexpected/server-side errors to Crashlytics as non-fatals. Skip routine
        // connectivity and auth-expiry cases — they're expected conditions, not actionable bugs,
        // and would only add noise.
        val routine = exception is UnknownHostException || exception is SocketTimeoutException ||
                statusCode == 401 || statusCode == Constants.UNAUTHORIZED
        if (!routine) {
            CrashReporter.log("API error: status=$statusCode message=$errorMessage")
            exception?.let { CrashReporter.report(it) }
        }
        when (statusCode) {
            -1 -> {
                if (exception is UnknownHostException) {
                    onInfo(getString(R.string.info_internet_error))
                } else if (exception is SocketTimeoutException) {
                    onInfo(getString(R.string.info_timeout_exception_error))
                }
            }
            401 -> {
                suspendOnInfo(
                    getString(R.string.app_name),
                    getString(R.string.token_is_expired)
                )
            }
            Constants.BAD_REQUEST -> {
                onInfo(errorMessage) // Define this string in strings.xml

            }
            Constants.UNAUTHORIZED -> {
                suspendOnInfo(
                    resources.getString(R.string.app_name_display),
                    getString(R.string.token_is_expired)
                )
            }
            Constants.SERVICE_UNAVAILABLE -> {

            }
            else -> {
                if (!errorMessage.isNullOrEmpty()) {
                    onInfo(errorMessage)
                } else if (exception?.localizedMessage != null) {
                    onInfo(exception.localizedMessage)
                }
            }
        }
    }
    fun googleLogin() = socialAuth.googleLogin()




    fun showSoftUpdate() = dialogs.showSoftUpdate()

    fun showForceUpdate(message: String) = dialogs.showForceUpdate(message)

    fun showMaintenanceMode(message: String) = dialogs.showMaintenanceMode(message)

    inline fun <reified T> convertJsonObjectToModel(jsonObject: JSONObject): T {
        return JsonUtil.instance.decodeFromString(jsonObject.toString())
    }
    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        // Forward the result to Facebook Callback Manager
        socialAuth.handleActivityResult(requestCode, resultCode, data)

        if (requestCode == 1001) {
            locationHoliday.onLocationSettingsResult()
        }
        else if(resultCode == 4000){
            startActivity(
                Intent(this@BaseActivity, HomeActivity::class.java)
                    .putExtra(Constants.INTENT_KEY_DATA_SEVEN, true)
            )
            startAct(this@BaseActivity)
        }
    }




    @SuppressLint("ClickableViewAccessibility")
    fun showFullScreenImage(url: String) = dialogs.showFullScreenImage(url)

    open fun onImagePickSuccess(
        bitmap: Bitmap,
        imagePickRequest: Int,
        type: String,
        originalImageBitmap: Bitmap
    ) {

    }


    override fun onDestroy() {
        nagDialog?.dismiss()
        nagDialog = null
        super.onDestroy()
        isActivityIsLive = false
        stopLocationUpdates()
    }

    fun internetDialogShow() {
        internetAlertDialog.show()
        val btnRetry = internetAlertDialog.findViewById<TextView>(R.id.btnRetry) as TextView
        val imvCross = internetAlertDialog.findViewById<ImageView>(R.id.imvCross) as ImageView
        val lp = WindowManager.LayoutParams()
        lp.copyFrom(internetAlertDialog.window?.attributes)
        lp.width = WindowManager.LayoutParams.MATCH_PARENT
        lp.height = WindowManager.LayoutParams.MATCH_PARENT
        internetAlertDialog.window?.attributes = lp
        btnRetry.setOnClickListener {
           if (Utils.isNetworkAvailableWithoutMessage(this)) {
                internetDialogDismiss()
            }
        }

        imvCross.setOnClickListener {
            internetDialogDismiss()
        }
    }

    fun internetDialogDismiss() {
        if (internetAlertDialog.isShowing) {
            internetAlertDialog.dismiss()
        }
    }
    fun Activity.statusBarColor(@ColorRes colorResId: Int, useDarkIcons: Boolean = true) {
        val window = window
        val color = ContextCompat.getColor(this, colorResId)

// Set the status bar background color
        window.statusBarColor = color

// Set navigation bar to white with dark icons
        window.navigationBarColor = ContextCompat.getColor(this, R.color.white)

// Ensure we are not using edge-to-edge unless explicitly intended
        WindowCompat.setDecorFitsSystemWindows(window, true)

// Apply dark or light status bar icons properly
        val insetsController = WindowCompat.getInsetsController(window, window.decorView)
        insetsController.isAppearanceLightStatusBars = useDarkIcons
        insetsController.isAppearanceLightNavigationBars = true

    }
    fun parseError(activityResult: ActivityResult) {
        if (activityResult.resultCode == ImagePicker.RESULT_ERROR) {
            onInfo(ImagePicker.getError(activityResult.data))
        } else {
          //  Toast.makeText(this, "Task Canceled", Toast.LENGTH_SHORT).show()
        }
    }

    fun scrollToPosition(view: View, scrollView: ScrollView) {
        try {
            scrollView.smoothScrollTo(view.x.roundToInt(), view.y.roundToInt())
        } catch (e: Exception) {
            e.reportNonFatal()
        }
    }

    fun showApplicantsPopUp(
        title: String,
        buttonText: String,
        applicantItem: ApplicantViewItem,
        callbackDialog: IDialog?,
        tag: Int
    ) = dialogs.showApplicantsPopUp(title, buttonText, applicantItem, callbackDialog, tag)

    fun showSuccessDialog(
        title: String,
        buttonText: String,
        type: Int,
        callbackDialog: IDialog?,
        tag: Int
    ) = dialogs.showSuccessDialog(title, buttonText, type, callbackDialog, tag)

    fun navigateToHome() {
        if (isNavigatingAway) return
        isNavigatingAway = true

        startActivity(
            Intent(this, HomeActivity::class.java)
                .putExtra(Constants.INTENT_KEY_DATA_SEVEN, true)
        )
        startAct(this)
        finish()
    }
    override fun onStart() {
        super.onStart()
        if(getBooleanDataFromPreferences(Constants.AUTO_LOCATE)) {
            val outer = this@BaseActivity
            if(outer is HomeActivityEmployer  || outer is SignupEmployerActivity || outer is SignupWorkerActivity || outer is HomeActivity){
                val hasPermission =
                    ActivityCompat.checkSelfPermission(this, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED ||
                            ActivityCompat.checkSelfPermission(this, Manifest.permission.ACCESS_COARSE_LOCATION) == PackageManager.PERMISSION_GRANTED

                if (!hasPermission) {
                    requestLocationPermission()
                }
                else if(getBooleanDataFromPreferences(Constants.AUTO_LOCATE)) {
                    startTrackingUserLocation()
                }
            }
        }
    }
    fun requestLocationPermission() = locationHoliday.requestLocationPermission()

    fun prepareMonthYear(isEnd: Boolean) {
        val monthTarget = if (isEnd) endMonthList else startMonthList
        val yearTarget = if (isEnd) endYearList else startYearList

        monthTarget.clear()
        yearTarget.clear()

        monthTarget.addAll(DateRangeUtils.monthOptions(getLocalizedMonths()))
        yearTarget.addAll(
            if (isEnd) DateRangeUtils.endYearOptions() else DateRangeUtils.startYearOptions()
        )
    }

    fun getStartAllowedMonths(selectedYear: Int): List<RolesResponse> =
        DateRangeUtils.startAllowedMonths(selectedYear, getLocalizedMonths())

    fun getEndAllowedMonths(selectedYear: Int): List<RolesResponse> =
        DateRangeUtils.endAllowedMonths(selectedYear, getLocalizedMonths())


    fun showWorkerPopup(
        title: String,
        message: String,
        type: Int,
        onDismiss: (() -> Unit)? = null
    ) = dialogs.showWorkerPopup(title, message, type, onDismiss)


    override fun beforeTextChanged(p0: CharSequence?, p1: Int, p2: Int, p3: Int) {

    }

    override fun onTextChanged(p0: CharSequence?, p1: Int, p2: Int, p3: Int) {

    }

    override fun afterTextChanged(p0: Editable?) {

    }

    fun isLocalWorker(): Boolean {
          // Log.e(TAG, "Country Code Preference: "+getStringDataFromPreferences(Constants.GPS_COUNTRY_CODE))
        if(getStringDataFromPreferences(Constants.GPS_COUNTRY_CODE)=="HK"){
            return true
        }else if (getStringDataFromPreferences(Constants.GPS_COUNTRY_CODE)=="MO"){
            return true
        }
        return false
    }

    // Function to get real path from Uri using DocumentFile
    fun extractYearMonth(dateString: String): Pair<Int, Int>? =
        DateRangeUtils.extractYearMonth(dateString)



    fun getISDCodeFromCountryCode(countryCode: String): String? =
        TextFormatUtils.getISDCodeFromCountryCode(countryCode)
    fun isLocationServicesEnabled(context: Context): Boolean =
        locationHoliday.isLocationServicesEnabled(context)


    fun joinGoogleMeet(meetingUrl: String) {
        val uri = meetingUrl.toUri()
        val chromePackage = "com.android.chrome"

        // Try Chrome explicitly
        val chromeIntent = Intent(Intent.ACTION_VIEW, uri).apply {
            setPackage(chromePackage)
        }

        if (chromeIntent.resolveActivity(packageManager) != null) {
            // Chrome installed
            startActivity(chromeIntent)
        } else {
            // Chrome not installed → default browser
            val defaultBrowserIntent = Intent(Intent.ACTION_VIEW, uri)
            startActivity(defaultBrowserIntent)
        }
    }

    // Define the capitalizeWords function
    fun capitalizeWords(input: String): String = TextFormatUtils.capitalizeWords(input)
    /*    private fun getFacebookKeyHash(): String {
        val sha1Bytes = "C3:C1:32:A7:79:A0:F1:5A:C5:A6:9C:51:03:85:98:2A:0A:84:56:14".split(":").map { it.toInt(16).toByte() }.toByteArray()
        return Base64.encodeToString(sha1Bytes, Base64.NO_WRAP)
    }*/

    fun logFacebookKeyHash() {
        try {
            val signatures = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                packageManager.getPackageInfo(
                    packageName,
                    PackageManager.GET_SIGNING_CERTIFICATES
                ).signingInfo?.apkContentsSigners
            } else {
                @Suppress("DEPRECATION")
                packageManager.getPackageInfo(
                    packageName,
                    PackageManager.GET_SIGNATURES
                ).signatures
            }

            signatures?.forEach { signature ->
                val md = MessageDigest.getInstance("SHA")
                md.update(signature.toByteArray())
                val keyHash =
                    android.util.Base64.encodeToString(md.digest(), android.util.Base64.DEFAULT)
                Log.d("FacebookKeyHash", "Copy this to Facebook Portal: $keyHash")
            }
        } catch (e: Exception) {
            Log.e("FacebookKeyHash", "Error: ${e.message}")
        }
    }

    fun @receiver:DimenRes Int.toSp(resources: Resources): Float {
        val px = resources.getDimension(this)
        val scaledDensity = resources.configuration.fontScale * resources.displayMetrics.density
        return px / scaledDensity
    }
    fun googleAuthLogout() = socialAuth.googleAuthLogout()
    fun goToLogin() = navigation.goToLogin()
    fun generateContractStatusList(isPastExp:Boolean): ArrayList<RolesResponse> {
        return arrayListOf<RolesResponse>().apply {
            val id =  1
            val label = if (isLocalWorker() && !isPastExp) R.string.finished_contract else R.string.finished_contract_past_date
            add(createRole(id, label))
            add(createRole(2, R.string.terminated_employer_relocation))
            add(createRole(3, R.string.terminated_employer_financial))
            add(createRole(4, R.string.terminated_employer_pass_away))
            add(createRole(5, R.string.terminated_other_reason))

        }
    }

    fun generateTerminatedStatusList(): ArrayList<RolesResponse> {
        return arrayListOf<RolesResponse>().apply {
            val id = 1
            val label = R.string.contract_end_mutual_agreement
            add(createRole(id, label))
            add(createRole(2, R.string.resigned_family_emergency))
            add(createRole(3, R.string.returned_home_medical))
            add(createRole(4, R.string.resigned_care_newborn))
            add(createRole(5, R.string.returned_home_care_children))
            add(createRole(6, R.string.resigned_personal_family))
            add(createRole(7, R.string.returned_home_care_relatives))
            add(createRole(8, R.string.employer_not_needed_helper))
            add(createRole(9, R.string.employer_moved_care_facility))
            add(createRole(10, R.string.employment_agency_transfer))
            add(createRole(11, R.string.expectation_mismatch))
            add(createRole(12, R.string.resigned_other_reason))
            add(createRole(13, R.string.other_reason))
        }
    }


    fun promptAppleSignIn() = socialAuth.promptAppleSignIn()

    fun navigateHelper(loginStep: Int) = navigation.navigateHelper(loginStep)

    fun navigateEmployer(loginStep: Int) = navigation.navigateEmployer(loginStep)

    fun navigateToHomeActivity(bundle: Bundle?, target: Class<*>) =
        navigation.navigateToHomeActivity(bundle, target)

    fun navigateTo(target: Class<*>) = navigation.navigateTo(target)

    /** Opens the in-app web view for the given content [slug]. */
    fun openWebView(slug: String) = navigation.openWebView(slug)

    /** Opens the job-details screen for [jobId]. See [NavigationController.openJobDetails]. */
    fun openJobDetails(
        jobId: Int?,
        isMore: Boolean = false,
        isFromChat: Boolean = false,
        tabName: String = "",
    ) = navigation.openJobDetails(jobId, isMore, isFromChat, tabName)

    /** Opens the chat screen. See [NavigationController.openChat]. */
    fun openChat(chatItem: ConversationListResponse? = null, actionType: String? = null) =
        navigation.openChat(chatItem, actionType)

    /** Opens a worker profile. See [NavigationController.openProfile]. */
    fun openProfile(
        workerId: Int? = null,
        isFromInterview: Boolean? = null,
        isFromApplied: Boolean? = null,
        jobId: Int? = null,
        applicantType: String? = null,
        fromCandidate: Boolean? = null,
    ) = navigation.openProfile(
        workerId, isFromInterview, isFromApplied, jobId, applicantType, fromCandidate
    )

    /** Opens the interview-date picker. See [NavigationController.openSelectInterviewDate]. */
    fun openSelectInterviewDate(
        applicantItem: ApplicantsItem? = null,
        fromMatch: Boolean? = null,
        request: InterviewRequest? = null,
    ) = navigation.openSelectInterviewDate(applicantItem, fromMatch, request)

    fun termsAndConditionsSpanText(textView: TextView) {
        val termsText = getString(R.string.terms_and_conditions)
        val privacyText = getString(R.string.privacy_policy)

        val fullText = getString(R.string.agree_text, termsText, privacyText)

        val spannable = SpannableString(fullText)

        // Set gray color for full text
        spannable.setSpan(
            ForegroundColorSpan(ContextCompat.getColor(this, R.color._898989)),
            0,
            fullText.length,
            Spannable.SPAN_EXCLUSIVE_EXCLUSIVE
        )

        // Highlight "Terms & Conditions"
        val termsStart = fullText.indexOf(termsText)
        spannable.setSpan(
            ForegroundColorSpan(ContextCompat.getColor(this, R.color._009AFA)),
            termsStart,
            termsStart + termsText.length,
            Spannable.SPAN_EXCLUSIVE_EXCLUSIVE
        )
        spannable.setSpan(
            object : ClickableSpan() {
                override fun onClick(widget: View) {
                    openWebView(Constants.TERMS_CONDITIONS)
                }

                override fun updateDrawState(ds: TextPaint) {
                    super.updateDrawState(ds)
                    ds.isUnderlineText = false
                }
            },
            termsStart,
            termsStart + termsText.length,
            Spannable.SPAN_EXCLUSIVE_EXCLUSIVE
        )

        // Highlight "Privacy Policy"
        val privacyStart = fullText.indexOf(privacyText)
        spannable.setSpan(
            ForegroundColorSpan(ContextCompat.getColor(this, R.color._009AFA)),
            privacyStart,
            privacyStart + privacyText.length,
            Spannable.SPAN_EXCLUSIVE_EXCLUSIVE
        )
        spannable.setSpan(
            object : ClickableSpan() {
                override fun onClick(widget: View) {
                    openWebView(Constants.PRIVACY_POLICY)
                }

                override fun updateDrawState(ds: TextPaint) {
                    super.updateDrawState(ds)
                    ds.isUnderlineText = false
                }
            },
            privacyStart,
            privacyStart + privacyText.length,
            Spannable.SPAN_EXCLUSIVE_EXCLUSIVE
        )

        textView.text = spannable
        textView.movementMethod = LinkMovementMethod.getInstance()
        textView.highlightColor = Color.TRANSPARENT
    }

        fun logAppSha1() {
            try {

                val signatures = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                    val info = packageManager.getPackageInfo(packageName, PackageManager.GET_SIGNING_CERTIFICATES)
                    info.signingInfo?.apkContentsSigners
                } else {
                    @Suppress("DEPRECATION")
                    val info = packageManager.getPackageInfo(packageName, PackageManager.GET_SIGNATURES)
                    @Suppress("DEPRECATION")
                    info.signatures
                }

                if (signatures != null) {
                    for (signature in signatures) {
                        val md = MessageDigest.getInstance("SHA-1")
                        val sha1 = md.digest(signature.toByteArray())
                        val hex = sha1.joinToString(":") { "%02X".format(it) }
                        Log.d("AppSHA1", "SHA-1: $hex")
                    }
            }
            } catch (e: Exception) {
                Log.e("AppSHA1", "Failed to get SHA-1: ${e.message}", e)
            }
        }

    fun inflateLocalizedView(context: Context, layoutResId: Int): View {
        val inflater = LayoutInflater.from(context)
        val view = inflater.inflate(layoutResId, null)
        FontManager.applyLocalizedFont(view, context)
        return view
    }
    fun setToolBarTitleCenter(textView: TextView){
        val layoutParams = textView.layoutParams as ViewGroup.MarginLayoutParams
        layoutParams.marginStart = resources.getDimensionPixelSize(R.dimen._35sdp)
        layoutParams.marginEnd = resources.getDimensionPixelSize(R.dimen._5sdp)
        textView.layoutParams = layoutParams
    }
    fun shareWorkerProfile(url: String, shareType:String) {
        val shareText = "Check out this $shareType on MaidMatch: $url"

        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_TEXT, shareText)
        }
        startActivity(Intent.createChooser(intent, "Share via"))
    }


    fun formatMillis(millis: Long): String {
        val totalSeconds = millis / 1000
        val minutes = totalSeconds / 60
        val seconds = totalSeconds % 60
        return String.format(Locale.US, "%02d:%02d", minutes, seconds)
    }

    fun getLocalizedMonths(): List<String> {
        // Full month names (January, February, …) from the app's active locale — same
        // SimpleDateFormat("MMMM") convention as DateWheelPicker, so no per-locale string
        // resources are needed. Step4 and AddNewExperience use this single list for BOTH the
        // month-wheel display and name→index parsing (getMonthIndex/splitYearMonth, and Step4's
        // "yyyy-MMMM" round-trip), so the display and the parse stay consistent.
        val locale = resources.configuration.locales[0]
        val monthFormat = SimpleDateFormat("MMMM", locale)
        val calendar = Calendar.getInstance()
        return (0..11).map { month ->
            calendar.set(Calendar.DAY_OF_MONTH, 1)
            calendar.set(Calendar.MONTH, month)
            monthFormat.format(calendar.time)
        }
    }

}
