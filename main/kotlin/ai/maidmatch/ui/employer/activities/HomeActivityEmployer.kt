package ai.maidmatch.ui.employer.activities
import dagger.hilt.android.AndroidEntryPoint
import ai.maidmatch.utils.setBackgroundRes

import ai.maidmatch.MaidMatchApp
import ai.maidmatch.R
import ai.maidmatch.adapters.RecyclerViewAdapter
import ai.maidmatch.api.request.AdvanceFilterItem
import ai.maidmatch.api.request.DecodeProfileRequest
import ai.maidmatch.api.request.RequestBuilder
import ai.maidmatch.api.request.SearchWorkerFilterRequest
import ai.maidmatch.api.response.InternalStatus
import ai.maidmatch.base.BaseActivity
import ai.maidmatch.base.BaseFragment
import ai.maidmatch.databinding.ActivityHomeEmployerBinding
import ai.maidmatch.enums.NotificationType
import ai.maidmatch.models.MyExtraData
import ai.maidmatch.models.RolesResponse
import ai.maidmatch.models.SideMenuModel
import ai.maidmatch.`object`.ChatPushEvents
import ai.maidmatch.`object`.Constants
import ai.maidmatch.`object`.IntentSerializationHelper.serializedExtra
import ai.maidmatch.`object`.IntentSerializationHelper.withSerialized
import ai.maidmatch.`object`.TAG
import ai.maidmatch.ui.employer.fragments.ApplicantsFragment
import ai.maidmatch.ui.employer.fragments.CandidatesFragment
import ai.maidmatch.ui.employer.fragments.ChatListFragment
import ai.maidmatch.ui.employer.fragments.HomeFragmentEmployer
import ai.maidmatch.ui.employer.fragments.InterviewTabFragmentEmployer
import ai.maidmatch.ui.employer.fragments.MyJobOffersFragment
import ai.maidmatch.ui.employer.fragments.SuggestedFragmentEmployer
import ai.maidmatch.utils.Utils
import ai.maidmatch.utils.observeResource
import ai.maidmatch.viewmodel.ApiViewModel
import ai.maidmatch.viewmodel.UserViewModel
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.util.Log
import android.view.View
import android.view.ViewGroup
import android.view.ViewGroup.GONE
import android.view.ViewGroup.VISIBLE
import androidx.activity.OnBackPressedCallback
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.content.ContextCompat
import androidx.core.view.isVisible
import androidx.databinding.DataBindingUtil
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import com.facebook.login.LoginManager
import com.google.firebase.messaging.FirebaseMessaging
import kotlinx.coroutines.launch
import org.json.JSONObject

@AndroidEntryPoint
class HomeActivityEmployer : BaseActivity(){

    lateinit var binding: ActivityHomeEmployerBinding

    var filterChipList: ArrayList<RolesResponse> = arrayListOf()
    lateinit var adapter: RecyclerViewAdapter<SideMenuModel>
    lateinit var userModel: UserViewModel
    lateinit var viewModel: ApiViewModel

    private var fromSignup: Boolean = false
    private var openApplicant: Boolean = false
    var searchWorker: SearchWorkerFilterRequest = SearchWorkerFilterRequest()

    private var fromSuggested: Boolean = false
    private var fromInterview: Boolean = false
    private var fromEditJobOffer: Boolean = false
    private var fromCandidates: Boolean = false
    internal var interviewTab = 0
    internal var workerId = 0
    internal var jobId = 0
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
//    // Log.e(TAG, "job offers "+ fromEditJobOffer)
//        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.VANILLA_ICE_CREAM) {
//            window.decorView.setOnApplyWindowInsetsListener { v, insets ->
//                v.setPadding(0, 0, 0,0)
//                insets
//            }
//        }
        bundle = intent.extras
        putIntDataInPreferences(Constants.PREFERENCE_KEY_LOGIN_STEP, 7)
//  Log.e(TAG, "job offers "+ bundle?.getBundle(NotificationType))
        binding = DataBindingUtil.setContentView(this, R.layout.activity_home_employer)
        setBottomNavigation()
        putBooleanDataInPreferences(Constants.PREFERENCE_KEY_IS_LOGGED_IN, true)
        init()
        observeChatPushEvents()
        handleAppLink(intent)
        onBackPressedDispatcher.addCallback(this,onBackPressedCallback)
    }


    internal fun setUpToolbar(title: String) {
        statusBarColor(R.color.white)
        binding.clickListener = this
        binding.toolbarLayout.toolbarTitle.text = title
    }

    private fun init() {
        // Log.e("Device Token", getStringDataFromPreferences(Constants.PREFERENCE_KEY_DEVICE_TOKEN))
        searchWorker.advanceFilter = AdvanceFilterItem()
        searchWorker.advanceFilter!!.age = ""
        if (intent.hasExtra(
                Constants.INTENT_KEY_DATA)) {
            fromSignup = intent.getBooleanExtra(Constants.INTENT_KEY_DATA, false)
            putBooleanDataInPreferences(Constants.PREFERENCE_KEY_FROM_SIGNUP, fromSignup)
        }

        if (intent.hasExtra(Constants.INTENT_KEY_DATA_FIVE)) {
            fromSuggested = intent.getBooleanExtra(Constants.INTENT_KEY_DATA_FIVE, false)
        }
        if (intent.hasExtra(Constants.INTENT_KEY_DATA_SIX)) {
            fromInterview = intent.getBooleanExtra(Constants.INTENT_KEY_DATA_SIX, false)
        }
        if (intent.hasExtra(Constants.INTENT_KEY_DATA_SEVEN)) {
            fromEditJobOffer = intent.getBooleanExtra(Constants.INTENT_KEY_DATA_SEVEN, false)
        }
        if (intent.hasExtra(Constants.INTENT_KEY_DATA_EIGHT)) {
            openApplicant = intent.getBooleanExtra(Constants.INTENT_KEY_DATA_EIGHT, false)
        }
        if (intent.hasExtra(Constants.INTENT_KEY_DATA_NINE)) {
            workerId = intent.getIntExtra(Constants.INTENT_KEY_DATA_NINE,0)
        }
        if (intent.hasExtra(Constants.INTENT_KEY_DATA_TEN)) {
            fromCandidates = intent.getBooleanExtra(Constants.INTENT_KEY_DATA_TEN, false)
        }
        statusBarColor(R.color.white)
        viewModel = ViewModelProvider(this)[ApiViewModel::class.java]
        observeLoaderAndError(viewModel)
        userModel = ViewModelProvider(this)[UserViewModel::class.java]
        observeLoaderAndError(userModel)
        binding.bottomNavigation.itemIconTintList = null
        if (intent.hasExtra(Constants.INTENT_KEY_DATA_TWO)) {
            interviewTab = intent.getIntExtra(Constants.INTENT_KEY_DATA_TWO,0)
        }
        if (getStringDataFromPreferences(Constants.PREFERENCE_KEY_USER_NAME)!="") {
            if (getBooleanDataFromPreferences(Constants.PREFERENCE_KEY_FROM_SIGNUP) ||
                Utils.getFirstTimeRun(this) == -1) {
                statusBarColor(R.color.white)
                showSpotLight(0)
            }
            else {
                showSpotLight(4)
            }
        }else{
            showOtherTabs(true)
            binding.bottomNavigation.selectedItemId = R.id.navigation_search
        }
        if(fromInterview)
            binding.bottomNavigation.selectedItemId = R.id.navigation_interviews
        else if(fromEditJobOffer)
            binding.bottomNavigation.selectedItemId = R.id.navigation_my_jobs
        else  if(fromSuggested)
            binding.bottomNavigation.selectedItemId = R.id.navigation_suggested
        //   setUpNavigationItemList()
        if (Utils.isNetworkAvailableWithoutMessage(this)) {
            uploadFcmToken()
        }
        if (Utils.isNetworkAvailableWithoutMessage(this) && getStringDataFromPreferences(Constants.PREFERENCE_KEY_DEVICE_TOKEN).isNotEmpty()) {
            updateDeviceToken()
        }
        if (bundle != null) {
            if(BaseFragment.isQRInterviewComplete){
                interviewTab = 2
                loadInterviews(BaseFragment.interviewId)
            }
            else {
                handleNotification(bundle!!)
            }
        }else if(interviewTab>0){
            if(BaseFragment.isQRInterviewComplete){
                interviewTab = 2
                loadInterviews(BaseFragment.interviewId)
            }else {
                loadInterviews(0)
            }
        }
        if (openApplicant) {
            showApplicantsPopup(workerId)
        }
        showMatchedSpotlightView(isShow = false, isJobOfferVisible = false)
        if(binding.bottomNavigation.selectedItemId == R.id.navigation_search) {
            binding.toolbarLayout.imvFilter.visibility = View.VISIBLE
        }
    }


    private val onBackPressedCallback = object : OnBackPressedCallback(true) {
        override fun handleOnBackPressed() {
               finish()
        }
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

    override fun onResume() {
        super.onResume()
        chatCount()  // Update badge when activity resumes
    }


    private fun updateChatBadge(count: Int) {
        if (count > 0) {
            binding.toolbarLayout.chatBadge.visibility = VISIBLE
            binding.toolbarLayout.chatBadge.text = "$count"
        } else {
            binding.toolbarLayout.chatBadge.visibility = GONE
            binding.toolbarLayout.chatBadge.text = ""
        }
    }
    internal fun unSelectBottomNavigation() {
        binding.bottomNavigation.menu.setGroupCheckable(0, false, true)
    }
    private fun selectBottomNavigation() {
        binding.bottomNavigation.menu.setGroupCheckable(0, true, true)
    }
    override fun onClick(view: View?) {
        when (view?.id) {
            R.id.rlHome -> {
                binding.toolbarLayout.ivHome.setImageDrawable(ContextCompat.getDrawable(this, R.drawable.ic_home))
                binding.toolbarLayout.imvFilter.visibility = GONE
                binding.toolbarLayout.tvRight.visibility = GONE
                binding.toolbarLayout.txtCount.visibility = GONE
                binding.toolbarLayout.imvRight.visibility = GONE
                unSelectBottomNavigation()
                chatCount()
                getReplaceFragment(
                    R.id.frame_container,
                    HomeFragmentEmployer(),
                    getString(R.string.home)
                )
                setUpToolbar(getString(R.string.home))

                binding.toolbarLayout.chatIconContainer.visibility = VISIBLE
                binding.toolbarLayout.imvFilter.visibility = GONE
            }
            R.id.imvQuestion -> {
                openWebView(Constants.FRQ_ASK_QUE)
            }
            R.id.rlMain ->{
                if(binding.spotLightView.llMyJobs.isVisible){
                    showSpotLight(1)
                }else if(binding.spotLightView.llFirst.isVisible){
                    showSpotLight(1)
                }else if(binding.spotLightView.llSecond.isVisible){
                    showSpotLight(4)
                }else if(binding.spotLightView.llThree.isVisible){
                    showSpotLight(5)
                }else if(binding.spotLightView.llFour.isVisible){
                    showSpotLight(6)
                }else if(binding.spotLightView.llFive.isVisible){
                    showSpotLight(2)
                }
            }
            R.id.imvMyJobs -> {
                showSpotLight(1)
            }
            R.id.imvFirst -> {
                showSpotLight(1)
            }
            R.id.imvSecond -> {
                showSpotLight(4)
            }
            R.id.imvThree -> {
                showSpotLight(5)
            }
            R.id.imvFour -> {
                showSpotLight(6)
            }
            R.id.imvFive -> {
                showSpotLight(2)
            }
            R.id.imvMatched -> {
                showMatchedSpotlightView(isShow = false, isJobOfferVisible = false)
                putBooleanDataInPreferences(Constants.PREFERENCE_KEY_USER_IS_INTRO_MATCHED, false)
            }
            R.id.imvChat -> {
                binding.toolbarLayout.ivHome.setImageDrawable(ContextCompat.getDrawable(this, R.drawable.ic_home_grey))
                unSelectBottomNavigation()
                showChat()
                getReplaceFragment(
                    R.id.frame_container,
                    ChatListFragment(),
                    getString(R.string.chat)
                )
                setUpToolbar(getString(R.string.chat))
            }
            R.id.imvFilter -> {
                resultLauncher.launch(
                    Intent(
                        this@HomeActivityEmployer,
                        AdvancedFilterActivityEmployer::class.java
                    ).withSerialized(Constants.INTENT_KEY_DATA, searchWorker)
                )
                startAct(this@HomeActivityEmployer)
            }
/*            R.id.imvRight -> {
                if (supportFragmentManager.findFragmentByTag(getString(R.string.suggested)) is SuggestedFragmentEmployer) {
                    (supportFragmentManager.findFragmentByTag(getString(R.string.suggested)) as SuggestedFragmentEmployer).nextSuggestion()
                }
            }*/
        }
    }

    fun showMatchedSpotlightView(isShow: Boolean, isJobOfferVisible:Boolean) {
        if (isShow) {
// Get the layout parameters and cast it to ViewGroup.MarginLayoutParams
            val params = binding.slMatchedView.llFirst.layoutParams as ViewGroup.MarginLayoutParams
// Set a new marginTop value dynamically (e.g., 150dp or 170dp based on condition)
         //   var newMarginTop = resources.getDimensionPixelSize(R.dimen._180sdp)
            if (isJobOfferVisible) {
                if(MaidMatchApp.LANGUAGE_CODE.contains("zh")){
                    val newMarginTop = resources.getDimensionPixelSize(R.dimen._90sdp)
                    params.topMargin = newMarginTop
                }else{
                    val newMarginTop = resources.getDimensionPixelSize(R.dimen._104sdp)
                    params.topMargin = newMarginTop
                }
            }else{
                if(MaidMatchApp.LANGUAGE_CODE.contains("zh")){
                    val newMarginTop = resources.getDimensionPixelSize(R.dimen._58sdp)
                    params.topMargin = newMarginTop
                }
            }
// Apply the updated layout parameters
            binding.slMatchedView.llFirst.layoutParams = params
            binding.slMatchedView.rlMain.visibility = VISIBLE
        } else {
            binding.slMatchedView.rlMain.visibility = GONE
        }
    }
    private fun setBottomNavigation() {
        binding.bottomNavigation.itemIconTintList = null
        binding.bottomNavigation.setOnItemSelectedListener {
            binding.toolbarLayout.ivHome.setImageDrawable(ContextCompat.getDrawable(this, R.drawable.ic_home_grey))
            when (it.itemId) {
                R.id.navigation_my_jobs -> {
                    showOtherTabs(false)
                    val myJobOffersFragment = MyJobOffersFragment()
                    getReplaceFragment(
                        R.id.frame_container,
                        myJobOffersFragment,
                        getString(R.string.my_job_offers)
                    )
                   setUpToolbar( getString(R.string.my_job_offers))
                }
                R.id.navigation_suggested -> {
                    showOtherTabs(isFilter = false)
                    showSuggested()
                    val suggestedFragment = SuggestedFragmentEmployer()
                    getReplaceFragment(
                        R.id.frame_container,
                        suggestedFragment,
                        getString(R.string.suggested)
                    )
                    setUpToolbar(getString(R.string.suggested))
                }
                R.id.navigation_search -> {

                    showOtherTabs(true)

                    getReplaceFragment(
                        R.id.frame_container,
                        CandidatesFragment(),
                        getString(R.string.search)
                    )
                    setUpToolbar(getString(R.string.search))
                    putBooleanDataInPreferences(Constants.PREFERENCE_KEY_FROM_SIGNUP, false)

                }
                R.id.navigation_applicants -> {
                    showOtherTabs(false)
                    getReplaceFragment(
                        R.id.frame_container,
                        ApplicantsFragment().newInstance(2,0,0),
                        getString(R.string.applicants)
                    )
                    setUpToolbar(getString(R.string.applicants))
                }
                R.id.navigation_interviews -> {
                    interviewTab =0
                    loadInterviews(0)
                }
            }
            true
        }
    }

    internal fun loadInterviews(interviewID:Int) {

        showOtherTabs(false)
        getReplaceFragment(
            R.id.frame_container,
            InterviewTabFragmentEmployer().newInstance(interviewTab, interviewID),
            getString(R.string.interviews)
        )
        setUpToolbar(getString(R.string.interviews))

    }


    override fun onDialogClick(isOk: Boolean, tag: Int, extraData: MyExtraData) {
        super.onDialogClick(isOk, tag, extraData)
        if (isOk && tag == 1002) {
            if (extraData.valueInt != null) {
                // pop-up for applicants
                showApplicantsPopup(extraData.valueInt!!, extraData.layout)
            }
        } else if (isOk && tag == 1003) {
            showApplicantsPopup(workerId, jobId)

        } else if (isOk && tag == 1004) {
            binding.bottomNavigation.selectedItemId = R.id.navigation_my_jobs
        } else if (isOk) {
            apiLogout()
        }
    }

    internal fun showApplicantsPopup(workerId: Int) {
        binding.bottomNavigation.selectedItemId = R.id.navigation_applicants
        showOtherTabs(false)
        getReplaceFragment(
            R.id.frame_container,
            ApplicantsFragment().newInstance(1,workerId,0),
            getString(R.string.applicants)
        )
        setUpToolbar(getString(R.string.applicants))
    }
    internal fun showApplicantsPopup(workerId:Int, jobId:Int) {
        binding.bottomNavigation.selectedItemId = R.id.navigation_applicants
        showOtherTabs(false)
        getReplaceFragment(
            R.id.frame_container,
            ApplicantsFragment().newInstance(1,workerId,jobId),
            getString(R.string.applicants)
        )
        setUpToolbar(getString(R.string.applicants))
       // binding.bottomNavigation.selectedItemId = R.id.navigation_applicants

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

    private fun showSuggested() {
        binding.toolbarLayout.chatIconContainer.visibility = GONE
        binding.toolbarLayout.txtCount.visibility = GONE
        binding.toolbarLayout.imvRight.visibility = GONE
        binding.toolbarLayout.imvFilter.visibility = GONE
        binding.toolbarLayout.imvQuestion.visibility = GONE
    }

    internal fun showChat() {
        binding.toolbarLayout.chatIconContainer.visibility = GONE
        binding.toolbarLayout.txtCount.visibility = GONE
        binding.toolbarLayout.imvRight.visibility = GONE
        binding.toolbarLayout.imvFilter.visibility = GONE
        binding.toolbarLayout.imvQuestion.visibility = GONE
    }

    //for hide arrow and counter
    internal fun showOtherTabs(isFilter: Boolean) {
        selectBottomNavigation()
        binding.toolbarLayout.chatIconContainer.visibility = GONE
        binding.toolbarLayout.txtCount.visibility = GONE
        binding.toolbarLayout.imvRight.visibility = GONE
        binding.toolbarLayout.imvQuestion.visibility = GONE
        binding.toolbarLayout.tvRight.visibility = GONE
        if (isFilter) {
            binding.toolbarLayout.imvFilter.visibility = VISIBLE
            binding.toolbarLayout.imvFilter.setBackgroundRes(R.drawable.ic_filter)
        }else {
            binding.toolbarLayout.imvFilter.visibility = GONE
        }
    }
    fun showBackOnToolbar(show: Boolean) {
        if (show) {
            binding.toolbarLayout.ivHome.setImageResource(R.drawable.ic_back_left)
        } else {
            binding.toolbarLayout.ivHome.setImageResource(R.drawable.ic_home)
        }
    }
    private fun showSpotLight(position: Int) {
        binding.spotLightView.root.visibility = VISIBLE
        when (position) {
            0 -> {
                binding.spotLightView.llFirst.visibility = VISIBLE
                binding.bottomNavigation.selectedItemId = R.id.navigation_suggested
                binding.spotLightView.arrowThree.visibility = VISIBLE
            }
            1 -> {
                binding.spotLightView.llThree.visibility = VISIBLE
                binding.spotLightView.arrowFirst.visibility = VISIBLE
                binding.spotLightView.arrowThree.visibility = View.INVISIBLE
                binding.bottomNavigation.selectedItemId = R.id.navigation_search
                binding.spotLightView.llFirst.visibility = View.INVISIBLE
                binding.spotLightView.arrowMyJobs.visibility = View.INVISIBLE
                binding.spotLightView.llMyJobs.visibility = View.INVISIBLE
            }
            2 -> {
                binding.spotLightView.llFive.visibility = View.INVISIBLE
                binding.spotLightView.arrowFive.visibility = View.INVISIBLE
                binding.spotLightView.llSecond.visibility = VISIBLE
                binding.spotLightView.arrowSecond.visibility = VISIBLE
                binding.toolbarLayout.imvFilter.visibility = GONE
                binding.toolbarLayout.tvRight.visibility = GONE
                binding.toolbarLayout.chatIconContainer.visibility = VISIBLE
                unSelectBottomNavigation()
                // showChatTabs()
                binding.toolbarLayout.chatIconContainer.visibility = VISIBLE
                getReplaceFragment(
                    R.id.frame_container,
                    HomeFragmentEmployer(),
                    getString(R.string.home)
                )
                setUpToolbar(getString(R.string.home))
                binding.toolbarLayout.imvFilter.visibility = GONE
            }
            3 -> {
                binding.spotLightView.llSecond.visibility = View.INVISIBLE
                binding.spotLightView.arrowSecond.visibility = View.INVISIBLE
                binding.spotLightView.arrowThree.visibility = View.INVISIBLE
                binding.bottomNavigation.selectedItemId = R.id.navigation_my_jobs
                binding.spotLightView.arrowMyJobs.visibility = VISIBLE
                binding.spotLightView.llMyJobs.visibility = VISIBLE
            }
            5 -> {
                binding.spotLightView.arrowFirst.visibility = View.INVISIBLE
                binding.spotLightView.llThree.visibility = View.INVISIBLE
                binding.spotLightView.arrowThree.visibility = View.INVISIBLE
                binding.bottomNavigation.selectedItemId = R.id.navigation_applicants
                binding.spotLightView.llFour.visibility = VISIBLE
                binding.spotLightView.arrowFour.visibility = VISIBLE
            }
            6 -> {
                binding.spotLightView.llFour.visibility = View.INVISIBLE
                binding.spotLightView.arrowFour.visibility = View.INVISIBLE
                binding.bottomNavigation.selectedItemId = R.id.navigation_interviews
                binding.spotLightView.llFive.visibility = VISIBLE
                binding.spotLightView.arrowFive.visibility = VISIBLE
            }
            4 -> {
                Utils.updateSp(this)
                Utils.putFirstTimeRun(this, 1)
                binding.spotLightView.root.visibility = GONE
                statusBarColor(R.color.white)
                putBooleanDataInPreferences(Constants.PREFERENCE_KEY_FROM_SIGNUP, false)
                binding.toolbarLayout.imvFilter.visibility = GONE
                binding.toolbarLayout.tvRight.visibility = GONE
                binding.toolbarLayout.chatIconContainer.visibility = VISIBLE
                binding.bottomNavigation.selectedItemId = R.id.navigation_search

                binding.toolbarLayout.chatIconContainer.visibility = VISIBLE
                showOtherTabs(true)

                getReplaceFragment(
                    R.id.frame_container,
                    CandidatesFragment(),
                    getString(R.string.search)
                )
                setUpToolbar(getString(R.string.search))
                binding.toolbarLayout.imvFilter.visibility = View.VISIBLE

            }
        }
    }

    var resultLauncher =
        registerForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
            if (result.resultCode == 1009) {
                if (result.data != null && result.data!!.hasExtra(Constants.INTENT_KEY_DATA)) {
                    try {
                        searchWorker = result.data?.serializedExtra<SearchWorkerFilterRequest>(Constants.INTENT_KEY_DATA)
                            ?: return@registerForActivityResult
                        filterChipList = result.data?.serializedExtra<ArrayList<RolesResponse>>(Constants.INTENT_KEY_DATA_TWO) ?: arrayListOf()

                        if (supportFragmentManager.findFragmentById(R.id.frame_container) is CandidatesFragment) {
                            searchWorker.limit = Constants.PAGE
                            searchWorker.page = 1
                            (supportFragmentManager.findFragmentById(R.id.frame_container) as CandidatesFragment).refreshFilterChip(
                                filterChipList
                            )
                            (supportFragmentManager.findFragmentById(R.id.frame_container) as CandidatesFragment).refreshListFromServer(
                                searchWorker
                            )
                        }
                    } catch (ex: Exception) {
                        Log.e("CANDIDATE SEARCH", ex.toString())
                    }
                }
            }
        }

     fun getRescheduledRequests() {
        viewModel.rescheduledRequestsEmployee(this).observe(this) {
            when (it.internalStatus) {
                InternalStatus.LOADING -> {
                }
                InternalStatus.SUCCESS -> {
                    if (it.data?.status != null) {
                       if (it.data.status!!) {
                           if (it.data.dataObject!!.isNotEmpty()) {
                                resultLauncher.launch(
                                   Intent(
                                        this@HomeActivityEmployer,
                                        RescheduleRequestPopupActivityEmployer::class.java
                                    ).apply {
                                        withSerialized(Constants.INTENT_KEY_DATA, it.data.dataObject!!)
                                        flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
                                    }
                                )
                            }
                            else{
                               getEmployerStatus()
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
                InternalStatus.ERROR -> {
                    processError(it.errorMessage, it.exception, it.statusCode)
                }

                InternalStatus.IDLE -> {
    // no-op
}
            }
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
            }
        }
    }

    private fun getEmployerStatus() {
        viewModel.employeeStatus(this).observe(this) {
            when (it.internalStatus) {
                InternalStatus.LOADING -> {
                }
                InternalStatus.SUCCESS -> {
                    if (it.data?.status != null) {
                        if (it.data.status!!) {
                            if(it.data.dataObject?.onlyClosedJobs!!){
                                showSuccessDialog(
                                    resources.getString(R.string.please_repost_if_you_would_like_us_to_continue_assisting_you),
                                    resources.getString(R.string.got_it),
                                    7,
                                    this,
                                    1004
                                )
                            }
                            else if(it.data.dataObject?.noInreviewOpenExpiringJobs!!){
                                showSuccessDialog(
                                    resources.getString(R.string.you_have_no_active_job_offers),
                                    resources.getString(R.string.view_job_offers),
                                    6,
                                    this,
                                    1004
                                )
                            }else if(it.data.dataObject?.apllicant_view!!.isNotEmpty()){
                                if(it.data.dataObject?.apllicant_view!![0]?.is_pop_up_shown_in_app==0) {
                                    showApplicantsPopUp(
                                        resources.getString(R.string.we_have_found_candidates_interested_in_job_offer),
                                        resources.getString(R.string.let_s_see),
                                        it.data.dataObject?.apllicant_view!![0]!!,this,1002
                                    )
                                }
                            }
                     //       no_inreview_open_expiring_jobs
                            if (it.data.dataObject?.employerStatus != null)
                                if(it.data.dataObject?.employerStatus?.id!=null) {
                                    putIntDataInPreferences(
                                        Constants.PREFERENCE_KEY_EMPLOYEE_STATUS,
                                        it.data.dataObject?.employerStatus?.id
                                    )
                                }
                            if(it.data.dataObject?.is_google_connected!=null) {
                                putIntDataInPreferences(
                                    Constants.PREFERENCE_KEY_USER_IS_GOOGLE_CONNECTED,
                                    it.data.dataObject?.is_google_connected
                                )
                            }
                            if(it.data.dataObject?.is_facebook_connected!=null){
                            putIntDataInPreferences(
                                Constants.PREFERENCE_KEY_USER_IS_FACEBOOK_CONNECTED,
                                it.data.dataObject?.is_facebook_connected
                            )
                                }
                            if (it.data.dataObject?.primaryResidentialAddress != null && it.data.dataObject?.primaryResidentialAddress?.id != null) {
                                putIntDataInPreferences(
                                    Constants.PREFERENCE_KEY_ADDRESS_ID,
                                    it.data.dataObject?.primaryResidentialAddress?.id
                                )
                                putStringDataInPreferences(
                                    Constants.PREFERENCE_KEY_ADDRESS,
                                    it.data.dataObject?.primaryResidentialAddress?.address
                                )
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
        requestBuilder.deviceToken =
            getStringDataFromPreferences(Constants.PREFERENCE_KEY_DEVICE_TOKEN)
        viewModel.updateDeviceToken(this, requestBuilder).observe(this) {
            when (it.internalStatus) {
                InternalStatus.LOADING -> {
                }
                InternalStatus.SUCCESS -> {
                    if (it.data?.status != null) {
                        if (it.data.status!!) {
                             Log.e(TAG,it.data.message!!)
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

    fun setSuggestedCount(totalRecord: Int) {
        if (totalRecord > 1) {
            val count = totalRecord - 1
            binding.toolbarLayout.txtCount.text = count.toString()
            binding.toolbarLayout.txtCount.visibility = VISIBLE

            binding.toolbarLayout.chatIconContainer.visibility = GONE
        //    binding.toolbarLayout.imvRight.visibility = VISIBLE
        } else {
            binding.toolbarLayout.txtCount.visibility = GONE
            binding.toolbarLayout.chatIconContainer.visibility = GONE
           // binding.toolbarLayout.imvRight.visibility = GONE
        }

    }
    override fun onNewIntent(intent: Intent?) {
        super.onNewIntent(intent)
        // Handle the new intent if the activity is already running
        intent?.let { handleAppLink(it) }
    }
    private fun chatCount() {
        val requestBuilder = RequestBuilder()
        requestBuilder.platform = "app"
        viewModel.unReadChats(this,requestBuilder).observe(this) {
            when (it.internalStatus) {
                InternalStatus.LOADING -> {
                }
                InternalStatus.SUCCESS -> {
                    if (it.data?.status != null) {
                        if (it.data.status!!) {
                            if(it.data.dataObject!=null){
                                val count = it.data.dataObject?.total_count
                                updateChatBadge(count!!)
                            }/*else {
                                val count =
                                    getIntDataFromPreferences(Constants.KEY_NOTIFICATION_CHAT)
                                updateChatBadge(count)
                            }*/
                        } else {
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
                    processError(it.errorMessage, it.exception, it.statusCode)
                    updateChatBadge(0)
                }

                InternalStatus.IDLE -> {
                   // no-op
                }
            }
        }

    }
}
