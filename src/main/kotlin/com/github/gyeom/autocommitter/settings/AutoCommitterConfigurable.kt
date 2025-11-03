package com.github.gyeom.autocommitter.settings

import com.intellij.openapi.options.Configurable
import javax.swing.*

class AutoCommitterConfigurable : Configurable {
    private var settingsPanel: AutoCommitterSettingsPanel? = null

    override fun getDisplayName(): String = "AutoCommitter"

    override fun createComponent(): JComponent {
        settingsPanel = AutoCommitterSettingsPanel()
        return settingsPanel!!.panel
    }

    override fun isModified(): Boolean {
        return settingsPanel?.isModified() ?: false
    }

    override fun apply() {
        settingsPanel?.apply()
    }

    override fun reset() {
        settingsPanel?.reset()
    }

    override fun disposeUIResources() {
        settingsPanel = null
    }
}