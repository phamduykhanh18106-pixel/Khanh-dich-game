package com.khanh.dichgame

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.Service
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.PixelFormat
import android.hardware.display.DisplayManager
import android.hardware.display.VirtualDisplay
import android.media.ImageReader
import android.media.projection.MediaProjection
import android.media.projection.MediaProjectionManager
import android.os.Build
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import android.speech.tts.TextToSpeech
import android.view.Gravity
import android.view.WindowManager
import android.widget.Button
import android.widget.LinearLayout
import android.widget.TextView
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.text.TextRecognition
import com.google.mlkit.vision.text.latin.TextRecognizerOptions
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URLEncoder
import java.net.URL
import java.util.Locale

class GameOverlayService : Service(), TextToSpeech.OnInitListener {
    companion object {
        const val EXTRA_RESULT_CODE = "result_code"
        const val EXTRA_DATA = "projection_data"
        private const val CHANNEL_ID = "khanh_translate"
    }

    private lateinit var windowManager: WindowManager
    private var overlay: LinearLayout? = null
    private var resultView: TextView? = null
    private var projection: MediaProjection? = null
    private var virtualDisplay: VirtualDisplay? = null
    private var imageReader: ImageReader? = null
    private var latestBitmap: Bitmap? = null
    private var tts: TextToSpeech? = null
    private val mainHandler = Handler(Looper.getMainLooper())
    private var screenWidth = 0
    private var screenHeight = 0
    private var density = 1

    override fun onCreate() {
        super.onCreate()
        windowManager = getSystemService(WINDOW_SERVICE) as WindowManager
        tts = TextToSpeech(this, this)
        createNotificationChannel()
        startForeground(1, buildNotification())
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        val code = intent?.getIntExtra(EXTRA_RESULT_CODE, 0) ?: 0
        val data = if (Build.VERSION.SDK_INT >= 33) {
            intent?.getParcelableExtra(EXTRA_DATA, Intent::class.java)
        } else {
            @Suppress("DEPRECATION") (intent?.getParcelableExtra(EXTRA_DATA) as? Intent)
        }
        if (data != null && projection == null) startCapture(code, data)
        return START_NOT_STICKY
    }

    private fun startCapture(code: Int, data: Intent) {
        val metrics = resources.displayMetrics
        screenWidth = metrics.widthPixels
        screenHeight = metrics.heightPixels
        density = metrics.densityDpi
        val manager = getSystemService(Context.MEDIA_PROJECTION_SERVICE) as MediaProjectionManager
        projection = manager.getMediaProjection(code, data)
        imageReader = ImageReader.newInstance(screenWidth, screenHeight, PixelFormat.RGBA_8888, 2)
        projection?.registerCallback(object : MediaProjection.Callback() {
            override fun onStop() { stopSelf() }
        }, mainHandler)
        virtualDisplay = projection?.createVirtualDisplay(
            "KhanhDichGameCapture", screenWidth, screenHeight, density,
            DisplayManager.VIRTUAL_DISPLAY_FLAG_AUTO_MIRROR,
            imageReader?.surface, null, mainHandler
        )
        showOverlay()
    }

    private fun showOverlay() {
        val bubble = Button(this).apply {
            text = "KHÁNH\nDỊCH"
            textSize = 11f
            setTextColor(0xFFFFFFFF.toInt())
            setBackgroundColor(0xFF087EAA.toInt())
            setOnClickListener { translateLatestFrame() }
        }
        resultView = TextView(this).apply {
            text = "Chạm KHÁNH để dịch màn hình"
            textSize = 14f
            setTextColor(0xFFFFFFFF.toInt())
            setBackgroundColor(0xEE101923.toInt())
            setPadding(18, 14, 18, 14)
            setOnClickListener { removeResultPanel() }
        }
        overlay = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.END
            addView(bubble, LinearLayout.LayoutParams(112, 64))
            addView(resultView, LinearLayout.LayoutParams(280, LinearLayout.LayoutParams.WRAP_CONTENT))
        }
        val type = if (Build.VERSION.SDK_INT >= 26) WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
                   else WindowManager.LayoutParams.TYPE_PHONE
        val params = WindowManager.LayoutParams(
            WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.WRAP_CONTENT,
            type,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
            PixelFormat.TRANSLUCENT
        ).apply { gravity = Gravity.TOP or Gravity.END; x = 12; y = 180 }
        windowManager.addView(overlay, params)
    }

    private fun translateLatestFrame() {
        val reader = imageReader ?: return
        val image = reader.acquireLatestImage()
        if (image != null) {
            val plane = image.planes[0]
            val buffer = plane.buffer
            val pixelStride = plane.pixelStride
            val rowStride = plane.rowStride
            val rowPadding = rowStride - pixelStride * screenWidth
            val bitmap = Bitmap.createBitmap(
                screenWidth + rowPadding / pixelStride, screenHeight, Bitmap.Config.ARGB_8888
            )
            bitmap.copyPixelsFromBuffer(buffer)
            latestBitmap = Bitmap.createBitmap(bitmap, 0, 0, screenWidth, screenHeight)
            bitmap.recycle()
            image.close()
        }
        val frame = latestBitmap
        if (frame == null) {
            resultView?.text = "Chưa lấy được ảnh màn hình. Hãy chạm lại sau một chút."
            return
        }
        resultView?.text = "Đang nhận diện chữ..."
        val recognizer = TextRecognition.getClient(TextRecognizerOptions.DEFAULT_OPTIONS)
        recognizer.process(InputImage.fromBitmap(frame, 0))
            .addOnSuccessListener { visionText ->
                val source = visionText.text.trim()
                if (source.isBlank()) {
                    resultView?.text = "Không tìm thấy chữ trên màn hình."
                    recognizer.close()
                } else {
                    resultView?.text = "Đang dịch..."
                    CoroutineScope(Dispatchers.IO).launch {
                        val translated = translateText(source)
                        withContext(Dispatchers.Main) {
                            resultView?.text = translated
                            if (translated.isNotBlank()) tts?.speak(translated, TextToSpeech.QUEUE_FLUSH, null, "khanh_translation")
                            recognizer.close()
                        }
                    }
                }
            }
            .addOnFailureListener {
                resultView?.text = "Không đọc được chữ: ${it.localizedMessage ?: "lỗi OCR"}"
                recognizer.close()
            }
    }

    private fun translateText(text: String): String {
        return try {
            val encoded = URLEncoder.encode(text.take(4500), "UTF-8")
            val url = URL("https://api.mymemory.translated.net/get?q=$encoded&langpair=en|vi")
            val connection = (url.openConnection() as HttpURLConnection).apply {
                connectTimeout = 12000
                readTimeout = 12000
                requestMethod = "GET"
            }
            val response = connection.inputStream.bufferedReader().use { it.readText() }
            connection.disconnect()
            val json = JSONObject(response)
            json.optJSONObject("responseData")?.optString("translatedText")
                ?.takeIf { it.isNotBlank() } ?: "Không nhận được bản dịch. Hãy thử lại."
        } catch (e: Exception) {
            "Lỗi kết nối dịch. Kiểm tra Internet rồi thử lại."
        }
    }

    private fun removeResultPanel() {
        resultView?.text = "Chạm KHÁNH để dịch màn hình"
    }

    override fun onInit(status: Int) {
        if (status == TextToSpeech.SUCCESS) tts?.language = Locale("vi", "VN")
    }

    private fun createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= 26) {
            val channel = NotificationChannel(CHANNEL_ID, "KHÁNH DỊCH GAME", NotificationManager.IMPORTANCE_LOW)
            getSystemService(NotificationManager::class.java).createNotificationChannel(channel)
        }
    }

    private fun buildNotification(): Notification {
        return if (Build.VERSION.SDK_INT >= 26) {
            Notification.Builder(this, CHANNEL_ID)
                .setContentTitle("KHÁNH DỊCH GAME đang chạy")
                .setContentText("Chạm nút nổi để dịch màn hình")
                .setSmallIcon(android.R.drawable.ic_menu_search)
                .build()
        } else {
            @Suppress("DEPRECATION")
            Notification.Builder(this)
                .setContentTitle("KHÁNH DỊCH GAME đang chạy")
                .setSmallIcon(android.R.drawable.ic_menu_search)
                .build()
        }
    }

    override fun onDestroy() {
        try { overlay?.let { windowManager.removeView(it) } } catch (_: Exception) {}
        virtualDisplay?.release()
        imageReader?.close()
        projection?.stop()
        latestBitmap?.recycle()
        tts?.stop()
        tts?.shutdown()
        super.onDestroy()
    }

    override fun onBind(intent: Intent?): IBinder? = null
}
