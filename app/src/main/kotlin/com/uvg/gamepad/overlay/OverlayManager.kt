package com.uvg.gamepad.overlay

import android.animation.ValueAnimator
import android.content.Context
import android.graphics.PixelFormat
import android.os.Build
import android.util.DisplayMetrics
import android.util.Log
import android.view.Gravity
import android.view.MotionEvent
import android.view.View
import android.view.WindowManager
import android.widget.Toast
import com.uvg.core.hid.GamepadHid
import com.uvg.core.layout.ControlType
import com.uvg.core.layout.GamepadModel
import com.uvg.core.layout.InputMode
import com.uvg.core.layout.LayoutOps
import com.uvg.core.layout.Metrics
import com.uvg.core.layout.PcInputModel
import com.uvg.gamepad.bridge.ShizukuBridge
import com.uvg.gamepad.data.AppStore
import com.uvg.gamepad.editor.EditorRoot
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch

/**
 * Quản lý mọi cửa sổ overlay: nút nổi, menu, các điều khiển (tách riêng môi trường Tay cầm và Phím PC),
 * và trình chỉnh sửa. Chỉ gọi trên luồng chính.
 */
class OverlayManager(
    private val context: Context,
    private val scope: CoroutineScope,
    private val host: Host,
) {
    interface Host {
        fun openApp(route: String?)
        fun requestStop()
    }

    private class ControlWindow(val view: ControlView, val lp: WindowManager.LayoutParams)
    private class PcControlWindow(val view: PcControlView, val lp: WindowManager.LayoutParams)

    private val wm = context.getSystemService(Context.WINDOW_SERVICE) as WindowManager
    private val density = context.resources.displayMetrics.density
    private val viewCfg = ViewConfig()
    private val model = GamepadModel { ShizukuBridge.send(GamepadHid.encode(it)) }
    private val pcModel = PcInputModel(ShizukuBridge::sendKeyboard, ShizukuBridge::sendMouse)
    private val controlWindows = LinkedHashMap<ControlType, ControlWindow>()
    private val pcControlWindows = LinkedHashMap<String, PcControlWindow>()
    private val jobs = ArrayList<Job>()

    private var bubble: BubbleView? = null
    private var bubbleLp: WindowManager.LayoutParams? = null
    private var menu: MenuView? = null
    private var menuLp: WindowManager.LayoutParams? = null
    private var editor: EditorRoot? = null
    private var menuProfilesExpanded = false

    private var gamepadEnabled = false
    private var controlsVisible = true
    private var editing = false
    private var stopped = false

    // ---- vòng đời ----

    fun start() {
        Haptics.init(context)
        ShizukuBridge.acquirePolling()
        viewCfg.apply(AppStore.settings.value)
        addBubble()
        jobs += scope.launch {
            AppStore.settings.collect { s ->
                viewCfg.apply(s)
                for (w in controlWindows.values) w.view.invalidate()
                for (w in pcControlWindows.values) w.view.invalidate()
            }
        }
        jobs += scope.launch {
            AppStore.profiles.collect {
                relayoutControls()
                refreshMenu()
            }
        }
        jobs += scope.launch { ShizukuBridge.state.collect { onBridge(it) } }
        publish()
    }

    fun stop() {
        stopped = true
        for (j in jobs) j.cancel()
        model.releaseAll()
        pcModel.releaseAll()
        if (gamepadEnabled) ShizukuBridge.destroyDeviceAsync()
        gamepadEnabled = false
        hideMenu()
        removeControlWindows()
        editor?.let { safeRemove(it) }
        editor = null
        bubble?.let { safeRemove(it) }
        bubble = null
        ShizukuBridge.releasePolling()
        OverlayStatus.set(OverlayStatus.S())
    }

    fun onConfigurationChanged() {
        hideMenu()
        relayoutControls()
        repositionBubble()
    }

    // ---- bật/tắt gamepad ----

    fun enableGamepad() {
        if (stopped) return
        if (gamepadEnabled) {
            controlsVisible = true
            relayoutControls()
            publish()
            return
        }
        val st = ShizukuBridge.state.value
        if (!st.shizukuRunning) {
            toast("Shizuku chưa chạy. Hãy khởi động Shizuku rồi thử lại.")
            host.openApp("guide")
            return
        }
        if (!st.permissionGranted) {
            toast("Chưa cấp quyền Shizuku cho ứng dụng.")
            host.openApp("guide")
            return
        }
        toast("Đang tạo thiết bị ảo…")
        ShizukuBridge.createDeviceAsync { ok, msg ->
            if (stopped) return@createDeviceAsync
            if (ok) {
                gamepadEnabled = true
                controlsVisible = true
                relayoutControls()
                onBridge(ShizukuBridge.state.value)
                publish()
            } else {
                toast(msg)
            }
        }
    }

    fun disableGamepad() {
        model.releaseAll()
        pcModel.releaseAll()
        if (gamepadEnabled) ShizukuBridge.destroyDeviceAsync()
        disableLocal()
    }

    private fun disableLocal() {
        gamepadEnabled = false
        removeControlWindows()
        bubble?.status = 0
        refreshMenu()
        publish()
    }

    fun toggleControls() {
        if (!gamepadEnabled) {
            toast("Hãy bật thiết bị trước")
            return
        }
        controlsVisible = !controlsVisible
        if (!controlsVisible) {
            model.releaseAll()
            pcModel.releaseAll()
        }
        relayoutControls()
        publish()
    }

    private fun onBridge(st: ShizukuBridge.State) {
        if (gamepadEnabled && !st.serviceConnected) {
            disableLocal()
            toast("Mất kết nối Shizuku: đã tắt thiết bị")
        }
        bubble?.status = when {
            !gamepadEnabled -> 0
            st.deviceOpened -> 2
            else -> 1
        }
    }

    // ---- điều khiển ----

    private fun relayoutControls() {
        if (stopped) return
        if (!gamepadEnabled || !controlsVisible || editing) {
            removeControlWindows()
            return
        }
        val (sw, sh) = screenSize()
        val profile = AppStore.profiles.value.active
        var added = false

        if (profile.mode == InputMode.GAMEPAD) {
            // Tách biệt hoàn toàn: ẩn và nhả toàn bộ phím PC khi đang ở chế độ Tay cầm
            pcModel.releaseAll()
            for (id in pcControlWindows.keys.toList()) removePcControl(id)

            for (t in ControlType.values()) {
                val c = profile.control(t)
                if (!c.visible) {
                    removeControl(t)
                    continue
                }
                val (w, h) = Metrics.sizePx(t, profile, density)
                val (x, y) = Metrics.topLeft(c.cx, c.cy, w, h, sw, sh)
                val existing = controlWindows[t]
                if (existing == null) {
                    val view = ControlFactory.create(context, t, model, viewCfg)
                    view.strength = profile.effectiveAlpha(t)
                    val lp = overlayParams(w, h, x, y, 0)
                    view.alpha = 0f
                    try {
                        wm.addView(view, lp)
                    } catch (e: Exception) {
                        Log.e(TAG, "Không thêm được cửa sổ $t", e)
                        continue
                    }
                    view.animate().alpha(1f).setDuration(if (viewCfg.animations) 140L else 0L).start()
                    controlWindows[t] = ControlWindow(view, lp)
                    added = true
                } else {
                    existing.view.strength = profile.effectiveAlpha(t)
                    val lp = existing.lp
                    if (lp.width != w || lp.height != h || lp.x != x || lp.y != y) {
                        lp.width = w; lp.height = h; lp.x = x; lp.y = y
                        try { wm.updateViewLayout(existing.view, lp) } catch (e: IllegalArgumentException) { }
                    }
                }
            }
        } else {
            // Chế độ Phím PC & Chuột: ẩn và nhả toàn bộ nút Tay cầm
            model.releaseAll()
            for (t in ControlType.values()) removeControl(t)

            val visiblePcIds = HashSet<String>()
            for (pc in profile.pcControls) {
                if (!pc.visible) continue
                visiblePcIds += pc.id
                val (w, h) = Metrics.pcSizePx(pc, profile, density)
                val (x, y) = Metrics.topLeft(pc.cx, pc.cy, w, h, sw, sh)
                val existing = pcControlWindows[pc.id]
                if (existing == null) {
                    val view = PcControlFactory.create(context, pc, pcModel, viewCfg)
                    view.strength = profile.effectivePcAlpha(pc)
                    val lp = overlayParams(w, h, x, y, 0)
                    view.alpha = 0f
                    try {
                        wm.addView(view, lp)
                    } catch (e: Exception) {
                        Log.e(TAG, "Không thêm được cửa sổ PC ${pc.id}", e)
                        continue
                    }
                    view.animate().alpha(1f).setDuration(if (viewCfg.animations) 140L else 0L).start()
                    pcControlWindows[pc.id] = PcControlWindow(view, lp)
                    added = true
                } else {
                    existing.view.config = pc
                    existing.view.strength = profile.effectivePcAlpha(pc)
                    val lp = existing.lp
                    if (lp.width != w || lp.height != h || lp.x != x || lp.y != y) {
                        lp.width = w; lp.height = h; lp.x = x; lp.y = y
                        try { wm.updateViewLayout(existing.view, lp) } catch (e: IllegalArgumentException) { }
                    }
                }
            }
            val staleIds = pcControlWindows.keys.filter { it !in visiblePcIds }
            for (id in staleIds) removePcControl(id)
        }

        if (added) raiseBubble()
    }

    private fun removeControl(t: ControlType) {
        val w = controlWindows.remove(t) ?: return
        w.view.release()
        safeRemove(w.view)
    }

    private fun removePcControl(id: String) {
        val w = pcControlWindows.remove(id) ?: return
        w.view.release()
        safeRemove(w.view)
    }

    private fun removeControlWindows() {
        for (t in ControlType.values()) removeControl(t)
        for (id in pcControlWindows.keys.toList()) removePcControl(id)
    }

    // ---- nút nổi + menu ----

    private fun addBubble() {
        val v = BubbleView(context)
        val size = (46f * density).toInt()
        val (sw, sh) = screenSize()
        val s = AppStore.settings.value
        val lp = overlayParams(size, size, if (s.bubbleRight) sw - size else 0, (s.bubbleY * sh).toInt().coerceIn(0, maxOf(0, sh - size)), 0)
        v.onTap = { toggleMenu() }
        v.onDrag = { dx, dy -> moveBubble(dx, dy) }
        v.onDragEnd = { snapBubble() }
        wm.addView(v, lp)
        bubble = v
        bubbleLp = lp
    }

    private fun repositionBubble() {
        val v = bubble ?: return
        val lp = bubbleLp ?: return
        val (sw, sh) = screenSize()
        val s = AppStore.settings.value
        lp.x = if (s.bubbleRight) sw - lp.width else 0
        lp.y = (s.bubbleY * sh).toInt().coerceIn(0, maxOf(0, sh - lp.height))
        try { wm.updateViewLayout(v, lp) } catch (e: IllegalArgumentException) { }
    }

    private fun raiseBubble() {
        val v = bubble ?: return
        val lp = bubbleLp ?: return
        try {
            wm.removeViewImmediate(v)
            wm.addView(v, lp)
        } catch (e: Exception) {
            Log.w(TAG, "raiseBubble", e)
        }
        val m = menu
        val mlp = menuLp
        if (m != null && mlp != null) {
            try {
                wm.removeViewImmediate(m)
                wm.addView(m, mlp)
            } catch (e: Exception) {
                Log.w(TAG, "raiseMenu", e)
            }
        }
    }

    private fun moveBubble(dx: Float, dy: Float) {
        val v = bubble ?: return
        val lp = bubbleLp ?: return
        hideMenu()
        val (sw, sh) = screenSize()
        lp.x = (lp.x + dx.toInt()).coerceIn(0, maxOf(0, sw - lp.width))
        lp.y = (lp.y + dy.toInt()).coerceIn(0, maxOf(0, sh - lp.height))
        try { wm.updateViewLayout(v, lp) } catch (e: IllegalArgumentException) { }
    }

    private fun snapBubble() {
        val v = bubble ?: return
        val lp = bubbleLp ?: return
        val (sw, sh) = screenSize()
        val toRight = lp.x + lp.width / 2 > sw / 2
        val target = if (toRight) sw - lp.width else 0
        val anim = ValueAnimator.ofInt(lp.x, target)
        anim.duration = if (viewCfg.animations) 160L else 0L
        anim.addUpdateListener {
            lp.x = it.animatedValue as Int
            try { wm.updateViewLayout(v, lp) } catch (e: IllegalArgumentException) { }
        }
        anim.start()
        val y = lp.y.toFloat() / sh
        AppStore.updateSettings { it.copy(bubbleRight = toRight, bubbleY = y.coerceIn(0f, 1f)) }
    }

    private fun toggleMenu() {
        if (menu != null) hideMenu() else showMenu()
    }

    private fun showMenu() {
        val bl = bubbleLp ?: return
        val m = MenuView(context)
        bindMenu(m)
        m.measure(View.MeasureSpec.makeMeasureSpec(0, View.MeasureSpec.UNSPECIFIED), View.MeasureSpec.makeMeasureSpec(0, View.MeasureSpec.UNSPECIFIED))
        val (sw, sh) = screenSize()
        val gap = (8f * density).toInt()
        val onRight = bl.x + bl.width / 2 > sw / 2
        val x = (if (onRight) bl.x - m.measuredWidth - gap else bl.x + bl.width + gap).coerceIn(0, maxOf(0, sw - m.measuredWidth))
        val y = bl.y.coerceIn(0, maxOf(0, sh - m.measuredHeight))
        val lp = overlayParams(WindowManager.LayoutParams.WRAP_CONTENT, WindowManager.LayoutParams.WRAP_CONTENT, x, y, WindowManager.LayoutParams.FLAG_WATCH_OUTSIDE_TOUCH)
        m.setOnTouchListener { _, ev ->
            if (ev.action == MotionEvent.ACTION_OUTSIDE) { hideMenu(); true } else false
        }
        m.alpha = 0f
        m.scaleX = 0.92f
        m.scaleY = 0.92f
        try {
            wm.addView(m, lp)
        } catch (e: Exception) {
            Log.e(TAG, "Không mở được menu", e)
            return
        }
        menu = m
        menuLp = lp
        m.animate().alpha(1f).scaleX(1f).scaleY(1f).setDuration(if (viewCfg.animations) 120L else 0L).start()
    }

    private fun hideMenu() {
        menu?.let { safeRemove(it) }
        menu = null
        menuLp = null
        menuProfilesExpanded = false
    }

    private fun refreshMenu() {
        val m = menu ?: return
        val lp = menuLp ?: return
        bindMenu(m)
        m.measure(View.MeasureSpec.makeMeasureSpec(0, View.MeasureSpec.UNSPECIFIED), View.MeasureSpec.makeMeasureSpec(0, View.MeasureSpec.UNSPECIFIED))
        val (_, sh) = screenSize()
        lp.y = lp.y.coerceIn(0, maxOf(0, sh - m.measuredHeight))
        try { wm.updateViewLayout(m, lp) } catch (e: IllegalArgumentException) { }
    }

    private fun bindMenu(m: MenuView) {
        val self = this
        m.bind(gamepadEnabled, controlsVisible, AppStore.profiles.value, menuProfilesExpanded, object : MenuView.Actions {
            override fun enable() { self.hideMenu(); self.enableGamepad() }
            override fun disable() { self.hideMenu(); self.disableGamepad() }
            override fun toggleControls() { self.hideMenu(); self.toggleControls() }
            override fun toggleMode() {
                AppStore.updateProfiles { s ->
                    val next = if (s.active.mode == InputMode.GAMEPAD) InputMode.PC else InputMode.GAMEPAD
                    LayoutOps.updateProfile(s, LayoutOps.setMode(s.active, next))
                }
                self.refreshMenu()
            }
            override fun edit() { self.hideMenu(); self.startEditing() }
            override fun toggleProfiles() { self.menuProfilesExpanded = !self.menuProfilesExpanded; self.refreshMenu() }
            override fun selectProfile(id: String) {
                AppStore.updateProfiles { LayoutOps.setActive(it, id) }
                self.hideMenu()
            }
            override fun openSettings() { self.hideMenu(); self.host.openApp("settings") }
            override fun exit() { self.hideMenu(); self.host.requestStop() }
        })
    }

    // ---- trình chỉnh sửa phủ lên màn hình ----

    fun startEditing() {
        if (editing || stopped) return
        hideMenu()
        model.releaseAll()
        pcModel.releaseAll()
        editing = true
        removeControlWindows()
        val root = EditorRoot(
            context = context,
            initial = AppStore.profiles.value.active,
            viewCfg = viewCfg,
            dim = true,
            onSave = { p ->
                AppStore.updateProfiles { LayoutOps.updateProfile(it, p) }
                stopEditing()
            },
            onCancel = { stopEditing() },
        )
        val lp = overlayParams(WindowManager.LayoutParams.MATCH_PARENT, WindowManager.LayoutParams.MATCH_PARENT, 0, 0, 0)
        try {
            wm.addView(root, lp)
            editor = root
        } catch (e: Exception) {
            Log.e(TAG, "Không mở được trình chỉnh sửa", e)
            editing = false
            relayoutControls()
        }
        publish()
    }

    private fun stopEditing() {
        editor?.let { safeRemove(it) }
        editor = null
        editing = false
        relayoutControls()
        raiseBubble()
        publish()
    }

    // ---- tiện ích ----

    private fun overlayParams(w: Int, h: Int, x: Int, y: Int, extraFlags: Int): WindowManager.LayoutParams {
        val flags = WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
            WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL or
            WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN or
            WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS or
            WindowManager.LayoutParams.FLAG_SPLIT_TOUCH or
            WindowManager.LayoutParams.FLAG_HARDWARE_ACCELERATED or
            extraFlags
        val lp = WindowManager.LayoutParams(w, h, WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY, flags, PixelFormat.TRANSLUCENT)
        lp.gravity = Gravity.TOP or Gravity.START
        lp.x = x
        lp.y = y
        if (Build.VERSION.SDK_INT >= 28) {
            lp.layoutInDisplayCutoutMode = WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES
        }
        return lp
    }

    private fun screenSize(): Pair<Int, Int> {
        if (Build.VERSION.SDK_INT >= 30) {
            val b = wm.maximumWindowMetrics.bounds
            return Pair(b.width(), b.height())
        }
        val dm = DisplayMetrics()
        @Suppress("DEPRECATION")
        wm.defaultDisplay.getRealMetrics(dm)
        return Pair(dm.widthPixels, dm.heightPixels)
    }

    private fun safeRemove(v: View) {
        try { wm.removeView(v) } catch (e: IllegalArgumentException) { }
    }

    private fun toast(msg: String) {
        Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
    }

    private fun publish() {
        OverlayStatus.set(OverlayStatus.S(!stopped, gamepadEnabled, controlsVisible, editing))
    }

    private companion object {
        const val TAG = "UvgOverlay"
    }
}
