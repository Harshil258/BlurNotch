package com.blur.notch.notificationbar.data.notification

import com.blur.notch.notificationbar.data.model.NotificationInfo

/** CallStyle (API 31+) identity: action ids whose PendingIntent matches the style's answer/decline/hang-up extras. */
data class CallStyleActions(
    val callType: Int = 0,
    val answerId: String? = null,
    val declineId: String? = null,
    val hangUpId: String? = null
) {
    companion object {
        const val CALL_TYPE_INCOMING = 1
        const val CALL_TYPE_ONGOING = 2
        const val CALL_TYPE_SCREENING = 3
        val NONE = CallStyleActions()
    }
}

/** Pure interpretation of call-style notifications for call-state sync; labels are a pre-API-31 fallback. */
object CallNotificationPolicy {

    private val answerWords = Regex("""\b(answer|accept|pick up)\b""", RegexOption.IGNORE_CASE)
    private val declineWords = Regex("""\b(decline|reject|dismiss)\b""", RegexOption.IGNORE_CASE)
    // D-109: Motu's hang-up (42) and mute (94) action titles in ~30 languages, plus our English ones.
    private val hangUpWords = CallActionWords(listOf(
        "hang up", "hangup", "end call", "end", "terminate", "leave", "終了", "종료", "desligar", "encerrar", "colgar", "finalizar",
        "raccrocher", "auflegen", "beenden", "riaggancia", "termina", "ophangen", "kapat", "sonlandır", "rozłącz", "zavěsit",
        "lägg på", "læg på", "legg på", "lopeta", "închide", "завершить", "сбросить", "завершити", "τερματισμός", "إنهاء",
        "נתק", "समाप्त", "akhiri", "tamatkan", "kết thúc", "วางสาย", "ibaba", "prekini", "befejezés", "penja", "挂断", "掛斷"
    ))
    private val muteWords = CallActionWords(listOf(
        "음소거", "음소거 해제", "mute", "unmute", "silenciar", "mudo", "desativar som", "ativar som", "desativar microfone",
        "ativar microfone", "activar sonido", "desactivar sonido", "silencio", "muet", "couper le micro", "activer le micro",
        "désactiver le micro", "réactiver le micro", "couper le son", "stummschalten", "stumm", "mikrofon aus", "mikrofon an",
        "disattiva audio", "riattiva audio", "muto", "disattiva microfono", "silenzia", "dempen", "dempen opheffen", "microfoon uit",
        "wycisz", "wyłącz wyciszenie", "ztlumit", "zrušit ztlumení", "ljud av", "stäng av ljudet", "lyd fra", "slå lyden fra",
        "demp", "lyd av", "mikrofon av", "mikrofon fra", "mykistä", "poista mykistys", "némítás", "némítás feloldása",
        "dezactivează sunetul", "fără sunet", "sessiz", "sesi kapat", "sesi aç", "mikrofonu kapat", "выкл. звук",
        "отключить звук", "включить звук", "без звука", "отключить микрофон", "вимкнути звук", "увімкнути звук",
        "вимкнути мікрофон", "σίγαση", "κατάργηση σίγασης", "كتم", "كتم الصوت", "إلغاء الكتم", "השתק", "השתקה", "בטל השתקה",
        "म्यूट", "अनम्यूट", "bisukan", "matikan suara", "senyap", "nyahbisu", "redam", "tắt tiếng", "bật tiếng", "tắt micrô",
        "ปิดเสียง", "เปิดเสียง", "i-mute", "i-unmute", "isključi zvuk", "utišaj", "isključi mikrofon", "silencia",
        "desactiva el so", "静音", "取消静音", "靜音", "取消靜音", "ミュート", "消音"
    ))
    private val answerWordsIntl = CallActionWords(listOf(
        "जवाब दें", "जवाब", "उत्तर दें", "स्वीकार करें", "જવાબ આપો", "જવાબ", "સ્વીકારો", "उत्तर द्या", "स्वीकारा", "উত্তর দিন", "গ্রহণ করুন",
        "பதிலளி", "ஏற்கவும்", "సమాధానం", "అంగీకరించు", "ಉತ್ತರಿಸಿ", "ഉത്തരം", "ਜਵਾਬ ਦਿਓ", "رد", "قبول", "جواب دیں", "answer", "accept",
        "responder", "contestar", "aceptar", "atender", "aceitar", "répondre", "accepter", "annehmen", "rispondi", "accetta",
        "beantwoorden", "accepteren", "ответить", "принять", "відповісти", "odbierz", "přijmout", "cevapla", "yanıtla",
        "jawab", "terima", "trả lời", "รับสาย", "接听", "接聽", "应答", "応答", "通話に出る", "전화 받기", "받기"
    ))
    private val declineWordsIntl = CallActionWords(listOf(
        "अस्वीकार करें", "अस्वीकार", "काटें", "નકારો", "કાપો", "नकार द्या", "नाकारा", "প্রত্যাখ্যান", "নাকচ", "நிராகரி", "తిరస్కరించు",
        "ತಿರಸ್ಕರಿಸಿ", "നിരസിക്കുക", "ਅਸਵੀਕਾਰ ਕਰੋ", "رفض", "مسترد کریں", "decline", "reject", "rechazar", "recusar",
        "rejeitar", "refuser", "ablehnen", "rifiuta", "weigeren", "отклонить", "відхилити", "odrzuć", "odmítnout", "reddet",
        "tolak", "từ chối", "ปฏิเสธ", "拒绝", "拒絕", "挂断", "拒否", "거절"
    ))
    private val ongoingWords = Regex("""\b(ongoing|connected|call in progress)\b""", RegexOption.IGNORE_CASE)
    private val dialingWords = Regex("""\b(calling|dialing|ringing)\b""", RegexOption.IGNORE_CASE)
    private val missedCategories = setOf("missed_call", "missed_call_status")

    fun isCall(notification: NotificationInfo, style: CallStyleActions = CallStyleActions.NONE): Boolean =
        style.callType > 0 ||
            notification.category.equals("call", ignoreCase = true) ||
            notification.category.equals("msg_call", ignoreCase = true) ||
            notification.template.contains("CallStyle", ignoreCase = true) ||
            notification.title.contains("incoming call", ignoreCase = true) ||
            notification.title.contains("ongoing call", ignoreCase = true)

    fun isIncoming(notification: NotificationInfo, style: CallStyleActions = CallStyleActions.NONE): Boolean = when (style.callType) {
        CallStyleActions.CALL_TYPE_INCOMING, CallStyleActions.CALL_TYPE_SCREENING -> true
        CallStyleActions.CALL_TYPE_ONGOING -> false
        else -> isCall(notification, style) &&
            (labelled(notification, answerWords, answerWordsIntl) != null || notification.title.contains("incoming", ignoreCase = true))
    }

    fun incomingActionIds(notification: NotificationInfo, style: CallStyleActions = CallStyleActions.NONE): Pair<String?, String?> {
        if (!isIncoming(notification, style)) return null to null
        val accept = style.answerId ?: labelled(notification, answerWords, answerWordsIntl)
        // Screening calls expose hang-up rather than decline.
        val decline = style.declineId ?: style.hangUpId ?: labelled(notification, declineWords, declineWordsIntl)
        return accept to decline
    }

    fun isOngoing(notification: NotificationInfo, style: CallStyleActions = CallStyleActions.NONE): Boolean =
        style.callType == CallStyleActions.CALL_TYPE_ONGOING ||
            (isCall(notification, style) && !isIncoming(notification, style) &&
                (ongoingActionId(notification, style) != null || ongoingWords.containsMatchIn(copy(notification))))

    fun ongoingActionId(notification: NotificationInfo, style: CallStyleActions = CallStyleActions.NONE): String? {
        if (!isCall(notification, style) || isIncoming(notification, style)) return null
        // "Sesi kapat" (TR mute) contains "kapat" (TR hang up): a mute title is never the hang-up.
        return style.hangUpId ?: notification.actions.firstOrNull { hangUpWords.matches(it.label) && !muteWords.matches(it.label) }?.id
    }

    /** VoIP mute lives in the app (WhatsApp, Meet), not the system microphone. */
    /** VoIP mute is sent to the app's own action, so the system mic says nothing about it: no state shown (null). */
    fun muteGoesToApp(sourceNotificationId: String?, muteActionId: String?): Boolean = sourceNotificationId != null && muteActionId != null

    fun shownMicMuted(sourceNotificationId: String?, muteActionId: String?, systemMicMuted: Boolean?): Boolean? =
        if (muteGoesToApp(sourceNotificationId, muteActionId)) null else systemMicMuted

    fun muteActionId(notification: NotificationInfo): String? =
        notification.actions.firstOrNull { muteWords.matches(it.label) }?.id

    fun isDialing(notification: NotificationInfo, style: CallStyleActions = CallStyleActions.NONE): Boolean =
        isCall(notification, style) && dialingWords.containsMatchIn(copy(notification))

    fun isMissedCall(notification: NotificationInfo): Boolean =
        notification.category.lowercase() in missedCategories ||
            notification.channelId.contains("missed_call", ignoreCase = true)

    private fun labelled(notification: NotificationInfo, words: Regex, intl: CallActionWords): String? =
        notification.actions.firstOrNull { words.containsMatchIn(it.label) || intl.matches(it.label) }?.id

    private fun copy(notification: NotificationInfo): String =
        listOf(notification.title, notification.text, notification.subText.orEmpty()).joinToString(" ")
}

/** Whole-word match for spaced scripts; plain containment for CJK and Thai, which have no word spaces. */
private class CallActionWords(words: List<String>) {
    private val unspaced = Regex("[\\u0E00-\\u0E7F\\u3040-\\u30FF\\u3400-\\u9FFF\\uAC00-\\uD7AF]")
    private val contained = words.filter { unspaced.containsMatchIn(it) }
    private val bounded = Regex(
        words.filterNot { unspaced.containsMatchIn(it) }.sortedByDescending { it.length }
            .joinToString("|", prefix = "(?<![\\p{L}\\p{M}])(?:", postfix = ")(?![\\p{L}\\p{M}])") { Regex.escape(it) },
        RegexOption.IGNORE_CASE
    )

    fun matches(label: String): Boolean {
        val text = label.trim().lowercase()
        return bounded.containsMatchIn(text) || contained.any(text::contains)
    }
}
