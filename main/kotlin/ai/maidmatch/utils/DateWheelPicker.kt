package ai.maidmatch.utils

import ai.maidmatch.R
import android.app.Activity
import android.app.AlertDialog
import android.graphics.Color
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup.LayoutParams.MATCH_PARENT
import android.widget.ImageView
import android.widget.TextView
import androidx.core.graphics.drawable.toDrawable
import com.shawnlin.numberpicker.NumberPicker
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

/**
 * Reusable iPhone-style day / month / year wheel date picker (date-picker UI consistency).
 *
 * Renders [R.layout.dialog_wheel_day_month_year] (bottom-sheet, three [NumberPicker] wheels with a
 * centre highlight strip) and replaces the per-screen native `DatePicker` spinners so every full-date
 * field looks the same as the iOS reference. Month names follow the app's current locale (e.g. Maret /
 * April / Mei for Indonesian) rather than hardcoded English.
 *
 * @param prefillDisplay existing value as `dd/MM/yyyy` (null / blank / "null" -> defaults to today).
 * @param minDate inclusive earliest selectable date.
 * @param maxDate inclusive latest selectable date.
 * @param onClear optional Clear ("Hapus") handler. When supplied, Clear runs it and dismisses (used by
 *        filter screens that reset the field to "Any"); when null, Clear just resets the wheels to today.
 * @param onDateSelected invoked on Confirm with (display = `dd/MM/yyyy`, api = `yyyy-MM-dd`).
 */
class DateWheelPicker(
    private val activity: Activity,
    private val prefillDisplay: String?,
    private val minDate: Calendar,
    private val maxDate: Calendar,
    private val onClear: (() -> Unit)? = null,
    private val onDateSelected: (display: String, api: String) -> Unit,
) {

    private var dialog: AlertDialog? = null

    fun show() {
        val view = LayoutInflater.from(activity)
            .inflate(R.layout.dialog_wheel_day_month_year, null, false)

        dialog = AlertDialog.Builder(activity, R.style.dialog_theme)
            .setView(view)
            .setCancelable(true)
            .create()

        dialog?.window?.apply {
            setBackgroundDrawable(Color.TRANSPARENT.toDrawable())
            setDimAmount(0f)
            setLayout(MATCH_PARENT, MATCH_PARENT)
        }
        dialog?.show()

        val dayPicker = view.findViewById<NumberPicker>(R.id.dayPicker)
        val monthPicker = view.findViewById<NumberPicker>(R.id.monthPicker)
        val yearPicker = view.findViewById<NumberPicker>(R.id.yearPicker)
        val tvError = view.findViewById<TextView>(R.id.txtErrorDate)
        val btnDone = view.findViewById<TextView>(R.id.btnDone)
        val btnClear = view.findViewById<TextView>(R.id.btnNo)
        val btnClose = view.findViewById<ImageView>(R.id.imvCross)

        // Localized full month names from the app's active locale.
        val locale: Locale = activity.resources.configuration.locales[0]
        val monthFormat = SimpleDateFormat("MMMM", locale)
        val months = Array(12) { i ->
            val c = Calendar.getInstance().apply { set(Calendar.MONTH, i); set(Calendar.DAY_OF_MONTH, 1) }
            monthFormat.format(c.time)
        }
        monthPicker.minValue = 0
        monthPicker.maxValue = 11
        monthPicker.displayedValues = months

        yearPicker.minValue = minDate.get(Calendar.YEAR)
        yearPicker.maxValue = maxDate.get(Calendar.YEAR)
        yearPicker.setFormatter { it.toString() }

        // Selectable range normalized to whole days so a time-of-day component never trips validation.
        val rangeStart = (minDate.clone() as Calendar).atStartOfDay()
        val rangeEnd = (maxDate.clone() as Calendar).atEndOfDay()

        // Prefill from the existing value (clamped into range); default to today.
        val cal = Calendar.getInstance()
        try {
            if (!prefillDisplay.isNullOrEmpty() && prefillDisplay != "null") {
                SimpleDateFormat("dd/MM/yyyy", Locale.getDefault()).parse(prefillDisplay)?.let { cal.time = it }
            }
        } catch (_: Exception) { /* keep today */ }
        if (cal.timeInMillis < rangeStart.timeInMillis) cal.timeInMillis = rangeStart.timeInMillis
        if (cal.timeInMillis > rangeEnd.timeInMillis) cal.timeInMillis = rangeEnd.timeInMillis

        yearPicker.value = cal.get(Calendar.YEAR)
        monthPicker.value = cal.get(Calendar.MONTH)

        fun updateDays() {
            val temp = Calendar.getInstance().apply { set(yearPicker.value, monthPicker.value, 1) }
            val maxDay = temp.getActualMaximum(Calendar.DAY_OF_MONTH)
            dayPicker.minValue = 1
            dayPicker.maxValue = maxDay
            if (dayPicker.value > maxDay) dayPicker.value = maxDay
        }
        dayPicker.value = cal.get(Calendar.DAY_OF_MONTH)
        updateDays()

        monthPicker.setOnValueChangedListener { _, _, _ -> updateDays() }
        yearPicker.setOnValueChangedListener { _, _, _ -> updateDays() }

        btnClose.setOnClickListener { dialog?.dismiss() }

        btnClear.setOnClickListener {
            val clear = onClear
            if (clear != null) {
                // Filter-style Clear: wipe the field (e.g. back to "Any") and close.
                clear()
                dialog?.dismiss()
            } else {
                // Default Clear: reset the wheels to today (clamped to range) without dismissing —
                // matches the prior native-picker behavior of resetting the spinner.
                val now = Calendar.getInstance()
                if (now.timeInMillis < rangeStart.timeInMillis) now.timeInMillis = rangeStart.timeInMillis
                if (now.timeInMillis > rangeEnd.timeInMillis) now.timeInMillis = rangeEnd.timeInMillis
                yearPicker.value = now.get(Calendar.YEAR)
                monthPicker.value = now.get(Calendar.MONTH)
                updateDays()
                dayPicker.value = now.get(Calendar.DAY_OF_MONTH)
            }
        }

        btnDone.setOnClickListener {
            val selected = Calendar.getInstance().apply {
                set(yearPicker.value, monthPicker.value, dayPicker.value)
            }.atStartOfDay()

            if (selected.timeInMillis < rangeStart.timeInMillis ||
                selected.timeInMillis > rangeEnd.timeInMillis
            ) {
                tvError.visibility = View.VISIBLE
                return@setOnClickListener
            }
            tvError.visibility = View.GONE

            val api = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).format(selected.time)
            val display = SimpleDateFormat("dd/MM/yyyy", Locale.getDefault()).format(selected.time)
            onDateSelected(display, api)
            dialog?.dismiss()
        }
    }

    private fun Calendar.atStartOfDay(): Calendar = apply {
        set(Calendar.HOUR_OF_DAY, 0); set(Calendar.MINUTE, 0); set(Calendar.SECOND, 0); set(Calendar.MILLISECOND, 0)
    }

    private fun Calendar.atEndOfDay(): Calendar = apply {
        set(Calendar.HOUR_OF_DAY, 23); set(Calendar.MINUTE, 59); set(Calendar.SECOND, 59); set(Calendar.MILLISECOND, 999)
    }
}
