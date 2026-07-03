package ai.maidmatch.ui.worker.activities
import dagger.hilt.android.AndroidEntryPoint
import ai.maidmatch.utils.setBackgroundRes

import ai.maidmatch.R
import ai.maidmatch.adapters.RecyclerViewAdapter
import ai.maidmatch.api.request.InterviewRequest
import ai.maidmatch.api.request.RequestBuilder
import ai.maidmatch.base.BaseActivity
import ai.maidmatch.calendar.DayDecorator
import ai.maidmatch.calendar.OnDateSelectListener
import ai.maidmatch.calendar.OnMonthChangeListener
import ai.maidmatch.databinding.ActivitySelectInterviewDateBinding
import ai.maidmatch.interfaces.OnItemClickListener
import ai.maidmatch.models.ApplicantsItem
import ai.maidmatch.models.BaseModel
import ai.maidmatch.models.UserModel
import ai.maidmatch.`object`.Constants
import ai.maidmatch.utils.DateTimeUtils
import ai.maidmatch.`object`.FontManager
import ai.maidmatch.`object`.IntentSerializationHelper.serializedExtra
import ai.maidmatch.`object`.IntentSerializationHelper.withSerialized
import ai.maidmatch.utils.Utils
import ai.maidmatch.utils.observeResource
import ai.maidmatch.viewmodel.ApiViewModel
import ai.maidmatch.viewmodel.UserViewModel
import android.annotation.SuppressLint
import android.content.Intent
import android.graphics.drawable.Drawable
import android.os.Bundle
import android.text.format.DateUtils
import android.view.View
import androidx.activity.OnBackPressedCallback
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.content.ContextCompat
import androidx.core.view.isVisible
import androidx.databinding.DataBindingUtil
import androidx.lifecycle.ViewModelProvider
import androidx.recyclerview.widget.LinearLayoutManager
import java.util.Calendar
import java.util.Locale


@AndroidEntryPoint
class SelectInterviewDateWorkerActivity : BaseActivity(), OnItemClickListener<BaseModel> {

    lateinit var binding: ActivitySelectInterviewDateBinding
    lateinit var adapter: RecyclerViewAdapter<BaseModel>
    var list: ArrayList<UserModel> = arrayListOf()
    lateinit var viewModel: ApiViewModel
    lateinit var userModel: UserViewModel
    var linearLayoutManager: LinearLayoutManager? = null
    private var selectedMonth: Int = 0
    private var selectedYear: Int = 0
    var request: InterviewRequest? = InterviewRequest()
    var applicantItem: ApplicantsItem? = ApplicantsItem()
    private var interviewId = 0
    private val holidayList = arrayListOf<String>()
    private val offDoopDateList = arrayListOf<String>()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = DataBindingUtil.setContentView(this, R.layout.activity_select_interview_date)
        FontManager.applyLocalizedFont(binding.root,this)
        setToolbar()
        init()
        Utils.setUpNextButton(
            binding.layoutNext.btnNext,
            getString(R.string.next),
            binding.layoutNext.tvErrorMain,
            resources.getString(R.string.please_select_interview_date)
        )
        binding.layoutNext.btnNext.setTextColor(
            ContextCompat.getColor(
                this@SelectInterviewDateWorkerActivity,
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
        binding.toolBar.ivBack.visibility = View.VISIBLE
        binding.toolBar.tvTitle.text = getString(R.string.select_interview_date_time)
        statusBarColor(R.color.white)
        initCalender()
    }

    private fun init() {
        if (intent.hasExtra(Constants.INTENT_KEY_DATA)) {
            request =  intent.serializedExtra<InterviewRequest>(Constants.INTENT_KEY_DATA)
        }
        if (intent.hasExtra(Constants.INTENT_KEY_DATA_TWO)) {
            applicantItem = intent.serializedExtra<ApplicantsItem>(Constants.INTENT_KEY_DATA_TWO)
        }
        if (intent.hasExtra(Constants.INTENT_KEY_DATA_FOUR)) {
            interviewId = intent.getIntExtra(Constants.INTENT_KEY_DATA_FOUR,0)
        }
        viewModel = ViewModelProvider(this)[ApiViewModel::class.java]
        observeLoaderAndError(viewModel)
        userModel = ViewModelProvider(this)[UserViewModel::class.java]
        observeLoaderAndError(userModel)
        setUpRecyclerView()
        if (Utils.isNetworkAvailableWithoutMessage(this)) {
            val requestBuilder = RequestBuilder()
            val c = Calendar.getInstance()
            selectedYear = c[Calendar.YEAR]
            selectedMonth = c[Calendar.MONTH] + 1
            requestBuilder.interview_month = selectedMonth
            requestBuilder.interview_year = selectedYear
            getUpcomingInterview(requestBuilder)
        }
    }

    private fun setUpRecyclerView() {
        linearLayoutManager = LinearLayoutManager(this)
        binding.recyclerView.layoutManager = linearLayoutManager
        adapter = RecyclerViewAdapter(list, this, R.layout.item_select_interview_date)
        binding.recyclerView.adapter = adapter
    }

    private fun getHolidaysForInterviewCalendar() {
        val requestBuilder = RequestBuilder()
        requestBuilder.worker_id = applicantItem!!.worker_id
        requestBuilder.job_id = applicantItem!!.jobId
        requestBuilder.employer_id = applicantItem!!.employer_id
        requestBuilder.month = selectedMonth
        requestBuilder.year = selectedYear

        userModel.getHolidaysForInterviewInterview(this@SelectInterviewDateWorkerActivity,requestBuilder)
            .observeResource(this) {
                        if (it.data?.status != null) {
                            if (it.data.status!!) {
                                holidayList.clear()
                                offDoopDateList.clear()

                                fun addDoopDateValues(doopValues: ArrayList<String>?) {
                                    doopValues
                                        ?.filter { it.contains("-") }
                                        ?.let { offDoopDateList.addAll(it) }
                                }

                                it.data.dataObject?.let { dateSlot ->
                                    dateSlot.holidayDates?.let { holidayList.addAll(it) }
                                    dateSlot.csHolidays?.let { holidayList.addAll(it) }
                                    dateSlot.interpreterHolidays?.let { holidayList.addAll(it) }
                                    dateSlot.offDoops?.let { offDoopDateList.addAll(it) }
                                    addDoopDateValues(dateSlot.csDoop)
                                    addDoopDateValues(dateSlot.interpreterDoop)
                                }

                                setBusyDates(list)
                            } else {
                                onInfo(it.data.message!!)
                            }
                        }
            }
    }

    override fun onClick(view: View?) {
        super.onClick(view)

        when (view?.id) {
            R.id.ivBack -> {
                finish()
            }
            R.id.txtUpcomingInterviews -> {
                if(binding.recyclerView.isVisible || binding.txtNoData.isVisible) {
                    val img: Drawable? =ContextCompat.getDrawable(this, R.drawable.ic_arrow_cal_down)
                    binding.txtUpcomingInterviews.setCompoundDrawablesWithIntrinsicBounds(null,
                        null, img, null)
                    binding.recyclerView.visibility = View.GONE
                    binding.txtNoData.visibility = View.GONE
                }else{
                    val img: Drawable? =ContextCompat.getDrawable(this, R.drawable.ic_arrow_down)
                    binding.txtUpcomingInterviews.setCompoundDrawablesWithIntrinsicBounds(null,
                        null, img, null)
                    if(list.isEmpty()){
                        binding.txtNoData.visibility = View.VISIBLE
                        binding.recyclerView.visibility = View.INVISIBLE
                    }
                    else{
                        binding.recyclerView.visibility = View.VISIBLE
                        binding.txtNoData.visibility = View.GONE
                        binding.recyclerView.scrollToPosition(1)
                        binding.recyclerView.smoothScrollToPosition(1)
                    }
                }
            }
            R.id.btnNext -> {
                if (!request?.interview_date.isNullOrEmpty()) {
                    binding.layoutNext.tvErrorMain.visibility = View.GONE
                    val selectedDateMillis = DateTimeUtils.getTimeInMillis(
                        request?.interview_date!!,
                        Constants.DATE_FORMAT_yyyy_mm_dd
                    )
// Create today's 6:30 PM time
                    val calendar = Calendar.getInstance()
                    calendar.set(Calendar.HOUR_OF_DAY, 18) // 6 PM
                    calendar.set(Calendar.MINUTE, 30)
                    calendar.set(Calendar.SECOND, 0)
                    calendar.set(Calendar.MILLISECOND, 0)
                    val today630Millis = calendar.timeInMillis

                    val now = System.currentTimeMillis()

                    if (selectedDateMillis > now || (DateUtils.isToday(selectedDateMillis) && now <= today630Millis)) {
                        resultLauncher.launch(
                            Intent(this, SelectInterviewTimeWorkerActivity::class.java)
                                .withSerialized(Constants.INTENT_KEY_DATA, request)
                                .withSerialized(Constants.INTENT_KEY_DATA_TWO, applicantItem)
                                .putExtra(Constants.INTENT_KEY_DATA_FOUR, interviewId)
                        )
                        startAct(this)
                       }else{
                           Utils.setUpNextButton(
                               binding.layoutNext.btnNext,
                               getString(R.string.next),
                               binding.layoutNext.tvErrorMain,
                               resources.getString(R.string.please_select_future_date)
                           )
                           binding.layoutNext.tvErrorMain.visibility = View.VISIBLE
                       }
                } else {
                    Utils.setUpNextButton(
                        binding.layoutNext.btnNext,
                        getString(R.string.next),
                        binding.layoutNext.tvErrorMain,
                        resources.getString(R.string.please_select_interview_date)
                    )
                    binding.layoutNext.tvErrorMain.visibility = View.VISIBLE
                }
            }
        }
    }

    override fun onItemClick(view: View, `object`: BaseModel) {
        if (`object` is UserModel) {
            when (view.id) {
                R.id.llMain -> {
                    startActivity(
                        Intent(
                            this,
                            UpcomingInterviewsWorkerActivity::class.java
                        ).putExtra(Constants.INTENT_KEY_DATA, `object`.interviewDate)
                    )
                    startAct(this)
                }
            }
        }
    }

    @SuppressLint("DefaultLocale")
    private fun initCalender() {
        OnMonthChangeListener { _, newMonth ->
            val newMonthDisplay = newMonth?.getDisplayName(
                Calendar.MONTH,
                Calendar.LONG,
                Locale.US
            )
            val year = newMonth?.get(Calendar.YEAR).toString()
            selectedMonth = DateTimeUtils.getMonthName(this@SelectInterviewDateWorkerActivity, newMonthDisplay!!)
            selectedYear = year.toInt()

            if (Utils.isNetworkAvailableWithoutMessage(this)) {
                val requestBuilder = RequestBuilder()
                requestBuilder.interview_month = selectedMonth
                requestBuilder.interview_year = selectedYear
                getUpcomingInterview(requestBuilder)
            }
            setBusyDates(list)
        }.also { binding.calendarView.onMonthChangeListener = it }

        OnDateSelectListener { selectedDate ->
            val date = String.format("%02d", selectedDate?.get(Calendar.DAY_OF_MONTH))

            val month = selectedDate?.getDisplayName(
                Calendar.MONTH,
                Calendar.LONG,
                Locale.US
            )

            binding.layoutNext.tvErrorMain.visibility = View.GONE
            val year = selectedDate?.get(Calendar.YEAR).toString()
            request?.interview_date = "$year-" + month?.let {
                DateTimeUtils.getMonthName(
                    this@SelectInterviewDateWorkerActivity, it
                )
            }?.let {
                Utils.setZeroBeforeNumber(
                    it
                )
            } + "-" + date

            setBusyDates(list)
            binding.layoutNext.btnNext.setTextColor(
                ContextCompat.getColor(
                    this@SelectInterviewDateWorkerActivity,
                    R.color.white
                )
            )
            binding.layoutNext.btnNext.setBackgroundRes(R.drawable.drawable_button_bg)
        }.also { binding.calendarView.onDateSelectListener = it }
    }


    private fun getUpcomingInterview(request: RequestBuilder) {
        viewModel.upcomingInterviewCountList(this, request)
            .observeResource(this) {
                        if (it.data?.status != null) {
                            if (it.data.status!!) {
                                if (it.data.dataObject!!.isNotEmpty()) {
                                    list.clear()
                                    setBusyDates(it.data.dataObject!!)
                                    list.addAll(it.data.dataObject!!)
                                    //noinspection NotifyDataSetChanged
                                    adapter.notifyDataSetChanged()
                                    binding.recyclerView.visibility = View.VISIBLE
                                    binding.txtNoData.visibility = View.GONE
                                } else {
                                    binding.recyclerView.visibility = View.INVISIBLE
                                    binding.txtNoData.visibility = View.VISIBLE
                                    setBusyDates(list)
                                }
                            } else {
                                onInfo(it.data.message!!)
                            }
                            getHolidaysForInterviewCalendar()
                        }
            }
    }

    private fun setBusyDates(interviewList: ArrayList<UserModel>) {
        val listDecor: ArrayList<DayDecorator> = arrayListOf()
        val unavailableDateSet = (holidayList + offDoopDateList)
            .filter { it.isNotBlank() }
            .toSet()

        for (item in interviewList) {
            if (!item.interviewDate.isNullOrEmpty()) {
                val cal = Calendar.getInstance()
                cal.timeInMillis = DateTimeUtils.getTimeInMillis(
                    item.interviewDate,
                    Constants.DATE_FORMAT_yyyy_mm_dd
                )
                listDecor.add(
                    DayDecorator(
                        cal,
                        ContextCompat.getColor(this, R.color.black),
                        R.drawable.calendar_dot,
                        workerDay = false,
                        isInterview = false,
                        isFutureDays = true
                    )
                )
            }
        }

        for (date in unavailableDateSet) {
            val cal = Calendar.getInstance()
            cal.timeInMillis = DateTimeUtils.getTimeInMillis(
                date,
                Constants.DATE_FORMAT_yyyy_mm_dd
            )
            listDecor.add(
                DayDecorator(
                    cal,
                    ContextCompat.getColor(this, R.color._d8d8d8),
                    DayDecorator.NO_ICON,
                    workerDay = false,
                    isInterview = true,
                    isFutureDays = true
                )
            )
        }

        val cal = Calendar.getInstance()
        cal.set(selectedYear, selectedMonth - 1, 1)
        val daysInMonth: Int = cal.getActualMaximum(Calendar.DAY_OF_MONTH)
        for (day in 1..daysInMonth) {
            cal.set(selectedYear, selectedMonth - 1, day)
            val date = DateTimeUtils.getDate(cal.timeInMillis, Constants.DATE_FORMAT_yyyy_mm_dd)
            if (unavailableDateSet.contains(date)) {
                continue
            }

            if (cal.timeInMillis < System.currentTimeMillis()) {
                listDecor.add(
                    DayDecorator(
                        cal,
                        ContextCompat.getColor(this, R.color._d8d8d8),
                        0, workerDay = false, isInterview = true, isFutureDays = false
                    )
                )
            }
        }
        val cal1 = Calendar.getInstance()
        cal1.timeInMillis = System.currentTimeMillis()
        listDecor.add(
            DayDecorator(
                cal1,
                ContextCompat.getColor(this, R.color.black),
                R.drawable.drawable_grey_circle ,false, isInterview = false, isFutureDays = true
            )
        )
        if (listDecor.isNotEmpty()) {
            binding.calendarView.highLightDayDecorators = listDecor
        }
    }

    var resultLauncher =
        registerForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
            when (result.resultCode) {
                1009 -> {
                    setResult(result.resultCode)
                    finish()
                }
                1008 -> {
                    setResult(result.resultCode)
                    finish()
                }
                1007 -> {

                }
                1006 -> {
                    setResult(result.resultCode)
                    finish()
                }
            }
        }
}
