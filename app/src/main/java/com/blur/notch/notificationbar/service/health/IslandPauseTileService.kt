package com.blur.notch.notificationbar.service.health

import android.graphics.drawable.Icon
import android.os.Build
import android.service.quicksettings.Tile
import android.service.quicksettings.TileService
import com.blur.notch.notificationbar.R

class IslandPauseTileService : TileService() {

    override fun onStartListening() {
        super.onStartListening()
        render()
    }

    override fun onClick() {
        super.onClick()
        IslandPause.toggle(applicationContext)
        render()
    }

    private fun render() {
        val tile = qsTile ?: return
        val paused = IslandPause.isPaused(applicationContext)
        tile.state = if (paused) Tile.STATE_INACTIVE else Tile.STATE_ACTIVE
        tile.label = "Island"
        tile.icon = Icon.createWithResource(this, R.drawable.ic_tile_island)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) tile.subtitle = if (paused) "Paused" else "On"
        tile.contentDescription = if (paused) "Island paused" else "Island on"
        tile.updateTile()
    }
}
