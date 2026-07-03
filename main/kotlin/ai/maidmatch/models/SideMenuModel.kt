package ai.maidmatch.models

import ai.maidmatch.utils.SettingsMenuAction

data class SideMenuModel(
                         val name: String,
                         val desc :String,
                         val icon: Int,
                         val action: SettingsMenuAction
) : BaseModel()