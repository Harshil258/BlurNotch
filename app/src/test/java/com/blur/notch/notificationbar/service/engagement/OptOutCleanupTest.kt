package com.blur.notch.notificationbar.service.engagement

import com.blur.notch.notificationbar.service.engagement.Engagement.completes
import com.google.android.gms.tasks.Tasks
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class OptOutCleanupTest {
    @Test
    fun aVoidTaskThatSucceededCountsAsSuccess() = runBlocking {
        assertTrue(Tasks.forResult<Void>(null).completes(1_000L))
    }

    @Test
    fun aTaskThatNeverFinishesDoesNot() = runBlocking {
        assertFalse(com.google.android.gms.tasks.TaskCompletionSource<Void>().task.completes(10L))
    }
}
