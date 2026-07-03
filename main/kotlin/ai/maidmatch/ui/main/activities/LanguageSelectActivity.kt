package ai.maidmatch.ui.main.activities
import dagger.hilt.android.AndroidEntryPoint

import ai.maidmatch.MaidMatchApp
import ai.maidmatch.R
import ai.maidmatch.adapters.RecyclerViewAdapter
import ai.maidmatch.api.response.InternalStatus
import ai.maidmatch.base.BaseActivity
import ai.maidmatch.databinding.ActivitySelectLanguageBinding
import ai.maidmatch.interfaces.OnItemClickListener
import ai.maidmatch.models.BaseModel
import ai.maidmatch.models.RolesResponse
import ai.maidmatch.`object`.Constants
import ai.maidmatch.utils.Utils
import ai.maidmatch.viewmodel.UserViewModel
import android.content.Intent
import android.os.Bundle
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import androidx.activity.OnBackPressedCallback
import androidx.core.content.ContextCompat
import androidx.core.content.res.ResourcesCompat
import androidx.core.view.isVisible
import androidx.databinding.DataBindingUtil
import androidx.lifecycle.ViewModelProvider
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.transition.Slide
import androidx.transition.TransitionManager

@AndroidEntryPoint
class LanguageSelectActivity : BaseActivity(), OnItemClickListener<BaseModel> {

    private lateinit var binding: ActivitySelectLanguageBinding
    private lateinit var adapter: RecyclerViewAdapter<BaseModel>
    private lateinit var userModel: UserViewModel

    private var list = arrayListOf<RolesResponse>()
    private var roleSelect = false
    private var isSelect = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = DataBindingUtil.setContentView(this, R.layout.activity_select_language)
        binding.clickListener = this
        statusBarColor(R.color.white)
        MaidMatchApp.LANGUAGE_CODE = Constants.ENGLISH_CODE
        isSelect = true
        selectLanguage(Constants.ENGLISH_CODE)
        putBooleanDataInPreferences(Constants.AUTO_LOCATE, true)
        setupRecyclerView()
        userModel = ViewModelProvider(this)[UserViewModel::class.java]
        observeLoaderAndError(userModel)

        if (Utils.isNetworkAvailableWithoutMessage(this)) getRoles()

        onBackPressedDispatcher.addCallback(this, object : OnBackPressedCallback(true) {
            override fun handleOnBackPressed() {
                onBackPressedEvents()
            }
        })
    }

    private fun setupRecyclerView() {
        binding.recyclerView.layoutManager = LinearLayoutManager(this)
        adapter = RecyclerViewAdapter(list, this, R.layout.item_roles)
        binding.recyclerView.adapter = adapter
    }

    fun getRoles() {
        userModel.getRolesList().observe(this) {
            when (it.internalStatus) {
                InternalStatus.LOADING -> {
               //     enableLoadingBar(true)
                }
                InternalStatus.SUCCESS -> {
                    enableLoadingBar(false)
                    if (it.data?.status == true) {
                       // binding.imvNext.visibility = View.VISIBLE
                        list.clear()
                        list.addAll(it.data.dataObject!!)
                        //noinspection NotifyDataSetChanged
                        adapter.notifyDataSetChanged()
                    } else {
                        binding.imvNext.visibility = View.GONE
                        onInfo(it.data?.message.orEmpty())
                    }
                }
                InternalStatus.ERROR -> {
                    binding.imvNext.visibility = View.GONE
                    enableLoadingBar(false)
                    processError(it.errorMessage, it.exception, it.statusCode)
                }
                else -> Unit
            }
        }
    }

    override fun onItemClick(view: View, `object`: BaseModel) {
        if (`object` is RolesResponse && view.id == R.id.card1) {
            roleSelect = true
            putIntDataInPreferences(Constants.PREFERENCE_KEY_USER_ROLE, `object`.id)
            list.forEach { it.isSelect = it == `object` }
            //noinspection NotifyDataSetChanged
            adapter.notifyDataSetChanged()
        }
    }

    override fun onClick(view: View?) {
        when (view?.id) {

            R.id.ivBack -> onBackPressedEvents()
            R.id.card1 -> selectLanguage(Constants.TRADITIONAL_CHINESE_CODE)
            R.id.card2 -> selectLanguage(Constants.SIMPLIFIED_CHINESE_CODE)
            R.id.card3 -> selectLanguage(Constants.ENGLISH_CODE)
            R.id.card4 -> selectLanguage(Constants.INDONESIAN_API_CODE)

            R.id.imvNext -> handleNextClick()
        }
    }
  private fun handleNextClick() {
        if (roleSelect) {
         //   roleSelect = false
            val intent = if (MaidMatchApp.LANGUAGE_CODE == Constants.SIMPLIFIED_CHINESE_CODE)
                Intent(this, StartedActivity::class.java)
            else
                Intent(this, ConfirmHelperActivity::class.java)

            startActivity(intent)
            startAct(this)
            return
        }

        if (isSelect) {
            putStringDataInPreferences(Constants.PREFERENCE_KEY_USER_LANGUAGE_CODE, MaidMatchApp.LANGUAGE_CODE)

            roleSelect = false
            when (MaidMatchApp.LANGUAGE_CODE) {
                Constants.TRADITIONAL_CHINESE_CODE, Constants.SIMPLIFIED_CHINESE_CODE -> {
                    putIntDataInPreferences(Constants.PREFERENCE_KEY_USER_ROLE, Constants.EMPLOYEE)
                    launchConfirmHelper()
                }
                Constants.INDONESIAN_API_CODE -> {
                    putIntDataInPreferences(Constants.PREFERENCE_KEY_USER_ROLE, Constants.HELPER)
                    launchConfirmHelper()
                }
                else -> {
                    fastTransition(binding.languageLayout, Gravity.START)
                    toggleLanguageUI(showLanguages = false)
                }
            }
        }

    }

    private fun launchConfirmHelper() {
        startActivity(Intent(this, ConfirmHelperActivity::class.java))
        startAct(this)
    }

    private fun onBackPressedEvents() {
        if (binding.recyclerView.isVisible) {
            clearRoleSelection()
            fastTransition(binding.languageLayout, Gravity.END)
            toggleLanguageUI(showLanguages = true)
        } else {
            finish()
        }
    }

    private fun fastTransition(container: ViewGroup, slideDirection:Int) {

// Create a slide transition from left to right
        val slideTransition = Slide(slideDirection).apply {
            duration = 150 // or 50 if you want it faster
        }
        TransitionManager.beginDelayedTransition(container, slideTransition)

    }
    private fun toggleLanguageUI(showLanguages: Boolean) {
        binding.recyclerView.visibility = if (showLanguages) View.INVISIBLE else View.VISIBLE
        binding.ivBack.visibility = if(showLanguages) View.INVISIBLE else View.VISIBLE
        val visibility = if (showLanguages) View.VISIBLE else View.INVISIBLE
        listOf(binding.card1, binding.card2, binding.card3, binding.card4, binding.imageView9).forEach {
            it.visibility = visibility
        }
    }

    private fun clearRoleSelection() {
        if (roleSelect) {
            list.forEach { it.isSelect = false }
            //noinspection NotifyDataSetChanged
            adapter.notifyDataSetChanged()
            roleSelect = false
        }
    }

    private fun selectLanguage(code: String) {
        isSelect = true
        MaidMatchApp.LANGUAGE_CODE = code

        val cardStrokeColor = ContextCompat.getColor(this, R.color._009AFA)
        val defaultStrokeColor = ContextCompat.getColor(this, R.color._EAEAEA)
        val selectedStrokeWidth = resources.getDimension(R.dimen.card_stroke_selected).toInt()
        val unselectedStrokeWidth = resources.getDimension(R.dimen.card_stroke_unselected).toInt()

        // Reset stroke & text colors
        binding.card1.strokeColor = if (code == Constants.TRADITIONAL_CHINESE_CODE) cardStrokeColor else defaultStrokeColor
        binding.card2.strokeColor = if (code == Constants.SIMPLIFIED_CHINESE_CODE) cardStrokeColor else defaultStrokeColor
        binding.card3.strokeColor = if (code == Constants.ENGLISH_CODE) cardStrokeColor else defaultStrokeColor
        binding.card4.strokeColor = if (code == Constants.INDONESIAN_API_CODE) cardStrokeColor else defaultStrokeColor

        binding.card1.strokeWidth = if (code == Constants.TRADITIONAL_CHINESE_CODE) selectedStrokeWidth else unselectedStrokeWidth
        binding.card2.strokeWidth = if (code == Constants.SIMPLIFIED_CHINESE_CODE) selectedStrokeWidth else unselectedStrokeWidth
        binding.card3.strokeWidth = if (code == Constants.ENGLISH_CODE) selectedStrokeWidth else unselectedStrokeWidth
        binding.card4.strokeWidth = if (code == Constants.INDONESIAN_API_CODE) selectedStrokeWidth else unselectedStrokeWidth

        // Set text style & color
        updateFontAndColor(code)
    }

    private fun updateFontAndColor(code: String) {
        val blackColor = ContextCompat.getColor(this, R.color.black)

        val defaultFont = R.font.cooper_light
        setFont(binding.txtChinease, if (code == Constants.SIMPLIFIED_CHINESE_CODE) R.font.noto_sans_subset_tc else defaultFont)
        setFont(binding.txtChinese, if (code == Constants.TRADITIONAL_CHINESE_CODE) R.font.noto_sans_subset_tc else defaultFont)
        setFont(binding.txtEnglish, if (code == Constants.ENGLISH_CODE) R.font.cooper_medium else defaultFont)
        setFont(binding.txtIndo, if (code == Constants.INDONESIAN_API_CODE) R.font.cooper_medium else defaultFont)

        binding.txtChinese.setTextColor(if (code == Constants.TRADITIONAL_CHINESE_CODE) blackColor else ContextCompat.getColor(this, R.color._898989))
        binding.txtChinease.setTextColor(if (code == Constants.SIMPLIFIED_CHINESE_CODE) blackColor else ContextCompat.getColor(this, R.color._898989))
        binding.txtEnglish.setTextColor(if (code == Constants.ENGLISH_CODE) blackColor else ContextCompat.getColor(this, R.color._898989))
        binding.txtIndo.setTextColor(if (code == Constants.INDONESIAN_API_CODE) blackColor else ContextCompat.getColor(this, R.color._898989))
    }

    private fun setFont(textView: TextView, fontRes: Int) {
        textView.typeface = ResourcesCompat.getFont(this, fontRes)
    }

    override fun onResume() {
        super.onResume()
        MaidMatchApp.currentActivity = this
        if (Utils.isNetworkAvailableWithoutMessage(this)) internetDialogDismiss()
        else internetDialogShow()
    }
}
