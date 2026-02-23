package de.sist.morestartrek

import com.intellij.ide.plugins.DynamicPluginListener
import com.intellij.ide.plugins.IdeaPluginDescriptor
import com.intellij.ide.ui.LafManager
import com.intellij.ide.ui.LafManagerListener
import com.intellij.openapi.application.ApplicationActivationListener
import com.intellij.openapi.wm.IdeFrame
import javax.swing.UIManager

class StarTrekProgressBarListener : LafManagerListener, DynamicPluginListener, ApplicationActivationListener {

    private val progressBarUiName = StarTrekProgressBarUiFactory::class.java.name

    override fun lookAndFeelChanged(source: LafManager) {
        updateProgressBarUi()
    }

    override fun pluginLoaded(pluginDescriptor: IdeaPluginDescriptor) {
        updateProgressBarUi()
    }

    override fun beforePluginUnload(pluginDescriptor: IdeaPluginDescriptor, isUpdate: Boolean) {
        resetProgressBarUi()
    }

    override fun applicationActivated(ideFrame: IdeFrame) {
        updateProgressBarUi()
    }

    private fun updateProgressBarUi() {
        UIManager.put("ProgressBarUI", progressBarUiName)
        UIManager.getDefaults()[progressBarUiName] = StarTrekProgressBarUiFactory::class.java
    }

    private fun resetProgressBarUi() {
        UIManager.put("ProgressBarUI", null)
    }
}
