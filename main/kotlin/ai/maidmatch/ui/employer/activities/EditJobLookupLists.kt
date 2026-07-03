package ai.maidmatch.ui.employer.activities

import ai.maidmatch.R
import ai.maidmatch.api.response.InternalStatus
import ai.maidmatch.models.RolesResponse
import ai.maidmatch.`object`.Constants
import android.view.View

/**
 * The reference/dropdown option lists used by [EditJobActivity] (nationality, location, language,
 * contract status, education, day-off, …). Extracted from the activity as extension functions to
 * shrink the god class (AN-27), mirroring the established [ai.maidmatch.ui.worker.profile] pattern.
 *
 * Behaviour is unchanged: each link populates its `internal` list on the activity and chains into
 * the next. The chain is kicked off once from the profile load via [getLanguageList].
 */

internal fun EditJobActivity.getEmployerNationality() {
    userModel.getNationalityList(this, 1)
        .observe(this) {
            when (it.internalStatus) {
                InternalStatus.LOADING -> {
                    //  enableLoadingBar(true)
                }
                InternalStatus.SUCCESS -> {
                    enableLoadingBar(false)
                    if (it.data?.status != null) {
                        if (it.data.status!!) {
                                empNationalityList.clear()
                                empNationalityList.addAll(it.data.dataObject!!)
                            if(getStringDataFromPreferences(Constants.GPS_COUNTRY_CODE)=="HK") {
                                getDistrict()
                            }else{
                                binding.districtLayout.visibility = View.GONE
                                binding.districtViewDash.visibility = View.GONE
                                getHelperAccommodation()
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

internal fun EditJobActivity.getFlexibleDateList() {
    // clear() first: this chain runs downstream of cached (cache-then-network) observes, so it
    // re-fires and these field lists would otherwise accumulate duplicate dropdown rows.
    flexList.clear()
    flexList.addAll(
        listOf(
            RolesResponse().apply {
                id = 1
                name = getString(R.string.availability_fixed_date)
            },
            RolesResponse().apply {
                id = 2
                name = getString(R.string.availability_2_weeks)
            },
            RolesResponse().apply {
                id = 3
                name = getString(R.string.availability_1_month)
            },
            RolesResponse().apply {
                id = 4
                name = getString(R.string.availability_2_months)
            },
            RolesResponse().apply {
                id = 5
                name = getString(R.string.availability_3_months)
            }
        )
    )
    getContractStatus()
}


internal fun EditJobActivity.getNationality() {
    // Add "No Preference" option and other nationality options
    nationalityList.apply {
        clear()
        add(
            RolesResponse().apply {
                id = 0
                isSelect = true
                name = resources.getString(R.string.no_preference_)
            }
        )
        addAll(
            listOf(
                71 to getString(R.string.filipino),
                95 to getString(R.string.indonesian_nationality),
                198 to getString(R.string.thai),
                18 to getString(R.string.bangladeshi)
            ).map { (id, name) ->
                RolesResponse().apply {
                    this.id = id
                    this.name = name
                }
            }
        )
    }
  getLocation()
}

internal fun EditJobActivity.getLocation() {
    locationList.apply {
        clear()
        add(RolesResponse().apply {
            id = 0
            isSelect = true
            name = resources.getString(R.string.no_preference_)
        })
        addAll(
            listOf(
                1 to getString(R.string.hong_kong),
                2 to getString(R.string.overseas),
                3 to getString(R.string.macau)
            ).map { (id, name) ->
                RolesResponse().apply {
                    this.id = id
                    this.name = name
                }
            }
        )
    }
    if(getStringDataFromPreferences(Constants.GPS_COUNTRY_CODE)=="MO"){
        locationList.removeAll { it.id == 2 }   // remove Overseas safely
    }
    getEmployerNationality()
}

internal fun EditJobActivity.getLanguageList() {
    languageList.clear()
    languageList.addAll(
        listOf(
            1 to getString(R.string.english),
            2 to getString(R.string.cantonese),
            3 to getString(R.string.mandarin),
            4 to getString(R.string.arabic),
            5 to getString(R.string.tagalog),
            6 to getString(R.string.indonesian),
            7 to getString(R.string.hindi),
            8 to getString(R.string.japanese),
            9 to getString(R.string.thai)
        ).map { (id, name) -> RolesResponse().apply { this.id = id; this.name = name } }
    )
    getNationality()
}

internal fun EditJobActivity.getContractStatus() {
    contractStatusList.clear()
    val roleItem = RolesResponse()
    roleItem.id = 0
    roleItem.isSelect = true
    roleItem.name = resources.getString(R.string.no_preference_)
    contractStatusList.add(roleItem)
    contractStatusList.addAll(
        listOf(
            9 to getString(R.string.prefer_finished_contract),
            10 to getString(R.string.require_finished_contract)
        ).map { (id, name) ->
            RolesResponse().apply {
                this.id = id
                this.name = name
            }
        }
    )

    getEducationList()
}
internal fun EditJobActivity.getEducationList() {
    educationList.clear()
    val roleItem = RolesResponse()
    roleItem.id = 0
    roleItem.isSelect = true
    roleItem.name = resources.getString(R.string.no_preference_)
    educationList.add(roleItem)
    educationList.addAll(
        listOf(
            1 to getString(R.string.elementary_primary),           // "Primary School"
            2 to getString(R.string.junior_high_school),       // "Junior High School"
            3 to getString(R.string.senior_high_school),       // "Senior High School"
            4 to getString(R.string.college_university)      // "College / University"
        ).map { (id, name) ->
            RolesResponse().apply {
                this.id = id
                this.name = name
            }
        }
    )
    getSpecialCourseList()
}

internal fun EditJobActivity.getSpecialCourseList() {
    courseList.apply {
        clear()
        // Add default "No Preference" option
        add(RolesResponse().apply {
            id = 0
            isSelect = true
            name = resources.getString(R.string.no_preference_)
        })
        // Add the course options
        addAll(
            listOf(
                5 to getString(R.string.bachelor_of_nursing),
                4 to getString(R.string.midwifery_course),
                3 to getString(R.string.maternity_course),
                1 to getString(R.string.caregiver_course),
                2 to getString(R.string.bachelor_in_education),
            ).map { (id, name) ->
               RolesResponse().apply {
                    this.id = id
                    this.name = name
                }
            }
        )
    }
}


internal fun EditJobActivity.getDistrict() {
    userModel.getDistrict(this, "HK",0)
        .observe(this) {
            when (it.internalStatus) {
                InternalStatus.LOADING -> {
                //    enableLoadingBar(true)
                }

                InternalStatus.SUCCESS -> {
                    enableLoadingBar(false)
                    if (it.data?.status != null) {
                        if (it.data.status!!) {
                            districtList.clear()
                           districtList.addAll(it.data.dataObject!!)
                           getHelperAccommodation()
                       } else {
                            enableLoadingBar(false)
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

internal fun EditJobActivity.getHelperAccommodation() {
    accommodationList.clear()
    accommodationList.addAll(
        listOf(
            RolesResponse().apply {
                id = 1
                name = getString(R.string.accommodation_own_room)
            },
            RolesResponse().apply {
                id = 2
                name = getString(R.string.accommodation_share_with_kid)
            },
            RolesResponse().apply {
                id = 3
                name = getString(R.string.accommodation_share_with_coworker)
            },
            RolesResponse().apply {
                id = 4
                name = getString(R.string.accommodation_share_with_elderly)
            },
            RolesResponse().apply {
                id = 5
                name = getString(R.string.accommodation_to_be_discussed)
            },
            RolesResponse().apply {
                id = 6
                name = getString(R.string.accommodation_live_out)
            },
            RolesResponse().apply {
                id = 7
                name = getString(R.string.accommodation_flexible)
            }
        )
    )
    getDayOff()

}

internal fun EditJobActivity.getDayOff() {
    dayOffList.clear()
    val dayOffItems = listOf(
        1 to R.string.day_off_flexible,
        2 to R.string.day_off_saturday_or_sunday,
        3 to R.string.day_off_sunday,
        4 to R.string.day_off_saturday,
        5 to R.string.day_off_friday,
        6 to R.string.day_off_thursday,
        7 to R.string.day_off_wednesday,
        8 to R.string.day_off_tuesday,
        9 to R.string.day_off_monday
    )

    dayOffList.addAll(
        dayOffItems.map { (id, resId) ->
            RolesResponse().apply {
                this.id = id
                this.name = getString(resId)
            }
        }
    )

    getFlexibleDateList()

}
