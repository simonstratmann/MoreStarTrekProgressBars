package de.sist.morestartrek.settings

import com.intellij.openapi.components.service
import com.intellij.openapi.options.SearchableConfigurable
import com.intellij.ui.ColorPanel
import com.intellij.ui.dsl.builder.Cell
import com.intellij.ui.dsl.builder.Row
import com.intellij.ui.dsl.builder.bindValue
import com.intellij.ui.dsl.builder.panel
import com.intellij.ui.dsl.builder.toMutableProperty
import java.awt.Color
import javax.swing.JComponent
import kotlin.reflect.KMutableProperty0

class StarTrekProgressBarConfigurable : SearchableConfigurable {

    private val config = service<StarTrekProgressBarConfig>()
    private val initialState = config.state

    private var trailColorRgb: Int = initialState.trailColorRgb
    private var trailFadeLength: Int = initialState.trailFadeLength

    private lateinit var trailColorPanel: ColorPanel

    override fun createComponent(): JComponent {
        return panel {
            group("Warp Trail") {
                row("Trail Color:") {
                    trailColorPanel = colorPanel(::trailColorRgb).component
                }
                row("Trail Length (pixels):") {
                    slider(20, 200, 10, 40)
                        .bindValue(::trailFadeLength)
                }
            }
        }
    }

    override fun isModified(): Boolean {
        return trailColorRgb != initialState.trailColorRgb
                || trailFadeLength != initialState.trailFadeLength
    }

    override fun apply() {
        initialState.trailColorRgb = trailColorRgb
        initialState.trailFadeLength = trailFadeLength
        config.loadState(initialState)
    }

    override fun reset() {
        trailColorRgb = initialState.trailColorRgb
        trailFadeLength = initialState.trailFadeLength
    }

    override fun getDisplayName(): String = "Star Trek Progress Bar"

    override fun getId(): String = "preferences.startrek.progress.bar"
}

fun Row.colorPanel(property: KMutableProperty0<Int>): Cell<ColorPanel> {
    return cell(ColorPanel()).bindColor(property)
}

fun <T : ColorPanel> Cell<T>.bindColor(property: KMutableProperty0<Int>): Cell<T> {
    val colorChooser = this.component as ColorPanel
    colorChooser.addActionListener {
        property.set(colorChooser.selectedColor!!.rgb)
    }
    return bind(
        { colorPanel -> colorPanel.selectedColor!!.rgb },
        { colorPanel, propColor -> colorPanel.selectedColor = Color(propColor) },
        property.toMutableProperty()
    )
}
