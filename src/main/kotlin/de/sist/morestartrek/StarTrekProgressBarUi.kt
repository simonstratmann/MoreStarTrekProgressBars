package de.sist.morestartrek

import com.intellij.ide.ui.laf.darcula.ui.DarculaProgressBarUI
import com.intellij.openapi.components.service
import com.intellij.openapi.ui.GraphicsConfig
import com.intellij.ui.Gray
import com.intellij.ui.JBColor
import com.intellij.ui.scale.JBUIScale
import com.intellij.util.ui.GraphicsUtil
import com.intellij.util.ui.JBInsets
import com.intellij.util.ui.UIUtil
import com.intellij.util.ui.UIUtilities
import de.sist.morestartrek.settings.StarTrekProgressBarConfig
import java.awt.Rectangle
import java.awt.Color
import java.awt.Dimension
import java.awt.Graphics
import java.awt.Graphics2D
import java.awt.AlphaComposite
import java.awt.LinearGradientPaint
import java.awt.Paint
import java.awt.geom.AffineTransform
import java.awt.geom.Area
import java.awt.geom.Ellipse2D
import java.awt.geom.Rectangle2D
import java.util.Random
import java.awt.geom.RoundRectangle2D
import javax.swing.JComponent
import javax.swing.JProgressBar
import javax.swing.SwingConstants
import javax.swing.UIManager

open class StarTrekProgressBarUi : DarculaProgressBarUI() {

    companion object {
        private val DARCULA_COLOR = Color(62, 65, 70)
        private val STAR_COLOR = Color(200, 200, 255, 180)
        private const val STAR_COUNT = 40
        private const val TRAIL_BAND_HALF_WIDTH = 0.06f
    }

    // Overrides for preview mode — when non-null, these are used instead of the persistent config.
    var shipTypeOverride: ShipType? = null
    var trailColorOverride: Color? = null
    var trailFadeLengthOverride: Int? = null

    private val trailFadeLength: Int
        get() = trailFadeLengthOverride ?: service<StarTrekProgressBarConfig>().state.trailFadeLength

    private val trailColor: Color
        get() = trailColorOverride ?: Color(service<StarTrekProgressBarConfig>().state.trailColorRgb)

    private val shipType: ShipType
        get() = shipTypeOverride ?: service<StarTrekProgressBarConfig>().shipType

    @Volatile
    private var offset = 0

    @Volatile
    private var offset2 = 0

    @Volatile
    private var velocity = 1

    private var lastPaintTime = 0L
    private val pixelsPerMs = 0.10  // ship speed in pixels per millisecond
    private val stars = mutableListOf<FloatArray>() // each: [x_fraction, y_fraction, size]
    private var starsInitialized = false

    override fun installDefaults() {
        super.installDefaults()
        UIManager.put("ProgressBar.repaintInterval", 15)
        UIManager.put("ProgressBar.cycleTime", 800)
    }

    override fun getPreferredSize(c: JComponent?): Dimension {
        val size = super.getPreferredSize(c)
        if (c !is JProgressBar) return size
        return Dimension(size.width, JBUIScale.scale(20))
    }

    override fun paintIndeterminate(g: Graphics?, c: JComponent?) {
        if (g !is Graphics2D || c == null) {
            return
        }

        if (isProgressBarInvalid()) {
            return
        }

        val r = Rectangle(progressBar.size)
        if (c.isOpaque && c.parent != null) {
            g.color = c.parent.background
            g.fill(r)
        }

        JBInsets.removeFrom(r, progressBar.insets)

        val w = r.width
        val h = r.height

        val bgColor = c.parent?.background ?: UIUtil.getPanelBackground()

        val ship = shipType
        val baseRainbowPaint = createTrailPaint(bgColor, h, ship)

        if (c.isOpaque) {
            g.paint = bgColor
            g.fillRect(r.x, r.y, r.width, r.height)
        }

        g.color = JBColor(Gray._165.withAlpha(50), Gray._88.withAlpha(50))
        val config = GraphicsUtil.setupAAPainting(g)
        try {
            g.translate(r.x, r.y)
            val old: Paint = g.paint
            g.paint = baseRainbowPaint

            val r1 = JBUIScale.scale(8f)
            val r2 = JBUIScale.scale(9f)
            val containingRoundRect = Area(RoundRectangle2D.Float(1f, 1f, w - 2f, h - 2f, r1, r1))
            val scaledIcon = if (velocity > 0) ship.rightIcon else ship.leftIcon
            val iconX = offset2 - JBUIScale.scale(10)
            val iconWidth = scaledIcon.iconWidth

            // Draw stars everywhere first
            drawStars(g, w, h, -1, 0, true, showAll = true)

            // Draw fading warp trail behind the ship
            val clip = g.clip
            if (velocity > 0) {
                // Ship moves right: trail is to the left of iconX
                // Full opacity near the ship (right), fading to transparent far from ship (left)
                val trailEnd = (iconX + JBUIScale.scale(2) + ship.trailXInset).coerceAtMost(w)  // near ship, extend to close gap
                val fadeStart = (trailEnd - trailFadeLength).coerceAtLeast(0)  // far from ship
                if (trailEnd > 0) {
                    // Fading portion (from fadeStart to trailEnd)
                    if (trailEnd > fadeStart) {
                        val fadeSteps = 10
                        val stepWidth = (trailEnd - fadeStart).toFloat() / fadeSteps
                        for (i in 0 until fadeSteps) {
                            val sx = fadeStart + (i * stepWidth).toInt()
                            val sw = (stepWidth + 1).toInt()
                            // i=0 is far from ship (transparent), i=fadeSteps-1 is near ship (opaque)
                            val alpha = (i + 1).toFloat() / fadeSteps
                            val oldComposite = g.composite
                            g.composite = AlphaComposite.getInstance(AlphaComposite.SRC_OVER, alpha)
                            g.clipRect(sx, 0, sw, h)
                            g.paint = baseRainbowPaint
                            g.fill(containingRoundRect)
                            g.clip = clip
                            g.composite = oldComposite
                        }
                    }
                }
            } else {
                // Ship moves left: trail is to the right of (iconX + iconWidth)
                // Full opacity near the ship (left), fading to transparent far from ship (right)
                val trailStart = (iconX + iconWidth - JBUIScale.scale(2) - ship.trailXInset).coerceAtLeast(0)  // near ship, extend to close gap
                val fadeEnd = (trailStart + trailFadeLength).coerceAtMost(w)  // far from ship
                if (fadeEnd > trailStart) {
                    val fadeSteps = 10
                    val stepWidth = (fadeEnd - trailStart).toFloat() / fadeSteps
                    for (i in 0 until fadeSteps) {
                        val sx = trailStart + (i * stepWidth).toInt()
                        val sw = (stepWidth + 1).toInt()
                        // i=0 is near ship (opaque), i=fadeSteps-1 is far from ship (transparent)
                        val alpha = 1f - (i.toFloat() / fadeSteps)
                        val oldComposite = g.composite
                        g.composite = AlphaComposite.getInstance(AlphaComposite.SRC_OVER, alpha)
                        g.clipRect(sx, 0, sw, h)
                        g.paint = baseRainbowPaint
                        g.fill(containingRoundRect)
                        g.clip = clip
                        g.composite = oldComposite
                    }
                }
            }
            g.paint = old

            offset = (offset + 1) % getPeriodLength()
            val now = System.currentTimeMillis()
            if (lastPaintTime > 0) {
                val delta = (now - lastPaintTime).coerceAtMost(50)
                offset2 += (velocity * pixelsPerMs * delta).toInt()
            }
            lastPaintTime = now
            if (offset2 <= 2) {
                offset2 = 2
                velocity = 1
            } else if (offset2 >= w - JBUIScale.scale(15)) {
                offset2 = w - JBUIScale.scale(15)
                velocity = -1
            }

            val area = Area(Rectangle2D.Float(0f, 0f, w.toFloat(), h.toFloat()))
            area.subtract(Area(RoundRectangle2D.Float(1f, 1f, w - 2f, h - 2f, r1, r1)))
            g.paint = Gray._128
            if (c.isOpaque) {
                g.fill(area)
            }

            area.subtract(Area(RoundRectangle2D.Float(0f, 0f, w.toFloat(), h.toFloat(), r2, r2)))
            val parent = c.parent
            val background = parent?.background ?: UIUtil.getPanelBackground()
            g.paint = background
            if (c.isOpaque) {
                g.fill(area)
            }

            scaledIcon.paintIcon(progressBar, g, offset2 - JBUIScale.scale(10), -JBUIScale.scale(ship.iconYOffset))

            g.draw(RoundRectangle2D.Float(1f, 1f, w - 2f - 1f, h - 2f - 1f, r1, r1))
            g.translate(-r.x, -r.y)

            if (progressBar.isStringPainted) {
                if (progressBar.orientation == SwingConstants.HORIZONTAL) {
                    paintString(g, progressBar.insets.left, progressBar.insets.top, r.width, r.height, boxRect.x, boxRect.width)
                } else {
                    paintString(g, progressBar.insets.left, progressBar.insets.top, r.width, r.height, boxRect.y, boxRect.height)
                }
            }
        } finally {
            config.restore()
        }
    }

    override fun paintDeterminate(g: Graphics?, c: JComponent?) {
        if (g !is Graphics2D || c == null) {
            return
        }

        val config = GraphicsUtil.setupAAPainting(g)
        try {
            val b = progressBar.insets
            val w = progressBar.width
            var h = progressBar.preferredSize.height
            if (!isEven(c.height - h)) h++

            val barRectWidth = w - (b.right + b.left)
            val barRectHeight = h - (b.top + b.bottom)
            if (barRectWidth <= 0 || barRectHeight <= 0) {
                return
            }

            val amountFull = getAmountFull(b, barRectWidth, barRectHeight)
            val parent = c.parent
            val background = parent?.background ?: UIUtil.getPanelBackground()

            g.color = background
            if (c.isOpaque) {
                g.fillRect(0, 0, w, h)
            }

            val r1 = JBUIScale.scale(8f)
            val r2 = JBUIScale.scale(9f)
            val off = JBUIScale.scale(1f)

            g.translate(0, (c.height - h) / 2)
            g.color = progressBar.foreground
            g.fill(RoundRectangle2D.Float(0f, 0f, w - off, h - off, r2, r2))
            g.color = background
            g.fill(RoundRectangle2D.Float(off, off, w - 2f * off - off, h - 2f * off - off, r1, r1))
            val ship = shipType
            val trailPaint = createTrailPaint(background, h, ship)

            // Draw stars everywhere first
            drawStars(g, w, h, -1, 0, true, showAll = true)

            // Draw fading warp trail behind ship (ship always moves right in determinate)
            // Full opacity near ship (right), fading to transparent far from ship (left)
            val trailEnd = amountFull.coerceAtMost(w)  // near ship
            val fadeStart = (trailEnd - trailFadeLength).coerceAtLeast(0)  // far from ship
            val clip = g.clip
            if (trailEnd > 0 && trailEnd > fadeStart) {
                val fadeSteps = 10
                val stepWidth = (trailEnd - fadeStart).toFloat() / fadeSteps
                for (i in 0 until fadeSteps) {
                    val sx = fadeStart + (i * stepWidth).toInt()
                    val sw = (stepWidth + 1).toInt()
                    // i=0 is far from ship (transparent), i=fadeSteps-1 is near ship (opaque)
                    val alpha = (i + 1).toFloat() / fadeSteps
                    val oldComposite = g.composite
                    g.composite = AlphaComposite.getInstance(AlphaComposite.SRC_OVER, alpha)
                    g.clipRect(sx, 0, sw, h)
                    g.paint = trailPaint
                    g.fill(RoundRectangle2D.Float(
                        2f * off, 2f * off,
                        amountFull - JBUIScale.scale(5f), h - JBUIScale.scale(5f),
                        JBUIScale.scale(7f), JBUIScale.scale(7f)
                    ))
                    g.clip = clip
                    g.composite = oldComposite
                }
            }

            ship.rightIcon.paintIcon(progressBar, g, amountFull - JBUIScale.scale(10), -JBUIScale.scale(ship.iconYOffset))

            g.translate(0, -(c.height - h) / 2)

            if (progressBar.isStringPainted) {
                paintString(g, b.left, b.top, barRectWidth, barRectHeight, amountFull, b)
            }
        } finally {
            config.restore()
        }
    }

    private fun createTrailPaint(bgColor: Color, h: Int, ship: ShipType): LinearGradientPaint {
        // Convert nacelle Y positions from icon-pixel space to bar-fraction space.
        // The icon is painted at Y = -scale(iconYOffset), so icon pixel Y maps to
        // bar pixel Y = iconPixelY - scale(iconYOffset).
        val iconYOff = JBUIScale.scale(ship.iconYOffset).toFloat()
        val upperY = JBUIScale.scale(ship.upperNacelleY)
        val lowerY = JBUIScale.scale(ship.lowerNacelleY)

        var upper = ((upperY - iconYOff) / h).coerceIn(0.01f, 0.99f)
        var lower = ((lowerY - iconYOff) / h).coerceIn(0.01f, 0.99f)
        if (lower < upper) {
            val tmp = upper
            upper = lower
            lower = tmp
        }
        val bw = TRAIL_BAND_HALF_WIDTH
        val minBand = bw + 0.01f
        val maxBand = 1f - bw - 0.01f
        upper = upper.coerceIn(minBand, maxBand)
        lower = lower.coerceIn(minBand, maxBand)
        val color = trailColor
        return LinearGradientPaint(
            0f,
            0f,
            0f,
            h.toFloat(),
            floatArrayOf(
                (upper - bw).coerceAtLeast(0.001f),
                upper,
                (upper + bw).coerceAtMost(lower - bw - 0.001f),
                (lower - bw).coerceAtLeast(upper + bw + 0.001f),
                lower,
                (lower + bw).coerceAtMost(0.999f)
            ),
            arrayOf(
                bgColor,
                color,
                bgColor,
                bgColor,
                color,
                bgColor
            )
        )
    }

    private fun initStars() {
        if (starsInitialized) return
        starsInitialized = true
        val rng = Random(42)
        stars.clear()
        // Use jittered grid for uniform-but-natural distribution
        val cols = 10
        val rows = 4
        val cellW = 1f / cols
        val cellH = 1f / rows
        for (row in 0 until rows) {
            for (col in 0 until cols) {
                val x = (col + 0.15f + rng.nextFloat() * 0.7f) * cellW
                val y = (row + 0.15f + rng.nextFloat() * 0.7f) * cellH
                val size = 1f + rng.nextFloat() * 1.5f
                stars.add(floatArrayOf(x, y, size))
            }
        }
    }

    private fun drawStars(g: Graphics2D, w: Int, h: Int, shipX: Int, iconWidth: Int, movingRight: Boolean, showAll: Boolean = false) {
        initStars()
        val oldPaint = g.paint
        g.color = STAR_COLOR
        for (star in stars) {
            val sx = (star[0] * w).toInt()
            val sy = (star[1] * (h - 4) + 2).toInt()
            val size = star[2]
            if (showAll || (if (movingRight) sx > shipX + iconWidth / 2 else sx < shipX - iconWidth / 2)) {
                g.fill(Ellipse2D.Float(sx.toFloat(), sy.toFloat(), size, size))
            }
        }
        g.paint = oldPaint
    }

    private fun paintString(g: Graphics, x: Int, y: Int, w: Int, h: Int, fillStart: Int, amountFull: Int) {
        if (g !is Graphics2D) {
            return
        }

        val progressString = progressBar.string
        g.font = progressBar.font
        var renderLocation = getStringPlacement(g, progressString, x, y, w, h)
        val oldClip = g.clipBounds

        if (progressBar.orientation == SwingConstants.HORIZONTAL) {
            g.color = selectionBackground
            UIUtilities.drawString(progressBar, g, progressString, renderLocation.x, renderLocation.y)
            g.color = selectionForeground
            g.clipRect(fillStart, y, amountFull, h)
            UIUtilities.drawString(progressBar, g, progressString, renderLocation.x, renderLocation.y)
        } else {
            g.color = selectionBackground
            val rotate = AffineTransform.getRotateInstance(Math.PI / 2)
            g.font = progressBar.font.deriveFont(rotate)
            renderLocation = getStringPlacement(g, progressString, x, y, w, h)
            UIUtilities.drawString(progressBar, g, progressString, renderLocation.x, renderLocation.y)
            g.color = selectionForeground
            g.clipRect(x, fillStart, w, amountFull)
            UIUtilities.drawString(progressBar, g, progressString, renderLocation.x, renderLocation.y)
        }
        g.clip = oldClip
    }

    override fun getBoxLength(availableLength: Int, otherDimension: Int): Int {
        return availableLength
    }

    private fun getPeriodLength(): Int {
        return JBUIScale.scale(16)
    }

    private fun isEven(value: Int): Boolean {
        return value % 2 == 0
    }

    private fun isProgressBarInvalid(): Boolean =
        progressBar.width - (progressBar.insets.left + progressBar.insets.right) <= 0
            || progressBar.height - (progressBar.insets.top + progressBar.insets.bottom) <= 0
}
