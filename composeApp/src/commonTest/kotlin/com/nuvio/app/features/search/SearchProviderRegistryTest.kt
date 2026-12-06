package com.nuvio.app.features.search

import com.nuvio.app.features.catalog.CatalogTarget
import com.nuvio.app.features.home.HomeCatalogSection
import com.nuvio.app.features.home.MetaPreview
import com.nuvio.app.features.plugins.normalizePluginType
import com.nuvio.app.features.tmdb.TmdbService
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class SearchProviderRegistryTest {
    @AfterTest
    fun tearDown() {
        SearchProviderRegistry.clearForTests()
    }

    @Test
    fun normalizesTokusatsuAndFilmMediaTypes() {
        assertEquals("tv", TmdbService.normalizeMediaType("tokusatsu"))
        assertEquals("movie", TmdbService.normalizeMediaType("film"))
        assertEquals("tv", normalizePluginType("tokusatsu"))
    }

    @Test
    fun registersAndUnregistersExternalSearchProviders() {
        val provider = object : ExternalSearchProvider {
            override val id: String = "tokusatsu-ext"
            override val displayName: String = "Tokusatsu Catalog"

            override suspend fun search(query: String, forceRefresh: Boolean): List<HomeCatalogSection> =
                listOf(
                    HomeCatalogSection(
                        key = "ext:$query",
                        title = "Tokusatsu",
                        subtitle = displayName,
                        addonName = displayName,
                        target = CatalogTarget.Addon(
                            manifestUrl = "https://example.invalid/manifest.json",
                            contentType = "tokusatsu",
                            catalogId = "tokusatsu_search",
                        ),
                        items = listOf(
                            MetaPreview(
                                id = "toku-1",
                                type = "tokusatsu",
                                name = "Kamen Rider",
                            ),
                        ),
                    ),
                )
        }

        SearchProviderRegistry.register(provider)
        assertEquals(listOf(provider), SearchProviderRegistry.providers())

        SearchProviderRegistry.unregister("tokusatsu-ext")
        assertTrue(SearchProviderRegistry.providers().isEmpty())
    }
}
