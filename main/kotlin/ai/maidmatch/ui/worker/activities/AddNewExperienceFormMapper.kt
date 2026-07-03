package ai.maidmatch.ui.worker.activities

import ai.maidmatch.models.ExperienceItem
import ai.maidmatch.ui.worker.activities.Step3Activity.Companion.expCount

/**
 * Maps the current form state of [AddNewExperienceActivity] into an [ExperienceItem], extracted from
 * the activity (AN-27 god-class trim). `internal` extension function so the call site is unchanged;
 * it reads the activity's `binding` and the (now `internal`) experience/selection state.
 */
internal fun AddNewExperienceActivity.buildExperience(): ExperienceItem {
    return experienceItem.apply {
        if (experienceId > 0) {
            id = experienceId
        }
        experience_worker_role = myRoleId
        domestic_experience = (currentLocationId == 2)
        work_country_id = workCountryCodeName()
        family_size = familyId
        count = expCount
        // Update only if edited
        if (actionStatus == "edit") {
            val countryName = binding.txtLocationValue.text.toString()
            if (countryName.isNotBlank()) {
                work_country_name = countryName
            }
        }

        if (districtId > 0) {
            district_id = districtId
        }

        if (dutiesIds.isNotEmpty()) {
            main_duties = ArrayList(dutiesIds)
        }

        if (dutiesIds.contains(10) && cookingIds.isNotEmpty()) {
            cooking = cookingIds
        }

        if (nationalityId > 0) {
            employer_nationality = nationalityId
        }

        binding.edtSize.text.toString()
            .trim()
            .toIntOrNull()
            ?.let { houseSize = it }

        if (languageId != "") {
            spoken_language = languageId
        }

        apiStartDate.let { startDate = it }
        apiEndDate.let {
            endDate = it
            contract_end_date = it
        }

        if (contractStatusId > 0) {
            contract_status = contractStatusId
        }

        if (contractStatusId == 5 && terminatedReasonId > 0) {
            terminated_reason = terminatedReasonId.toString()
        }

        current_contract =
            shiftExpRequest.experience_id?.let { experienceItem.current_contract } ?: 0

        action = "edit"
    }
}
