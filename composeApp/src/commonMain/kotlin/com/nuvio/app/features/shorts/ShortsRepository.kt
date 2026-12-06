package com.nuvio.app.features.shorts

import co.touchlab.kermit.Logger
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

data class ShortsUiState(
    val isLoading: Boolean = false,
    val items: List<ShortDramaItem> = emptyList(),
    val providerUnavailable: Boolean = false,
    val providerName: String? = null,
    val errorMessage: String? = null,
)

/**
 * Isolated state holder and repository for the Shorts (short drama) catalog.
 * Does not read from or write to HomeRepository, SearchRepository, or LibraryRepository.
 */
object ShortsRepository {
    private val log = Logger.withTag("ShortsRepository")
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private val _uiState = MutableStateFlow(ShortsUiState())
    val uiState: StateFlow<ShortsUiState> = _uiState.asStateFlow()

    private var activeJob: Job? = null
    private var hasLoadedOnce = false

    fun ensureLoaded() {
        val provider = ShortsProviderRegistry.current()
        if (hasLoadedOnce && _uiState.value.providerName == provider?.displayName) return
        refresh(force = false)
    }

    fun refresh(force: Boolean = true) {
        val provider = ShortsProviderRegistry.current()
        if (!force && hasLoadedOnce && _uiState.value.providerName == provider?.displayName) {
            return
        }
        hasLoadedOnce = true
        activeJob?.cancel()

        if (provider == null) {
            _uiState.value = ShortsUiState(
                isLoading = false,
                items = emptyList(),
                providerUnavailable = true,
                providerName = null,
                errorMessage = null,
            )
            return
        }

        _uiState.value = _uiState.value.copy(
            isLoading = true,
            providerUnavailable = false,
            providerName = provider.displayName,
            errorMessage = null,
        )

        activeJob = scope.launch {
            val result = try {
                provider.fetchCatalog()
            } catch (error: CancellationException) {
                throw error
            } catch (error: Throwable) {
                log.e(error) { "Shorts catalog load failed for provider=${provider.id}" }
                ShortsLoadResult.Error(error.message.orEmpty())
            }

            _uiState.value = when (result) {
                is ShortsLoadResult.Success -> ShortsUiState(
                    isLoading = false,
                    items = result.items,
                    providerUnavailable = false,
                    providerName = provider.displayName,
                    errorMessage = null,
                )

                is ShortsLoadResult.Error -> ShortsUiState(
                    isLoading = false,
                    items = emptyList(),
                    providerUnavailable = false,
                    providerName = provider.displayName,
                    errorMessage = result.message.takeIf { it.isNotBlank() },
                )

                ShortsLoadResult.ProviderUnavailable -> ShortsUiState(
                    isLoading = false,
                    items = emptyList(),
                    providerUnavailable = true,
                    providerName = provider.displayName,
                    errorMessage = null,
                )
            }
        }
    }

    fun clearLocalState() {
        activeJob?.cancel()
        activeJob = null
        hasLoadedOnce = false
        _uiState.value = ShortsUiState()
    }
}
