package ai.maidmatch.ui.worker.activities

import ai.maidmatch.R
import ai.maidmatch.`object`.ExperienceValidator
import ai.maidmatch.`object`.TAG
import android.util.Log
import android.view.View
import android.widget.TextView

/**
 * Start/end-date validation for [AddNewExperienceActivity], extracted from the activity (AN-27 god-class
 * trim). These are `internal` extension functions so call sites in the activity are unchanged; they
 * reach the activity's `binding`, the `apiStartDate`/`apiEndDate`/`locationId`/`experienceId` state and
 * the `otherExperiences()`/`hasDuplicateStartDate()`/`showError()` helpers (now `internal`). All the
 * pure date-comparison rules live in [ExperienceValidator].
 */
internal fun AddNewExperienceActivity.validateStartEndDate() {
    // ⭐ Reset previous errors first
    binding.txtStartDateError.visibility = View.GONE
    binding.txtEndDateError.visibility = View.GONE

    // Only show blue border if value is present, otherwise show default gray
    if (apiStartDate.isNotEmpty()) {
        selectedStartEndDateBorder(binding.txtMonth, binding.txtYear)
    } else {
        binding.txtMonth.setBackgroundResource(R.drawable.editext_bg_default)
        binding.txtYear.setBackgroundResource(R.drawable.editext_bg_default)
    }

    if (apiEndDate.isNotEmpty()) {
        selectedStartEndDateBorder(binding.txtEndMonth, binding.txtEndYear)
    } else {
        binding.txtEndMonth.setBackgroundResource(R.drawable.editext_bg_default)
        binding.txtEndYear.setBackgroundResource(R.drawable.editext_bg_default)
    }

    if (apiStartDate.isNotEmpty()) {
        if (showDuplicateStartDateError()) {
            return
        }

        // Check for overlap if end date is missing
        if (apiEndDate.isEmpty()) {
            val startOverlap = ExperienceValidator.findStartDateOverlap(
                otherExperiences(),
                apiStartDate,
                experienceId
            )
            if (startOverlap != null) {
                val locationName = startOverlap.workLocation?.name ?: startOverlap.work_country_name ?: getString(R.string.work_experience)
                val overlapMsg = getString(
                    R.string.overlapping_work_experience_detailed,
                    locationName,
                    ExperienceValidator.formatMonth(startOverlap.startDate),
                    ExperienceValidator.formatMonth(startOverlap.endDate)
                )
                showStartDateError(overlapMsg)
            }
            return
        }
    }

    if (apiStartDate.isEmpty() || apiEndDate.isEmpty()) {
        return
    }

    try {

        val start = apiStartDate.split("-")
        val end = apiEndDate.split("-")

        val startYear = start[0].toInt()
        val startMonth = start[1].toInt()

        val endYear = end[0].toInt()
        val endMonth = end[1].toInt()

        val startValue = startYear * 12 + startMonth
        val endValue = endYear * 12 + endMonth

        /**
         * Rule 1A — Start must be before End
         */
        if (startValue > endValue) {

            binding.txtEndDateError.text =
                getString(R.string.start_date_must_be_before_end_date)

            showEndDateErrorBorder()
            return
        }

        /**
         * Rule 1C — Minimum 1 month duration
         */
        if ((endValue - startValue) < 1) {

            binding.txtEndDateError.text =
                getString(R.string.work_experience_must_be_at_least_1_month)

            showEndDateErrorBorder()
            return
        }

        /**
         * Rule 2A — Exact duplicate
         */

            if (ExperienceValidator.findDuplicate(
                    otherExperiences(),
                    locationId,
                    apiStartDate,
                    apiEndDate,
                    experienceId
                )) {

                showError(
                    binding.txtStartDateError,
                    getString(R.string.duplicate_work_experience_detected_an_identical_work_experience_entry_already_exists),
                    binding.txtStartDate
                )
                return
            }

        /**
         * Rule 2B — Overlap
         */
        val overlap = ExperienceValidator.findOverlap(
            otherExperiences(),
            apiStartDate,
            apiEndDate,
            experienceId
        )
        if (overlap != null) {
            val locationName = overlap.workLocation?.name ?: overlap.work_country_name ?: getString(R.string.work_experience)
            val overlapMsg = getString(
                R.string.overlapping_work_experience_detailed,
                locationName,
                ExperienceValidator.formatMonth(overlap.startDate),
                ExperienceValidator.formatMonth(overlap.endDate)
            )

            val oldStart = ExperienceValidator.monthValue(overlap.startDate)
            val oldEnd = ExperienceValidator.monthValue(overlap.endDate)
            val newStart = ExperienceValidator.monthValue(apiStartDate)
            val newEnd = ExperienceValidator.monthValue(apiEndDate)

            // Show error on start date if it falls within the overlapping experience's range
            if (newStart in oldStart..<oldEnd) {
                showError(binding.txtStartDateError, overlapMsg, binding.txtStartDate)
                binding.txtMonth.setBackgroundResource(R.drawable.drawable_border_red)
                binding.txtYear.setBackgroundResource(R.drawable.drawable_border_red)
            }

            // Show error on end date only if start date is before the overlap range
            // (i.e., the end date is what's causing the overlap by extending into the range)
            if (oldStart in (newStart + 1)..<newEnd) {
                showError(binding.txtEndDateError, overlapMsg, binding.txtEndDate)
                binding.txtEndMonth.setBackgroundResource(R.drawable.drawable_border_red)
                binding.txtEndYear.setBackgroundResource(R.drawable.drawable_border_red)
            }
            return
        }

        /**
         * ✅ All validations passed
         */
        binding.txtStartDateError.visibility = View.GONE
        binding.txtEndDateError.visibility = View.GONE

        // Borders are already handled at the top of the function

    } catch (e: Exception) {
        Log.e(TAG, "validateStartEndDate failed (start=$apiStartDate end=$apiEndDate)", e)
    }
}

internal fun AddNewExperienceActivity.showDuplicateStartDateError(showPopup: Boolean = false): Boolean {
    if (!hasDuplicateStartDate()) return false

    val errorMsg = getString(R.string.start_date_cannot_be_the_same_as_another_work_experience)
    showStartDateError(errorMsg)
    if (showPopup) {
        onInfo(errorMsg)
    }
    return true
}

internal fun AddNewExperienceActivity.showStartDateError(message: String) {
    binding.txtStartDateError.text = message
    binding.txtStartDateError.visibility = View.VISIBLE
    binding.txtMonth.setBackgroundResource(R.drawable.drawable_border_red)
    binding.txtYear.setBackgroundResource(R.drawable.drawable_border_red)
}

internal fun AddNewExperienceActivity.selectedStartEndDateBorder(textViewMonth: TextView, textViewYear: TextView) {
    textViewMonth.setBackgroundResource(R.drawable.drawable_border_primary_white_bg)
    textViewYear.setBackgroundResource(R.drawable.drawable_border_primary_white_bg)
}

internal fun AddNewExperienceActivity.showEndDateErrorBorder() {
    binding.txtEndMonth.setBackgroundResource(R.drawable.drawable_border_red)
    binding.txtEndYear.setBackgroundResource(R.drawable.drawable_border_red)
    binding.txtEndDateError.visibility = View.VISIBLE
}
