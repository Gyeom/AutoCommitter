package com.github.gyeom.autocommitter.extensions

import com.github.gyeom.autocommitter.services.DiffAnalyzerService
import com.github.gyeom.autocommitter.services.MessageGeneratorService
import com.github.gyeom.autocommitter.ui.CommitMessageSuggestionDialog
import com.intellij.icons.AllIcons
import com.intellij.openapi.actionSystem.AnAction
import com.intellij.openapi.actionSystem.AnActionEvent
import com.intellij.openapi.actionSystem.Presentation
import com.intellij.openapi.components.service
import com.intellij.openapi.diagnostic.Logger
import com.intellij.openapi.progress.ProgressIndicator
import com.intellij.openapi.progress.ProgressManager
import com.intellij.openapi.progress.Task
import com.intellij.openapi.project.DumbAware
import com.intellij.openapi.ui.Messages
import com.intellij.openapi.vcs.ui.CommitMessage
import com.intellij.ui.EditorTextField
import git4idea.repo.GitRepositoryManager
import java.awt.event.ActionEvent
import javax.swing.AbstractAction
import javax.swing.Icon
import javax.swing.JButton

/**
 * Provides a button to be added to commit message editor
 */
class CommitMessageProvider {

    companion object {
        private val LOG = Logger.getInstance(CommitMessageProvider::class.java)

        fun createGenerateButton(project: com.intellij.openapi.project.Project, commitMessage: CommitMessage): JButton {

            // Create button with icon only (to save space)
            val icon = AllIcons.Actions.SuggestedRefactoringBulb
            val button = JButton(icon)
            button.toolTipText = "Generate commit message with AI (Alt+G)"
            button.isOpaque = false
            button.isBorderPainted = true
            button.isFocusable = false

            // Add click action
            button.addActionListener { e ->
                LOG.info("Generate button clicked from commit message toolbar")

                val repositoryManager = GitRepositoryManager.getInstance(project)
                val repository = repositoryManager.repositories.firstOrNull()

                if (repository == null) {
                    Messages.showErrorDialog(project, "No Git repository found", "AutoCommitter")
                    return@addActionListener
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

                            // Show suggestions dialog
                            invokeLater {
                                val dialog = CommitMessageSuggestionDialog(
                                    project,
                                    suggestions
                                ) { selectedMessage ->
                                    commitMessage.setCommitMessage(selectedMessage)
                                }
                                dialog.show()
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

            return button
        }

        private fun invokeLater(runnable: () -> Unit) {
            com.intellij.openapi.application.ApplicationManager.getApplication().invokeLater(runnable)
        }
    }
}