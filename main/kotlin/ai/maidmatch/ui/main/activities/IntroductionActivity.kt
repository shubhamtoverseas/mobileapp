package ai.maidmatch.ui.main.activities
import dagger.hilt.android.AndroidEntryPoint

import ai.maidmatch.R
import ai.maidmatch.adapters.SliderLeftRightAdapter
import ai.maidmatch.base.BaseActivity
import ai.maidmatch.databinding.ActivityIntroductionBinding
import ai.maidmatch.interfaces.OnItemClickListener
import ai.maidmatch.models.IntroductionModel
import ai.maidmatch.`object`.Constants
import ai.maidmatch.`object`.FontManager
import android.content.Intent
import android.os.Bundle
import android.view.View
import androidx.activity.OnBackPressedCallback
import androidx.core.content.ContextCompat
import androidx.databinding.DataBindingUtil
import androidx.viewpager.widget.ViewPager

@AndroidEntryPoint
class IntroductionActivity : BaseActivity(), OnItemClickListener<IntroductionModel>, ViewPager.OnPageChangeListener {

        lateinit var binding: ActivityIntroductionBinding
        private lateinit var sliderAdapter: SliderLeftRightAdapter<IntroductionModel>
        lateinit var list: ArrayList<IntroductionModel>
        var position = 0
        var isEmployer = false

        companion object {
            lateinit var selectedModel: IntroductionModel
        }

        override fun onCreate(savedInstanceState: Bundle?) {
            hitScreenVisitEventByDefault = false
            super.onCreate(savedInstanceState)
            binding = DataBindingUtil.setContentView(this, R.layout.activity_introduction)

            FontManager.applyLocalizedFont(binding.root, this)

            // get role from intent
            isEmployer = intent.getStringExtra("role") == "employer"

            init()
            prepareListData()
            setUpViewPager()

            onBackPressedDispatcher.addCallback(this, onBackPressedCallback)
        }

        private val onBackPressedCallback = object : OnBackPressedCallback(true) {
            override fun handleOnBackPressed() {
                if (dialog.isShowing) dialog.dismiss()
                else finish()
            }
        }

        private fun init() {
            list = ArrayList()

            binding.btnNext.setOnClickListener {
                if (position == 2) {
                    putBooleanDataInPreferences(
                        Constants.PREFERENCE_KEY_USER_IS_INTRO_COMPLETE,
                        true
                    )
                    goToNextScreen()
                } else {
                    position++
                    binding.viewPager.currentItem = position
                }
            }
        }

        private fun prepareListData() {

            if (isEmployer) {
                // Employer screen content
                list.add(
                    IntroductionModel(
                        getString(R.string.intro_one_title),
                        0,
                        ContextCompat.getDrawable(this, R.drawable.ic_intro_one)
                    )
                )
                list.add(
                    IntroductionModel(
                        getString(R.string.intro_two_title),
                        1,
                        ContextCompat.getDrawable(this, R.drawable.ic_intro_two)
                    )
                )
                list.add(
                    IntroductionModel(
                        getString(R.string.intro_three_title),
                        2,
                        ContextCompat.getDrawable(this, R.drawable.ic_intro_three)
                    )
                )
                statusBarColor(R.color._E3F8F5)
            } else {
                // Worker screen content
                list.add(
                    IntroductionModel(
                        getString(R.string.intro_three_title_worker),
                        0,
                        ContextCompat.getDrawable(this, R.drawable.ic_intro_three_worker)
                    )
                )
                list.add(
                    IntroductionModel(
                        getString(R.string.intro_one_title_worker),
                        1,
                        ContextCompat.getDrawable(this, R.drawable.ic_intro_one_worker)
                    )
                )
                list.add(
                    IntroductionModel(
                        getString(R.string.intro_two_title_worker),
                        2,
                        ContextCompat.getDrawable(this, R.drawable.ic_intro_two_worker)
                    )
                )

                statusBarColor(R.color._F5D5F3)
            }

            selectedModel = list[0]
        }

        private fun setUpViewPager() {
            sliderAdapter = SliderLeftRightAdapter(this, list, R.layout.item_introduction)
            sliderAdapter.setActivity(this)
            binding.viewPager.adapter = sliderAdapter
            binding.pagerIndicator.setViewPager(binding.viewPager)
            sliderAdapter.notifyDataSetChanged()
            binding.viewPager.addOnPageChangeListener(this)
            onPageSelected(position)
        }

        override fun onItemClick(view: View, `object`: IntroductionModel) {
            val pos = list.indexOf(`object`)
            binding.viewPager.currentItem = pos
        }

        override fun onPageScrollStateChanged(state: Int) {}
        override fun onPageScrolled(position: Int, offset: Float, offsetPixels: Int) {}

        override fun onPageSelected(position: Int) {
            this.position = position
            selectedModel = list[position]

            if (isEmployer) {
                when (position) {
                    1 -> statusBarColor(R.color._FAF0D6)
                    2 -> statusBarColor(R.color._F5D5F3)
                    else -> statusBarColor(R.color._E3F8F5)
                }
            } else {
                when (position) {
                    1 -> statusBarColor(R.color._E3F8F5)
                    2 -> statusBarColor(R.color._FAF0D6)
                    else -> statusBarColor(R.color._F5D5F3)
                }
            }
        }

        private fun goToNextScreen() {
            dialog.dismiss()
            if (isEmployer) {
                startActivity(
                    Intent(this, SignupEmployerActivity::class.java)
                        .putExtra(Constants.INTENT_KEY_DATA, "Intro")
                )
            } else {
                startActivity(
                    Intent(this, SignupWorkerActivity::class.java)
                        .putExtra(Constants.INTENT_KEY_DATA, "Intro")
                )
            }
            startAct(this)
        }
    }
