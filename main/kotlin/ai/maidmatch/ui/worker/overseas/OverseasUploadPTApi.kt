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

/** Signed-URL / media-upload / save-PT API actions extracted from [OverseasUploadPTActivity] (AN-27). Verbatim internal extensions. */
internal fun OverseasUploadPTActivity.hitSignedUrlApi(extraData: MyExtraData, filepath:String) {
        val request = RequestBuilder()
        request.file_extension = extraData.fileExtension
        request.path = filepath
        viewModel.getSignedURL(request, this).observe(this) {
            when (it.internalStatus) {
                InternalStatus.LOADING -> {
                    enableLoadingBar(true)
                }
                InternalStatus.SUCCESS -> {
                    if (it.data?.status != null) {
                        if (it.data.status!!) {
                            extraData.previewUrl = it.data.dataObject!!.previewFileUrl!!
                            extraData.signedUrl = it.data.dataObject!!.url!!
                            extraData.message = extraData.previewUrl

                            uploadFileOnAmazon(extraData)
                        } else {
                            onInfo(it.data.message)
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
internal fun OverseasUploadPTActivity.apiMediaUpload(documentFilePath:String) {
        val request = RequestBuilder()
        request.filePath = "$documentFilePath/$fileName"
        request.type =documentType

        viewModel.mediaUpload(request, this, false).observeResource(this) {
                    if (it.data?.status != null) {
                        documentStatus = if(mBinding.textViewPassport.text.toString() == getString(R.string.birth_certificate)
                            ||mBinding.textViewPassport.text.toString() == getString(R.string.family_certificate)
                            ||mBinding.textViewPassport.text.toString() == getString(R.string.education_certificate)){
                            getString(R.string.uploaded)
                        }else {
                            getString(R.string.in_review)
                        }

                        changeLayoutInReview()
                     //   onInfo(it.data.message!!,"Ok",true, this)
                     //   switchActivity(Intent(this, MyApplicationActivity::class.java))
                      //  finish()
                    }
        }

    }


internal fun OverseasUploadPTActivity.apiSaveIndonesianPT(requestBuilder: PreDepartureBuilder) {
        userModel.updateIndonesianPTAvailability(requestBuilder,false, this).observeResource(this) {
                    if (it.data?.status != null) {
                        if (it.data.status!!) {
                          if (requestBuilder.status==1) {
                                startActivity(
                                    Intent(
                                        this,
                                        ThankYouOrNextStepActivity::class.java
                                    )
                                        .putExtra(
                                            Constants.INTENT_KEY_DATA_THREE,
                                            false
                                        )
                                        .putExtra(Constants.INTENT_KEY_DATA_TWO, getString(R.string.got_it))
                                        .putExtra(
                                            Constants.INTENT_KEY_DATA,
                                            getString(R.string.for_now_please_continue_with_the_other_steps_in_your_application)
                                        )
                                )
                                startAct(this)
                                finish()
                            }  else {
                                startActivity(
                                    Intent(
                                        this,
                                        OverseasUploadPTActivity::class.java
                                    )
                                        .putExtra(Constants.INTENT_KEY_DATA, title)
                                        .putExtra(Constants.INTENT_KEY_DATA_FOUR, "Not Yet")
                                        .putExtra(
                                            Constants.INTENT_KEY_DATA_THREE,
                                            getString(R.string.indno_pt_not_yet)
                                        )
                                )
                                startAct(this)
                                finish()
                            }
                        } else {
                            onInfo(it.data.message)
                        }
                    }
        }
    }

/*    override fun onDialogClick(isOk: Boolean, tag: Int, extraData: MyExtraData) {
        super.onDialogClick(isOk, tag, extraData)
        if (isOk) {
            switchActivity(Intent(this, MyApplicationActivity::class.java))
            finish()
        }
    }*/
internal fun OverseasUploadPTActivity.uploadFileOnAmazon(extraData: MyExtraData) {
        var requestFile: RequestBody? = null
        val file: File?
        when (extraData.mediaType) {
            MEDIA_TYPE_IMAGE -> {
                file = Utils.bitmapToFile(extraData.bitmap!!, this)
                requestFile = file.asRequestBody(Constants.CONTENT_IMAGE.toMediaTypeOrNull())
            }
            MEDIA_TYPE_FILE -> {
                requestFile =
                    extraData.file!!.asRequestBody(Constants.PDF_TYPE.toMediaTypeOrNull())
            }
        }
        if (Utils.isNetworkAvailable(this)) {
            Utils.hideKeyboard(this)
            apiService.uploadImageOnAmazon(
                extraData.signedUrl,
                requestFile!!
            ).enqueue(object : Callback<Void> {
                override fun onResponse(call: Call<Void>, response: Response<Void>) {
                    if (response.code() == Constants.SUCCESS) {
                        enableLoadingBar(false)
                        fileName =trimUrlToPng(extraData.signedUrl, extraData.fileExtension).substringAfterLast('/')

                        mBinding.textViewPassport.visibility = View.VISIBLE
                        mBinding.filipinoStepsTxt.visibility = View.GONE
                        mBinding.textViewPassportStatus.visibility = View.GONE
                        mBinding.reviewAndUploadLayout.visibility = View.VISIBLE
                        mBinding.reviewTxt1.text= HtmlCompat.fromHtml(
                            getString(R.string._1_review_the_uploaded_image),
                            HtmlCompat.FROM_HTML_MODE_LEGACY
                        )
                        mBinding.reviewTxt2.text= HtmlCompat.fromHtml(
                            getString(R.string._2_if_details_are_clear_select_submit),
                            HtmlCompat.FROM_HTML_MODE_LEGACY
                        )
                        mBinding.reviewTxt3.text= HtmlCompat.fromHtml(
                            getString(R.string._3_if_not_choose_upload_again),
                            HtmlCompat.FROM_HTML_MODE_LEGACY
                        )
                        mBinding.layoutNext.btnNext.text = getString(R.string.submit)
                        mBinding.layoutNext.uploadAgainTxt.visibility = View.VISIBLE
                        mBinding.viewDocument.text = getString(R.string.review_image)
                        if(mBinding.textViewPassport.text.toString() ==Constants.DATA_PEOS){
                           mBinding.textViewPassport.text =Constants.TITLE_PEOS
                        }
                        uploadedUrl = trimUrlToPng(extraData.signedUrl, extraData.fileExtension)
                        loadThumbnail(uploadedUrl)
                    } else {
                        enableLoadingBar(false)
                    //    uploadFileOnAmazonApiFail(extraData)
                    }
                }

                override fun onFailure(call: Call<Void>, t: Throwable) {
                    uploadFileOnAmazonApiFail()
                    enableLoadingBar(false)
                }
            })
        }
    }

