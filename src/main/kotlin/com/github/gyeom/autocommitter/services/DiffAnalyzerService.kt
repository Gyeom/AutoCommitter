package com.github.gyeom.autocommitter.services

import com.github.gyeom.autocommitter.models.ChangeInfo
import com.github.gyeom.autocommitter.models.FileChange
import com.intellij.openapi.components.Service
import com.intellij.openapi.project.Project
import git4idea.commands.Git
import git4idea.commands.GitCommand
import git4idea.commands.GitLineHandler
import git4idea.repo.GitRepository

@Service(Service.Level.PROJECT)
class DiffAnalyzerService(private val project: Project) {

    fun analyzeChanges(repository: GitRepository): List<ChangeInfo> {
        val changes = mutableListOf<ChangeInfo>()

        // Get staged changes
        val stagedDiff = getDiff(repository, true)
        if (stagedDiff.isNotEmpty()) {
            changes.addAll(parseDiff(stagedDiff, true))
        }

        // Get unstaged changes
        val unstagedDiff = getDiff(repository, false)
        if (unstagedDiff.isNotEmpty()) {
            changes.addAll(parseDiff(unstagedDiff, false))
        }

        return changes
    }

    private fun getDiff(repository: GitRepository, staged: Boolean): String {
        val handler = GitLineHandler(project, repository.root, GitCommand.DIFF)

        if (staged) {
            handler.addParameters("--cached")
        }

        handler.addParameters("--unified=3")
        handler.setSilent(true)

        val result = Git.getInstance().runCommand(handler)
        return if (result.success()) {
            result.outputAsJoinedString
        } else {
            ""
        }
    }

    private fun parseDiff(diff: String, staged: Boolean): List<ChangeInfo> {
        val changes = mutableListOf<ChangeInfo>()
        val lines = diff.lines()
        var currentFile: String? = null
        var additions = 0
        var deletions = 0
        val fileChanges = mutableListOf<FileChange>()

        for (line in lines) {
            when {
                line.startsWith("diff --git") -> {
                    // Save previous file info if exists
                    currentFile?.let {
                        changes.add(
                            ChangeInfo(
                                filePath = it,
                                fileType = getFileType(it),
                                additions = additions,
                                deletions = deletions,
                                changes = fileChanges.toList(),
                                staged = staged
                            )
                        )
                    }

                    // Parse new file
                    val parts = line.split(" ")
                    currentFile = parts.lastOrNull()?.removePrefix("b/")
                    additions = 0
                    deletions = 0
                    fileChanges.clear()
                }

                line.startsWith("+++") -> {
                    // New file path
                    if (currentFile == null) {
                        currentFile = line.removePrefix("+++ b/")
                    }
                }

                line.startsWith("+") && !line.startsWith("+++") -> {
                    additions++
                    fileChanges.add(
                        FileChange(
                            type = FileChange.Type.ADDITION,
                            content = line.substring(1),
                            lineNumber = null
                        )
                    )
                }

                line.startsWith("-") && !line.startsWith("---") -> {
                    deletions++
                    fileChanges.add(
                        FileChange(
                            type = FileChange.Type.DELETION,
                            content = line.substring(1),
                            lineNumber = null
                        )
                    )
                }

                line.startsWith("@@") -> {
                    // Parse line numbers from hunk header
                    val hunkPattern = Regex("""@@ -(\d+),?(\d+)? \+(\d+),?(\d+)? @@""")
                    hunkPattern.find(line)?.let { match ->
                        val newLineStart = match.groupValues[3].toIntOrNull() ?: 0
                        fileChanges.add(
                            FileChange(
                                type = FileChange.Type.CONTEXT,
                                content = "Line ${newLineStart}: ${line.substringAfter("@@").trim()}",
                                lineNumber = newLineStart
                            )
                        )
                    }
                }
            }
        }

        // Don't forget the last file
        currentFile?.let {
            changes.add(
                ChangeInfo(
                    filePath = it,
                    fileType = getFileType(it),
                    additions = additions,
                    deletions = deletions,
                    changes = fileChanges.toList(),
                    staged = staged
                )
            )
        }

        return changes
    }

    private fun getFileType(filePath: String): String {
        return when (val extension = filePath.substringAfterLast('.', "")) {
            "kt", "kts" -> "Kotlin"
            "java" -> "Java"
            "py" -> "Python"
            "js", "jsx" -> "JavaScript"
            "ts", "tsx" -> "TypeScript"
            "cpp", "cc", "cxx" -> "C++"
            "c" -> "C"
            "cs" -> "C#"
            "go" -> "Go"
            "rs" -> "Rust"
            "rb" -> "Ruby"
            "php" -> "PHP"
            "swift" -> "Swift"
            "xml" -> "XML"
            "json" -> "JSON"
            "yml", "yaml" -> "YAML"
            "md" -> "Markdown"
            "html", "htm" -> "HTML"
            "css", "scss", "sass" -> "CSS"
            "sql" -> "SQL"
            "sh", "bash" -> "Shell"
            else -> extension.uppercase()
        }
    }
}