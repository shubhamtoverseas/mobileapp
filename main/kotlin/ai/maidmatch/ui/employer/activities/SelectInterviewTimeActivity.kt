package ai.maidmatch.ui.employer.activities
import dagger.hilt.android.AndroidEntryPoint
import ai.maidmatch.utils.setBackgroundRes

import ai.maidmatch.R
import ai.maidmatch.adapters.RecyclerViewAdapter
import ai.maidmatch.api.request.InterviewRequest
import ai.maidmatch.api.request.RequestBuilder
import ai.maidmatch.base.BaseActivity
import ai.maidmatch.databinding.ActivitySelectInterviewTimeBinding
import ai.maidmatch.interfaces.OnItemClickListener
import ai.maidmatch.models.ApplicantsItem
import ai.maidmatch.models.BaseModel
import ai.maidmatch.models.InterviewRequestResponse
import ai.maidmatch.models.InterviewSlotResponse
import ai.maidmatch.models.RolesResponse
import ai.maidmatch.`object`.Constants
import ai.maidmatch.`object`.FontManager
import ai.maidmatch.`object`.IntentSerializationHelper.serializedExtra
import ai.maidmatch.`object`.IntentSerializationHelper.withSerialized
import ai.maidmatch.utils.Utils
import ai.maidmatch.utils.observeResource
import ai.maidmatch.viewmodel.ApiViewModel
import ai.maidmatch.viewmodel.UserViewModel
import android.content.Intent
import android.os.Bundle
import android.view.View
import androidx.activity.OnBackPressedCallback
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.content.ContextCompat
import androidx.databinding.DataBindingUtil
import androidx.lifecycle.ViewModelProvider
import java.util.Calendar
import java.util.TimeZone

@AndroidEntryPoint
class SelectInterviewTimeActivity : BaseActivity(), OnItemClickListener<BaseModel> {

    lateinit var binding: ActivitySelectInterviewTimeBinding
    lateinit var adapter: RecyclerViewAdapter<BaseModel>
    lateinit var viewModel: ApiViewModel
    lateinit var userModel: UserViewModel
    var timeSlotList: ArrayList<InterviewSlotResponse> = arrayListOf()

    private var interviewDayList: ArrayList<RolesResponse> = arrayListOf()
    private var selectedMonth: Int = 0
    private var selectedYear: Int = 0
    private var lastSelectedPos: Int = -1
    var request = InterviewRequest()
    var applicantItem = ApplicantsItem()
    var interviewDay: Int = 0
    private var fromMatch = false
    var jobId = 0

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = DataBindingUtil.setContentView(this, R.layout.activity_select_interview_time)
        FontManager.applyLocalizedFont(binding.root,this)
        statusBarColor(R.color.white)
        setToolbar()
        setUpRecyclerView()
        Utils.setUpNextButton(
            binding.layoutNext.btnNext,
            getString(R.string.next),
            binding.layoutNext.tvErrorMain,
            resources.getString(R.string.please_select_interview_time)
        )
        binding.layoutNext.btnNext.setTextColor(
            ContextCompat.getColor(
                this@SelectInterviewTimeActivity,
                R.color._C6C6C6
            )
        )
        binding.layoutNext.btnNext.setBackgroundRes(R.drawable.drawable_edittext_gray_round)

        onBackPressedDispatcher.addCallback(this,onBackPressedCallback)
    }

    private val onBackPressedCallback = object : OnBackPressedCallback(true) {
        override fun handleOnBackPressed() {
            finish()
        }
    }

    private fun setToolbar() {
        if (intent.hasExtra(Constants.INTENT_KEY_DATA)) {
            request = intent.serializedExtra<InterviewRequest>(Constants.INTENT_KEY_DATA)!!
        }
        if (intent.hasExtra(Constants.INTENT_KEY_DATA_TWO)) {
            applicantItem = intent.serializedExtra<ApplicantsItem>(Constants.INTENT_KEY_DATA_TWO)!!
            request.worker_id = applicantItem.worker_id
            request.job_id = applicantItem.jobId
            request.interview_id = applicantItem.interview_id
        }
        if (intent.hasExtra(Constants.INTENT_KEY_DATA_FOUR)) {
            fromMatch = intent.getBooleanExtra(Constants.INTENT_KEY_DATA_FOUR,false)
        }
        if (intent.hasExtra(Constants.INTENT_KEY_DATA_THREE)) {
            interviewDay = intent.getIntExtra(Constants.INTENT_KEY_DATA_THREE,0)
        }

        binding.toolBar.ivBack.visibility = View.VISIBLE
        binding.toolBar.tvTitle.text = getString(R.string.select_interview_date_time)

        if(fromMatch){
            binding.toolBar.tvTitle.text = getString(R.string.reschedule_request)
        }
        viewModel = ViewModelProvider(this)[ApiViewModel::class.java]
        observeLoaderAndError(viewModel)
        userModel = ViewModelProvider(this)[UserViewModel::class.java]
        observeLoaderAndError(userModel)

        if (Utils.isNetworkAvailableWithoutMessage(this)) {
            val requestBuilder = RequestBuilder()
            requestBuilder.worker_id = applicantItem.worker_id
            workerInterviewDay(requestBuilder)
        }
    }

    private fun setUpRecyclerView() {
        adapter = RecyclerViewAdapter(timeSlotList, this, R.layout.item_select_interview_time)
        binding.recyclerView.setAdapter(adapter)
    }

    override fun onClick(view: View?) {
        super.onClick(view)
        when (view?.id) {
            R.id.ivBack -> {
               finish()
            }
            R.id.btnNext -> {
                if (lastSelectedPos != -1) {
                    binding.layoutNext.tvErrorMain.visibility = View.GONE
                    goToNextScreen()
                } else {
                    binding.layoutNext.tvErrorMain.visibility = View.VISIBLE
                }
            }
        }
    }

    override fun onItemClick(view: View, `object`: BaseModel) {
        if (`object` is InterviewSlotResponse) {
            when (view.id) {
                R.id.card1 -> {
                    // If available and not already selected
                    if (`object`.count!! == 0 && !`object`.isSelect) {
                        binding.layoutNext.tvErrorMain.visibility = View.GONE
                        `object`.isSelect = true
                        if (lastSelectedPos != -1) {
                            timeSlotList[lastSelectedPos].isSelect = false
                            adapter.notifyItemChanged(lastSelectedPos)
                        }
                        request.interview_time = `object`.slot
                        lastSelectedPos = timeSlotList.indexOf(`object`)
                        adapter.notifyItemChanged(lastSelectedPos)
                        binding.layoutNext.btnNext.setTextColor(
                            ContextCompat.getColor(
                                this@SelectInterviewTimeActivity,
                                R.color.white
                            )
                        )
                        binding.layoutNext.btnNext.setBackgroundRes(R.drawable.drawable_button_bg)
                    }
                    // If unavailable but count > 0, highlight as grey
                    else if (`object`.available == 1 && `object`.count > 4) {
                        // Optionally: set a property to control UI
                        `object`.forceGray = true // (add `var isGreyed: Boolean = false` in your model)
                        val pos = timeSlotList.indexOf(`object`)
                        adapter.notifyItemChanged(pos)
                        binding.layoutNext.btnNext.setTextColor(
                            ContextCompat.getColor(
                                this@SelectInterviewTimeActivity,
                                R.color.grey
                            )
                        )
                        binding.layoutNext.btnNext.setBackgroundRes(R.drawable.drawable_button_bg_grey)
                    }
                }
            }
        }
    }

    private fun getSlots(request: RequestBuilder) {
        viewModel.slotsList(this, request)
            .observeResource(this) {
                        if (it.data?.status != null) {
                            if (it.data.status!!) {
                                if (it.data.dataObject!!.isNotEmpty()) {
                                    timeSlotList.clear()
                                    timeSlotList.addAll(it.data.dataObject!!)
                                    //noinspection NotifyDataSetChanged
                                    adapter.notifyDataSetChanged()
                                } else {
                                    binding.recyclerView.visibility = View.GONE
                                }
                            } else {
                                onInfo(it.data.message!!)
                            }
                        }
            }
    }

    private fun getSlotUsingDate(date: String) {
        if (Utils.isNetworkAvailableWithoutMessage(this)) {
            val requestBuilder = RequestBuilder()
            request.interview_date = date
            requestBuilder.interview_date = date
            requestBuilder.time_zone =  TimeZone.getDefault().id
            requestBuilder.interview_id = request.interview_id
            getSlots(requestBuilder)
        }
    }

    var resultLauncher =
        registerForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
            if (result.resultCode == 1009) {
                setResult(result.resultCode)
                finish()
            } else if (result.resultCode == 1008) {
                if (result.data!!.hasExtra(Constants.INTENT_KEY_DATA)) {
                    val data = result.data!!.serializedExtra<InterviewRequestResponse>(Constants.INTENT_KEY_DATA)!!
                    val intent = Intent()
                    intent.withSerialized(Constants.INTENT_KEY_DATA, data)
                    setResult(1008, intent)
                    finish()
                }
            } else if (result.resultCode == 1007) {
                if (result.data!!.hasExtra(Constants.INTENT_KEY_DATA)) {
                    val data =
                        result.data!!.serializedExtra<InterviewRequestResponse>(Constants.INTENT_KEY_DATA)!!
                    val intent = Intent()
                    intent.withSerialized(Constants.INTENT_KEY_DATA, data)
                    setResult(1007, intent)
                    finish()
                }

            }
        }

    private fun goToNextScreen() {

        resultLauncher.launch(
            Intent(
                this,
                InterviewLocationActivity::class.java)
                .putExtra(Constants.INTENT_KEY_DATA_THREE, request.interview_date)
                .putExtra(Constants.INTENT_KEY_DATA_TWO, request.interview_time)
                .withSerialized(Constants.INTENT_KEY_DATA, applicantItem)
                .putExtra(Constants.INTENT_KEY_DATA_FOUR,fromMatch)//from applicants screen on match
        )
        startAct(this)
    }
     private fun workerInterviewDay(requestBuilder: RequestBuilder) {
        viewModel.workerInterviewDay(requestBuilder, this).observeResource(this) {
                    if (it.data?.status != null) {
                        if (Utils.isNetworkAvailableWithoutMessage(this)) {

                            val c = Calendar.getInstance()
                            selectedYear = c[Calendar.YEAR]
                            selectedMonth = c[Calendar.MONTH] + 1
                            requestBuilder.interview_month = selectedMonth
                            requestBuilder.interview_year = selectedYear
                            getSlotUsingDate(request.interview_date.toString())
                        }
                        if (it.data.status!!) {
                            interviewDayList.clear()
                            interviewDayList.addAll(it.data.dataObject!!)
                        } else {
                            onInfo(it.data.message)
                        }
                    }
        }
    }
}
