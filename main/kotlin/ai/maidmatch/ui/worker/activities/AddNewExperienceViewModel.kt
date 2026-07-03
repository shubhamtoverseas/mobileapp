package ai.maidmatch.ui.worker.activities

import ai.maidmatch.`object`.ExperienceValidator
import ai.maidmatch.`object`.TAG
import ai.maidmatch.models.ExperienceItem
import ai.maidmatch.models.RolesResponse
import android.util.Log
import androidx.lifecycle.ViewModel

/**
 * Form logic for [AddNewExperienceActivity], extracted as the first MVVM increment.
 *
 * These are pure functions over the form inputs — no Android/`binding` dependencies — so
 * they're unit-testable and keep the Activity focused on view concerns. The Activity keeps
 * thin same-signature wrappers that pass its current state in, so no call sites changed.
 *
 * Planned next increments migrate the form *state* (workExperienceList, experienceItem,
 * apiStartDate, …) into this ViewModel, at which point these explicit parameters collapse
 * into ViewModel state and the Activity wrappers disappear.
 */
class AddNewExperienceViewModel : ViewModel() {

    /**
     * Past experiences shown on this screen — the current contract (handled in Step 4) and
     * placeholders are excluded. Local workers' WE1 is Step 4, so they're offset by one.
     */
    fun getExperienceByCount(
        count: Int,
        workExperienceList: List<ExperienceItem>,
        isLocalWorker: Boolean,
    ): ExperienceItem? {
        val pastExperiences = workExperienceList.filter { it.current_contract != 1 && !it.isLast }
        val index = if (isLocalWorker) count - 2 else count - 1
        return pastExperiences.getOrNull(index)
    }

    /**
     * The work-experience list with the currently-edited item excluded, so validation
     * (duplicate / overlap / same-start-date) never self-matches. Matches on both
     * `id` and `experience_id` since either may be null/0 or differ.
     */
    fun otherExperiences(
        workExperienceList: List<ExperienceItem>,
        experienceItem: ExperienceItem,
    ): List<ExperienceItem> {
        val selfId = experienceItem.id
        val selfExpId = experienceItem.experience_id
        if ((selfId == null || selfId <= 0) && (selfExpId == null || selfExpId <= 0)) {
            return workExperienceList
        }
        return workExperienceList.filter { exp ->
            val matchById = selfId != null && selfId > 0 &&
                    (exp.id == selfId || exp.experience_id == selfId)
            val matchByExpId = selfExpId != null && selfExpId > 0 &&
                    (exp.id == selfExpId || exp.experience_id == selfExpId)
            !matchById && !matchByExpId
        }
    }

    fun hasDuplicateStartDate(
        workExperienceList: List<ExperienceItem>,
        experienceItem: ExperienceItem,
        apiStartDate: String,
        experienceId: Int,
    ): Boolean {
        val others = otherExperiences(workExperienceList, experienceItem)
        val match = ExperienceValidator.findSameStartDate(others, apiStartDate, experienceId)
        if (match != null) {
            Log.e(TAG, "hasDuplicateStartDate: MATCH apiStartDate=$apiStartDate experienceId=$experienceId " +
                    "selfItem(id=${experienceItem.id}, expId=${experienceItem.experience_id}) " +
                    "matchedItem(id=${match.id}, expId=${match.experience_id}, start=${match.startDate}, count=${match.count}) " +
                    "listSize=${workExperienceList.size} filteredSize=${others.size}")
        }
        return match != null
    }

    fun getMonthIndex(month: String, months: List<String>): Int {
        val target = month.trim()
        return months.indexOfFirst { it.trim().equals(target, ignoreCase = true) }
            .takeIf { it >= 0 } ?: 0
    }

    fun getYearIndex(list: List<RolesResponse>, year: String): Int =
        list.indexOfFirst { it.name == year }.takeIf { it >= 0 } ?: 0

    fun splitYearMonth(date: String, months: List<String>): Pair<String, String> {
        // date = "2026-04"
        val parts = date.split("-")
        val year = parts[0]
        val monthNo = parts[1].toInt()
        return months[monthNo - 1] to year
    }
}
