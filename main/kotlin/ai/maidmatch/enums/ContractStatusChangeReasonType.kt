package ai.maidmatch.enums

enum class ContractStatusChangeReasonType(val code: Int, val apiValue: String) {
    CONTRACT_TERMINATED(1, "contract_terminated_or_about_to_terminate"),
    NOT_CURRENT_EMPLOYER(2, "not_my_current_employer"),
    OTHER(3, "other");

    companion object {
        fun fromCode(code: Int): ContractStatusChangeReasonType? =
        entries.find { it.code == code }
    }
}