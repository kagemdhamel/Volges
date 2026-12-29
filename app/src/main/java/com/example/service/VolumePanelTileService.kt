package com.example.service

import android.service.quicksettings.Tile
import android.service.quicksettings.TileService
import com.example.audio.VolumeController

class VolumePanelTileService : TileService() {

    override fun onStartListening() {
        super.onStartListening()
        qsTile?.let { tile ->
            tile.state = if (VolumeGestureAccessibilityService.isRunning.value ||
                VolumeOverlayService.isRunning.value
            ) Tile.STATE_ACTIVE else Tile.STATE_INACTIVE
            tile.updateTile()
        }
    }

    override fun onClick() {
        super.onClick()
        VolumeController(applicationContext).showSystemVolumePanel()
    }
}
