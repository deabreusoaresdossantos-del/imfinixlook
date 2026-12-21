package com.imfinix.look

import android.app.Activity
import android.content.Context
import android.content.res.ColorStateList
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.graphics.drawable.RippleDrawable
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.view.animation.OvershootInterpolator
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.SeekBar
import android.widget.Switch
import android.widget.TextView
import android.widget.Toast

data class ModuleItem(val emoji: String, val title: String, val desc: String, val tint: Int)

object Ui {
    // Paleta base "vinil & café" (rock bar: couro, âmbar, madeira)
    val BG = Color.parseColor("#2A1D15")
    val SURFACE = Color.parseColor("#1E1510")
    val CARD = Color.parseColor("#151210")
    val STROKE = Color.parseColor("#26E8DCC4")
    val TEXT = Color.parseColor("#E8DCC4")
    val SUB = Color.parseColor("#A89880")
    val GOOD = Color.parseColor("#34D399")
    val WARN = Color.parseColor("#FBBF24")
    val ERROR = Color.parseColor("#F87171")
    val SURFACE_HI = Color.parseColor("#2E211A")

    // Escala tipográfica (sp) usada pelos componentes
    const val T_DISPLAY = 26f
    const val T_TITLE = 16f
    const val T_BODY = 13f
    const val T_META = 12f

    // Bebas Neue (títulos, clima de pôster de show). Inter é a fonte padrão via tema.
    private var fontDisplay: Typeface? = null
    private var fontDisplayTried = false

    fun typeDisplay(c: Context): Typeface? {
        if (!fontDisplayTried) {
            fontDisplayTried = true
            fontDisplay = try {
                c.resources.getFont(R.font.bebas)
            } catch (e: Exception) {
                null
            }
        }
        return fontDisplay
    }

    fun dp(c: Context, v: Float): Int = (v * c.resources.displayMetrics.density + 0.5f).toInt()
    fun dp(c: Context, v: Int): Int = dp(c, v.toFloat())

    fun accent(c: Context): Int = Theme.current(c).a
    fun accent2(c: Context): Int = Theme.current(c).b

    fun blend(fg: Int, bg: Int, ratio: Float): Int {
        val r = Color.red(fg) * ratio + Color.red(bg) * (1 - ratio)
        val g = Color.green(fg) * ratio + Color.green(bg) * (1 - ratio)
        val b = Color.blue(fg) * ratio + Color.blue(bg) * (1 - ratio)
        return Color.rgb(r.toInt(), g.toInt(), b.toInt())
    }

    private fun roundRect(color: Int, radiusDp: Float, c: Context): GradientDrawable {
        val g = GradientDrawable()
        g.setColor(color)
        g.cornerRadius = dp(c, radiusDp).toFloat()
        return g
    }

    private fun gradient(c: Context, radiusDp: Float): GradientDrawable {
        val g = GradientDrawable(GradientDrawable.Orientation.TL_BR, intArrayOf(accent(c), accent2(c)))
        g.cornerRadius = dp(c, radiusDp).toFloat()
        return g
    }

    fun cardBg(c: Context, radiusDp: Float = 24f): GradientDrawable {
        if (Theme.liquid(c)) {
            val lg = GradientDrawable(GradientDrawable.Orientation.TL_BR, intArrayOf(Color.argb(78, 255, 255, 255), Color.argb(20, 255, 255, 255)))
            lg.cornerRadius = dp(c, radiusDp).toFloat()
            lg.setStroke(dp(c, 1), Color.argb(130, 255, 255, 255))
            return lg
        }
        val g = GradientDrawable(GradientDrawable.Orientation.TOP_BOTTOM, intArrayOf(blend(Color.WHITE, CARD, 0.045f), CARD))
        g.cornerRadius = dp(c, radiusDp).toFloat()
        g.setStroke(dp(c, 1), STROKE)
        return g
    }

    private fun pressable(v: View, onClick: () -> Unit) {
        v.setOnTouchListener { view, ev ->
            when (ev.actionMasked) {
                android.view.MotionEvent.ACTION_DOWN -> {
                    view.animate().scaleX(0.97f).scaleY(0.97f).setDuration(90).start()
                }
                android.view.MotionEvent.ACTION_UP ->
                    view.animate().scaleX(1f).scaleY(1f).setDuration(180).setInterpolator(OvershootInterpolator(2f)).start()
                android.view.MotionEvent.ACTION_CANCEL -> view.animate().scaleX(1f).scaleY(1f).setDuration(150).start()
            }
            false
        }
        v.setOnClickListener {
            it.performHapticFeedback(android.view.HapticFeedbackConstants.VIRTUAL_KEY)
            onClick()
        }
    }

    fun animIn(v: View, index: Int) {
        v.alpha = 0f
        v.translationY = dp(v.context, 14).toFloat()
        v.animate().alpha(1f).translationY(0f).setStartDelay((index * 45).toLong()).setDuration(280).start()
    }

    fun root(a: Activity): LinearLayout = rootWithBottom(a, null)

    /** Tela com rolagem e, opcionalmente, uma barra fixa embaixo (usada pela navegação inferior). */
    fun rootWithBottom(a: Activity, bottom: View?): LinearLayout {
        a.window.statusBarColor = BG
        a.window.navigationBarColor = BG
        val scroll = ScrollView(a)
        if (Theme.liquid(a)) {
            scroll.background = GradientDrawable(
                GradientDrawable.Orientation.TOP_BOTTOM,
                intArrayOf(blend(accent(a), BG, 0.32f), BG, blend(accent2(a), BG, 0.26f))
            )
        } else {
            scroll.background = GradientDrawable(
                GradientDrawable.Orientation.TOP_BOTTOM,
                intArrayOf(blend(accent(a), BG, 0.14f), BG, BG)
            )
        }
        scroll.isVerticalScrollBarEnabled = false
        val col = LinearLayout(a)
        col.orientation = LinearLayout.VERTICAL
        val p = dp(a, 20)
        col.setPadding(p, dp(a, 20), p, dp(a, 36))
        scroll.addView(col)
        if (bottom == null) {
            a.setContentView(scroll)
        } else {
            val frame = LinearLayout(a)
            frame.orientation = LinearLayout.VERTICAL
            frame.setBackgroundColor(BG)
            frame.addView(scroll, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f))
            frame.addView(bottom, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT))
            a.setContentView(frame)
        }
        return col
    }

    fun hero(col: LinearLayout, title: String, subtitle: String, emoji: String = "✨") {
        val c = col.context
        val box = LinearLayout(c)
        box.orientation = LinearLayout.VERTICAL
        box.background = heroBg(c, 26f)
        val pad = dp(c, 22)
        box.setPadding(pad, pad, pad, pad)
        val lp = LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT)
        lp.bottomMargin = dp(c, 22)
        box.layoutParams = lp
        box.elevation = dp(c, 6).toFloat()

        val e = TextView(c)
        e.text = emoji
        e.textSize = 34f
        box.addView(e)

        val t = TextView(c)
        t.text = title
        t.textSize = 27f
        t.setTextColor(Color.WHITE)
        t.typeface = typeDisplay(c) ?: Typeface.DEFAULT_BOLD
        t.letterSpacing = 0.04f
        val tlp = LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT)
        tlp.topMargin = dp(c, 12)
        t.layoutParams = tlp
        box.addView(t)

        val s = TextView(c)
        s.text = subtitle
        s.textSize = 14f
        s.setTextColor(Color.parseColor("#F2E7D0"))
        val slp = LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT)
        slp.topMargin = dp(c, 6)
        s.layoutParams = slp
        box.addView(s)

        col.addView(box)
        animIn(box, 0)
    }

    fun heroBg(c: Context, radiusDp: Float): android.graphics.drawable.Drawable {
        val base = GradientDrawable(GradientDrawable.Orientation.TL_BR,
            intArrayOf(blend(accent(c), Color.parseColor("#0B0E16"), 0.72f),
                blend(accent2(c), Color.parseColor("#0B0E16"), 0.66f),
                blend(accent(c), Color.parseColor("#07090F"), 0.45f)))
        base.cornerRadius = dp(c, radiusDp).toFloat()
        val glow = GradientDrawable()
        glow.setGradientType(GradientDrawable.RADIAL_GRADIENT)
        glow.setGradientCenter(0.18f, 0.05f)
        glow.gradientRadius = dp(c, 260).toFloat()
        glow.colors = intArrayOf(Color.argb(90, 255, 255, 255), Color.TRANSPARENT)
        glow.cornerRadius = dp(c, radiusDp).toFloat()
        val stroke = GradientDrawable()
        stroke.cornerRadius = dp(c, radiusDp).toFloat()
        stroke.setStroke(dp(c, 1), Color.argb(70, 255, 255, 255))
        stroke.setColor(Color.TRANSPARENT)
        return android.graphics.drawable.LayerDrawable(arrayOf(base, glow, stroke))
    }

    fun tintedChip(c: Context, emoji: String, tint: Int): TextView {
        val chip = TextView(c)
        chip.text = emoji
        chip.textSize = 20f
        chip.gravity = Gravity.CENTER
        val bg = GradientDrawable()
        bg.setColor(blend(tint, CARD, 0.24f))
        bg.cornerRadius = dp(c, 14).toFloat()
        bg.setStroke(dp(c, 1), blend(tint, Color.WHITE, 0.30f))
        chip.background = bg
        val size = dp(c, 46)
        chip.layoutParams = LinearLayout.LayoutParams(size, size)
        return chip
    }

    fun moduleGrid(col: LinearLayout, items: List<ModuleItem>, startIndex: Int, onClick: (Int) -> Unit) {
        val c = col.context
        var idx = startIndex
        var i = 0
        while (i < items.size) {
            val row = LinearLayout(c)
            row.orientation = LinearLayout.HORIZONTAL
            val rlp = LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT)
            rlp.bottomMargin = dp(c, 12)
            row.layoutParams = rlp
            for (j in 0..1) {
                if (i + j < items.size) {
                    val m = items[i + j]
                    val cell = LinearLayout(c)
                    cell.orientation = LinearLayout.VERTICAL
                    cell.background = moduleBg(c, m.tint)
                    val pad = dp(c, 16)
                    cell.setPadding(pad, pad, pad, pad)
                    val clp = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f)
                    if (j == 0) clp.rightMargin = dp(c, 12)
                    cell.layoutParams = clp

                    cell.addView(tintedChip(c, m.emoji, m.tint))
                    val t = TextView(c)
                    t.text = m.title
                    t.textSize = 15f
                    t.setTextColor(TEXT)
                    t.typeface = Typeface.DEFAULT_BOLD
                    val tlp = LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT)
                    tlp.topMargin = dp(c, 12)
                    t.layoutParams = tlp
                    cell.addView(t)
                    if (m.desc.isNotEmpty()) {
                        val d = TextView(c)
                        d.text = m.desc
                        d.textSize = 12f
                        d.setTextColor(SUB)
                        val dlp = LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT)
                        dlp.topMargin = dp(c, 3)
                        d.layoutParams = dlp
                        cell.addView(d)
                    }
                    val which = i + j
                    pressable(cell) { onClick(which) }
                    row.addView(cell)
                    animIn(cell, idx++)
                } else {
                    val spacer = View(c)
                    spacer.layoutParams = LinearLayout.LayoutParams(0, 1, 1f)
                    row.addView(spacer)
                }
            }
            col.addView(row)
            i += 2
        }
    }

    private fun moduleBg(c: Context, tint: Int): GradientDrawable {
        val g = cardBg(c, 22f)
        g.setStroke(dp(c, 1), blend(tint, CARD, 0.35f))
        return g
    }

    fun header(col: LinearLayout, title: String, subtitle: String, showBack: Boolean = true) {
        val c = col.context
        val row = LinearLayout(c)
        row.orientation = LinearLayout.HORIZONTAL
        row.gravity = Gravity.CENTER_VERTICAL
        val rlp = LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT)
        rlp.bottomMargin = dp(c, 18)
        row.layoutParams = rlp

        val act = if (showBack) c as? Activity else null
        if (act != null) {
            row.addView(iconButton(c, "‹", "Voltar") { act.finish() })
        }

        val texts = LinearLayout(c)
        texts.orientation = LinearLayout.VERTICAL
        val tlp = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f)
        if (act != null) tlp.leftMargin = dp(c, 14)
        texts.layoutParams = tlp

        val t = TextView(c)
        t.text = title
        t.textSize = T_DISPLAY
        t.setTextColor(TEXT)
        t.typeface = typeDisplay(c) ?: Typeface.DEFAULT_BOLD
        t.letterSpacing = 0.02f
        texts.addView(t)

        val s = TextView(c)
        s.text = subtitle
        s.textSize = T_BODY
        s.setTextColor(SUB)
        val slp = LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT)
        slp.topMargin = dp(c, 3)
        s.layoutParams = slp
        texts.addView(s)

        row.addView(texts)
        col.addView(row)
        animIn(row, 0)
    }

    fun section(col: LinearLayout, name: String) {
        val c = col.context
        val s = TextView(c)
        s.text = name.uppercase()
        s.textSize = 12f
        s.setTextColor(accent(c))
        s.typeface = typeDisplay(c) ?: Typeface.DEFAULT_BOLD
        s.letterSpacing = 0.18f
        val lp = LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT)
        lp.topMargin = dp(c, 20)
        lp.bottomMargin = dp(c, 10)
        s.layoutParams = lp
        col.addView(s)
    }

    private fun iconChip(c: Context, emoji: String): TextView {
        val chip = TextView(c)
        chip.text = emoji
        chip.textSize = 20f
        chip.gravity = Gravity.CENTER
        val bg = GradientDrawable()
        bg.setColor(blend(accent(c), CARD, 0.22f))
        bg.cornerRadius = dp(c, 14).toFloat()
        bg.setStroke(dp(c, 1), blend(accent(c), CARD, 0.40f))
        chip.background = bg
        val lp = LinearLayout.LayoutParams(dp(c, 44), dp(c, 44))
        chip.layoutParams = lp
        return chip
    }

    fun card(col: LinearLayout, emoji: String, title: String, desc: String, animIndex: Int = -1, onClick: (() -> Unit)? = null): View {
        val c = col.context
        val box = LinearLayout(c)
        box.orientation = LinearLayout.HORIZONTAL
        box.gravity = Gravity.CENTER_VERTICAL
        box.background = cardBg(c)
        box.elevation = dp(c, 5).toFloat()
        val pad = dp(c, 16)
        box.setPadding(pad, pad, pad, pad)
        val lp = LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT)
        lp.bottomMargin = dp(c, 12)
        box.layoutParams = lp

        box.addView(iconChip(c, emoji))

        val texts = LinearLayout(c)
        texts.orientation = LinearLayout.VERTICAL
        val tlp = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f)
        tlp.leftMargin = dp(c, 14)
        texts.layoutParams = tlp

        val t = TextView(c)
        t.text = title
        t.textSize = 16f
        t.setTextColor(TEXT)
        t.typeface = Typeface.DEFAULT_BOLD
        texts.addView(t)

        if (desc.isNotEmpty()) {
            val d = TextView(c)
            d.text = desc
            d.textSize = 13f
            d.setTextColor(SUB)
            val dlp = LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT)
            dlp.topMargin = dp(c, 3)
            d.layoutParams = dlp
            texts.addView(d)
        }
        box.addView(texts)

        if (onClick != null) {
            val arrow = TextView(c)
            arrow.text = "›"
            arrow.textSize = 22f
            arrow.setTextColor(SUB)
            box.addView(arrow)
            pressable(box, onClick)
        }
        col.addView(box)
        if (animIndex >= 0) animIn(box, animIndex)
        return box
    }

    fun grid(col: LinearLayout, items: List<Triple<String, String, String>>, startIndex: Int, onClick: (Int) -> Unit) {
        val c = col.context
        var idx = startIndex
        var i = 0
        while (i < items.size) {
            val row = LinearLayout(c)
            row.orientation = LinearLayout.HORIZONTAL
            val rlp = LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT)
            rlp.bottomMargin = dp(c, 12)
            row.layoutParams = rlp
            for (j in 0..1) {
                if (i + j < items.size) {
                    val (emoji, title, desc) = items[i + j]
                    val cell = LinearLayout(c)
                    cell.orientation = LinearLayout.VERTICAL
                    cell.background = cardBg(c, 22f)
                    val pad = dp(c, 16)
                    cell.setPadding(pad, pad, pad, pad)
                    val clp = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f)
                    if (j == 0) clp.rightMargin = dp(c, 12)
                    cell.layoutParams = clp

                    cell.addView(iconChip(c, emoji))
                    val t = TextView(c)
                    t.text = title
                    t.textSize = 15f
                    t.setTextColor(TEXT)
                    t.typeface = Typeface.DEFAULT_BOLD
                    val tlp = LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT)
                    tlp.topMargin = dp(c, 12)
                    t.layoutParams = tlp
                    cell.addView(t)
                    if (desc.isNotEmpty()) {
                        val d = TextView(c)
                        d.text = desc
                        d.textSize = 12f
                        d.setTextColor(SUB)
                        val dlp = LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT)
                        dlp.topMargin = dp(c, 3)
                        d.layoutParams = dlp
                        cell.addView(d)
                    }
                    val which = i + j
                    pressable(cell) { onClick(which) }
                    row.addView(cell)
                    animIn(cell, idx++)
                } else {
                    val spacer = View(c)
                    spacer.layoutParams = LinearLayout.LayoutParams(0, 1, 1f)
                    row.addView(spacer)
                }
            }
            col.addView(row)
            i += 2
        }
    }

    fun button(col: LinearLayout, text: String, primary: Boolean = true, onClick: () -> Unit) {
        val c = col.context
        val b = TextView(c)
        b.text = text
        b.textSize = 15f
        b.typeface = Typeface.DEFAULT_BOLD
        b.gravity = Gravity.CENTER
        if (primary) {
            b.background = gradient(c, 26f)
            b.setTextColor(Color.WHITE)
        } else {
            b.background = cardBg(c, 26f)
            b.setTextColor(accent(c))
        }
        val lp = LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT)
        lp.bottomMargin = dp(c, 12)
        b.layoutParams = lp
        b.minHeight = dp(c, 52)
        b.setPadding(dp(c, 20), dp(c, 12), dp(c, 20), dp(c, 12))
        pressable(b, onClick)
        col.addView(b)
    }

    fun slider(col: LinearLayout, label: String, emoji: String, max: Int, progress: Int, onChange: (Int) -> Unit): SeekBar {
        val c = col.context
        val box = LinearLayout(c)
        box.orientation = LinearLayout.VERTICAL
        box.background = cardBg(c, 18f)
        val pad = dp(c, 16)
        box.setPadding(pad, pad, pad, dp(c, 8))
        val lp = LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT)
        lp.bottomMargin = dp(c, 12)
        box.layoutParams = lp

        val top = LinearLayout(c)
        top.orientation = LinearLayout.HORIZONTAL
        top.gravity = Gravity.CENTER_VERTICAL
        val ic = TextView(c)
        ic.text = emoji
        ic.textSize = 16f
        top.addView(ic)
        val t = TextView(c)
        t.text = label
        t.textSize = 14f
        t.setTextColor(TEXT)
        t.typeface = Typeface.DEFAULT_BOLD
        val tlp = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f)
        tlp.leftMargin = dp(c, 10)
        t.layoutParams = tlp
        top.addView(t)
        val value = TextView(c)
        value.text = "$progress"
        value.textSize = 13f
        value.setTextColor(SUB)
        top.addView(value)
        box.addView(top)

        val sb = SeekBar(c)
        sb.max = max
        sb.progress = progress
        sb.progressTintList = ColorStateList.valueOf(accent(c))
        sb.thumbTintList = ColorStateList.valueOf(accent(c))
        sb.setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
            override fun onProgressChanged(seekBar: SeekBar, p: Int, fromUser: Boolean) {
                value.text = "$p"
                if (fromUser) onChange(p)
            }
            override fun onStartTrackingTouch(seekBar: SeekBar) {}
            override fun onStopTrackingTouch(seekBar: SeekBar) {}
        })
        box.addView(sb)
        col.addView(box)
        return sb
    }

    fun toggle(col: LinearLayout, emoji: String, title: String, desc: String, checked: Boolean, onToggle: (Boolean) -> Unit): Switch {
        val c = col.context
        val box = LinearLayout(c)
        box.orientation = LinearLayout.HORIZONTAL
        box.gravity = Gravity.CENTER_VERTICAL
        box.background = cardBg(c, 18f)
        val pad = dp(c, 16)
        box.setPadding(pad, pad, pad, pad)
        val lp = LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT)
        lp.bottomMargin = dp(c, 12)
        box.layoutParams = lp

        box.addView(iconChip(c, emoji))
        val texts = LinearLayout(c)
        texts.orientation = LinearLayout.VERTICAL
        val tlp = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f)
        tlp.leftMargin = dp(c, 14)
        texts.layoutParams = tlp
        val t = TextView(c)
        t.text = title
        t.textSize = 15f
        t.setTextColor(TEXT)
        t.typeface = Typeface.DEFAULT_BOLD
        texts.addView(t)
        if (desc.isNotEmpty()) {
            val d = TextView(c)
            d.text = desc
            d.textSize = 12f
            d.setTextColor(SUB)
            texts.addView(d)
        }
        box.addView(texts)

        val sw = Switch(c)
        sw.isChecked = checked
        val states = arrayOf(intArrayOf(android.R.attr.state_checked), intArrayOf())
        sw.thumbTintList = ColorStateList(states, intArrayOf(accent(c), SUB))
        sw.trackTintList = ColorStateList(states, intArrayOf(blend(accent(c), CARD, 0.45f), blend(SUB, CARD, 0.25f)))
        sw.setOnCheckedChangeListener { _, isChecked -> onToggle(isChecked) }
        box.addView(sw)
        col.addView(box)
        return sw
    }

    fun note(col: LinearLayout, text: String) {
        val c = col.context
        val t = TextView(c)
        t.text = text
        t.textSize = 13f
        t.setLineSpacing(0f, 1.2f)
        t.setTextColor(SUB)
        val lp = LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT)
        lp.topMargin = dp(c, 4)
        lp.bottomMargin = dp(c, 14)
        t.layoutParams = lp
        col.addView(t)
    }

    fun chips(col: LinearLayout, labels: List<String>, selected: Int, onPick: (Int) -> Unit) {
        val c = col.context
        val row = LinearLayout(c)
        row.orientation = LinearLayout.HORIZONTAL
        val rlp = LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT)
        rlp.bottomMargin = dp(c, 10)
        row.layoutParams = rlp
        labels.forEachIndexed { i, label ->
            val chip = TextView(c)
            chip.text = label
            chip.textSize = 13f
            chip.gravity = Gravity.CENTER
            val bg = cardBg(c, 12f)
            if (i == selected) {
                if (!Theme.liquid(c)) bg.setColor(blend(accent(c), CARD, 0.20f))
                bg.setStroke(dp(c, 2), accent(c))
                chip.setTextColor(accent(c))
                chip.typeface = Typeface.DEFAULT_BOLD
            } else {
                chip.setTextColor(SUB)
            }
            chip.background = bg
            val clp = LinearLayout.LayoutParams(0, dp(c, 42), 1f)
            if (i < labels.size - 1) clp.rightMargin = dp(c, 6)
            chip.layoutParams = clp
            chip.setOnClickListener { onPick(i) }
            row.addView(chip)
        }
        col.addView(row)
    }

    /** Botão quadrado pequeno (ex.: voltar, configurações). */
    fun iconButton(c: Context, glyph: String, desc: String, onClick: () -> Unit): TextView {
        val b = TextView(c)
        b.text = glyph
        b.textSize = 22f
        b.gravity = Gravity.CENTER
        b.setTextColor(TEXT)
        b.contentDescription = desc
        b.background = cardBg(c, 14f)
        b.layoutParams = LinearLayout.LayoutParams(dp(c, 42), dp(c, 42))
        pressable(b, onClick)
        return b
    }

    /** Etiqueta pequena e arredondada (estado de um recurso, categoria). */
    fun pill(c: Context, text: String, color: Int): TextView {
        val t = TextView(c)
        t.text = text
        t.textSize = 10.5f
        t.typeface = Typeface.DEFAULT_BOLD
        t.setTextColor(color)
        val bg = GradientDrawable()
        bg.setColor(blend(color, BG, 0.16f))
        bg.cornerRadius = dp(c, 20).toFloat()
        bg.setStroke(dp(c, 1), blend(color, BG, 0.38f))
        t.background = bg
        t.setPadding(dp(c, 8), dp(c, 3), dp(c, 8), dp(c, 3))
        return t
    }

    /** Campo de busca em cápsula creme. onChange recebe o texto a cada alteração. */
    fun searchBox(col: LinearLayout, hint: String, onChange: (String) -> Unit): android.widget.EditText {
        val c = col.context
        val e = android.widget.EditText(c)
        e.hint = hint
        e.textSize = 14f
        e.setTextColor(Color.parseColor("#2A1D15"))
        e.setHintTextColor(Color.parseColor("#7A6A58"))
        e.isSingleLine = true
        e.imeOptions = android.view.inputmethod.EditorInfo.IME_ACTION_SEARCH
        val cream = GradientDrawable()
        cream.setColor(Color.parseColor("#E8DCC4"))
        cream.cornerRadius = dp(c, 26).toFloat()
        e.background = cream
        e.setPadding(dp(c, 18), 0, dp(c, 18), 0)
        val lp = LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(c, 48))
        lp.bottomMargin = dp(c, 12)
        e.layoutParams = lp
        e.addTextChangedListener(object : android.text.TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {
                onChange(s?.toString() ?: "")
            }
            override fun afterTextChanged(s: android.text.Editable?) {}
        })
        col.addView(e)
        return e
    }

    /** Linha de módulo: ícone, nome, descrição, estado real (opcional) e estrela de favorito. */
    fun moduleRow(
        col: LinearLayout, emoji: String, title: String, desc: String, tint: Int,
        status: String?, favorite: Boolean, onClick: () -> Unit, onFavorite: () -> Unit
    ): View {
        val c = col.context
        val box = LinearLayout(c)
        box.orientation = LinearLayout.HORIZONTAL
        box.gravity = Gravity.CENTER_VERTICAL
        box.background = cardBg(c, 20f)
        val pad = dp(c, 14)
        box.setPadding(pad, pad, dp(c, 6), pad)
        val lp = LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT)
        lp.bottomMargin = dp(c, 10)
        box.layoutParams = lp

        box.addView(tintedChip(c, emoji, tint))

        val texts = LinearLayout(c)
        texts.orientation = LinearLayout.VERTICAL
        val tlp = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f)
        tlp.leftMargin = dp(c, 14)
        texts.layoutParams = tlp

        val titleRow = LinearLayout(c)
        titleRow.orientation = LinearLayout.HORIZONTAL
        titleRow.gravity = Gravity.CENTER_VERTICAL
        val t = TextView(c)
        t.text = title
        t.textSize = 15f
        t.setTextColor(TEXT)
        t.typeface = Typeface.DEFAULT_BOLD
        t.maxLines = 1
        t.ellipsize = android.text.TextUtils.TruncateAt.END
        titleRow.addView(t, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))
        if (status != null) {
            val pill = pill(c, status, accent(c))
            val plp = LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT)
            plp.leftMargin = dp(c, 8)
            titleRow.addView(pill, plp)
        }
        texts.addView(titleRow)

        val d = TextView(c)
        d.text = desc
        d.textSize = T_META
        d.setTextColor(SUB)
        val dlp = LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT)
        dlp.topMargin = dp(c, 2)
        d.layoutParams = dlp
        texts.addView(d)
        box.addView(texts)

        val star = TextView(c)
        star.text = if (favorite) "★" else "☆"
        star.textSize = 22f
        star.gravity = Gravity.CENTER
        star.setTextColor(if (favorite) WARN else SUB)
        star.contentDescription = if (favorite) "Remover dos favoritos" else "Adicionar aos favoritos"
        star.layoutParams = LinearLayout.LayoutParams(dp(c, 44), dp(c, 44))
        star.setOnClickListener { onFavorite() }
        box.addView(star)

        pressable(box, onClick)
        col.addView(box)
        return box
    }

    /** Barra de navegação inferior. items = (ícone, nome). */
    /** Anel especular da bolha: o brilho nasce transparente, sobe até o ponto de luz no canto superior esquerdo e desce (fade angular). */
    private class SpecularRing(c: Context) : android.graphics.drawable.Drawable() {
        private val radius = dp(c, 999).toFloat()
        private val paint = android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG).apply {
            style = android.graphics.Paint.Style.STROKE
            strokeWidth = dp(c, 1.5f).toFloat()
        }
        override fun onBoundsChange(b: android.graphics.Rect) {
            val sweep = android.graphics.SweepGradient(
                b.centerX().toFloat(), b.centerY().toFloat(),
                intArrayOf(0x00FFFFFF, 0x00FFFFFF, 0xC0FFFFFF.toInt(), 0x33FFFFFF, 0x00FFFFFF),
                floatArrayOf(0f, 0.52f, 0.62f, 0.70f, 0.80f)
            )
            paint.shader = sweep
        }
        override fun draw(canvas: android.graphics.Canvas) {
            canvas.drawRoundRect(android.graphics.RectF(bounds), radius, radius, paint)
        }
        override fun setAlpha(a: Int) { paint.alpha = a }
        override fun setColorFilter(cf: android.graphics.ColorFilter?) { paint.colorFilter = cf }
        @Deprecated("deprecated", ReplaceWith("android.graphics.PixelFormat.TRANSLUCENT"))
        override fun getOpacity(): Int = android.graphics.PixelFormat.TRANSLUCENT
    }

    /** Bolha "liquid glass" do item ativo: vidro em degradê + anel especular + reflexo no canto. */
    private fun navBubble(c: Context): android.graphics.drawable.Drawable {
        val glass = GradientDrawable(
            GradientDrawable.Orientation.TL_BR,
            intArrayOf(Color.argb(110, 255, 255, 255), Color.argb(28, 255, 255, 255))
        )
        glass.cornerRadius = dp(c, 999).toFloat()
        val glint = GradientDrawable()
        glint.shape = GradientDrawable.OVAL
        glint.gradientType = GradientDrawable.RADIAL_GRADIENT
        glint.colors = intArrayOf(Color.argb(160, 255, 255, 255), Color.argb(0, 255, 255, 255))
        glint.gradientRadius = dp(c, 14).toFloat()
        val layers = android.graphics.drawable.LayerDrawable(arrayOf(glass, SpecularRing(c), glint))
        layers.setLayerSize(2, dp(c, 26), dp(c, 18))
        layers.setLayerGravity(2, Gravity.TOP or Gravity.START)
        return layers
    }

    /** Barra inferior: cápsula flutuante escura; o item ativo ganha a bolha liquid glass com queda de gota d'água. */
    fun bottomNav(c: Context, items: List<Pair<String, String>>, selected: Int, onPick: (Int) -> Unit): View {
        val wrap = android.widget.FrameLayout(c)
        val bar = LinearLayout(c)
        bar.orientation = LinearLayout.HORIZONTAL
        val bg = GradientDrawable()
        bg.setColor(CARD)
        bg.cornerRadius = dp(c, 999).toFloat()
        bg.setStroke(dp(c, 1), STROKE)
        bar.background = bg
        bar.setPadding(dp(c, 10), dp(c, 8), dp(c, 10), dp(c, 8))
        bar.elevation = dp(c, 10).toFloat()
        val wlp = android.widget.FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT)
        val m = dp(c, 14)
        wlp.leftMargin = m
        wlp.rightMargin = m
        wlp.topMargin = dp(c, 4)
        wlp.bottomMargin = dp(c, 14)
        bar.layoutParams = wlp
        wrap.addView(bar)
        items.forEachIndexed { i, item ->
            val cell = LinearLayout(c)
            cell.orientation = LinearLayout.VERTICAL
            cell.gravity = Gravity.CENTER
            cell.setPadding(0, dp(c, 6), 0, dp(c, 6))
            cell.layoutParams = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f)
            if (i == selected) {
                cell.background = navBubble(c)
                // gota d'água: a bolha nasce pequena e transparente e cai no lugar
                cell.scaleX = 0.5f
                cell.scaleY = 0.5f
                cell.alpha = 0f
                cell.animate().scaleX(1f).scaleY(1f).alpha(1f)
                    .setDuration(300)
                    .setInterpolator(OvershootInterpolator(1.5f))
                    .start()
            }
            val ic = TextView(c)
            ic.text = item.first
            ic.textSize = 20f
            ic.gravity = Gravity.CENTER
            cell.addView(ic)
            val lb = TextView(c)
            lb.text = item.second
            lb.textSize = 11f
            lb.gravity = Gravity.CENTER
            lb.setTextColor(if (i == selected) accent(c) else SUB)
            if (i == selected) lb.typeface = Typeface.DEFAULT_BOLD
            cell.addView(lb)
            cell.setOnClickListener { if (i != selected) onPick(i) }
            bar.addView(cell)
        }
        return wrap
    }

    fun toast(c: Context, msg: String) = Toast.makeText(c, msg, Toast.LENGTH_SHORT).show()
}
