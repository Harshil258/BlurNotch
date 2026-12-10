package com.blur.notch.notificationbar.data.notification

import com.blur.notch.notificationbar.data.model.NotificationInfo
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** UX doc §4.6 / §6 / §10 rules added in the parity pass. */
class UxDocContractTest {
    private fun info(id: String, pkg: String, text: String, ts: Long = 1L, cat: String = "") =
        NotificationInfo(id = id, packageName = pkg, appName = "App", title = "T", text = text, timestamp = ts, category = cat)
    private val reg = IslandSuppressionTombstoneRegistry

    @Test fun a27_timestampOnlyRepaintNeverResurfacesAChat() {
        val chat = info("c", "com.whatsapp", "hello", ts = 1_000L, cat = "msg")
        val tomb = reg.createTombstone(chat, 0L)
        assertEquals(MilestoneEvaluation.SuppressedMinorUpdate, reg.evaluateUpdate(chat.copy(timestamp = 99_000L), tomb))
        assertTrue(reg.evaluateUpdate(chat.copy(text = "new message"), tomb) is MilestoneEvaluation.ResurfaceMilestone)
    }

    @Test fun chatMentioningAnOrderIsNotTreatedAsDelivery() {
        val chat = info("c", "com.whatsapp", "your order is ready?", cat = "msg")
        assertEquals(false, reg.createTombstone(chat, 0L).isDelivery)
    }

    @Test fun c09_eachDeliveryStageResurfacesOnceOnly() {
        val d = info("d", "com.courier", "Order placed for delivery", cat = "delivery")
        var tomb = reg.createTombstone(d, 0L)
        val packed = d.copy(text = "Your package is packed")
        assertTrue(reg.evaluateUpdate(packed, tomb) is MilestoneEvaluation.ResurfaceMilestone)
        tomb = reg.updateTombstoneAfterResurface(tomb, packed, 1L)
        assertEquals(MilestoneEvaluation.SuppressedMinorUpdate, reg.evaluateUpdate(packed.copy(progress = 40), tomb))
        assertTrue(reg.evaluateUpdate(d.copy(text = "Delivery failed, we will retry"), tomb) is MilestoneEvaluation.ResurfaceMilestone)
        assertTrue(reg.evaluateUpdate(d.copy(text = "Order canceled"), tomb) is MilestoneEvaluation.ResurfaceMilestone)
    }

    @Test fun longPressPinsATransientPreviewOnly() {
        val engine = IslandBehaviorEngine()
        val preview = IslandBehaviorState(queue = NotificationQueueState(), ownership = IslandInteractionOwnership.TRANSIENT_PREVIEW)
        assertEquals(IslandInteractionOwnership.USER_EXPANDED, engine.reduce(preview, IslandEngineEvent.PinPreview, 1L).state.ownership)
        val idle = IslandBehaviorState(queue = NotificationQueueState())
        assertEquals(IslandInteractionOwnership.SYSTEM_IDLE, engine.reduce(idle, IslandEngineEvent.PinPreview, 1L).state.ownership)
    }
}
