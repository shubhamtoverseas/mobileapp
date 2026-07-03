package ai.maidmatch.base

import ai.maidmatch.R
import ai.maidmatch.api.request.RequestBuilder
import ai.maidmatch.utils.reportNonFatal
import ai.maidmatch.api.response.InternalStatus
import ai.maidmatch.base.BaseActivity.UserLocationState
import ai.maidmatch.enums.HolidayTrigger
import ai.maidmatch.`object`.Constants
import ai.maidmatch.`object`.Constants.KEY_HAS_SET_ORIGIN
import ai.maidmatch.`object`.Constants.KEY_HAS_SHOWN_GO_HOLIDAY
import ai.maidmatch.`object`.Constants.KEY_HAS_SHOWN_WELCOME_BACK_LOCAL
import ai.maidmatch.`object`.Constants.KEY_HAS_SHOWN_WELCOME_BACK_OVERSEAS
import ai.maidmatch.`object`.Constants.KEY_LAST_LOCATION_STATE
import ai.maidmatch.`object`.Constants.KEY_ORIGINAL_LOCATION_STATE
import ai.maidmatch.`object`.Constants.PREFERENCE_KEY_PROFILE_STATUS
import ai.maidmatch.`object`.DataStoreUtils.clearUserSession
import ai.maidmatch.`object`.TAG
import ai.maidmatch.ui.main.activities.EditEmailActivity
import ai.maidmatch.ui.main.activities.SignupEmployerActivity
import ai.maidmatch.ui.main.activities.SignupWorkerActivity
import ai.maidmatch.ui.main.activities.SocialLoginActivity
import ai.maidmatch.ui.worker.activities.HomeActivity
import ai.maidmatch.viewmodel.HolidayContext
import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.location.Geocoder
import android.location.Location
import android.location.LocationManager
import android.os.Handler
import android.os.Looper
import android.util.Log
import android.util.TypedValue
import android.view.View
import android.view.ViewGroup
import android.view.Window
import android.widget.ImageView
import android.widget.ProgressBar
import android.widget.TextView
import androidx.appcompat.app.AppCompatDialog
import androidx.constraintlayout.widget.ConstraintLayout
import androidx.core.app.ActivityCompat
import androidx.core.content.res.ResourcesCompat
import androidx.lifecycle.lifecycleScope
import com.google.android.gms.location.FusedLocationProviderClient
import com.google.android.gms.location.LocationCallback
import com.google.android.gms.location.LocationRequest
import com.google.android.gms.location.LocationResult
import com.google.android.gms.location.LocationServices
import com.google.android.gms.location.Priority
import com.google.android.material.progressindicator.CircularProgressIndicator
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONObject
import java.util.Locale
import kotlin.time.Duration.Companion.milliseconds

/**
 * Owns the GPS/IP location tracking and holiday-mode state machine extracted from
 * [BaseActivity]. BaseActivity keeps thin public methods that delegate here, and forwards
 * the relevant lifecycle events ([onResumeAutoLocate], [handleLocationPermissionResult],
 * [onLocationSettingsResult]) so behavior is unchanged for the ~86 activity subclasses.
 *
 * State (location callbacks, holiday-dialog flags, fused-location client) lives here; the
 * controller reaches back into the activity for shared helpers (preferences, dialogs,
 * navigation, the UserViewModel) via [activity].
 */
class LocationHolidayController(private val activity: BaseActivity) {

    private var ipLocationJob: Job? = null
    private var lastFetchedLatLng: Location? = null
    private var lastFetchTime = 0L
    private var gpsResolved = false
    private var lastLocation: Location? = null

    // Country-change debounce (hysteresis) + accuracy gate. A single imprecise fix — common with
    // "Approximate" location permission on Android 12+, where the OS fuzzes every fix to ~1–2 km —
    // used to flip the detected country near the HK/Macau/Shenzhen borders and make the UI and
    // holiday dialogs fluctuate while the user stood still. We now ignore low-accuracy fixes and
    // require consecutive consistent reads before committing a country change.
    private var pendingCountry: String? = null
    private var pendingCountryCount = 0
    private val COUNTRY_CONFIRMATIONS_REQUIRED = 2
    private val MAX_ACCEPTABLE_ACCURACY_M = 100f

    @Volatile
    var isLocationActive = false
    private var locationCallback: LocationCallback? = null
    // Lazy so the client is created on first use (after the activity's context is attached),
    // not during construction — the controller is built as a BaseActivity field initializer,
    // before onCreate, when getApplicationContext() would still be null. Mirrors the original
    // code, which created this in onCreate().
    private val fusedLocationProviderClient: FusedLocationProviderClient by lazy {
        LocationServices.getFusedLocationProviderClient(activity)
    }

    private var hasShownPermissionDialog = false
    var isHolidayApiInProgress = false
    var isHolidayDialogShowing = false
    private val KEY_LAST_REDIRECTED_COUNTRY = "KEY_LAST_REDIRECTED_COUNTRY"

    /** Auto-locate block lifted from BaseActivity.onResume. */
    fun onResumeAutoLocate() {
        val outer = activity
        if (outer is SignupWorkerActivity || outer is HomeActivity) {
            if (activity.getBooleanDataFromPreferences(Constants.AUTO_LOCATE)) {

                if (hasShownPermissionDialog && !isLocationServicesEnabled(activity)) {
                    startPeriodicIpFetch(5000)
                } else {
                    startTrackingUserLocation()
                }
            }
        }
    }

    fun fetchIpLocation() {
        activity.lifecycleScope.launch(Dispatchers.IO) {
            try {
                val response = OkHttpClient()
                    .newCall(Request.Builder().url("https://ipinfo.io/json").build())
                    .execute()

                if (!response.isSuccessful) {
                    response.close()
                    return@launch
                }

                val body = response.body.string()
                response.close()

                if (body.isEmpty()) return@launch

                val countryCode = JSONObject(body).optString("country", "")
                if (countryCode.isEmpty()) return@launch

                withContext(Dispatchers.Main) {
                    activity.putStringDataInPreferences("LAST_COUNTRY", countryCode)
                    activity.putStringDataInPreferences("ACTUAL_COUNTRY", countryCode)


                    redirectSignUp(countryCode)
                    evaluateHolidayState(HolidayTrigger.IP)
                }

            } catch (e: Exception) {
                e.reportNonFatal()
                // ❌ NO recursion
            }
        }
    }

    fun startPeriodicIpFetch(intervalMillis: Long) {

        if (ipLocationJob?.isActive == true) return

        ipLocationJob = activity.lifecycleScope.launch(Dispatchers.IO) {
            while (isActive && isLocationActive) {
                try {
                    fetchIpLocation()
                } catch (e: Exception) {
                    if (e is CancellationException) break
                }
                delay(intervalMillis.milliseconds)
            }
        }
    }

    fun stopPeriodicIpFetch() {
        ipLocationJob?.cancel()
        ipLocationJob = null
        Log.d("COUNTRY", "Stopped IP location updates")
    }

    fun saveLocationState(key: String, state: UserLocationState) {
        activity.putStringDataInPreferences(key, state.name)
    }

    fun getLocationState(key: String): UserLocationState? {

        val value = activity.getStringDataFromPreferences(key)

        if (value.isBlank()) return null

        return try {
            UserLocationState.valueOf(value)
        } catch (e: Exception) {
            null
        }
    }

    @Suppress("DEPRECATION") // Location.isFromMockProvider deprecated (API 31); kept for back-compat.
    private fun processLocation(location: Location) {

        lastLocation = location
        BaseActivity.locationVersion++

        val isMock = location.isFromMockProvider
        val fastCountry = resolveCountryFast(location)

        if (fastCountry == "HK" || fastCountry == "MO") {
            applyResolvedCountry(fastCountry, confirmImmediately = isMock)
            return
        }

        fetchExactCountry(location, isMock)
    }

    /**
     * Commits a resolved country with hysteresis so a single imprecise/border fix can't flip
     * HK ↔ OVERSEAS and make the UI + holiday dialogs fluctuate. [ACTUAL_COUNTRY] always tracks
     * the latest raw reading; LAST_COUNTRY (which drives the holiday state machine) only changes
     * after [COUNTRY_CONFIRMATIONS_REQUIRED] consecutive consistent reads — or immediately for mock
     * locations used in testing ([confirmImmediately]).
     */
    private fun applyResolvedCountry(countryCode: String, confirmImmediately: Boolean) {

        // ✅ Always update ACTUAL with the latest raw reading
        activity.putStringDataInPreferences("ACTUAL_COUNTRY", countryCode)

        val lastCountry = activity.getStringDataFromPreferences("LAST_COUNTRY")

        if (countryCode == lastCountry) {
            // Already committed to this country — drop any half-built flip and just re-evaluate.
            pendingCountry = null
            pendingCountryCount = 0
            Handler(Looper.getMainLooper()).post {
                evaluateHolidayState(HolidayTrigger.GPS)
            }
            return
        }

        // Country differs from the committed value: require several consecutive consistent reads
        // before committing, so one imprecise/border fix can't flip the UI (hysteresis).
        if (!confirmImmediately) {
            if (countryCode == pendingCountry) {
                pendingCountryCount++
            } else {
                pendingCountry = countryCode
                pendingCountryCount = 1
            }

            if (pendingCountryCount < COUNTRY_CONFIRMATIONS_REQUIRED) {
                Log.d("COUNTRY", "Pending country change → $countryCode ($pendingCountryCount/$COUNTRY_CONFIRMATIONS_REQUIRED), not committing yet")
                return
            }
        }

        // Stable (or mock): commit the change.
        pendingCountry = null
        pendingCountryCount = 0

        activity.putStringDataInPreferences("LAST_COUNTRY", countryCode)
        redirectSignUp(countryCode)

        Handler(Looper.getMainLooper()).post {
            evaluateHolidayState(HolidayTrigger.GPS)
        }
    }

    @Suppress("DEPRECATION") // Geocoder.getFromLocation(double,double,int) deprecated (API 33); sync form kept.
    private fun fetchExactCountry(location: Location, isMock: Boolean) {

        if (!isMock) {
            val prev = lastFetchedLatLng
            if (prev != null && prev.distanceTo(location) < 500) return

            if (System.currentTimeMillis() - lastFetchTime < 3000) return
        }

        if (isMock) {
            lastFetchedLatLng = null
            lastFetchTime = 0
        }

        lastFetchedLatLng = location
        lastFetchTime = System.currentTimeMillis()

        val capturedVersion = BaseActivity.locationVersion

        activity.lifecycleScope.launch(Dispatchers.IO) {

            val countryCode = try {
                val geocoder = Geocoder(activity, Locale.getDefault())
                val addresses = geocoder.getFromLocation(
                    location.latitude,
                    location.longitude,
                    1
                )
                addresses?.firstOrNull()?.countryCode
            } catch (e: Exception) {
                null
            }

            if (!countryCode.isNullOrBlank()) {

                withContext(Dispatchers.Main) {

                    // Skip stale geocoder result — a newer location was already processed
                    if (capturedVersion != BaseActivity.locationVersion) {
                        Log.d("COUNTRY", "Discarding stale geocoder result: $countryCode (version $capturedVersion < ${BaseActivity.locationVersion})")
                        return@withContext
                    }

                    applyResolvedCountry(countryCode, confirmImmediately = isMock)
                }
            }
        }
    }

    private fun resolveCountryFast(location: Location): String? {

        val lat = location.latitude
        val lng = location.longitude

        return when {
            lat in 22.08..22.58 && lng in 113.80..114.50 -> "HK"
            lat in 22.10..22.25 && lng in 113.52..113.60 -> "MO"
            else -> null
        }
    }

    @Suppress("DEPRECATION") // Location.isFromMockProvider deprecated (API 31); kept for back-compat.
    fun startTrackingUserLocation() {

        gpsResolved = false

        if (!activity.getBooleanDataFromPreferences(Constants.AUTO_LOCATE)) return
        if (isLocationActive) return

        isLocationActive = true

        val hasFine =
            ActivityCompat.checkSelfPermission(activity, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED
        val hasCoarse =
            ActivityCompat.checkSelfPermission(activity, Manifest.permission.ACCESS_COARSE_LOCATION) == PackageManager.PERMISSION_GRANTED

        val locationEnabled = isLocationServicesEnabled(activity)

        if ((!hasFine && !hasCoarse) || !locationEnabled) {
            startPeriodicIpFetch(5000)
            return
        }

        // "Approximate" location only (Android 12+): the OS fuzzes every fused fix to ~1–2 km and
        // re-randomizes it each update, so GPS-based country detection is unreliable and flickery.
        // Use the stable IP-based lookup instead of driving country changes off fuzzed fixes.
        if (!hasFine) {
            Log.d("COUNTRY", "Only coarse/approximate location granted — using IP fallback for country")
            startPeriodicIpFetch(5000)
            return
        }

        stopPeriodicIpFetch()

        val locationRequest = LocationRequest.Builder(
            Priority.PRIORITY_HIGH_ACCURACY,
            2000L
        )
            .setMinUpdateIntervalMillis(500)
            .setMinUpdateDistanceMeters(5f)
            .build()

        locationCallback = object : LocationCallback() {
            override fun onLocationResult(result: LocationResult) {

                if (!activity.getBooleanDataFromPreferences(Constants.AUTO_LOCATE)) return

                val location = result.lastLocation ?: return

                val isMock = location.isFromMockProvider
                val accuracy = if (location.hasAccuracy()) location.accuracy else -1f

                Log.d("LOC_DEBUG", "provider=${location.provider} mock=$isMock acc=$accuracy lat=${location.latitude}")

                // Mock fixes (testing) bypass the accuracy gate and commit immediately.
                if (isMock) {
                    lastFetchedLatLng = null
                    lastFetchTime = 0
                    processLocation(location)
                    return
                }

                // Accuracy gate: drop imprecise fixes that would otherwise flip the detected
                // country near a border and make the UI/holiday dialogs fluctuate.
                if (!location.hasAccuracy() || accuracy > MAX_ACCEPTABLE_ACCURACY_M) {
                    Log.d("LOC_DEBUG", "Skipping low-accuracy fix: acc=${accuracy}m (> ${MAX_ACCEPTABLE_ACCURACY_M}m)")
                    return
                }

                // Skip near-duplicate fixes while stationary.
                val prev = lastLocation
                if (prev != null && prev.distanceTo(location) < 25) return

                processLocation(location)
            }
        }

        fusedLocationProviderClient.requestLocationUpdates(
            locationRequest,
            locationCallback!!,
            Looper.getMainLooper()
        )
    }

    fun evaluateHolidayState(trigger: HolidayTrigger) {

        // 🔒 GUARD: Never run holiday logic before login (e.g. on SignupWorkerActivity)
        val isLoggedIn = activity.getBooleanDataFromPreferences(Constants.PREFERENCE_KEY_IS_LOGGED_IN)
        if (!isLoggedIn) {
            Log.d("STATE_MACHINE", "evaluateHolidayState SKIPPED: user not logged in")
            return
        }

        // 🔒 GUARD: Only run on HomeActivity (post-login), not on signup/login screens
        if (activity is SignupWorkerActivity || activity is SocialLoginActivity || activity is SignupEmployerActivity) {
            Log.d("STATE_MACHINE", "evaluateHolidayState SKIPPED: on login/signup screen (${activity::class.simpleName})")
            return
        }

        if (!isEligible()) {
            Log.d("STATE_MACHINE", "evaluateHolidayState SKIPPED: not eligible (workerStatus=${activity.getIntDataFromPreferences(Constants.PREFERENCE_WORKER_STATUS_ID)}, loginStep=${activity.getIntDataFromPreferences(Constants.PREFERENCE_KEY_LOGIN_STEP)})")
            return
        }

        val country = activity.getStringDataFromPreferences("LAST_COUNTRY")
        if (country.isBlank()) {
            Log.d("STATE_MACHINE", "evaluateHolidayState SKIPPED: LAST_COUNTRY is blank")
            return
        }

        val currentState =
            if (country == "HK" || country == "MO")
                UserLocationState.LOCAL
            else
                UserLocationState.OVERSEAS

        val prevState = getLocationState(KEY_LAST_LOCATION_STATE)


        var originalState = getLocationState(KEY_ORIGINAL_LOCATION_STATE)

        if (originalState == null && currentState == UserLocationState.LOCAL) {
            saveLocationState(KEY_ORIGINAL_LOCATION_STATE, currentState)
            originalState = currentState
        }

        val profileStatus = activity.getIntDataFromPreferences(PREFERENCE_KEY_PROFILE_STATUS)

        Log.d("STATE_MACHINE", "evaluate: trigger=$trigger country=$country prev=$prevState current=$currentState profile=$profileStatus dialogShowing=$isHolidayDialogShowing")

        // 🔴 LOGIN → SYNC + auto-exit holiday if back to LOCAL
        if (trigger == HolidayTrigger.LOGIN) {
            saveLocationState(KEY_LAST_LOCATION_STATE, currentState)
            // If user is LOCAL and still in holiday mode, silently deactivate
            if (profileStatus == 12 && currentState == UserLocationState.LOCAL) {
                if (!isHolidayApiInProgress) {
                    Log.d("STATE_MACHINE", "Auto exit holiday silently on login")
                    updateHolidayModeSilently(false, country)
                }
            }
            return
        }

        // 🔧 FIX: Reset dialog flag on genuine state change so transition dialog can show
        if (prevState != null && currentState != prevState) {
            Log.d("STATE_MACHINE", "State CHANGED ($prevState → $currentState), resetting isHolidayDialogShowing")
            isHolidayDialogShowing = false
        }

        val ctx = HolidayContext(
            country = country,
            currentState = currentState,
            lastState = prevState,
            originalState = originalState ?: currentState,
            profileStatus = profileStatus,
            trigger = trigger
        )

        val handled = processHolidayState(ctx)

        // ✅ SAVE AFTER LOGIC — only if transition was actually handled
        if (handled) {
            saveLocationState(KEY_LAST_LOCATION_STATE, currentState)
            Log.d("STATE_MACHINE", "Saved state: $currentState")
        } else {
            Log.d("STATE_MACHINE", "State NOT saved (transition not handled yet, will retry)")
        }
    }

    private fun processHolidayState(ctx: HolidayContext): Boolean {

        val country = ctx.country
        val currentState = ctx.currentState
        val prevState = ctx.lastState   // ❗ DO NOT fallback to currentState
        val profileStatus = ctx.profileStatus
        val trigger = ctx.trigger

        val isFirstRun = prevState == null
        val isStateChanged = prevState == null || currentState != prevState

        val email = activity.getStringDataFromPreferences(Constants.PREFERENCE_KEY_USER_EMAIL)

        val actualCountry =
            if (currentState == UserLocationState.LOCAL) country
            else activity.getStringDataFromPreferences("ACTUAL_COUNTRY")
                .takeIf { it.isNotBlank() } ?: country

        Log.d("STATE_MACHINE",
            "prev=$prevState current=$currentState profile=$profileStatus firstRun=$isFirstRun stateChanged=$isStateChanged")

        // ⭐ 1. Restricted worker (BLOCK FIRST)
        if (isRestrictedWorker() && currentState == UserLocationState.OVERSEAS) {
            Log.d("STATE_MACHINE", "⭐1 BLOCKED: Restricted worker overseas")
            showRestrictedLocationScreen()
            return true
        }

        // ⭐ 2. OVERSEAS → LOCAL (WELCOME BACK)
        if (
            prevState == UserLocationState.OVERSEAS &&
            currentState == UserLocationState.LOCAL &&
            trigger != HolidayTrigger.LOGIN
        ) {

            Log.d("STATE_MACHINE", "⭐2 MATCHED: OVERSEAS→LOCAL (profileStatus=$profileStatus, dialogShowing=$isHolidayDialogShowing)")

            if (!isHolidayDialogShowing) {
                isHolidayDialogShowing = true

                if (profileStatus == 12) {
                    Log.d("STATE_MACHINE", "WELCOME BACK (holiday return)")
                    showWelcomeBackDialog(actualCountry, false)
                } else {
                    Log.d("STATE_MACHINE", "WELCOME BACK (normal)")
                    showWelcomeBackDialog(actualCountry, true)
                }
                return true  // transition handled, save state
            } else {
                Log.d("STATE_MACHINE", "⭐2 Dialog already showing, NOT saving state so transition retries")
                return false  // transition NOT handled, don't save state
            }
        } else {
            // Log why ⭐ 2 didn't match
            if (prevState == UserLocationState.OVERSEAS || currentState == UserLocationState.LOCAL) {
                Log.d("STATE_MACHINE", "⭐2 NOT matched: prev=$prevState(need OVERSEAS) current=$currentState(need LOCAL) trigger=$trigger(need !=LOGIN)")
            }
        }

        // ⭐ 0. Email check (LOCAL only) — moved AFTER ⭐2 so Welcome Back is not blocked
        if (currentState == UserLocationState.LOCAL && email.isBlank()) {
            Log.d("STATE_MACHINE", "⭐0 Email blank → redirecting to EditEmailActivity")
            activity.startActivity(Intent(activity, EditEmailActivity::class.java).apply {
                putExtra(Constants.INTENT_KEY_DATA, true)
            })
            return true
        }

        // ⭐ 3. LOCAL → OVERSEAS (GO HOLIDAY)
        if (
            currentState == UserLocationState.OVERSEAS &&
            isStateChanged &&
            trigger != HolidayTrigger.LOGIN
        ) {

            Log.d("STATE_MACHINE", "⭐3 MATCHED: LOCAL→OVERSEAS (profile=$profileStatus, dialogShowing=$isHolidayDialogShowing)")

            if (profileStatus != 12 &&
                !isHolidayDialogShowing
            ) {

                isHolidayDialogShowing = true
                Log.d("STATE_MACHINE", "GO HOLIDAY")
                showLocalToOverseasHolidayDialog(actualCountry)
                return true
            } else {
                Log.d("STATE_MACHINE", "⭐3 Skipped dialog: profileStatus=$profileStatus dialogShowing=$isHolidayDialogShowing")
                return profileStatus == 12  // save state if already in holiday, otherwise retry
            }
        }

        // ⭐ 4. Already LOCAL + Holiday (NO MOVEMENT)
        if (profileStatus == 12 &&
            currentState == UserLocationState.LOCAL &&
            !isStateChanged
        ) {

            Log.d("STATE_MACHINE", "⭐4 MATCHED: Already LOCAL + Holiday (no movement)")

            if (!isHolidayDialogShowing) {
                isHolidayDialogShowing = true
                showWelcomeBackDialog(actualCountry, false)
            }
            return true
        }

        // ⭐ 5. Skip
        if (!isStateChanged) {
            Log.d("STATE_MACHINE", "Skip - no change (prev=$prevState current=$currentState)")
        } else {
            Log.d("STATE_MACHINE", "⭐5 Fallthrough: prev=$prevState current=$currentState profile=$profileStatus trigger=$trigger")
        }
        return true
    }

    fun stopLocationUpdates() {
        isLocationActive = false   // 🔴 MOST IMPORTANT LINE

        locationCallback?.let {
            fusedLocationProviderClient.removeLocationUpdates(it)
            locationCallback = null
        }

        stopPeriodicIpFetch()

        Log.d("COUNTRY", "All location updates stopped")
    }

    fun isRestrictedWorker(): Boolean {
        val nationality = activity.getIntDataFromPreferences(Constants.PREFERENCE_KEY_NATIONALITY)

        return nationality == 198 ||   // Thai
                nationality == 18    // Bangladesh
    }

    fun resetHolidayDialogFlags() {
        isHolidayDialogShowing = false
        activity.putBooleanDataInPreferences(KEY_HAS_SHOWN_GO_HOLIDAY, false)
        activity.putBooleanDataInPreferences(KEY_HAS_SHOWN_WELCOME_BACK_LOCAL, false)
        activity.putBooleanDataInPreferences(KEY_HAS_SHOWN_WELCOME_BACK_OVERSEAS, false)
    }

    fun showWelcomeBackDialog(country: String, isOverseas: Boolean) {
        BaseActivity.countryName = when (country) {
            "HK" -> "Hong Kong"
            "MO" -> "Macau"
            else -> country // or map properly
        }
        val  dialog = AppCompatDialog(activity, android.R.style.Theme_Black_NoTitleBar_Fullscreen).apply {
            requestWindowFeature(Window.FEATURE_ACTION_BAR_OVERLAY)
            setCancelable(false)
            setCanceledOnTouchOutside(false)
            setContentView(R.layout.dialog_holiday_mode)
        }
        val headerTextView = dialog.findViewById<TextView>(R.id.header_title)
        val titleTextView = dialog.findViewById<TextView>(R.id.tvTitle)
        val holidayTextView = dialog.findViewById<TextView>(R.id.txtHoliday)
        val holidayImgView = dialog.findViewById<ImageView>(R.id.ivAlmostThere)
        val relocatedTextView = dialog.findViewById<TextView>(R.id.txtRelocated)
        val progressDialog = dialog.findViewById<CircularProgressIndicator>(R.id.progressIndicator)

        headerTextView?.visibility = View.VISIBLE

        if(isOverseas) {
            titleTextView?.text = activity.getString(R.string.overseas_to_local_title, BaseActivity.countryName)
            headerTextView?.text = activity.getString(R.string.welcome_to, BaseActivity.countryName)
            activity.putBooleanDataInPreferences(KEY_HAS_SET_ORIGIN, false)
        }
        else{
            headerTextView?.text = activity.getString(R.string.welcome_to, BaseActivity.countryName)
            titleTextView?.apply {
                text = activity.getString(
                    R.string.welcome_back_to_your_account_is_reactivated_and_you_can_now_access_all_features,
                    BaseActivity.countryName
                )
                layoutParams = (titleTextView.layoutParams as ConstraintLayout.LayoutParams).apply {
                    topMargin = activity.resources.getDimension(R.dimen._22sdp).toInt()
                }
                typeface = ResourcesCompat.getFont(activity, R.font.mabry_pro)
            }
            titleTextView?.text = activity.getString(
                R.string.welcome_back_to_your_account_is_reactivated_and_you_can_now_access_all_features,
                BaseActivity.countryName
            )
        }
        holidayTextView?.apply {
            text = activity.getString(R.string.next)
            setTextColor(activity.getColor(R.color.white))
            setTextSize(TypedValue.COMPLEX_UNIT_PX, activity.resources.getDimension(R.dimen._16sdp))
            setBackgroundResource(R.drawable.drawable_button_bg)
            layoutParams = (layoutParams as ConstraintLayout.LayoutParams).apply {
                bottomMargin = activity.resources.getDimension(R.dimen._35sdp).toInt()
            }
            setOnClickListener {
                isHolidayDialogShowing = false
                if(isOverseas){
                    activity.switchActivity(Intent(activity, SocialLoginActivity::class.java).putExtra(Constants.INTENT_KEY_DATA_FIVE, true).putExtra(Constants.INTENT_KEY_DATA_TWO, "mobile_update"))
                }else{
                    setHolidayMode(
                        false,
                        country,
                        headerTextView,
                        titleTextView,
                        holidayTextView,
                        holidayImgView,
                        relocatedTextView,
                        progressDialog
                    )
                }
            }
        }
        relocatedTextView?.visibility = View.GONE
        if (!activity.isFinishing && !activity.isDestroyed) dialog.show()

    }

    fun showMoveToOverseasDialog() {
        val originalCountryCode = activity.getStringDataFromPreferences("ORIGINAL_COUNTRY")

        BaseActivity.countryName = when (originalCountryCode) {
            "HK" -> "Hong Kong"
            "MO" -> "Macau"
            else -> originalCountryCode
        }
        val  dialog = AppCompatDialog(activity, android.R.style.Theme_Black_NoTitleBar_Fullscreen).apply {
            requestWindowFeature(Window.FEATURE_ACTION_BAR_OVERLAY)
            setCancelable(false)
            setCanceledOnTouchOutside(false)
            setContentView(R.layout.dialog_holiday_mode)
        }

        val titleTextView = dialog.findViewById<TextView>(R.id.tvTitle)
        val holidayTextView = dialog.findViewById<TextView>(R.id.txtHoliday)

        val relocatedTextView = dialog.findViewById<TextView>(R.id.txtRelocated)

        relocatedTextView?.text = activity.getString(R.string.cancel)
        relocatedTextView?.setOnClickListener {
            dialog.dismiss()
            isHolidayDialogShowing = false
        }
        titleTextView?.apply {
            text = activity.getString(R.string.if_you_are_no_longer_returning_to_1s_you_can_switch_to_an_overseas_profile_you_will_need_to_complete_a_new_application_as_an_overseas_worker_you_will_be_logged_out, BaseActivity.countryName)
            layoutParams = (titleTextView.layoutParams as ConstraintLayout.LayoutParams).apply {
                topMargin = activity.resources.getDimension(R.dimen._22sdp).toInt()
            }
            typeface = ResourcesCompat.getFont(activity, R.font.mabry_pro)
        }


        holidayTextView?.apply {
            text = context.getString(R.string.switch_to_overseas)
            setTextColor(activity.getColor(R.color.white))
            setTextSize(TypedValue.COMPLEX_UNIT_PX, activity.resources.getDimension(R.dimen._16sdp))
            setBackgroundResource(R.drawable.drawable_button_bg)
            setOnClickListener {
                isHolidayDialogShowing = false
                activity.switchActivity(
                    Intent(
                        activity,
                        SignupWorkerActivity::class.java
                    )
                )

            }
        }

        if (!activity.isFinishing && !activity.isDestroyed) dialog.show()

    }

    private fun showRestrictedLocationScreen() {
        val dialog = AppCompatDialog(activity, android.R.style.Theme_Black_NoTitleBar_Fullscreen).apply {
            requestWindowFeature(Window.FEATURE_ACTION_BAR_OVERLAY)
            setCancelable(false)
            setCanceledOnTouchOutside(false)
            setContentView(R.layout.dialog_holiday_mode)
        }
        val headerTitleTextView = dialog.findViewById<TextView>(R.id.header_title)
        headerTitleTextView?.visibility = View.VISIBLE
        headerTitleTextView?.text =
            activity.getString(R.string.maidmatch_is_only_available_in_hong_kong_macau)
        headerTitleTextView?.apply {
            layoutParams = (headerTitleTextView.layoutParams as ConstraintLayout.LayoutParams).apply {
                leftMargin = activity.resources.getDimension(R.dimen._20sdp).toInt()
                rightMargin = activity.resources.getDimension(R.dimen._20sdp).toInt()
            }
        }
        val titleTextView = dialog.findViewById<TextView>(R.id.tvTitle)
        val holidayTextView = dialog.findViewById<TextView>(R.id.txtHoliday)
        val relocatedTextView = dialog.findViewById<TextView>(R.id.txtRelocated)
        relocatedTextView?.visibility = View.GONE

        titleTextView?.text = activity.getString(R.string.if_you_need_assistance_please_contact_your_agency)
        holidayTextView?.apply {
            text = context.getString(R.string.back)
            setTextColor(activity.getColor(R.color.white))
            setTextSize(TypedValue.COMPLEX_UNIT_PX, activity.resources.getDimension(R.dimen._16sdp))
            setBackgroundResource(R.drawable.drawable_button_bg)
            layoutParams = (layoutParams as ConstraintLayout.LayoutParams).apply {
                bottomMargin = activity.resources.getDimension(R.dimen._35sdp).toInt()
            }
            setOnClickListener {
                dialog.dismiss()
                clearUserSession(activity)
                clearLocationState()
                isHolidayDialogShowing = false
                activity.startActivity(Intent(activity, SignupWorkerActivity::class.java))
                activity.startAct(activity)
            }
        }
        if (!activity.isFinishing && !activity.isDestroyed) dialog.show()
    }

    fun showLocalToOverseasHolidayDialog(country: String, nextIntent: Intent? = null) {
        // 🚫 Avoid reprocessing
        val dialog = AppCompatDialog(activity, android.R.style.Theme_Black_NoTitleBar_Fullscreen).apply {
            requestWindowFeature(Window.FEATURE_ACTION_BAR_OVERLAY)
            setCancelable(false)
            setCanceledOnTouchOutside(false)
            setContentView(R.layout.dialog_holiday_mode)
        }
        val headerTitleTextView = dialog.findViewById<TextView>(R.id.header_title)
        val titleTextView = dialog.findViewById<TextView>(R.id.tvTitle)
        val holidayTextView = dialog.findViewById<TextView>(R.id.txtHoliday)
        val holidayImgView = dialog.findViewById<ImageView>(R.id.ivAlmostThere)
        val relocatedTextView = dialog.findViewById<TextView>(R.id.txtRelocated)
        val progressDialog = dialog.findViewById<CircularProgressIndicator>(R.id.progressIndicator)
        holidayTextView?.setOnClickListener {
            when {
                holidayTextView.text.toString() == "OK" -> {
                    isHolidayDialogShowing = false
                    if (nextIntent != null) {
                        activity.startActivity(nextIntent)
                    } else {
                        activity.startActivity(
                            Intent(activity, HomeActivity::class.java).putExtra(
                                Constants.INTENT_KEY_DATA_SEVEN,
                                true
                            )
                        )
                    }
                    activity.startAct(activity)
                }

                holidayTextView.text.toString() == activity.getString(R.string.update_my_status) -> {
                    clearUserSession(activity)
                    clearLocationState()

                    activity.startActivity(
                        Intent(
                            activity,
                            SignupWorkerActivity::class.java
                        )
                    )
                    activity.startAct(activity)

                }
                else -> {
                    isHolidayDialogShowing = false
                    isHolidayApiInProgress = false
                    setHolidayMode(
                        true,
                        country,
                        headerTitleTextView,
                        titleTextView,
                        holidayTextView,
                        holidayImgView,
                        relocatedTextView,
                        progressDialog
                    )
                }
            }

        }
        relocatedTextView?.setOnClickListener {
            isHolidayDialogShowing = false

            isHolidayApiInProgress = false
            if (relocatedTextView.text.toString() == activity.getString(R.string.i_am_still_employed)) {
                setHolidayMode(
                    true,
                    country,
                    headerTitleTextView,
                    titleTextView,
                    holidayTextView,
                    holidayImgView,
                    relocatedTextView,
                    progressDialog
                )
            } else {

                headerTitleTextView?.visibility = View.VISIBLE
                headerTitleTextView?.text = activity.getString(R.string.change_location)
                val size = activity.resources.getDimensionPixelSize(R.dimen._120sdp)

                holidayImgView?.layoutParams?.width = size
                holidayImgView?.layoutParams?.height = 0
                holidayImgView?.requestLayout()

                holidayImgView?.scaleType = ImageView.ScaleType.FIT_CENTER
                holidayImgView?.setImageResource(R.drawable.ic_current_location)
                titleTextView?.text = activity.getString(R.string.relocation_confirm_text, BaseActivity.countryName)
                holidayTextView?.apply {
                    text = activity.getString(R.string.update_my_status)
                }
                relocatedTextView.apply {
                    text = activity.getString(R.string.i_am_still_employed)
                    visibility = View.VISIBLE
                }
            }
        }

        if (!activity.isFinishing && !activity.isDestroyed) dialog.show()
    }

    private fun setHolidayMode(
        isHoliday: Boolean,
        countryCode: String?,
        headerTitleTxtView: TextView?,
        textView: TextView?,
        holidayTextView: TextView?,
        holidayImgView: ImageView?,
        relocationTextView: TextView?,
        progressLoader: ProgressBar?) {
        val requestBuilder = RequestBuilder().apply {
            country_code_name = countryCode
        }
        activity.model.setOrResetHolidayMode(isHoliday, activity, requestBuilder).observe(activity) {
            when (it.internalStatus) {
                InternalStatus.LOADING -> progressLoader!!.visibility = View.VISIBLE

                InternalStatus.SUCCESS -> {
                    progressLoader!!.visibility = View.GONE

                    it.data?.let { response ->
                        if (response.status != true) {
                            // Server rejected the change (e.g. "Holiday mode is not available for
                            // Hong Kong and Macau workers") — surface the message instead of
                            // silently proceeding as if it succeeded.
                            isHolidayApiInProgress = false
                            activity.onInfo(response.message)
                            return@let
                        }
                        response.dataObject?.status?.let { status ->
                            activity.putIntDataInPreferences(PREFERENCE_KEY_PROFILE_STATUS, status)
                        }
                        if (isHoliday) {
                            // Fallback: ensure status 12 even if server didn't return it
                            if (response.dataObject?.status == null) {
                                activity.putIntDataInPreferences(PREFERENCE_KEY_PROFILE_STATUS, 12)
                            }
                            textView?.apply {
                                text = activity.getString(R.string.holiday_info_text)
                                typeface = ResourcesCompat.getFont(context, R.font.mabry_pro)
                            }
                            headerTitleTxtView?.visibility = View.GONE
                            holidayImgView?.apply {
                                setImageResource(R.drawable.ic_no_upcoming_interview)

                                layoutParams = layoutParams.apply {
                                    width = ViewGroup.LayoutParams.WRAP_CONTENT
                                    height = 0
                                }

                                scaleType = ImageView.ScaleType.FIT_CENTER
                            }

                            holidayTextView?.apply {
                                layoutParams = (layoutParams as ConstraintLayout.LayoutParams).apply {
                                    bottomMargin = activity.resources.getDimension(R.dimen._35sdp).toInt()
                                }
                                text = activity.getString(R.string.ok)
                                setTextColor(activity.getColor(R.color.white))
                                setBackgroundResource(R.drawable.drawable_button_bg)
                            }
                            relocationTextView?.visibility = View.GONE
                        }else{
                            // Fallback: clear holiday status even if server didn't return new status
                            if (response.dataObject?.status == null) {
                                activity.putIntDataInPreferences(PREFERENCE_KEY_PROFILE_STATUS, 3)
                            }
                            isHolidayDialogShowing = false
                            isHolidayApiInProgress = false
                            activity.startActivity(Intent(activity, HomeActivity::class.java)
                                .putExtra(Constants.INTENT_KEY_DATA_SEVEN, true))
                            activity.startAct(activity)
                        }
                    }
                }

                InternalStatus.ERROR -> {
                    activity.enableLoadingBar(false)
                    isHolidayApiInProgress = false
                }

                InternalStatus.IDLE -> Unit
            }
        }

    }

    fun isEligible(): Boolean {
        val workerStatusId = activity.getIntDataFromPreferences(Constants.PREFERENCE_WORKER_STATUS_ID)
        val loginStep = activity.getIntDataFromPreferences(Constants.PREFERENCE_KEY_LOGIN_STEP)

        return  (workerStatusId == 3 || workerStatusId == 8 || workerStatusId==12) && loginStep == 7
    }

    fun redirectSignUp(countryCode: String?) {

        if (countryCode.isNullOrBlank()) return

        val lastCountry = activity.getStringDataFromPreferences(KEY_LAST_REDIRECTED_COUNTRY)

        // ✅ Skip if same country
        if (countryCode == lastCountry) {
            Log.d(TAG, "redirectSignUp skipped (same country)")
            return
        }

        Log.d(TAG, "redirectSignUp triggered → $countryCode")

        // ✅ Save new country
        activity.putStringDataInPreferences(KEY_LAST_REDIRECTED_COUNTRY, countryCode)

        val isdCode = activity.getISDCodeFromCountryCode(countryCode)

        activity.putStringDataInPreferences(Constants.GPS_COUNTRY_ISD_CODE, isdCode)
        activity.putStringDataInPreferences(Constants.GPS_COUNTRY_CODE, countryCode)

        val outer = activity

        if (outer.isFinishing || outer.isDestroyed) return

        outer.runOnUiThread {

            Log.d("REDIRECT_OPT", "Updating UI → $countryCode")

            val isdCode = activity.getISDCodeFromCountryCode(countryCode)

            activity.putStringDataInPreferences(Constants.GPS_COUNTRY_ISD_CODE, isdCode)
            activity.putStringDataInPreferences(Constants.GPS_COUNTRY_CODE, countryCode)

            when (outer) {

                is SignupWorkerActivity -> {
                    if (outer.currentCountry != countryCode) {
                        outer.currentCountry = countryCode
                        outer.loadSignUpView()
                    }
                }

                is SignupEmployerActivity -> {
                    if (outer.currentCountry != countryCode) {
                        outer.currentCountry = countryCode
                        outer.loadSignupView()
                    }
                }

                is HomeActivity -> {
                    outer.chatCount()
                }
            }
        }
    }

    fun clearLocationState() {
        activity.putStringDataInPreferences(KEY_LAST_LOCATION_STATE, "")
        activity.putStringDataInPreferences(KEY_ORIGINAL_LOCATION_STATE, "")
        activity.putStringDataInPreferences("LAST_COUNTRY", "")
        activity.putStringDataInPreferences("ACTUAL_COUNTRY", "")
        // Also drop the resolved GPS country so a stale value can't drive the next login's holiday
        // decision (the login path reads GPS_COUNTRY_CODE directly).
        activity.putStringDataInPreferences(Constants.GPS_COUNTRY_CODE, "")
        activity.putStringDataInPreferences(Constants.GPS_COUNTRY_ISD_CODE, "")
        activity.putStringDataInPreferences(KEY_LAST_REDIRECTED_COUNTRY, "")
        isHolidayDialogShowing = false
        isHolidayApiInProgress = false
    }

    fun updateHolidayModeSilently(isHoliday: Boolean, countryCode: String?) {

        if (isHolidayApiInProgress) return
        isHolidayApiInProgress = true

        val requestBuilder = RequestBuilder().apply {
            country_code_name = countryCode
        }
        activity.model.setOrResetHolidayMode(isHoliday, activity, requestBuilder)
            .observe(activity) {

                if (it.internalStatus == InternalStatus.SUCCESS) {

                    isHolidayApiInProgress = false

                    it.data?.dataObject?.status?.let { status ->
                        activity.putIntDataInPreferences(PREFERENCE_KEY_PROFILE_STATUS, status)

                        Log.d("STATE_MACHINE", "Holiday updated → $status")
                        Handler(Looper.getMainLooper()).post {
                            evaluateHolidayState(HolidayTrigger.PROFILE_UPDATE)
                        }

                    }
                }
            }
    }

    /** Location-permission result branch lifted from BaseActivity.onRequestPermissionsResult. */
    fun handleLocationPermissionResult(grantResults: IntArray) {
        if (grantResults.isNotEmpty() && grantResults[0] == PackageManager.PERMISSION_GRANTED) {
            // Permission granted, now check GPS
            if (isLocationServicesEnabled(activity)) {
                stopPeriodicIpFetch()
                startTrackingUserLocation()
            } else {
                startPeriodicIpFetch(5000)
            }
        } else {
            showEnableLocationDialog()
        }
    }

    /** requestCode==1001 branch lifted from BaseActivity.onActivityResult. */
    fun onLocationSettingsResult() {
        if (isLocationServicesEnabled(activity)) {
            stopPeriodicIpFetch()
            startTrackingUserLocation()
        } else {
            startPeriodicIpFetch(5000)
        }
    }

    private fun showEnableLocationDialog() {
        if (activity.isFinishing || activity.isDestroyed) return
        hasShownPermissionDialog = true
        activity.yesNoOnInfo(
            activity.getString(R.string.location_is_turned_off),
            activity.getString(R.string.to_continue_please_turn_on_the_location_permission_from_settings),
            activity.getString(R.string.cancel),
            activity.getString(R.string.open_settings),
            activity,
            activity.requestLocationPermissionCodeSettings
        )
    }

    fun requestLocationPermission() {
        val fine = Manifest.permission.ACCESS_FINE_LOCATION
        val coarse = Manifest.permission.ACCESS_COARSE_LOCATION

        if (ActivityCompat.checkSelfPermission(activity, fine) != PackageManager.PERMISSION_GRANTED &&
            ActivityCompat.checkSelfPermission(activity, coarse) != PackageManager.PERMISSION_GRANTED
        ) {
            // Show rationale if needed
            if (ActivityCompat.shouldShowRequestPermissionRationale(activity, fine)) {

                ActivityCompat.requestPermissions(
                    activity,
                    arrayOf(Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.ACCESS_COARSE_LOCATION),
                    activity.locationPermissionRequestCode
                )

            } else {
                // Directly request
                ActivityCompat.requestPermissions(activity, arrayOf(fine, coarse), activity.locationPermissionRequestCode)
            }
        }
    }

    fun isLocationServicesEnabled(context: Context): Boolean {
        val locationManager = context.getSystemService(Context.LOCATION_SERVICE) as LocationManager
        return locationManager.isProviderEnabled(LocationManager.GPS_PROVIDER) ||
                locationManager.isProviderEnabled(LocationManager.NETWORK_PROVIDER)
    }
}
