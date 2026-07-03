package ai.maidmatch.ui.employer.activities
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
import ai.maidmatch.models.InterviewRequestResponse
import ai.maidmatch.models.RolesResponse
import ai.maidmatch.models.UserModel
import ai.maidmatch.`object`.Constants
import ai.maidmatch.`object`.FontManager
import ai.maidmatch.`object`.IntentSerializationHelper.serializedExtra
import ai.maidmatch.`object`.IntentSerializationHelper.withSerialized
import ai.maidmatch.utils.DateTimeUtils
import ai.maidmatch.utils.Utils
import ai.maidmatch.utils.observeResource
import ai.maidmatch.viewmodel.ApiViewModel
import ai.maidmatch.viewmodel.UserViewModel
import android.annotation.SuppressLint
import android.content.Context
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
class SelectInterviewDateActivity : BaseActivity(), OnItemClickListener<BaseModel> {

    companion object {
        /**
         * Typed entry point for the interview-date picker. Owns the extras contract read in [init]:
         *  - [applicantItem] → [Constants.INTENT_KEY_DATA_TWO] (serialized)
         *  - [fromMatch] → [Constants.INTENT_KEY_DATA_FOUR]
         *  - [request] → [Constants.INTENT_KEY_DATA] (serialized; only the reschedule flow sends it)
         *
         * Each extra is written ONLY when non-null, preserving the screen's `hasExtra()` guards.
         *
         * NOTE: two legacy call sites also passed an interview date in `INTENT_KEY_DATA_THREE`, but
         * this screen never reads it (the date is derived from the serialized [request]), so it is
         * intentionally omitted — behaviour-preserving, the extra was dead.
         */
        fun intent(
            context: Context,
            applicantItem: ApplicantsItem? = null,
            fromMatch: Boolean? = null,
            request: InterviewRequest? = null,
        ): Intent = Intent(context, SelectInterviewDateActivity::class.java).apply {
            request?.let { withSerialized(Constants.INTENT_KEY_DATA, it) }
            applicantItem?.let { withSerialized(Constants.INTENT_KEY_DATA_TWO, it) }
            fromMatch?.let { putExtra(Constants.INTENT_KEY_DATA_FOUR, it) }
        }
    }

    lateinit var binding: ActivitySelectInterviewDateBinding
    lateinit var adapter: RecyclerViewAdapter<BaseModel>
    var list: ArrayList<UserModel> = arrayListOf()
    private var interviewDayList: ArrayList<RolesResponse> = arrayListOf()
    lateinit var viewModel: ApiViewModel
    lateinit var userModel: UserViewModel
    var linearLayoutManager: LinearLayoutManager? = null
    private var selectedMonth: Int = 0
    private var selectedYear: Int = 0
    var interviewDay: Int = 0
    var request = InterviewRequest()
    var applicantItem = ApplicantsItem()
    private var fromMatch = false
    private var cal = Calendar.getInstance()
    private val holidayList = arrayListOf<String>()
    private val offDoopDateList = arrayListOf<String>()
    private val csDoopList = arrayListOf<String>()
    private val interpreterDoopList = arrayListOf<String>()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = DataBindingUtil.setContentView(this, R.layout.activity_select_interview_date)
        FontManager.applyLocalizedFont(binding.root,this)
        init()

        Utils.setUpNextButton(
            binding.layoutNext.btnNext,
            getString(R.string.next),
            binding.layoutNext.tvErrorMain,
            resources.getString(R.string.please_select_interview_date)
        )
        binding.layoutNext.btnNext.setTextColor(
            ContextCompat.getColor(
                this@SelectInterviewDateActivity,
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
        if(fromMatch)
            binding.toolBar.tvTitle.text = getString(R.string.reschedule_request)
        else
            binding.toolBar.tvTitle.text = getString(R.string.send_interview_request)
        statusBarColor(R.color.white)
        initCalender()
    }

    private fun init() {
        cal = Calendar.getInstance()
        if (intent.hasExtra(Constants.INTENT_KEY_DATA)) {
            request = intent.serializedExtra<InterviewRequest>(Constants.INTENT_KEY_DATA)!!
        }
        if (intent.hasExtra(Constants.INTENT_KEY_DATA_TWO)) {
            applicantItem = intent.serializedExtra<ApplicantsItem>(Constants.INTENT_KEY_DATA_TWO)!!
            if(applicantItem.employer_id == null || applicantItem.employer_id == 0){
                applicantItem.employer_id = getIntDataFromPreferences(Constants.PREFERENCE_KEY_ID)
            }
        }
        if (intent.hasExtra(Constants.INTENT_KEY_DATA_FOUR)) {
            fromMatch = intent.getBooleanExtra(Constants.INTENT_KEY_DATA_FOUR, false)
        }
        if (request.interview_date != null && request.interview_date!!.isNotEmpty()) {
            cal.timeInMillis = DateTimeUtils.getTimeInMillis(
                request.interview_date!!,
                Constants.DATE_FORMAT_yyyy_mm_dd)
            interviewDay = cal.get(Calendar.DAY_OF_WEEK)
        }
        viewModel = ViewModelProvider(this)[ApiViewModel::class.java]
        observeLoaderAndError(viewModel)
        userModel = ViewModelProvider(this)[UserViewModel::class.java]
        observeLoaderAndError(userModel)
        setToolbar()
        setUpRecyclerView()
        if (Utils.isNetworkAvailableWithoutMessage(this)) {
            val requestBuilder = RequestBuilder()
            requestBuilder.worker_id = applicantItem.worker_id
            workerInterviewDay(requestBuilder)
        }
    }

    private fun setUpRecyclerView() {
        linearLayoutManager = LinearLayoutManager(this)
        binding.recyclerView.layoutManager = linearLayoutManager
        adapter = RecyclerViewAdapter(list, this, R.layout.item_select_interview_date)
        binding.recyclerView.adapter = adapter
    }

    override  fun onClick(view: View?) {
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
                    }else{
                        binding.recyclerView.visibility = View.VISIBLE
                        binding.recyclerView.scrollToPosition(1)
                        binding.recyclerView.smoothScrollToPosition(1)
                    }
                }
            }
            R.id.btnNext -> {
                if (!request.interview_date.isNullOrEmpty()) {

                    val selectedDateMillis = DateTimeUtils.getTimeInMillis(
                        request.interview_date!!,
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

// Allow if selected date is in future or if today and before 6:30 PM
                    if (selectedDateMillis > now || (DateUtils.isToday(selectedDateMillis) && now <= today630Millis)) {
                        binding.layoutNext.tvErrorMain.visibility = View.GONE
                        resultLauncher.launch(
                            Intent(this, SelectInterviewTimeActivity::class.java)
                                .withSerialized(Constants.INTENT_KEY_DATA, request)
                                .putExtra(Constants.INTENT_KEY_DATA_THREE, interviewDay)
                                .withSerialized(Constants.INTENT_KEY_DATA_TWO, applicantItem)
                                .putExtra(Constants.INTENT_KEY_DATA_FOUR, fromMatch)
                        )
                        startAct(this)
                    } else {
                        Utils.setUpNextButton(
                            binding.layoutNext.btnNext,
                            getString(R.string.next),
                            binding.layoutNext.tvErrorMain,
                            resources.getString(R.string.please_select_future_date)
                        )
                        binding.layoutNext.tvErrorMain.visibility = View.VISIBLE
                    }
                }
                else {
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
                            UpcomingInterviewsActivityEmployer::class.java
                        ).putExtra(Constants.INTENT_KEY_DATA, `object`.interviewDate)
                    )
                    startAct(this)
                }
            }
        }
    }


    @SuppressLint("UseCompatLoadingForDrawables")
    private fun initCalender() {

        OnMonthChangeListener { _, newMonth ->
            val newMonthDisplay = newMonth?.getDisplayName(
                Calendar.MONTH,
                Calendar.LONG,
                Locale.US
            )
            val year = newMonth?.get(Calendar.YEAR).toString()
            selectedMonth = DateTimeUtils.getMonthName(this@SelectInterviewDateActivity, newMonthDisplay!!)
            selectedYear = year.toInt()

            if (Utils.isNetworkAvailableWithoutMessage(this)) {
                val requestBuilder = RequestBuilder()
                requestBuilder.interview_month = selectedMonth
                requestBuilder.interview_year = selectedYear
                getUpcomingInterview(requestBuilder)
            }

        }.also { binding.calendarView.onMonthChangeListener = it }

        OnDateSelectListener { selectedDate ->

            val date = String.format(Locale.US, "%02d", selectedDate?.get(Calendar.DAY_OF_MONTH))
            interviewDay = selectedDate?.get(Calendar.DAY_OF_WEEK)!!

            val month = selectedDate.getDisplayName(
                Calendar.MONTH,
                Calendar.LONG,
                Locale.US
            )

            binding.layoutNext.tvErrorMain.visibility = View.GONE
            val year = selectedDate.get(Calendar.YEAR).toString()
            request.interview_date = "$year-" + month?.let {
                DateTimeUtils.getMonthName(
                    this@SelectInterviewDateActivity, it
                )
            }?.let {
                Utils.setZeroBeforeNumber(
                    it
                )
            } + "-" + date

            setBusyDates(list)

        }.also { binding.calendarView.onDateSelectListener = it }
    }

    private fun workerInterviewDay(requestBuilder: RequestBuilder) {
        viewModel.workerInterviewDay(requestBuilder, this).observeResource(this) {
                    if (it.data?.status != null) {
                        if (Utils.isNetworkAvailableWithoutMessage(this)) {

                            cal.timeInMillis = System.currentTimeMillis()
                            selectedYear = cal[Calendar.YEAR]
                            selectedMonth = cal[Calendar.MONTH] + 1
                            val requestBuild= RequestBuilder()
                            requestBuild.interview_month = selectedMonth
                            requestBuild.interview_year = selectedYear

                            getUpcomingInterview(requestBuild)
                        }
                        if (it.data.status!!) {
                            interviewDayList.clear()
                            interviewDayList.addAll(it.data.dataObject!!)
                            checkWorkerAvailability()
                        } else {
                            onInfo(it.data.message)
                        }
                    }
        }
    }

    private fun getUpcomingInterview(request: RequestBuilder) {
        viewModel.upcomingInterviewCountList(this, request)
            .observeResource(this) {
                        if (it.data?.status != null) {
                            if (it.data.status!!) {
                                list.clear()
                                if (it.data.dataObject!!.isNotEmpty()) {
                                    setBusyDates(it.data.dataObject!!)
                                    list.addAll(it.data.dataObject!!)
                                    //noinspection NotifyDataSetChanged
                                    adapter.notifyDataSetChanged()
                                    binding.recyclerView.visibility = View.VISIBLE
                                    binding.txtNoData.visibility = View.GONE
                                } else {
                                    binding.recyclerView.visibility = View.INVISIBLE
                                    binding.txtNoData.visibility = View.VISIBLE
                                //    checkWorkerAvailability()
                                   setBusyDates(list)
                                }
                            } else {
                                onInfo(it.data.message!!)
                            }
                            getHolidaysForInterviewCalendar()

                        }
            }
    }

    private fun getHolidaysForInterviewCalendar() {
        val requestBuilder = RequestBuilder()
        requestBuilder.worker_id = applicantItem.worker_id
        requestBuilder.job_id = applicantItem.jobId
        requestBuilder.employer_id = applicantItem.employer_id
        requestBuilder.month = selectedMonth
        requestBuilder.year = selectedYear

        userModel.getHolidaysForInterviewInterview(this@SelectInterviewDateActivity, requestBuilder)
            .observeResource(this) {
                        if (it.data?.status != null) {
                            if (it.data.status!!) {
                                holidayList.clear()
                                offDoopDateList.clear()
                                csDoopList.clear()
                                interpreterDoopList.clear()

                                fun addDoopValues(doopValues: ArrayList<String>?, dayList: ArrayList<String>) {
                                    doopValues?.forEach { doop ->
                                        if (doop.contains("-")) {
                                            offDoopDateList.add(doop)
                                        } else {
                                            dayList.add(doop.lowercase(Locale.US))
                                        }
                                    }
                                }

                                it.data.dataObject?.let { dateSlot ->
                                    dateSlot.holidayDates?.let { holidayList.addAll(it) }
                                    dateSlot.csHolidays?.let { holidayList.addAll(it) }
                                    dateSlot.interpreterHolidays?.let { holidayList.addAll(it) }
                                    dateSlot.offDoops?.let { offDoopDateList.addAll(it) }
                                    addDoopValues(dateSlot.csDoop, csDoopList)
                                    addDoopValues(dateSlot.interpreterDoop, interpreterDoopList)
                                }

                                setBusyDates(list)
                            } else {
                                onInfo(it.data.message!!)
                            }
                        }
            }
    }

    @SuppressLint("UseCompatLoadingForDrawables")
    private fun setBusyDates(interviewList: ArrayList<UserModel>) {
        val listDecor: ArrayList<DayDecorator> = arrayListOf()
        val unavailableDateSet = (holidayList + offDoopDateList)
            .filter { it.isNotBlank() }
            .toSet()

        fun addUnavailableDate(date: String) {
            val unavailableCal = Calendar.getInstance()
            unavailableCal.timeInMillis = DateTimeUtils.getTimeInMillis(
                date,
                Constants.DATE_FORMAT_yyyy_mm_dd
            )
            listDecor.add(
                DayDecorator(
                    unavailableCal,
                    ContextCompat.getColor(this, R.color._d8d8d8),
                    DayDecorator.NO_ICON,
                    workerDay = false,
                    isInterview = true,
                    isFutureDays = true
                )
            )
        }

        if(interviewList.isNotEmpty()) {
            for (item in interviewList) {
                if (!item.interviewDate.isNullOrEmpty()) {
                    cal.timeInMillis = DateTimeUtils.getTimeInMillis(
                        item.interviewDate,
                        Constants.DATE_FORMAT_yyyy_mm_dd
                    )
                    listDecor.add(
                        DayDecorator(
                            cal,
                            ContextCompat.getColor(this, R.color.black),
                            R.drawable.calendar_dot, workerDay = false, isInterview = false, true
                        )
                    )
                }
            }
        }

        if (!request.interview_date.isNullOrEmpty()) {
            cal.timeInMillis = DateTimeUtils.getTimeInMillis(
                request.interview_date!!,
                Constants.DATE_FORMAT_yyyy_mm_dd)
            binding.layoutNext.btnNext.setTextColor(
                ContextCompat.getColor(
                    this@SelectInterviewDateActivity,
                    R.color.white
                )
            )
            binding.layoutNext.btnNext.setBackgroundRes(R.drawable.drawable_button_bg)
        }

        if(unavailableDateSet.isNotEmpty()){
            unavailableDateSet.forEach { addUnavailableDate(it) }
        }

        val cal = Calendar.getInstance()
        cal.set(selectedYear, selectedMonth - 1, 1)
        val daysInMonth: Int = cal.getActualMaximum(Calendar.DAY_OF_MONTH)
        val useLegacyDoopDays = offDoopDateList.isEmpty()
        for (day in 1..daysInMonth) {
            cal.set(selectedYear, selectedMonth - 1, day)
            val date = DateTimeUtils.getDate(cal.timeInMillis, Constants.DATE_FORMAT_yyyy_mm_dd)
            val dayOfWeek = cal.get(Calendar.DAY_OF_WEEK)
            val dayName = when(dayOfWeek) {
                Calendar.SUNDAY -> "sunday"
                Calendar.MONDAY -> "monday"
                Calendar.TUESDAY -> "tuesday"
                Calendar.WEDNESDAY -> "wednesday"
                Calendar.THURSDAY -> "thursday"
                Calendar.FRIDAY -> "friday"
                Calendar.SATURDAY -> "saturday"
                else -> ""
            }
            if(unavailableDateSet.contains(date)) {
                continue
            }

            if(useLegacyDoopDays && (csDoopList.contains(dayName) || interpreterDoopList.contains(dayName))) {
                listDecor.add(
                    DayDecorator(
                        cal,
                        ContextCompat.getColor(this, R.color._d8d8d8),
                        DayDecorator.NO_ICON, workerDay = false, isInterview = true, isFutureDays = true
                    )
                )
                continue
            }

            if (cal.timeInMillis < System.currentTimeMillis()) {
                listDecor.add(
                    DayDecorator(
                        cal,
                        ContextCompat.getColor(this, R.color._d8d8d8),
                        DayDecorator.NO_ICON, workerDay = false, isInterview = true, true
                    )
                )
            } else {
                if (interviewDayList.isNotEmpty()) {
                    var decorated = false
                    for (workerDay in interviewDayList) {
                        val workerDayOfWeek: Int = cal.get(Calendar.DAY_OF_WEEK)
                        if (workerDay.id == 8) {
                            cal.timeInMillis = DateTimeUtils.getTimeInMillis(date, Constants.DATE_FORMAT_yyyy_mm_dd)
                            if (interviewList.isNotEmpty()) {
                                for (interviewDate in interviewList) {
                                    if (date == interviewDate.interviewDate) {
                                        listDecor.add(
                                            DayDecorator(
                                                cal,
                                                ContextCompat.getColor(this, R.color._009AFA),
                                                R.drawable.worker_days_n_interview, workerDay = true, isInterview = false, false
                                            )
                                        )
                                        decorated = true
                                        break
                                    }
                                }
                            }
                            if (!decorated) {
                                listDecor.add(
                                    DayDecorator(
                                        cal,
                                        ContextCompat.getColor(this, R.color._009AFA),
                                        R.drawable.ic_worker_interview_circle, workerDay = true, isInterview = false, false
                                    )
                                )
                                decorated = true
                            }
                        } else if (workerDayOfWeek == workerDay.id) {
                            cal.timeInMillis = DateTimeUtils.getTimeInMillis(
                                date,
                                Constants.DATE_FORMAT_yyyy_mm_dd
                            )
                            listDecor.add(
                                DayDecorator(
                                    cal,
                                    ContextCompat.getColor(this, R.color._009AFA),
                                    R.drawable.ic_worker_interview_circle, workerDay = true, isInterview = false, true
                                )
                            )
                            decorated = true
                        }
                    }
                    if (!decorated) {
                        listDecor.add(
                            DayDecorator(
                                cal,
                                ContextCompat.getColor(this, R.color.black),
                                DayDecorator.NO_ICON, workerDay = false, isInterview = false, true
                            )
                        )
                    }
                } else {
                    listDecor.add(
                        DayDecorator(
                            cal,
                            ContextCompat.getColor(this, R.color.black),
                            DayDecorator.NO_ICON, workerDay = false, isInterview = false, true
                        )
                    )
                }
            }
        }
        if (listDecor.isNotEmpty()) {
            binding.calendarView.highLightDayDecorators = listDecor
        }
    }



    var resultLauncher =
        registerForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
            if (result.resultCode == 1009) {
                setResult(result.resultCode)
                finish()
            } else if (result.resultCode == 1008) {
                if (result.data!!.hasExtra(Constants.INTENT_KEY_DATA)) {
                    val data = result.data!!.serializedExtra<InterviewRequestResponse>(Constants.INTENT_KEY_DATA)
                    val intent = Intent()
                    intent.withSerialized(Constants.INTENT_KEY_DATA, data)
                    setResult(1008, intent)
                    finish()
                }
            } else if (result.resultCode == 1007) {
                if (result.data!!.hasExtra(Constants.INTENT_KEY_DATA)) {
                    val data =
                        result.data!!.serializedExtra<InterviewRequestResponse>(Constants.INTENT_KEY_DATA)!!
                    request.interview_date = data.new_interview_date
                }
            }
        }

    private fun checkWorkerAvailability():ArrayList<Int> {
        val workerDaysList = ArrayList<Int>()
        for (item in interviewDayList) {
            workerDaysList.add(item.id)
        }
        return workerDaysList
    }
}
