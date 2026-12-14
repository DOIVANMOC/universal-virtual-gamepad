package com.uvg.gamepad.ui

import android.Manifest
import android.app.NotificationManager
import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.uvg.gamepad.bridge.ShizukuBridge

private const val SHIZUKU_PKG = "moe.shizuku.privileged.api"

private fun notificationsEnabled(ctx: Context): Boolean =
    (ctx.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager).areNotificationsEnabled()

private fun openUrl(ctx: Context, url: String) {
    try {
        ctx.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
    } catch (_: ActivityNotFoundException) {
        Toast.makeText(ctx, "Không mở được liên kết", Toast.LENGTH_SHORT).show()
    }
}

@Composable
fun GuideScreen(overlayAllowed: Boolean, resumeTick: Int) {
    val ctx = LocalContext.current
    val bridge by ShizukuBridge.state.collectAsState()
    val notifOk = remember(resumeTick) { notificationsEnabled(ctx) }
    val notifLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { _ -> }

    val doneCount = listOf(
        overlayAllowed,
        notifOk,
        bridge.shizukuRunning,
        bridge.permissionGranted,
        bridge.serviceConnected,
    ).count { it }

    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
        ScreenTitle("Hướng dẫn cấp quyền", "Làm lần lượt từ trên xuống ($doneCount/5 bước)")

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(6.dp)
                .clip(RoundedCornerShape(4.dp))
                .background(UvgColors.outline),
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth(doneCount / 5f)
                    .height(6.dp)
                    .clip(RoundedCornerShape(4.dp))
                    .background(UvgColors.accent),
            )
        }

        StepBlock(1, "Cho phép hiển thị trên ứng dụng khác", overlayAllowed) {
            BodyText("Cần để vẽ gamepad nổi lên trên game. Bật công tắc cho Universal Virtual Gamepad rồi quay lại.", dim = true)
            PrimaryButton(text = if (overlayAllowed) "Đã cấp: mở lại cài đặt" else "Mở cài đặt quyền", modifier = Modifier.fillMaxWidth()) {
                ctx.startActivity(Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION, Uri.parse("package:${ctx.packageName}")))
            }
        }

        StepBlock(2, "Cho phép thông báo (khuyến nghị)", notifOk) {
            BodyText("Để thấy thông báo nút nổi đang chạy và dừng nhanh từ thanh thông báo.", dim = true)
            GhostButton(text = "Cho phép thông báo", modifier = Modifier.fillMaxWidth()) {
                if (Build.VERSION.SDK_INT >= 33) {
                    notifLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                } else {
                    ctx.startActivity(
                        Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).putExtra(Settings.EXTRA_APP_PACKAGE, ctx.packageName),
                    )
                }
            }
        }

        StepBlock(3, "Cài và khởi động Shizuku", bridge.shizukuRunning) {
            BodyText("Shizuku cho app quyền shell để tạo tay cầm ảo thật. Không cần root.", dim = true)
            BodyText("1. Cài Shizuku từ Google Play.\n2. Vào Tùy chọn nhà phát triển, bật Gỡ lỗi không dây (cần Wi-Fi).\n3. Trong Shizuku chọn Start via Wireless debugging, ghép nối bằng mã rồi bấm Start.\n4. Sau mỗi lần khởi động lại máy, phải bật lại Shizuku.")
            BodyText("Lưu ý: trên một số máy, khi Shizuku đang chạy qua Gỡ lỗi không dây thì máy tính không còn nhận điện thoại qua USB. Hãy cài/chạy app từ Android Studio trước khi bật Shizuku.", dim = true)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                PrimaryButton(text = "Mở Shizuku", modifier = Modifier.weight(1f)) {
                    val i = ctx.packageManager.getLaunchIntentForPackage(SHIZUKU_PKG)
                    if (i != null) ctx.startActivity(i) else openUrl(ctx, "https://play.google.com/store/apps/details?id=$SHIZUKU_PKG")
                }
                GhostButton(text = "Kiểm tra lại", modifier = Modifier.weight(1f)) { ShizukuBridge.refresh() }
            }
        }

        StepBlock(4, "Cấp quyền Shizuku cho ứng dụng", bridge.permissionGranted) {
            BodyText("Bấm nút dưới đây rồi chọn Cho phép trong hộp thoại của Shizuku.", dim = true)
            PrimaryButton(text = "Cấp quyền", modifier = Modifier.fillMaxWidth(), enabled = bridge.shizukuRunning) {
                Toast.makeText(ctx, ShizukuBridge.requestPermission(), Toast.LENGTH_SHORT).show()
            }
        }

        StepBlock(5, "Kết nối dịch vụ quyền shell", bridge.serviceConnected) {
            BodyText("Dịch vụ này sẽ tạo thiết bị tay cầm ảo. Nó cũng tự kết nối khi bạn bật Gamepad.", dim = true)
            PrimaryButton(text = "Kết nối", modifier = Modifier.fillMaxWidth(), enabled = bridge.permissionGranted) { ShizukuBridge.connectService() }
        }

        Panel {
            SectionLabel("Xong rồi?")
            BodyText("Về Trang chủ và chạm nút nguồn. Nút nổi sẽ xuất hiện; chạm vào đó để mở menu. Kiểm tra bằng một game hoặc app thử tay cầm trước khi chơi thật.", dim = true)
        }
    }
}

@Composable
private fun StepBlock(index: Int, title: String, done: Boolean, content: @Composable ColumnScope.() -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(if (done) UvgColors.surface else UvgColors.bgSecondary)
            .border(BorderStroke(0.8.dp, if (done) UvgColors.ok.copy(alpha = 0.4f) else UvgColors.outline), RoundedCornerShape(12.dp))
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
            Box(
                modifier = Modifier
                    .size(26.dp)
                    .clip(CircleShape)
                    .background(if (done) UvgColors.ok.copy(alpha = 0.16f) else UvgColors.surface),
                contentAlignment = Alignment.Center,
            ) {
                if (done) {
                    CheckMark(UvgColors.ok)
                } else {
                    Text(text = "$index", color = UvgColors.textDim, fontSize = 12.5.sp, fontWeight = FontWeight.Medium)
                }
            }
            Spacer(modifier = Modifier.width(10.dp))
            Text(text = title, color = UvgColors.text, fontSize = 14.5.sp, fontWeight = FontWeight.Medium, modifier = Modifier.weight(1f))
            StatusBadge(text = if (done) "Đã xong" else "Chưa", color = if (done) UvgColors.ok else UvgColors.textDim)
        }
        content()
    }
}
