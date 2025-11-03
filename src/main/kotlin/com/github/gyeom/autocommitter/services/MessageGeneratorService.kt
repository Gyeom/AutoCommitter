package com.github.gyeom.autocommitter.services

import com.github.gyeom.autocommitter.ai.AIClient
import com.github.gyeom.autocommitter.models.ChangeInfo
import com.github.gyeom.autocommitter.settings.AutoCommitterSettings
import com.github.gyeom.autocommitter.settings.ConventionStyle
import com.intellij.openapi.components.Service
import com.intellij.openapi.diagnostic.Logger
import com.intellij.openapi.project.Project

@Service(Service.Level.PROJECT)
class MessageGeneratorService(private val project: Project) {

    companion object {
        private val LOG = Logger.getInstance(MessageGeneratorService::class.java)
    }

    private val aiClient = AIClient()

    fun generateMessages(changes: List<ChangeInfo>): List<String> {
        val settings = AutoCommitterSettings.instance
        val suggestions = mutableListOf<String>()

        // Try AI generation first if enabled
        if (settings.useAI) {
            LOG.info("AI is enabled. Provider: ${settings.aiProvider}, Model: ${settings.aiModel}")
            try {
                val aiMessage = aiClient.generateMessage(changes, settings)
                if (!aiMessage.isNullOrBlank()) {
                    LOG.info("AI successfully generated message: $aiMessage")
                    // AI로 생성한 메시지를 여러 개 생성 (약간씩 변형)
                    suggestions.add(aiMessage)

                    // AI 메시지가 성공하면 추가 suggestion 생성
                    if (changes.size > 1) {
                        suggestions.add("$aiMessage (${changes.size} files changed)")
                    }

                    // 세 번째 suggestion도 AI 기반으로 생성
                    val shortMessage = if (aiMessage.length > 50) {
                        aiMessage.substring(0, 50) + "..."
                    } else {
                        aiMessage
                    }
                    suggestions.add(shortMessage)

                    // AI가 성공하면 여기서 반환
                    return suggestions.take(3)
                } else {
                    LOG.warn("AI generation returned empty message")
                }
            } catch (e: Exception) {
                LOG.error("Failed to generate message with AI: ${e.message}", e)
            }
        } else {
            LOG.info("AI is disabled or not configured")
        }

        // Fallback to rule-based generation if AI fails or is disabled
        // Analyze changes to determine commit type
        val commitType = determineCommitType(changes)
        val scope = determineScope(changes)
        val description = generateDescription(changes)

        // Generate messages based on convention style
        when (settings.conventionStyle) {
            ConventionStyle.CONVENTIONAL -> {
                suggestions.add(formatConventionalCommit(commitType, scope, description))
                if (settings.useEmoji) {
                    suggestions.add(formatEmojiCommit(commitType, scope, description))
                }
            }
            ConventionStyle.ANGULAR -> {
                suggestions.add(formatAngularCommit(commitType, scope, description))
            }
            ConventionStyle.CUSTOM -> {
                suggestions.add(formatCustomCommit(settings.customTemplate, commitType, scope, description))
            }
            ConventionStyle.NONE -> {
                suggestions.add(description)
            }
        }

        // Add alternative descriptions
        if (changes.size > 1) {
            suggestions.add(generateMultiFileDescription(changes))
        }

        // Generate language-specific message if needed
        if (settings.language == "ko") {
            suggestions.add(generateKoreanMessage(commitType, description))
        }

        return suggestions.take(3) // Return maximum 3 suggestions
    }

    private fun determineCommitType(changes: List<ChangeInfo>): String {
        // Analyze file paths and changes to determine type
        val filePaths = changes.map { it.filePath }

        return when {
            filePaths.all { it.contains("test", ignoreCase = true) } -> "test"
            filePaths.all { it.contains("doc", ignoreCase = true) || it.endsWith(".md") } -> "docs"
            filePaths.any { it.contains(".config") || it.contains("settings") } -> "chore"
            filePaths.any { it.contains("style") || it.endsWith(".css") || it.endsWith(".scss") } -> "style"
            changes.all { it.deletions > it.additions } -> "refactor"
            changes.any { it.filePath.contains("fix", ignoreCase = true) } -> "fix"
            changes.sumOf { it.additions } > changes.sumOf { it.deletions } * 2 -> "feat"
            else -> "update"
        }
    }

    private fun determineScope(changes: List<ChangeInfo>): String? {
        // Extract common module or component name
        val paths = changes.map { it.filePath }

        // Find common directory
        if (paths.isNotEmpty()) {
            val commonPath = paths.reduce { acc, path ->
                acc.commonPrefixWith(path)
            }

            val parts = commonPath.split("/")
            if (parts.size > 1) {
                // Return the most specific common directory
                return parts.lastOrNull {
                    it.isNotEmpty() &&
                    !it.contains(".") &&
                    it != "src" &&
                    it != "main" &&
                    it != "kotlin" &&
                    it != "java"
                }
            }
        }

        return null
    }

    private fun generateDescription(changes: List<ChangeInfo>): String {
        if (changes.size == 1) {
            val change = changes.first()
            val action = when (change.getChangeType()) {
                "Added" -> "add"
                "Deleted" -> "remove"
                else -> "update"
            }
            val fileName = change.filePath.substringAfterLast("/").substringBeforeLast(".")
            return "$action $fileName"
        } else {
            // Multi-file change
            val totalAdditions = changes.sumOf { it.additions }
            val totalDeletions = changes.sumOf { it.deletions }

            return when {
                totalDeletions == 0 -> "add ${changes.size} new files"
                totalAdditions == 0 -> "remove ${changes.size} files"
                totalAdditions > totalDeletions * 2 -> "add new functionality across ${changes.size} files"
                totalDeletions > totalAdditions * 2 -> "refactor and clean up ${changes.size} files"
                else -> "update ${changes.size} files"
            }
        }
    }

    private fun generateMultiFileDescription(changes: List<ChangeInfo>): String {
        val byType = changes.groupBy { it.fileType }

        return if (byType.size == 1) {
            val type = byType.keys.first()
            "update ${changes.size} $type files"
        } else {
            val types = byType.keys.take(2).joinToString(" and ")
            "update $types files"
        }
    }

    private fun formatConventionalCommit(type: String, scope: String?, description: String): String {
        return if (scope != null && AutoCommitterSettings.instance.includeScope) {
            "$type($scope): $description"
        } else {
            "$type: $description"
        }
    }

    private fun formatAngularCommit(type: String, scope: String?, description: String): String {
        // Angular convention is similar to conventional commits
        return formatConventionalCommit(type, scope, description)
    }

    private fun formatEmojiCommit(type: String, scope: String?, description: String): String {
        val emoji = when (type) {
            "feat" -> "✨"
            "fix" -> "🐛"
            "docs" -> "📝"
            "style" -> "💄"
            "refactor" -> "♻️"
            "test" -> "✅"
            "chore" -> "🔧"
            else -> "🔨"
        }

        return if (scope != null && AutoCommitterSettings.instance.includeScope) {
            "$emoji $type($scope): $description"
        } else {
            "$emoji $type: $description"
        }
    }

    private fun formatCustomCommit(template: String, type: String, scope: String?, description: String): String {
        return template
            .replace("{type}", type)
            .replace("{scope}", scope ?: "")
            .replace("{description}", description)
    }

    private fun generateKoreanMessage(type: String, description: String): String {
        val koreanType = when (type) {
            "feat" -> "기능"
            "fix" -> "버그수정"
            "docs" -> "문서"
            "style" -> "스타일"
            "refactor" -> "리팩토링"
            "test" -> "테스트"
            "chore" -> "기타"
            else -> "수정"
        }

        return "$koreanType: $description"
    }
}