package com.github.gyeom.autocommitter.actions

import com.github.gyeom.autocommitter.services.DiffAnalyzerService
import com.github.gyeom.autocommitter.services.MessageGeneratorService
import com.github.gyeom.autocommitter.ui.CommitMessageSuggestionDialog
import com.intellij.icons.AllIcons
import com.intellij.openapi.actionSystem.AnAction
import com.intellij.openapi.actionSystem.AnActionEvent
import com.intellij.openapi.actionSystem.CommonDataKeys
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
import com.intellij.vcs.commit.CommitWorkflowUi
import git4idea.repo.GitRepositoryManager

/**
 * Action specifically for the commit dialog
 */
class CommitDialogAction : AnAction(
    "AI Generate",
    "Generate commit message with AI",
    AllIcons.Actions.SuggestedRefactoringBulb
), DumbAware {

    companion object {
        private val LOG = Logger.getInstance(CommitDialogAction::class.java)
    }

    override fun actionPerformed(e: AnActionEvent) {
        LOG.info("CommitDialogAction triggered")

        val project = e.project
        if (project == null) {
            LOG.warn("Project is null")
            return
        }

        // Try multiple ways to get commit message field
        val commitMessage = findCommitMessage(e)
        if (commitMessage == null) {
            LOG.warn("Could not find commit message field")
            // Show dialog anyway for testing
            generateAndShowSuggestions(project, null)
            return
        }

        generateAndShowSuggestions(project) { message ->
            commitMessage.setCommitMessage(message)
        }
    }

    private fun findCommitMessage(e: AnActionEvent): CommitMessage? {
        // Try standard way
        e.getData(VcsDataKeys.COMMIT_MESSAGE_CONTROL)?.let {
            LOG.info("Found commit message via COMMIT_MESSAGE_CONTROL")
            return it as? CommitMessage
        }

        // Try via CommitWorkflowUi
        e.getData(VcsDataKeys.COMMIT_WORKFLOW_UI)?.let { workflowUi ->
            if (workflowUi is CommitWorkflowUi) {
                LOG.info("Found commit message via CommitWorkflowUi")
                val messageUi = workflowUi.commitMessageUi
                if (messageUi is CommitMessage) {
                    return messageUi
                }
            }
        }

        // Try via CheckinProjectPanel
        e.getData(VcsDataKeys.COMMIT_MESSAGE_CONTROL)?.let {
            LOG.info("Found commit message via CheckinProjectPanel")
            return it as? CommitMessage
        }

        LOG.warn("Could not find commit message through any method")
        return null
    }

    private fun generateAndShowSuggestions(
        project: Project,
        onSelect: ((String) -> Unit)? = null
    ) {
        val repositoryManager = GitRepositoryManager.getInstance(project)
        val repository = repositoryManager.repositories.firstOrNull()

        if (repository == null) {
            LOG.error("No Git repository found")
            Messages.showErrorDialog(project, "No Git repository found", "AutoCommitter")
            return
        }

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

                    invokeLater {
                        if (onSelect != null) {
                            val dialog = CommitMessageSuggestionDialog(
                                project,
                                suggestions,
                                onSelect
                            )
                            dialog.show()
                        } else {
                            // Just show the suggestions for testing
                            val message = suggestions.joinToString("\n\n") { "• $it" }
                            Messages.showInfoMessage(
                                project,
                                "Generated suggestions:\n\n$message",
                                "AutoCommitter"
                            )
                        }
                    }

                } catch (ex: Exception) {
                    LOG.error("Failed to generate commit message", ex)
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
        val isEnabled = project != null

        e.presentation.isVisible = true
        e.presentation.isEnabled = isEnabled

        // Always show icon
        e.presentation.icon = AllIcons.Actions.SuggestedRefactoringBulb

        LOG.debug("CommitDialogAction update - enabled: $isEnabled")
    }

    private fun invokeLater(runnable: () -> Unit) {
        com.intellij.openapi.application.ApplicationManager.getApplication().invokeLater(runnable)
    }
}