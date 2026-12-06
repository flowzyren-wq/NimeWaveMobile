package com.nuvio.app.features.search

import com.nuvio.app.features.home.HomeCatalogSection
import kotlinx.atomicfu.locks.SynchronizedObject
import kotlinx.atomicfu.locks.synchronized

/**
 * Extension contract for plugging external Anime, Film, or Tokusatsu catalog search sources
 * into NimeWave's built-in search pipeline without creating separate category tabs or altering
 * the isolated Shorts catalog.
 */
interface ExternalSearchProvider {
    val id: String
    val displayName: String

    suspend fun search(query: String, forceRefresh: Boolean = false): List<HomeCatalogSection>
}

object SearchProviderRegistry {
    private val lock = SynchronizedObject()
    private val providers = linkedMapOf<String, ExternalSearchProvider>()

    fun register(provider: ExternalSearchProvider) {
        synchronized(lock) {
            providers[provider.id] = provider
        }
    }

    fun unregister(providerId: String) {
        synchronized(lock) {
            providers.remove(providerId)
        }
    }

    fun providers(): List<ExternalSearchProvider> =
        synchronized(lock) { providers.values.toList() }

    internal fun clearForTests() {
        synchronized(lock) {
            providers.clear()
        }
    }
}
