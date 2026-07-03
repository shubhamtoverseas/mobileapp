package ai.maidmatch.models


data class DocumentItem(
    val title: String,
    val status: Any,
    val ptDocumentStatus:Any,
    val statusTextColor: Int,
    val statusBgColor: Int, // Use color resource ID
    // Add these two new optional properties
    val textColor: Int = 0,
    val bgColor: Int = 0
)
