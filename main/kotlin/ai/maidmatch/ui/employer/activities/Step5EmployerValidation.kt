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

/** Step-5 (employer) form validation extracted from [Step5ActivityEmployer] (AN-27). Verbatim internal extension. */
internal fun Step5ActivityEmployer.checkBasicFields() :Boolean {
        var isValidated = true

        if (!Utils.validateSelection(
                dayOffList,
                binding.layoutDayOff.rlSelection,
                binding.tvErrorDayOff,
                binding.layoutNext.tvErrorMain,
                true,
                R.drawable.my_bg_solid_white_radius_60_stroke_color_08bbff_stroke_width_1dp,
                R.drawable.drawable_border_red_fafafa_25
            )) {
            scrollToPosition(binding.txtDayOff, binding.scrollView)

             isValidated = false
        }
        if (!Utils.validateSelection(
                salaryList,
                binding.layoutSalary.rlSelection,
                binding.tvErrorSalary,
                binding.layoutNext.tvErrorMain,
                true,
                R.drawable.my_bg_solid_white_radius_60_stroke_color_08bbff_stroke_width_1dp,
                R.drawable.drawable_border_red_fafafa_25
            )) {
            scrollToPosition(binding.txtSalary, binding.scrollView)
            isValidated = false
        }


        if (selectedModelSalary!=null && selectedModelSalary!!.id == 2) {
var isMinimumSalaryValidated: Boolean
            // var minSalary = 0
            if (!Utils.validateEditText(
                    binding.salaryRangeLayout.layoutSalaryMin.et,
                    binding.salaryRangeLayout.tvErrorRangeMinSalary,
                    binding.layoutNext.tvErrorMain,
                    true,
                    0,
                    0
                )) {
                binding.salaryRangeLayout.tvErrorRangeMinSalary.text=
                    getString(R.string.please_enter_minimum_salary)
                isMinimumSalaryValidated =false
                scrollToPosition(binding.txtSalary, binding.scrollView)
                isValidated = false
            }
            else {
                minSalary = binding.salaryRangeLayout.layoutSalaryMin.et.text.toString().toInt()
                if(minSalary>=minSalaryForRole) {
                    requestBuilder.minSalary = minSalary
                    binding.salaryRangeLayout.tvErrorRangeMinSalary.visibility = View.GONE
                    isMinimumSalaryValidated = true
                }
                else{
                    isMinimumSalaryValidated =false
                    binding.salaryRangeLayout.tvErrorRangeMinSalary.text =
                        getString(
                            R.string.salary_must_be_greater_then_4990
                        )
                    binding.salaryRangeLayout.tvErrorRangeMinSalary.visibility = View.VISIBLE
                    scrollToPosition(binding.txtSalary, binding.scrollView)
                    isValidated = false
                }

            }
            if (isMinimumSalaryValidated && !Utils.validateEditText(
                    binding.salaryRangeLayout.layoutSalaryMax.et,
                    binding.salaryRangeLayout.tvErrorRangeMinSalary,
                    binding.layoutNext.tvErrorMain,
                    true,
                    0,
                    0
                )
            ) {
                binding.salaryRangeLayout.tvErrorRangeMinSalary.text=
                    getString(R.string.please_enter_maximum_salary)

                scrollToPosition(binding.txtSalary, binding.scrollView)
                isValidated = false
            }
            else if (isMinimumSalaryValidated){

                maxSalary = binding.salaryRangeLayout.layoutSalaryMax.et.text.toString().toInt()

                if(maxSalary<=maxSalaryForRole ) {

                    if(maxSalary>minSalary){
                        binding.salaryRangeLayout.tvErrorRangeMinSalary.visibility = View.GONE
                        requestBuilder.maxSalary = maxSalary
                    }else{
                        binding.salaryRangeLayout.tvErrorRangeMinSalary.text =
                            getString(R.string.maximum_salary_should_be_greater_than_minimum_salary)
                        binding.salaryRangeLayout.tvErrorRangeMinSalary.visibility = View.VISIBLE
                        scrollToPosition(binding.txtSalary, binding.scrollView)
                        isValidated = false
                    }

                }
                else{
                    binding.salaryRangeLayout.tvErrorRangeMinSalary.text =
                        getString(
                            R.string.maximum_salary_should_be_not_greater_than_hkd,
                            maxSalaryForRole
                        )
                    binding.salaryRangeLayout.tvErrorRangeMinSalary.visibility = View.VISIBLE
                    scrollToPosition(binding.txtSalary, binding.scrollView)
                    isValidated = false
                }

            }
            if(binding.salaryRangeLayout.layoutSalaryMin.et.text.toString() != "") {
                requestBuilder.minSalary = binding.salaryRangeLayout.layoutSalaryMin.et.text.toString().toInt()
            }

            if(binding.salaryRangeLayout.layoutSalaryMax.et.text.toString() != "") {
                requestBuilder.maxSalary = binding.salaryRangeLayout.layoutSalaryMax.et.text.toString().toInt()
            }

        }



            else if (selectedModelSalary!=null &&  selectedModelSalary!!.id == 3) {
               // requestBuilder.fixed_salary = fixedSalary

                if(binding.salaryRangeLayout.layoutSalaryMin.et.text.toString() == "" && selectedModelSalary!!.id == 3) {
                    binding.salaryRangeLayout.tvErrorRangeMinSalary.text = getString(R.string.please_enter_the_fixed_amount)
                    binding.salaryRangeLayout.tvErrorRangeMinSalary.visibility = View.VISIBLE
                    binding.salaryRangeLayout.layoutSalaryMin.et.setBackgroundResource(0)
                    binding.salaryRangeLayout.layoutSalaryMin.cv.strokeColor = ContextCompat.getColor(this, R.color.red)
                    binding.salaryRangeLayout.layoutSalaryMin.cv.strokeWidth = resources.getDimension(R.dimen._1sdp).toInt()

                    scrollToPosition(binding.txtSalary, binding.scrollView)
                     isValidated = false
                }else if(binding.salaryRangeLayout.layoutSalaryMin.et.text.toString().toInt()<minSalaryForRole){
                    binding.salaryRangeLayout.tvErrorRangeMinSalary.visibility = View.VISIBLE
                    binding.salaryRangeLayout.tvErrorRangeMinSalary.text = getString(R.string.salary_must_be_greater_then_4990)

                    binding.salaryRangeLayout.layoutSalaryMin.et.setBackgroundResource(0)
                    binding.salaryRangeLayout.layoutSalaryMin.cv.strokeColor = ContextCompat.getColor(this, R.color.red)
                    binding.salaryRangeLayout.layoutSalaryMin.cv.strokeWidth = resources.getDimension(R.dimen._1sdp).toInt()

                    scrollToPosition(binding.txtSalary, binding.scrollView)
                    isValidated = false
                }else{
                    binding.salaryRangeLayout.layoutSalaryMin.et.setBackgroundResource(R.drawable.drawable_bg_primary_round_20dp)
                    binding.salaryRangeLayout.layoutSalaryMin.cv.strokeColor =
                        ContextCompat.getColor(this, R.color._009AFA)
                    binding.salaryRangeLayout.layoutSalaryMin.cv.strokeWidth =
                        resources.getDimension(R.dimen._2sdp).toInt()
                    binding.salaryRangeLayout.tvErrorRangeMinSalary.visibility = View.GONE
                    requestBuilder.fixedSalary = binding.salaryRangeLayout.layoutSalaryMin.et.text.toString().toInt()

                }

            }

        if (!Utils.validateEditText(
                binding.edtAnything,
                binding.txtErrorMore,
                binding.layoutNext.tvErrorMain,
                true,
                0,
                0,
            )) {
            scrollToPosition(binding.edtAnything, binding.scrollView)
            binding.edtAnything.requestFocus()
            isValidated = false
        }
    return isValidated
    }
