package ai.maidmatch.ui.employer.activities
import dagger.hilt.android.AndroidEntryPoint
import ai.maidmatch.utils.setBackgroundRes
import ai.maidmatch.utils.reportNonFatal

import ai.maidmatch.R
import ai.maidmatch.adapters.RecyclerViewAdapter
import ai.maidmatch.api.request.RequestBuilder
import ai.maidmatch.api.response.InternalStatus
import ai.maidmatch.base.BaseActivity
import ai.maidmatch.databinding.ActivityProfileBinding
import ai.maidmatch.interfaces.OnItemClickListener
import ai.maidmatch.models.ApplicantsItem
import ai.maidmatch.models.BaseModel
import ai.maidmatch.models.ExperienceItem
import ai.maidmatch.models.FindJobResponseItem
import ai.maidmatch.models.MyExtraData
import ai.maidmatch.models.RolesResponse
import ai.maidmatch.models.WorkerProfileDetailResponse
import ai.maidmatch.`object`.Constants
import ai.maidmatch.`object`.FontManager
import ai.maidmatch.`object`.IntentSerializationHelper.withSerialized
import ai.maidmatch.utils.Utils
import ai.maidmatch.utils.observeResource
import ai.maidmatch.viewmodel.ApiViewModel
import ai.maidmatch.viewmodel.UserViewModel
import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.graphics.drawable.Drawable
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.WindowManager
import android.widget.ImageView
import android.widget.TextView
import androidx.activity.OnBackPressedCallback
import androidx.activity.result.contract.ActivityResultContracts
import androidx.constraintlayout.widget.ConstraintLayout
import androidx.core.content.ContextCompat
import androidx.core.graphics.drawable.toDrawable
import androidx.core.view.isVisible
import androidx.databinding.DataBindingUtil
import androidx.lifecycle.ViewModelProvider
import androidx.recyclerview.widget.GridLayoutManager
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import androidx.transition.TransitionManager


@AndroidEntryPoint
class ProfileActivity : BaseActivity(), OnItemClickListener<BaseModel> {

    companion object {
        /**
         * Typed entry point for the worker-profile screen. Owns the extras contract read in [init]:
         *  - [workerId] → [Constants.INTENT_KEY_DATA]
         *  - [isFromInterview] → [Constants.INTENT_KEY_DATA_TWO] (also sets the "Search" title)
         *  - [isFromApplied] → [Constants.INTENT_KEY_DATA_THREE]
         *  - [jobId] → [Constants.INTENT_KEY_DATA_FOUR]
         *  - [applicantType] → [Constants.INTENT_KEY_DATA_FIVE] (also drives the title / "Matched" bg)
         *  - [fromCandidate] → [Constants.INTENT_KEY_DATA_SIX] (also sets the "Profile details" title)
         *
         * Each extra is written ONLY when its argument is non-null, exactly preserving the
         * screen's `hasExtra()` guards and their UI side effects. Null/omitted ids fall through to
         * the screen's field defaults (both default to 0, matching the old `getIntExtra(..., 0)`).
         */
        fun intent(
            context: Context,
            workerId: Int? = null,
            isFromInterview: Boolean? = null,
            isFromApplied: Boolean? = null,
            jobId: Int? = null,
            applicantType: String? = null,
            fromCandidate: Boolean? = null,
        ): Intent = Intent(context, ProfileActivity::class.java).apply {
            workerId?.let { putExtra(Constants.INTENT_KEY_DATA, it) }
            isFromInterview?.let { putExtra(Constants.INTENT_KEY_DATA_TWO, it) }
            isFromApplied?.let { putExtra(Constants.INTENT_KEY_DATA_THREE, it) }
            jobId?.let { putExtra(Constants.INTENT_KEY_DATA_FOUR, it) }
            applicantType?.let { putExtra(Constants.INTENT_KEY_DATA_FIVE, it) }
            fromCandidate?.let { putExtra(Constants.INTENT_KEY_DATA_SIX, it) }
        }
    }

    lateinit var binding: ActivityProfileBinding
    var workerId = 0
    internal var isFromInterview = false
    internal var isFromApplied = false
    var isSelect = false
    lateinit var skillList: ArrayList<RolesResponse>
    internal lateinit var experienceItemList: ArrayList<ExperienceItem>
    internal lateinit var childCareItemList: ArrayList<RolesResponse>
    internal lateinit var childAgeItemList: ArrayList<RolesResponse>
    internal lateinit var elderlyCareItemList: ArrayList<RolesResponse>
    internal lateinit var houseHoldChoresItemList: ArrayList<RolesResponse>

    internal lateinit var activeJobsList: java.util.ArrayList<FindJobResponseItem>
    lateinit var viewModel: ApiViewModel
    lateinit var userModel: UserViewModel
    lateinit var adapter: RecyclerViewAdapter<BaseModel>
    internal lateinit var adapterExperience: RecyclerViewAdapter<BaseModel>

    internal lateinit var adapterChildCare: RecyclerViewAdapter<BaseModel>
    internal lateinit var adapterChildAge: RecyclerViewAdapter<BaseModel>
    internal lateinit var adapterElderlyCare: RecyclerViewAdapter<BaseModel>
    internal lateinit var adapterHouseHoldChores: RecyclerViewAdapter<BaseModel>
    private lateinit var adapterActiveJObs: RecyclerViewAdapter<BaseModel>
    private lateinit var jobsDialogBuilder: androidx.appcompat.app.AlertDialog.Builder
    private lateinit var jobAlertDialog: androidx.appcompat.app.AlertDialog

    var jobId = 0
    internal var applicantType=""
    internal var isAlreadyInterested = 0
    internal var workerResponse = WorkerProfileDetailResponse()
    var radius = 25f
    internal var fromCandidate:Boolean = false
    internal var name =""
    internal var ageNationality =""
    internal var image =""
    internal var isRefresh = false
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = DataBindingUtil.setContentView(this, R.layout.activity_profile)
        FontManager.applyLocalizedFont(binding.root,this)
        binding.clickListener = this
        setUpToolbar()
        onBackPressedDispatcher.addCallback(this,onBackPressedCallback)
    }

    private val onBackPressedCallback = object : OnBackPressedCallback(true) {
        override fun handleOnBackPressed() {
            if(isRefresh) {
                setResult(1009)
            }
            finish()
        }
    }
    private fun setUpToolbar() {
        binding.toolBar.ivBack.visibility = View.VISIBLE
        statusBarColor(R.color.white)
        init()
    }
    private fun init() {
        if (intent.hasExtra(Constants.INTENT_KEY_DATA)) {
            workerId = intent.getIntExtra(Constants.INTENT_KEY_DATA, 0)
        }
        if (intent.hasExtra(Constants.INTENT_KEY_DATA_TWO)) {
            isFromInterview = intent.getBooleanExtra(Constants.INTENT_KEY_DATA_TWO, false)
            binding.toolBar.tvTitle.text = getString(R.string.search)
        }
        if (intent.hasExtra(Constants.INTENT_KEY_DATA_THREE)) {
            isFromApplied = intent.getBooleanExtra(Constants.INTENT_KEY_DATA_THREE, false)
        }
        if (intent.hasExtra(Constants.INTENT_KEY_DATA_FOUR)) {
            jobId = intent.getIntExtra(Constants.INTENT_KEY_DATA_FOUR, 0)
        }
        if (intent.hasExtra(Constants.INTENT_KEY_DATA_FIVE)) {
            applicantType = intent.getStringExtra(Constants.INTENT_KEY_DATA_FIVE).toString()
            binding.toolBar.tvTitle.text = applicantType
            if(applicantType == "Matched"){
                binding.imvBg.setBackgroundRes(R.drawable.ic_bg_pattern_three)
            }
        }
        if (intent.hasExtra(Constants.INTENT_KEY_DATA_SIX)) {
            fromCandidate = intent.getBooleanExtra(Constants.INTENT_KEY_DATA_SIX, false)
            binding.toolBar.tvTitle.text = getString(R.string.profile_details)
        }
        skillList = arrayListOf()
        experienceItemList = arrayListOf()
        childAgeItemList = arrayListOf()
        childCareItemList = arrayListOf()
        elderlyCareItemList = arrayListOf()
        houseHoldChoresItemList = arrayListOf()

        activeJobsList = arrayListOf()
        setUpRecyclerView()
        viewModel = ViewModelProvider(this)[ApiViewModel::class.java]
        observeLoaderAndError(viewModel)
        userModel = ViewModelProvider(this)[UserViewModel::class.java]
        observeLoaderAndError(userModel)
        setUpClickListener()
        binding.rlInterested.visibility = View.VISIBLE
        Utils.setUpTwoButton(


            binding.layoutTwoButton.btnSubmitOne,
            getString(R.string.decline),
            binding.layoutTwoButton.btnSubmitTwo,
            getString(R.string.interested),
            binding.layoutTwoButton.tvErrorTwoButtons,
            ""
        )
        if (Utils.isNetworkAvailableWithoutMessage(this)) {
            getProfileDetails(workerId) //764
        }

     //   val windowBackground: Drawable = decorView.background
        applyBlur( binding.blurView,radius)

//        binding.blurView.setupWith(
//            binding.constraint,
//            RenderScriptBlur(this)) // or RenderEffectBlur
//            .setFrameClearDrawable(windowBackground) // Optional
//            .setBlurRadius(radius)

    }

    private fun setUpClickListener() {
        binding.layoutTwoButton.btnSubmitOne.setOnClickListener(this)
        binding.layoutTwoButton.btnSubmitTwo.setOnClickListener(this)
    }

    private fun setUpRecyclerView() {
        adapter = RecyclerViewAdapter(skillList, null, R.layout.item_skills_employer)
        binding.recyclerView.adapter = adapter
        binding.recyclerView.layoutManager = GridLayoutManager(this, 3)

        adapterExperience = RecyclerViewAdapter(experienceItemList, null, R.layout.item_experience_worker_details)
        binding.rvExperience.itemAnimator = null
        val layoutManagerOne = LinearLayoutManager(this)
        binding.rvExperience.layoutManager = layoutManagerOne

        val extraData = MyExtraData()
        extraData.layout = R.layout.item_other_responsbility
        adapterExperience.extraData = extraData
        extraData.orientation = LinearLayoutManager.VERTICAL
        binding.rvExperience.adapter = adapterExperience
    }

    override fun onClick(view: View?) {
        super.onClick(view)
        when (view?.id) {
            R.id.ivBack -> {
                finish()
            }
            R.id.blurView -> {
                binding.blurView.visibility = View.GONE
            }
            R.id.ivProfile -> {
                binding.blurView.visibility = View.VISIBLE
            }
            R.id.rlInterested -> {
                //status 2 for Banned
                if (getIntDataFromPreferences(Constants.PREFERENCE_KEY_EMPLOYEE_STATUS) == 2) {
                    onInfo(resources.getString(R.string.employee_ban_message))
                } else {
                    if(binding.tv.text.toString()== getString(R.string.schedule_interview)){
                        val applicantsItem = ApplicantsItem()
                        applicantsItem.worker_id  = workerId
                        applicantsItem.jobId = jobId
                        applicantsItem.employer_id = getIntDataFromPreferences(Constants.PREFERENCE_KEY_ID)
                        applicantsItem.name = name
                        applicantsItem.image = image
                        applicantsItem.ageAndNationality = ageNationality
                     //   Log.e(TAG, "interview job id "+applicantsItem.name)
                        resultLauncher.launch(
                            SelectInterviewDateActivity.intent(
                                this@ProfileActivity, applicantItem = applicantsItem, fromMatch = false
                            )
                        )
                        startAct(this@ProfileActivity)
                    }
                    else if (isAlreadyInterested == 1 && !fromCandidate) {
                        val requestBuilder = RequestBuilder()
                        requestBuilder.job_id = jobId
                        requestBuilder.worker_id = workerId
                        interestedProfile(requestBuilder)
                    }
                    else if(isAlreadyInterested==1){
                        val requestBuilder = RequestBuilder()
                        requestBuilder.job_id = jobId
                        requestBuilder.worker_id = workerId
                        interestedProfile(requestBuilder)
                    } else{
                        if (isFromApplied) {
                            val requestBuilder = RequestBuilder()
                            requestBuilder.job_id = jobId
                            requestBuilder.worker_id = workerId
                            interestedProfile(requestBuilder)
                        } else {
                            if (Utils.isNetworkAvailableWithoutMessage(this)) {
                                getActiveJobs()
                            }
                        }
                    }
                }
            }
            R.id.txtElderlyCare ->{
                TransitionManager.beginDelayedTransition(binding.llMain) // Use the root view group
                if (binding.rvElderlyCare.isVisible) {
                    val img: Drawable? =ContextCompat.getDrawable(this, R.drawable.ic_arrow_down)
                    binding.txtElderlyCare.setCompoundDrawablesWithIntrinsicBounds(null,
                        null, img, null)
                    binding.rvElderlyCare.visibility = View.GONE
                    binding.ageTxtElderly.visibility = View.GONE
                    binding.hasCaredElderly.visibility = View.GONE
                    binding.expTxtElderly.visibility = View.GONE
                }else{
                    val img: Drawable? =ContextCompat.getDrawable(this, R.drawable.ic_arrow_cal_down)
                    binding.txtElderlyCare.setCompoundDrawablesWithIntrinsicBounds(null,
                        null, img, null)
                        binding.rvElderlyCare.visibility = View.VISIBLE
                        binding.ageTxtElderly.visibility = View.VISIBLE
                        binding.hasCaredElderly.visibility = View.VISIBLE
                        binding.expTxtElderly.visibility = View.VISIBLE
                        binding.rvElderlyCare.visibility = View.VISIBLE

                }
            }
            R.id.txtHouseHoldChores ->{
                TransitionManager.beginDelayedTransition(binding.llMain) // Use the root view group
                if (binding.rvHouseholdCare.isVisible) {
                    val img: Drawable? =ContextCompat.getDrawable(this, R.drawable.ic_arrow_down)
                    binding.txtHouseHoldChores.setCompoundDrawablesWithIntrinsicBounds(null,
                        null, img, null)
                    binding.rvHouseholdCare.visibility = View.GONE
                    binding.expHouseHoldChores.visibility = View.GONE
                }else{
                    val img: Drawable? =ContextCompat.getDrawable(this, R.drawable.ic_arrow_cal_down)
                    binding.txtHouseHoldChores.setCompoundDrawablesWithIntrinsicBounds(null,
                        null, img, null)
                        binding.rvHouseholdCare.visibility = View.VISIBLE
                        binding.expHouseHoldChores.visibility = View.VISIBLE
                }
            }
            R.id.txtBabyAge ->{
                TransitionManager.beginDelayedTransition(binding.llMain) // Use the root view group

                if (binding.rvChildAge.isVisible) {

                    val img: Drawable? =ContextCompat.getDrawable(this, R.drawable.ic_arrow_down)
                    binding.txtBabyAge.setCompoundDrawablesWithIntrinsicBounds(null,
                        null, img, null)
                    binding.rvChildAge.visibility = View.GONE
                    binding.rvChildCare.visibility = View.GONE
                    binding.hasCaredBabyCareTxt.visibility = View.GONE
                    binding.expChildCareTxt.visibility = View.GONE

                }else{
                    val img: Drawable? =ContextCompat.getDrawable(this, R.drawable.ic_arrow_cal_down)
                    binding.txtBabyAge.setCompoundDrawablesWithIntrinsicBounds(null,
                        null, img, null)

                        binding.rvChildAge.visibility = View.VISIBLE
                        binding.rvChildCare.visibility = View.VISIBLE
                        binding.hasCaredBabyCareTxt.visibility = View.VISIBLE
                        binding.expChildCareTxt.visibility = View.VISIBLE
                }
            }
            R.id.txtShare -> {
                if (!workerResponse.shareLink.isNullOrEmpty()) {
                    shareWorkerProfile(workerResponse.shareLink!!,"worker")
                }else{
                    onInfo(getString(R.string.no_link_found))
                }
            }
        }
    }



    override fun onDialogClick(isOk: Boolean, tag: Int, extraData: MyExtraData) {
        super.onDialogClick(isOk, tag, extraData)
        if (isOk && tag == 1003) {
            if (Utils.isNetworkAvailableWithoutMessage(this)) {
                val requestBuilder = RequestBuilder()
                requestBuilder.job_id = jobId
                requestBuilder.worker_id = workerId
                unInterestedProfile(requestBuilder)
            }
        } else if (isOk && tag == 1002) {
            setResult(1009)
            finish()

//            switchActivity(Intent(this, HomeActivityEmployer::class.java)
//                .putExtra(Constants.INTENT_KEY_DATA_SEVEN, true))
//            endAct(this)
//            finish()
        }
    }

    internal fun scheduleInterview() {
        val item = ApplicantsItem()
        item.jobId = jobId
        item.worker_id = workerResponse.id
        item.employer_id = getIntDataFromPreferences(Constants.PREFERENCE_KEY_ID)
        item.name = name
        item.image = image
        item.ageAndNationality = ageNationality
        resultLauncher.launch(
            Intent(
                this,
                ThankYouActivityNewMatch::class.java
            ).withSerialized(                Constants.INTENT_KEY_DATA,
                item
            )
        )
        startAct(this)
        finish()
    }

    var resultLauncher =
        registerForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
            when (result.resultCode) {
                1003 -> {

                }
            }
        }
    internal fun successDialog() {
        try {
            val inflater = LayoutInflater.from(this)
            val dialogView = inflater.inflate(R.layout.dialog_active_jobs, null)

// 🔤 Apply localized font here
            FontManager.applyLocalizedFont(dialogView, this)
            jobsDialogBuilder =
                androidx.appcompat.app.AlertDialog.Builder(this, R.style.dialog_theme)
            jobsDialogBuilder.setCancelable(true)
            jobsDialogBuilder.setView(dialogView)
            jobAlertDialog = jobsDialogBuilder.create()
            jobAlertDialog.window?.setBackgroundDrawable(Color.TRANSPARENT.toDrawable())
            jobAlertDialog.window?.setDimAmount(0F)
            jobAlertDialog.show()
            val txtCross = jobAlertDialog.findViewById<ImageView>(R.id.txtCross) as ImageView
            val btnNo = jobAlertDialog.findViewById<TextView>(R.id.btnNo) as TextView
            val btnDone = jobAlertDialog.findViewById<TextView>(R.id.btnDone) as TextView
            val recyclerView =
                jobAlertDialog.findViewById<RecyclerView>(R.id.recyclerView) as RecyclerView
            val params =recyclerView.layoutParams as ConstraintLayout.LayoutParams
            if(activeJobsList.size==2) {
                params.height = recyclerView.context.resources.getDimension(R.dimen._100sdp)
                    .toInt() // static height for popup dialog items

            }else{
                params.height = recyclerView.context.resources.getDimension(R.dimen._250sdp)
                    .toInt() // static height for popup dialog items

            }
            val lp = WindowManager.LayoutParams()
            lp.copyFrom(jobAlertDialog.window?.attributes)
            lp.width = WindowManager.LayoutParams.MATCH_PARENT
            lp.height = WindowManager.LayoutParams.MATCH_PARENT
            jobAlertDialog.window?.attributes = lp
            adapterActiveJObs =
                RecyclerViewAdapter(activeJobsList, this, R.layout.item_active_jobs)
            recyclerView.itemAnimator = null
            val layoutManagerOne = LinearLayoutManager(this)
            recyclerView.layoutManager = layoutManagerOne
            recyclerView.adapter = adapterActiveJObs
            txtCross.setOnClickListener {
                jobAlertDialog.dismiss()
            }
            btnNo.setOnClickListener {
                jobAlertDialog.dismiss()
            }
            btnDone.setOnClickListener {
                if (isSelect) {
                    jobAlertDialog.dismiss()
                    val requestBuilder = RequestBuilder()
                    requestBuilder.job_id = jobId
                    requestBuilder.worker_id = workerId
                    interestedProfile(requestBuilder)
                }
            }
        } catch (e: java.lang.Exception) {
            e.reportNonFatal()
        }
    }

    override fun onItemClick(view: View, `object`: BaseModel) {
        if (`object` is FindJobResponseItem) {
            when (view.id) {
                R.id.containerMain -> {
                    isSelect = true
                    jobId = activeJobsList[activeJobsList.indexOf(`object`)].id!!
                    Utils.resetListSelection(activeJobsList)
                    activeJobsList[activeJobsList.indexOf(`object`)].isSelect = true
                    //noinspection NotifyDataSetChanged
                    adapterActiveJObs.notifyDataSetChanged()

                }
            }
        }
    }
}
