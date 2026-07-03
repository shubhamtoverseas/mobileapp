package ai.maidmatch.ui.worker.activities

import ai.maidmatch.R
import ai.maidmatch.ui.worker.activities.Step3Activity.Companion.expCount
import ai.maidmatch.utils.Utils
import ai.maidmatch.utils.observeResource
import ai.maidmatch.utils.setBackgroundRes
import android.view.View

/**
 * Work-location & district reference-data loading for [AddNewExperienceActivity], extracted from the
 * activity (AN-27 god-class trim). `internal` extension functions so call sites are unchanged; they
 * reach the activity's `binding`, the `locationList`/`districtList` caches, the
 * `locationId`/`locationCode`/`lastLocation`/`districtId`/`lastDistrict` selection state, and the
 * `validationDone()`/`getLanguage()`/`disableMoveToContractBtn()` helpers (now `internal`).
 */
internal fun AddNewExperienceActivity.getDistrict() {
    // District is HK-only and this is only called behind an HK gate, so query district/HK by the
    // "HK" country code — NOT the numeric locationId (picker selection sets locationId to the
    // country_list id, which hit district/<id> and returned no districts). See district-hk-only rule.
    userModel.getDistrict(this, "HK", 0).observeResource(this) {
        if (it.data?.status != null) {
            if (it.data.status == true) {
                districtList.clear()
                it.data.dataObject?.let { districts -> districtList.addAll(districts) }
                districtList.forEachIndexed { index, element ->
                    if (element.id == districtId) {
                        element.isSelect = true
                        lastDistrict = index
                        binding.txtDistrictValue.text = element.name
                        binding.txtDistrictValue.setBackgroundRes(R.drawable.drawable_border_primary_bg)
                        binding.txtErrorDistrict.visibility = View.GONE
                        validationDone()
                    }
                    binding.txtDistrictValue.isClickable = true
                }
            } else {
                enableLoadingBar(false)
                onInfo(it.data.message)
            }
        }
    }
}

/**
 * Loads the work-location options from the `country_list` API (same source Step4 uses)
 * and continues the screen's load chain. Runs first so [AddNewExperienceActivity.locationList] is
 * ready both for the picker dialog and for edit-mode Hong-Kong detection in `setExperienceData`.
 */
internal fun AddNewExperienceActivity.getCountryList() {
    userModel.getCountry(this, "worker").observeResource(
        this,
        onError = {
            // A country-list failure must not strand the screen — continue loading.
            getLanguage()
        }
    ) {
        if (it.data?.status == true) {
            locationList.clear()
            it.data.dataObject?.let { countries -> locationList.addAll(countries) }
            syncLocationSelection()
        } else if (it.data?.status == false) {
            onInfo(it.data.message)
        }
        getLanguage()
    }
}

/**
 * Marks the country in [AddNewExperienceActivity.locationList] that matches the current `locationId`
 * as selected, caching its picker index (`lastLocation`) and phone `locationCode`. Accepts both the
 * country_list id form (e.g. "1") and the legacy ISO form ("HK").
 */
internal fun AddNewExperienceActivity.syncLocationSelection() {
    if (locationList.isEmpty()) return
    val hkCode = getString(R.string.hk_country_code)
    locationList.forEachIndexed { index, country ->
        val matches = country.id.toString() == locationId ||
                (locationId == "HK" && country.code == hkCode)
        country.isSelect = matches
        if (matches) {
            lastLocation = index
            locationCode = country.code ?: locationCode
        }
    }
}

/**
 * Applies the district section rules after a work location is chosen — Hong Kong
 * (`locationCode` == hk_country_code) requires a district; every other country does not.
 * Mirrors the behaviour the removed CountryCodePicker listener used to provide.
 */
internal fun AddNewExperienceActivity.onWorkLocationSelected() {
    binding.txtLocationValue.setBackgroundRes(R.drawable.drawable_border_primary_bg)
    if (locationCode == getString(R.string.hk_country_code)) {
        // Hong Kong — district is required.
        districtId = -1
        binding.txtDistrictValue.visibility = View.VISIBLE
        binding.txtTitleDistrict.visibility = View.VISIBLE
        binding.txtDistrictValue.text = ""
        binding.txtDistrictValue.setBackgroundRes(R.drawable.editext_bg_default)
        binding.txtDistrictValue.isClickable = true
        binding.txtDistrictValue.isEnabled = true
        if (Utils.isNetworkAvailableWithoutMessage(this)) {
            getDistrict()
        }
    } else {
        // Non-Hong-Kong work country — no district.
        lastDistrict = 0
        districtId = 1
        binding.txtDistrictValue.text = resources.getString(R.string.n_a)
        binding.txtDistrictValue.visibility = View.GONE
        binding.txtTitleDistrict.visibility = View.GONE
        binding.txtErrorDistrict.visibility = View.GONE
        binding.txtDistrictValue.setBackgroundRes(R.drawable.drawable_border_primary_bg)
        if (isLocalWorker() && locationCode == "+853" && !newExperience && fromProfile && expCount == 2) {
            disableMoveToContractBtn(true)
        } else {
            disableMoveToContractBtn(false)
        }
        Utils.hideKeyboard(this)
    }
}
