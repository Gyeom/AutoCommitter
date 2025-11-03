package com.github.gyeom.autocommitter.checkin

import com.intellij.openapi.diagnostic.Logger
import com.intellij.openapi.vcs.CheckinProjectPanel
import com.intellij.openapi.vcs.changes.CommitContext
import com.intellij.openapi.vcs.checkin.CheckinHandler
import com.intellij.openapi.vcs.checkin.CheckinHandlerFactory

/**
 * CheckinHandlerFactory for AutoCommitter
 *
 * Note: In newer IntelliJ versions (2024.3+), directly modifying the commit dialog UI
 * is restricted for security and stability reasons.
 * Users should use the Alt+G shortcut or toolbar action instead.
 */
class AutoCommitterCheckinHandlerFactory : CheckinHandlerFactory() {

    companion object {
        private val LOG = Logger.getInstance(AutoCommitterCheckinHandlerFactory::class.java)
    }

    override fun createHandler(panel: CheckinProjectPanel, commitContext: CommitContext): CheckinHandler {
        LOG.info("AutoCommitter CheckinHandlerFactory initialized for project: ${panel.project.name}")

        // The actual functionality is provided through Actions (Alt+G shortcut)
        // rather than directly modifying the commit dialog UI

        return object : CheckinHandler() {
            override fun beforeCheckin(): ReturnResult {
                // We don't need to do anything before checkin
                // The commit message generation is done via user action
                return ReturnResult.COMMIT
            }
        }
    }
}