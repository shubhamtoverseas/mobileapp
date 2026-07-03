package ai.maidmatch.`object`

import ai.maidmatch.BuildConfig

const val TAG = "MaidMatch"
object Constants {

    // Backend URLs are per-flavor (AN-21) so a staging build can target staging infrastructure
    // instead of production. Values come from buildConfigField in app/build.gradle.kts.
    const val BASE_URL = BuildConfig.BASE_URL

    const val CHAT_URL = BuildConfig.CHAT_URL

    // Chat service lives on CHAT_URL (a different host than BASE_URL), so its endpoints are passed
    // to Retrofit via @Url built from these paths instead of being baseUrl-relative (AN-22).
    const val CHAT_PATH_MESSAGE_LIST = "chats/message-list-app"
    const val CHAT_PATH_UNREAD_COUNT = "chats/unread-message-count"
    const val CHAT_PATH_CONVERSATION_LIST = "chats/conversation-list-app"
    const val CHAT_PATH_CREATE_CONVERSATION = "chats/create-conversation"
    const val CHAT_PATH_FEEDBACK = "chat_feedback"
    const val API_KEY = BuildConfig.API_KEY

    const val TEMP_IMAGE_PROFILE = ""

    const val HOST_TYPE = BuildConfig.HOST_TYPE

    const val GPS_COUNTRY_ISD_CODE = "country_isd_code"
    const val GPS_COUNTRY_CODE = "country_code"

    // The backend returns the "set your profile to Public" gate message already localized, and its
    // wording differs from our string resources — so detecting it by matching a single English
    // literal silently failed for every non-English locale (e.g. Indonesian showed a plain alert
    // instead of the styled "Got it!" dialog). Match the known localized server variants instead,
    // using a stable substring of each so minor punctuation/wording tweaks don't break detection.
    // NOTE: the durable fix is a stable status code from the API; extend this list as new locales
    // are confirmed (zh-rHK / zh-rCN server strings still needed).
    private val PROFILE_PUBLIC_GATE_MESSAGE_FRAGMENTS = listOf(
        "to match with Employers",          // en
        "dicocokkan dengan majikan",        // id / in
    )

    /** True when [message] is the server's "set your profile to Public" gate, in any known locale. */
    fun isProfilePublicGateMessage(message: String?): Boolean {
        val msg = message?.trim().orEmpty()
        if (msg.isEmpty()) return false
        return PROFILE_PUBLIC_GATE_MESSAGE_FRAGMENTS.any { msg.contains(it, ignoreCase = true) }
    }

    //paging for per page
    const val PAGE: Int = 10
    /*Headers*/
    const val OS = "android"
    const val VERSION = "1.0.0"
    const val OVERSEAS = "overseas"
    const val LOGIN = "login"
    const val SIGN_UP = "signup"
    const val PRIVACY_POLICY = "privacy-policy"
    const val TERMS_CONDITIONS = "terms-conditions"
    const val ABOUT_US = "about-us"
    const val OUR_SERVICES = "our-services"
    const val FRQ_ASK_QUE = "faqs"

    /*Miscellaneous*/
    const val FORMATE_dd_MMMM_yyyy: String = "d MMMM yyyy"
    //for now the app will be available only in india
   // const val countryCode: String = "+852"
    /*Date time format*/
    const val DATE_FORMAT_MMMM_YYYY = "MMMM yyyy"
    const val DATE_FORMAT_YYYY_MM = "yyyy-MM"

    @JvmStatic
    val DATE_FORMAT_HH_MM_A = "hh:mm a"

    @JvmStatic
    val DATE_FORMAT_yyyy_mm_dd = "yyyy-MM-dd"

    @JvmStatic
    val DATE_FORMAT_dd_MM_yy = "dd/MM/yy"

    @JvmStatic
    val DATE_FORMAT_dd_MMMM_yyyy = "d MMMM yyyy"

    @JvmStatic
    val DATE_FORMAT_dd_MMM_yyyy = "d MMM yyyy"

    @JvmStatic
    val DATE_FORMAT_MONGO_DB = "yyyy-MM-dd'T'HH:mm:ss.SSS'Z'"

    @JvmStatic
    val DATE_FORMAT_dd_MM_yyyy = "dd/MM/yyyy"

    @JvmStatic
    val DATE_FORMAT_EEEE_dd_MMMM_yyyy = "EEE, dd MMMM yyyy"

    @JvmStatic
    val DATE_FORMAT_EEEE_dd_MMM = "EEE, dd MMM"

    @JvmStatic
    val DATE_FORMAT_dd_MMM = "dd MMM"

    @JvmStatic
    val DATE_FORMAT_MMMM_dd = "MMMM dd"

    @JvmStatic
    val DATE_FORMAT_dd_MMMM = "dd MMMM"

    @JvmStatic
    val DATE_FORMAT_yyyy_mm_dd_HH_mm_ss = "yyyy-MM-dd HH:mm"

    const val DATE_FORMAT_EEEE_dd_MMM_hh_mm_a = "EEE, d MMM yyyy '·' h:mm a"
    const val DATE_FORMAT_EEEE_dd_MMM_yy_a_hh_mm =  "EEE, yyyy年M月d日 '·' ah:mm"
    const val DATE_FORMAT_EEEE_d_MMM_yyyy_hh_mm =  "EEE, d MMM yyyy '·' HH.mm"

    const val DATE_FORMAT_MMM_YYYY = "MMM yyyy"

    @JvmStatic
    val DATE_FORMAT_yyyy_mm_dd_HH_mm = "yyyy-MM-dd HH:mm"

    /*=========================================== Intent Keys =============================================================*/
    const val INTENT_KEY_DATA = "response"
    const val INTENT_KEY_DATA_TWO = "data_two"
    const val INTENT_KEY_DATA_THREE = "data_three"
    const val INTENT_KEY_DATA_FOUR = "data_four"
    const val INTENT_KEY_DATA_FIVE = "data_five"
    const val INTENT_KEY_DATA_SIX = "data_six"
    const val INTENT_KEY_DATA_SEVEN = "data_seven"
    const val INTENT_KEY_DATA_EIGHT = "data_eight"
    const val INTENT_KEY_DATA_NINE = "data_nine"
    const val INTENT_KEY_DATA_TEN = "data_ten"
    const val INTENT_KEY_EXP_NUMBER = "exp_number"
    const val INTENT_KEY_SUPPRESS_WORKER_POPUP = "suppress_worker_popup"

    const val PASSPORT_LOST_REASON = "passport_lost_reason"

    const val SIGN_UP_JOB_OFFER = "sign_up_job_offer"
    const val AUTO_LOCATE = "auto_locate"
    const val CHECK_IN_SOCKET_ROOM = "check_in_socket_room"
    const val KEY_ORIGINAL_LOCAL = "wasOriginallyLocal"   // Immutable
    const val KEY_CURRENT_LOCAL = "isNowLocal"            // Mutable
    const val KEY_NOTIFICATION_CHAT = "notification_chats"
    const val KEY_HAS_SET_ORIGIN = "hasSetOrigin"
    const val KEY_SCROLL_TO_EXPERIENCE = "scrollToExperience"
     const val KEY_HAS_SHOWN_GO_HOLIDAY = "has_shown_go_holiday"
     const val KEY_HAS_SHOWN_WELCOME_BACK_LOCAL = "has_shown_welcome_back_local"
     const val KEY_HAS_SHOWN_WELCOME_BACK_OVERSEAS = "has_shown_welcome_back_overseas"

    const val KEY_ORIGINAL_LOCATION_STATE = "key_original_location_state"
    const val KEY_LAST_LOCATION_STATE = "key_last_location_state"

    const val CHECKIN_AGENCY_NAME = "check_in_agency_name"
    const val CHECKIN_BRANCH_NAME = "check_in_branch_name"
    const val CHECKIN_BRANCH_ADDRESS = "check_in_branch_address"
    const val CHECK_IN_BRANCH_ID = "check_in_branch_id"
    const val CHECK_IN_ID = "id"
    const val CHECK_IN_QR_ID = "qr_id"

    const val CHECKIN_END_TIME = "CHECKIN_END_TIME"
    const val WARNING_SHOWN = "WARNING_SHOWN"

    const val TOTAL_DURATION = 60 * 60 * 1000L // 1 hour in millis
    const val WARNING_TIME = 10 * 60 * 1000L  // 10 minutes in millis

    const val CHECKIN_CHANNEL = "CHECKIN_TIMER"
    const val CHECKIN_NOTIFICATION_ID = 2001
    const val WARNING_NOTIFICATION_ID = 2002
    const val NEW_JOB_OFFER_ID = "new_job_offer_id"

    const val CONTENT_IMAGE = "image/jpg"

    const val PDF_TYPE = ".pdf"

    const val SUCCESS = 200
    const val BAD_REQUEST = 400
    const val UNAUTHORIZED = 440
    const val NOT_FOUND = 404   //if any response which we request is not
    const val SERVER_ERROR = 500
    const val RELOAD_API = 403
    const val REFRESH_TOKEN = 401
    const val SERVICE_UNAVAILABLE = 503

    const val PREFERENCE_KEY_USER_ID = "user_id"
    const val PREFERENCE_KEY_DEVICE_TOKEN = "device_token"
    const val PREFERENCE_KEY_USER_TOKEN = "user_token"
    const val PREFERENCE_KEY_USER_IMAGE = "user_image"

    const val PREFERENCE_KEY_USER_NAME = "user_name"
    const val PREFERENCE_KEY_SUR_NAME = "sur_name"
    const val PREFERENCE_KEY_USER_EMAIL = "user_email"
    const val PREFERENCE_KEY_USER_MOBILE = "user_mobile"
    const val PREFERENCE_KEY_USER_ROLE = "user_role"
    const val PREFERENCE_KEY_HELPER_ROLE = "helper_role"
    const val PREFERENCE_KEY_ID = "id"
    const val PREFERENCE_KEY_USER_DATA = "user_data"
    const val PREFERENCE_KEY_EMPLOYEE_STATUS = "Employee_Status"
    const val PREFERENCE_KEY_ADDRESS_ID = "address_id"
    const val PREFERENCE_KEY_ADDRESS = "address"
    const val PREFERENCE_KEY_NATIONALITY = "nationality"
    const val PREFERENCE_KEY_USER_LOGIN_TYPE = "login_type"

    const val PREFERENCE_KEY_COUNTRY_CODE_NAME = "country_code_name"


    const val PREFERENCE_KEY_TOTAL_DURATION = "check_in_total_duration"
    const val PREFERENCE_KEY_IS_LOGGED_IN = "is_user_logged_in"
    const val PREFERENCE_KEY_PROFILE_UPDATE = "profile_update"
    const val PREFERENCE_KEY_LOGIN_STEP = "login_step"
    const val PREFERENCE_KEY_PARTNER_REGISTRATION = "partner_registration"
    const val PREFERENCE_KEY_USER_NOTIFICATION = "user_Notification"
    const val PREFERENCE_KEY_USER_LANGUAGE_CODE = "user_Language_code"
    const val PREFERENCE_KEY_FROM_SIGNUP = "from_sign_up"
    const val PREFERENCE_KEY_PROFILE_STATUS = "profile_status"

    const val PREFERENCE_KEY_USER_IS_OVERSEAS = "IsOverseas"
    const val PREFERENCE_KEY_USER_IS_OVERSEAS_APPROVE_SPOTLIGHT = "IsOverseasApproveSpotLight"
    const val PREFERENCE_KEY_USER_IS_INTRO_COMPLETE = "IsIntroComplete"
    const val PREFERENCE_KEY_USER_IS_INTRO_MATCHED = "IsMatchedIntroComplete"
    const val PREFERENCE_KEY_USER_IS_GOOGLE_CONNECTED = "is_google_connected"
    const val PREFERENCE_KEY_USER_IS_FACEBOOK_CONNECTED = "is_facebook_connected"
    const val PREFERENCE_KEY_USER_SOCIAL_DISCONNECT = "is_social_disconnect"
    const val PREFERENCE_PROFILE_STATUS ="profile_status"
    const val PREFERENCE_WORKER_STATUS ="worker_status"
    const val PREFERENCE_WORKER_STATUS_ID ="worker_status_id"
    const val PREFERENCE_EMPLOYER_BRANCH_OFFICE ="employer_branch_office"
    const val PREFERENCE_WORKER_POPUP_SHOWN ="worker_popup_shown"
    const val PREFERENCE_FIRST_TIME_INSTALL ="first_time_install"
    const val PREFERENCE_FIRST_TIME_RUN ="first_time_run"
    const val IMAGE_DIRECTORY_NAME = "MaidMatch"


    //static language code
    const val ENGLISH_CODE: String = "en"
    const val TRADITIONAL_CHINESE_CODE: String = "zh-HK"
    const val SIMPLIFIED_CHINESE_CODE: String = "zh-CN"

    //back-end code
    const val TRADITIONAL_CHINESE_API_CODE: String = "zh_HK"
    const val INDONESIAN_API_CODE: String = "id"
    const val SIMPLIFIED_CHINESE_API_CODE: String = "zh_CN"
    const val INDONESIAN_BACKEND_CODE: String = "in"
    const val EN_TRADE: String = "繁體"
    const val EN_SIMPLIFIED: String = "简体"

    //Role code
    const val EMPLOYEE: Int = 3
    const val HELPER: Int = 4
    const val EMPLOYER: Int = 2


    const val CUSTOMER_SERVICE: String = "customer_service"
    const val REPORT: String = "report_a_bug"
    const val OTHER: String = "other"

    /*chat type*/

    const val CHAT_TOKEN = "token"
    const val CHAT_BODY_CONTENT = "body"
    const val CHAT_CONVERSATION_ID = "conversation_sid"
    const val CHAT_JOIN_ROOM_EVENT = "join_room"
    const val CHAT_SEND_MESSAGE_EVENT = "send_message"
    const val CHAT_RECEIVE_MESSAGE = "receive_message"
    const val CHAT_DELETE_MESSAGE_EVENT = "delete_message"
    const val CHAT_READ_ALL_MESSAGES_EVENT = "chat_message_read"

    const val CHECK_IN_EVENT = "branch_checkin"
  //  const val CHECK_OUT_EVENT = "branch_checkout"
    const val CHAT_ACTION = "action"
    const val CHAT_TYPE = "message_type"
    const val CHAT_PLATFORM = "platform"
    const val CHAT_MEDIA_TYPE = "media_type"
    const val CHAT_MEDIA_LINK = "media_link"
    const val CHAT_MESSAGE_ID = "message_id"
    /*media type*/
    const val MEDIA_TYPE_TEXT = "text"
    const val MEDIA_TYPE_IMAGE = "image"
    const val MEDIA_TYPE_FILE = "file"

    const val MESSAGE_TYPE_JOB_DETAIL = "job"
    const val MESSAGE_TYPE_TEMPLATE = "template"
    const val MESSAGE_TYPE_WORKER_DETAIL = "worker"
    const val MESSAGE_TYPE_ACTION_REQUIRED = "action_required"

    const val NOT_COMPLETE = "Not Complete"
    const val IN_COMPLETE = "in_complete"
    const val IN_REVIEW = "in_review"
    const val UPLOADED = "uploaded"

    const val ACTION_REQUIRED = "Action Required"


    const val TITLE_NBI_CLEARANCE = "NBI Clearance"
    const val TITLE_PHIL_HEALTH = "PhilHealth"
    const val TITLE_PAG_IBIG = "Pag-IBIG"
    const val TITLE_PDOS = "PDOS"
    const val TITLE_OWWA = "OWWA"
    const val TITLE_OEC = "OEC"

    const val TITLE_PEOS = "PEOS Certificate"
    const val TITLE_TESDA = "TESDA"
    const val DATA_PEOS = "Pre-Employment Orientation Seminar (PEOS)"

    const val PATH_E_REGISTRATION = "overseas-doc/eregistration"
    const val PATH_PEOS = "overseas-doc/peos"
    const val PATH_TESDA = "overseas-doc/tesda"

    // Indonesian documents paths and image file names
    const val PATH_PASSPORT = "overseas-doc/passport"
    const val PATH_INDONESIAN_ID = "overseas-doc/indonesian-id"
    const val PATH_BIRTH_CERTIFICATE = "overseas-doc/birth-certificate"
    const val PATH_FAMILY_CERTIFICATE = "overseas-doc/family-certificate"
    const val PATH_EDUCATION_CERTIFICATE = "overseas-doc/education-certificate"

    const val IMAGE_INDONESIAN_PASSPORT= "images/indonesian_passport.png"
    const val IMAGE_INDONESIAN_ID = "images/indonesian_id.png"
    const val IMAGE_BIRTH_CERTIFICATE = "images/birth_certificate.png"
    const val IMAGE_FAMILY_CERTIFICATE = "images/family_certificate.png"
    const val IMAGE_EDUCATION_CERTIFICATE = "images/education_certificate.png"

    const val IMAGE_E_REGISTRATION = "images/e_registration.png"
    const val IMAGE_PEOS = "images/peos_certificate.png"
    const val IMAGE_TESDA = "images/tesda_certificate.png"

    /*Notification type*/
    const val NOTIFICATION_TYPE = "notification_type"
    const val NOTIFICATION_DATA = "notification_data"

}
