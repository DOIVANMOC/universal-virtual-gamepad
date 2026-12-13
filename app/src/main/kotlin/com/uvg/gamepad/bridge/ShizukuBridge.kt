package com.uvg.gamepad.bridge

import android.content.ComponentName
import android.content.Context
import android.content.ServiceConnection
import android.content.pm.PackageManager
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import rikka.shizuku.Shizuku
import java.util.concurrent.CountDownLatch
import java.util.concurrent.Executors
import java.util.concurrent.ScheduledExecutorService
import java.util.concurrent.TimeUnit

/**
 * Điểm duy nhất nói chuyện với Shizuku và dịch vụ shell (UHID). Dùng chung cho UI và overlay.
 * Mọi lời gọi chặn (tạo/huỷ thiết bị, chẩn đoán) chạy trên luồng nền; [send], [sendKeyboard], [sendMouse] là Binder một chiều.
 */
object ShizukuBridge {
    data class State(
        val shizukuRunning: Boolean = false,
        val shizukuInfo: String = "",
        val permissionGranted: Boolean = false,
        val serviceConnected: Boolean = false,
        val deviceCreated: Boolean = false,
        val deviceOpened: Boolean = false,
    )

    private const val REQUEST_CODE = 1001

    private val _state = MutableStateFlow(State())
    val state: StateFlow<State> = _state.asStateFlow()

    @Volatile private var bridge: IGamepadBridge? = null
    @Volatile private var lastReport: ByteArray? = null
    @Volatile private var connectLatch: CountDownLatch? = null
    private var initialized = false
    private lateinit var appContext: Context
    private val main = Handler(Looper.getMainLooper())
    private val io = Executors.newSingleThreadExecutor()
    private var poller: ScheduledExecutorService? = null
    private var pollUsers = 0

    private val binderReceived = Shizuku.OnBinderReceivedListener { refresh() }
    private val binderDead = Shizuku.OnBinderDeadListener {
        bridge = null
        _state.update { State() }
    }
    private val permissionListener = Shizuku.OnRequestPermissionResultListener { _, _ -> refresh() }

    private val connection = object : ServiceConnection {
        override fun onServiceConnected(name: ComponentName?, binder: IBinder?) {
            if (binder != null && binder.pingBinder()) {
                bridge = IGamepadBridge.Stub.asInterface(binder)
                _state.update { it.copy(serviceConnected = true) }
                connectLatch?.countDown()
            }
        }

        override fun onServiceDisconnected(name: ComponentName?) {
            bridge = null
            lastReport = null
            _state.update { it.copy(serviceConnected = false, deviceCreated = false, deviceOpened = false) }
        }
    }

    @Synchronized
    fun init(context: Context) {
        if (initialized) return
        initialized = true
        appContext = context.applicationContext
        Shizuku.addBinderReceivedListenerSticky(binderReceived)
        Shizuku.addBinderDeadListener(binderDead)
        Shizuku.addRequestPermissionResultListener(permissionListener)
        refresh()
    }

    fun refresh() {
        val running = try { Shizuku.pingBinder() } catch (t: Throwable) { false }
        var granted = false
        var info = ""
        if (running) {
            try {
                if (!Shizuku.isPreV11()) {
                    granted = Shizuku.checkSelfPermission() == PackageManager.PERMISSION_GRANTED
                    info = "uid ${Shizuku.getUid()}, API ${Shizuku.getVersion()}"
                }
            } catch (t: Throwable) {
                // binder chưa sẵn sàng: coi như chưa cấp quyền
            }
        }
        _state.update {
            it.copy(
                shizukuRunning = running, shizukuInfo = info, permissionGranted = granted,
                serviceConnected = if (running) it.serviceConnected else false,
            )
        }
    }

    /** Trả về thông điệp để hiển thị cho người dùng. */
    fun requestPermission(): String = try {
        when {
            !Shizuku.pingBinder() -> "Shizuku chưa chạy"
            Shizuku.checkSelfPermission() == PackageManager.PERMISSION_GRANTED -> "Đã có quyền"
            Shizuku.shouldShowRequestPermissionRationale() -> "Bạn đã chặn vĩnh viễn: hãy cấp lại trong app Shizuku"
            else -> { Shizuku.requestPermission(REQUEST_CODE); "Hãy bấm Cho phép ở hộp thoại Shizuku" }
        }
    } catch (t: Throwable) {
        "Lỗi: ${t.message}"
    }

    fun connectService() {
        if (bridge != null) return
        try {
            val args = Shizuku.UserServiceArgs(ComponentName(appContext.packageName, GamepadUserService::class.java.name))
                .daemon(false)
                .processNameSuffix("uhid")
                .debuggable(false)
                .version(3)
            Shizuku.bindUserService(args, connection)
        } catch (t: Throwable) {
            // chưa chạy Shizuku hoặc chưa có quyền
        }
    }

    fun disconnectService() {
        try {
            val args = Shizuku.UserServiceArgs(ComponentName(appContext.packageName, GamepadUserService::class.java.name))
                .daemon(false).processNameSuffix("uhid").debuggable(false).version(3)
            Shizuku.unbindUserService(args, connection, true)
        } catch (t: Throwable) {
        }
    }

    private fun awaitService(timeoutMs: Long): Boolean {
        if (bridge != null) return true
        val latch = CountDownLatch(1)
        connectLatch = latch
        main.post { connectService() }
        return latch.await(timeoutMs, TimeUnit.MILLISECONDS) && bridge != null
    }

    /** Tạo gamepad ảo (kết nối dịch vụ nếu cần). [onResult] chạy trên luồng chính. */
    fun createDeviceAsync(onResult: (ok: Boolean, message: String) -> Unit) {
        io.execute {
            var ok = false
            var msg: String
            try {
                val b = if (awaitService(6000)) bridge else null
                if (b == null) {
                    msg = "Chưa kết nối được dịch vụ Shizuku"
                } else {
                    msg = b.createDevice()
                    ok = msg.startsWith("OK") || msg.startsWith("Thiết bị đã tồn tại")
                }
            } catch (t: Throwable) {
                msg = "Lỗi: ${t.message}"
            }
            if (ok) {
                lastReport = null
                _state.update { it.copy(deviceCreated = true) }
            }
            main.post { onResult(ok, msg) }
        }
    }

    fun destroyDeviceAsync() {
        io.execute {
            try { bridge?.destroyDevice() } catch (t: Throwable) { }
            lastReport = null
            _state.update { it.copy(deviceCreated = false, deviceOpened = false) }
        }
    }

    /** Gửi HID report (15 byte). Bỏ qua nếu giống report vừa gửi. Binder một chiều nên không chặn. */
    fun send(report: ByteArray) {
        val b = bridge ?: return
        val last = lastReport
        if (last != null && last.contentEquals(report)) return
        lastReport = report.copyOf()
        try {
            b.sendReport(report)
        } catch (t: Throwable) {
            // tiến trình shell đã chết: trạng thái sẽ được cập nhật qua onServiceDisconnected
        }
    }

    fun sendKeyboard(report: ByteArray) {
        val b = bridge ?: return
        try {
            b.sendKeyboardReport(report)
        } catch (_: Throwable) {
        }
    }

    fun sendMouse(report: ByteArray) {
        val b = bridge ?: return
        try {
            b.sendMouseReport(report)
        } catch (_: Throwable) {
        }
    }

    fun diagnoseAsync(onResult: (String) -> Unit) = runRemote(onResult) { it.diagnose() }
    fun dumpInputAsync(onResult: (String) -> Unit) = runRemote(onResult) { it.dumpInput() }
    fun runDemoAsync(onResult: (String) -> Unit) = runRemote(onResult) { it.runDemo(5000) }

    private fun runRemote(onResult: (String) -> Unit, call: (IGamepadBridge) -> String) {
        io.execute {
            val text = try {
                val b = if (awaitService(6000)) bridge else null
                if (b == null) "Chưa kết nối được dịch vụ Shizuku" else call(b)
            } catch (t: Throwable) {
                "Lỗi: ${t.javaClass.simpleName}: ${t.message}"
            }
            main.post { onResult(text) }
        }
    }

    /** Bật cập nhật trạng thái mỗi giây khi có màn hình/overlay đang cần. Đếm tham chiếu. */
    @Synchronized
    fun acquirePolling() {
        pollUsers++
        if (poller == null) {
            poller = Executors.newSingleThreadScheduledExecutor().also {
                it.scheduleWithFixedDelay({ pollOnce() }, 0, 1000, TimeUnit.MILLISECONDS)
            }
        }
    }

    @Synchronized
    fun releasePolling() {
        pollUsers = (pollUsers - 1).coerceAtLeast(0)
        if (pollUsers == 0) {
            poller?.shutdownNow()
            poller = null
        }
    }

    private fun pollOnce() {
        try {
            refresh()
            val b = bridge ?: return
            val s = b.status()
            _state.update { it.copy(deviceCreated = "created=true" in s, deviceOpened = "opened=true" in s) }
        } catch (t: Throwable) {
            // bỏ qua; lần sau thử lại
        }
    }
}
