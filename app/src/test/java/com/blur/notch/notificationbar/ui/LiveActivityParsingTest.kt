package com.blur.notch.notificationbar.ui

import com.blur.notch.notificationbar.data.model.LiveActivityInfo
import com.blur.notch.notificationbar.data.model.LiveActivityKind
import com.blur.notch.notificationbar.ui.components.ShortcutPhase
import com.blur.notch.notificationbar.ui.components.live.DeliveryPhase
import com.blur.notch.notificationbar.ui.components.live.deliveryPhase
import com.blur.notch.notificationbar.ui.components.live.shortEta
import com.blur.notch.notificationbar.ui.components.shortcutPhase
import com.blur.notch.notificationbar.ui.island.expanded.Scoreline
import com.blur.notch.notificationbar.ui.island.expanded.earbudBatteries
import com.blur.notch.notificationbar.ui.island.expanded.parseScoreline
import org.junit.Assert.assertEquals
import org.junit.Test

/** Dedicated live renderers read real fields only; these parsers decide what is shown or omitted. */
class LiveActivityParsingTest {
    private fun sports(title: String, primary: String?, secondary: String?) =
        LiveActivityInfo("s", LiveActivityKind.SPORTS, title, primaryMetric = primary, secondaryMetric = secondary)

    @Test fun scorelineFromSides() {
        assertEquals(Scoreline("RMA", "2", "MCI", "1"), parseScoreline(sports("Champions League", "RMA 2", "1 MCI")))
        assertEquals(Scoreline("IND", "182/4", "AUS", "301"), parseScoreline(sports("IND v AUS", "IND 182/4", "AUS 301")))
    }

    @Test fun scorelineFromJointScoreAndTitleTeams() {
        assertEquals(Scoreline("Real Madrid", "2", "Man City", "1"), parseScoreline(sports("Real Madrid vs Man City 2-1", "2-1", null)))
    }

    @Test fun cricketOversAreNotASide() {
        assertEquals(Scoreline("IND", "182/4", "AUS", null, "32.1"), parseScoreline(sports("IND v AUS", "182/4", "32.1")))
    }

    @Test fun noDataNoScore() {
        assertEquals(Scoreline(), parseScoreline(null))
    }

    @Test fun earbuds() {
        assertEquals(listOf("L" to 80, "R" to 78, "Case" to 64), earbudBatteries("L 80% · R 78%", "Case 64%"))
        assertEquals(listOf("Battery" to 55), earbudBatteries(null, fallbackPercent = 55))
        assertEquals(emptyList<Pair<String, Int>>(), earbudBatteries(null, null))
    }

    @Test fun deliveryPhases() {
        assertEquals(DeliveryPhase.Delivered, deliveryPhase("DELIVERED", 1f))
        assertEquals(DeliveryPhase.Failed, deliveryPhase("FAILED", 0.6f))
        assertEquals(DeliveryPhase.Canceled, deliveryPhase("CANCELED", 0f))
        assertEquals(DeliveryPhase.Active, deliveryPhase("NEARBY", 0.75f))
        assertEquals("12 min", shortEta("Arrives in 12 min"))
        assertEquals(null, shortEta("Arriving soon"))
    }

    @Test fun shortcutPhases() {
        assertEquals(ShortcutPhase.Running, shortcutPhase("Running…"))
        assertEquals(ShortcutPhase.Done, shortcutPhase("Done"))
        assertEquals(ShortcutPhase.Failed, shortcutPhase("Couldn't finish"))
    }
}
