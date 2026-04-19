package com.markisidore.pokemonbar

import com.intellij.ide.AppLifecycleListener
import com.intellij.ide.ui.LafManagerListener
import com.intellij.openapi.application.ApplicationManager
import com.intellij.openapi.diagnostic.logger
import javax.swing.UIManager

/**
 * Registers [PokemonProgressBarUI] as the global progress-bar UI class.
 *
 * Swing consults `UIManager.get("ProgressBarUI")` whenever it needs to
 * build a UI delegate for a JProgressBar. By overwriting that key, every
 * progress bar in the IDE — in the status bar, dialogs, tool windows — gets
 * our painter.
 *
 * Must be re-applied after every theme (LaF) change because IntelliJ resets
 * the UIManager defaults when switching themes.
 */
class PokemonBarInstaller : AppLifecycleListener, LafManagerListener {

    companion object {
        private val LOG = logger<PokemonBarInstaller>()
        private const val KEY = "ProgressBarUI"
        // Swing resolves this string to a class and calls its static createUI().
        // We register the factory class, which returns a PokemonProgressBarUI instance.
        private val CLASS_NAME = PokemonProgressBarUIFactory::class.java.name
    }

    override fun appFrameCreated(commandLineArgs: List<String>) {
        install()
    }

    override fun lookAndFeelChanged(source: com.intellij.ide.ui.LafManager) {
        // Re-install after theme switch — IntelliJ rewrites UIManager defaults.
        ApplicationManager.getApplication().invokeLater { install() }
    }

    private fun install() {
        try {
            UIManager.put(KEY, CLASS_NAME)
            UIManager.getDefaults()[CLASS_NAME] = PokemonProgressBarUIFactory::class.java
            LOG.info("Pokemon Progress Bar installed: $CLASS_NAME")
        } catch (t: Throwable) {
            LOG.warn("Failed to install Pokemon Progress Bar", t)
        }
    }
}
