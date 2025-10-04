package com.example.notchcontrol // <-- BU SATIRIN PROJENİZLE AYNI OLDUĞUNU KONTROL EDİN!

import android.app.*
import android.content.Context
import android.content.Intent
import android.graphics.PixelFormat
import android.hardware.camera2.CameraManager
import android.os.Build
import android.os.IBinder
import android.provider.MediaStore
import android.util.Log
import android.view.*
import android.widget.Toast
import androidx.core.app.NotificationCompat
import androidx.core.view.GestureDetectorCompat

class NotchService : Service() {

    private lateinit var windowManager: WindowManager
    private var touchAreaView: View? = null
    private lateinit var gestureDetector: GestureDetectorCompat
    private var isFlashlightOn = false

    override fun onBind(intent: Intent): IBinder? = null

    override fun onCreate() {
        super.onCreate()
        setupTouchArea()
        setupGestureDetector()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        startForegroundService()
        return START_STICKY
    }

    override fun onDestroy() {
        super.onDestroy()
        if (touchAreaView != null) windowManager.removeView(touchAreaView)
    }

    private fun setupTouchArea() {
        windowManager = getSystemService(WINDOW_SERVICE) as WindowManager
        touchAreaView = LayoutInflater.from(this).inflate(R.layout.touch_area_layout, null)

        val params = WindowManager.LayoutParams(
            WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.WRAP_CONTENT,
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY else WindowManager.LayoutParams.TYPE_PHONE,
            // YENİ EKLENEN FLAG: Ekran kilitliyken de gösterilmesini sağlar
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or WindowManager.LayoutParams.FLAG_SHOW_WHEN_LOCKED,
            PixelFormat.TRANSLUCENT
        )

        params.gravity = Gravity.TOP or Gravity.LEFT

        // KENDİ TELEFONUNUZA GÖRE BU DEĞERLERİ DEĞİŞTİRİN
        params.x = 450
        params.y = 20

        windowManager.addView(touchAreaView, params)
    }

    private fun setupGestureDetector() {
        gestureDetector = GestureDetectorCompat(this, MyGestureListener())
        touchAreaView?.setOnTouchListener { _, event ->
            gestureDetector.onTouchEvent(event)
            true
        }
    }

    private inner class MyGestureListener : GestureDetector.SimpleOnGestureListener() {
        private val SWIPE_THRESHOLD = 100
        private val SWIPE_VELOCITY_THRESHOLD = 100

        override fun onSingleTapConfirmed(e: MotionEvent): Boolean {
            toggleFlashlight()
            return true
        }

        override fun onDoubleTap(e: MotionEvent): Boolean {
            Toast.makeText(applicationContext, "Ekran Görüntüsü Alındı! (Simülasyon)", Toast.LENGTH_SHORT).show()
            return true
        }

        override fun onFling(e1: MotionEvent?, e2: MotionEvent, velocityX: Float, velocityY: Float): Boolean {
            val diffX = e2.x - (e1?.x ?: 0f)
            val diffY = e2.y - (e1?.y ?: 0f)

            if (Math.abs(diffX) > Math.abs(diffY)) { // Yatay kaydırmaları önceliklendir
                if (Math.abs(diffX) > SWIPE_THRESHOLD && Math.abs(velocityX) > SWIPE_VELOCITY_THRESHOLD) {
                    if (diffX < 0) { // Sola kaydırma
                        launchCalculator()
                    } else { // Sağa kaydırma
                        launchCamera()
                    }
                }
            }
            return true
        }
    }

    private fun toggleFlashlight() {
        val cameraManager = getSystemService(Context.CAMERA_SERVICE) as CameraManager
        try {
            val cameraId = cameraManager.cameraIdList[0]
            isFlashlightOn = !isFlashlightOn
            cameraManager.setTorchMode(cameraId, isFlashlightOn)
            Toast.makeText(this, if (isFlashlightOn) "Flaş Açık" else "Flaş Kapalı", Toast.LENGTH_SHORT).show()
        } catch (e: Exception) {
            e.printStackTrace()
            Toast.makeText(this, "Flaş kullanılamıyor.", Toast.LENGTH_SHORT).show()
        }
    }

    private fun launchCalculator() {
        val intent = packageManager.getLaunchIntentForPackage("com.google.android.calculator")
        if (intent != null) {
            intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            startActivity(intent)
        } else {
            Toast.makeText(this, "Hesap makinesi bulunamadı.", Toast.LENGTH_SHORT).show()
        }
    }

    // YENİ EKLENEN FONKSİYON: Kamera
    private fun launchCamera() {
        val intent = Intent(MediaStore.INTENT_ACTION_STILL_IMAGE_CAMERA)
        if (intent.resolveActivity(packageManager) != null) {
            intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            startActivity(intent)
        } else {
            Toast.makeText(this, "Kamera uygulaması bulunamadı.", Toast.LENGTH_SHORT).show()
        }
    }

    private fun startForegroundService() {
        val channelId = "notch_service_channel"
        // ... (Bu fonksiyonun geri kalanı aynı)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val chan = NotificationChannel(channelId, "Notch Control Servisi", NotificationManager.IMPORTANCE_LOW)
            val manager = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            manager.createNotificationChannel(chan)
        }

        val notificationIntent = Intent(this, MainActivity::class.java)
        val pendingIntent = PendingIntent.getActivity(this, 0, notificationIntent, if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) PendingIntent.FLAG_IMMUTABLE else 0)

        val notification = NotificationCompat.Builder(this, channelId)
            .setContentTitle("Notch Control Aktif")
            .setContentText("Çentik hareketleri algılanıyor.")
            .setSmallIcon(R.mipmap.ic_launcher)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .setContentIntent(pendingIntent)
            .setOngoing(true)
            .build()
        startForeground(1, notification)
    }
}