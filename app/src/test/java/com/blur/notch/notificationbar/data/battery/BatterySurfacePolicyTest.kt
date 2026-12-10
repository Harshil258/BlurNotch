package com.blur.notch.notificationbar.data.battery

import com.blur.notch.notificationbar.data.model.IslandState
import com.blur.notch.notificationbar.data.model.RingerModeType
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class BatterySurfacePolicyTest {
    @Test
    fun batteryOwnsOnlyChargingSurface() {
        assertTrue(BatterySurfacePolicy.ownsSurface(IslandState.Charging(42)))
        assertFalse(BatterySurfacePolicy.ownsSurface(IslandState.RingerMode(RingerModeType.SILENT)))
        assertFalse(BatterySurfacePolicy.ownsSurface(IslandState.MediaVolume(0.5f)))
    }
}
