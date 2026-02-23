package de.sist.morestartrek.settings

import com.intellij.openapi.components.BaseState
import com.intellij.openapi.components.SimplePersistentStateComponent
import com.intellij.openapi.components.State
import com.intellij.openapi.components.Storage
import com.intellij.openapi.components.service
import de.sist.morestartrek.ShipType
import java.awt.Color

private const val DEFAULT_TRAIL_FADE_LENGTH = 80

@State(name = "StarTrekProgressBarConfig", storages = [Storage("StarTrekProgressBarConfig.xml")])
class StarTrekProgressBarConfig : SimplePersistentStateComponent<StarTrekProgressBarConfig.State>(State()) {

    companion object {
        @JvmStatic
        fun getInstance(): StarTrekProgressBarConfig = service()
    }

    class State : BaseState() {
        var shipTypeName: String? by string(ShipType.ENTERPRISE.name)
        var trailColorRgb: Int by property(ShipType.ENTERPRISE.defaultTrailColor.rgb)
        var trailFadeLength: Int by property(DEFAULT_TRAIL_FADE_LENGTH)
    }

    val shipType: ShipType
        get() = try {
            ShipType.valueOf(state.shipTypeName ?: ShipType.ENTERPRISE.name)
        } catch (_: IllegalArgumentException) {
            ShipType.ENTERPRISE
        }
}
