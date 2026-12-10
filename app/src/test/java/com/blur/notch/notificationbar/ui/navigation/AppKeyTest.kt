package com.blur.notch.notificationbar.ui.navigation

import com.blur.notch.notificationbar.data.model.StartupRoute
import androidx.navigation3.runtime.NavKey
import org.junit.Assert.assertEquals
import org.junit.Test

class AppKeyTest {
    @Test
    fun editorDeepLinkStacksTheEditorOverTheHub() {
        assertEquals(
            listOf(AppKey.MainHub, AppKey.ActionIslandEditor),
            startupStack(StartupRoute.ACTION_ISLAND_EDITOR)
        )
    }

    @Test
    fun openingAScreenAlreadyInTheStackBringsItForwardOnce() {
        val stack = mutableListOf<NavKey>(AppKey.MainHub, AppKey.Premium, AppKey.About)
        stack.openOrBringForward(AppKey.Premium)
        stack.openOrBringForward(AppKey.Premium)
        assertEquals(listOf(AppKey.MainHub, AppKey.About, AppKey.Premium), stack)
    }
}
