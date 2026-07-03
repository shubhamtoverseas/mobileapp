package ai.maidmatch.ui.employer.activities

import ai.maidmatch.R
import ai.maidmatch.adapters.RecyclerViewAdapter
import ai.maidmatch.api.request.AdvanceFilterItem
import ai.maidmatch.api.request.SearchWorkerFilterRequest
import ai.maidmatch.api.response.InternalStatus
import ai.maidmatch.base.BaseActivity
import ai.maidmatch.databinding.ActivityAdvancedFilterEmployerBinding
import ai.maidmatch.interfaces.OnItemClickListener
import ai.maidmatch.models.BaseModel
import ai.maidmatch.models.ExperienceItem
import ai.maidmatch.models.RolesResponse
import ai.maidmatch.`object`.Constants
import ai.maidmatch.`object`.FontManager
import ai.maidmatch.`object`.IntentSerializationHelper.serializedExtra
import ai.maidmatch.`object`.IntentSerializationHelper.withSerialized
import ai.maidmatch.ui.worker.activities.Step3Activity
import ai.maidmatch.utils.DateTimeUtils
import ai.maidmatch.utils.DateWheelPicker
import ai.maidmatch.utils.Utils
import ai.maidmatch.utils.observeResource
import ai.maidmatch.viewmodel.ApiViewModel
import ai.maidmatch.viewmodel.UserViewModel
import android.content.Intent
import android.content.res.ColorStateList
import android.content.res.Configuration
import android.graphics.Color
import android.os.Build
import android.os.Bundle
import android.view.ContextThemeWrapper
import android.view.Gravity
import android.view.View
import android.view.WindowInsets
import android.view.WindowManager
import android.widget.DatePicker
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.RelativeLayout
import android.widget.TextView
import androidx.activity.OnBackPressedCallback
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.content.ContextCompat
import androidx.core.content.res.ResourcesCompat
import androidx.core.graphics.drawable.toDrawable
import androidx.databinding.DataBindingUtil
import androidx.lifecycle.ViewModelProvider
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.shawnlin.numberpicker.NumberPicker
import java.util.Calendar
import java.util.Locale

/**
 * Date-picker + child-age dialog builders extracted from [AdvancedFilterActivityEmployer]
 * (AN-27 god-class reduction). Verbatim relocation as internal extension functions.
 */
internal fun AdvancedFilterActivityEmployer.openDatePickerDialog(dobValuePicker: String) {
        // AN UI consistency: iPhone-style day/month/year wheel (DateWheelPicker). Worker start-date
        // filter: today .. +2 years. Clear ("Hapus") just closes (matches prior behavior).
        val minCal = Calendar.getInstance()
        val maxCal = Calendar.getInstance().apply { add(Calendar.YEAR, 2) }
        val prefill = dobValuePicker.takeIf { it.isNotEmpty() && it != "null" && it.contains("-") }
            ?.let {
                DateTimeUtils.getDateFromUTCString(
                    it, Constants.DATE_FORMAT_yyyy_mm_dd, Constants.DATE_FORMAT_dd_MM_yyyy
                )
            }

        DateWheelPicker(this, prefill, minCal, maxCal, onClear = {}) { _, api ->
            binding.tvDateValue.text = DateTimeUtils.getDateFromUTCString(
                api, Constants.DATE_FORMAT_yyyy_mm_dd, Constants.FORMATE_dd_MMMM_yyyy
            )
            this.dobValuePicker = api
            dobValue = api
            binding.imvDate.setBackgroundResource(R.drawable.ic_start_date_select)
            searchWorker.advanceFilter!!.startDate = dobValue
        }.show()
    }
internal fun AdvancedFilterActivityEmployer.childAgeDialog(
        title: String,
        list: ArrayList<RolesResponse>,
        txtOldestChild: TextView
    ) {
        if (isChildAgeDialogBuilderInitialized && childAgeDialog.isShowing) {
            childAgeDialog.dismiss()
        }
        childAgeDialogBuilder =
            androidx.appcompat.app.AlertDialog.Builder(this, R.style.dialog_theme)
        childAgeDialogBuilder.setCancelable(true)

        val dialogView = inflateLocalizedView(this, R.layout.dialog_child_age)

        val dialogNumberView = inflateLocalizedView(this, R.layout.dialog_number_picker)

        if (openDialog == "Contract" || openDialog == "Religion" || openDialog == "Language" ||
            openDialog == "Education" || openDialog == "Course" || openDialog == "DayOff" ||
            openDialog == "InterviewDay" || openDialog == "Location" || openDialog == "Nationality" ||
            openDialog == "Overseas" || openDialog == "Gender" || openDialog == "Marital") {
            childAgeDialogBuilder.setView(dialogView)
        } else {
            childAgeDialogBuilder.setView(dialogNumberView)
        }
        childAgeDialog = childAgeDialogBuilder.create()

        childAgeDialog.setCanceledOnTouchOutside(true)

        childAgeDialog.window?.apply {
            setBackgroundDrawable(Color.TRANSPARENT.toDrawable())
            setDimAmount(0.5F) // Subtle dim effect for better UX
            setGravity(Gravity.BOTTOM)

            // Ensure the dialog is full height and fully visible
            val lp = attributes
            lp.width = WindowManager.LayoutParams.MATCH_PARENT
            lp.height = WindowManager.LayoutParams.MATCH_PARENT
            attributes = lp

            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.VANILLA_ICE_CREAM) {
                // Handle insets to prevent bottom navigation bar overlap
                decorView.setOnApplyWindowInsetsListener { view, insets ->
                    val systemBars = insets.getInsets(WindowInsets.Type.systemBars())
                    view.setPadding(0, 0, 0, systemBars.bottom) // Add padding for the bottom bar
                    insets
                }
            }
        }
        childAgeDialog.show()
        val imvCross = childAgeDialog.findViewById<ImageView>(R.id.imvCross) as ImageView
        val btnDone = childAgeDialog.findViewById<TextView>(R.id.btnDone) as TextView

        val btnNo = childAgeDialog.findViewById<TextView>(R.id.btnNo) as TextView
        if (openDialog == "Contract" || openDialog == "Religion" || openDialog == "Language"
            || openDialog == "Education" || openDialog == "Course" || openDialog == "DayOff"
            || openDialog == "InterviewDay" || openDialog == "Location" || openDialog == "Nationality"
            || openDialog == "Overseas" || openDialog == "Gender" || openDialog == "Marital"
        ) {
            val recyclerView =
                childAgeDialog.findViewById<RecyclerView>(R.id.recyclerView) as RecyclerView
            linearLayoutManagerDialog = LinearLayoutManager(binding.root.context)
            recyclerView.layoutManager = linearLayoutManagerDialog
            val btnLayout = childAgeDialog.findViewById<LinearLayout>(R.id.llBottomButton) as LinearLayout
            btnLayout.visibility = View.VISIBLE
            adapterDialog =/* if (openDialog == "Reason" || openDialog == "Contract") {
                RecyclerViewAdapter(list, this, R.layout.item_dialog_contract_list_card)
            } else {*/
                RecyclerViewAdapter(list, this, R.layout.item_dialog_list_card)
        //    }
            recyclerView.adapter = adapterDialog
        } else {
            val numberPicker = childAgeDialog.findViewById<NumberPicker>(R.id.numberPicker) as NumberPicker
            numberPicker.minValue = 0
            numberPicker.maxValue = list.size - 1
            numberPicker.setSelectedTypeface(ResourcesCompat.getFont(this, R.font.mabry_pro))
            numberPicker.typeface = ResourcesCompat.getFont(this, R.font.mabry_pro)
            numberPicker.textColor = getColor(R.color._898989)
            numberPicker.selectedTextColor = getColor(R.color.black)

            numberPicker.value = 0
            val data = arrayOfNulls<String>(list.size)
            list.forEachIndexed { index, element ->
                data[index] = element.name
            }
            numberPicker.displayedValues = data
            numberPicker.wrapSelectorWheel = false
            if (data.size > 5) {
                numberPicker.wheelItemCount = 10
            } else {
                numberPicker.wheelItemCount = data.size
            }
            numberPicker.setOnValueChangedListener { _, _, _ ->
            }
        }
        val tvAlertTitle = childAgeDialog.findViewById<TextView>(R.id.tvAlertTitle) as TextView
        tvAlertTitle.text = title
        val relativeLayout = childAgeDialog.findViewById<RelativeLayout>(R.id.relativeLayout) as RelativeLayout
        relativeLayout.setOnClickListener {
            childAgeDialog.dismiss()
        }
        imvCross.setOnClickListener{
            childAgeDialog.dismiss()
        }
        btnNo.setOnClickListener {
            childAgeDialog.dismiss()
        }
        btnDone.setOnClickListener {
            when (openDialog) {
                "Location" -> {
                    binding.txtLocationValue.text = locationList[lastLocation].name
                    binding.txtLocationValue.setTextColor(
                        ContextCompat.getColor(this, if (locationId != 0) R.color.black else R.color._979797)
                    )
                    binding.imvLocation.setBackgroundResource(R.drawable.filter_active_current_location)
                    searchWorker.advanceFilter!!.currentLocation = locationId
                    if (isChildAgeDialogBuilderInitialized && childAgeDialog.isShowing) {
                        childAgeDialog.dismiss()
                    }

                }
                "Language" -> {
                    if (languageMap.isNotEmpty()) {
                        val names = languageMap.values.joinToString(", ")
                        languageId = languageMap.keys.joinToString(",")
                        txtOldestChild.text = names
                        searchWorker.advanceFilter!!.language = languageId
                        binding.imvLanguage.setBackgroundResource(R.drawable.filter_active_language)
                    } else {
                        languageId = ""
                        searchWorker.advanceFilter!!.language = null
                        txtOldestChild.text = ""
                        binding.imvLanguage.setBackgroundResource(R.drawable.filter_inactive_language)
                    }
                }
                "Contract" -> {
                    if (contractId.isNotEmpty()) {
                        txtOldestChild.text = statusList[lastSelectStatus].name
                        searchWorker.advanceFilter!!.contract_status = contractId
                        binding.imvContract.setBackgroundResource(R.drawable.filter_active_contract_status)
                    } else {
                        contractId = ""
                        searchWorker.advanceFilter!!.contract_status = null
                        binding.imvContract.setBackgroundResource(R.drawable.filter_inactive_contract_status)
                        txtOldestChild.text = ""
                    }

                }
                "Course" -> {
                    if (courseMap.isNotEmpty()) {
                        val names = courseMap.values.joinToString(", ")
                        val courseId = courseMap.keys.joinToString(",")
                        searchWorker.advanceFilter!!.special_course = courseId
                        txtOldestChild.text = names
                        binding.imvCourse.setBackgroundResource(R.drawable.filter_inactive_special_course)
                    } else {
                        courseId = ""
                        txtOldestChild.text = ""
                        searchWorker.advanceFilter!!.special_course = null
                        binding.imvCourse.setBackgroundResource(R.drawable.filter_active_special_course)
                    }
                }
                "Nationality" -> {
                    if (nationalityMap.isNotEmpty()) {
                        val names = nationalityMap.values.joinToString(", ")
                        val nationalityId = nationalityMap.keys.joinToString(",")
                        searchWorker.advanceFilter!!.nationality = nationalityId
                        txtOldestChild.text = names
                        binding.imvNationality.setBackgroundResource(R.drawable.filter_active_nationality)
                    } else {
                        nationalityId = ""
                        txtOldestChild.text = ""
                        searchWorker.advanceFilter!!.nationality = null
                        binding.imvNationality.setBackgroundResource(R.drawable.filter_inactive_nationality)
                    }
                }
                "Overseas" -> {
                    binding.txtOverseasValue.text = overseasList[lastOverseas].name
                    binding.imvOverseas.setBackgroundResource(R.drawable.filter_active_overseas_experience)
                    searchWorker.advanceFilter!!.overseas_experience = overseasId
                    binding.txtOverseasValue.setTextColor(
                        ContextCompat.getColor(this, if (overseasId != 0) R.color.black else R.color._979797)
                    )
                }
                "Marital" -> {
                    if (martialMap.isNotEmpty()) {
                        val names = martialMap.values.joinToString(", ")
                        maritalId = martialMap.keys.joinToString(",")
                        searchWorker.advanceFilter!!.marital_status = maritalId
                        txtOldestChild.text = names
                        binding.imvMarital.setBackgroundResource(R.drawable.filter_inactive_marital_status)
                    } else {
                        courseId = ""
                        txtOldestChild.text = ""
                        searchWorker.advanceFilter!!.marital_status = null
                        binding.imvMarital.setBackgroundResource(R.drawable.filter_active_marital_status)
                    }
                }
                "Education" -> {
                    searchWorker.advanceFilter!!.education = educationId
                    binding.txtEducationValue.setTextColor(
                        ContextCompat.getColor(this, if (educationId != 0) R.color.black else R.color._979797)
                    )
                    binding.imvEducation.setBackgroundResource(
                        if (educationId != 0) R.drawable.filter_active_minimum_education
                        else R.drawable.filter_inactive_minimum_education
                    )
                    binding.txtEducationValue.text = educationList[lastEducation].name
                }
                "Gender" -> {
                    searchWorker.advanceFilter!!.gender = genderId
                    binding.txtGenderValue.setTextColor(
                        ContextCompat.getColor(this, if (genderId != 0) R.color.black else R.color._979797)
                    )
                    binding.imvGender.setBackgroundResource(
                        if (genderId != 0) R.drawable.filter_active_gender
                        else R.drawable.filter_inactive_gender
                    )
                    binding.txtGenderValue.text = genderList[lastGender].name
                }
            }
            childAgeDialog.dismiss()
        }
    }
