package com.nuvio.app.features.streams

import kotlinx.coroutines.Job
import kotlin.test.Test
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class CloudStreamSearchTaskRegistryTest {
    @Test
    fun `cancelling CS tasks cancels every registered job`() {
        val first = Job()
        val second = Job()
        registerMewCloudStreamSearchJob(first)
        registerMewCloudStreamSearchJob(second)

        cancelMewCloudStreamSearchTasks()

        assertTrue(first.isCancelled)
        assertTrue(second.isCancelled)
    }

    @Test
    fun `unregistered jobs survive a cancel`() {
        val finished = Job()
        registerMewCloudStreamSearchJob(finished)
        unregisterMewCloudStreamSearchJob(finished)

        cancelMewCloudStreamSearchTasks()

        assertFalse(finished.isCancelled)
    }
}
