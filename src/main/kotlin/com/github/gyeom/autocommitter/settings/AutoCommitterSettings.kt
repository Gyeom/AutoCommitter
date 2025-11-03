package com.github.gyeom.autocommitter.settings

import com.intellij.openapi.application.ApplicationManager
import com.intellij.openapi.components.PersistentStateComponent
import com.intellij.openapi.components.State
import com.intellij.openapi.components.Storage
import com.intellij.util.xmlb.XmlSerializerUtil

@State(
    name = "com.github.gyeom.autocommitter.settings.AutoCommitterSettings",
    storages = [Storage("AutoCommitterSettings.xml")]
)
class AutoCommitterSettings : PersistentStateComponent<AutoCommitterSettings> {
    var enabled = true
    var autoGenerateOnOpen = false
    var language = "en"
    var conventionStyle = ConventionStyle.CONVENTIONAL
    var useEmoji = false
    var includeScope = true
    var maxLength = 72
    var customTemplate = "{type}: {description}"

    // AI Settings
    var useAI = false
    var aiProvider = AIProvider.OPENAI
    var apiKey = ""
    var aiModel = "gpt-4o-mini"

    companion object {
        val instance: AutoCommitterSettings
            get() = ApplicationManager.getApplication().getService(AutoCommitterSettings::class.java)
    }

    override fun getState(): AutoCommitterSettings = this

    override fun loadState(state: AutoCommitterSettings) {
        XmlSerializerUtil.copyBean(state, this)
    }
}

enum class ConventionStyle {
    CONVENTIONAL,
    ANGULAR,
    CUSTOM,
    NONE
}

enum class AIProvider {
    LOCAL,
    OPENAI,
    CLAUDE,
    GEMINI
}