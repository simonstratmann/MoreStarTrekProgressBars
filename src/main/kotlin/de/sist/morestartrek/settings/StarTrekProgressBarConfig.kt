package de.sist.morestartrek.settings

import com.intellij.openapi.components.BaseState
import com.intellij.openapi.components.SimplePersistentStateComponent
import com.intellij.openapi.components.State
import com.intellij.openapi.components.Storage
import com.intellij.openapi.components.service
import java.awt.Color

private val DEFAULT_TRAIL_COLOR = Color.BLUE
private const val DEFAULT_TRAIL_FADE_LENGTH = 80

@State(name = "StarTrekProgressBarConfig", storages = [Storage("StarTrekProgressBarConfig.xml")])
class StarTrekProgressBarConfig : SimplePersistentStateComponent<StarTrekProgressBarConfig.State>(State()) {

    companion object {
        @JvmStatic
        fun getInstance(): StarTrekProgressBarConfig = service()
    }

    class State : BaseState() {
        var trailColorRgb: Int by property(DEFAULT_TRAIL_COLOR.rgb)
        var trailFadeLength: Int by property(DEFAULT_TRAIL_FADE_LENGTH)
    }
}
