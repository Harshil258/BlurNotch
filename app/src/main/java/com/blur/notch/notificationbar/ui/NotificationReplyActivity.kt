package com.blur.notch.notificationbar.ui

import androidx.compose.runtime.saveable.rememberSaveable
import android.content.Context
import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import com.blur.notch.notificationbar.R
import com.blur.notch.notificationbar.service.NotificationActionRegistry
import com.blur.notch.notificationbar.ui.components.AppText
import com.blur.notch.notificationbar.ui.kit.AppButton
import com.blur.notch.notificationbar.ui.kit.AppCard
import com.blur.notch.notificationbar.ui.kit.AppScreen
import com.blur.notch.notificationbar.ui.kit.AppTopBar
import com.blur.notch.notificationbar.ui.theme.AppTheme

class NotificationReplyActivity : ComponentActivity() {

    // W4: follow the in-app language (kept current by IslandOverlayService), not the system locale.
    override fun attachBaseContext(newBase: Context) {
        super.attachBaseContext(com.blur.notch.notificationbar.ui.localization.AppLocaleContext.wrap(newBase))
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        val notificationId = intent.getStringExtra(EXTRA_NOTIFICATION_ID)
        val actionId = intent.getStringExtra(EXTRA_ACTION_ID)
        if (notificationId.isNullOrBlank() || actionId.isNullOrBlank()) {
            finish()
            return
        }

        setContent {
            AppTheme(darkTheme = androidx.compose.foundation.isSystemInDarkTheme()) {
                NotificationReplyScreen(
                    appName = intent.getStringExtra(EXTRA_APP_NAME).orEmpty().ifBlank { getString(R.string.w4i_r_notification) },
                    sender = intent.getStringExtra(EXTRA_SENDER).orEmpty(),
                    message = intent.getStringExtra(EXTRA_MESSAGE).orEmpty(),
                    onDismiss = ::finish,
                    onSend = { reply ->
                        NotificationActionRegistry.sendReply(
                            context = applicationContext,
                            notificationId = notificationId,
                            actionId = actionId,
                            reply = reply
                        ).also { sent -> if (sent) finish() }
                    }
                )
            }
        }
    }

    companion object {
        const val EXTRA_NOTIFICATION_ID = "notification_id"
        const val EXTRA_ACTION_ID = "action_id"
        const val EXTRA_APP_NAME = "app_name"
        const val EXTRA_SENDER = "sender"
        const val EXTRA_MESSAGE = "message"

        fun createIntent(
            context: Context,
            notificationId: String,
            actionId: String,
            appName: String,
            sender: String,
            message: String
        ): Intent = Intent(context, NotificationReplyActivity::class.java).apply {
            putExtra(EXTRA_NOTIFICATION_ID, notificationId)
            putExtra(EXTRA_ACTION_ID, actionId)
            putExtra(EXTRA_APP_NAME, appName)
            putExtra(EXTRA_SENDER, sender)
            putExtra(EXTRA_MESSAGE, message)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)
        }

        fun launch(
            context: Context,
            notificationId: String,
            actionId: String,
            appName: String,
            sender: String,
            message: String
        ): Boolean = runCatching {
            context.startActivity(createIntent(context, notificationId, actionId, appName, sender, message))
            true
        }.getOrDefault(false)
    }
}

@Composable
private fun NotificationReplyScreen(
    appName: String,
    sender: String,
    message: String,
    onDismiss: () -> Unit,
    onSend: (String) -> Boolean
) {
    val keyboard = LocalSoftwareKeyboardController.current
    val focusRequester = remember { FocusRequester() }
    var reply by rememberSaveable { mutableStateOf("") }
    var errorMessage by remember { mutableStateOf<Int?>(null) }

    LaunchedEffect(Unit) {
        focusRequester.requestFocus()
        keyboard?.show()
    }

    AppScreen(modifier = Modifier.imePadding()) {
        AppTopBar(
            title = stringResource(R.string.w4i_r_reply),
            subtitle = appName,
            onBack = onDismiss
        )
        AppCard {
            AppText(
                text = sender.ifBlank { appName },
                style = AppTheme.typography.h3,
                color = AppTheme.colors.textPrimary
            )
            if (message.isNotBlank()) {
                AppText(
                    text = message,
                    style = AppTheme.typography.bodySmall,
                    color = AppTheme.colors.textSecondary,
                    modifier = Modifier.padding(top = AppTheme.spacing.xs)
                )
            }
            BasicTextField(
                value = reply,
                onValueChange = {
                    reply = it
                    errorMessage = null
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 96.dp)
                    .padding(top = AppTheme.spacing.lg)
                    .focusRequester(focusRequester)
                    .background(
                        AppTheme.colors.surfaceVariant,
                        RoundedCornerShape(AppTheme.radius.md)
                    )
                    .padding(AppTheme.spacing.md),
                textStyle = AppTheme.typography.body.copy(color = AppTheme.colors.textPrimary),
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send),
                keyboardActions = KeyboardActions(onSend = {
                    errorMessage = when {
                        reply.isBlank() -> R.string.w4i_r_write_before_send
                        !onSend(reply.trim()) -> R.string.w4i_r_send_failed
                        else -> null
                    }
                }),
                decorationBox = { innerTextField ->
                    if (reply.isBlank()) {
                        AppText(stringResource(R.string.w4i_r_hint), style = AppTheme.typography.body, color = AppTheme.colors.textTertiary)
                    }
                    innerTextField()
                }
            )
            errorMessage?.let { error ->
                AppText(
                    text = stringResource(error),
                    style = AppTheme.typography.caption,
                    color = AppTheme.colors.error,
                    modifier = Modifier.padding(top = AppTheme.spacing.xs)
                )
            }
            AppButton(
                text = stringResource(R.string.w4i_r_send_reply),
                onClick = {
                    errorMessage = when {
                        reply.isBlank() -> R.string.w4i_r_write_before_send
                        !onSend(reply.trim()) -> R.string.w4i_r_send_failed
                        else -> null
                    }
                },
                modifier = Modifier.padding(top = AppTheme.spacing.lg)
            )
        }
    }
}
