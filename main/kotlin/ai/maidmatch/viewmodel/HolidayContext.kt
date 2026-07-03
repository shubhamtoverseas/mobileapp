package ai.maidmatch.viewmodel

import ai.maidmatch.base.BaseActivity
import ai.maidmatch.enums.HolidayTrigger
data class HolidayContext(
    val country: String,
    val currentState: BaseActivity.UserLocationState, // ✅ FIXED
    val lastState: BaseActivity.UserLocationState?,
    val originalState: BaseActivity.UserLocationState,
    val profileStatus: Int,
    val trigger: HolidayTrigger
)