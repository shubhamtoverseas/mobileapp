package ai.maidmatch.ui.main.activities
import dagger.hilt.android.AndroidEntryPoint

import ai.maidmatch.R
import ai.maidmatch.base.BaseActivity
import ai.maidmatch.calendar.DayDecorator
import ai.maidmatch.calendar.OnDateSelectListener
import ai.maidmatch.calendar.OnMonthChangeListener
import ai.maidmatch.databinding.ActivityCalendarBinding
import ai.maidmatch.`object`.Constants
import ai.maidmatch.`object`.FontManager
import ai.maidmatch.ui.employer.activities.FlexibleStartDateActivity
import ai.maidmatch.utils.DateTimeUtils
import ai.maidmatch.utils.Utils
import android.annotation.SuppressLint
import android.content.Intent
import android.os.Bundle
import android.view.View
import androidx.activity.OnBackPressedCallback
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.content.ContextCompat
import androidx.databinding.DataBindingUtil
import java.util.Calendar
import java.util.Locale

@AndroidEntryPoint
class CalendarActivity : BaseActivity() {

    lateinit var binding: ActivityCalendarBinding
    private val listDecorSelectedDate: ArrayList<DayDecorator> = arrayListOf()
    private var dateFormat = Constants.DATE_FORMAT_yyyy_mm_dd
    private var flexibleStartDateId: Int? = -1
    private var selectedMonth: Int = 0
    private var selectedYear: Int = 0
    private var startDate=""
    private var cal = Calendar.getInstance()
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = DataBindingUtil.setContentView(this, R.layout.activity_calendar)
        FontManager.applyLocalizedFont(binding.root, this)
        FontManager.applyLocalizedFont(binding.calendarView.rootView,this)
        setUpToolbar()
        init()
        Utils.setUpNextButton(
            binding.layoutNext.btnNext,
            getString(R.string.next),
            binding.layoutNext.tvErrorMain,
            ""
        )
        initCalender()

        onBackPressedDispatcher.addCallback(this,onBackPressedCallback)
    }
    private fun initCalender() {
        disablePastDates()
        OnMonthChangeListener { _, newMonth ->
            val newMonthDisplay = newMonth?.getDisplayName(
                Calendar.MONTH,
                Calendar.LONG,
                Locale.US
            )
            val year = newMonth?.get(Calendar.YEAR).toString()
            selectedMonth = DateTimeUtils.getMonthName(this@CalendarActivity, newMonthDisplay!!)
            selectedYear = year.toInt()
            val daysInMonth: Int = cal.getMaximum(Calendar.DAY_OF_MONTH)
            val cal = Calendar.getInstance()
            for (day in 1..daysInMonth) {
                cal.set(selectedYear, selectedMonth - 1, day)
                if (cal.timeInMillis < System.currentTimeMillis()) {
                    listDecorSelectedDate.add(
                        DayDecorator(
                            cal,
                            ContextCompat.getColor(this, R.color._d8d8d8),
                            0, workerDay = false, isInterview = true, false
                        )
                    )
                }
            }
            cal.timeInMillis = System.currentTimeMillis()
            //  flexible_start_date_id = startDate.toInt()

            listDecorSelectedDate.add(
                DayDecorator(
                    cal,
                    ContextCompat.getColor(this, R.color.black),
                    R.drawable.drawable_button_bg_grey, workerDay = false, isInterview = false, true
                )
            )
            if (listDecorSelectedDate.isNotEmpty()) {
                binding.calendarView.highLightDayDecorators = listDecorSelectedDate
            }
        }.also { binding.calendarView.onMonthChangeListener = it }

        OnDateSelectListener { selectedDate ->
            val date = String.format("%02d", selectedDate?.get(Calendar.DAY_OF_MONTH))
          //  interviewDay = selectedDate?.get(Calendar.DAY_OF_WEEK)!!

            val month = selectedDate?.getDisplayName(
                Calendar.MONTH,
                Calendar.LONG,
                Locale.US
            )
            val year = selectedDate?.get(Calendar.YEAR).toString()
            startDate = "$year-" + month?.let {
                DateTimeUtils.getMonthName(
                    this@CalendarActivity, it
                )
            }?.let {
                Utils.setZeroBeforeNumber(
                    it
                )
            } + "-" + date
            cal.timeInMillis = DateTimeUtils.getTimeInMillis(startDate,dateFormat)
        }.also { binding.calendarView.onDateSelectListener = it }
    }
    private val onBackPressedCallback = object : OnBackPressedCallback(true) {
        override fun handleOnBackPressed() {
            finish()
        }
    }
    @SuppressLint("UseCompatLoadingForDrawables")
    private fun disablePastDates() {
        val listDecor: ArrayList<DayDecorator> = arrayListOf()


        val daysInMonth: Int = cal.getMaximum(Calendar.DAY_OF_MONTH)

        val cal = Calendar.getInstance()
        for (day in 1..daysInMonth) {
            cal.set(selectedYear, selectedMonth - 1, day)
         //   val date = DateTimeUtils.getDate(cal.timeInMillis, Constants.DATE_FORMAT_yyyy_mm_dd)
            if(cal.timeInMillis<System.currentTimeMillis()) {
                listDecor.add(
                    DayDecorator(
                        cal,
                        ContextCompat.getColor(this, R.color._d8d8d8),
                        0, workerDay = false, isInterview = true, false
                    )
                )
            }

            cal.timeInMillis = System.currentTimeMillis()
            listDecor.add(
                DayDecorator(
                    cal,
                    ContextCompat.getColor(this, R.color.black),
                    R.drawable.drawable_grey_circle,
                    workerDay = false,
                    isInterview = false,
                    isFutureDays = true
                )
            )
        }
        if (listDecor.isNotEmpty()) {
            binding.calendarView.highLightDayDecorators = listDecor
        }
    }
    private fun init() {

        cal = Calendar.getInstance()

        selectedYear = cal[Calendar.YEAR]
        selectedMonth = cal[Calendar.MONTH] + 1
        if (intent.hasExtra(Constants.INTENT_KEY_DATA)) {
            val mTimeStamp = intent.getLongExtra(Constants.INTENT_KEY_DATA, 0L)
            if (mTimeStamp > 0) {
              //  binding.calendarView..setTimeInMillis(mTimeStamp)
                cal.timeInMillis = mTimeStamp
                listDecorSelectedDate.add(
                    DayDecorator(
                        cal,
                        ContextCompat.getColor(this, R.color.white),
                        R.drawable.drawable_button_bg,
                        workerDay = false,
                        isInterview = false,
                        isFutureDays = true
                    )
                )
            }

        }

        if(intent.hasExtra(Constants.INTENT_KEY_DATA_TWO)){
            flexibleStartDateId  = intent.getIntExtra(Constants.INTENT_KEY_DATA_TWO,0)
        }
    }


    private fun setUpToolbar() {
        binding.toolBar.tvTitle.text = getString(R.string.expected_start_date_)
        binding.toolBar.ivBack.visibility = View.VISIBLE
        statusBarColor(R.color.white)
    }

    override fun onClick(view: View?) {
        when (view?.id) {
            R.id.ivBack -> {
                finish()
            }
            R.id.btnNext -> {
                if(cal.timeInMillis>System.currentTimeMillis()) {
                    binding.layoutNext.tvErrorMain.visibility= View.GONE
                    resultLauncher.launch(
                        Intent(
                            this,
                            FlexibleStartDateActivity::class.java
                        ).putExtra(Constants.INTENT_KEY_DATA, flexibleStartDateId)
                    )
                    startAct(this)

                }else{
                    binding.layoutNext.tvErrorMain.visibility= View.VISIBLE
                    binding.layoutNext.tvErrorMain.text = getString(R.string.please_select_future_date)
                }
            }
        }
    }

    var resultLauncher =
        registerForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
            if (result.resultCode == RESULT_OK) {
                if (result.data!!.hasExtra(Constants.INTENT_KEY_DATA)) {
                    val startDateTimeStamp = cal.timeInMillis
                    flexibleStartDateId = result.data!!.getIntExtra(Constants.INTENT_KEY_DATA,0)
                    setResult(
                        RESULT_OK,
                        Intent().putExtra(Constants.INTENT_KEY_DATA, flexibleStartDateId)
                            .putExtra(Constants.INTENT_KEY_DATA_TWO, startDateTimeStamp)
                    )
                    finish()
                }
            }
        }

}
