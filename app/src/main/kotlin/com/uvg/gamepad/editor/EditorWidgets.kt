package com.uvg.gamepad.editor

import android.content.Context
import android.graphics.Color
import android.graphics.drawable.GradientDrawable
import android.view.Gravity
import android.view.View
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.SeekBar
import android.widget.TextView
import com.uvg.gamepad.overlay.Palette
import kotlin.math.roundToInt

/** Thanh trượt có nhãn "Tên  120%". [value] đặt từ code không kích hoạt [onChange]. */
class LabeledSeek(
    context: Context,
    private val label: String,
    private val min: Float,
    private val max: Float,
) : LinearLayout(context) {
    private val d = resources.displayMetrics.density
    private val text = TextView(context)
    private val bar = SeekBar(context)
    private var silent = false

    var onChange: ((Float) -> Unit)? = null
    var onStart: (() -> Unit)? = null
    var onStop: (() -> Unit)? = null

    var value: Float
        get() = min + (max - min) * bar.progress / STEPS
        set(v) {
            silent = true
            bar.progress = (((v - min) / (max - min)) * STEPS).roundToInt().coerceIn(0, STEPS)
            silent = false
            refreshText()
        }

    init {
        orientation = VERTICAL
        text.textSize = 12.5f
        text.setTextColor(Palette.withAlpha(Palette.label, 0.85f))
        bar.max = STEPS
        bar.progressTintList = android.content.res.ColorStateList.valueOf(Palette.accent)
        bar.thumbTintList = android.content.res.ColorStateList.valueOf(Palette.accent)
        addView(text)
        addView(bar, LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT))
        setPadding(0, (4f * d).toInt(), 0, (2f * d).toInt())
        bar.setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
            override fun onProgressChanged(sb: SeekBar?, progress: Int, fromUser: Boolean) {
                refreshText()
                if (!silent && fromUser) onChange?.invoke(value)
            }

            override fun onStartTrackingTouch(sb: SeekBar?) { onStart?.invoke() }
            override fun onStopTrackingTouch(sb: SeekBar?) { onStop?.invoke() }
        })
        refreshText()
    }

    private fun refreshText() {
        text.text = "$label   ${(value * 100f).roundToInt()}%"
    }

    companion object {
        const val STEPS = 100
    }
}

class MaxHeightScrollView(context: Context, private val maxHeightPx: Int) : ScrollView(context) {
    override fun onMeasure(widthMeasureSpec: Int, heightMeasureSpec: Int) {
        super.onMeasure(widthMeasureSpec, MeasureSpec.makeMeasureSpec(maxHeightPx, MeasureSpec.AT_MOST))
    }
}

object Ui {
    fun pill(context: Context, text: String, filled: Boolean, onClick: () -> Unit): TextView {
        val d = context.resources.displayMetrics.density
        val tv = TextView(context)
        tv.text = text
        tv.textSize = 13.5f
        tv.gravity = Gravity.CENTER
        tv.setTextColor(if (filled) Color.parseColor("#0B0D10") else Palette.label)
        tv.setPadding((16f * d).toInt(), (9f * d).toInt(), (16f * d).toInt(), (9f * d).toInt())
        tv.background = GradientDrawable().apply {
            cornerRadius = 20f * d
            if (filled) setColor(Palette.accent) else {
                setColor(Color.TRANSPARENT)
                setStroke((1f * d).toInt().coerceAtLeast(1), Palette.withAlpha(Palette.stroke, 0.6f))
            }
        }
        tv.setOnClickListener { onClick() }
        return tv
    }

    fun divider(context: Context): View {
        val d = context.resources.displayMetrics.density
        val v = View(context)
        v.setBackgroundColor(Color.parseColor("#22FFFFFF"))
        v.layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, (1f * d).toInt().coerceAtLeast(1))
            .also { it.setMargins(0, (6f * d).toInt(), 0, (6f * d).toInt()) }
        return v
    }
}
