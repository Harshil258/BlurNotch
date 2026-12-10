package com.blur.notch.notificationbar.data.liveactivity

/**
 * Package/channel rules read from the reference app's
 * ScreenRecordingNotifiDataClass, VoiceRecordingNotifDataClass, and `tb.i1`
 * positive/negative token lists. Channel matching is kept separate from UI copy
 * so an OEM's localized notification text is not required for recognition.
 */
internal object ReferenceRecordingNotificationCatalog {
    private val screenRecordingPackages = setOf(
        "com.screenrecorder.recordgame.screencapture.video",
        "com.quantum.videoeditor.videorecorder.screenrecorder.teleprompter.voicechanger.voiceavatar",
        "screen.recorder.ul",
        "com.nbow.screenrecorder",
        "com.nkd.screenrecorder",
        "us.rec.screen",
        "com.systweak.ssr",
        "glip.gg",
        "screenrecorder.screenshot.videorecorder",
        "com.allstar.pie.recorder",
        "com.linuxauthority.screenrecorder",
        "com.ichi.videoeditor.videorecorder.screenrecorder",
        "com.online.dnscreenrecorder",
        "com.vtool.screenrecorder.screenrecording.videoeditor",
        "com.ido.screen.recordgp",
        "incredible.apps.screen.recorder.hd",
        "screenrecorder.android.app",
        "recorder.screenrecorder.videorecorder",
        "videoeditor.screenrecorder.offscreen.recorder.facecam.videorecorder.lite.videomaker",
        "com.screencam.recorder",
        "com.videorecorder.screenrecorder.videoeditor",
        "com.phonescreenrecorder.videorecordereditor",
        "com.screen.recorder.audio.video.recorder",
        "com.softin.recgo",
        "com.miui.screenrecorder",
        "screenrecorder.screenshot",
        "com.rec.screen.screenrecorder",
        "nu.screen.recorder",
        "screen.recorder",
        "com.oneplus.screenrecord",
        "com.transsion.screenrecorder",
        "com.samsung.android.app.smartcapture"
    )

    private val screenRecordingPositiveTokens = setOf(
        "screenrecorder", "record_channel_id", "recorder", "screen_record",
        "screencastomatic", "smartshot", "screenrecording", "idofloatingservice"
    )
    private val screenRecordingNegativeTokens = setOf(
        "soundrecorder", "audiorecorder", "record_save_id", "voicerecorderai",
        "voicerecorder", "voice", "audioeditor", "srr_recorder",
        "channel_id_recorder", "recordercamera"
    )
    private val voiceRecordingTokens = setOf(
        "soundrecorder", "audiorecorder", "voicerecorderai", "voicerecorder", "audioeditor"
    )

    private val voiceRecordingChannels = mapOf(
        "com.splendapps.voicerec" to setOf("channel_id_recorder"),
        "com.voicerecorderai.audiomemosnotes" to setOf("recording_channel"),
        "com.first75.voicerecorder2" to setOf("voice_recorder_channel"),
        "com.coffeebeanventures.easyvoicerecorder" to setOf("recorder_service"),
        "com.nll.asr" to setOf("asr_screen_channel"),
        "myrecorder.voicerecorder.voicememos.audiorecorder.recordingapp" to setOf("my_recorder"),
        "voicerecorder.audiorecorder.voicenote.voicememo" to setOf("voice_recorder_channel"),
        "com.recorder.voice.nonstop" to setOf("recorderstate"),
        "bls.ai.voice.recorder.audioeditor" to setOf("recorderchannal"),
        "com.splendapps.vox" to setOf("channel_id_recorder"),
        "com.eco.voicerecorder.audiorecorder.recorder" to setOf("voicevox"),
        "com.sec.android.app.voicenote" to setOf("voice_note_notification_channel", "voice_note_notification_channel_id"),
        "voicerecorder.audiorecorder.voice" to setOf("record_channelid"),
        "com.google.android.apps.recorder" to setOf("record"),
        "com.oneplus.soundrecorder" to setOf("recorderservice_new_channel_id", "recorder"),
        "com.coloros.soundrecorder" to setOf("recorderservice_new_channel_id")
    )

    fun isScreenRecordingSource(packageName: String, channelId: String): Boolean {
        val packageKey = packageName.lowercase()
        val channelKey = channelId.lowercase()
        if (packageKey in screenRecordingPackages) return true
        // A few voice recorders also contain the generic `recorder` token;
        // keep their exact reference family from being claimed as screen capture.
        if (packageKey in voiceRecordingChannels) return false
        if (channelKey.contains("alertwindownotification")) return false

        val matchesPositive = screenRecordingPositiveTokens.any { token ->
            packageKey.contains(token) || channelKey.contains(token)
        }
        val matchesNegative = screenRecordingNegativeTokens.any { token ->
            packageKey.contains(token) || channelKey.contains(token)
        }
        return matchesPositive && !matchesNegative
    }

    fun isVoiceRecordingSource(packageName: String, channelId: String): Boolean {
        val packageKey = packageName.lowercase()
        val channelKey = channelId.lowercase()
        if (voiceRecordingChannels[packageKey]?.contains(channelKey) == true) return true
        return voiceRecordingTokens.any { token ->
            packageKey.contains(token) && channelKey.contains(token)
        }
    }
}
