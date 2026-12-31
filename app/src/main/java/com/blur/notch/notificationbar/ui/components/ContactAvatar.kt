package com.blur.notch.notificationbar.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color

@Composable
fun ContactAvatar(
    name: String,
    avatarUri: String?,
    modifier: Modifier = Modifier,
    contentDescription: String = name
) {
    Box(
        modifier = modifier
            .clip(CircleShape)
            .background(
                Brush.linearGradient(
                    listOf(Color(0xFFFF9D66), Color(0xFF7B61FF), Color(0xFF2DD4BF))
                )
            ),
        contentAlignment = Alignment.Center
    ) {
        IslandImage(rememberSourceImage(avatarUri), contentDescription, Modifier.fillMaxSize()) {
            AppText(
                text = name.initials(),
                style = androidx.compose.material3.MaterialTheme.typography.titleMedium,
                color = Color.White
            )
        }
    }
}

internal fun String.initials(): String = trim()
    .split(Regex("\\s+"))
    .filter { it.isNotBlank() }
    .take(2)
    .mapNotNull { word -> word.first().takeIf(Char::isLetter)?.uppercase() }
    .joinToString("")
    .ifBlank { "#" }
