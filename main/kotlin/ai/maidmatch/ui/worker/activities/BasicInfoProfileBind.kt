package ai.maidmatch.ui.worker.activities

import ai.maidmatch.utils.setBackgroundRes


import ai.maidmatch.R
import ai.maidmatch.adapters.RecyclerViewAdapter
import ai.maidmatch.api.request.RequestBuilder
import ai.maidmatch.base.BaseActivity
import ai.maidmatch.databinding.ActivityBasicInfoBinding
import ai.maidmatch.interfaces.OnItemClickListener
import ai.maidmatch.models.BaseModel
import ai.maidmatch.models.LoginResponse
import ai.maidmatch.models.RolesResponse
import ai.maidmatch.`object`.Constants
import ai.maidmatch.`object`.FontManager
import ai.maidmatch.`object`.IntentSerializationHelper.withSerialized
import ai.maidmatch.`object`.StringUtility
import ai.maidmatch.utils.Utils
import ai.maidmatch.utils.observeResource
import ai.maidmatch.viewmodel.ApiViewModel
import ai.maidmatch.viewmodel.UserViewModel
import android.content.Intent
import android.graphics.Color
import android.os.Bundle
import android.text.Editable
import android.text.TextWatcher
import android.util.Log
import android.view.View
import android.view.WindowManager
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.RelativeLayout
import android.widget.TextView
import androidx.activity.OnBackPressedCallback
import androidx.appcompat.app.AlertDialog
import androidx.core.content.ContextCompat
import androidx.core.graphics.drawable.toDrawable
import androidx.databinding.DataBindingUtil
import androidx.lifecycle.ViewModelProvider
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.google.android.flexbox.AlignItems
import com.google.android.flexbox.FlexDirection
import com.google.android.flexbox.FlexWrap
import com.google.android.flexbox.FlexboxLayoutManager
import com.google.android.flexbox.JustifyContent

/**
 * Profile load/bind + location/nationality click handling + child-age dialog extracted from
 * [BasicInfoActivity] (AN-27 god-class reduction). Verbatim relocation as internal extensions.
 */
internal fun BasicInfoActivity.getProfile() {
        viewModel.getProfileData(this)
            .observeResource(this) {
                if (it.data?.status != null) {
                    if (it.data.status!!) {
                        setProfileData(it.data.dataObject)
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

internal fun BasicInfoActivity.setProfileData(dataObject: LoginResponse?) {
        try {
            if (dataObject!!.worker != null) {
                binding.etSurname.setText(dataObject.worker.surname)
                binding.etGivenName.setText(dataObject.worker.name)
                nationalityId = dataObject.worker.nationality!!

                if (nationalityId != 0) {
                    nationalityList.forEachIndexed { index, element ->
                        if (element.id == nationalityId) {
                            element.isSelect = true
                            lastSelect = index
                        }
                    }
                    //noinspection NotifyDataSetChanged
                    adapter1.notifyDataSetChanged()
                }
                val openToWork = dataObject.worker.open_to_working_in

                if (openToWork.isNullOrEmpty()) {
                    // 👉 FIRST TIME USER → default HK
                    forceHongKongOnly()
                } else {
                    // 👉 EXISTING USER → API value
                    setOpenToWorkFromApi(openToWork,false)
                }
                //applyOpenToWorkDefaultIfNeeded()


          /*      if (!dataObject.worker.interestedIn.isNullOrEmpty()) {
                    likeTo = dataObject.worker.interestedIn.trim()
                    if (likeTo.isNotEmpty() && likeTo.endsWith(",")) {
                        likeTo = likeTo.substring(0, likeTo.length - 1)
                    }
                    val ids = likeTo.split(",")
                    for (role in list) {
                        for (id in ids) {
                            if (role.id == id.toInt()) {
                                role.isSelect = true
                                likeToMap[role.id] = role.name
                            }
                        }
                    }
                }*/
                //noinspection NotifyDataSetChanged
                adapter.notifyDataSetChanged()
            }


        }catch (e: Exception) {
               Log.e("BASIC INFO", "basic info error"+e.message)
        }
    }

internal fun BasicInfoActivity.handleLocationClick(obj: RolesResponse) {

        val index = locationList.indexOfFirst { it.id == obj.id }
        if (index == -1) return

        val item = locationList[index]

        if (!item.isSelect) {
            item.isSelect = true
            selectedLocationIds.add(item.id)
            selectedLocationNames.add(item.name)
        } else {
            item.isSelect = false
            selectedLocationIds.remove(item.id)
            selectedLocationNames.remove(item.name)
        }

        adapterDialog.notifyItemChanged(index)

        binding.txtOpenToWork.setBackgroundRes(R.drawable.drawable_border_primary_white_bg)
    }
internal fun BasicInfoActivity.handleNationalityClick(obj: RolesResponse) {

        binding.txtNationalityError.visibility = View.GONE
        binding.layoutNext.tvErrorMain.visibility = View.GONE

        nationalityId = obj.id

        // Unselect previous safely
        if (lastSelect in nationalityList.indices) {
            nationalityList[lastSelect].isSelect = false
            adapter1.notifyItemChanged(lastSelect)
        }

        // Find index safely
        val newIndex = nationalityList.indexOfFirst { it.id == obj.id }

        if (newIndex == -1) return   // ❗ avoid crash if object not found

        lastSelect = newIndex
        nationalityList[lastSelect].isSelect = true
        adapter1.notifyItemChanged(lastSelect)
    }

internal fun BasicInfoActivity.childAgeDialog(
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
        val llBottom = childAgeDialog.findViewById<LinearLayout>(R.id.llBottomButton) as LinearLayout
        btnNo.visibility = View.GONE
        btnDone.visibility = View.VISIBLE
        if(list.size!=1) {
            llBottom.visibility = View.VISIBLE
        }else{
            llBottom.visibility = View.INVISIBLE
        }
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
        btnDone.setOnClickListener {
            if (selectedLocationIds.isNotEmpty()) {
                binding.txtOpenToWork.text = selectedLocationNames.joinToString(", ")
                binding.txtOpenToWork.setBackgroundRes(R.drawable.drawable_border_primary_white_bg)
                childAgeDialog.dismiss()
                openDialog = ""
            }
        }
    }
