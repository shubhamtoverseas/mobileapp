package ai.maidmatch.ui.worker.activities
import dagger.hilt.android.AndroidEntryPoint
import ai.maidmatch.utils.setBackgroundRes

import ai.maidmatch.R
import ai.maidmatch.api.request.AdvanceFilter
import ai.maidmatch.api.request.DecodeProfileRequest
import ai.maidmatch.api.request.FindJobFilterRequest
import ai.maidmatch.api.request.RequestBuilder
import ai.maidmatch.api.response.InternalStatus
import ai.maidmatch.base.BaseActivity
import ai.maidmatch.databinding.ActivityHomeBinding
import ai.maidmatch.enums.NotificationType
import ai.maidmatch.models.MyExtraData
import ai.maidmatch.models.RolesResponse
import ai.maidmatch.models.UserModel
import ai.maidmatch.models.WorkerStatusInfo
import ai.maidmatch.`object`.ChatPushEvents
import ai.maidmatch.`object`.Constants
import ai.maidmatch.`object`.Constants.KEY_HAS_SHOWN_GO_HOLIDAY
import ai.maidmatch.`object`.Constants.KEY_HAS_SHOWN_WELCOME_BACK_LOCAL
import ai.maidmatch.`object`.Constants.KEY_HAS_SHOWN_WELCOME_BACK_OVERSEAS
import ai.maidmatch.`object`.Constants.PREFERENCE_WORKER_POPUP_SHOWN
import ai.maidmatch.`object`.IntentSerializationHelper.serializedExtra
import ai.maidmatch.`object`.IntentSerializationHelper.withSerialized
import ai.maidmatch.`object`.TAG
import ai.maidmatch.ui.employer.activities.CustomerFeedbackRateMeActivity
import ai.maidmatch.ui.employer.fragments.ChatListFragment
import ai.maidmatch.ui.main.activities.EditMobileActivity
import ai.maidmatch.ui.worker.fragments.FindJobFragment
import ai.maidmatch.ui.worker.fragments.HomeFragment
import ai.maidmatch.ui.worker.fragments.InterviewTabFragment
import ai.maidmatch.ui.worker.fragments.MyJobFragment
import ai.maidmatch.ui.worker.profile.MyProfileFragment
import ai.maidmatch.ui.worker.fragments.SuggestedFragment
import ai.maidmatch.utils.Utils
import ai.maidmatch.utils.observeResource
import ai.maidmatch.viewmodel.ApiViewModel
import ai.maidmatch.viewmodel.UserViewModel
import android.annotation.SuppressLint
import android.content.Intent
import android.graphics.Bitmap
import android.net.Uri
import android.os.Bundle
import android.util.Log
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import androidx.activity.OnBackPressedCallback
import androidx.activity.result.contract.ActivityResultContracts
import androidx.annotation.DimenRes
import androidx.core.content.ContextCompat
import androidx.core.view.get
import androidx.core.view.isVisible
import androidx.core.view.size
import androidx.core.view.updateLayoutParams
import androidx.databinding.DataBindingUtil
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import com.facebook.login.LoginManager
import com.google.android.material.bottomnavigation.BottomNavigationItemView
import com.google.android.material.bottomnavigation.BottomNavigationMenuView
import com.google.firebase.messaging.FirebaseMessaging
import kotlinx.coroutines.launch
import okhttp3.MediaType.Companion.toMediaTypeOrNull
import okhttp3.RequestBody.Companion.asRequestBody
import org.json.JSONObject
import java.io.File


@AndroidEntryPoint
class HomeActivity : BaseActivity(){

    lateinit var binding: ActivityHomeBinding

    var filterChipList: ArrayList<RolesResponse> = arrayListOf()

    lateinit var userModel: UserViewModel
    lateinit var viewModel: ApiViewModel
    private var imageBitmap: Bitmap? = null
    lateinit var file: File
    private var needToUploadImage: Boolean = true
    private var fromSignup: Boolean = false
    private var imageKey = ""
    private var isAlreadyLoaded = false
    var key = ""
    var path = ""
    internal val workerPopupQueue: ArrayDeque<Int> = ArrayDeque()

    var findJobFilter = FindJobFilterRequest()
    internal var workerStatus = WorkerStatusInfo()

    private lateinit var interviewCount: TextView
    var openDialog = ""
    private var invitedCount: Int = 0
    companion object{
        var isNotPhotoUpload = false
    }
    internal var jobID =0
    internal var interviewTab = 0
    private var fromInterview: Boolean = false
    private var isProfile: Boolean = false
    private var isMyJobs:Boolean = false
    private var isHome: Boolean = false
    internal var pendingPopupState: String = ""
    internal var isWorkerPopupShowing = false
    internal var workerPopupHandledThisSession = false
    internal var suppressWorkerStatusPopup = false
    internal var workerPopupIsBlocking = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = DataBindingUtil.setContentView(this, R.layout.activity_home)
        bundle = intent.extras

        observeChatPushEvents()
        init()

    }

    private fun observeChatPushEvents() {
        lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.STARTED) {
                ChatPushEvents.chatCountUpdated.collect {
                    chatCount()   // refresh badge safely
                }
            }
        }
    }
    override fun onNewIntent(intent: Intent?) {
        super.onNewIntent(intent)
        setIntent(intent) // VERY IMPORTANT
        if (bundle != null) {
            handleNotification(bundle!!)
        }
        // Handle the new intent if the activity is already running
        intent?.let { handleAppLink(it) }
    }


    private val onBackPressedCallback = object : OnBackPressedCallback(true) {
        override fun handleOnBackPressed() {

           finish()

        }
    }
    internal fun setUpToolbar(title: String) {
        binding.toolbarLayout.toolbarTitle.text = title
        binding.clickListener = this
    }


    @SuppressLint("RestrictedApi")
    private fun init() {
        userModel = ViewModelProvider(this)[UserViewModel::class.java]
        observeLoaderAndError(userModel)
        viewModel = ViewModelProvider(this)[ApiViewModel::class.java]
        observeLoaderAndError(viewModel)
        observeViewModel()
        isSignupScreen = true
        println("holiday mode>>> "+getStringDataFromPreferences(Constants.PREFERENCE_WORKER_STATUS))
        putIntDataInPreferences(Constants.PREFERENCE_KEY_LOGIN_STEP, 7)
        putBooleanDataInPreferences(Constants.PREFERENCE_KEY_IS_LOGGED_IN, true)
        if (intent.hasExtra(Constants.INTENT_KEY_DATA)) {
            fromSignup = intent.getBooleanExtra(Constants.INTENT_KEY_DATA, false)
            putBooleanDataInPreferences(Constants.PREFERENCE_KEY_FROM_SIGNUP, fromSignup)
        }
        if (intent.hasExtra(Constants.INTENT_KEY_DATA_SIX)) {
            fromInterview = intent.getBooleanExtra(Constants.INTENT_KEY_DATA_SIX, false)
        }
        if (intent.hasExtra(Constants.INTENT_KEY_DATA_TWO)) {
            isHome = intent.getBooleanExtra(Constants.INTENT_KEY_DATA_TWO, false)
        }
        if (intent.hasExtra(Constants.INTENT_KEY_DATA_SEVEN)) {
            isProfile = intent.getBooleanExtra(Constants.INTENT_KEY_DATA_SEVEN, false)
        }
        if (intent.hasExtra(Constants.INTENT_KEY_SUPPRESS_WORKER_POPUP)) {
            suppressWorkerStatusPopup =
                intent.getBooleanExtra(Constants.INTENT_KEY_SUPPRESS_WORKER_POPUP, false)
        }
        if (intent.hasExtra(Constants.INTENT_KEY_DATA_EIGHT)) {
            isMyJobs = intent.getBooleanExtra(Constants.INTENT_KEY_DATA_EIGHT, false)
        }
        if(intent.hasExtra(Constants.INTENT_KEY_DATA_NINE)){
            jobID = intent.getIntExtra(Constants.INTENT_KEY_DATA_NINE, 0)
            interviewTab =0
            loadJobs(jobID)
        }
        if(intent.hasExtra(Constants.INTENT_KEY_DATA_TEN)){
            interviewTab = intent.getIntExtra(Constants.INTENT_KEY_DATA_TEN, 0)
            loadInterviews(0)
        }

        findJobFilter.advanceFilter = AdvanceFilter()
        binding.bottomNavigation.itemIconTintList = null
        statusBarColor(R.color.white)
        val bottomNavigationMenuView: BottomNavigationMenuView =
            binding.bottomNavigation.getChildAt(0) as BottomNavigationMenuView
        val menuViewInterView: View = if(!isLocalWorker()) {
            bottomNavigationMenuView.getChildAt(3)
        } else {
            bottomNavigationMenuView.getChildAt(4)
        }

        val itemViewInterview = menuViewInterView as BottomNavigationItemView

        val badgeInterview: View = LayoutInflater.from(this).inflate(R.layout.badge_layout, itemViewInterview, true)

        interviewCount = badgeInterview.findViewById(R.id.txtCount)
        // Show or hide "find jobs" navigation item depending on worker type
        binding.bottomNavigation.menu.findItem(R.id.navigation_find_jobs)?.isVisible = isLocalWorker()

        uploadFcmToken()
        setBottomNavigation()
        resetHolidayDialogFlags()
        // Only reset worker popup state on fresh signup, not on every activity recreation
        if (fromSignup) {
            putStringDataInPreferences(PREFERENCE_WORKER_POPUP_SHOWN, "")
        }
        isWorkerPopupShowing = false
        pendingPopupState = ""
        workerPopupHandledThisSession = false
        handleAppLink(intent)
        onBackPressedDispatcher.addCallback(this,onBackPressedCallback)
        getWorkerStatus(false)
        if(getBooleanDataFromPreferences(Constants.AUTO_LOCATE)){
            startTrackingUserLocation()
        }
    }

    private fun checkMobileNumberForOverseas() {
        //      // Log.e(TAG, "profile status pre departure>>"+isPreDeparture)
        viewModel.getOverseasDetails(this@HomeActivity,false)
            .observe(this) {
                when (it.internalStatus) {
                    InternalStatus.LOADING -> {
                     //   enableLoadingBar(true)
                    }
                    InternalStatus.SUCCESS -> {
                        //enableLoadingBar(false)
                        if (it.data?.status != null) {
                            if (it.data.status!!) {
                                if (it.data.dataObject!=null) {
                                    try{
                                        val overseasObj = it.data.dataObject!!
                                        if(overseasObj.updateMobile==1) {
                                            navigateToEditMobile()
                                        }

                                    }catch(ex:Exception){
                                       Log.e("bala indo ",ex.toString())
                                    }
                                }

                            } else {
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

                    InternalStatus.ERROR -> {
                        enableLoadingBar(false)
                        Log.e(TAG, "load overseas error"+it.exception)
                        processError(it.errorMessage, it.exception, it.statusCode)
                    }

                    InternalStatus.IDLE -> {
    // no-op
                    }
                }
            }
    }
    private fun navigateToEditMobile() {
        val numberPart: String
        val mobileNumber = getStringDataFromPreferences(Constants.PREFERENCE_KEY_USER_MOBILE)
        // Example stored format: "+62 null" or "+62 987654321"
        val parts = mobileNumber.split(" ")
        numberPart = parts.getOrNull(1) ?: ""
// If mobile number is empty, "null", or only country code -> go to EditMobileActivity
        if (numberPart.isEmpty() || numberPart.equals("null", ignoreCase = true)) {
            val intent = Intent(this, EditMobileActivity::class.java).apply {
                putExtra(Constants.INTENT_KEY_DATA, Constants.OVERSEAS)
            }
            resultLauncher.launch(intent)
            startAct(this)
            return
        }
    }
     internal fun loadProfileFragment() {
        isAlreadyLoaded = false
        showSuggested()
        getReplaceFragment(
            R.id.frame_container,
            MyProfileFragment(),
            getString(R.string.profile)
        )
        setUpToolbar(getString(R.string.profile))
        binding.toolbarLayout.txtCount.visibility = View.GONE
        binding.toolbarLayout.chatIconContainer.visibility = View.GONE
        binding.toolbarLayout.imvRight.visibility = View.GONE
        putIntDataInPreferences(Constants.INTENT_KEY_DATA_THREE,R.id.navigation_profile)
    }

    private fun observeViewModel() {
        viewModel.uploadImageOnAmazonObserver.observe(this) { resource ->
            if (resource.code == Constants.SUCCESS) {
                needToUploadImage = false
                if (key.isNotEmpty()) {
                    if (Utils.isNetworkAvailableWithoutMessage(this) && path.isNotEmpty()) {
                        apiMediaUpload(path)
                    }
                }
            } else {
                if (resource.code == Constants.UNAUTHORIZED) {
                    suspendOnInfo(
                        resources.getString(R.string.app_name_display),
                        resource.message
                    )
                } else {
                    onInfo(resource.message)
                }
            }
        }
    }

    internal fun setProfileData(overseasUserApproved: Int?) {
        if (getIntDataFromPreferences(Constants.PREFERENCE_KEY_USER_IS_OVERSEAS) == 2) {
            if (overseasUserApproved == 0) {
                binding.viewTop.visibility = View.GONE
                binding.bottomNavigation.visibility = View.GONE
                putBooleanDataInPreferences(
                    Constants.PREFERENCE_KEY_USER_IS_OVERSEAS_APPROVE_SPOTLIGHT,
                    true
                )
            } else if (overseasUserApproved == 1) {
                binding.viewTop.visibility = View.VISIBLE
                binding.bottomNavigation.visibility = View.VISIBLE
                if (getBooleanDataFromPreferences(Constants.PREFERENCE_KEY_USER_IS_OVERSEAS_APPROVE_SPOTLIGHT)) {
                    showSpotLight(5)
                }
            }
        }
    }

    override fun onClick(view: View?) {
        when (view?.id) {
            R.id.imvOverseasSuggested -> {
                showSpotLight(3)
            }
            R.id.imvProfile -> {
                showSpotLight(2)
            }
            R.id.rlMain -> {
                if(binding.spotLightView.llProfile.isVisible){
                    showSpotLight(2)
                }else if(binding.spotLightView.llThree.isVisible){
                    showSpotLight(3)
                }else if(binding.spotLightView.llFour.isVisible){
                    showSpotLight(6)
                }else if(binding.spotLightView.llFirst.isVisible){
                    showSpotLight(5)
                }else   if(binding.spotLightView.llOverseasSuggested.isVisible){
                    showSpotLight(3)
                }
            }
            R.id.imvQuestion -> {
                openWebView(Constants.FRQ_ASK_QUE)
            }
            R.id.imvThree -> {
                showSpotLight(3)
            }
            R.id.imvFour -> {
                showSpotLight(6)
            }
            R.id.imvFirst -> {
                showSpotLight(5)
            }

            R.id.rlHome -> {
                loadHomeScreen()
            }

            R.id.imvFilter -> {
                resultLauncher.launch(
                    Intent(
                        this@HomeActivity,
                        AdvancedFilterActivity::class.java
                    ).withSerialized(Constants.INTENT_KEY_DATA, findJobFilter)
                )
                startAct(this@HomeActivity)
            }
            R.id.imvChat -> {
                binding.toolbarLayout.ivHome.setImageDrawable(ContextCompat.getDrawable(this, R.drawable.ic_home_grey))

                isAlreadyLoaded = false
                putIntDataInPreferences(Constants.KEY_NOTIFICATION_CHAT,0)
                unSelectBottomNavigation()
                showChatTabs()
                getReplaceFragment(
                    R.id.frame_container,
                    ChatListFragment(),
                    getString(R.string.chat)
                )
                setUpToolbar(getString(R.string.chat))
            }
        }
    }
    fun showBackOnToolbar(show: Boolean) {
        if (show) {
            binding.toolbarLayout.ivHome.setImageResource(R.drawable.ic_back_left)
        } else {
            binding.toolbarLayout.ivHome.setImageResource(R.drawable.ic_home)
        }
    }
     internal fun loadHomeScreen(){
         isAlreadyLoaded = false
         unSelectBottomNavigation()

         binding.toolbarLayout.imvFilter.visibility = View.GONE
        binding.toolbarLayout.tvRight.visibility = View.GONE
        binding.toolbarLayout.imvRight.visibility = View.GONE
        binding.toolbarLayout.txtCount.visibility = View.GONE
        binding.toolbarLayout.chatIconContainer.visibility = View.VISIBLE
        chatCount()
        binding.toolbarLayout.ivHome.setImageDrawable(ContextCompat.getDrawable(this, R.drawable.ic_home))

        getReplaceFragment(
            R.id.frame_container,
            HomeFragment(),
            getString(R.string.home)
        )
        setUpToolbar(getString(R.string.home))
         unSelectBottomNavigation()
    }
    internal fun unSelectBottomNavigation() {
        val menu = binding.bottomNavigation.menu
        menu.setGroupCheckable(0, false, true)
        (0 until menu.size).forEach { index ->
            menu[index].isChecked = false
        }

    }

    internal fun selectBottomNavigation() {
        binding.bottomNavigation.menu.setGroupCheckable(0, true, true)
    }

    private fun setBottomNavigation() {

        binding.bottomNavigation.setOnItemSelectedListener {
            binding.toolbarLayout.ivHome.setImageDrawable(ContextCompat.getDrawable(this, R.drawable.ic_home_grey))
            // Tabs must switch even offline — fragments fall back to their Room cache (AN-15).
            when (it.itemId) {
                    R.id.navigation_profile -> { loadProfileFragment() }
                    R.id.navigation_suggested -> {
                        binding.toolbarLayout.tvRight.visibility = View.GONE
                        isAlreadyLoaded = false
                        showSuggested()
                        getReplaceFragment(
                            R.id.frame_container,
                            SuggestedFragment(),
                            getString(R.string.suggested)
                        )
                        setUpToolbar(getString(R.string.suggested))
                        if (Utils.isNetworkAvailableWithoutMessage(this)) {
                            getCount()
                        }
                        binding.toolbarLayout.chatIconContainer.visibility = View.GONE

                        binding.toolbarLayout.imvFilter.visibility = View.GONE
                        putIntDataInPreferences(
                            Constants.INTENT_KEY_DATA_THREE,
                            R.id.navigation_suggested
                        )

                    }
                    R.id.navigation_find_jobs -> {
                        loadFindJobs()
                    }
                    R.id.navigation_worker_jobs -> {

                        interviewTab =0
                        loadJobs(0)
                    }
                    R.id.navigation_interviews -> {
                        loadInterviews(0)
                    }
                }
            true
        }
        if(isLocalWorker()) {
            if (getBooleanDataFromPreferences(Constants.PREFERENCE_KEY_FROM_SIGNUP) ||
                Utils.getFirstTimeRun(this) == -1) {
                statusBarColor(R.color.white)
                unSelectBottomNavigation()
                showSpotLight(1)
            }
            else {
                when {
                    fromInterview -> {
                        loadInterviews(0)
                    }
                    isProfile -> binding.bottomNavigation.selectedItemId = R.id.navigation_profile
                    isMyJobs -> binding.bottomNavigation.selectedItemId = R.id.navigation_worker_jobs
                    else ->showSpotLight(4)
                }
            }
        }

        else  {
                when {
                    fromInterview -> {
                            loadInterviews(0)
                    }
                    isProfile -> binding.bottomNavigation.selectedItemId = R.id.navigation_profile
                    isMyJobs -> binding.bottomNavigation.selectedItemId = R.id.navigation_worker_jobs
                    else -> binding.bottomNavigation.selectedItemId = R.id.navigation_profile
                }

        }

        if(isHome){
            unSelectBottomNavigation()
            loadHomeScreen()
        }
        if (bundle != null) {
            handleNotification(bundle!!)
        }
        if(intent.hasExtra(Constants.INTENT_KEY_DATA_THREE)){
            val isChat = intent.getIntExtra(Constants.INTENT_KEY_DATA_THREE, 0)
            if(isChat==1){
                binding.toolbarLayout.ivHome.setImageDrawable(ContextCompat.getDrawable(this, R.drawable.ic_home_grey))
                showChatTabs()
                getReplaceFragment(
                    R.id.frame_container,
                    ChatListFragment(),
                    getString(R.string.chat)
                )
                setUpToolbar(getString(R.string.chat))
                selectBottomNavigation()
                unSelectBottomNavigation()
            }

        }
    }

    private fun loadFindJobs() {
        isAlreadyLoaded = false
        binding.toolbarLayout.tvRight.visibility = View.GONE
        showOtherTabs(true)
        getReplaceFragment(
            R.id.frame_container,
            FindJobFragment(),
            getString(R.string.find_job)
        )
        setUpToolbar(getString(R.string.find_job))
        if (Utils.isNetworkAvailableWithoutMessage(this)) {
            getCount()
        }
        binding.toolbarLayout.txtCount.visibility = View.GONE
        binding.toolbarLayout.chatIconContainer.visibility = View.GONE
        binding.toolbarLayout.imvFilter.visibility = View.VISIBLE
        binding.toolbarLayout.imvFilter.setBackgroundRes(R.drawable.ic_filter)
        putIntDataInPreferences(
            Constants.INTENT_KEY_DATA_THREE,
            R.id.navigation_find_jobs
        )
    }

    internal fun loadJobs(jobId:Int) {
        isAlreadyLoaded = false
        showOtherTabs(false)
        getReplaceFragment(
            R.id.frame_container,
            MyJobFragment().newInstance(interviewTab,jobId),
            getString(R.string.my_job_invited)
        )
        setUpToolbar(getString(R.string.my_jobs))

        binding.toolbarLayout.txtCount.visibility = View.GONE
        binding.toolbarLayout.chatIconContainer.visibility = View.GONE
        binding.toolbarLayout.imvFilter.visibility = View.GONE
        if (Utils.isNetworkAvailableWithoutMessage(this)) {
            getCount()
        }
        putIntDataInPreferences(
            Constants.INTENT_KEY_DATA_THREE,
            R.id.navigation_worker_jobs
        )
        if(getIntDataFromPreferences(Constants.PREFERENCE_WORKER_STATUS_ID)==5
            ||getIntDataFromPreferences(Constants.PREFERENCE_WORKER_STATUS_ID)==6||
            getIntDataFromPreferences(Constants.PREFERENCE_WORKER_STATUS_ID)==7){
          getWorkerStatus(true)
        }
    }

    internal fun loadInterviews(interviewID:Int) {
        if(!isAlreadyLoaded) {
            isAlreadyLoaded = true
            binding.bottomNavigation.selectedItemId = R.id.navigation_interviews
            showOtherTabs(false)
            getReplaceFragment(
                R.id.frame_container,
                InterviewTabFragment().newInstance(interviewTab, interviewID),
                getString(R.string.interviews)
            )
            setUpToolbar(getString(R.string.interviews))
            binding.toolbarLayout.chatIconContainer.visibility = View.GONE
            binding.toolbarLayout.imvFilter.visibility = View.GONE
            interviewTab = 0
            if (Utils.isNetworkAvailableWithoutMessage(this)) {
                getCount()
            }
            putIntDataInPreferences(
                Constants.INTENT_KEY_DATA_THREE,
                R.id.navigation_interviews
            )
            if (getIntDataFromPreferences(Constants.PREFERENCE_WORKER_STATUS_ID) == 5
                || getIntDataFromPreferences(Constants.PREFERENCE_WORKER_STATUS_ID) == 6 ||
                getIntDataFromPreferences(Constants.PREFERENCE_WORKER_STATUS_ID) == 7
            ) {
                getWorkerStatus(true)
            }
        }
    }

/*    private fun openTypeSelection(
        title: String,
        list: java.util.ArrayList<RolesResponse>
    ) {
        if (this::selectTypeDialogBuilder.isInitialized && selectTypeDialog.isShowing) {
            selectTypeDialog.dismiss()
        }
        selectTypeDialogBuilder =
            AlertDialog.Builder(this, R.style.dialog_theme)
        selectTypeDialogBuilder.setCancelable(true)
        selectTypeDialogBuilder.setView(R.layout.dialog_type_select)
        selectTypeDialog = selectTypeDialogBuilder.create()
        selectTypeDialog.window?.setBackgroundDrawable(Color.TRANSPARENT.toDrawable())
        selectTypeDialog.window?.setDimAmount(0F)
        selectTypeDialog.show()
        val lp = WindowManager.LayoutParams()
        lp.copyFrom(selectTypeDialog.window?.attributes)
        lp.width = WindowManager.LayoutParams.MATCH_PARENT
        lp.height = WindowManager.LayoutParams.MATCH_PARENT
        selectTypeDialog.window?.attributes = lp
        val imvCross = selectTypeDialog.findViewById<ImageView>(R.id.imvCross) as ImageView
        val txtLeft = selectTypeDialog.findViewById<TextView>(R.id.txtLeft) as TextView
        val txtRight = selectTypeDialog.findViewById<TextView>(R.id.txtRight) as TextView
        val tvAlertTitle = selectTypeDialog.findViewById<TextView>(R.id.tvAlertTitle) as TextView
        tvAlertTitle.text = title
        txtLeft.text = list[0].name
        txtRight.text = list[1].name
        if (list[0].isSelect) {
            selectRole(0, txtLeft, txtRight)
        } else {
            selectRole(1, txtLeft, txtRight)
        }
        imvCross.setOnClickListener {
            selectTypeDialog.dismiss()
        }
        txtLeft.setOnClickListener {
            when {
                openDialog == "Profile Status" -> {
                    if (Utils.isNetworkAvailableWithoutMessage(this)) {
                        changeProfileStatus()
                    }
                }
            }
            selectTypeDialog.dismiss()
        }
        txtRight.setOnClickListener {
            when {
                openDialog == "Profile Status" -> {
                    if (Utils.isNetworkAvailableWithoutMessage(this)) {
                        changeProfileStatus()
                    }
                }
            }
            selectTypeDialog.dismiss()
        }
    }*/

    override fun onDialogClick(isOk: Boolean, tag: Int, extraData: MyExtraData) {
        super.onDialogClick(isOk, tag, extraData)

        if (!isOk) return

        when (tag) {

            1006 -> {
                showInviteInterviewPopup()
            }

            1002, 1001, 1003, 1004, 1005 -> {
                showNextWorkerPopup()
            }

            else -> {
                apiLogout()
            }
        }
    }

    internal fun showInviteInterviewPopup() {
        binding.bottomNavigation.selectedItemId = R.id.navigation_interviews
        if (supportFragmentManager.findFragmentByTag(getString(R.string.interviews)) is InterviewTabFragment) {
            (supportFragmentManager.findFragmentByTag(getString(R.string.interviews)) as InterviewTabFragment).selectTab(
                1
            )
        }

    }


    private fun apiLogout() {
        val requestBuilder = RequestBuilder()
        requestBuilder.deviceToken =
           getStringDataFromPreferences(
                Constants.PREFERENCE_KEY_DEVICE_TOKEN
            )
        userModel.logoutAPI(this,requestBuilder).observeResource(this) {
                    if (it.data?.status != null) {
                        if (it.data.status!!) {
                            if (getStringDataFromPreferences(Constants.PREFERENCE_KEY_USER_LOGIN_TYPE) == "app"
                            ) {
                                goToLogin()
                            } else {
                                if (getStringDataFromPreferences(Constants.PREFERENCE_KEY_USER_LOGIN_TYPE) == "google"
                                ) {
                                    googleAuthLogout()
                                } else {
                                    LoginManager.getInstance().logOut()
                                    goToLogin()
                                }
                            }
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


    override fun onImagePickSuccess(
        bitmap: Bitmap,
        imagePickRequest: Int,
        type: String,
        originalImageBitmap: Bitmap
    ) {
        super.onImagePickSuccess(bitmap, imagePickRequest, type, originalImageBitmap)
        imageBitmap = bitmap
        needToUploadImage = true
        checkIfNeedToUploadImageOnAmazon(type)
    }

    private fun checkIfNeedToUploadImageOnAmazon(type: String) {
        if (imageBitmap != null && needToUploadImage) {
            file = Utils.bitmapToFile(
                imageBitmap!!,
                this
            )    // create new mFile on device
            imageKey = Utils.getImageKeyForAmazon(
                file,
                this
            )
            apiUploadUrl(type)

        }

    }

    private fun apiUploadUrl(type: String) {
        val request = RequestBuilder()
        request.file_extension = type
        request.path = "profile"
        viewModel.getSignedURL(request, this@HomeActivity).observeResource(this) {
                    if (it.data?.status != null) {
                        if (it.data.status!!) {
                            this.key = it.data.dataObject!!.previewFileUrl!!
                            this.path = it.data.dataObject!!.filename!!
                            uploadFileOnAmazon(it.data.dataObject!!.url)
                        } else {
                            onInfo(it.data.message)
                        }
                    }
        }
    }

    private fun apiMediaUpload(path: String) {
        val request = RequestBuilder()
        request.path = path
        viewModel.mediaUpload(request, this@HomeActivity, true).observeResource(this) {
                    if (it.data?.status != null) {
                        if (it.data.status!!) {
                            putStringDataInPreferences(
                                Constants.PREFERENCE_KEY_USER_IMAGE,
                                it.data.dataObject!!.image
                            )
                        } else {
                            onInfo(it.data.message)
                        }
                    }
        }
    }


    override fun onResume() {
        super.onResume()
        println(" home on resume called "+isLocalWorker() + getStringDataFromPreferences(Constants.PREFERENCE_WORKER_STATUS) +" -- "+
                getStringDataFromPreferences(Constants.PREFERENCE_KEY_COUNTRY_CODE_NAME)+" -- "+
        getStringDataFromPreferences(Constants.GPS_COUNTRY_CODE))
     //   evaluateHolidayState(HolidayTrigger.RESUME)

        if(getBooleanDataFromPreferences(Constants.AUTO_LOCATE)){
            startTrackingUserLocation()
        } else {
            stopLocationUpdates()
        }
                chatCount()
        checkMobileNumberForOverseas()
        if(!getBooleanDataFromPreferences(KEY_HAS_SHOWN_GO_HOLIDAY) &&
            !getBooleanDataFromPreferences(KEY_HAS_SHOWN_WELCOME_BACK_LOCAL)&&
            !getBooleanDataFromPreferences(KEY_HAS_SHOWN_WELCOME_BACK_OVERSEAS)) {
            isSignupScreen = true
            if (Utils.isNetworkAvailableWithoutMessage(this)&& !isNotPhotoUpload) {
                getRescheduledRequests()
            }
        }

    }

    override fun onDestroy() {
        super.onDestroy()
       stopLocationUpdates()
    }
    private fun uploadFileOnAmazon(signedUrl: String?) {
        val requestFile = file.asRequestBody(Constants.CONTENT_IMAGE.toMediaTypeOrNull())
        if (signedUrl != null) {
            viewModel.uploadImageOnAmazonApi(signedUrl, requestFile, true, MyExtraData())
        }
    }

    private fun showSuggested() {
        binding.toolbarLayout.chatIconContainer.visibility = View.VISIBLE
        chatCount()
        binding.toolbarLayout.imvRight.visibility = View.GONE
        binding.toolbarLayout.imvFilter.visibility = View.GONE
        binding.toolbarLayout.imvQuestion.visibility = View.GONE
        selectBottomNavigation()
    }

    fun chatCount() {
            val requestBuilder = RequestBuilder()
            requestBuilder.platform = "app"
            viewModel.unReadChats(this,requestBuilder).observe(this) {
                when (it.internalStatus) {
                    InternalStatus.LOADING -> {
                    }
                    InternalStatus.SUCCESS -> {
                        if (it.data?.status != null) {
                            if (it.data.status!!) {
                                //     setInterviewCount(it.data.dataObject!!)
                                if(it.data.dataObject!=null){
                                    val count = it.data.dataObject?.total_count
                                    updateChatBadge(count!!)
                                }else {
                                    updateChatBadge(0)
                                }
                            } else {
                                updateChatBadge(0)
                                if (it.statusCode == Constants.UNAUTHORIZED) {
                                    suspendOnInfo(
                                        resources.getString(R.string.app_name_display),
                                        it.data.message!!
                                    )
                                }else{
                                    onInfo(it.data.message!!)
                                }
                            }
                        }
                    }
                    InternalStatus.ERROR -> {
                        updateChatBadge(0)
                        processError(it.errorMessage, it.exception, it.statusCode)
                    }

                    InternalStatus.IDLE -> {
                              // no-op
                    }
                }
            }
    }

    private fun updateChatBadge(count: Int) {
        if (count > 0) {
            binding.toolbarLayout.chatBadge.visibility = View.VISIBLE
            binding.toolbarLayout.chatBadge.text = "$count"
        }
        else {
            binding.toolbarLayout.chatBadge.visibility = View.GONE
            binding.toolbarLayout.chatBadge.text = ""
        }
    }
    //for hide arrow and counter
    private fun showOtherTabs(isFilter: Boolean) {
        binding.toolbarLayout.chatIconContainer.visibility = View.VISIBLE
        binding.toolbarLayout.txtCount.visibility = View.GONE
        binding.toolbarLayout.imvRight.visibility = View.GONE
        binding.toolbarLayout.imvQuestion.visibility = View.GONE
        binding.toolbarLayout.tvRight.visibility = View.GONE
        if (isFilter) {
            binding.toolbarLayout.imvFilter.visibility = View.VISIBLE
            binding.toolbarLayout.imvFilter.setBackgroundRes(R.drawable.ic_filter)
        } else {
            binding.toolbarLayout.imvFilter.visibility = View.GONE
        }
        selectBottomNavigation()
    }

    //for hide arrow and counter
    internal fun showChatTabs() {
        binding.toolbarLayout.chatIconContainer.visibility = View.GONE
        binding.toolbarLayout.txtCount.visibility = View.GONE
        binding.toolbarLayout.imvRight.visibility = View.GONE
        binding.toolbarLayout.imvFilter.visibility = View.GONE
        binding.toolbarLayout.imvQuestion.visibility = View.GONE
    }

    internal fun showSpotLight(position: Int) {
        binding.toolbarLayout.ivHome.setImageDrawable(ContextCompat.getDrawable(this, R.drawable.ic_home_grey))
        binding.spotLightView.root.visibility = View.VISIBLE
        when (position) {
            1 -> {
                binding.bottomNavigation.selectedItemId = R.id.navigation_suggested
                binding.spotLightView.llProfile.visibility = View.VISIBLE
                binding.spotLightView.arrowFour.visibility = View.VISIBLE
            }
            2 -> {
                binding.spotLightView.llProfile.visibility = View.INVISIBLE
                binding.spotLightView.arrowFour.visibility = View.INVISIBLE
                binding.bottomNavigation.selectedItemId = R.id.navigation_find_jobs
                binding.spotLightView.llThree.visibility = View.VISIBLE
                binding.spotLightView.arrowThree.visibility = View.VISIBLE
            }
            3 -> {
                binding.bottomNavigation.selectedItemId = R.id.navigation_worker_jobs
                binding.spotLightView.llThree.visibility = View.INVISIBLE
                binding.spotLightView.arrowThree.visibility = View.INVISIBLE
                binding.spotLightView.llOverseasSuggested.visibility = View.INVISIBLE

                binding.spotLightView.llFour.visibility = View.VISIBLE
                binding.spotLightView.arrowFive.visibility = View.VISIBLE
               if(isLocalWorker()) {
                 binding.spotLightView.arrowFive.setMarginStartDimen(R.dimen._20sdp)
               }
            }
            6 -> {
                binding.spotLightView.llFour.visibility = View.INVISIBLE
                binding.spotLightView.arrowFive.visibility = View.INVISIBLE
                binding.bottomNavigation.selectedItemId = R.id.navigation_interviews
                binding.spotLightView.llFirst.visibility = View.VISIBLE
                binding.spotLightView.arrowFirst.visibility = View.VISIBLE
            }
            5 -> {
                binding.spotLightView.llFirst.visibility = View.INVISIBLE
                binding.spotLightView.arrowFirst.visibility = View.INVISIBLE

                Utils.putFirstTimeRun(this, 1)
                Utils.updateSp(this)
                fromSignup = false
                binding.viewTop.visibility = View.VISIBLE
                putBooleanDataInPreferences(Constants.PREFERENCE_KEY_FROM_SIGNUP, false)
                binding.spotLightView.root.visibility = View.GONE
                if(isLocalWorker()) {
                    setUpToolbar(getString(R.string.find_job))
                    binding.toolbarLayout.chatIconContainer.visibility = View.GONE
                    binding.toolbarLayout.imvFilter.visibility = View.VISIBLE
                    binding.bottomNavigation.selectedItemId = R.id.navigation_find_jobs
                }else{
                    selectBottomNavigation()
                    binding.bottomNavigation.selectedItemId = R.id.navigation_profile
                }
                if (Utils.isNetworkAvailableWithoutMessage(this)) {
                    getCount()
                }
            }
            4 -> {
                Utils.putFirstTimeRun(this, 1)
                Utils.updateSp(this)
                fromSignup = false
                binding.viewTop.visibility = View.VISIBLE
                putBooleanDataInPreferences(Constants.PREFERENCE_KEY_FROM_SIGNUP, fromSignup)
                binding.spotLightView.root.visibility = View.GONE
                if(fromInterview){
                    setUpToolbar(getString(R.string.interviews))
                    binding.toolbarLayout.chatIconContainer.visibility = View.GONE
                    binding.toolbarLayout.imvFilter.visibility = View.GONE
                    binding.bottomNavigation.selectedItemId = R.id.navigation_interviews
                }else if(isProfile){
                    loadProfileFragment()
                } else{
                    setUpToolbar(getString(R.string.find_job))
                    binding.toolbarLayout.chatIconContainer.visibility = View.GONE
                    binding.toolbarLayout.imvFilter.visibility = View.VISIBLE
                    binding.bottomNavigation.selectedItemId = R.id.navigation_find_jobs
                }
                if (Utils.isNetworkAvailableWithoutMessage(this)) {
                    getCount()
                }
            }
            7 -> {
                binding.bottomNavigation.selectedItemId = R.id.navigation_suggested
                binding.spotLightView.llOverseasSuggested.visibility = View.VISIBLE
                binding.spotLightView.arrowThree.visibility = View.VISIBLE
                binding.spotLightView.arrowThree.setMarginStartDimen(R.dimen._36sdp)
            }
        }
    }
    fun View.setMarginStartDimen(@DimenRes dimen: Int) {
        updateLayoutParams<ViewGroup.MarginLayoutParams> {
            marginStart = resources.getDimensionPixelSize(dimen)
        }
    }
    var resultLauncher =
        registerForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
            if (result.resultCode == 1009) {
                if (result.data!!.hasExtra(Constants.INTENT_KEY_DATA)) {
                    findJobFilter =
                        result.data!!.serializedExtra<FindJobFilterRequest>(Constants.INTENT_KEY_DATA)!!
                    filterChipList =
                        result.data!!.serializedExtra<ArrayList<RolesResponse>>(Constants.INTENT_KEY_DATA_TWO) ?: arrayListOf()
                    if (supportFragmentManager.findFragmentById(R.id.frame_container) is FindJobFragment) {
                        findJobFilter.limit = Constants.PAGE
                        findJobFilter.page = 1
                        (supportFragmentManager.findFragmentById(R.id.frame_container) as FindJobFragment).refreshFilterChip(
                            filterChipList
                        )
                        (supportFragmentManager.findFragmentById(R.id.frame_container) as FindJobFragment).getJobs(
                            findJobFilter, true
                        )
                    }
                }
            }
            else if (result.resultCode == 1001) {
                if (supportFragmentManager.findFragmentById(R.id.frame_container) is FindJobFragment) {
                    (supportFragmentManager.findFragmentById(R.id.frame_container) as FindJobFragment).refreshListFromServer()
                }
            }
            else if (result.resultCode == 1002 && invitedCount > 0) {
                showSuccessDialog(
                    resources.getString(R.string.you_have_a_new_interview_request_from_an_employer),
                    resources.getString(R.string.let_s_see), 1, this, 1002
                )
            }

        }

    private fun getCount() {
        viewModel.getCountForWorkerHome(this).observe(this) {
            when (it.internalStatus) {
                InternalStatus.LOADING -> {
                }
                InternalStatus.SUCCESS -> {
                    if (it.data?.status != null) {
                        if (it.data.status!!) {
                            setInterviewCount(it.data.dataObject!!)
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
                InternalStatus.ERROR -> {
                    processError(it.errorMessage, it.exception, it.statusCode)
                }

                InternalStatus.IDLE -> {
    // no-op
}
            }
        }
    }

    private fun getRescheduledRequests() {
        viewModel.rescheduledRequestsWorker(this).observe(this) {
            when (it.internalStatus) {
                InternalStatus.LOADING -> {
                }
                InternalStatus.SUCCESS -> {
                    if (it.data?.status != null) {
                        if (it.data.status!!) {
                        //    invitedCount = it.data.dataObject!!.invitedCount!!
                          //  if (!it.data.dataObject!!.reschedule.isNullOrEmpty()) {

                            if(it.data.dataObject!!.isNotEmpty()) {
                                resultLauncher.launch(
                                    Intent(
                                        this@HomeActivity,
                                        RescheduleRequestPopupWorkerActivity::class.java
                                    ).withSerialized(
                                        Constants.INTENT_KEY_DATA,
                                        it.data.dataObject!!
                                    )
                                )
                            }else{
                                getWorkerStatus(false)
                            }

                        }
                        else {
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
                InternalStatus.ERROR -> {
                    processError(it.errorMessage, it.exception, it.statusCode)
                }

                InternalStatus.IDLE -> {
    // no-op
}
            }
        }
    }



    private fun updateDeviceToken() {
        val requestBuilder = RequestBuilder()
        requestBuilder.deviceToken = getStringDataFromPreferences(Constants.PREFERENCE_KEY_DEVICE_TOKEN)
        viewModel.updateDeviceToken(this, requestBuilder).observe(this) {
            when (it.internalStatus) {
                InternalStatus.LOADING -> {
                }
                InternalStatus.SUCCESS -> {
                    if (it.data?.status != null) {
                        if (it.data.status!!) {
                         // Log.e("UPDATE TOKEN ",it.data.message.toString())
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
                InternalStatus.ERROR -> {
                    processError(it.errorMessage, it.exception, it.statusCode)
                }

                InternalStatus.IDLE -> {
    // no-op
}
            }
        }
    }
    private fun setInterviewCount(userModel: UserModel) {
        if (userModel.count != null && userModel.count > 0) {
            interviewCount.visibility = View.VISIBLE
            interviewCount.text = userModel.count.toString()
        } else {
            interviewCount.visibility = View.GONE
        }
    }

    @Suppress("DEPRECATION") // FirebaseMessaging token Task type is deprecated; behaviour unchanged.
    private fun uploadFcmToken() {
        FirebaseMessaging.getInstance().token.addOnCompleteListener {
            if (it.isComplete) {
                Log.i("FCM", it.result.toString())
                putStringDataInPreferences(
                    Constants.PREFERENCE_KEY_DEVICE_TOKEN,
                    it.result.toString()
                )
                if (Utils.isNetworkAvailableWithoutMessage(this) && getStringDataFromPreferences(Constants.PREFERENCE_KEY_DEVICE_TOKEN).isNotEmpty()) {
                    updateDeviceToken()
                }
            }
        }
    }
    fun setSuggestedCount(totalRecord: Int) {
        if (totalRecord > 1) {
            binding.toolbarLayout.txtCount.text = totalRecord.toString()
            binding.toolbarLayout.txtCount.visibility = View.VISIBLE
        } else {
            binding.toolbarLayout.txtCount.visibility = View.GONE
        }

    }

}
