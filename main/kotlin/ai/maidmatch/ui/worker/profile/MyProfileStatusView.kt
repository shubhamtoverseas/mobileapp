package ai.maidmatch.ui.worker.profile

import ai.maidmatch.R
import ai.maidmatch.models.WorkerStatusInfo
import ai.maidmatch.`object`.Constants
import ai.maidmatch.`object`.DataStoreUtils.getIntDataFromPreferences
import ai.maidmatch.`object`.DataStoreUtils.putBooleanDataInPreferences
import ai.maidmatch.`object`.DataStoreUtils.putStringDataInPreferences
import ai.maidmatch.ui.worker.overseas.MyApplicationActivity.Companion.indonesianPT
import ai.maidmatch.ui.worker.overseas.MyApplicationActivity.Companion.preDeparture
import android.view.View
import androidx.core.content.ContextCompat

/**
 * Renders the worker's profile-status banner/section for [MyProfileFragment] — the large
 * `when (statusInfo.id)` switch covering incomplete / public / hold / suspended / banned / etc.
 */
internal fun MyProfileFragment.setProfileStatus(statusInfo: WorkerStatusInfo) {
    preDeparture = false
    putStringDataInPreferences(Constants.PREFERENCE_WORKER_STATUS,statusInfo.workerStatus!!, requireContext())
    if(response.flowType =="philippines" || response.flowType=="indonesian" || response.flowType=="indonesian_pt" ||
        response.flowType=="indonesian_partner") {
        binding.llOverseas.visibility = View.VISIBLE
        binding.viewOverseasDash.visibility = View.VISIBLE
   //     binding.locationDash.visibility = View.VISIBLE
    }

        when (statusInfo.id) {
            1 -> {
                binding.rlStrength.visibility = View.GONE
                binding.rlProfileStatus.visibility = View.VISIBLE
                // Log.e(TAG, "overseas "+response.flowType)
                binding.rlProfileStatusDash.visibility = View.VISIBLE

                if (statusInfo.title != null) {
                    binding.llIncomplete.visibility = View.VISIBLE
                    binding.txtTitle.text = statusInfo.title
                    binding.txtMessage.text = statusInfo.message
                    binding.txtStatusValue.text = getString(R.string.incomplete)
                    binding.txtStatusValue.setTextColor(
                        ContextCompat.getColor(
                            requireContext(),
                            R.color._d72b27
                        )
                    )
                    if (binding.txtMessage.text.toString().contains("chat message") ||
                        binding.txtMessage.text.toString().contains("Tap here to resolve.")
                    ) {
                        actionRequiredRedirect(binding.txtMessage, statusInfo.message!!)
                    }
                }
                binding.txtStatusValue.text = getString(R.string.incomplete)
                binding.txtStatusValue.setTextColor(
                    ContextCompat.getColor(
                        requireContext(),
                        R.color._d72b27
                    )
                )
//                if(binding.txtTitle.text.toString() =="Please update your Visa Expiry Date" ||
//                    binding.txtTitle.text.toString() =="Please update your Contract End Date"){
//                    resetEndDateField(R.dimen._30sdp, R.color._E53935, View.VISIBLE)
//                }
            }

            2 -> {
                binding.llIncomplete.visibility = View.GONE
                binding.rlStrength.visibility = View.VISIBLE
                binding.rlProfileStatus.visibility = View.GONE
                binding.rlProfileStatusDash.visibility = View.VISIBLE
                binding.viewDash.visibility = View.GONE
                binding.txtPublicProfile.text = getString(R.string.profile_status)
                binding.txtStatus.text = statusInfo.title
                binding.card1.visibility = View.GONE
                binding.incompleteIcon.visibility = View.GONE
                binding.txtStatus.setTextColor(
                    ContextCompat.getColor(
                        requireContext(),
                        R.color._F9A825
                    )
                )
                binding.btnStatus.visibility = View.GONE
            }

            12 -> {
                binding.llIncomplete.visibility = View.GONE
                binding.rlStrength.visibility = View.VISIBLE
                binding.rlProfileStatus.visibility = View.GONE
                binding.rlProfileStatusDash.visibility = View.VISIBLE
                binding.viewDash.visibility = View.GONE
                binding.txtPublicProfile.text = getString(R.string.profile_status)
                binding.txtStatus.text = statusInfo.title
                binding.card1.visibility = View.VISIBLE
                binding.btnStatus.text = getString(R.string.change)
                binding.txtStatus.setTextColor(
                    ContextCompat.getColor(
                        requireContext(),
                        R.color._9020FF
                    )
                )
                binding.incompleteIcon.visibility = View.GONE
                disableAllViews()
            }

            4, 13 -> {
                if (statusInfo.id == 13) {
                    disableAllViews()
                }
                binding.llIncomplete.visibility = View.GONE
                binding.rlStrength.visibility = View.VISIBLE
                binding.rlProfileStatus.visibility = View.GONE
                binding.rlProfileStatusDash.visibility = View.VISIBLE
                binding.viewDash.visibility = View.GONE
                binding.txtPublicProfile.text = getString(R.string.profile_status)
                binding.txtStatus.text = statusInfo.title

                binding.txtStatus.setTextColor(
                    ContextCompat.getColor(
                        requireContext(),
                        R.color._20893C
                    )
                )
               // binding.btnStatus.visibility = View.GONE
                binding.incompleteIcon.visibility = View.GONE
                if (response.flowType == "local_predeparture") {
                    getOverseasApplicationStatus()
                    preDeparture = true
                    putBooleanDataInPreferences(
                        Constants.PREFERENCE_PROFILE_STATUS,
                        true,
                        requireContext()
                    )
                    binding.llOverseas.visibility = View.VISIBLE
                    binding.viewOverseasDash.visibility = View.VISIBLE
                } else if (response.flowType == "indonesian_pt") {
                    getOverseasApplicationStatus()
                    indonesianPT = true
                    putBooleanDataInPreferences(
                        Constants.PREFERENCE_PROFILE_STATUS,
                        true,
                        requireContext()
                    )
                    binding.llOverseas.visibility = View.VISIBLE
                    binding.viewOverseasDash.visibility = View.VISIBLE
                }
            }

            3 -> {
                isPublicProfile = true
                binding.llIncomplete.visibility = View.GONE
                binding.rlProfileStatus.visibility = View.GONE
                binding.rlProfileStatusDash.visibility = View.VISIBLE
                binding.rlStrength.visibility = View.VISIBLE
                binding.jobStatusDash.visibility = View.VISIBLE
                binding.txtJobStatus.visibility = View.VISIBLE
                binding.txtJobStatusValue.visibility = View.VISIBLE
                binding.txtJobStatusArrow.visibility = View.VISIBLE
                binding.viewDash.visibility = View.GONE
                binding.txtPublicProfile.text = statusInfo.title
                binding.txtStatus.text = statusInfo.message
                binding.incompleteIcon.visibility = View.GONE
                binding.txtStatus.setTextColor(
                    ContextCompat.getColor(
                        requireContext(),
                        R.color._00C853
                    )
                )
            }

            7 -> {
                binding.llIncomplete.visibility = View.VISIBLE
                binding.rlProfileStatus.visibility = View.VISIBLE
                binding.rlProfileStatusDash.visibility = View.VISIBLE
                binding.rlStrength.visibility = View.GONE
                binding.viewDash.visibility = View.GONE
                binding.txtTitle.text = statusInfo.title
                binding.txtMessage.text = statusInfo.message
                binding.txtStatusValue.text = resources.getString(R.string.hold)
                binding.card1.visibility = View.GONE
                binding.txtStatusValue.setTextColor(
                    ContextCompat.getColor(
                        requireContext(),
                        R.color._d72b27
                    )
                )
            }

            5 -> {
                binding.llIncomplete.visibility = View.VISIBLE
                binding.rlProfileStatus.visibility = View.VISIBLE
                binding.rlProfileStatusDash.visibility = View.VISIBLE
                binding.rlStrength.visibility = View.GONE
                binding.viewDash.visibility = View.GONE
                binding.txtTitle.text = statusInfo.title
                binding.txtMessage.text = statusInfo.message
                binding.card1.visibility = View.GONE
                binding.txtStatusValue.text = resources.getString(R.string.suspended)
                binding.txtStatusValue.setTextColor(
                    ContextCompat.getColor(
                        requireContext(),
                        R.color._AB47BC
                    )
                )
            }

            6 -> {
                binding.llIncomplete.visibility = View.VISIBLE
                binding.rlProfileStatus.visibility = View.VISIBLE
                binding.rlProfileStatusDash.visibility = View.VISIBLE
                binding.rlStrength.visibility = View.GONE
                binding.viewDash.visibility = View.GONE
                binding.txtTitle.text = statusInfo.title
                binding.txtMessage.text = statusInfo.message
                binding.txtStatusValue.text = resources.getString(R.string.banned)
                binding.card1.visibility = View.GONE
                binding.txtStatusValue.setTextColor(
                    ContextCompat.getColor(
                        requireContext(),
                        R.color.black
                    )
                )
            }

            8 -> {
                isPublicProfile = false
                binding.llIncomplete.visibility = View.GONE
                binding.rlProfileStatus.visibility = View.GONE
                binding.rlStrength.visibility = View.VISIBLE
                binding.viewDash.visibility = View.GONE
                binding.txtTitle.text = statusInfo.title
                binding.txtMessage.text = statusInfo.message
                binding.txtStatus.text = statusInfo.workerStatus
                //   binding.card1.visibility = View.VISIBLE
                binding.txtStatusValue.setTextColor(
                    ContextCompat.getColor(
                        requireContext(),
                        R.color._F9A825
                    )
                )
                binding.txtStatus.setTextColor(
                    ContextCompat.getColor(
                        requireContext(),
                        R.color._F9A825
                    )
                )
                binding.txtStatusValue.setTextColor(
                    ContextCompat.getColor(
                        requireContext(),
                        R.color._F9A825
                    )
                )
                binding.incompleteIcon.visibility = View.GONE
                if (statusInfo.title != null) {
                    binding.llIncomplete.visibility = View.VISIBLE
                    binding.txtTitle.text = statusInfo.title
                    binding.txtMessage.text = statusInfo.message

                    binding.txtTitle.setTextColor(
                        ContextCompat.getColor(
                            requireContext(),
                            R.color._F9A825
                        )
                    )
                    if (binding.txtMessage.text.toString().contains("Job status")) {
                        changeJobStatusDialog(binding.txtMessage, statusInfo.message!!)
                    }
                }
            }

            else -> {
                binding.llIncomplete.visibility = View.GONE
                binding.rlStrength.visibility = View.VISIBLE
                binding.rlProfileStatus.visibility = View.GONE
                binding.rlProfileStatusDash.visibility = View.VISIBLE
                binding.viewDash.visibility = View.GONE
                binding.txtPublicProfile.text = statusInfo.title
                binding.txtStatus.text = statusInfo.message
                binding.card1.visibility = View.GONE
                binding.incompleteIcon.visibility = View.GONE
                binding.txtStatus.setTextColor(
                    ContextCompat.getColor(
                        requireContext(),
                        R.color._F9A825
                    )
                )

                binding.btnStatus.visibility = View.GONE

            }
        }

}

// Worker-status ids that lock profile editing (Hired / Holiday mode) — the same ids for which
// setProfileStatus() above calls disableAllViews(). Per-field guards (experience add/delete,
// current-contract) MUST key off this status id, NOT binding.txtStatus.text: that text holds the
// backend's *localized* status title, so comparing it to the English literals "Hired"/"Holiday mode"
// silently failed in non-English locales (e.g. Indonesian) — leaving those fields editable for hired
// workers even though disableAllViews (id-based) had already disabled everything else. The id is
// persisted as PREFERENCE_KEY_PROFILE_STATUS (= workerStatusInfo.id) in MyProfileRequestMapper.
private val PROFILE_EDIT_LOCKED_STATUS_IDS = setOf(12, 13)

internal fun MyProfileFragment.isProfileEditingLockedByStatus(): Boolean =
    getIntDataFromPreferences(Constants.PREFERENCE_KEY_PROFILE_STATUS, requireContext()) in PROFILE_EDIT_LOCKED_STATUS_IDS
