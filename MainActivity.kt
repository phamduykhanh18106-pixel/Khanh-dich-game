package com.khanh.dichgame

import android.app.Activity
import android.content.Context
import android.content.Intent
import android.media.projection.MediaProjectionManager
import android.net.Uri
import android.os.Bundle
import android.provider.Settings
import android.view.Gravity
import android.widget.Button
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast

class MainActivity : Activity() {
    private val captureRequest = 701

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val layout = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            setPadding(32, 48, 32, 48)
            setBackgroundColor(0xFF101923.toInt())
        }
        val title = TextView(this).apply {
            text = "KHÁNH\nDỊCH GAME"
            textSize = 30f
            gravity = Gravity.CENTER
            setTextColor(0xFF42D9FF.toInt())
        }
        val subtitle = TextView(this).apply {
            text = "Dịch chữ trong game và đọc bản dịch tiếng Việt"
            textSize = 16f
            gravity = Gravity.CENTER
            setTextColor(0xFFFFFFFF.toInt())
            setPadding(0, 24, 0, 32)
        }
        val start = Button(this).apply {
            text = "BẬT NÚT DỊCH NỔI"
            setOnClickListener { beginSetup() }
        }
        val stop = Button(this).apply {
            text = "TẮT DỊCH NỔI"
            setOnClickListener {
                stopService(Intent(this@MainActivity, GameOverlayService::class.java))
                Toast.makeText(this@MainActivity, "Đã gửi yêu cầu tắt dịch nổi", Toast.LENGTH_SHORT).show()
            }
        }
        val note = TextView(this).apply {
            text = "Cách dùng: bật nút nổi, mở game, chạm nút KHÁNH để chụp và dịch màn hình.\\n\\nBản thử nghiệm 1.0: cần Internet; bản dịch dùng dịch vụ công cộng có giới hạn."
            textSize = 13f
            setTextColor(0xFFCFD8E3.toInt())
            setPadding(0, 28, 0, 0)
        }
        layout.addView(title)
        layout.addView(subtitle)
        layout.addView(start)
        layout.addView(stop)
        layout.addView(note)
        setContentView(layout)
    }

    private fun beginSetup() {
        if (!Settings.canDrawOverlays(this)) {
            Toast.makeText(this, "Hãy cho phép KHÁNH DỊCH GAME hiển thị trên ứng dụng khác, rồi quay lại bấm BẬT.", Toast.LENGTH_LONG).show()
            startActivity(Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION, Uri.parse("package:$packageName")))
            return
        }
        val manager = getSystemService(Context.MEDIA_PROJECTION_SERVICE) as MediaProjectionManager
        startActivityForResult(manager.createScreenCaptureIntent(), captureRequest)
    }

    @Deprecated("Activity result API kept simple for starter project")
    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        if (requestCode == captureRequest && resultCode == RESULT_OK && data != null) {
            val service = Intent(this, GameOverlayService::class.java).apply {
                putExtra(GameOverlayService.EXTRA_RESULT_CODE, resultCode)
                putExtra(GameOverlayService.EXTRA_DATA, data)
            }
            startForegroundService(service)
            Toast.makeText(this, "Đã bật nút dịch nổi. Hãy mở game!", Toast.LENGTH_LONG).show()
        } else if (requestCode == captureRequest) {
            Toast.makeText(this, "Chưa cấp quyền chụp màn hình.", Toast.LENGTH_SHORT).show()
        }
    }
}
