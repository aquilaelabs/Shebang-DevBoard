package dev.shebang.devboard.view

import android.content.Context
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.RectF
import android.view.View
import dev.shebang.devboard.layout.Key

/**
 * Key-press preview and long-press alternates, drawn by one overlay view that covers the whole IME window
 * (strip and keyboard). Nothing is created per tap: no PopupWindow, no child views, no allocation.
 *
 * The popup sits just above the key, overlapping its upper part so that the top row's popup still fits
 * inside the strip's height rather than needing a window of its own.
 */
class KeyPopup(context: Context) : View(context) {
    private var theme: KeyboardTheme? = null
    private var label: String = ""
    private var alternates: List<String>? = null
    private var selected = 0
    private var cellWidth = 0f
    private var grid = AlternatesGrid(1, 1)
    /** One row's height: the whole popup's for a preview or a single row of alternates. */
    private var rowHeight = 0f
    private val rect = RectF()
    private val cell = RectF()
    private val bg = Paint(Paint.ANTI_ALIAS_FLAG)
    private val outline = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE }
    private val hi = Paint(Paint.ANTI_ALIAS_FLAG)
    private val text = Paint(Paint.ANTI_ALIAS_FLAG).apply { textAlign = Paint.Align.CENTER }
    private val density = context.resources.displayMetrics.density
    private val radius = 10 * density
    private val anchorLocation = IntArray(2)
    private val ownLocation = IntArray(2)
    private var showing = false

    init {
        visibility = GONE
        isClickable = false
        isFocusable = false
    }

    val isShowing: Boolean get() = showing
    val isAlternates: Boolean get() = showing && alternates != null

    fun setTheme(t: KeyboardTheme) {
        theme = t
        bg.color = t.popup
        hi.color = t.accent
        text.color = t.popupText
        outline.color = t.keyTextSecondary and 0x60FFFFFF.toInt()
        outline.strokeWidth = 1f * density
        invalidate()
    }

    fun showPreview(anchor: View, key: Key, label: String) {
        alternates = null
        this.label = label
        val w = maxOf(key.width * 1.1f, 44 * density)
        place(anchor, key, w, key.centerX - w / 2f, rows = 1)
    }

    /**
     * Shows [alternates] in a row, the first (leftmost) entry selected. A row wider than the keyboard wraps into
     * rows stacked upwards, the first alternates in the one nearest the key: the full stop's 18 ran off the
     * screen, and @ and the symbols after it could not be reached (B38).
     */
    fun showAlternates(anchor: View, key: Key, alternates: List<String>) {
        this.alternates = alternates
        selected = 0
        cellWidth = maxOf(key.width, 40 * density)
        grid = AlternatesGrid.fitting(alternates.size, cellWidth, anchor.width.toFloat())
        val w = cellWidth * grid.columns
        var left = key.left
        if (left + w > anchor.width) left = (anchor.width - w).coerceAtLeast(0f)
        place(anchor, key, w, left, grid.rows)
    }

    /** Highlights no alternate: letting go then picks none ([selectedAlternate] is null). */
    fun clearSelection() {
        if (alternates == null || selected < 0) return
        selected = -1
        invalidate()
    }

    /** Updates the highlighted alternate from a point in anchor (keyboard) space: its column, and its row upwards. */
    fun updateSelection(anchorX: Float, anchorY: Float) {
        if (alternates == null) return
        val column = ((anchorX + offsetX - rect.left) / cellWidth).toInt()
        val rowUp = ((rect.bottom - (anchorY + offsetY)) / rowHeight).toInt()
        val i = grid.indexAt(column, rowUp)
        if (i != selected) {
            selected = i
            invalidate()
        }
    }

    fun selectedAlternate(): String? = if (selected < 0) null else alternates?.getOrNull(selected)

    private var offsetX = 0f
    private var offsetY = 0f

    private fun place(anchor: View, key: Key, w: Float, anchorLeft: Float, rows: Int) {
        anchor.getLocationInWindow(anchorLocation)
        getLocationInWindow(ownLocation)
        offsetX = (anchorLocation[0] - ownLocation[0]).toFloat()
        offsetY = (anchorLocation[1] - ownLocation[1]).toFloat()
        rowHeight = key.height * 1.15f
        // Bottom edge a third of the way down the key, so the top row's popup stays inside the window.
        val bottom = offsetY + key.top + key.height * 0.35f
        var top = bottom - rowHeight * rows
        if (top < 0f) top = 0f
        rect.set(anchorLeft + offsetX, top, anchorLeft + offsetX + w, bottom)
        showing = true
        if (visibility != VISIBLE) visibility = VISIBLE
        invalidate()
    }

    fun dismiss() {
        if (!showing) return
        showing = false
        alternates = null
        visibility = GONE
    }

    override fun onDraw(canvas: Canvas) {
        if (!showing) return
        val t = theme ?: return
        canvas.drawRoundRect(rect, radius, radius, bg)
        canvas.drawRoundRect(rect, radius, radius, outline)
        text.textSize = rowHeight * 0.42f
        val centring = (text.descent() + text.ascent()) / 2f
        val alts = alternates
        if (alts == null) {
            text.color = t.popupText
            canvas.drawText(label, rect.centerX(), rect.centerY() - centring, text)
            return
        }
        for (i in alts.indices) {
            val left = rect.left + grid.column(i) * cellWidth
            val cellBottom = rect.bottom - grid.rowUp(i) * rowHeight
            if (i == selected) {
                cell.set(left + 3f, cellBottom - rowHeight + 3f, left + cellWidth - 3f, cellBottom - 3f)
                canvas.drawRoundRect(cell, radius, radius, hi)
                text.color = t.onAccent
            } else {
                text.color = t.popupText
            }
            canvas.drawText(alts[i], left + cellWidth / 2f, cellBottom - rowHeight / 2f - centring, text)
        }
    }
}

/**
 * How [count] long-press alternates are laid out: [columns] cells a row, the rows stacked upwards from the one
 * nearest the key, which holds the first ones. Kept apart from the view so it can be tested.
 */
internal class AlternatesGrid(val count: Int, val columns: Int) {
    val rows: Int = (count + columns - 1) / columns

    fun column(i: Int) = i % columns

    /** The row of alternate [i], counted upwards from the key's. */
    fun rowUp(i: Int) = i / columns

    /** The alternate under [column] in row [rowUp] (each clamped to the grid; past a short top row's end, its last). */
    fun indexAt(column: Int, rowUp: Int): Int {
        val r = rowUp.coerceIn(0, rows - 1)
        val c = column.coerceIn(0, columns - 1)
        return (r * columns + c).coerceAtMost(count - 1)
    }

    companion object {
        /** As many [cellWidth] cells a row as fit in [width], in as few rows as that allows. */
        fun fitting(count: Int, cellWidth: Float, width: Float): AlternatesGrid {
            val fit = if (cellWidth > 0f) (width / cellWidth).toInt() else count
            return AlternatesGrid(maxOf(count, 1), fit.coerceIn(1, maxOf(count, 1)))
        }
    }
}
