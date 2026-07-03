package ai.maidmatch.ui.employer.activities

import ai.maidmatch.utils.setBackgroundRes
import ai.maidmatch.utils.reportNonFatal

import ai.maidmatch.R
import ai.maidmatch.adapters.RecyclerViewAdapter
import ai.maidmatch.api.request.RequestBuilder
import ai.maidmatch.api.response.InternalStatus
import ai.maidmatch.base.BaseActivity
import ai.maidmatch.databinding.ActivityProfileBinding
import ai.maidmatch.interfaces.OnItemClickListener
import ai.maidmatch.models.ApplicantsItem
import ai.maidmatch.models.BaseModel
import ai.maidmatch.models.ExperienceItem
import ai.maidmatch.models.FindJobResponseItem
import ai.maidmatch.models.MyExtraData
import ai.maidmatch.models.RolesResponse
import ai.maidmatch.models.WorkerProfileDetailResponse
import ai.maidmatch.`object`.Constants
import ai.maidmatch.`object`.FontManager
import ai.maidmatch.`object`.IntentSerializationHelper.withSerialized
import ai.maidmatch.utils.Utils
import ai.maidmatch.utils.observeResource
import ai.maidmatch.viewmodel.ApiViewModel
import ai.maidmatch.viewmodel.UserViewModel
import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.graphics.drawable.Drawable
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.WindowManager
import android.widget.ImageView
import android.widget.TextView
import androidx.activity.OnBackPressedCallback
import androidx.activity.result.contract.ActivityResultContracts
import androidx.constraintlayout.widget.ConstraintLayout
import androidx.core.content.ContextCompat
import androidx.core.graphics.drawable.toDrawable
import androidx.core.view.isVisible
import androidx.databinding.DataBindingUtil
import androidx.lifecycle.ViewModelProvider
import androidx.recyclerview.widget.GridLayoutManager
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import androidx.transition.TransitionManager

/** Worker profile-detail → UI binding extracted from [ProfileActivity] (AN-27). Verbatim internal extension. */
internal fun ProfileActivity.getProfileDetails(workerId: Int) {
        if (workerId == 0) {
            return
        }
        viewModel.getProfileDetail(this, workerId)
            .observe(this) {
                when (it.internalStatus) {
                    InternalStatus.LOADING -> {
                        binding.shimmerLayout.visibility = View.VISIBLE
                        binding.shimmerLayout.startShimmer()
                    }
                    InternalStatus.SUCCESS -> {
                        if (it.data?.status != null) {
                            if (it.data.status!!) {
                                binding.shimmerLayout.stopShimmer()
                                binding.shimmerLayout.visibility = View.GONE
                                binding.llMain.visibility = View.VISIBLE

                                binding.item = it.data.dataObject
                                name = it.data.dataObject?.name.toString()
                                ageNationality = it.data.dataObject?.showAgeWithCity().toString()
                                image = it.data.dataObject?.image.toString()
                                // Debug log for bucket, lateness, totalRankScore, conditionalFitScore
                                val debugItem = it.data.dataObject
                                android.util.Log.d("ProfileDebug", "bucket: ${debugItem?.showBucket()}")
                                android.util.Log.d("ProfileDebug", "lateness: ${debugItem?.showLateness()}")
                                android.util.Log.d("ProfileDebug", "totalRankScore: ${debugItem?.showTotalRankScore()}")
                                android.util.Log.d("ProfileDebug", "conditionalFitScore: ${debugItem?.showConditionalFitScore()}")

                                if (it.data.dataObject?.currentLocationInfo?.countryCodeName == "HK" ||
                                    it.data.dataObject?.currentLocationInfo?.countryCodeName == "MO" ){
                                    binding.tvContractOrOverseas.text = getString(R.string.contract_status)
                                    binding.tvContractOrOverseasValue.text = it.data.dataObject?.contractStatus?.showName()
                                }else{
                                    binding.tvContractOrOverseas.text = getString(R.string.overseas_experience)
                                    binding.tvContractOrOverseasValue.text =
                                        if(it.data.dataObject?.overseasExperience==1)
                                            getString(R.string.yes)
                                        else
                                            getString(R.string.no)
                                }

                                workerResponse = it.data.dataObject!!
                                workerResponse.tabName.set(applicantType)
                                skillList.clear()

                                skillList.addAll(it.data.dataObject!!.skill!!)

                                //noinspection NotifyDataSetChanged
                                adapter.notifyDataSetChanged()
                                if (skillList.isEmpty()) {
                                    binding.tvMainSkill.visibility = View.GONE
                                }
                                if (!it.data.dataObject!!.experience.isNullOrEmpty()) {
                                    binding.rvExperience.visibility = View.VISIBLE
                                    binding.txtExp.visibility = View.VISIBLE

                                    experienceItemList.clear()
                                    experienceItemList.addAll(it.data.dataObject!!.experience!!)

                                    childAgeItemList.clear()
                                    childAgeItemList.addAll(it.data.dataObject!!.childAge!!)

                                    childCareItemList.clear()
                                    childCareItemList.addAll(it.data.dataObject!!.childCare!!)

                                    if(childAgeItemList.isNotEmpty()){
                                        binding.txtBabyAge.visibility = View.VISIBLE
                                        binding.rvChildAge.visibility = View.GONE
                                        adapterChildAge = RecyclerViewAdapter(childAgeItemList, null, R.layout.item_expanded_list)
                                        binding.rvChildAge.itemAnimator = null
                                        binding.rvChildAge.layoutManager = LinearLayoutManager(this)
                                        binding.rvChildAge.adapter =adapterChildAge
                                    }else{
                                        binding.txtBabyAge.visibility = View.GONE
                                    }
                                    if (childCareItemList.isNotEmpty()) {

                                        binding.expandedProfileText.visibility = View.VISIBLE
                                        binding.expandedProfileDiv.visibility = View.VISIBLE
                                        binding.expectationsSepDash.visibility = View.VISIBLE
                                        binding.txtBabyAge.visibility = View.VISIBLE
                                        binding.rvChildCare.visibility = View.GONE
                                        binding.hasCaredBabyCareTxt.visibility = View.GONE
                                        binding.expChildCareTxt.visibility = View.GONE

                                        adapterChildCare = RecyclerViewAdapter(childCareItemList, null, R.layout.item_expanded_list)
                                        binding.rvChildCare.itemAnimator = null
                                        binding.rvChildCare.layoutManager = LinearLayoutManager(this)
                                        binding.rvChildCare.adapter = adapterChildCare
                                    } else {

                                        binding.txtBabyAge.visibility = View.GONE
                                    }

                                    elderlyCareItemList.clear()
                                    elderlyCareItemList.addAll(it.data.dataObject!!.elderlyCare!!)

                                    if(elderlyCareItemList.isNotEmpty()){
                                        binding.txtElderlyCare.visibility = View.VISIBLE
                                        binding.expectationsSepDash.visibility = View.VISIBLE
                                        binding.elderlyDash.visibility = View.VISIBLE
                                        binding.rvElderlyCare.visibility = View.GONE
                                        binding.ageTxtElderly.visibility = View.GONE
                                        binding.hasCaredElderly.visibility = View.GONE
                                        binding.expTxtElderly.visibility = View.GONE
                                        binding.rvElderlyCare.visibility = View.GONE
                                        adapterElderlyCare = RecyclerViewAdapter(elderlyCareItemList, null, R.layout.item_expanded_list)
                                        binding.rvElderlyCare.itemAnimator = null
                                        binding.rvElderlyCare.layoutManager = LinearLayoutManager(this)
                                        binding.rvElderlyCare.adapter =adapterElderlyCare
                                    }else{
                                        binding.txtElderlyCare.visibility = View.GONE
                                        binding.elderlyDash.visibility = View.GONE
                                    }
                                    houseHoldChoresItemList.clear()
                                    houseHoldChoresItemList.addAll(it.data.dataObject!!.houseHoldChores!!)

                                    if(houseHoldChoresItemList.isNotEmpty()){
                                        binding.rvHouseholdCare.visibility = View.GONE
                                        binding.expHouseHoldChores.visibility = View.GONE
                                        binding.txtHouseHoldChores.visibility = View.VISIBLE
                                        binding.expectationsSepDash.visibility = View.VISIBLE
                                        adapterHouseHoldChores =
                                            RecyclerViewAdapter(houseHoldChoresItemList, null, R.layout.item_expanded_list)
                                        binding.rvHouseholdCare.itemAnimator = null
                                        binding.rvHouseholdCare.layoutManager = LinearLayoutManager(this)
                                        binding.rvHouseholdCare.adapter =adapterHouseHoldChores
                                    }else{
                                        binding.txtHouseHoldChores.visibility = View.GONE
                                    }
                                    var pos = 1
                                    for (item in experienceItemList) {
                                        item.count = pos
                                        item.currentLocation =
                                            it.data.dataObject!!.currentLocationInfo
                                        item.role = it.data.dataObject!!.role
                                        pos++
                                    }
                                    //noinspection NotifyDataSetChanged
                                    adapterExperience.notifyDataSetChanged()
                                } else {
                                    binding.rvExperience.visibility = View.GONE
                                    binding.txtExp.visibility = View.GONE

                                }
                                isAlreadyInterested = it.data.dataObject!!.is_already_interested!!

                                if(fromCandidate){
                                    binding.rlInterested.visibility = View.VISIBLE
                                    binding.txtShare.visibility = View.VISIBLE
                                }
                                else{
                                    binding.rlInterested.setBackgroundRes(R.drawable.drawable_button_bg)
                                    binding.tv.text =
                                        this.resources.getString(R.string.iam_interested)
                                }
                                if (isFromInterview ) {
                                    binding.imvBg.setBackgroundRes(R.drawable.ic_bg_pattern_three)
                                    if(!isFromApplied && it.data.dataObject!!.is_already_interested == 1){
                                    //    binding.rlInterested.visibility = View.GONE
                                        binding.rlInterested.visibility = View.VISIBLE
                                        binding.tv.setCompoundDrawablesWithIntrinsicBounds(null, null, null, null)
                                        binding.rlInterested.setBackgroundRes(R.drawable.drawable_button_bg)
                                        binding.tv.text =
                                            this.resources.getString(R.string.schedule_interview)
                                    }else{
                                        binding.rlInterested.visibility = View.VISIBLE
                                        binding.txtShare.visibility = View.VISIBLE
                                    }
                                }
                                else if(!fromCandidate){
                                    binding.rlInterested.visibility = View.GONE
                                    binding.txtShare.visibility = View.VISIBLE
                                }
                                when (applicantType) {
                                    getString(R.string.applicants) -> {
                                        workerResponse.tabName.set("Applicants")
                                        binding.imvBg.setBackgroundRes(R.drawable.ic_bg_pattern_four)
                                    }
                                    getString(R.string.matched) -> {
                                        workerResponse.tabName.set("Matched")
                                        binding.imvBg.setBackgroundRes(R.drawable.ic_bg_pattern_three)
                                    }
                                    else -> {
                                        binding.imvBg.alpha = 0.5f
                                    }
                                }
                            } else {
                                binding.shimmerLayout.stopShimmer()
                                binding.shimmerLayout.visibility = View.GONE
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
                          // Log.e(TAG, "profile load error"+it.exception)
                        binding.shimmerLayout.stopShimmer()
                        binding.shimmerLayout.visibility = View.GONE
                      //binding.llMain.visibility = View.VISIBLE
                        processError(it.errorMessage, it.exception, it.statusCode)
                    }

                    InternalStatus.IDLE -> {
    // no-op
}
                }
            }
    }

