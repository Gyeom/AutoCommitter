package com.github.gyeom.autocommitter.ui

import com.github.gyeom.autocommitter.settings.AutoCommitterConfigurable
import com.intellij.icons.AllIcons
import com.intellij.openapi.options.ShowSettingsUtil
import com.intellij.openapi.project.Project
import com.intellij.openapi.ui.DialogWrapper
import com.intellij.ui.components.JBScrollPane
import com.intellij.ui.components.JBTextArea
import com.intellij.util.ui.JBUI
import java.awt.BorderLayout
import java.awt.Dimension
import java.awt.FlowLayout
import javax.swing.*

class CommitMessageSuggestionDialog(
    private val project: Project,
    private val suggestions: List<String>,
    private val onSelect: (String) -> Unit
) : DialogWrapper(project) {

    private var selectedSuggestion: JBTextArea? = null
    private val suggestionPanels = mutableListOf<SuggestionPanel>()

    init {
        title = "AutoCommitter - Select Commit Message"
        init()
    }

    override fun createCenterPanel(): JComponent {
        val mainPanel = JPanel(BorderLayout())

        // Suggestions panel
        val suggestionsPanel = JPanel()
        suggestionsPanel.layout = BoxLayout(suggestionsPanel, BoxLayout.Y_AXIS)

        suggestions.forEachIndexed { index, suggestion ->
            val suggestionPanel = SuggestionPanel(index + 1, suggestion) {
                // Update selection
                suggestionPanels.forEach { it.setSelected(false) }
                it.setSelected(true)
                selectedSuggestion = it.textArea
            }
            suggestionPanels.add(suggestionPanel)
            suggestionsPanel.add(suggestionPanel)
            suggestionsPanel.add(Box.createRigidArea(Dimension(0, 10)))
        }

        // Select first suggestion by default
        if (suggestionPanels.isNotEmpty()) {
            suggestionPanels.first().apply {
                setSelected(true)
                selectedSuggestion = textArea
            }
        }

        val scrollPane = JBScrollPane(suggestionsPanel)
        scrollPane.preferredSize = Dimension(800, 400)
        mainPanel.add(scrollPane, BorderLayout.CENTER)

        // Add settings button at the bottom
        val bottomPanel = JPanel(FlowLayout(FlowLayout.RIGHT))
        val settingsButton = JButton("Settings", AllIcons.General.Settings)
        settingsButton.toolTipText = "Open AutoCommitter settings"
        settingsButton.addActionListener {
            // Close dialog and open settings in background thread
            close(OK_EXIT_CODE)

            // Schedule settings opening in background
            com.intellij.openapi.application.ApplicationManager.getApplication().executeOnPooledThread {
                com.intellij.openapi.application.ApplicationManager.getApplication().invokeLater {
                    ShowSettingsUtil.getInstance().showSettingsDialog(
                        project,
                        AutoCommitterConfigurable::class.java
                    )
                }
            }
        }
        bottomPanel.add(settingsButton)
        mainPanel.add(bottomPanel, BorderLayout.SOUTH)

        return mainPanel
    }

    override fun getPreferredSize(): Dimension {
        return Dimension(850, 500)
    }

    override fun doOKAction() {
        selectedSuggestion?.let {
            onSelect(it.text)
        }
        super.doOKAction()
    }

    private class SuggestionPanel(
        number: Int,
        suggestion: String,
        private val onClick: (SuggestionPanel) -> Unit
    ) : JPanel(BorderLayout()) {

        val textArea = JBTextArea(suggestion)
        private var isSelected = false

        init {
            border = BorderFactory.createCompoundBorder(
                BorderFactory.createTitledBorder("Suggestion $number"),
                JBUI.Borders.empty(5)
            )

            textArea.lineWrap = true
            textArea.wrapStyleWord = true
            textArea.isEditable = true  // Allow editing directly
            textArea.font = textArea.font.deriveFont(14f)  // Increase font size for better readability

            val scrollPane = JBScrollPane(textArea)
            scrollPane.preferredSize = Dimension(750, 80)  // Slightly wider without buttons

            add(scrollPane, BorderLayout.CENTER)

            // Add listeners for selection
            textArea.addMouseListener(object : java.awt.event.MouseAdapter() {
                override fun mouseClicked(e: java.awt.event.MouseEvent) {
                    onClick(this@SuggestionPanel)
                }
            })

            // Also update selection when text changes
            textArea.addFocusListener(object : java.awt.event.FocusAdapter() {
                override fun focusGained(e: java.awt.event.FocusEvent) {
                    onClick(this@SuggestionPanel)
                }
            })
        }

        fun setSelected(selected: Boolean) {
            isSelected = selected
            background = if (selected) {
                JBUI.CurrentTheme.List.Selection.background(true)
            } else {
                UIManager.getColor("Panel.background")
            }
        }
    }
}