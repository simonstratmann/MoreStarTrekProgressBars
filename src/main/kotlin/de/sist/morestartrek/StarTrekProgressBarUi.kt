package de.sist.morestartrek

import com.intellij.ide.ui.laf.darcula.ui.DarculaProgressBarUI
import com.intellij.ui.scale.JBUIScale
import com.intellij.util.ui.ImageUtil
import com.intellij.util.ui.JBInsets
import com.intellij.util.ui.UIUtilities
import java.awt.Color
import java.awt.Dimension
import java.awt.Graphics
import java.awt.Graphics2D
import java.awt.LinearGradientPaint
import java.awt.MultipleGradientPaint
import java.awt.Rectangle
import java.awt.RenderingHints
import java.awt.geom.AffineTransform
import java.awt.geom.RoundRectangle2D
import java.awt.image.BufferedImage
import javax.swing.Icon
import javax.swing.JComponent
import javax.swing.JProgressBar
import kotlin.math.max
import kotlin.math.min

open class StarTrekProgressBarUi : DarculaProgressBarUI() {

    companion object {
        private const val ONE_OVER_SEVEN = 1f / 7
        private val DARCULA_COLOR = Color(62, 65, 70)
        private val GRADIENT_COLORS = arrayOf(
            DARCULA_COLOR, Color.BLUE, DARCULA_COLOR, DARCULA_COLOR, DARCULA_COLOR, Color.BLUE, DARCULA_COLOR
        )
        private val GRADIENT_FRACTIONS = floatArrayOf(
            ONE_OVER_SEVEN * 1, ONE_OVER_SEVEN * 2, ONE_OVER_SEVEN * 3,
            ONE_OVER_SEVEN * 4, ONE_OVER_SEVEN * 5, ONE_OVER_SEVEN * 6,
            ONE_OVER_SEVEN * 7
        )
        private val BAR_HEIGHT = JBUIScale.scale(6f)
        private val BAR_RADIUS = JBUIScale.scale(3f)
    }

    @Volatile
    private var indeterminateOffset = 0f
    private var velocity = 1

    override fun getPreferredSize(c: JComponent?): Dimension {
        val size = super.getPreferredSize(c)
        if (c !is JProgressBar) return size
        return Dimension(size.width, JBUIScale.scale(20))
    }

    override fun paintIndeterminate(g: Graphics?, component: JComponent?) {
        val g2d = g as? Graphics2D ?: return
        component ?: return
        if (isProgressBarInvalid()) return

        g2d.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON)
        g2d.setRenderingHint(RenderingHints.KEY_STROKE_CONTROL, RenderingHints.VALUE_STROKE_NORMALIZE)

        try {
            val r = Rectangle(progressBar.size)
            if (component.isOpaque && component.parent != null) {
                g2d.color = component.parent.background
                g2d.fill(r)
            }

            JBInsets.removeFrom(r, progressBar.insets)

            drawTrack(g2d, r)
            drawEnterpriseIndeterminate(g2d, component)

            if (progressBar.isStringPainted) {
                paintString(g2d, progressBar.insets.left, progressBar.insets.top, r.width, r.height, boxRect.x, boxRect.width)
            }
        } finally {
            g2d.dispose()
        }
    }

    override fun paintDeterminate(g: Graphics?, component: JComponent?) {
        val g2d = g as? Graphics2D ?: return
        component ?: return
        if (isProgressBarInvalid()) return

        g2d.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON)
        g2d.setRenderingHint(RenderingHints.KEY_STROKE_CONTROL, RenderingHints.VALUE_STROKE_NORMALIZE)

        try {
            val r = Rectangle(progressBar.size)
            if (component.isOpaque && component.parent != null) {
                g2d.color = component.parent.background
                g2d.fill(r)
            }

            val insets = progressBar.insets
            JBInsets.removeFrom(r, insets)
            val amountFull = getAmountFull(insets, r.width, r.height)

            val yOffset = r.y + (r.height - progressBar.preferredSize.height) / 2f

            // Background track
            g2d.color = DARCULA_COLOR
            g2d.fill(RoundRectangle2D.Float(r.x.toFloat(), yOffset, r.width.toFloat(), BAR_HEIGHT, BAR_RADIUS, BAR_RADIUS))

            // Filled portion with gradient
            if (amountFull > 0) {
                g2d.paint = LinearGradientPaint(
                    r.x.toFloat(), 0f, (r.x + r.width).toFloat(), 0f,
                    GRADIENT_FRACTIONS,
                    GRADIENT_COLORS
                )
                g2d.fill(RoundRectangle2D.Float(r.x.toFloat(), yOffset, amountFull.toFloat(), BAR_HEIGHT, BAR_RADIUS, BAR_RADIUS))
            }

            drawEnterpriseDeterminate(g2d, component, amountFull)

            if (progressBar.isStringPainted) {
                paintString(g2d, insets.left, insets.top, r.width, r.height, amountFull, insets)
            }
        } finally {
            g2d.dispose()
        }
    }

    private fun drawTrack(g2d: Graphics2D, r: Rectangle) {
        val yOffset = r.y + (r.height - progressBar.preferredSize.height) / 2f
        val step = JBUIScale.scale(6)
        val x1 = (r.x + animationIndex * step * 2).toFloat()
        val x2 = (r.x + frameCount * step + animationIndex * step * 2).toFloat()
        val yMid = yOffset + BAR_HEIGHT / 2f
        val shape = RoundRectangle2D.Float(r.x.toFloat(), yOffset, r.width.toFloat(), BAR_HEIGHT, BAR_RADIUS, BAR_RADIUS)

        if (x1 != x2) {
            g2d.paint = LinearGradientPaint(x1, yMid, x2, yMid, GRADIENT_FRACTIONS, GRADIENT_COLORS, MultipleGradientPaint.CycleMethod.REPEAT)
        } else {
            g2d.color = DARCULA_COLOR
        }
        g2d.fill(shape)
    }

    private fun drawEnterpriseIndeterminate(g2d: Graphics2D, c: JComponent) {
        val icon = if (velocity > 0) StarTrekIcons.ENTERPRISE_ICON else StarTrekIcons.ENTERPRISE_REVERSED_ICON
        val img = iconToBufferedImage(icon)
        val imgW = img.width.toFloat()
        val imgH = img.height.toFloat()

        indeterminateOffset += velocity
        when {
            indeterminateOffset >= c.width + imgW -> {
                indeterminateOffset = -imgW
                velocity = 1
            }
            indeterminateOffset <= -imgW -> {
                indeterminateOffset = c.width + imgW
                velocity = -1
            }
        }

        val tx = min(max(-imgW, indeterminateOffset - imgW / 2f), c.width.toFloat())
        val ty = (c.height - imgH) / 2f
        g2d.drawImage(img, affineTransform(tx, ty), null)
    }

    private fun drawEnterpriseDeterminate(g2d: Graphics2D, c: JComponent, amountFull: Int) {
        val img = iconToBufferedImage(StarTrekIcons.ENTERPRISE_ICON)
        val imgW = img.width.toFloat()
        val imgH = img.height.toFloat()

        val tx = min(max(0f, amountFull - imgW / 2f), c.width - imgW)
        val ty = (c.height - imgH) / 2f
        g2d.drawImage(img, affineTransform(tx, ty), null)
    }

    private fun paintString(g: Graphics2D, x: Int, y: Int, w: Int, h: Int, fillStart: Int, amountFull: Int) {
        val progressString = progressBar.string
        g.font = progressBar.font
        val renderLocation = getStringPlacement(g, progressString, x, y, w, h)
        val oldClip = g.clipBounds

        g.color = selectionBackground
        UIUtilities.drawString(progressBar, g, progressString, renderLocation.x, renderLocation.y)
        g.color = selectionForeground
        g.clipRect(fillStart, y, amountFull, h)
        UIUtilities.drawString(progressBar, g, progressString, renderLocation.x, renderLocation.y)
        g.clip = oldClip
    }

    private fun isProgressBarInvalid(): Boolean =
        progressBar.width - (progressBar.insets.left + progressBar.insets.right) <= 0
            || progressBar.height - (progressBar.insets.top + progressBar.insets.bottom) <= 0

    private fun iconToBufferedImage(icon: Icon): BufferedImage {
        val img = ImageUtil.createImage(icon.iconWidth, icon.iconHeight, BufferedImage.TYPE_INT_ARGB)
        val ig = img.createGraphics()
        icon.paintIcon(null, ig, 0, 0)
        ig.dispose()
        return img
    }

    private fun affineTransform(tx: Float, ty: Float): AffineTransform =
        AffineTransform().apply {
            translate(tx.toDouble(), ty.toDouble())
        }
}
