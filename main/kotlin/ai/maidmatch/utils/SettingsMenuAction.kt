package ai.maidmatch.utils


sealed class SettingsMenuAction {
    data object Notifications : SettingsMenuAction()
    data object Language : SettingsMenuAction()
    data object Logout : SettingsMenuAction()
    data object OurServices : SettingsMenuAction()
    data object Feedback : SettingsMenuAction()
    data object Settings : SettingsMenuAction()

    data object Scan : SettingsMenuAction()
    data object AboutUs : SettingsMenuAction()
    data object MyAccount : SettingsMenuAction()
    data object Address : SettingsMenuAction()
    data object CheckIn : SettingsMenuAction()

}