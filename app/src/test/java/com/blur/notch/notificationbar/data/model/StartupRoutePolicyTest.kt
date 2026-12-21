package com.blur.notch.notificationbar.data.model

import org.junit.Assert.assertEquals
import org.junit.Test

class StartupRoutePolicyTest {
    @Test
    fun freshInstallStartsWithLanguageBeforeOnboarding() {
        assertEquals(
            StartupRoute.LANGUAGE_SELECTION,
            initialStartupRoute(false, false, languageChoices = 2)
        )
    }

    @Test
    fun singleTranslatedLanguageSkipsTheLanguageStep() {
        assertEquals(StartupRoute.ONBOARDING, initialStartupRoute(false, false, languageChoices = 1))
    }

    @Test
    fun untranslatedLanguagesAreHiddenAndFallBackToEnglish() {
        assertEquals(AppLanguages.TRANSLATED, AppLanguages.all.map { it.code }.toSet())
        assertEquals("en", AppLanguages.effectiveCode("fr"))
        assertEquals("hi", AppLanguages.effectiveCode("hi"))
        assertEquals(true, AppLanguages.catalogue.size > AppLanguages.all.size)
    }

    @Test
    fun selectedLanguageMovesToOnboarding() {
        assertEquals(
            StartupRoute.ONBOARDING,
            initialStartupRoute(false, true)
        )
    }

    @Test
    fun completedOnboardingDoesNotReplayFirstRunLanguage() {
        assertEquals(
            StartupRoute.MAIN_HUB,
            initialStartupRoute(true, false)
        )
    }

    @Test
    fun editorDeepLinkTargetsEditorOnlyFromMainHub() {
        assertEquals(
            StartupRoute.ACTION_ISLAND_EDITOR,
            startupRouteForIntent(StartupRoute.MAIN_HUB, openActionIslandEditor = true)
        )
        assertEquals(
            StartupRoute.ONBOARDING,
            startupRouteForIntent(StartupRoute.ONBOARDING, openActionIslandEditor = true)
        )
    }
}
