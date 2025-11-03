package com.github.gyeom.autocommitter.models

data class ChangeInfo(
    val filePath: String,
    val fileType: String,
    val additions: Int,
    val deletions: Int,
    val changes: List<FileChange>,
    val staged: Boolean
) {
    fun getSummary(): String {
        return "$filePath: +$additions -$deletions"
    }

    fun getChangeType(): String {
        return when {
            deletions == 0 && additions > 0 -> "Added"
            additions == 0 && deletions > 0 -> "Deleted"
            additions > deletions -> "Modified (mostly additions)"
            deletions > additions -> "Modified (mostly deletions)"
            else -> "Modified"
        }
    }
}