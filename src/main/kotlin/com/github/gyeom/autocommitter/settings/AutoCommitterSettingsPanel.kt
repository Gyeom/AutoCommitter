package com.github.gyeom.autocommitter.settings

import com.github.gyeom.autocommitter.ai.AIClient
import com.intellij.icons.AllIcons
import com.intellij.openapi.application.ApplicationManager
import com.intellij.openapi.progress.ProgressIndicator
import com.intellij.openapi.progress.ProgressManager
import com.intellij.openapi.progress.Task
import com.intellij.openapi.ui.Messages
import com.intellij.ui.components.JBCheckBox
import com.intellij.ui.components.JBTextField
import com.intellij.util.ui.FormBuilder
import java.awt.FlowLayout
import javax.swing.*

class AutoCommitterSettingsPanel {
    companion object {
        private val OPENAI_MODELS = arrayOf(
            "gpt-4o",
            "gpt-4o-mini",
            "gpt-4-turbo",
            "gpt-4",
            "gpt-3.5-turbo"
        )

        // 실제로 작동 확인된 Claude 모델들만 포함
        private val CLAUDE_MODELS = arrayOf(
            "claude-3-haiku-20240307"  // 실제 API 테스트로 확인된 유일한 작동 모델
        )

        private val GEMINI_MODELS = arrayOf(
            "gemini-1.5-flash",
            "gemini-1.5-flash-8b",
            "gemini-1.5-pro",
            "gemini-pro"
        )
    }

    private val enabledCheckbox = JBCheckBox("Enable AutoCommitter")
    private val autoGenerateCheckbox = JBCheckBox("Auto-generate on commit dialog open")
    private val languageComboBox = JComboBox(arrayOf("English", "Korean"))
    private val conventionComboBox = JComboBox(ConventionStyle.values())
    private val useEmojiCheckbox = JBCheckBox("Include emoji prefix")
    private val includeScopeCheckbox = JBCheckBox("Include scope")
    private val maxLengthField = JBTextField("72")
    private val customTemplateField = JBTextField("{type}: {description}")

    // AI Settings
    private val useAICheckbox = JBCheckBox("Enable AI-powered generation")
    private val aiProviderComboBox = JComboBox(AIProvider.values())
    private val apiKeyField = JPasswordField()
    private val aiModelComboBox = JComboBox<String>()
    private val refreshModelsButton = JButton("Refresh", AllIcons.Actions.Refresh)
    private val aiClient = AIClient()

    val panel: JPanel

    init {
        // Make sections more clear with titled borders
        val generalPanel = JPanel().apply {
            border = BorderFactory.createTitledBorder("General Settings")
            layout = BoxLayout(this, BoxLayout.Y_AXIS)
            add(enabledCheckbox)
            add(autoGenerateCheckbox)
            add(createLabeledComponent("Language:", languageComboBox))
        }

        val conventionPanel = JPanel().apply {
            border = BorderFactory.createTitledBorder("Commit Convention")
            layout = BoxLayout(this, BoxLayout.Y_AXIS)
            add(createLabeledComponent("Style:", conventionComboBox))
            add(useEmojiCheckbox)
            add(includeScopeCheckbox)
            add(createLabeledComponent("Max Length:", maxLengthField))
            add(createLabeledComponent("Custom Template:", customTemplateField))
        }

        val aiPanel = JPanel().apply {
            border = BorderFactory.createTitledBorder("AI/LLM Settings")
            layout = BoxLayout(this, BoxLayout.Y_AXIS)
            add(useAICheckbox)
            add(createLabeledComponent("Provider:", aiProviderComboBox))
            add(createLabeledComponent("API Key:", apiKeyField))

            // Model selection with refresh button
            val modelPanel = JPanel(FlowLayout(FlowLayout.LEFT))
            modelPanel.add(JLabel("Model:"))
            modelPanel.add(aiModelComboBox)
            modelPanel.add(refreshModelsButton)
            add(modelPanel)

            // Add help text
            val helpText = JLabel("<html><small>API Key sources:<br>" +
                    "• OpenAI: https://platform.openai.com/api-keys<br>" +
                    "• Claude: https://console.anthropic.com/<br>" +
                    "• Gemini: https://makersuite.google.com/app/apikey<br>" +
                    "Click 'Refresh' to fetch latest models from API.</small></html>")
            helpText.foreground = UIManager.getColor("Label.disabledForeground")
            add(Box.createVerticalStrut(10))
            add(helpText)
        }

        panel = FormBuilder.createFormBuilder()
            .addComponent(generalPanel)
            .addSeparator()
            .addComponent(conventionPanel)
            .addSeparator()
            .addComponent(aiPanel)
            .addComponentFillVertically(JPanel(), 0)
            .panel

        // Setup listeners
        conventionComboBox.addActionListener {
            customTemplateField.isEnabled = conventionComboBox.selectedItem == ConventionStyle.CUSTOM
        }

        useAICheckbox.addActionListener {
            val enabled = useAICheckbox.isSelected
            aiProviderComboBox.isEnabled = enabled
            apiKeyField.isEnabled = enabled && aiProviderComboBox.selectedItem != AIProvider.LOCAL
            aiModelComboBox.isEnabled = enabled && aiProviderComboBox.selectedItem != AIProvider.LOCAL
            refreshModelsButton.isEnabled = enabled && aiProviderComboBox.selectedItem != AIProvider.LOCAL
        }

        aiProviderComboBox.addActionListener {
            val needsApiKey = aiProviderComboBox.selectedItem != AIProvider.LOCAL
            apiKeyField.isEnabled = needsApiKey && useAICheckbox.isSelected
            aiModelComboBox.isEnabled = needsApiKey && useAICheckbox.isSelected
            refreshModelsButton.isEnabled = needsApiKey && useAICheckbox.isSelected

            // Update model list based on selected provider
            updateModelList()
        }

        refreshModelsButton.addActionListener {
            refreshModelsFromAPI()
        }

        reset()
    }

    fun isModified(): Boolean {
        val settings = AutoCommitterSettings.instance

        return settings.enabled != enabledCheckbox.isSelected ||
               settings.autoGenerateOnOpen != autoGenerateCheckbox.isSelected ||
               settings.language != getSelectedLanguage() ||
               settings.conventionStyle != conventionComboBox.selectedItem ||
               settings.useEmoji != useEmojiCheckbox.isSelected ||
               settings.includeScope != includeScopeCheckbox.isSelected ||
               settings.maxLength != maxLengthField.text.toIntOrNull() ?: 72 ||
               settings.customTemplate != customTemplateField.text ||
               settings.useAI != useAICheckbox.isSelected ||
               settings.aiProvider != aiProviderComboBox.selectedItem ||
               settings.apiKey != String(apiKeyField.password) ||
               settings.aiModel != aiModelComboBox.selectedItem as? String
    }

    fun apply() {
        val settings = AutoCommitterSettings.instance

        settings.enabled = enabledCheckbox.isSelected
        settings.autoGenerateOnOpen = autoGenerateCheckbox.isSelected
        settings.language = getSelectedLanguage()
        settings.conventionStyle = conventionComboBox.selectedItem as ConventionStyle
        settings.useEmoji = useEmojiCheckbox.isSelected
        settings.includeScope = includeScopeCheckbox.isSelected
        settings.maxLength = maxLengthField.text.toIntOrNull() ?: 72
        settings.customTemplate = customTemplateField.text
        settings.useAI = useAICheckbox.isSelected
        settings.aiProvider = aiProviderComboBox.selectedItem as AIProvider
        settings.apiKey = String(apiKeyField.password)
        settings.aiModel = (aiModelComboBox.selectedItem as? String) ?: ""
    }

    fun reset() {
        val settings = AutoCommitterSettings.instance

        enabledCheckbox.isSelected = settings.enabled
        autoGenerateCheckbox.isSelected = settings.autoGenerateOnOpen
        languageComboBox.selectedIndex = if (settings.language == "en") 0 else 1
        conventionComboBox.selectedItem = settings.conventionStyle
        useEmojiCheckbox.isSelected = settings.useEmoji
        includeScopeCheckbox.isSelected = settings.includeScope
        maxLengthField.text = settings.maxLength.toString()
        customTemplateField.text = settings.customTemplate
        useAICheckbox.isSelected = settings.useAI
        aiProviderComboBox.selectedItem = settings.aiProvider
        apiKeyField.text = settings.apiKey

        // Update model list and selection
        updateModelList()
        aiModelComboBox.selectedItem = settings.aiModel

        // Update enabled states
        customTemplateField.isEnabled = settings.conventionStyle == ConventionStyle.CUSTOM
        aiProviderComboBox.isEnabled = settings.useAI
        apiKeyField.isEnabled = settings.useAI && settings.aiProvider != AIProvider.LOCAL
        aiModelComboBox.isEnabled = settings.useAI && settings.aiProvider != AIProvider.LOCAL
        refreshModelsButton.isEnabled = settings.useAI && settings.aiProvider != AIProvider.LOCAL
    }

    private fun getSelectedLanguage(): String {
        return if (languageComboBox.selectedIndex == 0) "en" else "ko"
    }

    private fun createLabeledComponent(label: String, component: JComponent): JPanel {
        val panel = JPanel(FlowLayout(FlowLayout.LEFT))
        panel.add(JLabel(label))
        panel.add(component)
        return panel
    }

    private fun updateModelList() {
        val previousSelection = aiModelComboBox.selectedItem
        aiModelComboBox.removeAllItems()

        val models = when (aiProviderComboBox.selectedItem) {
            AIProvider.OPENAI -> OPENAI_MODELS
            AIProvider.CLAUDE -> CLAUDE_MODELS
            AIProvider.GEMINI -> GEMINI_MODELS
            else -> arrayOf()
        }

        models.forEach { aiModelComboBox.addItem(it) }

        // Try to restore previous selection if it's still valid
        if (models.contains(previousSelection)) {
            aiModelComboBox.selectedItem = previousSelection
        } else if (models.isNotEmpty()) {
            aiModelComboBox.selectedIndex = 0
        }
    }

    private fun refreshModelsFromAPI() {
        val apiKey = String(apiKeyField.password)
        val provider = aiProviderComboBox.selectedItem as? AIProvider

        if (apiKey.isBlank()) {
            Messages.showWarningDialog(
                "Please enter an API key before refreshing models.",
                "API Key Required"
            )
            return
        }

        if (provider == null || provider == AIProvider.LOCAL) {
            return
        }

        // Show progress while fetching
        ProgressManager.getInstance().run(object : Task.Modal(
            null,
            "Fetching Models...",
            false
        ) {
            override fun run(indicator: ProgressIndicator) {
                indicator.isIndeterminate = true
                indicator.text = "Connecting to ${provider.name} API..."

                val models = aiClient.fetchAvailableModels(provider, apiKey)

                ApplicationManager.getApplication().invokeLater {
                    if (models.isNotEmpty()) {
                        val previousSelection = aiModelComboBox.selectedItem
                        aiModelComboBox.removeAllItems()

                        models.forEach { aiModelComboBox.addItem(it) }

                        // Try to restore previous selection
                        if (models.contains(previousSelection)) {
                            aiModelComboBox.selectedItem = previousSelection
                        } else if (models.isNotEmpty()) {
                            aiModelComboBox.selectedIndex = 0
                        }

                        Messages.showInfoMessage(
                            "Successfully fetched ${models.size} models from ${provider.name}",
                            "Models Updated"
                        )
                    } else {
                        Messages.showWarningDialog(
                            "Could not fetch models from ${provider.name}.\n" +
                            "Please check your API key and internet connection.",
                            "Fetch Failed"
                        )
                        // Fall back to hardcoded list
                        updateModelList()
                    }
                }
            }
        })
    }
}