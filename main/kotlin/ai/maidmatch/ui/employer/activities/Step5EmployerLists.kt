package ai.maidmatch.ui.employer.activities

import ai.maidmatch.utils.setBackgroundRes

import ai.maidmatch.R
import ai.maidmatch.adapters.RecyclerViewAdapter
import ai.maidmatch.api.request.EmployeeProfileRequest
import ai.maidmatch.api.response.InternalStatus
import ai.maidmatch.base.BaseActivity
import ai.maidmatch.databinding.ActivityStep5EmployerBinding
import ai.maidmatch.interfaces.OnItemClickListener
import ai.maidmatch.models.BaseModel
import ai.maidmatch.models.EmployeeItem
import ai.maidmatch.models.JobItem
import ai.maidmatch.models.LoginResponse
import ai.maidmatch.models.MyExtraData
import ai.maidmatch.models.RolesResponse
import ai.maidmatch.`object`.Constants
import ai.maidmatch.`object`.FontManager
import ai.maidmatch.`object`.IntentSerializationHelper.withSerialized
import ai.maidmatch.`object`.JsonUtil
import ai.maidmatch.ui.dialogs.DialogSelection
import ai.maidmatch.utils.Utils
import ai.maidmatch.utils.observeResource
import ai.maidmatch.viewmodel.ApiViewModel
import ai.maidmatch.viewmodel.UserViewModel
import android.content.Intent
import android.os.Bundle
import android.text.Editable
import android.text.TextWatcher
import android.view.View
import androidx.activity.OnBackPressedCallback
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.content.ContextCompat
import androidx.databinding.DataBindingUtil
import androidx.lifecycle.ViewModelProvider
import androidx.recyclerview.widget.LinearLayoutManager

/** Salary-layout toggles + day-off/salary list loaders extracted from [Step5ActivityEmployer] (AN-27). Verbatim internal extensions. */
internal fun Step5ActivityEmployer.fixedSalaryLayout() {
        binding.tvErrorSalary.visibility = View.GONE
        //    binding.layoutSalary.tvSelection.text = selectedModelSalary!!.name
        binding.salaryRangeLayout.tvErrorRangeMinSalary.visibility = View.GONE
        binding.salaryRangeLayout.llSalaryRange.visibility = View.VISIBLE
        binding.salaryRangeLayout.minSalaryTxt.text = getString(R.string.fixed_amount)

        binding.salaryRangeLayout.layoutSalaryMin.et.hint = "$$minSalaryForRole"
        if(fixedSalary>0)
            binding.salaryRangeLayout.layoutSalaryMin.et.setText("$fixedSalary")
        else
            binding.salaryRangeLayout.layoutSalaryMin.et.setText("")

        binding.salaryRangeLayout.maxSalaryTxt.visibility = View.GONE
        binding.salaryRangeLayout.layoutSalaryMin.tv.text = getString(R.string.HKD)
        binding.salaryRangeLayout.layoutSalaryMin.tv.visibility = View.VISIBLE
        binding.salaryRangeLayout.layoutSalaryMax.tv.visibility = View.GONE
        binding.salaryRangeLayout.layoutSalaryMax.cv.visibility =View.GONE
        binding.salaryRangeLayout.layoutSalaryMax.et.visibility =View.GONE
        binding.salaryRangeLayout.layoutSalaryMax.tv.visibility =View.GONE
        binding.layoutSalary.tvSelection.text = selectedModelSalary!!.name
    }

internal fun Step5ActivityEmployer.rangeSalaryLayout() {
        binding.tvErrorSalary.visibility = View.GONE
        binding.salaryRangeLayout.llSalaryRange.visibility = View.VISIBLE
        binding.salaryRangeLayout.maxSalaryTxt.visibility = View.VISIBLE
        binding.salaryRangeLayout.layoutSalaryMax.cv.visibility =View.VISIBLE
        binding.salaryRangeLayout.layoutSalaryMin.et.hint = "$$minSalaryForRole"
      //  binding.salaryRangeLayout.layoutSalaryMax.et.setHint("$$maxSalaryForRole")
        binding.salaryRangeLayout.layoutSalaryMin.et.setText("")
        if(maxSalary>0) {
            binding.salaryRangeLayout.layoutSalaryMin.et.setText(minSalary.toString())
            binding.salaryRangeLayout.layoutSalaryMax.et.setText(maxSalary.toString())
        }
        binding.salaryRangeLayout.layoutSalaryMin.tv.visibility = View.VISIBLE
        binding.salaryRangeLayout.layoutSalaryMax.tv.visibility = View.VISIBLE
        binding.salaryRangeLayout.layoutSalaryMin.tv.text =  getString(R.string.HKD)
        binding.salaryRangeLayout.layoutSalaryMax.tv.text =  getString(R.string.HKD)
        binding.salaryRangeLayout.layoutSalaryMax.et.visibility =View.VISIBLE
        binding.salaryRangeLayout.layoutSalaryMax.tv.visibility =View.VISIBLE
         binding.layoutSalary.tvSelection.text = selectedModelSalary!!.name
        binding.salaryRangeLayout.minSalaryTxt.text = getString(R.string.salary__min)
    }




internal fun Step5ActivityEmployer.getDayOff() {
        userModel.getDayOff(this)
            .observe(this) {
                when (it.internalStatus) {
                    InternalStatus.LOADING -> {
                        enableLoadingBar(true)
                    }

                    InternalStatus.SUCCESS -> {
                        if (it.data?.status != null) {
                            if (it.data.status!!) {
                                dayOffList.clear()
                                dayOffList.addAll(it.data.dataObject!!)
                                if (Utils.isNetworkAvailableWithoutMessage(this)) {
                                    getSalaryList()
                                }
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

internal fun Step5ActivityEmployer.getSalaryList() {
        userModel.getSalaryList(this)
            .observe(this) {
                when (it.internalStatus) {
                    InternalStatus.LOADING -> {
                        enableLoadingBar(true)
                    }

                    InternalStatus.SUCCESS -> {
                        if (it.data?.status != null) {
                            if (it.data.status!!) {
                                salaryList.clear()
                                salaryList.addAll(it.data.dataObject!!)

                                if (Utils.isNetworkAvailableWithoutMessage(this)/*&& !getBooleanDataFromPreferences(Constants.SIGN_UP_JOB_OFFER)*/) {
                                     getJobOfferInDraft()
                                }else{
                                    enableLoadingBar(false)
                                }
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

internal fun Step5ActivityEmployer.getJobOfferInDraft() {
        viewModel.getEmployerProfileData(this)
            .observeResource(this) {
                if (it.data?.status != null) {
                    if (it.data.status!!) {
                        setProfileData(it.data.dataObject)
                    } else {
                        onInfo(it.data.message!!)
                    }
                }
            }
    }
