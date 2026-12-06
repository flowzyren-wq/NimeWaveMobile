package com.nuvio.app.features.shorts

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.withContext
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

class ShortsRepositoryTest {
    @BeforeTest
    fun setUp() {
        ShortsProviderRegistry.unregister()
        ShortsRepository.clearLocalState()
    }

    @AfterTest
    fun tearDown() {
        ShortsProviderRegistry.unregister()
        ShortsRepository.clearLocalState()
    }

    @Test
    fun reportsProviderUnavailableWhenNoShortsProviderIsRegistered() {
        ShortsRepository.ensureLoaded()

        val state = ShortsRepository.uiState.value
        assertFalse(state.isLoading)
        assertTrue(state.providerUnavailable)
        assertTrue(state.items.isEmpty())
        assertNull(state.errorMessage)
    }

    @Test
    fun loadsItemsFromRegisteredProviderWithoutTouchingMainCatalog() = runTest {
        val sampleItems = listOf(
            ShortDramaItem(
                id = "sd-1",
                title = "Sample Short Drama",
                episodeCount = 24,
                theme = "Romance",
                status = "Ongoing",
                sourceId = "test-shorts",
            ),
        )
        ShortsProviderRegistry.register(
            object : ShortsProvider {
                override val id: String = "test-shorts"
                override val displayName: String = "Test Shorts"
                override suspend fun fetchCatalog(): ShortsLoadResult = ShortsLoadResult.Success(sampleItems)
            },
        )

        ShortsRepository.refresh(force = true)

        // Allow background coroutine on Dispatchers.Default to publish result.
        withContext(Dispatchers.Default) {
            var attempts = 0
            while (ShortsRepository.uiState.value.isLoading && attempts < 200) {
                kotlinx.coroutines.delay(10)
                attempts++
            }
        }

        val state = ShortsRepository.uiState.value
        assertFalse(state.isLoading)
        assertFalse(state.providerUnavailable)
        assertEquals("Test Shorts", state.providerName)
        assertEquals(sampleItems, state.items)
        assertNull(state.errorMessage)
    }

    @Test
    fun propagatesProviderErrorStateCleanly() = runTest {
        ShortsProviderRegistry.register(
            object : ShortsProvider {
                override val id: String = "failing-shorts"
                override val displayName: String = "Failing Shorts"
                override suspend fun fetchCatalog(): ShortsLoadResult =
                    ShortsLoadResult.Error("Network timeout")
            },
        )

        ShortsRepository.refresh(force = true)

        withContext(Dispatchers.Default) {
            var attempts = 0
            while (ShortsRepository.uiState.value.isLoading && attempts < 200) {
                kotlinx.coroutines.delay(10)
                attempts++
            }
        }

        val state = ShortsRepository.uiState.value
        assertFalse(state.isLoading)
        assertFalse(state.providerUnavailable)
        assertTrue(state.items.isEmpty())
        assertEquals("Network timeout", state.errorMessage)
    }
}
