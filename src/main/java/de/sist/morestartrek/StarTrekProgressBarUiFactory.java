package de.sist.morestartrek;

import org.jetbrains.annotations.NotNull;

import javax.swing.*;
import javax.swing.plaf.ComponentUI;

/**
 * Thin Java wrapper required to provide the static {@code createUI(JComponent)} factory method
 * that Swing's {@code UIDefaults.getUI()} resolves via reflection.
 * <p>
 * A Kotlin companion {@code @JvmStatic} cannot be used here because it would generate a static
 * method with the same JVM signature as the inherited one from
 * {@link javax.swing.plaf.basic.BasicProgressBarUI}, causing an "accidental override" compile error.
 */
public class StarTrekProgressBarUiFactory extends StarTrekProgressBarUi {

    @SuppressWarnings("unused") // called by Swing via reflection
    public static @NotNull ComponentUI createUI(@NotNull JComponent c) {
        return new StarTrekProgressBarUi();
    }
}
