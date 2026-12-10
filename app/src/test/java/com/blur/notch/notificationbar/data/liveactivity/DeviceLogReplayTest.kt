package com.blur.notch.notificationbar.data.liveactivity

import com.blur.notch.notificationbar.data.model.NotificationActionInfo
import com.blur.notch.notificationbar.data.model.NotificationInfo
import com.blur.notch.notificationbar.data.notification.NotificationEventPolicy
import org.junit.Test
import java.io.File

class DeviceLogReplayTest {
    @Test
    fun replay() {
        val path = System.getenv("ISLAND_REPLAY_TSV") ?: return
        val out = StringBuilder()
        File(path).readLines().filter { it.isNotBlank() }.forEach { line ->
            val c = line.split('\t')
            val info = NotificationInfo(
                id = c[0], packageName = c[1], appName = c[1], title = c[2], text = c[3], subText = c[4].ifBlank { null },
                category = c[5], channelId = c[6], isOngoing = c[7] == "true", progress = c[8].toInt(), progressMax = c[9].toInt(),
                isProgressIndeterminate = c[10] == "true", showChronometer = c[11] == "true", isGroupSummary = c[12] == "true",
                actions = c[13].split('|').filter { it.isNotBlank() }.mapIndexed { i, l -> NotificationActionInfo("a$i", l) },
                hasContentIntent = c[14] == "true"
            )
            val activity = NotificationLiveActivityMapper.map(info)
            val decision = NotificationEventPolicy.evaluate(info, recognizedActivity = activity != null)
            out.append("${decision.kind}/${decision.reason}\t${activity?.kind}\t${c[1]}\t${c[6]}\t${c[2].take(30)}\tongoing=${c[7]} p=${c[8]}/${c[9]}\n")
        }
        File(path + ".out").writeText(out.toString())
    }
}
