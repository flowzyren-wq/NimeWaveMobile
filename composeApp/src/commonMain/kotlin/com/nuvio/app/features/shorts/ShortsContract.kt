package com.nuvio.app.features.shorts

import kotlinx.atomicfu.locks.SynchronizedObject
import kotlinx.atomicfu.locks.synchronized

/**
 * Isolated data model for Short Drama items in the Shorts catalog.
 * Kept intentionally separate from the main Nuvio MetaPreview / Home / Search models.
 */
data class ShortDramaItem(
    val id: String,
    val title: String,
    val posterUrl: String? = null,
    val episodeCount: Int? = null,
    val theme: String? = null,
    val status: String? = null,
    val synopsis: String? = null,
    val sourceId: String = "",
)

sealed interface ShortsLoadResult {
    data class Success(val items: List<ShortDramaItem>) : ShortsLoadResult
    data class Error(val message: String) : ShortsLoadResult
    data object ProviderUnavailable : ShortsLoadResult
}

/**
 * Data contract for short drama providers.
 * Implementations are registered in [ShortsProviderRegistry] without mixing into main catalogs.
 */
interface ShortsProvider {
    val id: String
    val displayName: String

    suspend fun fetchCatalog(): ShortsLoadResult
}

object ShortsProviderRegistry {
    private val lock = SynchronizedObject()
    private var activeProvider: ShortsProvider? = null

    fun register(provider: ShortsProvider) {
        synchronized(lock) {
            activeProvider = provider
        }
    }

    fun unregister(providerId: String? = null) {
        synchronized(lock) {
            if (providerId == null || activeProvider?.id == providerId) {
                activeProvider = null
            }
        }
    }

    fun current(): ShortsProvider? =
        synchronized(lock) { activeProvider }
}
