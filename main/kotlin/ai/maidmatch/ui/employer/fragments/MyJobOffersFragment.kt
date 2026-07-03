package ai.maidmatch.ui.employer.fragments
import dagger.hilt.android.AndroidEntryPoint

import ai.maidmatch.R
import ai.maidmatch.utils.reportNonFatal
import ai.maidmatch.adapters.RecyclerViewAdapter
import ai.maidmatch.api.request.RequestBuilder
import ai.maidmatch.api.response.InternalStatus
import ai.maidmatch.base.BaseFragment
import ai.maidmatch.databinding.FragmentMyJobOffersBinding
import ai.maidmatch.interfaces.OnItemClickListener
import ai.maidmatch.models.AccountManagerResponse
import ai.maidmatch.models.BaseModel
import ai.maidmatch.models.EmployeeItem
import ai.maidmatch.models.InterviewLocation
import ai.maidmatch.models.JobOfferItem
import ai.maidmatch.models.MyExtraData
import ai.maidmatch.models.RolesResponse
import ai.maidmatch.`object`.Constants
import ai.maidmatch.`object`.Constants.INTENT_KEY_DATA
import ai.maidmatch.`object`.Constants.INTENT_KEY_DATA_FIVE
import ai.maidmatch.`object`.Constants.INTENT_KEY_DATA_FOUR
import ai.maidmatch.`object`.Constants.INTENT_KEY_DATA_TWO
import ai.maidmatch.`object`.DataStoreUtils.getIntDataFromPreferences
import ai.maidmatch.`object`.DataStoreUtils.getStringDataFromPreferences
import ai.maidmatch.`object`.DataStoreUtils.putBooleanDataInPreferences
import ai.maidmatch.`object`.DataStoreUtils.putIntDataInPreferences
import ai.maidmatch.`object`.DataStoreUtils.putStringDataInPreferences
import ai.maidmatch.`object`.FontManager
import ai.maidmatch.`object`.JsonUtil
import ai.maidmatch.`object`.TAG
import ai.maidmatch.ui.employer.activities.EditJobActivity
import ai.maidmatch.ui.employer.activities.HelperStartDateActivity
import ai.maidmatch.ui.employer.activities.HomeActivityEmployer
import ai.maidmatch.ui.worker.activities.ThankYouOrNextStepActivity
import ai.maidmatch.utils.Utils
import ai.maidmatch.utils.observeResource
import ai.maidmatch.viewmodel.ApiViewModel
import ai.maidmatch.viewmodel.UserViewModel
import android.app.Dialog
import android.content.DialogInterface
import android.content.Intent
import android.graphics.Color
import android.os.Bundle
import android.util.Log
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.view.Window
import android.view.WindowManager
import android.widget.EditText
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.RelativeLayout
import android.widget.TextView
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.widget.AppCompatTextView
import androidx.constraintlayout.widget.ConstraintLayout
import androidx.core.content.ContextCompat
import androidx.core.graphics.drawable.toDrawable
import androidx.core.view.isVisible
import androidx.databinding.DataBindingUtil
import androidx.lifecycle.ViewModelProvider
import androidx.recyclerview.widget.DefaultItemAnimator
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.google.android.material.card.MaterialCardView
import kotlinx.serialization.json.Json

@AndroidEntryPoint
class MyJobOffersFragment:BaseFragment(), OnItemClickListener<BaseModel> {

    lateinit var binding: FragmentMyJobOffersBinding
    lateinit var adapter: RecyclerViewAdapter<BaseModel>
    private lateinit var jobFilterAdapter: RecyclerViewAdapter<BaseModel>
    var linearLayoutManager: LinearLayoutManager? = null
    var list: ArrayList<JobOfferItem> = ArrayList()
    internal lateinit var filterList: ArrayList<RolesResponse>
    var activeList: ArrayList<JobOfferItem> = ArrayList()
    var expiredList: ArrayList<JobOfferItem> = ArrayList()
    internal var officeLocationList: ArrayList<RolesResponse> = ArrayList()
    lateinit var viewModel: ApiViewModel
    lateinit var userModel: UserViewModel
    internal var pageIndexActive = 1
    internal var pageIndexExpired = 1
    var applicantsType = 1
    var pageLimit = Constants.PAGE
    var isLoading = false
    var pastVisibleItems = 0
    var visibleItemCount: Int = 0
    var totalItemCount: Int = 0
    var totalRecordApplied: Int = 0
    var totalRecordMatched: Int = 0
    var jobId: Int = 0
    internal var branchID =57
    internal var jobStatus: Int = 0
    private var nextJobStatus: Int = 0
    var locationId: Int = 0
    private var isJobAdd: Boolean = false
    private var lastSelect = -1
    private lateinit var childAgeDialog: AlertDialog
    private lateinit var childAgeDialogBuilder: AlertDialog.Builder
    lateinit var adapterDialog: RecyclerViewAdapter<BaseModel>
    var linearLayoutManagerDialog: LinearLayoutManager? = null

    private lateinit var managerAlertDialog: AlertDialog
    private var alertType:Int = 1
    var isSelect = false
    var status = 1

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?,
        savedInstanceState: Bundle?): View {
        binding = DataBindingUtil.inflate(inflater, R.layout.fragment_my_job_offers, container, false)
        FontManager.applyLocalizedFont(binding.root, requireContext())
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        init()
    }

    private fun setUpRecyclerView() {
        linearLayoutManager = LinearLayoutManager(context)
        linearLayoutManager!!.isSmoothScrollbarEnabled = true
        binding.recyclerView.layoutManager = linearLayoutManager

        adapter = RecyclerViewAdapter(list, this, R.layout.item_my_job_offers)
        binding.recyclerView.adapter = adapter

        binding.jobFilterRecyclerView.layoutManager = LinearLayoutManager(context, LinearLayoutManager.HORIZONTAL, false)

        jobFilterAdapter = RecyclerViewAdapter(filterList, this, R.layout.item_chip)
        binding.jobFilterRecyclerView.adapter = jobFilterAdapter

    }

    internal fun init() {
        filterList = arrayListOf()

        viewModel = ViewModelProvider(this)[ApiViewModel::class.java]
        observeLoaderAndError(viewModel)
        userModel = ViewModelProvider(this)[UserViewModel::class.java]
        observeLoaderAndError(userModel)

        setUpRecyclerView()
        if (Utils.isNetworkAvailableWithoutMessage(requireContext())) {
            getJobOfferStatus(applicantsType, pageLimit)
        }
        binding.recyclerView.addOnScrollListener(object : RecyclerView.OnScrollListener() {
            override fun onScrolled(recyclerView: RecyclerView, dx: Int, dy: Int) {
                super.onScrolled(recyclerView, dx, dy)
                if (dy > 0) {
                    visibleItemCount = linearLayoutManager!!.childCount
                    totalItemCount = linearLayoutManager!!.itemCount
                    pastVisibleItems = linearLayoutManager!!.findFirstVisibleItemPosition()
                    if (applicantsType == 1) {
                        if (!isLoading && totalRecordApplied > activeList.size) {
                            if ((visibleItemCount + pastVisibleItems) >= totalItemCount) {
                                isLoading = true
                                if (Utils.isNetworkAvailableWithoutMessage(requireContext())) {
                                    getJobOffer(applicantsType, pageLimit,0)
                                }
                            }
                        }
                    } else {
                        if (!isLoading && totalRecordMatched > expiredList.size) {
                            if ((visibleItemCount + pastVisibleItems) >= totalItemCount) {
                                isLoading = true
                                if (Utils.isNetworkAvailableWithoutMessage(requireContext())) {
                                    getJobOffer(applicantsType, pageLimit,0)
                                }
                            }
                        }
                    }

                }
            }
        })
    }

    override fun onItemClick(view: View, `object`: BaseModel) {
        when (`object`) {
            is JobOfferItem -> {
                when (view.id) {
                    R.id.ivRight -> {
                        val dialogView = inflateLocalizedView(requireContext(), R.layout.dialog_child_age)

                        childAgeDialogBuilder = AlertDialog.Builder(requireContext(), R.style.dialog_theme)
                        childAgeDialogBuilder.setCancelable(true)
                        childAgeDialogBuilder.setView(dialogView)
                        childAgeDialog = childAgeDialogBuilder.create()
                        childAgeDialog.window?.setBackgroundDrawable(Color.TRANSPARENT.toDrawable())
                        childAgeDialog.window?.setDimAmount(0F)
                        childAgeDialog.setCanceledOnTouchOutside(true)
                        childAgeDialog.show()
                        val lp = WindowManager.LayoutParams()
                        lp.copyFrom(childAgeDialog.window?.attributes)
                        lp.width = WindowManager.LayoutParams.MATCH_PARENT
                        lp.height = WindowManager.LayoutParams.MATCH_PARENT
                        childAgeDialog.window?.attributes = lp
                        val imvCross = childAgeDialog.findViewById<ImageView>(R.id.imvCross) as ImageView
                        val btnDone = childAgeDialog.findViewById<TextView>(R.id.btnDone) as TextView
                        val relativeLayout = childAgeDialog.findViewById<RelativeLayout>(R.id.relativeLayout) as RelativeLayout
                        val btnNo = childAgeDialog.findViewById<TextView>(R.id.btnNo) as TextView
                        val recyclerView = childAgeDialog.findViewById<RecyclerView>(R.id.recyclerView) as RecyclerView
                        linearLayoutManagerDialog = LinearLayoutManager(binding.root.context)
                        recyclerView.layoutManager = linearLayoutManagerDialog
                        recyclerView.adapter = RecyclerViewAdapter(list, this, R.layout.item_dialog_list_card)

                        relativeLayout.setOnClickListener {
                            childAgeDialog.dismiss()
                        }
                        imvCross.setOnClickListener {
                            childAgeDialog.dismiss()
                        }
                        btnNo.setOnClickListener {
                            childAgeDialog.dismiss()
                        }
                        btnDone.setOnClickListener {
                            childAgeDialog.dismiss()
                        }
                    }
                    R.id.ivArrowAccountManager -> {
                        if(`object`.employer?.officeLocation!=null) {
                            jobStatus = `object`.status!!
                            locationId = `object`.employer.officeLocation
                            jobId = `object`.id!!
                            yesNoOnInfo(
                                resources.getString(R.string.account_manager),
                                resources.getString(R.string.are_you_sure_you_want_to_change_account_managers),
                                resources.getString(R.string.no),
                                resources.getString(R.string.yes),
                                this,
                                1007
                            )
                        }
                    }
                    R.id.btnEdit -> {
                        jobId = `object`.id!!
                        jobStatus = `object`.status!!
                        DialogInterface.OnClickListener { dialog, which ->
                            when (which) {
                                DialogInterface.BUTTON_POSITIVE -> {
                                    dialog.dismiss()

                                    if (Utils.isNetworkAvailableWithoutMessage(requireContext())) {
                                        if(jobStatus==7) {
                                            //  requestBuilder.status = jobStatus
                                            val requestBuilder = RequestBuilder()

                                            requestBuilder.type = "DELETE_JOB_OFFER"
                                            requestBuilder.job_id = jobId
                                            manageJob(requestBuilder, `object`.id)
                                        }
                                    }
                                }
                                DialogInterface.BUTTON_NEGATIVE -> {
                                    dialog.dismiss()
                                }
                            }
                        }
                        when (jobStatus) {
                            6 -> {
                                if (`object`.applicantsType == 1) {
                                    jobOfferResultLauncher.launch(
                                        Intent(
                                            requireContext(),
                                            EditJobActivity::class.java
                                        ).putExtra(INTENT_KEY_DATA, `object`.id)
                                    )
                                    startAct(requireContext())
                                }
                            }
                            7 -> {
                                yesNoOnInfo(
                                    resources.getString(R.string.delete),
                                    resources.getString(R.string.are_you_sure_delete),
                                    resources.getString(R.string.no),
                                    resources.getString(R.string.yes),
                                    this,
                                    1005)
                            }
                            else -> {
                                yesNoOnInfo(
                                    resources.getString(R.string.cancel_offer),
                                    resources.getString(R.string.are_you_sure_cancel),
                                    resources.getString(R.string.no),
                                    resources.getString(R.string.yes),
                                    this,
                                    1005)
                            }
                        }
                    }
                    R.id.btnCancelOffer -> {

                        jobId = `object`.id!!
                        jobStatus = `object`.status!!

                        when (jobStatus) {
                            6 -> {
                                alertType=1
                                yesNoOnInfo(
                                    resources.getString(R.string.reactivate_offer),
                                    resources.getString(R.string.would_you_like_to_reactivate_your_Job_offer),
                                    resources.getString(R.string.no),
                                    resources.getString(R.string.yes),
                                    this,
                                    1004)
                            }
                            else -> {
                                if (`object`.applicantsType == 1) {
                                    jobOfferResultLauncher.launch(
                                        Intent(
                                            requireContext(),
                                            EditJobActivity::class.java
                                        ).putExtra(INTENT_KEY_DATA, `object`.id)
                                    )
                                    startAct(requireContext())
                                }
                            }
                        }
                    }
                    R.id.ivArrowInterviewLocation -> {
                        jobStatus = `object`.status!!
                        jobId = `object`.id!!
                        yesNoOnInfo(
                            resources.getString(R.string.change_location),
                            resources.getString(R.string.are_you_sure_want_to_change_office_location),
                            resources.getString(R.string.no),
                            resources.getString(R.string.yes),
                            this,
                            1006)
                    }
                    R.id.ivArrowOfferExpires -> {
                        jobId = `object`.id!!
                        if (`object`.status == 4) {
                            alertType = 2
                            yesNoOnInfo(
                                resources.getString(R.string.extend_offer),
                                resources.getString(R.string.extend_job_offer_message),
                                resources.getString(R.string.no),
                                resources.getString(R.string.yes),
                                this,
                                1004)
                        }
                    }
                }
            }
            is RolesResponse -> {
                when (view.id) {
                    R.id.containerMain -> {
                        jobStatus = `object`.id

                        if (lastSelect in filterList.indices) {
                            filterList[lastSelect].isSelect = false
                            // Use post to avoid potential RecyclerView modification issues
                            binding.jobFilterRecyclerView.post {
                                    jobFilterAdapter.notifyItemChanged(lastSelect)
                            }
                        }

                        val index = filterList.indexOf(`object`)
                        if (index != -1) {
                            filterList[index].isSelect = true
                            lastSelect = index
                            binding.jobFilterRecyclerView.post {
                                jobFilterAdapter.notifyItemChanged(lastSelect)
                                centerItemAtPosition(lastSelect)
                            }
                        }

                        // Clear lists before loading new data
                        list = ArrayList()
                        activeList.clear()
                        expiredList.clear()

                        getJobOffer(applicantsType, pageLimit, jobStatus)
                    }

                    R.id.containerMain2 -> {
                        val selectedIndex = officeLocationList.indexOf(`object`)
                        if (selectedIndex != -1) {
                            branchID = officeLocationList[selectedIndex].id
                            isSelect = true

                            // Update selection state: only the selected item is true
                            officeLocationList.forEachIndexed { index, item ->
                                item.isSelect = index == selectedIndex
                            }

                            // Refresh the entire adapter — consider using DiffUtil for performance
                            adapterDialog.notifyDataSetChanged()
                        }
                    }
                }
            }
            else -> {
                @Suppress("CAST_NEVER_SUCCEEDS")
                `object` as AccountManagerResponse
                when (view.id) {
                    R.id.containerMain -> {
                        if (managerAlertDialog.isShowing) {
                            managerAlertDialog.dismiss()
                        }

                        if (Utils.isNetworkAvailableWithoutMessage(requireContext())) {
                            val requestBuilder = RequestBuilder().apply {
                                job_id = jobId
                                account_manager_id = `object`.id
                            }
                            changeManager(requestBuilder)
                        }
                    }
                }
            }

        }
    }

    override fun onDialogClick(isOk: Boolean, tag: Int, extraData: MyExtraData) {
        super.onDialogClick(isOk, tag, extraData)
        if (isOk && tag == 1006) {
            showInterviewLocationDialog()
        }else if(isOk && tag == 1004) {
            jobOfferResultLauncher.launch(
                Intent(requireContext(), EditJobActivity::class.java)
                .putExtra(INTENT_KEY_DATA, jobId)
                .putExtra(INTENT_KEY_DATA_TWO, true)
                .putExtra(Constants.INTENT_KEY_DATA_THREE, alertType))
            startAct(requireContext())
        }
        else if(isOk && tag == 1007) {
            showAccountManagerDialog()
        }
        else if (isOk && tag == 1005) {
            if (Utils.isNetworkAvailableWithoutMessage(requireContext())) {
                val requestBuilder = RequestBuilder()
                if(jobStatus==7) {
                    requestBuilder.job_id = jobId
                    //  requestBuilder.status = jobStatus
                    requestBuilder.type = "DELETE_JOB_OFFER"
                }else{
                    requestBuilder.job_id = jobId
                    requestBuilder.type ="CLOSE_JOB_OFFER"
                }

                manageJob(requestBuilder, jobId)
            }
            /* if (Utils.isNetworkAvailableWithoutMessage(this)) {
                 val requestBuilder = RequestBuilder()
                 requestBuilder.status = 1
                 manageJob(requestBuilder, jobId)
             }*/


        }
    }

    override fun onClick(view: View?) {
        super.onClick(view)
        when (view?.id) {
            R.id.tvRight -> {
                //status 2 for Banned
                if (getIntDataFromPreferences(Constants.PREFERENCE_KEY_EMPLOYEE_STATUS,requireContext()) == 2) {
                    onInfo(resources.getString(R.string.employee_ban_message))
                } else {
                    putIntDataInPreferences(Constants.NEW_JOB_OFFER_ID,-1,requireContext())
                    if(binding.constraint.isVisible) {
                        putBooleanDataInPreferences(Constants.SIGN_UP_JOB_OFFER,false,requireContext())
                    }
                    jobOfferResultLauncher.launch(
                        Intent(
                            requireContext(),
                            HelperStartDateActivity::class.java
                        )
                    )
                    startAct(requireContext())
                }
            }
            R.id.btnContinue -> {
                //status 2 for Banned
                if (getIntDataFromPreferences(Constants.PREFERENCE_KEY_EMPLOYEE_STATUS,requireContext()) == 2) {
                    onInfo(resources.getString(R.string.employee_ban_message))
                } else {
                    putIntDataInPreferences(Constants.NEW_JOB_OFFER_ID,-1,requireContext())
                    putBooleanDataInPreferences(Constants.SIGN_UP_JOB_OFFER,false,requireContext())
                    jobOfferResultLauncher.launch(
                        Intent(
                            requireContext(),
                            HelperStartDateActivity::class.java
                        ).putExtra(INTENT_KEY_DATA_TWO,true)
                    )
                    startAct(requireContext())
                }
            }
        }
    }
  private fun centerItemAtPosition(position: Int) {
        val layoutManager = binding.jobFilterRecyclerView.layoutManager as LinearLayoutManager
        val view = layoutManager.findViewByPosition(position)

        view?.let {
            val parentWidth = binding.jobFilterRecyclerView.width
            val itemWidth = it.width
            val offset = (parentWidth / 2) - (itemWidth / 2)
            layoutManager.scrollToPositionWithOffset(position, offset)
        }
    }
    private fun getJobOfferStatus(type: Int, limit: Int) {
        val pageNo: Int = if (type == 1) {
            pageIndexActive
        } else {
            pageIndexExpired
        }
        viewModel.myJobOffer(requireActivity(), pageNo, limit, 0)
            .observe(viewLifecycleOwner) {
                when (it.internalStatus) {
                    InternalStatus.LOADING -> {
                        binding.shimmerLayout.visibility = View.VISIBLE
                        binding.shimmerLayout.startShimmer()
                    }
                    InternalStatus.SUCCESS -> {
                        binding.shimmerLayout.stopShimmer()
                        binding.shimmerLayout.visibility = View.GONE
                        if (it.data?.status != null) {
                            if (it.data.status!!) {
                                isRefresh = false
                                isJobAdd = it.data.dataObject!!.jobs?.isJobAdd == 1
                                if (isJobAdd) {
                                    if (activity is HomeActivityEmployer) {
                                        (activity as HomeActivityEmployer).binding.toolbarLayout.tvRight.visibility = View.VISIBLE
                                        (activity as HomeActivityEmployer).binding.toolbarLayout.tvRight.text =getString(R.string._New)
                                        (activity as HomeActivityEmployer).binding.toolbarLayout.tvRight.setOnClickListener(this)
                                    }
                                }
                                else {
                                    if (activity is HomeActivityEmployer) {
                                        (activity as HomeActivityEmployer).binding.toolbarLayout.tvRight.visibility =
                                            View.GONE
                                    }
                                }
                                if(filterList.isEmpty()) {
                                        lastSelect = 0

                                        it.data.dataObject!!.jobStatus?.forEach { item ->
                                            val value = RolesResponse()
                                            value.name = item.name
                                            value.id = item.id
                                            filterList.add(value)
                                        }
                                        if(filterList.isNotEmpty()) {
                                            if (filterList.size == 1) {
                                                binding.jobFilterRecyclerView.visibility = View.GONE
                                            } else {
                                                filterList[0].isSelect = true
                                                lastSelect = 0
                                                jobFilterAdapter.notifyItemChanged(lastSelect)
                                            }
                                            activity?.runOnUiThread {
                                                if (isAdded) {
                                                    //noinspection NotifyDataSetChanged
                                                    jobFilterAdapter.notifyDataSetChanged()
                                                }
                                            }
                                            getJobOffer(applicantsType, pageLimit, filterList[0].id)
                                        }
                                        else{
                                          if(!isLoading) {
                                                binding.recyclerView.visibility = View.GONE
                                              if (activeList.isEmpty() && expiredList.isEmpty()) {
                                                binding.constraint.visibility = View.VISIBLE

                                                binding.btnContinue.setOnClickListener(this)
                                           }
                                        }
                                     }
                                 }
                                if (getStringDataFromPreferences(Constants.PREFERENCE_KEY_USER_DATA,requireContext()).isNotEmpty()) {
                                    val jsonString = getStringDataFromPreferences(Constants.PREFERENCE_KEY_USER_DATA, requireContext())
                                    val jsonRaw = Json { ignoreUnknownKeys = true }
                                    val employeeItem = jsonRaw.decodeFromString<EmployeeItem>(jsonString)
                                    if (!it.data.dataObject!!.jobs?.data.isNullOrEmpty() && it.data.dataObject?.jobs?.data?.get(
                                            0
                                        )?.csOwnerInfo != null && it.data.dataObject?.jobs?.data?.get(0)?.csOwnerInfo?.userId != null
                                    ) {
                                        employeeItem.csOwnerInfo?.userId =
                                            it.data.dataObject!!.jobs?.data?.get(0)!!.csOwnerInfo!!.userId
                                        employeeItem.csOwnerInfo?.staffImage =
                                            it.data.dataObject?.jobs?.data?.get(0)!!.csOwnerInfo!!.staffImage
                                        employeeItem.csOwnerInfo?.name =
                                            it.data.dataObject?.jobs?.data?.get(0)!!.csOwnerInfo!!.name
                                        employeeItem.csOwnerInfo?.surname =
                                            it.data.dataObject?.jobs?.data?.get(0)!!.csOwnerInfo!!.surname
                                        val interviewLocation = InterviewLocation()
                                        interviewLocation.id =
                                            it.data.dataObject?.jobs?.data?.get(0)!!.employer!!.officeLocationInfo?.id
                                        interviewLocation.name =
                                            it.data.dataObject?.jobs?.data?.get(0)!!.employer!!.officeLocationInfo?.name

                                        employeeItem.csOwnerInfo?.interviewLocation = interviewLocation

                                        val json = JsonUtil.instance.encodeToString(employeeItem)
                                        putStringDataInPreferences(Constants.PREFERENCE_KEY_USER_DATA, json, requireContext())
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
                        binding.shimmerLayout.stopShimmer()
                        binding.shimmerLayout.visibility = View.GONE
                        Log.e(TAG, "job offer s::"+it.exception)
                        processError(it.errorMessage, it.exception, it.statusCode)
                    }

                    InternalStatus.IDLE -> {
    // no-op
}
                }
            }
    }
    var isRefresh = false
    internal fun getJobOffer(type: Int, limit: Int, status:Int) {
        val pageNo: Int = if (type == 1) {
            pageIndexActive
        } else {
            pageIndexExpired
        }
        viewModel.myJobOffer(requireActivity(), pageNo, limit, status)
            .observe(viewLifecycleOwner) {
                when (it.internalStatus) {
                    InternalStatus.LOADING -> {
                        binding.shimmerLayout.visibility = View.VISIBLE
                        binding.shimmerLayout.startShimmer()
                    }
                    InternalStatus.SUCCESS -> {
                        binding.shimmerLayout.stopShimmer()
                        binding.shimmerLayout.visibility = View.GONE
                        if (it.data?.status != null) {
                            if (it.data.status!!) {
                                if (!it.data.dataObject!!.jobs?.data.isNullOrEmpty()) {

                                    if (!isLoading && status>0) {
                                        list = ArrayList()
                                        activeList.clear()
                                        expiredList.clear()
                                    }
                                    if(it.data.dataObject!!.jobs?.data?.size==1){
                                        if(filterList.size>1) {
                                            nextJobStatus = filterList[0].id
                                        }
                                    }
                                    else{
                                        nextJobStatus =0
                                    }
                                    if (applicantsType == 1) {
                                        if(it.data.dataObject!!.jobs?.total!=null) {
                                            totalRecordApplied =
                                                it.data.dataObject!!.jobs?.total!!
                                            pageIndexActive += 1
                                        }

                                        activeList.addAll(it.data.dataObject!!.jobs?.data!!)
                                        for (item in activeList) {
                                            item.applicantsType = applicantsType
                                        }
                                        list = ArrayList(list).apply { addAll(activeList) }

                                    }
                                    else {
                                        pageIndexExpired += 1
                                        if(it.data.dataObject!!.jobs?.total!=null) {
                                            totalRecordMatched =
                                                it.data.dataObject!!.jobs!!.total!!
                                        }
                                        expiredList.addAll(it.data.dataObject!!.jobs!!.data!!)
                                        for (item in expiredList) {
                                            item.applicantsType = applicantsType
                                        }
                                        list = ArrayList(list).apply { addAll(expiredList) }
                                    }

                                    activity?.runOnUiThread {
                                        if (isAdded) {
                                            //noinspection NotifyDataSetChanged
                                            adapter.submitList(list)
                                        }
                                    }
                                  //    // Log.e(TAG, "job offer>> "+list.get(0).employer?.officeLocation)
                                    if(filterList.isEmpty()) {
                                        lastSelect = 0

                                        it.data.dataObject!!.jobStatus?.forEach { item ->
                                            val value = RolesResponse()
                                            value.name = item.name
                                            value.id = item.id
                                            if(jobStatus== value.id){
                                                value.isSelect = true
                                            }
                                            filterList.add(value)
                                        }
                                        if(filterList.size==1) {
                                            binding.jobFilterRecyclerView.visibility= View.GONE
                                        }
                                    }
                                    activity?.runOnUiThread {
                                        if (isAdded) {
                                            binding.jobFilterRecyclerView.itemAnimator = null
                                            //noinspection NotifyDataSetChanged
                                            jobFilterAdapter.notifyDataSetChanged()
                                            binding.jobFilterRecyclerView.itemAnimator = DefaultItemAnimator()
                                        }
                                    }
                                    isLoading = false
                                    binding.recyclerView.visibility = View.VISIBLE
                                    binding.constraint.visibility = View.GONE

                                }
                                else if(nextJobStatus!=0){
                                   //   // Log.e(TAG, "my job offer status 2>> "+nextJobStatus)
                                    getJobOffer(applicantsType, pageLimit,nextJobStatus)
                                }
                                else{
                                    if (!isLoading) {
                                        binding.recyclerView.visibility = View.GONE
                                        if (activeList.isEmpty() && expiredList.isEmpty() ) {
                                            binding.constraint.visibility = View.VISIBLE
                                             binding.btnContinue.setOnClickListener(this)
                                        }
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
                            if(isRefresh){
                                getJobOfferStatus(applicantsType, pageLimit)
                            }
                        }
                    }
                    InternalStatus.ERROR -> {
                       // enableLoadingBar(false)
                        binding.shimmerLayout.stopShimmer()
                        binding.shimmerLayout.visibility = View.GONE
                          // Log.e(TAG, "job offer::"+it.exception)
                        processError(it.errorMessage, it.exception, it.statusCode)
                    }

                    InternalStatus.IDLE -> {
    // no-op
}
                }
            }
    }

    internal var jobOfferResultLauncher =
        registerForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
            when (result.resultCode) {
                1001 -> {
                    if (Utils.isNetworkAvailableWithoutMessage(requireContext())) {
                        pageIndexExpired = 1
                        pageIndexActive = 1
                        list = ArrayList()
                        activeList.clear()
                        expiredList.clear()
                    }
                }
                1003 -> {
                      // Log.e(TAG, "job status"+jobStatus)
                    if (Utils.isNetworkAvailableWithoutMessage(requireContext())) {
                        pageIndexExpired = 1
                        pageIndexActive = 1
                        list = ArrayList()
                        activeList.clear()
                        expiredList.clear()
                        getJobOffer(applicantsType, pageLimit,jobStatus)
                    }
                }
            }
        }

}
