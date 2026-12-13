package com.uvg.gamepad.editor

import android.content.Context
import android.graphics.Color
import android.view.Gravity
import android.widget.FrameLayout
import com.uvg.core.layout.ControlType
import com.uvg.core.layout.LayoutOps
import com.uvg.core.layout.Profile
import com.uvg.gamepad.overlay.ViewConfig
import kotlin.math.min

/**
 * Trình chỉnh sửa hoàn chỉnh (vùng chỉnh + bảng điều khiển). Dùng chung cho:
 *  - cửa sổ overlay phủ lên game ([dim] = true, nền mờ để thấy game phía sau),
 *  - màn hình chỉnh sửa trong app ([dim] = false, nền tối có lưới).
 * Chỉ trả về hồ sơ đã sửa qua [onSave]; việc ghi xuống DataStore do bên gọi làm.
 */
class EditorRoot(
    context: Context,
    initial: Profile,
    viewCfg: ViewConfig,
    dim: Boolean,
    private val onSave: (Profile) -> Unit,
    private val onCancel: () -> Unit,
) : FrameLayout(context) {
    private val d = resources.displayMetrics.density
    private val canvas = EditorCanvas(context, viewCfg, initial)
    private var spacingBase: Profile? = null

    private val panel: EditorPanel

    init {
        setBackgroundColor(if (dim) Color.argb(130, 0, 0, 0) else Color.parseColor("#0B0D10"))
        canvas.drawGrid = !dim
        addView(canvas, LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.MATCH_PARENT))

        val dm = resources.displayMetrics
        panel = EditorPanel(context, (dm.heightPixels * 0.5f).toInt())
        val panelWidth = min((340f * d).toInt(), (dm.widthPixels * 0.9f).toInt())
        addView(panel, LayoutParams(panelWidth, LayoutParams.WRAP_CONTENT, Gravity.CENTER))

        canvas.onChanged = { sync() }
        panel.listener = object : EditorPanel.Listener {
            override fun onSelectedSize(v: Float) {
                canvas.selected?.let { canvas.updateControl(it, false) { c -> c.copy(sizeScale = v) } }
                canvas.selectedPcId?.let { canvas.updatePcControl(it, false) { c -> c.copy(sizeScale = v) } }
            }
            override fun onSelectedOpacity(v: Float) {
                canvas.selected?.let { canvas.updateControl(it, false) { c -> c.copy(opacity = v) } }
                canvas.selectedPcId?.let { canvas.updatePcControl(it, false) { c -> c.copy(opacity = v) } }
            }
            override fun onSelectedVisible(v: Boolean) {
                canvas.selected?.let { canvas.updateControl(it, false) { c -> c.copy(visible = v) } }
                canvas.selectedPcId?.let { canvas.updatePcControl(it, false) { c -> c.copy(visible = v) } }
            }
            override fun onDeleteSelected() {
                canvas.selectedPcId?.let { canvas.removePcControl(it) }
            }
            override fun onGlobalScale(v: Float) = canvas.setProfile(canvas.profile.copy(globalScale = v))
            override fun onGlobalOpacity(v: Float) = canvas.setProfile(canvas.profile.copy(globalOpacity = v))
            override fun onSpacingStart() { spacingBase = canvas.profile }
            override fun onSpacing(factor: Float) {
                val base = spacingBase ?: canvas.profile
                canvas.setProfile(LayoutOps.spread(base, ControlType.FACE_BUTTONS, factor))
            }
            override fun onSpacingEnd() { spacingBase = null }
            override fun onReset() {
                canvas.setProfile(LayoutOps.resetLayout(canvas.profile))
                sync()
            }
            override fun onSave() = this@EditorRoot.onSave(canvas.profile)
            override fun onCancel() = this@EditorRoot.onCancel()
        }
        sync()
    }

    private fun sync() {
        val pc = canvas.selectedPcId?.let { canvas.profile.pcControl(it) }
        panel.bind(canvas.profile, canvas.selected, pc)
    }
}
