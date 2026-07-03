package ai.maidmatch.ui.worker.activities

import ai.maidmatch.utils.setBackgroundRes
 
 
import ai.maidmatch.R
import ai.maidmatch.adapters.RecyclerViewAdapter
import ai.maidmatch.api.request.ProfileRequest
import ai.maidmatch.api.request.RequestBuilder
import ai.maidmatch.base.BaseActivity
import ai.maidmatch.databinding.ActivityStep1Binding
import ai.maidmatch.enums.Nationality
import ai.maidmatch.interfaces.OnItemClickListener
import ai.maidmatch.models.BaseModel
import ai.maidmatch.models.ExperienceItem
import ai.maidmatch.models.LoginResponse
import ai.maidmatch.models.RolesResponse
import ai.maidmatch.models.WorkerItem
import ai.maidmatch.`object`.Constants
import ai.maidmatch.`object`.FontManager
import ai.maidmatch.`object`.IntentSerializationHelper.serializedExtra
import ai.maidmatch.`object`.IntentSerializationHelper.withSerialized
import ai.maidmatch.ui.worker.ContractEndDateActivity
import ai.maidmatch.ui.worker.activities.AddNewExperienceActivity.Companion.isAddNewExp
import ai.maidmatch.utils.DateTimeUtils
import ai.maidmatch.utils.DateWheelPicker
import ai.maidmatch.utils.DutySelectionState
import ai.maidmatch.utils.Utils
import ai.maidmatch.utils.observeResource
import ai.maidmatch.viewmodel.ApiViewModel
import ai.maidmatch.viewmodel.UserViewModel
import android.content.Intent
import android.graphics.Color
import android.os.Bundle
import android.view.View
import android.view.WindowManager
import android.widget.DatePicker
import android.widget.ImageView
import android.widget.RelativeLayout
import android.widget.TextView
import androidx.activity.OnBackPressedCallback
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AlertDialog
import androidx.core.content.ContextCompat
import androidx.core.graphics.drawable.toDrawable
import androidx.databinding.DataBindingUtil
import androidx.lifecycle.ViewModelProvider
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import java.util.Calendar

/** Date pickers + child-age dialog extracted from [Step1Activity] (AN-27). Verbatim internal extensions. */
internal fun Step1Activity.openDatePickerDialog(txtDateValue: TextView, txtDateError:TextView) {
        // AN UI consistency: iPhone-style day/month/year wheel (DateWheelPicker). DOB rule unchanged —
        // the latest allowed birth date enforces the minimum age per nationality; floor 80 years back.
        val ageOffset = when (Nationality.fromId(nationalityId)) {
            Nationality.Filipino -> -24
            Nationality.Indonesian -> -21
            Nationality.Thai, Nationality.Bangladeshi -> -18
            else -> 0
        }
        val maxCal = Calendar.getInstance().apply { add(Calendar.YEAR, ageOffset) }
        val minCal = Calendar.getInstance().apply { add(Calendar.YEAR, -80) }
        val prefill = txtDateValue.text?.toString()?.takeIf { it.isNotEmpty() && it != "null" }

        DateWheelPicker(this, prefill, minCal, maxCal) { display, api ->
            txtDateValue.text = display
            dobValue = api
            txtDateError.visibility = View.GONE
            txtDateValue.setBackgroundRes(R.drawable.drawable_border_primary_white_bg)
            putIntDataInPreferences(Constants.PREFERENCE_KEY_NATIONALITY, nationalityId)
        }.show()
    }

internal fun Step1Activity.openDatePickerEarliestStartDateDialog(
        txtDateValue: TextView,
        txtDateError: TextView
    ) {
        // AN UI consistency: iPhone-style day/month/year wheel (DateWheelPicker). Earliest-start rule
        // unchanged — selectable from today up to 2 years ahead.
        val minCal = Calendar.getInstance()
        val maxCal = Calendar.getInstance().apply { add(Calendar.YEAR, 2) }
        val prefill = txtDateValue.text?.toString()?.takeIf { it.isNotEmpty() && it != "null" }

        DateWheelPicker(this, prefill, minCal, maxCal) { display, api ->
            txtDateValue.text = display
            earliestStartDate = api
            txtDateError.visibility = View.GONE
            txtDateValue.setBackgroundRes(R.drawable.drawable_border_primary_white_bg)
            putIntDataInPreferences(Constants.PREFERENCE_KEY_NATIONALITY, nationalityId)
        }.show()
    }

internal fun Step1Activity.childAgeDialog(
        title: String,
        list: java.util.ArrayList<RolesResponse>
    ) {
        if (isChildAgeDialogBuilderInitialized && childAgeDialog.isShowing) {
            childAgeDialog.dismiss()
        }
        childAgeDialogBuilder =
            AlertDialog.Builder(this, R.style.dialog_theme)
        childAgeDialogBuilder.setCancelable(true)

        childAgeDialogBuilder.setView(R.layout.dialog_child_age)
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
        val imvCross = childAgeDialog.findViewById<ImageView>(R.id.imvCross) as ImageView
        val btnDone = childAgeDialog.findViewById<TextView>(R.id.btnDone) as TextView
        val btnNo = childAgeDialog.findViewById<TextView>(R.id.btnNo) as TextView

        btnNo.visibility = View.GONE
        btnDone.visibility = View.GONE
        val tvAlertTitle =
            childAgeDialog.findViewById<TextView>(R.id.tvAlertTitle) as TextView
        tvAlertTitle.text = title
        val recyclerView =
            childAgeDialog.findViewById<RecyclerView>(R.id.recyclerView) as RecyclerView
        linearLayoutManagerDialog = LinearLayoutManager(binding.root.context)
        recyclerView.layoutManager = linearLayoutManagerDialog
        adapterDialog = RecyclerViewAdapter(list, this, R.layout.item_dialog_list_card)
        recyclerView.adapter = adapterDialog

        val relativeLayout = childAgeDialog.findViewById<RelativeLayout>(R.id.relativeLayout) as RelativeLayout
        relativeLayout.setOnClickListener {
            childAgeDialog.dismiss()
        }
        imvCross.setOnClickListener {
            childAgeDialog.dismiss()
        }
        btnNo.setOnClickListener {
            childAgeDialog.dismiss()
        }
    }
