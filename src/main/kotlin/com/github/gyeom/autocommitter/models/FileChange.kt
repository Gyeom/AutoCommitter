package com.github.gyeom.autocommitter.models

data class FileChange(
    val type: Type,
    val content: String,
    val lineNumber: Int?
) {
    enum class Type {
        ADDITION,
        DELETION,
        CONTEXT,
        MODIFICATION
    }

    fun isSignificant(): Boolean {
        // Filter out trivial changes like whitespace-only modifications
        val trimmedContent = content.trim()
        return trimmedContent.isNotEmpty() &&
               !trimmedContent.matches(Regex("^[\\s{}()\\[\\]]+$"))
    }

    fun getDescription(): String {
        return when (type) {
            Type.ADDITION -> "Added: $content"
            Type.DELETION -> "Removed: $content"
            Type.CONTEXT -> content
            Type.MODIFICATION -> "Modified: $content"
        }
    }
}