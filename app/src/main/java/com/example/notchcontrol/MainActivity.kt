package com.example.notchcontrol // <-- BU SATIRIN PROJENİZLE AYNI OLDUĞUNU KONTROL EDİN!

import android.app.ActivityManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import android.widget.Button
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat

class MainActivity : AppCompatActivity() {

    // İzin isteme sonuçlarını yönetmek için modern bir yöntem
    private val notificationPermissionLauncher =
        registerForActivityResult(ActivityResultContracts.RequestPermission()) { isGranted ->
            if (isGranted) {
                // Bildirim izni verildiyse, overlay iznini kontrol etmeye devam et
                checkOverlayPermission()
            } else {
                Toast.makeText(this, "Bildirim izni gerekli!", Toast.LENGTH_SHORT).show()
            }
        }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        val btnStartService: Button = findViewById(R.id.btnStartService)

        btnStartService.setOnClickListener {
            checkPermissionsAndStartService()
        }
    }

    private fun checkPermissionsAndStartService() {
        // Android 13 (API 33) ve üzeri için bildirim izni gerekli
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            if (ContextCompat.checkSelfPermission(this, android.Manifest.permission.POST_NOTIFICATIONS) == android.content.pm.PackageManager.PERMISSION_GRANTED) {
                checkOverlayPermission()
            } else {
                notificationPermissionLauncher.launch(android.Manifest.permission.POST_NOTIFICATIONS)
            }
        } else {
            checkOverlayPermission()
        }
    }

    private fun checkOverlayPermission() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M && !Settings.canDrawOverlays(this)) {
            val intent = Intent(
                Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                Uri.parse("package:$packageName")
            )
            startActivity(intent)
            Toast.makeText(this, "Lütfen uygulamaya izin verip geri dönün ve servisi tekrar başlatın.", Toast.LENGTH_LONG).show()
        } else {
            // İzinler tamam, servisi HEMEN BAŞLAT
            startNotchService()
        }
    }

    private fun startNotchService() {
        if (isServiceRunning(NotchService::class.java)) {
            Toast.makeText(this, "Servis zaten çalışıyor.", Toast.LENGTH_SHORT).show()
            // Servis zaten çalışıyorsa da uygulamayı kapatabiliriz.
            finish()
            return
        }
        val serviceIntent = Intent(this, NotchService::class.java)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            startForegroundService(serviceIntent)
        } else {
            startService(serviceIntent)
        }
        Toast.makeText(this, "Servis Başlatıldı!", Toast.LENGTH_SHORT).show()
        // Servisi başlattıktan sonra uygulamayı kapatıyoruz.
        finish()
    }

    // Bir servisin çalışıp çalışmadığını kontrol eden yardımcı fonksiyon
    private fun isServiceRunning(serviceClass: Class<*>): Boolean {
        try {
            val manager = getSystemService(Context.ACTIVITY_SERVICE) as ActivityManager
            for (service in manager.getRunningServices(Integer.MAX_VALUE)) {
                if (serviceClass.name == service.service.className) {
                    return true
                }
            }
        } catch (e: Exception) {
            return false
        }
        return false
    }
}