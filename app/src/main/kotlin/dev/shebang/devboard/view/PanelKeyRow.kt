package dev.shebang.devboard.view

import android.annotation.SuppressLint
import android.content.Context
import android.graphics.drawable.GradientDrawable
import android.graphics.drawable.LayerDrawable
import android.os.Handler
import android.os.Looper
import android.util.TypedValue
import android.view.Gravity
import android.view.MotionEvent
import android.view.View
import android.widget.LinearLayout
import android.widget.TextView
import androidx.annotation.StringRes
import dev.shebang.devboard.R
import dev.shebang.devboard.ime.EnterKind

/** What the keys along the bottom of a panel (emoji, clipboard) do. */
interface PanelKeyListener {
    fun onPanelSpace()
    /** [first]: the press itself, not a repeat while held. */
    fun onPanelBackspace(first: Boolean)
    fun onPanelClose()
    fun onPanelEnter()
}

/**
 * The bottom row every panel shares: ABC (back to the keys), space with its cursor mark, backspace, and Enter in
 * the bottom-right corner, where it is on the keys, wearing the field's glyph for what it does there ([setEnter]):
 * a paste or an emoji is often followed by Send.
 */
@SuppressLint("ViewConstructor")
class PanelKeyRow(context: Context, private val listener: () -> PanelKeyListener?) : LinearLayout(context) {
    private val density = resources.displayMetrics.density
    private var theme: KeyboardTheme? = null
    private var enterKind = EnterKind.RETURN
    @StringRes private var enterSpoken = R.string.key_enter

    init {
        orientation = HORIZONTAL
    }

    fun setTheme(t: KeyboardTheme) {
        theme = t
        fill()
    }

    /** What Enter does in the field, shown by its glyph and said by a screen reader, as on the keys. */
    fun setEnter(kind: EnterKind, @StringRes spoken: Int) {
        if (kind == enterKind && spoken == enterSpoken) return
        enterKind = kind
        enterSpoken = spoken
        fill()
    }

    private fun fill() {
        val t = theme ?: return
        removeAllViews()
        key("ABC", 1.5f, t, t.keyFunctional).apply {
            contentDescription = context.getString(R.string.panel_back)
            setOnClickListener { listener()?.onPanelClose() }
        }
        key("—", 3.5f, t, t.key).apply {
            setTextColor(t.keyTextSecondary)
            contentDescription = context.getString(R.string.key_space)
            setOnClickListener { listener()?.onPanelSpace() }
        }
        key("", 1.5f, t, t.keyFunctional).apply {
            background = LayerDrawable(arrayOf(background, IconDrawable(KeyIcons.backspace, t.keyText, ICON_DP * density)))
            contentDescription = context.getString(R.string.key_delete)
            repeatWhileHeld(this) { first -> listener()?.onPanelBackspace(first) }
        }
        key("", 1.5f, t, t.accent).apply {
            background = LayerDrawable(arrayOf(background, IconDrawable(KeyIcons.enterFor(enterKind), t.onAccent, ICON_DP * density)))
            contentDescription = context.getString(enterSpoken)
            setOnClickListener { listener()?.onPanelEnter() }
        }
    }

    private fun key(label: String, weight: Float, t: KeyboardTheme, face: Int): TextView {
        val v = TextView(context)
        v.text = label
        v.gravity = Gravity.CENTER
        v.setTextSize(TypedValue.COMPLEX_UNIT_SP, 16f)
        v.setTextColor(t.keyText)
        v.background = GradientDrawable().apply {
            setColor(face)
            cornerRadius = 8 * density
        }
        val lp = LayoutParams(0, LayoutParams.MATCH_PARENT, weight)
        val gap = (3 * density).toInt()
        lp.setMargins(gap, gap, gap, gap)
        addView(v, lp)
        return v
    }

    private fun repeatWhileHeld(v: View, onTap: (Boolean) -> Unit) {
        val handler = Handler(Looper.getMainLooper())
        val tick = object : Runnable {
            override fun run() {
                onTap(false)
                handler.postDelayed(this, REPEAT_MS)
            }
        }
        // A touch acts on the way down and repeats while held; a click that comes without a touch (from
        // TalkBack or another accessibility service) acts once.
        var touched = false
        v.setOnClickListener { if (touched) touched = false else onTap(true) }
        v.setOnTouchListener { view, e ->
            when (e.actionMasked) {
                MotionEvent.ACTION_DOWN -> {
                    view.isPressed = true
                    onTap(true)
                    handler.postDelayed(tick, REPEAT_DELAY_MS)
                }
                MotionEvent.ACTION_UP -> {
                    view.isPressed = false
                    handler.removeCallbacks(tick)
                    touched = true
                    view.performClick()
                }
                MotionEvent.ACTION_CANCEL -> {
                    view.isPressed = false
                    handler.removeCallbacks(tick)
                }
            }
            true
        }
    }

    private companion object {
        const val REPEAT_DELAY_MS = 400L
        const val REPEAT_MS = 60L
        /** The glyphs on backspace and Enter. */
        const val ICON_DP = 22
    }
}
