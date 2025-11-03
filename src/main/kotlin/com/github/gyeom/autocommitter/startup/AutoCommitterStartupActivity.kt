package com.github.gyeom.autocommitter.startup

import com.github.gyeom.autocommitter.settings.AutoCommitterSettings
import com.intellij.openapi.diagnostic.Logger
import com.intellij.openapi.project.Project
import com.intellij.openapi.startup.ProjectActivity

class AutoCommitterStartupActivity : ProjectActivity {

    companion object {
        private val LOG = Logger.getInstance(AutoCommitterStartupActivity::class.java)
    }

    override suspend fun execute(project: Project) {
        LOG.info("AutoCommitter plugin started for project: ${project.name}")

        val settings = AutoCommitterSettings.instance
        if (settings.enabled) {
            LOG.info("AutoCommitter is enabled with convention style: ${settings.conventionStyle}")

            // Initialize services if needed
            if (settings.useAI) {
                LOG.info("AI provider configured: ${settings.aiProvider}")
                // Here we could pre-load AI models or validate API keys
            }
        } else {
            LOG.info("AutoCommitter is disabled")
        }
    }
}