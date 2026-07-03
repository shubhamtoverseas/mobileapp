package ai.maidmatch.ui.worker.overseas
import dagger.hilt.android.AndroidEntryPoint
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

@AndroidEntryPoint
class
OverseasUploadPTActivity:BaseActivity() , OnItemClickListener<RolesResponse>{
    @Inject
    lateinit var apiService: ApiService
internal lateinit var mBinding: ActivityOverseasUploadBinding
    lateinit var viewModel: ApiViewModel
    lateinit var userModel: UserViewModel
    private lateinit var chooseImageLauncher: ActivityResultLauncher<Intent>
    lateinit var file: File
    var fileName =""
    internal var mTESDAStatus = 0
    private var fileUploadServerPath = ""
    internal var documentStatus = ""
    internal var documentType = ""
    private var documentUrl = ""
    internal var uploadedUrl = ""
    internal var overseasSteps = ""
    private var indonesianPTSteps = ""
    lateinit var list: ArrayList<RolesResponse>
    internal var mTESDAOptions: List<Pair<Int, String>>? = null
    lateinit var adapter: RecyclerViewAdapter<RolesResponse>
    private var passportLostReason = 0
    private var preDeparture = false
    private var preDepartureId = "0"

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        mBinding = DataBindingUtil.setContentView(this, R.layout.activity_overseas_upload)
        FontManager.applyLocalizedFont(mBinding.root,this)
        viewModel = ViewModelProvider(this)[ApiViewModel::class.java]
        userModel = ViewModelProvider(this)[UserViewModel::class.java]
        observeLoaderAndError(viewModel)
        observeLoaderAndError(userModel)
        Utils.setUpNextButton(mBinding.layoutNext.btnNext,
            getString(R.string.complete), mBinding.layoutNext.tvErrorMain, "")
        mTESDAStatus = 0
        mBinding.clickViewDocumentLayout.setOnClickListener(this)
        if (intent.hasExtra(Constants.INTENT_KEY_DATA)) {
            mBinding.textViewPassport.text = intent.getStringExtra(Constants.INTENT_KEY_DATA)
        }
        if (intent.hasExtra(Constants.INTENT_KEY_DATA_TWO)) {
            mBinding.filipinoStepsTxt.visibility = View.VISIBLE
            fileUploadServerPath = intent.getStringExtra(Constants.INTENT_KEY_DATA_TWO).toString()
            documentType = FileUtils.getSubstringAfterLastSlash(fileUploadServerPath)
            documentType = documentType.replace("-","_")
        }
        if (intent.hasExtra(Constants.INTENT_KEY_DATA_THREE)) {
            overseasSteps = intent.getStringExtra(Constants.INTENT_KEY_DATA_THREE).toString()
            mBinding.filipinoStepsTxt.visibility = View.VISIBLE
            mBinding.filipinoStepsTxt.text =Html.fromHtml(overseasSteps, Html.FROM_HTML_MODE_LEGACY)
            // OPTIONAL: Manually open links in a browser if still not working
            mBinding.filipinoStepsTxt.setOnClickListener {
                var url = ""
                if (mBinding.textViewPassport.isVisible &&
                    mBinding.filipinoStepsTxt.text.toString().contains("DMW")) {
                    url = "https://onlineservices.dmw.gov.ph/OnlineServices/(S(wu1e2sxsliarsiimqylobqkc))/POEAOnline.aspx?"
                } else if (mBinding.textViewPassport.isVisible && mBinding.filipinoStepsTxt.text.toString().contains("PEOS Certificate")
                    && mBinding.filipinoStepsTxt.text.toString().contains("PEOS")) {
                    url = "https://peos.dmw.gov.ph/index_peos.php"
                }
                else if (mBinding.filipinoStepsTxt.text.toString().contains("Renew Your TESDA Certification") ||
                    mBinding.filipinoStepsTxt.text.toString().contains("Renew Your TESDA Certification")){                    url = "https://www.tesda.gov.ph/Directory"
                }
                else if (mBinding.filipinoStepsTxt.text.toString().contains("Obtain Your TESDA Certification")) {
                    url = "https://www.tesda.gov.ph"
                }
                if(url!="") {
                    val intent = Intent(Intent.ACTION_VIEW, url.toUri())
                    startActivity(intent)
                }
            }
        }
        if (intent.hasExtra(Constants.INTENT_KEY_DATA_FOUR)) {
            documentStatus = intent.getStringExtra(Constants.INTENT_KEY_DATA_FOUR).toString()
        }
        if (intent.hasExtra(Constants.INTENT_KEY_DATA_FIVE)) {
            documentUrl = intent.getStringExtra(Constants.INTENT_KEY_DATA_FIVE).toString()
        }
        if (intent.hasExtra(Constants.INTENT_KEY_DATA_SIX)) {
             redirectTESDA()
        }
        if(intent.hasExtra(Constants.INTENT_KEY_DATA_SEVEN)){
            indonesianPTSteps = intent.getStringExtra(Constants.INTENT_KEY_DATA_SEVEN).toString()
        }
        if(intent.hasExtra(Constants.INTENT_KEY_DATA_EIGHT)){
            documentType = intent.getStringExtra(Constants.INTENT_KEY_DATA_EIGHT).toString()
        }
        if(intent.hasExtra(Constants.INTENT_KEY_DATA_NINE)){
            preDeparture = intent.getBooleanExtra(Constants.INTENT_KEY_DATA_NINE,false)
        }
        if (intent.hasExtra(Constants.INTENT_KEY_DATA_TEN)) {
            preDepartureId = intent.getIntExtra(Constants.INTENT_KEY_DATA_TEN,0).toString()
        }
        if (mBinding.textViewPassport.text.toString() == getString(R.string.tesda) && (documentStatus != getString(R.string.in_review) && documentStatus.lowercase() != "verified")) {
            loadTESDA(mTESDAStatus)
        }
        if(mBinding.textViewPassport.text.toString() == getString(R.string.birth_certificate)){
            if(documentStatus==getString(R.string.not_uploaded) || documentStatus=="In Complete"){
            val textSize =R.dimen._12sdp.toSp(resources)
            val typeface = ResourcesCompat.getFont(this, R.font.mabry_pro)
            mBinding.toolBar.tvRight.apply {
                this.textSize = textSize       // Set text size in sp
                this.typeface = typeface       // Set font family
                visibility = View.VISIBLE      // Change visibility to visible
                text = context.getString(R.string.don_t_have_your_birth_certificate) // Set text dynamically
            }}
        }
//        if(mBinding.textViewPassport.text.toString() == Constants.TITLE_PASSPORT){
//            if(documentStatus==getString(R.string.not_uploaded)){
//                val textSize =R.dimen._12sdp.toSp(resources)
//                val typeface = ResourcesCompat.getFont(this, R.font.mabry_pro)
//                mBinding.toolBar.tvRight.apply {
//                    this.textSize = textSize       // Set text size in sp
//                    this.typeface = typeface       // Set font family
//                    visibility = View.VISIBLE      // Change visibility to visible
//                    text = context.getString(R.string.don_t_have_your_passport) // Set text dynamically
//                }}
//        }
        if (mBinding.textViewPassport.text.toString() == getString(R.string.submit_documents)) {
            passportLostReason = getIntDataFromPreferences(Constants.PASSPORT_LOST_REASON)
            list= arrayListOf()
            list.add(RolesResponse().apply {
                id = 1
                isSelect = passportLostReason == 3
                name = getString(R.string.passport)
            }
            )
            list.add(RolesResponse().apply {
                id = 2
                isSelect = false
                name = getString(R.string.indonesian_id)
              }
            )
            list.add(RolesResponse().apply {
                id = 3
                isSelect = false
                name = getString(R.string.family_certificate)
              }
            )
            list.add(RolesResponse().apply {
                id = 4
                isSelect = false
                name = getString(R.string.education_certificate)
            }
            )
            list.add(RolesResponse().apply {
                id = 5
                isSelect = false
                name = getString(R.string.birth_certificate)
            }
            )
            mBinding.recyclerView.layoutManager =  LinearLayoutManager(mBinding.root.context)
            adapter = RecyclerViewAdapter(list, this, R.layout.item_dialog_list)
            mBinding.recyclerView.adapter = adapter
            mBinding.recyclerView.visibility = View.VISIBLE
            if(documentStatus== "Verified" || documentStatus== "verified"){
                for(item in list){
                    item.isSelect = true
                }
                //noinspection NotifyDataSetChanged
                adapter.notifyDataSetChanged()
                mBinding.layoutNext.btnNext.isClickable = true
                mBinding.layoutNext.btnNext.isEnabled = true
                mBinding.layoutNext.btnNext.setBackgroundRes(R.drawable.drawable_button_bg)
            }
            else{
                mBinding.layoutNext.btnNext.isClickable = false
                mBinding.layoutNext.btnNext.isEnabled = false
                mBinding.layoutNext.btnNext.setBackgroundRes(R.drawable.drawable_button_gray)
            }
            Utils.setUpNextButton(mBinding.layoutNext.btnNext, getString(R.string.confirm), mBinding.layoutNext.tvErrorMain, "")
            mBinding.clickViewDocumentLayout.visibility = View.GONE
        }
        else {
            when (documentStatus) {
                getString(R.string.uploaded), getString(R.string.in_review)  -> {
                     changeLayoutInReview()
                    loadThumbnail(documentUrl)
                }

                "1", "Verified", "verified", getString(R.string.verified) -> {
                    mBinding.clickViewDocumentLayout.visibility = View.GONE
                    mBinding.imgVerified.visibility = View.VISIBLE
                    mBinding.textViewPassportStatus.visibility = View.GONE
                    setNextButton(R.string.my_application)
                }

                "In Complete",getString(R.string.not_uploaded) , getString(R.string.action_required) -> {
                    mBinding.textViewPassportStatus.visibility = View.GONE
                    loadImageFromAssets(this, mBinding.documentPreview, documentUrl)
                    val buttonText =
                        if (mBinding.textViewPassport.text.toString() == Constants.TITLE_TESDA) {
                            R.string._continue
                        } else {
                            R.string.upload
                        }
                    setNextButton(buttonText)
                }

                "0", "Not Complete", "Not Yet" -> {
                    mBinding.textViewPassportStatus.visibility = View.GONE
                    mBinding.clickViewDocumentLayout.visibility = View.GONE
                    val buttonText =
                        if (documentStatus == "Not Complete" || documentStatus == "0") {
                            R.string.next
                        } else {
                            R.string.my_application
                        }
                    setNextButton(buttonText)
                }

                else -> {
                    setNextButton(R.string.complete)
                }
            }
        }

        /* Capture Image or Select Image from Gallery*/
        chooseImageLauncher = registerForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
            if (result.resultCode == RESULT_OK && result.data != null) {
                // Get the selected image URI
                val imageUri =  result.data?.data
                val compressedImage = Utils.compressImage(imageUri.toString(), this)
            //    val filePath =   getRealPathFromUri(imageUri!!)
                val fileExtension = "png"
             /* if(fileExtension=="pdf") {
                    validateAndUploadFile(this, imageUri!!, 5)
                }
               else */ //if(fileExtension=="png"|| fileExtension =="jpeg"){
                    val myExtraData = MyExtraData()
                    myExtraData.bitmap = compressedImage
                    myExtraData.file = File(imageUri!!.path!!)
                    myExtraData.mediaType = MEDIA_TYPE_IMAGE
                    myExtraData.fileExtension =fileExtension
                    hitSignedUrlApi(myExtraData, fileUploadServerPath)
              //  }
            } else {
                parseError(result)
            }
        }
        setUpToolBar()
        onBackPressedDispatcher.addCallback(this,onBackPressedCallback)
    }

    internal fun changeLayoutInReview() {
        if (mBinding.textViewPassport.text.toString() == Constants.DATA_PEOS) {
            mBinding.textViewPassport.text = Constants.TITLE_PEOS
        }
        mBinding.filipinoStepsTxt.visibility = View.VISIBLE
        mBinding.reviewAndUploadLayout.visibility = View.GONE
        mBinding.filipinoStepsTxt.text = Html.fromHtml(ContextCompat.getString(this,R.string.thanks_upload_passport), Html.FROM_HTML_MODE_LEGACY)

        mBinding.viewDocument.text = getString(R.string.review_image)
        mBinding.textViewPassportStatus.apply {
            text = documentStatus
            visibility = View.VISIBLE
            backgroundTintList = ColorStateList.valueOf(
                ContextCompat.getColor(context, getBackgroundColor(context, documentStatus))
            )
            setTextColor(
                ContextCompat.getColor(context, getTextColor(context, documentStatus))
            )
        }

        mBinding.layoutNext.uploadAgainTxt.visibility = View.VISIBLE


        setNextButton(R.string.my_application)
    }

    private fun setNextButton(buttonTextRes: Int) {
        Utils.setUpNextButton(
            mBinding.layoutNext.btnNext,
            getString(buttonTextRes),
            mBinding.layoutNext.tvErrorMain,
            ""
        )
    }

    private fun onBackNavigationEvents() {
        if( mBinding.layoutNext.btnNext.text.toString() == getString(R.string.submit)) {
            if(mBinding.textViewPassport.text.toString() == getString(R.string.tesda)){
                mBinding.filipinoStepsTxt.visibility = View.GONE
            }else {
                mBinding.filipinoStepsTxt.visibility = View.VISIBLE
            }
            mBinding.reviewAndUploadLayout.visibility = View.GONE
            mBinding.layoutNext.btnNext.text = getString(R.string.upload)
            mBinding.viewDocument.text = getString(R.string.click_to_view_sample)
            uploadedUrl =""

            if(documentUrl.startsWith("http"))
                loadThumbnail(documentUrl)
            else
                loadImageFromAssets(this, mBinding.documentPreview, documentUrl)

            mBinding.layoutNext.uploadAgainTxt.visibility = View.GONE
        }else if(mBinding.textViewPassport.isGone && documentStatus !="In Review"){
            loadTESDA(mTESDAStatus)
        }else{
            finish()
        }
    }
    private fun loadImageFromAssets(context: Context, imageView: ImageView, imagePath: String) {
        // imagePath should be something like "images/example.png"
        val assetPath = "file:///android_asset/$imagePath"

        Glide.with(context)
            .load(assetPath)
            .override(512, 512) // optional: resize like in loadThumbnail
            .centerCrop()
            .placeholder(R.drawable.ic_placeholder_chat)
            .error(R.drawable.ic_placeholder_chat)
            .into(imageView)
    }

    private val onBackPressedCallback = object : OnBackPressedCallback(true) {
        override fun handleOnBackPressed() {
            onBackNavigationEvents()
        }
    }
    private fun setUpToolBar() {
        mBinding.toolBar.ivBack.visibility = View.VISIBLE
        mBinding.toolBar.ivRight.visibility = View.INVISIBLE

        mBinding.toolBar.tvTitle.text = ""
        statusBarColor(R.color.white)
    }
    private fun openActionCameraGallery() {
        ImagePicker.with(this@OverseasUploadPTActivity)
            .cropFreeStyle()
            .setMultipleAllowed(false)
            .crop()
            .bothCameraGallery()
            .maxResultSize(1080, 1080, true) // Max resolution
            .createIntentFromDialog { chooseImageLauncher.launch(it) }
    }
    override fun onClick(view: View?) {
        super.onClick(view)
        when (view?.id) {
            R.id.tvRight -> {
                val intent = Intent(this, PassportActivity::class.java).apply {
                    putExtra(Constants.INTENT_KEY_DATA_THREE, getString(R.string.do_you_have_a_birth_certificate))
                }
                switchActivity(intent)
            }
            R.id.ivBack -> onBackNavigationEvents()
            R.id.click_view_document_layout -> {
                val urlToDisplay = uploadedUrl.ifEmpty { documentUrl }
                showFullScreenImage(urlToDisplay)
            }            R.id.upload_again_txt -> openActionCameraGallery()
            R.id.btnNext -> handleNextButtonClick()
        }
    }

    private fun handleNextButtonClick() {
        val buttonText = mBinding.layoutNext.btnNext.text.toString()
        when (buttonText) {
            getString(R.string.confirm) ->{
                val indonesianPT = PreDepartureBuilder().apply {
                    type = "submit_document"
                    status = 1
                }
                apiSaveIndonesianPT(indonesianPT)
            }
            getString(R.string.next) -> {
                val intent = Intent(this, PassportActivity::class.java).apply {
                    putExtra(Constants.INTENT_KEY_DATA_THREE, mBinding.textViewPassport.text.toString())
                    putExtra(Constants.INTENT_KEY_DATA_TWO, indonesianPTSteps)
                    putExtra(Constants.INTENT_KEY_DATA_NINE, preDeparture)
                    if(preDeparture) {
                        putExtra(Constants.INTENT_KEY_DATA_SIX, preDepartureId)
                    }
                    putExtra(Constants.INTENT_KEY_DATA_FIVE, documentType)
                }
                startActivity(intent)
            }
            getString(R.string.my_application) -> {
                switchActivity(Intent(this, MyApplicationActivity::class.java))
                finish()
            }
            getString(R.string._continue) -> mTESDAScreenFlow()
            getString(R.string.upload) -> openActionCameraGallery()
            else -> if (fileName.isNotEmpty()) {
                apiMediaUpload(fileUploadServerPath)
            }
        }
    }
    internal fun loadThumbnail(thumbnailImage:String) {
        Glide.with(mBinding.documentPreview.context)
            .load(thumbnailImage)
            .override(512, 512) // Equivalent to size(512, 512)
            .centerCrop()       // Equivalent to scale(Scale.FILL)
            .placeholder(R.drawable.ic_placeholder_chat)
            .error(R.drawable.ic_placeholder_chat)
            .into(mBinding.documentPreview)
    }

    fun trimUrlToPng(url: String, fileExtension:String): String {
        return url.substringBefore(".$fileExtension") + ".$fileExtension"
    }
/*    private fun validateAndUploadFile(context: Context, sUri: Uri, maxSizeInMB: Int) {
        val fileSize = getFileSizeFromUri(context, sUri)
        if (isFileSizeValid(fileSize, maxSizeInMB)) {
            val readableSize = formatFileSize(fileSize)
          //  Log.d("FileValidation", "File is valid. Size:  $readableSize")
            val myExtraData = MyExtraData()
            val filePath =   getRealPathFromUri(sUri)!!
            myExtraData.file = File(filePath)
            myExtraData.mediaType = MEDIA_TYPE_FILE
            myExtraData.fileExtension = getFileExtension(filePath)
            hitSignedUrlApi(myExtraData,fileUploadServerPath)
        } else {
            onInfo("File size exceeds 5 MB. Please upload a smaller file.")
        }
    }*/

    fun uploadFileOnAmazonApiFail() {
        onInfo(getString(R.string.failed_to_upload_image))
    }
    override fun onItemClick(view: View, `object`: RolesResponse) {
        when (view.id) {
            R.id.containerMain, R.id.card1 -> {
                // Deselect all items in the list
                list.forEach { it.isSelect = false }

// Find and select the target object
                val targetIndex = list.indexOf(`object`)
                if (targetIndex != -1) {
                    list[targetIndex].isSelect = true

                    //noinspection NotifyDataSetChanged
                    adapter.notifyDataSetChanged()

                      // Log.e(TAG, "Selected TESDA item ID: ${list[targetIndex].id}")
                    mTESDAStatus = list[targetIndex].id
                }
            }

            R.id.containerMain2 -> {
                list.find { it == `object` }?.let { targetRole ->
                    // Toggle the selection state
                    targetRole.isSelect = !targetRole.isSelect
                    // Notify the adapter for the specific item
                    adapter.notifyItemChanged(list.indexOf(targetRole))
                }

// Check selection states
                val areAllSelected = list.all { it.isSelect }
                val isAnySelected = list.any { it.isSelect }

// Update button state based on selection status
                updateContinueButton(isAnySelected, areAllSelected)

            }
          }
        }
    private fun updateContinueButton(isAnySelected: Boolean, areAllSelected: Boolean) {

       val backgroundRes = when {
            areAllSelected -> R.drawable.drawable_button_bg // All items selected
            isAnySelected -> R.drawable.drawable_button_gray // Some items selected
            else -> R.drawable.drawable_button_gray // No items selected
        }

        mBinding.layoutNext.btnNext.apply {
            background = ContextCompat.getDrawable(this@OverseasUploadPTActivity, backgroundRes)
            isEnabled = areAllSelected // Enable button if at least one item is selected
            isClickable = areAllSelected
        }
    }

    }
