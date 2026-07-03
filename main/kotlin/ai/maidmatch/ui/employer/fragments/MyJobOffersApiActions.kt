package ai.maidmatch.ui.employer.fragments


import ai.maidmatch.R
import ai.maidmatch.utils.reportNonFatal
import ai.maidmatch.adapters.RecyclerViewAdapter
import ai.maidmatch.api.request.RequestBuilder
import ai.maidmatch.api.response.InternalStatus
import ai.maidmatch.base.BaseFragment
import ai.maidmatch.databinding.FragmentMyJobOffersBinding
import ai.maidmatch.interfaces.OnItemClickListener
import ai.maidmatch.models.AccountManagerResponse
import ai.maidmatch.models.BaseModel
import ai.maidmatch.models.EmployeeItem
import ai.maidmatch.models.InterviewLocation
import ai.maidmatch.models.JobOfferItem
import ai.maidmatch.models.MyExtraData
import ai.maidmatch.models.RolesResponse
import ai.maidmatch.`object`.Constants
import ai.maidmatch.`object`.Constants.INTENT_KEY_DATA
import ai.maidmatch.`object`.Constants.INTENT_KEY_DATA_FIVE
import ai.maidmatch.`object`.Constants.INTENT_KEY_DATA_FOUR
import ai.maidmatch.`object`.Constants.INTENT_KEY_DATA_TWO
import ai.maidmatch.`object`.DataStoreUtils.getIntDataFromPreferences
import ai.maidmatch.`object`.DataStoreUtils.getStringDataFromPreferences
import ai.maidmatch.`object`.DataStoreUtils.putBooleanDataInPreferences
import ai.maidmatch.`object`.DataStoreUtils.putIntDataInPreferences
import ai.maidmatch.`object`.DataStoreUtils.putStringDataInPreferences
import ai.maidmatch.`object`.FontManager
import ai.maidmatch.`object`.JsonUtil
import ai.maidmatch.`object`.TAG
import ai.maidmatch.ui.employer.activities.EditJobActivity
import ai.maidmatch.ui.employer.activities.HelperStartDateActivity
import ai.maidmatch.ui.employer.activities.HomeActivityEmployer
import ai.maidmatch.ui.worker.activities.ThankYouOrNextStepActivity
import ai.maidmatch.utils.Utils
import ai.maidmatch.utils.observeResource
import ai.maidmatch.viewmodel.ApiViewModel
import ai.maidmatch.viewmodel.UserViewModel
import android.app.Dialog
import android.content.DialogInterface
import android.content.Intent
import android.graphics.Color
import android.os.Bundle
import android.util.Log
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.view.Window
import android.view.WindowManager
import android.widget.EditText
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.RelativeLayout
import android.widget.TextView
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.widget.AppCompatTextView
import androidx.constraintlayout.widget.ConstraintLayout
import androidx.core.content.ContextCompat
import androidx.core.graphics.drawable.toDrawable
import androidx.core.view.isVisible
import androidx.databinding.DataBindingUtil
import androidx.lifecycle.ViewModelProvider
import androidx.recyclerview.widget.DefaultItemAnimator
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.google.android.material.card.MaterialCardView
import kotlinx.serialization.json.Json

/** Job-offer mutation API actions (change manager/office, manage job) extracted from [MyJobOffersFragment] (AN-27). Verbatim internal extensions. */
internal fun MyJobOffersFragment.changeManager(request: RequestBuilder) {
        viewModel.changeManager(requireActivity(), request)
            .observeResource(this) {
                        if (it.data?.status != null) {
                            if (it.data.status!!) {
                                jobOfferResultLauncher.launch(
                                    Intent(
                                        requireContext(),
                                        ThankYouOrNextStepActivity::class.java).putExtra(
                                        INTENT_KEY_DATA,
                                        it.data.message
                                    )
                                )
                                startAct(requireContext())
//                                    pageIndexExpired = 1
//                                    pageIndexActive = 1
//                                    list = ArrayList()
//                                    activeList.clear()
//                                    expiredList.clear()
//                                    getJobOffer(applicantsType, pageLimit,jobStatus)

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


internal fun MyJobOffersFragment.changeOfficeLocation(request: RequestBuilder) {
        viewModel.changeOfficeLocation(requireActivity(), request)
            .observeResource(this) {
                        if (it.data?.status != null) {
                            if (it.data.status!!) {
                                Toast.makeText(requireContext(),
                                    getString(R.string.your_branch_office_has_been_successfully_changed),
                                    Toast.LENGTH_LONG)
                                    .show()
                                init()
//                                jobOfferResultLauncher.launch(
//                                    Intent(
//                                        requireContext(),
//                                        ThankYouOrNextStepActivity::class.java).putExtra(
//                                        INTENT_KEY_DATA,
//                                        it.data.message
//                                    )
//                                )
//                                startAct(requireContext())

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

internal fun MyJobOffersFragment.manageJob(request: RequestBuilder, jobId: Int) {
        viewModel.manageJobOffer(requireActivity(), request, jobId)
            .observeResource(this) {
                        if (it.data?.status != null) {
                            if (it.data.status!!) {

//                                    if(request.type=="DELETE_JOB_OFFER"){
//
//                                        onInfo(it.data.message!!)
//                                    }
                                    pageIndexActive = 1
                                    pageIndexExpired = 1
                                    list = ArrayList()
                                    filterList.clear()
                                    activeList.clear()
                                    expiredList.clear()
                                    isRefresh = true
                                    getJobOffer(applicantsType, pageLimit,    jobStatus)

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

