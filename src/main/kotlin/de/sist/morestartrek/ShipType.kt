package de.sist.morestartrek

import com.intellij.ui.JBColor
import java.awt.Color
import javax.swing.Icon

/**
 * Each ship has:
 * - icons for right and left movement
 * - iconYOffset: Y offset for painting the icon relative to the bar (in unscaled pixels, will be JBUIScale.scale'd)
 * - trailXInset: how many pixels into the icon the nacelle exhaust starts (right-facing; mirrored for left)
 * - upperNacelleY / lowerNacelleY: nacelle Y positions in icon-pixel coordinates (within the 32×32 icon)
 * - defaultTrailColor: the default warp trail color for this ship
 */
enum class ShipType(
    val displayName: String,
    val rightIcon: Icon,
    val leftIcon: Icon,
    val iconYOffset: Int,
    val trailXInset: Int,
    val upperNacelleY: Float,
    val lowerNacelleY: Float,
    val defaultTrailColor: Color
) {
    ENTERPRISE(
        displayName = "USS Enterprise",
        rightIcon = StarTrekIcons.ENTERPRISE_ICON,
        leftIcon = StarTrekIcons.ENTERPRISE_REVERSED_ICON,
        iconYOffset = 6,
        trailXInset = 0,
        upperNacelleY = 10f,
        lowerNacelleY = 21f,
        defaultTrailColor = JBColor.BLUE
    ),
    VOYAGER(
        displayName = "USS Voyager",
        rightIcon = StarTrekIcons.VOYAGER_ICON,
        leftIcon = StarTrekIcons.VOYAGER_REVERSED_ICON,
        iconYOffset = 6,
        trailXInset = 0,
        upperNacelleY = 9f,              // 9px in icon space
        lowerNacelleY = 23f,             // 23px in icon space
        defaultTrailColor = Color(0x59, 0xFF, 0xFF)
    ),
    DEFIANT(
        displayName = "USS Defiant",
        rightIcon = StarTrekIcons.DEFIANT_ICON,
        leftIcon = StarTrekIcons.DEFIANT_REVERSED_ICON,
        iconYOffset = 6,
        trailXInset = 5,
        upperNacelleY = 9f,              // 9px in icon space (rescaled from original 6px)
        lowerNacelleY = 22f,             // 22px in icon space (rescaled from original 25px)
        defaultTrailColor = Color(0x38, 0x8E, 0xF5)
    );

    override fun toString(): String = displayName
}
