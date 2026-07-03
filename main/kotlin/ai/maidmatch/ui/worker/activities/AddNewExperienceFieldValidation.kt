package ai.maidmatch.ui.worker.activities

import ai.maidmatch.R
import ai.maidmatch.`object`.ExperienceValidator
import androidx.core.view.isVisible

/**
 * Pre-submit field validation for [AddNewExperienceActivity], extracted from the activity (AN-27
 * god-class trim). `internal` extension function so the call site (the Submit click) is unchanged;
 * it reads the activity's `binding` and the (now `internal`) form state, and reuses the
 * `hide()`/`showError()`/`showDuplicateStartDateError()`/`otherExperiences()`/`isHKLocationSelected()`
 * helpers. Returns true when every required field is valid; otherwise it surfaces the per-field
 * errors and returns false.
 */
internal fun AddNewExperienceActivity.checkBasicFields(): Boolean {
    var isValid = true

    // -------------------- CLEAR ALL ERRORS --------------------
    hide(
        binding.txtErrorReason,
        binding.txtStartDateError,
        binding.txtEndDateError,
        binding.txtDutiesError,
        binding.txtErrorFlat,
        binding.txtErrorFamily,
        binding.txtErrorLanuage,
        binding.txtErrorNationality,
        binding.txtErrorDistrict,
        binding.txtErrorLocation
    )

    // -------------------- REASON --------------------


    // -------------------- START / END DATE --------------------
    val startMonth = binding.txtMonth.text.toString().trim()
    val startYear = binding.txtYear.text.toString().trim()
    val endMonth = binding.txtEndMonth.text.toString().trim()
    val endYear = binding.txtEndYear.text.toString().trim()

    if (startYear.isEmpty()) {
        showError(
            binding.txtStartDateError,
            getString(R.string.please_select_start_date),
            binding.txtStartDate
        )
        isValid = false
    }
    else if (startMonth.isEmpty()) {
        showError(
            binding.txtStartDateError,
            getString(R.string.please_select_start_date),
            binding.txtStartDate
        )
        isValid = false
    }

    if (endYear.isEmpty()) {
        showError(
            binding.txtEndDateError,
            getString(R.string.please_select_end_date),
            binding.txtEndDate
        )
        isValid = false
    }
    else if (endMonth.isEmpty()) {
        showError(
            binding.txtEndDateError,
            getString(R.string.please_select_end_date),
            binding.txtEndDate
        )
        isValid = false
    }

    // -------------------- DATE LOGIC --------------------
    if (apiStartDate.isNotEmpty() && showDuplicateStartDateError()) {
        scrollToPosition(binding.txtStartDate, binding.scrollView)
        isValid = false
    }

    if (isValid && apiStartDate.isNotEmpty() && apiEndDate.isNotEmpty()) {
        try {
            val start = apiStartDate.split("-")
            val end = apiEndDate.split("-")
            val startValue = start[0].toInt() * 12 + start[1].toInt()
            val endValue = end[0].toInt() * 12 + end[1].toInt()

            if (startValue > endValue) {
                showError(binding.txtEndDateError, getString(R.string.start_date_must_be_before_end_date), binding.txtEndDate)
                isValid = false
            } else if ((endValue - startValue) < 1) {
                showError(binding.txtEndDateError, getString(R.string.work_experience_must_be_at_least_1_month), binding.txtEndDate)
                isValid = false
            } else if (ExperienceValidator.findDuplicate(otherExperiences(), locationId, apiStartDate, apiEndDate, experienceId)) {
                showError(binding.txtStartDateError, getString(R.string.duplicate_work_experience_detected_an_identical_work_experience_entry_already_exists), binding.txtStartDate)
                isValid = false
            } else {
                val overlap = ExperienceValidator.findOverlap(otherExperiences(), apiStartDate, apiEndDate, experienceId)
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
                    }
                    // Show error on end date only if start date is before the overlap range
                    if (oldStart in (newStart + 1)..<newEnd) {
                        showError(binding.txtEndDateError, overlapMsg, binding.txtEndDate)
                        binding.txtEndMonth.setBackgroundResource(R.drawable.drawable_border_red)
                        binding.txtEndYear.setBackgroundResource(R.drawable.drawable_border_red)
                    }
                    isValid = false
                }
            }
        } catch (e: Exception) {
            showError(
                binding.txtEndDateError,
                getString(R.string.please_select_date),
                binding.txtEndDate
            )
            return false
        }
    }
    if (binding.txtReasonValue.text.toString().trim().isEmpty()) {
        showError(binding.txtErrorReason, null, binding.txtReason)
        isValid = false
    }
    // -------------------- MAIN DUTIES --------------------
    if (!isMainDuties) {
        showError(binding.txtDutiesError, null, binding.containerMain)
        isValid = false
    }

    // -------------------- SIZE --------------------
    val size = binding.edtSize.text.toString().trim()
    if (size.isEmpty() || size.matches("0+".toRegex())) {
        showError(binding.txtErrorFlat, null, binding.txtTitleFlat)
        isValid = false
    }

    // -------------------- FAMILY --------------------
    if (familyId <= 0) {
        showError(binding.txtErrorFamily, null, binding.txtFamily)
        isValid = false
    }

    // -------------------- LANGUAGE --------------------
    if (languageId.isEmpty() || binding.txtLanguageValue.text.toString().isEmpty()) {
        showError(binding.txtErrorLanuage, null, binding.txtLanguage)
        isValid = false
    }

    // -------------------- NATIONALITY --------------------
    if (nationalityId == 0) {
        showError(binding.txtErrorNationality, null, binding.txtTitleNationality)
        isValid = false
    }

    // -------------------- DISTRICT --------------------
    if (isHKLocationSelected() && binding.txtTitleDistrict.isVisible && binding.txtDistrictValue.text.toString().isEmpty()) {
        showError(binding.txtErrorDistrict, null, binding.txtTitleDistrict)
        isValid = false
    }

    // -------------------- LOCATION --------------------
    if (binding.txtLocationValue.text.toString().isEmpty()) {
        showError(binding.txtErrorLocation, null, binding.txtTitleLocation)
        isValid = false
    }
    return isValid
}
