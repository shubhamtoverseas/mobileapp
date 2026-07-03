package ai.maidmatch.ui.worker.activities

import ai.maidmatch.R
import ai.maidmatch.models.RolesResponse
import ai.maidmatch.`object`.Constants
import ai.maidmatch.utils.observeResource

/**
 * Reference-list builders + initial load routing for [AddNewExperienceActivity], extracted from the
 * activity (AN-27 god-class trim). `internal` extension functions so call sites are unchanged.
 *
 * The chain is: getCountryList() → [getLanguage] → [getFamilySize] → (either bind an existing
 * experience via setExperienceData, or) → [getNationality] → getExperienceArray(). The form-binding
 * itself (`setExperienceData`) intentionally stays in the activity for now — it touches ~35 fields,
 * so it should be split alongside a state-holder refactor rather than relocated behind that many
 * `internal` members.
 */
internal fun AddNewExperienceActivity.getNationality() {
    userModel.getNationalityList(this, 1).observeResource(this) {
        if (it.data?.status != null) {
            if (it.data.status == true) {
                nationalityList.clear()
                it.data.dataObject?.let { nationalities -> nationalityList.addAll(nationalities) }
                nationalityList.forEachIndexed { index, element ->
                    if (element.id == nationalityId) {
                        element.isSelect = true
                        lastNationality = index
                    }
                }

                // Only fetch experience array if this activity was NOT
                // launched with explicit exp data (back/forward navigation with DATA_FOUR)
                if (!(intent.hasExtra(Constants.INTENT_KEY_EXP_NUMBER) && intent.hasExtra(Constants.INTENT_KEY_DATA_FOUR))) {
                    getExperienceArray(false)
                }
            } else {
                enableLoadingBar(false)
                onInfo(it.data.message)
            }
        }
    }
}

internal fun AddNewExperienceActivity.getLanguage() {// Assuming languageList is a MutableList<RolesResponse>
    val languages = listOf(
        1 to R.string.english,
        2 to R.string.cantonese,
        3 to R.string.mandarin,
        4 to R.string.arabic,
        5 to R.string.tagalog,
        6 to R.string.indonesian,
        7 to R.string.hindi,
        8 to R.string.japanese,
        9 to R.string.thai
    )

    // Map and add to the list in a clean way
    languageList.clear()
    languageList.addAll(
        languages.map { (id, stringRes) ->
            RolesResponse().apply {
                this.id = id
                this.name = getString(stringRes)
            }
        }
    )
    getFamilySize()
}

internal fun AddNewExperienceActivity.getFamilySize() {
    familyList.clear()
    for (i in 1..20) {
        familyList.add(RolesResponse().apply {
            id = i
            name = if (i == 20) "20+" else i.toString()
        })
    }
    val targetExperience = when {
        intent.hasExtra(Constants.INTENT_KEY_DATA_FOUR) -> experienceItem
        intent.hasExtra(Constants.INTENT_KEY_EXP_NUMBER) && !newExperience -> getExperienceByCount(myExpCount)
        sessionRestoreFromBase || (!newExperience && step == 0) ->
            experienceItem.takeIf { it.hasRecordData() } ?: getExperienceByCount(myExpCount)
        else -> null
    }

    if (targetExperience != null) {
        experienceItem = targetExperience
        setExperienceData(targetExperience)
    } else {
        getNationality()
    }
}
