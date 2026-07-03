package ai.maidmatch.calendar

import ai.maidmatch.R
import ai.maidmatch.databinding.ViewHighlightableCalendarBinding
import ai.maidmatch.`object`.FontManager
import ai.maidmatch.`object`.isSameDay
import ai.maidmatch.`object`.isSameMonth
import ai.maidmatch.`object`.isThisCalendarOfNextMonthFrom
import ai.maidmatch.`object`.isThisCalendarOfPreviousMonthFrom
import ai.maidmatch.`object`.removeTime
import android.content.Context
import android.content.res.ColorStateList
import android.graphics.drawable.Drawable
import android.util.AttributeSet
import android.view.LayoutInflater
import android.view.animation.Animation
import android.view.animation.AnimationUtils
import android.widget.FrameLayout
import androidx.annotation.ColorInt
import androidx.appcompat.content.res.AppCompatResources
import androidx.core.content.ContextCompat
import androidx.core.content.withStyledAttributes
import java.text.SimpleDateFormat
import java.util.Calendar
import kotlin.math.ceil

class HighlightCalendarView @JvmOverloads constructor(
    context: Context,
    attributes: AttributeSet? = null,
    defStyleAttr: Int = 0) : FrameLayout(context, attributes, defStyleAttr) {

    private val viewBinding: ViewHighlightableCalendarBinding = ViewHighlightableCalendarBinding.inflate(
        LayoutInflater.from(context),
        this,
        true
    )
    private val monthCalendar: Calendar = Calendar.getInstance()

    var onDateSelectListener: OnDateSelectListener? = null
    var onMonthChangeListener: OnMonthChangeListener? = null
    private var animation: Animation? =null
    private var firstDayOfWeek: DayOfWeek = DayOfWeek.SUNDAY

    set(value) {
            field = value
            this.monthCalendar.firstDayOfWeek = (value.ordinal + 1)
            this.monthCalendar.timeInMillis = System.currentTimeMillis()
        }

    @ColorInt
    var titleTextColor: Int =
        ContextCompat.getColor(this.context, R.color._009AFA)
        set(value) {
            field = value
            this.updateCalendarDisplayedContents()
        }

    @ColorInt
    var titleBackgroundColor: Int =
        ContextCompat.getColor(this.context, R.color._009AFA)
        set(value) {
            field = value
            this.updateCalendarDisplayedContents()
        }

    @ColorInt
    var titleMonthChangeButtonTint: Int =
        ContextCompat.getColor(this.context, R.color.cardview_dark_background)
        set(value) {
            field = value
            this.updateCalendarDisplayedContents()
        }

    @ColorInt
    var weekDayBackgroundColor: Int =
        ContextCompat.getColor(this.context, R.color._009AFA)
        set(value) {
            field = value
            this.updateCalendarDisplayedContents()
        }

    @ColorInt
    var weekDayTextColor: Int =
        ContextCompat.getColor(this.context, R.color._009AFA)
        set(value) {
            field = value
            this.updateCalendarDisplayedContents()
        }

    @ColorInt
    var dayTextColorCurrentDay: Int =
        ContextCompat.getColor(this.context, R.color.black_trans_80)
        set(value) {
            field = value
            this.updateCalendarDisplayedContents()
        }
    private var currentDayBackgroundDrawable: Int =
      R.drawable.editext_bg_light_grey
        set(value) {
            field = value
            this.updateCalendarDisplayedContents()
        }
    @ColorInt
    var dayTextColorDisabled: Int =
        ContextCompat.getColor(this.context, R.color.light_grey)
        set(value) {
            field = value
            this.updateCalendarDisplayedContents()
        }

    @ColorInt
    var dayBackgroundColorDisabled: Int =
        ContextCompat.getColor(this.context, R.color.white)
        set(value) {
            field = value
            this.updateCalendarDisplayedContents()
        }

    @ColorInt
    var dayTextColorEnabled: Int =
        ContextCompat.getColor(this.context, R.color._898989)
        set(value) {
            field = value
            this.updateCalendarDisplayedContents()
        }

    @ColorInt
    var dayBackgroundColorEnabled: Int =
        ContextCompat.getColor(this.context, R.color._009AFA)
        set(value) {
            field = value
            this.updateCalendarDisplayedContents()
        }

    @ColorInt
    var selectedDayBackgroundColor: Int =
        ContextCompat.getColor(this.context, R.color._009AFA)
        set(value) {
            field = value
            this.updateCalendarDisplayedContents()
        }

    private var selectedDayBackgroundDrawable: Drawable? =
        ContextCompat.getDrawable(this.context, R.drawable.ic_round_textview)
        set(value) {
            field = value
            this.updateCalendarDisplayedContents()
        }

    @ColorInt
    var selectedDayTextColor: Int =
        ContextCompat.getColor(this.context, R.color.white)
        set(value) {
            field = value
            this.updateCalendarDisplayedContents()
        }

    var highLightDayDecorators: List<DayDecorator> = emptyList()
        set(value) {
            field = value.sortedBy { it.date }
            this.updateCalendarDisplayedContents()
        }
    private var selectedDay: Calendar? = null
        set(value) {
            field = value?.removeTime()
            this.updateCalendarDisplayedContents()
        }



    init {

        this.readAndInitializeAttributes(attributes, defStyleAttr)

        this.viewBinding.buttonPreviousMonth.setOnClickListener {
            if( this.monthCalendar.timeInMillis >System.currentTimeMillis()) {
                this.monthCalendar.add(Calendar.MONTH, -1)

                this.selectedDay = null
                animation = AnimationUtils.loadAnimation(
                    context, R.anim.slide_in_left
                )

                this.viewBinding.containerMonthDays.startAnimation(animation)
                this.updateCalendarDisplayedContents()

                this.onMonthChangeListener?.onMonthChanged(
                    (this.monthCalendar.clone() as Calendar).apply {
                        removeTime()
                        add(Calendar.MONTH, 1)
                        set(Calendar.DAY_OF_MONTH, 1)
                    },
                    (this.monthCalendar.clone() as Calendar).apply {
                        removeTime()
                        set(Calendar.DAY_OF_MONTH, 1)
                    }
                )
            }
        }

        this.viewBinding.buttonNextMonth.setOnClickListener {

            this.monthCalendar.add(Calendar.MONTH, +1)
            this.selectedDay = null
            animation= AnimationUtils.loadAnimation(
                context, R.anim.slide_in_right
            )
            this.viewBinding.containerMonthDays.startAnimation(animation)
            this.updateCalendarDisplayedContents()

            this.onMonthChangeListener?.onMonthChanged(
                (this.monthCalendar.clone() as Calendar).apply {
                    removeTime()
                    add(Calendar.MONTH, -1)
                    set(Calendar.DAY_OF_MONTH, 1)
                },
                (this.monthCalendar.clone() as Calendar).apply {
                    removeTime()
                    set(Calendar.DAY_OF_MONTH, 1)
                }
            )
        }

        this.setDayClickListeners()

        this.updateCalendarDisplayedContents()
    }

    private fun readAndInitializeAttributes(attrs: AttributeSet?, defStyleAttr: Int) {
        if (attrs == null) return

        context.withStyledAttributes(
            attrs,
            R.styleable.HighlightCalendarView,
            defStyleAttr,
            0
        ) {

            fun color(attrId: Int, defaultRes: Int) =
                getColor(attrId, ContextCompat.getColor(context, defaultRes))

            firstDayOfWeek = DayOfWeek.entries[
                getInt(
                    R.styleable.HighlightCalendarView_firstDayOfWeek,
                    DayOfWeek.SUNDAY.ordinal
                )
            ]

            titleTextColor = color(R.styleable.HighlightCalendarView_titleTextColor, R.color.white)
            titleBackgroundColor =
                color(R.styleable.HighlightCalendarView_titleBackgroundColor, R.color._009AFA)
            titleMonthChangeButtonTint =
                color(R.styleable.HighlightCalendarView_titleMonthChangeButtonTint, R.color._009AFA)

            weekDayBackgroundColor =
                color(R.styleable.HighlightCalendarView_weekDay_backgroundColor, R.color._009AFA)
            weekDayTextColor =
                color(R.styleable.HighlightCalendarView_weekDay_textColor, R.color._009AFA)

            dayTextColorCurrentDay =
                color(R.styleable.HighlightCalendarView_dayTextColorCurrentDay, R.color._009AFA)
            dayTextColorDisabled =
                color(R.styleable.HighlightCalendarView_dayTextColorDisabled, R.color.light_grey)
            dayBackgroundColorDisabled = color(
                R.styleable.HighlightCalendarView_dayBackgroundColorDisabled,
                R.color._trans_white
            )
            dayTextColorEnabled =
                color(R.styleable.HighlightCalendarView_dayTextColorEnabled, R.color.black)
            dayBackgroundColorEnabled =
                color(R.styleable.HighlightCalendarView_dayBackgroundColorEnabled, R.color._009AFA)

            selectedDayBackgroundColor = color(
                R.styleable.HighlightCalendarView_selectedDay_backgroundColor,
                R.color._009AFA
            )
            selectedDayTextColor =
                color(R.styleable.HighlightCalendarView_selectedDay_textColor, R.color.white)

        }
    }


    private fun setDayClickListeners() {
        this.viewBinding.dayOfMonthText1.setOnClickListener { this.onClickDayView(1) }
        this.viewBinding.dayOfMonthText2.setOnClickListener { this.onClickDayView(2) }
        this.viewBinding.dayOfMonthText3.setOnClickListener { this.onClickDayView(3) }
        this.viewBinding.dayOfMonthText4.setOnClickListener { this.onClickDayView(4) }
        this.viewBinding.dayOfMonthText5.setOnClickListener { this.onClickDayView(5) }
        this.viewBinding.dayOfMonthText6.setOnClickListener { this.onClickDayView(6) }
        this.viewBinding.dayOfMonthText7.setOnClickListener { this.onClickDayView(7) }
        this.viewBinding.dayOfMonthText8.setOnClickListener { this.onClickDayView(8) }
        this.viewBinding.dayOfMonthText9.setOnClickListener { this.onClickDayView(9) }
        this.viewBinding.dayOfMonthText10.setOnClickListener { this.onClickDayView(10) }
        this.viewBinding.dayOfMonthText11.setOnClickListener { this.onClickDayView(11) }
        this.viewBinding.dayOfMonthText12.setOnClickListener { this.onClickDayView(12) }
        this.viewBinding.dayOfMonthText13.setOnClickListener { this.onClickDayView(13) }
        this.viewBinding.dayOfMonthText14.setOnClickListener { this.onClickDayView(14) }
        this.viewBinding.dayOfMonthText15.setOnClickListener { this.onClickDayView(15) }
        this.viewBinding.dayOfMonthText16.setOnClickListener { this.onClickDayView(16) }
        this.viewBinding.dayOfMonthText17.setOnClickListener { this.onClickDayView(17) }
        this.viewBinding.dayOfMonthText18.setOnClickListener { this.onClickDayView(18) }
        this.viewBinding.dayOfMonthText19.setOnClickListener { this.onClickDayView(19) }
        this.viewBinding.dayOfMonthText20.setOnClickListener { this.onClickDayView(20) }
        this.viewBinding.dayOfMonthText21.setOnClickListener { this.onClickDayView(21) }
        this.viewBinding.dayOfMonthText22.setOnClickListener { this.onClickDayView(22) }
        this.viewBinding.dayOfMonthText23.setOnClickListener { this.onClickDayView(23) }
        this.viewBinding.dayOfMonthText24.setOnClickListener { this.onClickDayView(24) }
        this.viewBinding.dayOfMonthText25.setOnClickListener { this.onClickDayView(25) }
        this.viewBinding.dayOfMonthText26.setOnClickListener { this.onClickDayView(26) }
        this.viewBinding.dayOfMonthText27.setOnClickListener { this.onClickDayView(27) }
        this.viewBinding.dayOfMonthText28.setOnClickListener { this.onClickDayView(28) }
        this.viewBinding.dayOfMonthText29.setOnClickListener { this.onClickDayView(29) }
        this.viewBinding.dayOfMonthText30.setOnClickListener { this.onClickDayView(30) }
        this.viewBinding.dayOfMonthText31.setOnClickListener { this.onClickDayView(31) }
        this.viewBinding.dayOfMonthText32.setOnClickListener { this.onClickDayView(32) }
        this.viewBinding.dayOfMonthText33.setOnClickListener { this.onClickDayView(33) }
        this.viewBinding.dayOfMonthText34.setOnClickListener { this.onClickDayView(34) }
        this.viewBinding.dayOfMonthText35.setOnClickListener { this.onClickDayView(35) }
        this.viewBinding.dayOfMonthText36.setOnClickListener { this.onClickDayView(36) }
        this.viewBinding.dayOfMonthText37.setOnClickListener { this.onClickDayView(37) }
        this.viewBinding.dayOfMonthText38.setOnClickListener { this.onClickDayView(38) }
        this.viewBinding.dayOfMonthText39.setOnClickListener { this.onClickDayView(39) }
        this.viewBinding.dayOfMonthText40.setOnClickListener { this.onClickDayView(40) }
        this.viewBinding.dayOfMonthText41.setOnClickListener { this.onClickDayView(41) }
        this.viewBinding.dayOfMonthText42.setOnClickListener { this.onClickDayView(42) }
    }

    private fun onClickDayView(cellIndex: Int) {
      //  val dayView = this.getDayViewForCellIndex(cellIndex)
   // if(dayView.date!!.timeInMillis>System.currentTimeMillis()) {
        val selectedDate = this.getDateForCellIndex(cellIndex)
        this.selectedDay = selectedDate
        this.onDateSelectListener?.onDateSelected(selectedDate)
  //  }

    }

    private fun updateCalendarDisplayedContents() {
        this.setMonthTitle()
        this.setWeekDayNames()
        this.setMonthDayTexts()
        this.highlightCurrentDay()
        this.decorateMonthDays()
        this.highlightSelectedDay()

    }

    private fun setMonthTitle() {
        val userLocale = context.resources.configuration.locales[0] // e.g., zh_TW, zh_CN, id, etc.
        val monthYearFormat =
            SimpleDateFormat("MMMM yyyy", userLocale) // e.g., "July 2025", "Juli 2025", "七月 2025"
        val formattedMonthYear = monthYearFormat.format(monthCalendar.time)
        viewBinding.monthTitle.text = formattedMonthYear
        FontManager.applyLocalizedFont(this.viewBinding.monthTitle,context)

      //  this.viewBinding.monthTitle.setTextColor(this.titleTextColor)
        this.viewBinding.titleLayout.setBackgroundColor(this.titleBackgroundColor)
        this.viewBinding.buttonPreviousMonth.imageTintList = ColorStateList.valueOf(
            this.titleMonthChangeButtonTint
        )
        this.viewBinding.buttonNextMonth.imageTintList = ColorStateList.valueOf(
            this.titleMonthChangeButtonTint
        )
    }

    private fun setWeekDayNames() {
        when (this.monthCalendar.firstDayOfWeek) {
            Calendar.SUNDAY -> {
                this.viewBinding.weekDay1.text =
                    context.resources.getString(R.string.label_dayOfWeek_short_sunday)
                this.viewBinding.weekDay2.text =
                    context.resources.getString(R.string.label_dayOfWeek_short_monday)
                this.viewBinding.weekDay3.text =
                    context.resources.getString(R.string.label_dayOfWeek_short_tuesday)
                this.viewBinding.weekDay4.text =
                    context.resources.getString(R.string.label_dayOfWeek_short_wednesday)
                this.viewBinding.weekDay5.text =
                    context.resources.getString(R.string.label_dayOfWeek_short_thursday)
                this.viewBinding.weekDay6.text =
                    context.resources.getString(R.string.label_dayOfWeek_short_friday)
                this.viewBinding.weekDay7.text =
                    context.resources.getString(R.string.label_dayOfWeek_short_saturday)
            }
            Calendar.MONDAY -> {
                this.viewBinding.weekDay1.text =
                    context.resources.getString(R.string.label_dayOfWeek_short_monday)
                this.viewBinding.weekDay2.text =
                    context.resources.getString(R.string.label_dayOfWeek_short_tuesday)
                this.viewBinding.weekDay3.text =
                    context.resources.getString(R.string.label_dayOfWeek_short_wednesday)
                this.viewBinding.weekDay4.text =
                    context.resources.getString(R.string.label_dayOfWeek_short_thursday)
                this.viewBinding.weekDay5.text =
                    context.resources.getString(R.string.label_dayOfWeek_short_friday)
                this.viewBinding.weekDay6.text =
                    context.resources.getString(R.string.label_dayOfWeek_short_saturday)
                this.viewBinding.weekDay7.text =
                    context.resources.getString(R.string.label_dayOfWeek_short_sunday)
            }
            Calendar.TUESDAY -> {
                this.viewBinding.weekDay1.text =
                    context.resources.getString(R.string.label_dayOfWeek_short_tuesday)
                this.viewBinding.weekDay2.text =
                    context.resources.getString(R.string.label_dayOfWeek_short_wednesday)
                this.viewBinding.weekDay3.text =
                    context.resources.getString(R.string.label_dayOfWeek_short_thursday)
                this.viewBinding.weekDay4.text =
                    context.resources.getString(R.string.label_dayOfWeek_short_friday)
                this.viewBinding.weekDay5.text =
                    context.resources.getString(R.string.label_dayOfWeek_short_saturday)
                this.viewBinding.weekDay6.text =
                    context.resources.getString(R.string.label_dayOfWeek_short_sunday)
                this.viewBinding.weekDay7.text =
                    context.resources.getString(R.string.label_dayOfWeek_short_monday)
            }
            Calendar.WEDNESDAY -> {
                this.viewBinding.weekDay1.text =
                    context.resources.getString(R.string.label_dayOfWeek_short_wednesday)
                this.viewBinding.weekDay2.text =
                    context.resources.getString(R.string.label_dayOfWeek_short_thursday)
                this.viewBinding.weekDay3.text =
                    context.resources.getString(R.string.label_dayOfWeek_short_friday)
                this.viewBinding.weekDay4.text =
                    context.resources.getString(R.string.label_dayOfWeek_short_saturday)
                this.viewBinding.weekDay5.text =
                    context.resources.getString(R.string.label_dayOfWeek_short_sunday)
                this.viewBinding.weekDay6.text =
                    context.resources.getString(R.string.label_dayOfWeek_short_monday)
                this.viewBinding.weekDay7.text =
                    context.resources.getString(R.string.label_dayOfWeek_short_tuesday)
            }
            Calendar.THURSDAY -> {
                this.viewBinding.weekDay1.text =
                    context.resources.getString(R.string.label_dayOfWeek_short_thursday)
                this.viewBinding.weekDay2.text =
                    context.resources.getString(R.string.label_dayOfWeek_short_friday)
                this.viewBinding.weekDay3.text =
                    context.resources.getString(R.string.label_dayOfWeek_short_saturday)
                this.viewBinding.weekDay4.text =
                    context.resources.getString(R.string.label_dayOfWeek_short_sunday)
                this.viewBinding.weekDay5.text =
                    context.resources.getString(R.string.label_dayOfWeek_short_monday)
                this.viewBinding.weekDay6.text =
                    context.resources.getString(R.string.label_dayOfWeek_short_tuesday)
                this.viewBinding.weekDay7.text =
                    context.resources.getString(R.string.label_dayOfWeek_short_wednesday)
            }
            Calendar.FRIDAY -> {
                this.viewBinding.weekDay1.text =
                    context.resources.getString(R.string.label_dayOfWeek_short_friday)
                this.viewBinding.weekDay2.text =
                    context.resources.getString(R.string.label_dayOfWeek_short_saturday)
                this.viewBinding.weekDay3.text =
                    context.resources.getString(R.string.label_dayOfWeek_short_sunday)
                this.viewBinding.weekDay4.text =
                    context.resources.getString(R.string.label_dayOfWeek_short_monday)
                this.viewBinding.weekDay5.text =
                    context.resources.getString(R.string.label_dayOfWeek_short_tuesday)
                this.viewBinding.weekDay6.text =
                    context.resources.getString(R.string.label_dayOfWeek_short_wednesday)
                this.viewBinding.weekDay7.text =
                    context.resources.getString(R.string.label_dayOfWeek_short_thursday)
            }
            Calendar.SATURDAY -> {
                this.viewBinding.weekDay1.text =
                    context.resources.getString(R.string.label_dayOfWeek_short_saturday)
                this.viewBinding.weekDay2.text =
                    context.resources.getString(R.string.label_dayOfWeek_short_sunday)
                this.viewBinding.weekDay3.text =
                    context.resources.getString(R.string.label_dayOfWeek_short_monday)
                this.viewBinding.weekDay4.text =
                    context.resources.getString(R.string.label_dayOfWeek_short_tuesday)
                this.viewBinding.weekDay5.text =
                    context.resources.getString(R.string.label_dayOfWeek_short_wednesday)
                this.viewBinding.weekDay6.text =
                    context.resources.getString(R.string.label_dayOfWeek_short_thursday)
                this.viewBinding.weekDay7.text =
                    context.resources.getString(R.string.label_dayOfWeek_short_friday)
            }
        }

        this.viewBinding.weekLayout.setBackgroundColor(this.weekDayBackgroundColor)
        this.viewBinding.weekDay1.setTextColor(this.weekDayTextColor)
        this.viewBinding.weekDay2.setTextColor(this.weekDayTextColor)
        this.viewBinding.weekDay3.setTextColor(this.weekDayTextColor)
        this.viewBinding.weekDay4.setTextColor(this.weekDayTextColor)
        this.viewBinding.weekDay5.setTextColor(this.weekDayTextColor)
        this.viewBinding.weekDay6.setTextColor(this.weekDayTextColor)
        this.viewBinding.weekDay7.setTextColor(this.weekDayTextColor)
    }

    private fun setMonthDayTexts() {
        this.setRowVisibility(this.numberOfRowsToDisplayInCurrentMonthCalendar())

        for (cellIndex in 1..this.numberOfDaysTotalToBeDisplayed()) {
            val dayView = this.getDayViewForCellIndex(cellIndex)
            val date = this.getDateForCellIndex(cellIndex)

            dayView.bind(date)

            if (!monthCalendar.isSameMonth(date)) {
                dayView.setBackgroundColor(this.dayBackgroundColorDisabled)
                dayView.setTextColor(this.dayTextColorDisabled)
                dayView.isClickable =false
            } else {
                dayView.isClickable =true
                dayView.setBackgroundColor(this.dayBackgroundColorEnabled)
                dayView.setTextColor(this.dayTextColorEnabled)
            }
        }
    }

    private fun highlightCurrentDay() {
        val currentDayDate = Calendar.getInstance().removeTime()
        if (isDateDisplayedCurrently(currentDayDate)) {
            val cellIndex = this.getIndexOfCellForDate(currentDayDate)
            val dayView = this.getDayViewForCellIndex(cellIndex)
            dayView.background = AppCompatResources.getDrawable(context,this.currentDayBackgroundDrawable)
            dayView.setTextColor(this.dayTextColorCurrentDay)
        }
    }

    private fun decorateMonthDays() {
        for (decorator in this.highLightDayDecorators.filter { isDateDisplayedCurrently(it.date) }) {
            val cellIndex = this.getIndexOfCellForDate(decorator.date)
            val dayView = this.getDayViewForCellIndex(cellIndex)
            dayView.decorate(
                textColor = decorator.textColor,
                drawableRes = decorator.drawableRes,
                decorator.workerDay, decorator.isInterview, decorator.isFutureDays
            )
        }
    }

    private fun highlightSelectedDay() {
        val selectedDay = this.selectedDay?.removeTime()
        if (selectedDay != null) {
            val cellIndex = this.getIndexOfCellForDate(selectedDay)
            val dayView = this.getDayViewForCellIndex(cellIndex)
            dayView.setBackgroundDrawable(this.selectedDayBackgroundDrawable)
          //  dayView.setBackgroundColor(this.selectedDayBackgroundColor)
            dayView.setTextColor(this.selectedDayTextColor)
        }
    }

    private fun setRowVisibility(rowsToDisplay: Int) {
        this.viewBinding.weekRow1.visibility = if (rowsToDisplay > 0) {
            VISIBLE
        } else {
            GONE
        }
        this.viewBinding.weekRow2.visibility = if (rowsToDisplay > 1) {
            VISIBLE
        } else {
            GONE
        }
        this.viewBinding.weekRow3.visibility = if (rowsToDisplay > 2) {
            VISIBLE
        } else {
            GONE
        }
        this.viewBinding.weekRow4.visibility = if (rowsToDisplay > 3) {
            VISIBLE
        } else {
            GONE
        }
        this.viewBinding.weekRow5.visibility = if (rowsToDisplay > 4) {
            VISIBLE
        } else {
            GONE
        }
        this.viewBinding.weekRow6.visibility = if (rowsToDisplay > 5) {
            VISIBLE
        } else {
            GONE
        }
    }

    /**
     * Returns day-view for cell index
     *
     * @param cellIndex Index of cell from 1 to 42
     */
    private fun getDayViewForCellIndex(cellIndex: Int): DayView {
        return when (cellIndex) {
            1 -> this.viewBinding.dayOfMonthText1
            2 -> this.viewBinding.dayOfMonthText2
            3 -> this.viewBinding.dayOfMonthText3
            4 -> this.viewBinding.dayOfMonthText4
            5 -> this.viewBinding.dayOfMonthText5
            6 -> this.viewBinding.dayOfMonthText6
            7 -> this.viewBinding.dayOfMonthText7
            8 -> this.viewBinding.dayOfMonthText8
            9 -> this.viewBinding.dayOfMonthText9
            10 -> this.viewBinding.dayOfMonthText10
            11 -> this.viewBinding.dayOfMonthText11
            12 -> this.viewBinding.dayOfMonthText12
            13 -> this.viewBinding.dayOfMonthText13
            14 -> this.viewBinding.dayOfMonthText14
            15 -> this.viewBinding.dayOfMonthText15
            16 -> this.viewBinding.dayOfMonthText16
            17 -> this.viewBinding.dayOfMonthText17
            18 -> this.viewBinding.dayOfMonthText18
            19 -> this.viewBinding.dayOfMonthText19
            20 -> this.viewBinding.dayOfMonthText20
            21 -> this.viewBinding.dayOfMonthText21
            22 -> this.viewBinding.dayOfMonthText22
            23 -> this.viewBinding.dayOfMonthText23
            24 -> this.viewBinding.dayOfMonthText24
            25 -> this.viewBinding.dayOfMonthText25
            26 -> this.viewBinding.dayOfMonthText26
            27 -> this.viewBinding.dayOfMonthText27
            28 -> this.viewBinding.dayOfMonthText28
            29 -> this.viewBinding.dayOfMonthText29
            30 -> this.viewBinding.dayOfMonthText30
            31 -> this.viewBinding.dayOfMonthText31
            32 -> this.viewBinding.dayOfMonthText32
            33 -> this.viewBinding.dayOfMonthText33
            34 -> this.viewBinding.dayOfMonthText34
            35 -> this.viewBinding.dayOfMonthText35
            36 -> this.viewBinding.dayOfMonthText36
            37 -> this.viewBinding.dayOfMonthText37
            38 -> this.viewBinding.dayOfMonthText38
            39 -> this.viewBinding.dayOfMonthText39
            40 -> this.viewBinding.dayOfMonthText40
            41 -> this.viewBinding.dayOfMonthText41
            42 -> this.viewBinding.dayOfMonthText42
            else -> throw IllegalArgumentException("Cell-Index: $cellIndex out of range (1-42)")
        }
    }

    private fun numberOfRowsToDisplayInCurrentMonthCalendar(): Int {
        val numberOfPreviousMonthDays = this.numberOfDaysOfPreviousMonthToBeDisplayed()
        val numberOfCurrentMonthDays = this.monthCalendar.getActualMaximum(Calendar.DAY_OF_MONTH)
        val numberOfNextMonthDays = this.numberOfDaysOfNextMonthToBeDisplayed()

        return ceil((numberOfPreviousMonthDays + numberOfCurrentMonthDays + numberOfNextMonthDays).toDouble() / 7.toDouble()).toInt()
    }

    private fun numberOfDaysTotalToBeDisplayed(): Int {
        return this.numberOfDaysOfPreviousMonthToBeDisplayed() +
                this.monthCalendar.getActualMaximum(Calendar.DAY_OF_MONTH) +
                this.numberOfDaysOfNextMonthToBeDisplayed()
    }

    private fun numberOfDaysOfPreviousMonthToBeDisplayed(): Int {
        val tempCalendar = (this.monthCalendar.clone() as Calendar).apply {
            set(Calendar.DAY_OF_MONTH, 1)
        }

        // Since if column for first day of month is 0 then no days of previous month are displayed
        // and if column is 6 then 6 days of previous month are displayed. Same goes for all
        // values in between
        return this.getWeekColumnForDate(tempCalendar)
    }

    private fun numberOfDaysOfNextMonthToBeDisplayed(): Int {
        val tempCalendar = (this.monthCalendar.clone() as Calendar)
        tempCalendar.set(
            Calendar.DAY_OF_MONTH,
            tempCalendar.getActualMaximum(Calendar.DAY_OF_MONTH)
        )

        // Since if column for last day of month is 0 then 6 days of next month are displayed
        // and if column is 6 then 0 days of next month are displayed. Similar logic goes for all
        // values in between
        return (6 - this.getWeekColumnForDate(tempCalendar))
    }

    private fun getDateForCellIndex(cellIndex: Int): Calendar {
        if (cellIndex <= this.numberOfDaysOfPreviousMonthToBeDisplayed()) {
            val previousMonthCalendar = (this.monthCalendar.clone() as Calendar).apply {
                add(Calendar.MONTH, -1)
            }
            val dayOfPreviousMonth =
                previousMonthCalendar.getActualMaximum(Calendar.DAY_OF_MONTH) - this.numberOfDaysOfPreviousMonthToBeDisplayed() + cellIndex

            previousMonthCalendar.set(Calendar.DAY_OF_MONTH, dayOfPreviousMonth)

            return previousMonthCalendar
        } else if (cellIndex <= (this.numberOfDaysOfPreviousMonthToBeDisplayed() + this.monthCalendar.getActualMaximum(
                Calendar.DAY_OF_MONTH
            ))) {
            val tempCalendar = this.monthCalendar.clone() as Calendar
            tempCalendar.set(
                Calendar.DAY_OF_MONTH,
                (cellIndex - this.numberOfDaysOfPreviousMonthToBeDisplayed()))
            return tempCalendar
        } else if (cellIndex <= this.numberOfDaysTotalToBeDisplayed()) {
            val nextMonthDate =
                cellIndex - (this.numberOfDaysOfPreviousMonthToBeDisplayed() + this.monthCalendar.getActualMaximum(
                    Calendar.DAY_OF_MONTH
                ))

            return (monthCalendar.clone() as Calendar).apply {
                add(Calendar.MONTH, 1)
                set(Calendar.DAY_OF_MONTH, nextMonthDate)
            }
        } else {
            throw IllegalArgumentException() // ToDo: Add proper explanation
        }
    }

    /**
     * @return Index of cell, starting from 1 and ending at 42
     */
    private fun getIndexOfCellForDate(date: Calendar): Int {
        val daysOfPreviousMonthToDisplay = this.numberOfDaysOfPreviousMonthToBeDisplayed()
        val daysOfNextMonthToDisplay = this.numberOfDaysOfNextMonthToBeDisplayed()
        return when {
            date.isThisCalendarOfPreviousMonthFrom(this.monthCalendar) -> {
                val lastDateOfPreviousMonth = date.getActualMaximum(Calendar.DAY_OF_MONTH)
                val currentDate = date.get(Calendar.DAY_OF_MONTH)

                val cellIndex =
                    daysOfPreviousMonthToDisplay - (lastDateOfPreviousMonth - currentDate)
                if (cellIndex > 0) {
                    cellIndex
                } else {
                    throw IllegalStateException("This date shouldn't be displayed: $date")
                }
            }
            date.isThisCalendarOfNextMonthFrom(this.monthCalendar) -> {
                val daysInCurrentMonth = this.monthCalendar.getActualMaximum(Calendar.DAY_OF_MONTH)
                val currentDate = date.get(Calendar.DAY_OF_MONTH)

                if (currentDate > daysOfNextMonthToDisplay) {
                    throw IllegalStateException("This date shouldn't be display: $date")
                } else {
                    val cellIndex = daysOfPreviousMonthToDisplay + daysInCurrentMonth + currentDate

                    cellIndex
                }
            }
            else -> {
                val currentDate = date.get(Calendar.DAY_OF_MONTH)
                val cellIndex = daysOfPreviousMonthToDisplay + currentDate

                cellIndex
            }
        }
    }

    private fun getWeekColumnForDate(date: Calendar): Int {
        val weekDay = this.getWeekDayForDate(date)
        return when (this.firstDayOfWeek) {
            DayOfWeek.SUNDAY -> {
                when (weekDay) {
                    Calendar.SUNDAY -> 0
                    Calendar.MONDAY -> 1
                    Calendar.TUESDAY -> 2
                    Calendar.WEDNESDAY -> 3
                    Calendar.THURSDAY -> 4
                    Calendar.FRIDAY -> 5
                    Calendar.SATURDAY -> 6
                    else -> throw IllegalStateException("$weekDay should be from Sunday to Saturday only")
                }
            }
            DayOfWeek.MONDAY -> {
                when (weekDay) {
                    Calendar.MONDAY -> 0
                    Calendar.TUESDAY -> 1
                    Calendar.WEDNESDAY -> 2
                    Calendar.THURSDAY -> 3
                    Calendar.FRIDAY -> 4
                    Calendar.SATURDAY -> 5
                    Calendar.SUNDAY -> 6
                    else -> throw IllegalStateException("$weekDay should be from Sunday to Saturday only")
                }
            }
            DayOfWeek.TUESDAY -> {
                when (weekDay) {
                    Calendar.TUESDAY -> 0
                    Calendar.WEDNESDAY -> 1
                    Calendar.THURSDAY -> 2
                    Calendar.FRIDAY -> 3
                    Calendar.SATURDAY -> 4
                    Calendar.SUNDAY -> 5
                    Calendar.MONDAY -> 6
                    else -> throw IllegalStateException("$weekDay should be from Sunday to Saturday only")
                }
            }
            DayOfWeek.WEDNESDAY -> {
                when (weekDay) {
                    Calendar.WEDNESDAY -> 0
                    Calendar.THURSDAY -> 1
                    Calendar.FRIDAY -> 2
                    Calendar.SATURDAY -> 3
                    Calendar.SUNDAY -> 4
                    Calendar.MONDAY -> 5
                    Calendar.TUESDAY -> 6
                    else -> throw IllegalStateException("$weekDay should be from Sunday to Saturday only")
                }
            }
            DayOfWeek.THURSDAY -> {
                when (weekDay) {
                    Calendar.THURSDAY -> 0
                    Calendar.FRIDAY -> 1
                    Calendar.SATURDAY -> 2
                    Calendar.SUNDAY -> 3
                    Calendar.MONDAY -> 4
                    Calendar.TUESDAY -> 5
                    Calendar.WEDNESDAY -> 6
                    else -> throw IllegalStateException("$weekDay should be from Sunday to Saturday only")
                }
            }
            DayOfWeek.FRIDAY -> {
                when (weekDay) {
                    Calendar.FRIDAY -> 0
                    Calendar.SATURDAY -> 1
                    Calendar.SUNDAY -> 2
                    Calendar.MONDAY -> 3
                    Calendar.TUESDAY -> 4
                    Calendar.WEDNESDAY -> 5
                    Calendar.THURSDAY -> 6
                    else -> throw IllegalStateException("$weekDay should be from Sunday to Saturday only")
                }
            }
            DayOfWeek.SATURDAY -> {
                when (weekDay) {
                    Calendar.SATURDAY -> 0
                    Calendar.SUNDAY -> 1
                    Calendar.MONDAY -> 2
                    Calendar.TUESDAY -> 3
                    Calendar.WEDNESDAY -> 4
                    Calendar.THURSDAY -> 5
                    Calendar.FRIDAY -> 6
                    else -> throw IllegalStateException("$weekDay should be from Sunday to Saturday only")
                }
            }
        }
    }

    private fun getWeekDayForDate(date: Calendar): Int {
        return date.get(Calendar.DAY_OF_WEEK)
    }

    private fun isDateDisplayedCurrently(date: Calendar): Boolean {
        val strippedDate = date.removeTime()

        val minimumDisplayedDate = (this.monthCalendar.clone() as Calendar).apply {
            set(Calendar.DAY_OF_MONTH, 1)
            add(Calendar.DAY_OF_MONTH, (0 - numberOfDaysOfPreviousMonthToBeDisplayed()))
            removeTime()
        }
        val maximumDisplayedDate = (this.monthCalendar.clone() as Calendar).apply {
            set(Calendar.DAY_OF_MONTH, monthCalendar.getActualMaximum(Calendar.DAY_OF_MONTH))
            add(Calendar.DAY_OF_MONTH, numberOfDaysOfNextMonthToBeDisplayed())
            removeTime()
        }

        return ((strippedDate.after(minimumDisplayedDate) || strippedDate.isSameDay(
            minimumDisplayedDate
        )) && (strippedDate.before(maximumDisplayedDate) || strippedDate.isSameDay(
            maximumDisplayedDate
        )))
    }

}
