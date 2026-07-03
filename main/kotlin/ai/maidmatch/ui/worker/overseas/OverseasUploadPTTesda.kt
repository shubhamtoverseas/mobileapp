package ai.maidmatch.ui.worker.overseas

import ai.maidmatch.api.ApiService
import javax.inject.Inject
import ai.maidmatch.utils.setBackgroundRes

import ai.maidmatch.R
import ai.maidmatch.adapters.RecyclerViewAdapter
import ai.maidmatch.api.request.PreDepartureBuilder
import ai.maidmatch.api.request.RequestBuilder
import ai.maidmatch.api.response.InternalStatus
import ai.maidmatch.base.BaseActivity
import ai.maidmatch.databinding.ActivityOverseasUploadBinding
import ai.maidmatch.interfaces.OnItemClickListener
import ai.maidmatch.models.MyExtraData
import ai.maidmatch.models.RolesResponse
import ai.maidmatch.`object`.Constants
import ai.maidmatch.`object`.Constants.MEDIA_TYPE_FILE
import ai.maidmatch.`object`.Constants.MEDIA_TYPE_IMAGE
import ai.maidmatch.`object`.DocumentColorUtil.getBackgroundColor
import ai.maidmatch.`object`.DocumentColorUtil.getTextColor
import ai.maidmatch.`object`.FontManager
import ai.maidmatch.ui.worker.activities.ThankYouOrNextStepActivity
import ai.maidmatch.utils.FileUtils
import ai.maidmatch.utils.Utils
import ai.maidmatch.utils.observeResource
import ai.maidmatch.viewmodel.ApiViewModel
import ai.maidmatch.viewmodel.UserViewModel
import android.content.Context
import android.content.Intent
import android.content.res.ColorStateList
import android.os.Bundle
import android.text.Html
import android.view.Gravity
import android.view.View
import android.widget.ImageView
import androidx.activity.OnBackPressedCallback
import androidx.activity.result.ActivityResultLauncher
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.content.ContextCompat
import androidx.core.content.res.ResourcesCompat
import androidx.core.net.toUri
import androidx.core.text.HtmlCompat
import androidx.core.view.isGone
import androidx.core.view.isVisible
import androidx.databinding.DataBindingUtil
import androidx.lifecycle.ViewModelProvider
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.transition.ChangeBounds
import androidx.transition.Slide
import androidx.transition.TransitionManager
import com.bumptech.glide.Glide
import com.github.drjacky.imagepicker.ImagePicker
import okhttp3.MediaType.Companion.toMediaTypeOrNull
import okhttp3.RequestBody
import okhttp3.RequestBody.Companion.asRequestBody
import retrofit2.Call
import retrofit2.Callback
import retrofit2.Response
import java.io.File

/** TESDA status screen flow + transitions extracted from [OverseasUploadPTActivity] (AN-27). Verbatim internal extensions. */
internal fun OverseasUploadPTActivity.loadTESDA(status:Int) {
        mBinding.layoutNext.btnNext.text =getString(R.string._continue)
        mBinding.clickViewDocumentLayout.visibility =View.GONE
        list = arrayListOf()
        mTESDAOptions = listOf(
            1 to getString(R.string.yes),
            2 to getString(R.string.no_my_tesda_certificate_has_expired),
            3 to getString(R.string.no_i_have_never_taken_tesda)
        )
        val rolesList = mTESDAOptions!!.map { (id, name) ->
            RolesResponse().apply {
                this.id = id
                this.name = name
            }
        }

        list.addAll(rolesList)

        mBinding.recyclerView.layoutManager =  LinearLayoutManager(mBinding.root.context)
        adapter = RecyclerViewAdapter(list, this, R.layout.item_likes_to)
        mBinding.recyclerView.adapter = adapter
        mBinding.recyclerView.visibility = View.VISIBLE
        if(status!=0){
            mBinding.filipinoStepsTxt.text = Html.fromHtml(overseasSteps, Html.FROM_HTML_SEPARATOR_LINE_BREAK_PARAGRAPH)
            mBinding.textViewPassport.visibility = View.VISIBLE
            list[status-1].isSelect = true
            //noinspection NotifyDataSetChanged
            adapter.notifyDataSetChanged()
        }
    }

internal fun OverseasUploadPTActivity.mTESDAScreenFlow() {
        if(mTESDAStatus==0){
            mBinding.layoutNext.tvErrorMain.visibility = View.VISIBLE
            mBinding.layoutNext.tvErrorMain.text = getString(R.string.please_select)
        }else {
            redirectTESDA()
        }
    }

internal fun OverseasUploadPTActivity.redirectTESDA() {
        mBinding.scrollView.scrollTo(0, 0) // Immediately scrolls to the top
// Or for a smoother effect:

        mBinding.scrollView.smoothScrollTo(0, 0)
        with(mBinding) {
                // Start a transition for layout changes
                TransitionManager.beginDelayedTransition(scrollView, createTransitionSet())
                layoutNext.tvErrorMain.visibility = View.GONE
                textViewPassport.visibility = View.GONE
                filipinoStepsTxt.visibility = View.VISIBLE
                clickViewDocumentLayout.visibility = View.VISIBLE
                reviewAndUploadLayout.visibility = View.GONE
                recyclerView.visibility = View.GONE
                layoutNext.btnNext.text = getString(R.string.upload)
                filipinoStepsTxt.text = getTESDAStatusMessage(mTESDAStatus)
            }
    }

    // Function to create a custom transition set
internal fun OverseasUploadPTActivity.createTransitionSet(): androidx.transition.TransitionSet {
        return androidx.transition.TransitionSet().apply {
            ordering = androidx.transition.TransitionSet.ORDERING_SEQUENTIAL
            addTransition(Slide(Gravity.END).addTarget(mBinding.filipinoStepsTxt))
            addTransition(ChangeBounds())
            duration = 400 // Duration in milliseconds
        }
    }

    // Function to get the appropriate TESDA status message
internal fun OverseasUploadPTActivity.getTESDAStatusMessage(status: Int): CharSequence {
        val messageResId = when (status) {
            1 -> R.string.tesda_upload_certificate_steps
            2 -> R.string.renew_tesda_certification
            else -> R.string.tesda_obtain_certificate
        }
        return Html.fromHtml(getString(messageResId), Html.FROM_HTML_MODE_LEGACY)
    }

