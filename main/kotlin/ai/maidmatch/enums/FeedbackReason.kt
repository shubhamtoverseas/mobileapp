package ai.maidmatch.enums

enum class FeedbackReason(val key: String) {
    CustomerService("customer_service"),
    Report("report_a_bug"),
    Other("other");
    companion object {
        fun fromKey(key: String): FeedbackReason? {
            return entries.find { it.key == key }
        }
    }
}
