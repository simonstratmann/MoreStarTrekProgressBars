package de.sist.morestartrek.settings

import com.intellij.openapi.components.service
import com.intellij.openapi.options.SearchableConfigurable
import com.intellij.ui.ColorPanel
import com.intellij.ui.dsl.builder.Cell
import com.intellij.ui.dsl.builder.Row
import com.intellij.ui.dsl.builder.bindItem
import com.intellij.ui.dsl.builder.bindValue
import com.intellij.ui.dsl.builder.panel
import com.intellij.ui.dsl.builder.toMutableProperty
import de.sist.morestartrek.ShipType
import de.sist.morestartrek.StarTrekProgressBarUi
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import java.awt.Color
import javax.swing.DefaultComboBoxModel
import javax.swing.JComboBox
import javax.swing.JComponent
import javax.swing.JProgressBar
import javax.swing.JSlider
import kotlin.reflect.KMutableProperty0

class StarTrekProgressBarConfigurable : SearchableConfigurable, CoroutineScope {

    override val coroutineContext = CoroutineScope(Job()).coroutineContext

    private val config = service<StarTrekProgressBarConfig>()
    private val initialState = config.state

    private var shipTypeName: String = initialState.shipTypeName ?: ShipType.ENTERPRISE.name
    private var trailColorRgb: Int = initialState.trailColorRgb
    private var trailFadeLength: Int = initialState.trailFadeLength

    private lateinit var trailColorPanel: ColorPanel
    private lateinit var shipComboBox: JComboBox<ShipType>
    private lateinit var trailLengthSlider: JSlider

    private val indeterminateUi = StarTrekProgressBarUi()
    private val determinateUi = StarTrekProgressBarUi()

    private val indeterminatePreview = JProgressBar().apply {
        isIndeterminate = true
    }
    private val determinatePreview = JProgressBar().apply {
        isIndeterminate = false
        minimum = 0
        maximum = 100
        value = 0
    }

    init {
        // Set initial overrides from current config
        val currentShip = ShipType.entries.find { it.name == shipTypeName } ?: ShipType.ENTERPRISE
        for (ui in listOf(indeterminateUi, determinateUi)) {
            ui.shipTypeOverride = currentShip
            ui.trailColorOverride = Color(trailColorRgb)
            ui.trailFadeLengthOverride = trailFadeLength
        }
        indeterminatePreview.setUI(indeterminateUi)
        determinatePreview.setUI(determinateUi)
    }

    private fun updatePreviewOverrides() {
        val ship = ShipType.entries.find { it.name == shipTypeName } ?: ShipType.ENTERPRISE
        val color = Color(trailColorRgb)
        for (ui in listOf(indeterminateUi, determinateUi)) {
            ui.shipTypeOverride = ship
            ui.trailColorOverride = color
            ui.trailFadeLengthOverride = trailFadeLength
        }
        indeterminatePreview.repaint()
        determinatePreview.repaint()
    }

    override fun createComponent(): JComponent {
        val result = panel {
            group("Ship") {
                row("Ship Type:") {
                    shipComboBox = comboBox(DefaultComboBoxModel(ShipType.entries.toTypedArray()))
                        .bindItem(
                            { ShipType.entries.find { it.name == shipTypeName } ?: ShipType.ENTERPRISE },
                            { selected ->
                                if (selected != null) {
                                    shipTypeName = selected.name
                                    trailColorRgb = selected.defaultTrailColor.rgb
                                    if (::trailColorPanel.isInitialized) {
                                        trailColorPanel.selectedColor = selected.defaultTrailColor
                                    }
                                }
                            }
                        )
                        .component
                    // Immediately update local fields when user changes selection (bypasses DSL binding delay)
                    shipComboBox.addActionListener {
                        val selected = shipComboBox.selectedItem as? ShipType ?: return@addActionListener
                        shipTypeName = selected.name
                        trailColorRgb = selected.defaultTrailColor.rgb
                        if (::trailColorPanel.isInitialized) {
                            trailColorPanel.selectedColor = selected.defaultTrailColor
                        }
                        updatePreviewOverrides()
                    }
                }
            }
            group("Warp Trail") {
                row("Trail Color:") {
                    trailColorPanel = colorPanel(::trailColorRgb).component
                    // Immediately update local field when user picks a color
                    trailColorPanel.addActionListener {
                        trailColorPanel.selectedColor?.let { trailColorRgb = it.rgb }
                        updatePreviewOverrides()
                    }
                }
                row("Trail Length (pixels):") {
                    trailLengthSlider = slider(20, 200, 10, 40)
                        .bindValue(::trailFadeLength)
                        .component
                    // Immediately update local field when user drags slider
                    trailLengthSlider.addChangeListener {
                        trailFadeLength = trailLengthSlider.value
                        updatePreviewOverrides()
                    }
                }
            }
            group("Preview") {
                row("Indeterminate:") {
                    cell(indeterminatePreview)
                        .resizableColumn()
                }
                row("Determinate:") {
                    cell(determinatePreview)
                        .resizableColumn()
                }
            }
        }
        simulateProgress()
        return result
    }

    private fun simulateProgress() {
        val totalTime = 3000L
        val intervalTime = 50L
        val increment = (determinatePreview.maximum * intervalTime / totalTime).toInt().coerceAtLeast(1)
        launch {
            while (isActive) {
                delay(intervalTime)
                determinatePreview.value = (determinatePreview.value + increment) % determinatePreview.maximum
            }
        }
    }

    override fun isModified(): Boolean {
        return shipTypeName != (initialState.shipTypeName ?: ShipType.ENTERPRISE.name)
                || trailColorRgb != initialState.trailColorRgb
                || trailFadeLength != initialState.trailFadeLength
    }

    override fun apply() {
        initialState.shipTypeName = shipTypeName
        initialState.trailColorRgb = trailColorRgb
        initialState.trailFadeLength = trailFadeLength
        config.loadState(initialState)
    }

    override fun reset() {
        shipTypeName = initialState.shipTypeName ?: ShipType.ENTERPRISE.name
        trailColorRgb = initialState.trailColorRgb
        trailFadeLength = initialState.trailFadeLength
        if (::trailColorPanel.isInitialized) {
            trailColorPanel.selectedColor = Color(trailColorRgb)
        }
        if (::shipComboBox.isInitialized) {
            shipComboBox.selectedItem = ShipType.entries.find { it.name == shipTypeName } ?: ShipType.ENTERPRISE
        }
        if (::trailLengthSlider.isInitialized) {
            trailLengthSlider.value = trailFadeLength
        }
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
