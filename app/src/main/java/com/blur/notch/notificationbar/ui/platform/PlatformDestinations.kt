package com.blur.notch.notificationbar.ui.platform

import android.app.Activity
import android.content.ActivityNotFoundException
import android.content.Context
import android.content.ContextWrapper
import android.content.Intent
import android.net.Uri
import androidx.browser.customtabs.CustomTabsIntent

fun openPlayStore(context: Context) {
    val packageUri = Uri.parse("market://details?id=${context.packageName}")
    val webUri = Uri.parse("https://play.google.com/store/apps/details?id=${context.packageName}")
    runCatching {
        context.startActivity(Intent(Intent.ACTION_VIEW, packageUri))
    }.recoverCatching {
        context.startActivity(Intent(Intent.ACTION_VIEW, webUri))
    }.onFailure { error ->
        if (error is ActivityNotFoundException) return@onFailure
    }
}

fun openUpdateDestination(context: Context, updateUrl: String) {
    if (updateUrl.isBlank()) {
        openPlayStore(context)
        return
    }
    runCatching {
        context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(updateUrl)))
    }.recoverCatching {
        openPlayStore(context)
    }
}

private tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}

fun openExternalUrl(context: Context, url: String): Boolean {
    val trimmed = url.trim()
    if (trimmed.isBlank()) return false
    val normalized = if (trimmed.contains("://")) trimmed else "https://$trimmed"
    val uri = Uri.parse(normalized)
    val activity = context.findActivity()
    if (activity != null) {
        val customTabLaunched = runCatching {
            CustomTabsIntent.Builder()
                .setShowTitle(true)
                .build()
                .launchUrl(activity, uri)
        }.isSuccess
        if (customTabLaunched) return true
    }
    return runCatching {
        context.startActivity(
            Intent(Intent.ACTION_VIEW, uri).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        )
    }.isSuccess
}
