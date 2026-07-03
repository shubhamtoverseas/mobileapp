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

/** Active-jobs fetch + interest/uninterest API actions extracted from [ProfileActivity] (AN-27). Verbatim internal extensions. */
internal fun ProfileActivity.getActiveJobs() {
        viewModel.activeJobsEmployee(this)
            .observeResource(this) {
                if (it.data?.status != null) {
                    if (it.data.status!!) {
                        if (it.data.dataObject!!.isNotEmpty()) {
                            activeJobsList.clear()
                            activeJobsList.addAll(it.data.dataObject!!)
                            // Log.e(TAG, "jobs count:: "+activeJobsList.size)
                            if (activeJobsList.isNotEmpty()) {
                                if (activeJobsList.size == 1) {
                                    val requestBuilder = RequestBuilder()
                                    requestBuilder.job_id = activeJobsList[0].id
                                    requestBuilder.worker_id = workerId
                                    interestedProfile(requestBuilder)
                                }else{
                                    successDialog()
                                }
                            }
                        }else{
                            showSuccessDialog(
                                resources.getString(R.string.you_have_no_active_job_offers),
                                resources.getString(R.string.view_job_offers),
                                6,
                                this,
                                1002
                            )
                        }
                    } else {
                        showSuccessDialog(
                            resources.getString(R.string.you_have_no_active_job_offers),
                            resources.getString(R.string.view_job_offers),
                            6,
                            this,
                            1002
                        )
                    }
                }
            }
    }

internal fun ProfileActivity.unInterestedProfile(request: RequestBuilder) {
        viewModel.unInterestedProfile(this, request)
            .observeResource(this) {
                if (it.data?.status != null) {
                    if (it.data.status!!) {
                        binding.rlInterested.setBackgroundRes(R.drawable.drawable_button_bg)
                        binding.tv.text =
                            this.resources.getString(R.string.interested)
                        isAlreadyInterested = 0
                    } else {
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
    }


internal fun ProfileActivity.interestedProfile(request: RequestBuilder) {
        viewModel.interestedProfile(this, request)
            .observeResource(this) {
                if (it.data?.status != null) {
                    if (it.data.status!!) {
                        jobId = request.job_id!!
                                if(it.data.dataObject!=null){
                                    if(it.data.dataObject!!.is_already_interested==1 && !fromCandidate) {
                                          isRefresh = true
                                          scheduleInterview()
                                    }else if(fromCandidate) {
                                        showSuccessDialog(
                                            resources.getString(R.string.we_ll_notify_you_if_the_candidate_is_interested),
                                            resources.getString(R.string.got_it),
                                            4,
                                            this,
                                            1002
                                        )
                                    }else{

                                            showSuccessDialog(
                                                resources.getString(R.string.set_your_profile_to_public),
                                                resources.getString(R.string.view_job_offers),
                                                4,
                                                this,
                                                1002
                                            )

//                                        suspendOnInfo(
//                                            resources.getString(R.string.app_name_display),
//                                            it.data.message!!
//                                        )
                                    }
                                }
                            } else {
                                when (it.statusCode) {
                                    Constants.UNAUTHORIZED -> {
                                        suspendOnInfo(
                                            resources.getString(R.string.app_name_display),
                                            it.data.message!!
                                        )
                                    }

                                    else -> {
                                        if(it.data.message!!.contains("Action not allowed.")){
                                            showSuccessDialog(
                                                resources.getString(R.string.set_your_profile_to_public),
                                                resources.getString(R.string.view_job_offers),
                                                4,
                                                this,
                                                1002
                                            )
                                        }else {

                                            onInfo(it.data.message!!)
                                        }
                                    }
                                }
                            }
                        }
                    }
    }


