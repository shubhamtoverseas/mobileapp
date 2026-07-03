package ai.maidmatch.ui.worker.activities

import ai.maidmatch.R
import ai.maidmatch.base.BaseActivity
import android.app.AlertDialog
import android.graphics.Color
import android.view.View
import android.widget.ImageView
import android.widget.TextView
import androidx.core.content.res.ResourcesCompat
import androidx.core.graphics.drawable.toDrawable
import com.shawnlin.numberpicker.NumberPicker
import java.util.Calendar
import java.util.Locale

/**
 * Month/year wheel picker for a work-experience start or end date.
 *
 * Extracted verbatim from `AddNewExperienceActivity.openMonthYearDialog` (~250 lines
 * of dialog/wheel plumbing). The activity now only supplies the current dates and
 * reacts to the chosen value through [show]'s `onConfirm` callback; everything about
 * building and wiring the dialog lives here and is reusable by any screen that picks
 * a work-experience month/year.
 *
 * The shared month/year lists and the allowed-month rules come from [BaseActivity]
 * (`startYearList`/`endYearList`/`startMonthList`/`endMonthList`,
 * `getStartAllowedMonths`/`getEndAllowedMonths`).
 */
class WorkExperienceMonthYearPicker(private val activity: BaseActivity) {

    /**
     * Shows the picker.
     *
     * @param isEnd        true for the end-date picker, false for the start-date picker.
     * @param apiStartDate current start date as "yyyy-MM" (or empty); used to restrict
     *                     selectable end years/months to at least one month after start.
     * @param apiEndDate   current end date as "yyyy-MM" (or empty).
     * @param onConfirm    called when the user taps Done, with the chosen
     *                     `apiValue` ("yyyy-MM"), `year` ("yyyy") and localized `monthName`.
     */
    fun show(
        isEnd: Boolean,
        apiStartDate: String,
        apiEndDate: String,
        onConfirm: (apiValue: String, year: String, monthName: String) -> Unit,
    ) {
        val calendar = Calendar.getInstance()
        val currentYear = calendar.get(Calendar.YEAR)
        val currentMonth = calendar.get(Calendar.MONTH) + 1

        val dialog = AlertDialog.Builder(activity, R.style.dialog_theme)
            .setView(R.layout.dialog_month_year_picker)
            .setCancelable(true)
            .create()

        dialog.window?.setBackgroundDrawable(Color.TRANSPARENT.toDrawable())
        dialog.window?.setDimAmount(0F)
        dialog.show()

        val monthPicker = dialog.findViewById<NumberPicker>(R.id.monthPicker)!!
        val yearPicker = dialog.findViewById<NumberPicker>(R.id.yearPicker)!!
        val btnClear = dialog.findViewById<TextView>(R.id.btnNo)!!
        val btnDone = dialog.findViewById<TextView>(R.id.btnDone)!!
        val imvCross = dialog.findViewById<ImageView>(R.id.imvCross)!!

        // ===== DATA SOURCE BASED ON TYPE =====
        val yearList = if (!isEnd) activity.startYearList else activity.endYearList
        val monthList = if (!isEnd) activity.startMonthList else activity.endMonthList

        val yearData = yearList
            .map { it.name.toInt() }
            .sorted()
            .let { years ->
                if (!isEnd) {
                    years.filter { it <= currentYear }
                } else {
                    if (apiStartDate.isEmpty()) {
                        years
                    } else {
                        val startYear = apiStartDate.split("-")[0].toInt()
                        years.filter { it >= startYear }   // ⭐ only future years
                    }
                }
            }.map { it.toString() }.toTypedArray()

        yearPicker.displayedValues = null
        yearPicker.minValue = 0
        yearPicker.maxValue = yearData.size - 1
        yearPicker.displayedValues = yearData

        yearPicker.setSelectedTypeface(ResourcesCompat.getFont(yearPicker.context, R.font.mabry_pro))
        yearPicker.typeface = ResourcesCompat.getFont(yearPicker.context, R.font.mabry_pro)
        yearPicker.textColor = yearPicker.context.getColor(R.color._898989)
        yearPicker.selectedTextColor = yearPicker.context.getColor(R.color.black)
        yearPicker.wrapSelectorWheel = false

        // ⭐ Derive initial year/month from the actual selected date
        val selectedApiDate = if (!isEnd) apiStartDate else apiEndDate
        var initialYearIndex: Int
        var initialMonthId = -1

        if (selectedApiDate.isNotEmpty()) {
            try {
                val parts = selectedApiDate.split("-")
                val selYear = parts[0]
                val selMonth = parts[1].toInt()

                initialYearIndex = yearData.indexOf(selYear).takeIf { it != -1 }
                    ?: yearData.lastIndex

                initialMonthId = selMonth
            } catch (_: Exception) {
                initialYearIndex = yearData.lastIndex
            }
        } else {
            // ✅ DEFAULT TO CURRENT YEAR
            initialYearIndex = yearData.indexOf(currentYear.toString())
                .takeIf { it != -1 } ?: yearData.lastIndex

            initialMonthId = currentMonth
        }

        yearPicker.value = initialYearIndex.coerceAtMost(yearData.lastIndex)

        // ===== MONTH SETUP =====
        fun setupMonthPicker(yearIndex: Int, targetMonthId: Int = -1) {
            val selectedYear = yearData[yearIndex].toInt()

            monthList.clear()

            if (!isEnd) {
                monthList.addAll(activity.getStartAllowedMonths(selectedYear))
            } else {
                val rawMonths = activity.getEndAllowedMonths(selectedYear)

                val filteredMonths = if (apiStartDate.isNotEmpty()) {
                    val startParts = apiStartDate.split("-")
                    val startYear = startParts[0].toInt()
                    val startMonth = startParts[1].toInt()

                    rawMonths.filter { item ->
                        val endMonth = item.id
                        val startTotal = startYear * 12 + startMonth
                        val endTotal = selectedYear * 12 + endMonth
                        endTotal >= startTotal + 1   // 🔥 At least 1 month after start
                    }
                } else {
                    rawMonths
                }

                monthList.addAll(filteredMonths)
            }

            val validMonths =
                if (!isEnd && selectedYear == currentYear) {
                    monthList.take(currentMonth)
                } else {
                    monthList
                }

            val monthNames = validMonths.map { it.name }.toTypedArray()

            monthPicker.displayedValues = null
            monthPicker.minValue = 0
            monthPicker.maxValue = monthNames.lastIndex
            monthPicker.displayedValues = monthNames

            monthPicker.setSelectedTypeface(ResourcesCompat.getFont(monthPicker.context, R.font.mabry_pro))
            monthPicker.typeface = ResourcesCompat.getFont(monthPicker.context, R.font.mabry_pro)
            monthPicker.textColor = monthPicker.context.getColor(R.color._898989)
            monthPicker.selectedTextColor = monthPicker.context.getColor(R.color.black)
            monthPicker.wrapSelectorWheel = false

            // ⭐ Position month picker to the target month (by id), or current month
            val targetMonth = if (targetMonthId > 0) targetMonthId else currentMonth
            val newMonth = validMonths.indexOfFirst { it.id == targetMonth }
                .takeIf { it != -1 } ?: 0
            monthPicker.value = newMonth
        }

        setupMonthPicker(yearPicker.value, initialMonthId)

        yearPicker.setOnValueChangedListener { _, _, newVal ->
            setupMonthPicker(newVal)
        }

        // ===== CLEAR =====
        btnClear.setOnClickListener {
            val yearIndex = yearData.indexOf(currentYear.toString())
            if (yearIndex != -1) {
                yearPicker.value = yearIndex
                setupMonthPicker(yearIndex)
            }
            val resetMonth = (currentMonth - 1).coerceAtMost(monthPicker.maxValue)
            monthPicker.value = resetMonth
        }

        // ===== CONFIRM =====
        btnDone.setOnClickListener {
            val yearIndex = yearPicker.value
            val monthIndex = monthPicker.value

            val year = yearData[yearIndex]
            val monthNum = monthList[monthIndex].id

            val apiValue = String.format(Locale.US, "%s-%02d", year, monthNum)

            onConfirm(apiValue, year, monthList[monthIndex].name)
            dialog.dismiss()
        }

        imvCross.setOnClickListener { dialog.dismiss() }
    }
}
