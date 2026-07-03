package ai.maidmatch.ui.worker.activities

import ai.maidmatch.R
import ai.maidmatch.api.response.InternalStatus
import ai.maidmatch.models.RolesResponse
import ai.maidmatch.`object`.Constants
import ai.maidmatch.utils.Utils
import ai.maidmatch.utils.setBackgroundRes

/**
 * Lookup-list builders extracted from [Step4Activity] (AN-27 god-class reduction). Behaviour is
 * unchanged — these are verbatim relocations as `internal` extension functions; the activity keeps
 * calling them by name. The chain getLocation → getDistrict → getNationality → getLanguage →
 * getFamilySize hydrates the dropdown data, then hands off to profile/experience population.
 */
internal fun Step4Activity.getLocation() {
    userModel.getCountry(this, "worker")
        .observe(this) {
            when (it.internalStatus) {
                InternalStatus.LOADING -> {
                    enableLoadingBar(true)
                }
                InternalStatus.SUCCESS -> {
                    if (it.data?.status != null) {
                        if (it.data.status!!) {
                            locationList.clear()
                            locationList.addAll(it.data.dataObject!!)
                            for ((pos, city) in locationList.withIndex()) {
                                if (city.code.equals(getString(R.string.hk_country_code))) {
                                    locationIdInt = city.id
                                    city.isSelect = true
                                    lastLocation = pos
                                    locationCode = city.code.toString()
                                }
                            }
                            if(binding.txtLocationValue.text.toString() =="") {
                                binding.txtLocationValue.text =
                                    locationList[lastLocation].name
                                binding.txtLocationValue.setBackgroundRes(R.drawable.drawable_border_primary_white_bg)
                            }
                            if (Utils.isNetworkAvailableWithoutMessage(this)) {
                                getDistrict(false)
                            }
                        } else {
                            enableLoadingBar(false)
                            when (it.statusCode) {
                                Constants.UNAUTHORIZED -> {
                                    suspendOnInfo(
                                        resources.getString(R.string.app_name_display),
                                        it.data.message!!
                                    )
                                }
                                else -> {
                                    onInfo(it.data.message!!)
                                }
                            }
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

internal fun Step4Activity.getDistrict(isDistrictChange:Boolean) {
    // District is HK-only — always query district/HK by country code, never the numeric locationId
    // (which would hit district/<id> and return no districts). See district-hk-only rule.
    userModel.getDistrict(this, "HK",0)
        .observe(this) {
            when (it.internalStatus) {
                InternalStatus.LOADING -> {
                    enableLoadingBar(true)
                }
                InternalStatus.SUCCESS -> {
                    if (it.data?.status != null) {
                        if (it.data.status!!) {
                            binding.txtDistrictValue.isEnabled = true
                            binding.txtDistrictValue.isClickable = true
                            districtList.clear()
                            districtList.addAll(it.data.dataObject!!)
                            lastDistrict =0
                        } else {
                            enableLoadingBar(false)
                            districtList.clear()

                        }
                    }
                    if(!isDistrictChange) {
                        getNationality()
                    }else{
                        enableLoadingBar(false)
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

internal fun Step4Activity.getNationality() {
    userModel.getNationalityList(this, 1)
        .observe(this) {
            when (it.internalStatus) {
                InternalStatus.LOADING -> {
                    enableLoadingBar(true)
                }
                InternalStatus.SUCCESS -> {
                    if (it.data?.status != null) {
                        if (it.data.status!!) {
                            nationalityList.clear()
                            nationalityList.addAll(it.data.dataObject!!)
                            getLanguage()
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

internal fun Step4Activity.getLanguage() {// Assuming languageList is a MutableList<RolesResponse>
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


internal fun Step4Activity.getFamilySize() {
    familyList.clear()
    for (i in 1..20) {
        familyList.add(RolesResponse().apply {
            id = i
            name = if (i == 20) "20+" else i.toString()
        })
    }

    if(currentContract.endDate!=null || currentContract.visa_expiry_date!=null ){

        setExperienceItem(currentContract)
    }
    else if(shiftExpRequest.experience_id!=null){
        setExperienceItem(currentContract)
    }
    else if (!fromProfile && Utils.isNetworkAvailableWithoutMessage(this)) {
        getProfile()
    }else{
        enableLoadingBar(false)
        fillContractStatus()
    }
}
