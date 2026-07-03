package ai.maidmatch.ui.worker.activities
import dagger.hilt.android.AndroidEntryPoint

import ai.maidmatch.R
import ai.maidmatch.adapters.RecyclerViewAdapter
import ai.maidmatch.api.request.InterviewRequest
import ai.maidmatch.api.request.RequestBuilder
import ai.maidmatch.base.BaseActivity
import ai.maidmatch.databinding.ActivitySelectInterviewTimeBinding
import ai.maidmatch.interfaces.OnItemClickListener
import ai.maidmatch.models.ApplicantsItem
import ai.maidmatch.models.BaseModel
import ai.maidmatch.models.InterviewSlotResponse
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
class SelectInterviewTimeWorkerActivity : BaseActivity(), OnItemClickListener<BaseModel> {

    lateinit var binding: ActivitySelectInterviewTimeBinding
    lateinit var adapter: RecyclerViewAdapter<BaseModel>
    lateinit var viewModel: ApiViewModel
    lateinit var userModel: UserViewModel
    var timeSlotResponse: ArrayList<InterviewSlotResponse> = arrayListOf()

    private var selectedMonth: Int = 0
    private var selectedYear: Int = 0
    private var lastSelectedPos: Int = -1
    var request = InterviewRequest()
    var applicantItem = ApplicantsItem()
    private var fromMatch:Boolean = false
    var interviewDay: Int = 0
    var interviewId =0

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = DataBindingUtil.setContentView(this, R.layout.activity_select_interview_time)
        FontManager.applyLocalizedFont(binding.root,this)
        setToolbar()
        setUpRecyclerView()
        Utils.setUpNextButton(
            binding.layoutNext.btnNext,
            getString(R.string.next),
            binding.layoutNext.tvErrorMain,
            resources.getString(R.string.please_select_interview_time)
        )
        onBackPressedDispatcher.addCallback(this,onBackPressedCallback)
    }
    private val onBackPressedCallback = object : OnBackPressedCallback(true) {
        override fun handleOnBackPressed() {
            finish()
        }
    }

    private fun setToolbar() {
        request = intent.serializedExtra(Constants.INTENT_KEY_DATA) ?: InterviewRequest()
        applicantItem = intent.serializedExtra(Constants.INTENT_KEY_DATA_TWO) ?: ApplicantsItem()
        interviewId = intent.getIntExtra(Constants.INTENT_KEY_DATA_FOUR, 0)
        interviewDay = intent.getIntExtra(Constants.INTENT_KEY_DATA_THREE, 0)
        request.job_id = applicantItem.jobId
        request.worker_id = applicantItem.worker_id


        request.interview_type = 1
        binding.toolBar.apply {
            ivBack.visibility = View.VISIBLE
            tvTitle.text = getString(R.string.select_interview_date_time)
        }
        statusBarColor(R.color.white)

        viewModel = ViewModelProvider(this)[ApiViewModel::class.java].also { observeLoaderAndError(it) }
        userModel = ViewModelProvider(this)[UserViewModel::class.java].also { observeLoaderAndError(it) }

        if (Utils.isNetworkAvailableWithoutMessage(this)) {
            val today = Calendar.getInstance()
            selectedYear = today[Calendar.YEAR]
            selectedMonth = today[Calendar.MONTH] + 1
            getSlotUsingDate(request.interview_date.orEmpty())
        }
    }

    private fun setUpRecyclerView() {
        adapter = RecyclerViewAdapter(timeSlotResponse, this, R.layout.item_select_interview_time)
        binding.recyclerView.adapter = adapter
    }

    override fun onClick(view: View?) {
        super.onClick(view)
        when (view?.id) {
            R.id.ivBack -> finish()
            R.id.btnNext -> handleNextClick()
        }
    }

    private fun handleNextClick() {
        if (lastSelectedPos != -1) {
            binding.layoutNext.tvErrorMain.visibility = View.GONE
            goToNextScreen()
        } else {
            binding.layoutNext.tvErrorMain.visibility = View.VISIBLE
        }
    }

    override fun onItemClick(view: View, `object`: BaseModel) {
        if (`object` is InterviewSlotResponse && view.id == R.id.card1) {
            when {
                `object`.available == 1 && !`object`.isSelect -> selectSlot(`object`)
                `object`.available == 0 && (`object`.count ?: 0) > 0 -> markSlotUnavailable(`object`)
            }
        }
    }

    private fun selectSlot(slot: InterviewSlotResponse) {
        binding.layoutNext.tvErrorMain.visibility = View.GONE
        slot.isSelect = true

        if (lastSelectedPos != -1) {
            timeSlotResponse[lastSelectedPos].isSelect = false
            adapter.notifyItemChanged(lastSelectedPos)
        }

        request.interview_time = slot.slot
        lastSelectedPos = timeSlotResponse.indexOf(slot)
        adapter.notifyItemChanged(lastSelectedPos)

        updateNextButton(enabled = true)
    }

    private fun markSlotUnavailable(slot: InterviewSlotResponse) {
        slot.forceGray = true
        adapter.notifyItemChanged(timeSlotResponse.indexOf(slot))
        updateNextButton(enabled = false)
    }

    private fun updateNextButton(enabled: Boolean) {
        binding.layoutNext.btnNext.apply {
            isEnabled = enabled
            setTextColor(ContextCompat.getColor(this@SelectInterviewTimeWorkerActivity,
                if (enabled) R.color.white else R.color.grey
            ))
            background = ContextCompat.getDrawable(
                this@SelectInterviewTimeWorkerActivity,
                if (enabled) R.drawable.drawable_button_bg else R.drawable.drawable_button_bg_grey
            )
        }
    }

    private fun getSlots(request: RequestBuilder) {
        viewModel.slotsList(this, request).observeResource(this) {
                    val response = it.data ?: return@observeResource
                    if (response.status == true && !response.dataObject.isNullOrEmpty()) {
                        timeSlotResponse.clear()
                        timeSlotResponse.addAll(response.dataObject!!)
                        //noinspection NotifyDataSetChanged
                        adapter.notifyDataSetChanged()
                        binding.recyclerView.visibility = View.VISIBLE
                    } else {
                        binding.recyclerView.visibility = View.GONE
                        response.message?.let(::onInfo)
                    }
        }
    }

    private fun getSlotUsingDate(date: String) {
        if (!Utils.isNetworkAvailableWithoutMessage(this)) return
        val requestBuilder = RequestBuilder().apply {
            interview_date = date
            interview_id = interviewId
            time_zone = TimeZone.getDefault().id
            worker_id = getIntDataFromPreferences(Constants.PREFERENCE_KEY_USER_ID)
        }
        request.interview_date = date
        getSlots(requestBuilder)
    }

    private val resultLauncher =
        registerForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
            setResult(result.resultCode)
            finish()
     }

    private fun goToNextScreen() {
        val intent = if (isLocalWorker()) {
            Intent(this, InterviewLocationWorkerActivity::class.java)
                .putExtra(Constants.INTENT_KEY_DATA_THREE, interviewId)
        } else {
            Intent(this, InterviewRequestActivityWorker::class.java)
                .putExtra(Constants.INTENT_KEY_DATA_THREE, interviewId)
        }.apply {
            withSerialized(Constants.INTENT_KEY_DATA, request)
            withSerialized(Constants.INTENT_KEY_DATA_TWO, applicantItem)
            putExtra(Constants.INTENT_KEY_DATA_FOUR, fromMatch)
        }
        resultLauncher.launch(intent)
        startAct(this)
    }
}
