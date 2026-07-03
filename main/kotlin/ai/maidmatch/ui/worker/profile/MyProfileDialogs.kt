package ai.maidmatch.ui.worker.profile

import ai.maidmatch.R
import ai.maidmatch.adapters.RecyclerViewAdapter
import ai.maidmatch.enums.Nationality
import ai.maidmatch.models.RolesResponse
import ai.maidmatch.`object`.Constants
import ai.maidmatch.`object`.TAG
import ai.maidmatch.utils.DateTimeUtils
import ai.maidmatch.utils.DateWheelPicker
import ai.maidmatch.utils.Utils
import android.graphics.Color
import android.util.Log
import android.view.View
import android.view.WindowManager
import android.widget.DatePicker
import android.widget.ImageButton
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.RelativeLayout
import android.widget.TextView
import androidx.appcompat.app.AlertDialog
import androidx.core.content.ContextCompat
import androidx.core.content.res.ResourcesCompat
import androidx.core.graphics.drawable.toDrawable
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.shawnlin.numberpicker.NumberPicker
import java.util.Calendar

/**
 * The value-picker dialogs used by [MyProfileFragment], extracted as extension functions to keep
 * the fragment focused on wiring. These rely on the fragment's `internal` state (request, binding,
 * the option lists, the dialog handles, etc.) and on its `OnItemClickListener` implementation.
 */

internal fun MyProfileFragment.childAgeDialog(
    list: ArrayList<RolesResponse>,
    txtOldestChild: TextView
) {
    dismissChildAgeDialogIfShowing()
    val dialogChildView = inflateLocalizedView(requireContext(), R.layout.dialog_child_age)
    val dialogNumberView = inflateLocalizedView(requireContext(), R.layout.dialog_number_picker)

    var selectedItem = 0
    childAgeDialogBuilder =
        AlertDialog.Builder(requireContext(), R.style.dialog_theme)
    childAgeDialogBuilder.setCancelable(true)

    if (openDialog == "Contract" || openDialog == "Nationality"|| openDialog == "Religion" || openDialog == "Language"
        || openDialog == "Education" || openDialog == "Course" || openDialog == "DayOff"
        || openDialog == "PreferredInterviewLocation"  || openDialog == "InterviewDay"
        || openDialog == "Gender" || openDialog == "OpenToWork"  || openDialog == "JobStatus" || openDialog == "Marital") {
        childAgeDialogBuilder.setView(dialogChildView)
    } else {
        childAgeDialogBuilder.setView(dialogNumberView)
    }
    childAgeDialog = childAgeDialogBuilder.create()
    childAgeDialog.window?.setBackgroundDrawable(Color.TRANSPARENT.toDrawable())
    childAgeDialog.window?.setDimAmount(0F)
    childAgeDialog.setCanceledOnTouchOutside(true)
    childAgeDialog.show()
    val lp = WindowManager.LayoutParams()
    lp.copyFrom(childAgeDialog.window?.attributes)
    lp.width = WindowManager.LayoutParams.MATCH_PARENT
    lp.height = WindowManager.LayoutParams.MATCH_PARENT
    childAgeDialog.window?.attributes = lp
    val relativeLayout = childAgeDialog.findViewById<RelativeLayout>(R.id.relativeLayout) as RelativeLayout
    val imvCross = childAgeDialog.findViewById<ImageView>(R.id.imvCross) as ImageView
    val btnDone = childAgeDialog.findViewById<TextView>(R.id.btnDone) as TextView
    val btnNo = childAgeDialog.findViewById<TextView>(R.id.btnNo) as TextView
    if (openDialog == "Contract" || openDialog == "Nationality" || openDialog == "Religion" || openDialog == "Language" ||
        openDialog == "Education" || openDialog == "Course" || openDialog == "PreferredInterviewLocation" ||
        openDialog == "DayOff" || openDialog == "InterviewDay" || openDialog == "Gender"|| openDialog == "OpenToWork" || openDialog == "JobStatus"  || openDialog == "Marital") {
        val llBottomButton = childAgeDialog.findViewById<LinearLayout>(R.id.llBottomButton) as LinearLayout

        if (openDialog == "Contract" || openDialog == "Nationality" || openDialog == "Religion" || openDialog == "Education" || openDialog == "DayOff"
            || openDialog == "Gender"  || openDialog == "JobStatus" || openDialog == "Marital") {
            llBottomButton.visibility = View.GONE
        } else {
            llBottomButton.visibility = View.VISIBLE
        }
        val recyclerView = childAgeDialog.findViewById<RecyclerView>(R.id.recyclerView) as RecyclerView
        linearLayoutManagerDialog = LinearLayoutManager(binding.root.context)
        recyclerView.layoutManager = linearLayoutManagerDialog
        adapterDialog =
            RecyclerViewAdapter(list, this, R.layout.item_dialog_list_card)
        recyclerView.adapter = adapterDialog
    }
    else {
        val numberPicker =
            childAgeDialog.findViewById<NumberPicker>(R.id.numberPicker) as NumberPicker
        numberPicker.minValue = 0
        numberPicker.maxValue = list.size - 1
        numberPicker.value = 0
        numberPicker.setSelectedTypeface(ResourcesCompat.getFont(requireContext(), R.font.mabry_pro))
        numberPicker.typeface = ResourcesCompat.getFont(requireContext(), R.font.mabry_pro)
        numberPicker.textColor = activity?.getColor(R.color._898989)!!
        numberPicker.selectedTextColor = activity?.getColor(R.color.black)!!
        when (openDialog) {
            "Height" -> {
                numberPicker.value = lastHeight
                selectedItem = lastHeight
            }
            "ChildAge" -> {
                numberPicker.value = lastChildAge
                selectedItem = lastChildAge
            }
            "DomesticExperienceCount" -> {
                numberPicker.value = lastExperience
                selectedItem = lastExperience
            }
        }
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
        numberPicker.setOnValueChangedListener { _, _, newVal ->
            selectedItem = newVal
        }

    }
    val tvAlertTitle = childAgeDialog.findViewById<TextView>(R.id.tvAlertTitle) as TextView
    tvAlertTitle.text = ""
    relativeLayout.setOnClickListener{
        childAgeDialog.dismiss()
    }
    imvCross.setOnClickListener {
        childAgeDialog.dismiss()
    }
    btnNo.setOnClickListener {
        childAgeDialog.dismiss()
    }
    btnDone.setOnClickListener {
        when (openDialog) {
            "OpenToWork" -> {
                if (selectedLocationIds.isNotEmpty()) {
                    binding.txtPassportDateValue.text = selectedLocationNames.joinToString(", ")
                    request.open_to_working_in = Utils.getIdsString( selectedLocationIds)
                    childAgeDialog.dismiss()
                    openDialog = ""
                }
            }
            "ChildAge"-> {
                lastChildAge = selectedItem
                Log.e("ChildAge", "Invalid index: $lastChildAge")
                if (lastChildAge in childAgeList.indices) {
                    childAgeId = childAgeList[lastChildAge].id
                    request.oldest_child_age = childAgeId
                    binding.viewErrorOldestChild.visibility = View.GONE
                    txtOldestChild.text = childAgeList[lastChildAge].name
                    binding.txtOldestChild.setTextColor(ContextCompat.getColor(requireContext(), R.color._898989))
                } else {
                    // Optionally show error or log it
                    Log.e("ChildAge", "Invalid index: $lastChildAge")
                }                }
            "DomesticExperienceCount" -> {
                lastExperience = selectedItem
                experienceId = domesticExperienceCountList[lastExperience].id
                request.work_experience = experienceId
                binding.viewErrorYearExp.visibility = View.GONE
                txtOldestChild.text = domesticExperienceCountList[lastExperience].name
            }
            "Height" -> {
                lastHeight = selectedItem
                heightId = heightList[lastHeight].id
                request.height = heightId
                binding.viewErrorHeight.visibility = View.GONE
                txtOldestChild.text = heightList[lastHeight].name
            }
            "Language" -> {
                if (languageMap.isNotEmpty()) {
                    binding.viewErrorLanguage.visibility = View.GONE
                    var names = ""
                    languageId = ""

                    for (value in languageMap) {
                        names = names + value.value + ", "
                        languageId = languageId + value.key + ","
                    }
                    if (names.isNotEmpty()) {
                        names = names.dropLast(2)
                    }
                    if (languageId.isNotEmpty()) {
                        languageId = languageId.substring(0, languageId.length - 1)
                    }

                    request.language = languageId

                    txtOldestChild.text = names
                } else {
                    languageId = ""
                    txtOldestChild.text = ""
                    binding.viewErrorLanguage.visibility = View.VISIBLE
                }
            }
            "Course" -> {
                if (courseMap.isNotEmpty()) {
                    binding.viewErrorSpecialCourse.visibility = View.GONE
                    var names = ""
                    courseId=""
                    for (value in courseMap) {
                        names = names + value.value + ", "
                        courseId = courseId + value.key + ","
                    }
                    if (names.isNotEmpty()) {
                        names = names.dropLast(2)
                    }
                    if (courseId.isNotEmpty()) {
                        courseId = courseId.substring(0, courseId.length - 1)
                    }

                        request.special_course = courseId


                    txtOldestChild.text = names
                } else {
                    courseId = ""
                    txtOldestChild.text = getString(R.string.none)
                    request.special_course = getString(R.string.none)
                    binding.viewErrorSpecialCourse.visibility = View.VISIBLE
                }
            }
            "Education" -> {
                if (lastEducation != -1) {
                    educationId = educationList[lastEducation].id
                    binding.viewErrorEducation.visibility = View.GONE
                    txtOldestChild.text = educationList[lastEducation].name
                }
            }
            "PreferredInterviewLocation" -> {
                if (prefInterviewLocationMap.isNotEmpty()) {
                    binding.viewErrorPrefInterviewLocation.visibility = View.GONE
                    var names = ""
                    prefInterviewLocation = ""
                    for (value in prefInterviewLocationMap) {
                        names = names + value.value + ", "
                        prefInterviewLocation = prefInterviewLocation + value.key + ","
                    }
                    if (names.isNotEmpty()) {
                        names = names.dropLast(2)
                    }
                    if (prefInterviewLocation.isNotEmpty()) {
                        prefInterviewLocation = prefInterviewLocation.substring(0, prefInterviewLocation.length - 1)
                        request.preferred_interview_locations = prefInterviewLocation
                    }
                    txtOldestChild.text = names
                } else {
                    prefInterviewLocation = ""
                    txtOldestChild.text = ""
                }
            }
            "InterviewDay" -> {
                if (interviewMap.isNotEmpty()) {
                    binding.viewErrorInterviewOn.visibility = View.GONE
                    var names = ""
                    interviewID = ""
                    for (value in interviewMap) {
                        names = names + value.value + ", "
                        interviewID = interviewID + value.key + ","
                    }
                    if (names.isNotEmpty()) {
                        names = names.dropLast(2)
                    }
                    if (interviewID.isNotEmpty()) {
                        interviewID = interviewID.substring(0, interviewID.length - 1)
                        request.interview_day = interviewID
                    }
                    txtOldestChild.text = names
                } else {
                    interviewID = ""
                    txtOldestChild.text = ""
                }
            }
        }
        childAgeDialog.dismiss()
    }
}


internal fun MyProfileFragment.openTypeSelection(
    list: ArrayList<RolesResponse>,
    txtOldestChild: TextView
) {
    dismissSelectTypeDialogIfShowing()
    val dialogView = inflateLocalizedView(requireContext(), R.layout.dialog_type_select)

    selectTypeDialogBuilder =
        AlertDialog.Builder(requireContext(), R.style.dialog_theme)
    selectTypeDialogBuilder.setCancelable(true)
    selectTypeDialogBuilder.setView(dialogView)
    selectTypeDialog = selectTypeDialogBuilder.create()
    selectTypeDialog.window?.setBackgroundDrawable(Color.TRANSPARENT.toDrawable())
    selectTypeDialog.window?.setDimAmount(0F)
    selectTypeDialog.show()
    val lp = WindowManager.LayoutParams()
    lp.copyFrom(selectTypeDialog.window?.attributes)
    lp.width = WindowManager.LayoutParams.MATCH_PARENT
    lp.height = WindowManager.LayoutParams.MATCH_PARENT
    selectTypeDialog.window?.attributes = lp
    val imvCross = selectTypeDialog.findViewById<ImageView>(R.id.imvCross) as ImageView
    val txtLeft = selectTypeDialog.findViewById<TextView>(R.id.txtLeft) as TextView
    val txtRight = selectTypeDialog.findViewById<TextView>(R.id.txtRight) as TextView
    val relativeLayout = selectTypeDialog.findViewById<RelativeLayout>(R.id.relativeLayout) as RelativeLayout
    val tvAlertTitle =
        selectTypeDialog.findViewById<TextView>(R.id.tvAlertTitle) as TextView
    tvAlertTitle.text = ""
    txtLeft.text = list[0].name
    txtRight.text = list[1].name
    if (list[0].isSelect) {
        selectRole(0, txtLeft, txtRight)
    } else {
        selectRole(1, txtLeft, txtRight)
    }
    relativeLayout.setOnClickListener{
        selectTypeDialog.dismiss()
    }
    imvCross.setOnClickListener{
        selectTypeDialog.dismiss()
    }
    txtLeft.setOnClickListener {
        when (openDialog) {
            "Role" -> {
                request.role = list[0].id
                binding.viewErrorRole.visibility = View.GONE

                binding.txtMySkills.visibility = View.VISIBLE
                binding.txtMySkillsValue.visibility = View.VISIBLE
                binding.imvExpendSkill.visibility = View.VISIBLE
                binding.txtNewBornBaby.visibility = View.VISIBLE
                binding.txtNewBornBabyValue.visibility = View.VISIBLE
                binding.imvExpendNewBorn.visibility = View.VISIBLE
                binding.newBornDash.visibility = View.VISIBLE
                binding.txtDisability.visibility = View.VISIBLE
                binding.txtDisabilityValue.visibility = View.VISIBLE
                binding.imvExpendDisablity.visibility = View.VISIBLE
                binding.disabilityDash.visibility = View.VISIBLE
                if (isCooking) {
                    binding.txtCooking.visibility = View.VISIBLE
                    binding.txtCookingValue.visibility = View.VISIBLE
                    binding.imvExpendCooking.visibility = View.VISIBLE
                    binding.cookingDash.visibility = View.VISIBLE
                }
            }
            "Reference" -> {
                request.reference_letter = list[0].id
                binding.viewErrorReference.visibility = View.GONE
            }
        }

        if(openDialog!="Profile Status") {
            txtOldestChild.text = list[0].name
        }

        selectTypeDialog.dismiss()
    }
    txtRight.setOnClickListener{
        when (openDialog) {
            "Role" -> {
                request.role = list[1].id
                binding.viewErrorRole.visibility = View.GONE

                request.skills = arrayListOf()
                request.skills!!.add(13)
                binding.txtMySkillsValue.text =getString(R.string.driving)
                binding.txtNewBornBaby.visibility = View.GONE
                binding.txtNewBornBabyValue.visibility = View.GONE
                binding.imvExpendNewBorn.visibility = View.GONE
                binding.newBornDash.visibility = View.GONE
                binding.txtDisability.visibility = View.GONE
                binding.txtDisabilityValue.visibility = View.GONE
                binding.imvExpendDisablity.visibility = View.GONE
                binding.disabilityDash.visibility = View.GONE
                binding.txtCooking.visibility = View.GONE
                binding.viewErrorCooking.visibility = View.GONE
                binding.txtCookingValue.visibility = View.GONE
                binding.imvExpendCooking.visibility = View.GONE
                binding.cookingDash.visibility = View.GONE

            }
            "Reference" -> {
                request.reference_letter = list[1].id
                binding.viewErrorReference.visibility = View.GONE
            }
        }

        if(openDialog!="Profile Status") {
            txtOldestChild.text = list[1].name
        }

        selectTypeDialog.dismiss()

    }
}

internal fun ArrayList<RolesResponse>.findNameById(id: Int?): String {
    if (id == null) return firstOrNull()?.name ?: ""
    return firstOrNull { it.id == id }?.name ?: firstOrNull()?.name ?: ""
}

internal fun MyProfileFragment.openDatePickerDialog(txtDobValue: TextView, txtViewTitle: TextView) {
    // AN UI consistency: iPhone-style day/month/year wheel (DateWheelPicker). Range + prefill + display
    // depend on which field is being edited (DOB / earliest-start / visa-expiry); rules preserved.
    val minCal = Calendar.getInstance()
    val maxCal = Calendar.getInstance()
    when (openDialog) {
        "Earliest_Start_Date" -> maxCal.add(Calendar.YEAR, 2)        // today .. +2 years
        "Dob" -> {                                                   // floor 80y back; max = min-age date
            val ageOffset = when (Nationality.fromId(response.nationality?.id ?: 0)) {
                Nationality.Filipino -> -24
                Nationality.Indonesian -> -21
                Nationality.Thai, Nationality.Bangladeshi -> -18
                else -> 0
            }
            maxCal.add(Calendar.YEAR, ageOffset)
            minCal.add(Calendar.YEAR, -80)
        }
        else -> maxCal.add(Calendar.YEAR, 15)                       // Visa Expiry Date: today .. +15y
    }

    val existingApi = when (openDialog) {
        "Dob" -> request.date_of_birth
        "Earliest_Start_Date" -> request.earliest_can_start_date
        else -> null
    }
    val prefill = existingApi?.takeIf { it.isNotEmpty() && it != "null" && it.contains("-") }
        ?.let { DateTimeUtils.getDateFromUTCString(it, Constants.DATE_FORMAT_yyyy_mm_dd, Constants.DATE_FORMAT_dd_MM_yyyy) }

    DateWheelPicker(requireActivity(), prefill, minCal, maxCal) { display, api ->
        dobValue = api
        // DOB shows dd/MM/yyyy; the other fields show "dd MMMM yyyy" as before.
        txtDobValue.text = if (openDialog == "Dob") display
        else DateTimeUtils.getDateFromUTCString(api, Constants.DATE_FORMAT_yyyy_mm_dd, Constants.DATE_FORMAT_dd_MMMM_yyyy)

        when (openDialog) {
            "Dob" -> {
                request.date_of_birth = api
                binding.viewErrorDob.visibility = View.GONE
            }
            "Earliest_Start_Date" -> {
                request.earliest_can_start_date = api
                binding.viewErrorPassportDate.visibility = View.GONE
                binding.txtPassportDate.setTextColor(ContextCompat.getColor(requireContext(), R.color._898989))
                txtViewTitle.setTextColor(ContextCompat.getColor(requireContext(), R.color._898989))
            }
        }
    }.show()
}


internal fun MyProfileFragment.openStepIncrease(
    type: String,
    count: Int,
    txtOldestChild: TextView
) {
    dismissStepIncreaseDialogIfShowing()
    val dialogView = inflateLocalizedView(requireContext(), R.layout.dialog_type_step)

    stepIncreaseDialogBuilder =
        AlertDialog.Builder(requireContext(), R.style.dialog_theme)
    stepIncreaseDialogBuilder.setCancelable(true)
    stepIncreaseDialogBuilder.setView(dialogView)
    stepIncreaseDialog = stepIncreaseDialogBuilder.create()
    stepIncreaseDialog.window?.setBackgroundDrawable(Color.TRANSPARENT.toDrawable())
    stepIncreaseDialog.window?.setDimAmount(0F)
    stepIncreaseDialog.show()
    val lp = WindowManager.LayoutParams()
    lp.copyFrom(stepIncreaseDialog.window?.attributes)
    lp.width = WindowManager.LayoutParams.MATCH_PARENT
    lp.height = WindowManager.LayoutParams.MATCH_PARENT
    stepIncreaseDialog.window?.attributes = lp
    val imvCross = stepIncreaseDialog.findViewById<ImageView>(R.id.imvCross) as ImageView
    val btnNo = stepIncreaseDialog.findViewById<TextView>(R.id.btnNo) as TextView
    val relativeLayout = stepIncreaseDialog.findViewById<RelativeLayout>(R.id.relativeLayout) as RelativeLayout
    val btnDone = stepIncreaseDialog.findViewById<TextView>(R.id.btnDone) as TextView
    val txtBroCount = stepIncreaseDialog.findViewById<TextView>(R.id.txtBroCount) as TextView
    val txtType = stepIncreaseDialog.findViewById<TextView>(R.id.txtType) as TextView
    val btnMin = stepIncreaseDialog.findViewById<ImageButton>(R.id.btnMin) as ImageButton
    val btnPlus = stepIncreaseDialog.findViewById<ImageButton>(R.id.btnPlus) as ImageButton
    txtType.text = type
    txtBroCount.text = count.toString()
    val tvAlertTitle =
        stepIncreaseDialog.findViewById<TextView>(R.id.tvAlertTitle) as TextView
    tvAlertTitle.text = ""
    relativeLayout.setOnClickListener{
        stepIncreaseDialog.dismiss()
    }
    imvCross.setOnClickListener {
        stepIncreaseDialog.dismiss()

    }
    btnNo.setOnClickListener {
        stepIncreaseDialog.dismiss()

    }
    btnMin.setOnClickListener{
        val current = txtBroCount.text.toString().toInt()
        if (current != 0) {
            val countMin = current - 1
            txtBroCount.text = "$countMin"
            // Decide visibility from the NEW count: dropping to 0 must hide the oldest-child
            // row (and clear the stale age), not re-show it.
            if (countMin == 0) {
                request.oldest_child_age = 0
                binding.txtOldestChildValue.text = ""
                setChildAgeView(false)
            } else {
                setChildAgeView(true)
            }
        }
    }
    btnPlus.setOnClickListener {
        val broCount = txtBroCount.text.toString().toInt()
        if (broCount != 15) {
            val countMax = broCount + 1
            txtBroCount.text = countMax.toString()
            setChildAgeView(true)
        }
    }
    btnDone.setOnClickListener {
        if (openDialog == "Family") {
            request.siblings_count = txtBroCount.text.toString().toInt()
        } else if (openDialog == "Children") {
            request.children_count = txtBroCount.text.toString().toInt()
            if (request.children_count == 0) {
                request.oldest_child_age = 0
                request.children_count = 0
                binding.txtOldestChildValue.text = ""
            }
        }
        txtOldestChild.text = txtBroCount.text.toString()
        if (request.children_count == 0) {
            setChildAgeView(false)
        } else {
            setChildAgeView(true)
        }
        stepIncreaseDialog.dismiss()

    }
}

internal fun MyProfileFragment.open3OptionDialog(
    count: Int,
    txtOldestChild: TextView
) {
    dismissThreeOptionDialogIfShowing()
    val dialogView = inflateLocalizedView(requireContext(), R.layout.dialog_three_option)

    stepIncreaseDialogBuilder =
        AlertDialog.Builder(requireContext(), R.style.dialog_theme)
    stepIncreaseDialogBuilder.setCancelable(true)
    stepIncreaseDialogBuilder.setView(dialogView)
    threeOptionDialog = stepIncreaseDialogBuilder.create()
    threeOptionDialog.window?.setBackgroundDrawable(Color.TRANSPARENT.toDrawable())
    threeOptionDialog.window?.setDimAmount(0F)
    threeOptionDialog.show()
    val lp = WindowManager.LayoutParams()
    lp.copyFrom(threeOptionDialog.window?.attributes)
    lp.width = WindowManager.LayoutParams.MATCH_PARENT
    lp.height = WindowManager.LayoutParams.MATCH_PARENT
    threeOptionDialog.window?.attributes = lp
    val relativeLayout = threeOptionDialog.findViewById<RelativeLayout>(R.id.relativeLayout) as RelativeLayout

    val imvCross = threeOptionDialog.findViewById<ImageView>(R.id.imvCross) as ImageView
    val txtNewbornConsider = threeOptionDialog.findViewById<TextView>(R.id.txtNewbornConsider) as TextView
    val txtNewbornNo = threeOptionDialog.findViewById<TextView>(R.id.txtNewbornNo) as TextView
    val txtNewbornYes = threeOptionDialog.findViewById<TextView>(R.id.txtNewbornYes) as TextView
    val tvAlertTitle = threeOptionDialog.findViewById<TextView>(R.id.tvAlertTitle) as TextView
    val btnConfirm = threeOptionDialog.findViewById<TextView>(R.id.btnDone) as TextView
    tvAlertTitle.text = ""
    btnConfirm.visibility = View.GONE
    selectYesNoConsider(count, txtNewbornYes, txtNewbornNo, txtNewbornConsider)
    imvCross.setOnClickListener{
        threeOptionDialog.dismiss()
    }
    relativeLayout.setOnClickListener {
        threeOptionDialog.dismiss()
    }
    txtNewbornYes.setOnClickListener{
        when (openDialog) {
            "New Born" -> {
                request.care_newborn = 1
                binding.viewErrorNewBorn.visibility = View.GONE
            }
            "Provide Elderly Care" -> {
                request.care_elderly = 1
                binding.viewErrorElderlyCare.visibility = View.GONE
            }
            "Disablity" -> {
                request.care_disability = 1
                binding.viewErrorDisablity.visibility = View.GONE
            }
            "Share Room" -> {
                request.share_room = 1
                binding.viewErrorRoom.visibility = View.GONE
            }
            "Share Work" -> {
                request.share_work = 1
                binding.viewErrorHelper.visibility = View.GONE
            }
        }
        txtOldestChild.text = resources.getString(R.string.yes)
        threeOptionDialog.dismiss()
    }
    txtNewbornNo.setOnClickListener{
        when (openDialog) {
            "New Born" -> {
                request.care_newborn = 0
                binding.viewErrorNewBorn.visibility = View.GONE
            }
            "Provide Elderly Care" -> {
                request.care_elderly = 0
                binding.viewErrorElderlyCare.visibility = View.GONE
            }
            "Disablity" -> {
                request.care_disability = 0
                binding.viewErrorDisablity.visibility = View.GONE
            }
            "Share Room" -> {
                request.share_room = 0
                binding.viewErrorRoom.visibility = View.GONE
            }
            "Share Work" -> {
                request.share_work = 0
                binding.viewErrorHelper.visibility = View.GONE
            }
        }
        txtOldestChild.text = resources.getString(R.string.no)
        threeOptionDialog.dismiss()
    }
    txtNewbornConsider.setOnClickListener{
        when (openDialog) {
            "New Born" -> {
                request.care_newborn = 2
                binding.viewErrorNewBorn.visibility = View.GONE
            }
            "Provide Elderly Care" -> {
                request.care_elderly = 2
                binding.viewErrorElderlyCare.visibility = View.GONE
            }
            "Disablity" -> {
                request.care_disability = 2
                binding.viewErrorDisablity.visibility = View.GONE
            }
            "Share Room" -> {
                request.share_room = 2
                binding.viewErrorRoom.visibility = View.GONE
            }
            "Share Work" -> {
                request.share_work = 2
                binding.viewErrorHelper.visibility = View.GONE
            }
        }
        txtOldestChild.text = resources.getString(R.string.consider)
        threeOptionDialog.dismiss()
    }
}

internal fun MyProfileFragment.selectYesNoConsider(
    status: Int,
    txtNewbornYes: TextView,
    txtNewbornNo: TextView,
    txtNewbornConsider: TextView
) {
    when (status) {
        1 -> {
            txtNewbornYes.setTextColor(ContextCompat.getColor(requireContext(), R.color.black))
            txtNewbornNo.setTextColor(ContextCompat.getColor(requireContext(), R.color._898989))
            txtNewbornConsider.setTextColor(
                ContextCompat.getColor(
                    requireContext(),
                    R.color._898989
                )
            )
            txtNewbornYes.setBackgroundResource(R.drawable.drawable_bg_primary_round_20dp)
            txtNewbornNo.setBackgroundResource(0)
            txtNewbornConsider.setBackgroundResource(0)
        }
        0 -> {
            txtNewbornNo.setTextColor(ContextCompat.getColor(requireContext(), R.color.black))
            txtNewbornYes.setTextColor(ContextCompat.getColor(requireContext(), R.color._898989))
            txtNewbornConsider.setTextColor(
                ContextCompat.getColor(
                    requireContext(),
                    R.color._898989
                )
            )
            txtNewbornNo.setBackgroundResource(R.drawable.drawable_bg_primary_round_20dp)
            txtNewbornYes.setBackgroundResource(0)
            txtNewbornConsider.setBackgroundResource(0)
        }
        2 -> {
            txtNewbornConsider.setTextColor(ContextCompat.getColor(requireContext(), R.color.black))
            txtNewbornNo.setTextColor(ContextCompat.getColor(requireContext(), R.color._898989))
            txtNewbornYes.setTextColor(ContextCompat.getColor(requireContext(), R.color._898989))
            txtNewbornConsider.setBackgroundResource(R.drawable.drawable_bg_primary_round_20dp)
            txtNewbornNo.setBackgroundResource(0)
            txtNewbornYes.setBackgroundResource(0)
        }
    }
}
