package com.example.notchcontrol

import android.content.Intent
import android.os.Build
import android.service.quicksettings.Tile
import android.service.quicksettings.TileService
import androidx.annotation.RequiresApi

@RequiresApi(Build.VERSION_CODES.N)
class QuickSettingsTileService : TileService() {

    // Tile (düğme) ekrana geldiğinde çağrılır
    override fun onStartListening() {
        super.onStartListening()
        updateTileState()
    }

    // Tile'a (düğmeye) tıklandığında çağrılır
    override fun onClick() {
        super.onClick()
        // NotchService'i başlatmak/durdurmak için bir Intent oluştur
        val intent = Intent(this, NotchService::class.java)

        if (qsTile.state == Tile.STATE_INACTIVE) {
            // Servis kapalıysa, başlat
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                startForegroundService(intent)
            } else {
                startService(intent)
            }
        } else {
            // Servis açıksa, durdur
            stopService(intent)
        }
        updateTileState()
    }

    // Düğmenin durumunu (aktif/pasif) güncelleyen fonksiyon
    private fun updateTileState() {
        // MainActivity'deki isServiceRunning fonksiyonunu buraya taşıyamayacağımız için,
        // tile'ın kendi durumunu bir referans olarak kullanıyoruz.
        // Daha gelişmiş bir versiyonda bu kontrol daha farklı yapılabilir.
        if (qsTile.state != Tile.STATE_ACTIVE) {
            qsTile.state = Tile.STATE_INACTIVE
            qsTile.label = "Notch Control Başlat"
        } else {
            qsTile.state = Tile.STATE_ACTIVE
            qsTile.label = "Notch Control Aktif"
        }
        qsTile.updateTile()
    }
}