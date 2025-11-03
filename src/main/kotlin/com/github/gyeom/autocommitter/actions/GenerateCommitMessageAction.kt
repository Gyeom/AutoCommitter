package com.github.gyeom.autocommitter.actions

import com.github.gyeom.autocommitter.services.DiffAnalyzerService
import com.github.gyeom.autocommitter.services.MessageGeneratorService
import com.github.gyeom.autocommitter.ui.CommitMessageSuggestionDialog
import com.intellij.icons.AllIcons
import com.intellij.openapi.actionSystem.AnAction
import com.intellij.openapi.actionSystem.AnActionEvent
import com.intellij.openapi.components.service
import com.intellij.openapi.diagnostic.Logger
import com.intellij.openapi.progress.ProgressIndicator
import com.intellij.openapi.progress.ProgressManager
import com.intellij.openapi.progress.Task
import com.intellij.openapi.project.DumbAware
import com.intellij.openapi.project.Project
import com.intellij.openapi.ui.Messages
import com.intellij.openapi.vcs.VcsDataKeys
import com.intellij.openapi.vcs.ui.CommitMessage
import git4idea.repo.GitRepositoryManager

class GenerateCommitMessageAction : AnAction(
    "Generate Commit Message",
    "Generate commit message based on git diff",
    AllIcons.Actions.SuggestedRefactoringBulb
), DumbAware {

    companion object {
        private val LOG = Logger.getInstance(GenerateCommitMessageAction::class.java)
    }

    override fun actionPerformed(e: AnActionEvent) {
        LOG.info("AutoCommitter action triggered")

        val project = e.project
        if (project == null) {
            LOG.warn("Project is null")
            return
        }

        // For testing - show dialog even without commit message control
        val commitMessageControl = e.getData(VcsDataKeys.COMMIT_MESSAGE_CONTROL) as? CommitMessage
        if (commitMessageControl == null) {
            LOG.info("CommitMessage control not found, showing test dialog")
            // Show test dialog to confirm action is working
            val testMessage = "AutoCommitter is working!\n\nThe action is triggered correctly, but cannot access the commit message field.\n\nYou can still use the plugin by:\n1. Opening a commit dialog (Cmd/Ctrl + K)\n2. Using the keyboard shortcut (Alt+G)"
            Messages.showInfoMessage(project, testMessage, "AutoCommitter Test")

            // Try to generate a test message anyway
            testGenerateMessage(project)
            return
        }

        // Get Git repository
        val repositoryManager = GitRepositoryManager.getInstance(project)
        val repository = repositoryManager.repositories.firstOrNull()

        if (repository == null) {
            LOG.error("No Git repository found")
            Messages.showErrorDialog(project, "No Git repository found", "AutoCommitter")
            return
        }

        LOG.info("Repository found: ${repository.root.path}")

        // Run diff analysis in background
        ProgressManager.getInstance().run(object : Task.Backgroundable(
            project,
            "Generating Commit Message...",
            false
        ) {
            override fun run(indicator: ProgressIndicator) {
                try {
                    indicator.text = "Analyzing changes..."
                    val diffAnalyzer = project.service<DiffAnalyzerService>()
                    val changes = diffAnalyzer.analyzeChanges(repository)

                    if (changes.isEmpty()) {
                        Messages.showInfoMessage(
                            project,
                            "No changes detected to generate commit message",
                            "AutoCommitter"
                        )
                        return
                    }

                    indicator.text = "Generating suggestions..."
                    val messageGenerator = project.service<MessageGeneratorService>()
                    val suggestions = messageGenerator.generateMessages(changes)

                    // Show suggestions dialog in EDT
                    invokeLater {
                        val dialog = CommitMessageSuggestionDialog(
                            project,
                            suggestions
                        ) { selectedMessage ->
                            commitMessageControl.setCommitMessage(selectedMessage)
                        }
                        dialog.show()
                    }

                } catch (ex: Exception) {
                    Messages.showErrorDialog(
                        project,
                        "Failed to generate commit message: ${ex.message}",
                        "AutoCommitter"
                    )
                }
            }
        })
    }

    override fun update(e: AnActionEvent) {
        val project = e.project
        val commitMessageControl = e.getData(VcsDataKeys.COMMIT_MESSAGE_CONTROL)

        // More lenient visibility - show if project exists
        val isVisible = project != null
        val isEnabled = project != null && commitMessageControl != null

        e.presentation.isVisible = isVisible
        e.presentation.isEnabled = isEnabled

        LOG.debug("AutoCommitter action update - visible: $isVisible, enabled: $isEnabled")

        // Always set icon to ensure it's visible
        e.presentation.icon = AllIcons.Actions.SuggestedRefactoringBulb
    }

    private fun invokeLater(runnable: () -> Unit) {
        com.intellij.openapi.application.ApplicationManager.getApplication().invokeLater(runnable)
    }

    private fun testGenerateMessage(project: Project) {
        val repositoryManager = GitRepositoryManager.getInstance(project)
        val repository = repositoryManager.repositories.firstOrNull()

        if (repository == null) {
            LOG.error("No Git repository found")
            Messages.showErrorDialog(project, "No Git repository found", "AutoCommitter")
            return
        }

        ProgressManager.getInstance().run(object : Task.Backgroundable(
            project,
            "Testing AutoCommitter...",
            false
        ) {
            override fun run(indicator: ProgressIndicator) {
                try {
                    indicator.text = "Analyzing changes..."
                    val diffAnalyzer = project.service<DiffAnalyzerService>()
                    val changes = diffAnalyzer.analyzeChanges(repository)

                    val message = if (changes.isEmpty()) {
                        "No changes detected in the repository"
                    } else {
                        "Found ${changes.size} changed file(s):\n" +
                        changes.joinToString("\n") { "- ${it.filePath}: +${it.additions} -${it.deletions}" }
                    }

                    indicator.text = "Generating test suggestions..."
                    val messageGenerator = project.service<MessageGeneratorService>()
                    val suggestions = messageGenerator.generateMessages(changes)

                    invokeLater {
                        val resultMessage = """
                            |AutoCommitter Test Results:
                            |
                            |$message
                            |
                            |Generated suggestions:
                            |${suggestions.joinToString("\n") { "• $it" }}
                        """.trimMargin()

                        Messages.showInfoMessage(project, resultMessage, "AutoCommitter Test Results")
                    }
                } catch (ex: Exception) {
                    LOG.error("Test failed", ex)
                    Messages.showErrorDialog(
                        project,
                        "Test failed: ${ex.message}",
                        "AutoCommitter Error"
                    )
                }
            }
        })
    }
}