package de.sist.morestartrek

import com.intellij.ide.ui.laf.darcula.ui.DarculaProgressBarUI
import com.intellij.openapi.ui.GraphicsConfig
import com.intellij.ui.Gray
import com.intellij.ui.JBColor
import com.intellij.ui.scale.JBUIScale
import com.intellij.util.ui.GraphicsUtil
import com.intellij.util.ui.JBInsets
import com.intellij.util.ui.UIUtil
import com.intellij.util.ui.UIUtilities
import java.awt.Rectangle
import java.awt.Color
import java.awt.Dimension
import java.awt.Graphics
import java.awt.Graphics2D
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
        private const val ONE_OVER_SEVEN = 1f / 7
        private val DARCULA_COLOR = Color(62, 65, 70)
        private val STAR_COLOR = Color(200, 200, 255, 180)
        private const val STAR_COUNT = 40
    }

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

        val baseRainbowPaint = LinearGradientPaint(
            0f,
            JBUIScale.scale(2f),
            0f,
            h - JBUIScale.scale(6f),
            floatArrayOf(
                ONE_OVER_SEVEN * 1,
                ONE_OVER_SEVEN * 2,
                ONE_OVER_SEVEN * 3,
                ONE_OVER_SEVEN * 4,
                ONE_OVER_SEVEN * 5,
                ONE_OVER_SEVEN * 6,
                ONE_OVER_SEVEN * 7
            ),
            arrayOf(
                DARCULA_COLOR,
                Color.BLUE,
                DARCULA_COLOR,
                DARCULA_COLOR,
                DARCULA_COLOR,
                Color.BLUE,
                DARCULA_COLOR
            )
        )

        if (c.isOpaque) {
            val background = c.parent?.background ?: UIUtil.getPanelBackground()
            g.paint = background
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
            val scaledIcon = if (velocity > 0) StarTrekIcons.ENTERPRISE_ICON else StarTrekIcons.ENTERPRISE_REVERSED_ICON
            val iconX = offset2 - JBUIScale.scale(10)
            val iconWidth = scaledIcon.iconWidth
            val clip = g.clip
            if (velocity > 0) {
                val trailWidth = (iconX).coerceAtMost(w)
                if (trailWidth > 0) {
                    g.clipRect(0, 0, trailWidth, h)
                    g.fill(containingRoundRect)
                }
            } else {
                val trailStart = (iconX + iconWidth).coerceAtLeast(0)
                val trailWidth = (w - trailStart).coerceAtLeast(0)
                if (trailWidth > 0) {
                    g.clipRect(trailStart, 0, trailWidth, h)
                    g.fill(containingRoundRect)
                }
            }
            g.clip = clip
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

            scaledIcon.paintIcon(progressBar, g, offset2 - JBUIScale.scale(10), -JBUIScale.scale(6))

            // Draw stars ahead of the ship
            drawStars(g, w, h, offset2, iconWidth, velocity > 0)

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
            g.paint = LinearGradientPaint(
                0f,
                JBUIScale.scale(2f),
                0f,
                h - JBUIScale.scale(6f),
                floatArrayOf(
                    ONE_OVER_SEVEN * 1,
                    ONE_OVER_SEVEN * 2,
                    ONE_OVER_SEVEN * 3,
                    ONE_OVER_SEVEN * 4,
                    ONE_OVER_SEVEN * 5,
                    ONE_OVER_SEVEN * 6,
                    ONE_OVER_SEVEN * 7
                ),
                arrayOf(
                    DARCULA_COLOR,
                    Color.BLUE,
                    DARCULA_COLOR,
                    DARCULA_COLOR,
                    DARCULA_COLOR,
                    Color.BLUE,
                    DARCULA_COLOR
                )
            )

            StarTrekIcons.ENTERPRISE_ICON.paintIcon(progressBar, g, amountFull - JBUIScale.scale(10), -JBUIScale.scale(6))

            g.fill(
                RoundRectangle2D.Float(
                    2f * off,
                    2f * off,
                    amountFull - JBUIScale.scale(5f),
                    h - JBUIScale.scale(5f),
                    JBUIScale.scale(7f),
                    JBUIScale.scale(7f)
                )
            )

            // Draw stars ahead of the ship (after trail so they're not covered)
            val iconWidth = StarTrekIcons.ENTERPRISE_ICON.iconWidth
            drawStars(g, w, h, amountFull, iconWidth, true)

            g.translate(0, -(c.height - h) / 2)

            if (progressBar.isStringPainted) {
                paintString(g, b.left, b.top, barRectWidth, barRectHeight, amountFull, b)
            }
        } finally {
            config.restore()
        }
    }

    private fun initStars() {
        if (starsInitialized) return
        starsInitialized = true
        val rng = Random(42)
        stars.clear()
        for (i in 0 until STAR_COUNT) {
            stars.add(floatArrayOf(rng.nextFloat(), rng.nextFloat(), 1f + rng.nextFloat() * 1.5f))
        }
    }

    private fun drawStars(g: Graphics2D, w: Int, h: Int, shipX: Int, iconWidth: Int, movingRight: Boolean) {
        initStars()
        val oldColor = g.color
        g.color = STAR_COLOR
        for (star in stars) {
            val sx = (star[0] * w).toInt()
            val sy = (star[1] * (h - 4) + 2).toInt()
            val size = star[2]
            val ahead = if (movingRight) sx > shipX + iconWidth / 2 else sx < shipX - iconWidth / 2
            if (ahead) {
                g.fill(Ellipse2D.Float(sx.toFloat(), sy.toFloat(), size, size))
            }
        }
        g.color = oldColor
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
