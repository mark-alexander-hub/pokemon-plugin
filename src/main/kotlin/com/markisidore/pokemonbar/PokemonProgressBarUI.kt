package com.markisidore.pokemonbar

import com.intellij.ide.ui.laf.darcula.ui.DarculaProgressBarUI
import com.intellij.openapi.diagnostic.logger
import com.intellij.ui.Gray
import com.intellij.ui.JBColor
import com.intellij.ui.scale.JBUIScale
import java.awt.Color
import java.awt.Graphics
import java.awt.Graphics2D
import java.awt.RenderingHints
import java.awt.geom.Ellipse2D
import java.awt.geom.RoundRectangle2D
import java.awt.image.BufferedImage
import javax.imageio.ImageIO
import javax.swing.JComponent
import javax.swing.JProgressBar
import javax.swing.plaf.ComponentUI
import kotlin.math.PI
import kotlin.math.max
import kotlin.math.sin
import kotlin.random.Random

/**
 * The custom progress bar UI. One instance per JProgressBar; each instance
 * locks in ONE random Pokémon for its lifetime so the sprite doesn't
 * flicker-swap during a single load.
 *
 * Extends [DarculaProgressBarUI] rather than BasicProgressBarUI so we inherit
 * IntelliJ's LaF integration (theme colors, HiDPI scaling hooks).
 */
@Suppress("UseJBColor")
class PokemonProgressBarUI : DarculaProgressBarUI() {

    companion object {
        private val LOG = logger<PokemonProgressBarUI>()

        private val TRACK_COLOR: Color =
            JBColor.namedColor("ProgressBar.trackColor", JBColor(Gray.xC4, Gray.x55))
        private val PROGRESS_COLOR: Color =
            JBColor.namedColor("ProgressBar.progressColor", JBColor(Gray.x80, Gray.xA0))

        private const val BAR_HEIGHT = 20

        /**
         * Sprite size (unscaled). Sized to match the Dragon Ball Progress Bar
         * style — roughly the bar height with a small overhang.
         */
        private const val SPRITE_SIZE = 20

        /** Extra vertical padding — requested row height = BAR_HEIGHT + VERTICAL_PADDING. */
        private const val VERTICAL_PADDING = 10

        /** How long the Pokéball-catch flash lasts after hitting 100%. */
        private const val CATCH_FLASH_MS = 900L

        /** Min interval between particle spawns (ms). */
        private const val PARTICLE_SPAWN_INTERVAL_MS = 90L
    }

    private val pokemon: Pokemon = PokemonRegistry.random()
    private var frames: List<BufferedImage>? = null

    // Particle system
    private val particles: ArrayDeque<Particle> = ArrayDeque()
    private var lastParticleSpawnMs: Long = 0L

    // Catch-flash state: timestamp when progress first reached 100%.
    private var completedAtMs: Long = -1L

    init {
        LOG.debug("PokemonProgressBarUI created with ${pokemon.name}")
    }

    override fun installUI(c: JComponent) {
        super.installUI(c)
        // Force the actual JProgressBar to report a tall preferred/minimum size
        // so progress bars in dialogs (indexing, refactor previews, etc.) give
        // the sprite room to overflow the bar. The IDE status bar clamps this
        // to its own fixed row height — that's a Swing layout limitation we
        // can't work around without much more complexity.
        val tall = JBUIScale.scale(BAR_HEIGHT + VERTICAL_PADDING)
        val w = c.preferredSize?.width ?: JBUIScale.scale(146)
        c.preferredSize = java.awt.Dimension(w, tall)
        c.minimumSize = java.awt.Dimension(JBUIScale.scale(60), tall)
        c.isOpaque = false
    }

    override fun getPreferredSize(c: JComponent): java.awt.Dimension {
        val base = super.getPreferredSize(c)
        return java.awt.Dimension(base.width, JBUIScale.scale(BAR_HEIGHT + VERTICAL_PADDING))
    }

    override fun getMinimumSize(c: JComponent): java.awt.Dimension {
        val base = super.getMinimumSize(c)
        return java.awt.Dimension(base.width, JBUIScale.scale(BAR_HEIGHT + VERTICAL_PADDING))
    }

    override fun paintDeterminate(g: Graphics, c: JComponent) {
        val bar = c as? JProgressBar ?: return super.paintDeterminate(g, c)
        val progress = bar.percentComplete.coerceIn(0.0, 1.0)
        if (progress >= 1.0 && completedAtMs < 0) completedAtMs = System.currentTimeMillis()
        if (progress < 1.0) completedAtMs = -1L
        paintBar(g as Graphics2D, bar, progress, indeterminate = false)
    }

    override fun paintIndeterminate(g: Graphics, c: JComponent) {
        val bar = c as? JProgressBar ?: return super.paintIndeterminate(g, c)
        completedAtMs = -1L
        val t = (System.currentTimeMillis() % 3000L) / 3000.0
        val fakeProgress = if (t < 0.5) t * 2.0 else (1.0 - t) * 2.0
        paintBar(g as Graphics2D, bar, fakeProgress, indeterminate = true)
    }

    private fun paintBar(g: Graphics2D, bar: JProgressBar, progress: Double, indeterminate: Boolean) {
        val insets = bar.insets
        val w = bar.width - insets.left - insets.right
        val h = bar.height - insets.top - insets.bottom
        val barH = JBUIScale.scale(BAR_HEIGHT).coerceAtMost(h)
        val barY = insets.top + (h - barH) / 2
        val barX = insets.left

        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON)
        g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR)

        val arc = barH.toFloat()

        // 1. Track
        g.color = TRACK_COLOR
        g.fill(RoundRectangle2D.Float(barX.toFloat(), barY.toFloat(), w.toFloat(), barH.toFloat(), arc, arc))

        // 2. Fill
        val fillWidth = (w * progress).toInt()
        if (fillWidth > 0) {
            g.color = PROGRESS_COLOR
            g.fill(
                RoundRectangle2D.Float(
                    barX.toFloat(), barY.toFloat(),
                    fillWidth.toFloat(), barH.toFloat(),
                    arc, arc
                )
            )
        }

        // Always render at the ideal size — don't shrink to fit the component.
        // In dialog progress bars (indexing, builds) the full sprite shows;
        // in the status bar the container clips the overflow, but the bar
        // fill + in-bar portion of the sprite are still visible.
        val spriteSize = JBUIScale.scale(SPRITE_SIZE)

        val baseY = barY + barH / 2 - spriteSize / 2
        val (dx, dy) = spriteOffset(progress, barH, spriteSize)
        val spriteX = (barX + fillWidth - spriteSize / 2 + dx)
            .coerceAtLeast(barX)
            .coerceAtMost(barX + w - spriteSize)
        val spriteY = baseY + dy

        // 3. Trail particles (behind sprite, so emit before drawing sprite)
        val now = System.currentTimeMillis()
        maybeEmitParticles(now, spriteX + spriteSize / 2, spriteY + spriteSize / 2)
        paintParticles(g, now)

        // 4. Ground effect (shadow / ripple)
        paintGroundEffect(g, spriteX, spriteY, spriteSize, barH, barY)

        // 5. Sprite — drawn horizontally flipped so the Pokémon faces right
        // (Showdown sprites face left by default).
        val frame = currentFrame()
        if (frame != null) {
            g.drawImage(
                frame,
                spriteX + spriteSize, spriteY,              // dest top-right
                spriteX,               spriteY + spriteSize, // dest bottom-left (swapped x → mirror)
                0, 0, frame.width, frame.height,
                null
            )
        }

        // 6. Catch-flash at 100%
        if (!indeterminate && completedAtMs > 0) {
            paintCatchFlash(g, barX, barY, w, barH, now - completedAtMs)
        }
    }

    // ─── Motion math ──────────────────────────────────────────────────────

    private fun spriteOffset(progress: Double, barH: Int, spriteSize: Int): Pair<Int, Int> {
        val timePhase = (System.currentTimeMillis() % 2000L) / 2000.0 * 2.0 * PI * pokemon.speed
        val amp = JBUIScale.scale(4)

        return when (pokemon.motion) {
            MotionType.FLY   -> 0 to (sin(timePhase) * amp).toInt()
            MotionType.RUN   -> 0 to (barH / 2 - spriteSize / 2 + JBUIScale.scale(2))
            MotionType.SWIM  -> 0 to (sin(timePhase) * amp).toInt()
            MotionType.FLOAT -> 0 to (sin(timePhase * 0.6) * amp).toInt()
            MotionType.HOP   -> {
                val hopPhase = (progress * 8.0) % 1.0
                val hopY = -(4.0 * amp * hopPhase * (1.0 - hopPhase)).toInt()
                0 to hopY
            }
            MotionType.SLITHER -> {
                val sdx = (sin(timePhase * 2) * JBUIScale.scale(2)).toInt()
                sdx to (barH / 2 - spriteSize / 2 + JBUIScale.scale(2))
            }
            MotionType.IDLE -> 0 to (sin(timePhase * 0.3) * JBUIScale.scale(1)).toInt()
        }
    }

    private fun paintGroundEffect(
        g: Graphics2D, spriteX: Int, spriteY: Int, spriteSize: Int,
        barH: Int, barY: Int
    ) {
        when (pokemon.motion) {
            MotionType.SWIM -> {
                g.color = Color(255, 255, 255, 70)
                val rippleY = spriteY + spriteSize - JBUIScale.scale(2)
                val rippleW = spriteSize - JBUIScale.scale(4)
                g.fillOval(spriteX + JBUIScale.scale(2), rippleY, rippleW, JBUIScale.scale(2))
            }
            MotionType.FLY -> {
                g.color = Color(0, 0, 0, 40)
                val shadowY = barY + barH - JBUIScale.scale(2)
                g.fillOval(
                    spriteX + JBUIScale.scale(3), shadowY,
                    spriteSize - JBUIScale.scale(6), JBUIScale.scale(2)
                )
            }
            else -> { /* no effect */ }
        }
    }

    // ─── Particle trails ──────────────────────────────────────────────────

    private data class Particle(
        val x: Double, val y: Double,
        val vx: Double, val vy: Double,
        val sizePx: Int,
        val color: Color,
        val bornMs: Long,
        val lifeMs: Long
    )

    private fun maybeEmitParticles(now: Long, emitX: Int, emitY: Int) {
        if (pokemon.trail == TrailEffect.NONE) return
        if (now - lastParticleSpawnMs < PARTICLE_SPAWN_INTERVAL_MS) return
        lastParticleSpawnMs = now

        val p = createParticle(emitX, emitY, now) ?: return
        particles.addLast(p)
        // Cap to avoid unbounded growth if a bar is visible for a long time.
        while (particles.size > 32) particles.removeFirst()
    }

    private fun createParticle(emitX: Int, emitY: Int, now: Long): Particle? {
        val jx = (Random.nextDouble() - 0.5) * 3
        val jy = (Random.nextDouble() - 0.5) * 3
        return when (pokemon.trail) {
            TrailEffect.NONE -> null
            TrailEffect.SPARKS -> Particle(
                x = emitX.toDouble() + jx, y = emitY.toDouble() + jy,
                vx = -Random.nextDouble(0.2, 0.8), vy = Random.nextDouble(-0.4, 0.4),
                sizePx = JBUIScale.scale(2),
                color = Color(255, 230, 80, 220),
                bornMs = now, lifeMs = 400L
            )
            TrailEffect.EMBERS -> Particle(
                x = emitX.toDouble() + jx, y = emitY.toDouble() + jy,
                vx = -Random.nextDouble(0.1, 0.4), vy = -Random.nextDouble(0.3, 0.9),
                sizePx = JBUIScale.scale(2),
                color = Color(255, 130, 30, 200),
                bornMs = now, lifeMs = 600L
            )
            TrailEffect.FROST -> Particle(
                x = emitX.toDouble() + jx, y = emitY.toDouble() + jy,
                vx = -Random.nextDouble(0.2, 0.5), vy = Random.nextDouble(-0.2, 0.2),
                sizePx = JBUIScale.scale(2),
                color = Color(180, 220, 255, 210),
                bornMs = now, lifeMs = 700L
            )
            TrailEffect.POISON -> Particle(
                x = emitX.toDouble() + jx, y = emitY.toDouble() + jy,
                vx = -Random.nextDouble(0.1, 0.3), vy = -Random.nextDouble(0.1, 0.5),
                sizePx = JBUIScale.scale(3),
                color = Color(170, 80, 200, 180),
                bornMs = now, lifeMs = 750L
            )
            TrailEffect.SPARKLE -> Particle(
                x = emitX.toDouble() + jx, y = emitY.toDouble() + jy,
                vx = -Random.nextDouble(0.0, 0.3), vy = Random.nextDouble(-0.3, 0.3),
                sizePx = JBUIScale.scale(2),
                color = Color(255, 180, 230, 220),
                bornMs = now, lifeMs = 650L
            )
            TrailEffect.WATER -> Particle(
                x = emitX.toDouble() + jx, y = emitY.toDouble() + jy,
                vx = -Random.nextDouble(0.2, 0.5), vy = Random.nextDouble(0.1, 0.5),
                sizePx = JBUIScale.scale(2),
                color = Color(110, 180, 255, 210),
                bornMs = now, lifeMs = 500L
            )
        }
    }

    private fun paintParticles(g: Graphics2D, now: Long) {
        val iter = particles.iterator()
        while (iter.hasNext()) {
            val p = iter.next()
            val age = now - p.bornMs
            if (p.lifeMs <= 0 || age > p.lifeMs) {
                iter.remove()
                continue
            }
            val lifeFrac = age.toDouble() / p.lifeMs
            val alpha = max(0, ((1.0 - lifeFrac) * p.color.alpha).toInt()).coerceAtMost(255)
            val px = p.x + p.vx * age
            val py = p.y + p.vy * age
            g.color = Color(p.color.red, p.color.green, p.color.blue, alpha)
            g.fill(Ellipse2D.Double(px, py, p.sizePx.toDouble(), p.sizePx.toDouble()))
        }
    }

    // ─── Pokéball catch flash ─────────────────────────────────────────────

    /**
     * At 100%, a Pokéball appears centred on the bar: a quick white flash,
     * then the ball grows + fades out. No sprite asset needed — we draw it.
     */
    private fun paintCatchFlash(g: Graphics2D, barX: Int, barY: Int, w: Int, barH: Int, ageMs: Long) {
        if (ageMs > CATCH_FLASH_MS) return
        val t = ageMs.toDouble() / CATCH_FLASH_MS  // 0..1

        // White flash for first 15% of the animation
        if (t < 0.15) {
            val flashAlpha = ((0.15 - t) / 0.15 * 180).toInt().coerceIn(0, 200)
            g.color = Color(255, 255, 255, flashAlpha)
            g.fill(
                RoundRectangle2D.Float(
                    barX.toFloat(), barY.toFloat(),
                    w.toFloat(), barH.toFloat(),
                    barH.toFloat(), barH.toFloat()
                )
            )
        }

        // Pokéball grows & fades out
        val ballPhase = t.coerceAtLeast(0.05)
        val maxBallSize = JBUIScale.scale(BAR_HEIGHT + 6)
        val ballSize = (maxBallSize * (0.6 + 0.6 * ballPhase)).toInt()
        val ballAlpha = ((1.0 - t) * 255).toInt().coerceIn(0, 255)
        val cx = barX + w / 2 - ballSize / 2
        val cy = barY + barH / 2 - ballSize / 2
        drawPokeball(g, cx, cy, ballSize, ballAlpha)
    }

    /** Draws a Pokéball: red top, white bottom, black band + centre button. */
    private fun drawPokeball(g: Graphics2D, x: Int, y: Int, size: Int, alpha: Int) {
        if (size <= 0) return
        val red = Color(230, 60, 50, alpha)
        val white = Color(245, 245, 245, alpha)
        val black = Color(30, 30, 30, alpha)

        g.color = white
        g.fill(Ellipse2D.Float(x.toFloat(), y.toFloat(), size.toFloat(), size.toFloat()))

        val oldClip = g.clip
        g.clip = Ellipse2D.Float(x.toFloat(), y.toFloat(), size.toFloat(), size.toFloat())
        g.color = red
        g.fillRect(x, y, size, size / 2)
        g.clip = oldClip

        g.color = black
        val bandH = max(1, size / 10)
        g.fillRect(x, y + size / 2 - bandH / 2, size, bandH)

        val btnSize = max(2, size / 4)
        val bx = x + size / 2 - btnSize / 2
        val by = y + size / 2 - btnSize / 2
        g.color = black
        g.fill(Ellipse2D.Float(bx.toFloat(), by.toFloat(), btnSize.toFloat(), btnSize.toFloat()))
        val innerSize = max(1, btnSize - max(1, size / 16))
        val ix = x + size / 2 - innerSize / 2
        val iy = y + size / 2 - innerSize / 2
        g.color = white
        g.fill(Ellipse2D.Float(ix.toFloat(), iy.toFloat(), innerSize.toFloat(), innerSize.toFloat()))
    }

    // ─── Frame loading ────────────────────────────────────────────────────

    private fun currentFrame(): BufferedImage? {
        val loaded = frames ?: loadFrames().also { frames = it }
        if (loaded.isEmpty()) return null
        val frameDurationMs = (250 / pokemon.speed).toLong().coerceAtLeast(60)
        val idx = ((System.currentTimeMillis() / frameDurationMs) % loaded.size).toInt()
        return loaded[idx]
    }

    private fun loadFrames(): List<BufferedImage> {
        val result = mutableListOf<BufferedImage>()
        for (i in 1..pokemon.frameCount) {
            val path = pokemon.framePath(i)
            try {
                val img = PokemonProgressBarUI::class.java.getResourceAsStream(path)?.use { ImageIO.read(it) }
                if (img != null) result.add(img)
            } catch (e: Exception) {
                LOG.warn("Failed to load sprite $path", e)
            }
        }
        if (result.isEmpty()) {
            LOG.warn("No frames loaded for ${pokemon.name} (folder=${pokemon.folder})")
        }
        return result
    }
}

/**
 * Factory shim registered with Swing's UIManager. Swing calls the static
 * `createUI(JComponent)` method via reflection when it needs a UI delegate
 * for a JProgressBar, and expects that call to return the actual delegate.
 *
 * We can't put `createUI` directly on [PokemonProgressBarUI] because its
 * parent (BasicProgressBarUI) already declares a static `createUI` with the
 * same JVM signature, and Kotlin refuses the collision. Routing through a
 * separate class sidesteps the problem entirely.
 */
class PokemonProgressBarUIFactory {
    companion object {
        @JvmStatic
        @Suppress("UNUSED_PARAMETER")
        fun createUI(c: JComponent): ComponentUI = PokemonProgressBarUI()
    }
}

