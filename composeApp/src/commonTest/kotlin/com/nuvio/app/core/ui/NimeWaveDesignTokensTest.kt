package com.nuvio.app.core.ui

import androidx.compose.ui.graphics.Color
import kotlin.test.Test
import kotlin.test.assertEquals

class NimeWaveDesignTokensTest {
    @Test
    fun nimeWavePaletteMatchesTwelveCategorySpec() {
        val tokens = defaultNuvioThemeTokens(
            palette = ThemeColors.NimeWave,
            amoled = false,
            colorScheme = null,
        )

        assertEquals(Color(0xFFFF6B1A), tokens.colors.brandPrimary)
        assertEquals(Color(0xFFFF823D), tokens.colors.brandPrimaryHover)
        assertEquals(Color(0xFFE0560C), tokens.colors.brandPrimaryPressed)
        assertEquals(Color(0xFFFFB347), tokens.colors.brandSecondary)

        assertEquals(Color(0xFF0B0D12), tokens.colors.background)
        assertEquals(Color(0xFF11141C), tokens.colors.backgroundAlternative)
        assertEquals(Color(0xFF161A24), tokens.colors.surface)
        assertEquals(Color(0xFF1E2433), tokens.colors.surfaceElevated)
        assertEquals(Color(0xFF262D40), tokens.colors.surfaceHighlight)

        assertEquals(Color(0xFFF4F6FA), tokens.colors.textPrimary)
        assertEquals(Color(0xFFB0B8C8), tokens.colors.textSecondary)
        assertEquals(Color(0xFF7A8499), tokens.colors.textMuted)
        assertEquals(Color(0xFF50586B), tokens.colors.textDisabled)

        assertEquals(Color(0xFFF4F6FA), tokens.colors.iconPrimary)
        assertEquals(Color(0xFF8892A6), tokens.colors.iconMuted)
        assertEquals(Color(0xFFFF6B1A), tokens.colors.iconActive)
        assertEquals(Color(0xFF1A1E29), tokens.colors.stateDisabledBg)

        assertEquals(Color(0xFF22C55E), tokens.colors.success)
        assertEquals(Color(0xFFF59E0B), tokens.colors.warning)
        assertEquals(Color(0xFFEF4444), tokens.colors.danger)
        assertEquals(Color(0xFF38BDF8), tokens.colors.info)
    }
}
