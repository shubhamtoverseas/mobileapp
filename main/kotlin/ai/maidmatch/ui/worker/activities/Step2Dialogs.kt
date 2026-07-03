package ai.maidmatch.ui.worker.activities

import ai.maidmatch.utils.setBackgroundRes

import ai.maidmatch.R
import ai.maidmatch.adapters.RecyclerViewAdapter
import ai.maidmatch.api.request.ProfileRequest
import ai.maidmatch.api.response.InternalStatus
import ai.maidmatch.base.BaseActivity
import ai.maidmatch.databinding.ActivityStep2Binding
import ai.maidmatch.interfaces.OnItemClickListener
import ai.maidmatch.models.BaseModel
import ai.maidmatch.models.LoginResponse
import ai.maidmatch.models.RolesResponse
import ai.maidmatch.`object`.Constants
import ai.maidmatch.`object`.FontManager
import ai.maidmatch.`object`.IntentSerializationHelper.withSerialized
import ai.maidmatch.utils.Utils
import ai.maidmatch.utils.observeResource
import ai.maidmatch.viewmodel.ApiViewModel
import ai.maidmatch.viewmodel.UserViewModel
import android.content.Intent
import android.graphics.Color
import android.os.Bundle
import android.text.Editable
import android.text.TextWatcher
import android.view.View
import android.view.WindowManager
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.RelativeLayout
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

/** Child-age picker dialog extracted from [Step2Activity] (AN-27). Verbatim internal extension. */
internal fun Step2Activity.childAgeDialog(
        title: String,
        list: ArrayList<RolesResponse>,
        textView: TextView
    ) {
        if (isChildAgeDialogBuilderInitialized && childAgeDialog.isShowing) {
            childAgeDialog.dismiss()
        }
        val dialogView = inflateLocalizedView(this, R.layout.dialog_child_age)

        var selectedItem = 0
        childAgeDialogBuilder =
            androidx.appcompat.app.AlertDialog.Builder(this, R.style.dialog_theme)
        childAgeDialogBuilder.setCancelable(true)

        if (openDialog == "Religion" || openDialog == "Language" || openDialog == "Education" || openDialog == "Course" || openDialog == "MaritalStatus"
        ) {
            childAgeDialogBuilder.setView(dialogView)
        } else {
            childAgeDialogBuilder.setView(R.layout.dialog_number_picker)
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
        val imvCross = childAgeDialog.findViewById<ImageView>(R.id.imvCross) as ImageView
        val relativeLayout = childAgeDialog.findViewById<RelativeLayout>(R.id.relativeLayout) as RelativeLayout

        val btnDone = childAgeDialog.findViewById<TextView>(R.id.btnDone) as TextView
        val btnNo = childAgeDialog.findViewById<TextView>(R.id.btnNo) as TextView

        if(openDialog == "DayOff" || openDialog == "MaritalStatus" || openDialog == "Religion" || openDialog == "Education"){
            btnDone.visibility= View.GONE
        }else  if (openDialog == "Course"  || openDialog == "Language" ) {
            val btnLayout = childAgeDialog.findViewById<LinearLayout>(R.id.llBottomButton) as LinearLayout
            btnLayout.visibility = View.VISIBLE
        }
        val tvAlertTitle = childAgeDialog.findViewById<TextView>(R.id.tvAlertTitle) as TextView
        tvAlertTitle.text = title
        if (openDialog == "Religion" || openDialog == "Language" || openDialog == "Education" || openDialog == "Course" || openDialog == "MaritalStatus") {
            val recyclerView = childAgeDialog.findViewById<RecyclerView>(R.id.recyclerView) as RecyclerView
            linearLayoutManagerDialog = LinearLayoutManager(binding.root.context)
            recyclerView.layoutManager = linearLayoutManagerDialog
            adapterDialog = RecyclerViewAdapter(list, this, R.layout.item_dialog_list_card)
            recyclerView.adapter = adapterDialog
        } else {
            val numberPicker = childAgeDialog.findViewById<NumberPicker>(R.id.numberPicker) as NumberPicker
            numberPicker.minValue = 0
            numberPicker.maxValue = list.size - 1
            numberPicker.setSelectedTypeface(ResourcesCompat.getFont(this, R.font.mabry_pro))
            numberPicker.typeface = ResourcesCompat.getFont(this, R.font.mabry_pro)
            numberPicker.textColor = getColor(R.color._898989)
            numberPicker.selectedTextColor = getColor(R.color.black)
            when (openDialog) {
                "Height" -> {
                    numberPicker.value = lastHeight
                    selectedItem = lastHeight
                }
                "ChildAge" -> {
                    numberPicker.value = lastChildAge
                    selectedItem = lastChildAge
                }
                "Experience" -> {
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
        relativeLayout.setOnClickListener {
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
                "ChildAge" -> {
                    lastChildAge = selectedItem
                    childAgeId = childAgeList[lastChildAge].id
                    binding.txtErrorChild.visibility = View.GONE
                    binding.txtErrorNext.visibility = View.GONE
                    textView.text = childAgeList[lastChildAge].name
                    binding.txtOldestChild.setBackgroundRes(R.drawable.drawable_border_primary_white_bg)

                }
                "Height" -> {
                    lastHeight = selectedItem
                    heightId = heightList[lastHeight].id
                    binding.txtErrorHeight.visibility = View.GONE
                    binding.txtErrorNext.visibility = View.GONE
                    textView.text = heightList[lastHeight].name
                    binding.txtHeight.setBackgroundRes(R.drawable.drawable_border_primary_white_bg)

                }
                "Experience" -> {
                    lastExperience = selectedItem
                    binding.txtErrorExp.visibility = View.GONE
                    binding.txtErrorNext.visibility = View.GONE
                    textView.text = experienceList[lastExperience].name
                    expId = experienceList[lastExperience].id
                    binding.txtWorkExp.setBackgroundRes(R.drawable.drawable_border_primary_white_bg)
                }
                "Language" -> {
                    if (languageMap.isNotEmpty()) {
                        binding.txtErrorLanguage.visibility = View.GONE
                        binding.txtErrorNext.visibility = View.GONE
                        var names = ""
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
                        textView.text = names
                        binding.txtLanguage.setBackgroundRes(R.drawable.drawable_border_primary_white_bg)
                    } else {
                        languageId = ""
                        textView.text = ""
                        binding.txtLanguage.setBackgroundRes(R.drawable.editext_bg_default)
                    }

                }
                "Course" -> {
                    if (courseMap.isNotEmpty()) {
                        binding.txtErrorNext.visibility = View.GONE
                        var names = ""
                        courseId = ""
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
                        textView.text = names
                        binding.txtCourse.setBackgroundRes(R.drawable.drawable_border_primary_white_bg)
                    } else {
                        courseId = ""
                        textView.text = ""
                        binding.txtCourse.setBackgroundRes(R.drawable.editext_bg_default)
                    }
                }
            }
            childAgeDialog.dismiss()

        }
    }
