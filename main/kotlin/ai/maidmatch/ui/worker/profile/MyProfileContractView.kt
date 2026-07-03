package ai.maidmatch.ui.worker.profile

import ai.maidmatch.R
import ai.maidmatch.models.WorkerProfileResponse
import ai.maidmatch.`object`.Constants
import ai.maidmatch.`object`.TAG
import ai.maidmatch.ui.worker.activities.HomeActivity
import ai.maidmatch.utils.DateTimeUtils
import android.util.Log
import android.view.View
import androidx.core.content.ContextCompat

/**
 * Renders the "current contract" / end-date section of [MyProfileFragment] from the profile
 * response — local-worker vs. overseas branches, visa-expiry vs. contract-end handling, and the
 * open-to-working-location / earliest-start-date setup. Extracted as extensions on the fragment.
 */

internal fun MyProfileFragment.setViewContractAndEndDate() {
    try {
    if (isLocalWorker()) {

        val idsFromApi = request.open_to_working_in
            ?.split(",")
            ?.map { it.toInt() }
            ?: emptyList()

        selectedLocationIds.clear()
        selectedLocationNames.clear()

// 1️⃣ First apply API selection
        locationList.forEachIndexed { index, role ->

            val selected = idsFromApi.contains(role.id)
            locationList[index].isSelect = selected

            if (selected) {
                selectedLocationIds.add(role.id)
                selectedLocationNames.add(role.name)
            }
        }

// 2️⃣ Then enforce business rule
        if(selectedLocationNames.size ==1){
            binding.txtPassportDateValue.text =
                selectedLocationNames[0]
        }
        else{
            binding.txtPassportDateValue.text =
                selectedLocationNames.joinToString(", ")
        }
        getContractStatus()
        if (response.experience.firstOrNull()?.contract_status != null) {
            contractId = response.experience.firstOrNull()?.contract_status!!


            if (contractId != 0) {
                request.contract_status = contractId
                currentContract.contract_status = contractId
                binding.txtContractStatusValus.text =
                    getContractStatusNameById(contractId)
                val visaExpiryDateAPI =response.experience.firstOrNull()?.visa_expiry_date

                if (contractId == 1 && !visaExpiryDateAPI.isNullOrEmpty()) {

                    binding.txtEndDate.text = resources.getString(R.string.visa_expire_date)
                    visaExpiryDate = visaExpiryDateAPI
                    if (visaExpiryDate != "") {
                        binding.txtEndDate.visibility = View.VISIBLE
                        binding.txtEndDateValue.visibility = View.VISIBLE
                        binding.txtEndDateValue.isClickable = false
                        binding.endDateArrow.visibility = View.GONE
                        currentContract.visa_expiry_date = visaExpiryDate
                        currentContract.endDate = visaExpiryDate
                        currentContract.contract_end_date = visaExpiryDate
                        request.visa_expiry_date = visaExpiryDate
                        binding.visaExpiryDash.visibility = View.VISIBLE
                        binding.txtEndDateValue.text = DateTimeUtils.getDateFromUTCString(
                            visaExpiryDate,
                            Constants.DATE_FORMAT_yyyy_mm_dd, Constants.DATE_FORMAT_dd_MMMM_yyyy
                        )
                    } else {
                        binding.txtEndDate.visibility = View.GONE
                        binding.txtEndDateValue.visibility = View.GONE
                        binding.endDateArrow.visibility = View.GONE
                        binding.visaExpiryDash.visibility = View.GONE
                        binding.txtContractStatus.setTextColor(requireActivity().getColor(R.color.red))
                        binding.txtContractStatus.text = ContextCompat.getString(
                            requireContext(),
                            R.string.current_contract
                        ) + "*"

                    }
                }
                else if (contractId == 5) {
                    request.contract_status = contractId
                    request.terminated_reason = response.terminated_reason

                    val endDate = response.experience.firstOrNull()?.contract_end_date
                    if (!endDate.isNullOrBlank()) {

                        currentContract.contract_end_date = endDate     // ✅ IMPORTANT
                        currentContract.endDate = endDate               // ✅ Set endDate too
                        request.contract_end_date = endDate            // ✅ IMPORTANT

                        setContractEndDate(endDate)
                    }
                }
                else if (contractId != 1 && response.experience.firstOrNull()?.endDate != "") {
                    currentContract.contract_end_date =
                        response.experience.firstOrNull()?.contract_end_date
                    currentContract.endDate =
                        response.experience.firstOrNull()?.contract_end_date
                    request.contract_end_date =
                        response.experience.firstOrNull()?.contract_end_date
                    setContractEndDate(response.experience.firstOrNull()?.contract_end_date!!)
                }
                else{
                    binding.txtContractStatusValus.text =""
                    binding.txtContractStatus.setTextColor(requireActivity().getColor(R.color.red))
                    binding.txtContractStatus.text =
                        ContextCompat.getString(requireContext(), R.string.current_contract) + "*"
                }
            }
            else {
                binding.txtEndDate.visibility = View.GONE
                binding.txtEndDateValue.visibility = View.GONE
                binding.endDateArrow.visibility = View.GONE
                binding.visaExpiryDash.visibility = View.GONE

                binding.txtContractStatus.setTextColor(requireActivity().getColor(R.color.red))
                binding.txtContractStatus.text =
                    ContextCompat.getString(requireContext(), R.string.current_contract) + "*"


            }
        }
        else {
            binding.txtPassportDate.visibility = View.VISIBLE
            binding.txtPassportDateValue.visibility = View.VISIBLE
            binding.viewArrowEndDate.visibility = View.VISIBLE
            binding.openToWorkingDash.visibility = View.VISIBLE

            binding.txtContractStatus.visibility = View.VISIBLE
            binding.txtContractStatusValus.visibility = View.VISIBLE
            binding.contractArrowDown.visibility = View.VISIBLE
            binding.contractStatusDash.visibility = View.VISIBLE
            binding.locationDash.visibility = View.GONE
            binding.txtContractStatusValus.isClickable = true
            binding.txtContractStatusValus.text =""
            binding.txtContractStatus.setTextColor(requireActivity().getColor(R.color.red))
            binding.txtContractStatus.text =
                ContextCompat.getString(requireContext(), R.string.current_contract) + "*"

            binding.txtPassportDateValue.text = if (selectedLocationIds.isNotEmpty()) {
                selectedLocationNames.joinToString(", ")
            } else {
                ""
            }
        }
    }
    else{
        setupOpenToWorkingLocation()
        setupEarliestStartDate(response)
        hideContractStatus()

        binding.locationDash.visibility = View.GONE
    }
    }


    catch (e: Exception){
        Log.e(TAG, "contract load profile exception>>> ${e.message}")
    }
    // Locale-safe lock check (Hired / Holiday mode) — see isProfileEditingLockedByStatus.
    if (isProfileEditingLockedByStatus()) {
        binding.contractArrowDown.visibility = View.INVISIBLE
        binding.viewArrowEndDate.visibility = View.INVISIBLE
        binding.endDateArrow.visibility = View.INVISIBLE
        binding.txtContractStatusValus.isClickable = false
        binding.txtEndDateValue.isClickable = false
        (activity as HomeActivity).binding.toolbarLayout.tvRight.visibility = View.INVISIBLE
    }
}

internal fun MyProfileFragment.hideContractStatus() {
    binding.txtContractStatus.visibility = View.GONE
    binding.txtContractStatusValus.visibility = View.GONE
    binding.contractArrowDown.visibility = View.GONE
    binding.contractStatusDash.visibility = View.GONE
}

internal fun MyProfileFragment.setupOpenToWorkingLocation() {

    selectedLocationIds.clear()
    selectedLocationNames.clear()

    locationList.forEach { role ->
        val isHK = role.id == 1
        role.isSelect = isHK

        if (isHK) {
            selectedLocationIds.add(role.id)
            selectedLocationNames.add(role.name)
        }
    }

    binding.txtEndDate.text = getString(R.string.i_m_open_to_working_in)
    binding.txtEndDateValue.text = selectedLocationNames.firstOrNull().orEmpty()

    binding.endDateArrow.visibility = View.INVISIBLE
    binding.visaExpiryDash.visibility = View.VISIBLE
    binding.txtEndDate.visibility = View.VISIBLE
    binding.txtEndDateValue.visibility = View.VISIBLE
    binding.locationDash.visibility = View.GONE

    request.open_to_working_in = "1"
}

internal fun MyProfileFragment.setupEarliestStartDate(response: WorkerProfileResponse) {

    binding.txtPassportDate.text =
        getString(R.string.earliest_date_you_can_start_work)

    binding.txtPassportDateValue.isClickable = true
    binding.viewArrowEndDate.visibility = View.VISIBLE

    binding.txtPassportDateValue.text =
        response.earliest_can_start_date?.let {
            DateTimeUtils.getDateFromUTCString(
                it,
                Constants.DATE_FORMAT_yyyy_mm_dd,
                Constants.DATE_FORMAT_dd_MMMM_yyyy
            )
        } ?: ""
}

internal fun MyProfileFragment.setContractEndDate(contractEndDate:String) {
        if (contractEndDate != "" && contractEndDate.length > 7) {
            currentContract.endDate = contractEndDate
            binding.txtEndDate.visibility = View.VISIBLE
            binding.txtEndDateValue.visibility = View.VISIBLE
            binding.txtEndDate.text = resources.getString(R.string.contract_end_date)
            binding.txtEndDateValue.text = DateTimeUtils.getDateFromUTCString(
                contractEndDate,
                Constants.DATE_FORMAT_yyyy_mm_dd, Constants.DATE_FORMAT_dd_MMMM_yyyy
            )
            binding.visaExpiryDash.visibility = View.VISIBLE
            binding.txtContractStatus.text = ContextCompat.getString(requireContext(),R.string.current_contract)
        }
        else {
            binding.txtEndDate.visibility = View.GONE
            binding.txtEndDateValue.visibility = View.GONE
            binding.endDateArrow.visibility = View.GONE
            binding.visaExpiryDash.visibility = View.GONE
            binding.txtContractStatus.setTextColor(requireActivity().getColor(R.color.red))
            binding.txtContractStatus.text = ContextCompat.getString(requireContext(),R.string.current_contract)+"*"

        }
}
