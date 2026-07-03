package ai.maidmatch.ui.worker.profile

import ai.maidmatch.R
import ai.maidmatch.api.response.InternalStatus
import ai.maidmatch.models.RolesResponse
import ai.maidmatch.`object`.Constants
import ai.maidmatch.`object`.DataStoreUtils.getBooleanDataFromPreferences
import ai.maidmatch.`object`.DataStoreUtils.putBooleanDataInPreferences
import ai.maidmatch.utils.Utils

/**
 * The static option lists shown by [MyProfileFragment] (gender, height, religion, day-off, …).
 * Extracted as extension functions; each link populates its `internal` list on the fragment and
 * chains into the next, exactly as before. [getContractStatus] is standalone; the
 * [getGender] → … → [getInterviewDay] chain is kicked off once from the profile load.
 */

internal fun MyProfileFragment.getContractStatus() {
    statusList.clear()
    statusList = mutableListOf<RolesResponse>().apply {
        val id =  1  // 👈 conditional ID
        val label = if(isLocalWorker()) R.string.finished_contract_past_date else R.string.finished_contract
        add(createRole(id, label))  // ✅ uses the right ID
        add(createRole(2, R.string.terminated_employer_relocation))
        add(createRole(3, R.string.terminated_employer_financial))
        add(createRole(4, R.string.terminated_employer_pass_away))
        add(createRole(5, R.string.terminated_other_reason))
    } as ArrayList<RolesResponse>
}

internal fun MyProfileFragment.getGender() {
    val genders = listOf(
        1 to R.string.female,  // Add these string resources in your strings.xml
        2 to R.string.male
    )
    genderList.clear()
    genderList.addAll(
        genders.map { (id, stringRes) ->
            RolesResponse().apply {
                this.id = id
                this.name = getString(stringRes)
            }
        }
    )
    getMaritalStatus()
}

internal fun MyProfileFragment.getMaritalStatus() {
    val statuses = listOf(
        1 to R.string.married,
        2 to R.string.single,
        3 to R.string.divorced,
        4 to R.string.widowed,
        5 to R.string.separated
    )
    maritalStatusList.clear()
    maritalStatusList.addAll(
        statuses.map { (id, stringRes) ->
            RolesResponse().apply {
                this.id = id
                this.name = getString(stringRes)
            }
        }
    )
    getOldestChild()
}

internal fun MyProfileFragment.getOldestChild() {
    childAgeList.clear()
    childAgeList.addAll(
        (1..18).map { id ->
            RolesResponse().apply {
                this.id = id
                this.name = when (id) {
                    1 -> "1 " + getString(R.string.year)
                    in 2..17 -> "$id " + getString(R.string.years)
                    18 -> "18+ " + getString(R.string.years)
                    else -> ""
                }
            }
        }
    )

    getHeight()
}


internal fun MyProfileFragment.getHeight() {
    val heightStrings = listOf(
        "4’ 9 (145 cm)",
        "4’ 10 (148 cm)",
        "4’ 11 (150 cm)",
        "5’ 0 (153 cm)",
        "5’ 1 (155 cm)",
        "5’ 2 (158 cm)",
        "5’ 3 (161 cm)",
        "5’ 4 (163 cm)",
        "5’ 5 (166 cm)",
        "5’ 6 (168 cm)",
        "5’ 7 (171 cm)",
        "5’ 8 (173 cm)",
        "5’ 9 (176 cm)",
        "5’ 10 (178 cm)",
        "5’ 11 (181 cm)",
        "6’ 0 (183 cm)",
        "6’ 1 (186 cm)",
        "6’ 2 (189 cm)",
        "6’ 3 (191 cm)",
        "6’ 4 (194 cm)"
    )
    heightList.clear()
    heightList.addAll(heightStrings.mapIndexed { index, height ->
        RolesResponse().apply {
            id = index + 1
            name = height
        }
    })
    getReligionList()
}

internal fun MyProfileFragment.getReligionList() {
    val religions = listOf(
        1 to R.string.christian,
        2 to R.string.muslim,
        3 to R.string.buddhist,
        4 to R.string.not_religious,
        5 to R.string.other
    )
    religionList.clear()
    religionList.addAll(
        religions.map { (id, stringRes) ->
            RolesResponse().apply {
                this.id = id
                this.name = getString(stringRes)
            }
        }
    )

    getLanguageList()
}

internal fun MyProfileFragment.getLanguageList() {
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
    languageList.clear()
    languageList.addAll(
        languages.map { (id, stringRes) ->
            RolesResponse().apply {
                this.id = id
                this.name = getString(stringRes)
            }
        }
    )
    for (item in languageList) {
        for (info in response.languageInfo) {
            if (item.id == info.id) {
                languageMap[info.id] = info.name!!
                item.isSelect = true
            }
        }
    }
    getSpecialCourseList()
}


internal fun MyProfileFragment.getSpecialCourseList() {
    courseList.clear()
    val courses = listOf(
        1 to R.string.caregiver_course,
        2 to R.string.bachelor_in_education,
        3 to R.string.midwifery_course,
        4 to R.string.maternity_course,
        5 to R.string.bachelor_of_nursing
    )

    courseList.addAll(
        courses.map { (id, stringRes) ->
            RolesResponse().apply {
                this.id = id
                this.name = getString(stringRes)
            }
        }
    )
    // Create a "None" item similar to the above ones
    val noneOption = RolesResponse().apply {
        id = 0 // You can assign a unique id for "None", here 0 is used as an example.
        name = getString(R.string.none)// Name as "None"
        isSelect = false
    }
    courseList.add(noneOption)
    for (item in courseList) {
        if(response.specialCourseInfo.isEmpty()){
            if (item.id == 0) {
                courseMap[4] = getString(R.string.none)
                item.isSelect = true
            }
        }else {
            for (info in response.specialCourseInfo) {
                if (item.id == info.id) {
                    courseMap[info.id] = info.name!!
                    item.isSelect = true
                }
            }
        }
    }
    getEducationList()
}

internal fun MyProfileFragment.getEducationList() {
    educationList.clear()
    educationList.addAll(
        listOf(
            1 to getString(R.string.elementary_primary),      // "Primary School"
            2 to getString(R.string.junior_high_school),       // "Junior High School"
            3 to getString(R.string.senior_high_school),        // "Senior High School"
            4 to getString(R.string.college_university)         // "College / University"
        ).map { (id, name) ->
            RolesResponse().apply {
                this.id = id
                this.name = name
            }
        }
    )


    getWorkExperienceList()
}

internal fun MyProfileFragment.getWorkExperienceList() {
    domesticExperienceCountList.clear()
    domesticExperienceCountList.addAll(
        (2..21).map { id ->
            RolesResponse().apply {
                this.id = id
                this.name = when (id) {
                    21 -> getString(R.string._20_years_plus) // Adjust resource name if needed
                    else -> "$id "+getString(R.string.years) /*+ if (id > 1) "s" else ""*/
                }
            }
        }
    )
    getDayOff()
}

internal fun MyProfileFragment.getDayOff() {
    dayOffList.clear()
    dayOffList.addAll(
        listOf(
            1 to getString(R.string.day_off_flexible),
            2 to getString(R.string.day_off_saturday_or_sunday),
            3 to getString(R.string.day_off_sunday),
            4 to getString(R.string.day_off_saturday),
            5 to getString(R.string.day_off_friday),
            6 to getString(R.string.day_off_thursday),
            7 to getString(R.string.day_off_wednesday),
            8 to getString(R.string.day_off_tuesday),
            9 to getString(R.string.day_off_monday)
        ).map { (id, name) ->
            RolesResponse().apply {
                this.id = id
                this.name = name
            }
        }

    )
    if(response.dayOff!=null) {
        for (item in dayOffList) {
            if (response.dayOff?.id == item.id) {
                item.isSelect = true
                lastDayOffId = dayOffList.indexOf(item)
                break
            }
        }
    }
    getPreferredInterviewLocation()

}

internal fun MyProfileFragment.getPreferredInterviewLocation() {
    userModel.getInterviewLocation(activity)
         .observe(viewLifecycleOwner) {
            when (it.internalStatus) {
                InternalStatus.LOADING -> {
                 //   enableLoadingBar(true)
                }

                InternalStatus.SUCCESS -> {
                    if (it.data?.status != null) {
                        if (it.data.status!!) {
                            interviewLocationList.clear()
                            val item = RolesResponse()
                            item.id = 0
                            item.name = resources.getString(R.string.no_preference)
                            interviewLocationList.add(item)
                            interviewLocationList.addAll(it.data.dataObject!!)

                            if(response.preferredInterviewLocations!=null) {
                                if(response.preferredInterviewLocations!="") {
                                    val preferredInterviewLocations = (response.preferredInterviewLocations ?: "").removeSuffix(",")
                                        val preferredInterviewOffices = Utils.getIdsList(preferredInterviewLocations)

                                        for (itemLocation in interviewLocationList) {
                                            for (info in preferredInterviewOffices) {
                                                if (itemLocation.id == info) {
                                                    prefInterviewLocationMap[info] =
                                                        itemLocation.name
                                                    itemLocation.isSelect = true
                                                }
                                            }

                                        }

                                }
                            }
                            if (Utils.isNetworkAvailableWithoutMessage(requireContext())) {
                                getInterviewDay()
                            }
                        } else {
                            onInfo(it.data.message!!)
                        }
                    }
                }

                InternalStatus.ERROR -> {
                    enableLoadingBar(false)
                    processError(it.errorMessage, it.exception, it.statusCode)
                }

                InternalStatus.IDLE -> {
// no-op
}
            }
        }
}

internal fun MyProfileFragment.getInterviewDay() {
    interviewDay.clear()
    interviewDay.addAll(
        listOf(
            1 to getString(R.string.day_off_sunday),
            2 to getString(R.string.day_off_monday),
            3 to getString(R.string.day_off_tuesday),
            4 to getString(R.string.day_off_wednesday),
            5 to getString(R.string.day_off_thursday),
            6 to getString(R.string.day_off_friday),
            7 to getString(R.string.day_off_saturday),
            8 to getString(R.string.any_day)
        ).map { (id, name) ->
            RolesResponse().apply {
                this.id = id
                this.name = name
            }
        }
    )
    for (item in interviewDay) {
        for (info in response.interviewDayInfo) {
            if (item.id == info.id) {
                interviewMap[info.id] = info.name!!
                item.isSelect = true
            }
        }
    }
    if(getBooleanDataFromPreferences(Constants.KEY_SCROLL_TO_EXPERIENCE, requireContext())){
        putBooleanDataInPreferences(Constants.KEY_SCROLL_TO_EXPERIENCE, false,requireContext())

        scrollToPosition(binding.currentContractLayout, binding.scrollView)
    }
}
