package com.blockblast

import android.content.Context
import android.content.Intent
import android.graphics.*
import android.net.Uri
import android.os.SystemClock
import android.view.HapticFeedbackConstants
import android.view.MotionEvent
import android.view.View
import java.util.Locale
import kotlin.math.*
import kotlin.random.Random

// TODO: Thay link Facebook tác giả tại đây
private const val AUTHOR_FB_URL = "https://www.facebook.com/"

private val TIER_TEXT = arrayOf("", "Kh\u00e1 \u0111\u1ea5y!", "R\u1ea5t t\u1ed1t!", "Xu\u1ea5t s\u1eafc!", "B\u00e1 kh\u00ed!!", "\u0110i\u00ean r\u1ed3!! Thi\u00ean t\u00e0i!")
private val TIER_COL = intArrayOf(
    0,
    0xFF9BE7FF.toInt(),
    0xFF7CFF8A.toInt(),
    0xFF5DD6FF.toInt(),
    0xFFFF9A3C.toInt(),
    0xFFFF5DA2.toInt()
)

private fun mix(c: Int, t: Int, k: Float) = Color.rgb(
    (Color.red(c) + (Color.red(t) - Color.red(c)) * k).toInt(),
    (Color.green(c) + (Color.green(t) - Color.green(c)) * k).toInt(),
    (Color.blue(c) + (Color.blue(t) - Color.blue(c)) * k).toInt()
)

class GameView(ctx: Context) : View(ctx) {
    private class Fx(val r: Int, val c: Int, val col: Int, val t0: Long)
    private class Beam(val isRow: Boolean, val idx: Int, val col: Int, val t0: Long)
    private class Part(var x: Float, var y: Float, var vx: Float, var vy: Float, var life: Float, val col: Int, val s: Float)
    private class Pop(val t: String, val col: Int, val t0: Long, val dy: Float, val big: Float)
    private class Btn(val r: RectF, val fn: () -> Unit)
    private class Ring(val x: Float, val y: Float, val t0: Long, val n: Int)

    private val e = Engine()
    private val prefs = ctx.getSharedPreferences("bb", 0)
    private val p = Paint(Paint.ANTI_ALIAS_FLAG)
    private val rect = RectF()
    private val path = Path()
    private val sfx = Sfx(ctx).also { it.on = prefs.getBoolean("snd", true) }
    private val d = resources.displayMetrics.density

    private var themeIdx = prefs.getInt("theme", 0).coerceIn(0, THEMES.lastIndex)
    private var autoTheme = prefs.getBoolean("auto_theme", true)
    private var hapticOn = prefs.getBoolean("haptic", true)
    private var gfxLevel = prefs.getInt("gfx", 2).coerceIn(0, 2) // 0 Thấp, 1 Vừa, 2 Cao
    private var theme: GameTheme = THEMES[themeIdx]
    private var previousTheme: GameTheme? = null
    private var themeTransitionAt = 0L
    private val themeTransitionMs = 720L

    private var bg: Shader? = null
    private var best = prefs.getInt("best", 0)
    private var mode = 0 // 0 menu, 1 playing, 2 game over
    private var showSettings = false
    private var cell = 0f
    private var bx = 0f
    private var by = 0f
    private var size = 0f
    private var trayCy = 0f
    private var dragI = -1
    private var dx = 0f
    private var dy = 0f
    private var dk = 0f
    private val fx = ArrayList<Fx>()
    private val beams = ArrayList<Beam>()
    private val parts = ArrayList<Part>()
    private val pops = ArrayList<Pop>()
    private val btns = ArrayList<Btn>()
    private var popCells = HashSet<Int>()
    private var popT = 0L
    private var scorePopT = 0L
    private var shake = 0f
    private var last = SystemClock.uptimeMillis()
    private var overAt = 0L
    private var seenDeal = -1
    private var dealT = 0L
    private var paused = false
    private var shown = 0f
    private val rings = ArrayList<Ring>()
    private var popR = 0f
    private var popC = 0f
    private var tilt = 0f
    private var lastDx = 0f
    private var retI = -1
    private var retX = 0f
    private var retY = 0f
    private var retT = 0L
    private var lastMode = 0
    private var modeT = 0L
    private var glow: Bitmap? = null
    private var tints = Array(7) { PorterDuffColorFilter(theme.cols[it], PorterDuff.Mode.SRC_IN) }
    private var sprites: Array<Bitmap> = emptyArray()
    private val bp = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)

    override fun onSizeChanged(w: Int, h: Int, ow: Int, oh: Int) {
        size = min(w - 28 * d, (h - 260 * d) / 1.34f)
        cell = size / N
        bx = (w - size) / 2f
        by = max(144 * d, (h - size * 1.36f) / 2f + 44 * d)
        trayCy = by + size + cell * 1.95f
        applyTheme(themeIdx, save = false)
        glow = Bitmap.createBitmap(96, 96, Bitmap.Config.ARGB_8888).also { g ->
            val pp = Paint(Paint.ANTI_ALIAS_FLAG)
            pp.shader = RadialGradient(
                48f, 48f, 48f,
                intArrayOf(0x44FFFFFF, 0x00FFFFFF),
                null, Shader.TileMode.CLAMP
            )
            Canvas(g).drawCircle(48f, 48f, 48f, pp)
        }
    }

    private fun applyTheme(idx: Int, save: Boolean = true) {
        val nextIdx = ((idx % THEMES.size) + THEMES.size) % THEMES.size
        if (nextIdx != themeIdx && height > 0) {
            previousTheme = theme
            themeTransitionAt = SystemClock.uptimeMillis()
        }
        themeIdx = nextIdx
        theme = THEMES[themeIdx]
        tints = Array(7) { PorterDuffColorFilter(theme.cols[it], PorterDuff.Mode.SRC_IN) }
        if (height > 0) {
            bg = LinearGradient(0f, 0f, 0f, height.toFloat(), theme.bgTop, theme.bgBot, Shader.TileMode.CLAMP)
        }
        if (cell > 0f) {
            makeSprites(max(8, cell.toInt()))
        }
        if (save) prefs.edit().putInt("theme", themeIdx).apply()
    }

    override fun onWindowFocusChanged(hasFocus: Boolean) {
        super.onWindowFocusChanged(hasFocus)
        if (!hasFocus && mode == 1) paused = true
    }

    override fun onDetachedFromWindow() {
        super.onDetachedFromWindow()
        sfx.release()
    }

    private fun toggleSnd() {
        sfx.on = !sfx.on
        prefs.edit().putBoolean("snd", sfx.on).apply()
    }

    private fun openAuthorFb() {
        try {
            val intent = Intent(Intent.ACTION_VIEW, Uri.parse(AUTHOR_FB_URL))
            context.startActivity(intent)
        } catch (_: Exception) {
        }
    }

    private fun fade(cv: Canvas, now: Long, w: Float, h: Float) {
        if (mode != lastMode) {
            modeT = if (mode == 2) 0L else now
            lastMode = mode
        }
        val k = 1f - ((now - modeT) / 320f).coerceIn(0f, 1f)
        if (k > 0f) {
            p.shader = null
            p.color = mix(theme.bgBot, 0, 0.3f)
            p.alpha = (255 * k * k).toInt()
            cv.drawRect(0f, 0f, w, h, p)
        }
    }

    private fun wave(cv: Canvas, t: String, cx: Float, y: Float, sz: Float, now: Long, off: Int) {
        p.textSize = sz
        p.typeface = Typeface.DEFAULT_BOLD
        val ws = t.map { p.measureText(it.toString()) }
        var x = cx - ws.sum() / 2f
        t.forEachIndexed { i, ch ->
            val yy = y + sin(now / 320f + (i + off) * 0.65f) * 5.5f * d
            txt(cv, ch.toString(), x + ws[i] / 2f, yy, sz, theme.cols[(i + off) % 7], 255, true)
            x += ws[i]
        }
    }

    private fun rr(cv: Canvas, x: Float, y: Float, w: Float, h: Float, r: Float, col: Int, a: Int = 255) {
        p.shader = null
        p.style = Paint.Style.FILL
        p.color = col
        p.alpha = a
        rect.set(x, y, x + w, y + h)
        cv.drawRoundRect(rect, r, r, p)
    }

    private fun rrStroke(cv: Canvas, x: Float, y: Float, w: Float, h: Float, r: Float, strokeW: Float, col: Int, a: Int = 255) {
        p.shader = null
        p.style = Paint.Style.STROKE
        p.strokeWidth = strokeW
        p.color = col
        p.alpha = a
        rect.set(x, y, x + w, y + h)
        cv.drawRoundRect(rect, r, r, p)
        p.style = Paint.Style.FILL
    }

    private fun txt(
        cv: Canvas, t: String, x: Float, y: Float, sz: Float,
        col: Int = Color.WHITE, a: Int = 255, stroke: Boolean = false
    ) {
        p.shader = null
        p.textSize = sz
        p.typeface = Typeface.DEFAULT_BOLD
        p.textAlign = Paint.Align.CENTER
        if (stroke) {
            p.style = Paint.Style.STROKE
            p.strokeWidth = sz * 0.14f
            p.strokeJoin = Paint.Join.ROUND
            p.color = 0xFF0E1438.toInt()
            p.alpha = a
            cv.drawText(t, x, y, p)
            p.style = Paint.Style.FILL
            p.setShadowLayer(sz * 0.22f, 0f, 2f * d, mix(col, 0, 0.45f))
        }
        p.color = col
        p.alpha = a
        cv.drawText(t, x, y, p)
        p.clearShadowLayer()
    }

    private fun drawCrown(cv: Canvas, cx: Float, cy: Float, sz: Float, col: Int, a: Int = 255) {
        val hw = sz * 0.56f
        val hh = sz * 0.42f
        path.reset()
        path.moveTo(cx - hw, cy + hh)
        path.lineTo(cx - hw * 1.08f, cy - hh * 0.55f)
        path.lineTo(cx - hw * 0.42f, cy + hh * 0.12f)
        path.lineTo(cx, cy - hh)
        path.lineTo(cx + hw * 0.42f, cy + hh * 0.12f)
        path.lineTo(cx + hw * 1.08f, cy - hh * 0.55f)
        path.lineTo(cx + hw, cy + hh)
        path.close()
        p.shader = null
        p.style = Paint.Style.FILL
        p.color = col
        p.alpha = a
        cv.drawPath(path, p)
        rr(cv, cx - hw, cy + hh * 1.08f, hw * 2f, sz * 0.13f, sz * 0.06f, col, a)
    }

    private fun drawSpeaker(cv: Canvas, cx: Float, cy: Float, sz: Float, on: Boolean) {
        p.shader = null
        p.style = Paint.Style.FILL
        p.color = Color.WHITE
        p.alpha = 235
        val s = sz * 0.42f
        path.reset()
        path.moveTo(cx - s * 0.9f, cy - s * 0.35f)
        path.lineTo(cx - s * 0.35f, cy - s * 0.35f)
        path.lineTo(cx + s * 0.25f, cy - s * 0.85f)
        path.lineTo(cx + s * 0.25f, cy + s * 0.85f)
        path.lineTo(cx - s * 0.35f, cy + s * 0.35f)
        path.lineTo(cx - s * 0.9f, cy + s * 0.35f)
        path.close()
        cv.drawPath(path, p)

        p.style = Paint.Style.STROKE
        p.strokeCap = Paint.Cap.ROUND
        p.strokeWidth = 2.2f * d
        if (on) {
            rect.set(cx + s * 0.1f, cy - s * 0.45f, cx + s * 0.72f, cy + s * 0.45f)
            cv.drawArc(rect, -55f, 110f, false, p)
            rect.set(cx + s * 0.22f, cy - s * 0.82f, cx + s * 1.15f, cy + s * 0.82f)
            cv.drawArc(rect, -55f, 110f, false, p)
        } else {
            p.color = 0xFFFF6B6B.toInt()
            cv.drawLine(cx + s * 0.5f, cy - s * 0.45f, cx + s * 1.15f, cy + s * 0.45f, p)
            cv.drawLine(cx + s * 1.15f, cy - s * 0.45f, cx + s * 0.5f, cy + s * 0.45f, p)
        }
        p.style = Paint.Style.FILL
    }

    private fun drawFacebookIcon(cv: Canvas, cx: Float, cy: Float, r: Float) {
        p.shader = null
        p.style = Paint.Style.FILL
        p.color = 0xFF1877F2.toInt()
        p.alpha = 255
        cv.drawCircle(cx, cy, r, p)
        rrStroke(cv, cx - r, cy - r, r * 2f, r * 2f, r, 1.4f * d, 0x88FFFFFF.toInt())
        p.color = Color.WHITE
        p.textAlign = Paint.Align.CENTER
        p.typeface = Typeface.DEFAULT_BOLD
        p.textSize = r * 1.45f
        cv.drawText("f", cx + r * 0.04f, cy + r * 0.52f, p)
    }

    private fun makeSprites(s: Int) {
        val cols = theme.cols + Color.WHITE
        sprites = Array(cols.size) { k ->
            val bm = Bitmap.createBitmap(s, s, Bitmap.Config.ARGB_8888)
            val c = Canvas(bm)
            val col = cols[k]
            val pp = Paint(Paint.ANTI_ALIAS_FLAG)
            val m = s * 0.03f
            val rd = s * 0.18f

            pp.color = mix(col, 0, 0.42f)
            rect.set(m, m, s - m, s - m)
            c.drawRoundRect(rect, rd, rd, pp)

            pp.shader = LinearGradient(
                0f, 0f, 0f, s.toFloat(),
                mix(col, Color.WHITE, 0.42f),
                mix(col, 0, 0.14f),
                Shader.TileMode.CLAMP
            )
            rect.set(m + s * 0.035f, m + s * 0.03f, s - m - s * 0.035f, s - m - s * 0.065f)
            c.drawRoundRect(rect, rd * 0.86f, rd * 0.86f, pp)

            pp.shader = null
            pp.color = col
            rect.set(s * 0.21f, s * 0.20f, s * 0.79f, s * 0.75f)
            c.drawRoundRect(rect, s * 0.10f, s * 0.10f, pp)

            pp.color = Color.WHITE
            pp.alpha = 115
            rect.set(s * 0.16f, s * 0.09f, s * 0.84f, s * 0.18f)
            c.drawRoundRect(rect, s * 0.05f, s * 0.05f, pp)
            bm
        }
    }

    private fun block(cv: Canvas, x: Float, y: Float, s: Float, col: Int, a: Int = 255, sc: Float = 1f) {
        if (sprites.isEmpty()) return
        val ci = if (col == Color.WHITE) 7 else theme.cols.indexOf(col).coerceAtLeast(0)
        val w = s * sc
        val m = (s - w) / 2f
        bp.alpha = a
        rect.set(x + m, y + m, x + m + w, y + m + w)
        cv.drawBitmap(sprites[ci], null, rect, bp)
    }

    private fun piece(cv: Canvas, s: Shape, cx: Float, cy: Float, sz: Float, col: Int, a: Int = 255, sc: Float = 1f) {
        for ((i, j) in s.cells) {
            block(cv, cx + (j - s.w / 2f) * sz, cy + (i - s.h / 2f) * sz, sz, col, a, sc)
        }
    }

    private fun pieceShadow(cv: Canvas, s: Shape, cx: Float, cy: Float, sz: Float, a: Int) {
        for ((i, j) in s.cells) {
            val x = cx + (j - s.w / 2f) * sz
            val y = cy + (i - s.h / 2f) * sz
            rr(cv, x + sz * 0.08f, y + sz * 0.14f, sz * 0.94f, sz * 0.94f, sz * 0.18f, 0xFF050818.toInt(), a)
        }
    }

    private fun pill(cv: Canvas, cx: Float, y: Float, w: Float, h: Float, label: String, primary: Boolean, fn: () -> Unit) {
        val x = cx - w / 2f
        btns.add(Btn(RectF(x, y, x + w, y + h), fn))
        val baseCol = if (primary) 0xFF38CB5C.toInt() else 0xFF3E52B8.toInt()
        val topCol = if (primary) 0xFF52E075.toInt() else 0xFF546AE0.toInt()
        rr(cv, x, y + 4 * d, w, h, h / 2f, mix(baseCol, 0, 0.42f))
        p.shader = LinearGradient(x, y, x, y + h, topCol, baseCol, Shader.TileMode.CLAMP)
        p.style = Paint.Style.FILL
        p.alpha = 255
        rect.set(x, y, x + w, y + h)
        cv.drawRoundRect(rect, h / 2f, h / 2f, p)
        p.shader = null
        rr(cv, x + h * 0.25f, y + 3 * d, w - h * 0.5f, h * 0.18f, h * 0.09f, Color.WHITE, 55)
        txt(cv, label, cx, y + h / 2f + h * 0.15f, h * 0.39f)
    }

    private fun slotX(i: Int) = bx + size * (i + 0.5f) / 3f

    private fun start() {
        paused = false
        showSettings = false
        shown = 0f
        e.reset()
        fx.clear()
        beams.clear()
        parts.clear()
        pops.clear()
        rings.clear()
        seenDeal = -1
        mode = 1
        last = SystemClock.uptimeMillis()
    }

    private fun finish() {
        mode = 2
        overAt = SystemClock.uptimeMillis()
        sfx.play("over")
        if (e.score > best) {
            best = e.score
            prefs.edit().putInt("best", best).apply()
        }
    }

    private fun snap(): Pair<Int, Int>? {
        if (dragI < 0) return null
        val s = e.tray[dragI] ?: return null
        val py = dy - cell * 2.2f * dk
        val fr = (py - by) / cell - s.h / 2f
        val fc = (dx - bx) / cell - s.w / 2f
        val r0 = fr.roundToInt()
        val c0 = fc.roundToInt()
        if (e.fits(e.g, s, r0, c0)) return r0 to c0

        var bestPos: Pair<Int, Int>? = null
        var bestScore = Float.MAX_VALUE
        for (r in (r0 - 1)..(r0 + 1)) {
            for (c in (c0 - 1)..(c0 + 1)) {
                if (!e.fits(e.g, s, r, c)) continue
                val dist = hypot(r - fr, c - fc)
                if (dist > 0.85f) continue
                val t = e.cp(e.g)
                e.put(t, s, r, c, 1)
                val (rows, cols) = e.fullLines(t)
                val clearBonus = if (rows.isNotEmpty() || cols.isNotEmpty()) 0.18f else 0f
                val sc = dist - clearBonus
                if (sc < bestScore) {
                    bestScore = sc
                    bestPos = r to c
                }
            }
        }
        return bestPos
    }

    private fun drop(i: Int, r: Int, c: Int) {
        val now = SystemClock.uptimeMillis()
        val s = e.tray[i]!!
        val dragCol = e.col[i]
        popCells = HashSet(s.cells.map { (a, b) -> (r + a) * N + c + b })
        popT = now
        scorePopT = now
        popR = r + (s.h - 1) / 2f
        popC = c + (s.w - 1) / 2f

        val m = e.place(i, r, c)
        if (hapticOn) {
            performHapticFeedback(if (m.lines > 0) HapticFeedbackConstants.LONG_PRESS else HapticFeedbackConstants.KEYBOARD_TAP)
        }
        sfx.play("place", 1f + (r % 3) * 0.04f)

        if (m.lines > 0) {
            sfx.play("clear${min(m.lines, 4)}", 1f + min(m.combo, 8) * 0.045f)
            if (gfxLevel >= 1) {
                m.clearedRows.forEach { row -> beams.add(Beam(true, row, dragCol, now)) }
                m.clearedCols.forEach { col -> beams.add(Beam(false, col, dragCol, now)) }
            }
            if (gfxLevel >= 2 && (m.lines >= 2 || m.perfect)) {
                val cx = bx + (m.cleared.map { it.second }.average().toFloat() + 0.5f) * cell
                val cy = by + (m.cleared.map { it.first }.average().toFloat() + 0.5f) * cell
                rings.add(Ring(cx, cy, now, m.lines))
            }
        }
        if (m.perfect) sfx.play("perfect")

        val review = when {
            m.perfect -> "ALL CLEAR! QUA DINH!"
            m.lines >= 3 -> "NUOC DI SIEU HANG"
            m.lines == 2 -> "NUOC DI CHIEN THUAT"
            m.lines == 1 && m.combo >= 3 -> "COMBO DANG BUNG NO"
            m.lines == 1 -> "NUOC DI TOT"
            m.tier >= 1 -> "GIU THE TRAN RAT TOT"
            else -> "DA GHI NHAN NUOC DI"
        }
        val reviewColor = when {
            m.perfect -> 0xFFFFD45C.toInt()
            m.lines >= 2 -> 0xFF6CF5FF.toInt()
            m.tier >= 3 -> 0xFF8CFFB2.toInt()
            else -> 0xFFDCE5FF.toInt()
        }
        pops.add(Pop(review, reviewColor, now, -2.0f, if (m.perfect) 1.08f else 0.78f))

        val partCount = when (gfxLevel) {
            0 -> 1
            1 -> 2
            else -> 4
        }
        m.cleared.forEach { (a, b, col) ->
            fx.add(Fx(a, b, col - 1, now + (abs(a - r) + abs(b - c)) * 14L))
            repeat(partCount) {
                val ang = Random.nextFloat() * PI.toFloat() * 2f
                val spd = 2.5f + Random.nextFloat() * 7.5f
                parts.add(
                    Part(
                        bx + (b + 0.5f) * cell,
                        by + (a + 0.5f) * cell,
                        cos(ang) * spd,
                        sin(ang) * spd - 3.5f,
                        1f,
                        theme.cols[col - 1],
                        cell * (0.07f + Random.nextFloat() * 0.11f)
                    )
                )
            }
        }

        // Đổi chủ đề tự động khi All Clear
        if (m.perfect && autoTheme) {
            applyTheme((themeIdx + 1) % THEMES.size)
        }

        var yOff = 0f
        if (m.tier >= 1) {
            val scale = when (m.tier) {
                5 -> 1.15f
                4 -> 1.08f
                3 -> 1.0f
                2 -> 0.85f
                else -> 0.72f
            }
            if (m.lines > 0 && gfxLevel >= 1) {
                shake = min(11f * d, (2.5f + m.lines * 2.2f) * d)
            }
            pops.add(Pop(TIER_TEXT[m.tier], TIER_COL[m.tier], now, yOff, scale))
            yOff += 1f
        }
        if (m.combo > 1 && m.lines > 0) {
            val mStr = String.format(Locale.US, "%.1f", m.mult)
            pops.add(Pop("Combo x${m.combo} (${mStr}x)", 0xFFFFE14D.toInt(), now, yOff, 0.92f))
            yOff += 1f
        }
        if (m.perfect) {
            val msg = if (autoTheme) "ALL CLEAR! +300 • ${theme.name}" else "ALL CLEAR! +300"
            pops.add(Pop(msg, 0xFFFFFFFF.toInt(), now, yOff, 1.02f))
            yOff += 1f
        }
        if (m.lines > 0) {
            pops.add(Pop("+${m.gain}", 0xFFFFFFFF.toInt(), now, yOff, 0.78f))
        }
        if (e.over) finish()
    }

    override fun onTouchEvent(ev: MotionEvent): Boolean {
        when (ev.actionMasked) {
            MotionEvent.ACTION_DOWN -> {
                if (mode == 2 && !showSettings && SystemClock.uptimeMillis() - overAt < 650) return true
                for (b in btns) {
                    if (b.r.contains(ev.x, ev.y)) {
                        sfx.play("click")
                        b.fn()
                        return true
                    }
                }
                if (mode == 1 && !paused && !showSettings) {
                    for (i in 0..2) {
                        if (e.tray[i] != null && abs(ev.x - slotX(i)) < size / 5.5f && abs(ev.y - trayCy) < cell * 1.75f) {
                            dragI = i
                            dx = ev.x
                            dy = ev.y
                            dk = 0f
                            lastDx = ev.x
                            tilt = 0f
                            retI = -1
                            sfx.play("pick")
                            break
                        }
                    }
                }
            }
            MotionEvent.ACTION_MOVE -> {
                dx = ev.x
                dy = ev.y
            }
            MotionEvent.ACTION_UP -> {
                val t = snap()
                if (t != null) {
                    drop(dragI, t.first, t.second)
                } else if (dragI >= 0) {
                    retI = dragI
                    retX = dx
                    retY = dy - cell * 2.2f * dk
                    retT = SystemClock.uptimeMillis()
                    sfx.play("click", 0.75f)
                }
                dragI = -1
            }
            MotionEvent.ACTION_CANCEL -> dragI = -1
        }
        return true
    }

    override fun onDraw(cv: Canvas) {
        val now = SystemClock.uptimeMillis()
        val dt = min(0.05f, (now - last) / 1000f)
        last = now
        val w = width.toFloat()
        val h = height.toFloat()

        btns.clear()
        p.shader = bg
        cv.drawPaint(p)
        p.shader = null
        previousTheme?.let { old ->
            val progress = ((now - themeTransitionAt).toFloat() / themeTransitionMs).coerceIn(0f, 1f)
            if (progress >= 1f) {
                previousTheme = null
            } else {
                p.shader = LinearGradient(0f, 0f, 0f, h, old.bgTop, old.bgBot, Shader.TileMode.CLAMP)
                p.alpha = ((1f - progress) * 255f).toInt()
                cv.drawRect(0f, 0f, w, h, p)
                p.shader = null
                p.alpha = 255
            }
        }

        val bokehCount = when (gfxLevel) {
            0 -> 0
            1 -> 4
            else -> 8
        }
        for (k in 0 until bokehCount) {
            val yy = h + 100 * d - (now / 52f * (0.35f + k % 3 * 0.15f) + k * 140) % (h + 200 * d)
            val rad = (28 + k % 4 * 16) * d
            val gx = ((k * 137) % 100) / 100f * w + sin(now / 3600f + k) * 24 * d
            rect.set(gx - rad, yy - rad, gx + rad, yy + rad)
            bp.alpha = 42 + (k % 3) * 18
            bp.colorFilter = tints[k % 7]
            glow?.let { cv.drawBitmap(it, null, rect, bp) }
            bp.colorFilter = null
        }

        if (mode == 0) {
            menu(cv, now, w, h)
            if (showSettings) settingsOverlay(cv, w, h)
            fade(cv, now, w, h)
            postInvalidateOnAnimation()
            return
        }

        if (seenDeal != e.dealId) {
            seenDeal = e.dealId
            dealT = now
        }

        cv.save()
        if (shake > 0.3f) {
            cv.translate((Random.nextFloat() - 0.5f) * shake, (Random.nextFloat() - 0.5f) * shake)
            shake *= 0.86f
        }

        val topY = 24 * d
        btns.add(Btn(RectF(14 * d, topY, 58 * d, topY + 44 * d)) { paused = true })
        rr(cv, 14 * d, topY, 44 * d, 44 * d, 14 * d, 0x28FFFFFF)
        rrStroke(cv, 14 * d, topY, 44 * d, 44 * d, 14 * d, 1f * d, 0x22FFFFFF)
        rr(cv, 29 * d, topY + 12 * d, 4.5f * d, 20 * d, 2.2f * d, Color.WHITE, 235)
        rr(cv, 38.5f * d, topY + 12 * d, 4.5f * d, 20 * d, 2.2f * d, Color.WHITE, 235)

        val bestShow = max(best, e.score)
        drawCrown(cv, w / 2f - 36 * d, topY + 21 * d, 17 * d, 0xFFFFD24D.toInt())
        p.textAlign = Paint.Align.LEFT
        p.textSize = 18 * d
        p.typeface = Typeface.DEFAULT_BOLD
        p.color = 0xFFFFD24D.toInt()
        p.alpha = 255
        cv.drawText(bestShow.toString(), w / 2f - 20 * d, topY + 28 * d, p)
        p.textAlign = Paint.Align.CENTER

        btns.add(Btn(RectF(w - 58 * d, topY, w - 14 * d, topY + 44 * d)) { toggleSnd() })
        rr(cv, w - 58 * d, topY, 44 * d, 44 * d, 14 * d, 0x28FFFFFF)
        rrStroke(cv, w - 58 * d, topY, 44 * d, 44 * d, 14 * d, 1f * d, 0x22FFFFFF)
        drawSpeaker(cv, w - 36 * d, topY + 22 * d, 20 * d, sfx.on)

        shown += (e.score - shown) * min(1f, dt * 10f)
        val bump = 1f + 0.12f * max(0f, 1f - (now - scorePopT) / 260f)
        txt(cv, shown.roundToInt().toString(), w / 2f, topY + 86 * d, 46 * d * bump, Color.WHITE, 255, true)

        if (e.combo > 0) {
            val cy = by - 20 * d
            val multStr = String.format(Locale.US, "%.1f", 1.0 + e.combo * 0.1)
            if (e.combo >= 2) {
                txt(cv, "COMBO x${e.combo} (${multStr}x)", w / 2f - 26 * d, cy + 5 * d, 13.5f * d, 0xFFFFE14D.toInt(), 245, true)
                for (k in 0 until 3) {
                    p.shader = null
                    p.color = if (k < 3 - e.since) 0xFFFFE14D.toInt() else 0x38FFFFFF
                    cv.drawCircle(w / 2f + 56 * d + k * 12 * d, cy, 3.8f * d, p)
                }
            } else {
                txt(cv, "${multStr}x", w / 2f - 22 * d, cy + 4 * d, 12.5f * d, 0xCCFFE14D.toInt())
                for (k in 0 until 3) {
                    p.shader = null
                    p.color = if (k < 3 - e.since) 0xCCFFE14D.toInt() else 0x30FFFFFF
                    cv.drawCircle(w / 2f + 6 * d + k * 12 * d, cy, 3.5f * d, p)
                }
            }
        }

        // Khung bảng 8x8 theo chủ đề
        rr(cv, bx - 10 * d, by - 8 * d, size + 20 * d, size + 20 * d, 20 * d, 0x66060A22)
        rr(cv, bx - 10 * d, by - 10 * d, size + 20 * d, size + 20 * d, 20 * d, theme.frame)
        rrStroke(cv, bx - 10 * d, by - 10 * d, size + 20 * d, size + 20 * d, 20 * d, 1.5f * d, 0x44FFFFFF)
        rr(cv, bx - 5 * d, by - 5 * d, size + 10 * d, size + 10 * d, 14 * d, theme.board)

        val sn = snap()
        val hl = HashSet<Int>()
        val pv = HashSet<Int>()
        val hlRows = ArrayList<Int>()
        val hlCols = ArrayList<Int>()
        if (sn != null) {
            val s = e.tray[dragI]!!
            val t = e.cp(e.g)
            e.put(t, s, sn.first, sn.second, 1)
            s.cells.forEach { (a, b) -> pv.add((sn.first + a) * N + sn.second + b) }
            val (rows, cols) = e.fullLines(t)
            hlRows.addAll(rows)
            hlCols.addAll(cols)
            rows.forEach { a -> for (b in 0 until N) hl.add(a * N + b) }
            cols.forEach { b -> for (a in 0 until N) hl.add(a * N + b) }
        }

        val pad = 1.6f * d
        val cr = cell * 0.16f
        for (r in 0 until N) {
            for (q in 0 until N) {
                val x = bx + q * cell
                val y = by + r * cell
                val k = r * N + q
                val cellBg = if ((r / 4 + q / 4) % 2 == 0) theme.cell1 else theme.cell2
                rr(cv, x + pad, y + pad, cell - pad * 2, cell - pad * 2, cr, cellBg)
                rr(cv, x + pad + 1.5f * d, y + pad, cell - pad * 2 - 3 * d, 2f * d, 1f * d, 0x22000000)

                if (e.g[r][q] != 0) {
                    var sc = 1f
                    if (k in popCells) {
                        val u = min(1f, (now - popT) / 210f)
                        sc = 1f + 0.16f * sin(u * PI.toFloat())
                    } else if (gfxLevel >= 1) {
                        val ph = (now - popT - hypot(r - popR, q - popC) * 40f) / 240f
                        if (ph in 0f..1f) sc = 1f + 0.06f * sin(ph * PI.toFloat())
                    }
                    if (k in hl) {
                        sc = max(sc, 1f + 0.045f * (0.5f + 0.5f * sin(now / 110f)))
                    }
                    block(cv, x, y, cell, theme.cols[e.g[r][q] - 1], 255, sc)
                    if (k in hl && dragI >= 0) {
                        rr(cv, x + pad, y + pad, cell - pad * 2, cell - pad * 2, cr, theme.cols[e.col[dragI]], 85)
                    }
                } else if (k in pv) {
                    val pulse = (0.5f + 0.5f * sin(now / 120f))
                    val alpha = if (k in hl) (155 + 40 * pulse).toInt() else (105 + 30 * pulse).toInt()
                    block(cv, x, y, cell, theme.cols[e.col[dragI]], alpha)
                }
            }
        }

        if (dragI >= 0 && (hlRows.isNotEmpty() || hlCols.isNotEmpty())) {
            val hCol = theme.cols[e.col[dragI]]
            val a = (48 + 24 * sin(now / 120f)).toInt()
            for (r in hlRows) rr(cv, bx, by + r * cell, size, cell, cr, hCol, a)
            for (c in hlCols) rr(cv, bx + c * cell, by, cell, size, cr, hCol, a)
        }

        beams.removeAll { now - it.t0 > 320 }
        for (bm in beams) {
            val k = ((now - bm.t0) / 320f).coerceIn(0f, 1f)
            val ease = 1f - (1f - k).pow(3)
            val a = ((1f - k) * 185).toInt()
            val col = mix(theme.cols[bm.col], Color.WHITE, 0.55f)
            if (bm.isRow) {
                val y = by + bm.idx * cell + cell * 0.1f
                val wBeam = size * ease
                rr(cv, bx + (size - wBeam) / 2f, y, wBeam, cell * 0.8f, cell * 0.25f, col, a)
            } else {
                val x = bx + bm.idx * cell + cell * 0.1f
                val hBeam = size * ease
                rr(cv, x, by + (size - hBeam) / 2f, cell * 0.8f, hBeam, cell * 0.25f, col, a)
            }
        }

        fx.removeAll { now - it.t0 > 340 }
        for (fc in fx) {
            val k = (now - fc.t0) / 340f
            val x = bx + fc.c * cell
            val y = by + fc.r * cell
            if (k < 0f) {
                block(cv, x, y, cell, theme.cols[fc.col])
                continue
            }
            val sc = if (k < 0.22f) 1f + k * 0.65f else max(0f, 1.14f * (1f - (k - 0.22f) / 0.78f))
            val alpha = (255 * (1f - k.pow(1.6f))).toInt().coerceIn(0, 255)
            block(cv, x, y, cell, theme.cols[fc.col], alpha, sc)
            val flashA = (210 * sin(min(1f, k * 2.2f) * PI.toFloat()) * (1f - k)).toInt().coerceIn(0, 255)
            if (flashA > 0) block(cv, x, y, cell, Color.WHITE, flashA, sc)
        }

        rings.removeAll { now - it.t0 > 480 }
        for (rg in rings) {
            val k = (now - rg.t0) / 480f
            val ease = 1f - (1f - k).pow(2)
            p.shader = null
            p.style = Paint.Style.STROKE
            p.strokeWidth = (7f - 5.5f * k) * d
            p.color = Color.WHITE
            p.alpha = (160 * (1f - k)).toInt()
            cv.drawCircle(rg.x, rg.y, cell * (0.8f + ease * (2.0f + rg.n * 0.7f)), p)
            p.style = Paint.Style.FILL
        }

        val trayH = cell * 2.9f
        rr(cv, bx - 6 * d, trayCy - trayH / 2f, size + 12 * d, trayH, 18 * d, 0x22080D26)
        rrStroke(cv, bx - 6 * d, trayCy - trayH / 2f, size + 12 * d, trayH, 18 * d, 1f * d, 0x1AFFFFFF)

        for (i in 0..2) {
            val s = e.tray[i] ?: continue
            val k = ((now - dealT - i * 75) / 380f).coerceIn(0f, 1f)
            val sc = 1f + 2.5f * (k - 1f).pow(3) + 1.5f * (k - 1f).pow(2)
            var px = slotX(i)
            var py = trayCy + sin(now / 650f + i * 2.1f) * 2.5f * d
            var sz = cell * 0.52f
            if (retI == i) {
                val q = ((now - retT) / 220f).coerceIn(0f, 1f)
                val ease = 1f - (1f - q).pow(3)
                px = retX + (px - retX) * ease
                py = retY + (py - retY) * ease
                sz = cell * (1f - 0.48f * ease)
                if (q >= 1f) retI = -1
            }
            val a = if (dragI == i) 40 else 255
            piece(cv, s, px, py, sz, theme.cols[e.col[i]], a, max(0f, sc))
        }

        if (dragI >= 0) {
            dk += (1f - dk) * 0.28f
            val s = e.tray[dragI]!!
            val sz = cell * (0.52f + 0.48f * dk)
            tilt += (((dx - lastDx) * 0.55f).coerceIn(-8f, 8f) - tilt) * 0.22f
            lastDx = dx
            val py = dy - cell * 2.2f * dk
            cv.save()
            cv.rotate(tilt, dx, py)
            pieceShadow(cv, s, dx, py, sz, (90 * dk).toInt())
            piece(cv, s, dx, py, sz, theme.cols[e.col[dragI]])
            cv.restore()
        }

        parts.removeAll { it.life <= 0f }
        for (pt in parts) {
            pt.x += pt.vx
            pt.y += pt.vy
            pt.vy += 0.45f
            pt.vx *= 0.96f
            pt.life -= 0.028f
            rr(cv, pt.x, pt.y, pt.s, pt.s, pt.s * 0.3f, pt.col, (255 * max(0f, pt.life)).toInt())
        }

        pops.removeAll { now - it.t0 > 1050 }
        for (o in pops) {
            val k = (now - o.t0) / 1050f
            val pop = if (k < 0.16f) k / 0.16f * 1.18f else 1.18f - 0.18f * min(1f, (k - 0.16f) / 0.16f)
            val a = (255 * (1f - max(0f, (k - 0.62f) / 0.38f))).toInt()
            txt(cv, o.t, w / 2f, by + size / 2f + (o.dy * 38 - 18) * d - k * 28 * d, 28 * d * o.big * pop, o.col, a, true)
        }

        cv.restore()

        if (mode == 2) over(cv, now, w, h)
        if (mode == 1 && paused && !showSettings) pauseOverlay(cv, w, h)
        if (showSettings) settingsOverlay(cv, w, h)
        fade(cv, now, w, h)
        postInvalidateOnAnimation()
    }

    private fun pauseOverlay(cv: Canvas, w: Float, h: Float) {
        p.shader = null
        p.color = 0xFF070B1E.toInt()
        p.alpha = 215
        cv.drawRect(0f, 0f, w, h, p)

        val cw = min(300 * d, w - 48 * d)
        val ch = 346 * d
        val cx = w / 2f
        val cy = h / 2f
        rr(cv, cx - cw / 2f, cy - ch / 2f, cw, ch, 24 * d, theme.cell1)
        rrStroke(cv, cx - cw / 2f, cy - ch / 2f, cw, ch, 24 * d, 1.5f * d, 0x44FFFFFF)

        txt(cv, "T\u1ea1m d\u1eebng", cx, cy - ch / 2f + 50 * d, 28 * d, Color.WHITE, 255, true)
        val bw = cw - 52 * d
        pill(cv, cx, cy - 82 * d, bw, 50 * d, "Ti\u1ebfp t\u1ee5c", true) {
            paused = false
            last = SystemClock.uptimeMillis()
        }
        pill(cv, cx, cy - 18 * d, bw, 46 * d, "C\u00e0i \u0111\u1eb7t", false) { showSettings = true }
        pill(cv, cx, cy + 42 * d, bw, 46 * d, "Ch\u01a1i l\u1ea1i", false) { start() }
        pill(cv, cx, cy + 102 * d, bw, 46 * d, "Menu", false) { mode = 0 }
    }

    private fun settingsOverlay(cv: Canvas, w: Float, h: Float) {
        p.shader = null
        p.color = 0xFF06091A.toInt()
        p.alpha = 225
        cv.drawRect(0f, 0f, w, h, p)

        val cw = min(330 * d, w - 36 * d)
        val ch = 430 * d
        val cx = w / 2f
        val cy = h / 2f
        val left = cx - cw / 2f + 22 * d
        val right = cx + cw / 2f - 22 * d

        rr(cv, cx - cw / 2f, cy - ch / 2f, cw, ch, 24 * d, theme.cell1)
        rrStroke(cv, cx - cw / 2f, cy - ch / 2f, cw, ch, 24 * d, 1.5f * d, 0x44FFFFFF)
        txt(cv, "C\u00c0I \u0110\u1eb6T", cx, cy - ch / 2f + 46 * d, 24 * d, Color.WHITE, 255, true)
        txt(cv, "PHIÊN BẢN 0.1 (demo hahaha!!)", cx, cy - ch / 2f + 68 * d, 10.5f * d, 0xFFFFD66B.toInt())

        // 1. Âm thanh
        var ry = cy - ch / 2f + 86 * d
        settingToggle(cv, left, right, ry, "\u00C2m thanh", if (sfx.on) "B\u1eadt" else "T\u1eaft", sfx.on) { toggleSnd() }

        // 2. Rung phản hồi
        ry += 56 * d
        settingToggle(cv, left, right, ry, "Rung ph\u1ea3n h\u1ed3i", if (hapticOn) "B\u1eadt" else "T\u1eaft", hapticOn) {
            hapticOn = !hapticOn
            prefs.edit().putBoolean("haptic", hapticOn).apply()
        }

        // 3. Đồ họa
        ry += 56 * d
        val gfxName = when (gfxLevel) {
            0 -> "Th\u1ea5p"
            1 -> "V\u1eeba"
            else -> "Cao"
        }
        settingToggle(cv, left, right, ry, "\u0110\u1ed3 h\u1ecda", gfxName, gfxLevel > 0) {
            gfxLevel = (gfxLevel + 1) % 3
            prefs.edit().putInt("gfx", gfxLevel).apply()
        }

        // 4. Đổi chủ đề khi All Clear
        ry += 56 * d
        settingToggle(cv, left, right, ry, "\u0110\u1ed5i ch\u1ee7 \u0111\u1ec1 (All Clear)", if (autoTheme) "B\u1eadt" else "T\u1eaft", autoTheme) {
            autoTheme = !autoTheme
            prefs.edit().putBoolean("auto_theme", autoTheme).apply()
        }

        // 5. Chọn chủ đề (100 chủ đề)
        ry += 62 * d
        p.textAlign = Paint.Align.LEFT
        p.textSize = 14.5f * d
        p.color = 0xFFBFC8FF.toInt()
        cv.drawText("Ch\u1ee7 \u0111\u1ec1 (${themeIdx + 1}/${THEMES.size}):", left, ry + 5 * d, p)
        p.textAlign = Paint.Align.CENTER

        val arrowW = 36 * d
        val boxY = ry + 18 * d
        val boxH = 38 * d
        val boxW = right - left
        rr(cv, left, boxY, boxW, boxH, 12 * d, 0x33000000)
        btns.add(Btn(RectF(left, boxY, left + arrowW, boxY + boxH)) { applyTheme(themeIdx - 1) })
        btns.add(Btn(RectF(right - arrowW, boxY, right, boxY + boxH)) { applyTheme(themeIdx + 1) })
        rr(cv, left + 2 * d, boxY + 2 * d, arrowW - 4 * d, boxH - 4 * d, 10 * d, 0x30FFFFFF)
        rr(cv, right - arrowW + 2 * d, boxY + 2 * d, arrowW - 4 * d, boxH - 4 * d, 10 * d, 0x30FFFFFF)
        txt(cv, "\u25C0", left + arrowW / 2f, boxY + 25 * d, 15 * d)
        txt(cv, "\u25B6", right - arrowW / 2f, boxY + 25 * d, 15 * d)
        txt(cv, theme.name, cx, boxY + 25 * d, 15.5f * d, 0xFFFFE14D.toInt())

        // Đóng
        pill(cv, cx, cy + ch / 2f - 66 * d, cw - 64 * d, 46 * d, "\u0110\u00f3ng", true) { showSettings = false }
    }

    private fun settingToggle(
        cv: Canvas, left: Float, right: Float, y: Float,
        label: String, value: String, active: Boolean, fn: () -> Unit
    ) {
        p.textAlign = Paint.Align.LEFT
        p.textSize = 15.5f * d
        p.typeface = Typeface.DEFAULT_BOLD
        p.color = Color.WHITE
        p.alpha = 240
        cv.drawText(label, left, y + 6 * d, p)
        p.textAlign = Paint.Align.CENTER

        val bw = 88 * d
        val bh = 34 * d
        val bx0 = right - bw
        val by0 = y - 16 * d
        btns.add(Btn(RectF(bx0, by0, right, by0 + bh), fn))
        rr(cv, bx0, by0, bw, bh, 17 * d, if (active) 0xFF38CB5C.toInt() else 0xFF3A446E.toInt())
        txt(cv, value, bx0 + bw / 2f, by0 + 22.5f * d, 13.5f * d)
    }

    private fun over(cv: Canvas, now: Long, w: Float, h: Float) {
        val k = ((now - overAt - 280) / 380f).coerceIn(0f, 1f)
        if (k <= 0f) return
        val ease = 1f - (1f - k).pow(3)
        p.shader = null
        p.color = 0xFF070B1E.toInt()
        p.alpha = (210 * ease).toInt()
        cv.drawRect(0f, 0f, w, h, p)

        val cw = min(310 * d, w - 48 * d)
        val ch = 330 * d
        val cx = w / 2f
        val cy = h / 2f + (1f - ease) * 32 * d

        rr(cv, cx - cw / 2f, cy - ch / 2f, cw, ch, 24 * d, theme.cell1, (255 * ease).toInt())
        rrStroke(cv, cx - cw / 2f, cy - ch / 2f, cw, ch, 24 * d, 1.5f * d, 0x44FFFFFF, (255 * ease).toInt())

        val a = (255 * ease).toInt()
        txt(cv, "H\u1ebft n\u01b0\u1edbc \u0111i!", cx, cy - ch / 2f + 54 * d, 30 * d, Color.WHITE, a, true)

        if (e.score > 0 && e.score >= best) {
            txt(cv, "\u2605 K\u1ef7 l\u1ee5c m\u1edbi! \u2605", cx, cy - ch / 2f + 86 * d, 17 * d, 0xFFFFD24D.toInt(), a)
        }

        txt(cv, "${e.score}", cx, cy - 22 * d, 44 * d, 0xFFFFE14D.toInt(), a, true)
        drawCrown(cv, cx - 34 * d, cy + 12 * d, 15 * d, 0xFFFFD24D.toInt(), a)
        txt(cv, "$best", cx + 10 * d, cy + 19 * d, 19 * d, 0xFFBFC8FF.toInt(), a)

        val bw = cw - 52 * d
        if (k > 0.4f) {
            pill(cv, cx, cy + 46 * d, bw, 54 * d, "Ch\u01a1i l\u1ea1i", true) { start() }
            pill(cv, cx, cy + 112 * d, bw, 46 * d, "Menu", false) { mode = 0 }
        }
    }

    private fun menu(cv: Canvas, now: Long, w: Float, h: Float) {
        if (gfxLevel >= 1) {
            for (k in 0 until 12) {
                val y = ((now / 22f * (0.28f + (k % 4) * 0.1f) + k * 110) % (h + 120 * d)) - 60 * d
                block(cv, ((k * 73) % 100) / 100f * w, y, (22 + (k % 4) * 9) * d, theme.cols[k % 7], 50)
            }
        }

        // Khung trang trí tiêu đề
        val cardW = min(330 * d, w - 36 * d)
        val cardH = 165 * d
        val cardY = h * 0.14f
        rr(cv, w / 2f - cardW / 2f, cardY, cardW, cardH, 26 * d, 0x33080D26)
        rrStroke(cv, w / 2f - cardW / 2f, cardY, cardW, cardH, 26 * d, 1.4f * d, 0x33FFFFFF)

        val tsz = min(54 * d, w / 6.2f)
        val logoPulse = 1f + sin(now / 420f) * 0.025f
        rr(cv, w / 2f - cardW * 0.37f, cardY + 17 * d, cardW * 0.74f, cardH - 34 * d, 18 * d, 0x1EFFFFFF)
        rrStroke(cv, w / 2f - cardW * 0.37f, cardY + 17 * d, cardW * 0.74f, cardH - 34 * d, 18 * d, 1.1f * d, 0x44FFFFFF)
        wave(cv, "BLOCK", w / 2f, cardY + cardH * 0.40f, tsz * logoPulse, now, 0)
        wave(cv, "NGUYEN", w / 2f, cardY + cardH * 0.40f + tsz * 1.08f, tsz * 0.88f * logoPulse, now, 3)
        txt(cv, "◆  PUZZLE EDITION  ◆", w / 2f, cardY + cardH - 9 * d, 8.5f * d, 0x99FFFFFF.toInt())

        // Badge kỷ lục & chủ đề
        val badgeY = cardY + cardH + 22 * d
        rr(cv, w / 2f - 115 * d, badgeY, 230 * d, 38 * d, 19 * d, 0x28FFFFFF)
        drawCrown(cv, w / 2f - 52 * d, badgeY + 19 * d, 15 * d, 0xFFFFD24D.toInt())
        txt(cv, "K\u1ef7 l\u1ee5c: $best", w / 2f + 16 * d, badgeY + 25 * d, 16 * d, 0xFFFFD24D.toInt())

        // Hiển thị chủ đề hiện tại
        val thY = badgeY + 50 * d
        rr(cv, w / 2f - 105 * d, thY, 210 * d, 30 * d, 15 * d, 0x22000000)
        btns.add(Btn(RectF(w / 2f - 105 * d, thY, w / 2f + 105 * d, thY + 30 * d)) { applyTheme(themeIdx + 1) })
        txt(cv, "Ch\u1ee7 \u0111\u1ec1: ${theme.name} (${themeIdx + 1}/100)", w / 2f, thY + 20 * d, 12.5f * d, 0xFFD0D8FF.toInt())

        val bw = min(245 * d, w - 76 * d)
        val btnY = max(thY + 52 * d, h * 0.56f)
        pill(cv, w / 2f, btnY, bw, 62 * d, "\u25B6  CH\u01A0I NGAY", true) { start() }
        pill(cv, w / 2f, btnY + 78 * d, bw, 48 * d, "C\u00e0i \u0111\u1eb7t", false) { showSettings = true }

        // Tác giả KhánhNguyên + nút Facebook
        val footY = h - 38 * d
        val fbR = 16 * d
        val fbCx = w / 2f + 86 * d
        btns.add(Btn(RectF(fbCx - fbR - 8 * d, footY - fbR - 8 * d, fbCx + fbR + 8 * d, footY + fbR + 8 * d)) { openAuthorFb() })
        p.textAlign = Paint.Align.CENTER
        txt(cv, "T\u00e1c gi\u1ea3: Kh\u00e1nhNguy\u00ean", w / 2f - 18 * d, footY + 5 * d, 14 * d, 0xFFD6DEFF.toInt())
        drawFacebookIcon(cv, fbCx, footY, fbR)
    }
}
