package ai.maidmatch.utils

import ai.maidmatch.R
import ai.maidmatch.`object`.Constants
import android.content.Context
import android.text.format.DateFormat
import android.util.Log
import java.text.ParseException
import java.text.SimpleDateFormat
import java.time.Instant
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.format.DateTimeParseException
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.TimeZone


class DateTimeUtils {
    companion object {

        @JvmStatic
        fun getCurrentTime(): Long {
            val calendar = Calendar.getInstance()
            calendar[Calendar.HOUR_OF_DAY] = 0
            calendar[Calendar.MINUTE] = 0
            calendar[Calendar.SECOND] = 0
            calendar[Calendar.MILLISECOND] = 0
            return calendar.timeInMillis
        }

        @JvmStatic
        fun getDate(timeStamp: Long, dateFormat: String): String {
            return if (timeStamp > 0) {
                try {
                    val sdf = SimpleDateFormat(dateFormat, Locale.getDefault())  // Ensure month formatting
                    sdf.format(Date(timeStamp))  // Convert timestamp to Date object
                } catch (e: Exception) {
                    e.reportNonFatal()
                    ""
                }
            } else {
                ""
            }
        }
        fun parseUTCStringToDate(dateStr: String?, inputFormat: String): Date? {
            return try {
                if (dateStr.isNullOrEmpty()) return null
                val sdf = SimpleDateFormat(inputFormat, Locale.US)
                sdf.timeZone = TimeZone.getTimeZone("UTC")
                sdf.parse(dateStr)
            } catch (e: Exception) {
                e.reportNonFatal()
                null
            }
        }
        fun getCurrentUTCForChat(): String {
            val sdf = SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss.SSS'Z'", Locale.US)
            sdf.timeZone = TimeZone.getTimeZone("UTC")
            return sdf.format(Date())
        }

        fun parseDate(dateStr: String): Date {
            val format = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault())
            return format.parse(dateStr) ?: throw IllegalArgumentException("Invalid date format")
        }

        // Short month name string resources in calendar order (Jan..Dec).
        private val MONTH_SHORT_RES = intArrayOf(
            R.string.jan, R.string.fab, R.string.mar, R.string.apr, R.string.may,
            R.string.jun, R.string.july, R.string.aug, R.string.sept, R.string.oct,
            R.string.nov, R.string.dec
        )

        // English fallback so callers that pass Locale.US month names keep working
        // regardless of the current device/app locale.
        private val MONTH_FULL_EN = arrayOf(
            "january", "february", "march", "april", "may", "june",
            "july", "august", "september", "october", "november", "december"
        )
        private val MONTH_SHORT_EN = arrayOf(
            "jan", "feb", "mar", "apr", "may", "jun",
            "jul", "aug", "sep", "oct", "nov", "dec"
        )

        /**
         * Resolves a month number (1..12) from a full or abbreviated month name.
         * Matching uses the existing short month string resources (localized) first,
         * then falls back to English names. Returns 1 if nothing matches.
         */
        @JvmStatic
        fun getMonthName(context: Context, month: String?): Int {
            val key = month?.trim()?.lowercase(Locale.ROOT).orEmpty()
            if (key.isEmpty()) return 1

            for (i in 0 until 12) {
                val short = context.getString(MONTH_SHORT_RES[i]).trim().lowercase(Locale.ROOT)
                if (key == short || key == MONTH_FULL_EN[i] || key == MONTH_SHORT_EN[i]) {
                    return i + 1
                }
            }
            return 1
        }

        fun getDate(timeStamp: String?, dateFormat: String): String {
            return if (!timeStamp.isNullOrEmpty()) {
                try {
                    val mTimeStamp = timeStamp.toLong()
                    val formatter = DateTimeFormatter.ofPattern(dateFormat, Locale.getDefault())
                    val dateTime = LocalDateTime.ofInstant(Instant.ofEpochMilli(mTimeStamp), ZoneId.systemDefault())
                    dateTime.format(formatter)
                } catch (e: Exception) {
                    e.reportNonFatal()
                    ""
                }
            } else {
                ""
            }
        }

        fun getTimeStampLong(): Long {
            return System.currentTimeMillis()
        }

        fun getChatListDate(/*context: Context, */timeStamp: Long, dateFormat: String): String {
            val date = Calendar.getInstance()
            val neededTime = Calendar.getInstance()
            neededTime.timeInMillis = timeStamp
            neededTime.timeZone = TimeZone.getDefault()
            date.add(Calendar.DATE, -1)

            val messageDate = getDate(neededTime.timeInMillis, Constants.DATE_FORMAT_dd_MM_yy)
            val todayDate =
                getDate(Calendar.getInstance().timeInMillis, Constants.DATE_FORMAT_dd_MM_yy)
            val yesterdayDate = getDate(date.timeInMillis, Constants.DATE_FORMAT_dd_MM_yy)

            return when (messageDate) {
                todayDate -> {
                    DateFormat.format(Constants.DATE_FORMAT_HH_MM_A, neededTime).toString()
                }
                yesterdayDate -> {
                    DateFormat.format(dateFormat, neededTime).toString()

                }
                else -> {
                    DateFormat.format(dateFormat, neededTime).toString()
                }
            }
        }
        @JvmStatic
        fun getDobMyProfile(
            dateTime: String?,
            inputFormat: String,
            outputFormat: String
        ): String {
            if (dateTime.isNullOrBlank()) return ""

            return try {
                val inputFormatter = DateTimeFormatter.ofPattern(inputFormat, Locale.getDefault())
                val outputFormatter = DateTimeFormatter.ofPattern(outputFormat, Locale.getDefault())

                // Parse as LocalDate (ignores timezones safely)
                val date = LocalDate.parse(dateTime, inputFormatter)

                date.format(outputFormatter)
            } catch (e: DateTimeParseException) {
                e.reportNonFatal()
                ""
            }
        }
        @JvmStatic
        fun getDateFromUTCString(
            dateTime: String?,
            inputFormat: String,
            outputFormat: String
        ): String {
            if (dateTime != null) {
                try {
                    val format = SimpleDateFormat(inputFormat, Locale.getDefault())
                    format.timeZone = TimeZone.getDefault()
                    val date = format.parse(dateTime)
                    if (date != null) {
                        if(Locale.getDefault().language.contains("zh") && outputFormat == Constants.DATE_FORMAT_EEEE_dd_MMM_hh_mm_a ){
                            return getDate(date.time, Constants.DATE_FORMAT_EEEE_dd_MMM_yy_a_hh_mm)
                        }else if(Locale.getDefault().language in setOf("in", "id") && outputFormat == Constants.DATE_FORMAT_EEEE_dd_MMM_hh_mm_a ){ // Indonesian is "in" on Android <=14, "id" on 15+
                            return getDate(date.time, Constants.DATE_FORMAT_EEEE_d_MMM_yyyy_hh_mm)
                        }

                        if(Locale.getDefault().language.contains("zh") && outputFormat == Constants.DATE_FORMAT_dd_MMMM_yyyy ){
                            return getDate(date.time, "yyyy年M月d日")
                        }
                        return getDate(date.time, outputFormat)
                    }
                } catch (e: ParseException) {

                    Log.e("DateParse", "Failed to parse $dateTime with format $inputFormat", e)
                    return dateTime
                }
            }



            return ""
        }


        @JvmStatic
        fun getTimeInMillis(date: String): Long {
            val sdf = SimpleDateFormat(Constants.DATE_FORMAT_yyyy_mm_dd, Locale.getDefault())
            val mDate = sdf.parse(date)

            val calDate: Calendar = Calendar.getInstance()
            if (mDate!= null) {
                calDate.time = mDate
            }
            calDate.timeZone = TimeZone.getDefault()
            calDate.set(Calendar.HOUR, 0)
            calDate.set(Calendar.HOUR_OF_DAY, 0)
            calDate.set(Calendar.MINUTE, 0)
            calDate.set(Calendar.SECOND, 0)

            return calDate.timeInMillis
        }
        fun getTimeInMillisFromYearMonth(date: String): Long {

            val sdf = SimpleDateFormat("yyyy-MM", Locale.getDefault())
            val mDate = sdf.parse(date)

            val cal = Calendar.getInstance()

            if (mDate != null) {
                cal.time = mDate
            }

            // normalize to first day of month
            cal.set(Calendar.DAY_OF_MONTH, 1)
            cal.set(Calendar.HOUR_OF_DAY, 0)
            cal.set(Calendar.MINUTE, 0)
            cal.set(Calendar.SECOND, 0)
            cal.set(Calendar.MILLISECOND, 0)

            return cal.timeInMillis
        }

        @JvmStatic
        fun getTimeInMillis(date: String, inputFormat: String): Long {
            val sdf = SimpleDateFormat(inputFormat, Locale.getDefault())
            val mDate = sdf.parse(date)

            val calDate: Calendar = Calendar.getInstance()
            if (mDate != null) {
                calDate.time = mDate
            }
            calDate.timeZone = TimeZone.getDefault()
            calDate.set(Calendar.HOUR, 0)
            calDate.set(Calendar.HOUR_OF_DAY, 0)
            calDate.set(Calendar.MINUTE, 0)
            calDate.set(Calendar.SECOND, 0)

            return calDate.timeInMillis
        }

        @JvmStatic
        fun getTimeInLocalMillisFormat(date: String, format: String): Long {
            return try {
                val sdf = SimpleDateFormat(format, Locale.getDefault())
                sdf.timeZone = TimeZone.getTimeZone("UTC")
                sdf.parse(date)?.time ?: 0L
            } catch (e: Exception) {
                e.reportNonFatal()
                0L
            }
        }

        @JvmStatic
        fun getLocalMillisFormat(date: String, format: String): Long {
            return try {
                val sdf = SimpleDateFormat(format, Locale.getDefault())
                sdf.timeZone = TimeZone.getDefault()
                val parsedDate = sdf.parse(date)
                parsedDate?.time ?: 0L
            } catch (e: Exception) {
                e.reportNonFatal()
                0L
            }
        }

        @JvmStatic
        fun getDate(calender: Calendar, outputFormat: String): String {
            var result = ""
            try {
                val sdf = SimpleDateFormat(outputFormat, Locale.getDefault())
                result = sdf.format(calender.time)
            } catch (e: ParseException) {
                e.reportNonFatal()
            }
            return  result
        }
        fun getYearMonthValue(month: String, year: String): Int {
            val monthNumber = SimpleDateFormat("MMMM", Locale.ENGLISH)
                .parse(month)?.let {
                    Calendar.getInstance().apply { time = it }.get(Calendar.MONTH) + 1
                } ?: 0

            return year.toInt() * 12 + monthNumber
        }
    }
}

