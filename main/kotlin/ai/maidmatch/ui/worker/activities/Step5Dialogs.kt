package ai.maidmatch.ui.worker.activities

import ai.maidmatch.utils.setBackgroundRes

import ai.maidmatch.R
import ai.maidmatch.adapters.RecyclerViewAdapter
import ai.maidmatch.api.request.ProfileRequest
import ai.maidmatch.api.response.InternalStatus
import ai.maidmatch.base.BaseActivity
import ai.maidmatch.databinding.ActivityStep5Binding
import ai.maidmatch.interfaces.OnItemClickListener
import ai.maidmatch.models.BaseModel
import ai.maidmatch.models.LoginResponse
import ai.maidmatch.models.RolesResponse
import ai.maidmatch.`object`.Constants
import ai.maidmatch.`object`.FontManager
import ai.maidmatch.`object`.TAG
import ai.maidmatch.ui.worker.activities.Step3Activity.Companion.expCount
import ai.maidmatch.utils.Utils
import ai.maidmatch.utils.observeResource
import ai.maidmatch.viewmodel.ApiViewModel
import ai.maidmatch.viewmodel.UserViewModel
import android.content.Intent
import android.graphics.Color
import android.os.Bundle
import android.util.Log
import android.text.Editable
import android.text.TextWatcher
import android.view.View
import android.view.WindowManager
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import androidx.activity.OnBackPressedCallback
import androidx.core.content.ContextCompat
import androidx.core.content.res.ResourcesCompat
import androidx.core.graphics.drawable.toDrawable
import androidx.databinding.DataBindingUtil
import androidx.lifecycle.ViewModelProvider
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.shawnlin.numberpicker.NumberPicker

/** Generic picker dialog extracted from [Step5Activity] (AN-27). Verbatim internal extension. */
internal fun Step5Activity.step5Dialog(
        title: String,
        list: ArrayList<RolesResponse>,
        txtOldestChild: TextView
    ) {
        if (isDialogBuilderInitialized && alertDialog.isShowing) {
            alertDialog.dismiss()
        }
        val dialogChildView = inflateLocalizedView(this, R.layout.dialog_child_age)
        val dialogNumberPickerView = inflateLocalizedView(this, R.layout.dialog_number_picker)

        dialogBuilder =
            androidx.appcompat.app.AlertDialog.Builder(this, R.style.dialog_theme)
        dialogBuilder.setCancelable(true)
        if (openDialog == "DayOff" || openDialog == "InterviewDay" || openDialog == "Location") {
            dialogBuilder.setView(dialogChildView)
        } else {
            dialogBuilder.setView(dialogNumberPickerView)
        }
        alertDialog = dialogBuilder.create()
        alertDialog.window?.setBackgroundDrawable(Color.TRANSPARENT.toDrawable())
        alertDialog.window?.setDimAmount(0F)
        alertDialog.show()
        val lp = WindowManager.LayoutParams()
        lp.copyFrom(alertDialog.window?.attributes)
        lp.width = WindowManager.LayoutParams.MATCH_PARENT
        lp.height = WindowManager.LayoutParams.MATCH_PARENT
        alertDialog.window?.attributes = lp
        val imvCross = alertDialog.findViewById<ImageView>(R.id.imvCross) as ImageView
        val btnDone = alertDialog.findViewById<TextView>(R.id.btnDone) as TextView
        val btnLayout = alertDialog.findViewById<LinearLayout>(R.id.llBottomButton) as LinearLayout
        val btnNo = alertDialog.findViewById<TextView>(R.id.btnNo) as TextView
        if(openDialog == "DayOff"){
            btnDone.visibility = View.GONE
        }else{
            btnLayout.visibility = View.VISIBLE
        }
        val tvAlertTitle =
            alertDialog.findViewById<TextView>(R.id.tvAlertTitle) as TextView
        tvAlertTitle.text = title
        if (openDialog == "DayOff" || openDialog == "InterviewDay" || openDialog == "Location") {
            val recyclerView =
                alertDialog.findViewById<RecyclerView>(R.id.recyclerView) as RecyclerView
            linearLayoutManagerDialog = LinearLayoutManager(binding.root.context)
            recyclerView.layoutManager = linearLayoutManagerDialog
            adapterDialog = RecyclerViewAdapter(list, this, R.layout.item_dialog_list_card)
            recyclerView.adapter = adapterDialog
        } else {
            val numberPicker =
                alertDialog.findViewById<NumberPicker>(R.id.numberPicker) as NumberPicker
            numberPicker.minValue = 0
            numberPicker.maxValue = list.size - 1
            numberPicker.setSelectedTypeface(ResourcesCompat.getFont(this, R.font.mabry_pro))
            numberPicker.typeface = ResourcesCompat.getFont(this, R.font.mabry_pro)
            numberPicker.textColor = getColor(R.color._898989)
            numberPicker.selectedTextColor = getColor(R.color.black)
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

        }
        imvCross.setOnClickListener {
            alertDialog.dismiss()
        }
        btnNo.setOnClickListener {
            alertDialog.dismiss()
        }
        btnDone.setOnClickListener {
            when (openDialog) {
                "InterviewDay" -> {
                    if (interviewMap.isNotEmpty()) {
                        binding.txtErrorInterview.visibility = View.GONE
                        binding.txtErrorNext.visibility = View.GONE
                        var names = ""
                        interviewId = ""
                        for (value in interviewMap) {
                            names = names + value.value + ", "
                            interviewId = interviewId + value.key + ","
                        }
                        if (names.isNotEmpty()) {
                            names = names.dropLast(2)
                        }
                        if (interviewId.isNotEmpty()) {
                            interviewId = interviewId.substring(0, interviewId.length - 1)
                        }
                        txtOldestChild.text = names
                        binding.txtInterview.setBackgroundRes(R.drawable.drawable_border_primary_white_bg)
                    } else {
                        interviewId = ""
                        txtOldestChild.text = ""
                        binding.txtInterview.setBackgroundRes(R.drawable.editext_bg_default)
                    }
                }
                "Location" -> {
                    if (locationKeysMap.isNotEmpty()) {
                        binding.txtErrorLocation.visibility = View.GONE
                        binding.txtErrorNext.visibility = View.GONE
                        var names = ""
                        locationId = ""
                        for (value in locationKeysMap) {
                            names = names + value.value + ", "
                            locationId = locationId + value.key + ","
                        }
                        if (names.isNotEmpty()) {
                            names = names.dropLast(2)
                        }
                        if (locationId.isNotEmpty()) {
                            locationId = locationId.substring(0, locationId.length - 1)
                        }
                        txtOldestChild.text = names
                        binding.txtLocation.setBackgroundRes(R.drawable.drawable_border_primary_white_bg)
                    } else {
                        locationId = ""
                        txtOldestChild.text = ""
                        binding.txtLocation.setBackgroundRes(R.drawable.editext_bg_default)
                    }
                }
            }
            alertDialog.dismiss()

        }
    }


